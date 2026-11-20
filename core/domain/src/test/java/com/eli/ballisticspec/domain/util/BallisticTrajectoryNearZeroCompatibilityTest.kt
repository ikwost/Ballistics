package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import java.io.File
import java.lang.reflect.Modifier
import org.junit.Assert.assertEquals
import org.junit.Test

/** Baseline records every result/parameter/row/dense field; GREEN must preserve exact Float bits except near zero. */
class BallisticTrajectoryNearZeroCompatibilityTest {
    @Test fun metricAndImperialFullResultBitsRemainCompatible() {
        val root = generateSequence(File(System.getProperty("user.dir"))) { it.parentFile }
            .first { File(it, "AGENTS.md").exists() }
        val phase = System.getProperty("b10.capture.phase") ?: error("explicit capture phase required")
        for (unit in listOf(MeasurementUnitSystem.METRIC, MeasurementUnitSystem.IMPERIAL)) {
            for (metres in listOf(100f, 200f)) {
                val requested = if (unit == MeasurementUnitSystem.IMPERIAL) (metres / .9144).toFloat() else metres
                val result = BallisticTrajectoryMath.calculateTrajectory(BallisticTrajectoryParams(
                    muzzleVelocityMps=800f, ballisticCoefficientG1=.5f, sightHeightInches=1.5f,
                    zeroDistance=requested, unitSystem=unit, customDistances=listOf(17f, 123f, 500f)))
                val all = encode(result)
                val stable = encode(result.copy(nearZeroDistance=null))
                val stem = "b10-nearzero-full-${unit.name}-${metres.toInt()}"
                val dir = File(System.getProperty("b10.capture.dir") ?: File(root, "build/test-evidence/b10").path).apply { mkdirs() }
                val output = File(dir, "$stem-$phase-v2.snapshot")
                check(output.createNewFile()) { "immutable output exists: $output" }
                output.writeText("ALL\n$all\nSTABLE\n$stable\n", Charsets.UTF_8)
                if (phase == "green") {
                    val baseline = File(dir, "$stem-baseline-v2.snapshot").readText(Charsets.UTF_8).substringAfter("STABLE\n")
                    assertEquals("$stem all fields except nearZeroDistance", baseline, "$stable\n")
                } else check(phase == "baseline")
            }
        }
    }
    private fun encode(value: Any?): String = when (value) {
        null -> "null"
        is Float -> "FloatBits:" + value.toRawBits().toUInt().toString(16)
        is Double -> "DoubleBits:" + value.toRawBits().toULong().toString(16)
        is Enum<*> -> value.javaClass.name + ":" + value.name
        is Number, is Boolean, is String -> value.toString()
        is List<*> -> value.joinToString(prefix="[", postfix="]") { encode(it) }
        else -> value.javaClass.declaredFields.filter { !Modifier.isStatic(it.modifiers) && !it.isSynthetic }
            .sortedBy { it.name }.joinToString(prefix=value.javaClass.name+"{", postfix="}") {
                it.isAccessible=true
                it.name+"="+encode(it.get(value))
            }
    }
}
