from pathlib import Path
import hashlib,json,xml.etree.ElementTree as ET,subprocess
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with (ref/n).open('xb') as f:f.write(b)
repair=json.loads((ref/'t17-owned-repair-proof.json').read_bytes())
allowed={p['path']:(p['before_sha'],p['after_sha']) for p in repair['source_changes']}
test='app/src/test/java/com/eli/ballisticspec/ui/target/TargetPhysicalDirectionRtlTest.kt'
allowed[test]=(repair['fixture_before_sha'],repair['fixture_after_sha'])
protected=[]
for name in ['t17-preparation-review-packet.json','u04-final-source-review-packet.json','u04-documentation-review-packet.json','w08-ui-final-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data);pins=packet['pinned_files'];exceptions=[]
    for p in pins:
        current=sha((root/p['path']).read_bytes())
        if current==p['sha256']:continue
        if p['path'] in allowed and (p['sha256'],current)==allowed[p['path']]:
            exceptions.append(dict(path=p['path'],old_sha=p['sha256'],current_sha=current,reason='HIGH approved icon substitution or PNG prefix-only fixture counterpart'))
        else:raise AssertionError((name,p['path'],p['sha256'],current))
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(pins),approved_exceptions=exceptions,unapproved_mismatches=0))
results=[]
for stage,count in [('native-green',12),('rotate-compat',3),('transform-compat',4)]:
    x=ET.fromstring((ref/f't17-{stage}.xml').read_bytes())
    assert (x.attrib['tests'],x.attrib['failures'],x.attrib['errors'])==(str(count),'0','0')
    exit_record=json.loads((ref/f't17-{stage}-exit.json').read_bytes());assert exit_record['native_helper_exit']==0
    results.append(dict(stage=stage,tests=count,failures=0,errors=0,timestamp=x.attrib['timestamp'],native_helper_exit=0))
for p in repair['source_changes']:assert sha((root/p['path']).read_bytes())==p['after_sha']
assert (root/test).read_bytes().replace(b't17-native-green-',b't17-native-capture3-')==(ref/'t17-native-capture3-pretest.kt.txt').read_bytes()
diff=subprocess.run(['git','diff','--check'],cwd=root,capture_output=True)
create('t17-final-diff-check-output.txt',diff.stdout+diff.stderr)
assert diff.returncode==0
create('t17-final-diff-check-exit.json',(json.dumps(dict(native_exit=diff.returncode))+'\n').encode('utf-8'))
names=sorted(p.name for p in ref.iterdir() if p.is_file() and (p.name.startswith('t17-native-green') or p.name.startswith('t17-rotate-compat') or p.name.startswith('t17-transform-compat') or p.name.startswith('t17-final-diff') or '-repaired.kt.txt' in p.name or p.name in ['t17-owned-repair-proof.json','t17-apply-icon-repair.py']))
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]
for p in repair['source_changes']:pins.append(dict(path=p['path'],sha256=p['after_sha']))
pins.append(dict(path=test,sha256=sha((root/test).read_bytes())))
for relative in ['core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/RotateTargetImageUseCase.kt','core/domain/src/main/java/com/eli/ballisticspec/domain/util/ImageTransformUtil.kt','core/domain/src/test/java/com/eli/ballisticspec/domain/usecase/RotateTargetImageUseCaseTest.kt','core/domain/src/test/java/com/eli/ballisticspec/domain/util/ImageTransformUtilTest.kt']:
    pins.append(dict(path=relative,sha256=sha((root/relative).read_bytes())))
compiler={s:[json.loads((ref/n).read_bytes()) for n in names if n.startswith(f't17-{s}-executed')] for s in ['native-green','rotate-compat','transform-compat']}
assert all(c['incremental'] is False for records in compiler.values() for c in records)
packet=dict(status='T17/T04 bounded physical-icon source/test freeze; HIGH review pending',source_scope='Three physical-icon import/reference substitutions only; exact inverse recovers tagged sources. Source0 recovered by prior two-tag seam proof. CCW explicit flip/navigation Undo/up-down/NONE/layout/callback/user edits unchanged.',
 results=results,total_PASS=19,baseline='Third actual12/7 genuine RTL rendering cases across three files after LTR/dimension/asymmetry/callback controls; five controls already PASS',
 fixture='Only predeclared PNG output-prefix differs RED->GREEN, exact inverse. All assertions/oracles/literals unchanged; historical captures untouched at original paths.',
 final_png_count=sum(1 for n in names if n.startswith('t17-native-green-') and n.endswith('.png')),
 compiler_actual_false_counts={s:len(v) for s,v in compiler.items()},selected_not_execution=True,
 di_correctness='NOT_RUN for app harness compileSafety true->false; domain compatibility does not validate DI',
 cost='Static icon selection/source audit only; UI runtime/allocation and physical-device behavior NOT_RUN',
 open=['T17 quantization/tie/nonfinite and T16 numeric integration','T04 zero-canvas/reinit policy','current-source final audit reconciliation','whole audit completion','device touch/IME/physical rendering'],
 diff_check_native_exit=0,protected=protected,pinned_files=pins)
create('t17-final-source-review-packet.json',(json.dumps(packet,indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t17-final-source-review-packet.json').read_bytes()),len(pins),results)
