import hashlib
import json
from pathlib import Path
import subprocess
import sys

ROOT = Path.cwd()
REF = ROOT / 'docs/audits/math/reference'
def sha(path):
    return hashlib.sha256(Path(path).read_bytes()).hexdigest().upper()
def write(name, value):
    with (REF / name).open('x', encoding='utf-8', newline='\n') as out:
        out.write(json.dumps(value, indent=2) + '\n')
baseline = json.loads((REF / 'w20-baseline-pins.json').read_text(encoding='utf-8'))
docs = baseline['docs']
source = 'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperLargeTurretDialView.kt'
handoff = json.loads((REF / 'w20-source-handoff-pins-v2.json').read_text(encoding='utf-8'))
assert sha(REF / 'w20-source-review-packet-v2.json') == '7CEDB6FF903EA3552A30450F84D0F729DAA16A9BC7088A3464FBA3250BD1B4F6'
assert len(handoff) == 39
for pin in handoff:
    assert sha(pin['path']) == pin['sha256'], pin['path']

if sys.argv[1] == 'prepare':
    for pin in baseline['files']:
        if pin['path'].replace('\\', '/') != source:
            assert sha(pin['path']) == pin['sha256'], pin['path']
    for pin in baseline['history']:
        assert sha(pin['path']) == pin['sha256'], pin['path']
    for doc in docs:
        snap = REF / ('w20-before-' + Path(doc).name + '.snapshot')
        assert Path(doc).read_bytes() == snap.read_bytes(), doc
    tracked = subprocess.check_output(['git', 'diff', '--binary', '--', '.', *[':(exclude)' + d for d in docs]])
    with (REF / 'w20-doc-unrelated-start-v1.diff').open('xb') as out:
        out.write(tracked)
    with (REF / 'w20-doc-start-status-v1.txt').open('xb') as out:
        out.write(subprocess.check_output(['git', 'status', '--porcelain=v1']))
    write('w20-doc-start-preservation-v1.json', {'source_pins': 39, 'unrelated_baseline_files': 785, 'historical_leaves': 4965, 'six_docs_unchanged': True, 'pins': [{'path': str(p.relative_to(ROOT)).replace('\\','/'), 'sha256': sha(p)} for p in sorted(REF.rglob('*')) if p.is_file()]})
    title = '\n\n## W20 unsupported turret revolution display checkpoint, 2026-10-12\n\n'
    common = ('The existing click-size preference supplies angular value per click, but no actual turret revolution capacity. W20 withdraws the elevation REV calculation based on assumed 100 MIL/60 MOA clicks per turn and both knobs\' modulo-100 progress arcs. Counts, angular values, gust text, dialed toggle/reset, neutral rims and twelve fixed grooves remain. No physical capacity, calibration, new API/schema, solver formula or unit change is introduced.\n\n')
    boundary = ('This supersedes only the unsupported revolution-display subset. Physical rotation/calibration remains scoped and unverified. Desktop native software conformance does not establish field/scientific accuracy, runtime/allocation or physical-device behavior; DI correctness under invocation-only Koin compileSafety=false is NOT_RUN. Crucial device paint/touch/toggle/reset parity remains TODO after software work; no emulator/ADB/device/ARTEMIS ran. Current 102 cases/original 99 matrices and historical findings remain unchanged; current-source reconciliation is NOT_RUN, with B13/B10 near-range and A08 still open.\n')
    checkpoint = 'w20-unsupported-turret-revolution-display-checkpoint-2026-10-12'
    report = (common + 'Source/test HIGH PASS pins the [frozen source packet](reference/w20-source-review-packet-v2.json), SHA256 `7CEDB6FF903EA3552A30450F84D0F729DAA16A9BC7088A3464FBA3250BD1B4F6`, with 39 exact handoff pins. Original source E395EB76 becomes approved candidate2286A1CF; frozen test80D1F0A2 is unchanged. Five unified hunks express six conceptual operations. Strict changed-byte records and six byte-exact untouched segments prove the approved diff; this alternative follows three STOPPED inverse-restoration preparation failures, with old scripts retained and no fourth retry or inverse/restoration execution.\n\n' + 'Genuine original-production [RED](reference/w20-native-red-v1.xml) executes six tests: five failures and one counts/angles/gust/toggle/reset compatibility PASS. Unchanged [GREEN](reference/w20-native-green-v1.xml) executes six PASS, native exit0, zero errors/skips. Semantic-center annuli33..46dp at density1 retain the neutral-rim positive control: RED elevation blue336/neutral298 and windage blue94/neutral560 become GREEN both neutral672/blue0. Actual compiler evidence is 23 selected, 22 executed incremental=false records, not 23 executed. The sandbox launch denial occurred before Gradle and is excluded; helper excerpts are not complete Gradle stdout/stderr.\n\n' + boundary + '\nB18/B19 remains a historical 99-PASS closure with source C2905A41/141 pins and documentation035B18FC/24 pins. Its claims and all six pre-W20 byte prefixes are retained; this documentation append awaits a separate HIGH review.\n')
    evidence = (common + 'The [source packet](reference/w20-source-review-packet-v2.json) and [39 handoff pins](reference/w20-source-handoff-pins-v2.json) bind original E395EB76, approved2286A1CF and unchanged test80D1F0A2. The [strict byte proof](reference/w20-strict-diff-prep-v1.json) preserves five changed-byte records/six untouched segments for five hunks/six operations after three STOPPED preparation attempts. Rejected/preparation artifacts are immutable; no fourth inverse retry is claimed.\n\n' + 'Frozen [RED XML](reference/w20-native-red-v1.xml) records6 tests/5 genuine failures/1 compatibility PASS; [GREEN XML](reference/w20-native-green-v1.xml) records6 PASS/0 errors/skips, native exit0. The same semantic-center ROI33..46dp, density1, yields RED blue336/94 and neutral298/560, then GREEN blue0/0 and neutral672/672. The independent positive control prevents treating missing rendering as success. The pre-output oracle and test remain unchanged.23 selected compiler tasks are distinct from22 actual incremental=false doFirst execution records. DI under Koin bypass is NOT_RUN; pre-Gradle launch denial is excluded.\n\n' + boundary)
    links = {
        'docs/audits/math/inventory.md': f'[W20 checkpoint](report.md#{checkpoint})',
        'docs/audit-remediation.md': f'[W20 checkpoint](audits/math/report.md#{checkpoint})',
        'docs/architecture/implementation-status.md': f'[W20 checkpoint](../audits/math/report.md#{checkpoint})',
        'docs/features/sniper-mode.md': f'[W20 checkpoint](../audits/math/report.md#{checkpoint})',
    }
    for doc in docs:
        text = report if doc.endswith('/report.md') else evidence if doc.endswith('/evidence.md') else (links[doc] + ' has bounded source/test HIGH PASS7CEDB6FF/39 pins and unchanged native6/6 PASS, exit0 (baseline6/5FAIL/1 compatibility PASS).\n\n' + common + 'The measured desktop annuli33..46dp/density1 retain neutral rims672 each with zero primary-blue pixels; original blue336/94 demonstrates the withdrawn arcs. Counts/angles/gust/toggle/reset compatibility already passed baseline and stays GREEN. Five hunks/six operations preserve public/private contracts; strict byte-equality evidence replaces stopped inverse-preparation attempts. Compiler records distinguish23 selected from22 executed incremental=false.\n\n' + boundary + '\nB18/B19 source C2905A41/141 pins,99 PASS and documentation035B18FC/24 pins remain historical closures. This append preserves old prefixes and awaits separate HIGH documentation review.\n')
        with Path(doc).open('ab') as out:
            out.write((title + text).encode('utf-8'))
    print('Prepared six append-only W20 docs; all start pins verified.')
