package com.eli.ballisticspec.util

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
import javax.xml.parsers.DocumentBuilderFactory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AllLanguagesStringParityTest {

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
    fun testBaseStringsContainsRequiredSharedKeys() {
        val root = findProjectRoot()
        val baseFile = File(root, "core/common/src/main/res/values/strings.xml")
        assertTrue("Base strings.xml must exist", baseFile.exists())
        val baseStrings = parseStringXml(baseFile)
        assertTrue("Base strings.xml lost established keys", baseStrings.size >= 736)
        assertTrue("Sniper unavailable text must be a shared resource", baseStrings.containsKey("sniper_solution_unavailable"))
        assertTrue("Trajectory failure text must remain distinct", baseStrings.containsKey("err_failed_calculate_trajectory"))
    }

    @Test
    fun testEnglishRegionalVariantsParity() {
        val root = findProjectRoot()
        val resDir = File(root, "core/common/src/main/res")
        val baseStrings = parseStringXml(File(resDir, "values/strings.xml"))
        val usStrings = parseStringXml(File(resDir, "values-en-rUS/strings.xml"))
        val gbStrings = parseStringXml(File(resDir, "values-en-rGB/strings.xml"))

        assertEquals("values-en-rUS must match base keys", baseStrings.size, usStrings.size)
        assertEquals("values-en-rGB must match base keys", baseStrings.size, gbStrings.size)

        // Verify distinct regional terminology
        assertEquals("Caliber", usStrings["label_caliber"])
        assertEquals("Calibre", gbStrings["label_caliber"])

        assertEquals("MOA Center Color", usStrings["moa_dot_color_title"])
        assertEquals("MOA Centre Colour", gbStrings["moa_dot_color_title"])

        assertEquals("Aim Point Color", usStrings["aim_dot_color_title"])
        assertEquals("Aim Point Colour", gbStrings["aim_dot_color_title"])

        assertEquals("Calibration Dot Color", usStrings["calibration_dot_color_title"])
        assertEquals("Calibration Dot Colour", gbStrings["calibration_dot_color_title"])
    }

    @Test
    fun testAllLocalizedValuesDirectoriesHaveExactParityWithBase() {
        val root = findProjectRoot()
        val resDir = File(root, "core/common/src/main/res")
        val baseFile = File(resDir, "values/strings.xml")
        val baseStrings = parseStringXml(baseFile)
        val expectedCount = baseStrings.size

        val specifierRegex = Regex("%(\\d+\\$)?[-#+ 0,(]*\\d*(\\.\\d+)?[a-zA-Z%]")

        val localizedDirs = resDir.listFiles { file ->
            file.isDirectory && file.name.startsWith("values-") && File(file, "strings.xml").exists()
        } ?: emptyArray()

        assertTrue("Should have at least 20 localized resource directories", localizedDirs.size >= 20)

        for (dir in localizedDirs) {
            val stringsFile = File(dir, "strings.xml")
            val localizedStrings = parseStringXml(stringsFile)

            val missingKeys = baseStrings.keys - localizedStrings.keys
            val extraKeys = localizedStrings.keys - baseStrings.keys

            assertTrue(
                "Directory ${dir.name} is missing keys: $missingKeys",
                missingKeys.isEmpty()
            )
            assertTrue(
                "Directory ${dir.name} has unexpected extra keys: $extraKeys",
                extraKeys.isEmpty()
            )
            assertEquals(
                "Directory ${dir.name} key count mismatch",
                expectedCount,
                localizedStrings.size
            )

            // Format specifier parity
            for ((key, baseText) in baseStrings) {
                val locText = localizedStrings[key]
                assertNotNull("Key '$key' in ${dir.name} must exist", locText)

                val baseSpecs = specifierRegex.findAll(baseText).map { it.value }.toList()
                val locSpecs = specifierRegex.findAll(locText!!).map { it.value }.toList()

                assertEquals(
                    "Format specifier count mismatch for key '$key' in ${dir.name} [base: $baseSpecs vs loc: $locSpecs]",
                    baseSpecs.size,
                    locSpecs.size
                )
            }
        }
    }

    @Test
    fun testDualDirectoryParityForLegacyAliases() {
        val root = findProjectRoot()
        val resDir = File(root, "core/common/src/main/res")

        // Hebrew (he / iw)
        val heFile = File(resDir, "values-he/strings.xml")
        val iwFile = File(resDir, "values-iw/strings.xml")
        if (heFile.exists() && iwFile.exists()) {
            assertEquals("values-he and values-iw must match", parseStringXml(heFile), parseStringXml(iwFile))
        }

        // Indonesian (in / id)
        val inFile = File(resDir, "values-in/strings.xml")
        val idFile = File(resDir, "values-id/strings.xml")
        if (inFile.exists() && idFile.exists()) {
            assertEquals("values-in and values-id must match", parseStringXml(inFile), parseStringXml(idFile))
        }

        // Norwegian (nb / no)
        val nbFile = File(resDir, "values-nb/strings.xml")
        val noFile = File(resDir, "values-no/strings.xml")
        if (nbFile.exists() && noFile.exists()) {
            assertEquals("values-nb and values-no must match", parseStringXml(nbFile), parseStringXml(noFile))
        }

        // Filipino (fil / tl)
        val filFile = File(resDir, "values-fil/strings.xml")
        val tlFile = File(resDir, "values-tl/strings.xml")
        if (filFile.exists() && tlFile.exists()) {
            assertEquals("values-fil and values-tl must match", parseStringXml(filFile), parseStringXml(tlFile))
        }
    }
}
