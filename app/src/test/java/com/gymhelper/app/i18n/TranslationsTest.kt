package com.gymhelper.app.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Every string and plural in English exists in each translation, with the same
 * format placeholders, so no screen falls back to English or crashes on formatting.
 */
class TranslationsTest {

    private val resDir = listOf(File("src/main/res"), File("app/src/main/res")).first { it.isDirectory }
    private val languages = listOf("de", "ru", "es", "fr")

    private data class Resources(val strings: Map<String, String>, val plurals: Map<String, Map<String, String>>)

    private fun load(folder: String): Resources {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File(resDir, "$folder/strings.xml"))
        val strings = doc.getElementsByTagName("string").elements()
            .filter { it.getAttribute("translatable") != "false" }
            .associate { it.getAttribute("name") to it.textContent }
        val plurals = doc.getElementsByTagName("plurals").elements().associate { plural ->
            plural.getAttribute("name") to plural.getElementsByTagName("item").elements()
                .associate { it.getAttribute("quantity") to it.textContent }
        }
        return Resources(strings, plurals)
    }

    private fun org.w3c.dom.NodeList.elements() = (0 until length).map { item(it) as Element }

    /** Format specifiers such as %d, %1$s, ignoring their order in the sentence. */
    private fun placeholders(text: String): List<String> =
        Regex("%(\\d+\\$)?[sdf]").findAll(text).map { it.value }.sorted().toList()

    private val english = load("values")

    @Test
    fun `every language has every string with the same placeholders`() {
        languages.forEach { language ->
            val translated = load("values-$language")
            assertEquals("strings in $language", english.strings.keys, translated.strings.keys)
            english.strings.forEach { (name, text) ->
                assertEquals("placeholders of $name in $language", placeholders(text), placeholders(translated.strings.getValue(name)))
            }
        }
    }

    @Test
    fun `every language has every plural with its other form`() {
        languages.forEach { language ->
            val translated = load("values-$language")
            assertEquals("plurals in $language", english.plurals.keys, translated.plurals.keys)
            translated.plurals.forEach { (name, items) ->
                assertTrue("$name in $language needs 'other'", "other" in items)
                val expected = placeholders(english.plurals.getValue(name).getValue("other"))
                items.forEach { (quantity, text) ->
                    assertEquals("placeholders of $name/$quantity in $language", expected, placeholders(text))
                }
            }
        }
    }

    @Test
    fun `russian plurals cover one, few and many`() {
        load("values-ru").plurals.forEach { (name, items) ->
            assertTrue("$name in ru", items.keys.containsAll(listOf("one", "few", "many", "other")))
        }
    }
}