elif sys.argv[1] == 'freeze':
    start = json.loads((REF / 'w20-doc-start-preservation-v1.json').read_text(encoding='utf-8'))
    for pin in start['pins']:
        assert sha(pin['path']) == pin['sha256'], pin['path']
    for pin in baseline['files']:
        if pin['path'].replace('\\', '/') not in docs + [source]:
            assert sha(pin['path']) == pin['sha256'], pin['path']
    prefixes = []
    for doc in docs:
        snap = REF / ('w20-before-' + Path(doc).name + '.snapshot')
        old, now = snap.read_bytes(), Path(doc).read_bytes()
        assert now.startswith(old) and len(now) > len(old), doc
        assert not now.startswith(b'\xef\xbb\xbf'), doc
        now.decode('utf-8', errors='strict')
        prefixes.append({'path': doc, 'prefix_bytes': len(old), 'prefix_sha256': sha(snap), 'sha256': sha(doc), 'appended_bytes': len(now)-len(old)})
        with (REF / ('w20-doc-own-' + Path(doc).name + '-v1.diff')).open('xb') as out:
            out.write(subprocess.run(['git','diff','--no-index','--',str(snap),doc],capture_output=True).stdout)
    tracked = subprocess.check_output(['git', 'diff', '--binary', '--', '.', *[':(exclude)' + d for d in docs]])
    assert tracked == (REF / 'w20-doc-unrelated-start-v1.diff').read_bytes()
    write('w20-doc-preservation-final-v1.json', {'prefixes': prefixes, 'start_artifacts_preserved': len(start['pins']), 'historical_baseline_leaves_preserved':4965, 'unrelated_baseline_files_preserved':779, 'unrelated_binary_diff_exact':True, 'source_handoff_pins_preserved':39, 'utf8_without_bom': True})
    gates = json.loads((REF / 'w20-doc-gates-v1.json').read_text(encoding='utf-8'))
    own = [p for p in REF.glob('w20-doc-*v1*') if p.is_file()] + [REF / 'w20-documentation-closure-v1.py']
    write('w20-documentation-review-packet-v1.json', {'scope':'W20 six historical docs append-only closure', 'source_high_pass':'7CEDB6FF903EA3552A30450F84D0F729DAA16A9BC7088A3464FBA3250BD1B4F6', 'source_high_pins':39, 'gates':gates, 'prefixes':prefixes, 'pinned_files':[{'path':str(p.relative_to(ROOT)).replace('\\','/'),'sha256':sha(p)} for p in own] + handoff, 'tests_rerun':'NOT_RUN: frozen native6/6 evidence consumed only', 'source_and_tests':'UNCHANGED', 'next_gate':'Fresh HIGH documentation review required', 'writer_lease':'RELEASED; FINISH; no next task'})
    print('Frozen W20 documentation packet; writer lease RELEASED; FINISH.')
