from pathlib import Path
import hashlib,json
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    with (ref/name).open('xb') as f:f.write(data)
path='app/src/test/java/com/eli/ballisticspec/ui/target/TargetPhysicalGridRenderingTest.kt'
old=(root/path).read_bytes();assert old==(ref/'t15-native-pretest.kt.snapshot').read_bytes()
new=old.replace(b',207)',b',213)')
assert new!=old and new.replace(b',213)',b',207)')==old
(root/path).write_bytes(new)
create('t15-native-pretest-row213.kt.snapshot',new)
policy=dict(status='Pre-output analytical probe pollution correction; no execution',original='5F2B7EFDEAD74F03547274C3ACCABCCDD78FE519CA3D8A3149603E041A9E3B35',delta='Only common probe row207->213, x literals/red>.1/gap<.02/plusminus1 unchanged. Original5-pin packet/snapshot/policy immutable.',reason='cm intended horizontal majorline208 pollutes207. Row213 separates horizontal equalityzoom5 rows210/220, ordinary200/220, cm208/224, inchapproximately203.2/243.84; no observed-output tuning.',before_sha=sha(old),after_sha=sha(new),inverse_byte_exact=True,source_tests_not_run=True)
create('t15-pretest-row-correction-proof.json',(json.dumps(policy,indent=2)+'\n').encode())
names=['t15-native-pretest-row213.kt.snapshot','t15-pretest-row-correction-proof.json','t15-correct-pretest-row.py','t15-pretest-review-packet.json','t15-native-red.init.gradle']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]+[dict(path=path,sha256=sha(new))]
create('t15-corrected-pretest-review-packet.json',(json.dumps(dict(status='HIGH corrected pretest pending; no execution',pinned_files=pins),indent=2)+'\n').encode())
print(sha((ref/'t15-corrected-pretest-review-packet.json').read_bytes()),len(pins))
