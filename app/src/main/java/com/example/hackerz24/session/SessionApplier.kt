package com.example.hackerz24.session

import android.webkit.CookieManager
import android.webkit.WebView
import com.example.hackerz24.model.CapturedSession

/** Replays a captured session: cookies, UA and (optionally) saved credentials. */
object SessionApplier {

    fun apply(webView: WebView, session: CapturedSession) {
        val manager = CookieManager.getInstance()
        manager.setAcceptCookie(true)
        val base = session.origin

        session.cookies.forEach { cookie ->
            val value = cookie.headerValue()
            // Set on the exact host we navigate to, plus the cookie's own
            // domain when present, so domain-scoped cookies are not dropped.
            manager.setCookie(base, value)
            manager.setCookie("https://student.metmans.edu.eg", value)
            if (cookie.domain.isNotBlank()) {
                val domain = cookie.domain.trim().trimStart('.')
                manager.setCookie("https://$domain", value)
            }
        }
        manager.flush()

        if (session.userAgent.isNotBlank()) {
            webView.settings.userAgentString = session.userAgent
        }

        // Load the portal home directly; /login may not exist on this portal.
        if (webView.url.orEmpty().contains(base.substringAfter("://").substringBefore('/'))) {
            webView.reload()
        } else {
            webView.loadUrl(base)
        }

        if (session.numId.isNotBlank() || session.password.isNotBlank()) {
            webView.postDelayed({
                CredentialInjector.inject(webView, session.numId, session.password)
            }, 1_800)
        }
    }
}
