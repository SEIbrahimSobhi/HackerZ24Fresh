package com.example.hackerz24.data

import android.content.Context
import com.example.hackerz24.model.CapturedSession
import com.example.hackerz24.model.Cookie
import com.example.hackerz24.model.SessionJson
import java.io.File

/**
 * Single encrypted local store shared by the UI and the VPN/proxy service.
 * Nothing is uploaded anywhere.
 */
class SessionRepository private constructor(context: Context) {

    private val file = File(context.filesDir, "sessions.enc")
    private val crypto = KeystoreCrypto()

    fun load(): List<CapturedSession> = synchronized(LOCK) { loadUnlocked() }

    fun save(list: List<CapturedSession>) = synchronized(LOCK) { saveUnlocked(list) }

    /**
     * Adds a capture, merging it into a recent/related record instead of
     * creating a noisy duplicate for every request.
     */
    fun upsert(session: CapturedSession): List<CapturedSession> = synchronized(LOCK) {
        val list = loadUnlocked()
        val index = list.indexOfFirst { existing ->
            existing.site.equals(session.site, ignoreCase = true) && (
                (session.deviceKey.isNotBlank() && session.deviceId.isNotBlank() &&
                    existing.deviceKey == session.deviceKey && existing.deviceId == session.deviceId) ||
                    (existing.source == session.source &&
                        kotlin.math.abs(existing.capturedAtMillis - session.capturedAtMillis) < 20_000 &&
                        (session.deviceKey.isBlank() || existing.deviceKey == session.deviceKey))
                )
        }
        val merged = if (index >= 0) merge(list[index], session) else session
        val out = (list.filterIndexed { i, _ -> i != index } + merged)
            .sortedByDescending { it.capturedAtMillis }
        saveUnlocked(out)
        out
    }

    fun delete(id: String): List<CapturedSession> = synchronized(LOCK) {
        val out = loadUnlocked().filterNot { it.id == id }
        saveUnlocked(out)
        out
    }

    fun clear(): List<CapturedSession> = synchronized(LOCK) {
        saveUnlocked(emptyList())
        emptyList()
    }

    fun import(text: String): List<CapturedSession> = synchronized(LOCK) {
        val imported = SessionJson.decode(text)
        if (imported.isEmpty()) return@synchronized loadUnlocked()
        var list = loadUnlocked()
        imported.forEach { incoming ->
            val index = list.indexOfFirst {
                it.site.equals(incoming.site, ignoreCase = true) &&
                    it.deviceKey == incoming.deviceKey && it.deviceId == incoming.deviceId &&
                    (incoming.deviceKey.isNotBlank() || incoming.deviceId.isNotBlank())
            }
            list = if (index >= 0) {
                list.filterIndexed { i, _ -> i != index } + merge(list[index], incoming)
            } else {
                list + incoming
            }
        }
        val out = list.sortedByDescending { it.capturedAtMillis }
        saveUnlocked(out)
        out
    }

    private fun loadUnlocked(): List<CapturedSession> = try {
        if (!file.exists()) emptyList() else SessionJson.decode(
            String(crypto.decrypt(file.readBytes()), Charsets.UTF_8)
        )
    } catch (_: Exception) {
        emptyList()
    }

    private fun saveUnlocked(list: List<CapturedSession>) {
        try {
            if (list.isEmpty()) {
                file.delete()
            } else {
                file.writeBytes(crypto.encrypt(SessionJson.encode(list).toByteArray(Charsets.UTF_8)))
            }
        } catch (_: Exception) {
            // A failed write must never crash the app.
        }
    }

    private fun merge(old: CapturedSession, new: CapturedSession): CapturedSession {
        val cookies = linkedMapOf<String, Cookie>()
        old.cookies.forEach { cookies["${it.name}@${it.domain}"] = it }
        new.cookies.forEach { cookies["${it.name}@${it.domain}"] = it }
        val fields = linkedMapOf<String, String>().apply {
            putAll(old.fields)
            putAll(new.fields)
        }
        return old.copy(
            deviceKey = new.deviceKey.ifBlank { old.deviceKey },
            deviceId = new.deviceId.ifBlank { old.deviceId },
            userAgent = new.userAgent.ifBlank { old.userAgent },
            cookies = cookies.values.toList(),
            deviceType = new.deviceType.ifBlank { old.deviceType },
            osVersion = new.osVersion.ifBlank { old.osVersion },
            numId = new.numId.ifBlank { old.numId },
            password = new.password.ifBlank { old.password },
            capturedAtMillis = maxOf(old.capturedAtMillis, new.capturedAtMillis),
            source = new.source.ifBlank { old.source },
            url = new.url.ifBlank { old.url },
            fields = fields
        )
    }

    companion object {
        private val LOCK = Any()

        @Volatile
        private var instance: SessionRepository? = null

        fun get(context: Context): SessionRepository =
            instance ?: synchronized(this) {
                instance ?: SessionRepository(context.applicationContext).also { instance = it }
            }
    }
}
