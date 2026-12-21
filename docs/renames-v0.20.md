# From v0.19 to v0.20

What a program has to change to go from release v0.19 to v0.20, and how. It grows with each change
until the release.

`NEW` is the `pst` of v0.20, with its `units/` and `lib/` beside it. All commands run in the
program's own directory. A program on an older release first goes to v0.19
(docs/renames-v0.19.md).

1. The program checks without errors with v0.19. Commit what it has.
2. `NEW check -r .`, and change what it names (below); `NEW query explain CODE` tells what a code
   means.
3. Run the program's tests.

## The language

- **The body of a `for` expression may be a block, or a `case`** (SPEC §9.4), and a branch of its `if` a block:
  statements below `do`, `then` or `else`, and a last line that gives the item as a body on the line does, or
  leaves. `continue` leaves the item out, `break` ends the list with the items so far, and `return` leaves the
  routine; `break` and `return` may also be branches of its `if` on the line. Nothing has to change. A `var` list
  that a `for` statement fills, because the item needed lines before it, can be such a `let`: `W0806` now says
  so where the body ends by adding to the list and changes nothing else outside it, with a fix. A block of more
  than ten lines gets the warning `W0820`. Such a `for` expression stands only as a whole right side, not in a
  lambda (`E0040`).
- **`Bits8`, `Bits16`, `Bits32` and `Bits64`** (SPEC §4.1): unsigned integer types whose `+`, `-` and `*` wrap
  around at their width in a debug build too, and whose conversions to and from other integer types keep the
  bits and never panic. Nothing has to change: a type of the program's own by one of these names stays its own.
  A `UInt64` hash or generator state whose product or sum was taken apart by hand to wrap can be a
  `Bits64` with `*` and `+`.
- **A lambda whose body is a condition names a variant's value with `is`** (SPEC §4.11), as the condition
  of an `if` does: `shapes.count(s => s is Some(Circle(c)) and c.radius > 1.0)`. Nothing has to change; a
  lambda that was `s => if s is Some(Circle(c)) then c.radius > 1.0 else false`, or a routine only for such a
  test, can be written so.
- **`try` in a `test`** (SPEC §13): a test is a procedure that can fail with any error, and an `Err` fails it
  where the `try` is, with the error. Nothing has to change. A setup that takes a value out of a `Result` with
  `.value()`, or with a `case` whose `Err` arm is `assert false`, can be `let x := try f()`, which shows the error
  when it fails. `assert x is Ok(v)` in a test is `E0809`, whose fix writes `let v := try x`.

## The libraries

- **`Random`**: `nextBits` gives a `Bits64` instead of a `UInt64`: the same bits. `Integer(g.nextBits() shr 1)`
  stays as it is; where a `UInt64` is needed, `UInt64(g.nextBits())`. The numbers for a seed are the same.
