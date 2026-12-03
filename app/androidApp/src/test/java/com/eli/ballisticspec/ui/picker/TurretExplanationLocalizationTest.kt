package com.eli.ballisticspec.ui.picker

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.designsystem.ui.util.UiText
import com.eli.ballisticspec.core.ui.components.picker.ParameterExplanations
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class TurretExplanationLocalizationTest {
    @Test
    fun compiledRtlResourcesIsolateWholeTechnicalFields() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        for (language in listOf("ar", "he", "fa", "ur")) {
            val configuration = Configuration(base.resources.configuration).apply {
                setLocale(Locale.forLanguageTag(language))
            }
            val localized = base.createConfigurationContext(configuration)
            for (preset in TurretIncrement.entries) {
                val specs = ParameterExplanations.TURRET_INCREMENT.getItemSpecs!!(preset) as UiText.StringResource
                val text = localized.getString(specs.resId, *specs.args.toTypedArray())
                val mil = specs.resId == R.string.exp_turret_mil_specs_format
                val click = "${specs.args[1]} ${if (mil) "mrad" else "MOA"}"
                val shift = if (mil) {
                    "${specs.args[2]} cm / 100 m (${specs.args[3]} in / 100 yd)"
                } else {
                    "${specs.args[2]} in / 100 yd (${specs.args[3]} cm / 100 m)"
                }
                for (field in listOf(specs.args[0].toString(), click, shift)) {
                    assertTrue("$language/$preset: isolated $field", text.contains("\u2066$field\u2069"))
                }
                assertEquals(3, text.count { it == '\u2066' })
                assertEquals(3, text.count { it == '\u2069' })
                assertFalse("$language uses its translated mask", text.contains("Active Pick:"))
            }
        }
    }
}
