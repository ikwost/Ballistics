package com.eli.ballisticspec.shottimer.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.eli.ballisticspec.core.common.R
import com.eli.ballisticspec.core.model.DrillPreset
import com.eli.ballisticspec.core.model.RangeEnvironment
import com.eli.ballisticspec.core.model.ShotRecord
import com.eli.ballisticspec.core.model.ShotTimerSession
import com.eli.ballisticspec.core.model.TimerOperatingMode
import com.eli.ballisticspec.core.model.TimerState
import com.eli.ballisticspec.core.ui.mapper.displayNameRes
import kotlinx.coroutines.delay
import java.util.Locale
import java.util.UUID

internal fun ShotTimerService.createShotRecord(
    peakRms: Float,
    absoluteTimeMs: Long,
    lastAbsoluteTimeMs: Long?,
    shotNumber: Int
): ShotRecord {
    val splitTimeMs = if (lastAbsoluteTimeMs == null) {
        absoluteTimeMs
    } else {
        maxOf(0L, absoluteTimeMs - lastAbsoluteTimeMs)
    }
    val parLimit = currentParTimeMs
    val isLate = parLimit != null && absoluteTimeMs > parLimit
    val deltaToPar = if (parLimit != null) absoluteTimeMs - parLimit else null
    return ShotRecord(
        id = UUID.randomUUID().toString(),
        sessionId = currentSessionId,
        shotNumber = shotNumber,
        splitTimeMillis = splitTimeMs,
        absoluteTimeMillis = absoluteTimeMs,
        peakRms = peakRms,
        isLate = isLate,
        deltaToParMillis = deltaToPar
    )
}

internal suspend fun executeStandbyDelay(
    delayMs: Long,
    updateState: (TimerState) -> Unit
) {
    if (delayMs <= 0) return
    val startDelayTime = android.os.SystemClock.elapsedRealtime()
    val endDelayTime = startDelayTime + delayMs
    updateState(TimerState.Delay(delayMs, delayMs))
    while (true) {
        val now = android.os.SystemClock.elapsedRealtime()
        val remaining = endDelayTime - now
        if (remaining <= 0) break
        val sleepTime = minOf(100L, remaining)
        delay(sleepTime)
        val updatedRemaining = maxOf(0L, endDelayTime - android.os.SystemClock.elapsedRealtime())
        updateState(TimerState.Delay(updatedRemaining, delayMs))
    }
}

internal fun ShotTimerService.handleStartStageIntent(intent: Intent) {
    val delayMs = intent.getLongExtra(ShotTimerService.EXTRA_DELAY_MS, 0L)
    val sensitivity = intent.getFloatExtra(ShotTimerService.EXTRA_SENSITIVITY, 0.80f)
    val lockoutMs = intent.getIntExtra(ShotTimerService.EXTRA_LOCKOUT_MS, 100)
    val parTimeMs = if (intent.hasExtra(ShotTimerService.EXTRA_PAR_TIME_MS)) intent.getLongExtra(ShotTimerService.EXTRA_PAR_TIME_MS, 0L) else null
    val stageTimeLimitMs = if (intent.hasExtra(ShotTimerService.EXTRA_STAGE_TIME_LIMIT_MS)) intent.getLongExtra(ShotTimerService.EXTRA_STAGE_TIME_LIMIT_MS, 0L) else null
    val envName = intent.getStringExtra(ShotTimerService.EXTRA_RANGE_ENV) ?: RangeEnvironment.OUTDOOR_FAST.name
    val modeName = intent.getStringExtra(ShotTimerService.EXTRA_OPERATING_MODE) ?: TimerOperatingMode.LIVE_FIRE.name
    val targetShots = if (intent.hasExtra(ShotTimerService.EXTRA_TARGET_SHOTS)) intent.getIntExtra(ShotTimerService.EXTRA_TARGET_SHOTS, 0).takeIf { it > 0 } else null
    val presetName = intent.getStringExtra(ShotTimerService.EXTRA_DRILL_PRESET) ?: DrillPreset.FREE_PRACTICE.name
    val rangeEnvironment = try { RangeEnvironment.valueOf(envName) } catch (_: Exception) { RangeEnvironment.OUTDOOR_FAST }
    val operatingMode = try { TimerOperatingMode.valueOf(modeName) } catch (_: Exception) { TimerOperatingMode.LIVE_FIRE }
    val drillPreset = try { DrillPreset.valueOf(presetName) } catch (_: Exception) { DrillPreset.FREE_PRACTICE }

    startTimerStage(
        delayMs = delayMs,
        sensitivity = sensitivity,
        lockoutMs = lockoutMs,
        parTimeMs = parTimeMs,
        rangeEnvironment = rangeEnvironment,
        operatingMode = operatingMode,
        targetShots = targetShots,
        drillPreset = drillPreset,
        stageTimeLimitMs = stageTimeLimitMs
    )
}

