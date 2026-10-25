from pathlib import Path
import hashlib,json,xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
suite=ET.parse(ref/'t02-native-red.xml').getroot();assert suite.attrib['tests']=='9' and suite.attrib['failures']=='3' and suite.attrib['errors']=='0'
assert json.loads((ref/'t02-native-red-exit.json').read_bytes())['native_exit']==1
cases=[]
for c in suite.findall('testcase'):
    f=c.find('failure');cases.append(dict(name=c.attrib['name'],status='PASS' if f is None else 'GENUINE first panX assertion RED',first_failure=None if f is None else f.attrib['message']))
records=sorted(p for p in ref.iterdir() if p.name.startswith('t02-native-red-executed') and p.suffix=='.json')
for p in records:assert json.loads(p.read_bytes())['incremental'] is False
metadata=dict(status='Actual baseline frozen; HIGH preparation review required before clamp repair',xml=suite.attrib,cases=cases,native_exit=1,actual_doFirst_false=len(records),
    attribution='All actual density1/400x300/rootbounds/load and zoom2/pan180,-140 preparation passed; resized remembered dimensions200x100 passed. Deficits first fail panX180 vs100/0/100. Later panY assertion not independently RED; frozen system-out independently observes stale -140. Six controls FIRST coverage PASS, not reproduced defects.',
    scope='No clamp changes; only prior HIGH read-only semantics metadata. Actual real single-pointer gesture/current factor2 yielded the fixed physical preparation. Parent/URI/scanner reset and gesture-boundary controls passed.',
    limitations='Desktop NATIVE configuredSDK34; no emulator/physical device/DI/timing/allocation certification. Helper log is emitted failure excerpt, not full Gradle stdout. Actual XML immediately archived before any next invocation.')
create('t02-baseline-result.json',(json.dumps(metadata,indent=2)+'\n').encode())
protected=[]
for name in ['t02-pretest-corrected-review-packet.json','t02-semantics-seam-review-packet.json','t13-final-source-review-packet.json','t13-documentation-final-review-packet.json','t05-final-source-review-packet.json','t17-final-source-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data)
    for p in packet['pinned_files']:assert sha((root/p['path']).read_bytes())==p['sha256']
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(packet['pinned_files']),mismatches=0))
names=['t02-baseline-result.json','t02-freeze-preparation.py','t02-native-red.xml','t02-native-red-helper-output.txt','t02-native-red-exit.json']
names += [p.name for p in ref.iterdir() if p.name.startswith('t02-native-red-') and p.suffix=='.json' and p.name not in names]
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in sorted(set(names))]
create('t02-preparation-review-packet.json',(json.dumps(dict(status='T02 actual9/3 preparation HIGH pending; production frozen',protected=protected,pinned_files=pins),indent=2)+'\n').encode())
print(sha((ref/'t02-preparation-review-packet.json').read_bytes()),len(pins),len(records))
