from pathlib import Path
import hashlib,json,subprocess
r=Path('docs/audits/math/reference');sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def new(name,value):
    with (r/name).open('xb') as f:f.write(value if isinstance(value,bytes) else (json.dumps(value,indent=2)+'\n').encode())
source=json.loads((r/'b18-b19-resume-final-source-review-packet.json').read_bytes())
for p in source['pinned_files']:assert sha(Path(p['path']).read_bytes())==p['sha256'],p['path']
proof=json.loads((r/'b18-b19-resume-documentation-v2-append-proof.json').read_bytes())['proofs']
owned=[p['path'] for p in proof]
for p in proof:
    current=Path(p['path']).read_bytes();old=(r/('b18-b19-before-'+Path(p['path']).name+'.snapshot')).read_bytes()
    assert current[:len(old)]==old and sha(current)==p['new_sha256'] and sha(old)==p['old_sha256']
    assert not current.startswith(b'\xef\xbb\xbf')
oldhistory=json.loads((r/'b18-b19-inherited-history-pins.json').read_bytes())
resumehistory=json.loads((r/'b18-b19-resume-history-pins.json').read_bytes())
for manifest in (oldhistory,resumehistory):
    for p in manifest:
        path=p['path'].replace('\\','/')
        if path not in owned:assert sha(Path(p['path']).read_bytes())==p['sha256'],p['path']
usecase='core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/CalculateSniperSolutionUseCase.kt'
original=(r/'b18-b19-before-usecase.kt.snapshot').read_bytes();current=Path(usecase).read_bytes()
lines=current.splitlines(keepends=True)
added={b'import com.eli.ballisticspec.core.model.TwistDirection',b'import com.eli.ballisticspec.core.model.twistDirection',b'            twistDirectionRight = (profile?.twistDirection ?: TwistDirection.RIGHT_HAND) == TwistDirection.RIGHT_HAND,'}
assert sum(line.rstrip(b'\r\n') in added for line in lines)==3
assert b''.join(line for line in lines if line.rstrip(b'\r\n') not in added)==original
owned.append(usecase)
def outside(data):
    text=data.decode('utf-8').replace('\r\n','\n')
    return 'diff --git '.join(c for c in text.split('diff --git ') if not any(p in c.split('\n',1)[0] for p in owned)).rstrip('\n')
now=subprocess.run(['git','diff','--binary'],capture_output=True,check=True).stdout
assert outside(now)==outside((r/'b18-b19-resume-baseline.diff').read_bytes())
check=subprocess.run(['git','diff','--check','--',*owned],capture_output=True)
new('b18-b19-resume-doc-v2-diff-check.txt',check.stdout+check.stderr);assert check.returncode==0
verify=json.loads((r/'b18-b19-resume-doc-v3-verify-exit.json').read_bytes());assert verify['native_exit_code']==0
new('b18-b19-resume-documentation-v2-results.json',{'verify_docs_exit':0,'prefixes_exact':6,'inherited_history_leaves':len(oldhistory),'resumed_history_leaves':len(resumehistory),'non_doc_history_exact':True,'unrelated_tracked_diff_exact':True,'source_packet_pins_exact':len(source['pinned_files']),'production_inverse_exact':True,'generic_python_missing':'Initial docs verification preceded append and is excluded as postappend evidence; prepared .venv-docs Python applied append and fresh v2 gate passed.','accuracy':'Forwarding/publication conformance only; empirical spin/AJ, physical field/device/lifecycle, runtime/allocation and DI correctness NOT_RUN. Mapper/editor/persistence unchanged source only; no runtime mapper claim.','source_high_pass':sha((r/'b18-b19-resume-final-source-review-packet.json').read_bytes()),'w17_docs_high_pass':'26569C083772D154D372513490B3388F17112A3DBEC7B5FCE46995D602743FF7'})
files=sorted({*r.glob('b18-b19-resume-doc*'),r/'b18-b19-resume-append-documentation.py',r/'b18-b19-resume-correct-documentation.py',r/'b18-b19-resume-freeze-documentation-v2.py',r/'b18-b19-resume-final-source-review-packet.json',r/'b18-b19-resume-final-source-results.json'})
pins=[{'path':p.as_posix(),'sha256':sha(p.read_bytes())} for p in files if p.is_file()]+[{'path':p['path'],'sha256':sha(Path(p['path']).read_bytes())} for p in proof]
new('b18-b19-resume-documentation-v2-review-packet.json',{'pinned_files':pins,'source_high_pass':sha((r/'b18-b19-resume-final-source-review-packet.json').read_bytes()),'prior_documentation_packet':'EB8D37809CD2707A6B788C51B1EA2ADECB5E24233212998E2CD845D24B39B3E0 retained; HIGH requested report plain-unit-route/parser complexity wording corrections only; no test/code changes.', 'qualification':'Six append-only docs; all source/test pins, old prefixes and non-doc old leaves exact after fresh verify_docs PASS; no next group started.'})
print(sha((r/'b18-b19-resume-documentation-v2-review-packet.json').read_bytes()),len(pins))