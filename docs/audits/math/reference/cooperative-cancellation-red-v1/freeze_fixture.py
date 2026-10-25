"""One-time extraction of a completed pre-repair capture; never called by regression tests."""
import hashlib, json, re
from collections import Counter
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT=Path.cwd(); LEAF=Path(__file__).resolve().parent
def sha(data):return hashlib.sha256(data).hexdigest().upper()
def pin(p):
    b=p.read_bytes();return dict(path=p.relative_to(ROOT).as_posix(),bytes=len(b),sha256=sha(b))
def save(n,d):
    with (LEAF/n).open('x',encoding='utf-8',newline='\n') as f:json.dump(d,f,indent=2);f.write('\n')
run=json.loads((LEAF/'capture-attempt1-execution.json').read_text())
assert run['runner_exit']==0 and run['xml']['fresh'] and run['source_pins_unchanged']
assert run['xml']['suite']['tests']=='1' and run['xml']['suite']['failures']=='0' and run['xml']['suite']['errors']=='0'
native=LEAF/'capture-attempt1-native.xml'
assert sha(native.read_bytes())=='9D380FE5329C9A7369D84C266A83E772DC459FC6472FE7CC0A39E0444FDA0D02'
raw=(LEAF/'capture-attempt1-system-out.txt').read_bytes()
prefix=b'CANCELLATION_COMPATIBILITY_JSON='
lines=[x for x in raw.splitlines(keepends=True) if x.startswith(prefix)]
assert len(lines)==1
line=lines[0]
payload=line[len(prefix):].removesuffix(b'\n').removesuffix(b'\r')
assert ET.parse(native).getroot().findtext('system-out').encode('utf-8')==raw
assert payload.decode('utf-8').encode('utf-8')==payload
d=json.loads(payload)
assert set(d)=={'schemaVersion','meaning','sniper','wez'} and d['schemaVersion']==1
assert d['meaning']=='PRE_REPAIR_EXACT_BIT_COMPATIBILITY_ONLY_SCIENTIFIC_ACCURACY_NOT_ASSESSED'
s=d['sniper'];w=d['wez']
sniper_keys={'literalZero','literalAtmosphere','literalTarget','literalWind'}
for drag in ['G1','G7']:
    sniper_keys.update(k+'-'+drag for k in ['profile','sync','rawSuspend','profileSuspend','vectorLiteral',
                       'vectorLegacySimple','vectorDryAdapter','vectorComplexLiteral','vectorComplex'])
for mode in ['MUZZLE_VELOCITY','BALLISTIC_COEFFICIENT']:
    sniper_keys.update(['truingLiteral-'+mode,'truing-'+mode])
assert set(s)==sniper_keys
wez_keys={'nominal','target','distanceMeters','nominalWindSpeedMps'}
for terrain in ['false','true']:
    wez_keys.update(['uncertainties-'+terrain,'suspend-'+terrain+'-42'])
    for seed in ['42','731']:wez_keys.update(['seed-'+terrain+'-'+seed,'sync-'+terrain+'-'+seed])
assert set(w)==wez_keys
wez_fields={'totalRounds','hitsCount','hitProbabilityPercent','dangerSpaceMeters','primaryMissFactor','elevationSpreadCm',
            'windageSpreadCm','hitRatioText','impactCoordinatesPacked','sensitivityAttribution','wilsonInterval','ellipse50',
            'ellipse90','horizontalPareto','verticalPareto','distanceCurve'}
sniper_source=(ROOT/'core/model/src/main/java/com/eli/ballisticspec/core/model/SniperModels.kt').read_text(encoding='utf-8')
sniper_header=sniper_source.split('data class SniperFiringSolution(',1)[1].split(') {',1)[0]
sniper_fields=set(re.findall(r'\bval\s+(\w+)\s*:',sniper_header))
assert len(sniper_fields)==40
for drag in ['G1','G7']:
    for route in ['sync','rawSuspend','profileSuspend']:assert set(s[route+'-'+drag]['fields'])==sniper_fields
