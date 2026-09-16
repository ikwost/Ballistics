# Unit preference rationale

Independent scale, distance, turret and velocity preferences support mixed display
choices. A macro unit-system switch applies a coherent set of these four values.
The current implementation synchronizes several repositories sequentially; it is
not a transaction and does not provide the proposed DataStore-only reactive design.

The tradeoff is explicit coordination and partial-failure exposure. See the
[current unit contract](unit-system-full-spec.md) before changing write ordering,
profile selection, persisted units or reset defaults.
