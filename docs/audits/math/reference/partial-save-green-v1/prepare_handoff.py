"""Freeze the bounded implementation, prove inherited-file preservation, and plan named tests."""
import hashlib
import json
import re
import subprocess
import zipfile
from pathlib import Path

ROOT = Path.cwd()
LEAF = Path(__file__).resolve().parent
REL = LEAF.relative_to(ROOT).as_posix() + '/'
PS = r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe'

def pin(path):
    raw = path.read_bytes()
    return dict(path=path.relative_to(ROOT).as_posix(), bytes=len(raw), sha256=hashlib.sha256(raw).hexdigest().upper())

def save(name, value):
    with (LEAF / name).open('x', encoding='utf-8', newline='\n') as out:
        json.dump(value, out, indent=2)
        out.write('\n')

def git(*args):
    return subprocess.run(['git', *args], cwd=ROOT, check=True, capture_output=True).stdout

baseline = json.loads((LEAF / 'baseline.json').read_text(encoding='utf-8'))
old = {row['path']: row for row in baseline['inventory']}
names = sorted(set(git('ls-files', '-c', '-o', '--exclude-standard', '-z').decode().split('\0')))
current = {n: pin(ROOT / n) for n in names if n and not n.startswith(REL) and (ROOT / n).is_file()}
changed = sorted(n for n in old if old[n] != current.get(n))
added = sorted(set(current) - set(old))
save('implementation-scope.json', dict(changed_inherited=changed, added=added))
assert all('/src/main/' in n or n.endswith('/ShotTimerViewModelTest.kt') for n in changed), changed
assert all('/src/main/' in n or '/src/test/' in n for n in added), added
frozen = [n for n in old if '/partial-save-settings-red-v1/' in n or n.endswith((
    '/SettingsUnitFailurePolicyTest.kt', '/SettingsGlobalVelocityFailurePolicyTest.kt',
    '/ProfileSelectionFailurePolicyTest.kt', '/ProfileSaveRetryFailurePolicyTest.kt',
    '/ProfileDeleteRetryFailurePolicyTest.kt', '/GlobalVelocityOverflowFailurePolicyTest.kt',
    '/PartialProfileWriteFixture.kt'))]
assert all(current[n] == old[n] for n in frozen)
assert git('rev-parse', 'HEAD') == (LEAF / 'baseline-head.txt').read_bytes()
assert git('diff', '--cached', '--binary', '--no-ext-diff') == (LEAF / 'baseline-staged.patch').read_bytes()
assert pin(ROOT / '.git/index') == baseline['state']['index']
assert [pin(p) for p in sorted((ROOT / '.git').glob('sharedindex.*'))] == baseline['state']['shared_indexes']
save('preservation.json', dict(inherited_files=len(old), inherited_unchanged=len(old)-len(changed),
    changed_owned_files=changed, new_owned_files=added, frozen_red_files=len(frozen), frozen_red_unchanged=True,
    head_index_shared_staged_unchanged=True, all_other_inherited_bytes_unchanged=True))
with zipfile.ZipFile(LEAF / 'implementation-owned-sources.zip', 'x', zipfile.ZIP_DEFLATED) as archive:
    for name in changed + added:
        archive.write(ROOT / name, name)
save('implementation-source-pins.json', [current[n] for n in changed + added])

