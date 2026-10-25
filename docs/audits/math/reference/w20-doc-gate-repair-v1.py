"""Bounded W20 documentation artifact packaging; no application or helper edits."""
import hashlib
import importlib.util
import json
from pathlib import Path
import subprocess
import sys

ROOT = Path.cwd().resolve()
REF = ROOT / 'docs/audits/math/reference'
PREFIX = 'w20-doc-gate-repair-'
LIVE_DIFF = REF / 'w20-apply-baseline-diff-v1.txt'
LIVE_PLAN = REF / 'w20-native-plan-v1.md'
EXPECTED = {
    LIVE_DIFF: '503AC909A5948EF86977D58794C6D9AB0BEF2013731F2E2984D21472FECAE256',
    LIVE_PLAN: '94A27BD099EA676593667D89B3036DF8AF4E042F79FB3DE953FA5FD8F184BEBE',
}
ARCHIVES = {
    LIVE_DIFF: REF / 'w20-apply-baseline-diff-v1.original.diff',
    LIVE_PLAN: REF / 'w20-native-plan-v1.original.snapshot',
}
INDEXES = [REF / 'index.md', REF.parent / 'index.md']
OWN = set(EXPECTED) | set(ARCHIVES.values()) | set(INDEXES)

def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest().upper()

def relative(path):
    return path.relative_to(ROOT).as_posix()

def create(path, data):
    with path.open('xb') as stream:
        stream.write(data if isinstance(data, bytes) else data.encode('utf-8'))

def evidence(name, value):
    create(REF / (PREFIX + name), json.dumps(value, indent=2) + '\n')

def git(*args):
    return subprocess.check_output(['git', *args], cwd=ROOT)

def unrelated_diff():
    excludes = [':(exclude)' + relative(p) for p in sorted(OWN)]
    return git('diff', '--binary', '--', '.', *excludes)

def inventory():
    names = git('ls-files', '-z', '--cached', '--others', '--exclude-standard').decode('utf-8').split('\0')
    paths = {ROOT / name for name in names if name}
    paths.update(p for p in (ROOT / 'docs/audits').rglob('*') if p.is_file())
    return {relative(p): sha(p) for p in sorted(paths) if p.is_file() and not p.name.startswith(PREFIX)}

def pinsets():
    source = json.loads((REF / 'w20-source-handoff-pins-v2.json').read_text(encoding='utf-8'))
    docs = json.loads((REF / 'w20-documentation-review-packet-v2.json').read_text(encoding='utf-8'))['pinned_files']
    assert len(source) == 39 and len(docs) == 67
    return {'source_HIGH_39': source, 'documentation_HIGH_67': docs}

def resolve_pin(row):
    path = Path(row['path'])
    return path if path.is_absolute() else ROOT / path

def check_pins(archived=False):
    results = {}
    for name, rows in pinsets().items():
        records = []
        for row in rows:
            path = resolve_pin(row).resolve()
            effective = ARCHIVES.get(path, path) if archived else path
            actual = sha(effective)
            assert actual == row['sha256'].upper(), (name, str(path), actual, row['sha256'])
            records.append({'historical_path': relative(path), 'expected_sha256': row['sha256'].upper(),
                            'verified_path': relative(effective), 'actual_sha256': actual,
                            'status': 'ARCHIVE_SUPERSESSION' if effective != path else 'UNCHANGED_LIVE'})
        results[name] = records
    return results

