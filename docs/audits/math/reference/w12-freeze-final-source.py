from pathlib import Path
import hashlib,json,subprocess,difflib,xml.etree.ElementTree as E
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
ts=json.loads((ref/'w12-repair-amended-transforms.json').read_bytes());proof=[]
for t in ts:
    current=(root/t['path']).read_bytes();assert sha(current)==t['after_sha256'];assert current==(ref/t['proposal']).read_bytes()
    inverse=current
    for r in reversed(t['replacements']):
        assert inverse.count(r['after'].encode())==1;inverse=inverse.replace(r['after'].encode(),r['before'].encode())
    assert sha(inverse)==t['before_sha256']
    if Path(t['path']).name=='SniperViewModel.kt':
        assert inverse==(ref/'w12-seam-SniperViewModel.kt.proposal').read_bytes()
        a=inverse.index(b'internal interface MovingTargetClock');b=inverse.index(b'/**\n * MVI ViewModel',a)
        inverse=inverse[:a]+inverse[b:]
        line=b'    internal var stopwatchClock: MovingTargetClock = AndroidMovingTargetClock\n';assert inverse.count(line)==1;inverse=inverse.replace(line,b'')
        assert inverse.count(b'stopwatchClock.wallTimeMillis() -')==2;inverse=inverse.replace(b'stopwatchClock.wallTimeMillis() -',b'System.currentTimeMillis() -')
    baseline=(ref/('w12-baseline-'+Path(t['path']).name+'.snapshot')).read_bytes();assert inverse==baseline
    create('w12-final-'+Path(t['path']).name+'.snapshot',current)
    create('w12-owned-'+Path(t['path']).name+'.diff',''.join(difflib.unified_diff(baseline.decode().splitlines(True),current.decode().splitlines(True),fromfile='before/'+t['path'],tofile='after/'+t['path'])).encode())
    proof.append(dict(path=t['path'],original_sha256=sha(baseline),final_sha256=sha(current),full_inverse_original_exact=True))
fixtures=[('feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/MovingTargetStopwatchTest.kt','w12-pretest-MovingTargetStopwatchTest.kt.snapshot'),('app/src/test/java/com/eli/ballisticspec/ui/sniper/MovingTargetSpeedDisplayTest.kt','w12-dialog-measurement-MovingTargetSpeedDisplayTest.kt.proposal'),('app/src/test/java/com/eli/ballisticspec/ui/sniper/MovingTargetSpeedLargeDisplayTest.kt','w12-pretest-MovingTargetSpeedLargeDisplayTest.kt.snapshot')]
for p,n in fixtures:assert (root/p).read_bytes()==(ref/n).read_bytes()
results=[]
for stage,n in [('w12-vm-green',18),('w12-display-green',7),('w12-large-green',1),('w12-vm-compat',33),('w12-async-compat',20)]:
    r=E.parse(ref/(stage+'.xml')).getroot();assert int(r.attrib['tests'])==n and all(r.attrib[k]=='0'for k in ['failures','errors','skipped'])
    code=json.loads((ref/(stage+'-exit.json')).read_bytes())['native_exit'];assert code==0
    records=list(ref.glob(stage+'-executed*.json'));assert records
    for p in records:assert json.loads(p.read_bytes())['incremental'] is False
    results.append(dict(stage=stage,**r.attrib,native_exit=code,actual_doFirst_false=len(records)))
history=json.loads((ref/'w12-protected-history.json').read_bytes())['pinned_files']
for pin in history:assert sha((root/pin['path']).read_bytes())==pin['sha256'],pin['path']
protected=[]
packet=json.loads((ref/'w11-final-source-review-packet.json').read_bytes())
for pin in packet['pinned_files']:
    p=pin['path']
    if p.startswith('docs/audits/math/reference/') or p.endswith('SniperHudScreen.kt'):continue
    assert sha((root/p).read_bytes())==pin['sha256'],p
    protected.append(p)
assert (ref/'w12-baseline-SniperHudScreen.kt.snapshot').read_bytes()==(ref/'w11-final-SniperHudScreen.kt.snapshot').read_bytes()
owned=[t['path']for t in ts]+[p for p,n in fixtures]
r=subprocess.run(['git','diff','--check','--',*owned],cwd=root,capture_output=True);assert r.returncode==0
create('w12-source-diff-check.txt',r.stdout+r.stderr);create('w12-source-diff-check-exit.json',(json.dumps(dict(native_exit=r.returncode,scope=owned))+'\n').encode())
qualified=dict(baseline='VM18/15genuinefirstassertionfail3controls; initialnative7fail includes6outerhostdiagnosticblocked productNOT_RUN +1unitRED; correctednative7/5genuinefail2controls. NaNSlider .5/noemit/invalidcanonical compatibility passes beforecaptionRED. Laterassertionsafterfirstfailure areGREEN-only; no claimallindividualvariantsRED. Fresh metricFloatMAX1genuineauxInfinityRED.',green='Unchanged VM18/native7/large1 + existingVM33/Async20 =79 actualPASS; no oracle/tolerance/source adjustment after approvedapplication. Actualnativeordinarydialog560x456 density1/HUD720x1200; largefirst560x484 ->green560x540 duefiniteformattedtext,displaynodeassertIsDisplayed. Layoutcodeunchanged; imperiallargeconversion sourceinspectiononly.',preserved='Publicconstructor/wrapper/state/actions/schema/persistedunits/solver/rounded1000/3437.75/50ms/>.1Apply/broadside90/RESET0; originalSlider.value/callback retained. Existinghardcodedtitle/prose remainslocalizationgap; no newresource. W11othercurrent sources/fixtures exact; HUDW11baselineexact andoutsideownedmovingtransformsfullinverse. All4085inheritedreferenceleavesimmutable.',limits='Boundedsoftwaremodelconformance,notfieldmeasurement/angleoptics/solverleadaccuracy. LongcarrykeepsobservedmswhilepublicFloatsecondsstillloseslongdurationdetail. Deviceprecision/lifecycle/startstop/background/actualBLETODOaftersoftware;noADB/emulator/device. DIundernativeKoinbypass, timing/allocationNOT_RUN;O(1)estimate/tickerinspection doesnotmeasurecost/lockcontention/CAS/list/formattingwork.')
create('w12-final-source-results.json',(json.dumps(dict(results=results,total_selected_final=79,compiler_false_records=sum(x['actual_doFirst_false']for x in results),source_proof=proof,fixtures_exact=True,protected_history_checked=len(history),protected_W11_current=protected,qualification=qualified),indent=2)+'\n').encode())
pins=[dict(path=str(p.relative_to(root)).replace('\\','/'),sha256=sha(p.read_bytes()))for p in sorted(ref.iterdir())if p.is_file()and p.name.startswith('w12-')]+[dict(path=p,sha256=sha((root/p).read_bytes()))for p in owned]
create('w12-final-source-review-packet.json',(json.dumps(dict(status='W12W18boundedsource/testHIGHpending',pinned_files=pins,results=results,total_selected_final=79,source_proof=proof,qualification=qualified,protected_history_checked=len(history),protected_W11_current=protected),indent=2)+'\n').encode());print(sha((ref/'w12-final-source-review-packet.json').read_bytes()),len(pins),sum(x['actual_doFirst_false']for x in results))
