from pathlib import Path
import hashlib,json,xml.etree.ElementTree as E
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
p='app/src/test/java/com/eli/ballisticspec/ui/sniper/MovingTargetSpeedLargeDisplayTest.kt';b=(root/p).read_bytes();create('w12-pretest-MovingTargetSpeedLargeDisplayTest.kt.snapshot',b)
transforms=json.loads((ref/'w12-repair-transforms.json').read_bytes())+json.loads((ref/'w12-ui-repair-transforms.json').read_bytes())
for t in transforms:
    current=(root/t['path']).read_bytes();assert sha(current)==t['before_sha256']
    proposal=(ref/('w12-repair-'+Path(t['path']).name+'.proposal')).read_bytes();assert sha(proposal)==t['after_sha256']
    for r in reversed(t['replacements']):
        assert proposal.count(r['after'].encode())==1;proposal=proposal.replace(r['after'].encode(),r['before'].encode())
    assert proposal==current
history=json.loads((ref/'w12-protected-history.json').read_bytes())['pinned_files']
for pin in history:assert sha((root/pin['path']).read_bytes())==pin['sha256']
results=[]
for stage in ['w12-vm-red','w12-display-red','w12-display-red-dialog']:
    results.append(dict(stage=stage,**E.parse(ref/(stage+'.xml')).getroot().attrib,native_exit=json.loads((ref/(stage+'-exit.json')).read_bytes())['native_exit'],actual_false_compilers=len(list(ref.glob(stage+'-executed*.json')))))
pins=[dict(path=str(q.relative_to(root)).replace('\\','/'),sha256=sha(q.read_bytes()))for q in sorted(ref.iterdir())if q.is_file()and q.name.startswith('w12-')]
pins += [dict(path=p,sha256=sha(b)),dict(path='feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/MovingTargetStopwatchTest.kt',sha256=sha((root/'feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/MovingTargetStopwatchTest.kt').read_bytes())),dict(path='app/src/test/java/com/eli/ballisticspec/ui/sniper/MovingTargetSpeedDisplayTest.kt',sha256=sha((root/'app/src/test/java/com/eli/ballisticspec/ui/sniper/MovingTargetSpeedDisplayTest.kt').read_bytes()))]
create('w12-repair-review-packet.json',(json.dumps(dict(pinned_files=pins,transforms=transforms,results=results,protected_history_checked=len(history),qualifications=dict(baseline='VM18/15genuinefail3controls; nativeinitial7fail6hostdiagnosticblocked1unitRED; correctednative7/5genuineFAIL2controls, actualdialog560x456 density1 HUD720x1200. NaNSlidernoexception,finitefallback/representabilitypreventive; recoverycaptionRED.',preserved='Publicconstructors/wrapper signatures/actions/state/schema/persistedunits/solver/otherW11source/constants/50ms/>.1Apply/broadside90/RESET0; exact fullfile inverse for threeproposedfiles; all4085inheritedreferenceleavesunchanged.',performance='O(1)tickerandestimatebyinspection;existingCAS/locks/listworkandformattextcostnotmeasured;timing/allocationNOT_RUN.',new_large_fixture='Fresh FIRST boundary one direct nativeclass, independentfiniteconversioninvariant before source. AwaitHIGHbaselineexecution then sourceapproval. Not physicalspeedplausibility.'),policy='SynchronousmonotonicSTART/STOP/privateLongcarry/generationrunningguards; inputrefreshinsideexistingatomictransforms; guardedfreshstoppedApply; finitepositiveR/angle and >50ms, supportedMIL/MOA and finalFloatpositivefinite; invalidNaNexceptRESET0. Safe unavailablenumeric/actualunitsharedstrings/.5presentationonlySlider. OverflowauxdisplaypromotedwithrepresentedFloatfactors,ordinaryFloatproductsretained.'),indent=2)+'\n').encode());print(sha((ref/'w12-repair-review-packet.json').read_bytes()),len(pins))