if sys.argv[1] == 'apply':
    assert sha(REF / 'w20-source-review-packet-v2.json') == '7CEDB6FF903EA3552A30450F84D0F729DAA16A9BC7088A3464FBA3250BD1B4F6'
    assert sha(REF / 'w20-documentation-review-packet-v2.json') == 'C71535180C2E37847F2A3417B5FDDD3E4993EB521F435C7EA0841309DC3CABA9'
    for path, expected in EXPECTED.items():
        assert sha(path) == expected
    evidence('pre-pins-v1.json', check_pins())
    create(REF / (PREFIX + 'pre-status-v1.txt'), git('status', '--short'))
    create(REF / (PREFIX + 'pre-unrelated-v1.diff'), unrelated_diff())
    evidence('pre-hashes-v1.json', inventory())
    for index in INDEXES:
        if index.exists():
            create(REF / (PREFIX + 'before-' + index.parent.name + '-index-v1.snapshot'), index.read_bytes())
    for live, archive in ARCHIVES.items():
        create(archive, live.read_bytes())
        assert archive.read_bytes() == live.read_bytes()
        assert sha(archive) == EXPECTED[live]
    evidence('archive-before-mutation-v1.json', [
        {'original': relative(live), 'archive': relative(archive), 'sha256': sha(archive),
         'byte_exact': archive.read_bytes() == live.read_bytes()}
        for live, archive in ARCHIVES.items()])
    pointer = '''W20 historical baseline diff provenance

The original raw baseline diff is archived byte for byte at
w20-apply-baseline-diff-v1.original.diff (same directory).
Original SHA256: 503AC909A5948EF86977D58794C6D9AB0BEF2013731F2E2984D21472FECAE256.

This UTF-8 provenance pointer supersedes the old live .txt artifact only.
The archive retains historical text and fence context exactly as captured;
that raw diff is historical evidence, not newly authored documentation.
The frozen source HIGH 39-pin and documentation HIGH 67-pin records still
identify the original bytes. Their historical path/hash resolves to the archive,
not to this replacement pointer. See w20-doc-gate-repair-review-packet-v1.json
for the explicit supersession map and current pointer hash.
'''
    LIVE_DIFF.write_bytes(pointer.encode('utf-8'))
    header = '''---
type: Reference
title: W20 historical native regression preparation
description: Preserves the superseded W20 native regression preparation record and its exact archived source.
tags: [audit, historical, w20]
sources:
  - resource: w20-native-plan-v1.original.snapshot
status: deprecated
---

## Historical preparation record and supersession

This deprecated concept preserves the original preparation record verbatim below.
Its preparation-only statements describe that earlier stage and are not current
execution or authorization claims. Subsequent source and native execution evidence
is recorded in [the source review packet](w20-source-review-packet-v2.json), and
the six reviewed documentation appends are recorded in
[the documentation review packet](w20-documentation-review-packet-v2.json).
This metadata wrapper supersedes the bare historical Markdown live path; the
[archived source](w20-native-plan-v1.original.snapshot) retains its exact bytes,
SHA256 94A27BD099EA676593667D89B3036DF8AF4E042F79FB3DE953FA5FD8F184BEBE.
The complete original body follows unchanged.

'''
    LIVE_PLAN.write_bytes(header.encode('utf-8') + ARCHIVES[LIVE_PLAN].read_bytes())
    assert LIVE_PLAN.read_bytes().endswith(ARCHIVES[LIVE_PLAN].read_bytes())
    spec = importlib.util.spec_from_file_location('okf', ROOT / 'scripts/okf/okf.py')
    module = importlib.util.module_from_spec(spec)
    sys.modules[spec.name] = module
    spec.loader.exec_module(module)
    _, concepts = module.inspect(ROOT / 'docs', ROOT, 'project')
    for index in INDEXES:
        rendered = module.render_index(ROOT / 'docs', index.parent, concepts).encode('utf-8')
        if index.exists():
            index.write_bytes(rendered)
        else:
            create(index, rendered)
    evidence('apply-v1.json', {'archive_equality': True, 'original_plan_suffix_exact': True,
                             'indexes': [relative(p) for p in INDEXES], 'mutation_attempts': 1})
elif sys.argv[1] == 'apply-indexes':
    # Continue after import-only lookup failure; never repeat live mutation/archive creation.
    for live, archive in ARCHIVES.items():
        assert sha(archive) == EXPECTED[live]
    assert LIVE_PLAN.read_bytes().endswith(ARCHIVES[LIVE_PLAN].read_bytes())
    sys.path.insert(0, str(ROOT / 'scripts/okf'))
    spec = importlib.util.spec_from_file_location('okf', ROOT / 'scripts/okf/okf.py')
    module = importlib.util.module_from_spec(spec)
    sys.modules[spec.name] = module
    spec.loader.exec_module(module)
    _, concepts = module.inspect(ROOT / 'docs', ROOT, 'project')
    for index in INDEXES:
        rendered = module.render_index(ROOT / 'docs', index.parent, concepts).encode('utf-8')
        if index.exists():
            index.write_bytes(rendered)
        else:
            create(index, rendered)
    evidence('apply-v1.json', {'archive_equality': True, 'original_plan_suffix_exact': True,
                             'indexes': [relative(p) for p in INDEXES], 'mutation_attempts': 1,
                             'index_import_recovery': 'One import-path lookup failure; no index writes before continuation'})
