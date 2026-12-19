# From v0.14 to v0.15: calls with the dot, procedures that can fail, distinct types

What a program has to change to go from release v0.14 to v0.15, and how. Nearly all of it
the compiler's own fixes do.

`NEW` is the `pst` of v0.15, with its `units/` and `lib/` beside it, and `TP` the checkout of
v0.15. All commands run in the program's own directory, with absolute paths for the two. A
program on an older release first goes to v0.14 (docs/renames-v0.14.md).

`TP` has to be that release's own checkout, as a later `tools/` needs a later compiler:
`git clone --depth 1 --branch v0.15 https://github.com/matozoid/turbo_pasthon TP`.

1. The program checks without errors with v0.14. Commit what it has, so that the changes can
   be read and undone.
2. Change the texts of a generator that writes Pasthon, and generate its files again at the
   end: a fix doesn't look in a string, such as `"    add(var xs, {x})"`.
3. Rename what has another name in std: `NEW run TP/tools/Rename.pst -- --pst OLD
   TP/docs/renames-v0.15.md .`, with `OLD` the `pst` of v0.14. Run it once.
4. Apply the fixes: `NEW run TP/tools/ApplyFixes.pst -- --pst NEW .` It prints what is left to
   do by hand; `NEW query explain CODE` tells what a code means.
5. `NEW fmt -r .`, as many calls fit on a line again, then `NEW check -r .` and the program's
   tests.
6. Give the program's own routines a `this` (below). It can be done later, unit by unit.

## The language, std and lib

| v0.14 | v0.15 | By |
|---|---|---|
| `Net.connect(host, 80)`, a name of a unit | `Net::connect(host, 80)` | the fix of `E0127` |
| `add(var xs, 3)`, `length(xs)`, `name(p)`, `readAll(f)`, `iter(xs)` | `xs.add(3)`, `xs.length()`, `p.name()`, `f.readAll()`, `xs.iter()` | the fix of `W0809` |
| `x.sqrt()`, `n.half()`, where the routine has no `this` | `sqrt(x)`, `half(n)` | the fix of `W0809` |
| `function save(d: Doc): Result[Done, String]`, also in a trait and as a function type | `procedure save(d: Doc): Err[String]` | the fix of `W0811` |
| `Name = wrapper` with a field `text: String` under it | `Name = distinct String`, and `n.value` for `n.text` | the fixes of `W0812`, and of `E0320` in other files |
| `e.error` of an `Err`, `Err(error: x)` | `e.value`, `Err(x)` | the fix of `E0320` |
| `File = record` with a `destroy` | `File = resource record` | the fix of `W0813` |
| `any(iter(xs), x => x > 0)`, `for i, x in enumerate(iter(xs)) do` | `xs.any(x => x > 0)`, `for i, x in xs.indexed() do` | the fix of `W0809`, and then that of `W0814`, which takes out the `.iter()` that isn't needed |

A routine is called with the dot always, unless it has no clear single object or is
mathematics (SPEC §2.5). Its declaration says which: the first parameter is named `this`
(SPEC §6.6). Without the dot stay:

- what makes something: `open(path)`, `parse(text)`, `deque()`, `path("a")`, `ofHex(s)`;
- what takes equals: `max(a, b)`, `swap(var a, var b)`, `concat(a, b)`, `between(a, b)`;
- printing: `writeln(x)`, `write(x)`;
- mathematics: `abs(x)`, `sqrt(x)`, `round(x)`, `gcd(a, b)`, `isNan(x)`, `inc(var n)`;
- memory and C: `new(x)`, `deref(p)`, `addr(var x)`, `isNull(p)`.

`b.size` is the field and `b.size()` the routine (SPEC §6.6), so that `keys(m)` becomes
`m.keys()`, and `children(e, "a")` of `Xml` `e.children("a")`, by the same fix.

An argument no longer needs its name because it has the type of `this` (SPEC §6.4):
`s.find(part: "x")` can be `s.find("x")`, and `a.copyFile(newPath: b)` `a.copyFile(b)`. The
names may stay, and no fix takes them out. `s.replace("o", replacement: "0")` still needs its
second one, as `target` in the parentheses has the same type.

A routine that can fail and gives nothing is a procedure with an `Err` (SPEC §6.1). The fix of
`W0811` also takes the `return Ok(Done)` at the end away, makes any other a `return` and writes
`try f()` for `return f()`. A call still gives a `Result[Done, String]`, so no caller changes.
The fix leaves a function alone in which a `return f()` stands inside an expression. `W0811` is
a warning in this release, and is an error in the next.

What a distinct type holds is always called `value`, and is never private (SPEC §4.4): `W0812`
says so where the field of a `wrapper` is, and `NEW check -r .` before step 4 shows which. Make
such a type a `record` if other units shouldn't see the field. A `wrapper` whose field has a
default or a directive isn't changed: make it a `record` too. `W0812` and `W0813` are warnings
in this release, and the old forms are errors in the next.

## Renamed

| Unit | Old | New | Kind | Rule |
|---|---|---|---|---|
| System | enumerate | indexed | routine | it gives `Indexed[T]` values, and changes nothing |
| System | EnumerateIterator | IndexedIterator | type | the iterator of `indexed` |
| System | toChars | iter | routine | a `String` has an `iter` as other types do; `for c in s` and `s.any(...)` need neither |

## Changes to do by hand

