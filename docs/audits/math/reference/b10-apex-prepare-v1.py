"""CREATE_NEW preparation only. Freeze complete inputs and tests before outputs."""
from pathlib import Path
import hashlib,json,subprocess
R=Path.cwd(); H=R/'docs/audits/math/reference'
def put(p,b):
    with p.open('xb') as f:f.write(b)
def txt(p,s):put(p,s.encode('utf-8'))
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest().upper()
def save(n,o):txt(H/n,json.dumps(o,indent=2)+'\n')
docs=['docs/audits/math/report.md','docs/audits/math/evidence.md','docs/audits/math/inventory.md','docs/features/ballistic-table.md','docs/architecture/implementation-status.md','docs/audit-remediation.md']
tracked=subprocess.check_output(['git','ls-files'],text=True).splitlines()
allfiles=subprocess.check_output(['rg','--files','--hidden','-g','!.git','-g','!**/build/**','-g','!.venv*/**'],text=True).splitlines()
production={p:sha(R/p) for p in allfiles if ('/src/main/' in p.replace('\\','/') or p.endswith(('.gradle','.gradle.kts','.toml'))) and (R/p).is_file()}
history={p:sha(R/p) for p in allfiles if p.replace('\\','/').startswith('docs/audits/math/reference/') and not Path(p).name.startswith('b10-apex-')}
save('b10-apex-baseline-pins-v1.json',{'production':production,'history':history,'docs':{p:sha(R/p) for p in docs}})
txt(H/'b10-apex-baseline-status-v1.txt',subprocess.check_output(['git','status','--short'],text=True))
put(H/'b10-apex-baseline-diff-v1.diff',subprocess.check_output(['git','diff','--binary']))
for p in docs:put(H/('b10-apex-prefix-'+Path(p).stem+'-v1.snapshot'),(R/p).read_bytes())
base=json.loads((H/'b10-nearzero-protocol-v1.json').read_text())
P={k:base[k] for k in ['model','drag','table','brent','normal','strict','absolute_convergence_limits']}
P.update(version=1,frozen_before_outputs=True,constants={'rho':1.225,'sound':340.29,'g':9.80665},cohorts=[{'id':i,'v':v,'bc':bc,'sight_inches':s,'zero_m':z} for i,v,bc,s,z in [('normal100',800,.5,1.5,100),('normal200',800,.5,1.5,200),('slow_high_bc',50,1.5,.1,10),('fast_high_bc',2000,1.5,.1,45.5),('fast_low_bc',2000,.01,.1,45.5),('slow_low_bc',50,.01,.1,1.2),('high_sight',800,.5,10,100)]],maximum_window='[0, far-zero first forward crossing]; NOT the table horizon maxDist+denseStep+1+last-step overshoot (or 12s)',time_span=[0,30],maximum_candidates='origin, terminal boundary, every descending vy=0; greatest signed y, earliest x on exact tie',event_requirements='terminal crossing only; no required near-zero or interior apex',unsupported='Preserve per-case bracket/time/integration exceptions and root trials; unsupported is unavailable scientific comparison, never numerical application RED',application='New cohorts classify invariant only; no new universal accuracy bound. Existing two strict reference fixtures and bounds remain immutable.',origin_oracle='Exact distance 0 and represented origin height ONLY if independent/source predicts an actual supported origin-maximum success; no injected angle or downward helper.',source_lead='UNVERIFIED_SOURCE_LEAD: literal omission; no confirmed reachable wrong output, no formal Double/RK4 -> Float angle -> semi-implicit loop transfer for all accepted successes',controls=['raw zero sight equals .1inch clamp','positive finite extreme MV/BC equals clamps','short .001m zero and 10inch/1m zero bracket guards','50/.01/3000m guard','100000m requested distance reachability guard','nonfinite rejection'],provenance_pins={n:sha(H/n) for n in ['b10-nearzero-protocol-v1.json','b15_zero_atmosphere_review_manifest.json','b20-predeclared-reference-policy.json','point_mass_fixture.json','jbm_mcg1.txt']})
save('b10-apex-protocol-v1.json',P)
test=R/'core/domain/src/test/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryApexOriginReachabilityTest.kt'
txt(test,'''package com.eli.ballisticspec.domain.util

import com.eli.ballisticspec.core.model.BallisticTrajectoryParams
import com.eli.ballisticspec.core.model.MeasurementUnitSystem
import org.junit.Assert.*
import org.junit.Test

/** Bounded original full-path reachability evidence, not an all-input or accuracy proof. */
class BallisticTrajectoryApexOriginReachabilityTest {
    private fun p(v: Float=800f, bc: Float=.5f, sight: Float=1.5f, zero: Float=100f) =
        BallisticTrajectoryParams(muzzleVelocityMps=v, ballisticCoefficientG1=bc, sightHeightInches=sight, zeroDistance=zero)
    private fun verify(id: String, params: BallisticTrajectoryParams, guardAllowed: Boolean=false) {
        val result = try { BallisticTrajectoryMath.calculateTrajectory(params) }
        catch (e: IllegalStateException) {
            println("APEX_CASE $id GUARDED ${e.message}")
            if (!guardAllowed) throw e
            assertTrue(e.message.orEmpty().contains("Zero") || e.message.orEmpty().contains("Trajectory"))
            return
        }
        val origin=result.denseCurvePoints.first()
        val originHeight=if(params.unitSystem==MeasurementUnitSystem.IMPERIAL) origin.deviationInches else origin.deviationCm
        println("APEX_CASE $id SUCCESS origin=$originHeight apex=${result.apexHeightDeviation} distance=${result.apexDistance}")
        assertEquals(0f,origin.distance,0f)
        assertTrue("signed apex below recorded origin: $id",result.apexHeightDeviation.isFinite() && result.apexHeightDeviation>=originHeight)
        assertTrue(result.apexDistance.isFinite() && result.apexDistance>=0f)
    }
    @Test fun normal100()=verify("normal100",p())
    @Test fun normal200()=verify("normal200",p(zero=200f))
    @Test fun slowHighBc()=verify("slow_high_bc",p(50f,1.5f,.1f,10f),true)
    @Test fun fastHighBc()=verify("fast_high_bc",p(2000f,1.5f,.1f,45.5f),true)
    @Test fun fastLowBc()=verify("fast_low_bc",p(2000f,.01f,.1f,45.5f),true)
    @Test fun slowLowBc()=verify("slow_low_bc",p(50f,.01f,.1f,1.2f),true)
    @Test fun highSight()=verify("high_sight",p(800f,.5f,10f,100f),true)
    @Test fun imperialNormalRepresentations() {
        for(z in listOf(100f,200f)) verify("imperial_$z",p(zero=(z/.9144).toFloat()).copy(unitSystem=MeasurementUnitSystem.IMPERIAL))
    }
    @Test fun clampEquivalenceControls() {
        fun compare(a: BallisticTrajectoryParams,b: BallisticTrajectoryParams) {
            val x=BallisticTrajectoryMath.calculateTrajectory(a);val y=BallisticTrajectoryMath.calculateTrajectory(b)
            assertEquals(x.apexDistance.toRawBits(),y.apexDistance.toRawBits())
            assertEquals(x.apexHeightDeviation.toRawBits(),y.apexHeightDeviation.toRawBits())
            assertEquals(x.denseCurvePoints,y.denseCurvePoints);assertEquals(x.points,y.points)
        }
        compare(p(sight=0f),p(sight=.1f))
        compare(p(v=Float.MAX_VALUE,bc=Float.MAX_VALUE),p(v=2000f,bc=1.5f))
        compare(p(v=Float.MIN_VALUE,bc=Float.MIN_VALUE),p(v=50f,bc=.01f))
    }
    @Test fun unsupportedRequestsHaveNoPublishedApex() {
        for((id,params) in listOf("short_zero" to p(zero=.001f),"high_short" to p(sight=10f,zero=1f),"low_long" to p(50f,.01f,.1f,3000f),"unreachable_custom" to p().copy(customDistances=listOf(100000f)))) {
            try { BallisticTrajectoryMath.calculateTrajectory(params);fail("expected source guard $id") }
            catch(e: IllegalStateException) { println("APEX_CONTROL $id GUARDED ${e.message}") }
        }
    }
    @Test fun nonfiniteInputsAreRejected() {
        for(params in listOf(p(v=Float.NaN),p(v=Float.POSITIVE_INFINITY),p(bc=Float.NaN),p(sight=Float.NaN),p(zero=Float.NaN),p().copy(customDistances=listOf(Float.POSITIVE_INFINITY)))) {
            try { BallisticTrajectoryMath.calculateTrajectory(params);fail("nonfinite accepted") }
            catch(e: IllegalArgumentException) { println("APEX_CONTROL NONFINITE_REJECTED") }
        }
    }
}
''')
save('b10-apex-freeze-v1.json',{'protocol':sha(H/'b10-apex-protocol-v1.json'),'full_named_test':sha(test),'production':production,'note':'No new app/reference outputs at this freeze'})
for label in ['reachability-v1','reference-v1','reachability-access-v1','reference-access-v1']:
    old='b10-nearzero-reference-green-v2'
    txt(H/('b10-apex-'+label+'.init.gradle'),(H/(old+'.init.gradle')).read_text().replace(old,'b10-apex-'+label))
print('FROZEN',sha(H/'b10-apex-freeze-v1.json'))
