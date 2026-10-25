---
type: Implementation Report
title: Localized export and Canvas labels
description: Records PNG and navigation label extraction, Target badge resources and the reviewed guard repair.
tags: [localization, ballistics, target, validation]
sources:
  - resource: ../../feature/ballistics/impl/src/main/java/com/eli/ballisticspec/ui/ballistics/BallisticTableExporter.kt
  - resource: ../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasOverlay.kt
  - resource: ../../feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetShotImpactDrawer.kt
status: stable
---

# Localized export and Canvas labels

## Reviewed checkpoint, 2026-10-21

PNG setup/unavailable labels and drawer/header labels use centralized resources.
Long setup/summary text wraps at existing font sizes with measured card heights.
RTL technical arguments use isolates; V0/BC labels stay with their values. Nominal
ammunition names, numerical expressions, physical units and CSV bytes remain
unchanged. No PDF exporter was introduced. Target ES retains its original
quantized input; the existing resource supplies two decimals and locale formatting.

The initial MEDIUM checkpoint passed 47 fresh cases: localized PNG5, navigation3,
Target badges1, CSV/export7, energy4, physical direction12 and physical grid15.
Debug assembly and 75-file/783-key structural parity passed. Actual native PNGs
cover German, Hebrew, Arabic and Persian, text bounds and both near-zero cases.

HIGH review verified that evidence but withheld acceptance: eager ES rounding
had moved outside the original drawing guards. A fresh MEDIUM agent reproduced
four actual-overlay NaN guard failures while the finite locale control passed.
The repair restores rounding inside the original scanner/count/pair/visibility
guards and invokes current localized templates lazily. No NaN coercion or
domain/geometry change was introduced.

Repair GREEN passed 32 fresh cases: expanded Target badges5, direction12 and
grid15. Debug assembly and independent HIGH review passed. The reviewer verified
124 artifacts, three current source pins, RED/GREEN execution chains, APK linkage
and full baseline preservation: three owned changes, 14,879 unchanged files.
The initial and repair counts describe separate source checkpoints and are not
added together as a new fresh suite.

## Frozen evidence and limits

Initial packet: TEMP/localized-export-labels-20261021, 266 artifacts, manifest
`006696b6363db6f4d0d54ae91feaf1b148e698540c29ff76c04e0163a15a85d4`.
Initial APK:
`a6ece18bae9bd9102eaafdc94cfacdcbced57183dfb512c35beb00d13900508a`.
Repair packet: TEMP/target-badge-guard-repair-20261021, manifest
`61b22f52357a101ab6165ddfa805eaf9fb1d997b06a3f371701a12df3c66456e`.
Reviewed repair APK:
`969dfc3e4954cf37384989775b97aecabcbd04f1822ac7c44c78cdda4f400984`.
Initial packet bytes, CSV tail and literal fixture sources remain unchanged.

Target native comparisons verify resource injection using an explicitly localized
drawer reference, two edge-pixel tolerance and strict physical occupancy masks;
they are not an independent geometry derivation. Existing physical assertions
remain separate; their only source change redirects captures externally.
Compile/setup failures, image-load timeout, occlusion/color refinements and the
PNG default-velocity fixture correction are retained separately from behavioral
RED. Invalid intermediate PowerShell preservation comparisons are retained; the
corrected independent verifier establishes final preservation.

Seven keys were added to every discovered locale; resource pins and compiler/
parity evidence are in TEMP/export-labels-localization-20261021. Non-English copy
is PROVISIONAL_AI; native approval is NOT_RUN. Host rendering does not establish
OS sharing, physical-device or scientific acceptance. Later resource additions
require a later APK checkpoint.
