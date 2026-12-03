package com.eli.ballisticspec.data.di

import com.eli.ballisticspec.data.dao.SectorDao
import com.eli.ballisticspec.data.dao.ShotTimerDao
import com.eli.ballisticspec.data.dao.TargetDao
import com.eli.ballisticspec.data.database.TargetDatabase
import com.eli.ballisticspec.data.repository.OfflineFirstSectorRepository
import com.eli.ballisticspec.data.repository.OfflineFirstShotTimerRepository
import com.eli.ballisticspec.data.repository.OfflineFirstTargetRepository
import com.eli.ballisticspec.domain.di.IoDispatcher
import com.eli.ballisticspec.domain.repository.SectorRepository
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import com.eli.ballisticspec.domain.repository.TargetRepository
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineDispatcher

@BindingContainer
object DatabaseBindings {
    @SingleIn(AppScope::class)
    @Provides
    fun provideTargetDao(database: TargetDatabase): TargetDao = database.targetDao()

    @SingleIn(AppScope::class)
    @Provides
    fun provideShotTimerDao(database: TargetDatabase): ShotTimerDao = database.shotTimerDao()

    @SingleIn(AppScope::class)
    @Provides
    fun provideSectorDao(database: TargetDatabase): SectorDao = database.sectorDao()

    @SingleIn(AppScope::class)
    @Provides
    fun provideTargetRepository(
        targetDao: TargetDao,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): TargetRepository = OfflineFirstTargetRepository(
        targetDao = targetDao,
        ioDispatcher = ioDispatcher,
    )

    @SingleIn(AppScope::class)
    @Provides
    fun provideShotTimerRepository(
        shotTimerDao: ShotTimerDao,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): ShotTimerRepository = OfflineFirstShotTimerRepository(
        shotTimerDao = shotTimerDao,
        ioDispatcher = ioDispatcher,
    )

    @SingleIn(AppScope::class)
    @Provides
    fun provideSectorRepository(
        sectorDao: SectorDao,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): SectorRepository = OfflineFirstSectorRepository(
        sectorDao = sectorDao,
        ioDispatcher = ioDispatcher,
    )
}
