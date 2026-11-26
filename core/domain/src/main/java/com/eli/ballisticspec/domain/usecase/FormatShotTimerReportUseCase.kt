package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.ShotRecord
import java.util.Locale

/**
 * Domain Use Case encapsulating the generation of formatted, human-readable drill reports
 * from Shot Timer sessions.
 */
class FormatShotTimerReportUseCase {

    operator fun invoke(
        drillName: String,
        displayRifleName: String? = null,
        displayCaliberName: String? = null,
        totalTimeMs: Long,
        shotCount: Int,
        firstShotMs: Long = 0L,
        bestSplitMs: Long = 0L,
        avgSplitMs: Long = 0L,
        parTimeMillis: Long? = null,
        splits: List<ShotRecord> = emptyList(),
        stageTimeLimitMillis: Long? = null
    ): String {
        val sb = StringBuilder()
        sb.appendLine("ðŸŽ¯ BallisticSpec Shot Timer Report")
        sb.appendLine("Drill: $drillName")
        if (displayRifleName != null) {
            val caliber = displayCaliberName?.let { " ($it)" } ?: ""
            sb.appendLine("Firearm: $displayRifleName$caliber")
        }
        val totalSec = String.format(Locale.US, "%.2fs", totalTimeMs / 1000.0)
        sb.appendLine("Total Time: $totalSec | Shots: $shotCount")
        if (firstShotMs > 0) {
            val drawSec = String.format(Locale.US, "%.2fs", firstShotMs / 1000.0)
            sb.appendLine("Draw (1st Shot): $drawSec")
        }
        if (bestSplitMs > 0) {
            val bestSec = String.format(Locale.US, "%.2fs", bestSplitMs / 1000.0)
            val avgSec = String.format(Locale.US, "%.2fs", avgSplitMs / 1000.0)
            sb.appendLine("Best Split: $bestSec | Avg Split: $avgSec")
        }
        if (parTimeMillis != null) {
            val parSec = String.format(Locale.US, "%.2fs", parTimeMillis / 1000.0)
            sb.appendLine("Par Time: $parSec")
        }
        if (stageTimeLimitMillis != null) {
            val limitSec = String.format(Locale.US, "%.2fs", stageTimeLimitMillis / 1000.0)
            sb.appendLine("Time Limit: $limitSec")
        }
        sb.appendLine("\nSplits Breakdown:")
        splits.forEach { shot ->
            val splitSec = if (shot.shotNumber == 1) {
                String.format(Locale.US, "%.2fs (1st)", shot.splitTimeMillis / 1000.0)
            } else {
                String.format(Locale.US, "+%.2fs", shot.splitTimeMillis / 1000.0)
            }
            val totalTime = String.format(Locale.US, "%.2fs", shot.absoluteTimeMillis / 1000.0)
            val lateTag = if (shot.isLate) " [LATE]" else ""
            sb.appendLine("Shot #${shot.shotNumber}: $splitSec -> Total: $totalTime$lateTag")
        }
        return sb.toString()
    }
}
