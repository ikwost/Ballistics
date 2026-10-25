from pathlib import Path
import json,hashlib,subprocess,xml.etree.ElementTree as E
r=Path('docs/audits/math/reference');sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def new(n,b):
    with (r/n).open('xb') as f:f.write(b if isinstance(b,bytes) else (json.dumps(b,indent=2)+'\n').encode())
pins=json.loads((r/'w17-baseline-pins.json').read_bytes())
owned=[pins[0]['path'],pins[1]['path'],'feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/AerodynamicJumpPublicationTest.kt']
current=Path(owned[0]).read_bytes();assert current==(r/'w17-production.proposal').read_bytes()
text=current.decode();ts=json.loads((r/'w17-production-transforms.json').read_bytes())
for t in reversed(ts):
    a,b=t['old'],t['new']
    if b:assert text.count(b)==1;text=text.replace(b,a)
    else:
        anchor='        _uiState.update { current ->\n            current.copy(\n                windBracket = current.windBracket.copy(directionClockHour = effectiveClock)'
        assert text.count(anchor)==1;text=text.replace(anchor,a+anchor)
assert text.encode()==(r/'w17-before-SniperViewModel.kt.snapshot').read_bytes()
fixture=json.loads((r/'w17-w13-fixture-transforms.json').read_bytes())
assert Path(owned[1]).read_text().replace(fixture['new'],fixture['old']).encode()==(r/'w17-before-WindClockBoundaryTest.kt.snapshot').read_bytes()
for pin in pins[2:]:assert sha(Path(pin['path']).read_bytes())==pin['sha256'].upper()
history=json.loads((r/'w17-protected-history.json').read_bytes())['pinned_files']
for pin in history:assert sha(Path(pin['path']).read_bytes())==pin['sha256']
for pin in json.loads((r/'w17-frozen-test-pins.json').read_bytes()):assert sha(Path(pin['path']).read_bytes())==pin['sha256'].upper()
results=[]
for stage in ['w17-publication-red','w17-publication-green','w17-vm-compat','w17-async-compat','w17-clock-compat']:
    exit=json.loads((r/(stage+'-exit.json')).read_bytes());suite=E.parse(r/(stage+'.xml')).getroot()
    compilers=list(r.glob(stage+'-executed*.json'))
    for p in compilers:assert json.loads(p.read_bytes())['incremental'] is False
    result={'stage':stage,'native_exit':exit['native_exit'],'actual_executed_compilers':len(compilers),**suite.attrib}
    if stage.endswith('red'):assert suite.attrib['failures']=='8' and exit['native_exit']==1
    else:assert exit['native_exit']==0 and all(suite.attrib[k]=='0' for k in ['failures','errors','skipped'])
    results.append(result)
assert sum(int(x['tests']) for x in results[1:])==71
check=subprocess.run(['git','diff','--check','--',*owned],capture_output=True);new('w17-source-diff-check.txt',check.stdout+check.stderr);assert check.returncode==0
def outside(data):return b'diff --git '.join(c for c in data.split(b'diff --git ') if not any(p.encode() in c.split(b'\n',1)[0] for p in owned))
now=subprocess.run(['git','diff','--binary'],capture_output=True,check=True).stdout
assert outside(now)==outside((r/'w17-baseline-diff.snapshot').read_bytes())
new('w17-final-source-results.json',{'results':results,'green_total':71,'exact_production_inverse':True,'exact_fixture_inverse':True,'unrelated_tracked_diff_exact':True,'protected_history_leaves':len(history),'accuracy':'Publication conformance only. Empirical AJ, performance/allocations, physical devices, DI creation NOT_RUN. Profile handedness not forwarded; raw RH default preserved.'})
for p in owned:new('w17-final-'+Path(p).name+'.snapshot',Path(p).read_bytes())
review=[{'path':p.as_posix(),'sha256':sha(p.read_bytes())} for p in sorted(r.glob('w17-*')) if p.is_file()]
review += [{'path':p,'sha256':sha(Path(p).read_bytes())} for p in owned]+pins[2:6]
for p in review:p['sha256']=p['sha256'].upper()
new('w17-final-source-review-packet.json',{'pinned_files':review,'qualification':'Final source/test HIGH before six documentation appends.'})
print(sha((r/'w17-final-source-review-packet.json').read_bytes()),len(review))
