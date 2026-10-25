from pathlib import Path
import json,hashlib,datetime
p=Path(__file__).parent
expected=set(json.loads((p/'frozen-filenames.json').read_text(encoding='utf-8'))['names'])
actual={f.name for f in p.iterdir() if f.is_file()}
if actual-expected: raise SystemExit('Unplanned files: '+str(sorted(actual-expected)))
artifacts={}
for f in sorted(p.iterdir()):
    if not f.is_file() or f.name=='packet-manifest.json':continue
    b=f.read_bytes(); artifacts[f.name]={'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()}
(p/'packet-manifest.json').write_text(json.dumps({'utc':datetime.datetime.now(datetime.timezone.utc).isoformat(),'contract':'Sniper range/wind regression-only v1','selfHash':'excluded','artifacts':artifacts},indent=2)+'\n',encoding='utf-8')
print('packet manifest frozen',len(artifacts),'artifacts; no self-hash')
