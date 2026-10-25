"""Capture the inherited workspace and preserve Gaussian source bytes before edits."""
import datetime
import hashlib
import json
import pathlib
import subprocess
import zipfile

ROOT = pathlib.Path.cwd()
LEAF = pathlib.Path(__file__).resolve().parent
SOURCE = ROOT / 'docs/audits/math/reference/s2-wez-gaussian-diagnostics-v1'

def pin(path):
    data = path.read_bytes()
    return dict(path=path.relative_to(ROOT).as_posix(), bytes=len(data),
                sha256=hashlib.sha256(data).hexdigest().upper())

def write_json(name, value):
    (LEAF / name).write_text(json.dumps(value, indent=2) + '\n', encoding='utf-8')

assert not (LEAF / 'baseline.json').exists(), 'Baseline already exists; never overwrite it'
captures = []
for name, args in [
    ('baseline-head.txt', ['rev-parse', 'HEAD']),
    ('baseline-status.txt', ['status', '--short']),
    ('baseline-status-all.txt', ['status', '--porcelain=v1', '-uall']),
    ('baseline-index.diff', ['diff', '--cached', '--binary', '--no-ext-diff']),
    ('baseline-worktree.diff', ['diff', '--binary', '--no-ext-diff']),
]:
    result = subprocess.run(['git', *args], cwd=ROOT, capture_output=True, check=True)
    (LEAF / name).write_bytes(result.stdout)
    (LEAF / (name + '.stderr')).write_bytes(result.stderr)
    captures.append(dict(command=['git', *args], exit=result.returncode,
                         stdout=pin(LEAF / name), stderr=pin(LEAF / (name + '.stderr'))))

files = subprocess.run(['git', 'ls-files', '-co', '--exclude-standard', '-z'],
                       cwd=ROOT, capture_output=True, check=True).stdout
own = LEAF.relative_to(ROOT).as_posix() + '/'
paths = sorted(set(x.decode('utf-8') for x in files.split(b'\0') if x))
records = [pin(ROOT / x) for x in paths
           if not x.startswith(own) and (ROOT / x).is_file()]
write_json('baseline.json', dict(captured_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),
    scope='All Git-listed tracked and nonignored untracked regular files, excluding this new leaf',
    captures=captures, records=records))
manifest = json.loads((SOURCE / 'review-manifest.json').read_bytes())
assert manifest['schema'] == 'ballisticspec.s2.gaussian-diagnostics.v1'
assert len(manifest['records']) == 55
for record in manifest['records']:
    assert pin(ROOT / record['path']) == record, record['path']
raw_names = ['capture-recovery-protocol.md', 'report.md']
with zipfile.ZipFile(LEAF / 'original-documents.zip', 'x', compression=zipfile.ZIP_DEFLATED) as archive:
    for name in raw_names:
        archive.write(SOURCE / name, arcname=(SOURCE / name).relative_to(ROOT).as_posix())
write_json('original-identity.json', dict(sourceContainer=pin(SOURCE / 'review-manifest.json'),
    sourceSidecar=pin(SOURCE / 'review-manifest.sha256'), archive=pin(LEAF / 'original-documents.zip'),
    originals=[pin(SOURCE / name) for name in raw_names], verified_records=55))
print(json.dumps(dict(baseline_records=len(records), original_gaussian_records_verified=55)))
