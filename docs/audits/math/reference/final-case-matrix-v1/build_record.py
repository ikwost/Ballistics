"""One bounded recording pass from existing pinned receipts; no new audit."""
from pathlib import Path
import copy, datetime, hashlib, importlib.util, json, re, xml.etree.ElementTree as ET
HERE=Path(__file__).resolve().parent;ROOT=HERE.parents[4];BASE=ROOT/'docs/audits/math';REC=BASE/'reference/final-reconciliation-recovery-v1'
def load(p):return json.loads(p.read_bytes())
def pin(p):
 b=p.read_bytes();return {'path':p.relative_to(ROOT).as_posix(),'sha256':hashlib.sha256(b).hexdigest(),'bytes':len(b)}
def dump(p,d):p.write_bytes((json.dumps(d,ensure_ascii=False,indent=2,sort_keys=True)+'\n').encode('utf-8'))
authorities={};evidence=[]
def ev(key,path,selector,origin,qualification,**extra):
 path=Path(path);record=pin(path);authorities[record['path']]=record
 evidence.append(dict(key=key,path=record['path'],sha256=record['sha256'],selector=selector,origin=origin,qualification=qualification,**extra));return key
inventory=(BASE/'inventory.md').read_text(encoding='utf-8');inventory_rows={}
for line in inventory.splitlines():
 if re.match(r'^\| [A-Z]\d\d \|',line):
  parts=[x.strip() for x in line.strip('|').split('|')];inventory_rows[parts[0]]=parts
ids=sorted(inventory_rows);assert len(ids)==110
ev('inventory',BASE/'inventory.md','exact ID rows','Historical inventory with later chronological registrations','Initial audit markers are not correctness PASS.')
ev('routing',BASE/'source-scan-routing.json','routes','Approved source-routing recording','Whole-file source routing only; no scientific/runtime approval.')
report=(HERE/'report.original.snapshot').read_text(encoding='utf-8');initial={}
initial_text=report.split('## Remediation ledger')[0]
for line in initial_text.splitlines():
 if re.match(r'^\| [A-Z]\d\d \|',line):
  fields=[v.strip() for v in line.strip('|').split('|')];initial[fields[0]]=fields[1:]
assert len(initial)==99
sections=[];markers=list(re.finditer(r'(?m)^#{2,3} (.+)$',report))
for i,m in enumerate(markers):
 text=report[m.start():markers[i+1].start() if i+1<len(markers) else len(report)]
 key='report-section-'+str(i).zfill(3)
 ev(key,HERE/'report.original.snapshot',{'heading':m.group(1),'ordinal':i},'Recorded dated report; initial99 Astra and subsequent HIGH handoffs','Historical source/test/repair statements retain their original bounds; not fresh execution.',full_record=text)
 sections.append((key,m.group(1),text,set(re.findall(r'\b[A-Z]\d{2}\b',text))&set(ids)))
for path in [BASE/'evidence.md',ROOT/'docs/audit-remediation.md',ROOT/'docs/architecture/implementation-status.md',REC/'review-manifest.json',REC/'resource-current-proof.json',REC/'resource-block-2.json',REC/'performance-recovered-record.json',REC/'direct-transport-provenance.json',REC/'routing-validation.json',REC/'discovery-scope.json',REC/'approved-plan-33651.txt',REC/'approved-plan-39362.txt',REC/'docgate-high-prior-approval.json',BASE/'reference/source-discovery-archive-context-repair-v1/review-manifest.json',BASE/'reference/local-link-resolution-repair-v1/review-manifest.json',HERE/'device-availability.json']:
 ev('authority-'+path.stem+'-'+str(len(evidence)),path,'complete record','Existing recorded authority or current read-only availability','Prior review attribution and all limits retained; no renewed application/science approval.')
later={}
laterpaths={'W23':'model-data-w23-v1/w23-parent-transcribed-high-handoff.json','W24':'sniper-source-record-v1/w24-initial-high-audit.json','T19':'target-table-record-v1/t19-initial-high-audit.json','U24':'shared-source-record-v1/u24-initial-high-audit.json'}
for id,path in laterpaths.items():
 p=BASE/'reference'/path;later[id]=ev('initial-'+id,p,'full initial audit','Later initial Sol HIGH audit; recorder attribution','Initial bounded source conclusions; no new execution.',full_record=load(p))
