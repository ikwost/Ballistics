from pathlib import Path
import hashlib, json, subprocess, xml.etree.ElementTree as E

root = Path(__file__).resolve().parents[4]
ref = root / 'docs/audits/math/reference'
sha = lambda b: hashlib.sha256(b).hexdigest().upper()

def create(name, data):
    with (ref / name).open('xb') as f:
        f.write(data)

repairs = json.loads((ref / 'w13-repair-transforms.json').read_bytes())
inverse_proofs = []
for item in repairs:
    current = (root / item['path']).read_bytes()
    assert sha(current) == item['proposal_sha256']
    text = current.decode()
    for transform in reversed(item['transforms']):
        assert text.count(transform['new']) == 1
        text = text.replace(transform['new'], transform['old'])
    before = (ref / ('w13-repair-before-' + Path(item['path']).name + '.snapshot')).read_bytes()
    assert text.encode() == before
    if item['path'].endswith('WindRoseDial.kt'):
        for transform in reversed(json.loads((ref / 'w13-seam-tag-transforms.json').read_bytes())):
            assert text.count(transform['new']) == 1
            text = text.replace(transform['new'], transform['old'])
        assert text.encode() == (ref / 'w13-baseline-WindRoseDial.kt.snapshot').read_bytes()
    elif item['path'].endswith('SniperViewModel.kt'):
        assert text.encode() == (ref / 'w13-baseline-SniperViewModel.kt.snapshot').read_bytes()
    inverse_proofs.append(dict(path=item['path'], full_inverse_exact=True, final_sha256=sha(current)))
    create('w13-final-' + Path(item['path']).name + '.snapshot', current)

fixtures = json.loads((ref / 'w13-fixture-compiled-review-packet.json').read_bytes())['actual_fixtures']
for pin in fixtures:
    assert sha((root / pin['path']).read_bytes()) == pin['sha256']

history = json.loads((ref / 'w13-protected-history.json').read_bytes())['pinned_files']
for pin in history:
    assert sha((root / pin['path']).read_bytes()) == pin['sha256']

stages = ['w13-math-red', 'w13-math-red-corrected', 'w13-vm-red', 'w13-native-red', 'w13-math-green', 'w13-vm-green', 'w13-native-green', 'w13-vm-compat', 'w13-async-compat']
results = []
for stage in stages:
    exit_data = json.loads((ref / (stage + '-exit.json')).read_bytes())
    xml = ref / (stage + '.xml')
    entry = dict(stage=stage, native_exit=exit_data['native_exit'], executed_compilers=len(list(ref.glob(stage + '-executed*.json'))))
    if xml.exists():
        suite = E.parse(xml).getroot()
        entry.update({k: suite.attrib[k] for k in ['tests', 'failures', 'errors', 'skipped', 'timestamp']})
        if 'green' in stage or 'compat' in stage:
            assert exit_data['native_exit'] == 0
            assert all(suite.attrib[k] == '0' for k in ['failures', 'errors', 'skipped'])
    else:
        entry['qualification'] = 'Compile-only StateFlow fixture failure; no test assertions executed'
    for path in ref.glob(stage + '-executed*.json'):
        assert json.loads(path.read_bytes())['incremental'] is False
    results.append(entry)
assert sum(int(x['tests']) for x in results if 'green' in x['stage'] or 'compat' in x['stage']) == 108

owned_paths = [x['path'] for x in repairs] + [x['path'] for x in fixtures]
check = subprocess.run(['git', 'diff', '--check', '--', *owned_paths], cwd=root, capture_output=True)
create('w13-source-diff-check.txt', check.stdout + check.stderr)
create('w13-source-diff-check-exit.json', (json.dumps(dict(native_exit=check.returncode)) + '\n').encode())
assert check.returncode == 0

def outside_diff(data):
    chunks = data.split(b'diff --git ')
    excluded = [b'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/WindRoseDial.kt', b'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt']
    return b'diff --git '.join(chunk for chunk in chunks if not any(p in chunk.split(b'\n', 1)[0] for p in excluded))
now_diff = subprocess.run(['git', 'diff', '--binary'], cwd=root, capture_output=True, check=True).stdout
assert outside_diff(now_diff) == outside_diff((ref / 'w13-baseline-diff.patch').read_bytes())

create('w13-final-source-results.json', (json.dumps(dict(results=results, total_green=108, exact_fixture_pins=fixtures, inverse_proofs=inverse_proofs, protected_reference_leaves=len(history), unrelated_tracked_diff_exact=True, qualification='Software conformance only. Native SDK34 at measured160dp,density1. First-assertion RED attribution retained; later paint/solver-zero checks GREEN-only. DI under native bypass, runtime/allocation and physical-device evidence NOT_RUN.'), indent=2) + '\n').encode())
pins = [dict(path=p.relative_to(root).as_posix(), sha256=sha(p.read_bytes())) for p in sorted(ref.glob('w13-*')) if p.is_file()]
pins.extend(dict(path=p, sha256=sha((root / p).read_bytes())) for p in owned_paths)
create('w13-final-source-review-packet.json', (json.dumps(dict(pinned_files=pins, qualification='W13 source/test final HIGH review; documentation not edited yet.'), indent=2) + '\n').encode())
print(sha((ref / 'w13-final-source-review-packet.json').read_bytes()))
