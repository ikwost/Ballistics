"""Freeze the inherited workspace before the reviewed test-only Sniper task."""
import datetime
import hashlib
import json
import pathlib
import subprocess

root = pathlib.Path.cwd()
leaf = pathlib.Path(__file__).resolve().parent
own = leaf.relative_to(root).as_posix() + '/'
assert not (leaf / 'baseline.json').exists(), 'Never replace the baseline'
def pin(path):
    data = path.read_bytes()
    return dict(path=path.relative_to(root).as_posix(), bytes=len(data),
                sha256=hashlib.sha256(data).hexdigest().upper())
captures = []
for name, args in [
    ('baseline-head.txt', ['rev-parse', 'HEAD']),
    ('baseline-status.txt', ['status', '--short']),
    ('baseline-status-all.txt', ['status', '--porcelain=v1', '-uall']),
    ('baseline-index.diff', ['diff', '--cached', '--binary', '--no-ext-diff']),
    ('baseline-worktree.diff', ['diff', '--binary', '--no-ext-diff']),
]:
    result = subprocess.run(['git', *args], cwd=root, capture_output=True, check=True)
    (leaf / name).write_bytes(result.stdout)
    (leaf / (name + '.stderr')).write_bytes(result.stderr)
    captures.append(dict(command=['git', *args], exit=result.returncode,
                         stdout=pin(leaf / name), stderr=pin(leaf / (name + '.stderr'))))
files = subprocess.run(['git', 'ls-files', '-co', '--exclude-standard', '-z'],
                       cwd=root, capture_output=True, check=True).stdout
paths = sorted(set(x.decode('utf-8') for x in files.split(b'\0') if x))
records = [pin(root / x) for x in paths if not x.startswith(own) and (root / x).is_file()]
(leaf / 'baseline.json').write_text(json.dumps(dict(
    captured_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),
    captures=captures, records=records), indent=2) + '\n', encoding='utf-8')
print(json.dumps(dict(baseline_records=len(records))))
