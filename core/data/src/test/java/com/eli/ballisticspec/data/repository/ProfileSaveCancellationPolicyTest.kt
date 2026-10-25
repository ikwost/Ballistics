package com.eli.ballisticspec.data.repository

import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.data.dao.TargetDao
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.Assert.*

class ProfileSaveCancellationPolicyTest {
    @Test fun roomSave_doesNotTurnCancellationIntoWriteFailure() = runTest {
        val dao = mockk<TargetDao>()
        every { dao.getActiveProfileStream() } returns flowOf(null)
        val cancelled = CancellationException("Room cancelled")
        coEvery { dao.replaceActiveProfile(any()) } throws cancelled
        val repository = OfflineFirstTargetRepository(dao, StandardTestDispatcher(testScheduler))
        val profile = ShootingProfile("stored", "Stored", 100f, "308_WIN", "INCHES", "MOA_QUARTER", "Rifle", "168", "2800")
        try { repository.saveShootingProfile(profile); fail("Cancellation must propagate") }
        catch (actual: CancellationException) { assertEquals(cancelled.message, actual.message) }
        coVerify(exactly = 1) { dao.replaceActiveProfile(match { it.id == profile.id && it.isActive && !it.isSession }) }
    }
}
