package com.example.hackerz24.core

/**
 * Pure rules for the app lock. Kept free of Android APIs so it can be unit
 * tested on the JVM; the ViewModel supplies timing and device-lock state.
 */
object AppLockPolicy {

    /** 0 means "lock as soon as the app leaves the foreground". */
    const val IMMEDIATE = 0

    /** Seconds the app may stay in the background before locking again. */
    val TIMEOUT_OPTIONS = listOf(0, 30, 60, 300)

    /**
     * True when the app must show its lock screen.
     *
     * @param enabled       user setting
     * @param deviceSecure  a device PIN/pattern/password exists
     * @param alreadyLocked the lock screen is already showing
     * @param backgroundForMillis time spent in the background (0 on first launch)
     * @param timeoutSeconds 0 = immediate, otherwise the grace period
     */
    fun shouldLock(
        enabled: Boolean,
        deviceSecure: Boolean,
        alreadyLocked: Boolean,
        backgroundForMillis: Long,
        timeoutSeconds: Int,
    ): Boolean {
        if (alreadyLocked) return enabled && deviceSecure
        if (!enabled || !deviceSecure) return false
        if (timeoutSeconds <= 0) return true
        if (backgroundForMillis <= 0L) return false
        return backgroundForMillis >= timeoutSeconds * 1_000L
    }

    /** Arabic label for the timeout chip/row. */
    fun timeoutLabel(seconds: Int): String = when (seconds) {
        IMMEDIATE -> "فوري"
        30 -> "٣٠ ثانية"
        60 -> "دقيقة"
        300 -> "٥ دقائق"
        else -> "${seconds} ثانية"
    }
}
