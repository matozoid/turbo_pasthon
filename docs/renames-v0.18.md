# From v0.17 to v0.18

What a program has to change to go from release v0.17 to v0.18, and how. It grows with each change
until the release.

`NEW` is the `pst` of v0.18, with its `units/` and `lib/` beside it. All commands run in the
program's own directory. A program on an older release first goes to v0.17
(docs/renames-v0.17.md).

1. The program checks without errors with v0.17. Commit what it has.
2. `NEW check -r .`, and change what it names (below); `NEW query explain CODE` tells what a code
   means.
3. Run the program's tests.

## The language

- **A routine of the file goes before an imported one that fits a call as well** (SPEC §6.7). That was `E0510`, so
  nothing has to change. A routine that got another name for it can have the one that it should have; the imported
  one is called as `Unit::name(...)`.
- **The name of a constant in a `case` label is looked up as it is anywhere else** (SPEC §7.6). A type parameter of its
  name hides it, which is `E0605`: give one of them another name.
- **What a bound of an own `equals`, `compare` or `hash` asks for is looked up where two are compared** (SPEC §4.4), and
  not in the unit of the record. So a routine for it that this unit doesn't export no longer counts elsewhere: `=` is
  `E0305` there until it is exported.
- **What the language calls by itself is in the unit of its type, in one form** (SPEC §4.10). That goes for
  `toString`, `iter`, `entries`, `next`, `destroy`, `equals`, `compare`, `hash`, `plus`, `minus`, `times`, `divide`,
  `negate`, `contains`, `elementAt` and `setElementAt`. Any other routine of such a name gets another one. The check
  names each: `E0734` for another unit, `E0730` for another form.

  | v0.17 | v0.18 |
  |---|---|
  | `toString(this: List[Order])`, `toString(this: Color)` of another unit's `Color` | `toText(...)`, called by name; or a type of your own, `Orders = distinct List[Order]` |
  | `toString(this: Order, indent: Integer := 0)` | `toString(this: Order)`, and one of another name with the `indent` |
  | `compare(a, b: Pointer): CInt`, a callback for C | `byCount(a, b: Pointer): CInt` |
  | `compare(a, b: Color): Order`, for an enum or a union | another name: it never was the `<` of `Color` |
  | `contains(this: List[Node], n: Node)` | `n in nodes`, or another name |
  | `function divide(...)` in an `external` block | `symbol("divide") function divideC(...)` |
  | a trait that asks for `compare(this, key: Integer): Integer` | another name |
  | `next(var this: Reader): Result[Event, String]`, `next(this: ref Parser): Token`: not what a loop calls | `nextEvent`, `nextToken`; or the form of a loop, `Result[Option[Event], String]` |
  | `next(var n: Integer): Integer`, a counter | `bump`, `following` |
  | `Xml`'s `r.next()` | `r.nextEvent()` |

  An unexported `toString` or `iter` now also works in other units, as the operators did. Where `uses` gave two
  that fit, so `E0421` or `E0350`, there is one left.

- **A pattern can stand in a pattern** (SPEC §7.6, §9.1). Nothing has to change. Where a variant holds a union,
  one test or one `case` does what took two:

  | v0.17 | v0.18 |
  |---|---|
  | `if r is Ok(found) and found is Some(line) then` | `if r is Ok(Some(line)) then` |
  | `if x.getOr(JsonNull) is JsonArray(_) then` | `if x is Some(JsonArray(_)) then` |
  | `Ok(found):` with a `case found of` under it for `Some(line):` and `None:` | `Ok(Some(line)):` and `Ok(None):` |
  | `Err(e):` with `if e is BadSyntax(b) then` in it | `Err(BadSyntax(b)):`, then `Err(other):` for the rest |

  What a `case` over a union doesn't cover is now named as the labels to write: `Ok(_), Err(_)` where the
  message was `Ok[Integer], Err[String]`.

- **A constant may state its type** (SPEC §5.1): `Signature: List[Byte] = [137, 80]`, as a `let` does. Nothing has to
  change. A function that only gave a constant's value its type can go:

  | v0.17 | v0.18 |
  |---|---|
  | `Digits = bytes([48..57])` with `function bytes(set: BitSet[Byte]): BitSet[Byte]` | `Digits: BitSet[Byte] = [48..57]` |
  | `Missing = none()` with a function that gives an `Option[Integer]` | `Missing: Option[Integer] = None` |

- **A lambda for a procedure can drop a value** (SPEC §4.11): `each(lines, line => _ := puts(line.toCString()))`.
  Nothing has to change. A procedure that only called a function and dropped what it gave, for such a lambda, can go.