| Where | Old | New | Why |
|---|---|---|---|
| a call that names the first parameter | `maximize(l: x)` | `x.maximize()` | it is `this` now (`E0511`, `E0512`) |
| a routine of the program like one of std | `sort(this: List[T]): List[T]` | `sorted(this: List[T]): List[T]` | `System` has a `sort` that changes the list (`E0835`) |
| what uses the number of a routine in the list below: `f.writeAll(s) = Ok(5)`, `let n := try f.writeAll(s)`, `.getOr(0)` | `Result[Integer, String]` | `Result[Done, String]` | the number said nothing: it was always 0, or the count that the caller gave (`E0300`, `E0305`, `E0511`) |
| a function that passes such a result on, `return f.writeAll(s)` | `function writeFile(...): Result[Integer, String]` | `procedure writeFile(...): Err[String]` with `try f.writeAll(s)` | the types differ (`E0300`) |
| a result that is printed, `writeln(f.close())` | `Ok(0)` | `f.close() is Ok(_)` | `Done` has no text (`E0700`, `E0421`) |
| an own `Decoder` of which `readNull`, `beginRecord`, `beginList`, `skip` or `unknownField` gives a number | `function skip(this: ref D): Result[Integer, String]` | `procedure skip(this: ref D): Err[String]` | the trait of `Reflect` says so (`E0700`) |
| a trait with a field that a `wrapper` had, `name: String` | `Name = wrapper` | `Name = record`, or `value` in the trait | the field is called `value` now (`E0700`) |
| `TypeKind.Wrapper` of `PasthonSource`, `Kind.Wrapper` of `Reflect` | `Wrapper` | `Distinct` | the word (`E0100`) |
| `Iterable` of `Collections`, written with its unit | `Collections.Iterable[I]` | `Iterable[I]` | it is in `System` (`E0100`) |
| type arguments written at a call of a routine over an iterator | `collect[Integer, ListIterator[Integer]](it)` | `it.collect()` | the routines take any `Iterable`, with a type parameter more |
| an own `indexOf` for any `List[T]` | `indexOf[T: Equatable](this: List[T], x: T): Integer` | take it out, and write `is Some(i)` for `>= 0` | it fits as well as the one that `System` has now (`E0510`); one for a type, such as `List[String]`, goes first and may stay |
| an own `count` with a test for anything that gives items | `count[T, J: Iterator[T], C: Iterable[J]](this: C, f: function(T): Boolean): Integer` | take it out | as above; one for any `List[T]` goes first |
| an own `toSet` for anything that gives items | `toSet[T: Hashable, J: Iterator[T], C: Iterable[J]](c: C): Set[T]` | take it out, and call `c.toSet()` | as above; one for a `List` goes first |
| an own routine that a local variable has the name of | `x.half()`, beside `let half` | `function half(this: Integer)` | without the dot the name is the variable (`W0809` without a fix) |

`_ := try f.close()` may stay, and can be `try f.close()`. These gave a `Result[Integer, String]`
and now give a `Result[Done, String]`:

| Unit | Routines |
|---|---|
| `Files` | `close`, `writeAll`, `writeBytes`, `writeRaw`, `changeDirectory`, `removeFile`, `makeDirectory`, `removeDirectory` |
| `Processes` | `openUrl` |
| `Binary` | `skip`, `seek` (`r.position()` says where it is) |
| `Net` | `closeWrite`, `close`, `send` |
| `Terminal` | `leaveRawMode` |
| `Reflect`, `JsonCodec`, `XmlCodec` | `readNull`, `beginRecord`, `beginList`, `skip`, `unknownField` |
| `Cairo`, `Curl`, `Gtk`, `LibSecret` | `writePng`; `saveTo`; `snapshot`; `store` |
| `LibArchive` | `addFile`, `addDirectory`, `addSymlink`, `close`, `writeArchive` |
| `Zlib` | `write` and `close` of a `GzWriter`, `writeGzip` |

These fields of std and lib are `value` now, by the fix of `E0320`:

| Unit | Types |
|---|---|
| `System` | `Err` (`error`) |
| `Terminal` | `Control` (`letter`), `FunctionKey` (`number`), `Unknown` (`bytes`) |
| `Reflect` | `ReflectList` (`items`) |
| `Json` | `JsonNumber` (`text`), `JsonArray` (`items`), `JsonObject` (`members`) |
| `Toml` | `TomlArray` (`items`), `TomlTable` (`members`) |
| `Xml` | `EndTag` (`name`), `Doctype` (`text`) |
| `Gumbo` | `Text` (`text`) |
| `Md4c` | `Text`, `CodeSpan`, `Html`, `HtmlBlock` (`text`), `Emphasis`, `Strong`, `Strikethrough` (`children`), `Paragraph` (`inlines`), `BlockQuote` (`blocks`) |
| `OAuth2` | `Granted` (`token`) |

A unit that tools/Reflect wrote is made again with the one of v0.15.

A program has such functions of its own too: one that ends with `return Ok(0)`, whose number no
caller uses, becomes a procedure as well. No warning finds those.

## The program's own routines

Where one is about its first parameter, call that `this`, in the declaration and the body:
`function name(this: Person): String`. `NEW check` then warns at each call that is still
plain, and step 4 changes them. `W0809` is a warning in this release, and is meant to be an
error in the next.

- The first parameter is about the object if the call reads as a question to it, a part of
  it, or a change of it. Two that play the same part (`a, b: T`) are equals.
- A record of which the routines change it through `var` gets `var this`.
- In a trait `this` is there already.
- A first parameter `n: ref Node` becomes `this: ref Node`. Where the routine uses only what is in
  the node, `W0815` then says so, and step 4 writes `this: Node`, or `var this: Node` if it changes
  it; `n.f()` stays as it is.
- A routine can't have the name of a field that holds a function, for the same record and in
  one unit (`E0836`): rename the one that isn't exported, or else the routine.
