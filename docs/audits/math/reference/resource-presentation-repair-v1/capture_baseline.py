"""Create-new immutable baseline, before resource/test mutations."""
from pathlib import Path
import hashlib, json, subprocess
ROOT = Path(__file__).resolve().parents[5]
OUT = Path(__file__).resolve().parent
def new(name, data):
    with (OUT / name).open('xb') as f: f.write(data)
def git(*args): return subprocess.check_output(['git', *args], cwd=ROOT)
paths = set(git('ls-files', '-m', '-o', '--exclude-standard', '-z').decode().split('\0')) - {''}
paths = {p for p in paths if not p.startswith('docs/audits/math/reference/resource-presentation-repair-v1/')}
pins = {p: hashlib.sha256((ROOT / p).read_bytes()).hexdigest() for p in sorted(paths) if (ROOT / p).is_file()}
new('baseline-pins.json', (json.dumps(pins, indent=2)+'\n').encode())
new('baseline-status.txt', git('status', '--porcelain=v1', '-uall'))
new('baseline.diff', git('diff', '--binary'))
new('baseline-staged.diff', git('diff', '--cached', '--binary'))
new('baseline-head.txt', git('rev-parse', 'HEAD'))
snapshots = OUT / 'before'; snapshots.mkdir()
for file in sorted((ROOT/'core/common/src/main/res').glob('values*/strings.xml')):
    new('before/'+file.parent.name+'.strings.xml', file.read_bytes())
new('before/AllLanguagesStringParityTest.kt', (ROOT/'app/src/test/java/com/eli/ballisticspec/util/AllLanguagesStringParityTest.kt').read_bytes())
print(f'Frozen {len(pins)} dirty/untracked file pins and 75 resource snapshots; no source mutation.')
