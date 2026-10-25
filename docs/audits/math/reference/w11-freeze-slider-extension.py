from pathlib import Path
import hashlib,json
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
p='app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperMillingDisplayTest.kt';b=(root/p).read_bytes()
old=(ref/'w11-native-pretest-SniperMillingDisplayTest.kt.snapshot').read_bytes()
start=b.index(b'    @Test fun invalidSliderPresentationRetainsCanonicalStateAndRecoversWithoutEmission()')
inverse=b[:start]+b'}\n';inverse=inverse.replace(b'import androidx.compose.runtime.mutableStateOf\n',b'');assert inverse==old
create('w11-slider-pretest-SniperMillingDisplayTest.kt.snapshot',b)
init=(ref/'w11-dialog-red.init.gradle').read_bytes();create('w11-slider-extension-red.init.gradle',init.replace(b'w11-dialog-red',b'w11-slider-extension-red'))
policy=dict(status='HIGHnarrowSliderextensionpending; no productionfix',authorization='Root expands ONLY EngagementRangeCard Slider.value span: everyfiniteFloat unchanged; nonfinite only ->existingrangeStart25f presentation. Existing25..2000range/onValueChange/signature/canonicalstate unchanged. No callback publication/fallbackwrite.',native_baseline='OriginaldirectCardNaN throwscurrentmustnotbeNaN inactualMaterialSlider, independently genuinepresentationRED. OriginalDisplay20/14retained,12header/roundRED plus1SliderRED and1HUDmillingidlefixturefailure. Newmethod meaningful FIRSTcoverage of callbackabsence/canonicalretention/recovery andactualslideraction; oldcompositionmayfailfirst andlaterchecksareGREENonly.',newmethod='MountcanonicalNaN, exactunavailableheader, noemittedcallbacks andcanonicalstillNaN; publicProgressBarRangeInfo25f/25..2000 confirms inertpresentation. Externallyrestore500f ->500m547yd, exactcanonicalbits, noemission. ActualpublicSetProgress650f producesonlycallback650f whilecanonical500bitsremain unchanged becauseowner doesnotapplycallback. No fakeinvalidcomputedpublication or domainrangeclaim.',lineage='Existing20methods byteexact; inverse deletesoneimport andoneaddedmethod; fixedviewportDialog21 preserved. SupplementalRED namedclass.method explicitmoduleapp underfreshinvocation, no entireclass rerun required. Sourceprep HIGH stillrequired beforefix; testdoesnotcertifydevice/IME/fullscreen/DI.',source_span='feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/EngagementRangeCard.kt exact old value = targetDistM, replacedonly withfinitepresentationguard after genuineRED/prepHIGH.')
create('w11-slider-extension-policy.json',(json.dumps(policy,indent=2)+'\n').encode())
names=['w11-slider-pretest-SniperMillingDisplayTest.kt.snapshot','w11-freeze-slider-extension.py','w11-slider-extension-policy.json','w11-slider-extension-red.init.gradle','w11-display-red-native.xml','w11-fixed-viewport-review-packet.json']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes()))for n in names]+[dict(path=p,sha256=sha(b))]
for x in json.loads((ref/'w11-planning-review-packet.json').read_bytes())['pinned_files']:assert sha((root/x['path']).read_bytes())==x['sha256']
create('w11-slider-extension-review-packet.json',(json.dumps(dict(status='HIGHpretestnarrowextensionpending; sourceunchanged',pinned_files=pins),indent=2)+'\n').encode());print(sha((ref/'w11-slider-extension-review-packet.json').read_bytes()),len(pins))
