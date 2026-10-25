from pathlib import Path
import hashlib
import json
import xml.etree.ElementTree as ET

root = Path.cwd()
ref = root / 'docs/audits/math/reference'

def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest().upper()

def write_new(name, value):
    with (ref / name).open('x', encoding='utf-8', newline='\n') as stream:
        json.dump(value, stream, indent=2)
        stream.write('\n')

plan = json.loads((ref / 'u23-predeclared-plan.json').read_text(encoding='utf-8'))
for path, digest in plan['source_expected'].items():
    assert sha(root / path) == digest, path

hygiene = json.loads((ref / 'o05-log-hygiene-final-proof.json').read_text(encoding='utf-8'))['records']
exceptions = {row['path']: row for row in hygiene}
protected = []
ui_pins = {pin['path']: pin['sha256'] for pin in json.loads((ref / 'w08-ui-final-review-packet.json').read_text(encoding='utf-8'))['pinned_files']}
for name in ['o05-final-source-review-packet.json', 'o05-documentation-corrected-review-packet.json', 'w08-ui-final-review-packet.json', 'w08-final-source-review-packet.json']:
    packet = json.loads((ref / name).read_text(encoding='utf-8'))
    pins = packet['pinned_files']
    historical_logs = 0
    historical_sheet = 0
    for pin in pins:
        path = root / pin['path']
        if sha(path) != pin['sha256']:
            if name == 'w08-final-source-review-packet.json' and path.name == 'WezSimulationSheet.kt':
                assert sha(path) == ui_pins[pin['path']]
                historical_sheet += 1
                continue
            row = exceptions.get(pin['path'])
            assert row and pin['sha256'] == row['old_sha256'], pin['path']
            assert sha(root / row['archive']) == pin['sha256']
            assert sha(path) == row['current_sha256']
            historical_logs += 1
    protected.append({'packet': name, 'sha256': sha(ref / name), 'pins_checked': len(pins), 'approved_historical_log_exceptions': historical_logs, 'previously_approved_W08_Sheet_exception': historical_sheet, 'other_mismatches': 0})

suites = []
for name in ['u23-field-aborted-capture-original.xml', 'u23-field-corrected-red.xml', 'u23-setup-first.xml']:
    suite = ET.parse(ref / name).getroot()
    suites.append({'archive': name, 'attributes': suite.attrib, 'failures': [{'method': case.attrib['name'], 'message': case.find('failure').attrib.get('message', '')} for case in suite.findall('testcase') if case.find('failure') is not None]})
assert suites[1]['attributes']['tests'] == '12' and suites[1]['attributes']['failures'] == '3'
assert suites[2]['attributes']['tests'] == '3' and suites[2]['attributes']['failures'] == '0'

compiler = []
for prefix in ['u23-field-red', 'u23-field-corrected-red', 'u23-setup-red']:
    records = []
    for path in sorted(ref.iterdir()):
        if path.name.startswith(prefix + '-executed_') and path.suffix == '.json':
            value = json.loads(path.read_text(encoding='utf-8'))
            assert value.get('incremental') is False, (path.name, value)
            records.append(path.name)
    assert records, prefix
    compiler.append({'prefix': prefix, 'actual_doFirst_false_records': len(records), 'selected_only_is_not_execution': True})

proof = {
    'status': 'U23 regression-only preparation; production unchanged; high preparation review pending.',
    'source_expected': plan['source_expected'],
    'suites': suites,
    'attribution': 'Original field 12/10 comprises three genuine converted-canonical callback failures and seven visual-suffix fixture mismatches; two typed-letter controls already passed. Corrected InputText field 12/3 retains exactly three genuine failures and nine passing controls. Setup 3/3 is first coverage, not a repaired production defect. Recovery assertions after first no-emission failures were not reached.',
    'capture_history': 'First Python capture wrapper blocked after tests completed. Original XML was recovered and archived before verified owned PID 33292 termination. No child or Java/service was terminated. Original helper native exit is unavailable; wrapper termination is not helper exit. Corrected field and Setup use direct PowerShell and retained actual helper exits.',
    'fixture_delta': 'Only SemanticsProperties.EditableText to InputText in both raw getters; all expected literals, callback/bit/validation/recovery assertions unchanged. Setup correction preceded its first execution.',
    'compiler': compiler,
    'DI_validation': 'NOT_RUN: invocation-only Koin compile-safety bypass; no build changes.',
    'protected': protected,
    'not_run': ['emulator/device/IME and keyboard behavior', 'physical-device process lifecycle', 'production repair'],
}
write_new('u23-preparation-proof.json', proof)
paths = [path for path in ref.iterdir() if path.is_file() and path.name.startswith('u23-') and path.name != 'u23-preparation-review-packet.json']
paths += [root / path for path in plan['source_expected']]
paths += list((root / 'app/src/test/java/com/eli/ballisticspec/ui/fields').glob('*.kt'))
pins = [{'path': path.relative_to(root).as_posix(), 'sha256': sha(path)} for path in sorted(paths)]
write_new('u23-preparation-review-packet.json', {'status': proof['status'], 'proof': 'u23-preparation-proof.json', 'protected': protected, 'pinned_files': pins})
print(sha(ref / 'u23-preparation-review-packet.json'), len(pins))
