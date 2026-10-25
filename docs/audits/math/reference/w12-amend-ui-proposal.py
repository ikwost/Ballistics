from pathlib import Path
import hashlib,json,difflib,xml.etree.ElementTree as E
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
ts=json.loads((ref/'w12-repair-transforms.json').read_bytes())+json.loads((ref/'w12-ui-repair-transforms.json').read_bytes())
t=ts[1];old=(root/t['path']).read_bytes();assert sha(old)==t['before_sha256']
t['replacements']=[r for r in t['replacements']if r['before']!='                        value = subtensionValue,']
for r in t['replacements']:
    if r['before']=='text = String.format(Locale.US, "%.1f MIL / MOA", subtensionValue),':
        r['after']='''text = if (subtensionValue.isFinite() &&
                                (angularUnit == AngularCorrectionUnit.MIL || angularUnit == AngularCorrectionUnit.MOA)) String.format(Locale.US,
                                stringResource(if (angularUnit == AngularCorrectionUnit.MOA) R.string.format_moa_val else R.string.format_mil_val),
                                subtensionValue) else "—",'''
now=old
for r in t['replacements']:
    assert now.count(r['before'].encode())==1;now=now.replace(r['before'].encode(),r['after'].encode())
inverse=now
for r in reversed(t['replacements']):
    assert inverse.count(r['after'].encode())==1;inverse=inverse.replace(r['after'].encode(),r['before'].encode())
assert inverse==old;t['after_sha256']=sha(now);t['proposal']='w12-repair-amended-MovingTargetSpeedDialog.kt.proposal'
create(t['proposal'],now);create('w12-repair-amended-MovingTargetSpeedDialog.kt.diff',''.join(difflib.unified_diff(old.decode().splitlines(True),now.decode().splitlines(True))).encode())
for item in ts:
    if 'proposal' not in item:item['proposal']='w12-repair-'+Path(item['path']).name+'.proposal'
create('w12-repair-amended-transforms.json',(json.dumps(ts,indent=2)+'\n').encode())
result=dict(**E.parse(ref/'w12-large-first-red.xml').getroot().attrib,native_exit=json.loads((ref/'w12-large-first-red-exit.json').read_bytes())['native_exit'])
pins=[dict(path=str(p.relative_to(root)).replace('\\','/'),sha256=sha(p.read_bytes()))for p in sorted(ref.iterdir())if p.is_file()and p.name.startswith('w12-')]
pins += [dict(path=p,sha256=sha((root/p).read_bytes()))for p in ['feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/MovingTargetStopwatchTest.kt','app/src/test/java/com/eli/ballisticspec/ui/sniper/MovingTargetSpeedDisplayTest.kt','app/src/test/java/com/eli/ballisticspec/ui/sniper/MovingTargetSpeedLargeDisplayTest.kt']]
create('w12-repair-amended-review-packet.json',(json.dumps(dict(pinned_files=pins,transforms=ts,large_first=result,policy='RetainexactoriginalSlider.value/callback (NaN .5 presentation compatibility verified,no crash); actualangularcaptionrequiresfiniteangleandsupportedMIL/MOA,elseemdash. WrapperMILdefaultpreserved. OtherVM/HUDproposalsunchanged. EarlierproposedSliderfallbackfrozenhistoricalandNOTapplied. MetricFloatMAXFIRSTgenuineauxInfinityRED;imperiallargepathsourceinspectedonly.'),indent=2)+'\n').encode());print(sha((ref/'w12-repair-amended-review-packet.json').read_bytes()),len(pins))
