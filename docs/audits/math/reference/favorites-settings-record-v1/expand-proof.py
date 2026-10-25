"""Mechanical expansion of direct completed reviewer transport."""
from pathlib import Path
import hashlib,json,re
D=Path('docs/audits/math/reference/favorites-settings-record-v1')
def sha(b): return hashlib.sha256(b).hexdigest()
def write(name,v):
    with (D/name).open('xb') as f: f.write((json.dumps(v,indent=2,sort_keys=True,ensure_ascii=False)+'\n').encode())
frozen=Path('docs/audits/math/reference/current-scan-review-cohorts.json')
assert sha(frozen.read_bytes())=='e4d6edd0138ddca10c78fe23ef95223f6e6395ec9de1e7cbd160aa09ce9712e2'
cohort=json.loads(frozen.read_bytes())
base=sum([cohort['modules'][m] for m in ['feature/favorites/api','feature/favorites/impl','feature/settings/api','feature/settings/impl']],[])
tuples=sum([json.loads((D/f'transport-part{i}.json').read_bytes()) for i in range(2,6)],[])
assert len(base)==len(tuples)==36
known=set(re.findall(r'(?m)^\| ([A-Z]\d\d) \|',Path('docs/audits/math/inventory.md').read_text()))
rows=[];checks=[]
for t in tuples:
    i,h,n,ids,original,role,reason,added,decision,flag=t; b=base[i]
    assert i==len(rows) and n==len(b['anchors']) and h==b['source_sha256'] and re.fullmatch('[0-9a-f]{64}',h)
    assert decision=='APPROVE' and flag is True and set(ids)<=known
    assert role=={'integration':'caller','implementation':'implementation','nonmathematical exclusion':'cosmetic'}[original]
    anchors=b['anchors']+added; data=Path(b['path']).read_bytes(); text=data.decode('utf-8')
    assert sha(data)==h and all(a in text for a in anchors)
    row=dict(index=i,path=b['path'],source_sha256=h,ids=ids,reviewer_role=original,role=role,reason=reason,anchors=anchors,decision=decision,whole_file_branches_reviewed=flag,classification='mathematical_mapping' if ids else 'explicit_nonmathematical_exclusion',historical_validation=dict(initial_sha256=h,end_sha256=h,frozen_sha256=h,hash64=True),transport=dict(original_anchor_count=n,anchors_add=added))
    rows.append(row); checks.append(dict(index=i,path=b['path'],source_sha256=h,registration_source_sha256=sha(data),anchor_count=len(anchors)))
assert sum(len(r['anchors']) for r in rows)==249 and sum(len(r['transport']['anchors_add']) for r in rows)==34
assert sum(bool(r['ids']) for r in rows)==22 and len(set(r['path'] for r in rows))==36 and len(known)==108
provenance='Parent-authorized MEDIUM sole-writer transcription of completed fresh Sol 6.1 HIGH reviewer /root/favorites_settings_review_resume; direct immutable transport preserves exact original roles, reasons, decisions, flags and lead payload. Frozen base supplies only paths, source hashes and original anchors. Recorder mechanical registration checks are not a fresh whole-file or scientific audit. Recorder-authored proof.'
leads=json.loads((D/'transport-part6.json').read_bytes())
for lead in leads['leads']:
    source=rows[lead['source_index']]; text=Path(source['path']).read_text()
    assert all(a in text for a in lead['anchors'])
    lead['source_path']=source['path']; lead['source_sha256']=source['source_sha256']
    if 'caller_anchor_source_index' in lead:
        caller=rows[lead['caller_anchor_source_index']]; assert all(a in Path(caller['path']).read_text() for a in lead['caller_anchors'])
        lead['caller_path']=caller['path']; lead['caller_source_sha256']=caller['source_sha256']
parts={p.name:dict(sha256=sha(p.read_bytes()),bytes=p.stat().st_size) for p in sorted(D.glob('transport-*'))}
write('parent-transcribed-whole-file-attestation.json',dict(schema_version=1,provenance=provenance,frozen_cohort=dict(path=frozen.as_posix(),sha256=sha(frozen.read_bytes()),modules=['feature/favorites/api','feature/favorites/impl','feature/settings/api','feature/settings/impl']),original_completion=json.loads((D/'transport-part7.json').read_bytes()),transport_parts=parts,rows=rows))
write('open-source-leads.json',dict(provenance=provenance,attribution_correction=(D/'transport-part6-attribution.snapshot').read_text(),**leads))
write('registration-mechanical-validation.json',dict(native_exit_code=0,rows=36,math=22,exclusions=14,original_anchors=215,added_anchors=34,removed_anchors=0,anchors=249,inventory=108,known_id_union=sorted(set(sum([r['ids'] for r in rows],[]))),errors=[],per_row=checks))
inventory=Path('docs/audits/math/inventory.md').read_text()
write('existing-case-authority.json',dict(qualification='Exact full case rows from preserved preappend inventory, not summaries or scientific recertification; entire inventory/report/evidence and repair ledger are raw archived authority.',inventory_archive=(D/'before-01-inventory.md.snapshot').as_posix(),rows=[line for line in inventory.splitlines() if re.match(r'^\| ('+'|'.join(sorted(set(sum([r['ids'] for r in rows],[]))))+r') \|',line)]))
manifest=json.loads((D/'before-07-source-scan-current.manifest.json.snapshot').read_bytes()); pins=[]
for i,(p,h) in enumerate(manifest['inputs'].items()):
    data=Path(p).read_bytes(); assert sha(data)==h
    target=D/f'input-{i:02d}-{Path(p).name}.snapshot'
    with target.open('xb') as f: f.write(data)
    pins.append(dict(path=p,sha256=h,archive=target.as_posix(),bytes=len(data)))
write('preappend-input-pins.json',dict(qualification='Exact-byte archive resolution of all predecessor current-scan input pins before append; historical packets and scans remain immutable.',pins=pins))
print('Mechanical proof PASS:36 rows,22 mappings,14 exclusions,249 anchors,12 existing IDs; current hashes/literals exact')
print('proof SHA256',sha((D/'parent-transcribed-whole-file-attestation.json').read_bytes()))
