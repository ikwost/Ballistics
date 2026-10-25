"""Preserve final authored sources and freeze internal evidence after all gates/review."""
import datetime
import hashlib
import json
import pathlib
import subprocess
import zipfile

root = pathlib.Path.cwd()
leaf = pathlib.Path(__file__).resolve().parent
own = leaf.relative_to(root).as_posix() + '/'
def pin(path):
    data = path.read_bytes()
    return dict(path=path.relative_to(root).as_posix(), bytes=len(data),
                sha256=hashlib.sha256(data).hexdigest().upper())
def write_json(name, value):
    (leaf / name).write_text(json.dumps(value, indent=2) + '\n', encoding='utf-8')

assert not (leaf / 'review-manifest.json').exists(), 'Do not overwrite a frozen packet'
baseline = json.loads((leaf / 'baseline.json').read_bytes())
allowed = {
    'scripts/agent/common.ps1', 'scripts/agent/documentation.psd1',
    'scripts/agent/verify_docs.ps1', 'scripts/agent/test_agent_tools.ps1',
    'docs/agent-workflows.md', 'docs/audits/math/reference/index.md',
    'docs/audits/math/reference/s2-wez-gaussian-diagnostics-v1/capture-recovery-protocol.md',
    'docs/audits/math/reference/s2-wez-gaussian-diagnostics-v1/report.md',
}
unchanged, changes, missing = [], [], []
for before in baseline['records']:
    path = root / before['path']
    if not path.is_file():
        missing.append(before['path'])
        continue
    after = pin(path)
    if after == before:
        unchanged.append(before)
    else:
        changes.append(dict(before=before, after=after))
assert not missing, missing
assert {x['before']['path'] for x in changes} == allowed, changes
listed = subprocess.run(['git', 'ls-files', '-co', '--exclude-standard', '-z'],
                        cwd=root, capture_output=True, check=True).stdout
previous = {x['path'] for x in baseline['records']}
added = sorted({x.decode('utf-8') for x in listed.split(b'\0') if x}
               - previous)
assert all(x.startswith(own) or x == 'scripts/agent/test_gaussian_metadata.ps1' for x in added), added
for name, args in [('baseline-head.txt', ['rev-parse', 'HEAD']),
                   ('baseline-index.diff', ['diff', '--cached', '--binary', '--no-ext-diff'])]:
    assert subprocess.run(['git', *args], cwd=root, capture_output=True, check=True).stdout == (leaf / name).read_bytes()
write_json('preservation.json', dict(outcome='PASS', baseline_records=len(baseline['records']),
    unchanged_count=len(unchanged), changes=changes, missing=missing,
    added_files=added, head_unchanged=True, staged_diff_unchanged=True,
    application_source_test_resource_build_schema_unchanged=True))
sources = sorted(allowed | {'scripts/agent/test_gaussian_metadata.ps1'})
with zipfile.ZipFile(leaf / 'authored-files.zip', 'x', compression=zipfile.ZIP_DEFLATED) as archive:
    for name in sources:
        archive.write(root / name, arcname=name)
write_json('publication-observations.json', dict(authored_sources=[pin(root / x) for x in sources],
    source_archive=pin(leaf / 'authored-files.zip'),
    qualification='Global navigation and live source bytes are publication-time observations; archive pins preserve the reviewed versions'))
gates = json.loads((leaf / 'gate-outcomes.json').read_bytes())
by_name = {row['name']: row for row in gates}
assert by_name['full-helper-final']['exit'] == by_name['docs-final']['exit'] == by_name['focused-attempt3']['exit'] == 0
write_json('completion.json', dict(status='BOUNDED_IMPLEMENTATION_COMPLETE_SOURCE_REVIEW_PASS_GATES_PASS',
    focused_checks=87, helper_assertions=577, independent_actual_profile_index_checks=6,
    docs='PASS (0)', embedded_okf_project='PASS;109 concepts;0 failures',
    embedded_deterministic_indexes='PASS;verify_okf returned0',
    preservation=dict(unchanged=len(unchanged), expected_changes=len(changes), missing=0),
    independent_source_review='PASS;no blocking findings',
    final_frozen_integrity_review='Performed separately after this internal manifest freezes',
    native_app_math_ui_device='NOT_RUN by bounded documentation scope',
    strings='NOT_RUN;all application resources unchanged'))
write_json('restart-handoff.json', dict(status='BOUNDED_METADATA_REPAIR_COMPLETE',
    completed=['Wind archive independent review PASS', 'Gaussian sources metadata correction with exact raw archival identity',
               'Independent implementation/preservation review PASS', 'Focused87/helper577/profile-index6/docs+OKF PASS'],
    safe_resume=['Verify new internal manifest/sidecar and all current aliases before relying on this snapshot',
                 'Prefer newer completed packets; do not repeat old timer/H04/wind/Gaussian work',
                 'Start next queue item from next-task-handoff.json; test-only real-HUD smoke first; no production repair assumed'],
    next='next-task-handoff.json', broader_queue='docs/audits/math/reference/nondevice-review-checkpoint-v2/remaining-task-handoffs.md',
    final_source_scan='STALE;publish only after the remaining software queue and all repository writes',
    device_field='DEFERRED;no emulator/ADB/UI/physical run',
    no_commit_install_artemis=True))
records = [pin(x) for x in sorted(leaf.rglob('*')) if x.is_file()
           and x.name not in {'review-manifest.json', 'review-manifest.sha256'}]
write_json('review-manifest.json', dict(schema='ballisticspec.gaussian-sources-metadata.v1',
    frozen_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(),
    scope='Internal evidence; unchanged historical Gaussian manifest resolves two exact raw ZIP aliases and 53 unchanged records',
    records=records))
digest = pin(leaf / 'review-manifest.json')['sha256']
(leaf / 'review-manifest.sha256').write_text(digest + '  review-manifest.json\n', encoding='utf-8')
print(json.dumps(dict(outcome='PASS', preserved=len(unchanged), expected_changes=len(changes),
                     records=len(records), manifest_sha256=digest)))
