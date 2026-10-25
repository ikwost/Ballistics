from pathlib import Path
import hashlib,json
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference';sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with(ref/n).open('xb') as f:f.write(b)
paths=['feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/MovingTargetStopwatchTest.kt','app/src/test/java/com/eli/ballisticspec/ui/sniper/MovingTargetSpeedDisplayTest.kt']
pins=[]
for p in paths:
    b=(root/p).read_bytes();n='w12-pretest-'+Path(p).name+'.snapshot';create(n,b);pins.append(dict(path=p,sha256=sha(b),snapshot=n))
create('w12-fixture-review-packet.json',(json.dumps(dict(pinned_files=pins,seam='w12-seam-review-packet.json',policy='Same assertions before/after; runCurrent+single50ms scheduler tick while independent fake clocks move. finally RESET even on RED. No physical device/ADB. Native SDK34 with declared720x1200dp viewport. Long16777217ms+1ms assertion checks Float presentation bits; no false submillisecond precision promise.',commands=['run_test.ps1 -Class MovingTargetStopwatchTest -q','run_test.ps1 -Class MovingTargetSpeedDisplayTest -q'],tolerances='Frozen seam packet short2e-7s,ordinary1e-6m/s,2037rational6e-8,MOA4abs1e-7;51ms1.9608e1 speed abs2e-6; profile6.8755abs1e-6'),indent=2)+'\n').encode());print(sha((ref/'w12-fixture-review-packet.json').read_bytes()))
