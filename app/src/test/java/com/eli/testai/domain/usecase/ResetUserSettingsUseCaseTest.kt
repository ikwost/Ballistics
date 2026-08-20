package com.eli.testai.domain.usecase

import com.eli.testai.domain.model.MeasurementUnitSystem
import com.eli.testai.domain.model.ShotDotStyle
import com.eli.testai.domain.model.UserSettings
import com.eli.testai.domain.repository.UserSettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

private class FakeResetUserSettingsRepository : UserSettingsRepository {
    private val _settings = MutableStateFlow(UserSettings())
    override val userSettings: StateFlow<UserSettings> = _settings
    var resetCalledCount = 0

    override suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        _settings.value = transform(_settings.value)
    }

    override suspend fun resetToDefaults() {
        resetCalledCount++
        _settings.value = UserSettings()
    }
}

class ResetUserSettingsUseCaseTest {

    private lateinit var repository: FakeResetUserSettingsRepository
    private lateinit var useCase: ResetUserSettingsUseCase

    @Before
    fun setUp() {
        repository = FakeResetUserSettingsRepository()
        useCase = ResetUserSettingsUseCase(repository)
    }

    @Test
    fun invoke_calls_resetToDefaults_on_repository() = runTest {
        repository.updateSettings {
            it.copy(
                unitSystem = MeasurementUnitSystem.METRIC,
                shotDotStyle = ShotDotStyle.SOLID_BULLET_HOLE
            )
        }
        assertEquals(MeasurementUnitSystem.METRIC, repository.userSettings.value.unitSystem)

        useCase()

        assertEquals(1, repository.resetCalledCount)
        assertEquals(MeasurementUnitSystem.IMPERIAL, repository.userSettings.value.unitSystem)
    }
}
