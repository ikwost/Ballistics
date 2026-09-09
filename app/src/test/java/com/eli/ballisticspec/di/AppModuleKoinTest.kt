package com.eli.ballisticspec.di

import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.MainActivityViewModel
import com.eli.ballisticspec.appModule
import com.eli.ballisticspec.ui.ballistics.BallisticTableViewModel
import com.eli.ballisticspec.ui.favorites.AddEditProfileViewModel
import com.eli.ballisticspec.ui.favorites.FavoritesViewModel
import com.eli.ballisticspec.ui.settings.SettingsViewModel
import com.eli.ballisticspec.ui.target.TargetAnalysisViewModel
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

        val activeSessionRepository: com.eli.ballisticspec.domain.repository.ActiveSessionRepository = koin.get()
        assertNotNull(activeSessionRepository)

        val observeActiveCalibration: com.eli.ballisticspec.domain.usecase.ObserveActiveCalibrationUseCase = koin.get()
        assertNotNull(observeActiveCalibration)

        val updateActiveCalibration: com.eli.ballisticspec.domain.usecase.UpdateActiveCalibrationUseCase = koin.get()
        assertNotNull(updateActiveCalibration)

        val resetActiveCalibration: com.eli.ballisticspec.domain.usecase.ResetActiveCalibrationUseCase = koin.get()
        assertNotNull(resetActiveCalibration)

        val sniperViewModel: com.eli.ballisticspec.feature.sniper.ui.SniperViewModel = koin.get()
        assertNotNull(sniperViewModel)
    }
}

