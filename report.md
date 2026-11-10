# Sniper Mode Main Screen: 5-Iteration UI/UX & Performance Audit Report

**Date:** 2026-11-10  
**Application:** BallisticSpec (`com.eli.ballisticspec`)  
**Main Component:** `SniperHudScreen` (`:feature:sniper:impl`)  
**Harness / Environment:** `android` CLI (`layout`, `screen capture`, `preview render`), ADB over Wi-Fi / Physical Samsung Galaxy S23 (SM-S911B, 1080x2340 @ 480dpi, Android 14 / API 34).  
**Standards:** Material 3 Design Principles, Jetpack Compose Performance, and [Sniper Mode Feature Contract](docs/features/sniper-mode.md).

---

## Executive Summary

A multi-faceted, 5-iteration empirical audit was conducted on the Sniper Tactical HUD main screen to diagnose severe UI/UX breakdown occurring during phone movement, device rotation, and interactive usage. 

The audit identified **15 distinct defects** ranging from critical physical sensor calculation cancellation loops and complete landscape failures on mobile phones, to accessibility font scaling breakage, RTL canvas invisibility, and distorted touch target geometries.

---

## Visual Audit Evidence Matrix

| Iteration | Focused Surface | Visual Evidence Artifact | Primary Finding |
| :--- | :--- | :--- | :--- |
| **Iter 1** | HUD State & Night Vision | [audit_iter1_nightvision.png](audit_iter1_nightvision.png) | Distorted tab boxes, white status bar leak in NVG |
| **Iter 1** | Transonic Warning Banner | `SniperTransonicPreview_0.png` | Dynamic banner causes abrupt layout reflow |
| **Iter 2** | Turret Dial Cockpit | [audit_iter2_turrets.png](audit_iter2_turrets.png) | Nested scrollview, windage dial hidden below fold |
| **Iter 2** | Range Table Mode | [audit_iter2_table.png](audit_iter2_table.png) | "No targets programmed" sliced in half |
| **Iter 2** | Fullscreen Optic Glass | [audit_iter2_fullscreen.png](audit_iter2_fullscreen.png) | Ungrounded steppers, fire button missing, mode tabs steal space |
| **Iter 3** | Dual Input Deck Interaction | [audit_iter3_deck.png](audit_iter3_deck.png) | Scrolled deck pushes DOPE hold card completely out of sight |
| **Iter 3** | Direct Range Keypad Sheet | [audit_iter3_rangesheet.png](audit_iter3_rangesheet.png) | "Backs\npace" awkward word wrap on keypad button |
| **Iter 4** | Large Font Accessibility (1.5x) | `SniperLargeFontPreview_0.png` | Title truncated, reticle completely pushed off screen |
| **Iter 4** | RTL / Arabic Layout | `SniperArabicNightPreview_0.png` | Reticle vector scope ring & crosshair blackout |
| **Iter 5** | Landscape Failure on Phones | [sniper_landscape_screen.png](sniper_landscape_screen.png) | `840.dp` check locks phone in clipped single-pane |
| **Iter 5** | Motion Solution Nullification | `SniperNoSolutionPreview_0.png` | Solution perpetually null while phone is moving |

---

## Detailed Catalog of Identified UI/UX & Performance Defects

### Defect 1: Continuous Solution Nullification Loop during Physical Phone Motion
- **Severity:** Critical
- **Location:** [`SniperViewModel.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt), [`recalculateSolution`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt)
- **Description:** 
  The hardware sensor listener emits rotation updates at ~60 Hz. Whenever pitch or roll delta exceeds 0.4°, `recalculateSolution()` is triggered. `recalculateSolution()` synchronously sets `solution = null`, `isCalculatingSolution = true`, and cancels previous jobs while scheduling a 30 ms debounce. Because physiological tremor constantly exceeds 0.4° at 5–10 Hz, the 30 ms timer is continuously cancelled and restarted before it can finish.
- **Impact:**
  While moving or aiming the phone, `solution` is stuck at `null`. The DOPE card collapses to `"Firing Solution Unavailable"`, the green impact dot and target silhouette vanish from the reticle, and the UI flickers violently.

### Defect 2: Mobile Landscape Orientation Breakdown (`840.dp` Threshold Lock)
- **Severity:** Critical
- **Location:** [`SniperHudScreen.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperHudScreen.kt)
- **Description:**
  `val isLandscape = maxWidth >= 840.dp && maxHeight >= 360.dp ...`
  `840.dp` is the Material 3 `WindowWidthSizeClass.EXPANDED` boundary. Modern phones in landscape have a width of ~730–780 dp and height of ~315–330 dp. As a result, `isLandscape` is permanently `false` on all smartphones.
