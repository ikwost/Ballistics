import datetime, difflib, hashlib, json, pathlib, subprocess

root = pathlib.Path.cwd()
out = pathlib.Path(__file__).parent
red = root / 'docs/audits/math/reference/favorites-math-repair-v1'
def sha(raw):
    return hashlib.sha256(raw).hexdigest()
def put(name, raw):
    with (out / name).open('xb') as handle:
        handle.write(raw)
def dump(name, value):
    put(name, (json.dumps(value, indent=2) + '\n').encode())
prefix = 'feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/'
production = [prefix + 'AddEditProfileViewModel.kt', prefix + 'ProfileFormOperationOwnership.kt', prefix + 'components/BallisticAmmunitionBallisticsSection.kt']
existing = {production[0], production[2]}
baseline = json.loads((out / 'baseline.json').read_text())
deltas, unexpected = [], []
for row in baseline['files']:
    source = root / row['path']
    current = sha(source.read_bytes()) if source.is_file() else None
    if current != row['sha256']:
        delta = {'path': row['path'], 'before_sha256': row['sha256'], 'after_sha256': current}
        deltas.append(delta)
        if row['path'] not in existing:
            unexpected.append(delta)
red_raw = (red / 'red-review-packet.json').read_bytes()
assert sha(red_raw) == 'bdf67f68dae96c419d29b9060c1c40a1ac6b8c5b0dfd9ed584637150339be18d'
red_packet = json.loads(red_raw)
red_mismatches = [row['path'] for row in red_packet['artifacts'] if sha((root / row['path']).read_bytes()) != row['sha256']]
oracles = json.loads((red / 'frozen-oracles.json').read_text())
frozen_mismatches = [row['path'] for row in oracles['tests'] if sha((root / row['path']).read_bytes()) != row['sha256']]
assert not unexpected and not red_mismatches and not frozen_mismatches
assert {row['path'] for row in deltas} == existing
rows, repair_diff = [], []
routes = json.loads((root / 'docs/audits/math/source-scan-routing.json').read_text())['routes']
for path in production:
    source = root / path
    raw = source.read_bytes()
    leaf = source.name + '.after.snapshot'
    put(leaf, raw)
    before = (out / (source.name + '.before.snapshot')).read_bytes() if path in existing else b''
    route = next((row for row in routes if row['path'] == path), None)
    rows.append({'path': path, 'before_sha256': sha(before) if path in existing else None, 'sha256': sha(raw), 'snapshot': leaf, 'existing_route_ids': route['ids'] if route else [], 'candidate_review': 'PENDING whole-file HIGH review; existing route pin/anchors are historical for changed sources' if route else 'NEW production candidate: whole-file HIGH classification and route/case integration required'})
    repair_diff.extend(difflib.unified_diff(before.decode().splitlines(keepends=True), raw.decode().splitlines(keepends=True), fromfile='baseline/' + path, tofile='candidate/' + path))
put('repair-only.diff', ''.join(repair_diff).encode())
leaves = ['stability-green-2', 'async-green-1', 'presentation-green-1', 'compatibility-viewmodel-1', 'compatibility-snapshot-1', 'compatibility-prepare-1', 'compatibility-save-1', 'compatibility-select-1', 'compatibility-validate-1', 'compatibility-stability-1', 'compatibility-nodebutton-1', 'compatibility-dormancy-1', 'compatibility-velocity-2', 'compatibility-units-1']
results, test_sources = [], []
for leaf in leaves:
    result = json.loads((out / (leaf + '-outcome.json')).read_text())
    assert result['native_exit'] == 0 and result['failures'] == result['errors'] == result['skipped'] == 0
    xml_time = datetime.datetime.fromisoformat(result['timestamp'].replace('Z', '+00:00'))
    started = datetime.datetime.fromisoformat(result['started_utc'].replace('Z', '+00:00'))
    assert xml_time >= started, (leaf, xml_time, started)
    results.append(result)
    name = result['class'].removesuffix('.*')
    module = result['module'].strip(':').replace(':', '/')
    matches = list((root / module / 'src/test').rglob(name + '.kt'))
    assert len(matches) == 1, matches
    raw = matches[0].read_bytes()
    source_leaf = name + '.source.snapshot'
    put(source_leaf, raw)
    test_sources.append({'class': name, 'path': matches[0].relative_to(root).as_posix(), 'sha256': sha(raw), 'snapshot': source_leaf})
