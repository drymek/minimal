package com.minimal.launcher.apps

import java.text.Collator
import java.text.Normalizer
import java.util.Locale

private val MARKS = Regex("\\p{M}+")

/** Lowercase, diacritics stripped ("Łódź" -> "lodz"), so "lodz" finds it and it files under L. */
fun searchKey(label: String): String =
    Normalizer.normalize(label.trim(), Normalizer.Form.NFD)
        .replace(MARKS, "")
        .replace('ł', 'l')
        .replace('Ł', 'L')
        .lowercase(Locale.ROOT)

fun letterOf(searchKey: String): Char =
    searchKey.firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'

/** '#' first, then by letter, then [locale] collation within a letter — keeps each letter section contiguous. */
fun appOrder(locale: Locale): Comparator<AppEntry> = Collator.getInstance(locale).let { collator ->
    compareBy<AppEntry> { if (it.letter == '#') 0 else 1 }
        .thenBy { it.letter }
        .thenBy(collator) { it.label }
}

sealed interface DrawerRow {
    data class Header(val letter: Char) : DrawerRow
    data class App(val entry: AppEntry) : DrawerRow
}

data class DrawerModel(val rows: List<DrawerRow>, val letterIndex: Map<Char, Int>)

/** [apps] must already be sorted with [appOrder]. */
fun drawerModel(apps: List<AppEntry>, query: String): DrawerModel {
    val q = searchKey(query)
    if (q.isNotEmpty()) {
        val hits = apps.filter { q in it.searchKey }.sortedBy { !it.searchKey.startsWith(q) }
        return DrawerModel(hits.map(DrawerRow::App), emptyMap())
    }
    val rows = mutableListOf<DrawerRow>()
    val index = linkedMapOf<Char, Int>()
    for (app in apps) {
        if (app.letter !in index) {
            index[app.letter] = rows.size
            rows += DrawerRow.Header(app.letter)
        }
        rows += DrawerRow.App(app)
    }
    return DrawerModel(rows, index)
}
