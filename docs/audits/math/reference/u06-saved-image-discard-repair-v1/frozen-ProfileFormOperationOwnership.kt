package com.eli.ballisticspec.ui.favorites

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
    private val imageRecords = mutableListOf<ImageRecord>()
    private val authorizedSaves = mutableListOf<SaveAttempt>()

    class ImageRecord internal constructor(val uri: String, internal val generation: Any) {
        internal var reservation: SaveAttempt? = null
    }

    class SaveAttempt internal constructor(
        internal val generation: Any,
        internal val revision: Any,
        val state: AddEditProfileUiState,
        val images: List<ImageRecord>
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
            edit(current).also { updated -> recordImageReplacement(current.selectedImageUri, updated.selectedImageUri) }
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
        // Captured save records remain owned by the authorized save itself.
        imageRecords.clear()
    }

    fun recordImageReplacement(oldUri: String?, newUri: String?) {
        if (oldUri != null && oldUri != newUri &&
            imageRecords.none { it.generation === generation && it.uri == oldUri }) {
            imageRecords.add(ImageRecord(oldUri, generation))
        }
    }

    fun captureSave(state: AddEditProfileUiState): SaveAttempt? {
        if (!ready || initializer != null || busy != null) return null
        val snapshot = state.copy(mvTempTable = state.mvTempTable.map { it.copy() })
        val records = imageRecords.filter {
            it.generation === generation && it.reservation == null && it.uri != snapshot.selectedImageUri
        }
        return SaveAttempt(generation, revision, snapshot, records).also { attempt ->
            records.forEach { it.reservation = attempt }
            busy = attempt
            success = null
            authorizedSaves.add(attempt)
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

    fun imageCleaned(record: ImageRecord) {
        imageRecords.remove(record)
    }

    /** Recheck before each delete; obsolete generations retain files conservatively. */
    fun canCleanImage(attempt: SaveAttempt, record: ImageRecord, selectedUri: String?): Boolean =
        record.reservation === attempt && record.generation === generation &&
            attempt.generation === generation && ready && initializer == null &&
            record.uri != selectedUri && authorizedSaves.none { it.state.selectedImageUri == record.uri }

    /** Only this attempt can release its busy flag, even after later edits. */
    fun finishSave(attempt: SaveAttempt): Boolean {
        attempt.images.forEach { if (it.reservation === attempt) it.reservation = null }
        authorizedSaves.remove(attempt)
        if (busy !== attempt) return false
        busy = null
        return true
    }

    fun discardImages(selectedUri: String?, baselineUri: String?): List<String> {
        val discarded = imageRecords.filter { it.reservation == null }.map { it.uri }.toMutableList()
        if (selectedUri != null && selectedUri != baselineUri) discarded.add(selectedUri)
        val retained = authorizedSaves.mapNotNull { it.state.selectedImageUri }.toSet()
        return discarded.distinct().filterNot { it == baselineUri || it in retained }
    }
}
