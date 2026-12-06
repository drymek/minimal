package com.minimal.launcher.settings

/*
 * The brake: a pause screen before a chosen app opens. Each braked package has a daily allowance in
 * minutes; the brake kicks in once today's screen time reaches it. 0 = brake every launch.
 */

/** Allowances offered in the menu, in minutes. */
val BrakeAllowances = listOf(0, 10, 20, 30, 60, 90, 120)

/** Whether a launch is braked. Without usage data ([todayMs] = null) a limited app is braked: fail closed. */
fun brakeApplies(allowanceMin: Int, todayMs: Long?): Boolean =
    allowanceMin <= 0 || todayMs == null || todayMs >= allowanceMin * 60_000L

// Stored as "package=minutes". Builds before allowances stored a bare package, which meant "always".
fun decodeBrakes(raw: Set<String>): Map<String, Int> =
    raw.associate { it.substringBefore('=') to (it.substringAfter('=', "").toIntOrNull() ?: 0) }

fun encodeBrakes(brakes: Map<String, Int>): Set<String> =
    brakes.entries.mapTo(mutableSetOf()) { (pkg, minutes) -> "$pkg=$minutes" }
