package com.eli.testai.data.di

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
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.qualifier.named
import org.koin.dsl.module

val dataModule = module {
    // Dispatchers
    single<CoroutineDispatcher> { Dispatchers.IO }
    single<CoroutineDispatcher>(named("IoDispatcher")) { Dispatchers.IO }
    single<CoroutineDispatcher>(named("DefaultDispatcher")) { Dispatchers.Default }
    single<CoroutineScope>(named("ApplicationScope")) {
        CoroutineScope(SupervisorJob() + get<CoroutineDispatcher>(named("IoDispatcher")))
    }

    // Database & DAOs
    single<TargetDatabase> { TargetDatabase.getDatabase(androidContext()) }
    single<TargetDao> { get<TargetDatabase>().targetDao() }
    single<ShotTimerDao> { get<TargetDatabase>().shotTimerDao() }

    // Repositories
    single<UserSettingsRepository> {
        OfflineFirstUserSettingsRepository(
            context = androidContext(),
            ioDispatcher = get(named("IoDispatcher"))
        )
    }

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

    // Helpers
    factory { TargetImageFileHelper(context = androidContext(), ioDispatcher = get(named("IoDispatcher"))) }
}