p=BASE/'reference/domain-registration-recovery-v1/initial-case-audits.json';key=ev('initial-B23-B26',p,'audits','Later initial Sol HIGH audits','Source composition only; science/runtime qualified.',full_record=load(p))
for id in ['B23','B24','B25','B26']:later[id]=key
for id in ['O05','W21','W22']:
 matches=[s for s in sections if id in s[3] and ('initial' in s[1].lower() or id in s[1])];assert matches,id
 later[id]=matches[0][0]
assert len(later)==11
routes=load(BASE/'source-scan-routing.json')['routes'];sources=[pin(ROOT/r['path']) for r in routes];assert len(routes)==446
for r in routes:
 for field in ['mapping_review','binary_cosmetic_review','physical_resource_review_reference']:
  if field in r:
   p=ROOT/r[field]['reference'];authorities[p.relative_to(ROOT).as_posix()]=pin(p)
proofs={};cohort_rows=[]
for name in ['recovered-kotlin-current-proof.json','timer-direct-literal-proof.json','h04-direct-literal-proof.json']:
 p=REC/name;obj=load(p);k=ev('current-proof-'+name,p,'rows','Attributed completed HIGH receipts; raw/direct transport provenance retained','Whole-file approval is source routing and bounded repair only; no universal correctness/science.')
 for row in obj['rows']:
  for id in row['ids']:proofs.setdefault(id,[]).append({'status':'QUALIFIED','evidence_refs':[k],'reviewer_decision':row['decision'],'source':row['path'],'scope':row['reason'],'qualification':'Prior completed review at current source hash; original scope/provenance retained.'})
  cohort_rows.append(row)
assert len(cohort_rows)==22
findings=[]
for p in sorted((BASE/'reference').glob('*/open-source-leads.json')):
 payload=load(p);key=ev('leads-'+p.parent.name,p,'complete lead payload','Prior whole-file source reviewers','Lead classifications, triggers, lack of runtime reproduction and superseding repairs kept separately.',full_record=payload)
 for i,lead in enumerate(payload.get('leads',[])):
  affected=lead.get('cases') or ([lead['id']] if lead.get('id') in ids else [])
  if not affected and p.parent.name=='timer-scoring-source-record-v1':affected=[['H01','U19'],['A06'],['A06','A07'],['H04'],['A04']][i]
  affected=sorted(set(affected)&set(ids));assert affected,(p,i)
  status='OPEN_SOURCE_LEAD';next_action='Review the exact retained trigger and proposed independent regression before any separately authorized repair.'
  if p.parent.name in ['favorites-settings-record-v1','target-table-record-v1']:status='SUPERSEDED_BOUNDED_REPAIR';next_action='Retain original RED/source lead history and current bounded repair receipt; do not restore the stale defect as current.'
  if p.parent.name=='sniper-source-record-v1':
   status=['REPAIRED_STORED_GUST_FOOTER_POLICY_REMAINS_OPEN','REPAIRED_RANGE_PREFLIGHT_MODAL_SUBSET_UNEXECUTED','REPAIRED_PORTRAIT_CARD_ID_NATIVE_BOUNDED'][i]
   next_action=['Current WindRoseDial displays stored gust; preserve independent Mirage1.4/slider1.5 and shared-card gust policy/science limits.','Current direct/canonical finite range and consumed incline guards replace the old NaN branch; twelve modal behaviors and direct nonfinite-incline presentation remain unexecuted.','Current portrait highlight uses activeTargetId with actual portrait/landscape selection controls; preserve independent stage identity and separate W15 chart-cache lead.'][i]
  if p.parent.name=='shared-source-record-v1' and i==1:
   status='REPAIRED_CURRENT_VALIDATOR_CACHE_REMAINING_POLICY_OPEN';next_action='Current validator is reevaluated; preserve draft-only currentValue replacement and display-only validation callback policy. No duplicate cache repair.'
  if p.parent.name=='timer-scoring-source-record-v1':
   status=['SUPERSEDED_H01_LONG_SHARE_REPAIR','WITHDRAWN_A06_OVERFLOW','BOUNDED_TIMER_REPAIR_WITH_REMAINING_POLICIES','BOUNDED_H04_REPAIR_WITH_APP16_LIMITS','STOPPED3'][i]
   next_action=['Keep current Long share proof and actual share regression scope; OS delivery remains separate.','Do not retry unsupported overflow hypothesis; delay/lifecycle policies remain separate.','Keep serialized owner/publication repair; no prior-P restoration guarantee after superseded entered write; broader lifecycle policy remains open.','Keep injective Activity-owner key repair and48 prior passing tests; identical null tuples/process-death/eviction policy remain open.','Stop at3 attempts; only a separately approved HIGH plan may resume.'][i]
  findings.append({'key':p.parent.name+'-'+str(i),'ids':affected,'status':status,'trigger':lead.get('trigger') or lead.get('initiating_actions') or lead.get('full_lossless_payload','Full retained lead in evidence selector'),'expected_actual':copy.deepcopy(lead),'source_vs_executed':'Historical source-level lead; current supersession explicitly stated; no new runtime execution.','dependencies':affected,'attempts':'Not newly executed; retain original attempt records.','stop_rule':'No fourth hypothesis for STOPPED3; separate authorization for new repair.','evidence_refs':[key],'next_action':next_action})