- **A union converts to a wider union that has all its variants** (SPEC §4.7): as the error of a `try`, in a `return`
  and an assignment, as an argument. Nothing has to change. Where a layer's error union held the union below it as
  one variant, it can name the variants themselves, and what reads it needs one `case`:

  | v0.17 | v0.18 |
  |---|---|
  | `LoadError = Unreadable | JournalError` | `LoadError = Unreadable | SyntaxError | Rejected` |
  | an arm for each variant that builds the wider error again | `Err(e): return Err(e)`, or `try` |

  Two calls that were told apart only by a union and a wider one, `show(e: ReadError)` and `show(e: LoadError)`,
  stay as they were: the one that takes the argument as it is goes first.
- **A variant converts to a union that has a union with it**, as deep as it goes (SPEC §4.7): with
  `LoadError = FileError | GraphError`, `let e: LoadError := UnknownTask(...)`. Nothing has to change; a function that
  only gave a variant the type of the inner union can go. A call that two routines take, one for the inner union and
  one for the outer, goes to the inner one, as it did.
- **New warnings**: `W0818` at a routine with the name of a field that holds a function, of a record of another unit
  (SPEC §6.6): give the routine another name. `W0819` at an exported type with the name of a type of `System`
  (SPEC §3.5): give the type another name.

- **`System` has `compare(a, b): Order` for integers, reals, `Char`, `String` and enums, and `plus`, `minus`, `times`,
  `divide` and `negate` for the number types** (SPEC §4.4). Nothing has to change; `<` and `+` don't call them.

  | v0.17 | v0.18 |
  |---|---|
  | `return if a.value < b.value then Order.Less else if a.value = b.value then Order.Equal else Order.Greater` | `return compare(a.value, b.value)` |
  | a private `sign(a, b: Integer): Order` | `compare(a, b)` |
  | a trait with `added(this, other: This): This`, as `Integer` couldn't have a `plus` | a trait with `plus`, and `a + b` |

  A program's own routine called `compare`, `plus`, `minus`, `times`, `divide` or `negate` for numbers or text was
  `E0734` already. A call `compare(a, b)` of two numbers that reached another routine through a conversion now
  takes that of `System`, which fits as written.

## The libraries

- **Routines of std and lib with the name of one that the language calls** have another one:

  | v0.17 | v0.18 |
  |---|---|
  | `x.toString(maxDecimals: 2)` of a `Real` (`Strings`) | `x.toRoundedString(maxDecimals: 2)` |
  | `n.toString(16)` of a `BigInt` (`Numbers`) | `n.toBase(16)` |
  | `rows.toString()`, `rows.toString(separator: ';')` (`Csv`) | `rows.toCsv()`, `rows.toCsv(separator: ';')` |
  | `e.toString(indent: "  ")`, `doc.toString(indent, declaration: false)` (`Xml`) | `e.toXml(indent: "  ")`, `doc.toXml(indent, declaration: false)`; `toString()` stays |
  | `s.toString(format)` (`Snippets`) | `s.toText(format)`; `toString()` stays |
  | `ui.destroy(widget)` (`Gtk`) | `ui.remove(widget)` |

  `rows.toString()` still checks: it now gives the text of the list, `[[a, b]]`. Search for it.

- **`wait` of `Sources` gives a `Result[List[Integer], Stopped]`** (SPEC §11.2, §14), as a job or a
  worker that was asked to stop no longer waits. In the main code it is always `Ok`. Where the positions
  are used, the check gives an error:

  | v0.17 | v0.18 |
  |---|---|
  | `while running do` and in it `let ready := wait([...])` | `while running and wait([...]) is Ok(ready) do` |
  | `let ready := wait([...])` in a routine that can fail with `Stopped` | `let ready := try wait([...])` |
  | `if 0 in wait([...]) then` | `if wait([...]) is Ok(ready) and 0 in ready then` |
  | `assert wait([...]) = [0]` | `assert wait([...]) = Ok([0])` |

  `_ := wait([...])` stays as it is, and no message points at it. In the main code that is fine. In a
  loop of a job or a worker it isn't: after a stop it no longer waits, so the loop goes round without
  end. Write `while ... and wait([...]) is Ok(_) do` there.
- **A stop ends more of what a job or worker waits for** (SPEC §11.2). Nothing has to change, but these
  now give an error there where they went on: the waits of `Net` and `readKey` of `Terminal`, with the text
  "the job or worker was asked to stop"; `fetch` of `Curl`, with curl's code 42; `run` of `Processes`,
  which ends its program. The questions of `Prompts` give `None`.
- **`interceptSignals` of `Signals` in a job or a worker is a panic.** Signals come to the main thread only. Call
  it in the main code.
