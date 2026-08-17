package com.eli.testai

import android.content.Context
import com.eli.testai.data.dao.TargetDao
import com.eli.testai.data.database.TargetDatabase
import com.eli.testai.data.repository.OfflineFirstTargetRepository
import com.eli.testai.data.repository.OfflineFirstUserSettingsRepository
import com.eli.testai.data.repository.TargetRepository
import com.eli.testai.data.repository.UserSettingsRepository
import com.eli.testai.data.scanner.AndroidDocumentScannerEngine
import com.eli.testai.domain.scanner.DocumentScannerEngine
import com.eli.testai.domain.scanner.TargetScannerManager
import com.eli.testai.domain.usecase.CalculateBallisticTrajectoryUseCase
import com.eli.testai.domain.usecase.CalculateShotGroupUseCase
import com.eli.testai.domain.usecase.DeleteFavoriteProfileUseCase
import com.eli.testai.domain.usecase.GetFavoritesUseCase
import com.eli.testai.domain.usecase.RotateTargetImageUseCase
import com.eli.testai.domain.usecase.SaveFavoriteProfileUseCase
import com.eli.testai.domain.usecase.SelectActiveProfileUseCase
import com.eli.testai.domain.usecase.validation.ValidateProfileInputUseCase
import com.eli.testai.ui.ballistics.BallisticTableViewModel
import com.eli.testai.ui.favorites.AddEditProfileViewModel
import com.eli.testai.ui.favorites.FavoritesViewModel
import com.eli.testai.ui.settings.SettingsViewModel
import com.eli.testai.ui.target.TargetAnalysisViewModel
import com.eli.testai.util.TargetImageFileHelper
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.core.module.dsl.factoryOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

val appModule = module {

    // DispatchersModule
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
            ioDispatcher = get(named("IoDispatcher"))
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

    // ViewModels
    viewModel { 
        BallisticTableViewModel(
            calculateBallisticTrajectoryUseCase = get(),
            targetRepository = get(),
            savedStateHandle = get()
        ) 
    }
    viewModel { 
        AddEditProfileViewModel(
            saveFavoriteProfileUseCase = get(),
            validateProfileInputUseCase = get(),
            imageFileHelper = get()
        ) 
    }
    viewModel { 
        FavoritesViewModel(
            getFavoritesUseCase = get(),
            deleteFavoriteProfileUseCase = get(),
            selectActiveProfileUseCase = get()
        ) 
    }
    viewModel { 
        SettingsViewModel(
            settingsRepository = get(),
            savedStateHandle = get()
        ) 
    }
    viewModel { 
        TargetAnalysisViewModel(
            scannerManager = get(),
            calculateShotGroupUseCase = get(),
            repository = get(),
            rotateTargetImageUseCase = get(),
            userSettingsRepository = get(),
            savedStateHandle = get()
        ) 
    }
}

