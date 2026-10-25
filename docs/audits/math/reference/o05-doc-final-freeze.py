"""Freeze append-only O05 documentation with approved exact raw-log history."""
from pathlib import Path
import json
import hashlib
root = Path.cwd()
ref = root / 'docs/audits/math/reference'
sha = lambda p: hashlib.sha256(p.read_bytes()).hexdigest().upper()
append = json.loads((ref / 'o05-doc-append-proof.json').read_text(encoding='utf-8'))
for item in append:
    path = root / item['path']
    before = (root / item['snapshot']).read_bytes()
    assert sha(path) == item['current_sha256'] and sha(root / item['snapshot']) == item['before_sha256']
    assert path.read_bytes()[:item['prefix_bytes']] == before
logs = json.loads((ref / 'o05-log-hygiene-final-proof.json').read_text(encoding='utf-8'))['records']
by_log = {item['path']: item for item in logs}
for item in logs:
    raw = (root / item['archive']).read_bytes()
    current = (root / item['path']).read_bytes()
    assert sha(root / item['archive']) == item['old_sha256']
    assert sha(root / item['path']) == item['current_sha256']
    assert raw.decode('utf-16') == current.decode('utf-8')
by_doc = {item['path']: item for item in append}
protected = []
for name in ['o05-final-source-review-packet.json', 'o05-corrected-controls-review-packet.json', 'o05-stage2-baseline-review-packet.json', 'w08-ui-final-review-packet.json', 'w08-documentation-corrected-review-packet.json']:
    path = ref / name
    data = json.loads(path.read_text(encoding='utf-8'))
    exceptions = []
    for pin in data['pinned_files']:
        if sha(root / pin['path']) == pin['sha256']: continue
        if pin['path'] in by_log:
            record = by_log[pin['path']]
            assert record['old_sha256'] == pin['sha256']
            exceptions.append({'path': pin['path'], 'reason': 'Approved UTF16 log hygiene; exact original bytes preserved', 'historical_archive': record['archive'], 'historical_sha256': record['old_sha256'], 'current_sha256': record['current_sha256']})
        elif name == 'w08-documentation-corrected-review-packet.json' and pin['path'] in by_doc:
            record = by_doc[pin['path']]
            assert record['before_sha256'] == pin['sha256']
            exceptions.append({'path': pin['path'], 'reason': 'Parent-authorized append-only O05 checkpoint; old prefix byte-exact', 'prefix_snapshot': record['snapshot']})
        elif name == 'o05-stage2-baseline-review-packet.json' and pin['path'].endswith('/BallisticWheelPickerBoundaryTest.kt'):
            archive = ref / 'o05-modal-controls-before-diagnostic.kt.snapshot'
            assert sha(archive) == pin['sha256']
            exceptions.append({'path': pin['path'], 'reason': 'Previously approved test-control selectors/routing; old bytes archived', 'historical_archive': str(archive.relative_to(root)).replace('\\','/')})
        else:
            raise AssertionError((name, pin['path']))
    protected.append({'packet': name, 'sha256': sha(path), 'pins_checked': len(data['pinned_files']), 'authorized_exceptions': exceptions, 'unapproved_mismatches': 0})
gates = json.loads((ref / 'o05-doc-final-gates.json').read_text(encoding='utf-8'))
assert gates['verify_docs_exit'] == gates['diff_check_exit'] == 0
proof = {'status': 'O05 append-only documentation frozen; final high doc review PENDING.',
         'append_only': append, 'protected': protected,
         'log_hygiene': 'Nine approved own txt logs strictly converted to UTF8 no BOM only after exact CREATE_NEW UTF16 raw archives; old packets/JSON/XML/source/tests/resources remain immutable except declared log-current paths. Decoded text equals; no tests rerun.',
         'gates': {'verify_docs': 'PASS: 125 docs / 1296 references / 33 OKF concepts / 0 failures', 'git_diff_check': 'PASS exit 0',
                   'history': 'Open-log locking NOT_COMPLETED, host PATH launch NOT_EXECUTED, actual BOM FAIL9 -> approved hygiene-only PASS retained'},
         'source_gate': '23094A4EB9340CC02869BC6621298F51D7AAC3296372E8ECA40A476F9088FB50 high PASS; unchanged24tests, no application work during docs.',
         'limitations': 'Current102/original99 history preserved; full audit, final current scan, device physical input/instrumentation, runtime allocation and DI safety remain unresolved/unexecuted as documented.'}
with (ref / 'o05-doc-final-proof.json').open('xb') as stream: stream.write((json.dumps(proof, indent=2) + '\n').encode('utf-8'))
prefixes = ('o05-doc-', 'o05-documentation-', 'o05-log-hygiene-')
files = [p for p in ref.iterdir() if p.is_file() and (p.name.startswith(prefixes) or p.name.endswith('.utf16.raw'))]
files += [root / item['path'] for item in append] + [root / item['path'] for item in logs]
packet = {'status': proof['status'], 'proof': 'o05-doc-final-proof.json', 'protected': protected,
          'pinned_files': [{'path': str(p.relative_to(root)).replace('\\','/'), 'sha256': sha(p)} for p in sorted(files)]}
with (ref / 'o05-documentation-review-packet.json').open('xb') as stream: stream.write((json.dumps(packet, indent=2) + '\n').encode('utf-8'))
print(json.dumps({'packet': 'docs/audits/math/reference/o05-documentation-review-packet.json', 'sha256': sha(ref / 'o05-documentation-review-packet.json'), 'pins': len(packet['pinned_files'])}, indent=2))
