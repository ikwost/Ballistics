from pathlib import Path
import json,hashlib
root=Path.cwd(); packet=root/'docs/audits/math/reference/sniper-range-wind-red-v1'
baseline=json.loads((packet/'baseline-pins.json').read_text(encoding='utf-8'))['files']
allowed={'docs/audits/math/reference/index.md'}
changed=[]; missing=[]
for path,pin in baseline.items():
    if path in allowed: continue
    file=root/path
    if not file.is_file(): missing.append(path); continue
    if hashlib.sha256(file.read_bytes()).hexdigest()!=pin['sha256']: changed.append(path)
result={'baselineFiles':len(baseline),'permittedDiscoveryIndexChanges':sorted(allowed),'unexpectedChanged':changed,'missing':missing,'pass':not(changed or missing)}
(packet/'preservation.json').write_text(json.dumps(result,indent=2)+'\n',encoding='utf-8')
print(json.dumps(result)); raise SystemExit(0 if result['pass'] else 1)
