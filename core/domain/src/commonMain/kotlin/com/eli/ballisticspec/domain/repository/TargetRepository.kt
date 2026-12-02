package com.eli.ballisticspec.domain.repository

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.ShotGroup
import com.eli.ballisticspec.core.model.ShotGroupResult
import com.eli.ballisticspec.core.model.TargetCalibration
import kotlinx.coroutines.flow.Flow

interface TargetRepository {
    val activeProfile: Flow<ShootingProfile?>
    suspend fun setActiveShootingProfile(profile: ShootingProfile?)
    fun getShootingProfiles(): Flow<List<ShootingProfile>>
    suspend fun saveShootingProfile(profile: ShootingProfile): Result<Unit, DataError.LocalDatabase>
    suspend fun saveTargetSession(
        calibration: TargetCalibration,
        activeResult: ShotGroupResult?,
        groups: List<ShotGroup>
    ): Result<Unit, DataError.LocalDatabase>
    suspend fun deleteShootingProfile(id: String): Result<Unit, DataError.LocalDatabase>
}
