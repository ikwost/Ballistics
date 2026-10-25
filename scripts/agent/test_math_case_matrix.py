"""Hermetic source/evidence/claim joins; no Android, Git writes or commits."""
from pathlib import Path
import contextlib, copy, importlib.util, io, json, tempfile, unittest
from unittest.mock import patch
ROOT=Path(__file__).resolve().parents[2]
spec=importlib.util.spec_from_file_location('matrix',ROOT/'scripts/agent/math_case_matrix.py');matrix=importlib.util.module_from_spec(spec);spec.loader.exec_module(matrix)
SCAN=matrix.scanner(ROOT)

class MatrixTests(unittest.TestCase):
 def setUp(self):
  self.temp=tempfile.TemporaryDirectory();self.addCleanup(self.temp.cleanup);self.root=Path(self.temp.name)
  self.mock=patch.object(matrix,'scanner',return_value=SCAN);self.mock.start();self.addCleanup(self.mock.stop)
  self.inputs={};self.paths=['one/src/main/a.kt','two/src/main/a.kt']
  def put(path,data):
   p=self.root/path;p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(data);return {'path':path,'bytes':len(data),'sha256':matrix.digest(data)}
  self.put=put
  def authority(path,obj):
   self.inputs[path]=put(path,(json.dumps(obj)+'\n').encode());return path
  self.authority=authority
  inventory='docs/audits/math/inventory.md';self.inputs[inventory]=put(inventory,b'| A04 | timing |\n| U24 | units |\n')
  sources=[put(p,b'fun a() = 1\n') for p in self.paths]
  rows=[{'path':p,'decision':'APPROVE','source_sha256':s['sha256'],'whole_file_branches_reviewed':True,'ids':[id],'anchors':['fun a()'],'reason':'bounded fixture'} for p,s,id in zip(self.paths,sources,['A04','U24'])]
  proof=authority('proof.json',{'rows':rows})
  routes=[{'path':row['path'],'ids':row['ids'],'anchors':row['anchors'],'reason':row['reason'],'role':'implementation','decision':'reviewed-mapping','reviewed_source_sha256':row['source_sha256'],'evidence':[proof],'mapping_review':{'reference':proof,'sha256':self.inputs[proof]['sha256'],'whole_file_branches_reviewed':True,'provenance':'independent fixed fixture'}} for row in rows]
  routing=authority('docs/audits/math/source-scan-routing.json',{'schema_version':1,'routes':routes})
  archived='docs/audits/math/reference/target-async-red-v1/sources-v1/module/src/main/a.kt'
  archivepin=put(archived,b'archived original\n')
  historical=authority('historical.json',{'applicationRoots':self.paths,'historicalCopies':[archived],'discovered':self.paths+[archived]})
  preservation=authority('preservation.json',{'protected':[archivepin]})
  groups=[{'group':g,'qualification':'bounded fixed fixture'} for g in ['trajectory_table','sniper_solving','WEZ','group_size_scaling','audio_chunks','bitmap_warping']]
  perf=authority('performance.json',{'sixGroups':groups,'authoritativeCorrection':'literal part2 correction'})
  xmlpin=put('suite.xml',b'<testsuite name="Fixture" tests="1" failures="1" errors="0" skipped="0"/>\n');self.inputs['suite.xml']=xmlpin
  def axis():return {'status':'UNVERIFIED','scope':'bounded fixture','evidence_refs':['initial'],'reason':'No current scientific acceptance','next_action':'Freeze independent reference','qualification':'history retained'}
  cases=[{'id':id,'name':'fixture','initial_review':{'summary':'Historical source review','evidence_refs':['initial']},'route_refs':[p],**{k:axis() for k in matrix.AXES},'repairs':[],'regressions':[],'independent_reviews':[],'finding_refs':[],'hardware_refs':['physical'] if id=='A04' else [],'disposition':'STOPPED3' if id=='A04' else 'QUALIFIED_OPEN','allowed_next_action':'Separate HIGH plan'} for id,p in zip(['A04','U24'],self.paths)]
  cases[0]['regressions']=[{'class':'Fixture','XMLpin':xmlpin,'suite':{'name':'Fixture','tests':'1','failures':'1','errors':'0','skipped':'0'},'native_exit':None,'evidence_refs':['initial']}]
  self.data={'schema_version':1,'recorded_at':'2026-10-15T00:00:00Z','recorder':'fixed fixture','inputs':list(self.inputs.values()),'sources':sources,'routes':routes,'evidence':[{'key':'initial','path':inventory,'sha256':self.inputs[inventory]['sha256'],'selector':'initial rows','origin':'attributed historical fixture','qualification':'not renewed approval'}],'cases':cases,'findings':[],'hardware_todos':[{'key':'physical','ids':['A04'],'status':'TODO_AFTER_SOFTWARE','output':'capture timing','steps':['pin device','independent clock'],'expected_observation':'reference tolerance','indispensable_physical_evidence':'microphone cannot be mocked as physical truth','software_prerequisites':'separate HIGH stop-rule plan','evidence_refs':['initial']}],'historical_packet_resolution':{'qualification':'Historical counts not asserted current'},'validation':{'inventory_path':inventory,'routing_path':routing,'current_discovery':2,'historical_discovery':{'record':historical,'preservation_record':preservation,'current':2,'archival':1,'total':3},'retained_limits':{'A04':{'status':'STOPPED3'},'A06_OVERFLOW_WITHDRAWN':'withdrawn','BRYAN_LITZ_2_OF_5_FAILURES':'failures retained','APP02':'software policy','APP16':'lifetime policy'},'resource_review':{'physical_status':'AUDITED_OPEN','generator_physical_status':'REVIEW','typed_reachable':64,'resource_only':35},'performance_record':perf,'performance_groups':groups,'performance_part2_correction':'literal part2 correction','device_availability_summary':'NOT_RUN; no authorized target'}}
 def validate(self,d=None,paths=None):return matrix.validate(self.data if d is None else d,self.root,self.paths if paths is None else paths)
 def test_valid_complete_join(self):self.assertEqual(self.validate()['cases'],2)
 def test_duplicate_missing_unknown_case(self):
  for cases in [self.data['cases']*2,self.data['cases'][:1],[dict(self.data['cases'][0],id='X99'),self.data['cases'][1]]]:
   d=copy.deepcopy(self.data);d['cases']=cases
   with self.assertRaises(ValueError):self.validate(d)
 def test_omitted_orphan_route_source_inverse(self):
  for field in ['routes','sources']:
   d=copy.deepcopy(self.data);d[field]=d[field][:1]
   with self.assertRaises(ValueError):self.validate(d)
  d=copy.deepcopy(self.data);d['cases'][0]['route_refs']=[]
  with self.assertRaises(ValueError):self.validate(d)
  with self.assertRaises(ValueError):self.validate(paths=self.paths+['unknown/src/main/a.kt'])
 def test_altered_source_input_proof_pins(self):
  for field in ['sources','inputs']:
   d=copy.deepcopy(self.data);d[field][0]['sha256']='0'*64
   with self.assertRaises(ValueError):self.validate(d)
  proof=self.root/'proof.json';proof.write_bytes(b'{"rows":[]}\n')
  d=copy.deepcopy(self.data)
  for rec in d['inputs']:
   if rec['path']=='proof.json':rec.update(bytes=len(proof.read_bytes()),sha256=matrix.digest(proof.read_bytes()))
  with self.assertRaisesRegex(ValueError,'proof hash mismatch'):self.validate(d)
 def test_pass_without_bounded_evidence_and_nonpass_without_next(self):
  d=copy.deepcopy(self.data);d['cases'][0]['science'].update(status='PASS',evidence_refs=[])
  with self.assertRaises(ValueError):self.validate(d)
  d=copy.deepcopy(self.data);d['cases'][0]['correctness']['next_action']=''
  with self.assertRaises(ValueError):self.validate(d)
 def test_stopped3_hardware_status_and_evidence_links(self):
  mutations=[lambda d:d['cases'][0].update(disposition='PASS'),lambda d:d['cases'][0].update(hardware_refs=['unknown']),lambda d:d['hardware_todos'][0].update(ids=['X99']),lambda d:d['cases'][0]['science'].update(status='UNSUPPORTED'),lambda d:d['evidence'][0].update(sha256='0'*64)]
  for mutation in mutations:
   d=copy.deepcopy(self.data);mutation(d)
   with self.assertRaises(ValueError):self.validate(d)
 def test_unknown_archive_context_and_changed_archived_bytes(self):
  original=self.root/'historical.json';capture=json.loads(original.read_bytes());capture['historicalCopies']=['unfamiliar/archive/src/main/a.kt'];capture['discovered']=self.paths+capture['historicalCopies'];self.authority('historical.json',capture)
  d=copy.deepcopy(self.data);d['inputs']=list(self.inputs.values())
  with self.assertRaisesRegex(ValueError,'Unknown historical archive'):self.validate(d)
 def test_changed_archived_bytes_fail_pin(self):
  preservation=json.loads((self.root/'preservation.json').read_bytes())
  (self.root/preservation['protected'][0]['path']).write_bytes(b'changed historical original')
  with self.assertRaisesRegex(ValueError,'Stale evidence/source pin'):self.validate()
 def test_regression_xml_counts_pin_and_native_exit_bound(self):
  for mutate in [lambda r:r['suite'].update(failures='0'),lambda r:r['XMLpin'].update(sha256='0'*64),lambda r:r.update(native_exit=0),lambda r:r.update(**{'class':'Invented'})]:
   d=copy.deepcopy(self.data);mutate(d['cases'][0]['regressions'][0])
   with self.assertRaises(ValueError):self.validate(d)
 def test_hardware_inverse_cannot_be_dropped(self):
  d=copy.deepcopy(self.data);d['cases'][0]['hardware_refs']=[]
  with self.assertRaisesRegex(ValueError,'inverse incomplete'):self.validate(d)
 def test_historical_capture_independent_of_future_reviewed_route(self):
  d=copy.deepcopy(self.data);newpath='future/src/main/new.kt';pin=self.put(newpath,b'fun a() = 1\n')
  proof=json.loads((self.root/'proof.json').read_bytes());proof['rows'].append(dict(proof['rows'][0],path=newpath))
  self.authority('proof.json',proof)
  route=copy.deepcopy(d['routes'][0]);route['path']=newpath;d['routes'].append(route)
  for row in d['routes']:row['mapping_review']['sha256']=self.inputs['proof.json']['sha256']
  self.authority('docs/audits/math/source-scan-routing.json',{'schema_version':1,'routes':d['routes']})
  d['inputs']=list(self.inputs.values());d['sources'].append(pin);d['cases'][0]['route_refs']=sorted([self.paths[0],newpath]);d['validation']['current_discovery']=3
  self.assertEqual(self.validate(d,self.paths+[newpath])['routes'],3)
 def test_render_uses_destination_guard(self):
  self.put(matrix.JSON_PATH,(json.dumps(self.data)+'\n').encode())
  original=SCAN.validate_destination
  def destination(root,path):
   if path==matrix.MD_PATH:raise ValueError('Reparse output refused')
   return original(root,path)
  with patch.object(matrix,'ROOT',self.root),patch.object(SCAN,'enumerate_production_paths',return_value=self.paths),patch.object(SCAN,'validate_destination',side_effect=destination),patch.object(Path,'write_bytes',side_effect=AssertionError('write')),contextlib.redirect_stdout(io.StringIO()):
   self.assertEqual(matrix.main(['--render']),1)
 def test_performance_resource_and_correction_limits(self):
  for mutate in [lambda d:d['validation']['performance_groups'].pop(),lambda d:d['validation'].update(performance_part2_correction='lost'),lambda d:d['validation']['resource_review'].update(typed_reachable=99),lambda d:d['validation']['retained_limits'].pop('APP16')]:
   d=copy.deepcopy(self.data);mutate(d)
   with self.assertRaises(ValueError):self.validate(d)
 def test_render_deterministic_and_check_no_write(self):
  text=matrix.render(self.data);self.assertEqual(text,matrix.render(copy.deepcopy(self.data)))
  self.put(matrix.JSON_PATH,(json.dumps(self.data)+'\n').encode());self.put(matrix.MD_PATH,text.encode())
  with patch.object(matrix,'ROOT',self.root),patch.object(SCAN,'enumerate_production_paths',return_value=self.paths),patch.object(Path,'write_bytes',side_effect=AssertionError('write')),patch.object(Path,'write_text',side_effect=AssertionError('write')):
   self.assertEqual(matrix.main(['--check']),0)
 def test_import_and_default_no_writes_or_subprocess(self):
  code=compile((ROOT/'scripts/agent/math_case_matrix.py').read_bytes(),'matrix','exec');namespace={'__file__':str(ROOT/'scripts/agent/math_case_matrix.py'),'__name__':'inert_import'}
  with patch.object(Path,'read_bytes',side_effect=AssertionError('read')),patch.object(Path,'write_bytes',side_effect=AssertionError('write')),patch('subprocess.run',side_effect=AssertionError('process')),contextlib.redirect_stderr(io.StringIO()):
   exec(code,namespace)
   with self.assertRaises(SystemExit) as raised:namespace['main']([])
   self.assertEqual(raised.exception.code,2)

