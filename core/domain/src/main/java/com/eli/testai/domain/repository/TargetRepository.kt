package com.eli.testai.domain.repository

import com.eli.testai.domain.model.DataError
import com.eli.testai.domain.model.Result
import com.eli.testai.domain.model.ShootingProfile
import com.eli.testai.domain.model.ShotGroup
import com.eli.testai.domain.model.ShotGroupResult
import com.eli.testai.domain.model.TargetCalibration
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface TargetRepository {
    val activeProfile: StateFlow<ShootingProfile?>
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

