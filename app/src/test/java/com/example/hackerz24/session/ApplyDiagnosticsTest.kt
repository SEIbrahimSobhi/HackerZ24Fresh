package com.example.hackerz24.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ApplyDiagnosticsTest {

    @Before
    fun reset() {
        ApplyDiagnostics.clear()
    }

    @Test
    fun `nothing captured at all fails`() {
        assertEquals(
            ApplyOutcome.FAILED,
            ApplyOutcomeRules.outcome(planned = 0, accepted = 0, visible = 0, userAgentApplied = false),
        )
    }

    @Test
    fun `user agent alone counts as applied`() {
        assertEquals(
            ApplyOutcome.APPLIED,
            ApplyOutcomeRules.outcome(planned = 0, accepted = 0, visible = 0, userAgentApplied = true),
        )
    }

    @Test
    fun `all cookies rejected fails`() {
        assertEquals(
            ApplyOutcome.FAILED,
            ApplyOutcomeRules.outcome(planned = 3, accepted = 0, visible = 0, userAgentApplied = true),
        )
    }

    @Test
    fun `hidden HttpOnly cookies do not fail the apply`() {
        assertEquals(
            ApplyOutcome.PARTIAL,
            ApplyOutcomeRules.outcome(planned = 3, accepted = 0, visible = 2, userAgentApplied = true),
        )
    }

    @Test
    fun `some accepted cookies is partial`() {
        assertEquals(
            ApplyOutcome.PARTIAL,
            ApplyOutcomeRules.outcome(planned = 3, accepted = 2, visible = 2, userAgentApplied = true),
        )
    }

    @Test
    fun `all accepted is applied even when fewer are visible`() {
        assertEquals(
            ApplyOutcome.APPLIED,
            ApplyOutcomeRules.outcome(planned = 3, accepted = 3, visible = 1, userAgentApplied = true),
        )
    }

    @Test
    fun `report helpers describe outcome and trigger`() {
        val auto = report(trigger = "auto", outcome = ApplyOutcome.APPLIED)
        assertTrue(auto.isAuto)
        assertTrue(auto.isFullyApplied)
        assertEquals("تم التطبيق", auto.outcomeLabel())

        val manualPartial = report(trigger = "manual", outcome = ApplyOutcome.PARTIAL)
        assertFalse(manualPartial.isAuto)
        assertFalse(manualPartial.isFullyApplied)
        assertEquals("تطبيق جزئي", manualPartial.outcomeLabel())

        assertEquals("فشل التطبيق", report(outcome = ApplyOutcome.FAILED).outcomeLabel())
    }

    @Test
    fun `publish and clear update the shared flow`() {
        val report = report(trigger = "switch", outcome = ApplyOutcome.APPLIED)
        ApplyDiagnostics.publish(report)

        assertSame(report, ApplyDiagnostics.last.value)

        ApplyDiagnostics.clear()
        assertNull(ApplyDiagnostics.last.value)
    }

    private fun report(
        trigger: String = "manual",
        outcome: ApplyOutcome = ApplyOutcome.APPLIED,
    ) = ApplyReport(
        sessionId = "s1",
        deviceKey = "mdk",
        trigger = trigger,
        outcome = outcome,
        cookiesPlanned = 1,
        cookiesAccepted = 1,
        cookiesVisible = 1,
        missingCookies = emptyList(),
        userAgentApplied = true,
        targetUrl = "https://student.metmans.edu.eg",
        navigation = "load",
    )
}
