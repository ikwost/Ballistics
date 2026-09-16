# Hit Factor rationale

Model/domain calculations let the UI, timer and history share score and tactical
calculations. Raw points are floored at zero; the current score guards nonpositive
time, while UI time rounding is a separate boundary.

The feature is a calculator, not a complete match adjudicator. Rule-dependent
extensions need an explicit version/division/stage scope. Saved and unsaved timer
handoffs differ; see the [current skill](../SKILL.md) rather than the historical plan.
