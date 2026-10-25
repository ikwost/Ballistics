from pathlib import Path
import hashlib,json,xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
results=[]
for stage,n,failed,exitcode in [('vm-red',27,2,1),('legacy-compat',4,0,0)]:
    x=ET.fromstring((ref/f't05-{stage}.xml').read_bytes())
    assert (int(x.attrib['tests']),int(x.attrib['failures']),int(x.attrib['errors']))==(n,failed,0)
    assert json.loads((ref/f't05-{stage}-exit.json').read_bytes())['native_helper_exit']==exitcode
    failures=[dict(name=t.attrib['name'],message=t.find('failure').attrib['message']) for t in x.findall('testcase') if t.find('failure') is not None]
    compiler=[]
    for p in ref.iterdir():
        if p.is_file() and p.name.startswith(f't05-{stage}-executed') and p.suffix=='.json':
            j=json.loads(p.read_bytes());assert j['incremental'] is False;compiler.append(p.name)
    results.append(dict(stage=stage,tests=n,failures=failed,errors=0,timestamp=x.attrib['timestamp'],native_helper_exit=exitcode,first_failures=failures,actual_doFirst_false=len(compiler)))
planning=json.loads((ref/'t05-planning-review-packet.json').read_bytes())
pretest=json.loads((ref/'t05-pretest-review-packet.json').read_bytes())
for p in pretest['pinned_files']:assert sha((root/p['path']).read_bytes())==p['sha256']
protected=[]
for name in ['t17-final-source-review-packet.json','t17-documentation-review-packet.json']:
    packet=json.loads((ref/name).read_bytes())
    for p in packet['pinned_files']:assert sha((root/p['path']).read_bytes())==p['sha256']
    protected.append(dict(packet=name,sha256=sha((ref/name).read_bytes()),pins_checked=len(packet['pinned_files']),mismatches=0))
for s in json.loads((ref/'t05-predeclared-planning.json').read_bytes())['sources']:
    if '/test/' not in s['path']:assert sha((root/s['path']).read_bytes())==s['sha256']
names=sorted(p.name for p in ref.iterdir() if p.is_file() and (p.name.startswith('t05-vm-red') or p.name.startswith('t05-legacy-compat') or p.name in ['t05-vm-pretest.kt.snapshot','t05-vm-test-owned.diff','t05-vm-pretest-policy.json','t05-predeclared-planning.json','t05-pretest-review-packet.json','t05-planning-review-packet.json','t05-freeze-preparation.py']))
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]
for s in json.loads((ref/'t05-predeclared-planning.json').read_bytes())['sources']:
    pins.append(dict(path=s['path'],sha256=sha((root/s['path']).read_bytes())))
packet=dict(status='T05 actual preparation/baseline frozen; HIGH gate required before production patch',results=results,
 attribution='Two genuine selected.P1 identity assertion failures; prepared photo/CALIBRATE_SCALE/aspect/pin assertions PASS. Later selected.P2/cancel assertions not independently executed in these failing methods. Other25 VM cases and core4 PASS.',
 compatibility='Original22 VM methods preserved by exact insertion inverse; frozen descriptive21 error qualified by authoritative22 supplemental. Old2arg helper remains byte-exact. No nonexistent-overload tests or compile RED.',
 next='Only after HIGH: explicit image-aware overload and actual VM aspect argument; preserve2arg ABI/body. New analytical3arg references FIRST coverage. No point/5px/rotation/reinit/resource policies.',
 cost='No timing/allocation/device evidence; source scope forthcoming. JVM domain/feature tests do not establish DI correctness.',protected=protected,pinned_files=pins)
create('t05-preparation-review-packet.json',(json.dumps(packet,indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t05-preparation-review-packet.json').read_bytes()),len(pins),results)
