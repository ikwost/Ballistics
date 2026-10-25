"""Task-owned immutable baseline and normal named-runner evidence; no build bypass."""
import datetime
import hashlib
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import time
import xml.etree.ElementTree as ET
import zipfile

ROOT = Path.cwd()
LEAF = Path(__file__).resolve().parent
REL = LEAF.relative_to(ROOT).as_posix() + '/'
TEST = 'app/src/test/java/com/eli/ballisticspec/di/AppModuleRuntimeGraphTest.kt'
SELECTOR = 'com.eli.ballisticspec.di.AppModuleRuntimeGraphTest'

def save(name, value):
    with (LEAF / name).open('x', encoding='utf-8', newline='\n') as stream:
        json.dump(value, stream, indent=2)
        stream.write('\n')

def git(*args):
    return subprocess.check_output(['git', *args], cwd=ROOT)

def digest(data):
    return hashlib.sha256(data).hexdigest().upper()

def pin(path):
    data = path.read_bytes()
    return dict(path=path.relative_to(ROOT).as_posix(), bytes=len(data), sha256=digest(data))

def inventory():
    paths = sorted(set(git('ls-files', '-c', '-o', '--exclude-standard', '-z').decode('utf-8').split('\0')))
    return [pin(ROOT / name) for name in paths if name and not name.startswith(REL)
            and name != TEST and (ROOT / name).is_file() and not (ROOT / name).is_symlink()]

def state(prefix):
    captures = {
        'head': git('rev-parse', 'HEAD'),
        'status': git('status', '--porcelain=v1'),
        'status-all': git('status', '--porcelain=v1', '--untracked-files=all'),
        'staged': git('diff', '--cached', '--binary', '--no-ext-diff'),
        'unstaged': git('diff', '--binary', '--no-ext-diff'),
    }
    rows = {}
    for name, data in captures.items():
        path = LEAF / (prefix + '-' + name + ('.patch' if name in ('staged', 'unstaged') else '.txt'))
        with path.open('xb') as stream:
            stream.write(data)
        rows[name] = pin(path)
    index = ROOT / '.git/index'
    rows['index'] = pin(index) if index.is_file() else None
    return rows

def source_paths():
    names = [TEST, 'app/src/main/java/com/eli/ballisticspec/TestAiApplication.kt',
             'app/src/main/java/com/eli/ballisticspec/AppModule.kt',
             'app/src/main/java/com/eli/ballisticspec/MainActivityViewModel.kt',
             'app/src/main/java/com/eli/ballisticspec/di/DomainModule.kt',
             'app/src/test/java/com/eli/ballisticspec/di/AppModuleKoinTest.kt',
             'app/src/main/AndroidManifest.xml', 'app/src/test/resources/robolectric.properties',
             'app/build.gradle.kts', 'settings.gradle.kts', 'gradle.properties',
             'gradle/libs.versions.toml', 'scripts/agent/run_test.ps1', 'scripts/agent/common.ps1',
             'docs/audits/math/reference/sniper-modal-incline-v1/next-di-plan.json',
             'docs/audits/math/reference/sniper-modal-incline-v1/next-di-plan-correction.json',
             __file__]
    patterns = ['core/data/src/main/**/*Module.kt', 'feature/*/impl/src/main/**/*Module.kt',
                'feature/*/impl/src/main/**/*ViewModel.kt',
                'feature/shottimer/impl/src/main/**/ShotTimerConfigManager.kt',
                'core/ui/src/main/**/*SavedState*.kt',
                'core/domain/src/main/**/CalculateSniperSolutionUseCase.kt',
                'core/domain/src/main/**/SimulateWezHitProbabilityUseCase.kt',
                'core/domain/src/main/**/ValidateTrajectoryTruingUseCase.kt']
    paths = {ROOT / name for name in names}
    for pattern in patterns:
        paths.update(ROOT.glob(pattern))
    return sorted(paths)

mode = sys.argv[1]
if mode == 'baseline':
    assert not (ROOT / TEST).exists(), 'Test must be absent before baseline'
    save('baseline.json', dict(utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),
                              state=state('baseline'), inherited_regular_files=inventory(),
                              exclusions=[REL, TEST]))
    print('Baseline captured before new test writes')
