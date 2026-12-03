package com.example.hackerz24.session

import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebView
import com.example.hackerz24.core.LogBus
import com.example.hackerz24.model.CapturedSession
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger

/**
 * Replays a captured session: cookies, UA and (optionally) saved credentials.
 *
 * Every run publishes an [ApplyReport] so the UI can explain why a session did
 * or did not take effect. Cookie acceptance is confirmed through CookieManager
 * callbacks; HttpOnly cookies never show up in getCookie(), so they are treated
 * as a normal, non-error case.
 */
object SessionApplier {

    private const val TARGET = "https://student.metmans.edu.eg"

    fun apply(webView: WebView, session: CapturedSession, trigger: String = "manual") {
        val manager = CookieManager.getInstance()
        manager.setAcceptCookie(true)
        // The portal occasionally loads frames/redirects on related hosts.
        runCatching { manager.setAcceptThirdPartyCookies(webView, true) }

        val base = session.origin
        val host = runCatching { Uri.parse(base).host.orEmpty() }.getOrDefault("")
        val notes = mutableListOf<String>()
        val acceptedFlags = session.cookies.map { AtomicBoolean(false) }
        val plannedCalls = session.cookies.sumOf { cookie ->
            val urls = linkedSetOf(base, TARGET)
            if (cookie.domain.isNotBlank()) {
                urls += "https://${cookie.domain.trim().trimStart('.')}"
            }
            urls.size
        }
        val remaining = AtomicInteger(plannedCalls)
        val started = AtomicBoolean(false)
        val published = AtomicBoolean(false)

        var userAgentApplied = session.userAgent.isNotBlank()
        var navigation = "load"

        fun publish() {
            if (!published.compareAndSet(false, true)) return
            manager.flush()

            val planned = session.cookies.size
            val accepted = acceptedFlags.count { it.get() }
            val visibleNames = runCatching {
                parseCookieNames(manager.getCookie(base).orEmpty())
            }.getOrDefault(emptySet())

            if (planned == 0 && !userAgentApplied) {
                notes += "الجلسة لا تحتوي كوكيز ولا User-Agent — لا يوجد ما يُطبَّق."
            }
            if (planned > 0 && accepted == 0 && visibleNames.isEmpty()) {
                notes += "لم يقبل المتصفح أي كوكي. تأكد أن الجلسة تحتوي كوكيز صالحة، " +
                    "وأن النظام لم يمنع الكوكيز لهذا التطبيق."
            } else if (planned > 0 && accepted in 1 until planned) {
                notes += "قُبل $accepted من $planned كوكي. بعض الكوكيز لنطاقات أخرى قد لا تعمل داخل هذه البوابة."
            } else if (accepted > visibleNames.size) {
                notes += "بعض الكوكيز محمية (HttpOnly) ولا تظهر في الفحص — وهذا طبيعي."
            }
            if (!userAgentApplied) {
                notes += "لم تُطبَّق بصمة User-Agent لأن الجلسة لا تحتوي عليها."
            }

            val missing = if (accepted == planned) {
                emptyList()
            } else {
                session.cookies.map { it.name }
                    .filter { it.isNotBlank() && it !in visibleNames }
                    .distinct()
                    .take(6)
            }

            val outcome = when {
                planned == 0 && !userAgentApplied -> ApplyOutcome.FAILED
                planned > 0 && accepted == 0 && visibleNames.isEmpty() -> ApplyOutcome.FAILED
                planned > 0 && accepted < planned -> ApplyOutcome.PARTIAL
                else -> ApplyOutcome.APPLIED
            }

            val report = ApplyReport(
                sessionId = session.id,
                deviceKey = session.deviceKey,
                trigger = trigger,
                outcome = outcome,
                cookiesPlanned = planned,
                cookiesAccepted = accepted,
                cookiesVisible = visibleNames.size,
                missingCookies = missing,
                userAgentApplied = userAgentApplied,
                targetUrl = base,
                navigation = navigation,
                notes = notes,
            )
            ApplyDiagnostics.publish(report)
            LogBus.add(
                "session",
                "تطبيق ${session.deviceKey.take(10).ifBlank { "بدون mdk" }}: " +
                    "${report.outcomeLabel()} · كوكيز $accepted/$planned · ظاهرة ${visibleNames.size} · $navigation"
            )
            notes.forEach { LogBus.add("session", it) }
        }

        session.cookies.forEachIndexed { index, cookie ->
            val value = cookie.headerValue()
            val urls = linkedSetOf(base, TARGET)
            if (cookie.domain.isNotBlank()) {
                val domain = cookie.domain.trim().trimStart('.')
                urls += "https://$domain"
                if (host.isNotBlank() && !domainMatches(domain, host)) {
                    notes += "كوكي ${cookie.name}: نطاقه ${cookie.domain} لا يطابق $host."
                }
            }
            val accepted = acceptedFlags[index]
            urls.forEach { url ->
                runCatching {
                    manager.setCookie(url, value) { ok ->
                        if (ok) accepted.set(true)
                        if (remaining.decrementAndGet() == 0 && started.get()) publish()
                    }
                }.onFailure {
                    notes += "تعذر حفظ كوكي ${cookie.name}: ${it.message}"
                    if (remaining.decrementAndGet() == 0 && started.get()) publish()
                }
            }
        }
        manager.flush()

        userAgentApplied = session.userAgent.isNotBlank()
        if (userAgentApplied) {
            runCatching { webView.settings.userAgentString = session.userAgent }
        }

        val currentHost = runCatching {
            Uri.parse(webView.url.orEmpty()).host.orEmpty()
        }.getOrDefault("")
        navigation = if (currentHost.endsWith("student.metmans.edu.eg", ignoreCase = true)) {
            webView.reload()
            "reload"
        } else {
            webView.loadUrl(base)
            "load"
        }

        if (session.numId.isNotBlank() || session.password.isNotBlank()) {
            webView.postDelayed({
                CredentialInjector.inject(webView, session.numId, session.password)
            }, 1_800)
        }

        // Normally all cookie callbacks fire on the main looper within a few
        // milliseconds. This fallback guarantees a report even if they do not.
        started.set(true)
        if (remaining.get() == 0) {
            publish()
        } else {
            webView.postDelayed({ publish() }, 1_500L)
        }
    }

    private fun domainMatches(cookieDomain: String, host: String): Boolean {
        val domain = cookieDomain.trim().trimStart('.')
        return domain.isBlank() || host == domain || host.endsWith(".$domain")
    }

    private fun parseCookieNames(header: String): Set<String> =
        header.split(';').mapNotNull { part ->
            val name = part.trim().substringBefore('=').trim()
            name.takeIf { it.isNotBlank() }
        }.toSet()
}
