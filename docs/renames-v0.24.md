# From v0.23 to v0.24

What a program has to change to go from release v0.23 to v0.24, and how. It grows with each change until the release.

## The language

- **A `Boolean` is no longer `Ordinal`** (#543): `inc(var b)` and `dec(var b)` are `E0700`, and `BitSet[Boolean]` is `E0701`. Write `b := true`, `b := not b`, and `Set[Boolean]`.
