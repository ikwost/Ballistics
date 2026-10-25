"""Bounded continuation after a retained withdrawn policy oracle. No source edits.

prepare/check execute no native tests. run is dispatched separately by the parent.
The prior NOT_PASS remains NOT_PASS; only the remaining sixteen selectors run.
"""
import datetime
import hashlib
import json
import subprocess
import sys
import zipfile
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path.cwd().resolve()
LEAF = Path(__file__).resolve().parent
GREEN = LEAF.parent
GREEN_REL = GREEN.relative_to(ROOT).as_posix() + '/'
MANIFEST = LEAF / 'protection-continuation-prepared.json'
DISPOSITION = LEAF / 'protection-withdrawn-disposition.json'
FIXED = [
    'SettingsViewModelTest', 'SettingsScreenTest', 'FavoritesViewModelTest',
    'AddEditProfileViewModelTest', 'ProfileAsyncPublicationTest',
    'ProfileInitializationSaveEligibilityTest',
    'ProfileConstructorDefaultSaveCompatibilityTest', 'ProfileImageCleanupLivenessTest',
    'ProfileDraftStabilityCoherenceTest', 'SelectActiveProfileUseCaseTest',
    'SaveFavoriteProfileUseCaseTest', 'DeleteFavoriteProfileUseCaseTest',
    'ResetUserSettingsUseCaseTest', 'ChangeTargetMeasurementUnitUseCaseTest',
    'ChangeTargetDistanceUnitUseCaseTest', 'ChangeTargetTurretIncrementUseCaseTest',
    'TargetAnalysisViewModelTest', 'TargetDomainStateHolderTest',
    'TargetCalibrationMappersTest', 'ShotTimerViewModelTest',
    'UnitSystemInvariantsIntegrationTest', 'VelocityStringBoundaryTest',
]
KEYS = ['protection-' + name for name in FIXED]
REMAINING = KEYS[6:]
METHOD = 'saveBeforeAnyAcceptedInitializationRejectsWithoutDefaultProfileEffects'
POLICY = ROOT / 'docs/audits/math/reference/favorites-constructor-compat-v1'


def read(path):
    return json.loads(path.read_text(encoding='utf-8'))


def pin(path):
    raw = path.read_bytes()
    return dict(path=path.relative_to(ROOT).as_posix(), bytes=len(raw),
                sha256=hashlib.sha256(raw).hexdigest().upper())


def verify(row):
    assert pin(ROOT / row['path']) == row, row['path']


def save(path, value):
    with path.open('x', encoding='utf-8', newline='\n') as out:
        json.dump(value, out, indent=2)
        out.write('\n')


def git(*args):
    return subprocess.run(['git', *args], cwd=ROOT, check=True, capture_output=True).stdout


def inventory():
    names = sorted(set(git('ls-files', '-c', '-o', '--exclude-standard', '-z').decode().split('\0')))
    return [pin(ROOT / n) for n in names if n and not n.startswith(GREEN_REL)
            and (ROOT / n).is_file() and not (ROOT / n).is_symlink()]


def assert_git_state(state):
    assert git('rev-parse', 'HEAD') == (ROOT / state['head']['path']).read_bytes()
    assert git('diff', '--cached', '--binary', '--no-ext-diff') == (ROOT / state['staged']['path']).read_bytes()
    verify(state['index'])
    assert [pin(p) for p in sorted((ROOT / '.git').glob('sharedindex.*'))] == state['shared_indexes']


def selectors():
    value = read(LEAF / 'protection-native-selectors.json')
    assert list(value) == KEYS and len(REMAINING) == 16
    for key, row in value.items():
        assert row['stage'] == 'protection' and row['class'].endswith('.' + key[len('protection-'):])
        assert '*' not in row['class'] and '?' not in row['class']
        assert (ROOT / row['source']).is_file()
    return value


def source_and_policy_check():
    prepared = read(LEAF / 'protection-prepared4.json')
    assert len(prepared['source_pins']) == 827
    for row in prepared['source_pins']:
        verify(row)
    for key in ['owned_pins', 'owned_archive', 'selectors', 'root_selectors', 'green_batch']:
        verify(prepared[key])
    owned = read(ROOT / prepared['owned_pins']['path'])
    assert len(owned) == 33
    for row in owned:
        verify(row)
    with zipfile.ZipFile(ROOT / prepared['owned_archive']['path']) as archive:
        assert sorted(archive.namelist()) == sorted(row['path'] for row in owned)
        for row in owned:
            assert archive.read(row['path']) == (ROOT / row['path']).read_bytes()
    policy = read(POLICY / 'constructor-review-packet.json')
    assert policy['approved_policy'] == 'APPROVED_BOUNDED_POLICY_ADJUSTMENT'
    assert policy['policy'] == dict(constructor_default_ready=True,
        accepted_Init_pending_ready=False, Reset_ready=False, owned_Init_completion_ready=True)
    assert METHOD in json.dumps(policy['withdrawn_policy_oracle'])
    assert 'WITHDRAWN_POLICY_ORACLE' in (POLICY / 'constructor-report.md').read_text(encoding='utf-8')
    return prepared, policy


