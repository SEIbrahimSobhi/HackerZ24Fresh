package com.example.hackerz24.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLockPolicyTest {

    @Test
    fun `disabled app never locks`() {
        assertFalse(
            AppLockPolicy.shouldLock(false, true, false, 60_000L, 30)
        )
    }

    @Test
    fun `device without a secure lock never locks`() {
        assertFalse(
            AppLockPolicy.shouldLock(true, false, false, 60_000L, 0)
        )
        assertFalse(
            AppLockPolicy.shouldLock(true, false, true, 60_000L, 0)
        )
    }

    @Test
    fun `immediate timeout locks after any background time`() {
        assertTrue(AppLockPolicy.shouldLock(true, true, false, 1L, 0))
        assertTrue(AppLockPolicy.shouldLock(true, true, false, 5_000L, 0))
    }

    @Test
    fun `timeout grants a grace period`() {
        assertFalse(AppLockPolicy.shouldLock(true, true, false, 29_999L, 30))
        assertTrue(AppLockPolicy.shouldLock(true, true, false, 30_000L, 30))
    }

    @Test
    fun `no background time never triggers a timed lock`() {
        assertFalse(AppLockPolicy.shouldLock(true, true, false, 0L, 30))
        assertFalse(AppLockPolicy.shouldLock(true, true, false, 0L, 300))
    }

    @Test
    fun `an already locked app stays locked`() {
        assertTrue(AppLockPolicy.shouldLock(true, true, true, 0L, 300))
    }

    @Test
    fun `timeout labels cover the offered options`() {
        assertEquals("فوري", AppLockPolicy.timeoutLabel(0))
        assertEquals("٣٠ ثانية", AppLockPolicy.timeoutLabel(30))
        assertEquals("دقيقة", AppLockPolicy.timeoutLabel(60))
        assertEquals("٥ دقائق", AppLockPolicy.timeoutLabel(300))
    }
}
