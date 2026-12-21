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
