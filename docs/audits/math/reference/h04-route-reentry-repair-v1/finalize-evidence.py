import datetime
import difflib
import hashlib
import json
from pathlib import Path

P = Path(__file__).resolve().parent
ROOT = P.parents[4]
REG = P.with_name('h04-route-reentry-reg-v2')
screen = ROOT / 'feature/hitfactor/impl/src/main/java/com/eli/ballisticspec/feature/hitfactor/ui/HitFactorScreen.kt'
before = (P / 'before-HitFactorScreen.kt').read_text(encoding='utf-8')
after = screen.read_text(encoding='utf-8')
with (P / 'candidate-only.patch').open('x', encoding='utf-8', newline='\n') as stream:
    stream.writelines(difflib.unified_diff(before.splitlines(True), after.splitlines(True), fromfile='baseline/HitFactorScreen.kt', tofile='candidate/HitFactorScreen.kt'))
checks = []
for packet in (REG, P):
    for end in sorted(packet.glob('*-end.json')):
        result = json.loads(end.read_text())
        start = json.loads(end.with_name(end.name.replace('-end.json', '-start.json')).read_text())
        origin = datetime.datetime.fromisoformat(start['utc'])
        records = result['freshXml']
        assert records
        for record in records:
            assert datetime.datetime.fromisoformat(record['mtimeUtc']) >= origin
            assert datetime.datetime.fromisoformat(record['suiteTimestamp'].replace('Z', '+00:00')) >= origin
        checks.append({'attempt': end.stem, 'nativeExit': result['nativeExit'], 'freshXml': records})
tests = {}
for path in (ROOT / 'app/src/test/java/com/eli/ballisticspec/ui/navigation').glob('HitFactorRouteReentry*.kt'):
    assert path.read_bytes() == (REG / ('frozen-' + path.name)).read_bytes()
    assert 'constructed.last()' not in path.read_text()
    tests[str(path.relative_to(ROOT))] = hashlib.sha256(path.read_bytes()).hexdigest()
with (P / 'freshness-and-test-preservation.json').open('x', encoding='utf-8') as stream:
    json.dump({'checks': checks, 'unchangedV2Tests': tests}, stream, indent=2)
for packet in (REG, P):
    files = sorted(path for path in packet.iterdir() if path.is_file())
    manifest = {'phase': 'baseline RED' if packet == REG else 'provisional repair GREEN',
                'reviewRequired': 'Fresh HIGH full Screen review for H01,H02,H03,H04,U19',
                'files': [{'path': str(path.relative_to(ROOT)).replace('\\', '/'), 'bytes': path.stat().st_size,
                           'sha256': hashlib.sha256(path.read_bytes()).hexdigest()} for path in files]}
    with (packet / 'manifest.json').open('x', encoding='utf-8', newline='\n') as stream:
        json.dump(manifest, stream, indent=2)
        stream.write('\n')