findings.append({'key':'U24_CONFIRMED_UNIT_INCONSISTENCY','ids':['U24'],'status':'HISTORICAL_FAIL_CURRENT_CALLBACKS_WITHDRAWN','trigger':'Historical tutorial callbacks combined yard-MOA/metre-MRAD products without unit context; metre ZERO_DISTANCE labeled yards.','expected_actual':'Current ParameterExplanation retains generic resource education with default null active-item callbacks for both distance objects; offending untagged/narrowing and yard advice are withdrawn. Full initial failure remains historical.','source_vs_executed':'Current whole-file HIGH withdrawal proof; no new execution.','dependencies':['U01','U02','U19'],'attempts':'Existing bounded correction; no new attempt','stop_rule':'Do not duplicate withdrawn-callback repair; broader educational science/wording requires separate review.','evidence_refs':[later['U24'],'current-proof-recovered-kotlin-current-proof.json'],'next_action':'Review wider catalogue/template education science and wording independently; do not reinstate the withdrawn distance callbacks.'})
for finding in findings:
 cohort=next((ordinal for label,ordinal in [('favorites-settings-record-v1',35935),('sniper-source-record-v1',39108),('target-table-record-v1',38711)] if finding['key'].startswith(label)),None)
 if finding['key']=='shared-source-record-v1-1':cohort=37886
 if cohort:finding['evidence_refs']+=['current-proof-recovered-kotlin-current-proof.json','complete-current-review-'+str(cohort)]
 if finding['key'].startswith('timer-scoring-source-record-v1-'):
  index=int(finding['key'].rsplit('-',1)[1])
  if index in [0,3]:finding['evidence_refs'].append('current-proof-h04-direct-literal-proof.json')
  if index in [1,2]:finding['evidence_refs'].append('current-proof-timer-direct-literal-proof.json')
regressions={id:[] for id in ids}
for key,heading,text,affected in sections:
 for relative in re.findall(r'\]\(([^)#]+\.xml)(?:#[^)]*)?\)',text):
  xmlpath=(BASE/relative).resolve()
  if not xmlpath.is_file() or not xmlpath.is_relative_to(ROOT):continue
  try:node=ET.fromstring(xmlpath.read_bytes())
  except ET.ParseError:continue
  evkey='xml-'+hashlib.sha256(xmlpath.relative_to(ROOT).as_posix().encode()).hexdigest()[:16]
  if not any(e['key']==evkey for e in evidence):ev(evkey,xmlpath,'testsuite attributes','Archived native test XML','Historical execution counts only; native exit/command/executed-source equivalence not inferred from XML alone.')
  entry={'class':node.attrib.get('name','UNAVAILABLE'),'module':'UNAVAILABLE in selected XML','kind':'archived JVM/desktop XML','actual_command':'UNAVAILABLE from XML alone; consult originating invocation packet','native_exit':None,'XMLpin':pin(xmlpath),'suite':dict(node.attrib),'tested_source_pins':[],'current_equivalence':'UNVERIFIED from this XML alone; later current whole-file approvals remain separate.','evidence_refs':[evkey,key]}
  for id in affected:regressions[id].append(entry)
