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

    /**
     * Safe export: metadata only. Passwords, cookie values, national IDs and
     * sensitive fields are removed, and every object is marked "masked": true
     * so the importer can refuse it instead of overwriting a real session.
     */
    fun encodeSafe(list: List<CapturedSession>): String =
        JSONArray().also { arr ->
            list.forEach { arr.put(maskedJson(it)) }
        }.toString(2)

    /**
     * Full stored JSON, exactly what a full export contains: device_id and all
     * secrets. Callers must show a warning and get explicit confirmation.
     */
    fun rawText(s: CapturedSession): String =
        toJson(s, includeAdvanced = true).toString(2)

    /**
     * Raw shape with values hidden. Every key stays visible so the user can see
     * what the portal sent, but passwords, cookie values, ids and unknown field
     * values become "***". Non-secret metadata stays readable.
     */
    fun redactedRawText(s: CapturedSession): String {
        val obj = toJson(s, includeAdvanced = true)
        obj.put("password", redact(s.password))
        obj.put("num_id", redact(s.numId))
        obj.put("device_id", redact(s.deviceId))
        // Query strings often carry one-time tokens; the redacted view keeps
        // only the path so a token cannot leak before "reveal".
        obj.put("url", s.url.substringBefore('?').substringBefore('#'))
        obj.put("cookies", JSONArray().also { arr ->
            s.cookies.forEach { c ->
                arr.put(JSONObject().apply {
                    put("name", c.name)
                    put("value", redact(c.value))
                    put("domain", c.domain)
                    put("path", c.path)
                })
            }
        })
        obj.put("fields", JSONObject().also { out ->
            s.fields.forEach { (k, v) ->
                // Allowlist metadata; an unknown key could be a token.
                out.put(k, if (k.lowercase() in SAFE_FIELD_KEYS) v else redact(v))
            }
        })
        return obj.toString(2)
    }

    private fun redact(value: String): String = if (value.isBlank()) "" else "***"

    /** True when the text is a safe (secret-free) export produced by [encodeSafe]. */
    fun isMasked(text: String): Boolean {
        val json = jsonSlice(text)
        if (json.isEmpty()) return false
        return runCatching {
            if (json.startsWith("[")) {
                val arr = JSONArray(json)
                (0 until arr.length()).any {
                    arr.optJSONObject(it)?.optBoolean("masked", false) == true
                }
            } else {
                JSONObject(json).optBoolean("masked", false)
            }
        }.getOrDefault(false)
    }

    /** Accepts an array, a single object, or a full share text containing an array. */
    fun decode(text: String): List<CapturedSession> {
        val json = jsonSlice(text)
        if (json.isEmpty()) return emptyList()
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

    fun shareText(s: CapturedSession, includeSecrets: Boolean): String =
        if (includeSecrets) toJson(s, includeAdvanced = false).toString(2)
        else maskedJson(s).toString(2)

    /**
     * Secret-free copy of a session, used by clipboard sharing and safe export.
     * Cookie names/domains are kept for readability; values are emptied.
     */
    private fun maskedJson(s: CapturedSession): JSONObject {
        val safe = toJson(s, includeAdvanced = false)
        safe.put("masked", true)
        safe.put("password", "")
        safe.put("num_id", "")
        // Query strings often carry one-time tokens; keep only the path.
        safe.put("url", s.url.substringBefore('?').substringBefore('#'))
        safe.put("cookies", JSONArray().also { arr ->
            s.cookies.forEach { c ->
                arr.put(JSONObject().apply {
                    put("name", c.name)
                    put("value", "")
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
                // Allowlist known metadata instead of guessing which field is
                // sensitive: an unknown key could be a token or an auth code.
                if (k.lowercase() !in SAFE_FIELD_KEYS) return@forEach
                obj.put(k, v)
            }
        })
        return safe
    }

    /**
     * Finds the JSON payload inside plain text without being confused by
     * nested arrays/objects (a single session object contains a cookies array).
     */
    private fun jsonSlice(text: String): String {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            val valid = runCatching {
                if (trimmed.startsWith("[")) JSONArray(trimmed) else JSONObject(trimmed)
            }.isSuccess
            if (valid) return trimmed
        }
        val arrayStart = trimmed.indexOf('[')
        val arrayEnd = trimmed.lastIndexOf(']')
        val objectStart = trimmed.indexOf('{')
        val objectEnd = trimmed.lastIndexOf('}')
        val objectFirst = objectStart >= 0 && (arrayStart < 0 || objectStart < arrayStart)
        if (objectFirst && objectEnd > objectStart) {
            val candidate = trimmed.substring(objectStart, objectEnd + 1)
            if (runCatching { JSONObject(candidate) }.isSuccess) return candidate
        }
        if (arrayStart >= 0 && arrayEnd > arrayStart) {
            val candidate = trimmed.substring(arrayStart, arrayEnd + 1)
            if (runCatching { JSONArray(candidate) }.isSuccess) return candidate
        }
        if (!objectFirst && objectStart >= 0 && objectEnd > objectStart) {
            val candidate = trimmed.substring(objectStart, objectEnd + 1)
            if (runCatching { JSONObject(candidate) }.isSuccess) return candidate
        }
        return trimmed
    }

    /** Unstable portal identifiers that are not part of a shared session. */
    private fun isUnstableId(key: String): Boolean =
        key.equals("device_id", true) ||
            key.equals("deviceid", true) ||
            key.equals("met_device_id", true) ||
            key.equals("ls_device_id", true) ||
            key.equals("ss_device_id", true)

    /** Non-secret metadata that is safe to keep in a masked export. */
    private val SAFE_FIELD_KEYS = setOf(
        "device_key",
        "mdk",
        "met_device_key",
        "device_type",
        "os_version",
        "imported_from",
        "source",
    )
}
