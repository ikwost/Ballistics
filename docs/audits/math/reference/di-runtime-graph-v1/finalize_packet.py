"""Bounded documentation verification and freeze; create-only evidence outputs."""
import datetime
import hashlib
import json
from pathlib import Path
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET
import zipfile

ROOT = Path.cwd()
LEAF = Path(__file__).resolve().parent
REL = LEAF.relative_to(ROOT).as_posix() + '/'
TEST = 'app/src/test/java/com/eli/ballisticspec/di/AppModuleRuntimeGraphTest.kt'
INDEX = 'docs/audits/math/reference/index.md'
PYTHON = ROOT / '.venv-docs/Scripts/python.exe'
PS = r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe'


def utc():
    return datetime.datetime.now(datetime.timezone.utc).isoformat()


def sha(data):
    return hashlib.sha256(data).hexdigest().upper()


def pin(path):
    path = Path(path)
    data = path.read_bytes()
    return dict(path=path.relative_to(ROOT).as_posix(), bytes=len(data), sha256=sha(data))


def save(name, value):
    with (LEAF / name).open('x', encoding='utf-8', newline='\n') as stream:
        json.dump(value, stream, indent=2)
        stream.write('\n')


def load(name):
    return json.loads((LEAF / name).read_text(encoding='utf-8'))


def git(*args):
    return subprocess.check_output(['git', *args], cwd=ROOT)


def verify():
    results = []
    for attempt in ['attempt1', 'attempt2']:
        pre = load(attempt + '-prelaunch.json')
        execution = load(attempt + '-execution.json')
        assert pre['source_pins'] == execution['post_source_pins']
        assert execution['source_pins_unchanged']
        for row in pre['source_pins']:
            assert pin(ROOT / row['path']) == row, row['path']
        assert pin(ROOT / pre['source_archive']['path']) == pre['source_archive']
        with zipfile.ZipFile(ROOT / pre['source_archive']['path']) as archive:
            names = archive.namelist()
            assert len(names) == len(set(names)) == len(pre['source_pins'])
            assert sorted(names) == sorted(row['path'] for row in pre['source_pins'])
            for row in pre['source_pins']:
                payload = archive.read(row['path'])
                assert len(payload) == row['bytes'] and sha(payload) == row['sha256']
        for row in execution['streams'].values():
            assert pin(ROOT / row['path']) == row
            (ROOT / row['path']).read_bytes().decode('utf-8')
        results.append(dict(attempt=attempt, source_count=len(pre['source_pins']),
                            archive=pre['source_archive'], live_and_zip_pins='PASS',
                            closed_runner_stream_pins='PASS', runner_exit=execution['runner_exit']))
    first, second = load('attempt1-execution.json'), load('attempt2-execution.json')
    assert first['runner_exit'] == 1 and first['xml'] is None
    assert second['runner_exit'] == 0 and second['outcome'] == 'PASS'
    xml = second['xml']
    assert pin(ROOT / xml['pin']['path']) == xml['pin']
    native_path = ROOT / 'app/build/test-results/testDebugUnitTest/TEST-com.eli.ballisticspec.di.AppModuleRuntimeGraphTest.xml'
    assert native_path.read_bytes() == (ROOT / xml['pin']['path']).read_bytes()
    suite = ET.fromstring(native_path.read_bytes())
    assert [int(suite.attrib[k]) for k in ['tests', 'failures', 'errors', 'skipped']] == [1, 0, 0, 0]
    assert suite.attrib['timestamp'] == xml['suite_timestamp'] == '2026-10-18T06:55:59.764Z'
    started = datetime.datetime.fromisoformat(second['started_utc'])
    finished = datetime.datetime.fromisoformat(second['finished_utc'])
    timestamp = datetime.datetime.fromisoformat(suite.attrib['timestamp'])
    assert started <= timestamp <= finished and xml['fresh']
    assert native_path.stat().st_mtime >= started.timestamp() - 2
    assert load('attempt2-prelaunch.json')['prior_xml'] is None
    cases = [dict(case.attrib) for case in suite.findall('testcase')]
    assert cases == xml['cases'] and len(cases) == 1
    assert cases[0]['name'] == 'application_graph_resolves_roots_with_real_owner_saved_state_and_binding_lifetimes'
    for channel in ['system-out', 'system-err']:
        assert (LEAF / ('attempt2-' + channel + '.txt')).read_bytes() == (suite.findtext(channel) or '').encode('utf-8')
    old = ROOT / 'docs/audits/math/reference/sniper-modal-incline-v1/manifest.json'
    assert pin(old)['sha256'] == 'E61DBCFF026AF45B8CFA8F40BC662BB268BA7FEE1FE9E01546C6765AB90FB94B'
    save('archive-verification-final.json', dict(utc=utc(), status='PASS', attempts=results,
        native_xml=xml['pin'], native_freshness='PASS: no prior XML; suite timestamp within captured run; live mtime and bytes match',
        native_cases=cases, system_text='PASS: byte-exact UTF-8 extraction',
        older_modal_manifest=pin(old), test=pin(ROOT / TEST),
        limitations='Captured normal runner streams are complete exposed streams; full Gradle streams unavailable. No test rerun.'))
    print('PASS: both source ZIPs/live pins, exposed streams, fresh native XML/system text, protected modal manifest')


