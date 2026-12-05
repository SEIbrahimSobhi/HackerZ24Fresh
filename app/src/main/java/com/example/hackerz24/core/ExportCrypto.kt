package com.example.hackerz24.core

import org.json.JSONObject
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-based envelope for exported session files.
 *
 * The file stays ordinary JSON so it can be detected before parsing:
 * { format, version, kdf, iterations, salt, iv, ciphertext }.
 * Content is AES-256-GCM; the key comes from PBKDF2-HMAC-SHA256.
 *
 * Nothing here touches Android APIs, so it runs in JVM unit tests as-is.
 */
object ExportCrypto {

    const val FORMAT = "hz24-encrypted"
    const val MIN_PASSWORD_LENGTH = 8

    private const val VERSION = 1
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    /** True when [text] is one of our encrypted export envelopes. */
    fun isEncrypted(text: String): Boolean = runCatching {
        val obj = JSONObject(text.trim())
        obj.optString("format") == FORMAT
    }.getOrDefault(false)

    /**
     * Encrypts [plaintext] with [password]. Throws IllegalArgumentException when
     * the password is shorter than [MIN_PASSWORD_LENGTH].
     */
    fun encrypt(plaintext: String, password: CharArray): String {
        require(password.size >= MIN_PASSWORD_LENGTH) {
            "كلمة المرور يجب أن تكون $MIN_PASSWORD_LENGTH أحرف على الأقل"
        }
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val key = deriveKey(password, salt, ITERATIONS)
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.ENCRYPT_MODE,
                SecretKeySpec(key, "AES"),
                GCMParameterSpec(TAG_BITS, iv),
            )
            val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            return JSONObject()
                .put("format", FORMAT)
                .put("version", VERSION)
                .put("kdf", "PBKDF2WithHmacSHA256")
                .put("iterations", ITERATIONS)
                .put("salt", encode(salt))
                .put("iv", encode(iv))
                .put("ciphertext", encode(ciphertext))
                .toString(2)
        } finally {
            key.fill(0)
        }
    }

    /**
     * Decrypts an envelope, or returns null for a wrong password, a damaged
     * file, or a payload that is not one of our envelopes.
     */
    fun decrypt(text: String, password: CharArray): String? = try {
        val obj = JSONObject(text.trim())
        if (obj.optString("format") != FORMAT) {
            null
        } else {
            val salt = decode(obj.getString("salt"))
            val iv = decode(obj.getString("iv"))
            val ciphertext = decode(obj.getString("ciphertext"))
            val iterations = obj.optInt("iterations", ITERATIONS)
            val key = deriveKey(password, salt, iterations)
            try {
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    SecretKeySpec(key, "AES"),
                    GCMParameterSpec(TAG_BITS, iv),
                )
                String(cipher.doFinal(ciphertext), Charsets.UTF_8)
            } finally {
                key.fill(0)
            }
        }
    } catch (_: Throwable) {
        // Wrong password (AEAD tag mismatch) and malformed input both land here.
        null
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, KEY_BITS)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun encode(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)

    private fun decode(value: String): ByteArray = Base64.getDecoder().decode(value)
}