- **Impact:**
  When rotated sideways (e.g. chassis mount), phones are forced into the single-pane portrait layout with a hardcoded `560.dp` viewer inside [`TacticalSplitScreenScaffold`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TacticalSplitScreenScaffold.kt). The reticle is clipped in half and the input deck is completely invisible. The dedicated dual-pane [`SniperHudLandscapeLayout`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperHudLayouts.kt) never activates on phones.

### Defect 3: Layout Bouncing via Dynamic Top LinearProgressIndicator
- **Severity:** Medium
- **Location:** [`SniperHudScreen.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperHudScreen.kt)
- **Description:**
  `if (uiState.isCalculatingSolution) androidx.compose.material3.LinearProgressIndicator()` is inserted into the root `Column`.
- **Impact:**
  Every time a sensor shift triggers recalculation, the indicator is added, shifting the entire UI downwards by 4–8 dp, and then shifting it back up when settled. This causes rapid vertical jitter ("jank") during phone movement.

### Defect 4: Subcomposition Overhead from Nested `BoxWithConstraints`
- **Severity:** High
- **Location:** [`SniperHudScreen.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperHudScreen.kt) and [`TacticalSplitScreenScaffold.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TacticalSplitScreenScaffold.kt)
- **Description:**
  Root `BoxWithConstraints` contains another nested `BoxWithConstraints`.
- **Impact:**
  Per Compose Performance Guidelines, `BoxWithConstraints` introduces subcomposition overhead. High-frequency state emissions force repeated subcomposition passes on every frame, stalling the main thread.

### Defect 5: Distorted Mode Switcher Tabs & Illumination Controls
- **Severity:** High
- **Location:** [`TacticalOpticContainer.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TacticalOpticContainer.kt)
- **Description:**
  [`ModeTabItem`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TacticalOpticContainer.kt) and [`IllumPill`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TacticalOpticContainer.kt) apply `.heightIn(min = 48.dp).widthIn(min = 48.dp)` directly on `Text` inside a `Surface`.
- **Impact:**
  The surface container expands into a tall square box with text stranded at the top edge. Furthermore, three 48 dp wide tabs inside `FlowRow` force the optical badges (`10.0x FFP`, `• 0.4°`) to wrap onto a second line, squishing the circular scope tube height.

