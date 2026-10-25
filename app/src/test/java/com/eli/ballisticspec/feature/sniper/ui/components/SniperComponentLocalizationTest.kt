package com.eli.ballisticspec.feature.sniper.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.designsystem.ui.util.UiText
import com.eli.ballisticspec.core.model.*
import com.eli.ballisticspec.domain.match.MatchExchangeManager
import com.eli.ballisticspec.domain.util.UnitConverterUtil
import com.eli.ballisticspec.feature.sniper.ui.DataProvenance
import com.eli.ballisticspec.feature.sniper.ui.ReticleDisplayMode
import com.eli.ballisticspec.feature.sniper.ui.SniperUiAction
import com.eli.ballisticspec.feature.sniper.ui.SniperUiState
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "de-w600dp-h1600dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SniperComponentLocalizationTest {
    @get:Rule
    val rule = createComposeRule()

    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    private val sampleReticle = ReticleDefinition(
        id = "mil-dot-test",
        name = "Mil-Dot Standard",
        type = ReticleType.MIL_DOT,
        unit = AngularCorrectionUnit.MIL,
        calibrationMagnification = 10f,
        currentMagnification = 10f
    )

    // ==========================================
    // 1. RETICLE SCOPE CHIPS & ILLUMINATION CYCLE
    // ==========================================

    @Test
    fun testReticleChipsAndIlluminationCycleGerman() {
        var impactToggled = false
        var silhouetteToggled = false
        var lastAction: SniperUiAction? = null

        val illumination = mutableStateOf(ReticleIlluminationMode.OFF)
        val uiState = mutableStateOf(
            SniperUiState(
                selectedReticle = sampleReticle,
                displayMode = ReticleDisplayMode.RETICLE_VIEW,
                showImpactMarker = true,
                showTargetSilhouette = true,
                reticleIlluminationMode = illumination.value
            )
        )

        rule.setContent {
            MaterialTheme {
                ReticleScopeOrCardContent(
                    uiState = uiState.value,
                    isMetric = true,
                    onAction = { action ->
                        lastAction = action
                        when (action) {
                            is SniperUiAction.ToggleImpactMarker -> impactToggled = !impactToggled
                            is SniperUiAction.ToggleTargetSilhouette -> silhouetteToggled = !silhouetteToggled
                            is SniperUiAction.CycleReticleIllumination -> {
                                illumination.value = action.mode
                                uiState.value = uiState.value.copy(reticleIlluminationMode = action.mode)
                            }
                            else -> {}
                        }
                    },
                    onOpenReticlePicker = {}
                )
            }
        }

        // Independent German assertions
        val expectedImpactDe = context.getString(R.string.sniper_reticle_impact)
        val expectedSilhouetteDe = context.getString(R.string.sniper_reticle_silhouette)
        assertEquals("Treffpunkt", expectedImpactDe)
        assertEquals("Silhouette", expectedSilhouetteDe)

        rule.onNodeWithText("Treffpunkt").assertExists()
        rule.onNodeWithText("Silhouette").assertExists()
        rule.onNodeWithText("Beleuchtung: Aus").assertExists()

        // Click Impact chip
        rule.onNodeWithText("Treffpunkt").performClick()
        assertTrue("Impact toggle callback must be invoked", impactToggled)

        // Click Silhouette chip
        rule.onNodeWithText("Silhouette").performClick()
        assertTrue("Silhouette toggle callback must be invoked", silhouetteToggled)

        // Click Illumination chip: OFF -> RED
        rule.onNodeWithText("Beleuchtung: Aus").performClick()
        assertEquals(SniperUiAction.CycleReticleIllumination(ReticleIlluminationMode.RED), lastAction)
        rule.waitForIdle()
        rule.onNodeWithText("Beleuchtung: Rot").assertExists()

        // Click Illumination chip: RED -> GREEN
        rule.onNodeWithText("Beleuchtung: Rot").performClick()
        assertEquals(SniperUiAction.CycleReticleIllumination(ReticleIlluminationMode.GREEN), lastAction)
        rule.waitForIdle()
        rule.onNodeWithText("Beleuchtung: Grün").assertExists()

        // Click Illumination chip: GREEN -> OFF
        rule.onNodeWithText("Beleuchtung: Grün").performClick()
        assertEquals(SniperUiAction.CycleReticleIllumination(ReticleIlluminationMode.OFF), lastAction)
        rule.waitForIdle()
        rule.onNodeWithText("Beleuchtung: Aus").assertExists()
    }

    @Test
    @Config(sdk = [34], qualifiers = "he-w600dp-h1600dp")
    fun testReticleChipsAndIlluminationCycleHebrew() {
        var lastAction: SniperUiAction? = null
        val illumination = mutableStateOf(ReticleIlluminationMode.OFF)
        val uiState = mutableStateOf(
            SniperUiState(
                selectedReticle = sampleReticle,
                displayMode = ReticleDisplayMode.RETICLE_VIEW,
                showImpactMarker = true,
                showTargetSilhouette = true,
                reticleIlluminationMode = illumination.value
            )
        )

        rule.setContent {
            MaterialTheme {
                ReticleScopeOrCardContent(
                    uiState = uiState.value,
                    isMetric = true,
                    onAction = { action ->
                        lastAction = action
                        if (action is SniperUiAction.CycleReticleIllumination) {
                            illumination.value = action.mode
                            uiState.value = uiState.value.copy(reticleIlluminationMode = action.mode)
                        }
                    },
                    onOpenReticlePicker = {}
                )
            }
        }

        // Independent Hebrew assertions
        val expectedImpactHe = context.getString(R.string.sniper_reticle_impact)
        val expectedSilhouetteHe = context.getString(R.string.sniper_reticle_silhouette)
        assertEquals("פגיעה", expectedImpactHe)
        assertEquals("צללית", expectedSilhouetteHe)

        rule.onNodeWithText("פגיעה").assertExists()
        rule.onNodeWithText("צללית").assertExists()
        rule.onNodeWithText("תאורה: כבוי").assertExists()

        // Click Illumination chip: OFF -> RED
        rule.onNodeWithText("תאורה: כבוי").performClick()
        assertEquals(SniperUiAction.CycleReticleIllumination(ReticleIlluminationMode.RED), lastAction)
        rule.waitForIdle()
        rule.onNodeWithText("תאורה: אדום").assertExists()

        // Click Illumination chip: RED -> GREEN
        rule.onNodeWithText("תאורה: אדום").performClick()
        assertEquals(SniperUiAction.CycleReticleIllumination(ReticleIlluminationMode.GREEN), lastAction)
        rule.waitForIdle()
        rule.onNodeWithText("תאורה: ירוק").assertExists()

        // Click Illumination chip: GREEN -> OFF
        rule.onNodeWithText("תאורה: ירוק").performClick()
        assertEquals(SniperUiAction.CycleReticleIllumination(ReticleIlluminationMode.OFF), lastAction)
        rule.waitForIdle()
        rule.onNodeWithText("תאורה: כבוי").assertExists()
    }

    // ==========================================
    // 2. WIND SPEED HEADER & 3-ARGUMENT GUST
    // ==========================================

    @Test
    fun testWindSpeedHeaderAndThreeArgumentGustFormatGerman() {
        var capturedAverage = 0f
        var capturedGust = 0f
        val bracket = mutableStateOf(
            WindBracket(
                speedAverageMps = 4.0f,
                speedGustMps = 6.0f,
                directionClockHour = 3.0f
            )
        )
        val unit = mutableStateOf(WindSpeedUnit.METERS_PER_SECOND)

        rule.setContent {
            MaterialTheme {
                WindRoseDial(
                    windBracket = bracket.value,
                    windSpeedUnit = unit.value,
                    onWindDirectionChanged = {},
                    onWindSpeedChanged = { avg, gust ->
                        capturedAverage = avg
                        capturedGust = gust
                    }
                )
            }
        }

        // Independent German assertions
        val expectedLabelDe = context.getString(R.string.sniper_wind_speed_label)
        assertEquals("Geschwindigkeit (Mittel / Böe)", expectedLabelDe)
        rule.onNodeWithText(expectedLabelDe).assertExists()

        // 3-Argument Format: average=4.0, unit=m/s, gust=6.0
        val expectedGustDe = context.getString(R.string.sniper_wind_speed_gust_format, "4.0", "m/s", "6.0")
        assertEquals("4.0 m/s (Böe: 6.0)", expectedGustDe)
        rule.onNodeWithText(expectedGustDe).assertExists()

        // Switch to Imperial mph
        rule.runOnIdle {
            unit.value = WindSpeedUnit.MILES_PER_HOUR
        }
        val expectedAvgMphStr = String.format(Locale.US, "%.1f", UnitConverterUtil.mpsToMph(4.0f))
        val expectedGustMphStr = String.format(Locale.US, "%.1f", UnitConverterUtil.mpsToMph(6.0f))
        val expectedGustMph = context.getString(R.string.sniper_wind_speed_gust_format, expectedAvgMphStr, "mph", expectedGustMphStr)
        rule.onNodeWithText(expectedGustMph).assertExists()

        // Switch to Knots
        rule.runOnIdle {
            unit.value = WindSpeedUnit.KNOTS
        }
        val expectedAvgKnStr = String.format(Locale.US, "%.1f", UnitConverterUtil.mphToKnots(UnitConverterUtil.mpsToMph(4.0f)))
        val expectedGustKnStr = String.format(Locale.US, "%.1f", UnitConverterUtil.mphToKnots(UnitConverterUtil.mpsToMph(6.0f)))
        val expectedGustKn = context.getString(R.string.sniper_wind_speed_gust_format, expectedAvgKnStr, "kn", expectedGustKnStr)
        rule.onNodeWithText(expectedGustKn).assertExists()
    }

    @Test
    @Config(sdk = [34], qualifiers = "he-w600dp-h1600dp")
    fun testWindSpeedHeaderAndGustFormatHebrew() {
        val bracket = mutableStateOf(
            WindBracket(
                speedAverageMps = 4.0f,
                speedGustMps = 6.0f,
                directionClockHour = 3.0f
            )
        )

        rule.setContent {
            MaterialTheme {
                WindRoseDial(
                    windBracket = bracket.value,
                    windSpeedUnit = WindSpeedUnit.METERS_PER_SECOND,
                    onWindDirectionChanged = {},
                    onWindSpeedChanged = { _, _ -> }
                )
            }
        }

        // Independent Hebrew assertions
        val expectedLabelHe = context.getString(R.string.sniper_wind_speed_label)
        assertEquals("מהירות (ממוצע / משב)", expectedLabelHe)
        rule.onNodeWithText(expectedLabelHe).assertExists()

        val expectedGustHe = context.getString(R.string.sniper_wind_speed_gust_format, "4.0", "m/s", "6.0")
        assertEquals("4.0 m/s (משב: 6.0)", expectedGustHe)
        rule.onNodeWithText(expectedGustHe).assertExists()
    }

    // ==========================================
    // 3. ATMOSPHERIC WEATHER SYNC & ERROR BANNERS
    // ==========================================

    @Test
    fun testAtmosphericWeatherSyncAndErrorBannersGerman() {
        var fetchInvoked = false
        val isFetching = mutableStateOf(false)
        val errorMessage = mutableStateOf<UiText?>(null)

        rule.setContent {
            MaterialTheme {
                AtmosphericSensorSheet(
                    atmosphere = AtmosphericConditions.standardSeaLevel(),
                    targetInput = SniperTargetInput(),
                    isSensorLocked = false,
                    isBarometerAvailable = true,
                    isFetchingOnlineWeather = isFetching.value,
                    weatherErrorMessage = errorMessage.value,
                    pressureProvenance = DataProvenance.CALCULATED_TOOL,
                    onDismiss = {},
                    onToggleSensorLock = {},
                    onFetchOnlineWeather = { fetchInvoked = true },
                    onPressureChanged = {},
                    onTemperatureChanged = {},
                    onHumidityChanged = {},
                    onInclineChanged = {},
                    onCantChanged = {}
                )
            }
        }

        // 1. Idle state button text
        val syncDe = context.getString(R.string.sniper_weather_sync)
        assertEquals("Online-Wetter synchronisieren (Open-Meteo)", syncDe)
        rule.onNodeWithText(syncDe).assertExists()

        // 2. Click fetch button
        rule.onNodeWithText(syncDe).performClick()
        assertTrue("Fetch online weather callback must be invoked", fetchInvoked)

        // 3. In-flight loading state
        rule.runOnIdle { isFetching.value = true }
        val queryingDe = context.getString(R.string.sniper_weather_querying)
        assertEquals("Open-Meteo wird abgefragt…", queryingDe)
        rule.onNodeWithText(queryingDe).assertExists()

        // 4. Error states: NO_INTERNET
        rule.runOnIdle {
            isFetching.value = false
            errorMessage.value = UiText.StringResource(R.string.sniper_weather_error_no_connection)
        }
        val errNoNetDe = context.getString(R.string.sniper_weather_error_no_connection)
        assertEquals("Keine Internetverbindung", errNoNetDe)
        rule.onNodeWithText(errNoNetDe).assertExists()

        // 5. Error states: TIMEOUT
        rule.runOnIdle {
            errorMessage.value = UiText.StringResource(R.string.sniper_weather_error_timeout)
        }
        val errTimeoutDe = context.getString(R.string.sniper_weather_error_timeout)
        assertEquals("Wetterabfrage hat Zeitlimit überschritten", errTimeoutDe)
        rule.onNodeWithText(errTimeoutDe).assertExists()

        // 6. Error states: GENERIC
        rule.runOnIdle {
            errorMessage.value = UiText.StringResource(R.string.sniper_weather_error_generic)
        }
        val errGenericDe = context.getString(R.string.sniper_weather_error_generic)
        assertEquals("Wettersynchronisierung fehlgeschlagen", errGenericDe)
        rule.onNodeWithText(errGenericDe).assertExists()

        // 7. Density Altitude Tool Button translation (at least one node exists)
        val daToolDe = context.getString(R.string.sniper_source_da_tool)
        assertEquals("DA-WERKZEUG", daToolDe)
        rule.onAllNodesWithText(daToolDe, substring = true)[0].assertExists()
    }

    @Test
    @Config(sdk = [34], qualifiers = "he-w600dp-h1600dp")
    fun testAtmosphericWeatherSyncAndErrorBannersHebrew() {
        val isFetching = mutableStateOf(false)
        val errorMessage = mutableStateOf<UiText?>(null)

        rule.setContent {
            MaterialTheme {
                AtmosphericSensorSheet(
                    atmosphere = AtmosphericConditions.standardSeaLevel(),
                    targetInput = SniperTargetInput(),
                    isSensorLocked = false,
                    isBarometerAvailable = true,
                    isFetchingOnlineWeather = isFetching.value,
                    weatherErrorMessage = errorMessage.value,
                    pressureProvenance = DataProvenance.CALCULATED_TOOL,
                    onDismiss = {},
                    onToggleSensorLock = {},
                    onFetchOnlineWeather = {},
                    onPressureChanged = {},
                    onTemperatureChanged = {},
                    onHumidityChanged = {},
                    onInclineChanged = {},
                    onCantChanged = {}
                )
            }
        }

        // Idle state button text in Hebrew
        val syncHe = context.getString(R.string.sniper_weather_sync)
        assertEquals("סנכרון מזג אוויר מקוון (Open-Meteo)", syncHe)
        rule.onNodeWithText(syncHe).assertExists()

        // In-flight loading state
        rule.runOnIdle { isFetching.value = true }
        val queryingHe = context.getString(R.string.sniper_weather_querying)
        assertEquals("שואל את Open-Meteo...", queryingHe)
        rule.onNodeWithText(queryingHe).assertExists()

        // Error state: NO_INTERNET
        rule.runOnIdle {
            isFetching.value = false
            errorMessage.value = UiText.StringResource(R.string.sniper_weather_error_no_connection)
        }
        val errNoNetHe = context.getString(R.string.sniper_weather_error_no_connection)
        assertEquals("אין חיבור לאינטרנט", errNoNetHe)
        rule.onNodeWithText(errNoNetHe).assertExists()

        // DA Tool Button in Hebrew (at least one node exists)
        val daToolHe = context.getString(R.string.sniper_source_da_tool)
        assertEquals("כלי DA", daToolHe)
        rule.onAllNodesWithText(daToolHe, substring = true)[0].assertExists()
    }

    // ==========================================
    // 4. MATCH CLIPBOARD & PROTOCOL ROUND-TRIP
    // ==========================================

    @Test
    fun testMatchExchangePayloadClipboardAction() {
        val sector = Sector(id = "sec-cb", name = "Clipboard Sector", sortOrder = 0)
        val stage = Stage(id = "st-cb", sectorId = "sec-cb", name = "Stage 1", timeLimitSeconds = 90, description = "Test", sortOrder = 0)
        val card = TargetCard(id = "c-cb", stageId = "st-cb", cardName = "Karte DOPE")
        val sectorWithStages = SectorWithStages(
            sector = sector,
            stages = listOf(StageWithCards(stage = stage, cards = listOf(TargetCardWithEntries(card = card, entries = emptyList()))))
        )
        val payload = MatchExchangeManager.exportToCompressedBase64(sectorWithStages)
        assertTrue(payload.startsWith("BSPEC1:"))

        // Exact protocol round-trip preservation
        val imported = MatchExchangeManager.importFromCompressedBase64(payload)
        assertNotNull(imported)
        assertEquals("sec-cb", imported?.sector?.id)
        assertEquals("Karte DOPE", imported?.stages?.first()?.cards?.first()?.card?.cardName)

        // Clipboard operation
        val label = context.getString(R.string.match_qr_clipboard_label)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, payload))

        val clip = clipboard.primaryClip
        assertNotNull(clip)
        assertEquals(1, clip?.itemCount)
        assertEquals(payload, clip?.getItemAt(0)?.text?.toString())
        assertEquals("text/plain", clip?.description?.getMimeType(0))
    }
}
