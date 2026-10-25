from pathlib import Path
import hashlib,json,zipfile,xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
jar=next(Path('C:/Users/ikwos/.gradle/caches/modules-2/files-2.1/androidx.compose.ui/ui-graphics-android/1.12.1').rglob('ui-graphics-android-1.12.1-sources.jar'))
members=[]
with zipfile.ZipFile(jar) as z:
    for leaf in ['DrawScope.kt','CanvasDrawScope.kt','DrawTransform.kt']:
        member='commonMain/androidx/compose/ui/graphics/drawscope/'+leaf;data=z.read(member)
        target='t03-cached-'+leaf+'.snapshot';create(target,data)
        members.append(dict(member=member,sha256=sha(data),snapshot=target))
source=(ref/'t03-cached-DrawScope.kt.snapshot').read_text()
canvas=(ref/'t03-cached-CanvasDrawScope.kt.snapshot').read_text()
start=source.index('inline fun DrawScope.withTransform');end=source.index('\n@Deprecated',start)
scale_start=canvas.index('override fun scale(');scale_end=canvas.index('\n        override fun transform',scale_start)
filter_lines=[line.strip() for line in source.splitlines() if 'DefaultFilterQuality' in line or 'filterQuality:' in line]
create('t03-cached-draw-api-proof.json',(json.dumps(dict(jar_path=str(jar),jar_sha=sha(jar.read_bytes()),cached_version='1.12.1 reference; not a separately executed dependency-resolution task',members=members,withTransform=source[start:end],scale=canvas[scale_start:scale_end],filter_lines=filter_lines,web='Official primary search excerpts accessed Oct11; full reference page opens failed tool4MB limit. Cached source corroborates scope save/restore and pivotZero scale; no fresh download claim'),indent=2)+'\n').encode())
suite=ET.parse(ref/'t03-native-red.xml').getroot();assert suite.attrib['tests']=='19' and suite.attrib['failures']=='16' and suite.attrib['errors']=='0'
assert json.loads((ref/'t03-native-red-exit.json').read_bytes())['native_exit']==1
cases=[]
for c in suite.findall('testcase'):
    failure=c.find('failure');cases.append(dict(name=c.attrib['name'],status='FIRST-coverage control PASS' if failure is None else 'GENUINE first color-channel RED',first_failure=None if failure is None else failure.attrib['message']))
captures=sorted(p for p in ref.iterdir() if p.name.startswith('t03-native-red-') and p.suffix=='.png');assert len(captures)==19
records=sorted(p for p in ref.iterdir() if p.name.startswith('t03-native-red-executed') and p.suffix=='.json')
for p in records:assert json.loads(p.read_bytes())['incremental'] is False
create('t03-baseline-result.json',(json.dumps(dict(xml=suite.attrib,cases=cases,native_exit=1,actual_doFirst_false=len(records),captures=19,attribution='All density1/capture520x520 preconditions pass. Eight padding methods first fail red255 vs16; eight marker methods first fail red255 vs0 at diagonal252,146. Other color channels, inside-padding and later diagonal assertions are GREEN coverage, not individuallyRED. Three interior/centeredX/top0 controls pass. Sixteen rendering cases represent one centered-crop capability, not sixteen independent defects.',limitations='Direct actual drawer presentation; no injected Overlay gesture/lifecycle, device, DI correctness, runtime/allocation claim. Source Bitmap created once by fixture. Helper-emitted failure excerpt is not full Gradle stdout.'),indent=2)+'\n').encode())
protected=[]
for name in ['t03-planning-review-packet.json','t03-pretest-review-packet.json','t02-final-source-review-packet.json','t02-documentation-review-packet.json','t13-final-source-review-packet.json','t05-final-source-review-packet.json','t17-final-source-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data)
    for p in packet['pinned_files']:assert sha((root/p['path']).read_bytes())==p['sha256']
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(packet['pinned_files']),mismatches=0))
names=['t03-native-red.xml','t03-native-red-helper-output.txt','t03-native-red-exit.json','t03-baseline-result.json','t03-freeze-preparation.py','t03-cached-draw-api-proof.json']+[m['snapshot'] for m in members]
names += [p.name for p in captures]+[p.name for p in ref.iterdir() if p.name.startswith('t03-native-red-') and p.suffix=='.json' and p.name not in names]
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in sorted(set(names))]
create('t03-preparation-review-packet.json',(json.dumps(dict(status='Actual19/16 preparation HIGH pending; production drawer unchanged',protected=protected,pinned_files=pins),indent=2)+'\n').encode())
print(sha((ref/'t03-preparation-review-packet.json').read_bytes()),len(pins),len(records))
