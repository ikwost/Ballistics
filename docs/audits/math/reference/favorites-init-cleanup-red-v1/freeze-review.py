import datetime, hashlib, json, pathlib, subprocess, xml.etree.ElementTree as ET

root = pathlib.Path.cwd()
out = pathlib.Path(__file__).parent
def sha(raw): return hashlib.sha256(raw).hexdigest()
def put(name, raw):
    with (out / name).open('xb') as handle: handle.write(raw)
def dump(name, value): put(name, (json.dumps(value, indent=2) + '\n').encode())
baseline = json.loads((out / 'baseline.json').read_text())
allowed = {'docs/audits/math/reference/index.md'}
changed = []
for row in baseline['files']:
    path = root / row['path']
    current = sha(path.read_bytes()) if path.is_file() else None
    if current != row['sha256']:
        changed.append({'path': row['path'], 'before_sha256': row['sha256'], 'after_sha256': current})
assert {row['path'] for row in changed} <= allowed, changed
frozen = json.loads((out / 'frozen-oracles.json').read_text())
for row in frozen['tests'] + frozen['unchanged_original_test_support'] + frozen['candidate_sources']:
    assert sha((root / row['path']).read_bytes()) == row['sha256'], row
preserved = []
for phase, expected in [('favorites-math-repair-v1', 343), ('favorites-math-repair-green-v1', 95)]:
    leaf = 'red-review-packet.json' if phase.endswith('repair-v1') else 'green-review-packet.json'
    path = root / 'docs/audits/math/reference' / phase / leaf
    raw = path.read_bytes(); packet = json.loads(raw)
    assert len(packet['artifacts']) == expected
    mismatches = [row['path'] for row in packet['artifacts'] if sha((root / row['path']).read_bytes()) != row['sha256']]
    assert not mismatches, mismatches
    preserved.append({'packet': path.relative_to(root).as_posix(), 'sha256': sha(raw), 'artifacts': expected, 'mismatches': mismatches})
results = []
for leaf in ['init-red-3', 'cleanup-red-1']:
    row = json.loads((out / (leaf + '-outcome.json')).read_text())
    assert row['native_exit'] == 1 and row['errors'] == row['skipped'] == 0
    start = datetime.datetime.fromisoformat(row['started_utc'].replace('Z', '+00:00'))
    timestamp = datetime.datetime.fromisoformat(row['timestamp'].replace('Z', '+00:00'))
    assert timestamp >= start, (leaf, start, timestamp)
    raw = (out / row['xml_snapshot']).read_bytes()
    assert sha(raw) == row['xml_sha256']
    tree = ET.fromstring(raw)
    observations = []
    for case in tree.findall('testcase'):
        failure = case.find('failure')
        if failure is not None: assert failure.attrib['type'] == 'java.lang.AssertionError', case.attrib
        text = failure.attrib.get('message', '') if failure is not None else None
        observations.append({'name': case.attrib['name'], 'outcome': 'FAIL' if failure is not None else 'PASS', 'assertion_message': text, 'classification': 'Additional public-action robustness probe; exact URI UI reuse and API repair feasibility require HIGH review' if case.attrib['name'].startswith('alreadyStarted') else 'Actual production action/use-case interleaving'})
    row['observed_cases'] = observations
    results.append(row)
preservation = {'baseline_paths': len(baseline['files']), 'allowed_parent_discovery_delta': changed, 'unexpected_baseline_changes': [], 'original_packets': preserved, 'original_test_support_unchanged': True, 'new_frozen_oracles_unchanged': True, 'candidate_sources_unchanged': True, 'pass': True}
dump('preservation.json', preservation)
put('final-status.snapshot', subprocess.check_output(['git', 'status', '--porcelain=v1', '-z']))
artifacts = [{'path': path.relative_to(root).as_posix(), 'sha256': sha(path.read_bytes()), 'bytes': path.stat().st_size} for path in sorted(out.iterdir()) if path.is_file()]
packet = {'phase': 'ASSERTION RED COMPLETE; RELEASE SOLE WRITER FOR FRESH HIGH REVIEW BEFORE PRODUCTION REPAIR', 'oracles_sha256': sha((out / 'frozen-oracles.json').read_bytes()), 'tests': frozen['tests'], 'candidate_sources': frozen['candidate_sources'], 'fresh_archived_tests': sum(row['tests'] for row in results), 'fresh_archived_failures': sum(row['failures'] for row in results), 'fresh_archived_pass': sum(row['tests'] - row['failures'] for row in results), 'results': results, 'noncounted_attempts': [{'leaf': 'init-red-1', 'native_exit': 5, 'scope': 'Infrastructure AccessDenied before Gradle; no execution'}, {'leaf': 'init-red-2', 'native_exit': 1, 'scope': 'Actual 8/7 summary but XML replaced by subsequent cleanup before archive; duplicate execution excluded from archived totals; followed by fresh explicit method-filter run'}], 'preservation': preservation, 'limits': ['Already-started cancellation gate is repository completion proxy, not actual filesystem unlink or established exact-URI UI reselect', 'Later recovery assertions after first RED failure are NOT_REACHED', 'No production changes or original frozen test/support edits', 'No init script, Koin bypass, ADB/emulator/install/ARTEMIS/commit/live routes/proof/scan/ledger', 'Fresh HIGH literal-policy and assertion review pending'], 'artifacts': artifacts}
dump('red-review-packet.json', packet)
print(json.dumps({'packet_sha256': sha((out / 'red-review-packet.json').read_bytes()), 'tests': packet['fresh_archived_tests'], 'failures': packet['fresh_archived_failures'], 'pass': packet['fresh_archived_pass'], 'preservation': preservation}, indent=2))
