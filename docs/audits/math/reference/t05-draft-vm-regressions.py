from pathlib import Path
import hashlib,json,difflib
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
path='feature/target/impl/src/test/java/com/eli/ballisticspec/ui/target/TargetAnalysisViewModelTest.kt'
old=(root/path).read_bytes();assert old==(ref/'t05-before-TargetAnalysisViewModelTest.kt.snapshot').read_bytes()
line=b'\r\n' if b'\r\n' in old else b'\n'
block='''
    @Test
    fun `T05 landscape chooses nearest image-space P2`() = runTest {
        assertT05Selection(2f, PointF(.7f, .5f), PointF(.5f, .8f), PointF(.5f, .5f), false)
    }

    @Test
    fun `T05 portrait chooses nearest image-space P1`() = runTest {
        assertT05Selection(.5f, PointF(.8f, .5f), PointF(.5f, .7f), PointF(.5f, .5f), true)
    }

    @Test
    fun `T05 exact binary image-space tie keeps P1 preference`() = runTest {
        assertT05Selection(2f, PointF(.75f, .5f), PointF(.5f, 1f), PointF(.5f, .5f), true)
    }

    @Test
    fun `T05 square image keeps nearest normalized pin`() = runTest {
        assertT05Selection(1f, PointF(.25f, .5f), PointF(.5f, 1f), PointF(.5f, .5f), true)
    }

    private suspend fun assertT05Selection(aspect: Float, p1: PointF, p2: PointF, tap: PointF, replaceP1: Boolean) {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            awaitItem()
            viewModel.onAction(TargetAnalysisUiAction.SetTargetImageUri("file:///t05.jpg"))
            viewModel.onAction(TargetAnalysisUiAction.SetImageAspectRatio(aspect))
            viewModel.onAction(TargetAnalysisUiAction.SetReferenceP1(p1))
            viewModel.onAction(TargetAnalysisUiAction.SetReferenceP2(p2))
            testDispatcher.scheduler.advanceUntilIdle()
            val prepared = expectMostRecentItem() as TargetAnalysisUiState.Success
            assertEquals(AnalysisMode.CALIBRATE_SCALE, prepared.mode)
            assertEquals(aspect, prepared.aspectRatio, 0f)
            assertEquals(p1, prepared.calibration.referenceP1)
            assertEquals(p2, prepared.calibration.referenceP2)
            viewModel.onAction(TargetAnalysisUiAction.CanvasTap(tap))
            testDispatcher.scheduler.advanceUntilIdle()
            val selected = expectMostRecentItem() as TargetAnalysisUiState.Success
            assertEquals(if (replaceP1) tap else p1, selected.calibration.referenceP1)
            assertEquals(if (replaceP1) p2 else tap, selected.calibration.referenceP2)
            cancelAndConsumeRemainingEvents()
        }
    }

    @Test
    fun `T05 normalized initial taps place P1 then P2`() = runTest {
        viewModel.uiState.test {
            assertEquals(TargetAnalysisUiState.Loading, awaitItem())
            awaitItem()
            viewModel.onAction(TargetAnalysisUiAction.SetTargetImageUri("file:///t05.jpg"))
            viewModel.onAction(TargetAnalysisUiAction.CanvasTap(PointF(.2f, .3f)))
            testDispatcher.scheduler.advanceUntilIdle()
            val first = expectMostRecentItem() as TargetAnalysisUiState.Success
            assertEquals(PointF(.2f, .3f), first.calibration.referenceP1)
            assertEquals(null, first.calibration.referenceP2)
            viewModel.onAction(TargetAnalysisUiAction.CanvasTap(PointF(.8f, .7f)))
            testDispatcher.scheduler.advanceUntilIdle()
            val second = expectMostRecentItem() as TargetAnalysisUiState.Success
            assertEquals(PointF(.2f, .3f), second.calibration.referenceP1)
            assertEquals(PointF(.8f, .7f), second.calibration.referenceP2)
            cancelAndConsumeRemainingEvents()
        }
    }
'''.encode('utf-8').replace(b'\n',line)
marker=line+b'}'+line+line+b'private class FakeTargetRepository('
assert old.count(marker)==1
new=old.replace(marker,block+marker);assert new.replace(block,b'',1)==old
(root/path).write_bytes(new)
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
create('t05-vm-pretest.kt.snapshot',new)
create('t05-vm-test-owned.diff',''.join(difflib.unified_diff(old.decode('utf-8').splitlines(True),new.decode('utf-8').splitlines(True))).encode('utf-8'))
create('t05-vm-pretest-policy.json',(json.dumps(dict(existing_methods=22,new_methods=5,expected_total=27,original_bytes_inverse_exact=True,expected='Landscape P2 and portrait P1; square/tie/initial placement controls. Exact point identity, no tolerance. Existing actual VM 2-argument route, production unchanged.',history='Planning descriptive count21 superseded by independently confirmed current22; frozen planning unchanged.',test_sha256=sha(new)),indent=2)+'\n').encode('utf-8'))
planning=json.loads((ref/'t05-planning-review-packet.json').read_bytes());protected=[]
for p in planning['pinned_files']:
    actual=sha((root/p['path']).read_bytes())
    if actual!=p['sha256']:assert p['path']==path and new.replace(block,b'',1)==old
names=['t05-vm-pretest.kt.snapshot','t05-vm-test-owned.diff','t05-vm-pretest-policy.json','t05-draft-vm-regressions.py']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]
pins.append(dict(path=path,sha256=sha(new)))
create('t05-pretest-review-packet.json',(json.dumps(dict(status='Fixture adequacy HIGH review pending; tests NOT_RUN',planning_sha256=sha((ref/'t05-planning-review-packet.json').read_bytes()),planning_pins_verified=12,authorized_exception='Only insertion of five actual VM tests and shared action/assertion setup, exact inverse recovers entire22-method existing source',pinned_files=pins),indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t05-pretest-review-packet.json').read_bytes()),len(pins))
