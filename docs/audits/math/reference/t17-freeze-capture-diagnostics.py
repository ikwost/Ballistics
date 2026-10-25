from pathlib import Path
import hashlib,json,xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with (ref/n).open('xb') as f:f.write(b)
sources=json.loads((ref/'t17-tag-seam-review-packet.json').read_bytes())['proof']
for source in sources:assert sha((root/source['path']).read_bytes())==source['tagged_sha']
stages=[]
for stage in ['red','capture2']:
    x=ET.fromstring((ref/f't17-native-{stage}.xml').read_bytes())
    stages.append(dict(stage=stage,tests=int(x.attrib['tests']),failures=int(x.attrib['failures']),errors=int(x.attrib['errors']),timestamp=x.attrib['timestamp'],cases=[dict(name=t.attrib['name'],failure=t.find('failure').attrib.get('message') if t.find('failure') is not None else None) for t in x.findall('testcase')]))
names=sorted(p.name for p in ref.iterdir() if p.name.startswith('t17-native-') and p.is_file())
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]
proof=dict(status='Fixture diagnostic gate; NO production glyph repair; application RED attribution not established',stages=stages,source_tagged_pins=sources,
    limits=['Full UP/DOWN/LTR comparisons fail, so full-arrow failures are not certified RTL defects','Compact reference mask has six pixels below frozen minimum8; actual compact has not been captured','First after-click masks qualify transient paint; capture2 moved masks before clicks without curing all controls','CW/CCW pass current mdpi masks; not evidence every physical rotation is correct','Photo first actualLTR callback90/shape passed then RTL callback180/shape mismatch; retain independent first boundaries'],
    hypothesis_count=dict(capture_timing='Initial failure + approved capture-before-click diagnostic; no source change',reference_mask='Two observed stages; high diagnosis before any third fixture attempt'),
    captured_png_count=sum(1 for n in names if n.endswith('.png')),
    compiler_executions=[dict(path=p['path'],incremental=json.loads((root/p['path']).read_bytes())['incremental']) for p in pins if '-executed' in p['path']],
    di_validation='NOT_RUN under conditional Koin compileSafety bypass',
    next='High read-only diagnosis; no source or fixture writes until bounded correction policy confirmed',pinned_files=pins)
create('t17-capture-diagnostic-review-packet.json',(json.dumps(proof,indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t17-capture-diagnostic-review-packet.json').read_bytes()),len(pins))
