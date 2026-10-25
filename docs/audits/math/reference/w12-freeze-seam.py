from pathlib import Path
import hashlib,json,subprocess
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
p='feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt'
b=(root/p).read_bytes(); nl=b'\r\n' if b'\r\n' in b else b'\n'
add='''internal interface MovingTargetClock {
    fun wallTimeMillis(): Long
    fun elapsedRealtimeMillis(): Long
}

private object AndroidMovingTargetClock : MovingTargetClock {
    override fun wallTimeMillis() = System.currentTimeMillis()
    override fun elapsedRealtimeMillis() = android.os.SystemClock.elapsedRealtime()
}

'''.replace('\n',nl.decode()).encode()
mark=b'/**'+nl+b' * MVI ViewModel'
before=b'    private var stopwatchJob: Job? = null'
after=before+nl+b'    internal var stopwatchClock: MovingTargetClock = AndroidMovingTargetClock'
assert b.count(mark)==1 and b.count(before)==1 and b.count(b'System.currentTimeMillis()')==2
proposal=b.replace(mark,add+mark).replace(before,after).replace(b'System.currentTimeMillis() -',b'stopwatchClock.wallTimeMillis() -')
inverse=proposal.replace(add,b'').replace(after,before).replace(b'stopwatchClock.wallTimeMillis() -',b'System.currentTimeMillis() -')
assert inverse==b
create('w12-before-SniperViewModel.kt.snapshot',b);create('w12-seam-SniperViewModel.kt.proposal',proposal)
paths=[p,'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/MovingTargetSpeedDialog.kt','feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperHudScreen.kt','docs/audits/math/inventory.md','docs/audits/math/report.md','docs/audits/math/evidence.md','docs/audit-remediation.md','docs/features/sniper-mode.md','docs/architecture/implementation-status.md']
pins=[]
for path in paths:
    data=(root/path).read_bytes();name='w12-baseline-'+Path(path).name+'.snapshot';create(name,data);pins.append(dict(path=path,sha256=sha(data),snapshot=name))
for name,args in [('w12-baseline-status.txt',['git','status','--short']),('w12-baseline-diff.patch',['git','diff','--',*paths])]:
    r=subprocess.run(args,cwd=root,capture_output=True);assert r.returncode==0;create(name,r.stdout)
create('w12-seam-review-packet.json',(json.dumps(dict(source_path=p,before_sha256=sha(b),proposal_sha256=sha(proposal),full_inverse_exact=True,mechanical='Only internal dual-clock interface/property and two wall clock substitutions; unchanged queued anchor/Float resume/formula/ticker/STOP algorithm and public constructor.',baseline=pins,policy='Invalid state retained; finite presentation-only slider fallback .5; unavailable speed emdash; stopped valid finite >.1 Apply; RESET0 preserved.',references={'500m2MIL2s':.5,'500m4MIL2s':1,'1000m4MIL2s':2,'1000m13.751MOA2s':2,'1000m4MOA2s':.5817758708457567,'500m2MIL2037ms':.49091801669121254},tolerances={'short_elapsed_seconds':2e-7,'ordinary_speed_mps':1e-6,'2037ms_speed_mps':6e-8,'4MOA_speed_mps':1e-7},clock_reference='https://developer.android.com/reference/android/os/SystemClock'),indent=2)+'\n').encode())
print(sha((ref/'w12-seam-review-packet.json').read_bytes()))
