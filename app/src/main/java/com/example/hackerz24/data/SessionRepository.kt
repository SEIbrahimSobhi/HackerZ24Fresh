package com.example.hackerz24.data

import android.content.Context
import com.example.hackerz24.model.CapturedSession
import com.example.hackerz24.model.Cookie
import org.json.JSONArray
import java.io.File

/** Encrypted local store; nothing leaves device. */
class SessionRepository(context: Context) {
    private val file = File(context.applicationContext.filesDir, "sessions.enc")
    private val crypto = KeystoreCrypto()

    fun load(): List<CapturedSession> = try {
        if (!file.exists()) emptyList() else parse(String(crypto.decrypt(file.readBytes()), Charsets.UTF_8))
    } catch (_: Exception) { emptyList() }

    fun save(list: List<CapturedSession>) = try {
        if (list.isEmpty()) file.delete() else file.writeBytes(crypto.encrypt(toJson(list).toString().toByteArray(Charsets.UTF_8)))
    } catch (_: Exception) {}

    private fun toJson(list: List<CapturedSession>) = JSONArray().also { arr ->
        list.forEach { s -> arr.put(org.json.JSONObject().apply {
            put("id", s.id); put("site", s.site); put("device_key", s.deviceKey); put("mdk", s.deviceKey); put("device_id", s.deviceId)
            put("user_agent", s.userAgent); put("device_type", s.deviceType); put("os_version", s.osVersion)
            put("num_id", s.numId); put("password", s.password); put("captured_at", s.capturedAtMillis); put("source", s.source)
            put("cookies", JSONArray().also { c -> s.cookies.forEach { c.put(org.json.JSONObject().apply { put("name", it.name); put("value", it.value); put("domain", it.domain); put("path", it.path) }) } })
        }) }
    }

    private fun parse(json: String): List<CapturedSession> {
        val arr = JSONArray(json); val out = mutableListOf<CapturedSession>()
        for (i in 0 until arr.length()) { val o = arr.getJSONObject(i); val cookies = mutableListOf<Cookie>()
            o.optJSONArray("cookies")?.let { c -> for (j in 0 until c.length()) { val x = c.getJSONObject(j); cookies.add(Cookie(x.optString("name"), x.optString("value"), x.optString("domain"), x.optString("path", "/"))) } }
            out.add(CapturedSession(o.optString("id"), o.optString("site"), o.optString("device_key", o.optString("mdk")), o.optString("device_id"), o.optString("user_agent"), cookies, o.optString("device_type"), o.optString("os_version"), o.optString("num_id"), o.optString("password"), o.optLong("captured_at"), o.optString("source", "webview"))) }
        return out
    }
}
