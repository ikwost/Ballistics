from pathlib import Path
import hashlib,json
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
p='app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperMillingDisplayTest.kt';b=(root/p).read_bytes();old=(ref/'w11-slider-pretest-SniperMillingDisplayTest.kt.snapshot').read_bytes()
start=b.index(b'    @Test fun hudExistingPresetPublishesFiveHundredEightMetersAndDismisses()');assert b[:start]+b'}\n'==old
create('w11-preset-pretest-SniperMillingDisplayTest.kt.snapshot',b)
init=(ref/'w11-dialog-red.init.gradle').read_bytes();create('w11-preset-native-before.init.gradle',init.replace(b'w11-dialog-red',b'w11-preset-native-before'))
policy=dict(status='HIGHfirstintegrationpending; nativecustomstillSTOPPED',reference='ActualsamepublicHUD+dialoginitialstandardpreset76.2cm/1.5MIL508m, dialogyard1.09361f556yd. NativepublicEngageRangeclick ->actions exactUpdateDistance508 thenSetMillingDialogVisible(false). FIRSTintegrationcontrol, not repairRED nor originalCustom500oracle. NoCustomselection/text/viewportchange; no nativeDialog retry.',lineage='Newonepresetmethod only; inverse deletesmethod byteexact142891 Sliderfixture21. AlloriginalCustom500fixtures/history preserved. GreenlaterDisplayclass explicitly excludesONLYhudMillingAppliesCanonicalMetersAndDismissAction becausepre-existingdesktopCustomidle, withHIGH-approved Testfilter exclusion visible innewinvocationpolicy/log, not mathfailure suppression. Allother21methodsincluding12headerRED/SliderRED/sixoriginalcontrols/newcallbackandpreset coverage executed; no Displayall22GREENclaim.',limits='Custompublictext/IME/layout/softwareharnessUNVERIFIED, physicaldeviceTODOaftersoftware. Nativepresetdoesnotcertifyinvalidcustomcallback. PurehelperFIRST/sourceequivalentlegacykernelmathcoverage separate.',exclusion_method='com.eli.ballisticspec.ui.sniper.SniperMillingDisplayTest.hudMillingAppliesCanonicalMetersAndDismissAction')
create('w11-preset-integration-policy.json',(json.dumps(policy,indent=2)+'\n').encode())
names=['w11-preset-pretest-SniperMillingDisplayTest.kt.snapshot','w11-preset-native-before.init.gradle','w11-preset-integration-policy.json','w11-freeze-preset-integration.py','w11-slider-extension-review-packet.json','w11-mechanical-extraction-review-packet.json']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes()))for n in names]+[dict(path=p,sha256=sha(b))]
create('w11-preset-integration-review-packet.json',(json.dumps(dict(status='HIGHpresetFIRST/exclusionpolicypending; sourceunchanged',pinned_files=pins),indent=2)+'\n').encode());print(sha((ref/'w11-preset-integration-review-packet.json').read_bytes()),len(pins))
