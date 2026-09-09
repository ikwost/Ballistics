package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.ShotDotStyle
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

private class FakeUpdateUserSettingsRepository : UserSettingsRepository {
    private val _settings = MutableStateFlow(UserSettings())
    override val userSettings: StateFlow<UserSettings> = _settings

    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        _settings.value = transform(_settings.value)
    }

    override suspend fun resetToDefaults() {
        _settings.value = UserSettings()
    }
}

class UpdateUserSettingsUseCaseTest {

    private lateinit var repository: FakeUpdateUserSettingsRepository
    private lateinit var useCase: UpdateUserSettingsUseCase

    @Before
    fun setUp() {
        repository = FakeUpdateUserSettingsRepository()
        useCase = UpdateUserSettingsUseCase(repository)
    }

    @Test
    fun invoke_applies_transformation_to_user_settings() = runTest {
        assertEquals(MeasurementUnitSystem.IMPERIAL, repository.userSettings.value.unitSystem)
        assertEquals(ShotDotStyle.RING_WITH_DOT, repository.userSettings.value.shotDotStyle)

        useCase { current ->
            current.copy(
                unitSystem = MeasurementUnitSystem.METRIC,
                shotDotStyle = ShotDotStyle.SOLID_BULLET_HOLE,
                hapticFeedbackEnabled = false
            )
        }

        val updated = repository.userSettings.value
        assertEquals(MeasurementUnitSystem.METRIC, updated.unitSystem)
        assertEquals(ShotDotStyle.SOLID_BULLET_HOLE, updated.shotDotStyle)
        assertFalse(updated.hapticFeedbackEnabled)
    }
}
