package com.eli.ballisticspec.util

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HebrewStringResourceParityTest {

    private fun findProjectRoot(): File {
        var dir: File? = File(".").canonicalFile
        while (dir != null && !File(dir, "settings.gradle.kts").exists()) {
            dir = dir.parentFile
        }
        return dir ?: error("Could not locate project root containing settings.gradle.kts")
    }

    private fun parseStringXml(file: File): Map<String, String> {
        val factory = DocumentBuilderFactory.newInstance()
        val builder = factory.newDocumentBuilder()
        val doc = builder.parse(file)
        val stringNodes = doc.getElementsByTagName("string")
        val map = mutableMapOf<String, String>()

        for (i in 0 until stringNodes.length) {
            val node = stringNodes.item(i)
            if (node.nodeType == Node.ELEMENT_NODE) {
                val element = node as Element
                val name = element.getAttribute("name")
                val text = element.textContent
                if (name.isNotBlank()) {
                    map[name] = text
                }
            }
        }
        return map
    }

    @Test
    fun testHebrewStringsHaveExactParityWithBaseStrings() {
        val root = findProjectRoot()
        val baseFile = File(root, "core/common/src/main/res/values/strings.xml")
        val hebrewFile = File(root, "core/common/src/main/res/values-he/strings.xml")
        val legacyHebrewFile = File(root, "core/common/src/main/res/values-iw/strings.xml")

        assertTrue("Base strings.xml must exist", baseFile.exists())
        assertTrue("Hebrew strings.xml must exist", hebrewFile.exists())
        assertTrue("Legacy Hebrew values-iw strings.xml must exist", legacyHebrewFile.exists())

        val baseStrings = parseStringXml(baseFile)
        val hebrewStrings = parseStringXml(hebrewFile)
        val legacyStrings = parseStringXml(legacyHebrewFile)

        val expectedCount = baseStrings.size
        assertEquals("Hebrew strings count should match base count of $expectedCount", expectedCount, hebrewStrings.size)
        assertEquals("Legacy Hebrew strings count should match base count of $expectedCount", expectedCount, legacyStrings.size)

        val missingInHebrew = baseStrings.keys - hebrewStrings.keys
        val extraInHebrew = hebrewStrings.keys - baseStrings.keys

        assertTrue("Missing Hebrew keys: $missingInHebrew", missingInHebrew.isEmpty())
        assertTrue("Extra unexpected Hebrew keys: $extraInHebrew", extraInHebrew.isEmpty())
        assertEquals("values-he and values-iw should have identical contents", hebrewStrings, legacyStrings)
    }

    @Test
    fun testFormatSpecifiersParityAcrossTranslations() {
        val root = findProjectRoot()
        val baseStrings = parseStringXml(File(root, "core/common/src/main/res/values/strings.xml"))
        val hebrewStrings = parseStringXml(File(root, "core/common/src/main/res/values-he/strings.xml"))

        val specifierRegex = Regex("%(\\d+\\$)?[-#+ 0,(]*\\d*(\\.\\d+)?[a-zA-Z%]")

        for ((key, baseText) in baseStrings) {
            val hebrewText = hebrewStrings[key]
            assertNotNull("Key $key must exist in Hebrew", hebrewText)

            val baseSpecifiers = specifierRegex.findAll(baseText).map { it.value }.toList()
            val hebrewSpecifiers = specifierRegex.findAll(hebrewText!!).map { it.value }.toList()

            // Count of format tokens should match (ignoring argument position index variations if any)
            assertEquals(
                "Format specifier count mismatch for key '$key' [base: $baseSpecifiers vs he: $hebrewSpecifiers]",
                baseSpecifiers.size,
                hebrewSpecifiers.size
            )
        }
    }

    @Test
    fun testHebrewResourceResolutionAtRuntime() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val hebrewLocale = Locale.forLanguageTag("he")

        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(hebrewLocale)
        val hebrewContext = baseContext.createConfigurationContext(config)

        val themeLabel = hebrewContext.getString(R.string.theme_mode_label)
        assertEquals("×ž×¦×‘ ×¢×¨×›×ª × ×•×©×", themeLabel)

        val languageLabel = hebrewContext.getString(R.string.language_label)
        assertEquals("×©×¤×”", languageLabel)

        val saveButton = hebrewContext.getString(R.string.btn_save)
        assertEquals("×©×ž×•×¨", saveButton)

        val cancelButton = hebrewContext.getString(R.string.btn_cancel)
        assertEquals("×‘×™×˜×•×œ", cancelButton)
    }
}