- **What is read from JSON and XML is told by its type** (`Reflect`, `JsonCodec`, `XmlCodec`; SPEC §14). Two traits,
  `Decodable` and `Encodable`, take the place of the routines that were given along. First write each
  `...Reflect.pst` again with `NEW run tools/Reflect.pst -- UNIT.pst`, of v0.18. Then:

  | v0.17 | v0.18 |
  |---|---|
  | `JsonCodec::decode(text, with: decodeOrder[ref JsonCodec::Decoder])` | `JsonCodec::decode[Order](text)` |
  | `JsonCodec::decode(text, with: (d) => d.decodeList(decodeOrder[ref JsonCodec::Decoder]))` | `JsonCodec::decode[List[Order]](text)` |
  | `JsonCodec::encode(order, with: encodeOrder[ref JsonCodec::Encoder])` | `JsonCodec::encode(order)` |
  | the same three of `XmlCodec` | the same |
  | `order.toValue(with: encodeOrder[ref ValueEncoder])` | `order.toValue()` |
  | `ofValue(v, with: decodeOrder[ref ValueDecoder])` | `ofValue[Order](v)` |
  | `d.decodeList(item: ...)`, `d.decodeOption(item: ...)`, `d.decodeMap(item: ...)` | `List[Order].decode(d)`, `Option[Order].decode(d)`, `Map[String, Order].decode(d)` |
  | `e.encodeList(orders, item: ...)`, `e.encodeOption(...)`, `e.encodeMap(...)` | `orders.encode(e)` |
  | a codec of your own, `decodeDay[D: Decoder](d: D): Result[Day, String]` and `encodeDay[E: Encoder](e: E, x: Day)` | `decode[D: Decoder](from: D): Result[Day, String]` and `encode[E: Encoder](this: Day, into: E)`, both exported by the unit of `Day` |
  | a page of orders, `e.encodePage(p, encodeT: ...)` | `p.encode(e)` |

  The check points at each: `E0512` for `with`, `E0100` and `E0320` for the names that are gone.
  `E0700` says that a type has no `decode` or `encode`: the program has to use its `...Reflect` unit.
- **`run` of `Processes` looks for a name in `PATH`** (SPEC §14). A path without a `/` (on Windows without
  a `\`, a `/` or a drive) is no longer a file in the current directory but a program to look for in the
  directories of `PATH`, as a shell does; on Windows with `.exe` behind it, and no longer in the directory
  of the program or the current one first. One that isn't found is an `Err` ("tool: no such program in
  PATH") where `run` gave `Ok(127)`.

  | v0.17 | v0.18 |
  |---|---|
  | `run(path("tool"), ...)` for `./tool` | `run(path("./tool"), ...)` (Windows: `path(".\\tool")`) |
  | `run(path("/usr/bin/env"), ["git", ...])` | `run(path("git"), [...])` |
  | `run(x, ...) = Ok(127)` for a name that isn't there | `run(x, ...) is Err(_)` |

  Nothing points at it: a name that was meant as a file in the current directory now runs what `PATH`
  has of that name, or is the `Err`.
- **A program that `run` and `runForOutput` start has a process group of its own** (SPEC §14), on Windows a
  job object. Nothing has to change. A timeout and a stop now end what the program started too, so a
  shell command that was written `exec sleep 20` for that can be `sleep 20; echo late` again. At a
  terminal, a program that reads it (no `input`) gets it while it runs: Ctrl-C ends that program and what
  it started, and no longer this one, which goes on with the status -2. A program that should end at
  Ctrl-C while one of its children runs gives the child an `input`, as `Some(path("/dev/null"))`, or
  looks at the status.
- **`C` has `NullPointer`, `sizeOf[T]()` and `lend`** (SPEC §4.13). Nothing has to change. `cast[Pointer](0)`
  can be `NullPointer`, which fits a `Pointer`, a `Ptr[T]` and a `CString` and needs no `unsafe`, so a routine that
  was `unsafe` only for it no longer needs to be; outside `unsafe` the `E0902` of the cast names it, with a fix for
  a `Pointer`. A size made from a pointer, `cast[Integer](cast[Ptr[T]](0) + 1)`, is `sizeOf[T]()`. A list of numbers
  that was copied into memory of `malloc` for a call of C, and back, can be lent: `xs.lend(p => f(p))`. A routine of
  the program's own of one of these names goes first, as for any imported one.

## The tools

- **`pst fmt` breaks a chain of calls in parentheses before its dots** (SPEC §15.3), one call to a line, and keeps a
  chain that is written so; it no longer joins it. A list of more than ten items written one to a line stays so, and
  a `for` expression over a list literal that doesn't fit gets parentheses and a line for its `do`. Nothing has to
  change: `NEW fmt` on the program, once, gives the new layout. A chain that was split into `let`s only so that it
  could be broken can now be one expression, in parentheses.
