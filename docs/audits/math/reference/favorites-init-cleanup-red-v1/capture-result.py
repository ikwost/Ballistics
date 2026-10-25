import hashlib, json, pathlib, sys, xml.etree.ElementTree as ET

root = pathlib.Path.cwd()
out = pathlib.Path(__file__).parent
class_name, module, leaf = sys.argv[1:]
record = json.loads((out / (leaf + '-exit.json')).read_text())
matches = list((root / module / 'build/test-results').glob('*/TEST-*' + class_name + '.xml'))
if len(matches) != 1:
    raise RuntimeError(f'Expected one named-class XML: {matches}')
raw = matches[0].read_bytes()
tree = ET.fromstring(raw)
cases = []
for case in tree.findall('testcase'):
    failure, error, skipped = case.find('failure'), case.find('error'), case.find('skipped')
    cases.append({'name': case.attrib['name'], 'outcome': 'FAIL' if failure is not None or error is not None else 'SKIP' if skipped is not None else 'PASS'})
packet = dict(record, tests=int(tree.attrib['tests']), failures=int(tree.attrib['failures']), errors=int(tree.attrib.get('errors', 0)), skipped=int(tree.attrib.get('skipped', 0)), timestamp=tree.attrib.get('timestamp'), xml_source=str(matches[0].relative_to(root)), xml_sha256=hashlib.sha256(raw).hexdigest(), xml_snapshot=leaf + '.xml.snapshot', testcases=cases)
for name, data in [(leaf + '.xml.snapshot', raw), (leaf + '-outcome.json', (json.dumps(packet, indent=2) + '\n').encode())]:
    with (out / name).open('xb') as handle:
        handle.write(data)
print(json.dumps({key: value for key, value in packet.items() if key != 'testcases'}, indent=2))
