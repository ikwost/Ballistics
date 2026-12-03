package com.eli.ballisticspec.data.di

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.eli.ballisticspec.core.model.CaliberPreset
import com.eli.ballisticspec.core.model.DistanceUnit
import com.eli.ballisticspec.core.model.GunTypePreset
import com.eli.ballisticspec.core.model.MeasurementUnit
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.Sector
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.TurretIncrement
import com.eli.ballisticspec.core.model.VelocityUnit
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
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraphFactory
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@DependencyGraph(
    scope = AppScope::class,
    bindingContainers = [DatabaseBindings::class],
)
internal interface TestDatabaseGraph {
    val targetDao: TargetDao
    val shotTimerDao: ShotTimerDao
    val sectorDao: SectorDao
    val targetRepository: TargetRepository
    val shotTimerRepository: ShotTimerRepository
    val sectorRepository: SectorRepository

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides targetDatabase: TargetDatabase,
            @Provides @IoDispatcher ioDispatcher: CoroutineDispatcher,
        ): TestDatabaseGraph
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class DatabaseBindingsMetroTest {
    @Test
    fun databaseBindingsProvideSingletonDaosAndRepositories() = runTest {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            TargetDatabase::class.java,
        ).allowMainThreadQueries().build()
        try {
            val graph = createGraphFactory<TestDatabaseGraph.Factory>()
                .create(targetDatabase = db, ioDispatcher = Dispatchers.Unconfined)

            assertSame(graph.targetDao, graph.targetDao)
            assertSame(graph.shotTimerDao, graph.shotTimerDao)
            assertSame(graph.sectorDao, graph.sectorDao)
            assertSame(graph.targetRepository, graph.targetRepository)
            assertSame(graph.shotTimerRepository, graph.shotTimerRepository)
            assertSame(graph.sectorRepository, graph.sectorRepository)

            assertTrue(graph.targetRepository is OfflineFirstTargetRepository)
            assertTrue(graph.shotTimerRepository is OfflineFirstShotTimerRepository)
            assertTrue(graph.sectorRepository is OfflineFirstSectorRepository)

            val sector = Sector(id = "metro-sector-1", name = "Range Alpha", sortOrder = 0)
            graph.sectorRepository.saveSector(sector)
            assertEquals("Range Alpha", graph.sectorRepository.getSector("metro-sector-1")?.name)

            val profile = ShootingProfile(
                id = "metro-profile-1",
                title = "Metro 308",
                distanceYards = 500f,
                caliberName = CaliberPreset.CAL_308_WIN.name,
                unitSymbol = MeasurementUnit.INCHES.name,
                turretIncrementName = TurretIncrement.MOA_QUARTER.name,
                rifleName = "Test Rifle",
                bulletGrain = "175",
                velocityFps = "2700",
                gunTypeName = GunTypePreset.AR10.name,
                riserHeightInches = 0.5f,
                zeroDistanceYards = 100f,
                ballisticCoefficient = 0.5f,
                distanceUnitName = DistanceUnit.YARDS.name,
                velocityUnitName = VelocityUnit.FEET_PER_SECOND.name,
                timestampEpochMillis = 1000L,
            )
            assertEquals(Result.Success(Unit), graph.targetRepository.saveShootingProfile(profile))
            assertEquals(1, graph.targetRepository.getShootingProfiles().first().size)
        } finally {
            db.close()
        }
    }
}
