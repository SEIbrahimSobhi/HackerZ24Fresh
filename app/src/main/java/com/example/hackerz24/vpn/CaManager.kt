package com.example.hackerz24.vpn

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.security.KeyChain
import androidx.core.content.FileProvider
import com.example.hackerz24.core.LogBus
import java.io.File

object CaManager {

    /** Returns a human-readable location, or null when saving is not possible. */
    fun saveToDownloads(context: Context, der: ByteArray): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return saveWithShareSheet(context, der, "احفظ الشهادة من ورقة المشاركة")
        }
        return try {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "HackerZ24-CA.crt")
                put(MediaStore.MediaColumns.MIME_TYPE, "application/x-x509-ca-cert")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: return null
            resolver.openOutputStream(uri)?.use { it.write(der) }
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Download/HackerZ24-CA.crt"
        } catch (t: Throwable) {
            LogBus.add("ca", "save: ${t.message}")
            null
        }
    }

    fun installIntent(context: Context, der: ByteArray): Intent =
        KeyChain.createInstallIntent().apply {
            putExtra(KeyChain.EXTRA_CERTIFICATE, der)
            putExtra(KeyChain.EXTRA_NAME, "Hacker Z24 Local CA")
        }

    fun share(context: Context, der: ByteArray) {
        try {
            val uri = writeCacheFile(context, der)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/x-x509-ca-cert"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(send, "مشاركة شهادة Hacker Z24")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (t: Throwable) {
            LogBus.add("ca", "share: ${t.message}")
        }
    }

    private fun saveWithShareSheet(context: Context, der: ByteArray, @Suppress("UNUSED_PARAMETER") note: String): String {
        share(context, der)
        return "تم فتح ورقة المشاركة"
    }

    private fun writeCacheFile(context: Context, der: ByteArray): Uri {
        val dir = File(context.cacheDir, "share").apply { mkdirs() }
        val file = File(dir, "HackerZ24-CA.crt")
        file.writeBytes(der)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }
}
