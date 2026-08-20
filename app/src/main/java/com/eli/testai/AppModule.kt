package com.eli.testai

import com.eli.testai.data.dao.TargetDao
import com.eli.testai.data.database.TargetDatabase
import com.eli.testai.data.repository.OfflineFirstTargetRepository
import com.eli.testai.data.repository.OfflineFirstUserSettingsRepository
import com.eli.testai.data.scanner.AndroidDocumentScannerEngine
import com.eli.testai.data.util.TargetImageFileHelper
import com.eli.testai.domain.repository.TargetRepository
import com.eli.testai.domain.repository.UserSettingsRepository
import com.eli.testai.domain.scanner.DocumentScannerEngine
import com.eli.testai.domain.scanner.TargetScannerManager
import com.eli.testai.domain.usecase.CalculateBallisticTrajectoryUseCase
import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import com.eli.testai.domain.usecase.CleanUpTempImageUseCase
import com.eli.testai.domain.usecase.DeleteFavoriteProfileUseCase
import com.eli.testai.domain.usecase.GetFavoritesUseCase
import com.eli.testai.domain.usecase.GetProfileByIdUseCase
import com.eli.testai.domain.usecase.GetShootingProfilesUseCase
import com.eli.testai.domain.usecase.ManageScannerUseCase
import com.eli.testai.domain.usecase.ObserveActiveProfileUseCase
import com.eli.testai.domain.usecase.ObserveScannerStateUseCase
import com.eli.testai.domain.usecase.ObserveUserSettingsUseCase
import com.eli.testai.domain.usecase.ResetUserSettingsUseCase
import com.eli.testai.domain.usecase.RotateTargetImageUseCase
import com.eli.testai.domain.usecase.SaveFavoriteProfileUseCase
import com.eli.testai.domain.usecase.SaveTargetSessionUseCase
import com.eli.testai.domain.usecase.SelectActiveProfileUseCase
import com.eli.testai.domain.usecase.UpdateUserSettingsUseCase
import com.eli.testai.domain.usecase.validation.ValidateProfileInputUseCase
import com.eli.testai.ui.ballistics.BallisticTableViewModel
import com.eli.testai.ui.ballistics.BallisticUseCases
import com.eli.testai.ui.favorites.AddEditProfileUseCases
import com.eli.testai.ui.favorites.AddEditProfileViewModel
import com.eli.testai.ui.favorites.FavoritesUseCases
import com.eli.testai.ui.favorites.FavoritesViewModel
import com.eli.testai.ui.settings.SettingsUseCases
import com.eli.testai.ui.settings.SettingsViewModel
import com.eli.testai.ui.target.TargetAnalysisViewModel
import com.eli.testai.ui.target.TargetUseCases
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

val appModule = module {

    // DispatchersModule
    single<CoroutineDispatcher> { Dispatchers.IO }
    single<CoroutineDispatcher>(named("IoDispatcher")) { Dispatchers.IO }
    single<CoroutineDispatcher>(named("DefaultDispatcher")) { Dispatchers.Default }
    single<CoroutineScope>(named("ApplicationScope")) { 
        CoroutineScope(SupervisorJob() + get<CoroutineDispatcher>(named("IoDispatcher"))) 
    }

    // DatabaseModule
    single<TargetDatabase> { TargetDatabase.getDatabase(androidContext()) }
    single<TargetDao> { get<TargetDatabase>().targetDao() }

    // SettingsModule
    single<UserSettingsRepository> { 
        OfflineFirstUserSettingsRepository(
            context = androidContext(),
            ioDispatcher = get(named("IoDispatcher")),
            repositoryScope = get(named("ApplicationScope"))
        ) 
    }

    // ScannerModule
    single<DocumentScannerEngine> { 
        AndroidDocumentScannerEngine(
            context = androidContext(),
            ioDispatcher = get(named("IoDispatcher"))
        ) 
    }

    // RepositoryModule (TargetRepository)
    single<TargetRepository> { 
        OfflineFirstTargetRepository(
            targetDao = get(),
            ioDispatcher = get(named("IoDispatcher")),
            repositoryScope = get(named("ApplicationScope"))
        ) 
    }

    // Utilities / Managers
    factory { TargetImageFileHelper(context = androidContext(), ioDispatcher = get(named("IoDispatcher"))) }
    factory { TargetScannerManager(scannerEngine = get()) }

    // UseCases
    factory { CalculateBallisticTrajectoryUseCase(defaultDispatcher = get(named("DefaultDispatcher"))) }
    factory { CalculateShotGroupUseCase(defaultDispatcher = get(named("DefaultDispatcher"))) }
    factoryOf(::DeleteFavoriteProfileUseCase)
    factoryOf(::GetFavoritesUseCase)
    factoryOf(::RotateTargetImageUseCase)
    factoryOf(::SaveFavoriteProfileUseCase)
    factoryOf(::SelectActiveProfileUseCase)
    factoryOf(::ValidateProfileInputUseCase)
    factoryOf(::ObserveActiveProfileUseCase)
    factoryOf(::GetProfileByIdUseCase)
    factory { CleanUpTempImageUseCase(ioDispatcher = get(named("IoDispatcher"))) }
    factoryOf(::ObserveUserSettingsUseCase)
    factoryOf(::UpdateUserSettingsUseCase)
    factoryOf(::ResetUserSettingsUseCase)
    factoryOf(::GetShootingProfilesUseCase)
    factoryOf(::SaveTargetSessionUseCase)
    factoryOf(::ObserveScannerStateUseCase)
    factoryOf(::ManageScannerUseCase)

    // Aggregated UseCases
    factory {
        BallisticUseCases(
            calculateBallisticTrajectory = get(),
            observeActiveProfile = get()
        )
    }
    factory {
        AddEditProfileUseCases(
            saveFavoriteProfile = get(),
            validateProfileInput = get(),
            getProfileById = get(),
            cleanUpTempImage = get()
        )
    }
    factory {
        FavoritesUseCases(
            getFavorites = get(),
            selectActiveProfile = get(),
            deleteFavoriteProfile = get()
        )
    }
    factory {
        SettingsUseCases(
            observeUserSettings = get(),
            updateUserSettings = get(),
            resetUserSettings = get()
        )
    }
    factory {
        TargetUseCases(
            calculateShotGroup = get(),
            rotateTargetImage = get(),
            observeActiveProfile = get(),
            getShootingProfiles = get(),
            selectActiveProfile = get(),
            saveTargetSession = get(),
            observeUserSettings = get(),
            observeScannerState = get(),
            manageScanner = get()
        )
    }
    factory {
        MainActivityUseCases(
            observeUserSettings = get()
        )
    }

    // ViewModels
    viewModelOf(::BallisticTableViewModel)
    viewModelOf(::AddEditProfileViewModel)
    viewModelOf(::FavoritesViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::TargetAnalysisViewModel)
    viewModelOf(::MainActivityViewModel)
}