first = [
 ('settings', 'SettingsUnitFailurePolicyTest', 9), ('settings-overflow', 'SettingsGlobalVelocityFailurePolicyTest', 1),
 ('selection', 'ProfileSelectionFailurePolicyTest', 4), ('save', 'ProfileSaveRetryFailurePolicyTest', 1),
 ('delete', 'ProfileDeleteRetryFailurePolicyTest', 2), ('overflow', 'GlobalVelocityOverflowFailurePolicyTest', 7),
 ('target', 'TargetUnitFailurePolicyTest', 5), ('timer', 'ShotTimerProfileFailurePolicyTest', 3),
 ('cancellation', 'UnitSynchronizationCancellationPolicyTest', 4), ('room-cancellation', 'ProfileSaveCancellationPolicyTest', 1),
 ('form-ownership', 'ProfileRetryOwnershipPolicyTest', 2), ('delete-pending', 'ProfileDeletePendingFailurePolicyTest', 1),
]
protection = [
 'SettingsViewModelTest', 'SettingsScreenTest', 'FavoritesViewModelTest', 'AddEditProfileViewModelTest',
 'ProfileAsyncPublicationTest', 'ProfileInitializationSaveEligibilityTest', 'ProfileConstructorDefaultSaveCompatibilityTest',
 'ProfileImageCleanupLivenessTest', 'ProfileDraftStabilityCoherenceTest', 'SelectActiveProfileUseCaseTest',
 'SaveFavoriteProfileUseCaseTest', 'DeleteFavoriteProfileUseCaseTest', 'ResetUserSettingsUseCaseTest',
 'ChangeTargetMeasurementUnitUseCaseTest', 'ChangeTargetDistanceUnitUseCaseTest', 'ChangeTargetTurretIncrementUseCaseTest',
 'TargetAnalysisViewModelTest', 'TargetDomainStateHolderTest', 'TargetCalibrationMappersTest',
 'ShotTimerViewModelTest', 'UnitSystemInvariantsIntegrationTest', 'VelocityStringBoundaryTest',
]
tests = {}
for key, cls, expected in first + [('protection-' + c, c, None) for c in protection]:
    paths = [n for n in current if n.endswith('/' + cls + '.kt') and '/src/test/' in n]
    assert len(paths) == 1, paths
    name = paths[0]
    content = (ROOT / name).read_text(encoding='utf-8')
    package = re.search(r'^package ([\w.]+)', content).group(1)
    module_path = name.split('/src/')[0]
    tests[key] = dict(module=':' + module_path.replace('/', ':'), module_path=module_path,
        expected_tests=expected, source=name, **{'class': package + '.' + cls},
        stage='first' if expected is not None else 'protection')
save('native-selectors.json', tests)

# Reuse the reviewed closed-temp-stream runner, under this NEW leaf only.
original = (ROOT / 'docs/audits/math/reference/partial-save-settings-red-v1/expanded_capture.py').read_text(encoding='utf-8')
start = original.index('TESTS = ')
end = original.index('\nPOWERSHELL = ', start)
capture = original[:start] + "TESTS = json.loads((LEAF / 'native-selectors.json').read_text(encoding='utf-8'))" + original[end:]
capture = capture.replace("int(xml['suite']['tests']) == config['expected_tests']", "(config['expected_tests'] is None or int(xml['suite']['tests']) == config['expected_tests'])")
capture = capture.replace('Fixed remaining partial-save RED selectors (expanded before packet freeze)', 'Fixed partial-save GREEN and subsequent protection selectors')
with (LEAF / 'capture.py').open('x', encoding='utf-8', newline='') as out:
    out.write(capture)

plans = []
for key, config in tests.items():
    command = [PS, '-NoProfile', '-ExecutionPolicy', 'Bypass', '-Command',
        '& ./scripts/agent/run_test.ps1 -Module ' + config['module'] + ' -Class ' + config['class'] + ' -Plan']
    result = subprocess.run(command, cwd=ROOT, capture_output=True)
    for stream in ('stdout', 'stderr'):
        with (LEAF / ('plan-' + key + '.' + stream + '.txt')).open('xb') as out:
            out.write(getattr(result, stream))
    plans.append(dict(key=key, command=command, exit=result.returncode, native_tests_executed=False))
    assert result.returncode == 0, key
save('plans.json', plans)
print('Prepared', len(first), 'first-stage classes /', sum(c[2] for c in first), 'cases; and', len(protection), 'later protection plans. Native NOT_RUN.')
