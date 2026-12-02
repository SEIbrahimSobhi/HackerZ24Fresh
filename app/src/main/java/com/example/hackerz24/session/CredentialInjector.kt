package com.example.hackerz24.session

import android.webkit.WebView
import org.json.JSONObject

object CredentialInjector {
    fun inject(webView: WebView, numId: String, password: String) {
        if (numId.isBlank() && password.isBlank()) return
        val n = JSONObject.quote(numId); val p = JSONObject.quote(password)
        val js = """
            (function(){
              var n=document.querySelector('input[name="num_id"]');var p=document.querySelector('input[name="password"]');
              if(n && $n){n.value=$n;n.dispatchEvent(new Event('input',{bubbles:true}));n.dispatchEvent(new Event('change',{bubbles:true}));}
              if(p && $p){p.value=$p;p.dispatchEvent(new Event('input',{bubbles:true}));p.dispatchEvent(new Event('change',{bubbles:true}));}
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }
}
