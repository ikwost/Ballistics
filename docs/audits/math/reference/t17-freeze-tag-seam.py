from pathlib import Path
import hashlib, json, difflib
root=Path(__file__).resolve().parents[4]
ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
records=json.loads((ref/'t17-baseline-source-pins.json').read_text(encoding='utf-8'))
proof=[]
for item in records:
    path=root/item['path']; old=(ref/item['snapshot']).read_bytes(); current=path.read_bytes()
    # apply_patch preserves content but may remove the terminal blank line: restore only that own loss.
    inverse=current.replace(b'import androidx.compose.ui.platform.testTag\n',b'').replace(b'import androidx.compose.ui.platform.testTag\r\n',b'')
    inverse=inverse.replace(b'                                    .testTag("t17-turret-rotation")\n',b'').replace(b'                                    .testTag("t17-turret-rotation")\r\n',b'')
    inverse=inverse.replace(b'.size(12.dp).testTag("t17-compact-wind")',b'.size(12.dp)')
    if inverse!=old and inverse.rstrip(b'\r\n')==old.rstrip(b'\r\n'):
        current=current.rstrip(b'\r\n')+old[len(old.rstrip(b'\r\n')):]
        path.write_bytes(current)
        inverse=inverse.rstrip(b'\r\n')+old[len(old.rstrip(b'\r\n')):]
    assert inverse==old,item['path']
    name=item['snapshot'].replace('-before','-tagged')
    create(name,current)
    proof.append(dict(path=item['path'],original_sha=sha(old),tagged_sha=sha(current),inverse_bytes_exact=True,snapshot=name))
    diff=''.join(difflib.unified_diff(old.decode('utf-8').splitlines(True),current.decode('utf-8').splitlines(True),fromfile=item['path']+' source0',tofile=item['path']+' tagged'))
    create(name+'.diff',diff.encode('utf-8'))
pins=[]
for name in ['t17-baseline-source-pins.json','t17-baseline-status.txt','t17-baseline-owned-files.diff']+[p['snapshot'] for p in proof]+[p['snapshot']+'.diff' for p in proof]+[p['snapshot'].replace('-tagged','-before') for p in proof]:
    data=(ref/name).read_bytes();pins.append(dict(path='docs/audits/math/reference/'+name,sha256=sha(data)))
packet=dict(status='T17 tag-only mechanical preparation; equivalence review pending; tests NOT_RUN',changes='Only two testTag modifiers plus their imports. No glyph, layout, callback or numeric behavior repair.',proof=proof,pins=pins)
create('t17-tag-seam-review-packet.json',(json.dumps(packet,indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t17-tag-seam-review-packet.json').read_bytes()))
