---
name: hit-factor
description: >-
  Use when implementing, debugging, or modifying Hit Factor Scoring, practical shooting
  scoring logic (IPSC/USPSA), tactical break-even analysis, or stage calculations.
---

# Hit Factor

```yaml
metadata:
  modules: [":feature:hitfactor:api", ":feature:hitfactor:impl"]
  package: "com.eli.ballisticspec.feature.hitfactor"
  scope: "UI | DOMAIN"
  primary_adr: "ADR-009"

```

## HARD CONSTRAINTS
```yaml
DO:
  - "Evaluate points and penalties strictly according to standard rulebooks (Minor vs Major power factor)."
  - "Ensure Raw Points floor is non-negative: max(0, Gross Points - Penalties)."
  - "Safely output Hit Factor = 0.0 if Stage Time <= 0.001s to prevent division by zero."
  - "Provide Tactical Break-Even Insights for C-to-A Aim Delay Window and Miss Make-Up Shot Break-Even Window."
  - "Decouple Hit Factor calculations from the UI into :core:model and :core:domain."
  - "Pre-populate time and shot count when launching directly from Shot Timer or Shot Timer History."
NEVER:
  - "Allow negative raw points to be returned from HitFactorScore logic."
  - "Perform raw hit calculations directly in the UI layer."
```

## STATE SHAPE
```yaml
states:
  STATE_HIT_FACTOR:
    transitions:
      - trigger: "tap(back) | back_press"
        target: "STATE_TARGET_ANALYSIS"
```

## VIEW HIERARCHY
### Screen: Hit Factor Scoring (`HitFactorRoute`)
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
| :--- | :--- | :--- |
| `back` | `Back` | Pops backstack |
| `share` | `Share` | Opens Android share intent with formatted score report |
| `hf_power_factor_minor` | `Minor (5/3/1)` | Selects Minor power factor scoring |
| `hf_power_factor_major` | `Major (5/4/2)` | Selects Major power factor scoring |
| `hf_btn_inc_alpha` | `Add Alpha hit` | Increments A count (+5 pts) |
| `hf_btn_dec_alpha` | `Remove Alpha hit` | Decrements A count |
| `hf_btn_inc_charlie` | `Add Charlie hit` | Increments C count (+3 / +4 pts) |
| `hf_btn_dec_charlie` | `Remove Charlie hit` | Decrements C count |
| `hf_btn_inc_delta` | `Add Delta hit` | Increments D count (+1 / +2 pts) |
| `hf_btn_dec_delta` | `Remove Delta hit` | Decrements D count |
| `hf_btn_inc_miss` | `Add Miss penalty` | Increments Miss penalty (-10 pts) |
| `hf_btn_dec_miss` | `Remove Miss penalty` | Decrements Miss penalty |
| `hf_btn_inc_noshoot` | `Add No-Shoot penalty` | Increments No-Shoot penalty (-10 pts) |
| `hf_btn_dec_noshoot` | `Remove No-Shoot penalty` | Decrements No-Shoot penalty |
| `hf_btn_inc_procedural` | `Add Procedural penalty` | Increments Procedural penalty (-10 pts) |
| `hf_btn_dec_procedural` | `Remove Procedural penalty` | Decrements Procedural penalty |
| `hf_btn_reset` | `Reset Hits` | Clears all hits and penalties to 0 |

## VALIDATION SCHEMAS
```yaml
hit_factor:
  stage_time_seconds:
    type: "float"
    required: true
    min: 0.01
    max: 999.99
    unit: "s"
  hit_counts:
    type: "int"
    min: 0
    fields: ["alphas", "charlies", "deltas", "misses", "no_shoots", "procedurals"]
```

## PHYSICS & MATH
```yaml
equations:
  - id: "Hit_Factor"
    formula: "HF = max(0, Gross Points - Penalties) / max(0.001, Stage Time)"
  - id: "Gross_Points"
    formula: "5 * N_A + P_C(PF) * N_C + P_D(PF) * N_D"
  - id: "Penalties"
    formula: "10 * (N_miss + N_no_shoot + N_procedural)"
  - id: "C_to_A_Aim_Delay"
    formula: "Delta t = (Points_A - Points_C) / HF"
  - id: "MakeUp_Shot_BreakEven"
    formula: "Delta t = 15.0 / HF"
```
