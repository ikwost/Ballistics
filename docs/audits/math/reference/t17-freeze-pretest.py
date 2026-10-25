from pathlib import Path
import hashlib,json
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(name,data):
    if (ref/name).exists():
        assert (ref/name).read_bytes()==data,name
        return
    with (ref/name).open('xb') as f:f.write(data)
test='app/src/test/java/com/eli/ballisticspec/ui/target/TargetPhysicalDirectionRtlTest.kt'
create('t17-native-pretest.kt.txt',(root/test).read_bytes())
policy={
 'date':'2026-10-10', 'source_stage':'HIGH mechanical tags 4AFDEC6C; no glyph repair',
 'tests':12, 'native':'SDK34 NATIVE w600dp-h1000dp-mdpi; Locale.US restored; explicit LTR/RTL providers',
 'oracle':'Actual production icon captures versus independent fixed Icons.Filled reference rendered under forced LTR. Reference arrow physical RIGHT(+7)/LEFT(-7), spin RotateRight CW and explicit horizontal mirror for CCW. No signed adjustment callback: actual tile tap only confirms.',
 'mask':'red > .65, green < .25, blue < .25; at least 8 glyph pixels; equal capture size; at most 2 mask-pixel disagreements; fixed before outputs',
 'scope':['full LEFT/RIGHT prescriptions and confirmation','CW/CCW decorative physical guidance','compact public card wind glyph','photo sidebar real click callback invoking unchanged public RotateTargetImageUseCase with 100x100 positive canvas'],
 'controls':['UP/DOWN glyphs','NONE no arrow with actual confirmation','Undo continues mirroring and back callback','null bitmap sidebar absent'],
 'rotation':'real sidebar callback count then existing usecase rotation 90 and 180 degrees, no new geometry or zero-canvas policy',
 'attribution':'Reference and controls can already pass baseline. Failures classified individually. Masks/literals/expected callbacks must not be tuned after observed outcomes.',
 'not_run':['emulator/device','DI validation under conditional compiler-safety bypass','UI timing/allocation','physical calibration/accuracy','T17 ties/nonfinite numeric policy and T04 zero-canvas/reinit repair']}
create('t17-predeclared-native-policy.json',(json.dumps(policy,indent=2)+'\n').encode('utf-8'))
original=(ref/'u23-field-green.init.gradle').read_text(encoding='utf-8')
create('t17-native-red.init.gradle',original.replace('u23-field-green','t17-native-red').encode('utf-8'))
protected=[]
for name in ['u04-final-source-review-packet.json','u04-documentation-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data);pins=packet['pinned_files']
    mismatches=[p['path'] for p in pins if sha((root/p['path']).read_bytes())!=p['sha256']]
    assert not mismatches,(name,mismatches)
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(pins),mismatches=0))
names=['t17-native-pretest.kt.txt','t17-predeclared-native-policy.json','t17-native-red.init.gradle','t17-tag-seam-review-packet.json']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]
pins.append(dict(path=test,sha256=sha((root/test).read_bytes())))
create('t17-native-pretest-review-packet.json',(json.dumps(dict(status='Predeclared before test execution; tests NOT_RUN',policy=policy,protected=protected,pins=pins),indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t17-native-pretest-review-packet.json').read_bytes()))
