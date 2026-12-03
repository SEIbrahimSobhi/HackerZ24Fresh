package com.example.hackerz24.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CapturedSessionTest {

    private fun session(
        deviceKey: String = "",
        deviceId: String = "",
        numId: String = "",
        password: String = "",
        site: String = "student.metmans.edu.eg",
        source: String = "webview",
    ) = CapturedSession(
        id = "s1",
        site = site,
        deviceKey = deviceKey,
        deviceId = deviceId,
        numId = numId,
        password = password,
        source = source,
    )

    @Test
    fun `binding is complete only with mdk not device id`() {
        assertTrue(session(deviceKey = "mdk-1").isCompleteBinding)
        assertFalse(session(deviceId = "device-1").isCompleteBinding)
        assertFalse(session().isCompleteBinding)
    }

    @Test
    fun `hasLogin is true for either credential`() {
        assertFalse(session().hasLogin)
        assertTrue(session(numId = "123").hasLogin)
        assertTrue(session(password = "pw").hasLogin)
    }

    @Test
    fun `origin adds https and removes trailing slash`() {
        assertEquals("https://student.metmans.edu.eg", session().origin)
        assertEquals(
            "https://student.metmans.edu.eg",
            session(site = "https://student.metmans.edu.eg/").origin,
        )
        assertEquals(
            "http://student.metmans.edu.eg",
            session(site = "http://student.metmans.edu.eg/").origin,
        )
    }

    @Test
    fun `display title prefers label then mdk then id`() {
        assertEquals("حسابي", session(deviceKey = "mdk-123").copy(label = "حسابي").displayTitle)
        assertEquals("mdk-123", session(deviceKey = "mdk-123").displayTitle)
        assertEquals("جلسة s1", session().displayTitle)
    }

    @Test
    fun `source label maps known sources`() {
        assertEquals("Chrome / VPN", session(source = "chrome-vpn").sourceLabel())
        assertEquals("WebView / نموذج", session(source = "webview-form").sourceLabel())
        assertEquals("WebView", session(source = "webview").sourceLabel())
        assertEquals("WebView", session(source = "import").sourceLabel())
    }

    @Test
    fun `cookie header includes domain and path when present`() {
        assertEquals(
            "mdk=abc; Domain=.metmans.edu.eg; Path=/portal",
            Cookie("mdk", "abc", domain = ".metmans.edu.eg", path = "/portal").headerValue(),
        )
        assertEquals("plain=1; Path=/", Cookie("plain", "1").headerValue())
    }
}
