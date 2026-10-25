"""Check inherited bytes and application diffs without restoring or publishing."""
from pathlib import Path
import hashlib,json,subprocess,zipfile
ROOT=Path(__file__).resolve().parents[5];HERE=Path(__file__).resolve().parent
def digest(raw):return hashlib.sha256(raw).hexdigest()
def dump(p,obj):p.write_bytes((json.dumps(obj,indent=2,sort_keys=True)+'\n').encode('utf-8'))
def git(*args):
 result=subprocess.run(['git',*args],cwd=ROOT,capture_output=True)
 if result.returncode:raise RuntimeError('Git read failed: '+str(args))
 return result.stdout
def application_chunks(raw):
 return [b'diff --git '+part for part in raw.split(b'diff --git ')[1:] if part.startswith((b'a/app/',b'a/core/',b'a/feature/'))]
def appstatus(raw):return [line for line in raw.splitlines() if line[3:].startswith((b'app/',b'core/',b'feature/'))]
baseline=json.loads((HERE/'baseline.json').read_bytes());expected={
'docs/architecture/data-layer.md','docs/architecture/design-system.md','docs/architecture/implementation-status.md','docs/architecture/mvi-architecture.md','docs/architecture/ui-navigation.md','docs/audit-remediation.md','docs/audits/math/evidence.md','docs/audits/math/final-case-matrix.json','docs/audits/math/final-case-matrix.md','docs/audits/math/inventory.md','docs/audits/math/reference/index.md','docs/audits/math/reference/nondevice-continuation-v1/progress-checklist.md','docs/audits/math/reference/nondevice-review-checkpoint-v2/remaining-task-handoffs.md','docs/audits/math/report.md','docs/audits/math/source-scan-routing.json','docs/features/favorites-profiles.md','docs/features/hit-factor.md','docs/features/settings-prefs.md','docs/features/sniper-mode.md'}
changed=[];missing=[];archive_errors=[]
with zipfile.ZipFile(HERE/'inherited-authorities.zip') as archive:
 for row in baseline['inherited']:
  raw=archive.read(row['path'])
  if len(raw)!=row['bytes'] or digest(raw)!=row['sha256']:archive_errors.append(row['path'])
  p=ROOT/row['path']
  if not p.is_file():missing.append(row['path'])
  elif digest(p.read_bytes())!=row['sha256']:changed.append(row['path'])
currentdiff=git('diff','--binary');currentstatus=git('status','--porcelain=v1','--untracked-files=all')
checks={'inherited_archive_payloads_exact':not archive_errors,'no_inherited_missing':not missing,'only_authorized_inherited_changes':set(changed)==expected,'application_diff_unchanged':application_chunks(currentdiff)==application_chunks((HERE/'diff.snapshot').read_bytes()),'application_status_unchanged':appstatus(currentstatus)==appstatus((HERE/'status.snapshot').read_bytes()),'staged_diff_unchanged':git('diff','--cached','--binary')==(HERE/'staged.snapshot').read_bytes(),'head_unchanged':git('rev-parse','HEAD')==(HERE/'head.snapshot').read_bytes()}
matrix=json.loads((ROOT/'docs/audits/math/final-case-matrix.json').read_bytes());inputs={r['path'] for r in matrix['inputs']}
outputs={'docs/audits/math/source-scan-current.md','docs/audits/math/source-scan-current.manifest.json'}
checks['no_matrix_publication_output_cycle']=not(inputs&outputs)
pins={r['path']:r for r in baseline['inherited']}
checks['publication_pair_unchanged']=all(digest((ROOT/p).read_bytes())==pins[p]['sha256'] for p in outputs)
checks['all_current_production_sources_exact']=all(digest((ROOT/s['path']).read_bytes())==s['sha256'] for s in matrix['sources'])
result={'status':'PASS' if all(checks.values()) else 'FAIL','checks':checks,'inherited_records':len(baseline['inherited']),'changed':changed,'missing':missing,'archive_errors':archive_errors,'new_source_count':len(matrix['sources']),'qualification':'Only authorized inherited documentation changes; HEAD/staged/application diff and source-pair preservation checked. Baseline raw Git-index identity was not captured and is NOT_ESTABLISHED; no raw-index immutability inferred. Old frozen packet pins stay historical; current archive is not a generic alias registration.'}
dump(HERE/'preservation.json',result);print(json.dumps({'status':result['status'],'checks':checks}));raise SystemExit(0 if all(checks.values()) else 1)
