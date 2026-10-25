"""Bounded literal receipt projection; never publishes a source scan."""
from pathlib import Path
import copy, hashlib, importlib.util, json
from collections import Counter

ROOT = Path(__file__).resolve().parents[5]
HERE = Path(__file__).resolve().parent
def read(path): return json.loads(path.read_bytes())
def sha(path): return hashlib.sha256(path.read_bytes()).hexdigest()
def write(name, value):
    (HERE / name).write_bytes((json.dumps(value, ensure_ascii=False, indent=2, sort_keys=True)+'\n').encode('utf-8'))
def module(name, path):
    spec=importlib.util.spec_from_file_location(name,path); mod=importlib.util.module_from_spec(spec); spec.loader.exec_module(mod); return mod

scan=module('recovery_scan',ROOT/'docs/audits/math/build_source_scan.py')
discovered=scan.enumerate_production_paths(scan.GitReader(ROOT))
live=[p for p in discovered if p.split('/')[0] in ('app','core','feature')]
historical=sorted(set(discovered)-set(live))
assert (len(discovered),len(live),len(historical))==(766,446,320)
write('discovery-scope.json',{'discovered':discovered,'applicationRoots':live,'historicalCopies':historical,'historicalGroups':dict(Counter('/'.join(p.split('/')[:6]) for p in historical)),'disposition':'Coverage comparison pending separate HIGH scanner disposition. No added exclusions, routes or scanner edits.'})

old=read(HERE/'source-scan-routing.original.snapshot'); proposed=copy.deepcopy(old)
routes={r['path']:r for r in proposed['routes']}
resource=read(HERE/'resource-block-1.json'); selector=resource['changed_keys_selector']
assert sha(ROOT/selector['path'])==selector['sha256']
keys={r['path']:r['keys'] for r in read(ROOT/selector['path'])['files_changed']}
rows=[]
for part in ('rows_part1','rows_part2','rows_part3'):
    for values in resource[part]:
        row=copy.deepcopy(resource['row_defaults']); row.update(zip(resource['row_fields'],values)); row['changed_keys']=keys[row['path']]; rows.append(row)
assert len(rows)==len({r['path'] for r in rows})==75
assert len({(r['path'],k) for r in rows for k in r['changed_keys']})==254
write('resource-current-proof.json',{'projection':'Lossless row_fields/defaults/parts expansion with exact pinned selector. Prior completed HIGH review; no new scientific or translation approval.','originalCompletePayload':'resource-complete-answer.txt','rows':rows,'caseOutcomesAndQualifications':read(HERE/'resource-block-2.json')})
resource_ref=(HERE/'resource-current-proof.json').relative_to(ROOT).as_posix()
for row in rows:
    route=routes[row['path']]
    assert route['ids']==row['ids']
    for k in ('ids','anchors','reason','role','reviewer_role','decision'): route[k]=copy.deepcopy(row[k])
    route['reviewed_source_sha256']=row['source_sha256'].lower()
    route['physical_resource_review_reference']={'reference':resource_ref,'sha256':sha(ROOT/resource_ref),'disposition':'AUDITED_OPEN','qualification':'Prior completed HIGH literal75-row receipt; physical, translation and science obligations remain open; generator physical REVIEW unchanged.'}
    route['evidence']=list(dict.fromkeys(route['evidence']+[resource_ref]))

kotlin=[]; origins=[]
for ordinal in (35935,39108,37886,38711):
    source=read(HERE/f'whole-file-literal-rows-{ordinal}.json'); source_rows=source['rows'] if isinstance(source,dict) else source
    for literal in source_rows:
        row=copy.deepcopy(literal); row['source_sha256']=row['source_sha256'].lower()
        if row['decision']=='reviewed-mapping':
            assert row['reviewer_decision']=='APPROVE'; row['decision']='APPROVE'
        assert row['decision']=='APPROVE'
        kotlin.append(row);origins.append({'path':row['path'],'literalReceipt':f'whole-file-literal-rows-{ordinal}.json','completeReceipt':f'whole-file-receipt-{ordinal}.txt','projection':'SHA hexadecimal spelling normalized lowercase; Target route decision mapped to literal reviewer_decision APPROVE. Original rows retained.'})
