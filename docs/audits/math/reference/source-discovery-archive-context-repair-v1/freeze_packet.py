"""Freeze final evidence only after the prescribed documentation capture."""
from pathlib import Path
import ast, datetime, difflib, hashlib, json
HERE=Path(__file__).resolve().parent; ROOT=HERE.parents[4]
def read(p): return json.loads(p.read_bytes())
def pin(p):
    b=p.read_bytes();return {'path':p.relative_to(ROOT).as_posix(),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def write(n,d): (HERE/n).write_bytes((json.dumps(d,ensure_ascii=False,indent=2,sort_keys=True)+'\n').encode('utf-8'))
baseline=read(HERE/'baseline.json')
for rec in baseline['protected']: assert pin(ROOT/rec['path'])==rec,rec['path']
tests=ROOT/'scripts/agent/test_math_source_scan.py'
assert tests.read_bytes()==(HERE/'independent-tests.preimplementation.snapshot').read_bytes()
old=ast.parse((HERE/'test_math_source_scan.py.original.snapshot').read_bytes()); new=ast.parse(tests.read_bytes())
oldtests={n.name:ast.dump(n,include_attributes=False) for n in ast.walk(old) if isinstance(n,ast.FunctionDef) and n.name.startswith('test_')}
newtests={n.name:ast.dump(n,include_attributes=False) for n in ast.walk(new) if isinstance(n,ast.FunctionDef) and n.name.startswith('test_')}
assert len(oldtests)==41 and len(newtests)==47
assert all(newtests[n]==body for n,body in oldtests.items())
red=read(HERE/'baseline-red.json'); green=read(HERE/'scanner-green.json'); docs=read(HERE/'docs-gate.json')
assert red['exitCode']==1 and green['exitCode']==0 and docs['exitCode']==1
assert 'FAILED (failures=48)' in (HERE/'baseline-red.stderr.log').read_text(encoding='utf-8')
assert 'Ran 47 tests' in (HERE/'scanner-green.stderr.log').read_text(encoding='utf-8')
for path in ('docs/audits/math/build_source_scan.py','scripts/agent/test_math_source_scan.py'):
    before=(HERE/(Path(path).name+'.original.snapshot')).read_text(encoding='utf-8').splitlines(keepends=True)
    after=(ROOT/path).read_text(encoding='utf-8').splitlines(keepends=True)
    (HERE/(Path(path).name+'.task.diff')).write_bytes(''.join(difflib.unified_diff(before,after,fromfile='before/'+path,tofile='after/'+path)).encode('utf-8'))
write('gate-outcomes.json',{'baselineRED':red,'scannerGREEN':green,'documentation':docs,'assertionChronology':'Two named tests on unchanged implementation:48 genuine assertion failures, no setup errors; same frozen fixtures then47 full scanner tests PASS.','priorRegressionBodies':'41 unchanged AST; all47 fixture methods preimplementation frozen','generalHelperGate':{'status':'NOT_RUN','reason':'Parent explicitly deferred unchanged573 helper gate to final combined verification after remaining Python tooling changes.'},'nativeApplicationTests':'NOT_RUN by scope','benchmarks':'NOT_RUN by scope','currentPairPublication':'NOT_RUN; pair byte-identical baseline','repairAttempts':1})
for p in HERE.iterdir():
    if p.is_file() and p.suffix in ('.json','.md','.py','.log'):
        b=p.read_bytes(); b.decode('utf-8',errors='strict');assert not b.startswith(b'\xef\xbb\xbf')
write('review-manifest.json',{'schemaVersion':1,'frozenUtc':datetime.datetime.now(datetime.timezone.utc).isoformat(),'scope':'Exact eight archival-context production classification repair; HIGH review pending','sources':[pin(ROOT/r) for r in ('docs/audits/math/build_source_scan.py','scripts/agent/test_math_source_scan.py')],'ordinaryReferenceIndex':pin(HERE.parent/'index.md'),'artifacts':[pin(p) for p in sorted(HERE.iterdir()) if p.is_file() and p.name!='review-manifest.json']})
manifest=read(HERE/'review-manifest.json')
for rec in manifest['sources']+manifest['artifacts']: assert pin(ROOT/rec['path'])==rec
print(json.dumps({'status':'PASS','protected':len(baseline['protected']),'artifacts':len(manifest['artifacts']),'manifest':pin(HERE/'review-manifest.json'),'sources':manifest['sources']}))
