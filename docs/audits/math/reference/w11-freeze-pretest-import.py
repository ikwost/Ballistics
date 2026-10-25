from pathlib import Path
import hashlib,json
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
p='app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperMillingDisplayTest.kt'
b=(root/p).read_bytes();old=(ref/'w11-corrected-pretest-SniperMillingDisplayTest.kt.snapshot').read_bytes()
assert b.replace(b'import androidx.compose.ui.semantics.getOrNull\n',b'')==old
create('w11-import-pretest-SniperMillingDisplayTest.kt.snapshot',b)
init=(ref/'w11-dialog-red.init.gradle').read_bytes()
create('w11-dialog-red-import.init.gradle',init.replace(b'w11-dialog-red',b'w11-dialog-red-import'))
names=['w11-import-pretest-SniperMillingDisplayTest.kt.snapshot','w11-freeze-pretest-import.py','w11-dialog-red-import.init.gradle','w11-dialog-red-approved-helper-output.txt','w11-corrected-pretest-review-packet.json']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]+[dict(path=p,sha256=sha(b)),dict(path='app/src/test/java/com/eli/ballisticspec/ui/sniper/TargetMillingBoundaryTest.kt',sha256=sha((root/'app/src/test/java/com/eli/ballisticspec/ui/sniper/TargetMillingBoundaryTest.kt').read_bytes()))]
packet=dict(status='HIGHimportcorrectionpending; no nativeRED/sourcechange',prior='B4419DA8BFA61D8B12F01EFF39FE1733A5B1B3633C299EC353241EE9F9906FEB',result='Authorized firstcompilerattempt failed missing extensionimport SemanticsConfiguration.getOrNull; consequent equality error; no testexecution/XML/nativeRED. ActualcompilerdoFirst incremental=false records separate; DI NOT_RUN. Correction exactinverse importonly, noassertion/tolerance/selectorchanges.',pinned_files=pins)
create('w11-import-pretest-review-packet.json',(json.dumps(packet,indent=2)+'\n').encode());print(sha((ref/'w11-import-pretest-review-packet.json').read_bytes()),len(pins))
