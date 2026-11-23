package com.eli.ballisticspec.ui.sniper

import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import com.eli.ballisticspec.core.common.R as CommonR
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.feature.sniper.ui.components.WezSimulationSheet
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardOpenOption
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** First translated-resource coverage, independent from the earlier JVM-locale baseline. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WezTranslatedSummaryRenderingTest {
    @get:Rule val rule = createComposeRule()

    @Test @Config(qualifiers = "de-rDE-mdpi")
    fun germanAndroidResourcesShowTranslatedSummary() = show(
        "de", "Größte modellierte Varianzquelle", "Wind",
        "Angezeigte vertikale Varianzkomponenten",
        "Verkantung trägt zur gesamten vertikalen Varianz bei, hat aber keine angezeigte Komponente. Die angezeigten Komponenten können zusammen weniger als 100 Prozent ergeben.", false
    )

    @Test @Config(qualifiers = "he-rIL-mdpi")
    fun hebrewAndroidResourcesRenderRtlSummary() = show(
        "he", "מקור השונות הגדול ביותר במודל", "רוח",
        "רכיבי השונות האנכית המוצגים",
        "הטיה צידית תורמת לשונות האנכית הכוללת, אך אין לה רכיב מוצג. סכום הרכיבים המוצגים עשוי להיות קטן מ־100 אחוזים.", true
    )

    @Test @Config(qualifiers = "ar-rEG-mdpi")
    fun arabicAndroidResourcesRenderRtlSummary() = show(
        "ar", "أكبر مصدر للتباين في النموذج", "الرياح",
        "مكونات التباين الرأسي المعروضة",
        "يسهم الميل الجانبي في التباين الرأسي الكلي، لكن لا يظهر له مكون. قد يقل مجموع المكونات المعروضة عن 100 بالمئة.", true
    )

    @Test @Config(qualifiers = "fa-rIR-mdpi")
    fun persianAndroidResourcesRenderRtlSummary() = show(
        "fa", "بزرگ‌ترین منبع واریانس مدل‌شده", "باد",
        "مولفه‌های واریانس عمودی نمایش‌داده‌شده",
        "کج‌شدن جانبی در واریانس عمودی کل نقش دارد، اما مولفه‌ای برای آن نمایش داده نمی‌شود. مجموع مولفه‌های نمایش‌داده‌شده ممکن است کمتر از 100 درصد باشد.", true
    )

    private fun show(code: String, caption: String, wind: String, vertical: String, note: String, rtl: Boolean) {
        val prior = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag(code))
            val state = mutableStateOf<WezSimulationResult?>(null)
            var requests = 0
            var runLabel = ""
            var verticalTabLabel = ""
            rule.setContent {
                CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                    MaterialTheme {
                        runLabel = stringResource(CommonR.string.wez_run_simulation)
                        verticalTabLabel = stringResource(CommonR.string.wez_vertical_pareto_tab)
                        WezSimulationSheet(state.value, { _, _ ->
                            requests++
                            state.value = WezSimulationResult(hitsCount=0,hitProbabilityPercent=0f,
                                dangerSpaceMeters=0f,primaryMissFactor="wez_variance_wind",
                                elevationSpreadCm=0f,windageSpreadCm=0f)
                        }, {})
                    }
                }
            }
            rule.waitForIdle()
            check(runLabel.isNotBlank() && verticalTabLabel.isNotBlank())
            rule.onNodeWithText(runLabel).performScrollTo().performClick()
            rule.waitForIdle()
            assertEquals(1, requests)
            rule.onNodeWithText(caption).performScrollTo().assertIsDisplayed()
            capture(caption, code + "-primary")
            rule.onNodeWithText(wind).assertIsDisplayed()
            rule.onNodeWithText(verticalTabLabel).performScrollTo().performClick()
            rule.onNodeWithText(vertical).performScrollTo().assertIsDisplayed()
            rule.onNodeWithText(note).performScrollTo().assertIsDisplayed()
            capture(note, code + "-vertical-note")
        } finally { Locale.setDefault(prior) }
    }

    private fun capture(text: String, leaf: String) {
        val image = rule.onNodeWithText(text).captureToImage()
        val root = generateSequence(File(System.getProperty("user.dir")).absoluteFile) { it.parentFile }
            .first { File(it, "settings.gradle.kts").isFile }
        val dir = File(root, "build/test-evidence").apply { mkdirs() }
        val path = File(dir, "w08-translated-spacing-$leaf.png").toPath()
        Files.newOutputStream(path, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE).use {
            check(image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }
}
