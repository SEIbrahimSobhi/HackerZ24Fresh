package com.example.hackerz24.data

import android.content.Context

/** Small, non-sensitive UI preferences. Sensitive data lives in encrypted files. */
class AppPrefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("hz24_prefs", Context.MODE_PRIVATE)

    /**
     * true = Chrome-prompt inspired shell (default, all features enabled).
     * false = ordinary Hacker Z24 look. The user can switch at any time.
     */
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

    /** Chrome: move the omnibox to the bottom (reachability on tall phones). */
    var bottomOmnibox: Boolean
        get() = sp.getBoolean("bottom_omnibox", true)
        set(value) = sp.edit().putBoolean("bottom_omnibox", value).apply()

    /** Android 12+ Material You palette for the Chrome skin. */
    var dynamicColor: Boolean
        get() = sp.getBoolean("dynamic_color", true)
        set(value) = sp.edit().putBoolean("dynamic_color", value).apply()

    /**
     * Screenshot blocking is OFF by default: the user explicitly wants to take
     * normal screenshots. Turning it on is an opt-in for sensitive screens.
     */
    var secureScreen: Boolean
        get() = sp.getBoolean("secure_screen", false)
        set(value) = sp.edit().putBoolean("secure_screen", value).apply()

    /** Applies a newly captured session to the internal browser without a tap. */
    var autoApplySession: Boolean
        get() = sp.getBoolean("auto_apply", true)
        set(value) = sp.edit().putBoolean("auto_apply", value).apply()

    /** Stops VPN after the first successful mdk capture (user-requested flow). */
    var autoStopVpn: Boolean
        get() = sp.getBoolean("auto_stop_vpn", true)
        set(value) = sp.edit().putBoolean("auto_stop_vpn", value).apply()

    /**
     * Advanced/debug fields such as the unstable device_id are hidden by
     * default. mdk is the only identity shown in the normal UI.
     */
    var showAdvanced: Boolean
        get() = sp.getBoolean("show_advanced", false)
        set(value) = sp.edit().putBoolean("show_advanced", value).apply()

    /** Ask before replacing the currently applied session with another one. */
    var confirmSessionSwitch: Boolean
        get() = sp.getBoolean("confirm_session_switch", true)
        set(value) = sp.edit().putBoolean("confirm_session_switch", value).apply()

    /** Show a short warning before sharing a file that contains session secrets. */
    var warnBeforeShare: Boolean
        get() = sp.getBoolean("warn_before_share", true)
        set(value) = sp.edit().putBoolean("warn_before_share", value).apply()

    /**
     * Locks the app behind the device's own PIN/pattern/password (which also
     * offers fingerprint). Enabled by default, but only effective when the
     * device actually has a secure lock screen.
     */
    var appLock: Boolean
        get() = sp.getBoolean("app_lock", true)
        set(value) = sp.edit().putBoolean("app_lock", value).apply()

    /** Grace period after leaving the app before the lock appears again. */
    var lockTimeoutSeconds: Int
        get() = sp.getInt("lock_timeout_seconds", 30)
        set(value) = sp.edit().putInt("lock_timeout_seconds", value).apply()
}
