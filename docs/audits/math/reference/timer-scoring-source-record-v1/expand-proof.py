"""Mechanical expansion only; decisions are explicit retained reviewer literals."""
from pathlib import Path
import hashlib,json,re
D=Path('docs/audits/math/reference/timer-scoring-source-record-v1')
def sha(b):return hashlib.sha256(b).hexdigest()
def put(n,v):
    with (D/n).open('xb') as f:f.write((json.dumps(v,indent=2,sort_keys=True,ensure_ascii=False)+'\n').encode('utf-8'))
def raw(i):return (D/f'transport-part{i}.snapshot').read_text(encoding='utf-8')
def obj(s):return json.loads(re.sub(r'(?<=[{,])(\w+):',r'"\1":',s))
f=Path('docs/audits/math/reference/current-scan-review-cohorts.json')
assert sha(f.read_bytes())=='e4d6edd0138ddca10c78fe23ef95223f6e6395ec9de1e7cbd160aa09ce9712e2'
c=json.loads(f.read_bytes());mods=['feature/shottimer/api','feature/shottimer/impl','feature/hitfactor/api','feature/hitfactor/impl']
base=sum([c['modules'][k] for k in mods],[])
explicit=[]
for i in range(12,16):
    s=raw(i); explicit+=json.loads(s[s.index('[{'):])
assert len(explicit)==40
overrides=[]
for i in range(2,6):
    for line in raw(i).splitlines():
        m=re.match(r'^(\d+) (?:FINAL )?(\{.*\})$',line)
        if m:overrides.append((int(m[1]),obj(m[2])))
assert len(overrides)==40
inv=Path('docs/audits/math/inventory.md').read_text(encoding='utf-8')
known=set(re.findall(r'(?m)^\| ([A-Z]\d\d) \|',inv));assert len(known)==109 and 'W24' in known and 'U24' not in known
rows=[];checks=[]
for index,o in overrides:
    b=base[index];e=explicit[index];assert index==len(rows)==e['i']
    assert e['path']==b['path'] and e['source_sha256']==b['source_sha256'] and e['base_anchors']==b['anchors']
    assert set(o)=={'ids','reviewer_role','role','reason','added'}
    assert o['role'] in ['implementation','caller','cosmetic'] and bool(o['ids'])==(index not in [0,20,23]) and set(o['ids'])<=known
    anchors=b['anchors']+o['added'];p=b['path'];data=Path(p).read_bytes();text=data.decode('utf-8')
    assert sha(data)==b['source_sha256'] and re.fullmatch('[0-9a-f]{64}',sha(data)) and all(a in text for a in anchors),p
    rows.append(dict(index=index,path=p,source_sha256=b['source_sha256'],ids=o['ids'],reviewer_role=o['reviewer_role'],role=o['role'],reason=o['reason'],anchors=anchors,decision='APPROVE',whole_file_branches_reviewed=True,classification='mathematical_mapping' if o['ids'] else 'explicit_nonmathematical_exclusion',transport=dict(original_anchor_count=len(b['anchors']),anchors_add=o['added'],removed_anchors=[],replaced_anchors=[]),historical_validation=dict(initial_sha256=b['source_sha256'],end_sha256=b['source_sha256'],frozen_sha256=b['source_sha256'],qualification='Completed HIGH final accounting retained in transport part16; not recorder rerun of historical audit.')))
    checks.append(dict(index=index,path=p,source_sha256=sha(data),line_count=len(text.splitlines()),anchor_count=len(anchors)))
assert len(set(r['path'] for r in rows))==40
counts={k:sum(r['role']==k for r in rows) for k in ['implementation','caller','cosmetic']};assert counts==dict(implementation=18,caller=19,cosmetic=3)
ids=sorted(set(sum([r['ids'] for r in rows],[])));assert ids==[f'A{i:02}' for i in range(1,9)]+[f'H{i:02}' for i in range(1,5)]+['U19']
cases=[]
for i in [6,7,8,9]:
    for line in raw(i).splitlines():
        m=re.match(r'^([AHU]\d\d) (?:FINAL )?(\{.*\})$',line)
        if m:cases.append(dict(id=m[1],**obj(m[2])))
