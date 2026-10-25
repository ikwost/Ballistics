---
type: Reference
title: Sniper range card and stored gust frozen regression oracle
description: Approved bounded software expectations frozen before execution.
tags: [sniper, testing]
sources:
  - resource: ../../../../../AGENTS.md
status: stable
---

# Frozen oracle

Authority: parent literal W13-W15-FRESH-HIGH-PLAN-2026-10-13 plus A1, transported before any test outputs. Source packet review-packet.json SHA256 442E3DAB4D7E14E18BFD975FA246F60095D2A4957134EC004D755A48AAD9B906; SniperViewModel SHA256 15870EE6B9E31DEA73088CF18DA8C29205D2A0E019CB5ED128467AFFF3891A2D.

Canonical range is finite metres greater than zero. NaN, positive/negative infinity, both signed zeros and negative values reject the complete action without state/identity/card/wind/solution changes or solver calls. Positive .5, 1, 400, 600, 100000 and minimum positive Float subnormal are supported; no additional range cap. Apply this at Add-card, direct/active-card distance update, match load, BLE and Add/Select-stage. Inclines and consumed azimuth must be finite with no additional caps or normalization. A match rejects atomically if any entry is invalid; valid order/IDs remain intact and the first is selected; empty load is valid.

A1 step checks the finite delta and current input before addition. For finite operands retain Float addition followed by coerceIn(10,3000): positive overflow clamps 3000, negative overflow clamps 10, ordinary zero preserves valid in-range distance. Derived infinity is not independently rejected before clamp.

Add UI rejects parsed nonfinite/nonpositive distance and nonfinite incline: dialog retained and callback absent, then valid 400 recovery. Malformed parsing falls back to 500 and incline 0; name unchanged. Imperial 500 yards emits 457.2 metres within 5e-5. Cancel/success dismiss only; ten-card UI cap stays, with no ViewModel card-count cap. Invalid direct card props use unavailable emdash without throwing; huge finite distance uses Locale.US scientific notation instead of saturated Int, ordinary nearest integer rounding stays.

Actual integrated HUD selection uses activeTargetId, preserving the independent activeStageTargetId. Both orientations measure actual card bounds, click/reclick/delete and loaded-first paint. The blue interior mask is x/y from 4 pixels inside each actual card bound, excluding all text/pill ink by counting matches only: expected active blue #1976D2 RGB tolerance 1/255, minimum 20 matching pixels; inactive blue count zero. Bounds must be finite positive, printed before pixel assertions. No correct-prop-only injection substitutes for integrated caller evidence.

Stored gust footer at average 4.5/gust 6.3 is exactly `4.5 m/s (Gust: 6.3)` metric, `10.1 mph (Gust: 14.1)` imperial under German default locale. Preserve independently stored pairs 7/.7, 7/0, 0/2 and 0/0 without rewriting gust to exceed average. Null speed callback hides the footer. Actual slider inputs 0,4,20 emit 0/0,4/6,20/30. Actual five Mirage cards integrated through HUD emit average .5,1.8,2.9,4.5,6.7 and gust .7,2.52,4.06,6.3,9.38 within one Float ULP. Preserve slider 1.5 and Mirage 1.4 policies. These are software expectations, not empirical calibration.

All remaining controls, XML suite timestamps and raw native exits are recorded separately. Assertions following first failure are unexecuted baseline assertions, never claimed RED. Hardware, device, empirical accuracy and runtime/allocation NOT_RUN. Optional chart cache explicitly excluded: source growth lead remains OPEN. W11 stopped native IME, Bryan Litz and full DSP are not rerun. W19/W20 withdrawals, APP-11/16, unsupported stage Canvas, solver/public API/schema/resources, temperature and truing stay outside this repair.
