from pathlib import Path
import hashlib, json, difflib
root = Path(__file__).resolve().parents[4]
ref = root / 'docs/audits/math/reference'
sha = lambda b: hashlib.sha256(b).hexdigest().upper()
def create(name, data):
    with (ref / name).open('xb') as f: f.write(data)
texts = {
'docs/audits/math/report.md': '''
## T13 reflected EXIF decode checkpoint, 2026-10-11

High [preparation](reference/t13-preparation-review-packet.json) SHA `86286D635A92788CCF67E2D52B4E8BC345E52D02D4B7F3F0E5021A64D772855A` (44 pins) and [source review](reference/t13-final-source-review-packet.json) SHA `B544FBF45311EDF9618353B6BEEA0E72737A0597A8A004FD76461403A0BD8470` (76 pins) approve the bounded EXIF reflection repair. The initial T13 row remains PASS for valid nonmirrored mapping and mirror UNVERIFIED; this later actual reproduction does not rewrite that original assessment.

Two active BitmapFactory orientation spans now apply horizontal reflection before clockwise EXIF rotation and the existing manual rotation: EXIF 2 uses 0 degrees, 4 uses 180, 5 uses 270 and 7 uses 90. Existing 3/6/8 rotations are preserved. TargetCanvasBitmapDecoder uses this span on SDK 26-27 and in its newer-SDK fallback; PerspectiveWarpUtil always uses BitmapFactory, so its repaired route is not legacy-only. The modern ImageDecoder branch, 2048 sampling, bitmap ownership/recycling, cancellation, warp geometry, JPEG/output EXIF and public signatures are outside the byte-exact source spans. A missing final LF introduced by the owned patch was detected and mechanically restored before tests; it was not a behavior hypothesis or whole-file recovery.

Actual desktop native baselines are decoder SDK 27: 10 / 5 failures / 0 errors at UTC 2026-10-11 04:55:59.458Z, and public warp SDK 34: 10 / 5 / 0 at 04:53:23.844Z. Each class has five already-passing normal/rotation controls. EXIF 2/4/2 plus manual 90 fail their first quadrant-channel assertion; EXIF 5/7 first fail width 300 versus actual 400. Later dimension/channel assertions are GREEN coverage, not independently reproduced RED. The initially unobserved SDK 27 cache did not prevent actual SDK 27 execution; no particular download/cache mechanism is claimed.

Byte-identical fixtures pass decoder 10 at 05:00:37.540Z and warp 10 at 05:00:08.315Z. Unchanged sampling compatibility 6 passes at 05:01:34.003Z and warp compatibility 9 at 05:01:05.816Z: 35 functional PASS. Five final named invocations, including a separate normal-path probe, have native exits 0; actual compiler doFirst incremental=false records total 32. Selected-only task records do not prove compiler execution. The scoped invocation harness does not certify application DI correctness.

The unchanged SDK 34 normal 2048-pixel performance probe has three warmups and nine raw full-pipeline timings. Median 117.8295 becomes 46.7084 ms; lower P90 (sorted index 7) 146.1332 becomes 56.6235 ms. This is an observational normal-path desktop comparison, not a causal reflection speedup or stable latency claim. Reflection-specific timing, native allocation and device throughput are NOT_RUN. Orientation dispatch/matrix arithmetic is constant source work; decode, bitmap transform, encode and I/O remain image-dependent.

T05 documentation [3D261C67](reference/t05-documentation-review-packet.json) has final high PASS, superseding its pending-at-freeze prose chronologically without changing frozen snapshots. Current 102 cases and initial matrices remain unchanged. Modern ImageDecoder integration, newer-SDK forced fallback, physical API 26-27 codec/content-provider/camera parity and device crop inspection remain NOT_RUN/TODO after remaining software tasks because this phase used desktop native tests and no emulator/device. Wider T13/T14 ownership/fault-injection checks and current-source final reconciliation remain open; this is not whole-audit completion.
''',
'docs/audits/math/evidence.md': '''
## T13 reflected EXIF evidence, 2026-10-11

The [planning](reference/t13-planning-review-packet.json), [pre-output fixture](reference/t13-pretest-review-packet.json), [baseline preparation](reference/t13-preparation-review-packet.json) and [final source](reference/t13-final-source-review-packet.json) packets retain the staged provenance. The original planning SDK wording is qualified by the pretest: display legacy decoder actually executes SDK 27, while public BitmapFactory warp executes SDK 34 and is an all-SDK route. Official [ExifInterface](https://developer.android.com/reference/androidx/exifinterface/media/ExifInterface) semantics and the cached 1.4.2 source establish horizontal flip before clockwise rotation; [Matrix](https://developer.android.com/reference/android/graphics/Matrix) postRotate left-multiplies the existing transform. Primary references were accessed on 2026-10-10; cached source/member hashes are in planning, with no fresh artifact-download claim.

Frozen fixtures encode asymmetric 400 x 300 JPEG quality 100 with raw TL/TR/BL/BR quadrants R/G/Y/B, save EXIF and assert its readback before calling actual APIs. Independent literal output mappings are 1:R/G/Y/B; 2:G/R/B/Y; 3:B/Y/G/R; 4:Y/B/R/G; 5:R/Y/G/B; 6:Y/R/B/G; 7:B/G/Y/R; 8:G/B/R/Y. Orientations 1-4 retain 400 x 300; 5-8 use 300 x 400. Normal plus manual 90 uses Y/R/B/G; reflected 2 plus manual 90 uses B/G/Y/R, both 300 x 400. Samples at 25/75 percent centers use the predeclared absolute channel tolerance 40; exact dimensions and all assertions remain unchanged.

[Warp RED](reference/t13-warp-red.xml) is 10/5/0 at 04:53:23.844Z; [decoder RED](reference/t13-decoder-red.xml) is 10/5/0 at 04:55:59.458Z and prints actual SDK 27. Five controls per class already pass. Only first failed channel assertions for 2/4/2manual90 and first width assertions for 5/7 are individually RED. [Warp GREEN](reference/t13-warp-green.xml) 10, [decoder GREEN](reference/t13-decoder-green.xml) 10, [warp compatibility](reference/t13-warp-compat.xml) 9 and [sampling compatibility](reference/t13-decoder-compat.xml) 6 establish 35 functional PASS; later assertions first execute successfully there. This is desktop bitmap evidence, not physical codec/provider/camera equivalence.

[Owned repair proof](reference/t13-owned-repair-proof.json) recovers both complete originals by replacing only orientation spans, including all inherited dirty-source work. [EOF recovery](reference/t13-owned-eof-recovery.json) preserves the bounded pre-test LF correction. Current decoder SHA is `9AAEBC005307A7558599E917452BE993815B79237C58C71D2806F1D3968F99F8`; warp is `AA20D5FD8DBDAD6BC65A0E0CD8FA5089ACFAF2CCA47BFA3EF2206D1A85A3791E`. No modern decoder, sampling, ownership or crop-mapping formula was changed.

[Raw before](reference/t13-warp-probe-before.xml), [raw after](reference/t13-warp-probe-after.xml) and [summary](reference/t13-final-performance-summary.json) preserve all nine unsorted times per run and unchanged probe SHA `DA673801EA8B1284F1E62D03B3DB2F1BF39F03C35812C8F91BAE16571A36D1D5`. Three warmups precede timed normal 2048 x 2048 decode/warp/encode/EXIF/output processing. Median/index-7 P90 are 117.8295/146.1332 versus 46.7084/56.6235 ms, on Adoptium Java 21.0.7, Windows 11 amd64, SDK 34 NATIVE. Process/JIT/runtime variability prevents causal reflection or hardware claims. Native allocation and reflected-path cost were not measured. Final exits 0 x 5 and actual doFirst false records 4/10/4/10/4 are archived; no tests ran in the documentation phase.
''',
'docs/audits/math/inventory.md': '''
## T13 current reflected EXIF attachment, 2026-10-11

Existing T13 attaches the repaired BitmapFactory orientation spans in `core/data/src/main/java/com/eli/ballisticspec/data/scanner/PerspectiveWarpUtil.kt:applyDocumentScan` (all SDKs) and `feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasBitmapDecoder.kt:decodeTargetCanvasImageBitmap` (legacy SDK 26-27 and newer fallback). EXIF orientation is unitless; existing manual/base rotation is degrees; bitmap dimensions/coordinates remain pixels. Horizontal reflection precedes clockwise EXIF/manual rotation. Exact symbols and outside-span proofs are in the [source packet](reference/t13-final-source-review-packet.json).

Actual SDK 27 decoder 10/5 and SDK 34 warp 10/5 RED become unchanged 10+10 PASS, with existing sampling 6 and warp 9 compatibility PASS. Source-inspected orientation arithmetic is constant; actual image processing scales with input/output work. Normal-path nine-sample timings are observational, not reflected-path/runtime-allocation/device certification. No new case ID: current 102, original 99 and O05/W21/W22 dated history remain unchanged. The initial nonmirrored PASS/mirror UNVERIFIED row is retained. Physical codec/provider/camera parity, modern/fallback integration and wider crop/ownership/final-source checks remain open.
''',
'docs/audit-remediation.md': '''
## T13 EXIF reflection checkpoint, 2026-10-11

[T13 checkpoint](audits/math/report.md#t13-reflected-exif-decode-checkpoint-2026-10-11) has bounded high source/test PASS at B544FBF4 (76 pins). Actual desktop decoder SDK 27 and public warp SDK 34 each reproduce five first-assertion failures; unchanged fixtures then pass 20 and existing compatibility passes 15. Only two BitmapFactory orientation spans change: flip horizontally before clockwise EXIF/manual rotation for 2/4/5/7. Modern ImageDecoder, sampling/ownership, warp geometry and public types remain unchanged.

The normal-path performance probe is separately observational; no causal reflection speedup, allocation or device claim. T05 docs 3D261C67 now have final high PASS, with historical pending snapshots preserved. Current 102 cases/initial matrices remain. T13 physical API 26-27 camera/provider/codec checks remain TODO after software tasks: no emulator/device was used. Modern decoder integration, broader ownership/fault-injection, T02/T03/T15 and final reconciliation remain open. This documentation stage has its own review gate.
''',
'docs/features/target-analysis.md': '''
## Reflected EXIF bitmap orientation, 2026-10-11

BitmapFactory display decoding on SDK 26-27 and newer fallback, and the all-SDK perspective-warp decoder, now preserve reflected EXIF 2/4/5/7. They flip horizontally first, then apply clockwise base angles 0/180/270/90 respectively and existing manual rotation. EXIF 3/6/8 behavior is retained. The modern ImageDecoder branch, 2048 sampling, bitmap lifetime, crop geometry, JPEG/output EXIF and public contracts are unchanged.

[T13 evidence](../audits/math/report.md#t13-reflected-exif-decode-checkpoint-2026-10-11) establishes actual desktop SDK 27 and SDK 34 asymmetric encoded-image tests: 20 new fixture cases and 15 existing compatibility cases pass. It does not certify physical API 26-27 codec/provider/camera parity or modern ImageDecoder integration. Those device checks remain TODO after remaining software tasks; no emulator/device ran in this checkpoint. Normal-path performance observations do not measure reflection-specific cost or native allocation.
''',
'docs/architecture/implementation-status.md': '''
## APP-08 reflected EXIF BitmapFactory paths, 2026-10-11

[T13 checkpoint](../audits/math/report.md#t13-reflected-exif-decode-checkpoint-2026-10-11) has bounded high source/test PASS B544FBF4: both BitmapFactory orientation spans consume reflected EXIF correctly via flip-before-clockwise rotation. Display legacy SDK 27 and all-SDK warp tested at SDK 34 each move from 10/5 first-assertion RED to unchanged 10 PASS; existing sampling 6 and warp 9 pass. Later assertions are GREEN coverage; five controls per new class already passed. The modern ImageDecoder branch and all source outside the two spans remain byte-exact.

T05 docs 3D261C67 have final high PASS, retaining all historical freezes. Current 102 cases remain unchanged. This closes the reproduced reflected-bitmap subset, not whole APP-08/T13/T14. Orientation dispatch is constant source arithmetic, while bitmap transform/decode/encode/I/O is image-dependent. Normal-path timings are observational; reflection cost, native allocation, modern-path integration, DI correctness and physical-device codec/provider/camera behavior are NOT_RUN. Device checks remain TODO after software tasks; T02/T03/T15 and final reconciliation are still pending.
'''
}
records=[]
for path,text in texts.items():
    before=(root/path).read_bytes(); leaf=Path(path).stem
    snap=f't13-doc-before-{leaf}.md.snapshot';create(snap,before)
    after=before+('\n\n'+text.strip()+'\n').encode('utf-8');(root/path).write_bytes(after)
    diff=f't13-doc-{leaf}.diff'
    create(diff,''.join(difflib.unified_diff(before.decode('utf-8').splitlines(True),after.decode('utf-8').splitlines(True),fromfile=path+' before',tofile=path+' appended')).encode('utf-8'))
    records.append(dict(path=path,before_sha=sha(before),after_sha=sha(after),prefix_bytes=len(before),before=snap,diff=diff,prefix_exact=after.startswith(before)))
create('t13-documentation-append-proof.json',(json.dumps(dict(records=records,current_cases=102,history='All prior bytes retained; no matrix or ID edits'),indent=2)+'\n').encode('utf-8'))
print('Appended',len(records),'documents with exact prior prefixes')
