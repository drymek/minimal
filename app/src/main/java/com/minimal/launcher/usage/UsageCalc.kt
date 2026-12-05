package com.minimal.launcher.usage

import java.time.LocalDate
import java.time.ZoneId

enum class EventKind { Resumed, Paused, ServiceStart, ServiceStop, ScreenOff }

data class UsageEvent(val pkg: String, val component: String, val kind: EventKind, val time: Long)

/**
 * [foregroundMs]: time on screen. [serviceMs]: time running a foreground service (music, navigation,
 * sync with a notification) — the only background time Android exposes to non-system apps.
 */
data class Usage(val foregroundMs: Long, val serviceMs: Long)

/** Sums usage per package from raw usage events in the window [start, end]. */
fun usageFrom(events: List<UsageEvent>, start: Long, end: Long): Map<String, Usage> {
    val screen = Intervals(start)
    val service = Intervals(start)
    for (e in events.sortedBy { it.time }) {
        when (e.kind) {
            EventKind.Resumed -> screen.open(e.pkg, e.component, e.time)
            EventKind.Paused -> screen.close(e.pkg, e.component, e.time)
            EventKind.ServiceStart -> service.open(e.pkg, e.component, e.time)
            EventKind.ServiceStop -> service.close(e.pkg, e.component, e.time)
            EventKind.ScreenOff -> screen.closeAll(e.time)
        }
    }
    screen.closeAll(end)
    service.closeAll(end)
    return (screen.totals.keys + service.totals.keys).associateWith {
        Usage(screen.totals[it] ?: 0L, service.totals[it] ?: 0L)
    }
}

/** Per package, the time during which at least one of its components is open (overlaps count once). */
private class Intervals(private val windowStart: Long) {
    val totals = mutableMapOf<String, Long>()
    private val open = mutableMapOf<String, MutableSet<String>>()
    private val since = mutableMapOf<String, Long>()
    private val seen = mutableSetOf<Pair<String, String>>()

    fun open(pkg: String, component: String, t: Long) {
        seen += pkg to component
        val components = open.getOrPut(pkg) { mutableSetOf() }
        if (components.isEmpty()) since[pkg] = t
        components += component
    }

    fun close(pkg: String, component: String, t: Long) {
        val components = open[pkg]
        if (components == null || component !in components) {
            // First event is a close: it was already open when the window started.
            if ((pkg to component) !in seen && components.isNullOrEmpty()) add(pkg, t - windowStart)
            seen += pkg to component
            return
        }
        components -= component
        if (components.isEmpty()) add(pkg, t - since.remove(pkg)!!)
    }

    fun closeAll(t: Long) {
        for ((pkg, components) in open) {
            if (components.isNotEmpty()) add(pkg, t - since.getValue(pkg))
            components.clear()
        }
        since.clear()
    }

    private fun add(pkg: String, ms: Long) {
        if (ms > 0) totals[pkg] = (totals[pkg] ?: 0L) + ms
    }
}

/** Local midnight [daysAgo] days ago, in epoch millis. */
fun startOfDay(daysAgo: Long): Long =
    LocalDate.now().minusDays(daysAgo).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

fun formatDuration(ms: Long): String {
    val minutes = ms / 60_000
    return when {
        minutes < 1 -> "<1 min"
        minutes < 60 -> "$minutes min"
        else -> "${minutes / 60} h ${minutes % 60} min"
    }
}
