from pathlib import Path
import hashlib,json,difflib
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
p='app/src/test/java/com/eli/ballisticspec/ui/sniper/MovingTargetSpeedDisplayTest.kt';old=(root/p).read_bytes()
changes=[('        rule.runOnIdle {\n            val view = requireNotNull(host)','''        val roots = rule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot }
        val dialogs = rule.onAllNodes(isDialog(), useUnmergedTree = true).fetchSemanticsNodes().map { it.boundsInRoot }
        rule.runOnIdle {
            val view = requireNotNull(host)'''),('            assertTrue("measured host width", view.width > 0)\n            assertTrue("measured host height", view.height > 0)','''            println("W12_NATIVE_ROOTS $roots; DIALOGS $dialogs")
            assertTrue("measured positive Compose root", roots.any { it.width.isFinite() && it.height.isFinite() && it.width > 0f && it.height > 0f })
            assertTrue("measured positive dialog window", dialogs.any { it.width.isFinite() && it.height.isFinite() && it.width > 0f && it.height > 0f })''')]
now=old
for a,b in changes:
    assert now.count(a.encode())==1;now=now.replace(a.encode(),b.encode())
inverse=now
for a,b in reversed(changes):
    assert inverse.count(b.encode())==1;inverse=inverse.replace(b.encode(),a.encode())
assert inverse==old
create('w12-dialog-measurement-MovingTargetSpeedDisplayTest.kt.proposal',now)
create('w12-dialog-measurement.diff',''.join(difflib.unified_diff(old.decode().splitlines(True),now.decode().splitlines(True))).encode())
create('w12-dialog-measurement-review-packet.json',(json.dumps(dict(path=p,before_sha256=sha(old),after_sha256=sha(now),full_inverse_exact=True,replacements=[dict(before=a,after=b)for a,b in changes],qualification='Preserves prior failing diagnostic in immutable XML; six product assertions previouslyNOT_RUN; HUDunit genuineRED. Same7methods/allproductassertions/input/layout, replaceszeroouterhostpreconditionwithactualdialogandrootbounds,retainsdensitypositiveandouterhostlogs.'),indent=2)+'\n').encode());print(sha((ref/'w12-dialog-measurement-review-packet.json').read_bytes()))
