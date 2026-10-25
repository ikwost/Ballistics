"""Read-only workspace capture before the bounded partial-save implementation."""
import hashlib
import json
import subprocess
from pathlib import Path

ROOT = Path.cwd()
LEAF = Path(__file__).resolve().parent
REL = LEAF.relative_to(ROOT).as_posix() + '/'

def pin(path):
    raw = path.read_bytes()
    return dict(path=path.relative_to(ROOT).as_posix(), bytes=len(raw), sha256=hashlib.sha256(raw).hexdigest().upper())

def git(*args):
    return subprocess.run(['git', *args], cwd=ROOT, check=True, capture_output=True).stdout

names = sorted(set(git('ls-files', '-c', '-o', '--exclude-standard', '-z').decode().split('\0')))
inventory = [pin(ROOT / n) for n in names if n and not n.startswith(REL) and (ROOT / n).is_file()]
state = {}
for key, args in {
    'head': ['rev-parse', 'HEAD'], 'status': ['status', '--porcelain=v1'],
    'status-all': ['status', '--porcelain=v1', '--untracked-files=all'],
    'staged': ['diff', '--cached', '--binary', '--no-ext-diff'],
    'unstaged': ['diff', '--binary', '--no-ext-diff'],
}.items():
    path = LEAF / ('baseline-' + key + ('.patch' if key in ('staged', 'unstaged') else '.txt'))
    with path.open('xb') as out:
        out.write(git(*args))
    state[key] = pin(path)
state['index'] = pin(ROOT / '.git/index')
state['shared_indexes'] = [pin(p) for p in sorted((ROOT / '.git').glob('sharedindex.*'))]
with (LEAF / 'baseline.json').open('x', encoding='utf-8', newline='\n') as out:
    json.dump(dict(state=state, inventory=inventory), out, indent=2)
    out.write('\n')
print('Baseline captured:', len(inventory), 'files; no application source writes yet')
