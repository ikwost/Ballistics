from pathlib import Path
import hashlib,json,xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
suite=ET.parse(ref/'t15-native-red.xml').getroot()
assert suite.attrib['tests']=='15' and suite.attrib['failures']=='11' and suite.attrib['errors']=='0'
assert json.loads((ref/'t15-native-red-exit.json').read_bytes())['native_exit']==1
cases=[]
for c in suite.findall('testcase'):
    failure=c.find('failure')
    cases.append(dict(name=c.attrib['name'],status='FIRST coverage control PASS' if failure is None else 'GENUINE first rendered assertion RED',first_failure=None if failure is None else failure.attrib['message']))
captures=sorted(p for p in ref.iterdir() if p.name.startswith('t15-native-red-') and p.suffix=='.png');assert len(captures)==15
records=sorted(p for p in ref.iterdir() if p.name.startswith('t15-native-red-executed') and p.suffix=='.json')
for p in records:assert json.loads(p.read_bytes())['incremental'] is False
create('t15-baseline-result.json',(json.dumps(dict(xml=suite.attrib,cases=cases,native_exit=1,actual_doFirst_false=len(records),captures=15,attribution='Eight absence first assertions fail for missing/one/no bitmap/coincident/zero/NaN/Inf length and finezoom1; nearbelowzoom5 absence also fails. Equalityzoom5 and cm-period first line assertions fail. Eleven rendering cases one physical-grid capability; later line/gap probes not independently RED. Four controls disabled/nonfinite-reference/ordinary20px/inch20.32px PASS. All400px/density1 preconditions execute before captures/assertions.',limitations='Actual scaled public drawer; no injected Overlay lifecycle/gesture or instrumentation/device execution. Conditional Koin compileSafety bypass means DI correctness NOT_RUN. Helper failure excerpt not full Gradle stdout. Timing/allocation NOT_RUN.'),indent=2)+'\n').encode())
protected=[]
for name in ['t15-planning-review-packet.json','t15-planning-supplement-review-packet.json','t15-corrected-pretest-review-packet.json','t03-final-source-review-packet.json','t03-documentation-review-packet.json','t02-final-source-review-packet.json','t13-final-source-review-packet.json','t05-final-source-review-packet.json','t17-final-source-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data)
    for p in packet['pinned_files']:assert sha((root/p['path']).read_bytes())==p['sha256']
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(packet['pinned_files']),mismatches=0))
names=['t15-native-red.xml','t15-native-red-helper-output.txt','t15-native-red-exit.json','t15-baseline-result.json','t15-freeze-preparation.py']+[p.name for p in captures]
names += [p.name for p in ref.iterdir() if p.name.startswith('t15-native-red-') and p.suffix=='.json' and p.name not in names]
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in sorted(set(names))]
create('t15-preparation-review-packet.json',(json.dumps(dict(status='Actual15/11 preparation HIGH pending; production drawer unchanged',protected=protected,pinned_files=pins),indent=2)+'\n').encode())
print(sha((ref/'t15-preparation-review-packet.json').read_bytes()),len(pins),len(records))
