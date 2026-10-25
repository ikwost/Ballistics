import hashlib, json, pathlib, sys, datetime, xml.etree.ElementTree as ET

root = pathlib.Path.cwd()
out = pathlib.Path(__file__).parent
class_name, module, leaf = sys.argv[1:]
record = json.loads((out / (leaf + '-exit.json')).read_text())
matches = list((root / module / 'build/test-results').glob('*/TEST-*' + class_name + '.xml'))
if len(matches) != 1:
    raise RuntimeError(f'Expected one named-class XML: {matches}')
started = datetime.datetime.fromisoformat(record['started_utc'].replace('Z', '+00:00')).timestamp()
if matches[0].stat().st_mtime < started:
    raise RuntimeError('Reused XML detected: invoke a distinct supported class selector')
raw = matches[0].read_bytes()
tree = ET.fromstring(raw)
if tree.attrib['timestamp'] < record['started_utc'][:23]:
    raise RuntimeError('Reused XML suite timestamp: exclude and use distinct supported named selector')
cases = []
for case in tree.findall('testcase'):
    failure, error, skipped = case.find('failure'), case.find('error'), case.find('skipped')
    cases.append({'name': case.attrib['name'], 'outcome': 'FAIL' if failure is not None or error is not None else 'SKIP' if skipped is not None else 'PASS'})
packet = dict(record, tests=int(tree.attrib['tests']), failures=int(tree.attrib['failures']), errors=int(tree.attrib.get('errors', 0)), skipped=int(tree.attrib.get('skipped', 0)), timestamp=tree.attrib.get('timestamp'), xml_source=str(matches[0].relative_to(root)), xml_sha256=hashlib.sha256(raw).hexdigest(), xml_snapshot=leaf + '.xml.snapshot', testcases=cases)
source_paths = [p for base in ['feature/favorites/impl/src', 'app/src', 'core/domain/src', 'core/model/src'] for p in (root/base).rglob('*.kt') if p.name in [class_name+'.kt', 'AddEditProfileViewModel.kt', 'ProfileFormOperationOwnership.kt', 'AddEditProfileAmmunitionSection.kt', 'ProfilePublicationFixture.kt']]
packet['tested_source_pins'] = [{'path': str(p.relative_to(root)).replace('\\','/'), 'sha256': hashlib.sha256(p.read_bytes()).hexdigest()} for p in source_paths]
packet['xml_file_modified_utc'] = datetime.datetime.fromtimestamp(matches[0].stat().st_mtime, datetime.timezone.utc).isoformat()
packet['fresh_xml'] = True
for name, data in [(leaf + '.xml.snapshot', raw), (leaf + '-outcome.json', (json.dumps(packet, indent=2) + '\n').encode())]:
    with (out / name).open('xb') as handle:
        handle.write(data)
print(json.dumps({key: value for key, value in packet.items() if key != 'testcases'}, indent=2))
