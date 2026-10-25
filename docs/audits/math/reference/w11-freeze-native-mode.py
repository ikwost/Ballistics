from pathlib import Path
import hashlib,json,xml.etree.ElementTree as E
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
paths=['app/src/test/java/com/eli/ballisticspec/ui/sniper/TargetMillingBoundaryTest.kt','app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperMillingDisplayTest.kt']
oldnames=['w11-corrected-pretest-TargetMillingBoundaryTest.kt.snapshot','w11-import-pretest-SniperMillingDisplayTest.kt.snapshot']
for p,n in zip(paths,oldnames):
    b=(root/p).read_bytes();assert b.replace(b'import org.robolectric.annotation.GraphicsMode\n',b'').replace(b'@GraphicsMode(GraphicsMode.Mode.NATIVE)\n',b'')==(ref/n).read_bytes()
    create('w11-native-pretest-'+Path(p).name+'.snapshot',b)
init=(ref/'w11-dialog-red.init.gradle').read_bytes()
for suffix in ['dialog-red-native','display-red-native']:create('w11-'+suffix+'.init.gradle',init.replace(b'w11-dialog-red',('w11-'+suffix).encode()))
r=E.parse(ref/'w11-dialog-red-import.xml').getroot()
cases=[dict(name=t.attrib['name'],type=t.find('failure').attrib['type'],first=(t.find('failure').text or '').splitlines()[0],qualification='Legacy graphics fixture/host failure, not calculationRED') for t in r.findall('testcase')]
create('w11-legacy-host-results.json',(json.dumps(dict(xml=r.attrib,cases=cases,source='All production still planning snapshot exact; no usable numericalRED. First3 legacy idling errors then OOM. Annotation was omitted despite planning native; explicit native rendering matches existing U23/O05 fixtures. Exactinverse graphicsimport+annotation only; originalassertions/tolerances/qualifiers unchanged. Runtimecausality remains hypothesis until native retry.',limitations='No clean/cachedelete/heapincrease/plugin/build config modification.'),indent=2)+'\n').encode())
for p in json.loads((ref/'w11-planning-review-packet.json').read_bytes())['pinned_files']:assert sha((root/p['path']).read_bytes())==p['sha256']
names=['w11-native-pretest-'+Path(p).name+'.snapshot' for p in paths]+['w11-freeze-native-mode.py','w11-legacy-host-results.json','w11-dialog-red-import.xml','w11-dialog-red-import-helper-output.txt','w11-dialog-red-import-thread-diagnostic.txt','w11-dialog-red-native.init.gradle','w11-display-red-native.init.gradle','w11-import-pretest-review-packet.json']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]+[dict(path=p,sha256=sha((root/p).read_bytes())) for p in paths]
create('w11-native-mode-pretest-review-packet.json',(json.dumps(dict(status='HIGHnative-modecorrectionpending; no numericalRED/sourcechange',pinned_files=pins),indent=2)+'\n').encode());print(sha((ref/'w11-native-mode-pretest-review-packet.json').read_bytes()),len(pins))
