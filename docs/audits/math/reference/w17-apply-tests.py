from pathlib import Path
import hashlib,json
r=Path('docs/audits/math/reference')
p=Path('feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/WindClockBoundaryTest.kt')
baseline=(r/'w17-before-WindClockBoundaryTest.kt.snapshot').read_bytes()
assert p.read_bytes()==baseline
t=json.loads((r/'w17-w13-fixture-transforms.json').read_text())
proposal=(r/'w17-w13-fixture.proposal').read_bytes()
assert proposal.decode().replace(t['new'],t['old']).encode()==baseline
p.write_bytes(proposal)
target=Path('feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/AerodynamicJumpPublicationTest.kt')
with target.open('xb') as f:f.write((r/'w17-test.proposal').read_bytes())
records=[]
for q in [p,target]:records.append({'path':str(q),'sha256':hashlib.sha256(q.read_bytes()).hexdigest()})
with (r/'w17-frozen-test-pins.json').open('x',encoding='utf-8',newline='') as f:json.dump(records,f,indent=2)
