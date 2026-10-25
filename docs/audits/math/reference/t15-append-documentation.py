from pathlib import Path
import hashlib, json, difflib, subprocess

root = Path(__file__).resolve().parents[4]
ref = root / 'docs/audits/math/reference'
sha = lambda b: hashlib.sha256(b).hexdigest().upper()
def create(name, data):
    with (ref / name).open('xb') as f:
        f.write(data)

texts = {
'docs/audits/math/report.md': '''
## T15 physical grid spacing checkpoint, 2026-10-11

High [preparation](reference/t15-preparation-review-packet.json) SHA `A11B197EE84AF2B62E2186E8ACD3F5359BA6568518A75B0FCD18F55874A513F7` and [source review](reference/t15-final-source-review-packet.json) SHA `BBCB4DD4CF2EB1AF6FE76EF9D8C45604F0DA9069EF957204E64CD41F7F190957` (90 pins) approve the bounded physical-grid repair. The original T15 finding row remains. The actual drawer requires a bitmap, positive finite canvas dimensions/reference length, finite reference points and a finite positive projected separation/spacing. It retains the existing Float projection, Double hypot then Float distance, division and modulo ordering. Each visible grid period remains one selected cm or inch; the artificial 10-local-pixel spacing floor and 100-pixel fallback are removed. Spacing times zoom strictly below 10 screen pixels suppresses drawing; exact equality remains visible. Public signature/default zoom, Overlay caller, strokes, colors, every-fifth major pattern, loops and bitmap ownership are unchanged.

Configured SDK 34 desktop NATIVE baseline at UTC 2026-10-11 05:45:53.932Z is 15 tests / 11 assertion failures / 0 errors, exit 1 and 22 actual compiler doFirst incremental=false records. All density 1 and 400 x 400 viewport preparations execute. Nine cases first fail absence assertions, and two first fail line assertions (exact equality and centimeter period). These eleven cases exercise one physical-grid capability; later line/gap probes are GREEN-only coverage. Four controls already pass: disabled grid, nonfinite reference, ordinary 20-local-pixel period and inch 20.32-local-pixel period.

Stored .15/.2 inputs with reference length 10 yield staged Float spacing below 2 local pixels and 9.99999809 screen pixels at zoom 5, so that near-threshold case stays hidden. A separate binary-exact .25/.75 reference with length 100 yields exactly 2 local/10 screen pixels and stays visible. The cm 8 versus inch 20.32 local periods are proportional by 2.54 for corresponding calibration lengths; one selected cm and one selected inch are different periods. The pre-output row 207-to-213 fixture correction is retained as an unexecuted analytical refinement, not native RED or post-failure oracle tuning.

Unchanged assertions/inputs pass native 15 at 05:49:46.238Z; coordinate compatibility 4 at 05:50:04.972Z and zoom-metrics 8 at 05:50:14.721Z bring the total to 27 PASS. All three native exits are 0; actual compiler doFirst incremental=false records are 22/10/10, total 42. The [whole-file inverse proof](reference/t15-owned-repair-proof.json) recovers source and the fixture exactly, reversing only the predeclared capture prefix in the latter. All 15 captures per stage remain frozen.

Source setup is O(1); line drawing remains O(width/spacing + height/spacing). At 400 x 400 and zoom 5, exact 2-local-pixel spacing permits 201 lines per axis, each shadow plus color, or 804 draw calls versus 164 with the old 10-local-pixel floor. The increased count is not a timing, allocation or device guarantee. Actual scaled direct-drawer desktop evidence does not certify full Overlay input/lifecycle, arbitrary-pixel identity, physical calibration accuracy or DI correctness. Existing instrumentation, timing/allocation and physical-device grid/zoom parity are NOT_RUN; device checks remain TODO after remaining software work because no emulator/device ran.

T03 documentation [3D8FDA95](reference/t03-documentation-review-packet.json) now has final high PASS while earlier pending-at-freeze history remains. Current 102 cases/original 99 and all initial matrices remain unchanged. Wider T15 caliber-floor/unused-radius and calibration-invalid policies, broader APP-01/APP-08 and final current-source reconciliation remain open. This documentation freeze requires its separate high review.
''',
'docs/audits/math/evidence.md': '''
## T15 physical grid evidence, 2026-10-11

[Preparation](reference/t15-preparation-review-packet.json) freezes actual [RED XML](reference/t15-native-red.xml): 15/11/0 at 05:45:53.932Z, native exit 1, 22 actual compiler false records and 15 captures. Nine first absence failures and two first line failures reproduce one physical-grid capability; four controls already pass. Later line/gap probes are GREEN-only. The pre-output row 207-to-213 correction is an explicitly preserved analytical refinement before execution.

[GREEN XML](reference/t15-native-green.xml) passes 15 at 05:49:46.238Z; [coordinate XML](reference/t15-coordinate-compat.xml) passes 4 and [metrics XML](reference/t15-metrics-compat.xml) passes 8, total 27. Exits are 0/0/0 and actual doFirst incremental=false counts 22/10/10, distinct from selected-only records. [Source freeze](reference/t15-final-source-review-packet.json) pins 90 unchanged files and captures; [inverse proof](reference/t15-owned-repair-proof.json) recovers the entire source and capture-prefix-only fixture exactly.

Float-stage arithmetic matters: stored .15/.2 with length 10 produces 9.99999809 screen pixels at zoom 5, hidden by the strict below-10 rule. Binary-exact .25/.75 with length 100 produces 2 local/10 screen pixels, visible. An ideal Fraction calculation is not the staged Float result. Corresponding cm/inch calibration lengths give periods 8/20.32 local pixels, proportional by 2.54 rather than equal selected-unit periods. The actual Float projection/hypot conversion/division/modulo are preserved.

The unchanged line loops do O(width/spacing + height/spacing) work after O(1) calibration setup. Exact 2-local-pixel spacing on 400 x 400 at zoom 5 can issue 804 shadow/color calls versus the old-floor 164; no runtime timings or allocation were measured. Direct scaled drawer samples do not exercise full Overlay gestures/lifecycle or certify physical accuracy, arbitrary raster identity, DI or hardware behavior. Instrumentation/device checks remain NOT_RUN/TODO after software work; no emulator/device ran.
''',
'docs/audits/math/inventory.md': '''
## T15 current physical-grid attachment, 2026-10-11

Existing T15 attaches `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetGridDrawer.kt:drawPhysicalTargetGrid`, still consumed by TargetCanvasOverlay. Normalized references project to local Canvas pixels; distance divided by the selected-unit reference length gives one cm/inch period. Valid bitmap/calibration and finite positive projected spacing are required; spacing times zoom below 10 screen pixels hides the grid, with exact equality visible. No new helper, API or inventory ID is introduced.

Actual desktop native 15/11 first-assertion RED becomes unchanged 15 PASS; coordinate 4/metrics 8 compatibility bring total 27. Eleven rendering cases cover one capability; four controls already pass and later probes are GREEN-only. Source/fixture inverses and 90 source-freeze pins are exact. Constant setup retains O(width/spacing + height/spacing) drawing; 400 x 400 at zoom 5 can issue 804 draw calls versus old-floor 164. Timing/allocation, DI, device/full Overlay lifecycle and physical accuracy remain NOT_RUN. Current 102/original 99 and dated O05/W21/W22 history remain. Wider T15 caliber-floor/unused-radius and calibration policies and final source reconciliation remain open.
''',
'docs/audit-remediation.md': '''
## T15 physical grid spacing checkpoint, 2026-10-11

[T15 checkpoint](audits/math/report.md#t15-physical-grid-spacing-checkpoint-2026-10-11) has bounded high source/test PASS BBCB4DD4 (90 pins). Actual native 15/11 first-assertion RED becomes 15 PASS; coordinate 4/metrics 8 bring total 27, with three exits 0 and 42 actual compiler false records. Nine absence and two line failures cover one capability; four controls already pass, later probes are GREEN-only. Only grid validity/spacing guards change: one selected-unit period, hidden below 10 screen pixels, exact equality visible. Float projection and public/default/caller/draw/ownership contracts are preserved.

Stored-Float near-equality stays below threshold; separate binary-exact equality is visible. Cm 8 and inch 20.32 periods are proportional 2.54, not equal. O(1) setup and inherited line loops can issue 804 calls at 400 x 400/zoom 5 versus old-floor 164; no timing/allocation gain is claimed. T03 docs 3D8FDA95 have final high PASS, retaining history. Current 102 cases/initial matrices remain. Physical-device grid/zoom parity remains TODO after software work; full Overlay lifecycle, DI, accuracy and instrumentation are NOT_RUN. Wider T15 caliber/calibration policies and final reconciliation remain open. This documentation has a separate high gate.
''',
'docs/features/target-analysis.md': '''
## One-unit physical grid and screen visibility, 2026-10-11

The physical target grid uses the projected reference separation divided by the selected-unit reference length, retaining one cm or inch per period. It requires a bitmap, finite positive canvas dimensions/reference length, finite reference points and finite positive projected spacing. Drawing is suppressed when spacing times zoom is strictly below 10 screen pixels; exact equality is visible. The former local 10-pixel spacing floor and 100-pixel fallback are removed. Existing Float projection, public/default zoom, Overlay integration, strokes/colors/every-fifth major pattern, loops and bitmap ownership are preserved.

[T15 evidence](../audits/math/report.md#t15-physical-grid-spacing-checkpoint-2026-10-11) records actual desktop 15/11 first-assertion RED, then unchanged 15 PASS plus coordinate 4/metrics 8. Stored-Float near-equality remains hidden, distinct from binary-exact equality. Corresponding cm/inch calibrations yield 8/20.32 local periods, proportional by 2.54. Drawing count can increase when zoom permits finer local periods; timing/allocation are unmeasured. Physical-device grid/zoom parity is TODO after software tasks, and full Overlay lifecycle, DI and physical calibration accuracy remain unverified; no emulator/device ran in this checkpoint.
''',
'docs/architecture/implementation-status.md': '''
## APP-01 physical-grid visibility and scale, 2026-10-11

[T15 checkpoint](../audits/math/report.md#t15-physical-grid-spacing-checkpoint-2026-10-11) has bounded high source/test PASS BBCB4DD4. The drawer requires valid bitmap/calibration and retains one selected-unit period, suppressing spacing below 10 screen pixels rather than applying a local spacing floor/fallback. Exact equality remains visible; stored-Float near-equality is separately hidden. Actual native 15/11 first-assertion RED becomes unchanged 15 PASS, with coordinate 4/metrics 8 compatibility. Four controls already passed; later probes are GREEN-only. Source and fixture inverses preserve public signature/default zoom, caller, projection, drawing and bitmap ownership.

T03 documentation now has final high PASS, retaining historical freezes. Current 102 cases remain unchanged. O(1) setup retains line loops whose finer permitted spacing can increase 400 x 400/zoom 5 calls from old-floor 164 to 804; runtime/allocation are NOT_RUN. Full Overlay lifecycle, DI, physical accuracy and instrumentation/device grid/zoom parity remain NOT_RUN/TODO after software tasks; no emulator/device ran. Wider T15 caliber-floor/unused-radius/calibration policies, whole APP-01/APP-08 and final reconciliation remain open.
'''}

create('t15-doc-baseline-status.txt', subprocess.run(['git', 'status', '--short'], cwd=root, capture_output=True, check=True).stdout)
create('t15-doc-baseline-diff.patch', subprocess.run(['git', 'diff', '--', *texts], cwd=root, capture_output=True, check=True).stdout)
records = []
for path, text in texts.items():
    before = (root / path).read_bytes()
    leaf = Path(path).stem
    snap = f't15-doc-before-{leaf}.md.snapshot'
    create(snap, before)
    after = before + ('\n\n' + text.strip() + '\n').encode('utf-8')
    (root / path).write_bytes(after)
    diff = f't15-doc-{leaf}.diff'
    create(diff, ''.join(difflib.unified_diff(before.decode('utf-8').splitlines(True), after.decode('utf-8').splitlines(True), fromfile=path+' before', tofile=path+' after')).encode('utf-8'))
    records.append(dict(path=path, before=snap, before_sha=sha(before), before_bytes=len(before), after_sha=sha(after), after_bytes=len(after), prefix_exact=after.startswith(before), diff=diff))
create('t15-documentation-append-proof.json', (json.dumps(dict(records=records), indent=2)+'\n').encode('utf-8'))
print('Append-only documents:', len(records))