def documents():
    save('parent-review-provenance.json', dict(utc=utc(), transport='Parent-retained summary supplied to fresh-context doc-maintainer',
        original_mailbox_bytes='UNAVAILABLE', original_exact_messages='UNAVAILABLE',
        parent_review='Parent independently read final test source and native XML/system text; intended graph/owner/key/SavedState/binding/factory checks confirmed.',
        prior_archive_review='Parent relays /root/archive_review PASS for older modal packet: 114 records, two source ZIPs, HEAD/stage; manifest E61DBCFF026AF45B8CFA8F40BC662BB268BA7FEE1FE9E01546C6765AB90FB94B.',
        launch_coordination='Pending child escalation launch request was interrupted and returned aborted by user after 545.3s, before process/artifact launch. Parent subsequently obtained normal approval and executed unique attempt2 successfully. This was not cancellation of the overall task or denial of the later executed attempt.',
        claim_boundary='Summary provenance only; no invented byte-exact original review transcript.'))
    report = '''---
type: Audit Report
title: Bounded application DI runtime graph checkpoint
description: Records a fresh named runtime graph test and preserves its bounded source and execution evidence.
tags: [audit, dependency-injection, runtime, checkpoint]
sources:
  - resource: ../../../../../app/src/test/java/com/eli/ballisticspec/di/AppModuleRuntimeGraphTest.kt
  - resource: ../../../../../app/src/main/java/com/eli/ballisticspec/TestAiApplication.kt
  - resource: ../../../../../core/data/src/main/java/com/eli/ballisticspec/data/di/DataModule.kt
  - resource: attempt2-execution.json
  - resource: attempt2-native.xml
  - resource: archive-verification-final.json
  - resource: parent-review-provenance.json
  - resource: ../sniper-modal-incline-v1/next-di-plan-correction.json
status: stable
---

# Bounded application DI runtime graph checkpoint

The normal named app runner passed one fresh runtime graph test: runner exit 0,
one test, zero failures/errors/skips, suite timestamp 2026-10-18T06:55:59.764Z.
The exact method is
`application_graph_resolves_roots_with_real_owner_saved_state_and_binding_lifetimes`.
[Execution](attempt2-execution.json), [native XML](attempt2-native.xml), and
[archive verification](archive-verification-final.json) retain the result and pins.
XML SHA256 is E0DA4D4DB9C0547001F34E64E5CCA0E01BC19B742ACA69DF7A8A33CEF1E7F54D.

The sole new test uses real TestAiApplication startup/global Koin and resolves all
11 startup ViewModel roots through real ComponentActivity stores, default creation
extras, resolveViewModel and the Koin root scope. Each owner/key retains identity;
ShotTimer uses distinct instances for another key and another owner. Actual Intent
JSON restores sensitivity 0.37/0.61 into direct config/configFlow assertions, with
no immediate UiState assumption and no monitoring action. Real unqualified IO,
named IO/Default and singleton ApplicationScope bindings are checked, including
an active Job and IO interceptor. Three Sniper use-case factories yield distinct
instances and have Default constructor dispatchers, inspected through their
defaultDispatcher field without executing calculations.

Cleanup destroys owners, cancels the application scope and stops Koin after the
assertions. Asynchronous application warmup remains intact and cannot be explicitly
joined; the shared database is not manually closed. No replacement graph, override,
manual ViewModel construction, init script or DI compile-safety bypass was used.
The command was `& ./scripts/agent/run_test.ps1 -Module :app -Class com.eli.ballisticspec.di.AppModuleRuntimeGraphTest -q`.

Attempt1 exited 1 at the sandbox C:\\.gradle wrapper lock and produced no native XML
or executed tests. A pending child escalation launch request was interrupted before
launch; the parent then obtained approval and executed attempt2 successfully.
That interrupted request does not mean the overall task was cancelled. Both
executed attempts retain source ZIPs and exact exposed runner stdout/stderr;
the normal harness does not expose full Gradle streams. The
[parent review provenance](parent-review-provenance.json) is a retained summary;
original mailbox bytes and exact messages are UNAVAILABLE. The original
[self-review](self-review.json) remains a historical pre-run record whose NOT_RUN
statement is superseded by the fresh result here.

This establishes bounded graph resolution, binding and lifetime behavior. It does
not establish all ViewModel behavior, module dependency edges, numerical accuracy,
performance, device behavior or physical calibration. No application production
source, resources, build configuration, schemas or existing tests changed in this
phase. The only software addition is AppModuleRuntimeGraphTest.kt, SHA256
AD44B6E345F18185761D3BF05C8C86C0FF37E42B4C9A0615C9CE152AB754E7D8.

The original baseline/post/preservation artifacts remain byte-exact. The final
[preservation comparison](preservation-final.json) permits only the generated
reference discovery index among 11,729 inherited regular files; own-leaf artifacts
and the sole new test were explicit baseline exclusions. Documentation, OKF and
index gate native exits and closed streams are in `gates-complete.json`.
The earlier gate capture failure is retained in gates-final.json: its open capture
stream inside the documentation tree blocked the verifier's file read. The repeat
captures use temporary streams outside that tree and copy them only after closing.
The first OKF run also reported missing links to the not-yet-created final gate
and preservation records. Those records and corrected report references precede
the repeat gates; all initial failures remain archived.
Helper regression and string gates are NOT_RUN because helpers/resources did not
change; the prior 577 helper PASS is historical, not a new run. No native tests
were rerun for this documentation freeze.

Continue with the [regression-first cancellation plan](../sniper-modal-incline-v1/next-cancellation-plan.json),
then the [remaining queue](../nondevice-review-checkpoint-v2/remaining-task-handoffs.md).
The queue's older trimmed-name modal expectation was superseded by the completed
modal packet; do not repeat it. Countdown elapsed/background/pause-fraction and
partial-save retry versus rollback choices remain unanswered. Physical work is
DEFERRED; current source publication is STALE and must be LAST after all remaining
software writes. A04/W11/W20 STOPPED3 boundaries remain unchanged. The older modal
packet remains frozen, with its 14 modal plus six incline cases complete.
'''
    with (LEAF / 'report.md').open('x', encoding='utf-8', newline='\n') as stream:
        stream.write(report)
    save('restart-handoff.json', dict(status='COMPLETE_BOUNDED_DI_RUNTIME_GRAPH',
        completed=['Real application/global Koin graph: all 11 roots; real owner/keys and SavedState config; dispatcher/ApplicationScope bindings; three Sniper factory lifetimes.',
                   'Fresh normal named runner attempt2: exit0; tests1/failures0/errors0/skipped0; timestamp2026-10-18T06:55:59.764Z; no init/DI bypass.',
                   'Source/ZIP/native-stream verification and bounded documentation evidence freeze.'],
        test=pin(ROOT / TEST), execution='attempt2-execution.json', native_xml='attempt2-native.xml',
        limits=['Graph resolution/lifetimes only; no complete behavior/module-edge/scientific/performance/device claim.',
                'Asynchronous startup warmup left intact; full Gradle streams unavailable.'],
        immediate_next='../sniper-modal-incline-v1/next-cancellation-plan.json',
        next_method='Regression-first actual CPU cessation; freeze pre-repair uncanceled exact bytes; independent review before implementation and after; new baseline/leaf and one writer.',
        remaining_queue='../nondevice-review-checkpoint-v2/remaining-task-handoffs.md',
        queue_correction='Older trimmed-name modal expectation is superseded; modal14 plus incline6 completed and frozen.',
        pending_choices={'countdown_elapsed_background_pause_fractions':'UNANSWERED', 'partial_save_retry_vs_rollback':'UNANSWERED'},
        physical='DEFERRED', source_publication='STALE; publish/check LAST after all remaining software writes',
        protected='A04/W11/W20 STOPPED3 unchanged; frozen earlier packets unchanged',
        gates='gates-complete.json', preservation='preservation-final.json', provenance='parent-review-provenance.json',
        helper_gate='NOT_RUN: no helper changes; prior577PASS historical only', strings_gate='NOT_RUN: no resource changes',
        ownership='Writer hands back after final manifest/sidecar; packet then read-only',
        prohibited='No commit/install/ARTEMIS/devices/ADB/cache deletion/reset', current_failures=[]))
    print('Created report and restart/provenance records')


