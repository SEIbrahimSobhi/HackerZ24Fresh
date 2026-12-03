package com.example.hackerz24.ui.sessions

import com.example.hackerz24.model.CapturedSession
import com.example.hackerz24.model.Cookie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionQueryTest {

    private fun session(
        id: String,
        label: String = "",
        deviceKey: String = "",
        numId: String = "",
        source: String = "chrome-vpn",
        site: String = "student.metmans.edu.eg",
        password: String = "",
        cookieValue: String = "",
    ) = CapturedSession(
        id = id,
        site = site,
        label = label,
        deviceKey = deviceKey,
        numId = numId,
        source = source,
        password = password,
        cookies = if (cookieValue.isBlank()) emptyList() else listOf(Cookie("PHPSESSID", cookieValue)),
    )

    private val all = listOf(
        session("1", label = "حسابي — الفصل الأول", deviceKey = "mdk-alpha", numId = "1001"),
        session("2", label = "حساب أخي", deviceKey = "mdk-beta", numId = "2002", source = "webview-form"),
        session("3", deviceKey = "", source = "webview"),
    )

    @Test
    fun `empty query with all filter keeps every session`() {
        assertEquals(all, SessionQuery.apply(all, "", SessionFilter.ALL))
        assertEquals(all, SessionQuery.apply(all, "   ", SessionFilter.ALL))
    }

    @Test
    fun `search matches arabic label case insensitively`() {
        val result = SessionQuery.apply(all, "الفصل", SessionFilter.ALL)
        assertEquals(listOf("1"), result.map { it.id })
    }

    @Test
    fun `search matches mdk national id and site`() {
        assertEquals(listOf("1"), SessionQuery.apply(all, "ALPHA", SessionFilter.ALL).map { it.id })
        assertEquals(listOf("2"), SessionQuery.apply(all, "2002", SessionFilter.ALL).map { it.id })
        assertEquals(3, SessionQuery.apply(all, "metmans", SessionFilter.ALL).size)
    }

    @Test
    fun `filters split by source and mdk presence`() {
        assertEquals(listOf("2", "3"), SessionQuery.apply(all, "", SessionFilter.WEBVIEW).map { it.id })
        assertEquals(listOf("1"), SessionQuery.apply(all, "", SessionFilter.CHROME_VPN).map { it.id })
        assertEquals(listOf("1", "2"), SessionQuery.apply(all, "", SessionFilter.WITH_MDK).map { it.id })
        assertEquals(listOf("3"), SessionQuery.apply(all, "", SessionFilter.WITHOUT_MDK).map { it.id })
    }

    @Test
    fun `query and filter combine`() {
        assertEquals(
            listOf("1"),
            SessionQuery.apply(all, "حساب", SessionFilter.CHROME_VPN).map { it.id },
        )
        assertEquals(
            listOf("2"),
            SessionQuery.apply(all, "حساب", SessionFilter.WEBVIEW).map { it.id },
        )
        assertTrue(SessionQuery.apply(all, "الفصل", SessionFilter.WITHOUT_MDK).isEmpty())
    }

    @Test
    fun `secrets are not searchable`() {
        val items = listOf(
            session("x", label = "عادي", password = "very-secret", cookieValue = "cookie-secret"),
        )
        assertFalse(SessionQuery.matches(items.single(), "very-secret", SessionFilter.ALL))
        assertFalse(SessionQuery.matches(items.single(), "cookie-secret", SessionFilter.ALL))
        assertTrue(SessionQuery.matches(items.single(), "عادي", SessionFilter.ALL))
    }
}
