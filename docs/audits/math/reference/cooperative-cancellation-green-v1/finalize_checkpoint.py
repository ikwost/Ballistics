"""Documentation-only GREEN checkpoint preparation, closed gate capture and freeze."""
import datetime
import hashlib
import json
import subprocess
import sys
import zipfile
from pathlib import Path

ROOT = Path.cwd()
LEAF = Path(__file__).resolve().parent
REL = LEAF.relative_to(ROOT).as_posix() + '/'
INDEX = 'docs/audits/math/reference/index.md'

def sha(data):
    return hashlib.sha256(data).hexdigest().upper()

def pin(p):
    raw = p.read_bytes()
    return dict(path=p.relative_to(ROOT).as_posix(), bytes=len(raw), sha256=sha(raw))

def load(name):
    return json.loads((LEAF / name).read_text(encoding='utf-8'))

def save(name, value, replace=False):
    with (LEAF / name).open('w' if replace else 'x', encoding='utf-8', newline='\n') as out:
        json.dump(value, out, indent=2)
        out.write('\n')

def git(*args):
    return subprocess.check_output(['git', *args], cwd=ROOT, stderr=subprocess.PIPE)

def inventory():
    names = sorted(set(git('ls-files', '-c', '-o', '--exclude-standard', '-z').decode().split('\0')))
    return [pin(ROOT / n) for n in names if n and not n.startswith(REL) and (ROOT / n).is_file() and not (ROOT / n).is_symlink()]

def preservation():
    base = load('baseline.json')
    old = {r['path']: r for r in base['inherited_regular_files']}
    now = {r['path']: r for r in inventory()}
    changed = sorted(n for n in old if n in now and old[n] != now[n])
    added = sorted(set(now) - set(old))
    missing = sorted(set(old) - set(now))
    allowed = sorted([r['path'] for r in base['production']] + [INDEX])
    assert changed == allowed and not added and not missing, (changed, added, missing)
    state = {}
    for key, args in [('head', ('rev-parse', 'HEAD')), ('staged', ('diff', '--cached', '--binary', '--no-ext-diff')), ('unstaged', ('diff', '--binary', '--no-ext-diff'))]:
        data = git(*args)
        name = 'final-' + key + ('.patch' if key != 'head' else '.txt')
        if not (LEAF / name).exists():
            (LEAF / name).write_bytes(data)
        assert (LEAF / name).read_bytes() == data
        state[key] = pin(LEAF / name)
    state['index'] = pin(ROOT / '.git/index')
    state['shared_indexes'] = [pin(p) for p in sorted((ROOT / '.git').glob('sharedindex.*'))]
    assert state['index'] == base['state']['index']
    assert state['shared_indexes'] == base['state']['shared_indexes']
    assert (LEAF / 'final-head.txt').read_bytes() == (LEAF / 'baseline-head.txt').read_bytes()
    assert (LEAF / 'final-staged.patch').read_bytes() == (LEAF / 'baseline-staged.patch').read_bytes()
    protected = load('after-native-preservation.json')['protected']
    for row in protected + load('after-native-preservation.json')['production']:
        assert pin(ROOT / row['path']) == row
    return dict(status='PASS', inherited_count=len(old), current_count=len(now), unchanged_count=len(old)-len(changed), changed=changed,
                added=added, missing=missing, state=state, head_index_shared_indexes_staged_unchanged=True,
                actual_unstaged_equals_baseline=(LEAF / 'final-unstaged.patch').read_bytes() == (LEAF / 'baseline-unstaged.patch').read_bytes(),
                actual_unstaged_equals_after_native=(LEAF / 'final-unstaged.patch').read_bytes() == (LEAF / 'after-native-unstaged.patch').read_bytes(),
                note='Six authorized production changes plus generated reference index; actual unstaged diff is recorded, not asserted unchanged against pre-repair baseline.',
                protected=protected, production=load('after-native-preservation.json')['production'])

