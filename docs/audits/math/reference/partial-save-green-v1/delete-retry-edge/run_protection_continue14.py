"""Last fourteen named protection classes after two separately retained failures.

prepare/check are read-only native checks. Parent separately dispatches run.
No existing failure is converted to PASS and no prior capture is rewritten.
"""
import datetime
import importlib.util
import json
import subprocess
import sys
import zipfile
from pathlib import Path
import xml.etree.ElementTree as ET

LEAF = Path(__file__).resolve().parent
spec = importlib.util.spec_from_file_location('prior_continuation', LEAF / 'run_protection_continue.py')
prior = importlib.util.module_from_spec(spec)
spec.loader.exec_module(prior)
ROOT, GREEN, POLICY = prior.ROOT, prior.GREEN, prior.POLICY
read, pin, verify, save = prior.read, prior.pin, prior.verify, prior.save
REMAINING = prior.KEYS[8:]
assert len(REMAINING) == 14 and REMAINING[0] == 'protection-ProfileDraftStabilityCoherenceTest'
MANIFEST = LEAF / 'protection-continuation14-prepared.json'
DISPOSITION = LEAF / 'protection-known-open-cleanup-disposition.json'
METHOD = 'alreadyStartedSuspendedDeletionCannotCompleteAfterBSelectsX'


def verify_additional():
    policy = read(POLICY / 'constructor-review-packet.json')
    assert policy['unresolved_cleanup']['method'] == METHOD
    assert policy['unresolved_cleanup']['disposition'] == 'UNRESOLVED_API_LIMITATION'
    report = (POLICY / 'constructor-report.md').read_text(encoding='utf-8')
    assert METHOD in report and '188 cases: 186 PASS, 2 FAIL' in report
    test_path = 'feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/ProfileImageCleanupLivenessTest.kt'
    fixture_path = 'feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/ProfilePublicationFixture.kt'
    test_row = next(row for row in policy['test_sources'] if row['path'] == test_path)
    assert pin(ROOT / test_path)['sha256'].lower() == test_row['sha256']
    assert (ROOT / test_path).read_bytes() == (POLICY / test_row['snapshot']).read_bytes()
    fixture_hash = 'D3B8850E14BEB63838F2820C85F6C998514AE4C9442D3547D2E5106E149701BB'
    assert pin(ROOT / fixture_path)['sha256'] == fixture_hash
    # Bind the frozen historical fixture pin from the positive RED evidence too.
    assert read(POLICY / 'positive-red-tested-pins.json')['fixture_sha256'].upper() == fixture_hash
    configs = prior.selectors()
    records = []
    for i, key in enumerate(prior.KEYS[6:8]):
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
                assert archive.read(row['path']) == (ROOT / row['path']).read_bytes()
        xml = execution['xml']
        verify(xml['pin'])
        tree = ET.fromstring((ROOT / xml['pin']['path']).read_bytes())
        assert xml['fresh'] is True and xml['suite'] == tree.attrib
        assert tree.attrib['name'] == configs[key]['class']
        assert datetime.datetime.fromisoformat(tree.attrib['timestamp']) >= (
            datetime.datetime.fromisoformat(execution['started_utc']) - datetime.timedelta(seconds=2))
        cases = tree.findall('testcase')
        failed = [c.attrib['name'] for c in cases if c.find('failure') is not None]
        assert len(cases) == int(tree.attrib['tests'])
        assert tree.attrib['errors'] == tree.attrib['skipped'] == '0'
        assert not tree.findall('.//error') and not tree.findall('.//skipped')
        if i == 0:
            assert tree.attrib['tests'] == '1' and tree.attrib['failures'] == '0' and failed == []
            assert execution['runner_exit'] == 0 and execution['outcome'] == 'PASS'
        else:
            assert tree.attrib['tests'] == '5' and tree.attrib['failures'] == '1' and failed == [METHOD]
            assert execution['runner_exit'] == 1 and execution['outcome'] == 'NOT_PASS'
        for stream in execution['closed_stream_copies']:
            verify(stream['closed_copy'])
            assert stream['copy_matches_temp'] is True
        before = read(LEAF / (attempt + '-before-inventory.json'))
        assert before == read(LEAF / (attempt + '-after-inventory.json')) == prior.inventory()
        records.append(dict(key=key, execution=pin(LEAF / (attempt + '-execution.json')),
            prelaunch=pin(LEAF / (attempt + '-prelaunch.json')), source_archive=prelaunch['source_archive'],
            native_xml=xml['pin'], runner_exit=execution['runner_exit'], raw_outcome=execution['outcome'],
            suite=tree.attrib, passing_cases=len(cases)-len(failed), failed_methods=failed,
            disposition='PASS' if i == 0 else 'KNOWN_OPEN_STARTED_DELETE_FAILURE',
            limitation=None if i == 0 else 'UNRESOLVED_API_LIMITATION'))
    return records, [pin(ROOT / test_path), pin(ROOT / fixture_path)]


