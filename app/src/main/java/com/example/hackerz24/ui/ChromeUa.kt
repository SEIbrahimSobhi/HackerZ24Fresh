package com.example.hackerz24.ui

import android.os.Build

object ChromeUa {
    private const val CHROME_VERSION = "131.0.0.0"

    fun mobile(): String {
        val model = Build.MODEL.replace(";", " ").ifBlank { "Android" }
        return "Mozilla/5.0 (Linux; Android ${Build.VERSION.RELEASE}; $model) " +
            "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/$CHROME_VERSION Mobile Safari/537.36"
    }

    fun desktop(): String =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/$CHROME_VERSION Safari/537.36"
}
