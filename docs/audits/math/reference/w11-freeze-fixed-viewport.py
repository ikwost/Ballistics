from pathlib import Path
import hashlib,json,xml.etree.ElementTree as E,struct
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
p='app/src/test/java/com/eli/ballisticspec/ui/sniper/TargetMillingBoundaryTest.kt'
b=(root/p).read_bytes(); old=(ref/'w11-native-pretest-TargetMillingBoundaryTest.kt.snapshot').read_bytes()
supp=b'    @Test fun overflowingFloatNumeratorStillAppliesRepresentableFinalMeters() {\n        start(); edit("3e38", angle = 10f); confirm()\n        assertEquals(3e38f, applied.single(), 3e32f); assertEquals(1, dismissed)\n    }\n'
inverse=b.replace(b'import androidx.compose.foundation.layout.height\n',b'').replace(b'import androidx.compose.ui.Modifier\n',b'').replace(b'import androidx.compose.ui.unit.dp\n',b'').replace(b'isMetricPreferred = metric,\n                modifier = Modifier.height(720.dp))',b'isMetricPreferred = metric)').replace(supp,b'')
assert inverse==old
create('w11-fixed-viewport-pretest-TargetMillingBoundaryTest.kt.snapshot',b)
init=(ref/'w11-dialog-red.init.gradle').read_bytes();create('w11-dialog-red-fixed.init.gradle',init.replace(b'w11-dialog-red',b'w11-dialog-red-fixed'))
baseline=[]
for n in ['w11-dialog-red-native.xml','w11-display-red-native.xml']:
    r=E.parse(ref/n).getroot();cs=[]
    for t in r.findall('testcase'):
        f=t.find('failure');cs.append(dict(name=t.attrib['name'],result='SKIPPED' if t.find('skipped') is not None else 'PASS' if f is None else f.attrib['type'],first='' if f is None else (f.text or '').splitlines()[0]))
    baseline.append(dict(artifact=n,summary=r.attrib,cases=cs))
policy=dict(status='HIGHlastboundedDialoghosthypothesispending; oldsourceunchanged',baseline=baseline,
qualification='NativeDialog ABORTED after5idleFAIL/1skip;14notcompleted, no mathRED. Display20/14FAIL/6PASS:10rangeheaderassertionRED +2HUDNaNroundexceptions genuine;1CardNaNSliderexception outsideheaderscope and1HUDmillingidle fixturefailure. SourceprepHIGH stillrequired; no calculationrepair authorized yet.',
fixture='Existingpublic TargetMillingDialog modifierheight720dp inside unchanged800x900dp SDK34nativehost. Freeze layoutprecondition on actualisDialog bounds beforeCustom? Fixed Surface height limits wrapcontent/window-size feedback, hypothesis only. Samecustomtextactions/inputs/angles/assertions/tolerances; no SetText/timeout/heap/build/cache changes. Last bounded idling hypothesis, stop if fails rather than fourthretry.',
supplement='NEW separatecallback-first height3e38cm /10MIL =>3e38m, positivefinitefinalFloat; oldFloat numerator3e38f*10f overflowsInf. Publicactualslider10 andconfirm; FIRSTassertion applied.single==3e38f tolerance3e32f (1e-6 relative), then always-dismiss. No preceding scientificlabel maskscallback failure. Existing3e37 control kept exact and correctly qualified as large-label coverage, numerator3e38 belowFloatMAX so not overflow reproduction.',
reference={'height_double':3e38,'constant':10,'angle':10,'range_double':3e38,'stored_expected_float':struct.unpack('!f',struct.pack('!f',3e38))[0],'absolute_tolerance_float':3e32,'relative_tolerance':1e-6},lineage='Originalnativefixtures40/earlier frozen artifacts immutable. Inverse deletes3imports/fixedheightarg/newindependentmethod only; byteexact nativeDialog. Displayfixture remainsunchanged. New21methodclass execution afterHIGHadequacy; no helper/productpatch.')
create('w11-fixed-viewport-policy.json',(json.dumps(policy,indent=2)+'\n').encode())
names=['w11-fixed-viewport-pretest-TargetMillingBoundaryTest.kt.snapshot','w11-freeze-fixed-viewport.py','w11-fixed-viewport-policy.json','w11-dialog-red-fixed.init.gradle','w11-dialog-red-native.xml','w11-display-red-native.xml','w11-dialog-red-native-helper-output.txt','w11-display-red-native-helper-output.txt','w11-dialog-native-cancel-ownership.json','w11-dialog-native-before-cancel-stack.txt','w11-native-mode-pretest-review-packet.json']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes()))for n in names]+[dict(path=p,sha256=sha(b)),dict(path='app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperMillingDisplayTest.kt',sha256=sha((root/'app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperMillingDisplayTest.kt').read_bytes()))]
for x in json.loads((ref/'w11-planning-review-packet.json').read_bytes())['pinned_files']:assert sha((root/x['path']).read_bytes())==x['sha256']
create('w11-fixed-viewport-review-packet.json',(json.dumps(dict(status='HIGHlastboundedfixedviewportpending; no sourcefix',pinned_files=pins),indent=2)+'\n').encode());print(sha((ref/'w11-fixed-viewport-review-packet.json').read_bytes()),len(pins))
