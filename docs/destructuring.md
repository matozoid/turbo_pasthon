# Taking a record apart in a `case` (#402)

An investigation, 2026-12-27. Decided with the user that day: it isn't built. The user asked to compare with functional languages and Scala.

## What other languages do

| Language | Form | Fields by | Fields that aren't named |
|---|---|---|---|
| Haskell | `Rect w h`, `Rect {width = w}` | order or name | order: all must be there; name: ignored |
| OCaml | `Rect {width = w; _}` | name | ignored; warning 9, if it is on, asks for `; _` |
| F# | `Rect(w, h)`, `Rect(width = w)` | order or name | name: ignored |
| Gleam | `Rect(width: w, ..)`, `Rect(width:, ..)` | order or name | must be said with `..` |
| Scala | `Rect(w, h)`, `Rect(width = w)`, `r: Rect` | order or name | name: ignored, in any order |
| Rust | `Rect { width: w, .. }`, `Rect { width, .. }` | name | must be said with `..` |
| C# | `Rect { Width: 3 }`, `Rect(var w, var h)` | name or order | name: ignored |
| Java | `Rect(double w, double h)` | order | all must be there |
| Kotlin | `val (w, h) = r`; no patterns in `when` | order, moving to name | order: those at the end |

- **By name is where they go.** Scala added names to its patterns with 3.7. Kotlin (KEEP-0438, experimental since 2.3.20) goes from order to names, as
  two fields that change places change silently what a line means.
- **In a functional language it is needed; in Pasthon it isn't.** A constructor of Haskell, OCaml or F# is no type, so there is no value "the `Rect`" that a name can stand
  for: taking it apart is the only way to its fields. In Pasthon a variant is a record, so `Rect(r): r.width * r.height` works. Scala has both, as its variants are
  classes: `case r: Rect` is what Pasthon's `Rect(r):` does.
- **Constants and variants stand in a field's place** in all of these except Kotlin, and in Java variants only.
- **A guard** (`if` after the pattern) is in most of them. Rust and OCaml don't count such an arm for the check that all is covered; Scala's check is silent about it.

Sources: the [Scala tour](https://docs.scala-lang.org/tour/pattern-matching.html) and [named tuples](https://docs.scala-lang.org/scala3/reference/other-new-features/named-tuples.html);
the [OCaml manual](https://ocaml.org/manual/patterns.html); GHC on [puns](https://ghc.gitlab.haskell.org/ghc/doc/users_guide/exts/record_puns.html);
[F# unions](https://github.com/dotnet/docs/blob/main/docs/fsharp/language-reference/discriminated-unions.md); [Gleam's labels](https://gleam.run/news/supercharged-labels);
the [Rust reference](https://doc.rust-lang.org/reference/patterns.html); [C# patterns](https://learn.microsoft.com/en-us/dotnet/csharp/language-reference/operators/patterns);
[JEP 440](https://openjdk.org/jeps/440); [Kotlin's road to names](https://blog.jetbrains.com/kotlin/2026/05/the-road-to-name-based-destructuring/). They were read as search results, not as whole pages. What the table says of
Haskell's order, of Java's fields and of Kotlin's `when` is from memory. Swift and Nim weren't looked at.

## What our own code would gain

Counted by a script that reads the text of `std`, `lib`, `compiler`, `examples` and `tools` (262 files, 140,000 lines), so the numbers are close and not exact.

| | Places | Outside the compiler |
|---|---|---|
| a variant with a name, after `is` or in a label | 4,528 | |
| the name is used for its fields only | 1,858 | 234 |
| of those, for one field only | 1,211 | |
| a field is tested at once: is it a variant? | 53 | 4 |
| a field is tested at once: is it a constant? | 47 | 9 |

- For **reading fields** the gain is small: `Rect(r): r.width * r.height` becomes `Rect(width: w, height: h): w * h`, which is as long and has more names.
- For **testing fields** it is real but rare, 100 places, 87 of them in the compiler:

```pascal
if e is Unary(u) and u.op = "try" and u.operand is Call(c) then     { now }
if e is Unary(op: "try", operand: Call(c)) then                     { with patterns on fields }
```

After `is`, `and` does the same already. In a label it can't, so there the arm needs an `if` inside, and an `else` that repeats what the other arms do.

## What is special in Pasthon

`Circle(r):` names the whole record. In Haskell, F#, Scala, Gleam and Java it names the first field. So fields by order would give one form two meanings: `Rect(w, h)` would be
two fields and `Circle(r)` the record, and a record that gets a second field changes what its labels mean. The short form of Rust and Haskell, a field's own name alone, has the same trouble:
`Circle(radius)` is a name for the record already. What is left is a name and a colon, `Circle(radius: r)`, as a record is made.

## If it is built

- By name only, in any order; what isn't named is ignored, as in Scala and C#.
- In a field's place: a name, `_`, a variant, a constant. A field that is asked for a constant covers nothing for `E0602`, so another arm has to take the rest.
- In a `case` label and after `is`, in every place where a pattern stands now.
- No `let Point(x: a, y: b) := p`: `p.x` says it.

## Recommendation (Claude)

Don't build it now. Where functional languages need it, Pasthon has the variant's name, and the 100 places where it helps are nearly all in the compiler. A program that goes
through trees of its own would gain most: that would be the reason to take it up again. A guard, `Circle(c) if c.r > 10:`, is a question of its own, and wasn't counted.