def command(name, args):
    start = utc()
    folder = Path(tempfile.mkdtemp(prefix='ballisticspec_di_docs_'))
    with (folder / 'stdout').open('xb') as out, (folder / 'stderr').open('xb') as err:
        result = subprocess.run(args, cwd=ROOT, stdout=out, stderr=err)
    for channel in ['stdout', 'stderr']:
        with (LEAF / (name + '.' + channel + '.txt')).open('xb') as stream:
            stream.write((folder / channel).read_bytes())
        (LEAF / (name + '.' + channel + '.txt')).read_bytes().decode('utf-8')
    row = dict(command=args, started_utc=start, finished_utc=utc(), native_exit=result.returncode,
               streams={channel: pin(LEAF / (name + '.' + channel + '.txt')) for channel in ['stdout', 'stderr']})
    print(name, result.returncode, flush=True)
    return row


def gates():
    rows = []
    rows.append(command('indexes-generate-final', [str(PYTHON), '-B', 'scripts/okf/okf.py', 'indexes', '--bundle', 'docs']))
    assert rows[-1]['native_exit'] == 0
    rows.append(command('docs-gate-final', [PS, '-NoProfile', '-ExecutionPolicy', 'Bypass', '-Command', '& ./scripts/agent/verify_docs.ps1']))
    rows.append(command('okf-gate-final', [PS, '-NoProfile', '-ExecutionPolicy', 'Bypass', '-Command', '& ./scripts/agent/verify_okf.ps1']))
    rows.append(command('indexes-check-final', [str(PYTHON), '-B', 'scripts/okf/okf.py', 'indexes', '--bundle', 'docs', '--check']))
    save('gates-final.json', dict(utc=utc(), gates=rows, status='PASS' if all(x['native_exit'] == 0 for x in rows) else 'FAIL',
        helper='NOT_RUN: no helper changes; prior577PASS historical only', strings='NOT_RUN: no resource changes',
        tests='NOT_RUN during documentation freeze; captured fresh attempt2 result retained'))


