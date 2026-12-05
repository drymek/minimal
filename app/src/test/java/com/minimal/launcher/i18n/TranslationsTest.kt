package com.minimal.launcher.i18n

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** Every English string must have a Polish translation (and vice versa), with the same format arguments. */
class TranslationsTest {
    private fun strings(dir: String): Map<String, String> =
        Regex("""<string name="([^"]+)">(.*?)</string>""")
            .findAll(File("src/main/res/$dir/strings.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2] }

    private fun args(text: String) = Regex("""%\d+\$[sd]""").findAll(text).map { it.value }.sorted().toList()

    @Test
    fun `polish covers every english string`() {
        val en = strings("values")
        val pl = strings("values-pl")
        assertEquals("keys missing in values-pl", emptySet<String>(), en.keys - pl.keys)
        assertEquals("keys missing in values", emptySet<String>(), pl.keys - en.keys)
    }

    @Test
    fun `format arguments match`() {
        val pl = strings("values-pl")
        strings("values").forEach { (key, text) -> assertEquals("format args of $key", args(text), args(pl.getValue(key))) }
    }
}
