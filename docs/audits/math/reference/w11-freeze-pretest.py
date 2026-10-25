from pathlib import Path
import hashlib,json,struct
root=Path(__file__).resolve().parents[4]; ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
f32=lambda x:struct.unpack('!f',struct.pack('!f',x))[0]
planning=(ref/'w11-planning-review-packet.json').read_bytes()
for p in json.loads(planning)['pinned_files']:assert sha((root/p['path']).read_bytes())==p['sha256']
paths=['app/src/test/java/com/eli/ballisticspec/ui/sniper/TargetMillingBoundaryTest.kt','app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperMillingDisplayTest.kt']
for p in paths:create('w11-pretest-'+Path(p).name+'.snapshot',(root/p).read_bytes())
init=(ref/'t15-native-red.init.gradle').read_bytes()
for group in ['dialog-red','display-red']:
    create('w11-'+group+'.init.gradle',init.replace(b't15-native-red',('w11-'+group).encode()))
policy=dict(status='HIGH frozen fixture pending; no outputs/source changes',planning_sha=sha(planning),methods={'TargetMillingBoundaryTest':20,'SniperMillingDisplayTest':18},
clarification='All Int conversions use exact two-sided Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble() guard on representedFloat promotedDouble. Signedfinite/zero canonical HUD/card remain ordinary, milling only requires positive. Card treats originalcanonical/conversion safety independently before suppliedtransityards; unusedInt transit0 is never rendered as unavailable actualrange.',
ordinary='Dialog rounds bothmetres/yards; Card truncatesmetres, retainsprovidedordinaryroundedYards. Dialog500m*1.09361f rounds547; HUD500.75m/.9144f rounds548. Default76.2cm/1.5MIL508m556yd. MOA50cm/1MOA1718.875m1880yd. Slider3.43775->3.4 yields505.55147f +/- .001f; analytic50cm/3.43775MOA500m is not actualslider fixture.',
large_scientific='Locale.US %.3e. Literal3.000e+09 /3.281e+09 and3.000e+37 /3.281e+37. Stored3.2e38f prints3.200e+38; divideby .9144Double prints3.500e+38. Negative signs retained. OriginalFloat values detailed below independent before outputs.',
stored_float={str(x):f32(x) for x in [3e9,3e37,3.2e38]},independent_large_yards={str(x):f32(x)/.9144 for x in [3e9,3.2e38]},
invalid='Em dash literal existingUnicode symbol, no newstringresourcekeys. Distinct malformed/blank/NaN/+Inf/-Inf/zero/negative/finalFloatOverflow/finalFloatZeroUnderflow dialog methods. Each invalidfirst assertsunavailable beforeconfirm, later callbacks/dismiss GREENcoverage iffirstfails; individually attribute actual baseline. Native HUD NaN may crashbeforeheader. Invalidrecovery samecomposition, always-dismiss, exactly10noapply,11apply controls.',
native='SDK34 desktop Robolectric existinglibraries actualcomposables. Dialog800x900dp; Card/defaultHUD400x900dp; methodoverride900x600dp foractualLandscape. NativeHudcallback uses slideridentifiedrangeStart.2 to avoid backgroundHUDslider, current UpdateDistance500 thenSetMillingDialogVisible(false) actions. DirectCardheader/iconcallback controls. No actualdevice/IMEgesture/timingallocation/fieldoptics/DI claims.',
lineage='Fixtures need no observation/helper seam; production remains snapshotexact before actualRED. Existingfixture assertions/tolerances byte-identical afterrepair. FreshinvocationCREATE_NEW diagnostics for eachclass, archiveXML immediately. SourceprepHIGH afterRED mandatory.')
create('w11-predeclared-native-policy.json',(json.dumps(policy,indent=2)+'\n').encode())
names=['w11-pretest-'+Path(p).name+'.snapshot' for p in paths]+['w11-dialog-red.init.gradle','w11-display-red.init.gradle','w11-predeclared-native-policy.json','w11-freeze-pretest.py','w11-planning-review-packet.json']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes()))for n in names]+[dict(path=p,sha256=sha((root/p).read_bytes())) for p in paths]
create('w11-pretest-review-packet.json',(json.dumps(dict(status='HIGHpretestpending; sourceunchanged; testsNOT_RUN',pinned_files=pins),indent=2)+'\n').encode())
print(sha((ref/'w11-pretest-review-packet.json').read_bytes()),len(pins))
