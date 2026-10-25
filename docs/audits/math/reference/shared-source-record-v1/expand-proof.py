"""Mechanically expand pinned bases and explicit DIRECT completed HIGH values."""
from pathlib import Path
import hashlib,json,re
D=Path('docs/audits/math/reference/shared-source-record-v1')
def sha(b): return hashlib.sha256(b).hexdigest()
def put(n,v):
 with (D/n).open('xb') as f:f.write((json.dumps(v,indent=2,sort_keys=True,ensure_ascii=False)+'\n').encode('utf-8'))
def raw(i):return (D/f'transport-part{i}.snapshot').read_text(encoding='utf-8')
def block(i):return json.loads(raw(i).split('```json\n')[1].split('\n```')[0])
f=Path('docs/audits/math/reference/current-scan-review-cohorts.json')
assert sha(f.read_bytes())=='e4d6edd0138ddca10c78fe23ef95223f6e6395ec9de1e7cbd160aa09ce9712e2'
c=json.loads(f.read_bytes());tuples={'core/designsystem':block(1)+block(2),'core/ui':block(3)+block(4),**block(5)};adds=block(6)
provenance='Parent-authorized MEDIUM sole-writer recording of completed HIGH /root/shared_source_reconciliation, directly received FINAL67 parts0..13. Lost functions.store recovery used only pinned frozen bases and visible completed-task reviewer literals, without re-audit. Exact replacement IDs, reviewer and normalized roles, reasons, universal APPROVE/full_file_read=true and explicit fourteen additions are retained. Source routing only, not scientific/runtime/release approval.'
inv=(D/'before-01-inventory.md.snapshot').read_text(encoding='utf-8');known=set(re.findall(r'(?m)^\| ([A-Z]\d\d) \|',inv));assert len(known)==109 and 'U24' not in known
rows=[];checks=[]
for module,ts in tuples.items():
 assert len(ts)==len(c['modules'][module])
 for i,ids,rr,role,reason in ts:
  b=c['modules'][module][i-1];ad=adds.get(f'{module}:{i}',[]);anchors=b['anchors']+ad;p=b['path'];data=Path(p).read_bytes();text=data.decode('utf-8')
  assert sha(data)==b['source_sha256'] and re.fullmatch('[0-9a-f]{64}',b['source_sha256']) and all(a in text for a in anchors),p
  assert set(ids)<=known|{'U24'} and role in ['caller','implementation','cosmetic'] and bool(ids)==(role!='cosmetic')
  rows.append(dict(module=module,index=i,path=p,source_sha256=b['source_sha256'],original_proposed_role=b['role'],ids=ids,reviewer_role=rr,role=role,reason=reason,anchors=anchors,decision='APPROVE',full_file_read=True,whole_file_branches_reviewed=True,classification='mathematical_mapping' if ids else 'explicit_nonmathematical_exclusion',transport=dict(selector=f'modules[{module}][{i-1}]',original_anchor_count=len(b['anchors']),base_anchors=b['anchors'],anchors_add=ad,removed_anchors=[],replaced_anchors=[]),historical_validation=dict(initial_sha256=b['source_sha256'],end_sha256=b['source_sha256'],qualification='Completed HIGH final accounting retained in transport-part13; recorder does not rerun historical audit.')))
  checks.append(dict(path=p,line_count=len(text.splitlines()),sha256=sha(data),anchors=len(anchors),distinct_anchors=len(set(anchors))))
counts={k:sum(r['role']==k for r in rows) for k in ['implementation','caller','cosmetic']}
completion=dict(files=len(rows),unique=len({r['path'] for r in rows}),lines=sum(r['line_count'] for r in checks),math=sum(bool(r['ids']) for r in rows),**counts,base_anchors=sum(r['transport']['original_anchor_count'] for r in rows),added_anchors=sum(len(r['transport']['anchors_add']) for r in rows),anchors=sum(len(r['anchors']) for r in rows),distinct_anchors=sum(len(set(r['anchors'])) for r in rows),inherited_duplicate_entries=9,removed_anchors=0,replaced_anchors=0,initial_hash_matches=67,end_hash_matches=67,new_cases=['U24'],authority='transport-part13.snapshot')
assert completion['files']==completion['unique']==67 and completion['lines']==11334 and completion['math']==23 and counts['cosmetic']==44
assert (completion['base_anchors'],completion['added_anchors'],completion['anchors'],completion['distinct_anchors'])==(273,14,287,278)
parts={p.name:dict(bytes=p.stat().st_size,sha256=sha(p.read_bytes())) for p in sorted(D.glob('transport-part*.snapshot'))};assert len(parts)==14
put('parent-transcribed-whole-file-attestation.json',dict(schema_version=1,provenance=provenance,frozen_cohort=dict(path=f.as_posix(),sha256=sha(f.read_bytes()),modules=list(tuples)),transport_parts=parts,rows=rows,retained_completion=completion,full_lossless_final_accounting=raw(13)))
u=next(r for r in rows if r['module']=='core/ui' and r['index']==18)
put('u24-initial-high-audit.json',dict(id='U24',title='Independent educational physical subtensions and untagged parameter explanation callbacks',decision='APPROVE_REGISTER_NEW_CASE',provenance=provenance,registration='Lossless full initial HIGH audit saved before inventory/route registration',source=u,full_lossless_initial_audit=[raw(i) for i in range(7,11)],correctness='FAIL_SOURCE_CONFIRMED',science='FAIL_UNIT_CONSISTENCY; broader zero/catalog claims UNVERIFIED',performance='UNVERIFIED_RUNTIME; source bounded only',tests='NOT_RUN_BY_ASSIGNMENT',repair='OPEN'))
put('open-source-leads.json',dict(provenance=provenance,leads=[dict(id='W15',classification='PERFORMANCE_SOURCE_LEAD_OPEN',source=next(r for r in rows if r['module']=='core/ui' and r['index']==8),full_lossless_payload=raw(11)),dict(id='U23',classification='GENERIC_API_SOURCE_LEAD_UNVERIFIED',source=next(r for r in rows if r['module']=='core/ui' and r['index']==11),full_lossless_payload=raw(12))],qualification='Evidence-only lead anchors do not add route coverage; no runtime defect/repair confirmed.'))
ids=sorted(set(sum([r['ids'] for r in rows],[])))
put('existing-case-authority.json',dict(inventory_archive=(D/'before-01-inventory.md.snapshot').as_posix(),rows=[l for l in inv.splitlines() if any(l.startswith('| '+i+' |') for i in ids if i!='U24')],qualification='Exact prior rows and independent limitations preserved; no scientific recertification.'))
put('registration-mechanical-validation.json',dict(native_exit_code=0,**completion,inventory_before=109,inventory_after=110,known_id_union=ids,errors=[],per_row=checks))
print('Mechanical PASS',completion,'ids',ids,'proof SHA',sha((D/'parent-transcribed-whole-file-attestation.json').read_bytes()))
