"""Preserve available independent recheck evidence; no reviewer execution replay."""
from pathlib import Path
import json

source = Path(r'C:\Users\ikwos\AppData\Local\Temp\ballisticspec_astra_recheck_ca233644d18b4f018acc1ac5d2847e4c')
target = Path('artifacts/sdd-implementation-20261105/review-r2')
captures = []
for path in sorted(source.rglob('*')):
    if not path.is_file() or '.git' in path.relative_to(source).parts:
        continue
    raw = path.read_bytes()
    relative = path.relative_to(source)
    output = target / 'astra-repros' / relative
    output.parent.mkdir(parents=True, exist_ok=True)
    if path.suffix == '.png':
        encoded = raw
        encoding = 'binary PNG; unchanged'
    else:
        encoding = 'UTF-8'
        if raw.startswith(b'\xef\xbb\xbf'):
            text = raw.decode('utf-8-sig', errors='strict')
            encoding = 'UTF-8 BOM'
        elif raw.startswith((b'\xff\xfe', b'\xfe\xff')):
            text = raw.decode('utf-16', errors='strict')
            encoding = 'UTF-16 BOM'
        else:
            text = raw.decode('utf-8', errors='strict')
        encoded = text.encode('utf-8')
        assert encoded.decode('utf-8') == text
    output.write_bytes(encoded)
    captures.append({'path': relative.as_posix(), 'original_encoding': encoding, 'byte_identical': encoded == raw,
                     'text_characters_and_line_endings_preserved': path.suffix != '.png'})
(target / 'capture.json').write_text(json.dumps({'source': str(source), 'files': captures, 'nested_git_copied': False}, indent=2) + '\n', encoding='utf-8')

reports = {}
for name in ('unknown-semantics', 'partial-multi-output', 'static-text'):
    path = next((target / 'astra-repros' / name).rglob('report.json'))
    data = json.loads(path.read_text(encoding='utf-8'))
    reports[name] = {'artifact': path.relative_to(target).as_posix(), 'gate': data['gate'],
                     'currentSourceRendered': data['currentSourceRendered'],
                     'layout_results': [item['layout'] for item in data['previews']],
                     'physicalAccessibility': data['physicalAccessibility']}
approval = {
    'review': 'Fresh independent Astra/max focused recheck',
    'outcome': 'APPROVED_WITHIN_REVIEWED_SCOPE',
    'provenance': 'Approval and native outcomes conveyed by parent after independent execution; available fixture reports/inputs copied here. No author replay is labelled independent evidence.',
    'source_scope': 'Frozen four-fix worktree implementation, followed only by review metadata/report edits; no remaining blockers or new findings reported.',
    'closed_findings': ['R1 orphan preview trees', 'R2 unsupported semantics', 'R3 mutable inputs under Git-candidate identity', 'R4 alternate checkout selector runner'],
    'fixture_reports': reports,
    'alternate_root': {'reported_native_exit': 42, 'absolute_and_relative_roots': 'PASS', 'caller_cwd_restored': True,
                       'fixture_runner': 'astra-repros/alternate-root/scripts/agent/run_test.ps1'},
    'candidate_input_tests': {'reported_native_exit': 0, 'tests': 5, 'result': 'PASS',
                             'raw_execution_log': 'Not present in available recheck directory; preserved as reviewer-reported outcome.'},
    'limits': 'No owner exception or human approval. Browser, remote protections, integration, publication and physical-accessibility limits unchanged. No merge-ready or release-ready claim.',
}
(target / 'astra-approval.json').write_text(json.dumps(approval, indent=2) + '\n', encoding='utf-8')
print(f'Captured {len(captures)} minimal recheck files; scoped Astra approval recorded; original review inputs unchanged')
