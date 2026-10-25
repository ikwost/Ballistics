package com.eli.ballisticspec.ui.target

/** A composition lifetime, independent of callback identity and retained ViewModel lifetime. */
internal class TargetImageLease

/** Identity represents an occurrence, including repeated selections of the same URI. */
internal class TargetImageAuthorization internal constructor(internal val lease: TargetImageLease?)

/** Serializes revocation and accepted effect bundles without cancelling already-entered saves. */
internal class TargetImageOperationOwnership {
    private val leases = mutableSetOf<TargetImageLease>()
    private var current: TargetImageAuthorization? = null

    @Synchronized fun <T> serialized(block: () -> T): T = block()
    @Synchronized fun register(lease: TargetImageLease) { leases += lease }
    @Synchronized fun release(lease: TargetImageLease) {
        leases -= lease
        if (current?.lease === lease) current = null
    }
    @Synchronized fun revoke() { current = null }
    @Synchronized fun begin(lease: TargetImageLease? = null): TargetImageAuthorization? {
        if (lease != null && lease !in leases) return null
        return TargetImageAuthorization(lease).also { current = it }
    }
    @Synchronized fun accept(authorization: TargetImageAuthorization, block: () -> Unit) {
        if (current === authorization && (authorization.lease == null || authorization.lease in leases)) block()
    }
}

internal data class RegisterTargetImageLease(val lease: TargetImageLease) : TargetAnalysisUiAction
internal data class ReleaseTargetImageLease(val lease: TargetImageLease) : TargetAnalysisUiAction
internal data class BeginTargetImageAcquisition(
    val lease: TargetImageLease,
    val receive: (TargetImageAuthorization) -> Unit
) : TargetAnalysisUiAction
internal data class RunAuthorizedTargetImageEffect(
    val authorization: TargetImageAuthorization,
    val effect: () -> Unit
) : TargetAnalysisUiAction
internal data class SelectAuthorizedTargetImage(
    val authorization: TargetImageAuthorization,
    val uri: String,
    val resetCalibration: Boolean = false
) : TargetAnalysisUiAction
internal data class PromoteAuthorizedTargetImageCopy(
    val authorization: TargetImageAuthorization,
    val uri: String
) : TargetAnalysisUiAction
