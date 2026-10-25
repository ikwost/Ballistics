from pathlib import Path
import hashlib,json,xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with (ref/n).open('xb') as f:f.write(b)
tag=json.loads((ref/'t17-tag-seam-review-packet.json').read_bytes())['proof']
for p in tag:assert sha((root/p['path']).read_bytes())==p['tagged_sha']
protected=[]
allowed_converter='core/model/src/main/java/com/eli/ballisticspec/core/model/UnitConverterUtil.kt'
for name in ['u04-final-source-review-packet.json','u04-documentation-review-packet.json','w08-ui-final-review-packet.json']:
    data=(ref/name).read_bytes();packet=json.loads(data);pins=packet['pinned_files'];exceptions=[]
    for p in pins:
        current=sha((root/p['path']).read_bytes())
        if current==p['sha256']:continue
        if p['path']==allowed_converter and current=='E98D42C1AD84F86F8AE141EA591603E74703DD151631A5F31F4454E225ECAE30':
            exceptions.append(dict(path=p['path'],old_sha=p['sha256'],current_sha=current,reason='Prior HIGH U04 current converter counterpart'))
        elif any(p['path']==t['path'] and current==t['tagged_sha'] and p['sha256']==t['original_sha'] for t in tag):
            exceptions.append(dict(path=p['path'],old_sha=p['sha256'],current_sha=current,reason='HIGH T17 tag-only counterpart, source0 retained'))
        else:raise AssertionError((name,p['path'],p['sha256'],current))
    protected.append(dict(packet=name,sha256=sha(data),pins_checked=len(pins),approved_exceptions=exceptions,unapproved_mismatches=0))
x=ET.fromstring((ref/'t17-native-capture3.xml').read_bytes())
assert (x.attrib['tests'],x.attrib['failures'],x.attrib['errors'])==('12','7','0')
controls=['upwardGlyphRemainsUnmirrored','downwardGlyphRemainsUnmirrored','undoKeepsNavigationMirroringAndBackCallback','noneStillConfirmsWithoutDirectionArrow','absentBitmapKeepsSidebarAbsent']
for t in x.findall('testcase'):
    if t.attrib['name'] in controls:assert t.find('failure') is None
    else:assert t.find('failure') is not None and 'Physical glyph mismatch' in t.find('failure').attrib['message']
names=sorted(p.name for p in ref.iterdir() if p.is_file() and p.name.startswith('t17-'))
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]
test='app/src/test/java/com/eli/ballisticspec/ui/target/TargetPhysicalDirectionRtlTest.kt'
assert (root/test).read_bytes()==(ref/'t17-native-capture3-pretest.kt.txt').read_bytes()
pins.append(dict(path=test,sha256=sha((root/test).read_bytes())))
for p in tag:pins.append(dict(path=p['path'],sha256=p['tagged_sha']))
compiler=[json.loads((ref/n).read_bytes()) for n in names if n.startswith('t17-native-capture3-executed')]
assert len(compiler)>0 and all(c['incremental'] is False for c in compiler)
packet=dict(status='T17/T04 preparation frozen for HIGH; application icon repair not yet applied',
 actual_baseline=dict(tests=12,failures=7,errors=0,timestamp=x.attrib['timestamp'],native_helper_exit=1,genuine_RED=['full LEFT/RIGHT RTL','compact LEFT/RIGHT RTL','physical CW/CCW badge RTL','photo clockwise RTL'],already_PASS_controls=controls),
 first_boundaries='Every physical case passes fixed-reference asymmetry, min8, measured density2 dimensions, LTR shape and applicable callback/prescription assertions before RTL shape failure. Full confirms are not signed adjustment callbacks. Photo callback uses real sidebar and unchanged positive-canvas public rotation usecase.',
 histories='Source0 -> HIGH tag-only seam -> two mdpi12/7 executions with fixture limitations -> HIGH final fixed-density/source-token pretest -> actual clean third12/7. No application glyph repair in those stages.',
 png_counts={s:sum(1 for n in names if n.startswith(f't17-native-{s}-') and n.endswith('.png')) for s in ['capture2','capture3']},
 actual_compiler_false=len(compiler),di_correctness='NOT_RUN under conditional existing Koin compileSafety true->false invocation setting',
 planned_fix='Only three owned component files: use Filled physical LEFT/RIGHT and RotateRight icons, preserve explicit CCW scaleX=-1; retain AutoMirrored navigation Undo. No registry/domain/math/callback/layout/schema/resource changes.',
 future_green_capture='Predeclare only PNG filename prefix capture3 -> green; inverse exact fixture proof and all oracle/assertion/literal bytes unchanged; preserve old captures at original paths.',
 not_run=['emulator/device','UI allocation/latency','numeric quantization/tie/nonfinite policy repair','zero-canvas/reinit policy repair','physical optics/accuracy'],protected=protected,pinned_files=pins)
create('t17-preparation-review-packet.json',(json.dumps(packet,indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t17-preparation-review-packet.json').read_bytes()),len(pins))
