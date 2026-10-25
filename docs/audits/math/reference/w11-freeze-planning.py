from pathlib import Path
import hashlib, json, subprocess
root=Path(__file__).resolve().parents[4]
ref=root/'docs/audits/math/reference'
sha=lambda b: hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with (ref/n).open('xb') as f: f.write(b)
paths=[
'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TargetMillingDialog.kt',
'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperHudScreen.kt',
'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/EngagementRangeCard.kt',
'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperHudLayouts.kt',
'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperInputDeck.kt',
'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperUiState.kt',
'feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModelTest.kt',
'core/model/src/main/java/com/eli/ballisticspec/core/model/UnitConverterUtil.kt']
sources=[]
for p in paths:
    b=(root/p).read_bytes(); n='w11-before-'+Path(p).name+'.snapshot'; create(n,b)
    sources.append(dict(path=p,sha256=sha(b),snapshot=n))
policy=dict(status='W11 formal planning; source/tests unchanged; native outputs NOT_RUN',date='2026-10-11',sources=sources,
scope='Only TargetMillingDialog calculation/display/current confirm span; SniperHudScreen existing distance-display calculation and milling callback span; EngagementRangeCard existing range-header formatting. Signatures/Int transit props/layout/slider/presets/actions/model/converter remain unchanged. Tests app native and analytical FIRST helper coverage only if authorized after genuine RED.',
policy='Custom text parses Double with no malformed fallback. Require finite positive height, finite subtension > existing .05f threshold, finite positive Double numerator/range, and positive finite final Float metres. Reject final Float overflow or zero underflow; support valid ranges beyond Int.MAX_VALUE. Keep10 and34.3775 MIL/MOA constants, actual slider .1 quantization, >10f apply, always dismiss, units/API/US parse. Do not cap canonical metres to Int.',
display='Ordinary dialog integer rounding retains existing Float operations/results wherever exact Int-safe. Guard exactDouble<=Int.MAX_VALUE before roundToInt. Large valid finite values display Locale.US %.3e scientific text; invalid display em dash. Dialog yards keep1.09361f ordinary multiplication, promoted Double1.09361 only on unsafe large route. HUD retains converter metres/.9144f ordinary results for safe values, guarded unused Int transit sentinel0 outside representable range; Card renders independently from original Float metres, preserves ordinary metres truncation and ordinary supplied yards, uses promoted Double metres/.9144 on unsafe large route. Transit Int props currently only feed Card, source-inspected. No misleading saturated Int text.',
references=dict(provenance='Independent declared angular relation; analytical conformance only, no measured optical accuracy',mil='50 cm /1 MIL =500m +/- .001m',moa='50cm /3.43775MOA=500m analytic ONLY; actual slider quantizes to .1. Actual50cm/1MOA=1718.875m +/- .001m',yards='Dialog500m*1.09361=546.805yd ->547; HUD500m/.9144=546.806649 ->547; preserve distinct constants.',large='3e37cm /10MIL=3e37m survives Double numerator but old Float numerator overflows; callback relative tolerance1e-6. 1e100cm -> final Float overflow rejected;1e-100cm -> final Float zero rejected. 3e8cm/1MIL=3e9m valid beyondInt. Scientific strings predeclared3digits; Float rounding represented values must be accounted before fixtures.',unsupported='NaN Infinity -Infinity malformed blank zero negative and finalOverflow do not emit; invalid then50 recovers. Equal10 no callback; >10 does. Confirm always dismiss.'),
fixtures='Actual SDK34 Robolectric Compose dialog custom selection/text, public slider SetProgress where offered with .1 quantization, confirm actions and readouts. Native directCard header ordinary/invalid/large with callbacks; actualHud NaN/Inf/large state composition and milling UpdateDistance plus SetMillingDialogVisible(false). Genuine baseline runtime failures/incorrect assertions only, no absent-helper fakeRED. Frozen fixtures and tolerance HIGH before execution. No source observation seam currently needed; if needed exact inverse SOURCEEQUIVALENCE HIGH before RED.',
gates='HIGH planning -> frozen fixtures HIGH -> genuine nativeRED -> HIGH preparation -> bounded source -> same fixturesGREEN + existing SniperViewModelTest800/100000 compatibility -> sourceHIGH -> append-only docs verify_docs -> docsHIGH. Fresh CREATE_NEW nonincremental/Koinbypass invocation diagnostics; archiveXML immediately. Selected vs actual doFirst separate; DI NOT_RUN. No emulatorADBARTEMIS/unfiltered tests/cachedelete/buildresourcechanges/commit.',cost='Bounded arithmetic per range; parsing/formatting depend on text length; no latency/allocation claims. UI/device/optical calibration NOT_RUN.')
create('w11-predeclared-planning.json',(json.dumps(policy,indent=2)+'\n').encode())
for n,args in [('w11-before-worktree-status.raw',['git','status','--porcelain=v1','-z','--untracked-files=all']),('w11-before-owned-source-diff.txt',['git','diff','--',*paths])]:
    r=subprocess.run(args,cwd=root,capture_output=True); assert r.returncode==0; create(n,r.stdout)
protected=[]
for n in ['t15-final-source-review-packet.json','t15-documentation-review-packet.json']:
    b=(ref/n).read_bytes(); packet=json.loads(b)
    for p in packet['pinned_files']: assert sha((root/p['path']).read_bytes())==p['sha256'],p['path']
    protected.append(dict(packet=n,sha256=sha(b),pins_checked=len(packet['pinned_files'])))
names=[s['snapshot'] for s in sources]+['w11-predeclared-planning.json','w11-before-worktree-status.raw','w11-before-owned-source-diff.txt','w11-freeze-planning.py']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in names]+[dict(path=s['path'],sha256=s['sha256']) for s in sources]
create('w11-planning-review-packet.json',(json.dumps(dict(status='HIGH planning pending; tests/source unchanged',protected=protected,pinned_files=pins),indent=2)+'\n').encode())
print(sha((ref/'w11-planning-review-packet.json').read_bytes()),len(pins))
