"""Generate only the owned discovery index, then freeze the review input bytes."""
from pathlib import Path
import sys, json, hashlib
from datetime import datetime, timezone

packet=Path(__file__).resolve().parent
root=packet.parents[4]
sys.path.insert(0,str(root/'scripts/okf'))
from okf import inspect, render_index
def sha(path): return hashlib.sha256(path.read_bytes()).hexdigest()
_,concepts=inspect(root/'docs',root,'spec')
(packet/'index.md').write_text(render_index(root/'docs',packet,concepts),encoding='utf-8')
protocol=json.loads((packet/'protocol-manifest.json').read_text())
alias_path=packet/'repair-report-alias.json'
alias=json.loads(alias_path.read_text())
old=next(r for r in protocol['protocol'] if r['path'].endswith('/index.md'))
snapshot=packet/'frozen-protocol/index.md.snapshot'
assert sha(snapshot)==old['sha256']
alias['discoveryIndexQualification']={'originalProtocolRecord':old,
    'originalSnapshot':snapshot.relative_to(packet).as_posix(),'originalSha256':sha(snapshot),
    'currentSha256':sha(packet/'index.md'),
    'qualification':'Current scoped discovery index is generated from the full docs bundle after derived report metadata changed; original pin resolves only to frozen snapshot.'}
alias_path.write_text(json.dumps(alias,indent=2)+'\n',encoding='utf-8')
records=[]
for path in sorted(packet.rglob('*')):
    if path.is_file() and path.name!='current-review-manifest.json':
        records.append({'path':path.relative_to(root).as_posix(),'sha256':sha(path),'bytes':path.stat().st_size})
manifest={'utc':datetime.now(timezone.utc).isoformat(),'state':'WRITER_RELEASED_READY_FOR_INDEPENDENT_HIGH_FINAL_REVIEW',
    'scope':'All current repair packet files except this self manifest; original frozen protocol, checkpoint and originals remain historical.',
    'artifactCount':len(records),'artifacts':records,
    'productionAndTests':json.loads((packet/'current-results.json').read_text())['sources'],
    'reviewReceipt':'PENDING; reviewer must bind receipt to this manifest hash and exact current source hashes.'}
(packet/'current-review-manifest.json').write_text(json.dumps(manifest,indent=2)+'\n',encoding='utf-8')
print('Frozen',len(records),'artifacts; manifest SHA256',sha(packet/'current-review-manifest.json'))
