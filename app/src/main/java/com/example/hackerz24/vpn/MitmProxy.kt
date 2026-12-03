package com.example.hackerz24.vpn

import com.example.hackerz24.capture.CaptureParser
import com.example.hackerz24.core.LogBus
import com.example.hackerz24.model.CapturedSession
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketAddress
import java.net.URI
import javax.net.ssl.SNIHostName
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket

/**
 * Local HTTP CONNECT proxy with a small HTTPS intercepting layer.
 *
 * It is intentionally limited to the metmans host: every other CONNECT is
 * tunnelled untouched. For the target host it presents a certificate signed by
 * the app's local CA, reads the request, forwards it to the real server and
 * captures the device-binding fields.
 *
 * This is the engine behind "capture from external Chrome". It runs on
 * 127.0.0.1 and is only reachable from this device.
 */
class MitmProxy(
    private val ca: LocalCa,
    private val onSession: (CapturedSession) -> Unit
) {

    @Volatile
    private var server: ServerSocket? = null

    @Volatile
    private var running = false

    fun start(port: Int): Boolean {
        if (running) return true
        return try {
            val socket = ServerSocket()
            socket.reuseAddress = true
            socket.bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 50)
            server = socket
            running = true
            Thread({ acceptLoop(socket) }, "hz24-proxy").apply { isDaemon = true }.start()
            LogBus.add("proxy", "الاستماع على 127.0.0.1:$port")
            true
        } catch (t: Throwable) {
            LogBus.add("proxy", "تعذر بدء الوكيل: ${t.message}")
            false
        }
    }

    fun stop() {
        running = false
        runCatching { server?.close() }
        server = null
    }

    private fun acceptLoop(socket: ServerSocket) {
        while (running && !socket.isClosed) {
            val client = try {
                socket.accept()
            } catch (t: Throwable) {
                if (running) LogBus.add("proxy", "accept: ${t.message}")
                break
            }
            Thread({ handle(client) }, "hz24-client").apply { isDaemon = true }.start()
        }
    }

    private fun handle(client: Socket) {
        try {
            client.tcpNoDelay = true
            client.soTimeout = IDLE_TIMEOUT_MS
            val input = BufferedInputStream(client.getInputStream(), 32_768)
            val head = readHeaderBlock(input) ?: return
            val lines = head.split("\r\n")
            if (lines.isEmpty()) return
            val parts = lines.first().split(" ")
            if (parts.size < 2) return

            if (parts[0].equals("CONNECT", ignoreCase = true)) {
                val hostPort = parts[1]
                val host = hostPort.substringBeforeLast(':')
                val port = hostPort.substringAfterLast(':', "443").toIntOrNull() ?: 443
                val out = client.getOutputStream()
                out.write("HTTP/1.1 200 Connection Established\r\n\r\n".toByteArray(Charsets.ISO_8859_1))
                out.flush()

                if (!CaptureParser.isTarget(host)) {
                    relayRaw(client, input, host, port)
                } else {
                    handleTargetTls(client, input, host, port)
                }
            } else {
                handlePlain(client, input, parts, lines.drop(1))
            }
        } catch (t: java.net.SocketTimeoutException) {
            // Idle keep-alive connection: harmless, Chrome will reconnect.
        } catch (t: javax.net.ssl.SSLHandshakeException) {
            // The browser rejected our local CA. This is exactly the
            // "الاتصال غير خاص" case, so explain it instead of staying silent.
            LogBus.add(
                "proxy",
                "فشل توثيق الشهادة مع المتصفح — ثبّت الشهادة كـ CA ثم أغلق Chrome تمامًا وأعد فتحه (${t.message})"
            )
        } catch (t: Throwable) {
            // Normal disconnects are expected; log only unexpected failures.
            if (t !is java.net.SocketException && t !is javax.net.ssl.SSLException) {
                LogBus.add("proxy", "${t.javaClass.simpleName}: ${t.message}")
            }
        } finally {
            runCatching { client.close() }
        }
    }

    private fun handleTargetTls(
        client: Socket,
        input: BufferedInputStream,
        host: String,
        port: Int
    ) {
        val sni = peekSni(input) ?: host
        if (!CaptureParser.isTarget(sni)) {
            relayRaw(client, input, sni, port)
            return
        }
        val ssl = ca.serverContext(sni)
            .socketFactory
            .createSocket(StreamSocket(client, input), sni, port, true) as SSLSocket
        ssl.useClientMode = false
        ssl.enabledProtocols = supportedTls(ssl)
        ssl.sslParameters = ssl.sslParameters.apply {
            applicationProtocols = arrayOf("http/1.1")
        }
        try {
            ssl.startHandshake()
        } catch (t: Throwable) {
            LogBus.add(
                "proxy",
                "تعذر إنشاء نفق TLS لـ $sni — غالبًا الشهادة غير موثوقة في Chrome (${t.message})"
            )
            runCatching { ssl.close() }
            return
        }

        try {
            val clientInput = BufferedInputStream(ssl.inputStream, 32_768)
            val clientOutput = ssl.outputStream

            // Chrome reuses one tunnel for many requests. Handle them in a loop;
            // opening a fresh origin connection per request, but keeping the
            // client-side TLS alive, avoids a handshake per resource.
            while (true) {
                val requestHead = try {
                    readHeaderBlock(clientInput) ?: break
                } catch (t: java.net.SocketTimeoutException) {
                    break
                } catch (t: java.io.IOException) {
                    break
                }
                val requestLines = requestHead.split("\r\n")
                if (requestLines.isEmpty()) break
                val requestParts = requestLines.first().split(" ")
                if (requestParts.size < 3) break
                val method = requestParts[0]
                val path = requestParts[1]
                val version = requestParts[2]
                val headers = parseHeaderLines(requestHead)
                val body = readBody(headers, clientInput)

                val requestSession = if (CaptureParser.isTarget(host)) {
                    captureRequest(host, method, path, headers, body)
                } else {
                    null
                }

                val origin = try {
                    openTlsOrigin(host, port)
                } catch (t: Throwable) {
                    LogBus.add("proxy", "تعذر الاتصال بالمصدر $host:$port — ${t.message}")
                    runCatching { writeBadGateway(clientOutput) }
                    break
                }
                try {
                    writeRequest(origin.outputStream, method, path, version, headers, body, host)
                    val originInput = BufferedInputStream(origin.inputStream, 32_768)
                    val responseHead = readHeaderBlock(originInput) ?: break
                    val responseHeaders = parseHeaderLines(responseHead)
                    val setCookies = responseHeaders
                        .filter { it.first.equals("Set-Cookie", ignoreCase = true) }
                        .map { it.second }
                    val responseCookies = CaptureParser.cookiesFromSetCookie(setCookies)
                    emit(requestSession, responseCookies, host)

                    clientOutput.write(responseHead.toByteArray(Charsets.ISO_8859_1))
                    clientOutput.flush()
                    copyResponseBody(responseHead, responseHeaders, method, originInput, clientOutput)
                    clientOutput.flush()
                    if (connectionCloses(responseHead, responseHeaders)) break
                } catch (t: Throwable) {
                    LogBus.add("proxy", "خطأ أثناء تمرير $method $path — ${t.message}")
                    runCatching { writeBadGateway(clientOutput) }
                    break
                } finally {
                    runCatching { origin.close() }
                }
            }
        } finally {
            runCatching { ssl.close() }
        }
    }

    private fun handlePlain(
        client: Socket,
        input: BufferedInputStream,
        parts: List<String>,
        rawHeaders: List<String>
    ) {
        if (parts.size < 3) return
        val method = parts[0]
        val absolute = parts[1]
        val version = parts[2]
        val uri = runCatching { URI(absolute) }.getOrNull()
        val headers = rawHeaders.filter { it.isNotBlank() }.map { splitHeader(it) }
        val host = uri?.host
            ?: headers.firstOrNull { it.first.equals("Host", true) }?.second?.substringBefore(':')
            ?: return
        val port = if ((uri?.port ?: -1) > 0) uri!!.port else 80
        val path = if (uri?.rawQuery != null) {
            "${uri.rawPath.ifBlank { "/" }}?${uri.rawQuery}"
        } else {
            uri?.rawPath.orEmpty().ifBlank { "/" }
        }
        val body = readBody(headers, input)
        val requestSession = if (CaptureParser.isTarget(host)) {
            captureRequest(host, method, path, headers, body)
        } else {
            null
        }

        val origin = Socket()
        try {
            origin.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MS)
            origin.soTimeout = READ_TIMEOUT_MS
            origin.tcpNoDelay = true
            writeRequest(origin.outputStream, method, path, version, headers, body, host)
            val originInput = BufferedInputStream(origin.inputStream, 32_768)
            val responseHead = readHeaderBlock(originInput) ?: return
            val responseHeaders = parseHeaderLines(responseHead)
            val responseCookies = CaptureParser.cookiesFromSetCookie(
                responseHeaders.filter { it.first.equals("Set-Cookie", ignoreCase = true) }
                    .map { it.second }
            )
            emit(requestSession, responseCookies, host)
            client.getOutputStream().apply {
                write(responseHead.toByteArray(Charsets.ISO_8859_1))
                flush()
                copyResponseBody(responseHead, responseHeaders, method, originInput, this)
                flush()
            }
        } catch (t: Throwable) {
            LogBus.add("proxy", "تعذر تمرير طلب HTTP إلى $host — ${t.message}")
            runCatching { writeBadGateway(client.getOutputStream()) }
        } finally {
            runCatching { origin.close() }
        }
    }

    private fun captureRequest(
        host: String,
        method: String,
        path: String,
        headers: List<Pair<String, String>>,
        body: ByteArray
    ): CapturedSession? {
        val fields = linkedMapOf<String, String>()
        fields.putAll(CaptureParser.parseQuery(path))
        // Some portals send the binding values in custom headers instead of the body.
        headers.forEach { (name, value) ->
            val key = name.lowercase()
            if (key in CAPTURE_HEADER_NAMES && value.isNotBlank()) fields[key] = value
        }
        if (body.isNotEmpty()) {
            val text = String(body, Charsets.UTF_8)
            val contentType = headerValue(headers, "Content-Type").orEmpty().lowercase()
            when {
                contentType.contains("application/x-www-form-urlencoded") ->
                    fields.putAll(CaptureParser.parseForm(text))
                contentType.contains("json") || text.trimStart().startsWith("{") ->
                    fields.putAll(CaptureParser.parseJson(text))
                text.contains('=') && !text.contains('\n') ->
                    fields.putAll(CaptureParser.parseForm(text))
            }
        }
        val cookies = CaptureParser.cookiesFromHeader(headerValue(headers, "Cookie").orEmpty())
        val session = CaptureParser.buildSession(
            site = host,
            url = "https://$host$path",
            fields = fields,
            cookies = cookies,
            userAgent = headerValue(headers, "User-Agent").orEmpty(),
            source = "chrome-vpn"
        )
        return if (shouldCapture(method, path, session)) session else null
    }

    private fun shouldCapture(method: String, path: String, session: CapturedSession): Boolean {
        if (method.equals("POST", ignoreCase = true)) return true
        val p = path.lowercase()
        if (listOf("/login", "/home", "/student", "/mail", "/dashboard", "/logout").any { p.contains(it) }) return true
        if (session.deviceKey.isNotBlank() || session.deviceId.isNotBlank()) return true
        if (session.cookies.any { it.name.equals("mdk", true) || it.name.equals("device_id", true) }) return true
        return false
    }

    private fun emit(
        requestSession: CapturedSession?,
        responseCookies: List<com.example.hackerz24.model.Cookie>,
        host: String
    ) {
        val responseHasBinding = responseCookies.any {
            it.name.equals("mdk", true) || it.name.equals("device_id", true) ||
                it.name.equals("device_key", true) || it.name.equals("met_device_key", true)
        }
        val base = requestSession ?: if (responseHasBinding) {
            CaptureParser.buildSession(
                site = host,
                url = "https://$host/",
                fields = emptyMap(),
                cookies = responseCookies,
                userAgent = "",
                source = "chrome-vpn"
            )
        } else {
            null
        }
        if (base == null) return
        val merged = base.copy(
            cookies = CaptureParser.mergeCookies(base.cookies, responseCookies),
            capturedAtMillis = System.currentTimeMillis()
        )
        onSession(merged)
    }

    private fun openTlsOrigin(host: String, port: Int): SSLSocket {
        val raw = Socket()
        raw.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MS)
        raw.soTimeout = READ_TIMEOUT_MS
        raw.tcpNoDelay = true
        val ssl = SSLContext.getDefault().socketFactory
            .createSocket(raw, host, port, true) as SSLSocket
        ssl.useClientMode = true
        ssl.sslParameters = ssl.sslParameters.apply {
            endpointIdentificationAlgorithm = "HTTPS"
            applicationProtocols = arrayOf("http/1.1")
            serverNames = listOf(SNIHostName(host))
        }
        ssl.startHandshake()
        return ssl
    }

    private fun relayRaw(client: Socket, clientInput: InputStream, host: String, port: Int) {
        val origin = Socket()
        try {
            origin.connect(InetSocketAddress(host, port), CONNECT_TIMEOUT_MS)
            origin.soTimeout = 0
            origin.tcpNoDelay = true
            val elevator = Thread({
                runCatching {
                    copy(clientInput, origin.outputStream)
                    origin.shutdownOutput()
                }
            }, "hz24-relay-up").apply { isDaemon = true; start() }
            runCatching {
                copy(origin.inputStream, client.outputStream)
                client.shutdownOutput()
            }
            runCatching { elevator.join(1_500) }
        } catch (t: Throwable) {
            LogBus.add("proxy", "تعذر تمرير نفق $host:$port — ${t.message}")
        } finally {
            runCatching { origin.close() }
        }
    }

    /** Minimal error page so the browser fails fast instead of hanging. */
    private fun writeBadGateway(output: OutputStream) {
        val body = "Hacker Z24: upstream connection failed".toByteArray(Charsets.UTF_8)
        val head = "HTTP/1.1 502 Bad Gateway\r\n" +
            "Content-Type: text/plain; charset=utf-8\r\n" +
            "Content-Length: ${body.size}\r\n" +
            "Connection: close\r\n\r\n"
        output.write(head.toByteArray(Charsets.ISO_8859_1))
        output.write(body)
        output.flush()
    }

    private fun writeRequest(
        output: OutputStream,
        method: String,
        path: String,
        version: String,
        headers: List<Pair<String, String>>,
        body: ByteArray,
        host: String
    ) {
        val builder = StringBuilder()
        builder.append(method).append(' ').append(path).append(' ').append(version).append("\r\n")
        var hasHost = false
        headers.forEach { (name, value) ->
            val lower = name.lowercase()
            if (lower == "proxy-connection" || lower == "connection" ||
                lower == "transfer-encoding" || lower == "content-length" ||
                lower == "expect"
            ) {
                return@forEach
            }
            if (lower == "host") hasHost = true
            builder.append(name).append(": ").append(value).append("\r\n")
        }
        if (!hasHost) builder.append("Host: ").append(host).append("\r\n")
        if (body.isNotEmpty() || method.equals("POST", true) ||
            method.equals("PUT", true) || method.equals("PATCH", true)
        ) {
            builder.append("Content-Length: ").append(body.size).append("\r\n")
        }
        builder.append("Connection: close\r\n\r\n")
        output.write(builder.toString().toByteArray(Charsets.ISO_8859_1))
        if (body.isNotEmpty()) output.write(body)
        output.flush()
    }

    private fun copyResponseBody(
        responseHead: String,
        headers: List<Pair<String, String>>,
        method: String,
        input: InputStream,
        output: OutputStream
    ) {
        if (method.equals("HEAD", ignoreCase = true)) return
        val status = responseHead.substringBefore("\r\n").split(" ")
            .getOrNull(1)?.toIntOrNull() ?: 200
        if (status == 204 || status == 304 || status == 101) return
        val transferEncoding = headerValue(headers, "Transfer-Encoding").orEmpty().lowercase()
        if (transferEncoding.contains("chunked")) {
            copyChunked(input, output)
            return
        }
        val length = headerValue(headers, "Content-Length")?.toLongOrNull()
        if (length != null) {
            copyN(input, output, length)
        } else {
            copyAll(input, output)
        }
    }

    private fun connectionCloses(
        responseHead: String,
        headers: List<Pair<String, String>>
    ): Boolean {
        if (responseHead.startsWith("HTTP/1.0")) {
            return !headerValue(headers, "Connection").orEmpty().equals("keep-alive", true)
        }
        return headerValue(headers, "Connection").orEmpty().equals("close", true)
    }

    private fun readBody(headers: List<Pair<String, String>>, input: InputStream): ByteArray {
        val transferEncoding = headerValue(headers, "Transfer-Encoding").orEmpty().lowercase()
        if (transferEncoding.contains("chunked")) return readChunked(input)
        val length = headerValue(headers, "Content-Length")?.toLongOrNull() ?: 0L
        if (length <= 0) return ByteArray(0)
        if (length > MAX_BODY) throw IOException("Request body is too large")
        val out = ByteArray(length.toInt())
        readFully(input, out)
        return out
    }

    private fun readChunked(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        while (true) {
            val sizeLine = readLine(input) ?: break
            val size = sizeLine.substringBefore(';').trim().toIntOrNull(16) ?: break
            if (size == 0) {
                while (true) {
                    val trailer = readLine(input) ?: break
                    if (trailer.isEmpty()) break
                }
                break
            }
            if (out.size() + size > MAX_BODY) throw IOException("Chunked body is too large")
            val chunk = ByteArray(size)
            readFully(input, chunk)
            out.write(chunk)
            readLine(input)
        }
        return out.toByteArray()
    }

    private fun copyChunked(input: InputStream, output: OutputStream) {
        while (true) {
            val line = readLine(input) ?: return
            output.write((line + "\r\n").toByteArray(Charsets.ISO_8859_1))
            val size = line.substringBefore(';').trim().toIntOrNull(16) ?: return
            if (size == 0) {
                while (true) {
                    val trailer = readLine(input) ?: return
                    output.write((trailer + "\r\n").toByteArray(Charsets.ISO_8859_1))
                    if (trailer.isEmpty()) return
                }
            }
            copyN(input, output, size.toLong())
            val crlf = ByteArray(2)
            readFully(input, crlf)
            output.write(crlf)
        }
    }

    private fun readHeaderBlock(input: InputStream): String? {
        val out = ByteArrayOutputStream()
        var state = 0
        while (out.size() < MAX_HEADER) {
            val b = input.read()
            if (b < 0) return null
            out.write(b)
            state = when {
                state == 0 && b == '\r'.code -> 1
                state == 1 && b == '\n'.code -> 2
                state == 2 && b == '\r'.code -> 3
                state == 3 && b == '\n'.code -> 4
                b == '\r'.code -> 1
                else -> 0
            }
            if (state == 4) {
                return out.toString(Charsets.ISO_8859_1.name())
            }
        }
        return null
    }

    private fun parseHeaderLines(head: String): List<Pair<String, String>> =
        head.split("\r\n")
            .drop(1)
            .filter { it.isNotBlank() }
            .map { splitHeader(it) }

    private fun splitHeader(line: String): Pair<String, String> {
        val index = line.indexOf(':')
        return if (index <= 0) line to "" else line.substring(0, index).trim() to line.substring(index + 1).trim()
    }

    private fun headerValue(headers: List<Pair<String, String>>, name: String): String? =
        headers.firstOrNull { it.first.equals(name, ignoreCase = true) }?.second

    private fun readLine(input: InputStream): String? {
        val out = ByteArrayOutputStream()
        while (out.size() < 8_192) {
            val b = input.read()
            if (b < 0) return if (out.size() == 0) null else out.toString(Charsets.ISO_8859_1.name())
            if (b == '\n'.code) {
                val value = out.toString(Charsets.ISO_8859_1.name())
                return value.removeSuffix("\r")
            }
            out.write(b)
        }
        return out.toString(Charsets.ISO_8859_1.name())
    }

    private fun readFully(input: InputStream, buffer: ByteArray) {
        var offset = 0
        while (offset < buffer.size) {
            val read = input.read(buffer, offset, buffer.size - offset)
            if (read < 0) throw IOException("Unexpected end of stream")
            offset += read
        }
    }

    private fun copyN(input: InputStream, output: OutputStream, count: Long) {
        var remaining = count
        val buffer = ByteArray(16_384)
        while (remaining > 0) {
            val read = input.read(buffer, 0, minOf(buffer.size.toLong(), remaining).toInt())
            if (read < 0) throw IOException("Unexpected end of stream")
            output.write(buffer, 0, read)
            remaining -= read
        }
        output.flush()
    }

    private fun copyAll(input: InputStream, output: OutputStream) {
        val buffer = ByteArray(16_384)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            output.write(buffer, 0, read)
        }
        output.flush()
    }

    private fun copy(input: InputStream, output: OutputStream) {
        val buffer = ByteArray(16_384)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            output.write(buffer, 0, read)
            output.flush()
        }
    }

    private fun supportedTls(ssl: SSLSocket): Array<String> {
        val supported = ssl.supportedProtocols.toSet()
        val preferred = listOf("TLSv1.3", "TLSv1.2").filter { it in supported }
        return if (preferred.isEmpty()) ssl.supportedProtocols else preferred.toTypedArray()
    }

    private fun peekSni(input: BufferedInputStream): String? {
        input.mark(65_536)
        return try {
            val record = ByteArray(5)
            if (!readFullyOrNull(input, record)) return null
            if ((record[0].toInt() and 0xFF) != 0x16) return null
            val length = ((record[3].toInt() and 0xFF) shl 8) or (record[4].toInt() and 0xFF)
            if (length <= 0 || length > 32_768) return null
            val body = ByteArray(length)
            if (!readFullyOrNull(input, body)) return null
            parseClientHello(body)
        } finally {
            runCatching { input.reset() }
        }
    }

    private fun parseClientHello(body: ByteArray): String? {
        if (body.size < 4 || body[0].toInt() != 1) return null
        var p = 4 + 2 + 32 // handshake header, version, random
        if (p >= body.size) return null
        val sessionLength = body[p].toInt() and 0xFF
        p += 1 + sessionLength
        if (p + 2 > body.size) return null
        val cipherLength = u16(body, p)
        p += 2 + cipherLength
        if (p + 1 > body.size) return null
        val compressionLength = body[p].toInt() and 0xFF
        p += 1 + compressionLength
        if (p + 2 > body.size) return null
        val extensionsLength = u16(body, p)
        p += 2
        val end = minOf(body.size, p + extensionsLength)
        while (p + 4 <= end) {
            val type = u16(body, p)
            val length = u16(body, p + 2)
            p += 4
            if (p + length > body.size) break
            if (type == 0) {
                var q = p
                val listLength = u16(body, q)
                q += 2
                val listEnd = minOf(p + length, q + listLength)
                while (q + 3 <= listEnd) {
                    val nameType = body[q].toInt() and 0xFF
                    val nameLength = u16(body, q + 1)
                    q += 3
                    if (q + nameLength > listEnd) break
                    if (nameType == 0) {
                        return String(body, q, nameLength, Charsets.US_ASCII)
                    }
                    q += nameLength
                }
            }
            p += length
        }
        return null
    }

    private fun u16(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)

    private fun readFullyOrNull(input: InputStream, buffer: ByteArray): Boolean {
        var offset = 0
        while (offset < buffer.size) {
            val read = input.read(buffer, offset, buffer.size - offset)
            if (read < 0) return false
            offset += read
        }
        return true
    }

    private companion object {
        const val MAX_HEADER = 65_536
        const val MAX_BODY = 16 * 1024 * 1024
        const val CONNECT_TIMEOUT_MS = 12_000
        const val READ_TIMEOUT_MS = 30_000
        const val IDLE_TIMEOUT_MS = 45_000
        val CAPTURE_HEADER_NAMES = setOf(
            "mdk", "device_key", "met_device_key", "devicekey",
            "device_id", "deviceid", "met_device_id",
            "device_type", "os_version", "num_id", "password"
        )
    }
}

