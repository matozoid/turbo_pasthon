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
- **A routine that every variant of a union has is called on the union** (SPEC §4.7): `s.area()` on a
  `Shape = Circle | Rect` goes to the `area` of the variant that `s` holds, if each has one with the same
  other parameters and result; else it is `E0515`, which names the variant. Nothing has to change: a routine for
  the union itself goes first. One whose `case` only passes on to the variants, such as the `toString` of a
  union of errors, can go.
- **A union declares its own `=`, hash and order** (SPEC §4.7), `equals`, `compare` and `hash`, in the unit that
  declares it, as it did its `toString`. Without them it has those of its variants, but never an order.
  - Two units that each declare a union with the same variants, and one of these routines for it, are `E0731` where a
    program has both: they are one type, so leave out one of the two.
  - A routine called `equals`, `compare` or `hash` for a union, in the form that the language calls, was `E0730`
    and is now what `=`, `<` and a key use.
- **An `Option` has an order** where what it holds has one (SPEC §4.8), `None` first, so `<`, `sort`, `max` and
  `SortedMap` take it. Nothing has to change. A comparison written only to put `None` first can go.
- **Messages and `pst query` name a union as it is written where its type comes from**, and an inferred one by its
  variants, `Circle | Rect`. A tool that reads the types in `pst query` or `pst index` may see that instead of a
  declared name.
- **What a call changes isn't converted to a union** (SPEC §6.3): a variable of type `Circle` as the `var`
  argument for a `var s: Shape`, or before the dot of a routine with `var this: Shape`, is `E0300`. The
  routine could put a `Rect` in it. Declare the variable with the union, `var a: Shape := Circle(r: 1.0)`; the
  fix does so where it has no type yet. Should the variable stay a `Circle`? Then pass a copy that is declared
  as a `Shape`, and take the circle out of it with a `case`.
- **`x in xs` asks for `Equatable` items** (SPEC §4.10) of a `List` or an `Array`, as `xs.indexOf(x)` does. In a
  generic routine without the bound it is `E0710`: write `[T: Equatable]`. For functions, or records that hold
  one, it is `E0305`: they have no `=`, so compare something else of them, as in `xs.any(p => p.id = x.id)`.
- **A number in a type is computed** (SPEC §4.12): `Array[T, Rows * Cols]` and `Array[Byte, 2 * Side]`, with
  constants, constant parameters and operators on them. Nothing has to change. What had to be an array of arrays for
  it can be one array.
  - What was compiled wrong is now `E0324`: a length below 0, a number beyond the type of its parameter (`300` for
    `N: Byte`), a constant that isn't known when the program is compiled, a constant parameter of type `Real` or
    `Boolean`.
  - A list literal for an `Array[T, N]` in a routine with the parameter `N` is `E0300`, as it has one number of
    elements for every `N`. Make it with `filled(x)`, and assign its elements.
- **An `Array` has a text and a hash** (SPEC §4.10), as a `List` has them: `"{a}"` is `[1, 2]`, and an
  `Array[Integer, 2]` can be a key. Nothing has to change. A `toString` of the program's own for an `Array` still wins
  in its unit; it can go if it writes the same.
- **`filled(x)` as an argument takes its length from the parameter** (SPEC §8), also of a generic type:
  `Grid[4](cells: filled(0.0))`. Nothing has to change. A `let` with the type, written only for this, can go.

## The libraries

- **`Cairo`**: the `width` and `height` of a `Surface` are `Real` instead of `Integer`, as the size of a page is
  no whole number. They are in the units of what is drawn, and `scale` stays an `Integer`. What to change is an
  error (`E0300`, `E0305`): where an `Integer` is needed, for another `surface` or `sprite`, for a comparison with the size
  of a widget or to count pixels, write `round(s.width)`; `Real(s.width)` can be `s.width`. An `Image` and
  `Pixels` keep their `Integer`s.
- **`Cairo`** draws to files (SPEC §14.1): `createPdf` and `createSvg`, with `showPage` and `finish`. A program that
  painted a `Surface` on a PDF page through C functions of its own can draw on the page itself.
- **`UnicodeProperties`** (SPEC §14) is a new unit of std: `category`, `script`, `numericValue`, `isIdentifierStart`
  and `isIdentifierPart` of a `Char`, `foldCase` of a text, and `charactersWith("Script=Greek")`, the characters
  with a property as ranges. Nothing has to change. A program with Unicode tables of its own can drop them. One
  that compares texts by `toLowerCase()` can compare them by `foldCase()`, by which `Straße` is `STRASSE` too.
- **`Workers`**: `w.join()` waits until a worker has ended and drops what it sent and nobody read; it gives the
  error of a worker that can fail. Nothing has to change. A loop over `awaited()` whose body does nothing can be
  `w.join()`.
- **`Random`**: `nextBits` gives a `Bits64` instead of a `UInt64`: the same bits. `Integer(g.nextBits() shr 1)`
  stays as it is; where a `UInt64` is needed, `UInt64(g.nextBits())`. The numbers for a seed are the same.
