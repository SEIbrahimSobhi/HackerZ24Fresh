package com.example.hackerz24.model

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionJsonTest {

    private fun session() = CapturedSession(
        id = "s1",
        site = "student.metmans.edu.eg",
        deviceKey = "mdk-abc",
        deviceId = "dev-123",
        userAgent = "Mozilla/5.0",
        cookies = listOf(
            Cookie("mdk", "mdk-abc", domain = ".metmans.edu.eg"),
            Cookie("PHPSESSID", "sess-1", domain = ".metmans.edu.eg"),
        ),
        deviceType = "mobile",
        osVersion = "Android 14",
        numId = "12345678",
        password = "secret-pw",
        capturedAtMillis = 1_700_000_000_000,
        source = "chrome-vpn",
        url = "https://student.metmans.edu.eg/login",
        label = "حسابي — الفصل الأول",
        fields = linkedMapOf(
            "device_id" to "dev-123",
            "ls_device_id" to "dev-123",
            "token" to "tok-1",
            "device_type" to "mobile",
        ),
    )

    @Test
    fun `internal encode decode roundtrip keeps advanced fields`() {
        val decoded = SessionJson.decode(SessionJson.encode(listOf(session()))).single()

        assertEquals("mdk-abc", decoded.deviceKey)
        assertEquals("dev-123", decoded.deviceId)
        assertEquals("Mozilla/5.0", decoded.userAgent)
        assertEquals(2, decoded.cookies.size)
        assertEquals("sess-1", decoded.cookies.first { it.name == "PHPSESSID" }.value)
        assertEquals("12345678", decoded.numId)
        assertEquals("secret-pw", decoded.password)
        assertEquals(1_700_000_000_000, decoded.capturedAtMillis)
        assertEquals("chrome-vpn", decoded.source)
        assertEquals("حسابي — الفصل الأول", decoded.label)
        assertEquals("dev-123", decoded.fields["device_id"])
    }

    @Test
    fun `share encoding keeps the user label`() {
        val shared = JSONObject("{\"items\":${SessionJson.encodeForShare(listOf(session()))}}")
        val label = shared.getJSONArray("items").getJSONObject(0).getString("label")
        assertEquals("حسابي — الفصل الأول", label)
    }

    @Test
    fun `share encoding never leaks device id`() {
        val shared = SessionJson.encodeForShare(listOf(session()))

        assertFalse(shared.contains("\"device_id\""))
        assertFalse(shared.contains("dev-123"))
        assertFalse(shared.contains("ls_device_id"))
        assertTrue(shared.contains("\"device_key\""))
        assertTrue(shared.contains("\"mdk\""))
        assertTrue(shared.contains("mdk-abc"))
    }

    @Test
    fun `share encoding still decodes into a usable session`() {
        val decoded = SessionJson.decode(SessionJson.encodeForShare(listOf(session()))).single()
        assertEquals("mdk-abc", decoded.deviceKey)
        assertEquals(2, decoded.cookies.size)
    }

    @Test
    fun `decode accepts a single object and text around an array`() {
        val single = SessionJson.decode("""{"id":"x","device_key":"one"}""")
        assertEquals("one", single.single().deviceKey)

        val wrapped = SessionJson.decode("""خذ هذه الجلسة: [{"id":"y","mdk":"two"}] وشكرًا""")
        assertEquals("two", wrapped.single().deviceKey)
    }

    @Test
    fun `decode rejects empty and invalid input`() {
        assertTrue(SessionJson.decode("").isEmpty())
        assertTrue(SessionJson.decode("   ").isEmpty())
        assertTrue(SessionJson.decode("not json at all").isEmpty())
    }

    @Test
    fun `device_key wins over mdk alias`() {
        val parsed = SessionJson.fromJson(
            JSONObject().put("device_key", "primary").put("mdk", "alias"),
        )
        assertEquals("primary", parsed.deviceKey)
    }

    @Test
    fun `mdk alias is used when device_key is blank`() {
        val parsed = SessionJson.fromJson(JSONObject().put("device_key", "").put("mdk", "alias"))
        assertEquals("alias", parsed.deviceKey)
    }

    @Test
    fun `blank id is replaced with a random one`() {
        val parsed = SessionJson.fromJson(JSONObject().put("device_key", "k"))
        assertTrue(parsed.id.isNotBlank())
    }

    @Test
    fun `share text without secrets masks credentials and cookies`() {
        val text = SessionJson.shareText(session(), includeSecrets = false)
        val json = JSONObject(text)

        assertTrue(json.getBoolean("masked"))
        assertEquals("", json.getString("password"))
        assertEquals("", json.getString("num_id"))
        assertFalse(text.contains("secret-pw"))
        assertFalse(text.contains("dev-123"))
        assertFalse(text.contains("sess-1"))
        assertEquals("", json.getJSONArray("cookies").getJSONObject(0).getString("value"))
        assertFalse(json.getJSONObject("fields").has("token"))
        assertEquals("mobile", json.getJSONObject("fields").getString("device_type"))
    }

    @Test
    fun `share text with secrets keeps values but still hides device id`() {
        val text = SessionJson.shareText(session(), includeSecrets = true)
        val json = JSONObject(text)

        assertEquals("secret-pw", json.getString("password"))
        assertEquals("12345678", json.getString("num_id"))
        assertTrue(text.contains("sess-1"))
        assertFalse(text.contains("\"device_id\""))
        assertFalse(text.contains("dev-123"))
    }

    @Test
    fun `safe export masks every secret and is marked`() {
        val text = SessionJson.encodeSafe(listOf(session()))
        val json = org.json.JSONArray(text).getJSONObject(0)

        assertTrue(json.getBoolean("masked"))
        assertEquals("", json.getString("password"))
        assertEquals("", json.getString("num_id"))
        assertEquals("", json.getJSONArray("cookies").getJSONObject(0).getString("value"))
        assertFalse(json.getJSONObject("fields").has("token"))
        assertFalse(json.getJSONObject("fields").has("device_id"))
        assertFalse(text.contains("secret-pw"))
        assertFalse(text.contains("sess-1"))
        assertFalse(text.contains("12345678"))
        assertFalse(text.contains("dev-123"))
        assertTrue(SessionJson.isMasked(text))
    }

    @Test
    fun `full export is not mistaken for a safe file`() {
        val full = SessionJson.encodeForShare(listOf(session()))
        assertFalse(SessionJson.isMasked(full))
        assertTrue(full.contains("secret-pw"))
        assertFalse(full.contains("\"device_id\""))
    }

    @Test
    fun `safe export strips url query and unknown fields`() {
        val risky = session().copy(
            url = "https://student.metmans.edu.eg/login?token=abc123#frag",
            fields = linkedMapOf(
                "auth_code" to "zzz",
                "device_type" to "mobile",
                "device_id" to "dev-123",
            ),
        )
        val text = SessionJson.encodeSafe(listOf(risky))

        assertFalse(text.contains("token=abc123"))
        assertFalse(text.contains("auth_code"))
        assertFalse(text.contains("dev-123"))
        assertTrue(text.contains("\"device_type\""))
        assertEquals(
            "https://student.metmans.edu.eg/login",
            org.json.JSONArray(text).getJSONObject(0).getString("url"),
        )
    }

    @Test
    fun `masked detection also works for a single object`() {
        val single = SessionJson.shareText(session(), includeSecrets = false)
        assertTrue(SessionJson.isMasked(single))
        assertFalse(SessionJson.isMasked("""{"device_key":"k"}"""))
    }

    @Test
    fun `single object with nested cookies decodes correctly`() {
        val single = JSONObject()
            .put("device_key", "k1")
            .put("cookies", org.json.JSONArray().put(JSONObject().put("name", "a").put("value", "b")))
        val decoded = SessionJson.decode(single.toString()).single()

        assertEquals("k1", decoded.deviceKey)
        assertEquals(1, decoded.cookies.size)
        assertEquals("b", decoded.cookies.single().value)
    }

    @Test
    fun `raw text keeps secrets and device id for the inspector`() {
        val raw = SessionJson.rawText(session())

        assertTrue(raw.contains("secret-pw"))
        assertTrue(raw.contains("sess-1"))
        assertTrue(raw.contains("dev-123"))
        assertTrue(raw.contains("tok-1"))
        assertTrue(raw.contains("\"device_id\""))
        assertTrue(raw.contains("mdk-abc"))
    }

    @Test
    fun `redacted raw keeps every key but hides secret values`() {
        val redacted = SessionJson.redactedRawText(session())
        val obj = JSONObject(redacted)

        assertFalse(redacted.contains("secret-pw"))
        assertFalse(redacted.contains("12345678"))
        assertFalse(redacted.contains("sess-1"))
        assertFalse(redacted.contains("dev-123"))
        assertFalse(redacted.contains("tok-1"))
        assertTrue(obj.has("device_id"))
        assertTrue(obj.getJSONObject("fields").has("token"))
        assertTrue(obj.getJSONObject("fields").has("ls_device_id"))
        assertEquals("***", obj.getString("password"))
        assertEquals("***", obj.getString("num_id"))
        assertEquals("***", obj.getString("device_id"))
        assertEquals("***", obj.getJSONObject("fields").getString("token"))
        assertEquals("mobile", obj.getJSONObject("fields").getString("device_type"))
        assertEquals("mdk-abc", obj.getString("device_key"))
        assertEquals("***", obj.getJSONArray("cookies").getJSONObject(1).getString("value"))
        assertEquals("PHPSESSID", obj.getJSONArray("cookies").getJSONObject(1).getString("name"))
    }

    @Test
    fun `redacted raw drops url tokens until reveal`() {
        val risky = session().copy(url = "https://student.metmans.edu.eg/login?token=zz9#frag")
        val redacted = SessionJson.redactedRawText(risky)

        assertFalse(redacted.contains("token=zz9"))
        assertFalse(redacted.contains("#frag"))
        assertEquals(
            "https://student.metmans.edu.eg/login",
            JSONObject(redacted).getString("url"),
        )
        // The full inspector keeps the original URL.
        assertTrue(SessionJson.rawText(risky).contains("token=zz9"))
    }
}
