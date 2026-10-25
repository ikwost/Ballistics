from pathlib import Path
import hashlib,json,subprocess,difflib,xml.etree.ElementTree as E
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
ts=json.loads((ref/'w11-preparation-transforms.json').read_bytes());proof=[]
for t in ts:
    current=(root/t['path']).read_bytes();first=current
    if Path(t['path']).name=='TargetMillingDialog.kt':
        assert current==(ref/'w11-preset-compatibility-TargetMillingDialog.kt.proposal').read_bytes()
        before=b'    return if (representedMeters.isFinite() && representedMeters > 0f) representedMeters else Float.NaN\n'
        after=b'''    if (!representedMeters.isFinite() || representedMeters <= 0f) return Float.NaN
    if (!isCustom) {
        // Preserve ordinary stored-preset Float arithmetic after validation; promote unsafe intermediates.
        val presetRangeMeters = (presetHeightCm * if (isMilUnit) 10f else 34.3775f) / measuredSubtension
        if (presetRangeMeters.isFinite() && presetRangeMeters > 0f) return presetRangeMeters
    }
    return representedMeters
'''
        assert first.count(after)==1;first=first.replace(after,before)
    assert first==(ref/('w11-repair-'+Path(t['path']).name+'.proposal')).read_bytes()
    inverse=first
    for r in reversed(t['replacements']):
        assert inverse.count(r['after'].encode())==1;inverse=inverse.replace(r['after'].encode(),r['before'].encode())
    assert sha(inverse)==t['before_sha256']
    if Path(t['path']).name=='TargetMillingDialog.kt':
        helper=(ref/'w11-mechanical-helper.snapshot').read_bytes();assert inverse.endswith(helper)
        inverse=inverse[:-len(helper)].replace((ref/'w11-mechanical-call.snapshot').read_bytes(),(ref/'w11-mechanical-old-span.snapshot').read_bytes())
    old=(ref/('w11-before-'+Path(t['path']).name+'.snapshot')).read_bytes();assert inverse==old
    proof.append(dict(path=t['path'],original_sha=sha(old),after_sha=sha(current),full_inverse_original_exact=True))
    create('w11-final-'+Path(t['path']).name+'.snapshot',current)
    create('w11-owned-'+Path(t['path']).name+'.diff',''.join(difflib.unified_diff(old.decode().splitlines(True),current.decode().splitlines(True),fromfile='before/'+t['path'],tofile='after/'+t['path'])).encode())
fixtures=[('feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/components/TargetMillingRangeBoundaryTest.kt','w11-preset-compatibility-helper-fixture.snapshot'),('app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperMillingDisplayTest.kt','w11-preset-pretest-SniperMillingDisplayTest.kt.snapshot'),('app/src/test/java/com/eli/ballisticspec/ui/sniper/TargetMillingBoundaryTest.kt','w11-viewport-precondition-TargetMillingBoundaryTest.kt.snapshot')]
for p,n in fixtures:assert (root/p).read_bytes()==(ref/n).read_bytes()
exits={'w11-dialog-red':5,'w11-dialog-red-approved':1,'w11-dialog-red-import':1,'w11-dialog-red-native':1,'w11-display-red-native':1,'w11-slider-extension-red':1,'w11-dialog-red-fixed':1,'w11-helper-red':1,'w11-preset-native-before':0,'w11-helper-green':0,'w11-display-green':1,'w11-viewmodel-compat':0,'w11-preset-fallback-first':0,'w11-helper-final-green':0,'w11-display-final-green':0,'w11-viewmodel-final-compat':0}
create('w11-observed-native-exits.json',(json.dumps(dict(provenance='Transcribed from observed actual tool stdout NATIVE_EXIT for each named helper invocation; wrapper outerexit0 is distinct. Logs preserve helper status/excerpts, not completeGradlestdout/stderr. AbortednativeDialog helper1/executor-1 qualifiedseparately.',native_exit_by_invocation=exits),indent=2)+'\n').encode())
results=[]
for stage,expected in [('w11-helper-final-green',27),('w11-display-final-green',21),('w11-viewmodel-final-compat',33)]:
    r=E.parse(ref/(stage+'.xml')).getroot();assert int(r.attrib['tests'])==expected and all(r.attrib[k]=='0' for k in ['failures','errors','skipped'])
    records=sorted(ref.glob(stage+'-executed*.json'))
    for p in records:assert json.loads(p.read_bytes())['incremental'] is False
    results.append(dict(stage=stage,**r.attrib,native_exit=exits[stage],actual_doFirst_false=len(records)))
