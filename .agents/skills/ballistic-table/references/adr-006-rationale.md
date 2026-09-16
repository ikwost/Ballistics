# Trajectory table rationale

The table needs to express optical offset, drop, velocity and flight time while
preserving clear unit boundaries and responsive rendering. The current lightweight
Euler-style, G1-scaled implementation is distinct from the sniper solver.

A numerical approximation has model/range limitations. Claims about RK4, explicit
G1/G7 tables, Double precision, impossible-solution detection or a percentage
accuracy bound need implementation and reference evidence. See the
[current skill](../SKILL.md) and APP-06 in
[implementation status](../../../../docs/architecture/implementation-status.md).
