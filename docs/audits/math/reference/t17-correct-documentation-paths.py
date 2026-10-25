from pathlib import Path
import json, hashlib, difflib
root=Path(__file__).resolve().parents[4]
ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
proof=json.loads((ref/'t17-documentation-append-proof.json').read_bytes())
changes=[]
for record in proof['records']:
    old=ref/record['before']; new=old.with_suffix('.snapshot')
    data=old.read_bytes(); assert sha(data)==record['before_sha'] and not new.exists()
    old.rename(new); assert new.read_bytes()==data
    changes.append(dict(old=old.name,new=new.name,sha256=sha(data),bytes_exact=True))
    record['before']=new.name
path=root/'docs/audits/math/inventory.md'
old=path.read_bytes();create('t17-doc-stage1-inventory.md.snapshot',old)
needle=b'feature/target/impl/.../components/TurretDialTile.kt'
replacement=b'feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/TurretDialTile.kt'
assert old.count(needle)==1
new=old.replace(needle,replacement);path.write_bytes(new)
for record in proof['records']:
    if record['path']=='docs/audits/math/inventory.md':
        record['after_sha']=sha(new)
        before=(ref/record['before']).read_bytes()
        record['diff']='t17-doc-inventory-corrected.diff'
        create(record['diff'],''.join(difflib.unified_diff(before.decode('utf-8').splitlines(True),new.decode('utf-8').splitlines(True))).encode('utf-8'))
proof['snapshot_rename']=changes
proof['first_gate']='FAIL: six owned .md.txt snapshots scanned as live documents and one abbreviated path; failed log retained. Snapshot bytes unchanged under existing .md.snapshot convention; validator unchanged.'
create('t17-documentation-corrected-append-proof.json',(json.dumps(proof,indent=2)+'\n').encode('utf-8'))
