from pathlib import Path
import hashlib,json,difflib,re
root=Path(__file__).resolve().parents[4];ref=root/'docs/audits/math/reference'
sha=lambda b:hashlib.sha256(b).hexdigest().upper()
def create(n,b):
    with (ref/n).open('xb') as f:f.write(b)
texts={
'docs/audits/math/report.md': '''
## T17 and T04 physical direction glyph checkpoint, 2026-10-10

High preparation PASS [F194F882 packet](reference/t17-preparation-review-packet.json) and high source/test PASS [5C9A1F35 packet](reference/t17-final-source-review-packet.json), SHA `5C9A1F350529A6BE5DC74085BE964D876DF6425D7D3186301E35FC0C2C8C8F17` (93 pins), close only the physical-icon RTL subset. Three component files now use non-AutoMirrored Filled LEFT/RIGHT arrows and RotateRight: TurretDialTile, the compact TargetGroupStatsCard wind glyph and TargetCanvasActionSidebar's photo rotation. The explicit CCW scaleX=-1 remains; navigation Undo, up/down, NONE, callbacks, layout, numerical formulas, public interfaces, schema and resources are unchanged. Exact inverse-byte proofs preserve the inherited dirty card and all bytes outside the owned substitutions. Two tag-only capture seams were separately high-reviewed before baseline and are not a direction repair.

Actual adequate desktop baseline has 12 tests / 7 assertion failures / zero errors at UTC 2026-10-10 18:59:58.213Z. These are seven rendering cases across three files, not seven independent numerical defects: full and compact LEFT/RIGHT, physical CW/CCW guidance and photo CW. Every case first passes the fixed LTR reference, measured dimensions and asymmetric-reference controls before its RTL mismatch. Five controls already pass: up/down, NONE confirmation, mirrored navigation Undo/back and absent-bitmap sidebar. Full tile taps confirm the displayed +/-7 prescription; they do not adjust clicks. Both confirmation callback counts and actual sidebar callback rotations 90/180 already pass baseline.

The same assertions/oracles/literals become native 12 / 12 at 19:06:57.126Z. Only the predeclared CREATE_NEW PNG filename prefix differs between RED/GREEN, with exact inverse proof and original captures retained. Existing RotateTargetImageUseCaseTest 3 / 3 at 19:08:07.560Z and ImageTransformUtilTest 4 / 4 at 19:08:57.765Z retain normalized rotation and the existing zero-canvas angle-only policy: 19 PASS total, native helper exits 0 / 0 / 0. Actual compiler doFirst false counts are 22 + 3 + 3; selected task metadata alone is not execution proof. App Koin compileSafety true-to-false is invocation-only and DI correctness remains NOT_RUN.

Earlier mdpi runs each show 12 / 7 but are fixture-limited history, not seven certified product REDs. The first captures after bounce clicks; capture2 moves capture before callbacks and adds exact Undo mirror/21 PNG diagnostics. Compact reference has six qualifying pixels below frozen minimum eight; full reference omits production tonal/background composition, so up/down/LTR controls fail. The 11px spin reference differs from its mirror by exactly two mask pixels, a false-negative under the fixed tolerance. The third/final bounded fixture hypothesis predeclares xhdpi density 2, source-token backdrops, unchanged thresholds and independent asymmetry greater than two; its controls pass. No thresholds, dp, prescriptions or callbacks were tuned to observed product output.

This is software presentation coverage under controlled desktop composition, not physical calibration or a full app-language/device test. Static icon selection is source-inspected; UI timing/allocation, physical touch/rendering and hardware behavior are NOT_RUN. T17 numeric quantization/tie/nonfinite policy and T16 integration, T04 zero-canvas/reinitialization policy, remaining cases and final current-source reconciliation remain open. U04 final documentation `815732DA...D7A25E` has high PASS, superseding prior pending prose chronologically without rewriting snapshots. Original 102/current and initial audit history remain intact; the whole audit is not complete. This append-only documentation checkpoint awaits its separate high gate.
''',
'docs/audits/math/evidence.md': '''
## T17 and T04 physical RTL rendering evidence, 2026-10-10

[Predeclared final protocol](reference/t17-native-capture3-pretest-review-packet.json) uses SDK34 desktop NATIVE, xhdpi/Compose density 2 and explicit LTR/RTL composition. Independent fixed Filled glyphs render under forced LTR; production source tokens supply the backdrop, not sampled RGB. Full reference uses surfaceContainerHigh/2dp then centered 28dp red-alpha-.18 circle, badge the same outer surface plus surfaceContainerHighest-alpha-.5, compact surfaceContainerHigh/0dp plus secondary-alpha-.12, and sidebar the unchanged 48/24dp black control. Actual captures assert 36/22/24/96px. Red mask thresholds >.65 / green and blue <.25, minimum eight pixels and maximum two disagreements stay fixed. Asymmetric reference versus its horizontal mirror must differ by more than two before any product comparison; mirrors use actual capture width.

The [cached primary source proof](reference/t17-cached-icon-primary-proof.json) pins Material icons 1.7.8 source jars and extracted members, with no new download claim. AutoMirrored RotateRight sets autoMirror=true; Filled omits it and materialIcon's default false reaches ImageVector.Builder. Both materialPath spans are byte-identical. The official [ImageVector API](https://developer.android.com/reference/kotlin/androidx/compose/ui/graphics/vector/ImageVector), accessed 2026-10-10, describes autoMirror as RTL mirroring. This supports ambient-layout interpretation, not physical turret calibration.

[Preparation](reference/t17-preparation-review-packet.json) retains all three stages. Initial and capture-before-click mdpi 12 / 7 results contain independent control/precondition failures and the spin false-negative; capture2 has 21 PNGs. Final baseline at 18:59:58.213Z has adequate 12 / 7 genuine RTL rendering assertions and five already-PASS controls. Independent reviewer masks corroborate LTR exact zero mismatches and RTL full LEFT/RIGHT 128/160, compact LEFT/RIGHT 46/66, CW/CCW 34/34 and photo 162. The final adequate baseline has 29 CREATE_NEW PNGs. Confirmation and photo 90/180 callback assertions execute before saved-mask comparisons and already pass baseline.

[Final source packet](reference/t17-final-source-review-packet.json) pins fresh native 12, unchanged rotation 3 and image-transform 4 PASS, each XML immediately archived before another class. Final native has 29 new captures; baseline captures remain at their original paths. Fixture bytes change only the predeclared output filename prefix, with inverse proof, not oracle/assertion changes. Three whole-source inverses recover tagged baselines; the earlier tag seam inverses recover source0, including user changes. All-stream helper excerpts/native exits and 22 + 3 + 3 actual incremental=false doFirst records are distinct from full Gradle stdout and from DI validation. Compile-safety bypass does not certify production DI. Source cost is static icon selection, with UI runtime/allocation and physical-device rendering/touch NOT_RUN; no emulator is used. Numerical ties/nonfinite inputs, zero-canvas/reinit, calibration and whole-audit closure are not established.
''',
'docs/audits/math/inventory.md': '''
## T17 and T04 current physical icon attachments, 2026-10-10

The existing T17/T04 presentation attachment now includes `feature/target/impl/.../components/TurretDialTile.kt`, `TargetGroupStatsCard.kt:CompactMiniHudRow` and `components/canvas/TargetCanvasActionSidebar.kt`. Inputs are represented signed click prescriptions/direction labels, CW/CCW guidance and ambient LayoutDirection; output is a physical glyph and existing confirmation/photo callback. No new numerical kernel or case ID is introduced. Current 102 cases, original 99 rows and prior O05/W21/W22 history remain unchanged.

[Bounded checkpoint](report.md#t17-and-t04-physical-direction-glyph-checkpoint-2026-10-10) records Filled arrows/rotation for physical directions, explicit CCW flip and retained AutoMirrored navigation Undo. New actual TargetPhysicalDirectionRtlTest has 12 methods: adequate 12 / 7 RED -> 12 GREEN plus existing RotateTargetImageUseCaseTest 3/ImageTransformUtilTest 4 PASS. Seven rendering cases span three files; five controls and confirmation/photo callbacks already pass baseline. Tag-only metadata is separately reviewed, and only PNG output-prefix bytes differ between final RED/GREEN fixtures.

Original T17 numerical/T16 integration findings and tie/nonfinite policies are not closed by icon coverage; T04 normalized rotation and zero-canvas/reinit policies are not changed. Full/compact public component tests do not establish entire screen/device/input/language integration. Static selection is source-inspected, not measured frame latency/allocation; device evidence, remaining cases and current-source final reconciliation stay open.
''',
'docs/audit-remediation.md': '''
## T17 and T04 bounded physical RTL controls, 2026-10-10

[Checkpoint](audits/math/report.md#t17-and-t04-physical-direction-glyph-checkpoint-2026-10-10) has high source/test PASS at `5C9A1F35...C8C8F17`: adequate desktop 12 / 7 RED -> 12 GREEN, plus unchanged rotation 3/coordinate 4 PASS. Only physical Filled arrow/RotateRight imports and references change in three components; explicit CCW and navigation Undo behavior remain. Callback/display arithmetic is preserved. Earlier mdpi fixture limitations/false-negative and the tag-only seam are retained as distinct history, not extra product defects.

U04 final documentation `815732DA...D7A25E` has high PASS; old frozen pending fields/prefixes remain. Original 102 audit history and wider work are preserved. Deferred device TODO: real RTL target controls, pointer hit geometry and photo interaction need device evidence because explicit desktop composition and semantic callbacks do not exercise hardware input or full app-language integration; no emulator is used. T17 numeric ties/nonfinite/T16 integration, T04 zero-canvas/reinit, timing/allocation, DI validation and final current-source reconciliation remain open or NOT_RUN. This documentation closure awaits its own high review.
''',
'docs/features/target-analysis.md': '''
## Physical target controls and RTL, 2026-10-10

[T17/T04 checkpoint](../audits/math/report.md#t17-and-t04-physical-direction-glyph-checkpoint-2026-10-10) records the bounded physical-glyph repair. Full turret LEFT/RIGHT prescriptions, compact wind arrows, CW/CCW turret guidance and photo clockwise rotation use Filled icons independent of ambient RTL. CCW still explicitly flips RotateRight; navigation Undo remains AutoMirrored. Up/down, confirmation state/callbacks, image coordinates, layout and all existing numerical calculations are preserved. The +/-7 fixtures are displayed prescriptions; tapping a turret confirms rather than adjusting a signed count.

Actual controlled SDK34 desktop native 12 regressions and existing rotation 3/normalized transform 4 tests pass. This includes baseline-PASS confirmation callbacks and photo callback 90/180 with positive canvas bounds; it does not repair or redefine zero-canvas rotation/reinitialization. Only output capture prefixes differ between adequate RED/GREEN assertions. No resources, public API, schema, quantization or calibration math change occurs. Physical device/touch/full-language integration and UI timing/allocation remain NOT_RUN; broader APP-01/APP-08 and numerical audit policies remain open.
''',
'docs/architecture/implementation-status.md': '''
## APP-01 physical target direction presentation, 2026-10-10

[T17/T04 checkpoint](../audits/math/report.md#t17-and-t04-physical-direction-glyph-checkpoint-2026-10-10) has high bounded source/test PASS. Physical LEFT/RIGHT and CW/CCW glyphs in full/compact target correction and photo sidebar no longer follow ambient RTL mirroring. Navigation Undo still mirrors; explicit CCW flip, up/down, zero/NONE, callbacks, layout and numerical state are unchanged. Adequate seven RTL rendering failures across three files become native 12 PASS, with existing rotation 3/coordinate 4 PASS. Five controls and confirm/photo callback assertions already pass baseline; earlier mdpi backdrop/minimum-pixel/false-negative limitations are qualified separately.

This closes the presentation subset only. T17 quantization/ties/nonfinite/T16 integration, T04 zero-canvas/reinit and wider APP-01/APP-08 work remain. Controlled desktop composition does not certify device touch/full-screen language integration or physical correction accuracy. Static icon choice is source-inspected; UI runtime/allocation, device evidence and DI correctness under the temporary compiler-safety bypass are NOT_RUN. U04 final docs have high PASS, superseding pending prose chronologically while retaining frozen snapshots and 102-case history. Final current-source reconciliation and the entire audit remain unfinished; this documentation stage requires separate high review.
'''
}
records=[]
for path,text in texts.items():
    old=(root/path).read_bytes();leaf=Path(path).name.replace('.md','')
    create(f't17-doc-before-{leaf}.md.txt',old)
    suffix=('\n\n'+text.strip()+'\n').encode('utf-8');new=old+suffix
    (root/path).write_bytes(new)
    assert new.startswith(old)
    create(f't17-doc-{leaf}.diff',''.join(difflib.unified_diff(old.decode('utf-8').splitlines(True),new.decode('utf-8').splitlines(True),fromfile=path+' before',tofile=path+' appended')).encode('utf-8'))
    records.append(dict(path=path,before_sha=sha(old),after_sha=sha(new),prefix_bytes=len(old),prefix_exact=True,before=f't17-doc-before-{leaf}.md.txt',diff=f't17-doc-{leaf}.diff'))
create('t17-documentation-append-proof.json',(json.dumps(dict(records=records,current_case_count=102,initial_audit_history='All prior bytes preserved; no new ID row or matrix edit'),indent=2)+'\n').encode('utf-8'))
print(json.dumps(records))