excluded='com.eli.ballisticspec.ui.sniper.SniperMillingDisplayTest.hudMillingAppliesCanonicalMetersAndDismissAction'
actual=json.loads((ref/'w11-display-final-green-explicit-exclusion.json').read_bytes());assert actual['excluded_method']==excluded and actual['actual_exclude_patterns']==[excluded]
methods=[t.attrib['name'] for t in E.parse(ref/'w11-display-final-green.xml').getroot().findall('testcase')];assert 'hudMillingAppliesCanonicalMetersAndDismissAction' not in methods and 'hudExistingPresetPublishesFiveHundredEightMetersAndDismisses' in methods
protected=[]
for n in ['t15-final-source-review-packet.json','t15-documentation-review-packet.json']:
    b=(ref/n).read_bytes();packet=json.loads(b)
    for p in packet['pinned_files']:assert sha((root/p['path']).read_bytes())==p['sha256'],p['path']
    protected.append(dict(packet=n,sha256=sha(b),pins_checked=len(packet['pinned_files']),mismatches=0))
owned=[t['path'] for t in ts]+[p for p,n in fixtures]
r=subprocess.run(['git','diff','--check','--',*owned],cwd=root,capture_output=True);assert r.returncode==0
create('w11-source-diff-check.txt',r.stdout+r.stderr);create('w11-source-diff-check-exit.json',(json.dumps(dict(native_exit=r.returncode,scope=owned))+'\n').encode())
qual=dict(math='Original26 legacy-kernel FIRSTcases17fail9PASS ->26PASS unchangedoracles, plus newalready-supportedpresetoverflow FIRST1PASS ->final27PASS. Mechanical fullfile/bodyinverse established oldkernel sourceequivalence; no publicCustom callbackRED. FinalDoubleguards then finitepositive oldFloatpreset compatibility preserve exactnative508; customalwaysDouble/no default fallback/noIntcap.',native='OriginalDisplay20/14FAIL =12 header/rounding+1NaNSlidergenuine +1Customidlefixturefailure,6controlsPASS. Slider supplement1NaNexception thenrecovery/noemit/canonical/public650 assertionsGREENonly. Nativepreset FIRST1PASS; firstGREEN21/20PASS1exact508FAIL preserved; compatibility sourcefix withoutoraclechanges ->final21/21PASS selectedof22. Actualexactexclusion recorded; no all22/full40GREEN.',stopped='Three desktopCustom hypotheses legacy/native/fixed failed, lastfixedactual720preconditionpassedbeforeidle. Native6partial(5idle1skip)/14uncompleted afterboundedownedworkerabort; fixed1idle; no full21Dialogretry/fourthguess. Softwarecustomtext/callback/IME/layoutUNVERIFIED and physicaldeviceTODOaftersoftware.',preserved='Publicsignatures/actions/storedunits/MILMOAconstants/>.05angle/>10confirm/alwaysdismiss/sliderquantization/presets/layouts/finiteSlider callback canonicalstate/solver/resources/schemas/build files unchanged. Sourceexactoutside listedtransforms andmechanicalseam; original99/current102 history unchanged.',limits='Actual nameddesktopSDK34native display/control and purehelperreferences; no physicaloptical calibration/devicelifecycle/fontlocale/fullscreen/DIunderKoinbypass/timeallocation claims. O(1) arithmetic; parse/formattextdependent. VM33 includes existing800/100000 controls.')
create('w11-owned-repair-proof.json',(json.dumps(dict(source=proof,fixtures_exact_frozen=True,qualified=qual),indent=2)+'\n').encode());create('w11-final-source-results.json',(json.dumps(dict(results=results,total_selected_final=81,excluded_native_method=excluded,selected_native_methods=methods,qualification=qual,protected=protected),indent=2)+'\n').encode())
# Pin all fresh W11 artifacts, including baseline logs, selected/executed compiler proof and failed history.
names=sorted(p.name for p in ref.iterdir() if p.name.startswith('w11-') and p.is_file())
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes()))for n in names]+[dict(path=p,sha256=sha((root/p).read_bytes()))for p in owned]
create('w11-final-source-review-packet.json',(json.dumps(dict(status='W11boundedsource/testHIGHpending; nativeCustomUNVERIFIED',results=results,total_selected_final=81,qualification=qual,protected=protected,pinned_files=pins),indent=2)+'\n').encode());print(sha((ref/'w11-final-source-review-packet.json').read_bytes()),len(pins),[(x['stage'],x['tests'],x['actual_doFirst_false'])for x in results])
