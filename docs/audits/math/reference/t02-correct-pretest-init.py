from pathlib import Path
import hashlib,json
ref=Path(__file__).resolve().parent
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
old=(ref/'t02-native-red.init.gradle').read_bytes()
assert old.count(b't17-native-green-koin-diagnostic.json')==1
assert not (ref/'t02-native-red-koin-diagnostic.json').exists()
new=old.replace(b't17-native-green-koin-diagnostic.json',b't02-native-red-koin-diagnostic.json',1)
name='t02-native-red-corrected.init.gradle'
with (ref/name).open('xb') as f:f.write(new)
packet=json.loads((ref/'t02-pretest-review-packet.json').read_bytes())
packet['status']='Corrected pre-output init diagnostic leaf; tests NOT_RUN'
packet['pre_execution_correction']='Only Koin CREATE_NEW diagnostic path changed to absent T02 leaf; prior five-pin packet retained unchanged'
for path in [ref/name,Path(__file__),ref/'t02-pretest-review-packet.json']:
    packet['pinned_files'].append(dict(path='docs/audits/math/reference/'+path.name,sha256=sha(path.read_bytes())))
target=ref/'t02-pretest-corrected-review-packet.json'
with target.open('xb') as f:f.write((json.dumps(packet,indent=2)+'\n').encode())
print(sha(target.read_bytes()),len(packet['pinned_files']))
