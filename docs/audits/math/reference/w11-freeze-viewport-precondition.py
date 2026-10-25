from pathlib import Path
import hashlib,json
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
p='app/src/test/java/com/eli/ballisticspec/ui/sniper/TargetMillingBoundaryTest.kt';b=(root/p).read_bytes()
old=(ref/'w11-fixed-viewport-pretest-TargetMillingBoundaryTest.kt.snapshot').read_bytes()
inverse=b.replace(b'import androidx.compose.ui.platform.testTag\n',b'').replace(b'.height(720.dp).testTag("w11-fixed-dialog")',b'.height(720.dp)').replace(b'        rule.onNodeWithTag("w11-fixed-dialog").assertHeightIsEqualTo(720.dp)\n',b'').replace(b'.assertIsDisplayed().performClick(); rule.waitForIdle()',b'.performClick(); rule.waitForIdle()');assert inverse==old
create('w11-viewport-precondition-TargetMillingBoundaryTest.kt.snapshot',b)
policy=dict(status='HIGHviewportpreconditionpending; no outputs/sourcechange',inverse='Deletesoneimport/testTagchain/actualheightassert/confirmdisplayassert only, exact5EC950frozenDialogbytes.',preconditions='PassedexistingpublicModifier fixed720dp+test-onlytag; actualtaggedSurfaceheight720dp assertionBEFORECustom. ConfirmassertIsDisplayed beforeclick. Nativeconfigured800x900dp unchanged. No productobservationseam/stateSetter/focuschange/timeouts. Lastboundedidlinghypothesis, namedcallback-firstmethodonly; ifidleagain stoproute.',methods='21unchangedcalculationassertions/tolerances includingnew callback-first3e38height/10MIL, finiteexpected3e38f tolerance3e32f. Displaynew21methodfixture pins from142891 sliderpacket separately current, original20snapshot exact.')
create('w11-viewport-precondition-policy.json',(json.dumps(policy,indent=2)+'\n').encode())
names=['w11-viewport-precondition-TargetMillingBoundaryTest.kt.snapshot','w11-freeze-viewport-precondition.py','w11-viewport-precondition-policy.json','w11-fixed-viewport-review-packet.json','w11-slider-extension-review-packet.json','w11-dialog-red-fixed.init.gradle']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes()))for n in names]+[dict(path=p,sha256=sha(b)),dict(path='app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperMillingDisplayTest.kt',sha256=sha((root/'app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperMillingDisplayTest.kt').read_bytes()))]
create('w11-viewport-precondition-review-packet.json',(json.dumps(dict(status='HIGHfinalviewportpretestpending',pinned_files=pins),indent=2)+'\n').encode());print(sha((ref/'w11-viewport-precondition-review-packet.json').read_bytes()),len(pins))
