package com.example.hackerz24.model

data class CapturedSession(
    val id: String,
    val site: String,
    val deviceKey: String,        // mdk / device_key / met_device_key
    val deviceId: String,         // device_id
    val userAgent: String,
    val cookies: List<Cookie>,
    val deviceType: String = "",
    val osVersion: String = "",
    val numId: String = "",       // SENSITIVE
    val password: String = "",    // SENSITIVE
    val capturedAtMillis: Long,
    val source: String = "webview"
) { val isCompleteBinding get() = deviceKey.isNotBlank() && deviceId.isNotBlank() }

data class Cookie(val name: String, val value: String, val domain: String = "", val path: String = "/")