def check():
    value = read(MANIFEST)
    for row in value['frozen_inputs'] + value['protected_green']:
        verify(row)
    prior.check()
    verify_additional()
    return value


def main():
    mode = sys.argv[1]
    if mode == 'prepare':
        assert not MANIFEST.exists() and not DISPOSITION.exists()
        prior.check()
        records, test_pins = verify_additional()
        for key in REMAINING:
            assert not any(LEAF.glob(key + '-green-attempt1-*')), key
        protected = [pin(p) for p in sorted(GREEN.rglob('*')) if p.is_file() and not p.is_symlink()]
        frozen = [pin(p) for p in [Path(__file__).resolve(), LEAF / 'protection-continuation-batch-execution.json',
            LEAF / 'protection-withdrawn-disposition.json', LEAF / 'protection-continuation-prepared.json',
            POLICY / 'constructor-report.md', POLICY / 'constructor-review-packet.json',
            POLICY / 'positive-red-tested-pins.json']]
        save(DISPOSITION, dict(raw_outcome='NOT_PASS', disposition='KNOWN_OPEN_STARTED_DELETE_FAILURE',
            limitation='UNRESOLVED_API_LIMITATION', failed_method=METHOD,
            retained_classes=8, retained_total_cases=143, retained_pass=141,
            retained_withdrawn_failure=1, retained_known_open_cleanup_failure=1, errors=0, skipped=0,
            readiness_disposition=pin(LEAF / 'protection-withdrawn-disposition.json'),
            additional_records=records, current_test_fixture_pins=test_pins,
            reason='Before-call ownership guard cannot revoke an already-started repository delete.',
            limits='Cleanup failure is unresolved, not withdrawn. Actual UI URI reuse and disk unlink remain unproved. No full GREEN claim.',
            remaining_selectors=REMAINING, native_continuation='NOT_RUN'))
        frozen.append(pin(DISPOSITION))
        save(MANIFEST, dict(frozen_inputs=frozen, protected_green=protected, remaining_selectors=REMAINING,
            retained_classes=8, retained_total_cases=143, retained_pass=141, retained_raw_fail=2,
            native='NOT_RUN; parent dispatch required', stream_capture='closed memory capture; exclusive new artifact writes'))
        print('PREPARED: eight retained classes/143 cases verified; 141 PASS and two separate raw FAIL; final14 NOT_RUN.')
    elif mode == 'check':
        check()
        print('PASS: eight retained executions, frozen policy, archives, source pins and preservation; native NOT_RUN.')
    elif mode == 'run':
        value = check()
        assert value['remaining_selectors'] == REMAINING
        batch = LEAF / 'protection-continuation14-batch-execution.json'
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
                assert tree.attrib == suite and tree.attrib['name'] == prior.selectors()[key]['class']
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
        save(batch, dict(outcome='PASS', scope='remaining fourteen only', classes=len(results),
            cases=sum(int(row['suite']['tests']) for row in results), results=results,
            retained_disposition=pin(DISPOSITION), full_green=False,
            combined='141 retained PASS plus actual continuation PASS; two retained raw failures remain NOT_PASS'))
    else:
        raise ValueError(mode)
    return 0


if __name__ == '__main__':
    sys.exit(main())
