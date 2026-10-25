"""Freeze exact source context, run one named class/method, and retain fresh XML."""
import argparse
import datetime
import hashlib
import json
import pathlib
import subprocess
import tempfile
import time
import xml.etree.ElementTree as ET
import zipfile

root = pathlib.Path.cwd()
leaf = pathlib.Path(__file__).resolve().parent
parser = argparse.ArgumentParser()
parser.add_argument('name')
parser.add_argument('selector')
args = parser.parse_args()
assert not (leaf / (args.name + '-execution.json')).exists(), 'Unique immutable attempt names required'
class_name = args.selector.rsplit('.', 1)[0] if args.selector.rsplit('.', 1)[1][0].islower() else args.selector
xml_path = root / ('app/build/test-results/testDebugUnitTest/TEST-' + class_name + '.xml')
def pin(path):
    data = path.read_bytes()
    return dict(path=path.relative_to(root).as_posix(), bytes=len(data),
                sha256=hashlib.sha256(data).hexdigest().upper())
def save(name, value):
    (leaf / name).write_text(json.dumps(value, indent=2) + '\n', encoding='utf-8')
sources = [
    'app/src/test/java/com/eli/ballisticspec/ui/sniper/' + class_name.rsplit('.', 1)[1] + '.kt',
    'app/src/test/java/com/eli/ballisticspec/ui/sniper/SniperRangeCardPresentationTest.kt',
    'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperHudScreen.kt',
    'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt',
    'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/MultiTargetRangeCardView.kt',
    'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperHudLayouts.kt',
    'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/ReticleScopeOrCardContent.kt',
    'app/build.gradle.kts', 'gradle/libs.versions.toml', 'scripts/agent/run_test.ps1',
    'scripts/agent/common.ps1', __file__,
]
paths = [pathlib.Path(x).resolve() if pathlib.Path(x).is_absolute() else root / x for x in sources]
before = [pin(x) for x in paths]
with zipfile.ZipFile(leaf / (args.name + '-sources.zip'), 'x', compression=zipfile.ZIP_DEFLATED) as archive:
    for path in paths:
        archive.write(path, arcname=path.relative_to(root).as_posix())
command = [r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe', '-NoProfile',
           '-ExecutionPolicy', 'Bypass', '-File', str(root / 'scripts/agent/run_test.ps1'),
           '-Module', ':app', '-Class', args.selector, '-q']
start = datetime.datetime.now(datetime.timezone.utc)
start_epoch = time.time()
old_xml = pin(xml_path) if xml_path.exists() else None
save(args.name + '-prelaunch.json', dict(command=command, started_utc=start.isoformat(),
    source_pins=before, source_archive=pin(leaf / (args.name + '-sources.zip')), prior_xml=old_xml))
# Daemons may inherit stream handles. Retain unique live files; snapshot only after runner exit.
with tempfile.TemporaryDirectory(prefix='ballisticspec_sniper_modal_capture_', delete=False) as folder:
    out, err = pathlib.Path(folder) / 'stdout', pathlib.Path(folder) / 'stderr'
    with out.open('xb') as stdout, err.open('xb') as stderr:
        result = subprocess.run(command, cwd=root, stdout=stdout, stderr=stderr)
    def copy_capture(path, suffix):
        dest = leaf / (args.name + suffix)
        dest.write_bytes(path.read_bytes())
        return pin(dest)
    streams = dict(stdout=copy_capture(out, '-runner.stdout.txt'), stderr=copy_capture(err, '-runner.stderr.txt'))
after = [pin(x) for x in paths]
xml = None
if xml_path.exists():
    native = ET.parse(xml_path).getroot()
    current = pin(xml_path)
    timestamp = datetime.datetime.fromisoformat(native.attrib['timestamp']).replace(tzinfo=datetime.timezone.utc)
    fresh = current != old_xml and xml_path.stat().st_mtime >= start_epoch - 2 and timestamp >= start - datetime.timedelta(seconds=2)
    destination = leaf / (args.name + '-native.xml')
    destination.write_bytes(xml_path.read_bytes())
    xml = dict(pin=pin(destination), fresh=fresh, suite_timestamp=native.attrib['timestamp'],
               tests=int(native.attrib.get('tests', 0)), failures=int(native.attrib.get('failures', 0)),
               errors=int(native.attrib.get('errors', 0)), skipped=int(native.attrib.get('skipped', 0)),
               cases=[dict(x.attrib) for x in native.findall('testcase')])
    for channel in ['system-out', 'system-err']:
        (leaf / (args.name + '-' + channel + '.txt')).write_text(native.findtext(channel) or '', encoding='utf-8')
row = dict(command=command, started_utc=start.isoformat(),
           finished_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(), runner_exit=result.returncode,
           live_temp=folder, live_temp_cleanup='NONE;daemon-inherited handles may remain open',
           streams=streams, source_pins_unchanged=before == after, post_source_pins=after, xml=xml,
           outcome='PASS' if result.returncode == 0 and xml and xml['fresh'] and xml['tests'] > 0
               and not (xml['failures'] or xml['errors'] or xml['skipped']) and before == after else 'NOT_PASS',
           full_gradle_streams='UNAVAILABLE;existing runner retains only bounded failure excerpt')
save(args.name + '-execution.json', row)
print(json.dumps(row))
for value in streams.values():
    print((root / value['path']).read_text(encoding='utf-8', errors='replace')[-5000:])
if xml:
    print((leaf / (args.name + '-system-out.txt')).read_text(encoding='utf-8')[-5000:])
