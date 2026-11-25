package com.eli.ballisticspec.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.NightVisionColor
import com.eli.ballisticspec.core.model.ShotDotStyle
import com.eli.ballisticspec.core.model.ThemeMode
import com.eli.ballisticspec.core.model.TurretIncrement
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OfflineFirstUserSettingsRepositoryTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var context: Context
    private lateinit var repository: OfflineFirstUserSettingsRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        repository = OfflineFirstUserSettingsRepository(context, testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `userSettings flow emits default settings on initial load`() = runTest {
        val settings = repository.userSettings.first()
        assertNotNull(settings)
        assertTrue(settings.showImpactNumbersOnCanvas)
        assertTrue(settings.hapticFeedbackEnabled)
    }

    @Test
    fun `updateUnitSystem updates unit system`() = runTest {
        repository.updateSettings { it.copy(unitSystem = MeasurementUnitSystem.METRIC) }

        val updated = repository.userSettings.first()
        assertEquals(MeasurementUnitSystem.METRIC, updated.unitSystem)
    }

    @Test
    fun `updateSettings with multiple fields updates granularly without overwriting`() = runTest {
        repository.updateSettings {
            it.copy(
                unitSystem = MeasurementUnitSystem.METRIC,
                scaleUnit = MeasurementUnit.CENTIMETERS,
                distanceUnit = DistanceUnit.METERS,
                turretIncrement = TurretIncrement.MIL_TENTH
            )
        }

        val updated = repository.userSettings.first()
        assertEquals(MeasurementUnitSystem.METRIC, updated.unitSystem)
        assertEquals(MeasurementUnit.CENTIMETERS, updated.scaleUnit)
        assertEquals(DistanceUnit.METERS, updated.distanceUnit)
        assertEquals(TurretIncrement.MIL_TENTH, updated.turretIncrement)
    }

    @Test
    fun `updateShotDotStyle updates shot dot style setting`() = runTest {
        repository.updateSettings { it.copy(shotDotStyle = ShotDotStyle.SOLID_BULLET_HOLE) }

        val updated = repository.userSettings.first()
        assertEquals(ShotDotStyle.SOLID_BULLET_HOLE, updated.shotDotStyle)
    }

    @Test
    fun `resetToDefaults restores default user settings`() = runTest {
        repository.updateSettings { it.copy(unitSystem = MeasurementUnitSystem.METRIC) }
        repository.updateSettings { it.copy(shotDotStyle = ShotDotStyle.SOLID_BULLET_HOLE) }

        repository.resetToDefaults()

        val reset = repository.userSettings.first()
        assertNotNull(reset)
        assertEquals(MeasurementUnitSystem.IMPERIAL, reset.unitSystem)
        assertEquals(ShotDotStyle.RING_WITH_DOT, reset.shotDotStyle)
    }

    @Test
    fun `updateThemeMode and nightVisionColor updates and resetToDefaults restores defaults`() = runTest {
        repository.updateSettings {
            it.copy(
                themeMode = ThemeMode.NIGHT_VISION,
                nightVisionColor = NightVisionColor.AMBER
            )
        }

        val updated = repository.userSettings.first()
        assertEquals(ThemeMode.NIGHT_VISION, updated.themeMode)
        assertEquals(NightVisionColor.AMBER, updated.nightVisionColor)

        repository.resetToDefaults()

        val reset = repository.userSettings.first()
        assertEquals(ThemeMode.SYSTEM, reset.themeMode)
        assertEquals(NightVisionColor.RED, reset.nightVisionColor)
    }
}
