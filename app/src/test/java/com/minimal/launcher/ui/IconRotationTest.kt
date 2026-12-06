package com.minimal.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IconRotationTest {
    @Test
    fun `phone turned clockwise turns icons counter-clockwise`() {
        assertEquals(-90f, iconAngleFor(90))
        assertEquals(90f, iconAngleFor(270))
    }

    @Test
    fun `upright readings on both sides of zero keep icons upright`() {
        assertEquals(0f, iconAngleFor(10))
        assertEquals(0f, iconAngleFor(350))
    }

    @Test
    fun `diagonal and upside-down readings keep the current angle`() {
        assertNull(iconAngleFor(45))
        assertNull(iconAngleFor(180))
    }
}
