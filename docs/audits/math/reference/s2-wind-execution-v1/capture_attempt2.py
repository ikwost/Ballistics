"""Explicit named-test capture. No import-time or default writes."""
import argparse
from datetime import datetime, timezone
import hashlib
import json
import os
from pathlib import Path
import subprocess
import tempfile
import xml.etree.ElementTree as ET

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[4]
PREP = ROOT / 'docs/audits/math/reference/s2-wind-preparation-v1'
XML = ROOT / 'core/domain/build/test-results/testDebugUnitTest/TEST-com.eli.ballisticspec.domain.util.SniperWindAcceptanceTest.xml'

def pin(path):
    if not path.exists():
        return None
    raw = path.read_bytes()
    return {'bytes': len(raw), 'sha256': hashlib.sha256(raw).hexdigest().upper()}

def new(name, value):
    raw = value if isinstance(value, bytes) else (json.dumps(value, indent=2, ensure_ascii=False) + '\n').encode('utf-8')
    with (HERE / ('attempt2-' + name)).open('xb') as stream:
        stream.write(raw)

def stamp():
    return datetime.now(timezone.utc).isoformat()

def matches(records):
    return all(pin(ROOT / r['path']) == {k: r[k] for k in ('bytes', 'sha256')} for r in records)

def prepare():
    assert pin(PREP / 'review-manifest.json')['sha256'] == '1E1C5B2786B136119769D4F8BBDA872ADEE2290721C42F65E08AE77A13B3908A'
    records = json.loads((PREP / 'review-manifest.json').read_text(encoding='utf-8'))['records']
    records += json.loads((PREP / 'baseline-source-pins.json').read_text(encoding='utf-8'))
    records += [{'path': p.relative_to(ROOT).as_posix(), **pin(p)} for p in (PREP / 'review-manifest.json', HERE / 'capture.py')]
    assert matches(records)
    for name, args in [('head', ['rev-parse', 'HEAD']), ('status', ['status', '--porcelain=v1', '--untracked-files=all']), ('worktree.diff', ['diff', '--binary', '--no-ext-diff']), ('index.diff', ['diff', '--cached', '--binary', '--no-ext-diff'])]:
        result = subprocess.run(['git', *args], cwd=ROOT, capture_output=True)
        new('baseline-' + name + '.txt', result.stdout)
        new('baseline-' + name + '.stderr.txt', result.stderr)
        assert result.returncode == 0
    if XML.exists():
        new('baseline-native.xml.snapshot', XML.read_bytes())
    new('preexecution-pins.json', {'captured_utc': stamp(), 'records': records, 'xml_before': pin(XML), 'xml_mtime_before_ns': XML.stat().st_mtime_ns if XML.exists() else None})
    print('PREPARED: all frozen preparation and source pins match; native not run')

def run():
    baseline = json.loads((HERE / 'attempt2-preexecution-pins.json').read_text(encoding='utf-8'))
    assert matches(baseline['records'])
    command = ['C:/Windows/System32/WindowsPowerShell/v1.0/powershell.exe', '-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', str(ROOT / 'scripts/agent/run_test.ps1'), '-Module', ':core:domain', '-Class', 'SniperWindAcceptanceTest', '-q']
    handles, paths = [], []
    for channel in ('stdout', 'stderr'):
        fd, name = tempfile.mkstemp(prefix='ballisticspec-s2-wind-', suffix='-' + channel + '.live')
        handles.append(os.fdopen(fd, 'wb'))
        paths.append(Path(name))
    started = stamp()
    new('native-prelaunch.json', {'started_utc': started, 'command_argv': command, 'cwd': str(ROOT), 'live_temp_paths': [str(p) for p in paths], 'xml_before': pin(XML), 'all_prelaunch_pins_match': True})
    try:
        process = subprocess.Popen(command, cwd=ROOT, stdout=handles[0], stderr=handles[1])
        code = process.wait()
    finally:
        for handle in handles:
            handle.close()
    ended = stamp()
    for channel, path in zip(('stdout', 'stderr'), paths):
        new('native-runner-' + channel + '.txt', path.read_bytes())
    after = pin(XML)
    suite = None
    if XML.exists():
        raw = XML.read_bytes()
        new('native-observed.xml', raw)
        tree = ET.fromstring(raw)
        suite = tree.attrib
        for tag in ('system-out', 'system-err'):
            element = tree.find(tag)
            new('native-' + tag + '.txt', (''.join(element.itertext()) if element is not None else '').encode('utf-8'))
    unchanged = matches(baseline['records'])
    result = {'started_utc': started, 'ended_utc': ended, 'runner_exit': code, 'command_argv': command, 'postexecution_pins_unchanged': unchanged, 'xml_before': baseline['xml_before'], 'xml_after': after, 'xml_mtime_after_ns': XML.stat().st_mtime_ns if XML.exists() else None, 'fresh_xml_bytes': after is not None and after != baseline['xml_before'], 'suite': suite, 'capture_scope': 'Complete runner stream snapshots at runner exit. Full Gradle streams suppressed by run_test.ps1: UNAVAILABLE. Live TEMP files retained, later descendant writes cannot change archived snapshots.'}
    new('native-execution.json', result)
    print(json.dumps(result))
    raise SystemExit(code if unchanged else 2)

if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('--prepare', action='store_true')
    parser.add_argument('--run', action='store_true')
    args = parser.parse_args()
    if args.prepare and args.run:
        parser.error('choose one action')
    if args.prepare:
        prepare()
    elif args.run:
        run()
    else:
        parser.print_help()
