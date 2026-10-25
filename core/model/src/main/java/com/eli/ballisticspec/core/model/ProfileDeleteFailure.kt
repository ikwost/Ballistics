package com.eli.ballisticspec.core.model

/** Process-local retry information; completed deletion must never be repeated. */
data class ProfileDeleteRetryContext(
    val deletedProfileId: String,
    val deleteCompleted: Boolean = false,
    val fallbackResolved: Boolean = false,
    val fallbackProfileId: String? = null,
    val observedActiveProfileId: String? = null,
    val activeProfileObserved: Boolean = false
)

data class ProfileDeleteFailure(val retryContext: ProfileDeleteRetryContext)
