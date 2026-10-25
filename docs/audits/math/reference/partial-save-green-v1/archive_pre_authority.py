"""Physical pre-authority snapshot before any index/authority mutation; no publication."""
import datetime,hashlib,json,zipfile
from pathlib import Path,PurePosixPath
ROOT=Path.cwd();LEAF=Path(__file__).resolve().parent
def sha(b):return hashlib.sha256(b).hexdigest().upper()
def pin(p):
    b=p.read_bytes();return dict(path=p.relative_to(ROOT).as_posix(),bytes=len(b),sha256=sha(b))
def read(p):return json.loads((ROOT/p).read_text(encoding='utf-8'))
def records(obj):
    if isinstance(obj,dict):
        if {'path','bytes','sha256'}<=obj.keys():yield {k:obj[k] for k in ['path','bytes','sha256']}
        for v in obj.values():yield from records(v)
    elif isinstance(obj,list):
        for v in obj:yield from records(v)
matrix='docs/audits/math/final-case-matrix.json'
manifests=['docs/audits/math/reference/final-case-matrix-v1/review-manifest.json','docs/audits/math/reference/final-reconciliation-publication-v1/review-manifest.json']
m=read(matrix);assert len(m['inputs'])==249 and len(m['cases'])==110
expected=[dict(container=matrix,record=r) for r in m['inputs']]
for name in manifests:expected.extend(dict(container=name,record=r) for r in records(read(name)))
paths={r['record']['path'] for r in expected}|set(manifests)|{matrix,'docs/audits/math/final-case-matrix.md','docs/audits/math/source-scan-routing.json','docs/audits/math/source-scan-current.md','docs/audits/math/source-scan-current.manifest.json','scripts/agent/math_case_matrix.py','scripts/agent/test_math_case_matrix.py','scripts/agent/documentation.psd1','scripts/agent/common.ps1','scripts/agent/verify_docs.ps1'}
# Existing resolution contracts and their byte-exact raw archives remain interpretable after future authority edits.
for folder in ['native-log-resolution-v1','native-log-metadata-v1','favorites-green-metadata-v1','target-stopped-index-resolution-v1','timer-wait-aware-index-resolution-v1','h04-route-reentry-metadata-v1','wind-raw-diff-archival-v1','gaussian-sources-metadata-v1']:
    parent=ROOT/'docs/audits/math/reference'/folder
    if parent.is_dir():paths.update(p.relative_to(ROOT).as_posix() for p in parent.rglob('*') if p.is_file())
for n in paths:
    q=PurePosixPath(n);assert not q.is_absolute() and '..' not in q.parts and (ROOT/n).is_file() and not (ROOT/n).is_symlink(),n
pins=[pin(ROOT/n) for n in sorted(paths)];by={r['path']:r for r in pins}
checks=[]
for item in expected:
    r=item['record'];p=by[r['path']];equal=p['bytes']==r['bytes'] and p['sha256']==r['sha256'].upper()
    candidates=[c for c in pins if c['sha256']==r['sha256'].upper() and c['bytes']==r['bytes'] and c['path']!=r['path']]
    checks.append(dict(container=item['container'],expected=r,physical_current=p,physical_equals_expected=equal,byte_exact_candidate_raw_snapshots=candidates,qualification='Exact physical bytes; no claim that a derived current view equals its original raw identity. Candidates require their own existing contract context; no new alias registration.'))
assert all(c['physical_equals_expected'] for c in checks if c['container']==matrix)
archive=LEAF/'pre-authority-physical.zip'
with zipfile.ZipFile(archive,'x',compression=zipfile.ZIP_DEFLATED) as z:
    for p in pins:z.write(ROOT/p['path'],p['path'])
with zipfile.ZipFile(archive) as z:
    assert len(z.namelist())==len(set(z.namelist()))==len(pins)
    for p in pins:
        b=z.read(p['path']);assert len(b)==p['bytes'] and sha(b)==p['sha256'] and pin(ROOT/p['path'])==p
out=dict(status='PASS_PHYSICAL_PRE_AUTHORITY_ARCHIVE',utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),archive=pin(archive),physical_records=pins,matrix_input_pins='249/249 MATCH before index/authority mutation',historical_expected_bindings=checks,limits='Physical current bytes and historical expected records are separate. Existing resolution-contract bytes retained; no blanket raw alias qualification, no current-source/matrix validation or publication. Original matrix446 routes remains historical versus current452 production files. Source-pair freshness remains STALE.')
with (LEAF/'pre-authority-archive.json').open('x',encoding='utf-8',newline='\n') as f:json.dump(out,f,indent=2);f.write('\n')
print(json.dumps(dict(status=out['status'],physical_records=len(pins),expected_bindings=len(checks),physical_mismatches=[dict(container=c['container'],path=c['expected']['path'],exact_candidates=len(c['byte_exact_candidate_raw_snapshots'])) for c in checks if not c['physical_equals_expected']])))
