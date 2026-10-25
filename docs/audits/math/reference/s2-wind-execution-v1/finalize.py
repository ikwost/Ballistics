"""Explicit packet finalization after independent evidence review; no native runs."""
from pathlib import Path
import hashlib
import json
import math
import re
import subprocess
import sys
import zipfile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[4]

def pin(path):
    raw = path.read_bytes()
    return {'path': path.relative_to(ROOT).as_posix(), 'bytes': len(raw), 'sha256': hashlib.sha256(raw).hexdigest().upper()}

def new(name, value):
    raw = value if isinstance(value, bytes) else (json.dumps(value, indent=2, ensure_ascii=False) + '\n').encode('utf-8')
    with (HERE / name).open('xb') as stream:
        stream.write(raw)

def main():
    assert (HERE / 'high-post-review-relayed.txt').exists()
    result = json.loads((HERE / 'attempt2-native-execution.json').read_text(encoding='utf-8'))
    assert result['runner_exit'] == 0 and result['fresh_xml_bytes'] and result['postexecution_pins_unchanged']
    assert result['suite']['tests'] == '1'
    assert all(result['suite'][k] == '0' for k in ('failures', 'errors', 'skipped'))
    text = (HERE / 'attempt2-native-system-out.txt').read_text(encoding='utf-8')
    pattern = re.compile(r'^(vector|public)/([^/]+)/([^ ]+) expected=(\S+) actual=(\S+) signed_error=(\S+) absolute_error=(\S+) tolerance=(\S+) status=(\S+)$', re.M)
    rows = []
    for match in pattern.finditer(text):
        kind, name, channel, expected, actual, signed, error, tolerance, status = match.groups()
        rows.append({'path': kind, 'case': name, 'channel': channel, 'expected': float(expected), 'actual': float(actual), 'signed_error': float(signed), 'absolute_error': float(error), 'tolerance': None if tolerance == 'null' else float(tolerance), 'status': status})
    assert len(rows) == len(set((r['path'], r['case'], r['channel']) for r in rows)) == 252
    assert all(math.isfinite(r[k]) for r in rows for k in ('expected', 'actual', 'signed_error', 'absolute_error'))
    assert sum(r['status'] == 'PASS' for r in rows) == 231
    assert sum(r['status'] == 'DIAGNOSTIC_ONLY' for r in rows) == 21
    assert len(re.findall(r'^transport/[^ ]+ full_solution_equal=true ', text, re.M)) == 21
    assert len(set(re.findall(r'^S2 row_complete=(.+)$', text, re.M))) == 21
    summary = {}
    for kind in ('vector', 'public'):
        summary[kind] = {}
        for channel in sorted(set(r['channel'] for r in rows if r['path'] == kind)):
            group = [r for r in rows if r['path'] == kind and r['channel'] == channel]
            worst = max(group, key=lambda r: r['absolute_error'])
            summary[kind][channel] = {'count': len(group), 'max_absolute_error': worst['absolute_error'], 'worst_case': worst['case'], 'max_fraction_of_tolerance': max(r['absolute_error'] / r['tolerance'] for r in group) if group[0]['tolerance'] else None}
    new('diagnostic-summary.json', {'cases': 21, 'accepted_channel_results': 231, 'diagnostic_only_airspeed_results': 21, 'forwarding_equal': 21, 'summary': summary})
    for name, args in (('worktree.diff', ['diff', '--binary', '--no-ext-diff']), ('index.diff', ['diff', '--cached', '--binary', '--no-ext-diff']), ('head', ['rev-parse', 'HEAD'])):
        check = subprocess.run(['git', *args], cwd=ROOT, capture_output=True)
        assert check.returncode == 0 and check.stdout == (HERE / ('baseline-' + name + '.txt')).read_bytes()
    frozen = json.loads((HERE / 'attempt2-preexecution-pins.json').read_text(encoding='utf-8'))['records']
    assert all(pin(ROOT / r['path']) == r for r in frozen)
    reference = HERE.parent / 'index.md'
    progress = ROOT / 'docs/audits/math/reference/nondevice-continuation-v1/progress-checklist.md'
    before = [pin(p) for p in (reference, progress)]
    with zipfile.ZipFile(HERE / 'navigation-before.zip', 'x', compression=zipfile.ZIP_DEFLATED) as archive:
        for path in (reference, progress):
            archive.writestr(path.relative_to(ROOT).as_posix(), path.read_bytes())
    old_progress = progress.read_bytes()
    suffix = ('\n\n## S2 wind application checkpoint\n\n'
              '[Wind execution](../s2-wind-execution-v1/report.md) follows fresh independent HIGH preparation approval and the 919-leaf two-source binary64 join. Actual fresh named-class XML: one test PASS, native runner exit0; all21 cases contain126 engine and105 public accepted channel results,21 diagnostic-only airspeed rows,21 equal forwarding results. Fixed preregistered bounds/oracle/source bytes unchanged. One preceding capture launcher failed before child creation and is NOT_EXECUTED. Coordinator ran verification after Medium task dispatch was rejected by the agent thread cap; independent HIGH continued its source-stable review. No production edits or field-accuracy/WEZ/scalar-hold approval.\n\n'
              '- [x] Wind compact fixture, independent join, native conditional conformance and bounded review completed.\n'
              '- [ ] Exact-context docs helper repair for38 relocated snapshot links, remaining nonphysical queue and final consolidation/source pair remain open.\n'
              '- [ ] Physical/device verification remains DEFERRED separately.\n').encode('utf-8')
    progress.write_bytes(old_progress + suffix)
    sys.path.insert(0, str(ROOT / 'scripts/okf'))
    import okf
    bundle = ROOT / 'docs'
    issues, concepts = okf.inspect(bundle, ROOT, 'project')
    local = [v for group in issues.values() for v in group if v['path'].startswith('audits/math/reference/s2-wind-execution-v1/')]
    assert not local, local
    for directory in (HERE, HERE.parent):
        path = directory / 'index.md'
        raw = okf.render_index(bundle, directory, concepts).encode('utf-8')
        if directory == HERE:
            with path.open('xb') as stream:
                stream.write(raw)
        else:
            path.write_bytes(raw)
    new('preservation.json', {'head_and_full_tracked_staged_diffs_before_navigation': 'PASS byte equality', 'all_prelaunch_pins_through_native_and_review': 'PASS', 'navigation_before': before, 'navigation_after': [pin(p) for p in (reference, progress)], 'progress_append_only': progress.read_bytes().startswith(old_progress), 'historical_external_aliases': 'Original preparation reference-index pin resolves to exact navigation-before.zip entry; current index is a later discovery view. Older checkpoint index/progress identities remain historical and can be chained through earlier exact archives.', 'local_metadata': 'PASS', 'two_needed_discovery_indexes': 'PASS', 'ordinary_docs': 'NOT_RUN inherited FAIL38; helper repair pending', 'helper_and_strings': 'NOT_RUN unrelated unchanged tooling/resources', 'source_pair': 'STALE pending final consolidation'})
    for path in HERE.iterdir():
        if path.suffix != '.zip':
            raw = path.read_bytes()
            assert not raw.startswith(b'\xef\xbb\xbf')
            raw.decode('utf-8')
    records = [pin(p) for p in sorted(HERE.iterdir()) if p.is_file()]
    extras = [ROOT / r['path'] for r in json.loads((ROOT / 'docs/audits/math/reference/s2-wind-preparation-v1/baseline-source-pins.json').read_text(encoding='utf-8'))]
    extras += [ROOT / 'core/domain/src/test/java/com/eli/ballisticspec/domain/util/SniperWindAcceptanceTest.kt', ROOT / 'core/domain/src/test/resources/wez-wind-reference-convergence-v2-strict-derived.json', ROOT / 'docs/audits/math/reference/s2-wind-preparation-v1/review-manifest.json', reference, progress]
    records += [pin(p) for p in extras]
    new('review-manifest.json', {'schema': 'ballisticspec.s2.wind-execution.v1', 'native': 'PASS one test,21 cases,231 acceptance checks,21 diagnostic and21 forwarding', 'scope': 'Conditional independent-model conformance, not field accuracy', 'records': records})
    digest = pin(HERE / 'review-manifest.json')['sha256']
    new('review-manifest.sha256', (digest + '  review-manifest.json\n').encode('utf-8'))
    print(json.dumps({'manifest_sha256': digest, 'records': len(records), 'native': 'PASS', 'writer': 'released'}))

if __name__ == '__main__':
    main()
