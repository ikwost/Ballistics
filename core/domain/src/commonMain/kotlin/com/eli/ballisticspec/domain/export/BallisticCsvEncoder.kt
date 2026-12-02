package com.eli.ballisticspec.domain.export

import com.eli.ballisticspec.core.model.BallisticColumn
import com.eli.ballisticspec.core.model.PortableDecimalFormatter
import com.eli.ballisticspec.core.model.TrajectoryPoint

object BallisticCsvEncoder {
    fun exportToRfc4180Csv(
        points: List<TrajectoryPoint>,
        visibleColumns: List<BallisticColumn>
    ): String = encodeCsv(points, visibleColumns, distanceHeader = null)

    fun encodeLiveCsv(
        points: List<TrajectoryPoint>,
        visibleColumns: List<BallisticColumn>,
        isMetric: Boolean
    ): String = encodeCsv(
        points = points,
        visibleColumns = visibleColumns,
        distanceHeader = if (isMetric) "DISTANCE_M" else "DISTANCE_YD"
    )

    private fun encodeCsv(
        points: List<TrajectoryPoint>,
        visibleColumns: List<BallisticColumn>,
        distanceHeader: String?
    ): String {
        val sb = StringBuilder()
        sb.append(visibleColumns.joinToString(",") { column ->
            if (distanceHeader == null) {
                column.name
            } else {
                when (column) {
                    BallisticColumn.DISTANCE -> distanceHeader
                    BallisticColumn.ELEVATION_ANGLE -> "ELEVATION_ANGLE_MOA"
                    BallisticColumn.TURRET_CLICKS -> "TURRET_CLICKS_QUARTER_MOA"
                    BallisticColumn.WINDAGE_AVG -> "WINDAGE_AVG_MOA"
                    BallisticColumn.WINDAGE_GUST -> "WINDAGE_GUST_MOA"
                    BallisticColumn.MOVING_LEAD -> "MOVING_LEAD_MOA"
                    BallisticColumn.DROP_OFFSET -> "DROP_OFFSET_IN"
                    BallisticColumn.REMAINING_VELOCITY -> "REMAINING_VELOCITY_FPS"
                    BallisticColumn.MACH_NUMBER -> "MACH_NUMBER"
                    BallisticColumn.FLIGHT_TIME -> "FLIGHT_TIME_S"
                    BallisticColumn.ENERGY -> "ENERGY_J"
                    BallisticColumn.HIT_PROBABILITY -> "HIT_PROBABILITY_PCT"
                    BallisticColumn.DANGER_SPACE -> "DANGER_SPACE_YD"
                    BallisticColumn.MAX_ORDINATE -> "MAX_ORDINATE_IN"
                }
            }
        }).append("\r\n")

        for (pt in points) {
            val row = visibleColumns.joinToString(",") { col ->
                when (col) {
                    BallisticColumn.DISTANCE -> if (distanceHeader == null) {
                        PortableDecimalFormatter.formatFixedUs(pt.distance.toDouble(), 0)
                    } else {
                        pt.distance.toString()
                    }
                    BallisticColumn.ELEVATION_ANGLE -> PortableDecimalFormatter.formatFixedUs(pt.elevationMOA.toDouble(), 2)
                    BallisticColumn.TURRET_CLICKS -> "${pt.turretClicksQuarterMOA} clk"
                    BallisticColumn.WINDAGE_AVG -> PortableDecimalFormatter.formatFixedUs(pt.windageMOA.toDouble(), 2)
                    BallisticColumn.WINDAGE_GUST -> PortableDecimalFormatter.formatFixedUs(pt.windageGustMOA.toDouble(), 2)
                    BallisticColumn.MOVING_LEAD -> PortableDecimalFormatter.formatFixedUs(pt.leadMOA.toDouble(), 2)
                    BallisticColumn.DROP_OFFSET -> PortableDecimalFormatter.formatFixedUs(pt.dropInches.toDouble(), 1)
                    BallisticColumn.REMAINING_VELOCITY -> PortableDecimalFormatter.formatFixedUs(pt.remainingVelocityFps.toDouble(), 1)
                    BallisticColumn.MACH_NUMBER -> PortableDecimalFormatter.formatFixedUs(pt.machNumber.toDouble(), 2)
                    BallisticColumn.FLIGHT_TIME -> PortableDecimalFormatter.formatFixedUs((pt.flightTimeMs / 1000f).toDouble(), 3)
                    BallisticColumn.ENERGY -> PortableDecimalFormatter.formatFixedUs(pt.energyJoules.toDouble(), 0)
                    BallisticColumn.HIT_PROBABILITY -> "${PortableDecimalFormatter.formatFixedUs(pt.hitProbabilityPercent.toDouble(), 1)}%"
                    BallisticColumn.DANGER_SPACE -> PortableDecimalFormatter.formatFixedUs(pt.dangerSpaceYards.toDouble(), 1)
                    BallisticColumn.MAX_ORDINATE -> PortableDecimalFormatter.formatFixedUs(pt.maxOrdinateInches.toDouble(), 1)
                }
            }
            sb.append(row).append("\r\n")
        }
        return sb.toString()
    }
}
