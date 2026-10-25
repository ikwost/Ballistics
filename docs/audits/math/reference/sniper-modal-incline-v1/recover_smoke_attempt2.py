"""Preserve completed native evidence after capture TEMP cleanup obscured the runner exit."""
import datetime
import hashlib
import json
import pathlib
import xml.etree.ElementTree as ET

root = pathlib.Path.cwd()
leaf = pathlib.Path(__file__).resolve().parent
name = 'smoke-attempt2'
pre = json.loads((leaf / (name + '-prelaunch.json')).read_bytes())
assert not (leaf / (name + '-execution.json')).exists()
def pin(path):
    data = path.read_bytes()
    return dict(path=path.relative_to(root).as_posix(), bytes=len(data),
                sha256=hashlib.sha256(data).hexdigest().upper())
assert [pin(root / x['path']) for x in pre['source_pins']] == pre['source_pins']
source = root / 'app/build/test-results/testDebugUnitTest/TEST-com.eli.ballisticspec.ui.sniper.SniperRangeCardModalCoverageTest.xml'
suite = ET.parse(source).getroot()
destination = leaf / (name + '-native.xml')
destination.write_bytes(source.read_bytes())
for channel in ['system-out', 'system-err']:
    (leaf / (name + '-' + channel + '.txt')).write_text(suite.findtext(channel) or '', encoding='utf-8')
timestamp = datetime.datetime.fromisoformat(suite.attrib['timestamp'])
assert timestamp >= datetime.datetime.fromisoformat(pre['started_utc'])
row = dict(command=pre['command'], started_utc=pre['started_utc'],
    observed_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),
    runner_exit='UNRECORDED;helper completed before TEMP cleanup exception but return code not persisted',
    capture_wrapper_exit=1, capture_failure='WinError32 automatic cleanup of daemon-held stderr',
    source_pins_unchanged=True, xml=pin(destination), suite=dict(suite.attrib),
    cases=[dict(x.attrib) for x in suite.findall('testcase')],
    failure='UI_HARNESS_BLOCKED;AppNotIdleException during first dialog assertion at source line102',
    streams=[pin(leaf / (name + suffix)) for suffix in ['-runner.stdout.txt', '-runner.stderr.txt']],
    outcome='FRESH_NATIVE1_FAILURE1;runner numeric exit unavailable;not product RED',
    live_temp='C:/Users/ikwos/AppData/Local/Temp/ballisticspec_sniper_modal_capture_hk8g782_',
    full_gradle_streams='UNAVAILABLE;existing runner suppresses full streams')
(leaf / (name + '-execution.json')).write_text(json.dumps(row, indent=2) + '\n', encoding='utf-8')
print(json.dumps(dict(tests=1, failures=1, runner_exit='UNRECORDED', xml=row['xml'])))
