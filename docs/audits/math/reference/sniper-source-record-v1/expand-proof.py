"""Sole-writer mechanical recording of direct completed HIGH transport."""
from pathlib import Path
import hashlib,json,re
D=Path('docs/audits/math/reference/sniper-source-record-v1')
def sha(b): return hashlib.sha256(b).hexdigest()
def put(name,v):
    with (D/name).open('xb') as f: f.write((json.dumps(v,indent=2,sort_keys=True,ensure_ascii=False)+'\n').encode('utf-8'))
frozen=Path('docs/audits/math/reference/current-scan-review-cohorts.json')
assert sha(frozen.read_bytes())=='e4d6edd0138ddca10c78fe23ef95223f6e6395ec9de1e7cbd160aa09ce9712e2'
c=json.loads(frozen.read_bytes()); base=c['modules']['feature/sniper/api']+c['modules']['feature/sniper/impl']
tuples=[]
for i in range(1,6):
    raw=(D/f'transport-part{i}.snapshot').read_text(encoding='utf-8')
    parsed,end=json.JSONDecoder().raw_decode(raw[raw.index('[['):]); tuples.extend(parsed)
assert len(tuples)==len(base)==37
known=set(re.findall(r'(?m)^\| ([A-Z]\d\d) \|',Path('docs/audits/math/inventory.md').read_text(encoding='utf-8')))
assert len(known)==108 and 'W24' not in known and 'U24' not in known
prefix={'a/':'feature/sniper/api/src/main/java/com/eli/ballisticspec/feature/sniper/api/','i/':'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/'}
rows=[]; checks=[]
for t in tuples:
    i,suffix,h,ids,original,role,reason,added,decision,flag=t; b=base[i]
    p=prefix[suffix[:2]]+suffix[2:]
    assert i==len(rows) and p==b['path'] and h==b['source_sha256'] and re.fullmatch('[0-9a-f]{64}',h)
    assert decision=='APPROVE' and flag is True and set(ids)<=known|{'W24'}
    assert role in ['implementation','caller','cosmetic'] and bool(ids)==(role!='cosmetic')
    anchors=b['anchors']+added; data=Path(p).read_bytes(); text=data.decode('utf-8')
    assert sha(data)==h and all(a in text for a in anchors),p
    rows.append(dict(index=i,path=p,source_sha256=h,ids=ids,reviewer_role=original,role=role,reason=reason,anchors=anchors,decision=decision,whole_file_branches_reviewed=flag,classification='mathematical_mapping' if ids else 'explicit_nonmathematical_exclusion',transport=dict(original_anchor_count=len(b['anchors']),anchors_add=added,removed_anchors=[],replaced_anchors=[]),historical_validation=dict(initial_sha256=h,end_sha256=h,frozen_sha256=h,qualification='Completed reviewer final corrected accounting as retained in transport part5; not a recorder rerun of that historical audit.')))
    checks.append(dict(index=i,path=p,registration_source_sha256=sha(data),anchor_count=len(anchors),line_count=len(text.splitlines())))
assert sum(len(r['anchors']) for r in rows)==196 and sum(len(r['transport']['anchors_add']) for r in rows)==21
assert sum(bool(r['ids']) for r in rows)==32 and len(set(r['path'] for r in rows))==37
assert sum(x['line_count'] for x in checks)==9073
assert {role:sum(r['role']==role for r in rows) for role in ['implementation','caller','cosmetic']}==dict(implementation=22,caller=10,cosmetic=5)
union=sorted(set(sum([r['ids'] for r in rows],[]))); assert len(union)==45 and len(set(union)&known)==44
provenance='Parent-authorized MEDIUM sole-writer recording of completed fresh Sol6.1 HIGH /root/sniper_source_reconciliation, received directly as eight retained transport messages. Exact original/normalized roles, reasons, decisions, flags and deltas are transcribed losslessly. Frozen cohort supplies only mechanically expanded paths and base anchors. APPROVE is whole-file source routing only; scientific/runtime/release accuracy is not approved. Recorder mechanical checks are not a fresh source audit.'
parts={p.name:dict(sha256=sha(p.read_bytes()),bytes=p.stat().st_size) for p in sorted(D.glob('transport-part*.snapshot'))}
put('parent-transcribed-whole-file-attestation.json',dict(schema_version=1,provenance=provenance,frozen_cohort=dict(path=frozen.as_posix(),sha256=sha(frozen.read_bytes()),modules=['feature/sniper/api','feature/sniper/impl']),transport_parts=parts,rows=rows,retained_completion=dict(files=37,unique=37,api=1,impl=36,lines=9073,mapped=32,cosmetic=5,implementation=22,caller=10,base_anchors=175,added_anchors=21,anchors=196,removed_anchors=0,replaced_anchors=0,distinct_ids=45,existing_ids=44,new_ids=['W24'],initial_hash_matches=37,end_hash_matches=37,final_errors=0,authority='transport-part5.snapshot'),failure_chronology=(D/'transport-part5.snapshot').read_text(encoding='utf-8').split('FAILURE CHRONOLOGY MUST PRESERVE: ',1)[1],reason_only_clarifications=[4,7,15,17],release=(D/'transport-part8.snapshot').read_text(encoding='utf-8').split('RELEASE:',1)[1]))
audit_raw=(D/'transport-part6.snapshot').read_text(encoding='utf-8')
sources=[]
for index,symbols,anchors in [(4,['stageTimerJob','onAction ToggleStageTimer','onAction ResetStageTimer'],['val startSec = _uiState.value.stageTimerSecondsRemaining ?: 90','while (remaining > 0) {','delay(1000)','remaining--','_uiState.update { it.copy(stageTimerSecondsRemaining = remaining) }']),(25,['StickyTacticalHudHeader'],['val remainingSec = stageTimerSecondsRemaining ?: 90','val mins = remainingSec / 60','val secs = remainingSec % 60','val isUrgent = remainingSec <= 15 && isStageTimerRunning']),(3,['stageTimerSecondsRemaining','isStageTimerRunning','ToggleStageTimer','ResetStageTimer'],[])]:
    r=rows[index]; assert all(a in Path(r['path']).read_text(encoding='utf-8') for a in anchors)
    sources.append(dict(source_index=index,path=r['path'],source_sha256=r['source_sha256'],symbols=symbols,anchors=anchors,initial_sha256=r['source_sha256'],end_sha256=r['source_sha256']))
