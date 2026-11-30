package com.eli.ballisticspec.domain.test

internal class CooperativeCancellationProbe(
    private val cancelOnHit: Int? = null,
    private val onTriggerCancel: () -> Unit = {}
) {
    init {
        require(cancelOnHit == null || cancelOnHit > 0) {
            "cancelOnHit must be positive when specified: $cancelOnHit"
        }
    }

    var hits: Int = 0
        private set

    var cancelTriggered: Boolean = false
        private set

    fun recordHit(checkActive: () -> Unit = {}) {
        hits++
        if (cancelOnHit != null && hits == cancelOnHit) {
            cancelTriggered = true
            onTriggerCancel()
        }
        checkActive()
    }
}
