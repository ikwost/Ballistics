package com.eli.ballisticspec.ui.picker

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.util.UiText
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.ui.components.picker.ParameterExplanations
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.w3c.dom.Element

/** Bounded educational wording/formatting regression; no catalogue or marker-rendering claim. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ParameterExplanationPhysicalCopyTest {
    private data class Fixture(
        val preset: CaliberPreset,
        val label: String,
        val inches: Double,
        val inchText: String,
        val millimeterText: String
    )

    // Independent expected values: do not obtain expected diameters from the production preset.
    private val fixtures = listOf(
        Fixture(CaliberPreset.CAL_9MM, "9mm Luger", 0.355, "0.355", "9.02"),
        Fixture(CaliberPreset.CAL_223_REM, ".223 Rem / 5.56mm NATO", 0.224, "0.224", "5.69"),
        Fixture(CaliberPreset.CAL_308_WIN, ".308 Win / 7.62mm NATO", 0.308, "0.308", "7.82"),
        Fixture(CaliberPreset.CAL_65_CREEDMOOR, "6.5mm Creedmoor", 0.264, "0.264", "6.71"),
        Fixture(CaliberPreset.CAL_22LR, ".22 LR", 0.223, "0.223", "5.66"),
        Fixture(CaliberPreset.CAL_762_39, "7.62x39mm", 0.311, "0.311", "7.90"),
        Fixture(CaliberPreset.CAL_300_BLK, ".300 AAC Blackout", 0.308, "0.308", "7.82"),
        Fixture(CaliberPreset.CAL_12GA_SLUG, "12 Gauge Slug", 0.729, "0.729", "18.52")
    )

    private fun context(locale: Locale): Context {
        val app: android.app.Application = RuntimeEnvironment.getApplication()
        val config = Configuration(app.resources.configuration)
        config.setLocales(LocaleList(locale))
        return app.createConfigurationContext(config)
    }

    private fun specs(fixture: Fixture): UiText.StringResource {
        val actual = ParameterExplanations.CALIBER.getItemSpecs?.invoke(fixture.preset)
        assertTrue("Caliber specs must remain a deferred resource: $fixture", actual is UiText.StringResource)
        return actual as UiText.StringResource
    }

    private fun expectedEnglish(fixture: Fixture) =
        "Active Pick: ${fixture.label}\n" +
            "• Preset Diameter: ${fixture.inchText} in (${fixture.millimeterText} mm)\n" +
            "• Visual Overlay: Marker size uses this preset diameter and is subject to display size limits."

    @Test fun supportedCallbacksCarryExactlyThreeTypedArguments() {
        for (fixture in fixtures) {
            val actual = specs(fixture)
            assertEquals(R.string.exp_caliber_preset_specs, actual.resId)
            assertEquals(3, actual.args.size)
            assertEquals(fixture.label, actual.args[0])
            assertTrue("Inches must be numeric, not preformatted", actual.args[1] is Float)
            assertTrue("Millimeters must be numeric, not preformatted", actual.args[2] is Double)
            assertEquals(fixture.inches, (actual.args[1] as Number).toDouble(), 0.0000001)
            assertEquals(fixture.inches * 25.4, (actual.args[2] as Number).toDouble(), 0.000002)
        }
    }

    @Test fun allEightCompiledEnglishSpecsMatchIndependentExpectedText() {
        val english = context(Locale.US)
        for (fixture in fixtures) {
            assertEquals(fixture.preset.name, expectedEnglish(fixture), specs(fixture).asString(english))
        }
    }

    @Test fun unsupportedPresetsAndWrongTypesRemainAbsent() {
        val unsupported = listOf(
            CaliberPreset.CAL_65_GRENDEL, CaliberPreset.CAL_68_SPC,
            CaliberPreset.CAL_300_WINMAG, CaliberPreset.CAL_338_LAPUA,
            CaliberPreset.CAL_40_SW, CaliberPreset.CAL_45ACP
        )
        assertEquals(CaliberPreset.entries.toSet(), (fixtures.map { it.preset } + unsupported).toSet())
        for (value in unsupported + listOf(null, "9mm Luger", 0.355f, 0.355, 9, GunTypePreset.AR15)) {
            assertNull("Unsupported input must not gain specs: $value", ParameterExplanations.CALIBER.getItemSpecs?.invoke(value))
        }
    }

    @Test fun actualInfluenceFieldsResolveApprovedCompiledEnglishResources() {
        val english = context(Locale.US)
        val gun = ParameterExplanations.GUN_TYPE.influence
        val caliber = ParameterExplanations.CALIBER.influence
        assertEquals(UiText.StringResource(R.string.exp_gun_type_influence), gun)
        assertEquals(UiText.StringResource(R.string.exp_caliber_influence), caliber)
        assertEquals(
            "Applies preset caliber and turret defaults, uses the firearm preset’s baseline sight height, and resets added riser height to zero.",
            gun.asString(english)
        )
        assertEquals(
            "Provides the preset diameter used to size shot markers on the target image. Display size limits can make markers differ from the calibrated diameter.",
            caliber.asString(english)
        )
    }

    @Test fun deferredSpecsUseTheResolvingContextsDecimalComma() {
        val fixture = fixtures.single { it.preset == CaliberPreset.CAL_223_REM }
        val deferred = specs(fixture)
        val english = deferred.asString(context(Locale.US))
        val german = deferred.asString(context(Locale.GERMANY))
        assertEquals(expectedEnglish(fixture), english)
        assertTrue(german, german.contains("0,224 in (5,69 mm)"))
        assertFalse(german, german.contains("0.224 in"))
        // The same UiText instance can resolve differently; no Locale.US preformatting was stored.
        assertEquals(expectedEnglish(fixture), deferred.asString(context(Locale.US)))
    }

    private fun resourceDirectory(): File {
        var root: File? = File(".").canonicalFile
        while (root != null && !File(root, "settings.gradle.kts").isFile) root = root.parentFile
        return File(root ?: error("Project root unavailable"), "core/common/src/main/res")
    }

    private fun ownedStrings(file: File): Map<String, String> {
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).getElementsByTagName("string")
        return buildMap {
            for (i in 0 until nodes.length) {
                val node = nodes.item(i) as Element
                val key = node.getAttribute("name")
                if (key in setOf("exp_gun_type_influence", "exp_caliber_influence", "exp_caliber_preset_specs")) {
                    put(key, node.textContent.replace("\\n", "\n").replace("\\'", "'").replace("\\\"", "\""))
                }
            }
        }
    }

    private fun localeFor(directory: String): Locale {
        if (directory == "values") return Locale.US
        val parts = directory.removePrefix("values-").split("-r", limit = 2)
        val language = when (parts[0]) { "iw" -> "he"; "in" -> "id"; "no" -> "nb"; "tl" -> "fil"; else -> parts[0] }
        return Locale.forLanguageTag(if (parts.size == 2) "$language-${parts[1]}" else language)
    }

    @Test fun everyDiscoveredLocaleTemplateFormatsActualTypedCallbackArguments() {
        val directories = resourceDirectory().listFiles { file ->
            file.isDirectory && file.name.startsWith("values") && File(file, "strings.xml").isFile
        }?.sortedBy { it.name } ?: error("No resource directories")
        assertTrue(directories.any { it.name == "values" })
        val base = ownedStrings(File(resourceDirectory(), "values/strings.xml"))
        val signatures = Regex("%[1-3]\\x24(?:s|\\.[0-9]+f)")
        for (directory in directories) {
            val locale = localeFor(directory.name)
            val strings = ownedStrings(File(directory, "strings.xml"))
            assertEquals(directory.name, base.keys, strings.keys)
            if (locale.language != "en") {
                for (key in base.keys) assertNotEquals("Untranslated fallback: ${directory.name}/$key", base[key], strings[key])
            }
            val template = strings.getValue("exp_caliber_preset_specs")
            assertEquals(listOf("%1" + '$' + "s", "%2" + '$' + ".3f", "%3" + '$' + ".2f").sorted(), signatures.findAll(template).map { it.value }.toList().sorted())
            for (fixture in fixtures) {
                val actual = specs(fixture)
                val rendered = String.format(locale, template, *actual.args.toTypedArray())
                assertTrue(rendered, rendered.contains(fixture.label))
                assertTrue(rendered, rendered.contains(String.format(locale, "%.3f", fixture.inches)))
                assertTrue(rendered, rendered.contains(String.format(locale, "%.2f", fixture.inches * 25.4)))
            }
            assertTrue(strings.getValue("exp_gun_type_influence").isNotBlank())
            assertTrue(strings.getValue("exp_caliber_influence").isNotBlank())
        }
    }
}
