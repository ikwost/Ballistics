"""Snapshot closed command streams from unique system TEMP files."""
import datetime
import hashlib
import json
import pathlib
import subprocess
import sys
import tempfile

root = pathlib.Path.cwd()
leaf = pathlib.Path(__file__).resolve().parent
name, *command = sys.argv[1:]
assert command and not (leaf / (name + '.stdout.txt')).exists(), 'Unique capture name required'
if command[0] == 'powershell':
    command[0] = r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe'
elif (root / command[0]).is_file():
    command[0] = str((root / command[0]).resolve())
with tempfile.TemporaryDirectory(prefix='ballisticspec_gaussian_metadata_gate_') as folder:
    out, err = pathlib.Path(folder) / 'stdout', pathlib.Path(folder) / 'stderr'
    start = datetime.datetime.now(datetime.timezone.utc).isoformat()
    with out.open('xb') as stdout, err.open('xb') as stderr:
        result = subprocess.run(command, cwd=root, stdout=stdout, stderr=stderr)
    def snapshot(path, suffix):
        data = path.read_bytes()
        dest = leaf / (name + suffix)
        dest.write_bytes(data)
        return dict(path=dest.relative_to(root).as_posix(), bytes=len(data),
                    sha256=hashlib.sha256(data).hexdigest().upper())
    row = dict(name=name, command=command, started_utc=start,
               finished_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),
               exit=result.returncode, outcome='PASS' if result.returncode == 0 else 'FAIL',
               stdout=snapshot(out, '.stdout.txt'), stderr=snapshot(err, '.stderr.txt'))
    path = leaf / 'gate-outcomes.json'
    rows = json.loads(path.read_bytes()) if path.exists() else []
    rows.append(row)
    path.write_text(json.dumps(rows, indent=2) + '\n', encoding='utf-8')
    print(json.dumps(row))
    for stream in (out, err):
        print(stream.read_text(encoding='utf-8', errors='replace')[-5000:])
sys.exit(result.returncode)
