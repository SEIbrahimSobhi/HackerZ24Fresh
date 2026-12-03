package com.example.hackerz24.core

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Debug
import com.example.hackerz24.BuildConfig
import java.io.File
import java.security.MessageDigest

/**
 * Deterrent layer, not a security guarantee: raises the cost of repackaging,
 * casual tampering and runtime inspection. The real boundary is Android's
 * sandbox plus the release signing key (which must never be committed).
 */
object AppIntegrity {

    fun certificateSha256(context: Context): String? = try {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
        }
        val bytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
        } else {
            @Suppress("DEPRECATION")
            info.signatures?.firstOrNull()?.toByteArray()
        }
        bytes?.let { sha256(it) }
    } catch (_: Throwable) {
        null
    }

    /** Returns false only when a pinned hash was compiled in and does not match. */
    fun verifySignature(context: Context): Boolean {
        val expected = BuildConfig.SIGNATURE_SHA256.trim()
        if (expected.isEmpty()) return true
        val actual = certificateSha256(context) ?: return false
        return actual.equals(expected, ignoreCase = true)
    }

    fun isDebuggerAttached(): Boolean =
        Debug.isDebuggerConnected() || Debug.waitingForDebugger()

    fun looksRooted(): Boolean {
        val paths = arrayOf(
            "/system/app/Superuser.apk", "/system/bin/su", "/system/xbin/su",
            "/sbin/su", "/su/bin/su", "/data/local/xbin/su", "/data/local/bin/su",
            "/data/local/su", "/magisk/.core", "/.magisk",
        )
        return paths.any { runCatching { File(it).exists() }.getOrDefault(false) }
    }

    fun looksLikeEmulator(): Boolean {
        val model = Build.MODEL.lowercase()
        val fingerprint = Build.FINGERPRINT.lowercase()
        return model.contains("emulator") || model.contains("sdk") ||
            fingerprint.startsWith("generic") || fingerprint.contains("vbox") ||
            fingerprint.contains("test-keys")
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02X".format(it) }
}