elif mode == 'preserve':
    baseline = json.loads((LEAF / 'baseline.json').read_text(encoding='utf-8'))
    current = inventory()
    previous = baseline['inherited_regular_files']
    old = {x['path']: x for x in previous}
    new = {x['path']: x for x in current}
    report = dict(utc=datetime.datetime.now(datetime.timezone.utc).isoformat(), state=state('post'),
                  inherited_file_count=len(previous), unchanged=previous == current,
                  changed=[name for name in old if old[name] != new.get(name)],
                  added=[name for name in new if name not in old])
    report['head_unchanged'] = (LEAF / 'baseline-head.txt').read_bytes() == (LEAF / 'post-head.txt').read_bytes()
    report['stage_unchanged'] = baseline['state']['index'] == report['state']['index']
    report['staged_diff_unchanged'] = (LEAF / 'baseline-staged.patch').read_bytes() == (LEAF / 'post-staged.patch').read_bytes()
    report['unstaged_diff_unchanged'] = (LEAF / 'baseline-unstaged.patch').read_bytes() == (LEAF / 'post-unstaged.patch').read_bytes()
    save('preservation.json', report)
    print(json.dumps({k: v for k, v in report.items() if k != 'state'}))
elif mode == 'run':
    name = sys.argv[2]
    assert not any(LEAF.glob(name + '-*')), 'Attempt name already exists'
    paths = source_paths()
    before = [pin(path) for path in paths]
    with zipfile.ZipFile(LEAF / (name + '-sources.zip'), 'x', compression=zipfile.ZIP_DEFLATED) as archive:
        for path in paths:
            archive.write(path, arcname=path.relative_to(ROOT).as_posix())
    xml_path = ROOT / ('app/build/test-results/testDebugUnitTest/TEST-' + SELECTOR + '.xml')
    old_xml = pin(xml_path) if xml_path.exists() else None
    start = datetime.datetime.now(datetime.timezone.utc)
    epoch = time.time()
    # The repository PowerShell runner is invoked without an init script or alternate graph.
    command = [r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe', '-NoProfile',
               '-ExecutionPolicy', 'Bypass', '-Command',
               '& ./scripts/agent/run_test.ps1 -Module :app -Class ' + SELECTOR + ' -q']
    save(name + '-prelaunch.json', dict(command=command, started_utc=start.isoformat(),
         source_pins=before, source_archive=pin(LEAF / (name + '-sources.zip')), prior_xml=old_xml))
    folder = Path(tempfile.mkdtemp(prefix='ballisticspec_di_graph_'))
    with (folder / 'stdout').open('xb') as out, (folder / 'stderr').open('xb') as err:
        result = subprocess.run(command, cwd=ROOT, stdout=out, stderr=err)
    streams = {}
    for channel in ['stdout', 'stderr']:
        dest = LEAF / (name + '-runner.' + channel + '.txt')
        with dest.open('xb') as stream:
            stream.write((folder / channel).read_bytes())
        streams[channel] = pin(dest)
    after = [pin(path) for path in paths]
    xml = None
    if xml_path.exists():
        native = ET.parse(xml_path).getroot()
        timestamp = datetime.datetime.fromisoformat(native.attrib['timestamp']).replace(tzinfo=datetime.timezone.utc)
        fresh = (pin(xml_path) != old_xml and xml_path.stat().st_mtime >= epoch - 2
                 and timestamp >= start - datetime.timedelta(seconds=2))
        dest = LEAF / (name + '-native.xml')
        with dest.open('xb') as stream:
            stream.write(xml_path.read_bytes())
        xml = dict(pin=pin(dest), fresh=fresh, suite_timestamp=native.attrib['timestamp'],
                   tests=int(native.attrib.get('tests', 0)), failures=int(native.attrib.get('failures', 0)),
                   errors=int(native.attrib.get('errors', 0)), skipped=int(native.attrib.get('skipped', 0)),
                   cases=[dict(case.attrib) for case in native.findall('testcase')])
        for channel in ['system-out', 'system-err']:
            with (LEAF / (name + '-' + channel + '.txt')).open('x', encoding='utf-8', newline='') as stream:
                stream.write(native.findtext(channel) or '')
    row = dict(command=command, started_utc=start.isoformat(), finished_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),
               runner_exit=result.returncode, streams=streams, xml=xml, post_source_pins=after,
               source_pins_unchanged=before == after, live_temp=str(folder),
               full_gradle_streams='UNAVAILABLE: normal harness buffers output and exposes bounded failure excerpt only',
               outcome='PASS' if result.returncode == 0 and xml and xml['fresh'] and xml['tests'] == 1
               and not (xml['failures'] or xml['errors'] or xml['skipped']) and before == after else 'NOT_PASS')
    save(name + '-execution.json', row)
    print(json.dumps({k: v for k, v in row.items() if k != 'post_source_pins'}))
    for channel in streams.values():
        print((ROOT / channel['path']).read_text(encoding='utf-8', errors='replace')[-8000:])
else:
    raise ValueError(mode)
