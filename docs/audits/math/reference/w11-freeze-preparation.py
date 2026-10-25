from pathlib import Path
import hashlib,json,xml.etree.ElementTree as E
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
base='feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/'
paths=[base+'components/TargetMillingDialog.kt',base+'SniperHudScreen.kt',base+'components/EngagementRangeCard.kt']
transforms=[]
def propose(p,replacements):
    old=(root/p).read_bytes();post=old
    for before,after in replacements:
        before=before.encode() if isinstance(before,str) else before;after=after.encode() if isinstance(after,str) else after
        assert post.count(before)==1,(p,before[:70]);post=post.replace(before,after)
    inverse=post
    for before,after in reversed(replacements):
        before=before.encode() if isinstance(before,str) else before;after=after.encode() if isinstance(after,str) else after
        assert inverse.count(after)==1,(p,after[:70]);inverse=inverse.replace(after,before)
    assert inverse==old
    leaf=Path(p).name;create('w11-preparation-before-'+leaf+'.snapshot',old);create('w11-repair-'+leaf+'.proposal',post)
    transforms.append(dict(path=p,before_sha256=sha(old),proposal_sha256=sha(post),inverse='Each exactunique authorized replacement reversed to priorcurrent source byteexact',replacements=[dict(before=before.decode() if isinstance(before,bytes) else before,after=after.decode() if isinstance(after,bytes) else after)for before,after in replacements]))
oldhelper=(ref/'w11-mechanical-helper.snapshot').read_bytes()
newhelper='''
internal fun calculateTargetMillingRange(
    customHeightCmText: String,
    isCustom: Boolean,
    presetHeightCm: Float,
    measuredSubtension: Float,
    isMilUnit: Boolean
): Float {
    val effectiveHeightCm = if (isCustom) customHeightCmText.toDoubleOrNull() else presetHeightCm.toDouble()
    if (effectiveHeightCm == null || !effectiveHeightCm.isFinite() || effectiveHeightCm <= 0.0 ||
        !measuredSubtension.isFinite() || measuredSubtension <= 0.05f
    ) return Float.NaN

    // Retain the declared MIL and rounded MOA angular relations in metres.
    val numerator = effectiveHeightCm * if (isMilUnit) 10.0 else 34.3775
    if (!numerator.isFinite() || numerator <= 0.0) return Float.NaN
    val rangeMeters = numerator / measuredSubtension.toDouble()
    if (!rangeMeters.isFinite() || rangeMeters <= 0.0) return Float.NaN
    val representedMeters = rangeMeters.toFloat()
    return if (representedMeters.isFinite() && representedMeters > 0f) representedMeters else Float.NaN
}
'''
yards='    val calculatedRangeYards = calculatedRangeMeters * 1.09361f\n'
formatter='''

    fun roundedRangeLabel(value: Float, promotedValue: Double = value.toDouble()): String {
        if (!calculatedRangeMeters.isFinite() || calculatedRangeMeters <= 0f) return "—"
        return if (value.isFinite() && value.toDouble() in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble()) {
            value.roundToInt().toString()
        } else {
            String.format(Locale.US, "%.3e", promotedValue)
        }
    }
    val metersLabel = roundedRangeLabel(calculatedRangeMeters)
    val yardsLabel = roundedRangeLabel(calculatedRangeYards, calculatedRangeMeters.toDouble() * 1.09361)
'''
propose(paths[0],[('import kotlin.math.roundToInt','import java.util.Locale\nimport kotlin.math.roundToInt'),(oldhelper,newhelper),(yards,yards+formatter),('if (calculatedRangeMeters > 10f)','if (calculatedRangeMeters.isFinite() && calculatedRangeMeters > 10f)'),('"${calculatedRangeMeters.roundToInt()}m (${calculatedRangeYards.roundToInt()} yd)"','"${metersLabel}m (${yardsLabel} yd)"'),('"${calculatedRangeYards.roundToInt()} yd (${calculatedRangeMeters.roundToInt()} m)"','"${yardsLabel} yd (${metersLabel} m)"')])
oldhud='''    val targetDistYards = UnitConverterUtil.convertMetersToYards(targetDistM).roundToInt()
    val targetDistDisplay = if (isMetric) targetDistM.roundToInt() else targetDistYards
'''
newhud='''    val targetDistYardsValue = UnitConverterUtil.convertMetersToYards(targetDistM)
    // Existing Int props are transit values only; the card formats unsafe values from canonical metres.
    val targetDistYards = if (targetDistYardsValue.isFinite() &&
        targetDistYardsValue.toDouble() in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble()
    ) targetDistYardsValue.roundToInt() else 0
    val targetDistDisplay = if (isMetric) {
        if (targetDistM.isFinite() && targetDistM.toDouble() in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble()) {
            targetDistM.roundToInt()
        } else 0
    } else targetDistYards
'''
propose(paths[1],[(oldhud,newhud)])
oldcard='                val primaryLabel = if (isMetric) "${targetDistM.toInt()} m (${targetDistYards} yd)" else "${targetDistYards} yd (${targetDistM.toInt()} m)"\n'
newcard='''                val metersLabel = when {
                    !targetDistM.isFinite() -> "—"
                    targetDistM.toDouble() in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble() -> targetDistM.toInt().toString()
                    else -> String.format(Locale.US, "%.3e", targetDistM.toDouble())
                }
                val ordinaryYards = UnitConverterUtil.convertMetersToYards(targetDistM)
                val yardsLabel = when {
                    !targetDistM.isFinite() -> "—"
                    ordinaryYards.isFinite() && ordinaryYards.toDouble() in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble() -> targetDistYards.toString()
                    else -> String.format(Locale.US, "%.3e", targetDistM.toDouble() / 0.9144)
                }
                val primaryLabel = if (isMetric) "$metersLabel m ($yardsLabel yd)" else "$yardsLabel yd ($metersLabel m)"
'''
propose(paths[2],[('import com.eli.ballisticspec.domain.util.UnitConverterUtil','import com.eli.ballisticspec.domain.util.UnitConverterUtil\nimport java.util.Locale'),(oldcard,newcard),('                value = targetDistM,','                value = if (targetDistM.isFinite()) targetDistM else 25f,')])
cases=[]
for n in ['w11-helper-red.xml','w11-display-red-native.xml','w11-slider-extension-red.xml','w11-dialog-red-fixed.xml']:
    r=E.parse(ref/n).getroot();methods=[]
    for t in r.findall('testcase'):
        f=t.find('failure');methods.append(dict(name=t.attrib['name'],result='PASS' if f is None else f.attrib['type'],first='' if f is None else(f.text or '').splitlines()[0]))
    cases.append(dict(artifact=n,summary=r.attrib,methods=methods))
