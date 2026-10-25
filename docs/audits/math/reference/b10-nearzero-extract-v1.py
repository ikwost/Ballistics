"""Exact byte-splice extraction only; preserve independently compared untouched spans."""
import hashlib,json,subprocess
from pathlib import Path
HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[3]
SOURCE=ROOT/'core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt'
def sha(raw): return hashlib.sha256(raw).hexdigest().upper()
def write(name,raw):
    with (HERE/name).open('xb') as out: out.write(raw)
before=SOURCE.read_bytes()
assert before==(HERE/'b10-nearzero-before-BallisticTrajectoryMath.kt.snapshot').read_bytes()
nl=b'\r\n' if b'\r\n' in before else b'\n'
def lines(text): return text.replace('\n',nl.decode()).encode()
old=lines('''            if (nearZeroMeters == null && prevY < 0f && y >= 0f && x > 0.5f && x < zeroDistanceMeters - 1.0f) {
                nearZeroMeters = x
            }''')
new=lines('''            if (nearZeroMeters == null) {
                nearZeroMeters = nearZeroCrossingMeters(prevX, prevY, x, y, zeroDistanceMeters)
            }''')
anchor=lines('''    /**
     * Solves initial elevation angle (thetaBore) so bullet passes y=0 at zeroDistanceMeters
     */''')
helper=lines('''    internal fun nearZeroCrossingMeters(
        previousX: Float,
        previousY: Float,
        currentX: Float,
        currentY: Float,
        farZeroMeters: Float
    ): Float? = if (
        previousY < 0f && currentY >= 0f && currentX > 0.5f && currentX < farZeroMeters - 1.0f
    ) currentX else null

''')
assert before.count(old)==1 and before.count(anchor)==1
i=before.index(old); j=before.index(anchor)
assert j>i+len(old)
after=before[:i]+new+before[i+len(old):j]+helper+before[j:]
# Forward splice of exactly two regions. No inverse or whole-file recovery.
with SOURCE.open('r+b') as out: out.write(after); out.truncate()
actual=SOURCE.read_bytes(); assert actual==after
write('b10-nearzero-after-BallisticTrajectoryMath.kt.snapshot',actual)
spans=[]
for name,a,b in (
 ('prefix',before[:i],actual[:i]),
 ('middle',before[i+len(old):j],actual[i+len(new):j-len(old)+len(new)]),
 ('suffix',before[j:],actual[j-len(old)+len(new)+len(helper):])):
    assert a==b, name
    write('b10-nearzero-untouched-'+name+'-before-v1.snapshot',a)
    write('b10-nearzero-untouched-'+name+'-after-v1.snapshot',b)
    spans.append({'name':name,'bytes':len(a),'before_sha256':sha(a),'after_sha256':sha(b),'byte_identical':True})
run=subprocess.run(['git','diff','--no-index','--binary','--',str(HERE/'b10-nearzero-before-BallisticTrajectoryMath.kt.snapshot'),str(HERE/'b10-nearzero-after-BallisticTrajectoryMath.kt.snapshot')],cwd=ROOT,capture_output=True)
assert run.returncode==1
write('b10-nearzero-mechanical-v1.diff',run.stdout)
write('b10-nearzero-untouched-segments-v1.json',(json.dumps({'spans':spans,'diff_exit_code':run.returncode,'before_sha256':sha(before),'after_sha256':sha(actual),'changes':'One endpoint condition extracted; previousX intentionally unused; null guard preserved; no math behavior change'},indent=2)+'\n').encode())
print(json.dumps({'source_sha256':sha(actual),'untouched_spans':len(spans),'diff_sha256':sha(run.stdout)}))
