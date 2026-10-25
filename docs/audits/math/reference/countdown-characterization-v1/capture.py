"""Fixed W24 baseline selectors; normal runner, closed SYSTEMTEMP stream snapshots, no cleanup."""
import datetime
import hashlib
import json
import subprocess
import sys
import tempfile
import time
import zipfile
from pathlib import Path
import xml.etree.ElementTree as ET

ROOT = Path.cwd()
LEAF = Path(__file__).resolve().parent
REL = LEAF.relative_to(ROOT).as_posix() + '/'
TESTS = {
    'vm': {
        'module': ':feature:sniper:impl', 'module_path': 'feature/sniper/impl', 'expected_tests': 8,
        'class': 'com.eli.ballisticspec.feature.sniper.ui.SniperStageCountdownCharacterizationTest',
        'source': 'feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/SniperStageCountdownCharacterizationTest.kt',
    },
    'header': {
        'module': ':app', 'module_path': 'app', 'expected_tests': 8,
        'class': 'com.eli.ballisticspec.ui.sniper.SniperStageCountdownHeaderCharacterizationTest',
        'source': 'app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperStageCountdownHeaderCharacterizationTest.kt',
    },
}
POWERSHELL = r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe'


def digest(data):
    return hashlib.sha256(data).hexdigest().upper()


def pin(path):
    data = path.read_bytes()
    return dict(path=path.relative_to(ROOT).as_posix(), bytes=len(data), sha256=digest(data))


def save(name, value):
    with (LEAF / name).open('x', encoding='utf-8', newline='\n') as out:
        json.dump(value, out, indent=2)
        out.write('\n')


def git(*args):
    return subprocess.run(['git', *args], cwd=ROOT, check=True, capture_output=True).stdout


def inventory():
    names = sorted(set(git('ls-files', '-c', '-o', '--exclude-standard', '-z').decode().split('\0')))
    return [pin(ROOT / name) for name in names if name and not name.startswith(REL)
            and (ROOT / name).is_file() and not (ROOT / name).is_symlink()]


def state(label):
    result = {}
    for key, args in {
        'head': ['rev-parse', 'HEAD'], 'status': ['status', '--porcelain=v1'],
        'status-all': ['status', '--porcelain=v1', '--untracked-files=all'],
        'staged': ['diff', '--cached', '--binary', '--no-ext-diff'],
        'unstaged': ['diff', '--binary', '--no-ext-diff'],
    }.items():
        proc = subprocess.run(['git', *args], cwd=ROOT, check=True, capture_output=True)
        suffix = '.patch' if key in ['staged', 'unstaged'] else '.txt'
        path = LEAF / (label + '-' + key + suffix)
        with path.open('xb') as out:
            out.write(proc.stdout)
        with (LEAF / (label + '-' + key + '-git.stderr.txt')).open('xb') as out:
            out.write(proc.stderr)
        result[key] = pin(path)
    result['index'] = pin(ROOT / '.git/index')
    result['shared_indexes'] = [pin(p) for p in sorted((ROOT / '.git').glob('sharedindex.*'))]
    return result


def preservation(label):
    baseline = json.loads((LEAF / 'baseline.json').read_text(encoding='utf-8'))
    old = {row['path']: row for row in baseline['inherited_regular_files']}
    new = {row['path']: row for row in inventory()}
    changed = [name for name in old if old[name] != new.get(name)]
    added = [name for name in new if name not in old]
    current = state(label)
    result = dict(
        state=current, inherited_count=len(old), current_count=len(new), changed_inherited=changed,
        added_outside_owned_leaf=added, expected_added_tests=[v['source'] for v in TESTS.values()],
        only_authorized_test_additions=not changed and set(added) == {v['source'] for v in TESTS.values()},
        head_unchanged=(LEAF / 'baseline-head.txt').read_bytes() == (LEAF / (label + '-head.txt')).read_bytes(),
        index_unchanged=baseline['git_index']['sha256'] == current['index']['sha256'],
        shared_indexes_unchanged=[dict(name=Path(p['path']).name, bytes=p['bytes'], sha256=p['sha256'])
                                  for p in current['shared_indexes']] == baseline['shared_indexes'],
        staged_unchanged=(LEAF / 'baseline-staged.patch').read_bytes() == (LEAF / (label + '-staged.patch')).read_bytes(),
        unstaged_unchanged=(LEAF / 'baseline-unstaged.patch').read_bytes() == (LEAF / (label + '-unstaged.patch')).read_bytes(),
    )
    save(label + '-preservation.json', result)
    return result


def command(config, plan=False):
    text = '& ./scripts/agent/run_test.ps1 -Module ' + config['module'] + ' -Class ' + config['class']
    return [POWERSHELL, '-NoProfile', '-ExecutionPolicy', 'Bypass', '-Command', text + (' -Plan' if plan else ' -q')]


def sources():
    # Pin/archive source and build inputs for all implementation dependencies; inherited-file checks cover everything else.
    names = git('ls-files', '-c', '-o', '--exclude-standard', '-z').decode().split('\0')
    selected = {ROOT / n for n in names if n and (('/src/main/' in n and n.endswith(('.kt', '.xml')))
                or n.endswith(('.gradle.kts', '.toml', '.properties')))}
    selected.update(ROOT / value['source'] for value in TESTS.values())
    selected.update(ROOT / n for n in ['scripts/agent/run_test.ps1', 'scripts/agent/common.ps1'])
    selected.update(LEAF.glob('*.py'))
    selected.add(LEAF / 'policy-decisions.json')
    return sorted(p for p in selected if p.is_file() and not p.is_symlink())


