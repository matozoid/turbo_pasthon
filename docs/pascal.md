# Pasthon next to Turbo Pascal and Free Pascal

Where Pasthon differs from Turbo Pascal 7.0 and Free Pascal 3.2.2, and whether it has to (#466).

Pascal's side is from Borland's *Language Guide* and *Programmer's Reference* (1992) and Free Pascal's *Reference guide*,
and what is marked *(run)* was run with `fpc -Mtp` and `fpc -Mobjfpc`. There is no Turbo Pascal here to run: `-Mtp` is
Free Pascal's imitation of it. "No reason on record" means that neither SPEC nor docs/issues.md gives one.

## Without need, or without a reason on record

| | Pascal | Pasthon | |
|---|---|---|---|
| A whole number where a `Real` is expected | `r := 5`, `r * 2` *(run)* | `E0300`, `E0305`: `5.0`, `r * 2.0` | No reason on record. A literal does take another integer type, `let b: Byte := 5`. That variables aren't converted is SPEC §1, rule 2. |
| An exponent without a point | `7E-2` | `E0007`: `7.0e-2` | No reason on record. `7e-2` can be nothing but a real. |
| The object of a routine | `Self` | `this`, and `This` for its type | No reason on record. |
| Between groups of parameters | `(a, b: T; c: U)` | `(a, b: T, c: U)` | No reason on record. |
| What a message says of Pascal's own words | | "unknown name" for `ord`, `chr`, `succ`, `nil`, `exit`, `result`, `longint`; "expected an expression" for `//`, `(*`, `+=` | Not a rule of the language, but a repair that isn't named. |

## The same text, another value

Both compile the text, and it means something else. In Pascal `not` binds tightest, `and` is on the level of `*`, `or` and
`xor` on that of `+`, and the comparisons are lowest. In Pasthon (SPEC §9.1) `or`, `xor`, `and` and `not` stand below the
comparisons, in that order.

| Text | Pascal *(run)* | Pasthon |
|---|---|---|
| `i + 2 and 3`, `i` is 6 | `i + (2 and 3)`, 8 | `(i + 2) and 3`, 0 |
| `1 or 2 xor 3` | `(1 or 2) xor 3`, 0 | `1 or (2 xor 3)`, 1 |
| `a or b = c`, `true`, `false`, `false` | `(a or b) = c`, false | `a or (b = c)`, true |

- The order itself has a reason: `x >= 0 and x < width` needs no parentheses, which it does in Pascal. SPEC doesn't say so.
- The first two lines are written nowhere in compiler/, std, lib, tools and examples (254 files). They could need parentheses.
  The third can't: it is how `and` and `or` are always written.
- `shr` of a negative number brings in zeros in both, `div` and `mod` truncate toward zero in both, and `(flags and 1) = 0`
  means one thing in both.
- `round(2.5)` is 3 here and in Turbo Pascal (half away from zero), and 2 in Free Pascal *(run)*.

## Different, with a reason

A section or an issue has the reason. One that names only a rule of SPEC §1, or nothing, is what follows from it as read for
this comparison, not a decision on record.

| Pascal | Pasthon | Why |
|---|---|---|
| `begin`, `end`, `;` | indentation | SPEC §1, rule 7. `pass` and `else:` of a `case` follow from it. |
| Upper and lower case are one | they are two | The first letter shows the kind of a name (§2.5). |
| `interface`, `implementation`, `forward` | `export`, any order | A declaration stands once (§3.4). |
| Global variables | none | Contracts can be seen (rule 3). |
| `var` in the declaration only | also in the call | Rule 3 (§6.3). |
| `x: T` with `const` for a parameter that isn't changed | only for C | A value parameter is a copy already (§6.2). |
| `Unit.Name` | `Unit::Name` | #295 |
| `'text'`, `#13`, `''` | `"text"`, `\r`, `\'` | A `Char` and a `String` are two types, and nothing is converted. |
| `s + t`, `writeln(a, b:5)` | `"{a}{b:5}"` | One way to write it (§2.8). The `:5` and `:8:2` are Pascal's. |
| `Ord(x)`, `Chr(i)` | `Integer(x)`, `Char(i)` | #69. Both are casts in Pascal too. |
| `Succ`, `Pred`, `Low`, `High` | `inc(var x)`, `dec(var x)`, `for x in Color` | No program needed them. |
| Subranges, `array[1..9]` | `Array[T, N]`, `List[T]`, from 0 | #241: unused in 239,000 lines. |
| `set of T` | `BitSet[T]`, `Set[T]` | The operators and ranges are Pascal's. |
| `S[1]` | `s.iter()`, `s.slice(a, b)` | UTF-8 (§4.5.1). |
| Bare members, `Red` | `Color.Red`, bare in a label | Two enums can both have a `Red`. |
| `(A = 1, B = 5)` | `enum` with fields | #217 |
| Variant records, `with`, `goto`, `label` | unions; the rest is gone | Rule 2. |
| `nil`, `New`, `Dispose`, `p^` | `Option`, `new(x)`, `deref(r)` | Rule 8. |
| `try ... except`, `try ... finally`, `raise` | `Result`, `try e`, `defer` | Rule 2. |
| Classes, `virtual`, `inherited` | records, unions, traits | Rule 2. |
| Function name or `Result` as the result, `Exit(x)` | `return x` | Wirth's own later word, in Modula-2. |
| `case` that fits nothing goes on | `E0602` | Rule 5. |
| `continue` in a `repeat` | `E0506` | It would skip declarations that the condition uses (§7.4). |
| A control variable that is declared, and undefined after the loop | a new `let` in the loop | Rule 2. |
| Integer divided by integer with `/` | `E0305` | Nothing is converted (rule 2). |
| 16-bit (Turbo) or 32-bit `Integer` | 64-bit | Platforms of today. |
| Overflow wraps, unless `{$Q+}` | panics in debug builds | Rule 4. |
| `TList<T>`, `specialize` | `List[T]` | `<` stays a comparison only. |
| `{$...}` in comments | directives | A comment is never read (§2.3). |
| `inline`, `cdecl` after a routine | directives before it | #58 |
| Constants, types and routines inside a routine | `let`; top level only | `let` is a constant there (§5.1). For routines no reason is on record; lambdas take their place. |

## The same

`:=`, `=`, `<>`, `div`, `mod`, `shl`, `shr`, `xor`, `in`, `$FF`, `{ }`, `%101` (Free Pascal only); `if ... then ... else`, `case ... of` with
`1, 3..5:` and `else`, `for ... to`, `downto`, `for ... in`, `while ... do`, `repeat ... until`; bounds that are included and
evaluated once; `and` and `or` that stop early; `var` parameters and value parameters that the routine can change; `function`,
`procedure`, `record`, `const`, `type`, `uses`, `program`, `unit`, `external`; `inc`, `dec`, `abs`, `sqrt`, `sin`, `cos`, `exp`,
`ln`, `trunc`, `round`, `halt`, `concat`, `write`, `writeln`, `readln`, `break`, `continue`.