results=[]
for key,val in w.items():
    if key.startswith(('sync-','suspend-')):
        f=val['fields'];assert set(f)==wez_fields
        count=f['totalRounds']['value']['value'];a=f['impactCoordinatesPacked']['value']
        assert a['type']=='FloatArray' and a['size']==len(a['rawBits'])==count*2 and count>0
        assert f['distanceCurve']['value']=={'type':'List','size':0,'values':[]}
        assert f['hitRatioText']['declaredType']=='java.lang.String'
        results.append(dict(case=key,total_rounds=count,packed_size=a['size'],hit_ratio_text=f['hitRatioText']['value']['value'],
                            packed_raw_bits_sha256=sha(json.dumps(a['rawBits'],separators=(',',':')).encode())))
types=Counter()
def validate(v):
    if v is None:return
    assert isinstance(v,dict) and isinstance(v.get('type'),str)
    t=v['type'];types[t]+=1
    if t=='Float':assert type(v['rawBits']) is int and -(2**31)<=v['rawBits']<2**31
    elif t=='Double':assert -(2**63)<=int(v['rawBits'])<2**63
    elif t=='FloatArray':
        assert v['size']==len(v['rawBits'])
        assert all(type(i) is int and -(2**31)<=i<2**31 for i in v['rawBits'])
    elif t=='List':
        assert v['size']==len(v['values'])
        for x in v['values']:validate(x)
    elif 'fields' in v:
        for f in v['fields'].values():assert set(f)=={'declaredType','value'} and isinstance(f['declaredType'],str);validate(f['value'])
    else:assert 'value' in v
for group in [s,w]:
    for v in group.values():validate(v)
dest=ROOT/'core/domain/src/test/resources/cooperative-cancellation/uncancelled-v1.json'
assert not dest.exists()
dest.parent.mkdir(parents=True,exist_ok=True)
with (LEAF/'uncancelled-original-payload.json.snapshot').open('xb') as f:f.write(payload)
with dest.open('xb') as f:f.write(payload)
capture=ROOT/'core/domain/src/test/java/com/eli/ballisticspec/domain/util/CooperativeCancellationCompatibilityCaptureTest.kt'
source=capture.read_bytes()
pre=json.loads((LEAF/'capture-attempt1-prelaunch.json').read_text())
record=next(x for x in pre['source_pins'] if x['path']==capture.relative_to(ROOT).as_posix())
assert record['sha256']==sha(source)
with (LEAF/'capture-only-test.kt.snapshot').open('xb') as f:f.write(source)
assert capture.resolve().is_relative_to(ROOT.resolve())
capture.unlink() # Only this task-owned temporary source, explicitly authorized by parent.
save('fixture-extraction.json',dict(origin_xml=pin(native),origin_system_out=pin(LEAF/'capture-attempt1-system-out.txt'),
    transform='Exactly one line starts with ASCII marker; remove that marker and terminal LF/CR only; preserve all JSON payload bytes without reserialization or appended newline.',
    marker=prefix.decode(),original_payload=pin(LEAF/'uncancelled-original-payload.json.snapshot'),current_resource=pin(dest),
    byte_identity=(LEAF/'uncancelled-original-payload.json.snapshot').read_bytes()==dest.read_bytes(),
    sniper_case_count=len(s),wez_case_count=len(w),sniper_stored_field_count=len(sniper_fields),wez_results=results,
    stored_type_counts=dict(types),capture_source=pin(LEAF/'capture-only-test.kt.snapshot'),
    removed_temporary_source=capture.relative_to(ROOT).as_posix(),scientific_accuracy='NOT_ASSESSED',
    compatibility='Only observed literal inputs/seeds/platform; no performance, allocation or empirical claim'))
print(json.dumps(dict(fixture=pin(dest),sniper_keys=len(s),wez_keys=len(w),wez_results=results)))
