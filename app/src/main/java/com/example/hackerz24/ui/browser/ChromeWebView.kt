package com.example.hackerz24.ui.browser

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.hackerz24.capture.WebViewCapture
import com.example.hackerz24.core.LogBus
import com.example.hackerz24.model.CapturedSession
import com.example.hackerz24.session.SessionApplier
import com.example.hackerz24.ui.ChromeUa

/**
 * The one and only WebView. Created once, then reused when the user returns
 * from another drawer screen so the login/session is never lost.
 */
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
fun ChromeWebView(
    controller: BrowserController,
    chromeSkin: Boolean,
    onCapture: (CapturedSession) -> Unit,
    onCameraPermissionRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            controller.webView?.let { existing ->
                (existing.parent as? ViewGroup)?.removeView(existing)
                existing
            } ?: buildWebView(context, controller, chromeSkin, onCapture, onCameraPermissionRequest)
                .also { controller.attach(it) }
        },
        update = { view ->
            val desired = if (controller.desktopMode) ChromeUa.desktop() else ChromeUa.mobile()
            if (chromeSkin && view.settings.userAgentString != desired && !controller.desktopMode) {
                // Keep the exact browser identity of the Chrome skin.
                view.settings.userAgentString = desired
            }
        }
    )
}

@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
private fun buildWebView(
    context: Context,
    controller: BrowserController,
    chromeSkin: Boolean,
    onCapture: (CapturedSession) -> Unit,
    onCameraPermissionRequest: () -> Unit
): WebView {
    val webView = WebView(context)
    webView.setBackgroundColor(android.graphics.Color.TRANSPARENT)
    webView.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        databaseEnabled = true
        loadWithOverviewMode = true
        useWideViewPort = true
        builtInZoomControls = false
        displayZoomControls = false
        setSupportZoom(true)
        mediaPlaybackRequiresUserGesture = false
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        cacheMode = WebSettings.LOAD_DEFAULT
        userAgentString =
            if (chromeSkin) ChromeUa.mobile() else WebSettings.getDefaultUserAgent(context)
        allowFileAccess = false
        allowContentAccess = false
        javaScriptCanOpenWindowsAutomatically = false
        setGeolocationEnabled(true)
    }

    CookieManager.getInstance().apply {
        setAcceptCookie(true)
        setAcceptThirdPartyCookies(webView, true)
    }

    webView.addJavascriptInterface(
        Bridge(context, webView, controller, onCapture),
        "HZ24Bridge"
    )

    webView.webViewClient = object : WebViewClient() {
        override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
            controller.onStarted(url)
        }

        override fun onPageFinished(view: WebView, url: String?) {
            controller.onFinished(url, view.title)
            if (url.isNullOrBlank() || !isTarget(url)) return
            runCatching {
                WebViewCapture.installHooks(view)
                view.evaluateJavascript(
                    "(function(){window.addEventListener('scroll',function(){" +
                        "HZ24Bridge.onScroll(window.scrollY||document.documentElement.scrollTop||0);" +
                        "},{passive:true});})()",
                    null,
                )
                WebViewCapture.capture(view, BrowserController.HOST) { onCapture(it) }
            }.onFailure { LogBus.add("webview", "capture: ${it.message}") }
        }

        override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
            controller.onNavigationChanged()
        }

        override fun shouldOverrideUrlLoading(
            view: WebView,
            request: WebResourceRequest
        ): Boolean {
            val uri = request.url
            val scheme = uri.scheme.orEmpty().lowercase()
            if (scheme == "http" || scheme == "https") return false
            return try {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                true
            } catch (_: Throwable) {
                true
            }
        }

        override fun onReceivedSslError(
            view: WebView,
            handler: SslErrorHandler,
            error: SslError
        ) {
            // Never silently bypass TLS errors: the portal has a valid public cert.
            LogBus.add("webview", "TLS: ${error.primaryError} ${error.url}")
            handler.cancel()
        }
    }

    webView.webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(view: WebView, newProgress: Int) {
            controller.onProgress(newProgress)
        }

        override fun onPermissionRequest(request: PermissionRequest) {
            val wantsCamera = request.resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE)
            if (!wantsCamera) {
                request.deny()
                return
            }
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                request.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE))
            } else {
                controller.holdPermission(request)
                onCameraPermissionRequest()
            }
        }

        override fun onShowFileChooser(
            webView: WebView?,
            filePathCallback: android.webkit.ValueCallback<Array<Uri>>?,
            fileChooserParams: FileChooserParams?
        ): Boolean = false
    }

    controller.pendingSession?.let { session ->
        SessionApplier.apply(webView, session, controller.pendingSessionTrigger)
        controller.pendingSession = null
    }
    webView.loadUrl(controller.url.ifBlank { BrowserController.START_URL })
    return webView
}

private fun isTarget(url: String): Boolean =
    runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("")
        .endsWith(BrowserController.HOST, ignoreCase = true)

private class Bridge(
    private val context: Context,
    private val webView: WebView,
    private val controller: BrowserController,
    private val onCapture: (CapturedSession) -> Unit
) {
    @JavascriptInterface
    fun onScroll(y: Double) {
        controller.onScroll(y.toFloat())
    }

    @JavascriptInterface
    fun deliver(json: String, url: String) {
        webView.post {
            runCatching {
                WebViewCapture.captureFromBridge(
                    webView = webView,
                    site = BrowserController.HOST,
                    json = json,
                    url = url,
                    onResult = onCapture
                )
            }.onFailure {
                LogBus.add("webview", "bridge: ${it.javaClass.simpleName}: ${it.message}")
            }
        }
    }
}

/** Kept for future file upload support; WebView handles camera via getUserMedia. */
@Suppress("unused")
private fun Context.canUseCamera(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