def gates_repeat():
    assert load('gates-final.json')['status'] == 'FAIL'
    rows = []
    rows.append(command('docs-gate-attempt2', [PS, '-NoProfile', '-ExecutionPolicy', 'Bypass', '-Command', '& ./scripts/agent/verify_docs.ps1']))
    rows.append(command('okf-gate-attempt2', [PS, '-NoProfile', '-ExecutionPolicy', 'Bypass', '-Command', '& ./scripts/agent/verify_okf.ps1']))
    rows.append(command('indexes-check-attempt2', [str(PYTHON), '-B', 'scripts/okf/okf.py', 'indexes', '--bundle', 'docs', '--check']))
    save('gates-complete.json', dict(utc=utc(), gates=rows, status='PASS' if all(x['native_exit'] == 0 for x in rows) else 'FAIL',
        historical_attempt='gates-final.json: docs file-read failure from open capture; OKF failed2 missing not-yet-created gate/preservation links; retained unchanged.',
        correction='Temporary streams outside docs; copy only after subprocess exit and stream close.',
        helper='NOT_RUN: no helper changes; prior577PASS historical only', strings='NOT_RUN: no resource changes',
        tests='NOT_RUN during documentation freeze; captured fresh attempt2 result retained'))


def preserve():
    baseline = load('baseline.json')
    names = sorted(set(git('ls-files', '-c', '-o', '--exclude-standard', '-z').decode('utf-8').split('\0')))
    current = [pin(ROOT / name) for name in names if name and not name.startswith(REL)
               and name != TEST and (ROOT / name).is_file() and not (ROOT / name).is_symlink()]
    old = {x['path']: x for x in baseline['inherited_regular_files']}
    new = {x['path']: x for x in current}
    changed = [name for name in old if old[name] != new.get(name)]
    added = [name for name in new if name not in old]
    assert changed == [INDEX] and added == [], (changed, added)
    captures = {'head': git('rev-parse', 'HEAD'), 'status': git('status', '--porcelain=v1'),
        'status-all': git('status', '--porcelain=v1', '--untracked-files=all'),
        'staged': git('diff', '--cached', '--binary', '--no-ext-diff'),
        'unstaged': git('diff', '--binary', '--no-ext-diff')}
    state = {}
    for name, data in captures.items():
        path = LEAF / ('final-' + name + ('.patch' if name in ['staged', 'unstaged'] else '.txt'))
        with path.open('xb') as stream:
            stream.write(data)
        state[name] = pin(path)
    state['index'] = pin(ROOT / '.git/index')
    same = {name: (LEAF / ('baseline-' + name + ('.patch' if name in ['staged', 'unstaged'] else '.txt'))).read_bytes() == captures[name]
            for name in ['head', 'staged', 'unstaged']}
    assert all(same.values()) and baseline['state']['index'] == state['index'], same
    assert len(old) == 11729
    save('preservation-final.json', dict(utc=utc(), status='PASS', inherited_regular_files=len(old),
        unchanged_files=len(old)-len(changed), changed=changed, added=added, expected_only_change=INDEX,
        expected_change_old_pin=old[INDEX], expected_change_new_pin=new[INDEX],
        head_unchanged=same['head'], index_unchanged=True, staged_diff_unchanged=same['staged'],
        unstaged_diff_unchanged=same['unstaged'], state=state,
        exclusions=[REL, TEST], baseline_post_and_original_preservation='Original bytes retained; included in final manifest.',
        limitations='Coordinated one-writer comparison; not an atomic protection against concurrent editors.'))
    print('PASS: inherited11729; unchanged11728; generated reference index only; HEAD/index/staged/unstaged diffs unchanged')


