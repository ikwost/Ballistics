"""Produce reviewable candidate only; do not edit the active test."""
from pathlib import Path
import hashlib,json
H=Path(__file__).resolve().parent
old=(H/'b10-apex-original-test-v1.snapshot').read_text()
new=old.replace('sightHeightInches=sight, zeroDistance=zero)','sightHeightInches=sight, zeroDistance=zero, unitSystem=MeasurementUnitSystem.METRIC)')
a=new.index('    @Test fun clampEquivalenceControls()')
b=new.index('    @Test fun nonfiniteInputsAreRejected()',a)
new=new[:a]+'''    private fun compareSuccessful(a: BallisticTrajectoryParams,b: BallisticTrajectoryParams) {
        val x=BallisticTrajectoryMath.calculateTrajectory(a);val y=BallisticTrajectoryMath.calculateTrajectory(b)
        assertEquals(x.apexDistance.toRawBits(),y.apexDistance.toRawBits())
        assertEquals(x.apexHeightDeviation.toRawBits(),y.apexHeightDeviation.toRawBits())
        assertEquals(x.denseCurvePoints,y.denseCurvePoints);assertEquals(x.points,y.points)
    }
    private fun guarded(id: String,params: BallisticTrajectoryParams): IllegalStateException {
        try { BallisticTrajectoryMath.calculateTrajectory(params) }
        catch(e: IllegalStateException) { println("APEX_CONTROL $id GUARDED ${e.message}");return e }
        throw AssertionError("expected source guard $id")
    }
    @Test fun rawZeroSightClampEquivalent()=compareSuccessful(p(sight=0f),p(sight=.1f))
    @Test fun extremeHighFiniteClampEquivalent()=compareSuccessful(p(v=Float.MAX_VALUE,bc=Float.MAX_VALUE),p(v=2000f,bc=1.5f))
    @Test fun extremeLowFiniteClampEquivalentGuard() {
        val raw=guarded("extreme_low_raw",p(v=Float.MIN_VALUE,bc=Float.MIN_VALUE))
        val clamped=guarded("extreme_low_clamped",p(v=50f,bc=.01f))
        assertEquals(raw.javaClass,clamped.javaClass);assertEquals(raw.message,clamped.message)
        assertEquals("Zero angle is outside supported bracket",raw.message)
    }
    @Test fun shortZeroGuard() { guarded("short_zero",p(zero=.001f)) }
    @Test fun highSightShortZeroGuard() { guarded("high_short",p(sight=10f,zero=1f)) }
    @Test fun lowVelocityBcLongZeroGuard() { guarded("low_long",p(50f,.01f,.1f,3000f)) }
    @Test fun unreachableCustomGuard() { guarded("unreachable_custom",p().copy(customDistances=listOf(100000f))) }
''' +new[b:]
with (H/'b10-apex-proposed-test-v2.snapshot').open('x',encoding='utf-8',newline='\n') as f:f.write(new)
proposal={'original_sha256':hashlib.sha256(old.encode()).hexdigest().upper(),'proposed_sha256':hashlib.sha256(new.encode()).hexdigest().upper(),'reason':'source default IMPERIAL contradicts frozen metre cohort; extreme low finite clamp retains expected bracket guard, no apex published','numerical_expectations_changed':False,'production_change':False,'control_split':'three clamp methods and four unsupported methods retain control independence','first_run':'11 tests/2 fixture-control failures/9 PASS, no signed apex invariant failure; not genuine numerical RED','review_required':'Fresh HIGH before applying candidate; all original bytes/XML/exits retained'}
with (H/'b10-apex-correction-proposal-v1.json').open('x',encoding='utf-8',newline='\n') as f:json.dump(proposal,f,indent=2);f.write('\n')
print(json.dumps(proposal,indent=2))
