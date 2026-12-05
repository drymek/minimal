package com.minimal.launcher.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeGridTest {
    @Test
    fun `move to an empty cell leaves a gap behind`() {
        assertEquals(mapOf(1 to "b", 17 to "a"), mapOf(0 to "a", 1 to "b").moveTo("a", 17))
    }

    @Test
    fun `move onto an occupied cell swaps`() {
        assertEquals(mapOf(0 to "b", 5 to "a"), mapOf(0 to "a", 5 to "b").moveTo("a", 5))
    }

    @Test
    fun `moving an unknown item or to its own cell changes nothing`() {
        val grid = mapOf(0 to "a")
        assertEquals(grid, grid.moveTo("x", 3))
        assertEquals(grid, grid.moveTo("a", 0))
    }

    @Test
    fun `first free cell fills gaps before appending`() {
        assertEquals(1, mapOf(0 to "a", 2 to "b").firstFreeCell())
        assertEquals(0, emptyMap<Int, String>().firstFreeCell())
    }
}
