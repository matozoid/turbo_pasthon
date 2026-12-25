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

## The language

What was a warning since v0.15 is an error now. Do this before anything else, with v0.20: `OLD check -r .` names what is left of
it as `W0809`, `W0811`, `W0812` and `W0813`, and `OLD run TP20/tools/ApplyFixes.pst -- --pst OLD .` applies the fixes,
where `TP20` is a checkout of v0.20. The program still runs then, so its tests tell whether it is right. In v0.21 the errors have the same fixes.

| Was | Is | v0.20 | v0.21 |
|---|---|---|---|
| `add(var xs, 3)`, `name(p)`, `n.half()` where the routine has no `this` | `xs.add(3)`, `p.name()`, `half(n)` | `W0809` | `E0516` |
| `function save(d: Doc): Result[Done, String]` | `procedure save(d: Doc): Err[String]` | `W0811` | `E0517` |
| `Name = wrapper` with one field under it | `Name = distinct String`, and `n.value` for the field | `W0812` | `E0051` |
| `File = record` with a `destroy` | `File = resource record` | `W0813` | `E1108` |

By hand:

- A function that gives `Result[Done, E]` and has a `return f()` inside an expression has no fix.
- A `wrapper` whose field has a default or a directive is a `record`.
- A C record with a `destroy` goes in a field of a `resource record`, which has the `destroy`.

`wrapper` is no keyword any more, so it can be a name.

`this` and `This` are called `self` and `Self`, as in Pascal. The old words still work and give `W0823`, once for a file;
`NEW run TP/tools/ApplyFixes.pst -- --pst NEW .` writes the new ones. A name `self` of the program's own is a keyword now: give it
another name first (a field can keep it).

A constant can't get a function from a call (`E0819`, SPEC §5.1): `Next = counter()`. Write the routine's name or a lambda in the
constant, or make the value where it is used.

A mix of operators that Pascal reads otherwise needs parentheses (`E0325`, SPEC §9.1): `i + 2 and 3`, `x and y shl 2`,
`x or y - 1`, `a or b xor c`. The fix writes those that keep what the program does: `NEW run TP/tools/ApplyFixes.pst -- --pst NEW .`.

## The libraries

- **`+`, `-`, `*`, `/` and unary `-` on numbers stand for `plus`, `minus`, `times`, `divide` and `negate`** of `System` (SPEC §4.4),
  as they do on records. The compiler provides those now, for the `Bits` types too, so a generic routine whose trait
  asks for an operator takes a `List[Bits64]`. Nothing has to change. The panic of `plus(a, b)` that overflows names the
  line of the call, where it named one of `System`.
- **`Gtk`**: `ui.naturalWidth(widget)` is the width that a widget needs, and `ui.minimumWidth(widget)` the least that it can have. Nothing
  has to change.
