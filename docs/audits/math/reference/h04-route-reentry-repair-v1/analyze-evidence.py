import hashlib
import json
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[5]
PACKET = Path(__file__).resolve().parent
REG = PACKET.with_name('h04-route-reentry-reg-v2')

def new_json(path, value):
    with path.open('x', encoding='utf-8', newline='\n') as stream:
        json.dump(value, stream, indent=2)
        stream.write('\n')

for packet in (REG, PACKET):
    summaries = []
    for path in sorted(packet.glob('*-fresh-TEST-*.xml')):
        suite = ET.parse(path).getroot()
        cases = []
        for case in suite.findall('testcase'):
            failure = case.find('failure')
            cases.append({'name': case.get('name'), 'failure': failure.attrib if failure is not None else None,
                          'stack': failure.text if failure is not None else None})
        summaries.append({'file': path.name, 'suite': suite.attrib, 'cases': cases})
        for tag in ('system-out', 'system-err'):
            with (packet / (path.stem + '-' + tag + '.log')).open('x', encoding='utf-8', newline='') as stream:
                stream.write(suite.findtext(tag) or '')
    new_json(packet / 'native-results.json', summaries)

screen = ROOT / 'feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorScreen.kt'
before = (PACKET / 'before-HitFactorScreen.kt').read_bytes()
after = screen.read_bytes()
def share(data):
    start = data.index(b'fun generateHitFactorShareText(')
    return data[start:data.index(b'@Composable', start)]
old_share, new_share = share(before), share(after)
assert old_share == new_share
pins = json.loads((REG / 'v1-preservation-pins.json').read_text(encoding='utf-8'))
for path, digest in pins.items():
    assert hashlib.sha256((ROOT / path).read_bytes()).hexdigest() == digest, path
new_json(PACKET / 'preservation-check.json', {
    'v1FilesUnchanged': len(pins),
    'shareFunctionBytesUnchanged': True,
    'shareBytes': len(old_share),
    'shareSha256': hashlib.sha256(old_share).hexdigest(),
    'currentScreenSha256': hashlib.sha256(after).hexdigest(),
})
