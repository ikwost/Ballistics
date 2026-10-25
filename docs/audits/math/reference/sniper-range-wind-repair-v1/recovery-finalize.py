from pathlib import Path
import hashlib, json, subprocess, datetime, xml.etree.ElementTree as ET

p = Path(__file__).parent
def pin(f):
    b = f.read_bytes()
    return {'bytes': len(b), 'sha256': hashlib.sha256(b).hexdigest().upper()}
def write(name, value):
    f = p / name
    assert not f.exists(), f
    f.write_text(json.dumps(value, indent=2) + '\n', encoding='utf-8')

allowed = {
    'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt',
    'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/MultiTargetRangeCardView.kt',
    'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperHudLayouts.kt',
    'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/WindRoseDial.kt',
    'docs/audits/math/reference/index.md',
}
preservation = {}
for n in ['baseline-pins.json', 'recovery-baseline-pins.json']:
    d = json.loads((p / n).read_text(encoding='utf-8'))
    changed, missing = [], []
    for name, old in d['files'].items():
        f = Path(name)
        if not f.is_file(): missing.append(name)
        elif pin(f)['sha256'] != old['sha256'].upper(): changed.append(name)
    permitted = allowed if n == 'baseline-pins.json' else {'docs/audits/math/reference/index.md'}
    preservation[n] = {'total': len(d['files']), 'changed': changed, 'missing': missing,
                       'unexpected': [s for s in changed if s not in permitted],
                       'result': 'PASS' if not missing and all(s in permitted for s in changed) else 'FAIL'}
write('recovery-preservation.json', preservation)
cases = []
for f in sorted(p.glob('*-exit.json')):
    d = json.loads(f.read_text(encoding='utf-8'))
    if 'class' not in d: continue
    for x in d['xml']:
        if not x['fresh']: continue
        a = p / x['archive']
        assert pin(a)['sha256'] == x['sha256'].upper()
        suite = ET.parse(a).getroot()
        for c in suite.findall('testcase'):
            fail = c.find('failure')
            err = c.find('error')
            cases.append({'attempt': f.name, 'class': c.get('classname'), 'case': c.get('name'),
                          'result': 'FAIL' if fail is not None or err is not None else 'PASS',
                          'nativeExit': d['nativeExit'], 'xml': x['archive'], 'xmlSha256': x['sha256'],
                          'suiteTimestampUtc': x['suiteTimestampUtc'], 'startUtc': d['startUtc']})
write('recovery-case-outcomes.json', {'cases': cases})
write('recovery-production-pins.json', {s: pin(Path(s)) for s in sorted(allowed) if s.endswith('.kt')})
for name, args in [('recovery-final.diff', ['diff', '--binary']),
                   ('recovery-final-status.snapshot', ['status', '--porcelain=v1', '-uall']),
                   ('recovery-final-staged.diff', ['diff', '--cached', '--binary'])]:
    f = p / name
    assert not f.exists()
    f.write_bytes(subprocess.run(['git', *args], check=True, capture_output=True).stdout)
print(json.dumps({'preservation': preservation, 'freshCases': len(cases)}, indent=2))
