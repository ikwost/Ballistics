from pathlib import Path
import json,hashlib
r=Path('docs/audits/math/reference')
p=Path('feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt')
old=(r/'w17-before-SniperViewModel.kt.snapshot').read_bytes();assert p.read_bytes()==old
new=(r/'w17-production.proposal').read_bytes()
ts=json.loads((r/'w17-production-transforms.json').read_text())
current=p.read_text(encoding='utf-8')
for t in ts:
    assert current.count(t['old'])==1;current=current.replace(t['old'],t['new'])
assert current.encode()==new
# Apply only authorized exact spans after baseline identity has been checked.
p.write_bytes(new)
with (r/'w17-production-applied.json').open('x',encoding='utf-8') as f:json.dump({'path':str(p),'sha256':hashlib.sha256(new).hexdigest(),'baseline_sha256':hashlib.sha256(old).hexdigest()},f,indent=2)
