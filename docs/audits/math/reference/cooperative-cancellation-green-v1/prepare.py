"""Task-owned source self-review, exact patch, fixed whitelist and non-native named plans."""
import difflib,hashlib,json,re,subprocess,zipfile
from pathlib import Path

ROOT=Path.cwd();LEAF=Path(__file__).resolve().parent
DOMAIN='core/domain/src/main/java/com/eli/ballisticspec/domain/'
files=[DOMAIN+n for n in ['util/SniperBallisticsSolver.kt','util/VectorBallisticsEngine.kt','util/MonteCarloWezSimulator.kt',
                         'usecase/CalculateSniperSolutionUseCase.kt','usecase/SimulateWezHitProbabilityUseCase.kt','usecase/ValidateTrajectoryTruingUseCase.kt']]
def sha(b):return hashlib.sha256(b).hexdigest().upper()
def pin(p):
    b=p.read_bytes();return dict(path=p.relative_to(ROOT).as_posix(),bytes=len(b),sha256=sha(b))
def save(n,d):
    with (LEAF/n).open('x',encoding='utf-8',newline='\n') as f:json.dump(d,f,indent=2);f.write('\n')
with zipfile.ZipFile(LEAF/'original-six-production.zip') as z:old={n:z.read(n) for n in files}
new={n:(ROOT/n).read_bytes() for n in files}
patch=''.join(''.join(difflib.unified_diff(old[n].decode().splitlines(keepends=True),new[n].decode().splitlines(keepends=True),
                                         fromfile='baseline/'+n,tofile='current/'+n)) for n in files)
with (LEAF/'production-only.patch').open('x',encoding='utf-8',newline='') as f:f.write(patch)
regions={
    'stepRk4':('util/VectorBallisticsEngine.kt','    fun stepRk4(', '    /**\n     * Solves the rifle'),
    'dormantPrivateSniperZero':('util/SniperBallisticsSolver.kt','    private fun solveBoreAngle(',None),
    'withdrawnDistanceCurveAndValidators':('util/MonteCarloWezSimulator.kt','    fun calculateDistanceCurve(',None),
}
region_results={}
for name,(file,start,end) in regions.items():
    n=DOMAIN+file;a=old[n].decode();b=new[n].decode()
    a=a[a.index(start):];b=b[b.index(start):]
    if end:a=a[:a.index(end)];b=b[:b.index(end)]
    assert a==b,name
    region_results[name]=dict(byte_identical=True,bytes=len(a.encode()),sha256=sha(a.encode()))

# Extract brace-balanced function bodies. Tokens retain strings/numbers/operators and omit comments.
lex=re.compile(r'//[^\n]*|/\*.*?\*/|"(?:\\.|[^"\\])*"|\w+|[^\s]',re.S)
def tokens(s):return [m.group() for m in lex.finditer(s) if not m.group().startswith(('//','/*'))]
def body(s,name):
    p=s.index('fun '+name+'(');tail=s[p:];t=tokens(tail);start=t.index('{');depth=0;out=[]
    for token in t[start:]:
        if token=='{':depth+=1
        if token=='}':depth-=1
        out.append(token)
        if depth==0:return out
    raise AssertionError(name)
def normalized(t):
    s=' '.join(t)
    s=s.replace('checkActive ( )','')
    s=re.sub(r',\s*checkActive\s*=\s*checkActive','',s)
    s=s.replace('solveBoreVectorAtDryZeroAtmosphereCancellable','solveBoreVectorAtDryZeroAtmosphere')
    # Explicit braces around existing single-line return branches are the only control-layout change.
    return [x for x in s.split() if x not in ['{','}']]
comparisons={}
for file,prior,current in [('util/SniperBallisticsSolver.kt','solve','solveCancellable'),
                           ('util/MonteCarloWezSimulator.kt','simulate','simulateCancellable'),
                           ('util/VectorBallisticsEngine.kt','solveBoreVector','solveBoreVectorCancellable'),
                           ('util/VectorBallisticsEngine.kt','solveBoreVectorAtDryZeroAtmosphere','solveBoreVectorAtDryZeroAtmosphereCancellable'),
                           ('util/VectorBallisticsEngine.kt','solveBoreElevationSimple','solveBoreElevationSimple'),
                           ('util/VectorBallisticsEngine.kt','solveBoreVectorComplex','solveBoreVectorComplex')]:
    a=normalized(body(old[DOMAIN+file].decode(),prior));b=normalized(body(new[DOMAIN+file].decode(),current))
    assert a==b,(file,prior,list(difflib.unified_diff(a,b))[:30])
    comparisons[file+':'+prior]=dict(callback_stripped_tokens_equal=True,token_count=len(a))