internal fun ShotTimerService.buildDraftSession(
    stoppedShots: List<ShotRecord>,
    totalTime: Long
): ShotTimerSession {
    val metrics = calculateShotSplits.calculate(stoppedShots)
    val drillTitle = getString(currentDrillPreset.displayNameRes)
    val shotSuffix = getString(R.string.shot_timer_session_shot_count_format, stoppedShots.size)
    return ShotTimerSession(
        id = currentSessionId,
        title = "$drillTitle $shotSuffix",
        timestampEpochMillis = System.currentTimeMillis(),
        totalTimeMillis = totalTime,
        shotCount = stoppedShots.size,
        firstShotMillis = metrics.firstShotMs,
        averageSplitMillis = metrics.avgSplitMs,
        bestSplitMillis = metrics.bestSplitMs,
        worstSplitMillis = metrics.worstSplitMs,
        parTimeMillis = currentParTimeMs,
        sensitivityThreshold = shotDetector.sensitivityThreshold,
        echoLockoutMs = shotDetector.echoLockoutMs,
        rangeEnvironment = shotDetector.rangeEnvironment,
        operatingMode = shotDetector.operatingMode,
        drillPreset = currentDrillPreset,
        isDraft = true,
        shots = stoppedShots,
        stageTimeLimitMillis = currentStageTimeLimitMs
    )
}

internal fun ShotTimerService.removeForegroundNotification() {
    val manager = getSystemService(NotificationManager::class.java)
    manager?.cancel(ShotTimerService.NOTIFICATION_ID)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        stopForeground(Service.STOP_FOREGROUND_REMOVE)
    } else {
        @Suppress("DEPRECATION")
        stopForeground(true)
    }
}

internal fun ShotTimerService.acquireWakeLock() {
    val lock = wakeLock ?: (getSystemService(Context.POWER_SERVICE) as? PowerManager)
        ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "BallisticSpec:ShotTimerWakeLock")
        ?.apply { setReferenceCounted(false) }
        ?.also { wakeLock = it }
    lock?.acquire(30 * 60 * 1000L) // Refresh 30 minutes max lease
}

internal fun ShotTimerService.releaseWakeLock() {
    try {
        wakeLock?.let {
            if (it.isHeld) it.release()
        }
    } catch (_: Exception) {}
    wakeLock = null
}

internal fun ShotTimerService.createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            ShotTimerService.CHANNEL_ID,
            getString(R.string.notification_channel_shot_timer),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_shot_timer_desc)
        }
        val manager = getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(channel)
    }
}

internal fun ShotTimerService.startForegroundServiceNotification() {
    val notification = buildNotification(0, 0L)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        startForeground(ShotTimerService.NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
    } else {
        startForeground(ShotTimerService.NOTIFICATION_ID, notification)
    }
}

internal fun ShotTimerService.updateNotification(shotCount: Int, elapsedMs: Long, force: Boolean = false) {
    val nowMs = android.os.SystemClock.elapsedRealtime()
    if (!force && lastNotificationUpdateMs > 0L && (nowMs - lastNotificationUpdateMs) < 350L) {
        return
    }
    lastNotificationUpdateMs = nowMs
    val manager = getSystemService(NotificationManager::class.java)
    manager?.notify(ShotTimerService.NOTIFICATION_ID, buildNotification(shotCount, elapsedMs))
}

internal fun ShotTimerService.buildNotification(shotCount: Int, elapsedMs: Long): Notification {
    val stopIntent = Intent(this, ShotTimerService::class.java).apply { action = ShotTimerService.ACTION_STOP }
    val stopPendingIntent = PendingIntent.getService(this, 1, stopIntent, PendingIntent.FLAG_IMMUTABLE)

    val contentIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("app://timer")).apply {
        setPackage(packageName)
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentPendingIntent = PendingIntent.getActivity(
        this,
        0,
        contentIntent,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    val seconds = elapsedMs / 1000.0
    val contentText = getString(R.string.shot_timer_notification_content_format, shotCount, String.format(Locale.US, "%.2f", seconds))

    return NotificationCompat.Builder(this, ShotTimerService.CHANNEL_ID)
        .setContentTitle(getString(R.string.notification_shot_timer_title))
        .setContentText(contentText)
        .setSmallIcon(R.drawable.ic_launcher_foreground)
        .setContentIntent(contentPendingIntent)
        .setOngoing(true)
        .addAction(R.drawable.ic_launcher_foreground, getString(R.string.notification_action_stop), stopPendingIntent)
        .build()
}
