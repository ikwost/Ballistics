package com.eli.ballisticspec.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository

/** Implemented by the Android Application class to expose non-singleton [ImageAcquisitionRepository] instances. */
interface ImageAcquisitionDependenciesProvider {
    val imageAcquisitionRepository: ImageAcquisitionRepository
}

/** Optional Compose override for [ImageAcquisitionRepository] (used by isolated Compose tests/previews). */
val LocalImageAcquisitionRepository = staticCompositionLocalOf<ImageAcquisitionRepository?> { null }

@Composable
fun rememberImageAcquisitionRepository(): ImageAcquisitionRepository {
    val override = LocalImageAcquisitionRepository.current
    if (override != null) return override
    val appContext = LocalContext.current.applicationContext
    return remember(appContext) {
        (appContext as? ImageAcquisitionDependenciesProvider)?.imageAcquisitionRepository
            ?: error(
                "ImageAcquisitionRepository must be provided via LocalImageAcquisitionRepository " +
                    "or Application implementing ImageAcquisitionDependenciesProvider"
            )
    }
}