assert len(cases)==13 and {x['id'] for x in cases}==set(ids)
lead0=obj(next(l for l in raw(10).splitlines() if l.startswith('{')))
leads=[dict(index=0,**lead0)]
for line in raw(11).splitlines():
    m=re.match(r'^(\d+) (?:FINAL )?(\{.*\})$',line)
    if m:leads.append(dict(index=int(m[1]),**obj(m[2])))
assert len(leads)==5 and leads[1]['classification']=='NOT_DEFECT_MODULAR_SUBTRACTION'
provenance='Parent-authorized MEDIUM sole-writer transcription of completed fresh HIGH /root/timer_scoring_source_reconciliation, directly received TIMER_SCORING_HIGH_HANDOFF_V1 as16 retained literal parts. Auditor disclosed lost functions.store on follow-up; reviewer recovered all reviewed literals from retained conversation and mechanically reread frozen bases only. Explicit row3,row6/A06 FINAL corrections retained. No fresh audit/decision inferred; mapping approval is source routing only, never science/runtime/release approval.'
parts={p.name:dict(sha256=sha(p.read_bytes()),bytes=p.stat().st_size) for p in sorted(D.glob('transport-part*.snapshot'))}
completion=dict(files=40,unique=40,math=37,cosmetic=3,implementation=18,caller=19,distinct_ids=13,new_cases=[],base_anchors=sum(len(b['anchors']) for b in base),added_anchors=sum(len(r['transport']['anchors_add']) for r in rows),anchors=sum(len(r['anchors']) for r in rows),removed_anchors=0,replaced_anchors=0,initial_hash_matches=40,end_hash_matches=40,authority='transport-part16.snapshot')
put('parent-transcribed-whole-file-attestation.json',dict(schema_version=1,provenance=provenance,frozen_cohort=dict(path=f.as_posix(),sha256=sha(f.read_bytes()),modules=mods),transport_parts=parts,rows=rows,retained_completion=completion,full_lossless_final_accounting=raw(16)))
put('case-initial-reviews.json',dict(provenance=provenance,cases=cases,qualification='Full13 existing-ID initial audit qualifications; old tests historical, none recertified. Auxiliary boundaries subset only, not whole-file attested.'))
put('open-source-leads.json',dict(provenance=provenance,leads=leads,full_lossless_lead_payloads=[raw(10),raw(11)],runtime='NOT_RUN',new_cases=[]))
put('registration-mechanical-validation.json',dict(native_exit_code=0,rows=40,lines=sum(x['line_count'] for x in checks),math=37,**counts,**{k:completion[k] for k in ['base_anchors','added_anchors','anchors','removed_anchors','replaced_anchors']},inventory_before=109,inventory_after=109,known_id_union=ids,new_cases=[],reserved_untouched='U24',errors=[],per_row=checks))
put('existing-case-authority.json',dict(qualification='Exact13 preappend inventory rows, not scientific recertification.',rows=[l for l in inv.splitlines() if re.match(r'^\| ('+'|'.join(ids)+r') \|',l)],inventory_archive=(D/'before-01-inventory.md.snapshot').as_posix()))
manifest=json.loads((D/'before-08-source-scan-current.manifest.json.snapshot').read_bytes());pins=[]
for i,(p,h) in enumerate(manifest['inputs'].items()):
    data=Path(p).read_bytes();assert sha(data)==h,p
    target=D/f'input-{i:02}-{Path(p).name}.snapshot'
    with target.open('xb') as out:out.write(data)
    pins.append(dict(path=p,sha256=h,archive=target.as_posix(),bytes=len(data)))
put('preappend-input-pins.json',dict(pins=pins,qualification='All prior coherent-pair inputs archived raw before chronological appends; old packet bytes immutable, live freshness may expire.'))
print('Mechanical PASS',completion,'lines',sum(x['line_count'] for x in checks))
print('proof SHA',sha((D/'parent-transcribed-whole-file-attestation.json').read_bytes()))
