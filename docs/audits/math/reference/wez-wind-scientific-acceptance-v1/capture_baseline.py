"""Explicit one-time S1 baseline capture. Import/default invocation write nothing."""
import argparse
import hashlib
import json
from pathlib import Path
import subprocess
from datetime import datetime, timezone

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[4]

def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest().upper()

def git(*args):
    return subprocess.check_output(['git', *args], cwd=ROOT)

def main():
    p = argparse.ArgumentParser()
    p.add_argument('--capture', action='store_true')
    a = p.parse_args()
    if not a.capture:
        p.print_help()
        return
    paths = set(git('ls-files', '--cached', '--others', '--exclude-standard', '-z').decode('utf-8').split('\0'))
    paths.discard('')
    # Include ignored test-result XML explicitly, without launching any test.
    for path in ROOT.glob('**/build/test-results/**/*.xml'):
        paths.add(path.relative_to(ROOT).as_posix())
    records = []
    for name in sorted(paths):
        path = ROOT / name
        if HERE == path or HERE in path.parents or not path.is_file():
            continue
        records.append({'path': name, 'bytes': path.stat().st_size, 'sha256': digest(path)})
    outputs = {
        'baseline-head.txt': git('rev-parse', 'HEAD'),
        'baseline-status.txt': git('status', '--porcelain=v1', '--untracked-files=all'),
        'baseline-worktree.diff': git('diff', '--binary', '--no-ext-diff'),
        'baseline-index.diff': git('diff', '--cached', '--binary', '--no-ext-diff'),
    }
    index = ROOT / '.git/index'
    manifest = {'captured_utc': datetime.now(timezone.utc).isoformat(),
                'head': git('rev-parse', 'HEAD').decode().strip(),
                'index_sha256': digest(index), 'records': records,
                'scope': 'All existing tracked/nonignored untracked files plus ignored build/test-results XML; new S1 directory excluded.'}
    outputs['baseline-pins.json'] = (json.dumps(manifest, indent=2) + '\n').encode('utf-8')
    for name, raw in outputs.items():
        with (HERE / name).open('xb') as f:
            f.write(raw)
    print(json.dumps({'preserved_paths': len(records), 'head': manifest['head'], 'captured_utc': manifest['captured_utc']}))

if __name__ == '__main__':
    main()