elif sys.argv[1] == 'finalize':
    before = json.loads((REF / (PREFIX + 'pre-hashes-v1.json')).read_text())
    allowed = {relative(p) for p in OWN}
    changed = [name for name, digest in before.items() if name not in allowed and sha(ROOT / name) != digest]
    assert not changed, changed
    assert unrelated_diff() == (REF / (PREFIX + 'pre-unrelated-v1.diff')).read_bytes()
    assert LIVE_PLAN.read_bytes().endswith(ARCHIVES[LIVE_PLAN].read_bytes())
    after = inventory()
    unexpected_new = sorted(set(after) - set(before) - allowed)
    assert not unexpected_new, unexpected_new
    evidence('final-pin-resolution-v1.json', check_pins(archived=True))
    create(REF / (PREFIX + 'post-status-v1.txt'), git('status', '--short'))
    create(REF / (PREFIX + 'post-unrelated-v1.diff'), unrelated_diff())
    diffs = []
    for path in (LIVE_DIFF, LIVE_PLAN, *INDEXES):
        # Compare inherited bytes for tracked and untracked live files alike.
        old = ARCHIVES.get(path)
        if old:
            proc = subprocess.run(['git', 'diff', '--no-index', '--', str(old), str(path)], capture_output=True)
            assert proc.returncode in (0, 1)
            content = proc.stdout
        else:
            baseline = REF / (PREFIX + 'before-' + path.parent.name + '-index-v1.snapshot')
            if baseline.exists():
                proc = subprocess.run(['git', 'diff', '--no-index', '--', str(baseline), str(path)], capture_output=True)
                assert proc.returncode in (0, 1)
                content = proc.stdout
            else:
                content = path.read_bytes()
        leaf = PREFIX + 'own-' + path.parent.name + '-' + path.name + '-v1.diff'
        create(REF / leaf, content)
        diffs.append(relative(REF / leaf))
    gates = json.loads((REF / (PREFIX + 'gate-results-v1.json')).read_text())
    packet = {'scope': 'W20 artifact packaging and metadata only', 'attempts': 1,
              'historical_source_HIGH_packet_sha256': sha(REF / 'w20-source-review-packet-v2.json'),
              'historical_documentation_HIGH_packet_sha256': sha(REF / 'w20-documentation-review-packet-v2.json'),
              'historical_pin_resolution': 'The shared raw .txt pin resolves to its exact archive in both sets; every unaffected pin was verified at its original live path. No claim that all 39/67 historical pins remain valid at their old live paths.',
              'supersessions': [{'old_live_path': relative(live), 'old_sha256': EXPECTED[live],
                                 'archive_path': relative(archive), 'archive_sha256': sha(archive),
                                 'current_live_path': relative(live), 'current_live_sha256': sha(live),
                                 'historical_pin_membership': [name for name, rows in pinsets().items()
                                     if any(resolve_pin(row).resolve() == live for row in rows)]}
                                for live, archive in ARCHIVES.items()],
              'preservation': {'old_leaf_count': len(before), 'unaffected_old_leaves_byte_exact': True,
                               'unrelated_diff_byte_exact': True, 'source_test_six_docs_unchanged': True,
                               'all_old_packets_unchanged': True, 'plan_original_body_exact_suffix': True,
                               'unexpected_new_files': unexpected_new},
              'gates': gates, 'diffs': diffs,
              'test_agent_tools': 'NOT_RUN: helper scripts unchanged',
              'application_tests': 'NOT_RUN: source/test/oracle unchanged; prior native evidence retained',
              'device_DI_runtime': 'NOT_RUN: no emulator/ADB; no new DI/runtime claim',
              'writer_lease': 'RELEASED; FINISH; fresh HIGH final gate closure required'}
    packet['current_pins'] = [{'path': relative(p), 'sha256': sha(p)} for p in sorted(OWN | {
        p for p in REF.iterdir() if p.is_file() and p.name.startswith(PREFIX)})]
    evidence('review-packet-v1.json', packet)
    print(json.dumps({'packet': PREFIX + 'review-packet-v1.json', 'sha256': sha(REF / (PREFIX + 'review-packet-v1.json')),
                      'preserved': len(before), 'gates': gates}, indent=2))
else:
    raise SystemExit('Expected apply or finalize')
