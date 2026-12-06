package com.minimal.launcher.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BrakeTest {
    @Test
    fun `always-brake ignores usage`() {
        assertTrue(brakeApplies(0, 0L))
    }

    @Test
    fun `allowance lets the app open until today's time reaches it`() {
        assertFalse(brakeApplies(20, 19 * 60_000L))
        assertTrue(brakeApplies(20, 20 * 60_000L))
    }

    @Test
    fun `without usage data a limited app is braked`() {
        assertTrue(brakeApplies(60, null))
    }

    @Test
    fun `legacy bare packages mean always`() {
        assertEquals(mapOf("a" to 0, "b" to 20), decodeBrakes(setOf("a", "b=20")))
    }

    @Test
    fun `encoding round-trips`() {
        val brakes = mapOf("a" to 0, "b" to 60)
        assertEquals(brakes, decodeBrakes(encodeBrakes(brakes)))
    }
}
