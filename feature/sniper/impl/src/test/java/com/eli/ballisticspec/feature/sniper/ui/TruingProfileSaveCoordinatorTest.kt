package com.eli.ballisticspec.feature.sniper.ui

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShootingProfile
import com.eli.ballisticspec.core.model.VelocityUnit
import com.eli.ballisticspec.core.ui.AppSnackbar
import com.eli.ballisticspec.core.ui.AppSnackbarManager
import com.eli.ballisticspec.domain.repository.TargetRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.runCurrent
import org.junit.Assert.*
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class TruingProfileSaveCoordinatorTest {
    private val profile = ShootingProfile(
        id = "same-id", title = "Tagged", distanceYards = 100f, caliberName = "308_WIN",
        unitSymbol = "INCHES", turretIncrementName = "MIL_TENTH", rifleName = "Rifle",
        bulletGrain = "175", velocityFps = "792.48", ballisticCoefficient = 0.3f,
        velocityUnitName = VelocityUnit.METERS_PER_SECOND.name
    )
    private val repository = mockk<TargetRepository>()
    private val messages = AppSnackbarManager()
    private val failure = Result.Error(DataError.LocalDatabase.WRITE_FAILED)

    @Test fun `success saves exact tagged snapshot before activation`() = runTest {
        val calls = mutableListOf<String>()
        val saved = CompletableDeferred<Unit>()
        coEvery { repository.saveShootingProfile(profile) } coAnswers {
            calls += "save"; saved.await(); Result.Success(Unit)
        }
        coEvery { repository.setActiveShootingProfile(profile) } coAnswers { calls += "activate" }
        val coordinator = TruingProfileSaveCoordinator(this, repository, messages) { profile }
        coordinator.apply(profile, true)
        runCurrent()
        assertEquals(listOf("save"), calls)
        saved.complete(Unit); runCurrent()
        assertEquals(listOf("save", "activate"), calls)
        assertTrue(messages.messages.value.isEmpty())
    }

    @Test fun `save exception reports failure without activation`() = runTest {
        coEvery { repository.saveShootingProfile(any()) } throws IllegalStateException("disk")
        TruingProfileSaveCoordinator(this, repository, messages) { profile }.apply(profile, true)
        runCurrent()
        assertEquals(AppSnackbar.Sniper.ProfileSaveFailed, messages.messages.value.single().snackbar)
        coVerify(exactly = 0) { repository.setActiveShootingProfile(any()) }
    }

    @Test fun `activation exception retains committed write and reports failure`() = runTest {
        var committed: ShootingProfile? = null
        coEvery { repository.saveShootingProfile(any()) } coAnswers {
            committed = firstArg(); Result.Success(Unit)
        }
        coEvery { repository.setActiveShootingProfile(any()) } throws IllegalStateException("selection")
        TruingProfileSaveCoordinator(this, repository, messages) { profile }.apply(profile, true)
        runCurrent()
        assertEquals(profile, committed)
        assertEquals(AppSnackbar.Sniper.ProfileSaveFailed, messages.messages.value.single().snackbar)
    }

    @Test fun `retry saves same identity and exact tagged values`() = runTest {
        val writes = mutableListOf<ShootingProfile>()
        coEvery { repository.saveShootingProfile(any()) } coAnswers {
            writes += firstArg<ShootingProfile>()
            if (writes.size == 1) failure else Result.Success(Unit)
        }
        coEvery { repository.setActiveShootingProfile(any()) } returns Unit
        val coordinator = TruingProfileSaveCoordinator(this, repository, messages) { profile }
        coordinator.apply(profile, true); runCurrent()
        messages.onMessageConsumed(messages.messages.value.single().id)
        coordinator.apply(profile, true); runCurrent()
        assertEquals(listOf(profile, profile), writes)
        coVerify(exactly = 1) { repository.setActiveShootingProfile(profile) }
        assertTrue(messages.messages.value.isEmpty())
    }

    @Test fun `session-only apply writes nothing and obsoletes identical pending failure`() = runTest {
        val pending = CompletableDeferred<Unit>()
        coEvery { repository.saveShootingProfile(any()) } coAnswers { pending.await(); failure }
        val coordinator = TruingProfileSaveCoordinator(this, repository, messages) { profile }
        coordinator.apply(profile, false); runCurrent()
        coVerify(exactly = 0) { repository.saveShootingProfile(any()) }
        coordinator.apply(profile, true); runCurrent()
        coordinator.apply(profile, false)
        pending.complete(Unit); runCurrent()
        assertTrue(messages.messages.value.isEmpty())
        coVerify(exactly = 0) { repository.setActiveShootingProfile(any()) }
    }

    @Test fun `newer successful request suppresses old save failure`() = runTest {
        val pending = CompletableDeferred<Unit>()
        var calls = 0
        coEvery { repository.saveShootingProfile(any()) } coAnswers {
            if (++calls == 1) { pending.await(); failure } else Result.Success(Unit)
        }
        coEvery { repository.setActiveShootingProfile(any()) } returns Unit
        val coordinator = TruingProfileSaveCoordinator(this, repository, messages) { profile }
        coordinator.apply(profile, true); runCurrent()
        coordinator.apply(profile, true); runCurrent()
        pending.complete(Unit); runCurrent()
        coVerify(exactly = 1) { repository.setActiveShootingProfile(profile) }
        assertTrue(messages.messages.value.isEmpty())
    }

    @Test fun `profile switch during save suppresses activation and failure`() = runTest {
        for (success in listOf(false, true)) {
            val pending = CompletableDeferred<Unit>()
            var current = profile
            coEvery { repository.saveShootingProfile(any()) } coAnswers {
                pending.await(); if (success) Result.Success(Unit) else failure
            }
            val coordinator = TruingProfileSaveCoordinator(this, repository, messages) { current }
            coordinator.apply(profile, true); runCurrent()
            current = profile.copy(id = "other")
            coordinator.invalidate()
            pending.complete(Unit); runCurrent()
        }
        coVerify(exactly = 0) { repository.setActiveShootingProfile(any()) }
        assertTrue(messages.messages.value.isEmpty())
    }

    @Test fun `save cancellation propagates without feedback or activation`() = runTest {
        val cancelled = CancellationException("cancel")
        coEvery { repository.saveShootingProfile(any()) } throws cancelled
        val owner = Job()
        TruingProfileSaveCoordinator(CoroutineScope(coroutineContext + owner), repository, messages) { profile }.apply(profile, true)
        runCurrent()
        assertTrue(messages.messages.value.isEmpty())
        coVerify(exactly = 0) { repository.setActiveShootingProfile(any()) }
        owner.cancel()
    }

    @Test fun `noncooperative save returning after cancellation cannot activate or alert`() = runTest {
        val owner = Job()
        coEvery { repository.saveShootingProfile(any()) } coAnswers {
            owner.cancel(); Result.Success(Unit)
        }
        TruingProfileSaveCoordinator(CoroutineScope(coroutineContext + owner), repository, messages) { profile }.apply(profile, true)
        runCurrent()
        coVerify(exactly = 0) { repository.setActiveShootingProfile(any()) }
        assertTrue(messages.messages.value.isEmpty())
    }
}
