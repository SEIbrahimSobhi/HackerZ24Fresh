package com.example.hackerz24.model

/**
 * Everything the target portal uses to recognise a "device" or a logged-in browser.
 *
 * mdk / device_key / met_device_key  -> the device-binding token
 * device_id                          -> the portal's device identifier
 * cookies                            -> session + binding cookies
 * userAgent                          -> exact UA seen by the server
 * numId / password                   -> optional, sensitive login values
 *
 * The data is only ever written to an AES-GCM encrypted file inside this app.
 */
data class CapturedSession(
    val id: String,
    val site: String,
    val deviceKey: String = "",
    val deviceId: String = "",
    val userAgent: String = "",
    val cookies: List<Cookie> = emptyList(),
    val deviceType: String = "",
    val osVersion: String = "",
    val numId: String = "",
    val password: String = "",
    val capturedAtMillis: Long = System.currentTimeMillis(),
    val source: String = "webview",
    val url: String = "",
    /** Optional user-chosen name, kept local and carried in exports. */
    val label: String = "",
    val fields: Map<String, String> = emptyMap()
) {
    /**
     * mdk (device_key / met_device_key) is the only stable binding identity.
     * device_id is intentionally ignored: it changes between contexts.
     */
    val isCompleteBinding: Boolean
        get() = deviceKey.isNotBlank()

    val hasLogin: Boolean
        get() = numId.isNotBlank() || password.isNotBlank()

    val origin: String
        get() = if (site.startsWith("http")) site.trimEnd('/') else "https://${site.trimEnd('/')}"

    /** What the session list shows first: user label, then mdk prefix, then id. */
    val displayTitle: String
        get() = label.ifBlank {
            deviceKey.take(14).ifBlank { "جلسة ${id.take(6)}" }
        }

    fun sourceLabel(): String = when (source) {
        "chrome-vpn" -> "Chrome / VPN"
        "webview-form" -> "WebView / نموذج"
        else -> "WebView"
    }
}

data class Cookie(
    val name: String,
    val value: String,
    val domain: String = "",
    val path: String = "/"
) {
    fun headerValue(): String = buildString {
        append(name).append('=').append(value)
        if (domain.isNotBlank()) append("; Domain=").append(domain)
        if (path.isNotBlank()) append("; Path=").append(path)
    }
}