preservation = {'baseline_files': len(baseline['files']), 'authorized_existing_source_deltas': deltas, 'authorized_new_source': production[1], 'unexpected_baseline_changes': unexpected, 'original_red_packet_sha256': sha(red_raw), 'original_red_artifact_pins': len(red_packet['artifacts']), 'original_red_artifact_mismatches': red_mismatches, 'frozen_test_mismatches': frozen_mismatches, 'pass': True, 'h01_qualification': 'Fresh baseline pins current H01 views and helper files. Old Favorites baseline pins remain historical captures; seven original H01 raw logs resolve through native-log-resolution-v1/resolution-manifest.json to exact original-h01.zip entries. No all-old-7315-current hash assertion.'}
dump('preservation.json', preservation)
put('final-status.snapshot', subprocess.check_output(['git', 'status', '--porcelain=v1', '-z']))
artifacts = [{'path': path.relative_to(root).as_posix(), 'sha256': sha(path.read_bytes())} for path in sorted(out.iterdir()) if path.is_file()]
packet = {'phase': 'MEDIUM bounded production repair GREEN COMPLETE; fresh full HIGH candidate review PENDING; sole writer released after packet', 'production_sources': rows, 'test_sources': test_sources, 'regression_tests': sum(row['tests'] for row in results[:3]), 'compatibility_tests': sum(row['tests'] for row in results[3:]), 'fresh_executed_total': sum(row['tests'] for row in results), 'fresh_native_invocations': len(results), 'fresh_results': results, 'nonfresh_attempts': [{'leaf': 'stability-green-1', 'native_exit': 5, 'disposition': 'AccessDenied infrastructure before Gradle, NOT_EXECUTED; no fresh XML'}, {'leaf': 'compatibility-velocity-1', 'native_exit': 0, 'disposition': 'Historical 2026-10-09 XML reuse, not counted as current execution; followed by fresh normal named-class method-filter invocation'}], 'preservation': preservation, 'attached_case_ids_review_required': sorted({case for row in rows for case in row['existing_route_ids']}), 'limits': ['APP-02 cross-repository atomicity OPEN', 'B13 live ambient/powder/node/zero-temperature consumption OPEN', 'APP-16 plain navigation/per-entry lifetime OPEN; reset/reentry tests use explicit reachable ResetForm, DiscardDraft or SaveSuccessConsumed ownership only', 'device/emulator/ADB/process-death/hardware NOT_RUN', 'empirical Miller/scientific accuracy UNVERIFIED; frozen independent values establish displayed-input coherence only', 'runtime/performance/allocation NOT_RUN', 'DI runtime creation correctness NOT_RUN; all native invocations normal without init scripts or DI bypass', 'documentation/string gates NOT_RUN: no resources changed, metadata follow-on pending', 'no live route, proof, ledger or scan publication; new holder requires HIGH source-bound classification'], 'artifacts': artifacts}
dump('green-review-packet.json', packet)
print(json.dumps({'packet': (out / 'green-review-packet.json').relative_to(root).as_posix(), 'packet_sha256': sha((out / 'green-review-packet.json').read_bytes()), 'regressions': packet['regression_tests'], 'compatibility': packet['compatibility_tests'], 'fresh_total': packet['fresh_executed_total'], 'fresh_native_invocations': len(results), 'production_sources': rows, 'case_ids_review_required': packet['attached_case_ids_review_required'], 'preservation': preservation}, indent=2))
