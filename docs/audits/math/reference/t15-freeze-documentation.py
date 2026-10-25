from pathlib import Path
import hashlib, json, subprocess, re

root = Path(__file__).resolve().parents[4]
ref = root / 'docs/audits/math/reference'
sha = lambda b: hashlib.sha256(b).hexdigest().upper()
def create(name, data):
    with (ref / name).open('xb') as f:
        f.write(data)

proof = json.loads((ref / 't15-documentation-append-proof.json').read_bytes())
docs = {p['path']: p for p in proof['records']}
for path, p in docs.items():
    old = (ref / p['before']).read_bytes()
    current = (root / path).read_bytes()
    assert sha(old) == p['before_sha'] and sha(current) == p['after_sha'] and current.startswith(old)
    assert not current.startswith(b'\xef\xbb\xbf')

protected = []
for name in ['t15-final-source-review-packet.json', 't15-preparation-review-packet.json', 't03-documentation-review-packet.json', 't03-final-source-review-packet.json', 't02-final-source-review-packet.json', 't13-final-source-review-packet.json', 't05-final-source-review-packet.json', 't17-final-source-review-packet.json']:
    data = (ref / name).read_bytes()
    packet = json.loads(data)
    exceptions = []
    for p in packet['pinned_files']:
        current = sha((root / p['path']).read_bytes())
        if current == p['sha256']:
            continue
        assert name == 't03-documentation-review-packet.json' and p['path'] in docs and p['sha256'] == docs[p['path']]['before_sha']
        exceptions.append(dict(path=p['path'], reason='Authorized T15 append; exact previous byte prefix retained'))
    protected.append(dict(packet=name, sha256=sha(data), pins_checked=len(packet['pinned_files']), approved_exceptions=exceptions, mismatches=0))
assert protected[0]['sha256'] == 'BBCB4DD4CF2EB1AF6FE76EF9D8C45604F0DA9069EF957204E64CD41F7F190957'
assert protected[1]['sha256'] == 'A11B197EE84AF2B62E2186E8ACD3F5359BA6568518A75B0FCD18F55874A513F7'

assert json.loads((ref / 't15-doc-verify-exit.json').read_bytes())['native_exit'] == 0
log = (ref / 't15-doc-verify-output.txt').read_text(encoding='utf-8')
counts = re.search(r'Docs: (\d+); references: (\d+)', log)
okf = re.search(r'OKF project: (\d+) concepts, (\d+) failures', log)
assert counts and okf and okf[2] == '0'
owned = list(docs) + ['docs/audits/math/reference/t15-append-documentation.py', 'docs/audits/math/reference/t15-freeze-documentation.py']
diff = subprocess.run(['git', 'diff', '--check', '--', *owned], cwd=root, capture_output=True)
create('t15-doc-diff-output.txt', diff.stdout + diff.stderr)
create('t15-doc-diff-exit.json', (json.dumps(dict(native_exit=diff.returncode, paths=owned))+'\n').encode('utf-8'))
assert diff.returncode == 0

names = ['t15-doc-baseline-status.txt', 't15-doc-baseline-diff.patch', 't15-documentation-append-proof.json', 't15-append-documentation.py', 't15-freeze-documentation.py', 't15-doc-verify-output.txt', 't15-doc-verify-exit.json', 't15-doc-diff-output.txt', 't15-doc-diff-exit.json']
for p in docs.values():
    names.extend([p['before'], p['diff']])
pins = [dict(path='docs/audits/math/reference/'+n, sha256=sha((ref/n).read_bytes())) for n in sorted(set(names))]
pins.extend(dict(path=path, sha256=p['after_sha']) for path, p in docs.items())
packet = dict(status='T15 bounded documentation frozen; HIGH review pending', source_high=protected[0]['sha256'], preparation_high=protected[1]['sha256'], prior_documentation_high='3D8FDA95BC7D09A16DF0853EA9474AE23BBB7285C151D9851E896C2764B7656C', current_cases=102, original_cases=99, append_only_documents=6, verification=dict(full_all_stream_utf8_no_bom=True, documents=int(counts[1]), references=int(counts[2]), okf_concepts=int(okf[1]), okf_failures=int(okf[2]), native_exit=0, diff_exit=0, diff_scope='Owned document/script paths only'), source_tests_resources='Read-only during documentation; no application/build/schema/resource/test writes', protected=protected, pinned_files=pins)
create('t15-documentation-review-packet.json', (json.dumps(packet, indent=2)+'\n').encode('utf-8'))
print(sha((ref/'t15-documentation-review-packet.json').read_bytes()), len(pins), packet['verification'])