### Defect 6: Night Vision Mode Status Bar Bleach & Color Consistency Leak
- **Severity:** Medium
- **Location:** [`MainActivity.kt`](app/src/main/java/com/eli/ballisticspec/MainActivity.kt) and [`SniperHudScreen.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperHudScreen.kt)
- **Description:**
  When Night Vision is toggled (`isNightVisionMode = true`), the Compose theme switches to red/black monochrome (`SniperNightVisionColorScheme`). However, the system status bar icons (battery, clock, Wi-Fi) remain bright white (`#FFFFFF`).
- **Impact:**
  Breaks dark adaptation and Night Vision Goggle (NVG) discipline by emitting white glare at the top edge.

### Defect 7: Turret Cockpit Nested Scrolling & Missing Windage Dial
- **Severity:** Medium
- **Location:** [`SniperLargeTurretDialView.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperLargeTurretDialView.kt)
- **Description:**
  The Turret mode embeds a vertical `ScrollView` inside the parent scaffold's vertical `ScrollView`.
- **Impact:**
  Only the Elevation turret fits on screen; the Windage turret is hidden below the fold. Nested vertical scrolling causes gesture ambiguity and touch trapping.

### Defect 8: Range Card Table Empty State Vertical Text Clipping
- **Severity:** Medium
- **Location:** [`MultiTargetRangeCardView.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/MultiTargetRangeCardView.kt)
- **Description:**
  In Table mode, when no targets are programmed, the container card has a fixed bounded height with excessive padding.
- **Impact:**
  The message `"No targets programmed"` has its bottom half sliced off and clipped by the card boundary.

### Defect 9: Fullscreen Optic Mode Floating Stepper Alignment & Mode Tab Space Waste
- **Severity:** Medium
- **Location:** [`ExpandedGlassHudOverlay.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/ExpandedGlassHudOverlay.kt) and [`TacticalOpticContainer.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TacticalOpticContainer.kt)
- **Description:**
  In expanded glass mode, steppers `- 457 m +` and `- 10.0 mph +` float without visual borders; plus and minus icons are pushed to screen edges with wide gaps. Meanwhile, the top `Reticle | Turrets | Table` tabs remain visible.
- **Impact:**
  Steppers look disconnected and ungrounded; mode tabs steal vertical height from the reticle glass. The Fire Engagement bar is completely absent.

### Defect 10: Range Input Bottom Sheet "Backspace" Key Word-Wrapping
- **Severity:** Low / Medium
- **Location:** [`RangeInputBottomSheet.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/RangeInputBottomSheet.kt)
- **Description:**
  The delete key uses a literal `Text("Backspace")` inside a 1/3 width keypad cell.
- **Impact:**
  The label wraps awkwardly into two lines (`Backs\npace`). Should use `Icons.AutoMirrored.Filled.Backspace`.

### Defect 11: Hero DOPE Card Occlusion During Deck Interaction
- **Severity:** High
- **Location:** [`TacticalSplitScreenScaffold.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/TacticalSplitScreenScaffold.kt)
- **Description:**
  In single-pane portrait layout, the viewer (DOPE card + reticle) is 560 dp tall. To adjust range or wind in the input deck, the user must scroll down.
- **Impact:**
  Scrolling down pushes the Hero DOPE card (Hold: U 1.8 MIL, DIAL: UP 18 clk) off-screen. The user cannot see the updated elevation hold or click values while adjusting distance or wind.

### Defect 12: Accessibility 1.5x Font Scaling Severe Screen Breakdown
- **Severity:** Critical
- **Location:** [`SniperHudScreen.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperHudScreen.kt), [`SniperHudTopAppBar.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperHudTopAppBar.kt)
- **Description:**
  Under 1.5x font scale (accessible text), text in the top bar truncates (`Sniper ...`), the stage strip hides stage targets T2/T3, and the Hero DOPE card balloons to consume over 70% of the screen.
- **Impact:**
  The `Table` tab wraps onto a separate line and **THE ENTIRE CIRCULAR RETICLE IS PUSHED 100% OFF-SCREEN**. A visually impaired user cannot see the scope reticle or holdover dots at all.

### Defect 13: RTL / Arabic Reticle Canvas Failure to Render
- **Severity:** Critical
- **Location:** [`ReticleCanvasView.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/ReticleCanvasView.kt)
- **Description:**
  In RTL locales (Arabic, Hebrew), the reticle canvas scope tube ring, horizontal and vertical stadia, and MIL markings completely disappear into blackness.
- **Impact:**
  Sniper reticle is 100% blank in Arabic and Hebrew locales. In addition, `+25` and `-25` buttons are visually inverted and unit formatting is mangled (`MIL 2.0 ف :تصويب معاوض`).

### Defect 14: Reticle Zoom/Pan State Loss on Device Configuration / Orientation Changes
- **Severity:** Medium
- **Location:** [`ReticleCanvasView.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/ReticleCanvasView.kt)
- **Description:**
  `var zoomScale by remember { mutableFloatStateOf(1.0f) }` and `var panOffset by remember { mutableStateOf(Offset.Zero) }` use plain `remember`.
- **Impact:**
  Whenever the phone is rotated 90 degrees or folded/unfolded, the Activity recreates and user zoom/pan adjustments on the reticle are wiped and reset to default.

### Defect 15: Canvas Draw Pass In-Loop Allocations
- **Severity:** Medium
- **Location:** [`ReticleCanvasView.kt`](feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/ReticleCanvasView.kt)
- **Description:**
  `ReticleCanvasGeometry.create(reticle, size.minDimension, zoomScale, center)` and `String.format(Locale.US, "DIAL: ▲%.1f ◄%.1f", ...)` are called directly inside `Canvas { ... }`.
- **Impact:**
  Allocates trigonometry objects and strings on every frame during 60 Hz sensor draws, causing garbage collection churn.

---

## Conclusion & Readiness for Architectural Grill

This report concludes the 5-iteration empirical audit. The complete findings, visual artifacts, and code citations are now packaged and ready for the next phase: spawning the **Argon High (Pro)** subagent to perform an adversarial review ("grill") and construct a robust implementation plan.