create('w11-preparation-transforms.json',(json.dumps(transforms,indent=2)+'\n').encode())
policy=dict(status='HIGHrepairpreparationpending; only approvedmechanicalseam applied',actual_baselines=cases,
attribution='Helper26/17actuallegacy-kernel failures/9PASS, FIRSThelpercoverage over reviewedexact oldkernel extraction; true3e38*10 overflow producesInfinity vsfinite3e38, tiny1e-46 oldparsezero. KernelNaN alreadyPASS, nativeNaNdisplay/separateSliderfail genuine. NativeDisplay20/14failure=12header-rounddefects+1SliderNaNdefect+1Customidleharnessfailure, sixcontrolsPASS. NewSlider1/1genuineNaNcompositionexception; state/callbackrecoverylaterGREENonly. NativeCustom3runtimehosthypothesesfailed; stoproute, no publicCustomcallbackRED or full40GREEN.',
approved_scope='Threefinalsourcefiles only: TargetDialoginternalkernel/format/currentconfirm+Localeimport; HUDexistingdistanceformatspan; Cardheader+Localeimport AND rootexplicitexistingSlider.value nonfiniteonly25f presentationguard. APIs/actionmodels/stringsresources/storage/layout/finiteSlider/units/presets/quantization/truethreshold/always-dismiss unchanged. OriginalCallback500Customtest preservedUNVERIFIED.',
numerical_policy='FinitepositiveDoubleheight/numerator/range andfiniteangle>.05f; positivefinitefinalFloatmetres. InvalidsentinelNaN internalonly; no fallback76.2 for invalidcustom. Supportvalidhuge noIntcap andsubnormalFloatMIN. Keep MIL10/MOA34.3775; canonicalunits unchanged. Meter/Yard display usesexacttwo-sidedIntDoubleguard, existingordinaryround/truncation; finiteunsafe scientificallyLocaleUS3digits, nonfinite emdash. DialogordinaryFloatyard1.09361f, largeDouble1.09361; HUD/Cardordinaryconverter/.9144f, largeDouble/.9144 distinct. Transit0 neverrendered forunsafe conversion.',
fixed_verification='Same26helperassertions/tolerancesGREEN. NativeDisplay22 currentmethods with HIGH-approved exclusionONLYexact originalCustomidle method ->21executed; allnumericalfailuresincluded. Independently frozenpresetHUD508 FIRSTbaseline thenGREEN, no replacementofCustom500oracle. ExistingSniperViewModelTest wholeclasscompat800/100000 controls, no solver/statechanges. NativeCustomDialog21 NOT_RUN/UNVERIFIED afterstoppedhostroute. DIunderappbypassNOT_RUN, selectedvsactualcompiler recordsseparate. Device/IME/optical/timingallocationNOT_RUN/TODO.',
cost='Constant arithmetic perrange; textparse/formatlengthdependent. No sampled solver/Canvas/persistencechanges. No runtimeallocation/speedaccuracyclaims.')
create('w11-preparation-policy.json',(json.dumps(policy,indent=2)+'\n').encode())
helperinit=(ref/'w11-helper-red.init.gradle').read_bytes();create('w11-helper-green.init.gradle',helperinit.replace(b'w11-helper-red',b'w11-helper-green'));create('w11-viewmodel-compat.init.gradle',helperinit.replace(b'w11-helper-red',b'w11-viewmodel-compat'))
native=(ref/'w11-dialog-red.init.gradle').read_bytes().replace(b'w11-dialog-red',b'w11-display-green')
native+=b'''
// Explicit HIGH-approved exclusion: stopped desktop Custom/IME idling route only.
gradle.afterProject { project ->
    if (project.path == ':app') {
        project.tasks.withType(org.gradle.api.tasks.testing.Test).configureEach { task ->
            def excluded = 'com.eli.ballisticspec.ui.sniper.SniperMillingDisplayTest.hudMillingAppliesCanonicalMetersAndDismissAction'
            task.filter.excludeTestsMatching(excluded)
            task.doFirst {
                writeNew(prefix + '-explicit-exclusion', [task: task.path, excluded_method: excluded,
                    reason: 'Preserved actual baseline AppNotIdle; Custom native route stopped after three host hypotheses; UNVERIFIED, no full22GREEN claim',
                    actual_exclude_patterns: task.filter.excludePatterns])
                task.logger.quiet("W11_EXPLICIT_HARNESS_EXCLUSION ${excluded}; Custom native route UNVERIFIED")
            }
        }
    }
}
'''
create('w11-display-green.init.gradle',native)
names=['w11-freeze-preparation.py','w11-preparation-transforms.json','w11-preparation-policy.json','w11-helper-red.xml','w11-display-red-native.xml','w11-slider-extension-red.xml','w11-dialog-red-fixed.xml','w11-helper-green.init.gradle','w11-display-green.init.gradle','w11-viewmodel-compat.init.gradle','w11-mechanical-extraction-review-packet.json','w11-preset-integration-review-packet.json']
names += ['w11-preparation-before-'+Path(p).name+'.snapshot' for p in paths]+['w11-repair-'+Path(p).name+'.proposal' for p in paths]
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes()))for n in names]+[dict(path=p,sha256=sha((root/p).read_bytes()))for p in paths]
for test in ['feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/components/TargetMillingRangeBoundaryTest.kt','app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperMillingDisplayTest.kt','app/src/test/java/com/eli/ballisticspec/ui/sniper/TargetMillingBoundaryTest.kt']:pins.append(dict(path=test,sha256=sha((root/test).read_bytes())))
create('w11-preparation-review-packet.json',(json.dumps(dict(status='HIGHrepairpending; no calculation/displayfixyet',pinned_files=pins),indent=2)+'\n').encode());print(sha((ref/'w11-preparation-review-packet.json').read_bytes()),len(pins))
