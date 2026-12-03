package com.example.hackerz24.ui.sessions

import com.example.hackerz24.model.CapturedSession

/** Which subsets of saved sessions the list can show. */
enum class SessionFilter {
    ALL,
    CHROME_VPN,
    WEBVIEW,
    WITH_MDK,
    WITHOUT_MDK,
}

/**
 * Pure search/filter rules for the sessions list, kept out of Compose so they
 * can be unit tested. Only non-secret identifiers are searchable: cookie values
 * and the saved password are intentionally excluded.
 */
object SessionQuery {

    fun apply(
        sessions: List<CapturedSession>,
        query: String,
        filter: SessionFilter,
    ): List<CapturedSession> = sessions.filter { matches(it, query, filter) }

    fun matches(
        session: CapturedSession,
        query: String,
        filter: SessionFilter,
    ): Boolean {
        if (!matchesFilter(session, filter)) return false
        val needle = query.trim()
        if (needle.isEmpty()) return true
        return searchable(session).any { it.contains(needle, ignoreCase = true) }
    }

    fun matchesFilter(session: CapturedSession, filter: SessionFilter): Boolean =
        when (filter) {
            SessionFilter.ALL -> true
            SessionFilter.CHROME_VPN -> session.source == "chrome-vpn"
            SessionFilter.WEBVIEW -> session.source.startsWith("webview")
            SessionFilter.WITH_MDK -> session.deviceKey.isNotBlank()
            SessionFilter.WITHOUT_MDK -> session.deviceKey.isBlank()
        }

    private fun searchable(session: CapturedSession): List<String> = buildList {
        add(session.label)
        add(session.displayTitle)
        add(session.deviceKey)
        add(session.deviceId)
        add(session.numId)
        add(session.site)
        add(session.url)
        add(session.deviceType)
        add(session.osVersion)
        add(session.id)
        add(session.sourceLabel())
        addAll(session.fields.values)
    }
}
