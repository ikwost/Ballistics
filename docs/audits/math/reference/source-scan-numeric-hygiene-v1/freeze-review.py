from pathlib import Path
import hashlib,json,subprocess,difflib
R=Path.cwd();D=R/'docs/audits/math/reference/source-scan-numeric-hygiene-v1'
def h(b):return hashlib.sha256(b).hexdigest()
def put(n,b):
 with (D/n).open('xb') as f:f.write(b)
def js(n,x):put(n,(json.dumps(x,indent=2,sort_keys=True)+'\n').encode())
def git(*a):return subprocess.run(['git','--no-optional-locks',*a],check=True,stdout=subprocess.PIPE,stderr=subprocess.PIPE).stdout
base=json.loads((D/'baseline.json').read_text())['files']
owned=['docs/audits/math/build_source_scan.py','scripts/agent/test_math_source_scan.py','docs/audits/math/report.md','docs/audits/math/evidence.md']
changed=[]
for p,pin in base.items():
 if p in owned:continue
 f=R/p
 actual={'sha256':h(f.read_bytes()),'bytes':f.stat().st_size} if f.is_file() else {'absent':True}
 if actual!=pin:changed.append(p)
newpaths=sorted(set(x.decode() for x in git('ls-files','--others','--exclude-standard','-z').split(b'\0') if x)-set(base))
unexpected=[p for p in newpaths if not p.startswith('docs/audits/math/reference/source-scan-numeric-hygiene-v1/')]
checks={'nonowned_mismatches':changed,'unexpected_new_paths':unexpected,'head_equal':git('rev-parse','HEAD')==(D/'head.snapshot').read_bytes(),'stage_equal':git('ls-files','--stage','-z')==(D/'stage.snapshot').read_bytes(),'index_equal':(R/'.git/index').read_bytes()==(D/'index.snapshot').read_bytes(),'frozen_tests_equal':(R/owned[1]).read_bytes()==(D/'frozen-regression-tests.py.snapshot').read_bytes()}
old=(D/'before-00-build_source_scan.py.snapshot').read_bytes();new=(R/owned[0]).read_bytes()
fragment='\\s[+*/%\u00e2\u02c6\u2019-]\\s'.encode('utf8');replacement=b'\\s[+*/%\\u2212-]\\s'
checks['scanner_exact_single_fragment_change']=old.count(fragment)==1 and old.replace(fragment,replacement)==new
for idx,p in [(2,owned[2]),(3,owned[3])]:checks[Path(p).name+'_prefix_preserved']=(R/p).read_bytes().startswith((D/f'before-{idx:02d}-{Path(p).name}.snapshot').read_bytes())
checks['shared_index_equal']=not json.loads((D/'baseline.json').read_text())['shared_index'] or (R/json.loads((D/'baseline.json').read_text())['shared_index']).read_bytes()==(D/'shared-index.snapshot').read_bytes()
assert not changed and not unexpected and all(v is True for k,v in checks.items() if not isinstance(v,list)),checks
js('preservation.json',checks)
parts=[]
for i,p in enumerate(owned):
 snapshot=D/(f'before-{i:02d}-{Path(p).name}.snapshot' if i<2 else f'before-{i:02d}-{Path(p).name}.snapshot')
 parts.extend(difflib.unified_diff(snapshot.read_text(encoding='utf8').splitlines(True),(R/p).read_text(encoding='utf8').splitlines(True),fromfile='before/'+p,tofile='after/'+p))
put('owned.diff',''.join(parts).encode())
for n in ('helper','docs','okf'):
 raw=(D/(n+'-gate.log')).read_bytes()
 put(n+'-gate.utf8.log',raw.decode('utf16').encode('utf8'))
put('final-status.snapshot',git('status','--porcelain=v1','-z','--untracked-files=all'))
gates={n:json.loads((D/(n+'-outcome.json')).read_text())['native_exit_code'] for n in ('red','green','helper','docs','okf')}
js('gate-outcomes.json',gates)
artifacts={p.name:{'sha256':h(p.read_bytes()),'bytes':p.stat().st_size} for p in sorted(D.iterdir()) if p.is_file()}
js('review-packet.json',{'scope':'numeric signature hygiene; independent HIGH review pending; no publication','baseline_files':len(base),'owned_files':{p:{'before':base[p],'after':{'sha256':h((R/p).read_bytes()),'bytes':(R/p).stat().st_size}} for p in owned},'native_exit_codes':gates,'tests':{'count':41,'red_expected_failures':6,'green_failures':0,'frozen_oracles_unchanged':True},'preservation':checks,'artifacts':artifacts,'live_pair':'unchanged; authorized tool/artifact/status changes expire freshness; replacement requires independent review and explicit publication handoff','limits':['metadata signature only','physical resources remain independent REVIEW','no universal math coverage or science approval','no app/Gradle/device/ARTEMIS/install/commit/reset','optimistic one-writer preflight, not atomic compare-and-swap'],'chronology_note':'PowerShell native red/green and gate redirects produced UTF-16 raw logs; those bytes preserved and separate UTF-8 companions created, no result rewritten.'})
print(json.dumps({'preservation':'PASS','gates':gates,'owned':owned,'artifacts':len(artifacts)}))