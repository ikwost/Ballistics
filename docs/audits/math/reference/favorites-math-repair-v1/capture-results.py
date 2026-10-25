import hashlib, json, pathlib, sys, xml.etree.ElementTree as ET
root = pathlib.Path.cwd()
out = pathlib.Path(__file__).parent
class_name, module, phase = sys.argv[1:]
base = root / module / 'build/test-results/testDebugUnitTest'
matches = list(base.glob('TEST-*' + class_name + '.xml'))
if len(matches) != 1: raise RuntimeError(f'Expected one fresh class XML: {matches}')
raw = matches[0].read_bytes()
tree = ET.fromstring(raw)
rows = []
for case in tree.findall('testcase'):
 failure = case.find('failure')
 rows.append({'name': case.attrib['name'], 'outcome': 'FAIL' if failure is not None else 'PASS', 'type': failure.attrib.get('type') if failure is not None else None, 'message': failure.attrib.get('message') if failure is not None else None})
leaf = phase + '.xml.snapshot'
with (out / leaf).open('xb') as handle: handle.write(raw)
packet = {'class': class_name, 'module': module, 'native_exit': 1 if int(tree.attrib['failures']) else 0, 'tests': tree.attrib['tests'], 'failures': tree.attrib['failures'], 'errors': tree.attrib.get('errors'), 'timestamp': tree.attrib.get('timestamp'), 'xml_sha256': hashlib.sha256(raw).hexdigest(), 'xml_snapshot': leaf, 'testcases': rows}
with (out / (phase + '-outcome.json')).open('xb') as handle: handle.write((json.dumps(packet, indent=2) + '\n').encode())
print(json.dumps(packet, indent=2))