def freeze():
    assert load('gates-complete.json')['status'] == 'PASS'
    assert load('preservation-final.json')['status'] == 'PASS'
    assert not (LEAF / 'manifest.json').exists() and not (LEAF / 'manifest.sha256').exists()
    records = [pin(path) for path in sorted(LEAF.iterdir()) if path.is_file()]
    records.extend([pin(ROOT / TEST), pin(ROOT / INDEX)])
    assert len(records) == len({row['path'] for row in records})
    save('manifest.json', dict(frozen_utc=utc(), status='COMPLETE_BOUNDED_DI_RUNTIME_GRAPH',
        native_cases=1, records=records, exclusions=['manifest.json', 'manifest.sha256'],
        source_publication='STALE; LAST after all remaining software writes', physical='DEFERRED'))
    value = sha((LEAF / 'manifest.json').read_bytes())
    with (LEAF / 'manifest.sha256').open('x', encoding='utf-8', newline='\n') as stream:
        stream.write(value + '  manifest.json\n')
    for row in records:
        assert pin(ROOT / row['path']) == row
    assert (LEAF / 'manifest.sha256').read_text(encoding='utf-8') == value + '  manifest.json\n'
    print(json.dumps(dict(manifest_sha256=value, records=len(records), status='PASS; freeze complete; no further writes')))


{'verify': verify, 'documents': documents, 'gates': gates, 'gates-repeat': gates_repeat, 'preserve': preserve, 'freeze': freeze}[sys.argv[1]]()
