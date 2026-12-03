package com.eli.ballisticspec.domain.usecase

import com.eli.ballisticspec.core.model.PortableDecimalFormatter
import com.eli.ballisticspec.core.model.ShotRecord
import dev.zacsweers.metro.Inject

/**
 * Domain Use Case encapsulating the generation of formatted, human-readable drill reports
 * from Shot Timer sessions.
 */
@Inject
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
        val totalSec = "${PortableDecimalFormatter.formatFixedUs(totalTimeMs / 1000.0, 2)}s"
        sb.appendLine("Total Time: $totalSec | Shots: $shotCount")
        if (firstShotMs > 0) {
            val drawSec = "${PortableDecimalFormatter.formatFixedUs(firstShotMs / 1000.0, 2)}s"
            sb.appendLine("Draw (1st Shot): $drawSec")
        }
        if (bestSplitMs > 0) {
            val bestSec = "${PortableDecimalFormatter.formatFixedUs(bestSplitMs / 1000.0, 2)}s"
            val avgSec = "${PortableDecimalFormatter.formatFixedUs(avgSplitMs / 1000.0, 2)}s"
            sb.appendLine("Best Split: $bestSec | Avg Split: $avgSec")
        }
        if (parTimeMillis != null) {
            val parSec = "${PortableDecimalFormatter.formatFixedUs(parTimeMillis / 1000.0, 2)}s"
            sb.appendLine("Par Time: $parSec")
        }
        if (stageTimeLimitMillis != null) {
            val limitSec = "${PortableDecimalFormatter.formatFixedUs(stageTimeLimitMillis / 1000.0, 2)}s"
            sb.appendLine("Time Limit: $limitSec")
        }
        sb.appendLine("\nSplits Breakdown:")
        splits.forEach { shot ->
            val splitSec = if (shot.shotNumber == 1) {
                "${PortableDecimalFormatter.formatFixedUs(shot.splitTimeMillis / 1000.0, 2)}s (1st)"
            } else {
                "+${PortableDecimalFormatter.formatFixedUs(shot.splitTimeMillis / 1000.0, 2)}s"
            }
            val totalTime = "${PortableDecimalFormatter.formatFixedUs(shot.absoluteTimeMillis / 1000.0, 2)}s"
            val lateTag = if (shot.isLate) " [LATE]" else ""
            sb.appendLine("Shot #${shot.shotNumber}: $splitSec -> Total: $totalTime$lateTag")
        }
        return sb.toString()
    }
}
