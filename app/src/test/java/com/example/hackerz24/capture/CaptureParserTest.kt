package com.example.hackerz24.capture

import com.example.hackerz24.model.Cookie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptureParserTest {

    @Test
    fun `target host accepts portal and its subdomains only`() {
        assertTrue(CaptureParser.isTarget("student.metmans.edu.eg"))
        assertTrue(CaptureParser.isTarget("STUDENT.METMANS.EDU.EG."))
        assertTrue(CaptureParser.isTarget("metmans.edu.eg"))
        assertTrue(CaptureParser.isTarget("portal.metmans.edu.eg"))
        assertFalse(CaptureParser.isTarget("student.metmans.edu.eg.evil.com"))
        assertFalse(CaptureParser.isTarget("evilmetmans.edu.eg"))
        assertFalse(CaptureParser.isTarget("example.com"))
    }

    @Test
    fun `cookie header parsing skips malformed parts`() {
        val cookies = CaptureParser.cookiesFromHeader("a=1; b=2=3; broken; =x; c=")
        assertEquals(listOf("a", "b", "c"), cookies.map { it.name })
        assertEquals(listOf("1", "2=3", ""), cookies.map { it.value })
    }

    @Test
    fun `set-cookie parsing keeps attributes and default path`() {
        val cookies = CaptureParser.cookiesFromSetCookie(
            listOf(
                "mdk=abc; Domain=.metmans.edu.eg; Path=/portal; HttpOnly",
                "plain=1; SameSite=Lax",
            ),
        )
        assertEquals("mdk", cookies[0].name)
        assertEquals("abc", cookies[0].value)
        assertEquals(".metmans.edu.eg", cookies[0].domain)
        assertEquals("/portal", cookies[0].path)
        assertEquals("/", cookies[1].path)
    }

    @Test
    fun `form parsing decodes keys and values`() {
        val form = CaptureParser.parseForm("num_id=123&password=a%20b&flag&x=%D8%B9&plus=a+b")
        assertEquals("123", form["num_id"])
        assertEquals("a b", form["password"])
        assertEquals("", form["flag"])
        assertEquals("ع", form["x"])
        assertEquals("a b", form["plus"])
    }

    @Test
    fun `query parsing ignores fragment and missing query`() {
        assertEquals(
            mapOf("mdk" to "abc", "z" to "1"),
            CaptureParser.parseQuery("https://x/y?mdk=abc&z=1#frag"),
        )
        assertTrue(CaptureParser.parseQuery("https://x/y").isEmpty())
    }

    @Test
    fun `json parsing flattens primitive values`() {
        val json = CaptureParser.parseJson("""{"mdk":"abc","num":5,"ok":true,"nothing":null}""")
        assertEquals("abc", json["mdk"])
        assertEquals("5", json["num"])
        assertEquals("true", json["ok"])
        assertFalse(json.containsKey("nothing"))

        assertTrue(CaptureParser.parseJson("not json").isEmpty())
    }

    @Test
    fun `mdk from cookies wins over form fields`() {
        val built = CaptureParser.buildSession(
            site = "student.metmans.edu.eg",
            url = "https://student.metmans.edu.eg/login",
            fields = mapOf(
                "device_key" to "from-field",
                "device_id" to "dev-1",
                "num_id" to "123",
                "password" to "pw",
            ),
            cookies = listOf(Cookie("mdk", "from-cookie")),
            userAgent = "UA",
            source = "chrome-vpn",
        )

        assertEquals("from-cookie", built.deviceKey)
        assertEquals("dev-1", built.deviceId)
        assertEquals("123", built.numId)
        assertEquals("pw", built.password)
        assertEquals("from-cookie", built.fields["device_key"])
        // device_id stays on the model for diagnostics but not in the field map.
        assertFalse(built.fields.containsKey("device_id"))
        assertTrue(built.isCompleteBinding)
        assertTrue(built.id.isNotBlank())
    }

    @Test
    fun `mdk falls back to localStorage keys`() {
        val built = CaptureParser.buildSession(
            site = "student.metmans.edu.eg",
            url = "",
            fields = mapOf("ls_met_device_key" to "ls-key", "device_id" to "dev-2"),
            cookies = emptyList(),
            userAgent = "",
            source = "webview",
        )
        assertEquals("ls-key", built.deviceKey)
        assertEquals("dev-2", built.deviceId)
        assertFalse(built.fields.containsKey("device_id"))
    }

    @Test
    fun `field lookup is case insensitive and captures metadata`() {
        val built = CaptureParser.buildSession(
            site = "student.metmans.edu.eg",
            url = "",
            fields = mapOf(
                "DEVICE_KEY" to "K",
                "Device_Type" to "mobile",
                "OS_VERSION" to "Android 14",
                "NUM_ID" to "999",
            ),
            cookies = emptyList(),
            userAgent = "UA",
            source = "webview-form",
        )
        assertEquals("K", built.deviceKey)
        assertEquals("mobile", built.deviceType)
        assertEquals("Android 14", built.osVersion)
        assertEquals("999", built.numId)
    }

    @Test
    fun `merge cookies dedupes by name and domain with new value winning`() {
        val merged = CaptureParser.mergeCookies(
            listOf(Cookie("x", "old", domain = ".metmans.edu.eg")),
            listOf(
                Cookie("x", "new", domain = ".metmans.edu.eg"),
                Cookie("y", "other", domain = ".metmans.edu.eg"),
            ),
        )
        assertEquals(2, merged.size)
        assertEquals("new", merged.first { it.name == "x" }.value)
    }
}
