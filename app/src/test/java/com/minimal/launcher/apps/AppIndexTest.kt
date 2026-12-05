package com.minimal.launcher.apps

import android.content.ComponentName
import android.os.Parcel
import android.os.UserHandle
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class AppIndexTest {
    private val PL = Locale.forLanguageTag("pl")

    private fun app(label: String) = AppEntry(AppKey(ComponentName("p", label), UserHandle(null as Parcel?)), label, false)

    private fun labels(model: DrawerModel) = model.rows.map {
        when (it) {
            is DrawerRow.Header -> "[${it.letter}]"
            is DrawerRow.App -> it.entry.label
        }
    }

    @Test
    fun `polish letters file under their base letter and sort after it`() {
        val sorted = listOf("Łódź Bus", "Lidl Plus", "Śniadanie", "Spotify", "Mapy").map(::app).sortedWith(appOrder(PL))
        assertEquals(
            listOf("[L]", "Lidl Plus", "Łódź Bus", "[M]", "Mapy", "[S]", "Spotify", "Śniadanie"),
            labels(drawerModel(sorted, "")),
        )
    }

    @Test
    fun `non-letters go to a single hash section first`() {
        val sorted = listOf("Allegro", "4 kafelki", "Żabka", "1Password").map(::app).sortedWith(appOrder(PL))
        val model = drawerModel(sorted, "")
        assertEquals(listOf("[#]", "1Password", "4 kafelki", "[A]", "Allegro", "[Z]", "Żabka"), labels(model))
        assertEquals(mapOf('#' to 0, 'A' to 3, 'Z' to 5), model.letterIndex)
    }

    @Test
    fun `search ignores case and diacritics, prefix matches first, no headers`() {
        val sorted = listOf("Google Maps", "Mapy.cz", "Lódka", "Zalando").map(::app).sortedWith(appOrder(PL))
        assertEquals(listOf("Mapy.cz", "Google Maps"), labels(drawerModel(sorted, "MAP")))
        assertEquals(listOf("Lódka"), labels(drawerModel(sorted, "łod")))
    }
}