# Latest actual-route H04 and unchanged compatibility captures have explicit commands/exits.
h04=BASE/'reference/h04-route-reentry-repair-v1'
for start in sorted(h04.glob('*-start.json')):
 prefix=start.name[:-11];end=h04/(prefix+'-end.json')
 if not end.is_file():continue
 begin=load(start);finish=load(end);k=ev('h04-invocation-'+prefix,start,'entire invocation','Prior actual native invocation capture','No rerun;48 bounded GREEN tests and manifest/source qualifications remain original.',end_record=load(end));authorities[end.relative_to(ROOT).as_posix()]=pin(end)
 for xmlpath in sorted(h04.glob(prefix+'-fresh-*.xml')):
  xmlkey=ev('h04-xml-'+prefix,xmlpath,'testsuite','Prior actual-route/compatibility invocation','Historical execution with original freshness checks; no new app execution.')
  entry={'class':begin['class'],'module':begin['module'],'kind':'JVM Robolectric/unit','actual_command':begin['command'],'native_exit':finish['nativeExit'],'native_exit_authority':{'path':end.relative_to(ROOT).as_posix(),'field':'nativeExit'},'XMLpin':pin(xmlpath),'suite':dict(ET.fromstring(xmlpath.read_bytes()).attrib),'tested_source_pins':[s for s in sources if s['path'].endswith('/HitFactorScreen.kt')],'current_equivalence':'Current Screen source exactly joins recovered independent whole-file proof and unchanged repair manifest; compatibility/fixture limits retained.','evidence_refs':[k,xmlkey]}
  for id in ['H01','H02','H03','H04','U19']:regressions[id].append(entry)
timer_receipt=BASE/'reference/studio-restart-resume-v1/timer-final-review-receipt.json'
timerkey=ev('latest-timer-native-receipt',timer_receipt,'complete receipt','Completed independent HIGH Timer repair review','Original89 tests/12 native-zero invocations and fixture/native/software limits remain bounded; no new runs.',full_record=load(timer_receipt))
for id in ['A06','A07']:
 regressions[id].append({'record_kind':'PACKET_REFERENCE','class':'Timer repair frozen native invocation set','module':'See complete pinned receipt and original packet','kind':'Recorded JVM/Room execution set','actual_command':None,'native_exit':None,'XMLpin':None,'tested_source_pins':[s for s in sources if any(s['path']==row['path'] for row in load(REC/'timer-direct-literal-proof.json')['rows'])],'current_equivalence':'Exact current seven-file source cohort joins approved current-review-manifest6996e686... and recovered direct whole-file review. Actual command/XML/exit details are retained in the complete pinned receipt/packet, not re-parsed as one aggregate exit.','recorded_outcome':'89 tests;12 native-zero invocation records; all original limits retained.','evidence_refs':[timerkey,'current-proof-timer-direct-literal-proof.json']})
for ordinal,label,cohort in [(35935,'Favorites','Favorites186 bounded PASS+2qualifiedFAIL across188 recorded cases'),(39108,'Sniper','Current bounded nonfinite-range/stored-gust/portrait-ID repair; modal subset limitations retained'),(37886,'Shared','Recorded200+27 bounded tests; template withdrawal/current validator limits retained'),(38711,'Target','Recorded169 bounded GREEN tests; process/contract/provider limitations retained')]:
 payload=load(REC/('whole-file-literal-rows-'+str(ordinal)+'.json'));cohortrows=payload['rows'] if isinstance(payload,dict) else payload
 evkey='complete-current-review-'+str(ordinal)
 for id in sorted({id for row in cohortrows for id in row['ids']}):
  regressions[id].append({'record_kind':'PACKET_REFERENCE','class':label+' bounded repair native records','module':'See complete pinned review and original packet','kind':'Recorded unit/desktop execution set','actual_command':None,'native_exit':None,'XMLpin':None,'tested_source_pins':[s for s in sources if any(s['path']==row['path'] for row in cohortrows)],'current_equivalence':'Current complete source cohort joins exact prior independent whole-file receipt. Per-invocation commands/modules/exits/XML and subset applicability are in the complete pinned receipt, not claimed absent or inferred from a generic PASS.','recorded_outcome':cohort,'evidence_refs':[evkey,'current-proof-recovered-kotlin-current-proof.json']})
