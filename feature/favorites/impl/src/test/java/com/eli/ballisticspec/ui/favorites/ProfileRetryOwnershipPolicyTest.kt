package com.eli.ballisticspec.ui.favorites

import org.junit.Test
import org.junit.Assert.*

class ProfileRetryOwnershipPolicyTest {
    @Test fun genericPersistenceFailure_allowsRetry_butFieldErrorsStillBlock() {
        val retryable = AddEditProfileUiState(
            profileTitle = "Retry",
            nameErrorResId = com.eli.ballisticspec.core.common.R.string.err_profile_save_failed
        )
        assertTrue(retryable.isSaveEnabled)
        assertFalse(retryable.copy(velocityErrorResId = 1).isSaveEnabled)
        assertFalse(retryable.copy(nameErrorResId = 1).isSaveEnabled)
        assertFalse(retryable.copy(isSaving = true).isSaveEnabled)
    }
    @Test fun failedNewSave_keepsIdentityAcrossEdit_andResetCreatesNewIdentity() {
        val ownership = ProfileFormOperationOwnership()
        val state = AddEditProfileUiState(profileTitle = "First")
        val token = checkNotNull(ownership.beginInitialization(null))
        ownership.completeInitialization(token, state)
        val first = checkNotNull(ownership.captureSave(state))
        ownership.finishSave(first)
        ownership.recordEdit { it.copy(profileTitle = "Edited") }
        val retry = checkNotNull(ownership.captureSave(state.copy(profileTitle = "Edited")))
        assertEquals(first.persistenceId, retry.persistenceId)
        assertNull(retry.state.id)
        ownership.finishSave(retry)
        ownership.reset()
        val nextToken = checkNotNull(ownership.beginInitialization(null))
        ownership.completeInitialization(nextToken, state)
        val next = checkNotNull(ownership.captureSave(state))
        assertNotEquals(first.persistenceId, next.persistenceId)
    }
}
