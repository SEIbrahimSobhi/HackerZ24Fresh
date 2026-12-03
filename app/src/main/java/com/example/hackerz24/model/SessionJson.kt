package com.example.hackerz24.model

import org.json.JSONArray
import org.json.JSONObject

/** JSON is only used locally: encrypted file, clipboard and explicit user export. */
object SessionJson {

    fun toJson(s: CapturedSession, includeAdvanced: Boolean = true): JSONObject = JSONObject().apply {
        put("id", s.id)
        put("site", s.site)
        put("device_key", s.deviceKey)
        // Backwards-compatible aliases so old exports still import.
        put("mdk", s.deviceKey)
        // device_id is unstable and is not part of a shared session by default.
        if (includeAdvanced) put("device_id", s.deviceId)
        put("user_agent", s.userAgent)
        put("device_type", s.deviceType)
        put("os_version", s.osVersion)
        put("num_id", s.numId)
        put("password", s.password)
        put("captured_at", s.capturedAtMillis)
        put("source", s.source)
        put("url", s.url)
        if (s.label.isNotBlank()) put("label", s.label)
        put("cookies", JSONArray().also { arr ->
            s.cookies.forEach { c ->
                arr.put(JSONObject().apply {
                    put("name", c.name)
                    put("value", c.value)
                    put("domain", c.domain)
                    put("path", c.path)
                })
            }
        })
        put("fields", JSONObject().also { obj ->
            s.fields.forEach { (k, v) ->
                if (includeAdvanced || !isUnstableId(k)) obj.put(k, v)
            }
        })
    }

    fun fromJson(o: JSONObject): CapturedSession {
        val cookies = mutableListOf<Cookie>()
        o.optJSONArray("cookies")?.let { arr ->
            for (i in 0 until arr.length()) {
                val c = arr.optJSONObject(i) ?: continue
                cookies.add(
                    Cookie(
                        name = c.optString("name"),
                        value = c.optString("value"),
                        domain = c.optString("domain"),
                        path = c.optString("path", "/")
                    )
                )
            }
        }
        val fields = linkedMapOf<String, String>()
        o.optJSONObject("fields")?.let { obj ->
            obj.keys().forEach { k -> fields[k] = obj.optString(k) }
        }
        return CapturedSession(
            id = o.optString("id").ifBlank { java.util.UUID.randomUUID().toString() },
            site = o.optString("site", "student.metmans.edu.eg"),
            deviceKey = o.optString("device_key").ifBlank { o.optString("mdk") },
            deviceId = o.optString("device_id"),
            userAgent = o.optString("user_agent"),
            cookies = cookies,
            deviceType = o.optString("device_type"),
            osVersion = o.optString("os_version"),
            numId = o.optString("num_id"),
            password = o.optString("password"),
            capturedAtMillis = o.optLong("captured_at", System.currentTimeMillis()),
            source = o.optString("source", "import"),
            url = o.optString("url"),
            label = o.optString("label"),
            fields = fields
        )
    }

    /** Internal encrypted storage keeps advanced fields for diagnostics. */
    fun encode(list: List<CapturedSession>): String =
        JSONArray().also { arr -> list.forEach { arr.put(toJson(it, includeAdvanced = true)) } }.toString()

    /** Exported/shared files focus on the stable mdk and never include device_id. */
    fun encodeForShare(list: List<CapturedSession>): String =
        JSONArray().also { arr -> list.forEach { arr.put(toJson(it, includeAdvanced = false)) } }.toString()

    /** Accepts an array, a single object, or a full share text containing an array. */
    fun decode(text: String): List<CapturedSession> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()
        val start = trimmed.indexOf('[')
        val end = trimmed.lastIndexOf(']')
        val json = if (start >= 0 && end > start) trimmed.substring(start, end + 1) else trimmed
        return runCatching {
            if (json.startsWith("[")) {
                val arr = JSONArray(json)
                buildList {
                    for (i in 0 until arr.length()) arr.optJSONObject(i)?.let { add(fromJson(it)) }
                }
            } else {
                listOf(fromJson(JSONObject(json)))
            }
        }.getOrDefault(emptyList())
    }

    fun shareText(s: CapturedSession, includeSecrets: Boolean): String {
        val safe = toJson(s, includeAdvanced = false)
        if (!includeSecrets) {
            safe.put("password", "***")
            safe.put("num_id", mask(s.numId))
            safe.put("cookies", JSONArray().also { arr ->
                s.cookies.forEach { c ->
                    arr.put(JSONObject().apply {
                        put("name", c.name)
                        put("value", "***")
                        put("domain", c.domain)
                        put("path", c.path)
                    })
                }
            })
            safe.put("fields", JSONObject().also { obj ->
                s.fields.forEach { (k, v) ->
                    // device_id is unstable and must never reappear in a
                    // shared/exported payload, even in the masked branch.
                    if (isUnstableId(k)) return@forEach
                    val sensitive = listOf("pass", "pwd", "num", "token", "secret", "cookie")
                        .any { k.contains(it, ignoreCase = true) }
                    obj.put(k, if (sensitive) "***" else v)
                }
            })
        }
        return safe.toString(2)
    }

    /** Unstable portal identifiers that are not part of a shared session. */
    private fun isUnstableId(key: String): Boolean =
        key.equals("device_id", true) ||
            key.equals("deviceid", true) ||
            key.equals("met_device_id", true) ||
            key.equals("ls_device_id", true) ||
            key.equals("ss_device_id", true)

    private fun mask(v: String): String = when {
        v.isBlank() -> ""
        v.length <= 4 -> "***"
        else -> v.take(2) + "***" + v.takeLast(2)
    }
}
