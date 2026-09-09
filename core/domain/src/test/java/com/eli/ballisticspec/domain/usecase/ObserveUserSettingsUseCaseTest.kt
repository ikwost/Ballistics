package com.eli.ballisticspec.domain.usecase

import app.cash.turbine.test
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import com.eli.ballisticspec.core.model.UserSettings
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

private class FakeUserSettingsRepository : UserSettingsRepository {
    private val _settings = MutableStateFlow(UserSettings())
    override val userSettings: StateFlow<UserSettings> = _settings

    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        _settings.value = transform(_settings.value)
    }

    override suspend fun resetToDefaults() {
        _settings.value = UserSettings()
    }
}

class ObserveUserSettingsUseCaseTest {

    private lateinit var repository: FakeUserSettingsRepository
    private lateinit var useCase: ObserveUserSettingsUseCase

    @Before
    fun setUp() {
        repository = FakeUserSettingsRepository()
        useCase = ObserveUserSettingsUseCase(repository)
    }

    @Test
    fun invoke_observes_user_settings_state_flow() = runTest {
        useCase().test {
            val initial = awaitItem()
            assertEquals(MeasurementUnitSystem.IMPERIAL, initial.unitSystem)

            repository.updateSettings { it.copy(unitSystem = MeasurementUnitSystem.METRIC) }
            val updated = awaitItem()
            assertEquals(MeasurementUnitSystem.METRIC, updated.unitSystem)

            cancelAndIgnoreRemainingEvents()
        }
    }
}