mode = sys.argv[1]
if mode == 'prepare':
    retained = [pin(p) for p in sorted(LEAF.iterdir()) if p.is_file() and p.name != Path(__file__).name]
    save('checkpoint-entry-owned-pins.json', dict(meaning='Preexisting owned artifacts must retain these exact bytes through final freeze.', artifacts=retained))
    save('parent-review-provenance.json', dict(
        attribution='Parent-retained summaries of independent read-only specialist /root/cancellation_fix_review; final receipt supplied by /root.',
        original_mailbox_bytes='UNAVAILABLE; this retained summary does not claim transport byte identity.',
        outcome='PASS', blockers=[], reviewer_native_runs=0, reviewer_writes=0,
        source_review='Six-file bounded cancellation repair approved; public synchronous signatures/defaults and no-op behavior preserved; arithmetic, casts, interpolation, validation, reset/buffer placement, seed and RNG draw order unchanged. RK4 support prefix, dormant private Sniper zero and withdrawn WEZ distance-curve tail byte-exact.',
        pair_review='Both native captures independently verified: 13 Sniper plus 3 WEZ PASS, runner exits 0; all 12 real phase-local marker-32 Sniper cases permit zero further RK4 work; WEZ after real prepare permits zero contains and after real contains 32 permits no 33rd; two unchanged frozen compatibility passes.',
        protection_review='All 20 protection summaries and individual native captures independently matched: 146 PASS, zero failures/errors/skips. All 22 native captures total 162 PASS. Raw XML, source ZIP entries, pre/post/current pins, system text, closed-copy hashes, freshness/timestamps and class identities verified. Six production hashes stable and after-native preservation matches.',
        temp_live_reread='NOT_RUN: independent live SYSTEMTEMP GetFileHash read was denied under reviewer permissions. Retained closed-copy hashes verified; copy_matches_temp is the capture process exit observation only. Live TEMP may remain daemon-mutable.',
        limitations=['Normal runner full Gradle streams UNAVAILABLE', 'No new DI correctness, science, performance or device claim']))
    save('restart-handoff.json', dict(
        status='COMPLETE_BOUNDED_COOPERATIVE_CANCELLATION', result='Bounded six-file repair approved; current native 22 selected classes / 162 PASS / zero failures, errors or skips.',
        immediate_next='W24 countdown characterization and policy; begin a fresh bounded assignment after writer handback.',
        scope='Cancellation checks across active SIMPLE/COMPLEX zero roots and every RK4, primary every RK4, all truing baseline/endpoints/bisection forwards; WEZ prepare, each sample before Gaussian draws and completion. Public synchronous paths retain no-op checkers.',
        frozen_compatibility='Software compatibility only for literal inputs/platform/seeds; frozen fixture not regenerated; no numerical/scientific validation inferred.',
        source_publication='STALE; source publication and authority-document consolidation LAST after remaining queue.',
        pending_policy_questions=dict(countdown_elapsed_background_pause_fractions='UNANSWERED', partial_save_retry_vs_rollback='UNANSWERED'),
        remaining_queue=['W24 countdown characterization and policy', 'APP02/U07 partial-save failure policy and legacy global velocity overflow', 'H04 fresh owner restore', 'B13 docs-only', 'U19/U24 educational copy', 'Final consolidation of implementation-status/case-matrix/MVI/feature/source authority', 'Source publication LAST'],
        prior_queue='../nondevice-review-checkpoint-v2/remaining-task-handoffs.md',
        protected='A04/W11/W20 dispositions and reference bounds unchanged; original W20 PREP failure separate from current withdrawal evidence; old RED packet unchanged.',
        verification=dict(native_pair='PASS: 16', native_protection='PASS: 146', independent_review='PASS', documentation='See verify-docs-execution.json', physical='DEFERRED', scientific_accuracy='NOT_ASSESSED', performance='NOT_RUN', di_correctness='NOT_RUN', helper_regressions='NOT_RUN: shared helpers unchanged; prior 577 historical only', strings='NOT_RUN: resources unchanged', documentation_phase_application_runs='NOT_RUN'),
        ownership='Documentation writer returns lock after verified manifest freeze; no own writes after freeze. New work requires fresh bounded assignment.'))
    save('verify-docs-execution.json', dict(outcome='PENDING', note='Existing record reserved before gate; populated only from closed subprocess result.'))
    save('final-preservation.json', dict(status='PENDING', note='Reserved before gate; populated before gate, rechecked at freeze.'))
    save('freeze-verification.json', dict(status='PENDING', note='Reserved before gate; populated at freeze.'))
    report = '''---
type: Reference
title: Cooperative cancellation bounded GREEN checkpoint
description: Freezes the six-file cooperative cancellation repair, fresh native results and unchanged frozen software compatibility with explicit evidence limits.
tags: [audit, cancellation, evidence]
sources:
  - resource: self-review.json
  - resource: green-pair-execution.json
  - resource: protection-execution.json
  - resource: parent-review-provenance.json
  - resource: ../cooperative-cancellation-red-v1/report.md
  - resource: ../../../../agent-workflows.md
status: stable
---

# Cooperative cancellation bounded GREEN checkpoint

This packet is `COMPLETE_BOUNDED_COOPERATIVE_CANCELLATION`. The six-file production repair and independent review are complete. Fresh normal named-runner captures establish 162 passing native cases across 22 selected classes, with no failures, errors or skips. This is bounded cancellation and software compatibility evidence, not scientific validation or a universal product PASS.

The [production self-review](self-review.json) and [exact patch](production-only.patch) record shared internal computations with no-op public synchronous checkers. Suspend use cases capture the coroutine context inside `withContext` and pass `ensureActive` callbacks. Active vector SIMPLE and COMPLEX zero roots and every RK4 step, primary RK4 steps, every truing baseline/endpoint/bisection forward, and WEZ prepare/each sample before Gaussian draws/completion are covered. Public synchronous signatures and defaults, numerical expressions, casts, interpolation, validation, reset and buffer placement, seed and RNG order are preserved. RK4 support prefix, dormant private Sniper zero and withdrawn WEZ curve tail remain byte-exact. Original production bytes are retained in [the archive](original-six-production.zip).

| Current native evidence | Selected cases | Native result |
| :--- | ---: | :--- |
| [Sniper GREEN](sniper-green-attempt1-execution.json) | 13 | PASS, runner 0, fresh XML |
| [WEZ GREEN](wez-green-attempt1-execution.json) | 3 | PASS, runner 0, fresh XML |
| [Protection suite](protection-execution.json) | 146 across 20 classes | PASS, each runner 0, fresh XML |

The [GREEN pair](green-pair-execution.json) verifies all 12 real Sniper phase-local marker-32 cases now permit zero extra RK4 calls on raw/profile and both truing routes, in ZERO and PRIMARY. WEZ cancellation after real prepare permits zero contains calls; cancellation after real contains 32 permits no 33rd. The two frozen compatibility tests also pass. XML and source ZIPs, pre/post pins, class identities, timestamps, system text and retained closed runner copies bind each named capture; the exact whitelist is [retained](native-whitelist.json).

The fixed 229,834-byte fixture remains SHA256 `804D346619C1537FB87604EEC7F71D0898997EFB4BFFFDB90D4D6A9AB0DDBD31`, with all 40 stored Sniper fields and 16 stored WEZ fields, including six actual 1,000-round WEZ results with 2,000 packed raw-bit coordinates each. It was captured before repair and never regenerated. Compatibility applies only to these literal inputs, seeds and platform. Scientific limitations from earlier Bryan Litz/reference work and reference bounds remain unchanged; physical validation is DEFERRED, science NOT_ASSESSED and performance NOT_RUN.

The [frozen RED packet](../cooperative-cancellation-red-v1/report.md) remains unchanged: final 14 genuine actual-work RED defects plus two compatibility PASS. Its initial four OutOfMemory failures remain invalid RED and are preserved with the later MockK verification-record exclusions and resolved reruns; answers and real-work oracles were unchanged. Its manifest SHA256 is `818D19C507FE0EFFFA3DCA9578EBB991866ECECAB133FFF8A0253457AD48EEA4`, covering 126 owned artifacts and four external pins in that historical context. Its old global-index pin is historical; the current discovery index is separately pinned here.

The [parent-retained independent review summary](parent-review-provenance.json) records source and all 22 native captures approved without blockers, reviewer writes or reruns. Original mailbox bytes are UNAVAILABLE. Retained closed copies were independently hash-verified as process-exit snapshots. Independent reread of live SYSTEMTEMP streams was NOT_RUN because permission was denied; `copy_matches_temp=true` is the capture process observation only, and daemon handles may leave those live files mutable. Full Gradle streams remain UNAVAILABLE through the normal runner.

The [documentation gate](verify-docs-execution.json) retains actual native exit and closed subprocess stdout/stderr; it includes OKF structure, project metadata/links and deterministic index freshness. The report and all linked records exist before the gate. Documentation-phase application tests, helper regressions and strings checks are NOT_RUN: no application reruns, shared helper edits or resource changes occurred in this phase. Earlier helper count 577 remains historical; DI correctness receives no new claim.

[Final preservation](final-preservation.json) compares all 11,918 inherited regular files against the pre-repair baseline, excluding only this owned leaf. Exactly six authorized production files plus the generated global reference index change; 11,911 are unchanged, with zero added or missing inherited paths. Fixed tests and fixture retain their pins. HEAD, Git index, shared indexes and staged diff are unchanged. Actual unstaged bytes are retained and compared separately with pre-repair and after-native states; the six-file repair is not falsely reported unchanged against baseline. [Freeze verification](freeze-verification.json) rechecks this state, all preexisting owned bytes, the final external archive and pins. The manifest/sidecar freeze every owned artifact except themselves and ten external files (six production, two tests, fixture and current global index).

The [restart handoff](restart-handoff.json) starts with W24 countdown characterization and policy. Countdown and partial-save policy choices remain unanswered. Partial-save/legacy velocity overflow, H04 fresh owner restore, B13 docs and U19/U24 educational copy remain queued. Implementation-status, case matrix, MVI/feature authority and source publication updates remain for final consolidation LAST. Source publication is STALE. A04/W11/W20 protected dispositions remain unchanged. No commit, install, ARTEMIS, device/ADB action, reset or cache deletion occurred in this documentation phase.
'''
    with (LEAF / 'report.md').open('x', encoding='utf-8', newline='\n') as out:
        out.write(report)
    sys.path.insert(0, str(ROOT / 'scripts/okf'))
    import okf
    bundle = ROOT / 'docs'
    _, concepts = okf.inspect(bundle, ROOT, 'project')
    for directory in [LEAF, ROOT / 'docs/audits/math/reference']:
        (directory / 'index.md').write_text(okf.render_index(bundle, directory, concepts), encoding='utf-8', newline='\n')
    save('final-preservation.json', preservation(), replace=True)
    print('Prepared checkpoint and exactly two authorized discovery indexes.')
