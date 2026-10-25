"""Explicit nondevice integration recorder; never publishes source-scan-current."""
from pathlib import Path
import copy, datetime, hashlib, importlib.util, json, subprocess, zipfile

ROOT=Path(__file__).resolve().parents[5]
HERE=Path(__file__).resolve().parent
BASE=ROOT/'docs/audits/math'
def load(path): return json.loads(Path(path).read_bytes())
def dump(path,obj): Path(path).write_bytes((json.dumps(obj,indent=2,ensure_ascii=False,sort_keys=True)+'\n').encode('utf-8'))
def pin(path):
 p=Path(path); raw=p.read_bytes(); return {'path':p.relative_to(ROOT).as_posix(),'bytes':len(raw),'sha256':hashlib.sha256(raw).hexdigest()}
def module(name,path):
 s=importlib.util.spec_from_file_location(name,path); m=importlib.util.module_from_spec(s);s.loader.exec_module(m);return m
def baseline():
 if (HERE/'baseline.json').exists(): raise RuntimeError('Baseline already exists; do not overwrite')
 paths={p for p in ROOT.rglob('*') if p.is_file() and (p.is_relative_to(ROOT/'docs') or p.is_relative_to(ROOT/'scripts/agent')) and not p.is_relative_to(HERE)}
 records=[pin(p) for p in sorted(paths)]
 with zipfile.ZipFile(HERE/'inherited-authorities.zip','x',zipfile.ZIP_DEFLATED) as z:
  for row in records:z.writestr(row['path'],(ROOT/row['path']).read_bytes())
 git={}
 for name,args in [('status',['status','--porcelain=v1','--untracked-files=all']),('diff',['diff','--binary']),('staged',['diff','--cached','--binary']),('head',['rev-parse','HEAD'])]:
  p=subprocess.run(['git',*args],cwd=ROOT,capture_output=True);(HERE/(name+'.snapshot')).write_bytes(p.stdout);(HERE/(name+'.stderr.snapshot')).write_bytes(p.stderr);git[name]={'exit':p.returncode,**pin(HERE/(name+'.snapshot'))}
 dump(HERE/'baseline.json',{'recorded_at':datetime.datetime.now(datetime.timezone.utc).isoformat(),'inherited':records,'archive':pin(HERE/'inherited-authorities.zip'),'git':git,'scope':'All inherited docs and scripts/agent bytes archived before authority writes; application sources are read-only.'})

