"""Exercise real project metadata and index gates independently of archival aliases."""
import pathlib
import datetime
import json
import subprocess
import sys
import tempfile

root = pathlib.Path.cwd()
tool = root / 'scripts/okf/okf.py'
checks = 0
records = []
with tempfile.TemporaryDirectory(prefix='ballisticspec_gaussian_metadata_profile_') as folder:
    bundle = pathlib.Path(folder)
    (bundle / 'proof.json').write_text('{}\n', encoding='utf-8')
    header = ('---\ntype: Audit Report\ntitle: Fixture metadata\n'
              'description: Tests actual project metadata enforcement.\ntags: [audit]\n')
    tail = 'status: draft\n---\n\n# Fixture metadata\n'
    good = header + 'sources:\n  - resource: proof.json\n' + tail
    document = bundle / 'record.md'
    document.write_text(good, encoding='utf-8')
    def invoke(expected, *args):
        global checks
        command = [sys.executable, '-B', str(tool), *args, '--bundle', str(bundle)]
        if args[0] == 'check':
            command += ['--repo-root', str(bundle)]
        result = subprocess.run(command, capture_output=True, text=True, encoding='utf-8')
        records.append(dict(command=command, expected_success=expected, exit=result.returncode,
                            stdout=result.stdout, stderr=result.stderr))
        assert (result.returncode == 0) == expected, (command, result.returncode, result.stdout, result.stderr)
        checks += 1
        print(f'PASS expected {"success" if expected else "failure"}: {" ".join(args)}')
        if not expected:
            print(result.stdout.strip())
    invoke(True, 'indexes')
    invoke(True, 'check', '--profile', 'project')
    invoke(True, 'indexes', '--check')
    document.write_text(header + tail, encoding='utf-8')
    invoke(False, 'check', '--profile', 'project')
    document.write_text(good.replace('resource: proof.json', 'resource: absent.json'), encoding='utf-8')
    invoke(False, 'check', '--profile', 'project')
    document.write_text(good.replace('title: Fixture metadata', 'title: Changed metadata'), encoding='utf-8')
    invoke(False, 'indexes', '--check')
print(f'PASS: {checks} independent actual project/index enforcement checks')
(pathlib.Path(__file__).resolve().parent / 'profile-checks.json').write_text(
    json.dumps(dict(finished_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),
                    checks=checks, outcome='PASS', records=records), indent=2) + '\n', encoding='utf-8')
