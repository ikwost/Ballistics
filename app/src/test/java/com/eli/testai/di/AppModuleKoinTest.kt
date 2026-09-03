package com.eli.testai.di

import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.eli.testai.MainActivityViewModel
import com.eli.testai.appModule
import com.eli.testai.ui.ballistics.BallisticTableViewModel
import com.eli.testai.ui.favorites.AddEditProfileViewModel
import com.eli.testai.ui.favorites.FavoritesViewModel
import com.eli.testai.ui.settings.SettingsViewModel
import com.eli.testai.ui.target.TargetAnalysisViewModel
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.parameter.parametersOf
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppModuleKoinTest {

    @Before
    fun setUp() {
        GlobalContext.stopKoin()
        GlobalContext.startKoin {
            androidContext(ApplicationProvider.getApplicationContext())
            modules(appModule)
        }
    }

    @After
    fun tearDown() {
        GlobalContext.stopKoin()
    }

    @Test
    fun verify_all_viewmodels_can_be_successfully_created_by_Koin() {
        val koin = GlobalContext.get()

        val addEditProfileViewModel: AddEditProfileViewModel = koin.get { parametersOf(SavedStateHandle()) }
        assertNotNull(addEditProfileViewModel)

        val favoritesViewModel: FavoritesViewModel = koin.get { parametersOf(SavedStateHandle()) }
        assertNotNull(favoritesViewModel)

        val mainActivityViewModel: MainActivityViewModel = koin.get()
        assertNotNull(mainActivityViewModel)

        val settingsViewModel: SettingsViewModel = koin.get { parametersOf(SavedStateHandle()) }
        assertNotNull(settingsViewModel)

        val ballisticTableViewModel: BallisticTableViewModel = koin.get { parametersOf(SavedStateHandle()) }
        assertNotNull(ballisticTableViewModel)

        val targetAnalysisViewModel: TargetAnalysisViewModel = koin.get { parametersOf(SavedStateHandle()) }
        assertNotNull(targetAnalysisViewModel)

        val activeSessionRepository: com.eli.testai.domain.repository.ActiveSessionRepository = koin.get()
        assertNotNull(activeSessionRepository)

        val observeActiveCalibration: com.eli.testai.domain.usecase.ObserveActiveCalibrationUseCase = koin.get()
        assertNotNull(observeActiveCalibration)

        val updateActiveCalibration: com.eli.testai.domain.usecase.UpdateActiveCalibrationUseCase = koin.get()
        assertNotNull(updateActiveCalibration)

        val resetActiveCalibration: com.eli.testai.domain.usecase.ResetActiveCalibrationUseCase = koin.get()
        assertNotNull(resetActiveCalibration)

        val sniperViewModel: com.eli.testai.feature.sniper.ui.SniperViewModel = koin.get()
        assertNotNull(sniperViewModel)
    }
}