elif mode == 'gate':
    cmd = [r'C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe', '-NoProfile', '-ExecutionPolicy', 'Bypass', '-Command', '& ./scripts/agent/verify_docs.ps1']
    started = datetime.datetime.now(datetime.timezone.utc).isoformat()
    result = subprocess.run(cmd, cwd=ROOT, capture_output=True)
    for channel, raw in [('stdout', result.stdout), ('stderr', result.stderr)]:
        with (LEAF / ('verify-docs-' + channel + '.txt')).open('xb') as out:
            out.write(raw)
    save('verify-docs-execution.json', dict(command=cmd, started_utc=started, finished_utc=datetime.datetime.now(datetime.timezone.utc).isoformat(), native_exit=result.returncode,
         outcome='PASS' if result.returncode == 0 else 'FAIL', streams=[pin(LEAF / ('verify-docs-' + c + '.txt')) for c in ['stdout', 'stderr']],
         capture='subprocess.run(capture_output=True); streams written under docs only after process returned and pipes closed; no live docs stream handles.', includes='OKF and deterministic index freshness'), replace=True)
    print('verify_docs native exit:', result.returncode)
    print(result.stdout.decode('utf-8', errors='replace')[-5000:])
    print(result.stderr.decode('utf-8', errors='replace')[-1000:])
    sys.exit(result.returncode)
