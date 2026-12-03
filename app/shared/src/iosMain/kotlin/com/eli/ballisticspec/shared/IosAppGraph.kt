package com.eli.ballisticspec.shared

import com.eli.ballisticspec.core.preferences.data.UserSettingsAppearancePreferencesAdapter
import com.eli.ballisticspec.core.preferences.data.createPortableUserSettingsRepository
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.data.database.TargetDatabase
import com.eli.ballisticspec.data.database.createIosTargetDatabase
import com.eli.ballisticspec.data.di.DatabaseBindings
import com.eli.ballisticspec.data.di.NetworkBindings
import com.eli.ballisticspec.domain.ble.BlePeripheralRepository
import com.eli.ballisticspec.domain.di.ApplicationScope
import com.eli.ballisticspec.domain.di.CoroutinesBindings
import com.eli.ballisticspec.domain.di.IoDispatcher
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository
import com.eli.ballisticspec.domain.repository.ImageFileRepository
import com.eli.ballisticspec.domain.repository.UserSettingsRepository
import com.eli.ballisticspec.domain.scanner.DocumentScannerEngine
import com.eli.ballisticspec.domain.sensor.DeviceSensorRepository
import com.eli.ballisticspec.shottimer.service.ShotTimerController
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.createGraphFactory
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask
import kotlin.concurrent.Volatile

/** Process-lifetime Metro dependency graph entry point for the native iOS host. */
interface IosAppGraph : SharedAppGraph {
    /** Cancels graph-owned store work and closes Room only if it was opened. */
    suspend fun close()
}

internal data class IosStoragePaths(
    val databasePath: String,
    val userSettingsPath: String,
)

internal class IosDatabaseLifecycle {
    @Volatile
    private var database: TargetDatabase? = null

    fun open(databasePath: String): TargetDatabase =
        database ?: createIosTargetDatabase(dbFilePath = databasePath).also { opened ->
            database = opened
        }

    fun closeIfOpened() {
        database?.close()
        database = null
    }
}

@BindingContainer
internal object IosDataBindings {
    @SingleIn(AppScope::class)
    @Provides
    fun provideIosTargetDatabase(
        paths: IosStoragePaths,
        databaseLifecycle: IosDatabaseLifecycle,
    ): TargetDatabase = databaseLifecycle.open(paths.databasePath)

    @SingleIn(AppScope::class)
    @Provides
    fun provideIosUserSettingsRepository(
        paths: IosStoragePaths,
        @ApplicationScope applicationScope: CoroutineScope,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): UserSettingsRepository = createPortableUserSettingsRepository(
        absolutePath = paths.userSettingsPath,
        ownerScope = applicationScope,
        ioDispatcher = ioDispatcher,
    )

    @SingleIn(AppScope::class)
    @Provides
    fun provideIosAppearancePreferencesRepository(
        userSettingsRepository: UserSettingsRepository,
    ): AppearancePreferencesRepository =
        UserSettingsAppearancePreferencesAdapter(userSettingsRepository)
}

@DependencyGraph(
    scope = AppScope::class,
    bindingContainers = [
        CoroutinesBindings::class,
        DatabaseBindings::class,
        NetworkBindings::class,
        SharedAppearanceBindings::class,
        IosDataBindings::class,
    ],
)
internal interface MetroIosAppGraph : SharedAppGraph {
    @ApplicationScope
    val applicationScope: CoroutineScope

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(
            @Provides storagePaths: IosStoragePaths,
            @Provides databaseLifecycle: IosDatabaseLifecycle,
            @Provides blePeripheralRepository: BlePeripheralRepository,
            @Provides deviceSensorRepository: DeviceSensorRepository,
            @Provides documentScannerEngine: DocumentScannerEngine,
            @Provides imageAcquisitionRepository: ImageAcquisitionRepository,
            @Provides imageFileRepository: ImageFileRepository,
            @Provides shotTimerController: ShotTimerController,
        ): MetroIosAppGraph
    }
}

private class ManagedIosAppGraph(
    private val delegate: MetroIosAppGraph,
    private val databaseLifecycle: IosDatabaseLifecycle,
) : IosAppGraph, SharedAppGraph by delegate {
    override suspend fun close() {
        delegate.applicationScope.coroutineContext[Job]?.cancelAndJoin()
        databaseLifecycle.closeIfOpened()
    }
}

/** Factory constructing the iOS Metro graph around Swift-provided hardware port adapters. */
object IosAppGraphFactory {
    @OptIn(ExperimentalForeignApi::class)
    fun create(
        blePeripheralRepository: BlePeripheralRepository,
        deviceSensorRepository: DeviceSensorRepository,
        documentScannerEngine: DocumentScannerEngine,
        imageAcquisitionRepository: ImageAcquisitionRepository,
        imageFileRepository: ImageFileRepository,
        shotTimerController: ShotTimerController,
    ): IosAppGraph {
        val applicationSupportPath = checkNotNull(
            NSFileManager.defaultManager.URLForDirectory(
                directory = NSApplicationSupportDirectory,
                inDomain = NSUserDomainMask,
                appropriateForURL = null,
                create = true,
                error = null,
            )?.path
        ) { "Could not open the iOS Application Support directory" }.trimEnd('/')

        return createForPaths(
            databasePath = "$applicationSupportPath/${TargetDatabase.DATABASE_NAME}",
            userSettingsPath = "$applicationSupportPath/user_settings.json",
            blePeripheralRepository = blePeripheralRepository,
            deviceSensorRepository = deviceSensorRepository,
            documentScannerEngine = documentScannerEngine,
            imageAcquisitionRepository = imageAcquisitionRepository,
            imageFileRepository = imageFileRepository,
            shotTimerController = shotTimerController,
        )
    }

    internal fun createForPaths(
        databasePath: String,
        userSettingsPath: String,
        blePeripheralRepository: BlePeripheralRepository,
        deviceSensorRepository: DeviceSensorRepository,
        documentScannerEngine: DocumentScannerEngine,
        imageAcquisitionRepository: ImageAcquisitionRepository,
        imageFileRepository: ImageFileRepository,
        shotTimerController: ShotTimerController,
    ): IosAppGraph {
        val databaseLifecycle = IosDatabaseLifecycle()
        val delegate = createGraphFactory<MetroIosAppGraph.Factory>().create(
            storagePaths = IosStoragePaths(
                databasePath = databasePath,
                userSettingsPath = userSettingsPath,
            ),
            databaseLifecycle = databaseLifecycle,
            blePeripheralRepository = blePeripheralRepository,
            deviceSensorRepository = deviceSensorRepository,
            documentScannerEngine = documentScannerEngine,
            imageAcquisitionRepository = imageAcquisitionRepository,
            imageFileRepository = imageFileRepository,
            shotTimerController = shotTimerController,
        )
        return ManagedIosAppGraph(
            delegate = delegate,
            databaseLifecycle = databaseLifecycle,
        )
    }
}
