package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.MvTempNode
import com.eli.ballisticspec.core.model.UnitConverterUtil

object MvTempInterpolator {

    /**
     * Interpolates or extrapolates muzzle velocity in FPS based on temperature in Celsius.
     *
     * @param table List of (temperatureCelsius, velocityFps) nodes.
     * @param targetTempCelsius Ambient or powder temperature to query.
     * @param fallbackVelocityFps Muzzle velocity used when the table is empty.
     * @param sensitivityFpsPerF Powder temperature sensitivity factor (fps/°F) used for linear fallback.
     */
    fun interpolateVelocity(
        table: List<MvTempNode>,
        targetTempCelsius: Float,
        fallbackVelocityFps: Float,
        sensitivityFpsPerF: Float = 0f
    ): Float {
        if (table.isEmpty()) {
            if (sensitivityFpsPerF == 0f) return fallbackVelocityFps
            val targetTempF = UnitConverterUtil.celsiusToFahrenheit(targetTempCelsius)
            // 59°F (15°C) is standard baseline temperature
            return fallbackVelocityFps + (targetTempF - 59f) * sensitivityFpsPerF
        }

        val sorted = table.sortedBy { it.temperatureCelsius }
        if (sorted.size == 1) {
            val node = sorted.first()
            if (sensitivityFpsPerF == 0f) return node.velocityFps
            val targetTempF = UnitConverterUtil.celsiusToFahrenheit(targetTempCelsius)
            val nodeTempF = UnitConverterUtil.celsiusToFahrenheit(node.temperatureCelsius)
            return node.velocityFps + (targetTempF - nodeTempF) * sensitivityFpsPerF
        }

        // Exact match
        sorted.find { kotlin.math.abs(it.temperatureCelsius - targetTempCelsius) < 0.001f }?.let {
            return it.velocityFps
        }

        // Extrapolate below minimum temperature
        if (targetTempCelsius < sorted.first().temperatureCelsius) {
            val n0 = sorted[0]
            val n1 = sorted[1]
            val slope = (n1.velocityFps - n0.velocityFps) / (n1.temperatureCelsius - n0.temperatureCelsius)
            return n0.velocityFps + (targetTempCelsius - n0.temperatureCelsius) * slope
        }

        // Extrapolate above maximum temperature
        if (targetTempCelsius > sorted.last().temperatureCelsius) {
            val nPrev = sorted[sorted.size - 2]
            val nLast = sorted.last()
            val slope = (nLast.velocityFps - nPrev.velocityFps) / (nLast.temperatureCelsius - nPrev.temperatureCelsius)
            return nLast.velocityFps + (targetTempCelsius - nLast.temperatureCelsius) * slope
        }

        // Interpolate between nodes
        for (i in 0 until sorted.size - 1) {
            val nA = sorted[i]
            val nB = sorted[i + 1]
            if (targetTempCelsius in nA.temperatureCelsius..nB.temperatureCelsius) {
                val tDiff = nB.temperatureCelsius - nA.temperatureCelsius
                if (tDiff == 0f) return nA.velocityFps
                val ratio = (targetTempCelsius - nA.temperatureCelsius) / tDiff
                return nA.velocityFps + ratio * (nB.velocityFps - nA.velocityFps)
            }
        }

        return fallbackVelocityFps
    }
}
