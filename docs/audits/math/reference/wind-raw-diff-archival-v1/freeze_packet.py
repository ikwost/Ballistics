import pathlib,json,hashlib,zipfile,datetime
r=pathlib.Path.cwd();p=r/'docs/audits/math/reference/wind-raw-diff-archival-v1'
def pin(path):
 b=(r/path).read_bytes();return dict(path=path,bytes=len(b),sha256=hashlib.sha256(b).hexdigest().upper())
def write(n,o): (p/n).write_text(json.dumps(o,indent=2)+'\n',encoding='utf-8')
# This finalizer runs only after all final-revision gates have completed.
gates=json.loads((p/'gate-outcomes.json').read_bytes())
for name,code in {'focused-final':0,'full-helper-final':0,'docs-final':1,'indexes-standalone':0}.items():
 rows=[x for x in gates if x['name']==name];assert len(rows)==1 and rows[0]['exit']==code, name+' must match its recorded actual outcome'
docrow=next(x for x in gates if x['name']=='docs-final');doctext=(r/docrow['stdout']['path']).read_text(encoding='utf-8');assert 'FAIL:' not in doctext and 'OKF project: 108 concepts, 2 failures' in doctext
assert doctext.count('project requires sources')==2
metadata=json.loads((p/'next-metadata-handoff.json').read_bytes())
for finding in metadata['findings']:
 for key in ['current','original_container','original_sidecar']: assert pin(finding[key]['path'])==finding[key]
 assert finding['current']==finding['original_record'] and finding['original_record_count']==55
write('gate-summary.json',dict(focused='PASS70 exit0',full_helpers='PASS576 exit0',ordinary_docs='PASS; original46 wind errors resolved',embedded_okf_project='FAIL2 exit1; original frozen Gaussian reports missing sources',embedded_indexes='NOT_RUN; wrapper stopped at project failure',standalone_indexes='PASS exit0',strings='NOT_RUN; no resource changes',native_math_ui='NOT_RUN; scope',next_metadata='AUTHORIZED separate repair pending fresh HIGH plan; next-metadata-handoff.json'))
for gate in gates:
 for key in ['stdout','stderr']:
  if key in gate: assert pin(gate[key]['path'])==gate[key]
obs=json.loads((p/'publication-observations.json').read_bytes())
for rec in obs['authored_sources']: assert pin(rec['path'])==rec, 'Final source changed after gates: '+rec['path']
z=zipfile.ZipFile(p/'authored-files.zip')
assert z.namelist()==[x['path'] for x in obs['authored_sources']]
for rec in obs['authored_sources']:
 b=z.read(rec['path']);assert len(b)==rec['bytes'] and hashlib.sha256(b).hexdigest().upper()==rec['sha256']
base=json.loads((p/'baseline-pins.json').read_bytes());changes=[dict(before=x,after=pin(x['path'])) for x in base if pin(x['path'])!=x]
for archive_name, record in [('navigation-before.zip',next(x for x in base if x['path']=='docs/audits/math/reference/index.md')),('navigation-after.zip',obs['navigation'])]:
 navzip=zipfile.ZipFile(p/archive_name);assert navzip.namelist()==[record['path']];b=navzip.read(record['path']);assert len(b)==record['bytes'] and hashlib.sha256(b).hexdigest().upper()==record['sha256']
expected={'scripts/agent/common.ps1','scripts/agent/documentation.psd1','scripts/agent/verify_docs.ps1','scripts/agent/test_agent_tools.ps1','docs/agent-workflows.md','docs/audits/math/reference/index.md','docs/audits/math/reference/s2-wind-execution-v1/attempt2-baseline-worktree.diff.txt','docs/audits/math/reference/s2-wind-execution-v1/baseline-worktree.diff.txt'}
assert {x['before']['path'] for x in changes}==expected
write('preservation.json',dict(baseline_count=len(base),unchanged=len(base)-len(changes),explicit_task_changes=changes,unexpected_changes=[],final_source_archive_verified=True,scope='All hashes are final-publication observations; frozen internal archive evidence retains exact source versions.'))
old='docs/audits/math/reference/source-context-resolution-v1';aliases=json.loads((p/'historical-source-context-aliases.json').read_bytes())
assert aliases['original_records']==68 and len(aliases['aliases'])==6 and len(aliases['unchanged_live_records'])==62
for a in aliases['aliases']:
 assert pin(a['source_container']['path'])==a['source_container'] and pin(a['archive']['path'])==a['archive'];b=zipfile.ZipFile(r/a['archive']['path']).read(a['entry']);assert len(b)==a['historical_record']['bytes'] and hashlib.sha256(b).hexdigest().upper()==a['historical_record']['sha256']
