# From v0.20 to v0.21

What a program has to change to go from release v0.20 to v0.21, and how. It grows with each change
until the release.

`NEW` is the `pst` of v0.21, with its `units/` and `lib/` beside it. All commands run in the
program's own directory. A program on an older release first goes to v0.20
(docs/renames-v0.20.md).

1. The program checks without errors with v0.20. Commit what it has.
2. Rename what has another name in std and lib: `NEW run TP/tools/Rename.pst -- --pst OLD
   TP/docs/renames-v0.21.md .`, where `OLD` is the `pst` of v0.20 with its own `units/` and `lib/`, and `TP`
   a checkout of v0.21, all as absolute paths. With `--check` before the table it only counts. Run it once,
   while the program still checks with v0.20. It prints the old names in strings, for you to look at.
3. `NEW check -r .`, and change what it names (below); `NEW query explain CODE` tells what a code
   means.
4. `NEW fmt -r .`, and run the program's tests.

## The libraries

- **`+`, `-`, `*`, `/` and unary `-` on numbers stand for `plus`, `minus`, `times`, `divide` and `negate`** of `System` (SPEC §4.4),
  as they do on records. The compiler provides those now, for the `Bits` types too, so a generic routine whose trait
  asks for an operator takes a `List[Bits64]`. Nothing has to change. The panic of `plus(a, b)` that overflows names the
  line of the call, where it named one of `System`.
- **`Gtk`**: `ui.naturalWidth(widget)` is the width that a widget needs, and `ui.minimumWidth(widget)` the least that it can have. Nothing
  has to change.
