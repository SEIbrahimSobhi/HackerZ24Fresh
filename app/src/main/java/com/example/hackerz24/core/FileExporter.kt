package com.example.hackerz24.core

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File

/** Writes exports to Download/ or falls back to the share sheet. Never crashes. */
object FileExporter {

    fun save(context: Context, displayName: String, mime: String, bytes: ByteArray): String? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveToMediaStore(context, displayName, mime, bytes)
            } else {
                saveLegacy(context, displayName, mime, bytes)
            }
        } catch (t: Throwable) {
            LogBus.add("export", "save: ${t.javaClass.simpleName}: ${t.message}")
            null
        }
    }

    private fun saveToMediaStore(
        context: Context,
        displayName: String,
        mime: String,
        bytes: ByteArray
    ): String? {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
        resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: return null
        values.clear()
        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        return "Download/$displayName"
    }

    @Suppress("DEPRECATION")
    private fun saveLegacy(
        context: Context,
        displayName: String,
        mime: String,
        bytes: ByteArray
    ): String? {
        val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!dir.exists() && !dir.mkdirs()) {
            share(context, displayName, mime, bytes)
            return "تم فتح المشاركة (تعذر الكتابة إلى التنزيلات)"
        }
        val file = File(dir, displayName)
        return try {
            file.writeBytes(bytes)
            "Download/$displayName"
        } catch (_: Throwable) {
            share(context, displayName, mime, bytes)
            "تم فتح المشاركة"
        }
    }

    fun share(context: Context, displayName: String, mime: String, bytes: ByteArray) {
        try {
            val dir = File(context.cacheDir, "share").apply { mkdirs() }
            val file = File(dir, displayName)
            file.writeBytes(bytes)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val send = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(send, "مشاركة الملف")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (t: Throwable) {
            LogBus.add("export", "share: ${t.message}")
        }
    }
}