assert read(HERE/'whole-file-literal-rows-36779.json')==read(HERE/'whole-file-literal-rows-39108.json')
assert len(kotlin)==14
write('recovered-kotlin-current-proof.json',{'provenance':'Mechanical recording of complete attributed prior HIGH receipts; original raw locators and full payloads in whole-file-receipt-origins.json. No fresh source audit.','origins':origins,'rows':kotlin})
cohorts=[('recovered-kotlin-current-proof.json',kotlin),('timer-direct-literal-proof.json',read(HERE/'timer-direct-literal-proof.json')['rows']),('h04-direct-literal-proof.json',read(HERE/'h04-direct-literal-proof.json')['rows'])]
all_kotlin=[]
for filename, cohort in cohorts:
    reference=(HERE/filename).relative_to(ROOT).as_posix()
    for row in cohort:
        all_kotlin.append(row)
        route=routes.get(row['path'],{'path':row['path'],'evidence':['docs/audits/math/inventory.md']})
        for key in ('ids','anchors','reason','role'): route[key]=copy.deepcopy(row[key])
        if 'reviewer_role' in row: route['reviewer_role']=row['reviewer_role']
        route['decision']='reviewed-mapping'; route['reviewed_source_sha256']=row['source_sha256']
        route['mapping_review']={'reference':reference,'sha256':sha(ROOT/reference),'whole_file_branches_reviewed':True,'provenance':'Attributed prior completed HIGH receipt, recorded without renewed approval. See original-recovered receipts or direct-transport-provenance.json; literal row preserved, exact current hash and anchors checked locally.'}
        route['evidence']=list(dict.fromkeys(route['evidence']+[reference]))
        routes[row['path']]=route
assert len(all_kotlin)==len({r['path'] for r in all_kotlin})==22
for row in rows+all_kotlin:
    path=ROOT/row['path']; assert sha(path)==row['source_sha256'].lower(),row['path']
    text=path.read_text(encoding='utf-8'); assert all(a in text for a in row['anchors']),row['path']
engagement=next(r for r in read(ROOT/'docs/audits/math/reference/sniper-source-record-v1/parent-transcribed-whole-file-attestation.json')['rows'] if r['path'].endswith('/EngagementRangeCard.kt'))
routes[engagement['path']]['reason']=engagement['reason']
proposed['routes']=sorted(routes.values(),key=lambda r:r['path'])
write('source-scan-routing.proposed.json',proposed)
ids=scan.parse_inventory((ROOT/'docs/audits/math/inventory.md').read_bytes()); assert len(ids)==110
validated=scan.load_routing((HERE/'source-scan-routing.proposed.json').read_bytes(),ids)
proofs=scan.capture_review_proofs(ROOT,validated)
oldmap={r['path']:r for r in old['routes']}
changed=[p for p in oldmap if oldmap[p]!=routes[p]]; added=sorted(set(routes)-set(oldmap)); unchanged=sorted(set(oldmap)-set(changed))
assert (len(changed),len(added),len(unchanged))==(94,3,349),(len(changed),len(added),len(unchanged))
assert oldmap[engagement['path']]==routes[engagement['path']]
write('routing-validation.json',{'status':'PASS','inventoryIds':len(ids),'originalRoutes':len(oldmap),'proposedRoutes':len(routes),'resourceProofRows':75,'kotlinProofRows':22,'distinctResourcePathKeyPairs':254,'changedExisting':changed,'newExplicit':added,'unchangedExisting':unchanged,'proofInputs':proofs,'coverage':'446 application-root paths joined; scanner766/320 historical-copy discrepancy pending separate HIGH disposition. No current scan publication.'})
part1=read(HERE/'performance-part-1.json');part2=read(HERE/'performance-part-2.json')
write('performance-recovered-record.json',{'authority':'Prior completed recorded performance receipt; no new execution or causal performance approval.','part1':part1,'part2':part2,'authoritativeCorrection':part2['correction_to_part1'],'sixGroups':part1['six_groups']+part2['six_groups']})
print(json.dumps({'status':'PASS','routes':len(routes),'changedExisting':len(changed),'added':len(added),'unchanged':len(unchanged),'proofRows':len(rows+all_kotlin),'discovery':len(discovered),'historicalCopies':len(historical)}))
