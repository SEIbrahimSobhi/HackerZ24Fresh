package com.example.hackerz24.model

import kotlin.math.abs

/**
 * Pure merge/dedup rules for saved sessions. Extracted from SessionRepository
 * so the capture-noise prevention (one record per mdk) can be unit tested
 * without Android Context or file storage.
 */
object SessionMerger {

    /** How close two captures of the same source must be to merge. */
    const val SAME_SOURCE_WINDOW_MS = 20_000L

    /**
     * Index of the existing record a new capture belongs to, or -1.
     *
     * A matching non-blank mdk always wins (the stable identity). Otherwise
     * two captures from the same source within [SAME_SOURCE_WINDOW_MS] merge,
     * but only while the incoming capture has no different mdk.
     */
    fun relatedIndex(list: List<CapturedSession>, session: CapturedSession): Int =
        list.indexOfFirst { existing ->
            existing.site.equals(session.site, ignoreCase = true) && (
                (session.deviceKey.isNotBlank() && existing.deviceKey == session.deviceKey) ||
                    (existing.source == session.source &&
                        abs(existing.capturedAtMillis - session.capturedAtMillis) <
                        SAME_SOURCE_WINDOW_MS &&
                        (session.deviceKey.isBlank() || existing.deviceKey == session.deviceKey))
                )
        }

    /**
     * Index of the record an imported session should replace, or -1.
     * Imports only merge on the stable mdk; a blank mdk always adds a row.
     */
    fun importIndex(list: List<CapturedSession>, incoming: CapturedSession): Int =
        list.indexOfFirst {
            it.site.equals(incoming.site, ignoreCase = true) &&
                it.deviceKey == incoming.deviceKey &&
                incoming.deviceKey.isNotBlank()
        }

    /**
     * New values win, old values fill gaps. Cookies are deduplicated by
     * name+domain so replay does not receive stale duplicates.
     */
    fun merge(old: CapturedSession, new: CapturedSession): CapturedSession {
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
            label = new.label.ifBlank { old.label },
            fields = fields,
        )
    }
}
