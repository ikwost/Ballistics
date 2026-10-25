from pathlib import Path
import hashlib,json,difflib
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
use='core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/PlaceCalibrationPointUseCase.kt'
vm='feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/TargetAnalysisViewModel.kt'
old=(ref/'t05-before-PlaceCalibrationPointUseCase.kt.snapshot').read_bytes();new=(root/use).read_bytes()
start=new.index(b'    /** Uses image-space');end=new.index(b'    operator fun invoke(calibration: TargetCalibration, point: PointF):')
block=new[start:end];assert new[:start]+new[end:]==old
oldvm=(ref/'t05-before-TargetAnalysisViewModel.kt.snapshot').read_bytes();newvm=(root/vm).read_bytes()
assert newvm.replace(b'useCases.placeCalibrationPoint(current, point, currentDomain.aspectRatio)',b'useCases.placeCalibrationPoint(current, point)')==oldvm
test='core/domain/src/test/java/com/eli/ballisticspec/domain/usecase/PlaceCalibrationPointUseCaseTest.kt'
before=(root/test).read_bytes();assert before==(ref/'t05-before-PlaceCalibrationPointUseCaseTest.kt.snapshot').read_bytes()
tests='''
    @Test
    fun `image-aware landscape selects P2`() {
        assertImageSelection(2f, PointF(.7f, .5f), PointF(.5f, .8f), false)
    }

    @Test
    fun `image-aware portrait selects P1`() {
        assertImageSelection(.5f, PointF(.8f, .5f), PointF(.5f, .7f), true)
    }

    @Test
    fun `image-aware exact binary tie selects P1`() {
        assertImageSelection(2f, PointF(.75f, .5f), PointF(.5f, 1f), true)
    }

    @Test
    fun `image-aware square selects normalized nearest pin`() {
        assertImageSelection(1f, PointF(.25f, .5f), PointF(.5f, 1f), true)
    }

    @Test
    fun `image-aware positive sub point zero one aspect selects P1`() {
        assertImageSelection(.005f, PointF(.8f, .5f), PointF(.5f, .7f), true)
    }

    private fun assertImageSelection(aspect: Float, p1: PointF, p2: PointF, replaceP1: Boolean) {
        val tap = PointF(.5f, .5f)
        val result = useCase(TargetCalibration(referenceP1 = p1, referenceP2 = p2), tap, aspect)
        assertEquals(if (replaceP1) tap else p1, result.referenceP1)
        assertEquals(if (replaceP1) p2 else tap, result.referenceP2)
    }

    @Test
    fun `image-aware initial P1 placement remains unchanged`() {
        val tap = PointF(.2f, .3f)
        val result = useCase(TargetCalibration(), tap, 2f)
        assertEquals(tap, result.referenceP1)
        assertNull(result.referenceP2)
    }

    @Test
    fun `image-aware initial P2 placement remains unchanged`() {
        val p1 = PointF(.2f, .3f)
        val tap = PointF(.8f, .7f)
        val result = useCase(TargetCalibration(referenceP1 = p1), tap, .5f)
        assertEquals(p1, result.referenceP1)
        assertEquals(tap, result.referenceP2)
    }
'''.encode('utf-8')
assert before.endswith(b'}\n');after=before[:-2]+tests+b'}\n'
assert after.replace(tests,b'',1)==before
(root/test).write_bytes(after)
records=[]
for path,beforedata,afterdata in [(use,old,new),(vm,oldvm,newvm),(test,before,after)]:
    leaf=Path(path).name
    create('t05-repaired-'+leaf+'.snapshot',afterdata)
    create('t05-owned-'+leaf+'.diff',''.join(difflib.unified_diff(beforedata.decode('utf-8').splitlines(True),afterdata.decode('utf-8').splitlines(True))).encode('utf-8'))
    records.append(dict(path=path,before_sha=sha(beforedata),after_sha=sha(afterdata),outside_owned_span_exact=True))
assert (root/'feature/target/impl/src/test/java/com/eli/ballisticspec/ui/target/TargetAnalysisViewModelTest.kt').read_bytes()==(ref/'t05-vm-pretest.kt.snapshot').read_bytes()
create('t05-repair-reference-pretest.json',(json.dumps(dict(status='Frozen before new reference test outputs',source_changes=records,core_existing=4,core_new_first_coverage=7,core_expected=11,vm_expected=27,vm_fixture_exact=True,reference='Frozen image geometry/Fraction landscape/portrait/tie; square and initial identity; .005 positive finite aspect preserves same portrait P1 selection without floor.',invalid_policy='No new aspect or point rejection policy introduced',photo_qualification='Setup action, not explicit prepared photo assertion; actual selection changes demonstrate existing photo guard passed. Mode/aspect/pins explicitly asserted.',cost='Constant arithmetic for pin selection; no performance/device claim'),indent=2)+'\n').encode('utf-8'))
print(records)
