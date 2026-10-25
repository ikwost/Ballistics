"""Authorized wording-only correction; preserve all stage-one artifacts."""
from pathlib import Path
import hashlib
import json
import difflib
import subprocess
root = Path.cwd()
ref = root / 'docs/audits/math/reference'
report = root / 'docs/audits/math/report.md'
sha = lambda p: hashlib.sha256(p.read_bytes()).hexdigest().upper()
prior = ref / 'o05-documentation-review-packet.json'
assert sha(prior) == '3967F58F6464C35BBEC7CA106187121B2ECA1492EC5BCF75EC32B07D080B7C5A'
old = report.read_bytes()
with (ref / 'o05-doc-stage1-report.md.snapshot').open('xb') as stream: stream.write(old)
target = b'The first native compile attempt is NOT_EXECUTED'
replacement = b'The first native test attempt failed during fixture compilation; tests NOT_EXECUTED/no XML'
assert old.count(target) == 1
report.write_bytes(old.replace(target, replacement, 1))
delta = ''.join(difflib.unified_diff(old.decode('utf-8').splitlines(True), report.read_text(encoding='utf-8').splitlines(True), fromfile='stage1/report.md', tofile='docs/audits/math/report.md'))
with (ref / 'o05-doc-corrected-report.diff').open('xb') as stream: stream.write(delta.encode('utf-8'))
for pin in json.loads(prior.read_text(encoding='utf-8'))['pinned_files']:
    if pin['path'] == 'docs/audits/math/report.md':
        assert hashlib.sha256(old).hexdigest().upper() == pin['sha256']
    else:
        assert sha(root / pin['path']) == pin['sha256'], pin['path']
append = json.loads((ref / 'o05-doc-append-proof.json').read_text(encoding='utf-8'))
for entry in append:
    assert (root / entry['path']).read_bytes()[:entry['prefix_bytes']] == (root / entry['snapshot']).read_bytes()
logs = json.loads((ref / 'o05-log-hygiene-final-proof.json').read_text(encoding='utf-8'))['records']
for entry in logs:
    assert sha(root / entry['path']) == entry['current_sha256']
    assert sha(root / entry['archive']) == entry['old_sha256']
result = subprocess.run(['C:/Windows/System32/WindowsPowerShell/v1.0/powershell.exe', '-NoProfile','-ExecutionPolicy','Bypass','-File','scripts/agent/verify_docs.ps1'],capture_output=True)
with (ref / 'o05-doc-corrected-verify-output.txt').open('xb') as stream: stream.write(result.stdout + result.stderr)
diff = subprocess.run(['git','diff','--check'],capture_output=True)
with (ref / 'o05-doc-corrected-diff-output.txt').open('xb') as stream: stream.write(diff.stdout + diff.stderr)
assert result.returncode == diff.returncode == 0
proof = {'status': 'O05 corrected documentation frozen; high final confirmation PENDING.',
         'prior_packet_sha256': sha(prior), 'only_delta': 'Report new append now states fixture compilation failed; tests NOT_EXECUTED/no XML. Compiler execution is not mislabeled.',
         'historical_report_sha256': hashlib.sha256(old).hexdigest().upper(), 'current_report_sha256': sha(report),
         'prior50': 'Every prior pin unchanged except explicitly authorized current report, whose original bytes remain in stage1 snapshot.',
         'six_original_prefixes': 'byte-exact', 'nine_logs_and_raw_archives': 'unchanged current UTF8 and original UTF16 hashes',
         'gates': {'verify_docs_exit': result.returncode, 'git_diff_check_exit': diff.returncode,
                   'verify_summary': result.stdout.decode('utf-8', errors='strict')},
         'application_tests_resources_build': 'No changes or reruns; prior high source and protected sets retained.'}
with (ref / 'o05-doc-corrected-proof.json').open('xb') as stream: stream.write((json.dumps(proof, indent=2) + '\n').encode('utf-8'))
files = [ref / 'o05-doc-correction-stage.py', ref / 'o05-doc-stage1-report.md.snapshot', prior, report]
files += sorted(p for p in ref.iterdir() if p.is_file() and p.name.startswith('o05-doc-corrected-'))
packet = {'status': proof['status'], 'prior_packet_sha256': sha(prior), 'proof': 'o05-doc-corrected-proof.json',
          'pinned_files': [{'path': str(p.relative_to(root)).replace('\\','/'), 'sha256': sha(p)} for p in files]}
with (ref / 'o05-documentation-corrected-review-packet.json').open('xb') as stream: stream.write((json.dumps(packet, indent=2) + '\n').encode('utf-8'))
print(result.stdout.decode('utf-8', errors='strict'))
print(json.dumps({'packet': 'docs/audits/math/reference/o05-documentation-corrected-review-packet.json', 'sha256': sha(ref / 'o05-documentation-corrected-review-packet.json'), 'pins': len(files)}, indent=2))
