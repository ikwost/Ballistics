package com.eli.ballisticspec.ui.favorites

import java.util.UUID

/** Main-thread ownership of a form generation and its suspended operations. */
internal class ProfileFormOperationOwnership {
    private var generation = Any()
    private var revision = Any()
    private var initialized = false
    private var ready = true
    var profileId: String? = null
        private set
    private var initializer: Any? = null
    private val initializationEdits = mutableListOf<(AddEditProfileUiState) -> AddEditProfileUiState>()
    private var busy: SaveAttempt? = null
    private var success: SaveAttempt? = null
    private var newProfilePersistenceId: String? = null
    class SaveAttempt internal constructor(
        internal val generation: Any,
        internal val revision: Any,
        val state: AddEditProfileUiState,
        val persistenceId: String
    )

    fun beginInitialization(id: String?): Any? {
        if (initialized && profileId == id) return null
        reset()
        initialized = true
        profileId = id
        return Any().also { initializer = it }
    }

    fun ownsInitialization(token: Any): Boolean = initializer === token

    fun completeInitialization(token: Any, state: AddEditProfileUiState): AddEditProfileUiState {
        check(ownsInitialization(token))
        val restored = initializationEdits.fold(state) { current, edit ->
            edit(current)
        }
        initializationEdits.clear()
        initializer = null
        ready = true
        return restored.copy(isSaving = busy != null)
    }

    fun recordEdit(edit: (AddEditProfileUiState) -> AddEditProfileUiState) {
        revision = Any()
        success = null
        if (initializer != null) initializationEdits.add(edit)
    }

    fun reset() {
        generation = Any()
        revision = Any()
        initialized = false
        ready = false
        profileId = null
        initializer = null
        initializationEdits.clear()
        busy = null
        success = null
        newProfilePersistenceId = null
    }

    fun captureSave(state: AddEditProfileUiState): SaveAttempt? {
        if (!ready || initializer != null || busy != null) return null
        val snapshot = state.copy(mvTempTable = state.mvTempTable.map { it.copy() })
        val persistenceId = snapshot.id ?: newProfilePersistenceId
            ?: UUID.randomUUID().toString().also { newProfilePersistenceId = it }
        return SaveAttempt(generation, revision, snapshot, persistenceId).also { attempt ->
            busy = attempt
            success = null
        }
    }

    fun canPublish(attempt: SaveAttempt): Boolean =
        generation === attempt.generation && revision === attempt.revision && busy === attempt

    fun recordSuccess(attempt: SaveAttempt) {
        check(canPublish(attempt))
        success = attempt
    }

    fun canConsumeSuccess(): Boolean = success?.let {
        generation === it.generation && revision === it.revision
    } == true

    /** Only this attempt can release its busy flag, even after later edits. */
    fun finishSave(attempt: SaveAttempt): Boolean {
        if (busy !== attempt) return false
        busy = null
        return true
    }

}
