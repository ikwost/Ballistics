from pathlib import Path
import hashlib,json
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
p='feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TargetMillingDialog.kt';old=(root/p).read_bytes();assert old==(ref/'w11-before-TargetMillingDialog.kt.snapshot').read_bytes()
begin=old.index(b'    val effectiveHeightCm = if (isCustom) {');end=old.index(b'    val calculatedRangeYards = calculatedRangeMeters * 1.09361f')
span=old[begin:end];call=b'    val calculatedRangeMeters = calculateTargetMillingRange(\n        customHeightCmText, isCustom, selectedPreset.heightCm, measuredSubtension, isMilUnit\n    )\n\n'
body=span.replace(b'selectedPreset.heightCm',b'presetHeightCm').replace(b'    val calculatedRangeMeters = if',b'    return if').rstrip(b'\n')
helper=b'\ninternal fun calculateTargetMillingRange(\n    customHeightCmText: String,\n    isCustom: Boolean,\n    presetHeightCm: Float,\n    measuredSubtension: Float,\n    isMilUnit: Boolean\n): Float {\n'+body+b'\n}\n'
proposal=old[:begin]+call+old[end:]+helper
assert proposal[:-len(helper)].replace(call,span)==old
assert body.replace(b'presetHeightCm',b'selectedPreset.heightCm').replace(b'    return if',b'    val calculatedRangeMeters = if')+b'\n\n'==span
create('w11-mechanical-TargetMillingDialog.kt.proposal',proposal);create('w11-mechanical-old-span.snapshot',span);create('w11-mechanical-call.snapshot',call);create('w11-mechanical-helper.snapshot',helper)
test='feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/components/TargetMillingRangeBoundaryTest.kt';create('w11-pretest-TargetMillingRangeBoundaryTest.kt.snapshot',(root/test).read_bytes())
init=(ref/'t15-metrics-compat.init.gradle').read_bytes();create('w11-helper-red.init.gradle',init.replace(b't15-metrics-compat',b'w11-helper-red'))
policy=dict(status='HIGHsource-equivalencepretestpending; proposalnotapplied; testsNOT_RUN',source=p,
equivalence='Exactly oldcustomString.toFloatOrNull?:76.2f or presetFloat. SameisCustom/isMil selection, measuredSubtension>.05f guard, Float10f/34.3775f multiplicationbeforeFloatdivision, else0f. Argumentevaluation reads same captured localvalues. Internal-only helperFloat API; no Double/guards/format/action/layout changes during seam. Bodyinverse restores oldspan byteexact; fullfileinverse removes appendedhelper/replacescall restores originalsnapshot byteexact. SameFloatinfinity/NaN/underflow/saturation downstream behavior.',
test='26FIRSThelpermethods, realnamedfeatureJUnittest afterapprovedseamapplication. No missinghelpercompileRED. Legacy-kernel reproduction via source-equivalent helper, NOTactualpublicDialogcustomcallbackRED. Nativecustomroute stoppedafter3hostfailures; labelsemantics unverified. InvalidfirstNaN sentinel assertions futuretargetpolicy, callbackstillunchanged. Genuineoldhelper failures attributable percase afterexecution; control methods alreadyPASS separately.',
references='Independentangularrelation50cm/1MIL500m;50/3.43775MOA500m analytical storedFloatangle .001 tolerance;50/1MOA1718.875m .001. 3e38cm*10/10=3e38m vs oldFloatnumeratorInf, expectedstoredFloat3e38 tolerance3e32. 3e37control isnotFloatnumeratoroverflow. 1e-46cm*10/1=1e-45m representedFloat.MIN_VALUE bits1, while oldparseFloatzero. NaNsentinel unavailable across finitepositiveheight/angle/finalFloat checks; originalthreshold>.05 remains. Exactly10/11controls preserve existing>10confirm meaning.',
cost='Extraction constantarithmetic, parsing remains textlengthdependent; no timingallocation/deviceaccuracy claims.',gates='HIGH exactsourceequivalence+frozenhelperfixtures BEFORE applymechanicalseam/execute. Then freezeactuallegacyhelperRED; formalHIGHrepairprep beforeDouble/finite/displaySliderfix. ExistinggenuineDisplay12RED/SliderRED preserved, nativeCustomUNVERIFIED and no full40GREENclaim.')
create('w11-mechanical-extraction-policy.json',(json.dumps(policy,indent=2)+'\n').encode())
names=['w11-freeze-mechanical-extraction.py','w11-mechanical-TargetMillingDialog.kt.proposal','w11-mechanical-old-span.snapshot','w11-mechanical-call.snapshot','w11-mechanical-helper.snapshot','w11-pretest-TargetMillingRangeBoundaryTest.kt.snapshot','w11-helper-red.init.gradle','w11-mechanical-extraction-policy.json','w11-dialog-red-fixed.xml','w11-dialog-red-fixed-helper-output.txt','w11-slider-extension-red.xml','w11-slider-extension-red-helper-output.txt']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes()))for n in names]+[dict(path=p,sha256=sha(old)),dict(path=test,sha256=sha((root/test).read_bytes()))]
create('w11-mechanical-extraction-review-packet.json',(json.dumps(dict(status='HIGHsource-equivalencepending; no sourcechange; nativecustomSTOPPED',pinned_files=pins),indent=2)+'\n').encode());print(sha((ref/'w11-mechanical-extraction-review-packet.json').read_bytes()),len(pins))
