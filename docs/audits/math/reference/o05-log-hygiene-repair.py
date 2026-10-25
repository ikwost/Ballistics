"""Parent/high approved nine-log encoding conversion, preserving exact raw history."""
from pathlib import Path
import hashlib
import json
import subprocess
root = Path.cwd()
ref = root / 'docs/audits/math/reference'
sha = lambda data: hashlib.sha256(data).hexdigest().upper()
plan_path = ref / 'o05-log-hygiene-predeclared-plan.json'
assert sha(plan_path.read_bytes()) == 'B7B54EAE8B3A5E5844B75BD20CF48442ABF262BDDDC6D0AB5426C4B94836E190'
plan = json.loads(plan_path.read_text(encoding='utf-8'))
records = []
for entry in plan['files']:
    path = root / entry['path']
    raw = path.read_bytes()
    assert sha(raw) == entry['old_sha256'] and raw.startswith(b'\xff\xfe')
    text = raw.decode('utf-16', errors='strict')
    new = text.encode('utf-8', errors='strict')
    assert sha(new) == entry['utf8_target_sha256']
    assert new.decode('utf-8') == text and not new.startswith(b'\xef\xbb\xbf')
    archive = root / entry['archive']
    with archive.open('xb') as stream: stream.write(raw)
    assert sha(archive.read_bytes()) == entry['old_sha256']
    assert path.read_bytes() == raw, 'Compare-and-swap old bytes immediately before write'
    path.write_bytes(new)
    records.append({**entry, 'archive_sha256': sha(archive.read_bytes()), 'current_sha256': sha(path.read_bytes()), 'strict_decoded_text_equal': True})
with (ref / 'o05-log-hygiene-final-proof.json').open('xb') as stream:
    stream.write((json.dumps({'authorization': 'High exact-nine-path plan PASS; parent explicitly authorized conversion.', 'records': records,
                             'history': 'Old packet/log SHAs resolve to exact raw archives. XML/JSON/source/tests/resources unchanged. Encoding-only; no tests rerun.'}, indent=2) + '\n').encode('utf-8'))
result = subprocess.run(['C:/Windows/System32/WindowsPowerShell/v1.0/powershell.exe','-NoProfile','-ExecutionPolicy','Bypass','-File','scripts/agent/verify_docs.ps1'],capture_output=True)
with (ref / 'o05-doc-verify-hygiene-green.txt').open('xb') as stream: stream.write(result.stdout + result.stderr)
diff = subprocess.run(['git','diff','--check'],capture_output=True)
with (ref / 'o05-doc-diff-hygiene-green.txt').open('xb') as stream: stream.write(diff.stdout + diff.stderr)
with (ref / 'o05-doc-final-gates.json').open('xb') as stream:
    stream.write((json.dumps({'verify_docs_exit': result.returncode, 'diff_check_exit': diff.returncode,
                             'history': 'Initial open redirected log NOT_COMPLETED, unqualified host launch NOT_EXECUTED, actual FAIL9 BOM preserved; final encoding-only gate recorded.'}, indent=2) + '\n').encode('utf-8'))
print(result.stdout.decode('utf-8', errors='replace')[-1200:])
print('Diff exit:', diff.returncode)
raise SystemExit(result.returncode or diff.returncode)