def existing_check():
    configs = selectors()
    prepared, policy = source_and_policy_check()
    records = []
    for i, key in enumerate(KEYS[:6]):
        attempt = key + '-green-attempt1'
        execution = read(LEAF / (attempt + '-execution.json'))
        prelaunch = read(LEAF / (attempt + '-prelaunch.json'))
        assert execution['source_pins_unchanged'] is True and execution['preservation_pass'] is True
        assert execution['post_source_pins'] == prelaunch['source_pins']
        for row in prelaunch['source_pins']:
            verify(row)
        verify(prelaunch['source_archive'])
        with zipfile.ZipFile(ROOT / prelaunch['source_archive']['path']) as archive:
            assert sorted(archive.namelist()) == sorted(row['path'] for row in prelaunch['source_pins'])
            for row in prelaunch['source_pins']:
                raw = archive.read(row['path'])
                assert len(raw) == row['bytes'] and hashlib.sha256(raw).hexdigest().upper() == row['sha256']
        xml = execution['xml']
        verify(xml['pin'])
        tree = ET.fromstring((ROOT / xml['pin']['path']).read_bytes())
        assert xml['fresh'] is True and xml['suite'] == tree.attrib
        assert tree.attrib['name'] == configs[key]['class']
        assert datetime.datetime.fromisoformat(tree.attrib['timestamp']) >= (
            datetime.datetime.fromisoformat(execution['started_utc']) - datetime.timedelta(seconds=2))
        cases = tree.findall('testcase')
        failures = [c.attrib['name'] for c in cases if c.find('failure') is not None]
        assert len(cases) == int(tree.attrib['tests'])
        assert not tree.findall('.//error') and not tree.findall('.//skipped')
        assert tree.attrib['errors'] == tree.attrib['skipped'] == '0'
        if i < 5:
            assert execution['runner_exit'] == 0 and execution['outcome'] == 'PASS'
            assert not failures and tree.attrib['failures'] == '0'
        else:
            assert execution['runner_exit'] == 1 and execution['outcome'] == 'NOT_PASS'
            assert tree.attrib['tests'] == '8' and tree.attrib['failures'] == '1'
            assert failures == [METHOD]
        for stream in execution['closed_stream_copies']:
            verify(stream['closed_copy'])
            assert stream['copy_matches_temp'] is True
        before = read(LEAF / (attempt + '-before-inventory.json'))
        after = read(LEAF / (attempt + '-after-inventory.json'))
        assert before == after
        assert after == inventory()
        records.append(dict(key=key, execution=pin(LEAF / (attempt + '-execution.json')),
            prelaunch=pin(LEAF / (attempt + '-prelaunch.json')), source_archive=prelaunch['source_archive'],
            native_xml=xml['pin'], runner_exit=execution['runner_exit'], raw_outcome=execution['outcome'],
            suite=tree.attrib, passing_cases=len(cases)-len(failures), failures=failures,
            disposition='WITHDRAWN_POLICY_ORACLE' if i == 5 else 'PASS'))
    assert sum(r['passing_cases'] for r in records) == 136
    baseline = read(LEAF / (KEYS[5] + '-green-attempt1-before-inventory.json'))
    state_label = KEYS[5] + '-green-attempt1-after-'
    state = dict(head=pin(LEAF / (state_label + 'head.txt')),
                 staged=pin(LEAF / (state_label + 'staged.patch')),
                 index=pin(ROOT / '.git/index'),
                 shared_indexes=[pin(p) for p in sorted((ROOT / '.git').glob('sharedindex.*'))])
    # The original native captures bind index/shared state via their immutable pins;
    # compare current index against every recorded source of that state as well.
    original_baseline = read(LEAF / 'baseline.json')
    assert_git_state(original_baseline['state'])
    assert_git_state(state)
    return records, baseline, state


def check():
    value = read(MANIFEST)
    for row in value['frozen_inputs']:
        verify(row)
    for row in value['protected_green']:
        verify(row)
    assert inventory() == value['outside_inventory']
    assert_git_state(value['git_state'])
    existing_check()
    return value


