package com.example.hackerz24.data

import android.content.Context

/** Small, non-sensitive UI preferences. Sensitive data lives in encrypted files. */
class AppPrefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("hz24_prefs", Context.MODE_PRIVATE)

    /** false = ordinary Hacker Z24 look; true = pixel-inspired Chrome look. */
    var chromeSkin: Boolean
        get() = sp.getBoolean("chrome_skin", false)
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

    /** Chrome: move the omnibox to the bottom (reachability on tall phones). */
    var bottomOmnibox: Boolean
        get() = sp.getBoolean("bottom_omnibox", false)
        set(value) = sp.edit().putBoolean("bottom_omnibox", value).apply()

    /** Android 12+ Material You palette for the Chrome skin. */
    var dynamicColor: Boolean
        get() = sp.getBoolean("dynamic_color", true)
        set(value) = sp.edit().putBoolean("dynamic_color", value).apply()

    /** Blocks screenshots on screens that show captured values. */
    var secureScreen: Boolean
        get() = sp.getBoolean("secure_screen", true)
        set(value) = sp.edit().putBoolean("secure_screen", value).apply()

    /** Applies a newly captured session to the internal browser without a tap. */
    var autoApplySession: Boolean
        get() = sp.getBoolean("auto_apply", false)
        set(value) = sp.edit().putBoolean("auto_apply", value).apply()
}
