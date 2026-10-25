import hashlib, json, pathlib, subprocess

root = pathlib.Path.cwd()
out = pathlib.Path(__file__).parent
def put(name, raw):
    with (out / name).open('xb') as handle:
        handle.write(raw)
def git(*args):
    return subprocess.check_output(['git', *args])
for name, args in [('baseline-status.snapshot', ('status', '--porcelain=v1', '-z')), ('baseline.diff', ('diff', '--binary')), ('baseline-staged.diff', ('diff', '--cached', '--binary')), ('baseline-head.snapshot', ('rev-parse', 'HEAD'))]:
    put(name, git(*args))
old = json.loads((root / 'docs/audits/math/reference/favorites-math-repair-v1/baseline.json').read_text())
paths = {row['path'] for row in old['files']}
paths.update(git('diff', '--name-only', '-z').decode().split('\0'))
paths.update(git('ls-files', '--others', '--exclude-standard', '-z').decode().split('\0'))
rows = []
for path in sorted(paths):
    source = root / path
    if not path or not source.is_file() or out in source.parents:
        continue
    raw = source.read_bytes()
    rows.append({'path': path, 'sha256': hashlib.sha256(raw).hexdigest(), 'bytes': len(raw)})
put('baseline.json', (json.dumps({'scope': 'Fresh sole-writer initialization eligibility and image cleanup RED baseline after H01 metadata resolution; inherited paths are pinned as they exist now', 'files': rows}, indent=2) + '\n').encode())
for path in [
    'feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModel.kt',
    'feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddProfileScreen.kt',
    'feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/components/BallisticAmmunitionBallisticsSection.kt',
]:
    put(pathlib.Path(path).name + '.before.snapshot', (root / path).read_bytes())
print(json.dumps({'baseline_files': len(rows), 'phase': 'BEFORE NEW REGRESSION EDITS; PRODUCTION READ ONLY'}, indent=2))