def main():
    mode = sys.argv[1]
    if mode == 'prepare':
        assert not MANIFEST.exists() and not DISPOSITION.exists()
        records, outside, state = existing_check()
        for key in REMAINING:
            assert not any(LEAF.glob(key + '-green-attempt1-*')), key
        protected = [pin(p) for p in sorted(GREEN.rglob('*')) if p.is_file() and not p.is_symlink()]
        frozen = [pin(p) for p in [Path(__file__).resolve(), LEAF / 'capture_prepared4.py',
            LEAF / 'protection-prepared4.json', LEAF / 'protection-native-selectors.json',
            LEAF / 'protection-batch-execution.json', POLICY / 'constructor-report.md',
            POLICY / 'constructor-review-packet.json']]
        save(DISPOSITION, dict(raw_outcome='NOT_PASS', disposition='WITHDRAWN_POLICY_ORACLE',
            failed_method=METHOD, retained_classes=6, retained_total_cases=137,
            retained_pass=136, retained_withdrawn_failure=1, errors=0, skipped=0,
            policy='constructor default ready true; Init pending false; Reset false; owned completion true',
            existing_records=records, remaining_selectors=REMAINING, native_continuation='NOT_RUN',
            limits='No earlier raw outcome changed; no full GREEN claim; no test/source/oracle edits.'))
        frozen.append(pin(DISPOSITION))
        save(MANIFEST, dict(frozen_inputs=frozen, protected_green=protected,
            outside_inventory=outside, git_state=state, remaining_selectors=REMAINING,
            native='NOT_RUN; parent dispatch required', stream_capture='memory; subprocess capture_output then closed exclusive files'))
        print('PREPARED: six retained executions verified, 136 PASS/1 withdrawn FAIL; sixteen native selectors NOT_RUN.')
    elif mode == 'check':
        check()
        print('PASS: frozen inputs, archives, XML, policy, source and preservation checks; native NOT_RUN.')
    elif mode == 'run':
        value = check()
        assert value['remaining_selectors'] == REMAINING
        batch = LEAF / 'protection-continuation-batch-execution.json'
        assert not batch.exists()
        for key in REMAINING:
            assert not any(LEAF.glob(key + '-green-attempt1-*')), key
        results = []
        for key in REMAINING:
            check()
            attempt = key + '-green-attempt1'
            proc = subprocess.run([sys.executable, '-B', str(LEAF / 'capture_prepared4.py'), 'run', attempt, key],
                                  cwd=ROOT, capture_output=True)
            for channel in ['stdout', 'stderr']:
                with (LEAF / (attempt + '-orchestrator.' + channel + '.txt')).open('xb') as out:
                    out.write(getattr(proc, channel))
            path = LEAF / (attempt + '-execution.json')
            execution = read(path) if path.exists() else {}
            xml = execution.get('xml') or {}
            suite = xml.get('suite') or {}
            passed = (proc.returncode == 0 and execution.get('runner_exit') == 0
                and execution.get('outcome') == 'PASS' and xml.get('fresh') is True
                and int(suite.get('tests', 0)) > 0
                and all(suite.get(k) == '0' for k in ['failures', 'errors', 'skipped'])
                and execution.get('source_pins_unchanged') is True and execution.get('preservation_pass') is True)
            if xml:
                verify(xml['pin'])
                tree = ET.fromstring((ROOT / xml['pin']['path']).read_bytes())
                assert tree.attrib == suite
                assert len(tree.findall('testcase')) == int(suite['tests'])
                passed = passed and not any(tree.findall('.//' + t) for t in ['failure', 'error', 'skipped'])
            check()
            results.append(dict(key=key, attempt=attempt, capture_exit=proc.returncode,
                execution=pin(path) if path.exists() else None, runner_exit=execution.get('runner_exit'),
                raw_outcome=execution.get('outcome'), suite=suite, accepted=passed))
            print(key + ': ' + ('PASS' if passed else 'NOT_PASS; stopped'), flush=True)
            if not passed:
                save(batch, dict(outcome='NOT_PASS', stopped_at=key, results=results,
                    retained_disposition=pin(DISPOSITION), full_green=False))
                return 1
        save(batch, dict(outcome='PASS', scope='remaining sixteen only', classes=len(results),
            cases=sum(int(row['suite']['tests']) for row in results), results=results,
            retained_disposition=pin(DISPOSITION), full_green=False,
            combined='136 retained PASS plus actual continuation PASS; one retained withdrawn FAIL remains NOT_PASS'))
    else:
        raise ValueError(mode)
    return 0


if __name__ == '__main__':
    sys.exit(main())
