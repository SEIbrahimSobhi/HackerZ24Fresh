package com.example.hackerz24.core

import com.example.hackerz24.capture.CaptureParser
import com.example.hackerz24.model.CapturedSession
import com.example.hackerz24.model.Cookie
import com.example.hackerz24.model.SessionJson

/**
 * Accepts files received from Android (ACTION_VIEW / ACTION_SEND) or pasted text.
 * Supported formats: this app's JSON export, Set-Cookie lines, Netscape
 * cookies.txt and simple `name=value` / `name: value` lines.
 */
object ImportParser {

    fun parse(text: String, displayName: String = ""): List<CapturedSession> {
        val jsonSessions = runCatching { SessionJson.decode(text) }.getOrDefault(emptyList())
        if (jsonSessions.isNotEmpty()) return jsonSessions

        val cookies = linkedMapOf<String, Cookie>()
        val fields = linkedMapOf<String, String>()
        var userAgent = ""

        text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .forEach { line ->
                when {
                    line.startsWith("Set-Cookie:", ignoreCase = true) -> {
                        CaptureParser.cookiesFromSetCookie(
                            listOf(line.removePrefix("Set-Cookie:").trim())
                        ).forEach { cookies["${it.name}@${it.domain}"] = it }
                    }

                    line.contains('\t') && line.count { it == '\t' } >= 6 -> {
                        // Netscape cookies.txt: domain  flag  path  secure  expiry  name  value
                        val p = line.removePrefix("#HttpOnly_").split('\t')
                        if (p.size >= 7) {
                            val name = p[5].trim()
                            if (name.isNotEmpty()) {
                                cookies["$name@${p[0]}"] = Cookie(
                                    name = name,
                                    value = p[6].trim(),
                                    domain = p[0].trim().removePrefix("."),
                                    path = p[2].trim().ifBlank { "/" },
                                )
                            }
                        }
                    }

                    line.startsWith("User-Agent:", ignoreCase = true) ->
                        userAgent = line.substringAfter(':').trim()

                    line.startsWith("#") -> Unit

                    else -> {
                        val (key, value) = split(line) ?: return@forEach
                        if (key.equals("user_agent", true)) userAgent = value
                        else fields[key] = value
                    }
                }
            }

        if (fields.isEmpty() && cookies.isEmpty() && userAgent.isEmpty()) return emptyList()
        return listOf(
            CaptureParser.buildSession(
                site = CaptureParser.TARGET_HOST,
                url = fields["url"]?.takeIf { it.startsWith("http") } ?: "",
                fields = fields,
                cookies = cookies.values.toList(),
                userAgent = userAgent,
                source = "file-import",
            ).copy(
                // A friendly hint when the file name carries information.
                fields = fields + mapOf("imported_from" to displayName.ifBlank { "file" })
            )
        )
    }

    private fun split(line: String): Pair<String, String>? {
        val i = line.indexOf('=')
        if (i > 0) return line.substring(0, i).trim() to line.substring(i + 1).trim()
        val c = line.indexOf(':')
        if (c > 0) return line.substring(0, c).trim() to line.substring(c + 1).trim()
        return null
    }
}