mode = sys.argv[1]
if mode == 'prepare':
    save('native-whitelist.json', TESTS)
    for key, config in TESTS.items():
        proc = subprocess.run(command(config, True), cwd=ROOT, capture_output=True)
        for channel in ['stdout', 'stderr']:
            with (LEAF / ('plan-' + key + '.' + channel + '.txt')).open('xb') as out:
                out.write(getattr(proc, channel))
        save('plan-' + key + '-execution.json', dict(command=command(config, True), exit=proc.returncode,
                                                   native_tests_executed=False))
        assert proc.returncode == 0
    result = preservation('prepared')
    assert all(result[k] for k in ['only_authorized_test_additions', 'head_unchanged', 'index_unchanged',
                                  'shared_indexes_unchanged', 'staged_unchanged', 'unstaged_unchanged'])
    print('PREPARED: two named plans PASS; native tests NOT_RUN; inherited bytes unchanged')
elif mode == 'preserve':
    result = preservation(sys.argv[2])
    print(json.dumps({k: v for k, v in result.items() if k != 'state'}))
elif mode == 'run':
    attempt, key = sys.argv[2:4]
    assert key in TESTS and attempt.replace('-', '').isalnum()
    assert not any(LEAF.glob(attempt + '-*')), 'Fresh attempt label required'
    config = TESTS[key]
    pre = preservation(attempt + '-before')
    assert all(pre[k] for k in ['only_authorized_test_additions', 'head_unchanged', 'index_unchanged',
                               'shared_indexes_unchanged', 'staged_unchanged', 'unstaged_unchanged'])
    paths = sources()
    before = [pin(p) for p in paths]
    with zipfile.ZipFile(LEAF / (attempt + '-sources.zip'), 'x', compression=zipfile.ZIP_DEFLATED) as archive:
        for path in paths:
            archive.write(path, path.relative_to(ROOT).as_posix())
    xml_path = ROOT / (config['module_path'] + '/build/test-results/testDebugUnitTest/TEST-' + config['class'] + '.xml')
    prior = pin(xml_path) if xml_path.exists() else None
    live = Path(tempfile.mkdtemp(prefix='ballisticspec_countdown_baseline_'))
    start = datetime.datetime.now(datetime.timezone.utc)
    epoch = time.time()
    save(attempt + '-prelaunch.json', dict(command=command(config), started_utc=start.isoformat(), source_pins=before,
        source_archive=pin(LEAF / (attempt + '-sources.zip')), prior_xml=prior, live_stream_directory=str(live),
        cleanup='NONE; retain temp directory; daemon handles may linger'))
    with (live / 'stdout').open('xb') as out, (live / 'stderr').open('xb') as err:
        proc = subprocess.run(command(config), cwd=ROOT, stdout=out, stderr=err)
    copies = []
    for channel in ['stdout', 'stderr']:
        data = (live / channel).read_bytes()
        target = LEAF / (attempt + '-runner.' + channel + '.txt')
        with target.open('xb') as out:
            out.write(data)
        copies.append(dict(channel=channel, source_temp=str(live / channel), closed_copy=pin(target),
                           copy_matches_temp=target.read_bytes() == data))
    xml = None
    if xml_path.exists():
        raw = xml_path.read_bytes()
        tree = ET.fromstring(raw)
        stamp = datetime.datetime.fromisoformat(tree.attrib['timestamp']).replace(tzinfo=datetime.timezone.utc)
        fresh = pin(xml_path) != prior and xml_path.stat().st_mtime >= epoch - 2 and stamp >= start - datetime.timedelta(seconds=2)
        target = LEAF / (attempt + '-native.xml')
        with target.open('xb') as out:
            out.write(raw)
        xml = dict(fresh=fresh, pin=pin(target), suite=dict(tree.attrib), cases=[dict(t.attrib) for t in tree.findall('testcase')])
        for channel in ['system-out', 'system-err']:
            with (LEAF / (attempt + '-' + channel + '.txt')).open('x', encoding='utf-8', newline='') as out:
                out.write(tree.findtext(channel) or '')
    after = [pin(p) for p in paths]
    post = preservation(attempt + '-after')
    stable = all(post[k] for k in ['only_authorized_test_additions', 'head_unchanged', 'index_unchanged',
                                  'shared_indexes_unchanged', 'staged_unchanged', 'unstaged_unchanged'])
    passed = bool(proc.returncode == 0 and xml and xml['fresh'] and int(xml['suite']['tests']) == config['expected_tests']
                  and all(xml['suite'][k] == '0' for k in ['failures', 'errors', 'skipped']) and before == after and stable)
    save(attempt + '-execution.json', dict(command=command(config), runner_exit=proc.returncode,
        started_utc=start.isoformat(), finished_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(), xml=xml,
        source_pins_unchanged=before == after, post_source_pins=after, preservation_pass=stable, closed_stream_copies=copies,
        live_stream_directory=str(live), cleanup='NONE; retained', outcome='PASS' if passed else 'NOT_PASS',
        full_gradle_streams='UNAVAILABLE: normal runner exposes bounded excerpts; wrapper exit is not native outcome'))
    print(json.dumps(dict(attempt=attempt, runner_exit=proc.returncode, outcome='PASS' if passed else 'NOT_PASS', xml=xml)))
else:
    raise ValueError(mode)