def record():
 scan=module('scan_v2',BASE/'build_source_scan.py'); matrix=module('matrix_v2',ROOT/'scripts/agent/math_case_matrix.py')
 with zipfile.ZipFile(HERE/'inherited-authorities.zip') as z:
  data=json.loads(z.read('docs/audits/math/final-case-matrix.json')); routing=json.loads(z.read('docs/audits/math/source-scan-routing.json'))
 ids=scan.parse_inventory((BASE/'inventory.md').read_bytes()); old={r['path']:r for r in routing['routes']}; updates={}
 proofbase=BASE/'reference/final-source-routing-v2'
 for name in ('numerical','failure-policy','education'):
  path=proofbase/(name+'-whole-file-review.json'); packet=load(path)
  for row in packet['rows']:
   if row['path'] in updates:raise ValueError('Duplicate reviewed update')
   updates[row['path']]=(row,path,packet['provenance'])
 for name in ('w15-relayed-whole-chart-row.json','a05-relayed-whole-source-row.json'):
  original=BASE/'reference/nondevice-review-checkpoint-v2'/name;row=load(original);path=HERE/(name.replace('.json','-proof.json'))
  dump(path,{'provenance':row['provenance'],'original_pin':pin(original),'qualification':'Exact retained row wrapped only for scanner schema; original reviewer context and limitations unchanged.','rows':[row]})
  updates[row['path']]=(row,path,row['provenance'])
 for path,(row,proof,provenance) in updates.items():
  source=pin(ROOT/path)
  if source['sha256']!=row['source_sha256'].lower():raise ValueError('Stale new review '+path)
  route=copy.deepcopy(old.get(path,{}));route.update(path=path,ids=row['ids'],anchors=row['anchors'],reason=row['reason'],reviewed_source_sha256=source['sha256'],role=row.get('role','implementation'),evidence=[proof.relative_to(ROOT).as_posix()],review_qualification='Bounded whole-file source routing only; original provenance and limitations retained.')
  if row['decision']=='APPROVE':
   route.update(decision='reviewed-mapping',mapping_review={'reference':proof.relative_to(ROOT).as_posix(),'sha256':pin(proof)['sha256'],'whole_file_branches_reviewed':True,'provenance':provenance})
  else:
   route.update(decision='reviewed-exclusion');route.pop('mapping_review',None)
   route['physical_resource_review_reference']={'reference':proof.relative_to(ROOT).as_posix(),'sha256':pin(proof)['sha256'],'disposition':'REVIEW','qualification':'Current executable-formula exclusion only; physical labels, math data, semantics and translation remain REVIEW. Original physical table is retained as historical evidence.'}
  old[path]=route
 routing['routes']=[old[k] for k in sorted(old)]
 discovered=scan.enumerate_production_paths(scan.GitReader(ROOT))
 if set(discovered)!=set(old):raise ValueError('Discovery mismatch '+str(set(discovered)^set(old)))
 scan.load_routing(json.dumps(routing).encode(),ids);scan.capture_review_proofs(ROOT,routing)
 for route in routing['routes']:
  if pin(ROOT/route['path'])['sha256']!=route['reviewed_source_sha256'].lower():raise ValueError('Unresolved old source '+route['path'])
 dump(BASE/'source-scan-routing.json',routing)
 joins=[]
 with zipfile.ZipFile(HERE/'current-reviewed-sources.zip','w',zipfile.ZIP_DEFLATED) as archive:
  for path,(row,proof,provenance) in sorted(updates.items()):
   raw=(ROOT/path).read_bytes();text=raw.decode('utf-8',errors='strict')
   if any(anchor not in text for anchor in row['anchors']):raise ValueError('Missing current exact anchor '+path)
   route=old[path]
   if any(route[k]!=row[k] for k in ('ids','anchors','reason')):raise ValueError('Current review join differs '+path)
   archive.writestr(path,raw)
   joins.append({'source':pin(ROOT/path),'ids':route['ids'],'anchors':route['anchors'],'reason':route['reason'],'decision':route['decision'],'proof':pin(proof),'reviewer_decision':row['decision'],'provenance':provenance,'qualification':'Exact current whole-file source-routing join only; retained limits apply.'})
 dump(HERE/'current-route-joins.json',{'rows':joins,'archive':pin(HERE/'current-reviewed-sources.zip'),'route_count':len(joins),'qualification':'All current source bytes and literal review fields joined; no scientific approval.'})
 data.update(schema_version=2,recorded_at=datetime.datetime.now(datetime.timezone.utc).isoformat(),recorder='MEDIUM final nondevice integration; exact retained HIGH rows, no new scientific approval',routes=routing['routes'],sources=[pin(ROOT/p) for p in sorted(old)])
 authorities={r['path']:r for r in data['inputs']}
 evidence={r['key']:r for r in data['evidence']}
 def ev(path,qualification='Recorded bounded software evidence; no native rerun or science/device/performance certification.'):
  path=Path(path);p=pin(path);authorities[p['path']]=p;key='v2-'+hashlib.sha256(p['path'].encode()).hexdigest()[:16]
  evidence[key]={'key':key,'path':p['path'],'sha256':p['sha256'],'selector':'complete pinned record','origin':'Retained packet / attributed HIGH review','qualification':qualification};return key
 for route in routing['routes']:
  for field in ('mapping_review','binary_cosmetic_review','physical_resource_review_reference'):
   if field in route:ev(ROOT/route[field]['reference'])
 # Explicit IDs below are evidence applicability assignments, not heading co-occurrence.
 assignments=[('cooperative-cancellation-green-v1/report.md',['B01','B02','B03','B05','B06','B07','B08','B09','B10','B11','B13','B14','B15','B16','B18','B19','B20','B22','O01','O02','O03','W03','W04','W05','W06','W07','W08'],'162 bounded cancellation/compatibility PASS across22 classes; frozen fixtures and scientific limits retained.'),('countdown-elapsed-v1/report.md',['W24'],'56 PASS; accepted elapsed/background deadline and exact pause fractions; independent90-second HUD, stage.timeLimit unwired.'),('partial-save-green-v1/report.md',['U05','U06','U07','U11'],'45 unique focused cases across source versions,52 successful executions; protection248 includes246 PASS and2 raw FAIL, full_green=false. Sequential partial writes/retry accepted; no atomic rollback or durable owner guarantee.'),('h04-fresh-owner-restore-v1/result-supplement-corrected.md',['H04'],'Two fresh-owner desktop PASS; no OS process death or complete DI proof.'),('educational-copy-v1/integration/final-execution-review.md',['U19','U24'],'Five named executions194 PASS (6+7+4+118+59);75 locales761 keys structural PASS. Eight CALIBER callbacks only; translation fluency/RTL/science remain qualified.')]
 cases={c['id']:c for c in data['cases']}
 if set(cases)!=set(ids):raise ValueError('Inventory changed; initial audit records required for new IDs')
 current_sources={s['path']:s for s in data['sources']}
 for case in cases.values():
  for review in case['independent_reviews']:
   if review.get('source') in updates:
    review['historical_qualification']=review.get('qualification','')
    review['qualification']='Historical v1 source snapshot: current meant current at that earlier review. Exact v2 authority is the new route/proof; no old-source approval is transferred.'
    review['current_applicability']='HISTORICAL_SUPERSEDED'
  for regression in case['regressions']:
   if any(s.get('path') in current_sources and s.get('sha256','').lower()!=current_sources[s['path']]['sha256'].lower() for s in regression.get('tested_source_pins',[])):
    regression['historical_current_equivalence']=regression.get('current_equivalence','')
    regression['current_equivalence']='Historical v1 applicability statement; at least one tested-source pin differs from current bytes. Actual old pins/outcomes remain; current v2 source proofs do not imply rerun or exact executed-source equivalence.'
 for path,(row,proof,provenance) in updates.items():
  key=ev(proof,'Exact whole-file source routing proof; retained reviewer context, provenance and limits. No new review or science approval.')
  for id in row['ids']:
   cases[id]['independent_reviews'].append({'status':'QUALIFIED','source':path,'scope':row['reason'],'evidence_refs':[key],'qualification':provenance})
 for name in ('numerical','failure-policy','education'):
  for suffix in ('sources.zip','source-review-checks.json','proof-manifest.json'):
   ev(proofbase/(name+'-'+suffix),'Exact proof archive/check/manifest companion, preserving current source evidence and attributed review scope.')
 packet_pins={
  'cooperative-cancellation-green-v1':['green-pair-execution.json','protection-execution.json','self-review.json','parent-review-provenance.json','manifest.json'],
  'countdown-elapsed-v1':['native-archive-verification.json','parent-review-provenance.json','manifest.json'],
  'partial-save-green-v1':['qualified-failures.json','native-archive-verification.json','parent-review-provenance.json','pre-authority-archive.json','historical-index-search.json','manifest.json'],
  'h04-fresh-owner-restore-v1':['native-01/native-outcome.json','native-01/test-result.xml','source-manifest.json','result-typography-correction.json','result-supplement.md'],
  'educational-copy-v1/integration':['integration-report.json','final-execution-review.json','source-manifest.json','verify-strings-encoding.json']}
 for leaf,files in packet_pins.items():
  for file in files:ev(BASE/'reference'/leaf/file)
 # Preserve the v1 heading-based assignments as history in the baseline archive;
 # current matrix keeps explicitly bounded packet references and H04 native joins.
 for c in cases.values():
  c['regressions']=[r for r in c['regressions'] if r.get('record_kind')=='PACKET_REFERENCE' or r.get('native_exit_authority')]
  c['route_refs']=sorted(r['path'] for r in routing['routes'] if c['id'] in r['ids'])
  c['routing']['status']='MAPPED';c['routing']['scope']='Exact current path/hash/ID/anchor/reason/proof joins; no scientific approval.'
 for relative,affected,scope in assignments:
  path=BASE/'reference'/relative;key=ev(path)
  for id in affected:
   if id not in cases:raise ValueError('Unknown explicit assignment '+id)
   c=cases[id];c['repairs'].append({'status':'QUALIFIED','scope':scope,'evidence_refs':[key],'qualification':'Bounded historical/native scope only; source-version qualifications retained.'});c['correctness']['evidence_refs'].append(key)
   c['correctness']['reason']+=' Current checkpoint: '+scope
   c['regressions'].append({'record_kind':'PACKET_REFERENCE','class':'Explicitly assigned bounded packet','module':'See exact packet','kind':'Recorded desktop execution','actual_command':None,'native_exit':None,'XMLpin':None,'tested_source_pins':[],'current_equivalence':'See frozen source archives and exact reviewed source routes; no aggregate executed-source identity inferred.','recorded_outcome':scope,'evidence_refs':[key]})
 for path in [BASE/'report.md',ROOT/'scripts/agent/math_case_matrix.py',ROOT/'scripts/agent/test_math_case_matrix.py',BASE/'inventory.md',BASE/'source-scan-routing.json',ROOT/'docs/audit-remediation.md',ROOT/'docs/architecture/implementation-status.md',BASE/'evidence.md']:
  # Old inputs are historical authority snapshots in the archive. Current authority
  # pins are updated only after all authorized prose writes have settled.
  if path.relative_to(ROOT).as_posix() in authorities:authorities[path.relative_to(ROOT).as_posix()]=pin(path)
 for e in evidence.values():
  if e['path'] in authorities:e['sha256']=authorities[e['path']]['sha256']
 policy=data['validation'];policy['current_discovery']=len(discovered)
 refs=[]
 for path in [*matrix.W20_PREPARATIONS,matrix.W20_REPORT]:refs.append(ev(ROOT/path))
 def claim(**obj):return dict(obj,reason=obj.pop('reason','Retained exact historical authority; bounded current disposition only.'),evidence_refs=obj.pop('evidence_refs',refs))
 packet=matrix.W20_BASE+'w20-source-review-packet-v2.json';xml=matrix.W20_BASE+'w20-native-green-v1.xml';native=matrix.W20_BASE+'w20-native-green-v2-exit.json'
 withdrawalrefs=[ev(ROOT/p) for p in (packet,xml,native)]
 source=ROOT/(matrix.W20_BASE+'w20-proposed-turret.kt.snapshot');test=ROOT/'app/src/test/java/com/eli/ballisticspec/ui/sniper/TurretCapacityWithdrawalTest.kt'
 for p in (source,test):ev(p)
 policy['w20_disposition']={'historical_preparation':claim(status='STOPPED3',attempts=3,scripts=matrix.W20_PREPARATIONS,report=matrix.W20_REPORT,reason='Three inverse-restoration script preparation failures; not three native failures.'),'bounded_withdrawal':claim(status='QUALIFIED',packet=packet,xml=xml,native_exit=native,tested_source=pin(source),frozen_test=pin(test),tests=6,evidence_refs=withdrawalrefs,reason='Six recorded native GREEN cases for withdrawal, exit0; original tested bytes remain historical.'),'current':claim(status='QUALIFIED_OPEN',evidence_refs=withdrawalrefs,reason='Unsupported REV/progress arcs withdrawn; physical calibration and wider protections remain open.'),'source_review':claim(artifact_count=38,meaning='source_artifacts',evidence_refs=withdrawalrefs,reason='38 identifies historical reviewed source artifacts, never a test count.'),'additional_protection':claim(status='UNVERIFIED',evidence_refs=withdrawalrefs,reason='No independent additional38-test protection receipt exists.')}
 cases['W20']['disposition']='QUALIFIED_OPEN';cases['W20']['allowed_next_action']='Retain six-test withdrawal and historical preparation STOPPED3; independently scope any further protection or physical calibration.'
 cases['W20']['correctness']['reason']+=' Current bounded withdrawal has six recorded GREEN native cases, exit0; unsupported REV and progress arcs are withdrawn. The three STOPPED3 entries describe script preparation, while38 describes source artifacts. Additional protection remains UNVERIFIED.'
 cases['W20']['correctness']['evidence_refs']+=withdrawalrefs
 cases['W20']['repairs'].append({'status':'QUALIFIED','scope':'Six-test unsupported turret REV/progress-arc withdrawal; three historical preparation failures remain STOPPED3 and extra protection remains UNVERIFIED.','evidence_refs':withdrawalrefs,'qualification':'Bounded historical desktop withdrawal only; no38-test or physical calibration claim.'})
 perf=load(ROOT/policy['performance_record']);perfkey=ev(ROOT/policy['performance_record']);table=ROOT/(matrix.V2_LEAF+'reviewed-performance-table.json');tablekey=ev(table)
 continuity=[];current={s['path']:s for s in data['sources']}
 for path,previous in perf['part1']['current_source_sha256'].items():
  now=current[path]['sha256'];continuity.append({'path':path,'historical_sha256':previous.lower(),'current_sha256':now,'status':'EXACT' if previous.lower()==now else 'CHANGED','reason':'Literal historical measured-source pin compared with current bytes; old measurement is not repinned.','evidence_refs':[perfkey,tablekey]})
 groups=[];changed={r['path'] for r in continuity if r['status']=='CHANGED'}
 for g in matrix.PERFORMANCE_TABLE:
  affected=bool(changed&set(g['dependencies']));groups.append(dict(g,current_status='NOT_RUN' if affected else 'QUALIFIED',reason='Tracked dependencies changed; current performance NOT_RUN.' if affected else 'Twelve-path reviewed continuity only; original desktop and measurement caveats retained.',evidence_refs=[perfkey,tablekey]))
  for id in g['ids']:
   cases[id]['performance'].update(status='HISTORICAL' if affected else 'QUALIFIED',current_status='NOT_RUN' if affected else 'QUALIFIED')
   if affected:cases[id]['performance']['reason']+=' Tracked solver source changed; current performance NOT_RUN. Historical measurements retain original source identity.'
 policy['performance_applicability']={'reviewed_table':pin(table),'source_continuity':continuity,'groups':groups}
 policy['device_availability_summary']='DEFERRED physical checks; no device/native Gradle action in final nondevice integration.'
 data['inputs']=sorted(authorities.values(),key=lambda r:r['path']);data['evidence']=sorted(evidence.values(),key=lambda r:r['key']);data['cases']=[cases[k] for k in sorted(cases)]
 result=matrix.validate(data,ROOT)
 dump(BASE/'final-case-matrix.json',data);(BASE/'final-case-matrix.md').write_bytes(matrix.render(data).encode('utf-8'))
 with zipfile.ZipFile(HERE/'inherited-authorities.zip') as archive:
  previous={r['path'] for r in json.loads(archive.read('docs/audits/math/source-scan-routing.json'))['routes']}
 dump(HERE/'record-result.json',{'validation':result,'updated_routes':len(updates),'new_routes':sorted(set(old)-previous),'qualification':'Source pair intentionally not published; HIGH review required.'})
 print(json.dumps(result))
if __name__=='__main__':
 import sys
 if sys.argv[1:] == ['--baseline']:baseline()
 elif sys.argv[1:] == ['--record']:record()
 else:raise SystemExit('Use --baseline or --record explicitly')