performance=load(REC/'performance-recovered-record.json');perfkey=next(e['key'] for e in evidence if e['path'].endswith('/performance-recovered-record.json'))
perf_ids={'trajectory_table':['B09','B10','B11','B23','B24','B25','B26','O01'],'sniper_solving':['B14','B15','B16','B18','B19','O02'],'WEZ':['W03','W04','W05','W06','W07','W08','O03'],'group_size_scaling':['T08','T09','T10'],'audio_chunks':['A01','A02','A03','A04','A05'],'bitmap_warping':['T13','T14','O04']}
hardware=[]
def hw(key,affected,output,steps,expected,physical,prereq):
 hardware.append({'key':key,'ids':sorted(set(affected)&set(ids)),'output':output,'status':'TODO_AFTER_SOFTWARE','steps':steps,'expected_observation':expected,'indispensable_physical_evidence':physical,'software_prerequisites':prereq,'evidence_refs':['inventory']})
hw('PHYS_AUDIO',['A01','A02','A03','A04','A05','A06','A08'],'Microphone capture sample clock, discontinuity, classification/buzzer and foreground/background delivery',['Use authorized physical microphone/audio route after software prerequisites','Record capture timestamps, discontinuities, buzzer onset, shot events and lifecycle transitions against independent instrumentation'],'Compare instrumented sample/event timing and classifications with frozen per-case physical tolerances.','Desktop PCM/quiet-armed probes do not establish microphone latency, OS delivery or acoustic truth.','Resolve remaining timing policies; A04 STOPPED3 remains inactive and requires a separate HIGH resumption plan; no fourth attempt.')
hw('PHYS_SENSOR',['U09','W16'],'Actual sensor/BLE pressure, heading, humidity and wind transport/calibration',['Pair known calibrated physical sensor with authorized device','Record raw fields, missing/sentinel conditions and environmental reference alongside app output'],'Physical units, orientation and invalid/missing-state handling agree with independently calibrated reference.','Mock adapters and conversion fixtures cannot establish sensor accuracy or BLE delivery.','Finish software contract/DI and invalid-input regressions before hardware checks.')
hw('PHYS_IMAGE',['O04','T13','T14'],'Camera/gallery/provider/EXIF/ML Kit/crop boundaries',['Capture/select physical photos including reflected orientation','Exercise provider grant/revocation and crop/import replacement with known calibration target'],'Current image identity/calibration survives correct owned workflow and yields independent known geometry.','Robolectric normal bitmap timings and controlled ownership fixtures cannot prove camera/provider/ML Kit behavior.','Keep current Target bounded owner repair and existing EXIF/crop tests; resolve remaining software provider policies.')
hw('PHYS_OS_LIFECYCLE',['H01','H04','U06','U19','O04'],'External share delivery and retained-state/process recreation',['Use actual OS share chooser to independent receiving app','Recreate/kill process only under separately authorized physical plan and record retained owner/state behavior'],'Payload matches independently expected text; state policy is observed only within declared lifetime.','Desktop intent construction and Activity ownership do not establish external OS delivery or process-death policy.','Resolve APP11/APP16 lifetime and APP02 sequential settings failure policy as software decisions; DI assembly remains separate.')
hw('PHYS_UI',['W11','W20','U23','U19','O05','W15','W14','T04','T17'],'IME, bidi, gestures, modal and physical rendering',['Use declared locales/input methods and physical touch/pointer gestures','Record exact input/output state through editing, modal selection and rendering'],'No stale unit/selection/rendering state under agreed UI policy and exact-case tolerances.','Desktop field/geometry tests do not prove IME composition, bidi glyph or device gesture delivery.','W11/W20 STOPPED3 require separate HIGH review before any retry; software API and numerical decisions remain software work.')
hw('PHYS_FIELD',['B01','B02','B03','B04','B05','B06','B07','B08','B09','B10','B11','B13','B14','B15','B16','B17','B18','B19','B22','B23','B24','B25','B26','W01','W02','W03','W04','W05','W06','W07','W08','W10','W14','W19','W21','W23','T05','T07','T09','T10'],'Case-specific empirical trajectory, optical and field calibration',['Freeze independent scientific reference and uncertainties per affected case','Collect calibrated field/optical observations for declared inputs and environment'],'Only case-specific reference tolerances and uncertainties may support physical acceptance.','Analytical identities, source composition and desktop reference fixtures do not establish empirical calibration or universal probability/ballistic validity.','Resolve scientific model/policy gaps and known Bryan Litz failures before interpreting field agreement; no blanket science PASS.')
hw('PHYS_LATENCY',['A02','A03','A06','B09','B10','B14','W04','W15','W24','O02','O03','O04','T08','T13','T14'],'Matched physical-device latency/allocation for required workloads',['Pin device/OS/runtime/build/input and controlled workload','Measure latency distributions and managed/native/retained allocation at actual app boundary'],'Report distributions and exact measured scope; no causal speedup without matched comparator.','Recorded desktop/JVM process metadata and calling-thread counters cannot establish device responsiveness or off-thread/native allocation.','Complete software ownership/cancellation policies first; quiet audio, normal bitmap and unmatched JVM baselines remain limited.')
def axis(status,scope,refs,reason,next_action):return {'status':status,'scope':scope,'evidence_refs':refs,'qualification':'Recorded scope only; no inferred universal/current correctness approval.','reason':reason,'next_action':next_action}
cases=[]
for id in ids:
 selected=[s for s in sections if id in s[3]]
 initialrefs=[s[0] for s in sections if id in s[3] and s[1].startswith('Initial Astra')][:1] if id in initial else [later[id]]
 if not initialrefs:initialrefs=['inventory']
 initial_summary=' | '.join(initial[id]) if id in initial else 'Later initial HIGH audit recorded with exact full payload/datestamped report. Its bounded source conclusions and scientific/runtime limits remain attributed; not renewed approval.'
 route_refs=sorted(r['path'] for r in routes if id in r['ids']);assert route_refs,id
 relevant_perf=[g for g in performance['sixGroups'] if id in perf_ids[g['group']]]
 current_findings=[f['key'] for f in findings if id in f['ids']]
 repairs=[{'status':'HISTORICAL','scope':heading,'evidence_refs':[key],'qualification':'Complete recorded chronology retained; later sections supersede earlier statements only in their expressly stated scope.'} for key,heading,text,affected in selected if not heading.startswith('Initial Astra')]
 reason=('Initial record: '+initial_summary+' Current comprehensive numerical/integration acceptance is not established by routing; consult exact chronological bounded repairs and retained findings.')
 if proofs.get(id):reason='Current bounded completed HIGH review: '+' | '.join(r['scope'] for r in proofs[id])+'. Earlier findings remain attributed history; current universal numerical/physical acceptance is not inferred.'
 correctness=axis('QUALIFIED' if repairs or proofs.get(id) else 'UNVERIFIED','Initial and subsequent bounded software records',initialrefs+[r['evidence_refs'][0] for r in repairs],reason,'Resolve outstanding case-specific findings and independently pin executed-source/current equivalence before broader correctness approval.')
 science=axis('UNVERIFIED','Scientific/empirical validity beyond bounded reference fixtures',initialrefs,'Recorded initial conclusions and bounded analytical/unit/reference successes do not certify all physical inputs, empirical models, DI or hardware.','Pin the relevant primary reference, uncertainty and independent acceptance fixture; keep software/DI decisions separate from physical observations.')
 if id=='U24':
  correctness=axis('WITHDRAWN','Previously offending independent distance callbacks',[later[id],'current-proof-recovered-kotlin-current-proof.json'],'The historical unit-consistency failure is retained; current TARGET_DISTANCE and ZERO_DISTANCE callbacks are null, withdrawing independent untagged/narrowing and yard-labelled advice.','Keep withdrawn callbacks inactive; independently review broader generic resource education before making new guidance claims.')
  science=axis('UNVERIFIED','Remaining educational catalogue/templates',[later[id],'current-proof-recovered-kotlin-current-proof.json'],'The old independent callback unit inconsistency is withdrawn; broader educational science and wording remain unverified.','Pin relevant primary references and units for remaining catalogue/template guidance; no duplicate withdrawal repair.')
 perf_reason='No matching current-source runtime/allocation evidence selected for this case; historical source complexity is distinct.'
 if relevant_perf:perf_reason=' | '.join(g['group']+': '+g['outcome']+'; '+g.get('missing_evidence',g.get('limits','All original group qualifiers retained.')) for g in relevant_perf)
 perf=axis('QUALIFIED' if relevant_perf else 'NOT_RUN','Recorded workload-specific observations; never causal/device/science acceptance',[perfkey] if relevant_perf else initialrefs,perf_reason,'Retain all raw distributions/source/environment/native-exit limits; obtain missing matched evidence only under a separately authorized plan.')
 disposition='STOPPED3' if id in ['A04','W11','W20'] else ('WITHDRAWN_BRANCHES_WIDER_UNVERIFIED' if id=='U24' else 'QUALIFIED_OPEN')
 next_action='Remain stopped after3 attempts; separate HIGH plan required; preserve all bounded successes and failures.' if disposition=='STOPPED3' else correctness['next_action']
 cases.append({'id':id,'name':inventory_rows[id][1],'initial_review':{'status':'HISTORICAL','attribution':'Initial Astra pinned-source audit' if id in initial else 'Later initial Sol HIGH audit','summary':initial_summary,'literal_columns':initial.get(id),'evidence_refs':initialrefs},'route_refs':route_refs,'routing':axis('MAPPED','Current raw-source/proof/inverse join',['routing'],'All current routes for this case join exact raw hashes and original approved proof rows; formula exclusions remain separate.','Regenerate only after independently reviewing any changed source.'),'reachability':axis('QUALIFIED','Source-inspected implementation/caller/alias relationships',['routing'],'Whole-file routing covers current source branches and callers; runtime traversal, DI and dormant-path policies are not inferred.','Resolve concrete software reachability/DI gaps with independent boundary tests where needed.'),'correctness':correctness,'science':science,'performance':perf,'repairs':repairs,'regressions':regressions[id],'independent_reviews':proofs.get(id,[]),'finding_refs':current_findings,'hardware_refs':[h['key'] for h in hardware if id in h['ids']],'disposition':disposition,'allowed_next_action':next_action})
