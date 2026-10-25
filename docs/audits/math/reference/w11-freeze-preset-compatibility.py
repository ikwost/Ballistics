from pathlib import Path
import hashlib,json,struct
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
p='feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TargetMillingDialog.kt';old=(root/p).read_bytes();assert old==(ref/'w11-repair-TargetMillingDialog.kt.proposal').read_bytes()
before=b'    return if (representedMeters.isFinite() && representedMeters > 0f) representedMeters else Float.NaN\n'
after=b'''    if (!representedMeters.isFinite() || representedMeters <= 0f) return Float.NaN
    if (!isCustom) {
        // Preserve ordinary stored-preset Float arithmetic after validation; promote unsafe intermediates.
        val presetRangeMeters = (presetHeightCm * if (isMilUnit) 10f else 34.3775f) / measuredSubtension
        if (presetRangeMeters.isFinite() && presetRangeMeters > 0f) return presetRangeMeters
    }
    return representedMeters
'''
assert old.count(before)==1;proposal=old.replace(before,after);assert proposal.replace(after,before)==old
create('w11-preset-compatibility-TargetMillingDialog.kt.proposal',proposal)
test='feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/components/TargetMillingRangeBoundaryTest.kt';b=(root/test).read_bytes()
new=b'    @Test fun overflowingPresetFloatNumeratorRetainsValidatedDoubleFallback() {\n        assertEquals(3e38f, calculateTargetMillingRange("bad", false, 3e38f, 10f, true), 3e32f)\n    }\n'
assert b.replace(new,b'')==(ref/'w11-pretest-TargetMillingRangeBoundaryTest.kt.snapshot').read_bytes();create('w11-preset-compatibility-helper-fixture.snapshot',b)
f32=lambda x:struct.unpack('!f',struct.pack('!f',x))[0]
stored=f32(76.2);legacy=f32(f32(stored*10)/f32(1.5));promoted=f32(stored*10/1.5)
policy=dict(status='HIGHpresetcompatibilitypending; proposalNOTapplied; firstGREENfailurepreserved',analytical_reference=dict(stored_preset_float_cm=stored,old_float_numerator=f32(stored*10),old_float_final_m=legacy,promoted_double_range_m=stored*10/1.5,promoted_final_float_m=promoted),reason='NativeFIRST existing-preset integration frozenexact508 callback alreadyPASS before sourcefix; firstGREEN Double-promotion changes storedpresetbits507.99997 andfails thisunchangedoracle. No output/assertion/tolerance tuning. Preserveordinary presetFloat result only AFTER successful sharedDouble/finalFloat validation, unsafe Floatpreset intermediate retains promotedDouble fallback. Custom ALWAYS Double, malformedcustom nofallback, noIntcap, no guardrelaxation.',source='One unique finalkernelreturn span only. SameFloat factor/order asoldpresetkernel. Existing original3sourceapprovedproposals preserved. Inverse to current7357E502... source byteexact; layout/action/format/Slider/units unchanged.',fixtures='Original26helper cases immutable; extra preset3e38Floatheight/10MIL control new FIRSTcoverage verifies unsafelegacyFloat numeratorstillusesvalidatedDoublefinite3e38, tolerance3e32. Already-promotedcurrentkernel shouldPASS thisnewcase; not anotheroldRED. NativeDisplay22 unchangedF154snapshot, exact508 actionoracle retained. Allgenuineheader/Slidercases included; Customidleexcluded only.',gates='NewHIGH BEFOREsourcecompatapply. Re-run27helperGREEN, unchangedDisplay21of22GREEN and wholeSniperVMcompat afterfinalsource ifpriorVMoldcompiledqualified. FreshCREATE_NEW invocationprefixes/no nativeCustomretry.')
create('w11-preset-compatibility-policy.json',(json.dumps(policy,indent=2)+'\n').encode())
init=(ref/'w11-helper-green.init.gradle').read_bytes();create('w11-helper-final-green.init.gradle',init.replace(b'w11-helper-green',b'w11-helper-final-green'));create('w11-preset-fallback-first.init.gradle',init.replace(b'w11-helper-green',b'w11-preset-fallback-first'));create('w11-viewmodel-final-compat.init.gradle',init.replace(b'w11-helper-green',b'w11-viewmodel-final-compat'))
native=(ref/'w11-display-green.init.gradle').read_bytes();create('w11-display-final-green.init.gradle',native.replace(b'w11-display-green',b'w11-display-final-green'))
names=['w11-freeze-preset-compatibility.py','w11-preset-compatibility-TargetMillingDialog.kt.proposal','w11-preset-compatibility-helper-fixture.snapshot','w11-preset-compatibility-policy.json','w11-helper-final-green.init.gradle','w11-preset-fallback-first.init.gradle','w11-display-final-green.init.gradle','w11-viewmodel-final-compat.init.gradle','w11-helper-green.xml','w11-helper-green-helper-output.txt','w11-display-green.xml','w11-display-green-helper-output.txt','w11-display-green-explicit-exclusion.json','w11-preparation-review-packet.json','w11-preparation-preset-review-packet.json']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes()))for n in names]+[dict(path=p,sha256=sha(old)),dict(path=test,sha256=sha(b)),dict(path='app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperMillingDisplayTest.kt',sha256=sha((root/'app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperMillingDisplayTest.kt').read_bytes()))]
create('w11-preset-compatibility-review-packet.json',(json.dumps(dict(status='HIGHcompatibilityamendmentpending; assertionsunchanged',pinned_files=pins),indent=2)+'\n').encode());print(sha((ref/'w11-preset-compatibility-review-packet.json').read_bytes()),len(pins),policy['analytical_reference'])
