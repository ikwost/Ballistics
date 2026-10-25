import hashlib, json, pathlib, subprocess

root = pathlib.Path.cwd()
out = root / 'docs/audits/math/reference/favorites-math-repair-v1'
def put(name, data):
    with (out / name).open('xb') as handle:
        handle.write(data)
def git(*args):
    return subprocess.check_output(['git', *args])
for name, args in [('baseline-status.snapshot', ('status', '--porcelain=v1', '-z')), ('baseline.diff', ('diff', '--binary')), ('baseline-staged.diff', ('diff', '--cached', '--binary')), ('baseline-head.snapshot', ('rev-parse', 'HEAD'))]:
    put(name, git(*args))
paths = set(git('diff', '--name-only', '-z').decode().split('\0'))
paths.update(git('ls-files', '--others', '--exclude-standard', '-z').decode().split('\0'))
pins = [
 'feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModel.kt',
 'feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/AddProfileScreen.kt',
 'feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/components/BallisticAmmunitionBallisticsSection.kt',
 'feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/AddEditProfileViewModelTest.kt',
 'feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/util/ProfileFormSnapshotMapperTest.kt',
 'core/domain/src/test/java/com/eli/ballisticspec/domain/usecase/PrepareProfileDraftUseCaseTest.kt',
 'core/domain/src/test/java/com/eli/ballisticspec/domain/usecase/SaveFavoriteProfileUseCaseTest.kt',
 'core/domain/src/test/java/com/eli/ballisticspec/domain/usecase/MvTemperatureDormancyBoundaryTest.kt',
 'core/domain/src/test/java/com/eli/ballisticspec/domain/usecase/SniperProfileTwistHandoffTest.kt']
paths.update(pins)
rows = []
for path in sorted(paths):
    source = root / path
    if not path or not source.is_file() or out in source.parents:
        continue
    raw = source.read_bytes()
    row = {'path': path, 'sha256': hashlib.sha256(raw).hexdigest(), 'bytes': len(raw)}
    if '/src/' in path and source.suffix in ('.kt', '.xml', '.java'):
        snapshot = 'before-' + str(len(rows)).zfill(4) + '.snapshot'
        put(snapshot, raw)
        row['snapshot'] = snapshot
    rows.append(row)
put('baseline.json', (json.dumps({'scope': 'Regression only; sole writer grant; all inherited changes preserved', 'files': rows}, indent=2) + '\n').encode())
print(json.dumps({'baseline_files': len(rows), 'snapshots': sum('snapshot' in row for row in rows), 'pins': [row for row in rows if row['path'] in pins]}, indent=2))
