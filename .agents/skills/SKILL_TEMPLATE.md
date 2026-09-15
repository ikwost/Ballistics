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

## TIER 2 PLATFORM INHERITANCE
This project relies on standard Modern Android Development patterns. When scaffolding new features, you MUST also refer to the global Tier 2 platform definitions:
- **`android-architecture`**
- **`android-viewmodel-state-manager`** (Mandatory for implementing the reactive UI State, 5-flow combine limits, and SavedStateHandle lifecycle tied to this feature's ViewModel)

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
| Machine Identifier / Resource Key | Semantic Context | Action / Behavior |
|:---|:---|:---|

## VALIDATION SCHEMAS
```yaml
field_name:
  type: "<type>"
  min: <value>
  max: <value>
  default: <value>
  unit: "<unit>"
  error_message_res: "<string_res_key>"
```

## PHYSICS & MATH
```yaml
equations:
  - id: "<name>"
    formula: "<expression>"
    bounds: {min: x, max: y}
```

## COMPONENTS
```yaml
components:
  - id: "<ComponentName>"
    description: "<purpose and behavior>"
```

## REFERENCES
- [ adr-0XX-rationale.md ](./references/adr-0XX-rationale.md)
