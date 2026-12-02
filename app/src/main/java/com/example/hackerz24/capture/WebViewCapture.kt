package com.example.hackerz24.capture

import android.webkit.CookieManager
import android.webkit.WebView
import com.example.hackerz24.model.CapturedSession
import com.example.hackerz24.model.Cookie
import org.json.JSONObject

/** Automatic capture from our own WebView (no manual entry, no clipboard/Smart-Paste). */
object WebViewCapture {
    const val BASE = "https://student.metmans.edu.eg"

    fun capture(webView: WebView, id: String, site: String, onResult: (CapturedSession) -> Unit) {
        val cm = CookieManager.getInstance(); cm.flush()
        val cookieList = splitCookies(cm.getCookie(BASE).orEmpty()); val map = cookieList.associate { it.name to it.value }
        val js = """
            (function(){
              function val(n){var e=document.querySelector('input[name="'+n+'"]');return e?e.value:'';}
              return JSON.stringify({
                met_device_key:(function(){try{return localStorage.getItem('met_device_key')||'';}catch(e){return '';}})(),
                device_key:val('device_key'),device_id:val('device_id')||(document.getElementById('device_id')||{}).value||'',
                device_type:val('device_type'),os_version:val('os_version'),num_id:val('num_id'),user_agent:navigator.userAgent});
            })();
        """.trimIndent()
        webView.evaluateJavascript(js) { raw ->
            val o = runCatching { JSONObject(unwrap(raw)) }.getOrNull()
            val mdk = map["mdk"].orEmpty().ifBlank { o?.optString("met_device_key").orEmpty().ifBlank { o?.optString("device_key").orEmpty() } }
            val devId = map["device_id"].orEmpty().ifBlank { o?.optString("device_id").orEmpty() }
            onResult(CapturedSession(
                id = id, site = site, deviceKey = mdk, deviceId = devId, userAgent = webView.settings.userAgentString ?: "",
                cookies = cookieList, deviceType = o?.optString("device_type").orEmpty(), osVersion = o?.optString("os_version").orEmpty(),
                numId = o?.optString("num_id").orEmpty(), capturedAtMillis = System.currentTimeMillis(), source = "webview"))
        }
    }

    fun splitCookies(s: String): List<Cookie> = s.split(";").map { it.trim() }.filter { it.contains("=") }.map { val i = it.indexOf('='); Cookie(it.substring(0, i).trim(), it.substring(i + 1).trim()) }
    private fun unwrap(raw: String?): String { if (raw == null || raw == "null") return "{}"; var s = raw.trim(); if (s.startsWith("\"") && s.endsWith("\"")) s = s.substring(1, s.length - 1).replace("\\\"", "\"").replace("\\\\", "\\"); return s }
}