test='feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModelTest.kt'
assert 'ToggleStageTimer starts timer and ResetStageTimer resets countdown' in Path(test).read_text(encoding='utf-8')
put('w24-initial-high-audit.json',dict(id='W24',title='Independent HUD stage countdown and seconds-to-mm:ss presentation',provenance=provenance,full_lossless_initial_audit=audit_raw,transport_reference=(D/'transport-part6.snapshot').as_posix(),sources=sources,correctness='BOUNDED SOURCE PASS for current application tick-count semantics only',elapsed_time_accuracy='UNVERIFIED',performance='O(1) work/storage per tick; O(N) ticks N<=90 current callers; measurements NOT_RUN',existing_test=dict(path=test,source_sha256=sha(Path(test).read_bytes()),execution='NOT_RUN'),registration='Initial HIGH audit recorded before new W24 inventory registration and route mutation'))
raw8=(D/'transport-part8.snapshot').read_text(encoding='utf-8')
leads=[dict(cases=['W13','W23','O02','B16'],title='Metric footer gust label diverges from stored solver gust',status='SOURCE-CONSISTENCY LEAD; runtime NOT_RUN',full_lossless_payload=(D/'transport-part7.snapshot').read_text(encoding='utf-8')),dict(cases=['W15','U01','U19','O02'],title='Raw HUD Add-target NaN accepted before card roundToInt',status='SOURCE/API-CONFIRMED REACHABLE LEAD; runtime/regression NOT_RUN',full_lossless_payload=raw8.split('LEAD2 ',1)[1].split('LEAD3 ',1)[0]),dict(cases=['W15'],title='Portrait range-card highlight uses header-stage ID namespace',status='SOURCE-CONFIRMED PRESENTATION LEAD; runtime NOT_RUN',full_lossless_payload=raw8.split('LEAD3 ',1)[1].split('PRESERVED LIMITS',1)[0])]
put('open-source-leads.json',dict(provenance=provenance,leads=leads,all_preserved_limits=raw8.split('PRESERVED LIMITS',1)[1].split('RELEASE:',1)[0]))
put('registration-mechanical-validation.json',dict(native_exit_code=0,rows=37,lines=9073,math=32,exclusions=5,implementation=22,caller=10,original_anchors=175,added_anchors=21,removed_anchors=0,replaced_anchors=0,anchors=196,inventory_before=108,inventory_after_expected=109,new_case='W24',reserved_untouched='U24',known_id_union=union,errors=[],per_row=checks))
inventory=Path('docs/audits/math/inventory.md').read_text(encoding='utf-8')
put('existing-case-authority.json',dict(qualification='Exact complete existing case rows from preserved preappend inventory; not scientific recertification.',rows=[line for line in inventory.splitlines() if re.match(r'^\| ('+'|'.join(x for x in union if x!='W24')+r') \|',line)],inventory_archive=(D/'before-01-inventory.md.snapshot').as_posix()))
manifest=json.loads((D/'before-07-source-scan-current.manifest.json.snapshot').read_bytes()); pins=[]
for i,(p,h) in enumerate(manifest['inputs'].items()):
    data=Path(p).read_bytes(); assert sha(data)==h
    target=D/f'input-{i:02d}-{Path(p).name}.snapshot'
    with target.open('xb') as f: f.write(data)
    pins.append(dict(path=p,sha256=h,archive=target.as_posix(),bytes=len(data)))
put('preappend-input-pins.json',dict(qualification='Exact raw archives resolve all prior live-scan input pins; immutable old packets may expire live freshness after chronological appends/new filenames.',pins=pins))
print('Mechanical proof PASS:37 files/9073 lines,32 mappings,5 exclusions,196 anchors,45 IDs(44 existing+W24)')
print('proof SHA256',sha((D/'parent-transcribed-whole-file-attestation.json').read_bytes()))