/** A Socket facade that lets SSLSocket read already-buffered ClientHello bytes. */
private class StreamSocket(
    private val delegate: Socket,
    private val bufferedInput: InputStream
) : Socket() {
    override fun getInputStream(): InputStream = bufferedInput
    override fun getOutputStream(): OutputStream = delegate.getOutputStream()
    override fun getInetAddress(): InetAddress = delegate.inetAddress
    override fun getPort(): Int = delegate.port
    override fun getLocalAddress(): InetAddress = delegate.localAddress
    override fun getLocalPort(): Int = delegate.localPort
    override fun getRemoteSocketAddress(): SocketAddress? = delegate.remoteSocketAddress
    override fun getLocalSocketAddress(): SocketAddress? = delegate.localSocketAddress
    override fun setSoTimeout(timeout: Int) { delegate.soTimeout = timeout }
    override fun getSoTimeout(): Int = delegate.soTimeout
    override fun setTcpNoDelay(on: Boolean) { delegate.tcpNoDelay = on }
    override fun getTcpNoDelay(): Boolean = delegate.tcpNoDelay
    override fun setKeepAlive(on: Boolean) { delegate.keepAlive = on }
    override fun getKeepAlive(): Boolean = delegate.keepAlive
    override fun setReuseAddress(on: Boolean) { delegate.reuseAddress = on }
    override fun getReuseAddress(): Boolean = delegate.reuseAddress
    override fun setReceiveBufferSize(size: Int) { delegate.receiveBufferSize = size }
    override fun getReceiveBufferSize(): Int = delegate.receiveBufferSize
    override fun setSendBufferSize(size: Int) { delegate.sendBufferSize = size }
    override fun getSendBufferSize(): Int = delegate.sendBufferSize
    override fun setSoLinger(on: Boolean, linger: Int) { delegate.setSoLinger(on, linger) }
    override fun getSoLinger(): Int = delegate.soLinger
    override fun isConnected(): Boolean = delegate.isConnected
    override fun isBound(): Boolean = delegate.isBound
    override fun isClosed(): Boolean = delegate.isClosed
    override fun isInputShutdown(): Boolean = delegate.isInputShutdown
    override fun isOutputShutdown(): Boolean = delegate.isOutputShutdown
    override fun shutdownInput() { delegate.shutdownInput() }
    override fun shutdownOutput() { delegate.shutdownOutput() }
    override fun close() { delegate.close() }
    override fun toString(): String = "HZ24Socket(${delegate.remoteSocketAddress})"
}
