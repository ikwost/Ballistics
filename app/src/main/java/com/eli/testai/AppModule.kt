package com.eli.testai

import com.eli.testai.core.ui.AppSnackbarManager
import com.eli.testai.data.dao.ShotTimerDao
import com.eli.testai.data.dao.TargetDao
import com.eli.testai.data.database.TargetDatabase
import com.eli.testai.data.repository.AndroidImageFileRepository
import com.eli.testai.data.repository.DefaultActiveSessionRepository
import com.eli.testai.data.repository.OfflineFirstShotTimerRepository
import com.eli.testai.data.repository.OfflineFirstTargetRepository
import com.eli.testai.data.repository.OfflineFirstUserSettingsRepository
import com.eli.testai.data.scanner.AndroidDocumentScannerEngine
import com.eli.testai.data.util.TargetImageFileHelper
import com.eli.testai.domain.repository.ActiveSessionRepository
import com.eli.testai.domain.repository.ImageFileRepository
import com.eli.testai.domain.repository.ShotTimerRepository
import com.eli.testai.domain.repository.TargetRepository
import com.eli.testai.domain.repository.UserSettingsRepository
import com.eli.testai.domain.scanner.DocumentScannerEngine
import com.eli.testai.domain.usecase.AddTargetGroupUseCase
import com.eli.testai.domain.usecase.AddTargetImpactUseCase
import com.eli.testai.domain.usecase.ApplyUnitSystemPresetUseCase
import com.eli.testai.domain.usecase.CalculateBallisticTrajectoryUseCase
import com.eli.testai.domain.usecase.CalculateRiserSightHeightUseCase
import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import com.eli.testai.domain.usecase.CalculateShotSplitsUseCase
import com.eli.testai.domain.usecase.ChangeTargetDistanceUnitUseCase
import com.eli.testai.domain.usecase.ChangeTargetGunTypeUseCase
import com.eli.testai.domain.usecase.ChangeTargetMeasurementUnitUseCase
import com.eli.testai.domain.usecase.ChangeTargetTurretIncrementUseCase
import com.eli.testai.domain.usecase.ChangeTargetVelocityUnitUseCase
import com.eli.testai.domain.usecase.CleanUpTempImageUseCase
import com.eli.testai.domain.usecase.ClearShotTimerDraftUseCase
import com.eli.testai.domain.usecase.ClearTargetImpactsUseCase
import com.eli.testai.domain.usecase.CropTargetDocumentUseCase
import com.eli.testai.domain.usecase.DeleteFavoriteProfileUseCase
import com.eli.testai.domain.usecase.DeleteShotTimerSessionUseCase
import com.eli.testai.domain.usecase.GetFavoritesUseCase
import com.eli.testai.domain.usecase.GetProfileByIdUseCase
import com.eli.testai.domain.usecase.GetShootingProfilesUseCase
import com.eli.testai.domain.usecase.GetShotTimerSessionByIdUseCase
import com.eli.testai.domain.usecase.ImportTargetImageUseCase
import com.eli.testai.domain.usecase.ObserveActiveCalibrationUseCase
import com.eli.testai.domain.usecase.ObserveActiveProfileUseCase
import com.eli.testai.domain.usecase.ObserveLatestShotTimerDraftUseCase
import com.eli.testai.domain.usecase.ObserveShotTimerSessionsUseCase
import com.eli.testai.domain.usecase.ObserveUserSettingsUseCase
import com.eli.testai.domain.usecase.ResetActiveCalibrationUseCase
import com.eli.testai.domain.usecase.ResetUserSettingsUseCase
import com.eli.testai.domain.usecase.RotateTargetImageUseCase
import com.eli.testai.domain.usecase.SaveFavoriteProfileUseCase
import com.eli.testai.domain.usecase.SaveShotTimerDraftUseCase
import com.eli.testai.domain.usecase.SaveShotTimerSessionUseCase
import com.eli.testai.domain.usecase.SaveTargetSessionUseCase
import com.eli.testai.domain.usecase.SelectActiveProfileUseCase
import com.eli.testai.domain.usecase.SetTargetAimPointUseCase
import com.eli.testai.domain.usecase.UndoTargetImpactUseCase
import com.eli.testai.domain.usecase.UpdateActiveCalibrationUseCase
import com.eli.testai.domain.usecase.UpdateTargetImpactUseCase
import com.eli.testai.domain.usecase.UpdateUnitPreferencesUseCase
import com.eli.testai.domain.usecase.UpdateUserSettingsUseCase
import com.eli.testai.domain.usecase.ValidateAnalysisModeTransitionUseCase
import com.eli.testai.domain.usecase.validation.ValidateProfileInputUseCase
import com.eli.testai.domain.usecase.CalculateHitFactorUseCase
import com.eli.testai.domain.usecase.CalculateTacticalBreakEvenUseCase
import com.eli.testai.feature.hitfactor.ui.HitFactorUseCases
import com.eli.testai.feature.hitfactor.ui.HitFactorViewModel
import com.eli.testai.shottimer.ui.ShotTimerUseCases
import com.eli.testai.shottimer.ui.ShotTimerViewModel
import com.eli.testai.shottimer.ui.history.ShotTimerHistoryViewModel
import com.eli.testai.ui.ballistics.BallisticTableViewModel
import com.eli.testai.ui.ballistics.BallisticUseCases
import com.eli.testai.ui.favorites.AddEditProfileUseCases
import com.eli.testai.ui.favorites.AddEditProfileViewModel
import com.eli.testai.ui.favorites.FavoritesUseCases
import com.eli.testai.ui.favorites.FavoritesViewModel
import com.eli.testai.ui.settings.SettingsUseCases
import com.eli.testai.ui.settings.SettingsViewModel
import com.eli.testai.ui.target.TargetAnalysisViewModel
import com.eli.testai.ui.target.TargetScannerManager
import com.eli.testai.ui.target.TargetUseCases
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

