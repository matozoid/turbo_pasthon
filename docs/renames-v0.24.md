# From v0.23 to v0.24

What a program has to change to go from release v0.23 to v0.24, and how. It grows with each change until the release.

`NEW` is the `pst` of v0.24, with its `units/` and `lib/` beside it, as an absolute path. All commands run in the program's own
directory. A program on an older release first goes to v0.23 (docs/renames-v0.23.md).

1. The program checks without errors with v0.23. Commit what it has.
2. `NEW check -r .`, and change what it names (below); `NEW query explain CODE` tells what a code means.
3. `NEW fmt -r .`, and run the program's tests.

## The language

- **A `Boolean` is no longer `Ordinal`** (#543): `inc(var b)` and `dec(var b)` are `E0700`, and `BitSet[Boolean]` is `E0701`. Write `b := true`, `b := not b`, and `Set[Boolean]`.
- **A loop over a `Map` or `SortedMap` gives its entries** (#543), also with one variable. `for k, v in m` stays as it is.

  | Before | Now |
  |---|---|
  | `for k in m do` | `for k in m.keys() do`, or `for k, _ in m do` where entries are often removed: `keys()` then makes a new list |
  | `m.any(k => k = "a")`, and other routines of `Iterators` on a map | `m.keys().any(k => k = "a")` |
  | `m.entries()` | `m`: `for e in m do`, `m.any(e => e.value > 2)` |

  `NEW check` finds these, as an entry isn't a key and has no text: `for k in m do writeln("{k}")` is an error too. Only a loop that doesn't look at the item says nothing, and it does the same as before. `k in m` still asks for a key.
- **An own `compare` of a record or a `distinct` type gives the order alone** (#543), as it did for a union. `=` is that of the fields, unless there is an `equals`. **The compiler can't find this.** Look first at a type with a `hash` of its own and no `equals`: it was a key by its `compare`. Then look at each `compare` of your own without an
  `equals` beside it. Does it look at all fields? Then nothing changes. If not, and `=` was meant to go by it, add:

  ```pascal
  function equals(a, b: R): Boolean
      return a.compare(b) = Order.Equal
  ```

  A record with a `compare` and without an `equals` is now also a key for a `Map` or `Set` by its fields: `LocalDate` and the other types of `Time` are too.
- **`=` and `<>` between two `ref`s are `E0305`** (#544): write `sameRef(a, b)` for the same one, or `deref(a) = deref(b)` for equal values. Records, lists and `Option`s that hold `ref`s, and `r in refs`, compare as before.
- **Assigning to a parameter that is a `ref` is `E0340`** (#544), as the caller never saw it. Write `deref(p) := ...` to change the shared value, or `var at := p` for a variable of the routine.
- New: an index, `for`, `in`, `is` and `case` go through a `ref`, as the dot does (#544): `r[1]`, `for x in r`, `r is Some(x)`. `deref(r)[1]` stays right.
- **Parameters that are declared together need names too, `E0530`** (#543): `a, b: T` is the same as `a: T, b: T`. So `localDate(2026, 5, 27)` is `localDate(2026, month: 5, day: 27)`, and `s.slice(1, 3)` is `s.slice(1, stop: 3)`. A variable with the name of the parameter still needs none.
  `pst run tools/ApplyFixes.pst -- --pst NEW src` writes them all; then `pst fmt`. First put `anyOrder` in front of parameters of your own that mean the same in any order, as in `function nearest(anyOrder a, b: Point): Real`: calls of those stay as they are. In std these are `min`, `max`, `sameRef`, `gcd`, `hypot`, each `equals`,
  and `overlaps`, `overlap`, `abuts` and `gap` of `Interval`. Give the others good names before you let the fixes write them: they are in each call now.
- **Reading a value beside a call that changes it is `E0525`** (#543), as it was between the arguments of a call: `m + bump(var m)`, `"{x} {bump(var x)}"`. A method counts with all of its `self`: `self.day() + self.dice.random(10)`. Put the first or the second in a `let` before it. `and` and `or` are free.
- **A constant that calls a routine is no `case` label** (#543), `E0605`: its value isn't known when the program is compiled. Use `if`.
- New: bare enum members in the literal of a `List`, `Array`, `Set` or `Map` whose enum is known, and after `in`: `c in [Red, Blue]` (#543). A constant with the name of a member is the member there.
- New: the body of a lambda for a procedure can be a statement on one line: `(var n) => n := 0`, `x => if x > 0 then writeln(x)` without `else` (#543).
- New: a `case` label can be computed, `Size + 1:` (#543). Two labels with the same value are now `E0601` for named constants too.
- New: a field that all variants of a union have can be read and changed on the union, `task.name` (#543). A `case` whose arms all give the same field can go.
- New: a union can have all the operator routines that a record can, such as `plus` and `elementAt` (#543).
- New: `try` of a `Result` in the main code of a program ends it with the text of the error and exit status 1 (#543). A `run` procedure whose error is written as it is can go.
- New: `c[k]` can be changed in place if its type has `elementAt` and `setElementAt`, such as a `SortedMap`: `s["x"].add(2)` (#543).
- A routine `entries` of your own type is no longer called by a loop with two variables. What `iter` gives is taken apart.

## Names in std and the libraries (#537)

The compiler names every place, as no old form means something else now.

| Unit | Was | Is |
|---|---|---|
| `Files` | `makeDirectory(p)`, `makeDirectories(p)` | `p.makeDirectory()`, `p.makeDirectories()` |
| `System`, `Options`, `Numbers`, `Time`, `Calendars` | `compare(a, b)` | `a.compare(b)` (#543). A `compare` of your own may stay `compare(a, b: R)`; better is `function compare(self: R, other: R): Order`, so that all are called alike |
| `Lists` | `concat(xs, ys)` | `xs.concat(ys)`. Where the result goes back into `xs`, `xs.append(ys)` is faster (#543) |
| `Net` | `c.readText()` of a connection: one piece of what comes | `c.readPiece()`. For all that comes: `c.readAll()` |
| `Net` | `c.read(var into, max: n, timeout: 50)`, `c.write(bytes, timeout: 50)` | `timeout: Some(50)`, as the others have it |
| `Pcre2` | `re.replace(text, replacement: t)`: the first match | `re.replaceFirst(...)` |
| `Pcre2` | `matches`, `find`, `findAll` and `split` give their value, and panic where PCRE2 gives up | a `Result` (#535): `try re.matches(s)`, `if (try re.find(s)) is Some(m) then` |
| `Icu` | `locale(tag)`: an `Option` | `Locale.parse(tag)`: a `Result` |
| `Sqlite` | `[SqlInteger(42), SqlText("x")]`; also `SqlReal` and `SqlBlob` | `[42, "x"]` (#542): the value itself |
| `Sqlite` | `row[0] is SqlText(t)`, `SqlInteger(n)`, `SqlReal(x)`, `SqlBlob(b)` | `row[0] is String(t)`, `Integer(n)`, `Real(x)`, `List(b)`. `SqlNull` stays |
| `Zlib` | `r.read(count)` of a `GzReader`: a list | `r.read(var into, max: count)`: the number of bytes, 0 at the end. So `copy` takes one |
| `LibArchive` | `mtime` in seconds, as an `Integer` | an `Instant` |
| `Display` | `n.formatDuration()` of seconds, negative for unknown | `d.formatDuration()` of a `Duration`. For an unknown time the program writes its own text |
| `Cairo` | `loadDrawing`, `drawDrawing`, `Drawing` with `uses Cairo` | the same names, with `uses Rsvg` too (#551) |
| `Rsvg` | `s.drawDrawing(...)` gives nothing, and hides an error | an `Err[String]` (#551): `try s.drawDrawing(...)`, or `_ := s.drawDrawing(...)` to go on without the drawing |
| `Rsvg` | `s.drawDrawing(d, ..., rgb: Some(c), alpha: a)` | `s.beginGroup()`, `s.drawDrawing(d, ...)`, `s.endGroupAsMask(c, alpha: a)` (#551). Without `rgb`, `alpha` did nothing. New: `d.setStylesheet(css)`, for more than one colour |
| `Gtk` | -1 for none in `selected`, `selectedRow`, `selectRow` and `ask` | `None`, and `Some(i)` |

## Reading into records (#490)

`JsonCodec::decode`, `XmlCodec::decode`, `PostgresCodec::decode` and `ofValue` give a `DecodeError`, with all wrong values, where they gave a `String`. The compiler names every place but the last two of these.

- Run `tools/Reflect` again for each unit with a `reflection()`.
- `try decode[T](text)` in a function whose errors are texts: `try decode[T](text).message()`, with `uses Reflect`. Where `e` was used as a text: `"{e}"`.
- A `decode` of your own: `Result[T, DecodeError]` in place of `Result[T, String]`. `Err(from.failure("..."))` stays. `from.required(x, name: "n")` is gone: see the `Collector` in `std/Reflect.pst`, or let `tools/Reflect` write it.
- A `Decoder` of your own: its reads give a `DecodeError`, `failure` too (`wrongValue(message)`), and it needs `level` and `goPast`. A text that is broken is `Unreadable(message: "...")`.
- A field that is given twice is wrong. The last one counted before, silently. In XML that goes for an element that comes twice where the record has no list.
- The texts are others: `items[2].price: expected a number, found a text`. Look for a program or a test that compares them.

## What does something else (#535)

- **A path with a NUL character** is an `Err` in every routine of `Files`. It was the path up to the NUL.
- New: `maxBytes` for `readText`, `readBytes`, `readAll` and `readAllBytes` of `Files`, and for `readAll` of `Net`. Use it for what
  comes from others.
