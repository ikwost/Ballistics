package com.eli.testai.domain.usecase

import androidx.core.net.toUri

import android.net.Uri
import com.eli.testai.data.repository.TargetRepository
import com.eli.testai.domain.model.DataError
import com.eli.testai.domain.model.Result
import kotlinx.coroutines.flow.first
import java.io.File
/**
 * Domain Use Case to delete a shooting profile, clean up associated cached image files on disk,
 * and automatically fall back active profile selection to the next most recently updated profile.
 */
class DeleteFavoriteProfileUseCase (
    private val repository: TargetRepository
) {
    suspend operator fun invoke(id: String): Result<Unit, DataError.LocalDatabase> {
        val existingProfiles = repository.getShootingProfiles().first()
        val targetProfile = existingProfiles.find { it.id == id }
        val wasActive = repository.activeProfile.value?.id == id

        // Clean up disk cache image file if applicable
        targetProfile?.imageUri?.let { uriString ->
            try {
                val uri = uriString.toUri()
                if (uri.scheme == "file" && uri.path != null) {
                    val file = File(uri.path!!)
                    if (file.exists()) {
                        file.delete()
                    }
                }
            } catch (_: Exception) {}
        }

        val deleteResult = repository.deleteShootingProfile(id)
        if (deleteResult is Result.Success) {
            if (wasActive) {
                val remainingProfiles = repository.getShootingProfiles().first()
                val nextActive = remainingProfiles
                    .filter { it.id != id }
                    .maxByOrNull { it.timestampEpochMillis }
                repository.setActiveShootingProfile(nextActive)
            }
        }

        return deleteResult
    }
}