class MatrixV2Tests(unittest.TestCase):
 # Reuse only fixture setup; the original fifteen v1 tests above are unchanged.
 validate=MatrixTests.validate
 def setUp(self):
  MatrixTests.setUp(self)
  self.data['schema_version']=2
  self.paths=sorted({p for g in matrix.PERFORMANCE_TABLE for p in g['dependencies']})
  ids=sorted({id for g in matrix.PERFORMANCE_TABLE for id in g['ids']}|{'W20','W11','U24'})
  historical={};sources=[]
  self.changed={matrix.D+n+'.kt' for n in ('BallisticTrajectoryMath','SniperBallisticsSolver','MonteCarloWezSimulator')}
  for path in self.paths:
   raw=b'fun a() = 1\n';sources.append(self.put(path,raw))
   historical[path]=matrix.digest(b'old measured source\n' if path in self.changed else raw)
  rows=[{'path':s['path'],'decision':'APPROVE','source_sha256':s['sha256'],'whole_file_branches_reviewed':True,'ids':ids,'anchors':['fun a()'],'reason':'bounded v2 fixture'} for s in sources]
  self.authority('proof.json',{'rows':rows})
  routes=[{'path':r['path'],'ids':ids,'anchors':r['anchors'],'reason':r['reason'],'role':'implementation','decision':'reviewed-mapping','reviewed_source_sha256':r['source_sha256'],'evidence':['proof.json'],'mapping_review':{'reference':'proof.json','sha256':self.inputs['proof.json']['sha256'],'whole_file_branches_reviewed':True,'provenance':'independent fixed fixture'}} for r in rows]
  self.authority('docs/audits/math/source-scan-routing.json',{'schema_version':1,'routes':routes})
  inventory=self.data['validation']['inventory_path'];self.inputs[inventory]=self.put(inventory,('\n'.join('| '+id+' | fixture |' for id in ids)+'\n').encode())
  capture=json.loads((self.root/'historical.json').read_bytes());capture.update(applicationRoots=self.paths,discovered=self.paths+capture['historicalCopies']);self.authority('historical.json',capture)
  template=self.data['cases'][0];cases=[]
  for id in ids:
   c=copy.deepcopy(template);c.update(id=id,route_refs=self.paths,regressions=[],hardware_refs=['physical'] if id=='A04' else [],disposition='STOPPED3' if id in ('A04','W11') else 'QUALIFIED_OPEN')
   cases.append(c)
  self.data.update(sources=sources,routes=routes,cases=cases)
  policy=self.data['validation'];policy['current_discovery']=len(self.paths);policy['historical_discovery'].update(current=len(self.paths),total=len(self.paths)+1)
  policy['retained_limits'].update(W11={'status':'STOPPED3'},W20={'status':'STOPPED3'})
  performance=json.loads((self.root/'performance.json').read_bytes());performance['part1']={'current_source_sha256':historical};self.authority('performance.json',performance)
  for path in [*matrix.W20_PREPARATIONS,matrix.W20_REPORT]:self.inputs[path]=self.put(path,b'Historical preparation evidence, not native execution\n')
  source=self.put('withdrawal-source.snapshot',b'historical withdrawal source\n');test=self.put('withdrawal-test.snapshot',b'frozen historical test\n')
  self.inputs[source['path']]=source;self.inputs[test['path']]=test
  xmlpath=matrix.W20_BASE+'w20-native-green-v1.xml'
  xml=('<testsuite name="Withdrawal" tests="6" failures="0" errors="0" skipped="0">'+''.join('<testcase name="case'+str(i)+'"/>' for i in range(6))+'</testsuite>\n').encode()
  self.inputs[xmlpath]=self.put(xmlpath,xml)
  native={'native_exit_code':0,'tests':6,'failures':0,'errors':0,'skipped':0,'source_sha256':source['sha256'],'frozen_test_sha256':test['sha256'],'xml_sha256':matrix.digest(xml)}
  exitpath=self.authority(matrix.W20_BASE+'w20-native-green-v2-exit.json',native)
  packetpath=self.authority(matrix.W20_BASE+'w20-source-review-packet-v2.json',{'source_sha256':source['sha256'],'frozen_test_sha256':test['sha256'],'green':native})
  tablepath=self.authority(matrix.V2_LEAF+'reviewed-performance-table.json',{'provenance':['final_plan_high_fresh','prior_consolidation_high_preflight'],'scope':'historically tracked 12 dependencies; not full transitive certification or native performance','groups':matrix.PERFORMANCE_TABLE})
  self.sync_inputs()
  def claim(**fields):return dict(reason='Fixture retains historical scope; no native rerun or broader accuracy claim.',evidence_refs=['initial'],**fields)
  history=claim(status='STOPPED3',attempts=3,scripts=matrix.W20_PREPARATIONS.copy(),report=matrix.W20_REPORT);history['evidence_refs']=[self.key(p) for p in [*matrix.W20_PREPARATIONS,matrix.W20_REPORT]]
  withdrawal=claim(status='QUALIFIED',packet=packetpath,xml=xmlpath,native_exit=exitpath,tested_source=source,frozen_test=test,tests=6);withdrawal['evidence_refs']=[self.key(p) for p in (packetpath,xmlpath,exitpath)]
  policy['w20_disposition']={'historical_preparation':history,'bounded_withdrawal':withdrawal,'current':claim(status='QUALIFIED_OPEN'),'source_review':claim(artifact_count=38,meaning='source_artifacts'),'additional_protection':claim(status='UNVERIFIED')}
  continuity=[claim(path=s['path'],historical_sha256=historical[s['path']],current_sha256=s['sha256'],status='CHANGED' if s['path'] in self.changed else 'EXACT') for s in sources]
  groups=[]
  for reviewed in matrix.PERFORMANCE_TABLE:
   changed=bool(set(reviewed['dependencies'])&self.changed)
   groups.append(claim(**copy.deepcopy(reviewed),current_status='NOT_RUN' if changed else 'QUALIFIED'))
   for c in cases:
    if c['id'] in reviewed['ids']:c['performance'].update(status='HISTORICAL' if changed else 'QUALIFIED',current_status='NOT_RUN' if changed else 'QUALIFIED')
  policy['performance_applicability']={'reviewed_table':self.inputs[tablepath],'source_continuity':continuity,'groups':groups}
 def key(self,path):return 'authority:'+path
 def sync_inputs(self):
  self.data['inputs']=list(self.inputs.values())
  self.data['evidence']=[{'key':'initial' if p==self.data['validation']['inventory_path'] else self.key(p),'path':p,'sha256':r['sha256'],'origin':'Hermetic fixture authority','qualification':'bounded fixture only'} for p,r in self.inputs.items()]
 def reject(self,mutations,message=None):
  for mutation in mutations:
   with self.subTest(mutation=mutation):
    data=copy.deepcopy(self.data);mutation(data)
    with self.assertRaises(ValueError) if message is None else self.assertRaisesRegex(ValueError,message):self.validate(data)
 def test_valid_v2_and_historical_source_independent(self):
  self.assertEqual(self.validate()['cases'],len(self.data['cases']))
  source=self.data['validation']['w20_disposition']['bounded_withdrawal']['tested_source']
  self.assertNotIn(source['path'],self.paths)
  self.assertEqual(sum(r['status']=='CHANGED' for r in self.data['validation']['performance_applicability']['source_continuity']),3)
 def test_versions_are_exact_integers(self):
  self.reject([lambda d,v=v:d.update(schema_version=v) for v in (True,False,0,3,'2',2.0)])
 def test_missing_extra_duplicate_continuity_paths(self):
  def extra(d):d['validation']['performance_applicability']['source_continuity'].append(copy.deepcopy(d['validation']['performance_applicability']['source_continuity'][0]))
  self.reject([lambda d:d['validation']['performance_applicability']['source_continuity'].pop(),extra,lambda d:d['validation']['performance_applicability']['source_continuity'][0].update(path='unexpected.kt')])
 def test_historical_current_hash_and_false_exact(self):
  self.reject([lambda d:d['validation']['performance_applicability']['source_continuity'][0].update(historical_sha256='0'*64),lambda d:d['validation']['performance_applicability']['source_continuity'][0].update(current_sha256='0'*64),lambda d:next(r for r in d['validation']['performance_applicability']['source_continuity'] if r['status']=='CHANGED').update(status='EXACT'),lambda d:next(r for r in d['validation']['performance_applicability']['source_continuity'] if r['status']=='EXACT').update(status='CHANGED')])
 def test_group_dependency_and_id_drift(self):
  self.reject([lambda d:d['validation']['performance_applicability']['groups'][0]['dependencies'].pop(),lambda d:d['validation']['performance_applicability']['groups'][0]['ids'].append('W20'),lambda d:d['validation']['performance_applicability']['groups'].pop()])
 def test_changed_groups_and_cases_cannot_pass(self):
  self.reject([lambda d:d['validation']['performance_applicability']['groups'][0].update(current_status='PASS'),lambda d:d['validation']['performance_applicability']['groups'][0].update(current_status='QUALIFIED'),lambda d:next(c for c in d['cases'] if c['id']=='B09')['performance'].update(status='PASS'),lambda d:next(c for c in d['cases'] if c['id']=='B09')['performance'].update(current_status='PASS'),lambda d:next(c for c in d['cases'] if c['id']=='B09')['performance'].pop('current_status'),lambda d:d['validation']['performance_applicability']['groups'][3].update(current_status='PASS'),lambda d:next(c for c in d['cases'] if c['id']=='T08')['performance'].update(current_status='PASS')])
 def test_lost_history_preparation_native_conflation_and_38_confusion(self):
  self.reject([lambda d:d['validation']['w20_disposition'].pop('historical_preparation'),lambda d:d['validation']['w20_disposition']['historical_preparation'].update(status='PASS'),lambda d:d['validation']['w20_disposition']['historical_preparation'].update(attempts=6),lambda d:d['validation']['w20_disposition']['historical_preparation']['scripts'].pop(),lambda d:d['validation']['w20_disposition']['bounded_withdrawal'].update(tests=38),lambda d:d['validation']['w20_disposition']['source_review'].update(meaning='tests'),lambda d:d['validation']['w20_disposition']['additional_protection'].update(status='PASS'),lambda d:d['validation']['retained_limits']['W20'].update(status='PASS')])
 def test_v2_strict_fields_reasons_refs_and_stopped_boundaries(self):
  self.reject([lambda d:d['validation']['w20_disposition']['current'].update(extra=True),lambda d:d['validation']['w20_disposition']['current'].update(reason=''),lambda d:d['validation']['w20_disposition']['historical_preparation'].update(evidence_refs=['initial']),lambda d:d['validation']['performance_applicability']['source_continuity'][0].update(evidence_refs=[]),lambda d:next(c for c in d['cases'] if c['id']=='W11').update(disposition='QUALIFIED_OPEN'),lambda d:next(c for c in d['cases'] if c['id']=='W20').update(disposition='STOPPED3')])
 def test_xml_and_native_exit_mutation_protections(self):
  b=self.data['validation']['w20_disposition']['bounded_withdrawal']
  original=(self.root/b['native_exit']).read_bytes()
  for field,value in [('native_exit_code',1),('tests',38),('xml_sha256','0'*64),('source_sha256','0'*64)]:
   with self.subTest(field=field):
    obj=json.loads(original);obj[field]=value;self.authority(b['native_exit'],obj);self.sync_inputs()
    with self.assertRaises(ValueError):self.validate()
  self.inputs[b['native_exit']]=self.put(b['native_exit'],original);self.sync_inputs()
  xml=(self.root/b['xml']).read_bytes().replace(b'tests="6"',b'tests="38"')
  self.inputs[b['xml']]=self.put(b['xml'],xml);self.sync_inputs()
  with self.assertRaises(ValueError):self.validate()
 def test_literal_performance_receipt_and_table_pins_preserved(self):
  self.reject([lambda d:d['validation']['performance_groups'][0].update(qualification='invented'),lambda d:d['validation'].update(performance_part2_correction='invented'),lambda d:d['validation']['performance_applicability']['reviewed_table'].update(sha256='0'*64)])
  path=matrix.V2_LEAF+'reviewed-performance-table.json';obj=json.loads((self.root/path).read_bytes());obj['groups'][0]['ids'].append('W20');self.authority(path,obj);self.sync_inputs();self.data['validation']['performance_applicability']['reviewed_table']=self.inputs[path]
  with self.assertRaisesRegex(ValueError,'table drift'):self.validate()
 def test_v2_render_check_is_deterministic_and_write_free(self):
  text=matrix.render(self.data)
  self.assertEqual(text,matrix.render(copy.deepcopy(self.data)))
  for literal in ('38 source artifacts','six GREEN XML tests','Additional protection: UNVERIFIED','B09: performance HISTORICAL; current NOT_RUN','three historical STOPPED3 preparation failures'):
   self.assertIn(literal,text)
  self.assertNotIn('A04, W11 and W20 remain STOPPED3.',text)
  self.put(matrix.JSON_PATH,json.dumps(self.data).encode());self.put(matrix.MD_PATH,text.encode())
  with patch.object(matrix,'ROOT',self.root),patch.object(SCAN,'enumerate_production_paths',return_value=self.paths),patch.object(Path,'write_bytes',side_effect=AssertionError('write')),patch.object(Path,'write_text',side_effect=AssertionError('write')):
   self.assertEqual(matrix.main(['--check']),0)
 def test_v1_renderer_matches_exact_baseline(self):
  spec=importlib.util.spec_from_loader('baseline',loader=None);baseline=importlib.util.module_from_spec(spec)
  baseline.__file__=str(ROOT/'scripts/agent/math_case_matrix.py')
  exec(compile((ROOT/(matrix.V2_LEAF+'math_case_matrix.py.baseline.snapshot')).read_bytes(),'baseline','exec'),baseline.__dict__)
  data=copy.deepcopy(self.data);data['schema_version']=1
  self.assertEqual(matrix.render(data),baseline.render(data))
 def test_unchanged_group_not_run_retains_actual_status_roundtrip(self):
  case=next(c for c in self.data['cases'] if c['id']=='T08')
  for status in ('QUALIFIED','UNVERIFIED'):
   with self.subTest(status=status):
    case['performance'].update(status=status,current_status='NOT_RUN')
    self.assertEqual(self.validate()['cases'],len(self.data['cases']))
    text=matrix.render(self.data)
    self.assertIn('T08: performance '+status+'; current NOT_RUN.',text)
    self.assertNotIn('T08: performance HISTORICAL; current NOT_RUN.',text)
    self.put(matrix.JSON_PATH,json.dumps(self.data).encode());self.put(matrix.MD_PATH,text.encode())
    with patch.object(matrix,'ROOT',self.root),patch.object(SCAN,'enumerate_production_paths',return_value=self.paths),patch.object(Path,'write_bytes',side_effect=AssertionError('write')),patch.object(Path,'write_text',side_effect=AssertionError('write')),contextlib.redirect_stdout(io.StringIO()):
     self.assertEqual(matrix.main(['--check']),0)
 def test_real_recorded_receipts_and_current_sources_full_validation(self):
  # Only discovery/inventory/routing are a temporary test harness. Copy every
  # W20/performance authority byte-for-byte; exercise the real full validator.
  policy=self.data['validation'];withdrawal=policy['w20_disposition']['bounded_withdrawal']
  sourcepath=matrix.W20_BASE+'w20-proposed-turret.kt.snapshot'
  testpath='app/src/test/java/com/eli/ballisticspec/ui/sniper/TurretCapacityWithdrawalTest.kt'
  perfpath=matrix.W20_BASE+'final-reconciliation-recovery-v1/performance-recovered-record.json'
  realpaths=[*matrix.W20_PREPARATIONS,matrix.W20_REPORT,withdrawal['packet'],withdrawal['xml'],withdrawal['native_exit'],sourcepath,testpath,perfpath,matrix.V2_LEAF+'reviewed-performance-table.json']
  for path in realpaths:
   raw=(ROOT/path).read_bytes();self.inputs[path]=self.put(path,raw)
   self.assertEqual((self.root/path).read_bytes(),raw)
  for unused in ('performance.json','withdrawal-source.snapshot','withdrawal-test.snapshot'):self.inputs.pop(unused)
  withdrawal.update(tested_source=self.inputs[sourcepath],frozen_test=self.inputs[testpath])
  performance=json.loads((self.root/perfpath).read_bytes())
  policy.update(performance_record=perfpath,performance_groups=copy.deepcopy(performance['sixGroups']),performance_part2_correction=performance['authoritativeCorrection'])
  sources=[];routes=copy.deepcopy(self.data['routes']);rows=[]
  for route in routes:
   path=route['path'];raw=(ROOT/path).read_bytes();pin=self.put(path,raw);sources.append(pin)
   self.assertEqual((self.root/path).read_bytes(),raw)
   anchor=next(line for line in raw.decode('utf-8').splitlines() if line.strip())
   route.update(reviewed_source_sha256=pin['sha256'],anchors=[anchor],reason='Temporary full-validator integration harness; no production mapping approval')
   rows.append({'path':path,'decision':'APPROVE','source_sha256':pin['sha256'],'whole_file_branches_reviewed':True,'ids':route['ids'],'anchors':[anchor],'reason':route['reason']})
  self.authority('proof.json',{'rows':rows})
  for route in routes:route['mapping_review']['sha256']=self.inputs['proof.json']['sha256']
  self.authority('docs/audits/math/source-scan-routing.json',{'schema_version':1,'routes':routes})
  self.data.update(sources=sources,routes=routes)
  applicability=policy['performance_applicability'];applicability['reviewed_table']=self.inputs[matrix.V2_LEAF+'reviewed-performance-table.json']
  historical=performance['part1']['current_source_sha256'];current={s['path']:s['sha256'] for s in sources}
  for row in applicability['source_continuity']:
   path=row['path'];row.update(historical_sha256=historical[path].lower(),current_sha256=current[path],status='EXACT' if historical[path].lower()==current[path] else 'CHANGED',evidence_refs=[self.key(perfpath)])
  changed={r['path'] for r in applicability['source_continuity'] if r['status']=='CHANGED'}
  for group in applicability['groups']:
   affected=bool(set(group['dependencies'])&changed)
   group.update(current_status='NOT_RUN' if affected else 'QUALIFIED',evidence_refs=[self.key(perfpath)])
   for case in self.data['cases']:
    if case['id'] in group['ids']:case['performance'].update(status='HISTORICAL' if affected else 'QUALIFIED',current_status='NOT_RUN' if affected else 'QUALIFIED')
  self.sync_inputs()
  result=self.validate()
  self.assertEqual(result['sources'],12)
  self.assertEqual(set(historical),set(current))
  self.assertEqual(policy['performance_groups'],performance['sixGroups'])
  self.assertEqual(policy['performance_part2_correction'],performance['authoritativeCorrection'])
  self.assertEqual(withdrawal['tested_source']['sha256'],json.loads((ROOT/withdrawal['packet']).read_bytes())['source_sha256'].lower())
  self.assertNotIn(sourcepath,current)
  # Current sources evolve; historical performance applies only to unchanged dependencies.
  for group in applicability['groups']:
   unchanged=all(historical[path].lower()==current[path] for path in group['dependencies'])
   self.assertEqual(group['current_status'],'QUALIFIED' if unchanged else 'NOT_RUN',group['group'])
  text=matrix.render(self.data);self.put(matrix.JSON_PATH,json.dumps(self.data).encode());self.put(matrix.MD_PATH,text.encode())
  with patch.object(matrix,'ROOT',self.root),patch.object(SCAN,'enumerate_production_paths',return_value=self.paths),patch.object(Path,'write_bytes',side_effect=AssertionError('write')),patch.object(Path,'write_text',side_effect=AssertionError('write')),contextlib.redirect_stdout(io.StringIO()):
   self.assertEqual(matrix.main(['--check']),0)

if __name__=='__main__':unittest.main(verbosity=2)
