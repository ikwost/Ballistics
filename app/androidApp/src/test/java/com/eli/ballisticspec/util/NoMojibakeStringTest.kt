package com.eli.ballisticspec.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class NoMojibakeStringTest {

    private val mojibakeRegex = Regex(
        """[ÃÂâ][\u0080-\u00BF\u2018-\u203A\u0152\u0153\u0160\u0161\u0178\u017D\u017E\u0192\u02C6\u02DC\u20AC\u2122]|â€[™œ“”˜—–¦•…]|â‰[¡¥¤]|â–[¼²º¶]|ï»¿|\uFFFD"""
    )

    private fun findProjectRoot(): File {
        var dir: File? = File(".").canonicalFile
        while (dir != null && !File(dir, "settings.gradle.kts").exists()) {
            dir = dir.parentFile
        }
        return dir ?: error("Could not locate project root containing settings.gradle.kts")
    }

    @Test
    fun `mojibake pattern catches known corruptions without false positives`() {
        val corruptedSamples = listOf(
            "Press & hold handle (â‰¡) to drag",
            "tap ▲â–¼ arrows",
            "Long dash â€” test",
            "French cafÃ©",
            "Degree 90Â°",
            "Replacement \uFFFD char",
            "UTF8 BOM ï»¿text"
        )
        corruptedSamples.forEach { sample ->
            assertTrue("Expected mojibake pattern to match: $sample", mojibakeRegex.containsMatchIn(sample))
        }

        val cleanSamples = listOf(
            "Press &amp; hold handle (≡) to drag, tap ▲▼ arrows",
            "Não",
            "Câmera",
            "Ação",
            "Ângulo"
        )
        cleanSamples.forEach { sample ->
            assertFalse("Unexpected false positive for clean text: $sample", mojibakeRegex.containsMatchIn(sample))
        }
    }

    @Test
    fun `all strings xml resources are free of mojibake`() {
        val resDir = File(findProjectRoot(), "core/common/src/main/res")
        val baseFile = File(resDir, "values/strings.xml")
        assertTrue("Base strings.xml must exist", baseFile.exists())

        val localizedDirs = resDir.listFiles { file ->
            file.isDirectory && file.name.startsWith("values-") && File(file, "strings.xml").exists()
        }?.sortedBy { it.name }.orEmpty()
        assertTrue("Expected localized values-* directories", localizedDirs.isNotEmpty())

        val filesToCheck = listOf(baseFile) + localizedDirs.map { File(it, "strings.xml") }
        val violations = mutableListOf<String>()

        filesToCheck.forEach { file ->
            file.readLines(Charsets.UTF_8).forEachIndexed { index, line ->
                val match = mojibakeRegex.find(line)
                if (match != null) {
                    violations += "${file.parentFile?.name}/${file.name}:${index + 1} (${match.value})"
                }
            }
        }

        assertEquals("Detected mojibake in strings.xml resources: $violations", emptyList<String>(), violations)
    }
}
