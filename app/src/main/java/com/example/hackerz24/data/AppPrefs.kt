package com.example.hackerz24.data

import android.content.Context

class AppPrefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("hz24_prefs", Context.MODE_PRIVATE)

    var chromeSkin: Boolean
        get() = sp.getBoolean("chrome_skin", true)
        set(value) = sp.edit().putBoolean("chrome_skin", value).apply()

    /** -1 = follow system, 0 = light, 1 = dark */
    var themeMode: Int
        get() = sp.getInt("theme_mode", -1)
        set(value) = sp.edit().putInt("theme_mode", value).apply()

    var onboardingSeen: Boolean
        get() = sp.getBoolean("onboarding_seen", false)
        set(value) = sp.edit().putBoolean("onboarding_seen", value).apply()

    var lastPort: Int
        get() = sp.getInt("proxy_port", 8888)
        set(value) = sp.edit().putInt("proxy_port", value).apply()
}
