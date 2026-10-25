package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.DataError
import com.eli.ballisticspec.core.model.Result
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.domain.repository.ShotTimerRepository
import java.lang.ref.WeakReference
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Opaque, process-local ownership. Neither this handle nor its registry retains a repository. */
class ShotTimerDraftOwnership private constructor() {
    class Owner internal constructor()
    private val stateLock = Any()
    private val mutations = Mutex()
    private var owner = Owner()
    private var restoreAllowed = true
    private var acceptedDraftId: String? = null
    private var nextMutation = 0L
    private var appliedDraftMutation = 0L
    private val restorationRevision = MutableStateFlow(0L)

    internal fun observeRestorable(drafts: Flow<ShotTimerSession?>): Flow<ShotTimerSession?> =
        combine(drafts, restorationRevision) { draft, _ -> draft }

    fun currentOwner(): Owner = synchronized(stateLock) { owner }

    /** A validated start or explicit Reset fences publication before any suspension/cleanup. */
    fun invalidate(): Owner = synchronized(stateLock) {
        owner = Owner()
        restoreAllowed = false
        owner
    }

    fun ifCurrent(expected: Owner, action: () -> Unit) = synchronized(stateLock) {
        if (owner === expected) action()
    }

    fun restoreIfAllowed(draft: ShotTimerSession, action: () -> Unit) = synchronized(stateLock) {
        if (restoreAllowed && (acceptedDraftId == null || acceptedDraftId == draft.id)) action()
    }

    private fun admit(): Long = synchronized(stateLock) { ++nextMutation }

    suspend fun saveDraft(expected: Owner, session: ShotTimerSession,
        write: suspend () -> Result<Unit, DataError.LocalDatabase>
    ): Result<Unit, DataError.LocalDatabase> {
        val ticket = admit()
        return withContext(NonCancellable) {
            mutations.withLock {
                if (synchronized(stateLock) { owner !== expected } || ticket < appliedDraftMutation) {
                    return@withLock Result.Success(Unit)
                }
                val result = write()
                if (result is Result.Success) {
                    appliedDraftMutation = ticket
                    synchronized(stateLock) {
                        if (owner === expected) {
                            acceptedDraftId = session.id
                            restoreAllowed = true
                            restorationRevision.value++
                        }
                    }
                }
                result
            }
        }
    }

    suspend fun saveSession(write: suspend () -> Result<Unit, DataError.LocalDatabase>): Result<Unit, DataError.LocalDatabase> =
        withContext(NonCancellable) { mutations.withLock { write() } }

    suspend fun clear(write: suspend () -> Result<Unit, DataError.LocalDatabase>): Result<Unit, DataError.LocalDatabase> {
        val ticket = admit()
        return withContext(NonCancellable) {
            mutations.withLock {
                if (ticket < appliedDraftMutation) return@withLock Result.Success(Unit)
                val result = write()
                if (result is Result.Success) appliedDraftMutation = ticket
                result
            }
        }
    }

    /** Save completion only removes its own still-current draft; a new stage keeps ownership. */
    suspend fun clearIfOwned(expected: Owner, write: suspend () -> Result<Unit, DataError.LocalDatabase>): Result<Unit, DataError.LocalDatabase>? =
        withContext(NonCancellable) {
            mutations.withLock {
                if (synchronized(stateLock) { owner !== expected }) return@withLock null
                val ticket = admit()
                val result = write()
                if (result is Result.Success) {
                    appliedDraftMutation = ticket
                    synchronized(stateLock) { if (owner === expected) restoreAllowed = false }
                }
                result
            }
        }

    companion object {
        private data class Entry(val repository: WeakReference<ShotTimerRepository>, val ownership: ShotTimerDraftOwnership)
        private val entries = mutableListOf<Entry>()
        @Synchronized
        fun forRepository(repository: ShotTimerRepository): ShotTimerDraftOwnership {
            entries.removeAll { it.repository.get() == null }
            return entries.firstOrNull { it.repository.get() === repository }?.ownership
                ?: ShotTimerDraftOwnership().also { entries += Entry(WeakReference(repository), it) }
        }
    }
}
