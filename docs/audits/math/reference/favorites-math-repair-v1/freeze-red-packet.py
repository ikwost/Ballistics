import hashlib, json, pathlib
root = pathlib.Path.cwd()
out = pathlib.Path(__file__).parent
def digest(path): return hashlib.sha256(path.read_bytes()).hexdigest()
baseline = json.loads((out / 'baseline.json').read_text())
changed = []
for row in baseline['files']:
 path = root / row['path']
 if not path.is_file() or digest(path) != row['sha256']: changed.append(row['path'])
frozen = json.loads((out / 'frozen-oracles.json').read_text())
test_changes = [row['path'] for row in frozen['tests'] if digest(root / row['path']) != row['sha256']]
preservation = {'baseline_paths': len(baseline['files']), 'changed_inherited_paths': changed, 'changed_frozen_tests': test_changes, 'pass': not changed and not test_changes}
with (out / 'preservation.json').open('xb') as handle: handle.write((json.dumps(preservation, indent=2) + '\n').encode())
if changed or test_changes: raise RuntimeError(preservation)
results = [json.loads((out / (phase + '-outcome.json')).read_text()) for phase in ['stability-red', 'async-red', 'presentation-red']]
packet = {'phase': 'REGRESSION RED COMPLETE; STOP AND RELEASE BEFORE PRODUCTION', 'oracles_sha256': digest(out / 'frozen-oracles.json'), 'preservation': preservation, 'results': [{key: row[key] for key in ['class','native_exit','tests','failures','errors','xml_sha256','xml_snapshot']} for row in results], 'assertion_types': sorted({case['type'] for row in results for case in row['testcases'] if case['outcome'] == 'FAIL'}), 'executed_total': sum(int(row['tests']) for row in results), 'actual_assertion_failures': sum(int(row['failures']) for row in results), 'production_changes': [], 'infra_attempts': [{'command': 'run_test.ps1 -Class ProfileDraftStabilityCoherenceTest -Module :feature:favorites:impl -q', 'exit': 1, 'outcome': 'Access denied before Gradle; distinct from RED; same normal runner escalation then approved'}], 'next_gate': 'Fresh HIGH seam/proposal review before separately assigned MEDIUM production repair', 'not_run': ['emulator/device/ADB', 'hardware/process-death', 'science accuracy', 'APP-02 atomicity', 'B13 live context', 'compatibility classes pending production repair'], 'artifacts': []}
for path in sorted(out.iterdir()):
 if path.is_file() and path.name not in ('red-review-packet.json',): packet['artifacts'].append({'path': path.relative_to(root).as_posix(), 'sha256': digest(path)})
data = (json.dumps(packet, indent=2) + '\n').encode()
with (out / 'red-review-packet.json').open('xb') as handle: handle.write(data)
print(json.dumps({key: packet[key] for key in ['phase','preservation','results','assertion_types','executed_total','actual_assertion_failures','production_changes']}, indent=2))
print('RED PACKET SHA256 ' + hashlib.sha256(data).hexdigest())
