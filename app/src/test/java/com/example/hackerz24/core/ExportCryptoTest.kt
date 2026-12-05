package com.example.hackerz24.core

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportCryptoTest {

    private val payload = """
        [{"device_key":"مفتاح-عربي","password":"secret-pw","cookies":[{"name":"a","value":"b"}]}]
    """.trimIndent()
    private val password = "correct-horse".toCharArray()

    @Test
    fun `roundtrip restores the exact payload`() {
        val envelope = ExportCrypto.encrypt(payload, password)

        assertTrue(ExportCrypto.isEncrypted(envelope))
        assertEquals(payload, ExportCrypto.decrypt(envelope, password))
    }

    @Test
    fun `plaintext never appears in the envelope`() {
        val envelope = ExportCrypto.encrypt(payload, password)

        assertFalse(envelope.contains("device_key"))
        assertFalse(envelope.contains("secret-pw"))
        assertFalse(envelope.contains("مفتاح-عربي"))
        assertTrue(envelope.contains(ExportCrypto.FORMAT))
    }

    @Test
    fun `wrong password is rejected`() {
        val envelope = ExportCrypto.encrypt(payload, password)
        assertNull(ExportCrypto.decrypt(envelope, "wrong-password".toCharArray()))
    }

    @Test
    fun `tampered ciphertext is rejected`() {
        val envelope = ExportCrypto.encrypt(payload, password)
        val obj = JSONObject(envelope)
        obj.put("ciphertext", "AAAA")
        assertNull(ExportCrypto.decrypt(obj.toString(), password))
    }

    @Test
    fun `each export uses fresh salt and iv`() {
        val first = ExportCrypto.encrypt(payload, password)
        val second = ExportCrypto.encrypt(payload, password)

        assertNotEquals(first, second)
        assertNotEquals(
            JSONObject(first).getString("salt"),
            JSONObject(second).getString("salt"),
        )
        assertEquals(payload, ExportCrypto.decrypt(first, password))
        assertEquals(payload, ExportCrypto.decrypt(second, password))
    }

    @Test
    fun `short password is refused`() {
        assertThrows(IllegalArgumentException::class.java) {
            ExportCrypto.encrypt(payload, "short".toCharArray())
        }
    }

    @Test
    fun `invalid or plain input is not treated as encrypted`() {
        assertFalse(ExportCrypto.isEncrypted("[]"))
        assertFalse(ExportCrypto.isEncrypted("not json"))
        assertNull(ExportCrypto.decrypt("[]", password))
    }
}
