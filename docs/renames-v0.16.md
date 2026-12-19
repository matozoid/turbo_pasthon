# From v0.15 to v0.16

What a program has to change to go from release v0.15 to v0.16, and how. It grows with each change
until the release.

`NEW` is the `pst` of v0.16, with its `units/` and `lib/` beside it. All commands run in the
program's own directory. A program on an older release first goes to v0.15
(docs/renames-v0.15.md).

1. The program checks without errors with v0.15. Commit what it has.
2. `NEW check -r .`, and change what it names (below); `NEW query explain CODE` tells what a code
   means.
3. Run the program's tests.

## The language

Nothing has to be renamed, and few programs meet these:

- **The unit of a trait counts** (SPEC §4.10). A routine that a trait asks for is also looked for in
  the unit that declares the trait, where that isn't in `uses`. If the program has one of its own
  that fits equally well, the bound is ambiguous: `E0700`, with the places of both. Take the
  program's own out, or give it another name. If the one of the trait's unit is less general, such
  as one for `List[T]` beside the program's for any `C: Iterable[J]`, it goes first without a message.
- **A dot after a name that a unit and its type share** (SPEC §3.5). `Session.open(3)`, where the
  unit `Session` has a type `Session`, was `E0127`. It is now a call on the type, if `open` gives a
  `Session`, and calls the same function as `Session::open(3)`. Nothing has to change.