val appModule = module {

    // Global App Message Manager
    singleOf(::AppSnackbarManager)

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
    single<ShotTimerDao> { get<TargetDatabase>().shotTimerDao() }

    // SettingsModule
    single<UserSettingsRepository> { 
        OfflineFirstUserSettingsRepository(
            context = androidContext(),
            ioDispatcher = get(named("IoDispatcher"))
        ) 
    }

    // File / Scanner Module
    single<ImageFileRepository> {
        AndroidImageFileRepository(
            context = androidContext(),
            ioDispatcher = get(named("IoDispatcher"))
        )
    }
    single<DocumentScannerEngine> { 
        AndroidDocumentScannerEngine(
            context = androidContext(),
            ioDispatcher = get(named("IoDispatcher"))
        ) 
    }

    // RepositoryModule (TargetRepository & ActiveSessionRepository & ShotTimerRepository)
    single<TargetRepository> { 
        OfflineFirstTargetRepository(
            targetDao = get(),
            ioDispatcher = get(named("IoDispatcher"))
        ) 
    }
    single<ShotTimerRepository> {
        OfflineFirstShotTimerRepository(
            shotTimerDao = get(),
            ioDispatcher = get(named("IoDispatcher"))
        )
    }
    single<ActiveSessionRepository> { DefaultActiveSessionRepository() }


    // Utilities / UI Stateholders
    factory { TargetImageFileHelper(context = androidContext(), ioDispatcher = get(named("IoDispatcher"))) }
    factoryOf(::TargetScannerManager)

    // UseCases (Stateless singletons for instant zero-allocation resolution on navigation)
    single { CalculateBallisticTrajectoryUseCase(defaultDispatcher = get(named("DefaultDispatcher"))) }
    single { CalculateShotGroupUseCase(defaultDispatcher = get(named("DefaultDispatcher"))) }
    singleOf(::DeleteFavoriteProfileUseCase)
    singleOf(::GetFavoritesUseCase)
    singleOf(::RotateTargetImageUseCase)
    singleOf(::SaveFavoriteProfileUseCase)
    singleOf(::SelectActiveProfileUseCase)
    singleOf(::ValidateProfileInputUseCase)
    singleOf(::ObserveActiveProfileUseCase)
    singleOf(::GetProfileByIdUseCase)
    singleOf(::CleanUpTempImageUseCase)
    singleOf(::ObserveUserSettingsUseCase)
    singleOf(::UpdateUserSettingsUseCase)
    singleOf(::ResetUserSettingsUseCase)
    singleOf(::GetShootingProfilesUseCase)
    singleOf(::SaveTargetSessionUseCase)
    singleOf(::ObserveActiveCalibrationUseCase)
    singleOf(::UpdateActiveCalibrationUseCase)
    singleOf(::ResetActiveCalibrationUseCase)
    singleOf(::UpdateUnitPreferencesUseCase)
    singleOf(::ApplyUnitSystemPresetUseCase)
    singleOf(::ChangeTargetVelocityUnitUseCase)
    singleOf(::ChangeTargetMeasurementUnitUseCase)
    singleOf(::ChangeTargetDistanceUnitUseCase)
    singleOf(::ValidateAnalysisModeTransitionUseCase)
    singleOf(::ChangeTargetTurretIncrementUseCase)
    single { CropTargetDocumentUseCase(scannerEngine = get(), ioDispatcher = get(named("IoDispatcher"))) }
    singleOf(::CalculateRiserSightHeightUseCase)
    singleOf(::ChangeTargetGunTypeUseCase)
    singleOf(::AddTargetImpactUseCase)
    singleOf(::UpdateTargetImpactUseCase)
    singleOf(::UndoTargetImpactUseCase)
    singleOf(::ClearTargetImpactsUseCase)
    singleOf(::SetTargetAimPointUseCase)
    singleOf(::AddTargetGroupUseCase)
    single { ImportTargetImageUseCase(imageFileRepository = get(), ioDispatcher = get(named("IoDispatcher"))) }
    singleOf(::ObserveShotTimerSessionsUseCase)
    singleOf(::GetShotTimerSessionByIdUseCase)
    singleOf(::SaveShotTimerSessionUseCase)
    singleOf(::DeleteShotTimerSessionUseCase)
    singleOf(::SaveShotTimerDraftUseCase)
    singleOf(::ObserveLatestShotTimerDraftUseCase)
    singleOf(::ClearShotTimerDraftUseCase)
    singleOf(::CalculateShotSplitsUseCase)
    singleOf(::CalculateHitFactorUseCase)
    singleOf(::CalculateTacticalBreakEvenUseCase)
    singleOf(::HitFactorUseCases)

    // Aggregated UseCases
    single {
        ShotTimerUseCases(
            saveSession = get(),
            saveDraft = get(),
            clearDraft = get(),
            observeLatestDraft = get(),
            calculateShotSplits = get(),
            selectActiveProfile = get(),
            getShootingProfiles = get(),
            observeActiveProfile = get(),
            observeUserSettings = get(),
            observeSessions = get(),
            deleteSession = get()
        )
    }
    single {
        BallisticUseCases(
            calculateBallisticTrajectory = get(),
            observeActiveProfile = get(),
            observeUserSettings = get(),
            observeActiveCalibration = get()
        )
    }
    single {
        AddEditProfileUseCases(
            saveFavoriteProfile = get(),
            validateProfileInput = get(),
            getProfileById = get(),
            cleanUpTempImage = get(),
            observeActiveCalibration = get(),
            observeUserSettings = get()
        )
    }
    single {
        FavoritesUseCases(
            getFavorites = get(),
            selectActiveProfile = get(),
            deleteFavoriteProfile = get()
        )
    }
    single {
        SettingsUseCases(
            observeUserSettings = get(),
            updateUserSettings = get(),
            resetUserSettings = get(),
            changeTargetMeasurementUnit = get(),
            changeTargetDistanceUnit = get(),
            changeTargetTurretIncrement = get(),
            changeTargetVelocityUnit = get(),
            applyUnitSystemPreset = get()
        )
    }
    single {
        TargetUseCases(
            calculateShotGroup = get(),
            rotateTargetImage = get(),
            observeActiveProfile = get(),
            getShootingProfiles = get(),
            selectActiveProfile = get(),
            saveTargetSession = get(),
            observeUserSettings = get(),
            updateUserSettings = get(),
            observeActiveCalibration = get(),
            updateActiveCalibration = get(),
            resetActiveCalibration = get(),
            changeTargetMeasurementUnit = get(),
            changeTargetDistanceUnit = get(),
            validateAnalysisModeTransition = get(),
            changeTargetTurretIncrement = get(),
            cropTargetDocument = get(),
            calculateRiserSightHeight = get(),
            changeTargetGunType = get(),
            addTargetImpact = get(),
            updateTargetImpact = get(),
            undoTargetImpact = get(),
            clearTargetImpacts = get(),
            setTargetAimPoint = get(),
            addTargetGroup = get(),
            importTargetImage = get()
        )
    }
    single {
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
    viewModelOf(::ShotTimerViewModel)
    viewModelOf(::ShotTimerHistoryViewModel)
    viewModelOf(::HitFactorViewModel)
}