package com.example.hackerz24.session

import android.webkit.CookieManager
import android.webkit.WebView
import com.example.hackerz24.model.CapturedSession

/** Replays a captured session: cookies, UA and (optionally) saved credentials. */
object SessionApplier {

    fun apply(webView: WebView, session: CapturedSession) {
        val manager = CookieManager.getInstance()
        val base = session.origin
        session.cookies.forEach { cookie ->
            val value = cookie.headerValue()
            manager.setCookie(base, value)
            manager.setCookie("https://student.metmans.edu.eg", value)
        }
        manager.flush()

        if (session.userAgent.isNotBlank()) {
            webView.settings.userAgentString = session.userAgent
        }

        val target = if (webView.url.orEmpty().contains(session.site)) {
            webView.reload()
        } else {
            webView.loadUrl("$base/login")
        }
        target

        if (session.numId.isNotBlank() || session.password.isNotBlank()) {
            webView.postDelayed({
                CredentialInjector.inject(webView, session.numId, session.password)
            }, 1_800)
        }
    }
}
