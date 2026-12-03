package com.example.hackerz24.ui.browser

import android.graphics.Bitmap
import android.graphics.Canvas
import android.webkit.PermissionRequest
import android.webkit.WebView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.hackerz24.model.CapturedSession
import com.example.hackerz24.session.SessionApplier

/**
 * Owns the single WebView instance so tabs/session survive switching screens.
 * All UI-facing values are Compose state; the WebView itself is not.
 */
class BrowserController {

    var webView: WebView? = null
    var pendingSession: CapturedSession? = null
    var pendingSessionTrigger: String = "manual"
    private var pendingPermission: PermissionRequest? = null

    var url by mutableStateOf(START_URL)
        private set
    var title by mutableStateOf("")
        private set
    var progress by mutableFloatStateOf(0f)
        private set
    var loading by mutableStateOf(false)
        private set
    var canGoBack by mutableStateOf(false)
        private set
    var canGoForward by mutableStateOf(false)
        private set
    var desktopMode by mutableStateOf(false)
        private set

    /** Page scroll used to collapse the Chrome omnibox on scroll. */
    var scrollY by mutableFloatStateOf(0f)
        private set

    /** New Tab Page is rendered by Compose; the WebView stays parked. */
    var isNewTab by mutableStateOf(false)
        private set

    /** Live thumbnail for the Chrome tab grid. */
    var thumbnail by mutableStateOf<Bitmap?>(null)
        private set

    fun attach(view: WebView) {
        webView = view
        syncNavigation()
    }

    fun onStarted(value: String?) {
        value?.let { url = it }
        loading = true
        progress = 0.05f
    }

    fun onProgress(value: Int) {
        progress = (value.coerceIn(0, 100)) / 100f
        loading = value < 100
    }

    fun onFinished(value: String?, pageTitle: String?) {
        value?.let { url = it }
        pageTitle?.let { title = it }
        loading = false
        progress = 1f
        syncNavigation()
    }

    fun onNavigationChanged() = syncNavigation()

    private fun syncNavigation() {
        val view = webView ?: return
        canGoBack = runCatching { view.canGoBack() }.getOrDefault(false)
        canGoForward = runCatching { view.canGoForward() }.getOrDefault(false)
    }

    fun goBack() {
        val view = webView ?: return
        if (view.canGoBack()) view.goBack()
    }

    fun goForward() {
        val view = webView ?: return
        if (view.canGoForward()) view.goForward()
    }

    fun reload() {
        webView?.reload()
    }

    fun stop() {
        webView?.stopLoading()
        loading = false
    }

    fun onScroll(value: Float) {
        scrollY = value.coerceAtLeast(0f)
    }

    fun load(raw: String) {
        val value = raw.trim()
        if (value.equals("about:blank", ignoreCase = true)) {
            isNewTab = true
            url = "about:blank"
            webView?.loadUrl("about:blank")
            return
        }
        val normalized = normalize(value)
        isNewTab = false
        url = normalized
        webView?.loadUrl(normalized)
    }

    fun home() = load(START_URL)

    fun newTab() = load("about:blank")

    fun captureThumbnail(): Bitmap? {
        val view = webView ?: return null
        val width = view.width.coerceAtLeast(1)
        val height = view.height.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
        runCatching {
            view.draw(Canvas(bitmap))
            thumbnail = bitmap
        }
        return thumbnail
    }

    fun setDesktop(enabled: Boolean) {
        desktopMode = enabled
        webView?.let { view ->
            view.settings.userAgentString = if (enabled) {
                com.example.hackerz24.ui.ChromeUa.desktop()
            } else {
                com.example.hackerz24.ui.ChromeUa.mobile()
            }
            view.reload()
        }
    }

    fun applySession(session: CapturedSession, trigger: String = "manual") {
        val view = webView
        if (view == null) {
            pendingSession = session
            pendingSessionTrigger = trigger
        } else {
            SessionApplier.apply(view, session, trigger)
        }
    }

    fun holdPermission(request: PermissionRequest) {
        pendingPermission = request
    }

    fun grantPendingCamera() {
        val request = pendingPermission ?: return
        pendingPermission = null
        runCatching { request.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE)) }
    }

    fun denyPendingCamera() {
        val request = pendingPermission ?: return
        pendingPermission = null
        runCatching { request.deny() }
    }

    fun destroy() {
        runCatching { webView?.stopLoading() }
        runCatching { webView?.destroy() }
        webView = null
        pendingPermission = null
    }

    companion object {
        const val START_URL = "https://student.metmans.edu.eg"
        const val HOST = "student.metmans.edu.eg"

        fun normalize(raw: String): String {
            val value = raw.trim()
            if (value.isEmpty()) return START_URL
            if (value.startsWith("http://") || value.startsWith("https://")) return value
            if (value.contains(' ') || !value.contains('.')) {
                return "https://www.google.com/search?q=" + java.net.URLEncoder.encode(value, "UTF-8")
            }
            return "https://$value"
        }
    }
}
