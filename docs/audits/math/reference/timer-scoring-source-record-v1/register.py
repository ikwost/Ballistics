"""Register explicit reviewer decisions; preserve all chronological prefixes."""
from pathlib import Path
import hashlib,json,re
D=Path('docs/audits/math/reference/timer-scoring-source-record-v1')
def sha(b):return hashlib.sha256(b).hexdigest()
b=json.loads((D/'baseline.json').read_bytes())
pp=D/'parent-transcribed-whole-file-attestation.json';proof=json.loads(pp.read_bytes());ph=sha(pp.read_bytes())
p=Path('docs/audits/math/source-scan-routing.json');old=p.read_bytes();assert old==(D/'before-00-source-scan-routing.json.snapshot').read_bytes()
routing=json.loads(old);rows={r['path']:r for r in proof['rows']};n=0
for r in routing['routes']:
    if r['path'] not in rows:continue
    s=rows[r['path']];n+=1
    for k in ['ids','anchors','role','reason','reviewer_role']:r[k]=s[k]
    r['reviewed_source_sha256']=s['source_sha256'];r['decision']='reviewed-mapping' if s['ids'] else 'reviewed-exclusion'
    r['review_qualification']='Completed HIGH whole-file source routing only; H01 share existing OPEN limitation, A06 modular-subtraction withdrawal, A04 STOPPED3 and all independent scientific/runtime/performance/device limits retained. No repair or release approval.'
    r['evidence'].append(pp.as_posix())
    r['mapping_review' if s['ids'] else 'whole_file_review']=dict(reference=pp.as_posix(),sha256=ph,provenance=proof['provenance'],whole_file_branches_reviewed=True)
