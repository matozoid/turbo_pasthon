# From v0.23 to v0.24

What a program has to change to go from release v0.23 to v0.24, and how. It grows with each change until the release.

## The language

- **A `Boolean` is no longer `Ordinal`** (#543): `inc(var b)` and `dec(var b)` are `E0700`, and `BitSet[Boolean]` is `E0701`. Write `b := true`, `b := not b`, and `Set[Boolean]`.
- **A loop over a `Map` or `SortedMap` gives its entries** (#543), also with one variable. `for k, v in m` stays as it is.

  | Before | Now |
  |---|---|
  | `for k in m do` | `for k in m.keys() do`, or `for k, _ in m do` where entries are often removed: `keys()` then makes a new list |
  | `m.any(k => k = "a")`, and other routines of `Iterators` on a map | `m.keys().any(k => k = "a")` |
  | `m.entries()` | `m`: `for e in m do`, `m.any(e => e.value > 2)` |

  `NEW check` finds these, as an entry isn't a key and has no text: `for k in m do writeln("{k}")` is an error too. Only a loop that doesn't look at the item says nothing, and it does the same as before. `k in m` still asks for a key.
- A routine `entries` of your own type is no longer called by a loop with two variables. What `iter` gives is taken apart.
