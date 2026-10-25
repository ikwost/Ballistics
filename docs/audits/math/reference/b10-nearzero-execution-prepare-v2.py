"""Freeze the authorized execution phase before app output. Never regenerate old references."""
import hashlib, json, subprocess
from pathlib import Path
R=Path(__file__).resolve().parents[4]; H=Path(__file__).parent
def sha(b): return hashlib.sha256(b).hexdigest().upper()
def write(p,b):
    with p.open('xb') as f: f.write(b)
def jwrite(n,v): write(H/n,(json.dumps(v,indent=2)+'\n').encode())
write(H/'b10-nearzero-execution-baseline-v2.diff',subprocess.check_output(['git','diff','--binary','HEAD'],cwd=R))
write(H/'b10-nearzero-execution-status-v2.txt',subprocess.check_output(['git','status','--porcelain=v1','--untracked-files=all'],cwd=R))
docs=['docs/audits/math/'+n+'.md' for n in ['report','evidence','inventory']]+['docs/features/ballistic-table.md','docs/architecture/implementation-status.md','docs/audit-remediation.md']
for p in docs: write(H/('b10-nearzero-prefix-'+Path(p).stem+'-v2.snapshot'),(R/p).read_bytes())
math=R/'core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt'
assert sha(math.read_bytes())=='159155CF31DEC452534A84FDDADFD223FFC5A255E3D932CFD393C6BE19DAD695'
write(H/'b10-nearzero-execution-before-math-v2.snapshot',math.read_bytes())
history={p.relative_to(R).as_posix():sha(p.read_bytes()) for p in H.rglob('*') if p.is_file() and not p.name.startswith('b10-nearzero-execution') and not p.name.startswith('b10-nearzero-prefix-')}
jwrite('b10-nearzero-execution-history-pins-v2.json',history)
T=R/'core/domain/src/test/java/com/eli/ballisticspec/domain/util'
interpolation='''package com.eli.ballisticspec.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BallisticTrajectoryNearZeroInterpolationTest {
    private fun crossing(px: Float, py: Float, x: Float, y: Float, far: Float = 100f) =
        BallisticTrajectoryMath.nearZeroCrossingMeters(px, py, x, y, far)

    @Test fun interpolatesAscendingCrossing() {
        assertEquals(10.8f, crossing(10f, -.2f, 12f, .3f)!!, .000001f)
    }
    @Test fun exactCurrentLosReturnsCurrentDistance() {
        assertEquals(12f, crossing(10f, -.2f, 12f, 0f)!!, 0f)
    }
    @Test fun sameSideHasNoCrossing() {
        assertNull(crossing(10f, -.2f, 12f, -.1f))
        assertNull(crossing(10f, .1f, 12f, .2f))
    }
    @Test fun descendingCrossingIsUnavailable() { assertNull(crossing(10f, .2f, 12f, -.3f)) }
    @Test fun startingOnLosIsNotNearCrossing() { assertNull(crossing(10f, 0f, 12f, .3f)) }
    @Test fun stationaryAndBackwardDistanceAreUnavailable() {
        assertNull(crossing(12f, -.2f, 12f, .3f))
        assertNull(crossing(13f, -.2f, 12f, .3f))
    }
    @Test fun everyNonfiniteInputIsUnavailable() {
        for (bad in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            assertNull("previousX=$bad", crossing(bad, -.2f, 12f, .3f))
            assertNull("previousY=$bad", crossing(10f, bad, 12f, .3f))
            assertNull("currentX=$bad", crossing(10f, -.2f, bad, .3f))
            assertNull("currentY=$bad", crossing(10f, -.2f, 12f, bad))
            assertNull("farZero=$bad", crossing(10f, -.2f, 12f, .3f, bad))
        }
    }
    @Test fun degenerateOrdinateIsUnavailable() { assertNull(crossing(10f, 0f, 12f, 0f)) }
    @Test fun lowerBoundIsStrictAtRepresentedCrossing() {
        assertNull(crossing(0f, -1f, 1f, 1f))
        assertNull(crossing(0f, -1f, .8f, 1f))
    }
    @Test fun upperBoundIsStrictAtRepresentedCrossing() {
        assertNull(crossing(98f, -1f, 100f, 1f))
        assertNull(crossing(99f, -1f, 101f, 1f))
    }
    @Test fun eligibleEndpointDoesNotAdmitCrossingBelowLowerBound() {
        assertNull(crossing(0f, -1f, 1f, 3f))
    }
    @Test fun endpointBeyondUpperBoundStillAllowsInteriorCrossing() {
        assertEquals(98.5f, crossing(98f, -1f, 100f, 3f)!!, 0f)
    }
    @Test fun finiteOrdinateDifferenceOverflowUsesPromotedArithmetic() {
        assertEquals(11f, crossing(10f, -Float.MAX_VALUE, 12f, Float.MAX_VALUE)!!, 0f)
    }
    @Test fun finiteDistanceDifferenceOverflowUsesPromotedArithmetic() {
        assertEquals(1.0e38f, crossing(-3.0e38f, -2f, 3.0e38f, 1f, Float.MAX_VALUE)!!, 0f)
    }
}
'''
reference='''package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/** Frozen STRICT DOP853/Brent model fixtures; engineering bounds, not field accuracy. */
class BallisticTrajectoryNearZeroReferenceTest {
    @Test fun metric100MetreFixture() = verify(100f, false, 46.14285850860951, 73.25863457494908, .006214452964708696, 1.0)
    @Test fun metric200MetreFixture() = verify(200f, false, 22.134197351498173, 113.13592705890942, .07208196919615474, .25)
    @Test fun imperial100MetreEquivalent() = verify(100f, true, 46.14285850860951, 73.25863457494908, .006214452964708696, 1.0)
    @Test fun imperial200MetreEquivalent() = verify(200f, true, 22.134197351498173, 113.13592705890942, .07208196919615474, .25)
    private fun verify(metres: Float, imperial: Boolean, near: Double, apex: Double, height: Double, nearBound: Double) {
        val requested = if (imperial) (metres / .9144).toFloat() else metres
        val result = BallisticTrajectoryMath.calculateTrajectory(BallisticTrajectoryParams(
            muzzleVelocityMps=800f, ballisticCoefficientG1=.5f, sightHeightInches=1.5f,
            zeroDistance=requested, unitSystem=if (imperial) MeasurementUnitSystem.IMPERIAL else MeasurementUnitSystem.METRIC))
        val distanceScale = if (imperial) .9144 else 1.0
        val heightScale = if (imperial) .0254 else .01
        assertNotNull(result.nearZeroDistance)
        assertEquals("near", near / distanceScale, result.nearZeroDistance!!.toDouble(), nearBound / distanceScale)
        assertEquals("apex distance", apex / distanceScale, result.apexDistance.toDouble(), 1.0 / distanceScale)
        assertEquals("apex height", height / heightScale, result.apexHeightDeviation.toDouble(), .002 / heightScale)
        val zero = result.points.single { it.isZeroDistance }
        assertEquals("far ordinate", 0.0, if (imperial) zero.deviationInches.toDouble() else zero.deviationCm.toDouble(), .002 / heightScale)
        assertEquals(requested.toRawBits(), result.farZeroDistance.toRawBits())
        assertEquals(requested.toRawBits(), zero.distance.toRawBits())
    }
}
'''
capture='''package com.eli.ballisticspec.domain.util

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
                val dir = File(root, "docs/audits/math/reference")
                val output = File(dir, "$stem-$phase-v2.snapshot")
                check(output.createNewFile()) { "immutable output exists: $output" }
                output.writeText("ALL\\n$all\\nSTABLE\\n$stable\\n", Charsets.UTF_8)
                if (phase == "green") {
                    val baseline = File(dir, "$stem-baseline-v2.snapshot").readText(Charsets.UTF_8).substringAfter("STABLE\\n")
                    assertEquals("$stem all fields except nearZeroDistance", baseline, "$stable\\n")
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
'''
for name,content in [('BallisticTrajectoryNearZeroInterpolationTest',interpolation),('BallisticTrajectoryNearZeroReferenceTest',reference),('BallisticTrajectoryNearZeroCompatibilityTest',capture)]:
    p=T/(name+'.kt'); write(p,content.encode()); write(H/('b10-nearzero-frozen-'+name+'-v2.snapshot'),p.read_bytes())
jwrite('b10-nearzero-execution-freeze-v2.json',{'preceding_fresh_HIGH_review':'near_zero_mechanical_review PASS source/science/docs (parent verified)', 'mechanical_packet_sha256':'E32147D7E21D2CEE8A91586F76CFDD09484DE951631C5A0CBF0FD73C97E2E25A','tests':{p.name:sha(p.read_bytes()) for p in T.glob('BallisticTrajectoryNearZero*Test.kt')},'protocol':sha((H/'b10-nearzero-protocol-v1.json').read_bytes()),'strict':sha((H/'b10-nearzero-strict-raw-v1.json').read_bytes()),'history_count':len(history),'bounds':'unchanged frozen v1 protocol','capture_policy':'baseline and green every declared data field exact raw Float bits except nearZeroDistance; fixtures and encoder frozen before first app output'})
print('Frozen tests, source, six doc prefixes and',len(history),'history pins')