for case in cases:
 if case['id'] in ['B13','B20','W21','W09','W17']:
  details={'B13':'Saved MvTempInterpolator/table has no established live production caller; live sensitivity and current FPS/Celsius node input guards are distinct. Unsupported controlled badge is withdrawn.','B20':'calculateDragAcceleration and its private zero helper remain dormant, despite bounded helper repair; no live application consumer established.','W21':'Repaired independent ReticleCanvasGeometry.targetSizePx remains dormant; current HUD does not consume it.','W09':'Unsupported distance-curve compatibility returns an empty list; withdrawn output is not a current probability curve.','W17':'Current preview transports solution-derived aerodynamic jump; historical independent hardcoded preview is superseded.'}
  case['reachability']=axis('QUALIFIED','Explicit dormant/delegate/live boundary',['routing'],details[case['id']],'Preserve this boundary; require separate caller evidence before claiming a new live implementation or runtime coverage.')
limits={id:{'status':'STOPPED3','scope':'Preserve recorded three failed hypotheses; no fourth attempt without separate HIGH plan.','evidence_refs':[s[0] for s in sections if id in s[3] and 'STOPPED' in s[2]]} for id in ['A04','W11','W20']}
limits.update({'A06_OVERFLOW_WITHDRAWN':{'status':'WITHDRAWN','reason':'Modular subtraction claim withdrawn by final source cross-check; no overflow repair/new defect. Delay and lifecycle policy remain separate.'},'BRYAN_LITZ_2_OF_5_FAILURES':{'status':'HISTORICAL_FAIL_RETAINED','tests':5,'failures':2,'reason':'Current-named and isolated historical class XML failures remain reference/model bounds, not silently converted to PASS.'},'APP02':{'status':'OPEN_SOFTWARE_POLICY','reason':'Sequential settings write/failure atomicity policy is not a hardware TODO.'},'APP16':{'status':'QUALIFIED_OPEN_SOFTWARE_POLICY','reason':'Bounded injective H04 Activity owner correction does not decide eviction/process death or distinguish identical null-ID recording tuples.'}})
for path in [ROOT/'docs/audits/math/build_source_scan.py',ROOT/'scripts/agent/test_math_source_scan.py'] :authorities[path.relative_to(ROOT).as_posix()]=pin(path)
for path in [ROOT/'scripts/agent/math_case_matrix.py',ROOT/'scripts/agent/test_math_case_matrix.py']:authorities[path.relative_to(ROOT).as_posix()]=pin(path)
ev('prior-resolver-HIGH',HERE/'resolver-high-prior-approval.json','complete literal direct receipt','Prior completed HIGH /root/plan_docgate_repair; direct collaboration transport','No new review; original Windows-host/scientific/runtime limits preserved.')
resource=load(REC/'resource-block-2.json')
validation={'inventory_path':'docs/audits/math/inventory.md','routing_path':'docs/audits/math/source-scan-routing.json','current_discovery':446,'historical_discovery':{'record':(REC/'discovery-scope.json').relative_to(ROOT).as_posix(),'total':766,'current':446,'archival':320,'qualification':'Historical pre-fix766; current scanner requires446 only; exact eight contexts separately HIGH approved.'},'retained_limits':limits,'resource_review':{'physical_status':'AUDITED_OPEN','generator_physical_status':'REVIEW','typed_reachable':64,'resource_only':35,'translation_semantics':'UNVERIFIED','science':'UNVERIFIED','full_authoritative_disposition':resource},'performance_groups':performance['sixGroups'],'performance_part2_correction':performance['authoritativeCorrection'],'device_availability_summary':load(HERE/'device-availability.json').get('reason','No authorized physical test; listing alone proves no physical accuracy.'),'coverage_claim':'Current source/proof joins only; no full mathematical audit completion.'}
validation['review_packets']=[(BASE/'reference'/leaf/'review-manifest.json').relative_to(ROOT).as_posix() for leaf in ['final-reconciliation-recovery-v1','source-discovery-archive-context-repair-v1','local-link-resolution-repair-v1']]
for p in [h04/'manifest.json',BASE/'reference/h04-route-reentry-reg-v2/manifest.json',BASE/'reference/timer-draft-ownership-repair-v1/current-review-manifest.json']:
 if p.exists():ev('repair-manifest-'+p.parent.name,p,'full immutable packet','Completed bounded repair evidence','No rerun or repin; original source/test/XML/freshness limits retained.',full_record=load(p))