elif mode == 'freeze':
    assert load('verify-docs-execution.json')['outcome'] == 'PASS'
    for r in load('checkpoint-entry-owned-pins.json')['artifacts']:
        assert pin(ROOT / r['path']) == r
    current = preservation()
    assert current == load('final-preservation.json')
    external = current['production'] + current['protected'] + [pin(ROOT / INDEX)]
    with zipfile.ZipFile(LEAF / 'final-external-payloads.zip', 'x', compression=zipfile.ZIP_DEFLATED) as archive:
        for row in external:
            archive.write(ROOT / row['path'], row['path'])
    with zipfile.ZipFile(LEAF / 'final-external-payloads.zip') as archive:
        assert archive.namelist() == [r['path'] for r in external]
        for row in external:
            raw = archive.read(row['path'])
            assert len(raw) == row['bytes'] and sha(raw) == row['sha256']
    save('freeze-verification.json', dict(status='PASS', inherited_count=current['inherited_count'], unchanged_count=current['unchanged_count'], changed=current['changed'], added=[], missing=[],
         head_index_shared_indexes_staged_unchanged=True, actual_unstaged_equals_baseline=current['actual_unstaged_equals_baseline'], actual_unstaged_equals_after_native=current['actual_unstaged_equals_after_native'],
         all_preexisting_owned_bytes_unchanged=True, external_archive=pin(LEAF / 'final-external-payloads.zip'), external_archive_payloads_verified=True,
         native_tests='162 PASS across 22 selected classes; no reruns during documentation phase', independent_review='PASS; original mailbox bytes UNAVAILABLE; TEMP reread NOT_RUN permission denied',
         freeze_rule='Manifest and sidecar excluded to avoid self-reference. No owned writes after freeze; raw manifest, sidecar and every owned/external record verified read-only.'), replace=True)
    owned = [pin(p) for p in sorted(LEAF.rglob('*')) if p.is_file() and p.name not in ['manifest.json', 'manifest.sha256']]
    save('manifest.json', dict(schema_version=1, status='COMPLETE_BOUNDED_COOPERATIVE_CANCELLATION', owned_artifacts=owned, owned_artifact_count=len(owned), current_external_pins=external, external_pin_count=len(external), self_exclusion='manifest.json and manifest.sha256 excluded to avoid self-reference', meaning='Bounded cooperative cancellation repair and software compatibility PASS; scientific/performance/physical limits retained.'))
    manifest_raw = (LEAF / 'manifest.json').read_bytes()
    digest = sha(manifest_raw)
    with (LEAF / 'manifest.sha256').open('x', encoding='utf-8', newline='\n') as out:
        out.write(digest + '  manifest.json\n')
    assert (LEAF / 'manifest.sha256').read_bytes() == (digest + '  manifest.json\n').encode()
    frozen = json.loads(manifest_raw)
    for row in frozen['owned_artifacts'] + frozen['current_external_pins']:
        assert pin(ROOT / row['path']) == row
    assert len(frozen['owned_artifacts']) == frozen['owned_artifact_count']
    assert len(frozen['current_external_pins']) == frozen['external_pin_count'] == 10
    assert {p.relative_to(ROOT).as_posix() for p in LEAF.rglob('*') if p.is_file()} == {r['path'] for r in owned} | {REL + 'manifest.json', REL + 'manifest.sha256'}
    print(json.dumps(dict(status='PASS', manifest_sha256=digest, owned=len(owned), external=len(external), inherited=current['inherited_count'], unchanged=current['unchanged_count'], actual_unstaged_equals_baseline=current['actual_unstaged_equals_baseline'], actual_unstaged_equals_after_native=current['actual_unstaged_equals_after_native'])))
else:
    raise ValueError(mode)
