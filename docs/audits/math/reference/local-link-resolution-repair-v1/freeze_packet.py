"""Freeze bounded local-link repair after captured targeted/docs outcomes."""
from pathlib import Path
import datetime, difflib, hashlib, json, re
HERE=Path(__file__).resolve().parent;ROOT=HERE.parents[4]
def read(p): return json.loads(p.read_bytes())
def pin(p):
    b=p.read_bytes();return {'path':p.relative_to(ROOT).as_posix(),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def write(n,d): (HERE/n).write_bytes((json.dumps(d,ensure_ascii=False,indent=2,sort_keys=True)+'\n').encode('utf-8'))
baseline=read(HERE/'baseline.json')
for rec in baseline['protected']:assert pin(ROOT/rec['path'])==rec,rec['path']
tests=ROOT/'scripts/agent/test_document_targets.ps1'
assert tests.read_bytes()==(HERE/'targeted-tests.preimplementation.snapshot').read_bytes()
original=(HERE/'common.ps1.original.snapshot').read_text(encoding='utf-8');current=(ROOT/'scripts/agent/common.ps1').read_text(encoding='utf-8')
def functions(text):
    starts=list(re.finditer(r'(?m)^function (\S+)\(',text));return {m.group(1):text[m.start():starts[i+1].start() if i+1<len(starts) else len(text)] for i,m in enumerate(starts)}
before=functions(original);after=functions(current)
assert before.keys()==after.keys()
assert [n for n in before if before[n]!=after[n]]==['Test-DocumentTarget']
assert current.replace(after['Test-DocumentTarget'],before['Test-DocumentTarget'],1)==original
oldtests=(HERE/'test_agent_tools.ps1.original.snapshot').read_text(encoding='utf-8');newtests=(ROOT/'scripts/agent/test_agent_tools.ps1').read_text(encoding='utf-8')
addition="    & (Join-Path $PSScriptRoot 'test_document_targets.ps1')\n    Assert-AgentCheck ($LASTEXITCODE -eq 0) 'Independent local-link resolver regressions pass'\n"
assert newtests.replace(addition,'',1)==oldtests
for filename,old,new in [('common.ps1',original,current),('test_agent_tools.ps1',oldtests,newtests)]:
    (HERE/(filename+'.task.diff')).write_bytes(''.join(difflib.unified_diff(old.splitlines(keepends=True),new.splitlines(keepends=True),fromfile='before/'+filename,tofile='after/'+filename)).encode('utf-8'))
red=read(HERE/'baseline-red.json');green=read(HERE/'targeted-green.json');docs=read(HERE/'docs-gate.json')
assert red['exitCode']==1 and green['exitCode']==docs['exitCode']==0
assert not any(x['terminatingException'] for x in [red,green,docs])
redlog=(HERE/'baseline-red.combined.log').read_text(encoding='utf-8');greenlog=(HERE/'targeted-green.combined.log').read_text(encoding='utf-8')
assert '25 failures across 45 resolver assertions' in redlog and 'Unexpected fixture setup' not in redlog
assert 'PASS: 43 resolver assertions' in greenlog
write('preservation.json',{'status':'PASS','protected':baseline['protected'],'protectedCount':len(baseline['protected']),'onlyCommonFunctionChanged':'Test-DocumentTarget','priorOtherFunctions':'Byte-equivalent after newline normalization; all unchanged','generalSuiteChange':'Only two-line invocation/assertion added; all previous suite bytes equivalent after newline normalization','targetedFixture':'Exact byte-identical preimplementation freeze','scannerRoutingCurrentPairFrozenPackets':'Unchanged','scannerApprovalTransport':'Literal direct prior HIGH receipt, recorded in new packet only; no new approval'})
write('gate-outcomes.json',{'baselineRED':red,'targetedGREEN':green,'documentation':docs,'targetedAssertions':43,'REDAssertionExecutions':45,'REDFailures':25,'chronology':'RED includes two additional catch-path assertions for thrown MD/TXT enumeration; fixed original test source is byte-identical in GREEN.','OKF':'Executed by verify_docs nested verify_okf; see docs combined capture.','generalHelperGate':{'status':'NOT_RUN','reason':'Parent explicitly deferred full helper suite until final combined matrix tooling verification.'},'applicationNativeTests':'NOT_RUN by scope','benchmarks':'NOT_RUN by scope','deviceChecks':'NOT_RUN by scope','currentPairPublication':'NOT_RUN; existing pair preserved','repairAttempts':1})
for p in HERE.iterdir():
    if p.is_file() and p.suffix in ('.json','.ps1','.py','.md','.log'):
        b=p.read_bytes();b.decode('utf-8',errors='strict');assert not b.startswith(b'\xef\xbb\xbf')
write('review-manifest.json',{'schemaVersion':1,'frozenUtc':datetime.datetime.now(datetime.timezone.utc).isoformat(),'scope':'Local workspace link resolution repair; bounded HIGH review pending','sources':[pin(ROOT/p) for p in ['scripts/agent/common.ps1','scripts/agent/test_agent_tools.ps1','scripts/agent/test_document_targets.ps1']],'ordinaryReferenceIndex':pin(HERE.parent/'index.md'),'artifacts':[pin(p) for p in sorted(HERE.iterdir()) if p.is_file() and p.name!='review-manifest.json']})
m=read(HERE/'review-manifest.json')
for rec in m['sources']+m['artifacts']:assert pin(ROOT/rec['path'])==rec
print(json.dumps({'status':'PASS','protected':len(baseline['protected']),'manifest':pin(HERE/'review-manifest.json'),'sources':m['sources'],'artifacts':len(m['artifacts'])}))