for ordinal in [35935,39108,37886,38711]:
 ev('complete-current-review-'+str(ordinal),REC/('whole-file-receipt-'+str(ordinal)+'.txt'),'complete receipt','Prior completed HIGH literal review','All bounded successes, remaining failures and science/runtime limits remain attributed history.',full_record=(REC/('whole-file-receipt-'+str(ordinal)+'.txt')).read_text(encoding='utf-8'))
record={'schema_version':1,'recorded_at':datetime.datetime.now(datetime.timezone.utc).isoformat(),'recorder':'/root/plan_docgate_repair/execute_docgate_extension; MEDIUM literal recording and validation, not a new scientific audit','inputs':sorted(authorities.values(),key=lambda r:r['path']),'sources':sources,'routes':routes,'evidence':evidence,'cases':cases,'findings':findings,'hardware_todos':hardware,'historical_packet_resolution':{'qualification':'Existing archival resolution accounting is separate from product defects; historical166/57 counts are uncomputed/current-unasserted. No prior packet rewritten or re-pinned.','recorded_groups':{'Target':'23 live+1 original snapshot','TimerV1':'121 live+2 original snapshots plus separately disclosed new archival navigation','TimerV2':'125 live+1 original snapshot','H04':'19 retained+2 original test aliases+1 original report reconstruction'},'authority':'Completed docgate HIGH receipt in recovery packet; no new source/application approval.'},'validation':validation}
preservation=BASE/'reference/source-discovery-archive-context-repair-v1/preservation.json'
authorities[preservation.relative_to(ROOT).as_posix()]=pin(preservation)
record['validation']['historical_discovery']['preservation_record']=preservation.relative_to(ROOT).as_posix()
record['validation']['performance_record']=(REC/'performance-recovered-record.json').relative_to(ROOT).as_posix()
outcomes=load(HERE/'gate-outcomes.json')
if outcomes.get('status')=='COMPLETED':
 ev('final-recording-verification',HERE/'gate-outcomes.json','actual captured exits and streams','This MEDIUM documentation/tooling recording task','Software/tooling verification only; no application, benchmark or physical/scientific rerun.')
 record['validation']['recording_verification']=outcomes['summary']
authorities[(BASE/'report.md').relative_to(ROOT).as_posix()]=pin(BASE/'report.md')
record['inputs']=sorted(authorities.values(),key=lambda r:r['path'])
dump(BASE/'final-case-matrix.json',record)
print(json.dumps({'cases':len(cases),'sources':len(sources),'evidence':len(evidence),'findings':len(findings),'inputs':len(authorities),'regressionRecords':sum(len(c['regressions']) for c in cases)}))
