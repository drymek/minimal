package com.minimal.launcher.usage

import com.minimal.launcher.usage.EventKind.Paused
import com.minimal.launcher.usage.EventKind.Resumed
import com.minimal.launcher.usage.EventKind.ScreenOff
import com.minimal.launcher.usage.EventKind.ServiceStart
import com.minimal.launcher.usage.EventKind.ServiceStop
import org.junit.Assert.assertEquals
import org.junit.Test

class UsageCalcTest {
    private fun ev(pkg: String, kind: EventKind, t: Long, c: String = "Main") = UsageEvent(pkg, c, kind, t)

    @Test
    fun `resumed to paused is screen time`() {
        val usage = usageFrom(listOf(ev("a", Resumed, 100), ev("a", Paused, 400)), start = 0, end = 1000)
        assertEquals(Usage(300, 0), usage["a"])
    }

    @Test
    fun `overlapping activities of one app count once`() {
        val usage = usageFrom(
            listOf(ev("a", Resumed, 100, "A"), ev("a", Resumed, 200, "B"), ev("a", Paused, 250, "A"), ev("a", Paused, 500, "B")),
            start = 0, end = 1000,
        )
        assertEquals(400L, usage["a"]?.foregroundMs)
    }

    @Test
    fun `open at window start or end is clipped to the window`() {
        val usage = usageFrom(listOf(ev("a", Paused, 300), ev("b", Resumed, 900)), start = 0, end = 1000)
        assertEquals(300L, usage["a"]?.foregroundMs)
        assertEquals(100L, usage["b"]?.foregroundMs)
    }

    @Test
    fun `screen off ends screen time but not foreground services`() {
        val usage = usageFrom(
            listOf(ev("music", Resumed, 0), ev("music", ServiceStart, 0, "Svc"), ev("android", ScreenOff, 100), ev("music", ServiceStop, 700, "Svc")),
            start = 0, end = 1000,
        )
        assertEquals(Usage(100, 700), usage["music"])
    }

    @Test
    fun `durations read like a phone`() {
        assertEquals("<1 min", formatDuration(59_000))
        assertEquals("42 min", formatDuration(42 * 60_000L))
        assertEquals("2 h 5 min", formatDuration(125 * 60_000L))
    }
}
