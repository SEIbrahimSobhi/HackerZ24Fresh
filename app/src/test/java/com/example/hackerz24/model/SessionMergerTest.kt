package com.example.hackerz24.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionMergerTest {

    private fun session(
        id: String,
        deviceKey: String = "",
        site: String = "student.metmans.edu.eg",
        source: String = "chrome-vpn",
        capturedAt: Long = 1_000_000,
        cookies: List<Cookie> = emptyList(),
        fields: Map<String, String> = emptyMap(),
    ) = CapturedSession(
        id = id,
        site = site,
        deviceKey = deviceKey,
        source = source,
        capturedAtMillis = capturedAt,
        cookies = cookies,
        fields = fields,
    )

    @Test
    fun `same mdk merges regardless of source or time`() {
        val existing = listOf(session("a", deviceKey = "mdk-1", source = "webview", capturedAt = 1))
        val incoming = session("b", deviceKey = "mdk-1", source = "chrome-vpn", capturedAt = 999_999)
        assertEquals(0, SessionMerger.relatedIndex(existing, incoming))
    }

    @Test
    fun `same source inside the window merges when mdk is blank`() {
        val existing = listOf(session("a", source = "webview-form", capturedAt = 1_000))
        val incoming = session("b", source = "webview-form", capturedAt = 1_000 + 19_999)
        assertEquals(0, SessionMerger.relatedIndex(existing, incoming))
    }

    @Test
    fun `outside the window is a new capture`() {
        val existing = listOf(session("a", source = "webview-form", capturedAt = 1_000))
        val incoming = session(
            "b",
            source = "webview-form",
            capturedAt = 1_000 + SessionMerger.SAME_SOURCE_WINDOW_MS,
        )
        assertEquals(-1, SessionMerger.relatedIndex(existing, incoming))
    }

    @Test
    fun `different source or different non blank mdk stays separate`() {
        val existing = listOf(session("a", source = "webview"))
        assertEquals(
            -1,
            SessionMerger.relatedIndex(existing, session("b", source = "chrome-vpn", capturedAt = 1_000)),
        )
        assertEquals(
            -1,
            SessionMerger.relatedIndex(existing, session("b", deviceKey = "other", capturedAt = 1_000)),
        )
    }

    @Test
    fun `different site never merges`() {
        val existing = listOf(session("a", deviceKey = "mdk-1"))
        assertEquals(
            -1,
            SessionMerger.relatedIndex(existing, session("b", deviceKey = "mdk-1", site = "other.example")),
        )
    }

    @Test
    fun `import matches only on a non blank mdk`() {
        val existing = listOf(session("a", deviceKey = "mdk-1"))
        assertEquals(0, SessionMerger.importIndex(existing, session("b", deviceKey = "mdk-1")))
        assertEquals(-1, SessionMerger.importIndex(existing, session("b", deviceKey = "")))
        assertEquals(-1, SessionMerger.importIndex(existing, session("b", deviceKey = "mdk-2")))
    }

    @Test
    fun `merge lets new values win and keeps old gaps`() {
        val old = session(
            "old",
            deviceKey = "old-key",
            capturedAt = 10,
            cookies = listOf(Cookie("x", "old", domain = ".metmans.edu.eg")),
            fields = mapOf("device_key" to "old-key", "keep" to "old"),
        ).copy(
            userAgent = "old-ua",
            deviceType = "desktop",
            numId = "111",
            password = "old-pw",
            url = "old-url",
        )
        val new = session(
            "new",
            deviceKey = "new-key",
            capturedAt = 20,
            cookies = listOf(
                Cookie("x", "new", domain = ".metmans.edu.eg"),
                Cookie("y", "added", domain = ".metmans.edu.eg"),
            ),
            fields = mapOf("device_key" to "new-key", "extra" to "new"),
        ).copy(
            userAgent = "new-ua",
            numId = "222",
            source = "",
            url = "",
        )

        val merged = SessionMerger.merge(old, new)

        assertEquals("old", merged.id)
        assertEquals("new-key", merged.deviceKey)
        assertEquals("new-ua", merged.userAgent)
        assertEquals("desktop", merged.deviceType) // new blank keeps old
        assertEquals("222", merged.numId)
        assertEquals("old-pw", merged.password) // new blank keeps old
        assertEquals("old-url", merged.url) // new blank keeps old
        assertEquals("chrome-vpn", merged.source) // new blank keeps old
        assertEquals(20, merged.capturedAtMillis)
        assertEquals(2, merged.cookies.size)
        assertEquals("new", merged.cookies.first { it.name == "x" }.value)
        assertEquals("new", merged.fields["extra"])
        assertEquals("old", merged.fields["keep"])
        assertEquals("new-key", merged.fields["device_key"])
    }

    @Test
    fun `merge keeps the user label and newer non blank label wins`() {
        val old = session("old", deviceKey = "k").copy(label = "الاسم القديم")
        assertEquals("الاسم القديم", SessionMerger.merge(old, session("new", deviceKey = "k")).label)
        assertEquals(
            "الاسم الجديد",
            SessionMerger.merge(
                old,
                session("new", deviceKey = "k").copy(label = "الاسم الجديد"),
            ).label,
        )
    }

    @Test
    fun `merge never drops an existing mdk when new one is blank`() {
        val old = session("old", deviceKey = "keep-me")
        val merged = SessionMerger.merge(old, session("new", deviceKey = ""))
        assertEquals("keep-me", merged.deviceKey)
        assertTrue(merged.isCompleteBinding)
    }
}
