from pathlib import Path
import hashlib
import json
import xml.etree.ElementTree as ET

root = Path.cwd()
ref = root / 'docs/audits/math/reference'
source = root / 'core/designsystem/src/main/java/com/eli/ballisticspec/core/designsystem/ui/components/BallisticUnitTextField.kt'

def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest().upper()

def write_new(name, value):
    with (ref / name).open('x', encoding='utf-8', newline='\n') as stream:
        json.dump(value, stream, indent=2)
        stream.write('\n')

old = (ref / 'u23-before-BallisticUnitTextField.kt.snapshot').read_bytes()
current = source.read_bytes()
assert current.replace(b'                if (!canonical.isFinite()) return@BallisticSpecTextField\r\n', b'').replace(b'                if (!canonical.isFinite()) return@BallisticSpecTextField\n', b'') == old
prep = json.loads((ref / 'u23-preparation-review-packet.json').read_text(encoding='utf-8'))
for pin in prep['pinned_files']:
    path = root / pin['path']
    if path != source:
        assert sha(path) == pin['sha256'], pin['path']
converter = next(root.glob('core/model/src/main/java/**/UnitConverterUtil.kt'))
assert sha(converter) == '4CDBE2E6E1C2039D26D05D2E1C3E91D340A9F310AEDAA605B0FE8E8E5116D72A'

protected = []
hygiene = {row['path']: row for row in json.loads((ref / 'o05-log-hygiene-final-proof.json').read_text(encoding='utf-8'))['records']}
ui = json.loads((ref / 'w08-ui-final-review-packet.json').read_text(encoding='utf-8'))
ui_pins = {row['path']: row['sha256'] for row in ui['pinned_files']}
for group in prep['protected']:
    path = ref / group['packet']
    assert sha(path) == group['sha256']
    packet = json.loads(path.read_text(encoding='utf-8'))
    for pin in packet['pinned_files']:
        value = sha(root / pin['path'])
        if value != pin['sha256']:
            if group['packet'] == 'w08-final-source-review-packet.json' and Path(pin['path']).name == 'WezSimulationSheet.kt':
                assert value == ui_pins[pin['path']]
            else:
                row = hygiene[pin['path']]
                assert value == row['current_sha256'] and pin['sha256'] == sha(root / row['archive'])
    protected.append(group)

suites = []
compiler = []
for stage, count in [('u23-field-green', 12), ('u23-setup-green', 3)]:
    suite = ET.parse(ref / (stage + '.xml')).getroot()
    assert int(suite.attrib['tests']) == count and suite.attrib['failures'] == '0' and suite.attrib['errors'] == '0'
    exit_record = json.loads((ref / (stage + '-native-exit.json')).read_text(encoding='utf-8'))
    assert exit_record['helper_native_exit'] == 0
    records = []
    for path in sorted(ref.iterdir()):
        if path.name.startswith(stage + '-executed_') and path.suffix == '.json':
            value = json.loads(path.read_text(encoding='utf-8'))
            assert value['incremental'] is False and value['compiler_execution'] == 'doFirst reached'
            records.append(path.name)
    assert records
    compiler.append({'stage': stage, 'actual_doFirst_false_count': len(records)})
    suites.append({'archive': stage + '.xml', 'attributes': suite.attrib, 'helper_native_exit': 0})

proof = {
    'status': 'U23 bounded source/test repair frozen; high source review pending.',
    'before_sha256': hashlib.sha256(old).hexdigest().upper(),
    'after_sha256': sha(source),
    'exact_delta': 'One canonical.isFinite guard before lastEmittedCanonical mutation and callback. Removing that line reconstructs exact before bytes. Raw edit and display validation paths remain unchanged; finite negative and zero values remain supported.',
    'prepared_pins': {'count': len(prep['pinned_files']), 'authorized_exception': source.relative_to(root).as_posix(), 'other_mismatches': 0},
    'protected': protected,
    'suites': suites,
    'compiler': compiler,
    'regression_attribution': 'Three finite-edit converted NaN/+Infinity/-Infinity callback assertion REDs now pass with later raw retention/validator/recovery checks executed. These later checks were not individually RED on baseline. Nine field controls and three Setup first-coverage controls retain their expectations.',
    'history': 'Original EditableText visual-suffix fixture mismatch and aborted Python capture remain immutable in preparation. Corrected baseline uses InputText; no additional fixture changes during repair.',
    'cost': 'One O(1) finite guard by source inspection; runtime latency and allocation not measured.',
    'not_run': 'Device/emulator/IME/physical keyboard and DI compile-safety correctness. Temporary existing Koin compiler-safety bypass is not DI validation.',
    'public_api_schema_resources_build_converter': 'unchanged',
    'git_diff_check_exit': json.loads((ref / 'u23-final-diff-exit.json').read_text(encoding='utf-8'))['git_diff_check_exit'],
}
assert proof['git_diff_check_exit'] == 0
write_new('u23-final-source-proof.json', proof)
paths = [source, converter, ref / 'u23-preparation-review-packet.json', ref / 'u23-final-source-proof.json', ref / 'u23-freeze-final-source.py', ref / 'u23-repair-source.diff', ref / 'u23-final-diff-check.txt', ref / 'u23-final-diff-exit.json']
paths += list((root / 'app/src/test/java/com/eli/ballisticspec/ui/fields').glob('*.kt'))
paths += [p for p in ref.iterdir() if p.is_file() and (p.name.startswith('u23-field-green') or p.name.startswith('u23-setup-green'))]
pins = [{'path': p.relative_to(root).as_posix(), 'sha256': sha(p)} for p in sorted(set(paths))]
write_new('u23-final-source-review-packet.json', {'status': proof['status'], 'preparation_sha256': sha(ref / 'u23-preparation-review-packet.json'), 'protected': protected, 'proof': 'u23-final-source-proof.json', 'pinned_files': pins})
print(sha(ref / 'u23-final-source-review-packet.json'), len(pins))
