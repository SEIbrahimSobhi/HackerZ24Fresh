package com.example.hackerz24.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** How well a captured session could be replayed into the internal browser. */
enum class ApplyOutcome {
    /** Cookies/UA reached the WebView cookie store. */
    APPLIED,

    /** The session was replayed but part of it could not be confirmed. */
    PARTIAL,

    /** Nothing useful could be replayed (no cookies, no UA, or all rejected). */
    FAILED
}

/**
 * Result of one SessionApplier run. It exists so the user can see *why* a
 * session did not behave as expected instead of guessing.
 */
data class ApplyReport(
    val sessionId: String,
    val deviceKey: String,
    /** "auto" when the capture itself triggered the apply, otherwise manual/switch. */
    val trigger: String,
    val outcome: ApplyOutcome,
    val cookiesPlanned: Int,
    val cookiesAccepted: Int,
    val cookiesVisible: Int,
    val missingCookies: List<String>,
    val userAgentApplied: Boolean,
    val targetUrl: String,
    val navigation: String,
    val atMillis: Long = System.currentTimeMillis(),
    val notes: List<String> = emptyList()
) {
    val isAuto: Boolean get() = trigger == "auto"

    val isFullyApplied: Boolean get() = outcome == ApplyOutcome.APPLIED

    fun outcomeLabel(): String = when (outcome) {
        ApplyOutcome.APPLIED -> "تم التطبيق"
        ApplyOutcome.PARTIAL -> "تطبيق جزئي"
        ApplyOutcome.FAILED -> "فشل التطبيق"
    }
}

/**
 * Last apply report, shared between the browser layer and the UI.
 * SessionApplier publishes; HackerZ24ViewModel mirrors it into its Ui state.
 */
object ApplyDiagnostics {
    private val _last = MutableStateFlow<ApplyReport?>(null)
    val last: StateFlow<ApplyReport?> = _last.asStateFlow()

    fun publish(report: ApplyReport) {
        _last.value = report
    }

    fun clear() {
        _last.value = null
    }
}
