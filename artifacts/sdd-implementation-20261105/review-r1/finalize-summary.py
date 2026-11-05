"""Record observed final results after the parent execution cells report native 0."""
from pathlib import Path
import datetime
import json
import subprocess

root = Path.cwd()
evidence = root / 'artifacts/sdd-implementation-20261105'
revision = evidence / 'review-r1'

def git(*args):
    return subprocess.run(['git', *args], capture_output=True, text=True, check=True).stdout

head = git('rev-parse', 'HEAD').strip()
assert head == '39698b267b8af0ef6f4735924ffe23f129a71e4e', 'Unexpected HEAD movement'
assert not git('diff', '--cached', '--name-only').strip(), 'Unexpected staged candidate'

checks = [
    {'command': '& ./scripts/agent/verify_docs.ps1', 'native_exit': 0, 'result': 'PASS', 'artifact': 'docs-gate.txt', 'scope': 'Final structural/OKF/index/HTML inventory gate, including 18 current-checkout selector plans; no app test execution'},
    {'command': '& ./scripts/agent/test_agent_tools.ps1', 'native_exit': 0, 'result': 'PASS', 'artifact': 'helper-gate.txt', 'scope': 'Final required helper gate, including 100 preview assertions, alternate-root absolute/relative runner test and actual HTML text exercise'},
    {'command': "python -B -m unittest discover -s scripts/okf -p 'test_*.py'", 'native_exit': 0, 'result': 'PASS', 'artifact': 'python-targeted-v1.txt', 'scope': '45 tests, including immutable candidate concepts/disposition, dirty deletion/disposition and different-candidate/worktree cases'},
    {'command': '& ./scripts/agent/test_html_selectors.ps1', 'native_exit': 0, 'result': 'PASS', 'artifact': 'selectors-targeted-v2.txt', 'scope': 'Alternate checkout own runner/cwd, relative root, expected runner exit 42 and caller cwd restoration'},
    {'command': 'check_change_selection.py --candidate HEAD (without --worktree)', 'native_exit': 2, 'result': 'PASS_NEGATIVE_CONTROL', 'artifact': 'selection-committed-head.json', 'scope': 'Current committed HEAD lacks the new disposition; an unstaged disk record is not consumed as candidate-owned evidence'},
    {'command': 'check_change_selection.py --candidate HEAD~1 --worktree', 'native_exit': 2, 'result': 'PASS_NEGATIVE_CONTROL', 'artifact': 'selection-other-worktree.json', 'scope': 'Different candidate cannot be certified with current mutable worktree inputs'},
    {'command': 'render_all_previews.ps1 -SkipRender -OutputDir artifacts/sdd-implementation-20261105/live-preview', 'native_exit': 1, 'result': 'FAIL', 'artifact': 'live-layout-screen.txt', 'scope': 'Captured real tree still has two layout undersize diagnostics. Physical accessibility remains NOT_RUN; this is not a hit-region failure certification'},
]

summary = {
    'recorded_utc': datetime.datetime.now(datetime.timezone.utc).isoformat(),
    'head': head,
    'candidate_scope': 'WORKTREE_ONLY; source frozen after the four fixes; no staging, commit or integration candidate',
    'independent_review': 'REQUEST_CHANGES/PENDING_RECHECK; all four findings accepted and fixed; no implementer approval or exception',
    'review_findings': 'astra-findings.json',
    'before_fix_summary': 'artifacts__sdd-implementation-20261105__validation-results.json.snapshot',
    'checks': checks,
    'selection_snapshot': 'selection-worktree.json',
    'preserved_failure': {
        'artifact': 'preview-targeted-v1.txt',
        'actual_preview_script_native_exit': 0,
        'log_display_wrapper_native_exit': 1,
        'diagnosis': 'The full preview log completed 100 assertions; printing only trailing typed PowerShell FormatEntryData packets caused a console formatting error after success. Final gate logging formats the whole output stream to text before printing tails. No production fix hypothesis failed.',
    },
    'review_provenance': 'Available original Astra fixtures copied byte-for-byte before fixes. The candidate provenance fixture was ephemeral and unavailable; original finding is reviewer-reported, not fabricated raw execution. New provenance tests use immutable Git-blob fixtures without Git writes.',
    'not_run': {
        'browser_behavior_visuals': 'Browser host unavailable in the original bounded check; no new browser claim',
        'remote_ci_branch_protection': 'Not inspected/executed; repository workflow only',
        'physical_accessibility_runtime_device_linguistic_scientific_correctness': 'No such claims from layout/docs/helper checks',
        'integration_release_clean_checkout_publication': 'No staged, integration, release or publication candidate exists',
    },
    'log_encoding': 'All R1 authored text/logs use UTF-8 without BOM. Earlier implementation TXT logs were character-preserving transcodes; their original decoded characters/line endings were retained, without byte-identical raw-capture claims.',
    'source_scope': 'No application Kotlin/XML/Gradle/schema edits, Git staging/commit/reset, ARTEMIS or remote configuration changes. Historical sdd-reaudit-20261105 evidence remains unchanged.',
}
(revision / 'validation-results.json').write_text(json.dumps(summary, indent=2) + '\n', encoding='utf-8')

# The preceding validation snapshot preserves the previous phase's complete claims.
# Current top-level evidence explicitly points to the corrected candidate and recheck.
current = {
    'recorded_utc': summary['recorded_utc'],
    'head': head,
    'candidate_scope': summary['candidate_scope'],
    'independent_review': summary['independent_review'],
    'readiness': 'Not merge-ready or release-ready; independent recheck and external evidence remain outstanding',
    'current_validation': 'review-r1/validation-results.json',
    'previous_validation_snapshot': 'review-r1/' + summary['before_fix_summary'],
    'selection_snapshot': 'review-r1/selection-worktree.json',
    'files': 'files-touched.json',
    'log_encoding': summary['log_encoding'],
    'not_run': summary['not_run'],
}
(evidence / 'validation-results.json').write_text(json.dumps(current, indent=2) + '\n', encoding='utf-8')

file_inventory = json.loads((evidence / 'files-touched.json').read_text(encoding='utf-8'))
file_inventory['modified'] = git('diff', '--name-only').splitlines()
new = file_inventory['new_implementation_files']
if 'scripts/agent/test_html_selectors.ps1' not in new:
    new.append('scripts/agent/test_html_selectors.ps1')
file_inventory['revision_evidence_directory'] = 'artifacts/sdd-implementation-20261105/review-r1/'
file_inventory['application_diff'] = git('diff', '--name-only', '--', 'app', 'core', 'feature', 'build.gradle.kts', 'settings.gradle.kts', 'gradle').splitlines()
assert not file_inventory['application_diff'], 'Unexpected application source changes'
(evidence / 'files-touched.json').write_text(json.dumps(file_inventory, indent=2) + '\n', encoding='utf-8')

count = 0
for path in evidence.rglob('*.txt'):
    raw = path.read_bytes()
    assert not raw.startswith((b'\xef\xbb\xbf', b'\xff\xfe', b'\xfe\xff')), path
    raw.decode('utf-8', errors='strict')
    count += 1
for path in revision.rglob('*'):
    if path.is_file() and path.suffix != '.png':
        raw = path.read_bytes()
        assert not raw.startswith((b'\xef\xbb\xbf', b'\xff\xfe', b'\xfe\xff')), path
        raw.decode('utf-8', errors='strict')
print(f'Final evidence written; strict UTF-8/no-BOM PASS for {count} implementation TXT logs and all R1 text files')