assert n==40
p.write_bytes((json.dumps(routing,indent=2,sort_keys=True,ensure_ascii=False)+'\n').encode('utf-8'))
texts={
'docs/audits/math/inventory.md':'''

## Timer and scoring whole-file source registration, 2026-10-13

The [completed HIGH source proof](reference/timer-scoring-source-record-v1/parent-transcribed-whole-file-attestation.json) records40 files/6746 lines,37 mathematical mappings(18 implementation/19 caller),3 explicit cosmetic exclusions and207 base+37 added=244 literal anchors, no removals/replacements. The13 existing IDs A01-A08,H01-H04,U19 retain their [exact prior inventory rows](reference/timer-scoring-source-record-v1/existing-case-authority.json) and [full initial-status qualifications](reference/timer-scoring-source-record-v1/case-initial-reviews.json). Inventory109 is unchanged; W24 remains recorded, U24 remains reserved/unregistered. Source routing APPROVE does not establish numerical, scientific, hardware or release PASS.

The [five complete retained leads](reference/timer-scoring-source-record-v1/open-source-leads.json) corroborate existing H01/U19 Int share overflow independently of the repaired Long model, withdraw unsupported A06 immediate-skip overflow as NOT_DEFECT_MODULAR_SUBTRACTION, and retain asynchronous draft ordering, H04/APP-16 re-entry and A04 active timing bias as separate existing limits. Runtime/regressions NOT_RUN; no new case or repair.
''',
'docs/audits/math/report.md':'''

## Timer and scoring completed source review registration, 2026-10-13

The MEDIUM sole recorder registers completed fresh HIGH whole-file review of shottimer/api1+impl28 and hitfactor/api1+impl10. The [exact canonical proof](reference/timer-scoring-source-record-v1/parent-transcribed-whole-file-attestation.json) joins16 lossless direct TIMER_SCORING_HIGH_HANDOFF_V1 messages with frozen cohort SHA E4D6EDD0138DDCA10C78FE23EF95223F6E6395EC9DE1E7CBD160AA09CE9712E2. All40 rows explicitly retain path/hash, IDs, composite reviewer role, normalized role, reason, APPROVE decision, full-file flag and exact add/remove/replace deltas. Corrected FINAL row3,row6 and A06 supersede the unsupported earlier immediate-skip claim. Recorder checks current source hashes/literals, not a fresh scientific audit:40 files/6746 lines,37 mappings(18 implementation/19 caller),3 cosmetic exclusions,207+37=244 anchors, zero removals/replacements,13 existingIDs/no new case. The other403 routes remain exact; inventory109/W24/U24 reservation remain unchanged.

### Retained accounting and transport chronology

The absent guessed auxiliary ShotTimerRepositoryImpl.kt was resolved by rg to OfflineFirstShotTimerRepository.kt and read; an absent guessed path is not a product defect. The original all-row command exceeded Windows command length, failed BEFORE process creation(Windows206), and ran no code, gate, test or mutation. A short metadata index/IDs/added-anchor command subsequently checked all40 records PASS. Final source arithmetic cross-check withdrew A06 immediate-skip overflow without execution/code change. There was no mutation/approval/account failure. On the same completed-task transport follow-up, functions.store had been lost; the auditor recovered reviewed literals from retained conversation and mechanically reread only the exact frozen bases. A broad truncated frozen-module inspection was replaced with four bounded exact-base batches. Full chronology/protections/release are lossless in transport-part16, pinned by the proof. Recorder preparation output-limit and absent guessed pattern reads are tooling observations, not mathematical FAIL.

### Existing H01 share boundary independently corroborated

The [full H01/U19 lead](reference/timer-scoring-source-record-v1/open-source-leads.json) pins generateHitFactorShareText as an independent Int implementation: A*5, Major/Minor C*4/3,D*2/1 and separate miss/no-shoot/procedural*10. Fresh initialize(time2s,count429496730) can reach sharing with A points mathematically2147483650, model public points/max cap2147483647 and uncapped HF1073741825.0, while the share A Int product prints-2147483646 by source. This is PINNED_EXISTING_OPEN_LIMITATION/P2 presentation, already excluded from H01's2026-10-05 bounded display/clipboard PASS; it does not invalidate the protected Long model repair or create a new case.

Independent category thresholds: A5=429496730; MajorC4=536870912 wraps-2147483648; MinorC3=715827883 wraps-2147483647; MajorD2=1073741824 wraps-2147483648; MinorD1 cannot overflow for nonnegative Int; each penalty10=214748365 wraps-2147483646, with a literal minus yielding a double minus. The actual Ready.onShareClick function feeds EXTRA_TEXT/ACTION_SEND chooser; timer/history route counts can supply the input. Existing saturation tests never call share. Proposed HitFactorShareTextBoundaryTest must exercise actual initialized score and actual share, Major+Minor thresholds-1/threshold and nominal controls, against an independent Long reference or explicitly approved cap, including penalty signs. Mirroring the Int product is not a valid oracle. App/runtime/device/share regression NOT_RUN; no repair.

### A06 overflow withdrawal and separate lifecycle policies

The [authoritative FINAL A06 analysis](reference/timer-scoring-source-record-v1/open-source-leads.json) classifies direct/public/binder/ACTION_START_STAGE delay=Long.MAX_VALUE as NOT_DEFECT_MODULAR_SUBTRACTION. Although start+delay may wrap, wrapped end-now subtraction recovers delay-elapsed for nonnegative elapsed up to delay; initial remaining is positive. No immediate-skip defect is established; the prior claim is withdrawn. This does not certify extreme-delay support or close delay/target-count/strict>180000ms inactivity/Steel>=30000ms policies. Normal UI delay0..4000ms,400ms blanking, monotonic par subtraction and finite/nonnegative sensitivity/lockout/par entry guards remain unchanged.

Service IO saveDraft and ViewModel saveDraft/clearDraft ownership can interleave; bounded captured payload tests do not prove Room/lifecycle order. Stop/reset/restart/capture callback stale-epoch handling remains OPEN, with no reproduced stale DB. H04 first-initialize Ready guard retains prior data if a new route reuses the ViewModel; APP-11/16 route-ID/re-entry lifetimes remain separate OPEN. No concurrency/OS-delivery runtime evidence is inferred.

### Preserved science, active defects and prior bounded repairs

[All13 case initial reviews](reference/timer-scoring-source-record-v1/case-initial-reviews.json) separately retain formula, units, callers, bounds, assumptions, dependencies, named historical tests, source correctness, science and performance. Auxiliary model/domain/repository/entity/DAO/serializer/navigation boundaries were read only as necessary subsets; the40-file proof does not attest those entire files. Shared split/scoring ownership is mapped once while independent waveform, report/format, cadence, threshold display, share product, rounding and tactical branches remain distinct.

A04 active crossing-chunk/dry-index0 timing defects remain KNOWN_FAIL/STOPPED3; its prototype stays inactive. No fourth gate/history hypothesis or full ShotDetectorTest execution. A01 BOOTTIME/frame epoch/startup/backlog/discontinuity/device accuracy, A02 fixed-alpha sample-rate comments, A03 live/dry/environment classification, A05 nonpreset Int-duration overflow/cancellation/playback and A06 audible beep baseline remain UNVERIFIED/OPEN. SensitivityDialog RMS threshold indication is distinct from CFAR/TKEO decision. A07 bounded shared draft aggregation remains protected; first draw is not intershot time, stored aggregate migration/malformed precision and timing remain separate.

A08 closed packet A1C21A64B2FE71EA7259EE204B627F52B03273E4A55B9B5E3997C5D8FACD247E and original84+stable30 historical PASS remain byte-protected. Exact seconds[0.001,MAX/1000] compare precedes movePointRight(3); DOWN/exactLong and invalid callback reparse remain. Earlier pending-doc chronology is not overwritten. Arbitrary-precision parsing/compare cost is not certified linear; measured performance/OOM and IME/device parity NOT_RUN. Fixed grace<=300ms versus overtime>300ms is separate from strict par display and official applicability.

H02 tiny positive direct-domain Infinity and nonfinite/near-zero policy remain OPEN despite bounded finite UI guards; H03 hypothetical recovery/break-even is not complete stage adjudication or empirical recommendation. U19 rounded display/chips versus exact editor, grain labels and physical resource/localization coverage remain separate REVIEW. W18 monotonic moving-target stopwatch differs from acoustic timing and W24 independent90s delayed ticks; W11 IME STOPPED3 and W20 inverse-native STOPPED3 remain no-retry. Per-shot CopyOnWrite/snapshot totalO(n^2), buffer/drop/cancellation timing, arbitrary precision, allocation/load, device/notification/foreground and science/field calibration are NOT_RUN/UNVERIFIED. No app source/test/config/schema/tool repair,benchmark,emulator,ADB,ARTEMIS,install,reset,clean or commit.

[Recording packet](reference/timer-scoring-source-record-v1/review-packet.json) pins actual docs/OKF gates, exact protected-state preservation and an archived coherent scan pair. It is pending fresh independent HIGH registration review; source routing approval is not release/scientific approval.
''',
'docs/audits/math/evidence.md':'''

## Timer and scoring registration evidence, 2026-10-13

The [exact proof](reference/timer-scoring-source-record-v1/parent-transcribed-whole-file-attestation.json) pins16 lossless direct completed-HIGH literal parts, all40 explicit frozen bases/overrides and FINAL row3,row6/A06 corrections. [Mechanical validation](reference/timer-scoring-source-record-v1/registration-mechanical-validation.json) independently checks40 hashes/6746 lines/244 literal anchors,37 mappings(18 implementation/19 caller),3 exclusions and13 existing IDs. Inventory109 remains; no new case/U24 registration. [Full13 case statuses](reference/timer-scoring-source-record-v1/case-initial-reviews.json) preserve independent algebra/science/performance/history boundaries.

[Five exact leads](reference/timer-scoring-source-record-v1/open-source-leads.json) retain reachable H01 share Int thresholds/signs and a meaningful actual-share independent-Long proposed regression, A06 NOT_DEFECT_MODULAR_SUBTRACTION withdrawal, OPEN draft ownership/order, H04 APP-16 re-entry and A04 KNOWN_FAIL/STOPPED3. No executed RED/regression or repair is claimed. Original Windows206 validation failure was before process creation; short metadata checks then PASS. Transport lost-store/conversation recovery, frozen metadata truncation and bounded recovery remain disclosed in the full final accounting. Old named PASS/tests are historical, not recertified.

[Baseline](reference/timer-scoring-source-record-v1/baseline.json) and [preappend input archives](reference/timer-scoring-source-record-v1/preappend-input-pins.json) pin inherited dirty state and all prior coherent scan input bytes, including old proof packets. [Preservation](reference/timer-scoring-source-record-v1/preservation.json), [native gates](reference/timer-scoring-source-record-v1/gate-outcomes.json) and [recording packet](reference/timer-scoring-source-record-v1/review-packet.json) separate exact untouched source/test/config/tool/history/Git state and403 routes from chronological appends and new current outputs. Archived scan pair is independently pinned; all leaves precede final live publication/check. Optimistic one-writer checks do not protect against arbitrary concurrent mutation. All runtime/app tests/device/UI/DI/hardware/science/performance measurements NOT_RUN.
''',
'docs/features/shot-timer.md':'''

## Completed source reconciliation qualifications, 2026-10-13

The [completed timer/scoring source registration](../audits/math/report.md#timer-and-scoring-completed-source-review-registration-2026-10-13) attests routing of40 entire timer/scoring files; its [full case reviews](../audits/math/reference/timer-scoring-source-record-v1/case-initial-reviews.json) preserve acoustic/calibration/runtime limitations. A04 active crossing-chunk and dry-index0 bias remains KNOWN_FAIL/STOPPED3 with prototype inactive and no retry. RMS sensitivity display is separate from detector CFAR/TKEO classification. Protected A07 shared draft aggregation and A08 exact seconds precheck/original84+stable30 history remain; no fresh numerical/device recertification.

The [A06 final source analysis](../audits/math/reference/timer-scoring-source-record-v1/open-source-leads.json) withdraws an unsupported extreme-delay immediate-skip claim: wrapped deadline addition/subtraction recovers delay-elapsed while elapsed is in range, so NOT_DEFECT_MODULAR_SUBTRACTION. Extreme-delay support, target/inactivity/Steel clock policies, audible-reference timing, stale async service/ViewModel draft ownership and foreground/notification/device behavior remain separate OPEN/NOT_RUN. Historical pending-doc chronology is retained. No source repair or stage-policy change.
''',
'docs/features/hit-factor.md':'''

## Independent share arithmetic and handoff limits, 2026-10-13

The [completed source registration](../audits/math/report.md#timer-and-scoring-completed-source-review-registration-2026-10-13) concretely corroborates the existing H01/U19 display/clipboard limitation. Actual generateHitFactorShareText independently repeats Int category/penalty products while the repaired model uses Long. A reachable count429496730 at2s yields mathematical A points2147483650 and uncapped HF1073741825.0, but share A*5 wraps-2147483646 by source. Separate Major/Minor categories and penalties have their own pinned thresholds; this is an existing OPEN presentation limit, not a new case or executed failure.

The [full lead/regression specification](../audits/math/reference/timer-scoring-source-record-v1/open-source-leads.json) requires actual share output for threshold-1/threshold in both power factors against independent Long references or an explicitly declared cap, including penalty signs. No share regression/runtime/device test ran. Protected Long arithmetic/saturated counters and bounded time guards remain. First-initialize Ready returns retain prior values under a reused ViewModel; APP-11/16 ID/re-entry ownership, H02 direct-domain nonfinite/near-zero policy and complete match-rule applicability remain separate OPEN. Source routing is not scientific/release approval.
''',
'docs/audit-remediation.md':'''

## Timer and scoring source registration with existing limits, 2026-10-13

[Completed exact40-file HIGH routing proof](audits/math/reference/timer-scoring-source-record-v1/parent-transcribed-whole-file-attestation.json) records37 mappings(18 implementation/19 caller),3 exclusions,244 literal anchors and13 existing IDs; inventory109/W24 remain and U24 reserved. No new audit case or app repair.

[Five complete leads](audits/math/reference/timer-scoring-source-record-v1/open-source-leads.json) retain H01/U19 independent share Int products/sign overflow as PINNED_EXISTING_OPEN_LIMITATION after the protected Long repair. Actual-share Major/Minor/category/penalty threshold regressions with independent Long references are proposed, NOT_RUN. A06 immediate-skip overflow is WITHDRAWN/NOT_DEFECT_MODULAR_SUBTRACTION; extreme-delay/target/inactivity/Steel policies remain OPEN. Async draft ownership/stale publication and H04 APP-16 re-entry remain existing OPEN, without reproduced race/device failure. A04 active timing defects remain KNOWN_FAIL/STOPPED3/inactive prototype; full detector class/fourth hypothesis prohibited.

A08 original84+stable30/closed A1C21 packet/exact precheck remain protected with no new recertification. Acoustic calibration, physical rules, arbitrary-precision/runtime/allocation/device/notification/foreground/IME remain separate NOT_RUN/UNVERIFIED. Windows206 failed before process creation then short metadata validation passed; transport lost-store recovery is disclosed, not silently erased. [Recording packet](audits/math/reference/timer-scoring-source-record-v1/review-packet.json) pins actual docs gates/preservation and awaits fresh HIGH registration review.
'''}
for p,t in texts.items():
    q=Path(p);old=q.read_bytes();assert sha(old)==b['files'][p];q.write_bytes(old+t.encode('utf-8'))
assert len(re.findall(rb'(?m)^\| [A-Z]\d\d \|',Path('docs/audits/math/inventory.md').read_bytes()))==109
print('40 routes registered;403 exact others; six chronological document appends;109 IDs unchanged')
