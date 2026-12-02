package com.example.hackerz24.session

import android.webkit.WebView
import org.json.JSONObject

/** Fills the saved login fields without submitting the form. */
object CredentialInjector {

    fun inject(webView: WebView, numId: String, password: String) {
        if (numId.isBlank() && password.isBlank()) return
        val n = JSONObject.quote(numId)
        val p = JSONObject.quote(password)
        val js = """
            (function(){
              function setValue(el, value){
                if(!el) return;
                var setter=Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype,'value').set;
                setter.call(el, value);
                el.dispatchEvent(new Event('input',{bubbles:true}));
                el.dispatchEvent(new Event('change',{bubbles:true}));
              }
              var n=document.querySelector('input[name="num_id"],input[name="numId"],input[name="username"]');
              var p=document.querySelector('input[name="password"],input[name="pass"]');
              if(n) setValue(n, $n);
              if(p) setValue(p, $p);
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }
}
