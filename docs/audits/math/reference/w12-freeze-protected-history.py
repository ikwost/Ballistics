from pathlib import Path
import hashlib,json
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
pins=[dict(path=str(p.relative_to(root)).replace('\\','/'),sha256=sha(p.read_bytes()))for p in sorted(ref.iterdir())if p.is_file() and not p.name.startswith('w12-')]
name=ref/'w12-protected-history.json'
with name.open('x',encoding='utf-8',newline='\n') as f:json.dump(dict(pinned_files=pins,qualification='All inherited reference leaves before moving-target semantic repair; immutable history remains protected.'),f,indent=2);f.write('\n')
print(sha(name.read_bytes()),len(pins))
