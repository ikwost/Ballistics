---
name: <skill-name>
description: >-
  <Specific, keyword-rich description of WHEN to activate this skill.
  Must trigger reliably on 3-5 realistic prompts - validated in Phase 1.5.
  Example: "Use when implementing, debugging, or modifying the Target Analysis
  screen, canvas calibration, shot marking, perspective crop, or group
  dispersion statistics.">
---

# <Domain Name>

```yaml
metadata:
  modules: [":feature:<name>:api", ":feature:<name>:impl"]
  package: "com.eli.ballisticspec.feature.<name>"
  scope: "<UI | DOMAIN | DATA | DSP>"
  primary_adr: "ADR-0XX"
```

## HARD CONSTRAINTS
```yaml
DO:
  - "<mandatory requirement>"
NEVER:
  - "<prohibited anti-pattern>"
```

## STATE SHAPE
```yaml
states:
  STATE_NAME:
    transitions:
      - trigger: "<action>"
        target: "STATE_NAME"
        intent: "<UseCase>"
```

## VIEW HIERARCHY
| Machine ID | Semantic Context | Event | Preconditions |
|:---|:---|:---|:---|

## VALIDATION SCHEMAS
```yaml
field_name:
  type: "<type>"
  bounds: [min, max]
  default: <value>
  error_res: "<string_res_key>"
```

## PHYSICS & MATH
```yaml
equations:
  - id: "<name>"
    formula: "<expression>"
    bounds: {min: x, max: y}
```

## FORBIDDEN PATTERNS
```yaml
traps:
  - id: "TRAP_XXX"
    trigger: "<cause>"
    symptom: "<failure>"
    remedy: "<fix>"
```

## CODE MAP
| Layer | File | Key Symbols |
|:---|:---|:---|
