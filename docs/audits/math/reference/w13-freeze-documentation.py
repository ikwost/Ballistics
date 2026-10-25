from pathlib import Path
import hashlib, json, subprocess

root = Path(__file__).resolve().parents[4]
ref = root / 'docs/audits/math/reference'
sha = lambda b: hashlib.sha256(b).hexdigest().upper()

def create(name, data):
    with (ref / name).open('xb') as f:
        f.write(data)

source = json.loads((ref / 'w13-final-source-review-packet.json').read_bytes())
for pin in source['pinned_files']:
    assert sha((root / pin['path']).read_bytes()) == pin['sha256']
history = json.loads((ref / 'w13-protected-history.json').read_bytes())['pinned_files']
for pin in history:
    assert sha((root / pin['path']).read_bytes()) == pin['sha256']

proof = json.loads((ref / 'w13-documentation-reviewed-append-proof.json').read_bytes())
paths = []
for item in proof['proofs']:
    path = root / item['path']
    before = (ref / ('w13-doc-before-' + path.name + '.snapshot')).read_bytes()
    after = path.read_bytes()
    assert sha(before) == item['old_sha256']
    assert sha(after) == item['new_sha256']
    assert after[:len(before)] == before
    assert not after.startswith(b'\xef\xbb\xbf')
    text = after[len(before):].decode('utf-8')
    assert '96E6C368' in text
    assert '96E 6C' not in text
    paths.append(item['path'])

check = subprocess.run(['git', 'diff', '--check', '--', *paths], cwd=root, capture_output=True)
create('w13-doc-diff-check.txt', check.stdout + check.stderr)
create('w13-doc-diff-check-exit.json', (json.dumps(dict(native_exit=check.returncode)) + '\n').encode())
assert check.returncode == 0
verify = json.loads((ref / 'w13-doc-final-verify-exit.json').read_bytes())
assert verify['native_exit'] == 0

excluded = [b'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/WindRoseDial.kt', b'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt'] + [p.encode() for p in paths]
def outside_diff(data):
    return b'diff --git '.join(chunk for chunk in data.split(b'diff --git ') if not any(p in chunk.split(b'\n', 1)[0] for p in excluded))
now = subprocess.run(['git', 'diff', '--binary'], cwd=root, capture_output=True, check=True).stdout
assert outside_diff(now) == outside_diff((ref / 'w13-baseline-diff.patch').read_bytes())

create('w13-documentation-verified-results.json', (json.dumps(dict(documentation_gate='PASS', native_exit=0, scoped_diff_exit=0, docs=273, references=1459, explicit_resources=205, referenced_test_files=18, modules=22, roles=7, okf_concepts=33, okf_failures=0, old_prefixes_preserved=6, source_pins_exact=len(source['pinned_files']), protected_reference_leaves_exact=len(history), unrelated_tracked_binary_diff_exact=True, qualification='Final source HIGH96E6C368 remains exact. Six owned appends only; intermediate spacing hash tokens were corrected before first gate and superseded artifacts retained. Reviewed rejection-before-scheduling wording triggered fresh final gate. Docs do not execute application/device tests or validate physical math. No resource/agent-helper/build/schema changes.'), indent=2) + '\n').encode())

reference_paths = sorted({*ref.glob('w13-doc-*'), *ref.glob('w13-documentation-*'), ref / 'w13-append-documentation.py', ref / 'w13-freeze-documentation.py', ref / 'w13-final-source-review-packet.json', ref / 'w13-final-source-results.json'})
pins = [dict(path=p.relative_to(root).as_posix(), sha256=sha(p.read_bytes())) for p in reference_paths if p.is_file()]
pins.extend(dict(path=p, sha256=sha((root / p).read_bytes())) for p in paths)
create('w13-documentation-review-packet.json', (json.dumps(dict(pinned_files=pins, source_review_sha256=sha((ref / 'w13-final-source-review-packet.json').read_bytes()), qualification='W13 documentation final HIGH review; current source/test and all historical references verified unchanged. Current authoritative append proof is w13-documentation-reviewed-append-proof.json; earlier formatting/diff artifacts are superseded history.'), indent=2) + '\n').encode())
print(sha((ref / 'w13-documentation-review-packet.json').read_bytes()))
