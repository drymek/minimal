package com.minimal.launcher.settings

/*
 * Home grid placement. A cell index is row * columns + column, so stored positions don't depend
 * on how many rows fit on a given screen. Empty cells are simply absent from the map.
 */

fun <K> Map<Int, K>.firstFreeCell(): Int = generateSequence(0) { it + 1 }.first { it !in this }

/** Moves [item] to [to]; if [to] is occupied, the two swap. */
fun <K> Map<Int, K>.moveTo(item: K, to: Int): Map<Int, K> {
    val from = entries.firstOrNull { it.value == item }?.key ?: return this
    if (from == to) return this
    val other = this[to]
    return toMutableMap().apply {
        remove(from)
        put(to, item)
        if (other != null) put(from, other)
    }
}
