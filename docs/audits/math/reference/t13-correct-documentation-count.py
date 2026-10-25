from pathlib import Path
import json,hashlib
ref=Path(__file__).resolve().parent
old=ref/'t13-documentation-review-packet.json';data=old.read_bytes();packet=json.loads(data)
assert 'Docs: 198; references: 1376' in (ref/'t13-doc-verify-output.txt').read_text(encoding='utf-8')
packet['verification']=packet['verification'].replace('197 docs','198 docs')
packet['pre_review_metadata_correction']='Actual final validator count is 198, not 197; original pre-review packet retained unchanged'
for path in [old,Path(__file__)]:
    packet['pinned_files'].append(dict(path='docs/audits/math/reference/'+path.name,sha256=hashlib.sha256(path.read_bytes()).hexdigest().upper()))
target=ref/'t13-documentation-final-review-packet.json'
with target.open('xb') as f:f.write((json.dumps(packet,indent=2)+'\n').encode('utf-8'))
print(hashlib.sha256(target.read_bytes()).hexdigest().upper(),len(packet['pinned_files']))
