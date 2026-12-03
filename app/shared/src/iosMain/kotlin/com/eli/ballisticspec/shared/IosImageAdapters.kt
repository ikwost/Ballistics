@file:OptIn(ExperimentalForeignApi::class)

package com.eli.ballisticspec.shared

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.domain.repository.CameraTempImage
import com.eli.ballisticspec.domain.repository.ImageAcquisitionRepository
import com.eli.ballisticspec.domain.repository.ImageFileRepository
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSNumber
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUUID
import platform.Foundation.NSUserDomainMask
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.numberWithBool
import platform.Foundation.writeToFile

internal fun defaultIosImageCacheDirectory(): String {
    val cachesDir = NSFileManager.defaultManager.URLForDirectory(
        directory = NSCachesDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = true,
        error = null,
    )?.path?.trimEnd('/') ?: NSTemporaryDirectory().trimEnd('/')
    return "$cachesDir/target_images"
}

internal fun siblingIosImageCacheDirectory(databasePath: String): String {
    val parent = databasePath.substringBeforeLast('/', missingDelimiterValue = "")
    return if (parent.isNotBlank()) "$parent/target_images" else defaultIosImageCacheDirectory()
}

/**
 * Apple Foundation [ImageFileRepository] managing target and profile image copies inside an
 * isolated, backup-excluded iOS cache directory.
 */
class IosImageFileRepository(
    cacheDirectoryPath: String = defaultIosImageCacheDirectory(),
) : ImageFileRepository {
    private val normalizedCacheDir: String = cacheDirectoryPath.trimEnd('/')

    override suspend fun deleteTempImage(uriString: String?) {
        withContext(Dispatchers.Default) {
            val localPath = resolveLocalPath(uriString) ?: return@withContext
            if (localPath.contains("/../") || localPath.endsWith("/..")) return@withContext
            if (!localPath.startsWith("$normalizedCacheDir/")) return@withContext
            val fm = NSFileManager.defaultManager
            if (fm.fileExistsAtPath(localPath)) {
                fm.removeItemAtPath(localPath, error = null)
            }
        }
    }

    override suspend fun copyUriToCache(
        sourceUriString: String,
        prefix: String,
    ): Result<String, DataError.LocalDatabase> = withContext(Dispatchers.Default) {
        val sourcePath = resolveLocalPath(sourceUriString)
            ?: return@withContext Result.Error(DataError.LocalDatabase.WRITE_FAILED)
        val fm = NSFileManager.defaultManager
        if (!fm.fileExistsAtPath(sourcePath)) {
            return@withContext Result.Error(DataError.LocalDatabase.WRITE_FAILED)
        }
        val sourceData = NSData.dataWithContentsOfFile(sourcePath)
        if (sourceData == null || sourceData.length == 0uL) {
            return@withContext Result.Error(DataError.LocalDatabase.WRITE_FAILED)
        }
        if (!ensureCacheDirectoryExists()) {
            return@withContext Result.Error(DataError.LocalDatabase.WRITE_FAILED)
        }

        val safePrefix = sanitizePrefix(prefix)
        val ext = extractSupportedExtension(sourcePath)
        val destPath = "$normalizedCacheDir/${safePrefix}${NSUUID().UUIDString}.$ext"
        val written = sourceData.writeToFile(destPath, atomically = true)
        if (!written) {
            return@withContext Result.Error(DataError.LocalDatabase.WRITE_FAILED)
        }
        excludeFromBackup(destPath)
        val fileUri = NSURL.fileURLWithPath(destPath).absoluteString ?: "file://$destPath"
        Result.Success(fileUri)
    }

    internal fun createCameraTempImageInternal(): CameraTempImage? {
        if (!ensureCacheDirectoryExists()) return null
        val destPath = "$normalizedCacheDir/camera_capture_${NSUUID().UUIDString}.jpg"
        val created = NSFileManager.defaultManager.createFileAtPath(
            path = destPath,
            contents = null,
            attributes = null,
        )
        if (!created) return null
        excludeFromBackup(destPath)
        val fileUri = NSURL.fileURLWithPath(destPath).absoluteString ?: "file://$destPath"
        return CameraTempImage(fileUriString = fileUri, captureUriString = fileUri)
    }

    private fun ensureCacheDirectoryExists(): Boolean {
        val fm = NSFileManager.defaultManager
        val created = if (fm.fileExistsAtPath(normalizedCacheDir)) {
            true
        } else {
            fm.createDirectoryAtPath(
                path = normalizedCacheDir,
                withIntermediateDirectories = true,
                attributes = null,
                error = null,
            )
        }
        if (created) {
            excludeFromBackup(normalizedCacheDir)
        }
        return created
    }

    private fun excludeFromBackup(path: String) {
        NSURL.fileURLWithPath(path).setResourceValue(
            value = NSNumber.numberWithBool(true),
            forKey = NSURLIsExcludedFromBackupKey,
            error = null,
        )
    }

    private fun resolveLocalPath(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("file://")) {
            return NSURL.URLWithString(trimmed)?.path ?: trimmed.removePrefix("file://")
        }
        if (trimmed.contains("://")) return null
        return trimmed
    }

    private fun sanitizePrefix(prefix: String): String =
        prefix.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank { "target_photo_" }

    private fun extractSupportedExtension(path: String): String {
        val ext = path.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        return if (ext in setOf("jpg", "jpeg", "png", "heic", "webp")) ext else "jpg"
    }
}

/**
 * iOS [ImageAcquisitionRepository] backed by [IosImageFileRepository].
 * Preserves the original source URI unchanged when a cache copy cannot be produced.
 */
class IosImageAcquisitionRepository(
    private val imageFileRepository: IosImageFileRepository = IosImageFileRepository(),
) : ImageAcquisitionRepository {
    override suspend fun copyUriToCache(sourceUriString: String, prefix: String): String =
        when (val result = imageFileRepository.copyUriToCache(sourceUriString, prefix)) {
            is Result.Success -> result.data
            is Result.Error -> sourceUriString
        }

    override fun createCameraTempImage(): CameraTempImage? =
        imageFileRepository.createCameraTempImageInternal()
}