for rec in aliases['unchanged_live_records']:assert pin(rec['path'])==rec
prior=json.loads((p/'prior-wind-navigation-aliases.json').read_bytes())
for a in prior['aliases']:
 assert pin(a['source_manifest']['path'])==a['source_manifest'] and pin(a['archive']['path'])==a['archive'];b=zipfile.ZipFile(r/a['archive']['path']).read(a['entry']);assert len(b)==a['historical_record']['bytes'] and hashlib.sha256(b).hexdigest().upper()==a['historical_record']['sha256']
m=json.loads((p/'raw-diff-manifest.json').read_bytes());assert pin(m['sourceContainer']['path'])==m['sourceContainer'] and pin(m['sourceSidecar']['path'])==m['sourceSidecar'] and pin(m['archive']['path'])==m['archive']
z=zipfile.ZipFile(r/m['archive']['path']);assert z.namelist()==[v['entry'] for v in m['views']]
for v in m['views']:
 assert pin(v['view']['path'])==v['view'];b=z.read(v['entry']);assert len(b)==v['raw']['bytes'] and hashlib.sha256(b).hexdigest().upper()==v['raw']['sha256']
write('final-verification.json',dict(scope='Checks completed before manifest freeze',preservation='PASS909 unchanged plus8 explicit task changes',source_context='PASS6 exact historical ZIP aliases plus62 unchanged live',prior_wind_navigation='PASS2 exact existing ZIP aliases',raw_archive='PASS2 full byte streams matching exact original wind entries',final_authored_archive='PASS all6 exact final source versions',final_gates='Focused70/helper576/ordinary docs PASS; embedded OKF project FAIL2 (preexisting Gaussian sources omissions); embedded indexes NOT_RUN; standalone indexes PASS; gate-summary.json and gate-outcomes.json hold actual results',native_math_ui='NOT_RUN; scope',strings='NOT_RUN; no resource changes',review='PENDING fresh independent HIGH'))
h=json.loads((p/'restart-handoff.json').read_bytes());h['historical_in_progress_observation']=json.loads(json.dumps({key:h[key] for key in ['status','updated_utc','phase','completed','pending','intermediate_helper']}));h['completed']=['Final focused70 PASS','Final full helper576 PASS (embedded resolver43/source-context83/raw-diff70)','Ordinary documentation PASS; embedded OKF project FAIL2 from unchanged Gaussian sources omissions; embedded indexes NOT_RUN; standalone indexes PASS','Final source/raw/archive/view/container/sidecar/alias/navigation/preservation checks PASS','New internal-only review manifest and sidecar frozen last'];h['status']='IMPLEMENTATION_COMPLETE_PENDING_HIGH';h['phase']='Bounded correction complete: focused/helper/ordinary docs PASS; OKF project baseline FAIL2; standalone indexes PASS; internal manifest frozen last; fresh HIGH pending';h['updated_utc']=datetime.datetime.now(datetime.timezone.utc).isoformat();h['pending']=['Fresh independent HIGH archive review','Fresh HIGH plan and separate authorized Gaussian sources-metadata correction; next-metadata-handoff.json'];h['intermediate_helper']['status']='Closed; intermediate result explicitly not final validation';write('restart-handoff.json',h)
# Last publication mutation is the review manifest and its digest sidecar.
records=[pin(q.relative_to(r).as_posix()) for q in sorted(p.rglob('*')) if q.is_file() and q.name not in {'review-manifest.json','review-manifest.sha256'}]
write('review-manifest.json',dict(schema='ballisticspec.wind-raw-diff-archival.v1',status='SCOPED_PASS_OKF_BASELINE_FAIL2_PENDING_HIGH',scope='Internal frozen evidence; global navigation/checklist and live source hashes are publication-time observations only',records=records))
manifest=pin((p/'review-manifest.json').relative_to(r).as_posix());(p/'review-manifest.sha256').write_bytes((manifest['sha256']+'  review-manifest.json\n').encode('ascii'))
for rec in records: assert pin(rec['path'])==rec
assert (p/'review-manifest.sha256').read_bytes()==(manifest['sha256']+'  review-manifest.json\n').encode('ascii')
print(json.dumps(dict(status='FROZEN_PENDING_HIGH',manifest=manifest,records=len(records))))
