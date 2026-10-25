import hashlib
import json
from pathlib import Path
import subprocess

ref = Path('docs/audits/math/reference')
docs = json.loads((ref / 'w20-baseline-pins.json').read_text(encoding='utf-8'))['docs']
check = subprocess.run(['git', 'diff', '--check', '--', *docs], capture_output=True)
with (ref / 'w20-doc-scoped-diff-check-v1.txt').open('xb') as out:
    out.write(check.stdout + check.stderr)
summary = {
    'verify_docs': json.loads((ref / 'w20-doc-verify-docs-exit-v2.json').read_text(encoding='utf-8')),
    'verify_okf': json.loads((ref / 'w20-doc-verify-okf-exit-v1.json').read_text(encoding='utf-8')),
    'scoped_git_diff_check': {'exit_code': check.returncode, 'outcome': 'PASS' if check.returncode == 0 else 'FAIL'},
    'initial_file_lock': 'FAIL (1) before checks; own empty redirected v1 log retained. Separate from actual gate diagnostics.',
    'baseline_failures': [
        {'path': 'docs/audits/math/reference/w20-apply-baseline-diff-v1.txt', 'diagnostics': ['Possible mojibake', 'Unclosed fenced code block']},
        {'path': 'docs/audits/math/reference/w20-native-plan-v1.md', 'diagnostics': ['missing YAML frontmatter'], 'gate': 'OKF project'},
    ],
    'original_bare_baseline_gate': 'NOT_RUN: six docs already appended; no temporary restoration performed. Diagnostic files predate this writer and are SHA-exact in start preservation. Therefore diagnostics concern preserved baseline artifacts; no actual bare-baseline gate execution is claimed.',
    'application_tests': 'NOT_RUN: frozen native evidence only; source/tests read-only',
    'test_agent_tools': 'NOT_RUN: no helper changes',
    'attempts': 'Two verify_docs launches (first file-lock; second actual baseline FAIL), one separate OKF check, no content repair hypotheses',
    'overall': 'FAIL: global documentation baseline diagnostics unresolved; bounded append prepared for fresh HIGH review',
}
with (ref / 'w20-doc-gates-v1.json').open('x', encoding='utf-8', newline='\n') as out:
    out.write(json.dumps(summary, indent=2) + '\n')
print(json.dumps(summary, indent=2))
