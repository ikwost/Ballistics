# MVI rationale

Immutable observable state and explicit actions make discrete feature behavior easier
to trace and test. Domain use cases keep repository coordination and business rules
out of rendering code. Composed state holders and local continuous gesture state
avoid forcing unrelated frame-by-frame interactions through the business-action loop.

This trades explicit contracts and mapping code for clearer ownership. It does not
mean every feature has an identical backing-field implementation or all effects are
already routed through one function. Read the [current skill](../SKILL.md).