# Preserve exact original parameter/default text for synchronous compatibility entries.
headers={}
for file,fn in [('util/SniperBallisticsSolver.kt','solve'),('util/MonteCarloWezSimulator.kt','simulate'),
                ('util/VectorBallisticsEngine.kt','solveBoreVector'),('util/VectorBallisticsEngine.kt','solveBoreVectorAtDryZeroAtmosphere')]:
    marker='fun '+fn+'(';a=old[DOMAIN+file].decode().split(marker,1)[1].split('):',1)[0]
    b=new[DOMAIN+file].decode().split(marker,1)[1].split('):',1)[0]
    assert a==b
    headers[file+':'+fn]=dict(parameter_and_default_text_identical=True,sha256=sha(a.encode()))

classes=['SniperCooperativeCancellationTest','WezCooperativeCancellationTest','SniperBallisticsSolverTest',
         'SniperIntegrationBoundaryTest','SniperPointMassReferenceTest','SniperZeroAtmosphereReferenceTest',
         'SniperWindAcceptanceTest','VectorBallisticsReferenceTest','VectorZeroBoundaryTest','VectorZeroLivenessTest',
         'MonteCarloWezSimulatorTest','WezGaussianAcceptanceTest','WezTargetBoundaryTest','WezSummaryMechanicalSnapshotTest',
         'WezMomentsReferenceTest','WezEllipseWiringTest','WezDistanceCurveWithdrawalTest','ValidateTrajectoryTruingUseCaseTest',
         'ValidateTrajectoryTruingBoundaryTest','SniperProfileTwistHandoffTest','SniperAsyncPublicationTest','SniperViewModelTest']
whitelist={}
for c in classes:
    found=[p for base in ['core/domain/src/test','feature/sniper/impl/src/test'] for p in (ROOT/base).rglob(c+'.kt')]
    assert len(found)==1,(c,found)
    p=found[0];package=re.search(r'^package\s+([\w.]+)',p.read_text(encoding='utf-8'),re.M).group(1)
    module_path='core/domain' if p.is_relative_to(ROOT/'core/domain') else 'feature/sniper/impl'
    whitelist[c]=dict(module=':'+module_path.replace('/',':'),module_path=module_path,**{'class':package+'.'+c},source=pin(p),
                      phase='GREEN_PAIR_FIRST' if c in classes[:2] else 'AFTER_PAIR_PASS_ONLY')
save('native-whitelist.json',whitelist)
plans=[]
for c in classes[:2]:
    config=whitelist[c]
    cmd=[r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe','-NoProfile','-ExecutionPolicy','Bypass','-Command',
         '& ./scripts/agent/run_test.ps1 -Plan -Module '+config['module']+' -Class '+config['class']+' -q']
    p=subprocess.run(cmd,cwd=ROOT,capture_output=True)
    for channel,data in [('stdout',p.stdout),('stderr',p.stderr)]:
        with (LEAF/(c+'-plan-'+channel+'.txt')).open('xb') as f:f.write(data)
    assert p.returncode==0
    plans.append(dict(selector=c,command=cmd,exit=p.returncode,route=json.loads(p.stdout)))
save('self-review.json',dict(production_before=[dict(path=n,bytes=len(old[n]),sha256=sha(old[n])) for n in files],
    production_after=[pin(ROOT/n) for n in files],patch=pin(LEAF/'production-only.patch'),exact_regions=region_results,
    callback_stripped_body_comparisons=comparisons,comparison_limit='Ignores braces introduced around existing single-line returns; exact diff remains authoritative; not a formal semantic proof',
    exact_public_parameter_text=headers,plans=plans,native='NOT_RUN; parent launcher required',
    performance='NOT_RUN',scientific_accuracy='NOT_ASSESSED; cancellation control only',
    review='Captured checker is propagated unchanged; no checker allocations inside integration/sample loops; one buffer per zero solve; public sync no-op callbacks',
    protection_whitelist_count=len(whitelist)-2))
print(json.dumps(dict(production=[pin(ROOT/n) for n in files],exact_regions=region_results,compatibility_plans=plans,whitelist=len(whitelist))))
