package com.example.hackerz24.capture

import com.example.hackerz24.model.CapturedSession
import com.example.hackerz24.model.Cookie
import org.json.JSONObject
import java.net.URLDecoder
import java.util.UUID

/** Parsing helpers shared by the WebView capture and the local MITM proxy. */
object CaptureParser {

    const val TARGET_HOST = "student.metmans.edu.eg"

    private val DEVICE_KEY_KEYS = listOf("mdk", "device_key", "met_device_key", "devicekey")
    private val DEVICE_ID_KEYS = listOf("device_id", "deviceid", "met_device_id")
    private val NUM_ID_KEYS = listOf("num_id", "numid", "username", "user", "national_id")
    private val PASSWORD_KEYS = listOf("password", "pass", "pwd")
    private val DEVICE_TYPE_KEYS = listOf("device_type", "devicetype")
    private val OS_VERSION_KEYS = listOf("os_version", "osversion")

    fun isTarget(host: String): Boolean {
        val h = host.lowercase().trim('.')
        return h == TARGET_HOST || h == "metmans.edu.eg" || h.endsWith(".metmans.edu.eg")
    }

    fun cookiesFromHeader(header: String): List<Cookie> {
        if (header.isBlank()) return emptyList()
        return header.split(';').mapNotNull { part ->
            val trimmed = part.trim()
            val index = trimmed.indexOf('=')
            if (index <= 0) null
            else Cookie(trimmed.substring(0, index).trim(), trimmed.substring(index + 1).trim())
        }
    }

    fun cookiesFromSetCookie(lines: List<String>): List<Cookie> = lines.mapNotNull { line ->
        val parts = line.split(';')
        val first = parts.firstOrNull()?.trim().orEmpty()
        val index = first.indexOf('=')
        if (index <= 0) null
        else Cookie(
            name = first.substring(0, index).trim(),
            value = first.substring(index + 1).trim(),
            domain = attribute(parts, "Domain"),
            path = attribute(parts, "Path").ifBlank { "/" }
        )
    }

    private fun attribute(parts: List<String>, name: String): String =
        parts.drop(1).firstOrNull {
            it.trim().substringBefore('=').trim().equals(name, ignoreCase = true)
        }?.substringAfter('=', "").orEmpty().trim()

    fun parseForm(body: String): Map<String, String> {
        if (body.isBlank()) return emptyMap()
        val out = linkedMapOf<String, String>()
        body.split('&').forEach { pair ->
            if (pair.isBlank()) return@forEach
            val index = pair.indexOf('=')
            val rawKey = if (index >= 0) pair.substring(0, index) else pair
            val rawValue = if (index >= 0) pair.substring(index + 1) else ""
            val key = decode(rawKey)
            if (key.isNotBlank()) out[key] = decode(rawValue)
        }
        return out
    }

    fun parseQuery(url: String): Map<String, String> {
        val query = url.substringAfter('?', "").substringBefore('#')
        return parseForm(query)
    }

    fun parseJson(body: String): Map<String, String> {
        val obj = runCatching { JSONObject(body) }.getOrNull() ?: return emptyMap()
        val out = linkedMapOf<String, String>()
        obj.keys().forEach { key ->
            val value = obj.opt(key)
            if (value != null && value != JSONObject.NULL) {
                out[key] = value.toString()
            }
        }
        return out
    }

    fun buildSession(
        site: String,
        url: String,
        fields: Map<String, String>,
        cookies: List<Cookie>,
        userAgent: String,
        source: String
    ): CapturedSession {
        val lowerFields = linkedMapOf<String, String>()
        fields.forEach { (k, v) -> lowerFields[k.lowercase()] = v }
        val cookieMap = linkedMapOf<String, String>()
        cookies.forEach { cookieMap[it.name] = it.value }

        fun fromFields(vararg keys: String): String =
            keys.firstNotNullOfOrNull { lowerFields[it]?.takeIf { v -> v.isNotBlank() } }.orEmpty()

        fun fromCookies(vararg keys: String): String =
            keys.firstNotNullOfOrNull { cookieMap[it]?.takeIf { v -> v.isNotBlank() } }.orEmpty()

        val deviceKey = fromCookies("mdk", "device_key", "met_device_key")
            .ifBlank { fromFields(*DEVICE_KEY_KEYS.toTypedArray()) }
            .ifBlank { fromFields("ls_met_device_key", "ls_device_key", "ls_mdk", "ss_met_device_key") }

        val deviceId = fromCookies("device_id")
            .ifBlank { fromFields(*DEVICE_ID_KEYS.toTypedArray()) }
            .ifBlank { fromFields("ls_device_id", "ss_device_id") }

        val numId = fromFields(*NUM_ID_KEYS.toTypedArray())
        val password = fromFields(*PASSWORD_KEYS.toTypedArray())

        // Keep device_id out of the displayed/exported field map. It is still
        // kept on the model for internal diagnostics only; mdk is the identity.
        val mergedFields = linkedMapOf<String, String>().apply {
            fields.forEach { (k, v) ->
                val isUnstableId = k.equals("device_id", true) ||
                    k.equals("deviceid", true) || k.equals("met_device_id", true) ||
                    k.equals("ls_device_id", true) || k.equals("ss_device_id", true)
                if (!isUnstableId) put(k, v)
            }
            if (deviceKey.isNotBlank()) put("device_key", deviceKey)
        }

        return CapturedSession(
            id = UUID.randomUUID().toString(),
            site = site,
            deviceKey = deviceKey,
            deviceId = deviceId,
            userAgent = userAgent,
            cookies = cookies,
            deviceType = fromFields(*DEVICE_TYPE_KEYS.toTypedArray()),
            osVersion = fromFields(*OS_VERSION_KEYS.toTypedArray()),
            numId = numId,
            password = password,
            capturedAtMillis = System.currentTimeMillis(),
            source = source,
            url = url,
            fields = mergedFields
        )
    }

    fun mergeCookies(a: List<Cookie>, b: List<Cookie>): List<Cookie> {
        val map = linkedMapOf<String, Cookie>()
        a.forEach { map["${it.name}@${it.domain}"] = it }
        b.forEach { map["${it.name}@${it.domain}"] = it }
        return map.values.toList()
    }

    private fun decode(value: String): String =
        runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)
}
