package com.example.hackerz24.data

import android.content.Context
import com.example.hackerz24.model.Annotation
import com.example.hackerz24.model.CapturedSession
import com.example.hackerz24.model.SessionJson
import com.example.hackerz24.model.SessionMerger
import org.json.JSONObject
import java.io.File

/**
 * Single encrypted local store shared by the UI and the VPN/proxy service.
 * Nothing is uploaded anywhere.
 */
class SessionRepository private constructor(context: Context) {

    private val file = File(context.filesDir, "sessions.enc")
    private val annotationsFile = File(context.filesDir, "annotations.enc")
    private val crypto = KeystoreCrypto()

    fun load(): List<CapturedSession> = synchronized(LOCK) { loadUnlocked() }

    fun save(list: List<CapturedSession>) = synchronized(LOCK) { saveUnlocked(list) }

    /**
     * Adds a capture, merging it into a recent/related record instead of
     * creating a noisy duplicate for every request.
     */
    fun upsert(session: CapturedSession): List<CapturedSession> = synchronized(LOCK) {
        val list = loadUnlocked()
        val index = SessionMerger.relatedIndex(list, session)
        val merged = if (index >= 0) SessionMerger.merge(list[index], session) else session
        val out = (list.filterIndexed { i, _ -> i != index } + merged)
            .sortedByDescending { it.capturedAtMillis }
        saveUnlocked(out)
        out
    }

    fun delete(id: String): List<CapturedSession> = synchronized(LOCK) {
        val out = loadUnlocked().filterNot { it.id == id }
        saveUnlocked(out)
        val annotations = loadAnnotationsUnlocked()
        annotations.remove(id)
        saveAnnotationsUnlocked(annotations)
        out
    }

    /** Sets or clears the user-visible name of one session. */
    fun rename(id: String, label: String): List<CapturedSession> = synchronized(LOCK) {
        val clean = label.trim()
        val out = loadUnlocked().map { if (it.id == id) it.copy(label = clean) else it }
        saveUnlocked(out)
        out.sortedByDescending { it.capturedAtMillis }
    }

    fun clear(): List<CapturedSession> = synchronized(LOCK) {
        saveUnlocked(emptyList())
        saveAnnotationsUnlocked(emptyMap())
        emptyList()
    }

    fun import(text: String): List<CapturedSession> = synchronized(LOCK) {
        val imported = SessionJson.decode(text)
        if (imported.isEmpty()) return@synchronized loadUnlocked()
        var list = loadUnlocked()
        imported.forEach { incoming ->
            val index = SessionMerger.importIndex(list, incoming)
            list = if (index >= 0) {
                list.filterIndexed { i, _ -> i != index } + SessionMerger.merge(list[index], incoming)
            } else {
                list + incoming
            }
        }
        val out = list.sortedByDescending { it.capturedAtMillis }
        saveUnlocked(out)
        out
    }

    // ---- Optional per-value / per-cookie user input -----------------------

    fun annotations(sessionId: String): Map<String, Annotation> = synchronized(LOCK) {
        loadAnnotationsUnlocked()[sessionId] ?: emptyMap()
    }

    fun setAnnotation(sessionId: String, key: String, annotation: Annotation) = synchronized(LOCK) {
        val root = loadAnnotationsUnlocked()
        val perSession = root[sessionId].orEmpty().toMutableMap()
        if (annotation.isEmpty) perSession.remove(key) else perSession[key] = annotation
        if (perSession.isEmpty()) root.remove(sessionId) else root[sessionId] = perSession
        saveAnnotationsUnlocked(root)
    }

    fun removeSessionAnnotations(sessionId: String) = synchronized(LOCK) {
        val root = loadAnnotationsUnlocked()
        root.remove(sessionId)
        saveAnnotationsUnlocked(root)
    }

    private fun loadAnnotationsUnlocked(): MutableMap<String, Map<String, Annotation>> = try {
        if (!annotationsFile.exists()) mutableMapOf()
        else {
            val json = JSONObject(String(crypto.decrypt(annotationsFile.readBytes()), Charsets.UTF_8))
            val result = linkedMapOf<String, Map<String, Annotation>>()
            json.keys().forEach { sessionId ->
                val inner = json.optJSONObject(sessionId) ?: return@forEach
                val values = linkedMapOf<String, Annotation>()
                inner.keys().forEach { key ->
                    val item = inner.optJSONObject(key) ?: return@forEach
                    values[key] = Annotation(
                        note = item.optString("note"),
                        enabled = item.optBoolean("enabled", true),
                        updatedAtMillis = item.optLong("updated_at", System.currentTimeMillis()),
                    )
                }
                result[sessionId] = values
            }
            result
        }
    } catch (_: Exception) {
        mutableMapOf()
    }

    private fun saveAnnotationsUnlocked(map: Map<String, Map<String, Annotation>>) {
        try {
            if (map.isEmpty()) {
                annotationsFile.delete()
                return
            }
            val root = JSONObject()
            map.forEach { (sessionId, values) ->
                val inner = JSONObject()
                values.forEach { (key, value) ->
                    inner.put(
                        key,
                        JSONObject()
                            .put("note", value.note)
                            .put("enabled", value.enabled)
                            .put("updated_at", value.updatedAtMillis),
                    )
                }
                root.put(sessionId, inner)
            }
            annotationsFile.writeBytes(crypto.encrypt(root.toString().toByteArray(Charsets.UTF_8)))
        } catch (_: Exception) {
            // Never crash because an optional annotation could not be written.
        }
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
