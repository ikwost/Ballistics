"""Read-only byte validation; never restores or edits production or prior artifacts."""
import difflib
import hashlib
import json
from pathlib import Path

root = Path(__file__).resolve().parents[4]
ref = root / 'docs/audits/math/reference'
source = root / 'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperLargeTurretDialView.kt'
before = (ref / 'w20-before-turret.kt.snapshot').read_bytes()
after = (ref / 'w20-proposed-turret.kt.snapshot').read_bytes()
sha = lambda b: hashlib.sha256(b).hexdigest().upper()
assert sha(before) == 'E395EB7689AAD87500CCAB0AB9658B27EE4A019668A488CD2BC61391776B651A'
assert source.read_bytes() == before, 'Production changed before authorized application'
a, b = before.splitlines(keepends=True), after.splitlines(keepends=True)
ops = difflib.SequenceMatcher(None, a, b, autojunk=False).get_opcodes()
changes = [op for op in ops if op[0] != 'equal']
assert len(changes) == 5
expected = [
    ('delete', b'    val clicksPerRev = ', b''),
    ('replace', b'                    revLabel = if (elevRevs', b'                    revLabel = "",\n'),
    ('delete', b'                val primaryColor = ', b''),
    ('delete', b'                        // Progress arc indicating fraction of revolution', b''),
    ('replace', b'            Text(\n                text = revLabel,', b'            if (revLabel.isNotEmpty()) {'),
]
records = []
for (tag, i, j, k, l), (kind, old_prefix, new_prefix) in zip(changes, expected):
    old, new = b''.join(a[i:j]), b''.join(b[k:l])
    assert tag == kind and old.startswith(old_prefix)
    assert new.startswith(new_prefix) if new_prefix else new == b''
    records.append(dict(kind=tag, before_lines=[i+1,j], after_lines=[k+1,l],
        old_sha256=sha(old), new_sha256=sha(new), old=old.decode(), new=new.decode()))
untouched = []
for tag, i, j, k, l in ops:
    if tag == 'equal':
        old, new = b''.join(a[i:j]), b''.join(b[k:l])
        assert old == new
        untouched.append(dict(before_lines=[i+1,j], after_lines=[k+1,l], bytes=len(old), sha256=sha(old)))
test = root / 'app/src/test/java/com/eli/ballisticspec/ui/sniper/TurretCapacityWithdrawalTest.kt'
packet = dict(before_sha256=sha(before), proposed_sha256=sha(after),
    unified_hunks=5, conceptual_operations=6, changes=records, unchanged_segments=untouched,
    test_path=str(test.relative_to(root)), frozen_test_sha256=sha(test.read_bytes()),
    qualification='Byte-exact unchanged segments plus explicit changed-byte records; no inverse/restoration algorithm used.')
out = ref / 'w20-strict-diff-prep-v1.json'
with out.open('x', encoding='utf-8', newline='\n') as f:
    json.dump(packet, f, indent=2)
    f.write('\n')
print(json.dumps({k:packet[k] for k in ('before_sha256','proposed_sha256','unified_hunks','frozen_test_sha256')}))
