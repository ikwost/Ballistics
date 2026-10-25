package com.eli.ballisticspec.data.repository

import android.net.Uri
import com.eli.ballisticspec.data.util.TargetImageFileHelper
import com.eli.ballisticspec.domain.repository.CameraTempImage
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository

/** Delegates the established acquisition fallback and nullable camera policy unchanged. */
class AndroidImageAcquisitionRepository(
    private val imageFileHelper: TargetImageFileHelper
) : ImageAcquisitionRepository {
    override suspend fun copyUriToCache(sourceUriString: String, prefix: String): String =
        imageFileHelper.copyUriToCacheFile(Uri.parse(sourceUriString), prefix).toString()

    override fun createCameraTempImage(): CameraTempImage? =
        imageFileHelper.createCameraTempUri()?.let { (file, captureUri) ->
            CameraTempImage(Uri.fromFile(file).toString(), captureUri.toString())
        }
}
