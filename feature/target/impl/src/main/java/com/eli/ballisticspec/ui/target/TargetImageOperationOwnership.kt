package com.eli.ballisticspec.ui.target

import android.content.IntentSender

/** Fresh physical binding. Logical registration identity is saveable, authority is not. */
internal class TargetImageLease(val registrationId: String = java.util.UUID.randomUUID().toString()) {
    var deliver: ((TargetImageAuthorization, TargetImagePayload) -> Unit)? = null
    var ready = false
}

internal class TargetImageAuthorization internal constructor(internal val lease: TargetImageLease?)
internal enum class TargetImageContract { GALLERY, FALLBACK, SCANNER, CAMERA, PERMISSION }
internal sealed interface TargetImagePayload {
    data class Image(val uri: String?, val scanner: Boolean = false) : TargetImagePayload
    data class Camera(val success: Boolean, val uri: String?) : TargetImagePayload
    data class Permission(val granted: Boolean) : TargetImagePayload
    data class ReadyIntentSender(val sender: IntentSender) : TargetImagePayload
    data class Failure(val message: String) : TargetImagePayload
}
internal data class TargetImageRequest(val authorization: TargetImageAuthorization, val cameraUri: String? = null)

/** Main-owned logical records never retain physical launcher/context/scope closures after detach. */
internal class TargetImageOperationOwnership {
    private class Registration(var binding: TargetImageLease?) {
        val pending = mutableMapOf<TargetImageContract, TargetImageRequest>()
        val queued = mutableListOf<Pair<TargetImageAuthorization, TargetImagePayload>>()
    }
    private val registrations = mutableMapOf<String, Registration>()
    private var current: TargetImageAuthorization? = null
    fun <T> serialized(block: () -> T): T = block()
    fun register(lease: TargetImageLease) {
        val record = registrations.getOrPut(lease.registrationId) { Registration(null) }
        record.binding?.takeIf { it !== lease }?.let { it.deliver = null; it.ready = false }
        record.binding = lease
    }
    fun release(lease: TargetImageLease, changingConfigurations: Boolean = false) {
        lease.deliver = null
        lease.ready = false
        val record = registrations[lease.registrationId] ?: return
        if (record.binding !== lease) return
        if (changingConfigurations) record.binding = null
        else {
            registrations.remove(lease.registrationId)
            if (current?.lease?.registrationId == lease.registrationId) current = null
        }
    }
    fun revoke() {
        current = null
        registrations.values.forEach { it.pending.clear(); it.queued.clear() }
    }
    fun begin(lease: TargetImageLease? = null): TargetImageAuthorization? {
        if (lease != null && registrations[lease.registrationId]?.binding !== lease) return null
        revoke()
        return TargetImageAuthorization(lease).also { current = it }
    }
    private fun eligible(authorization: TargetImageAuthorization): Boolean =
        current === authorization && (authorization.lease == null || registrations.containsKey(authorization.lease.registrationId))
    fun accept(authorization: TargetImageAuthorization, block: () -> Unit) {
        if (eligible(authorization)) block()
    }
    fun promote(authorization: TargetImageAuthorization, binding: TargetImageLease?, block: () -> Unit) {
        if (binding == null) accept(authorization, block)
        else if (registrations[binding.registrationId]?.binding === binding) accept(authorization, block)
    }
    fun pending(lease: TargetImageLease, contract: TargetImageContract, request: TargetImageRequest?) {
        val record = registrations[lease.registrationId] ?: return
        if (record.binding !== lease) return
        if (request == null) record.pending.remove(contract)
        else if (eligible(request.authorization)) record.pending[contract] = request
    }
    fun result(lease: TargetImageLease, contract: TargetImageContract, payload: TargetImagePayload) {
        val record = registrations[lease.registrationId] ?: return
        if (record.binding !== lease) return
        val request = record.pending.remove(contract) ?: return
        val actual = if (payload is TargetImagePayload.Camera) payload.copy(uri = request.cameraUri) else payload
        submit(lease.registrationId, request.authorization, actual)
    }
    fun submit(id: String, authorization: TargetImageAuthorization, payload: TargetImagePayload) {
        if (!eligible(authorization)) return
        val record = registrations[id] ?: return
        record.queued += authorization to payload
        drain(record)
    }
    fun ready(lease: TargetImageLease) {
        val record = registrations[lease.registrationId] ?: return
        if (record.binding !== lease) return
        lease.ready = true
        drain(record)
    }
    private fun drain(record: Registration) {
        val binding = record.binding ?: return
        if (!binding.ready) return
        while (record.queued.isNotEmpty()) {
            val (authorization, payload) = record.queued.removeAt(0)
            if (eligible(authorization)) binding.deliver?.invoke(authorization, payload)
        }
    }
}

internal data class ReadyTargetImageBinding(val lease: TargetImageLease) : TargetAnalysisUiAction
internal data class SetTargetImagePending(val lease: TargetImageLease, val contract: TargetImageContract, val request: TargetImageRequest?) : TargetAnalysisUiAction
internal data class SubmitTargetImageResult(val lease: TargetImageLease, val contract: TargetImageContract, val payload: TargetImagePayload) : TargetAnalysisUiAction
internal data class SubmitTargetImageSdk(val registrationId: String, val authorization: TargetImageAuthorization, val payload: TargetImagePayload) : TargetAnalysisUiAction
internal data class RegisterTargetImageLease(val lease: TargetImageLease) : TargetAnalysisUiAction
internal data class ReleaseTargetImageLease(val lease: TargetImageLease, val changingConfigurations: Boolean = false) : TargetAnalysisUiAction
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
    val uri: String,
    val binding: TargetImageLease? = authorization.lease
) : TargetAnalysisUiAction
