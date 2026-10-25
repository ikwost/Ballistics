from pathlib import Path
import hashlib,json,xml.etree.ElementTree as ET,subprocess
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
proof=json.loads((ref/'t05-repair-reference-pretest.json').read_bytes())
allowed={p['path']:(p['before_sha'],p['after_sha']) for p in proof['source_changes']}
protected=[]
for name in ['t05-preparation-review-packet.json','t17-final-source-review-packet.json','t17-documentation-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data);exceptions=[]
    for p in packet['pinned_files']:
        current=sha((root/p['path']).read_bytes())
        if current==p['sha256']:continue
        assert p['path'] in allowed and (p['sha256'],current)==allowed[p['path']]
        exceptions.append(dict(path=p['path'],reason='HIGH-authorized overload/caller/new first-coverage core reference counterpart'))
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(packet['pinned_files']),approved_exceptions=exceptions,mismatches=0))
results=[]
for stage,count in [('core-green',11),('vm-green',27)]:
    x=ET.fromstring((ref/f't05-{stage}.xml').read_bytes());assert (int(x.attrib['tests']),int(x.attrib['failures']),int(x.attrib['errors']),int(x.attrib.get('skipped','0')))==(count,0,0,0)
    assert json.loads((ref/f't05-{stage}-exit.json').read_bytes())['native_helper_exit']==0
    actual=[]
    for p in ref.iterdir():
        if p.is_file() and p.name.startswith(f't05-{stage}-executed') and p.suffix=='.json':
            j=json.loads(p.read_bytes());assert j['incremental'] is False;actual.append(p.name)
    results.append(dict(stage=stage,tests=count,failures=0,errors=0,skipped=0,timestamp=x.attrib['timestamp'],native_helper_exit=0,actual_doFirst_false=len(actual)))
for p in proof['source_changes']:assert sha((root/p['path']).read_bytes())==p['after_sha']
test='feature/target/impl/src/test/java/com/eli/ballisticspec/ui/target/TargetAnalysisViewModelTest.kt'
assert (root/test).read_bytes()==(ref/'t05-vm-pretest.kt.snapshot').read_bytes()
diff=subprocess.run(['git','diff','--check'],cwd=root,capture_output=True)
create('t05-final-source-diff-output.txt',diff.stdout+diff.stderr)
create('t05-final-source-diff-exit.json',(json.dumps(dict(native_exit=diff.returncode))+'\n').encode('utf-8'));assert diff.returncode==0
names=sorted(p.name for p in ref.iterdir() if p.is_file() and (p.name.startswith('t05-core-green') or p.name.startswith('t05-vm-green') or p.name.startswith('t05-repaired-') or p.name.startswith('t05-owned-') or p.name.startswith('t05-final-source-diff-') or p.name in ['t05-repair-reference-pretest.json','t05-freeze-repair-references.py','t05-freeze-final-source.py']))
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]
pins.extend(dict(path=p['path'],sha256=p['after_sha']) for p in proof['source_changes'])
pins.append(dict(path=test,sha256=sha((root/test).read_bytes())))
packet=dict(status='T05 bounded source/test freeze; HIGH final source review pending',results=results,total_PASS=38,
 source_scope='New explicit image-aspect3arg overload only plus actual captured currentDomain.aspectRatio argument. Old2arg full body/signature exact. Coordinates promoted before subtraction; squared image metric; <=P1 ties. Positive finite .005 supported without floor; no new invalid-point/aspect policy.',
 references='Seven analytical3arg references FIRST coverage/PASS after addition; legacy4 unchanged. Existing VM22 preserved; five new VM fixtures exact baseline->GREEN.',
 attribution='VM27/2 genuine landscape/portrait first selected.P1 assertions ->27PASS. Later selected.P2 coverage reached GREEN only. Photo setup action exists; no explicit prepared photo assertion; actual pin changes prove existing photo guard passed. Mode/aspect/pins explicitly asserted.',
 limitations='Source constant two-pin arithmetic; no timing/allocation/physical-device/calibration-accuracy claim. JVM DI correctness not tested. T17 numerical policies/T04 zero-canvas/reinit/whole audit final reconciliation remain open.',
 protected=protected,pinned_files=pins)
create('t05-final-source-review-packet.json',(json.dumps(packet,indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t05-final-source-review-packet.json').read_bytes()),len(pins),results)
