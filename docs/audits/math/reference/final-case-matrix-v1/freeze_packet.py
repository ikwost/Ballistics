"""Freeze final case recording after all actual scoped verification captures."""
from pathlib import Path
import datetime,hashlib,importlib.util,json
HERE=Path(__file__).resolve().parent;ROOT=HERE.parents[4]
def read(p):return json.loads(p.read_bytes())
def pin(p):
 b=p.read_bytes();return {'path':p.relative_to(ROOT).as_posix(),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
def write(n,d):(HERE/n).write_bytes((json.dumps(d,ensure_ascii=False,indent=2,sort_keys=True)+'\n').encode('utf-8'))
baseline=read(HERE/'baseline.json')
for rec in baseline['protected']:assert pin(ROOT/rec['path'])==rec,rec['path']
chronology=[]
for record in baseline['chronologicalDocs']:
 p=ROOT/record['path'];snapshot=HERE/(p.stem+'.original.snapshot')
 assert p.read_bytes().startswith(snapshot.read_bytes()),record['path']
 chronology.append({'before':record,'after':pin(p),'historicalPrefixUnchanged':True})
outcomes=read(HERE/'gate-outcomes.json');assert outcomes['status']=='COMPLETED'
for rec in outcomes['commands'].values():assert rec['exitCode']==0,rec
spec=importlib.util.spec_from_file_location('final_matrix',ROOT/'scripts/agent/math_case_matrix.py');matrix=importlib.util.module_from_spec(spec);spec.loader.exec_module(matrix)
data=read(ROOT/matrix.JSON_PATH);result=matrix.validate(data,ROOT)
assert (ROOT/matrix.MD_PATH).read_bytes()==matrix.render(data).encode('utf-8')
for s in data['sources']:assert pin(ROOT/s['path'])==s
write('preservation.json',{'status':'PASS','protected':baseline['protected'],'protectedCount':len(baseline['protected']),'currentSources':data['sources'],'currentSourceCount':len(data['sources']),'chronologicalPrefixes':chronology,'currentScanPair':'UNCHANGED; publication NOT_RUN; parent separately publishes/checks after HIGH review and all writes','resourceAndApplicationFiles':'No writes; exact446 source records retained','historicalDiscovery':'766=446+320 historical partition retained independently; current discovery446','scope':'Completed documentation/tooling recording only; no scientific/application/runtime/hardware audit completion'})
for p in HERE.iterdir():
 if p.is_file() and p.suffix in ('.json','.md','.py','.ps1','.log'):
  b=p.read_bytes();b.decode('utf-8',errors='strict');assert not b.startswith(b'\xef\xbb\xbf')
write('review-manifest.json',{'schemaVersion':1,'frozenUtc':datetime.datetime.now(datetime.timezone.utc).isoformat(),'scope':'Final case matrix documentation/tooling reconciliation; bounded HIGH matrix review pending','validation':result,'sources':[pin(ROOT/f) for f in [matrix.JSON_PATH,matrix.MD_PATH,'scripts/agent/math_case_matrix.py','scripts/agent/test_math_case_matrix.py']],'chronologicalDocs':[v['after'] for v in chronology],'ordinaryIndexes':[pin(p) for p in [HERE/'index.md',HERE.parent/'index.md',HERE.parent.parent/'index.md']],'artifacts':[pin(p) for p in sorted(HERE.iterdir()) if p.is_file() and p.name!='review-manifest.json']})
m=read(HERE/'review-manifest.json')
for rec in m['sources']+m['chronologicalDocs']+m['ordinaryIndexes']+m['artifacts']:assert pin(ROOT/rec['path'])==rec
print(json.dumps({'status':'PASS','manifest':pin(HERE/'review-manifest.json'),'sources':m['sources'],'protected':len(baseline['protected']),'artifacts':len(m['artifacts']),'validation':result}))
