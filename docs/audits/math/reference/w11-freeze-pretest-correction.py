from pathlib import Path
import hashlib,json,struct
root=Path(__file__).resolve().parents[4]; ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
f32=lambda x:struct.unpack('!f',struct.pack('!f',x))[0]
paths=['app/src/test/java/com/eli/ballisticspec/ui/sniper/TargetMillingBoundaryTest.kt','app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperMillingDisplayTest.kt']
for p in paths:create('w11-corrected-pretest-'+Path(p).name+'.snapshot',(root/p).read_bytes())
policy=dict(status='Pre-output correction only; original24B631 immutable; testsNOT_RUN',methods={'TargetMillingBoundaryTest':20,'SniperMillingDisplayTest':20},selector='Actual publicdialogLazyRow hasScrollToIndexAction and hasAnyAncestor(isDialog()) performsindex6, then Custom discovery/click; sixstandardpresets precedeCustom. PublicSetProgress milling rangeStart.2; no observationseam.',mixed_safety='Canonical2e9f metres is Int-safe; representedFloat yards/.9144f exceedsIntMAX. DirectCard and actualHUD independently require2000000000 m (2.187e+09 yd), never providedtransit0.',mixed_reference=dict(meters=f32(2e9),ordinary_float_yards=f32(f32(2e9)/f32(.9144)),promoted_double_yards=f32(2e9)/.9144,scientific='2.187e+09'),two_sided_reference=dict(maximum_int=2147483647,largest_safe_positive_float=f32(2147483520),next_positive_float=f32(2147483648),minimum_int=-2147483648,minimum_safe_negative_float=f32(-2147483648),next_negative_float=f32(-2147483904)),lineage='No outputs/tolerance changes. Two addedmixed-safetymethods; selector correction only forCustom fixturecontrol. Invalid/ordinarylargeoracles unchanged. Allsourceplanningpins exact.')
create('w11-pretest-correction-policy.json',(json.dumps(policy,indent=2)+'\n').encode())
planning=json.loads((ref/'w11-planning-review-packet.json').read_bytes())
for p in planning['pinned_files']:assert sha((root/p['path']).read_bytes())==p['sha256']
names=['w11-corrected-pretest-'+Path(p).name+'.snapshot' for p in paths]+['w11-pretest-correction-policy.json','w11-freeze-pretest-correction.py','w11-pretest-review-packet.json','w11-predeclared-native-policy.json','w11-dialog-red.init.gradle','w11-display-red.init.gradle']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]+[dict(path=p,sha256=sha((root/p).read_bytes())) for p in paths]
create('w11-corrected-pretest-review-packet.json',(json.dumps(dict(status='HIGHcorrectedpretestpending; sourceunchanged; testsNOT_RUN',original_preserved_sha=sha((ref/'w11-pretest-review-packet.json').read_bytes()),pinned_files=pins),indent=2)+'\n').encode())
print(sha((ref/'w11-corrected-pretest-review-packet.json').read_bytes()),len(pins))
