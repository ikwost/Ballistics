"""Freeze the authorized source-preserving picker extraction; no Gradle execution."""
import hashlib
import json
from pathlib import Path
import subprocess

ROOT = Path.cwd()
REF = ROOT / 'docs/audits/math/reference'
PICKER = ROOT / 'core/ui/src/main/java/com/eli/ballisticspec/core/ui/components/picker'

def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest().upper()

def write_new(name, data):
    with (REF / name).open('xb') as stream:
        stream.write((json.dumps(data, ensure_ascii=True, indent=2) + '\n').encode('utf-8'))

wheel = PICKER / 'BallisticWheelPicker.kt'
before = (REF / 'o05-stage1-before-wheel.kt.snapshot').read_bytes()
current = wheel.read_bytes()
replacements = [
    (b'val count = WheelPickerIndexMath.virtualCount(items.size, isInfinite)',
     b'val count = if (isInfinite && items.size > 1) items.size * 10_000 else items.size'),
    (b'val startIndex = WheelPickerIndexMath.initialVirtualIndex(items.size, isInfinite, safeInitialIndex)',
     b'val startIndex = if (isInfinite && items.size > 1) {\n        (5_000) * items.size + safeInitialIndex\n    } else {\n        safeInitialIndex\n    }'),
    (b'WheelPickerIndexMath.realIndex(closestVirtualIndex, items.size)',
     b'((closestVirtualIndex % items.size) + items.size) % items.size'),
    (b'WheelPickerIndexMath.realIndex(index, items.size)',
     b'((index % items.size) + items.size) % items.size'),
]
reconstructed = current
for new, old in replacements:
    assert reconstructed.count(new) == 1, new
    reconstructed = reconstructed.replace(new, old, 1)
assert reconstructed == before, 'Own-hunk reversal in memory must reconstruct every original byte'
sheet = PICKER / 'BallisticPickerBottomSheet.kt'
assert sheet.read_bytes() == (REF / 'o05-stage1-before-sheet.kt.snapshot').read_bytes()
helper = PICKER / 'WheelPickerIndexMath.kt'
helper_text = helper.read_text(encoding='utf-8')
for expression in [
    'if (isInfinite && optionCount > 1) optionCount * 10_000 else optionCount',
    '(5_000) * optionCount + safeInitialIndex',
    '((virtualIndex % optionCount) + optionCount) % optionCount',
]:
    assert expression in helper_text

protected = []
for name in ['w08-ui-final-review-packet.json',
             'w08-final-source-review-packet.json',
             'w08-documentation-corrected-review-packet.json']:
    path = REF / name
    packet = json.loads(path.read_text(encoding='utf-8'))
    exceptions = []
    failures = []
    for pin in packet['pinned_files']:
        actual = sha(ROOT / pin['path'])
        if actual == pin['sha256']:
            continue
        if (name == 'w08-final-source-review-packet.json'
                and pin['path'].endswith('/WezSimulationSheet.kt')):
            final_ui = json.loads((REF / 'w08-ui-final-review-packet.json').read_text(encoding='utf-8'))
            assert actual == final_ui['source_current']['sheet']
            exceptions.append({'path': pin['path'], 'reason': 'Previously authorized W08 UI integration, verified against final UI packet.', 'current_sha256': actual})
        else:
            failures.append(pin['path'])
    assert not failures, (name, failures)
    protected.append({'packet': str(path.relative_to(ROOT)).replace('\\', '/'),
                      'sha256': sha(path), 'pins_checked': len(packet['pinned_files']),
                      'unapproved_mismatches': 0, 'historical_authorized_exceptions': exceptions})

gate = subprocess.run(['git', 'diff', '--check'], capture_output=True)
assert gate.returncode == 0, gate.stdout + gate.stderr
(REF / 'o05-stage1-diff-check.txt').open('xb').write(b'git diff --check: PASS (exit 0)\n')
proof = {
    'status': 'Source-preserving mechanical extraction; high equivalence review PENDING',
    'original_wheel_sha256': sha(REF / 'o05-stage1-before-wheel.kt.snapshot'),
    'current_wheel_sha256': sha(wheel), 'helper_sha256': sha(helper),
    'sheet_sha256': sha(sheet), 'sheet_unchanged': True,
    'whole_wheel_reconstructed_in_memory_byte_exact': True,
    'mapping': ['Count: one active virtualCount call; old Int condition and multiplication retained.',
                'Start: one active initialVirtualIndex call; old Int multiplication then addition retained.',
                'Selection collector and item lookup: two active realIndex calls; old two-modulo Int expression retained.'],
    'preserved': 'Empty return, safe initial clamp, singleton/finite behavior, effect keys, callback capture, emission suppression, rendering and every other Wheel byte unchanged.',
    'known_defects_retained': 'Count/start and double-modulo overflow; same-size stale callback. No Long, guards, caps or repairs.',
    'execution': 'Tests and compilation NOT_RUN; mechanical exception to regression-first explicitly authorized, source equivalence gate first.',
    'protected': protected, 'git_diff_check': 'PASS 0',
}
write_new('o05-stage1-equivalence-proof.json', proof)
owned = [wheel, helper, sheet] + sorted(REF.glob('o05-stage1-*'))
owned = [p for p in owned if p.is_file()]
packet = {'status': proof['status'], 'scope': proof['execution'],
          'proof': 'o05-stage1-equivalence-proof.json', 'protected': protected,
          'pinned_files': [{'path': str(p.relative_to(ROOT)).replace('\\', '/'),
                           'sha256': sha(p)} for p in owned]}
write_new('o05-stage1-extraction-review-packet.json', packet)
print(json.dumps({'packet': 'docs/audits/math/reference/o05-stage1-extraction-review-packet.json',
                  'sha256': sha(REF / 'o05-stage1-extraction-review-packet.json'),
                  'pins': len(packet['pinned_files']), 'protected': protected}, indent=2))
