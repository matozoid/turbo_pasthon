# Writing Pasthon: common mistakes

A checklist for people (and AI assistants) who know other languages and are new to Turbo
Pasthon. Pasthon is Pascal with indentation instead of `begin`/`end`; when unsure, write it
the way Pascal would, not the way Python, C or JavaScript would. `docs/spec.md` in the repository is the full
reference; `pst query explain CODE` explains an error code.

## Files and units

- A file starts with `program Name` or `unit Name`, and `Name` is the file name without
  `.pst` (`E0105`).
- `writeln`, `write` and `readln` come from `IO`: write `uses IO`. `readln()` gives a
  `Result[Option[String], String]`: `Ok(None)` at the end of the input, `Err` when it can't
  be read (`let line := try readln()`). All of the input at once is `try stdin().readAll()`, from
  `Files`; bytes go in and out with `stdin().readAllBytes()` and `stdout().writeBytes(bytes)`, not through C or `/dev/stdin`. Text helpers (`split`, `toLines`, `join`, `trim`, `find`,
  `Integer.parse(text)`) come from `Strings`; `sqrt` from `Math` (`abs`, `min`, `max` and
  `clamp` are in `System`: `x.clamp(0, high: 9)` keeps `x` between two bounds, of which the first may not be more); files and directories from `Files`, `args()` and `env` from `Env`, running
  programs from `Processes`. Only `System`, `Lists`, `Maps`, `Sets`, `Options` and `Iterators` are
  there without `uses`. All units go in one `uses`, with
  commas: `uses Files, IO, Paths` (`E0044`). What a unit offers, of std, lib
  or your own: `pst query symbols Strings`. Don't you know which unit has it? `pst query find sorted map`
  searches the names and comments of std and lib, and `pst query units` lists the units.
- `args()` holds the arguments without the program's name: the first is `args()[0]`.
- Options, arguments and subcommands are read with `Args` (`Command`, `parse`, `usage`). Does the
  program do its main thing with words, and have a few commands beside it (`runner [TASK...]`,
  `runner list`)? Then it is one `Command` with both `arguments` and `commands`, not a look at the
  first word.
- Does the program take the whole terminal, as an editor or a pager? Then it writes
  `enterAlternateScreen()` of `Terminal` at its start and `leaveAlternateScreen()` in a `defer`, so that
  the shell's lines come back; not escape codes of its own. A program that prints lines doesn't.
- A file or directory is a `Path` (`uses Paths`), not a `String`: `path("data.txt").readText()`,
  `dir.resolve("a.txt")` to join, `p.name()` and `p.parent()` for its parts, and
  `"{p}"` or `p.toString()` to write one (`"{x}"` uses the `toString` of any type that has one;
  an enum without one writes the name of its member). Text from outside (an argument, an
  environment variable, a config file) becomes a `Path` where it comes in: `path(args()[0])`.
  Is the whole file wanted at once? Then `p.readText()` or `p.readBytes()`, and `p.writeText(text)`
  or `p.writeBytes(data)` for a whole new one, not `open` and `readAll` in a routine of your own.
  Does it come from others, as an upload or an answer over the network? Then give a limit: `p.readText(maxBytes: Some(10_000_000))`.
  `open` and `create` give a `File` for reading or writing in pieces, `seek`, a lock or appending.
  `listDirectory` gives names, not paths, of one directory. Every file below a directory, however
  deep? Then `try for entry in dir.walk() do`, with `entry.path` and `entry.info.kind`, not a
  routine that calls itself for each directory. The optional files of `Processes::run` are
  `Option[Path]`: `output: Some(path("out"))`. Is what the program writes wanted as a text? Then
  `let r := try runForOutput(path("git"), ["status"])`, with `r.status`, `r.output` and `r.errors`,
  not a file to read back. A parameter or variable named `path` hides
  the function `path`: name it otherwise, or write `Paths::path(...)`.
- Whole numbers of 16, 32 or 64 bits in those bytes, in either order: `data.byteReader()` of `Binary` reads them (`try r.readUInt16Le()`),
  and its writer makes them. No shifting of your own.
- Is what the program draws to be printed or sent, as a report, a label or a chart? Then it draws with
  `Cairo` on `createPdf(file, 595.28, height: 841.89)`, sizes in points, with `showPage()` between pages and
  `try pdf.finish()` at the end: the text stays text, and lines are sharp. Is it to be shown in a window, or are
  its pixels read or blurred? Then it is a `surface`. Not a `surface` with a high `scale` painted on a page.
- A name can be written after its unit and `::`: `Paths::path("x")`, `Net::Address`,
  `Terminal::Stream.Output`. It has to be where two units in `uses` have the name (`E0110`)
  or something nearer hides it. A dot is for what is in a type or a value (`Color.Red`,
  `p.x`); after a unit it is an error (`E0127`).
- `System`, `Lists`, `Maps`, `Sets`, `Options` and `Iterators` are in every file. So no unit of yours has one of these
  names (`E0114`), and an exported type named as one of theirs (`Order`, `Entry`, `Pair`, `Done`) has to be written with its unit in every other file (`W0819`). Name it for what it
  is in your program: `Request`, not `Order`.
- Your own routine goes first where an imported one fits the call as well: write `describe(x)` for
  yours and `Shapes::describe(x)` for the other. No new name or prefix for yours is needed.
- Does the language call the routine by itself? These are `toString` (`"{p}"`), `iter`
  and `next` (`for`), `destroy`, and the operators' `equals`, `compare`, `hash`, `plus`, `minus`, `times`,
  `divide`, `negate`, `contains`, `elementAt` and `setElementAt` (SPEC §4.10). Then it stands in the
  unit of its type, in the one form that is called, and works in each unit, also without
  `uses Paths` and unexported. Does it take another parameter, give something else, or is the type
  of another unit, as `List[Purchase]` is of `Lists`? Then it gets another name:

  ```pascal
  function toString(self: Purchase): String               { beside Purchase: for "{purchase}" }
      return "{self.item}: {self.count}"

  function toTable(self: List[Purchase], width: Integer): String  { a name of its own }
      return (for p in self do "{p.item:width} {p.count}").join(separator: "\n")
  ```

  A callback for C's `qsort` is `byCount`, not `compare`. A call by name, `p.toString()` or
  `p.name()`, needs the unit in `uses`.
- Declarations go in indented `type` and `const` blocks, one record field per line:

  ```pascal
  type
      Color = (Red, Green, Blue)
      Point = record
          x: Integer
          y: Integer
      Shape = Point | Circle
  ```

- Is a constant's value of the type you mean by itself, as in `Max = 100` and
  `Days = ["mon", "tue"]`? Then write only the value. Is it another type than it looks, as bytes, a
  `Set`, a `BitSet`, an empty `Map` or an `Option`? Then write the type after the name, as for a `let`,
  and no function around the value to give it one:

  ```pascal
  const
      Signature: List[Byte] = [137, 80, 78, 71]
      Digits: BitSet[Byte] = [48..57]
      Missing: Option[Integer] = None
  ```

- What a unit declares is private to it. `export` goes before each type, field, constant and routine
  that others may use, not before `type` or `const` (`E0054`). Tests stand in the unit or program itself, and
  `pst test FILE` runs them, but not those of the units it uses: `pst test DIRECTORY` runs those of every file in it. A relative
  path in a test starts at the file's directory, and under `pst run` at the current one. `assert` is a statement:

  ```pascal
  unit Rooms

  type
      export Room = record
          export name: String
          doors: Integer := 1

      { From 1 to 5: only `level` makes one. }
      export Level = record
          number: Integer

  export function level(number: Integer): Result[Level, String]
      if number < 1 or number > 5 then return Err("no level {number}")
      return Ok(Level(number: number))

  test "levels"
      assert level(5) is Ok(_)
      for n in [0, 6, -1] do
          assert level(n) is Err(_), "{n}"
  ```

- Does a test need the value in a `Result` to go on, as what its setup reads or makes? Then it
  takes it with `try`, as a procedure that can fail does, whatever the error's type: an `Err` fails
  the test there and shows the error. Is the failing, or not, what is tested? Then `assert`:
  `assert level(9) is Err(_)`. Not `assert x is Ok(v)` only to have `v`, which `assert` can't name.
  Which error it is, is `assert level(9) = Err("too high")`; of a part of its text, take it first:
  `let text := if level(9) is Err(e) then e else ""`.
  A test that needs files gets a new, empty directory of its own from `tempDirectory()` of `Files`:

  ```pascal
  test "a saved room loads"
      let dir := try tempDirectory()
      defer _ := dir.removeTree()
      try saveRoom(dir.resolve("hall"), Room(name: "hall"))
      assert (try loadRoom(dir.resolve("hall"))).name = "hall"
  ```

  It takes the value of an `Option` too, and `None` fails the test: `let first := try xs.first()`.
  Outside a test, `try` of an `Option` needs a routine that gives an `Option`, or whose error can be `None`: `: Err[None | String]`.
- What does a test check? A value: compare it whole, `assert total(cart) = 12`,
  `assert report = """` with a text block, `assert decode(file) = Ok(picture)` with a record. A
  failed comparison shows both sides in `pst test`, the lines where two texts differ, and a record
  without `toString` by its fields, so it needs no message that repeats them, nor a `toString` only
  for the test. A variant, `assert level(n) is Err(_)`: then a message says what was tested, as
  `"{n}"` above.
- May other units make any value of a record? Then export its fields, and they write `Room(name: "hall")`.
  Are some values wrong (a level of 9)? Then leave a field without a default private, and export a
  function that checks and gives a `Result`, as `level` does: no other unit can make a `Level`
  (`E0330`). There are no types such as `1..5`. The field of a distinct type is never private, so
  anyone can write its values.
- A program's top-level statements are its main code; there is no `main` routine. `try` of a `Result` there ends the program with
  the text of the error and exit status 1: `let text := try path(args()[0]).readText()`. That does for a script. An
  `Option` can't be tried there: `if ... is Some(x) then`.
  Should the name of the program stand before the error, or another status be given? Then the work is a procedure:

  ```pascal
  procedure run(): Err[String]
      write(try path(args()[0]).readText())

  if run() is Err(e) then
      writelnError("show: {e}")
      halt(1)
  ```

  A `var` or `let` at the top level isn't seen in a routine (`E0103`): there are no global variables. Do several
  routines add to one thing, as a count of problems? Then it is a record that each takes as `var self`:
  `report.checkAge(entry)`. So the routines between pass it on too: a count can't be kept behind their backs.
  A value that never changes is a `const`, which every routine sees.
- Is data loaded once at start and then only read, in many places? Then it is a `const` too, whose value calls the
  routine that loads it: `LoadedPresets = loadPresets()` and `AllPresets = LoadedPresets.value()`, in the unit it is about. It is
  loaded at its first use, once for all threads. Let the program ask `if LoadedPresets is Err(e)` at start. Should a test
  give other data? Then the routine takes it as a parameter.
- Is there a fixed table of functions, as commands by name? Then it is a `const` with the functions written in it, each as a
  routine's name or a lambda: `Commands: Map[String, function(Integer): Integer] = ["double": twice, "negate": n => -n]`. Does one
  of them keep something that changes, as a counter? Then a routine makes the table where it is used, with the counter in a
  `ref`: a constant holds no `ref`, and no function that a call gives, as `counter()` (`E0819`).
- A unit in another directory: `uses Sprites from "gfx"`, a path relative to the file it is
  written in (`"../gfx"` from a sibling directory). There is no search through
  subdirectories: every file names where its units are.
- A unit from a git repository: `uses Yaml from
  "https://github.com/someone/pasthon-yaml@v1.0"`, always with the scheme (`https://`,
  `file://`) and a tag or commit after `@`. Its constants unit (the `Deps` of
  `uses Deps, Yaml from Deps::Yaml`) needs a name of its own: unit names are global in a
  program.
- No `#ifdef`: a unit that differs per platform is one file per target, `OS.linux.pst` and
  `OS.windows.pst`, each starting with `unit OS`.

## Expressions first

`if`, `case` and `for` give values. Write that where a statement would only fill a
variable; `pst check` warns about the statement, with a fix (`W0801`, `W0806`):

```pascal
let kind := if n > 9 then "long" else "short"
let label := case item.status of
    Active: "on"
    Discontinued: "gone"
    else: "unknown"
let names := for p in people do p.name
let adults := for p in people do if p.age >= 18 then p.name
```

Not `var kind := ""` and an `if` that assigns it, nor `var names: List[String] := []` and a
loop with `names.add(p.name)`.

Does a branch need statements before its value, or before it leaves? Then it is a block below
its label, `then` or `else`, whose last line is the value, or `return`, `continue` or `break`:

```pascal
let entry := case entryOf(found) of
    Some(e): e
    None:
        skipped.add(found.toString())
        continue
let size := if n > limit then
    let pages := (n + PageSize - 1) div PageSize
    pages * PageSize
else n
```

Not an `if found is None then` before the `case` that asks a second time, nor a `var` that the
arms fill. Do the branches only do things, with no value for a variable? Then write the
statement. A block of more than ten lines is a routine of its own, called in the branch.

Does the item of a `for` expression need statements first, or is it at times left out or the end
of the list? Then the body is a block below `do`, whose last line gives the item; `continue` leaves
it out and `break` ends the list. A `case` can be the body, each arm giving the item as the body
does (an `if` without `else` there leaves it out too), and a branch of its `if` a block:

```pascal
let entries := for line in lines do
    let parts := line.split(separator: "=")
    if parts.length() <> 2 then continue
    Entry(key: parts[0].trim(), value: parts[1].trim())
let sizes := for f in files do case f.fileInfo() of
    Ok(info): info.size
    Err(_): continue
```

Not `var entries: List[Entry] := []` and a `for` statement that adds to it. Is the item one
expression? Then it stays on the line: `for p in people do p.name`.

An expression goes over several lines only in brackets. A chain of calls, one step a line,
is put in parentheses; a line that starts with a dot outside them is `E0041`. `pst fmt`
breaks a chain that is too long so, and keeps one written so:

```pascal
return (
    oscillators
        .mixed(levels: levels)
        .enveloped(envelope)
        .filtered(filter, rate: rate)
)
```

Not a `let` for each step only to make lines short.

## Statements

- Must something be undone or closed, whatever happens? Then `defer` on the line after it was made: `let dir := try tempDirectory()`, `defer _ := dir.removeTree()`. It runs where its block
  ends, also by `return`, `try`, a panic or `halt`. A signal, as of Ctrl-C, ends a program without that, unless it takes the signal itself (`Signals`).
- `if c then`, `while c do`, `for x in xs do`, `for i := 1 to n do` (`downto` to count
  down). Not `elif`: write `else if`. An empty body is `pass`.
- One call, assignment, `try`, `return`, `break` or `continue` can stay on that line:
  `if n = 0 then return 0`, `else f()`, `for x in xs do writeln(x)`. Anything else starts a
  block. Are both branches that short? Then one line can have both: `if ok then save() else warn()`.
  After a block, `else` starts a line.
- `:=` assigns, `=` compares, `<>` is "not equal". `x = 1` on its own line is `E0047`.
- No `+=` or `++`: `inc(var x)`, `inc(var x, n)`, `dec(var x)`. They work on any ordinal
  type, so `inc(var color)` moves an enum to its next member.
- Comments are `{ ... }` only. `#` and `//` are errors. They nest, so a comment that
  mentions a lone opening brace runs on to some later closing one: write braces in pairs in
  a comment (`` `{ ... }` ``), or name them in words.
- A comment is text with two forms: a name or other code stands between backticks, and an example stands four spaces further in, below an
  empty line. It is no Markdown: no ``` fences, `**`, headings or links.
- `let` can't be assigned again; `var` can. `var x := 0` infers the type. A parameter can be
  assigned too, and the caller's value stays: `n := n div 2`, not a `var` that copies it (`W0803`).
  Is a field to be changed, as a list in `self`? Then change it there, and pass `var self.buffer`, also
  to a routine of another field, `self.history.apply(var self.buffer, key)`: not a `var` that copies
  it and is put back, which copies the whole list at each change while both hold it (`W0821`). The same goes for what an
  `Option` holds: `if self.store is Some(var l) then l.add(x)`, not a copy that goes back with `self.store := Some(copy)`.
- An unused `let`, `var` or loop variable is an error (`E0206`): name it `_`, as in
  `for _ in xs do` and `for _ := 1 to 3 do`. An ignored function result is an error too (`E0502`):
  `_ := f()`.
- A `function` has a result type and returns on every path (`E0501`); a routine without a
  result is a `procedure`. A `case` used as a value covers every case, or has an `else`
  (`E0602`).
- `case x of` takes labels like `Red:`, `1..3:`, `'a'..'z':`, `"one":`, and union variants
  with a binding: `Some(v):`, `Ok(v):` and `Err(e):` name the value itself. They are the
  variants of the matched type, so they need no `uses` and are ambiguous only if it has two
  of one name: then write the unit, `Trees::Node(n):`. For one variant write
  `if f() is Some(v) then`; an `if` expression without `else` gives an `Option`.

## Calls

- What a call is about stands before a dot: `xs.add(3)`, `line.trim()`, `file.readAll()`,
  `words.join(separator: ", ")`. Without a dot are routines that have no single object
  (SPEC §2.5): what makes something (`open(path("a"))`, `deque()`), what
  takes equals (`max(a, b)`, `sameRef(a, b)`), printing (`writeln(x)`), mathematics
  (`sqrt(x)`, `abs(n)`, `inc(var n)`) and C. The declaration says which it is: a first
  parameter named `self` is called with the dot. The other way round is `E0516`, with a
  fix.
- Write your own routines so too: `function name(self: Person): String`, called `p.name()`.
- Does a call change what stands beside it, as in `m + bump(var m)` or `"{m} {bump(var m)}"`? Put one of the two in a `let` before it (`E0525`).
  One that changes its object takes `var self`:
  `procedure push[T](var self: Stack[T], x: T)`, called `s.push(3)`, where `s` is a `var`
  or a place in one (`E0341` for a `let`). A changed copy has another name than the change
  in place: `sorted` for one of yours beside `sort` (`E0835`). Lists of std have only `sort`, in place:
  `var names := try dir.listDirectory()`, then `names.sort()`.
- What does a routine need of its object? What is *in* it: take `self: T`, or `var self: T` to
  change it. The reference *itself*, to keep it, pass it on, compare it or give it back: take
  `self: ref T`. The first two are also called on a `ref T`, without `var` and also if it is a
  `let`, so never write one for each:

  ```pascal
  procedure rename(var self: Node, name: String)      { changes what is in it }
      self.name := name

  procedure add(self: ref Node, kid: ref Node)        { keeps the reference }
      kid.parent := Some(weak(self))                  { parent: Option[Weak[Node]] }
      self.kids.add(kid)

  let root := new(Node(name: "root", parent: None, kids: []))
  root.rename("top")                  { also through a field: `customer.account.deposit(5)` }
  ```

  A `ref` that isn't needed is `W0815`, with a fix. A resource record is no exception: its
  routines take `self: File` or `var self: File`, and `self: ref File` only to keep the reference,
  or where a trait asks for it: a `ref File` is an `OutStream` by a `write(self: ref File, ...)`. 
- Do you look inside what a `ref` refers to? Then nothing is needed: `r.n`, `r[i]`, `for x in r`, `x in r`, `r is Some(x)`,
  `case r of`. Do you need the whole value, to compute, compare, write, pass, store or replace it? Then `deref(r)`:
  `deref(count) := deref(count) + 1`, `show(deref(r))`, `sort(var deref(r))`. A `ref` parameter can't be assigned.
- Is a value to be seen by more than one place when it changes, as a node of a graph or the state
  of a window? Then it is a `ref T`, made by `new(value)`: `let count := new(0)`, `let names: ref List[String] := new([])`. `let b := a` and
  passing it give the same one to more places; no value is copied. Else it is a `T`: a `ref` doesn't make a call faster, as a
  record isn't copied for one. Are two `ref`s the same one? `sameRef(a, b)`. Are their values equal? `deref(a) = deref(b)`.
- Do two things refer to each other, as a parent and its kids? Then neither ever goes: a leak, whose
  report names the field that closes the circle. Let the one that doesn't own the other hold a
  `Weak[T]`, made with `weak(r)`. `w.get()` gives an `Option[ref T]`, `None` once it is gone.
- A generic routine has to make a `T`, and has none to start from. Does each type have one
  obvious way to be made? Then ask for a maker in a trait: a function without `self`, with `Self`
  in its result. `T.read(text)` calls the one of the type, and the caller gives only the type:

  ```pascal
  type
      Readable = trait
          function read(text: String): Result[Self, String]

  function read(text: String): Result[Item, String]       { beside Item, a plain function }
      return Ok(Item(name: text))

  function load[T: Readable](file: Path): Result[T, String]
      return T.read(try file.readText())

  let item := load[Item](path("item.txt"))
  ```

  The unit of the trait is searched for the routines too, so a `read` for `List[T]` stands there,
  beside `Readable`, and a program needn't name that unit in `uses` for it. `Reflect` has such a
  trait for what is read from JSON and XML (*JSON*, below).

  Should the caller choose how, as where two calls for one type may make it differently? Then
  take a function:

  ```pascal
  function filled[T](count: Integer, make: function(Integer): T): List[T]
      return for i := 1 to count do make(i)

  let squares := filled(5, make: i => i * i)
  ```

  A routine that isn't generic needs neither: it calls the function that makes an `Item`.
- Is the size of a value fixed in the code, and may two sizes never be mixed, as a matrix of 3 by 4 and
  one of 4 by 3? Then make the size a constant parameter, `[N: Integer]`, and hold an `Array`, whose
  length may be computed from it. The compiler refuses a wrong size, and `filled(x)` knows how many:

  ```pascal
  type
      Matrix[Rows: Integer, Cols: Integer] = record
          cells: Array[Real, Rows * Cols]

  function turned[Rows: Integer, Cols: Integer](self: Matrix[Rows, Cols]): Matrix[Cols, Rows]
      var out: Matrix[Cols, Rows] := Matrix(cells: filled(0.0))
      for row := 0 to Rows - 1 do
          for col := 0 to Cols - 1 do
              out.cells[col * Rows + row] := self.cells[row * Cols + col]
      return out

  let m := Matrix[2, 3](cells: [1.0, 2.0, 3.0, 4.0, 5.0, 6.0])
  ```

  Is the size only known when the program runs, from a file or an argument? Then no parameter can say
  it: hold a `List`, with the sizes as fields.
- Is a text to be read as a type? Then it is `parse`, with the type before the dot, for every type that
  std, lib or the program can read:

  ```pascal
  let count := try Integer.parse(text)                        { uses Strings; Real too }
  let mask := try Integer.parse("ff", base: 16)
  let day := try LocalDate.parse("10-12-2026", pattern: "dd-MM-uuuu")     { uses Time, TimeFormat }
  let settings := try JsonValue.parse(try file.readText())    { uses Json }
  ```

  Not `parse(text)` alone, which is `E0510` where several are in sight, as with `Strings` they always
  are. As a value it is a lambda, `s => Integer.parse(s)`. Does your own type have a text form? Then its
  reader is a `parse` beside it, a plain function, and called so:
  `function parse(text: String): Result[Item, String]`, `try Item.parse(text)`. Does it give a type that
  isn't yours, as an `Integer` or a list? Then the name says what is read, `parsePort(text)`: a `parse`
  of your own for an `Integer` goes before that of std, so `Integer.parse(text)` in it calls itself (`W0822`). One of
  lib that gives a list is called with its unit, `Csv::parse(text)`.
- Is it about dates or times? `Time` works as `java.time` of Java does, with the same names of types and routines, `of...` and `get...`
  apart. What day it is comes from `Clock`, and a pattern from `TimeFormat`:

  ```pascal
  let due := LocalDate.now().plusWeeks(2).with(nextOrSameDayOfWeek(DayOfWeek.Monday))
  writeln(due.format("EEEE d MMMM uuuu"))
  let left := LocalDate.now().unitsUntil(due, unit: ChronoUnit.Days)
  ```

  Does something else read the text? Then give it a pattern: `"{time}"` is `09:30` where the seconds are 0. Is it a day that a user
  types? Then `31-02-2026` has to be refused, which `ofPattern("dd-MM-uuuu").withResolverStyle(ResolverStyle.Strict)` does; without
  that it is 28 February.
- Do the arguments tell which function is meant? Then call it by its name: `ofSeconds(90)`,
  `localDate(2026, month: 12, day: 21)`. Do several of one name take the same, and differ only in what they give,
  as with `parse`? Then write the type before the dot, `List[Item].read(text)`, in a generic
  routine also `List[T].read(text)`. The type that is expected doesn't choose, so
  `let c: Result[Color, String] := read(text)` is `E0510`. It needs no trait, and nothing to
  declare: `read` stays a plain function. Making a `Circle` from a radius is `Circle(radius: 2.0)`,
  without a function around it, from a text `Circle.parse(text)`, and from two points `circle(a, b)`.
- `b.size` is the field and `b.size()` the routine, also if a record has both. Only a field
  that holds a function is called by `b.onClick(3)`, and then its unit can't have a routine
  of that name for the record too (`E0836`). A routine of that name in another unit is reached
  only as `onClick(b, 3)` (`W0818`): give it a name of its own.
- An argument needs its name (`E0530`) if a parameter before it in the parentheses has the same type:
  `s.replace("o", replacement: "0")`, `s.slice(2, stop: 5)`. So does each argument behind it. Do two
  parameters of your own routine mean the same in any order, as in `max(a, b)`? Then declare them so,
  `function nearest(anyOrder a, b: Point): Real`, and a call needs no names. Give parameters names
  that read well at a call: `moved(from, to: there)` and not `moved(p, b: q)`. What is before the dot
  doesn't count: `s.find("x")`, `p.copyFile(q)`. A name may always be written, where it
  helps the reader: `parts.join(separator: ", ")`.
- Other `var` parameters are marked at the call: `g.shuffle(var cards)`, `inc(var n)`. What
  is before a dot has no mark. Is it a union that the routine changes? Then the variable is declared
  with the union, `var s: Shape := Circle(r: 1.0)`: one that is a `Circle` can't be passed.
- A function that changes its argument has `var` in its type, in the call and in a lambda:
  `change: procedure(var Integer)`, `change(var xs[i])`, `(var n) => inc(var n)`, always with the
  parentheses. Each parameter has its own: in `(var a, b) => ...` `b` can't be changed (`E0837` if
  the type has it otherwise). Not for a callback from C: that takes a `Ptr[T]`.
- Does a unit of std or lib have it (`pst query find WORD`)? Use that. Is it only in a C
  library? Then declare what you call in an `external` block with the library's file name
  (`uses C`, SPEC §10). A `String` goes to C as `s.toCString()`, and `...` takes any more:

  ```pascal
  external "libc.so.6"
      function puts(text: CString): CInt
      function printf(format: CString, ...): CInt

  _ := puts("hello".toCString())
  _ := printf("%ld of %s\n".toCString(), count, name.toCString())
  ```

  A C function whose name isn't a Pasthon one gets a Pasthon name, and its C symbol in the
  directive `symbol` before the declaration: `symbol("SDL_Init") function sdlInit(flags: CUInt): CInt`.
- Does C take null for "none"? Then pass `NullPointer`, which is a `Pointer`, a `Ptr[T]` or a
  `CString` as needed and needs no `unsafe`; not `cast[Pointer](0)`. A struct with its size? Then
  `sizeOf[SfInfo]()`. Numbers that C reads or fills, as samples or bytes? Does C use them only
  during the call? Then lend it a list, no memory of `malloc` with a loop that copies:

  ```pascal
  let written := samples.lend(p => sfWritefFloat(sound, p, frames: frames))
  ```

  Does the call give nothing, as C's `qsort`? Then `xs.lendTo(p => qsort(p, ...))`.
  Does C keep the pointer after the call, as a buffer it fills later? Then it gets memory of its
  own (`malloc`), as the list's may move once the lambda has returned.

- Check arguments with `requires cond` (the first lines of the body) or
  `assert cond, message`. `requires` is for a mistake in how the program is written: only
  debug builds check it, and testing finds it. `assert` is for what the data in use brings
  (a divisor, a size read from input, a width that may come out negative), and for what
  `unsafe` code relies on: release builds check it too. When the caller can do something
  about it, return a `Result` instead (SPEC §6.5, §12).

## Values

- Strings don't join with `+`. Use interpolation: `"{name}: {count}"` (write `\{` for a
  literal brace). `length` doesn't take a String: use `charCount` (characters) or
  `byteLength`. Is a text in it? `s.contains("x")`, not `in`. Where is it? `s.find("x")` from `Strings`, an
  `Option`. The rest from an offset is `s.slice(at)`, the first three characters `s.take(3).collect().join()`. Blanks at one end only, as
  the line end of what a program wrote or the spaces after a row? `s.trimEnd()` or `s.trimStart()`,
  not a loop that cuts a character at a time; `s.trim()` for both. Pad with zeros
  as `{cents:02}`, with spaces before as `{count:8}` and after as `{name:-8}`. `{price:0:2}` always
  writes two decimals, `price.toRoundedString(maxDecimals: 2)` at most two (`2.5`, `3`).
  `writeln(x)` and `"{x}"` write a list, map, set or `Option` too: `[3, 14]`, `[a: 1]`, `Some(3)`.
  Text of several lines (HTML, SQL, help) is a text block, not a list of
  lines: `"""` ends its line, and the closing `"""` on its own line says how much
  indentation the lines lose (SPEC §2.8).
- Is the question of a `Char` whether it is a letter, a digit `0` to `9` or upper case? Then `isLetter`, `isDigit`
  and `isUpper` of `Strings`. Is it which kind of character, which script, what number a `٣` or `½` is, or
  whether a name of any script may hold it? Then `uses UnicodeProperties`: `c.category()`, `c.script()`,
  `c.numericValue()`, `c.isIdentifierStart()`; all characters of a kind are `charactersWith("Script=Greek")`.
  No table of code points of your own. Are texts of people the same but for case? Then
  `a.foldCase() = b.foldCase()`, as lower case keeps `Straße` and `STRASSE` apart; for keywords and
  names in ASCII `toLowerCase()` is enough.
- Can the same letter be written in two ways, as an `é` that is one character or an `e` and an accent? Texts
  from elsewhere can, and then aren't `=`. Bring both to one form first:
  `name.normalize(NormalForm.Nfc)`, from `Unicode`.
- Is it money, or another amount that has to be exact? Then a `Decimal` (`uses Numbers`), not a `Real`:
  `try Decimal.parse("12.10")`, or `decimal(1210, scale: 2)`. `+`, `-` and `*` are exact.
- Is a real expected, or is the other operand one? Then a whole number is written as it is:
  `let r: Real := 5`, `r * 2`, `r > 0`, `sqrt(2)`. Write the point where nothing else tells that it is
  a real: `var sum := 0.0`, `5.0 / 2`. An `Integer` variable is converted: `r * Real(n)`.
- Put parentheses around `+`, `-`, `*` and shifts beside `and`, `or` and `xor` on integers: `(i + 2) and 3`,
  `x and (y shl 2)`. Without them a mix that Pascal reads otherwise is `E0325`. Comparisons need none:
  `x >= 0 and x < width`.
- A real number has a digit on both sides of its point: `2.0`, `0.5`, not `2.` or `.5`. `1e20` is one too.
- Enum members are qualified, `Color.Red`, except where the enum is known: `case` labels
  (`Red:`) and `BitSet` literals (`[Red, Blue]`), where `Color.Red` is an error (`E0604`). In the literal of any other collection of
  `Color` both are right, so write the short one: `let warm: List[Color] := [Red]`, `if c in [Red, Blue] then`.
- Numbers or text that belong to each member (a protocol's codes, a label) are the enum's
  fields, not a `case` function: write `enum`, the fields, `of`, then a member a line with
  its values. A member's number (`Integer(m)`) stays its place; `m.code` is the field, and
  `Status.Error.code` is a constant, usable as a `case` label.

  ```pascal
  type
      Status = enum
          export code: Int32
          label: String := ""
      of
          Legacy(code: -1, label: "legacy")
          Error(code: 5)
  ```

  A loop finds a member by its field: `for s in Status do if s.code = n then return Some(s)`.
- Does each member have a list, a record or a function of its own? Those are fields too: `names: List[String]`,
  `run: function(List[String]): Integer`. A field holds what a constant can, and its value may call a routine. Write that in place of a
  `case` that only gives a constant for each member, or a map with the members as keys, where one can be forgotten.
- Records are built with named fields, also one: `Point(x: 1, y: 2)`, `Circle(r: 1.5)`.
  Only a distinct type takes its value without a name: `Some(5)`. A record without fields is
  its name alone: `None`, `Done`, not `None()` (`E0309`). A field may have a keyword as its
  name: `type: String`, `Shape(type: "circle")`, `s.type`. Nothing else may: a variable for where a
  motion goes is `target`, not `to`, and one for a kind is `kind`, not `type`. `test`, `unit`,
  `program` and `directive` are keywords only where a declaration begins, so `let test := ...` and
  `for unit in units do` are fine.
- A type of its own for one value is `Meters = distinct Real`, made as `Meters(3.0)`; `m.value`
  is the `Real`, and a `case` arm or an `is` gives it too. `Meters = Real` is only another name
  for `Real`.
- A record that has to give something back when it goes (a file, what a C library made) is a
  `File = resource record`, with `procedure destroy(var self: File)` in its unit (`E1107`
  without). It exists only behind `ref`: `new(File(...))`,
  and `ref File` as the type of every variable, field, result and other parameter. Only `self` can be a `File`
  without it: `function size(self: File): Integer`, `procedure write(var self: File, s: String)`, called as `file.size()`.
  `destroy` can call those too. One that a top-level `let` holds goes at the end of the program.
- `=` on records compares every field. When that's wrong (a cache field, a circular
  buffer), give the record `function equals(a, b: R): Boolean` in its unit, plus
  `procedure hash(var h: Hasher, r: R)`. For `<` and `sort` it has a
  `function compare(self: R, other: R): Order`,
  which gives the order alone and never changes `=`. `+ - * /`, unary `-`, `in`, `c[k]` and `c[k] := v`
  stand for routines `plus`, `minus`, `times`, `divide`, `negate`, `contains`, `elementAt`
  and `setElementAt`, for a record or a union, as `x + 1` for a `Formula = Integer | Sum`. No other operator
  can be given a meaning, and an enum has none.
  There is no keyword: don't write `operator` before one (`E0051`).
- Is the order of a type that of something in it, as an `Account = distinct String` goes by its
  text? Then its `compare` passes on: `return self.value.compare(other.value)`. `System` has `compare`
  for numbers, `Char`, `String` and enums. By two things, the first decides unless it is equal:
  `let byName := self.name.compare(other.name)`, then
  `return if byName <> Order.Equal then byName else self.age.compare(other.age)`. Not
  `if a < b then Order.Less else if ...`, which compares twice. A `compare` never changes `=`, and a
  `SortedMap` keeps one of two keys that compare `Equal`: of two people of one name and age it keeps
  one, whatever else they have. Should it keep both? Then compare by the rest too, last.
- Are values that may be missing sorted, as tasks by an `Option` of a date? `None` comes first:
  `tasks.sort(key: t => t.due)`. Should they come last? Then write the comparison,
  `tasks.sort(less: sooner)`, with a `sooner(a, b: Task): Boolean`.
- Does a generic routine add or multiply its `T`s? Then its trait asks for the routine of the
  operator, `function plus(self, other: Self): Self`, and `a + b` works on a `T`. Numbers meet
  it, as `System` has `plus`, `minus`, `times`, `negate` and (for reals) `divide` for them, and
  a record with its own does. A nought to start from is a maker in the trait, `T.zero()`.
- Conversions that keep the value use the type's name, both ways: `Int32(x)` between
  integer types, `Real(i)`, `Integer(c)` and `Char(i)` for code points,
  `Integer(Color.Green)` and `Color(i)` for an enum member's place. From `Real` to
  `Integer`, say how to round: `trunc(r)`, `round(r)`, `floor(r)` or `ceil(r)`; there is no
  `Integer(r)`. Not `ord`, `chr`, `toInt` or `toReal`.
- Is a number a pattern of bits whose arithmetic is to wrap around: the state of a hash, a
  checksum or a random generator, or a field read from bytes that has a sign of its own? Then it is
  a `Bits64`, or `Bits8`, `Bits16`, `Bits32`: `h := (h xor Bits64(b)) * FnvPrime` wraps in both
  builds, one instruction, and `Int8(Bits8(byte))` is the signed field, -56 for 200. Not a `UInt64`
  whose product is taken apart by hand. Does it count or measure something? Then it is an
  `Integer`, whose overflow a debug build finds. A set of flags is a `BitSet[Flag]`, not a
  `Bits64` with masks.
- A list made from another is a `for` expression: `for x in xs do x * 2`. An `if` without
  `else` in it leaves items out (*Expressions first*, above). There is no `map`, `filter` or
  `flatMap`. Does each item give several, for one flat list? Then write the second loop after a comma:
  `for line in lines, w in line.split(" ") do w`. A part can be any loop, and an `if` works as with one:
  `for row := 1 to rows, c in columns do if c <> "X" then "{c}{row}"`. Should they stay apart, as a list of lists? Then
  the second `for` is the body: `for line in lines do for w in line.split(" ") do w`. Two lists side by
  side are neither: `for a, b in zip(xs, b: ys) do`.
- An `Option` or `Result` isn't its value. Unwrap it with `if`: `if o is Some(v) then`,
  `if r is Ok(v) then` or `if r is Err(e) then` names the value in the `then` branch only,
  and `and` can add more (`if a is Some(x) and b is Some(y) then`). A `while` does so for
  its body: `while q.pop() is Some(job) do`, not a `while true` with a `break`. The value of a `return`, `let` or `:=` is no such
  condition (`E0809`): `return if o is Some(v) then v.ok() else false`. To only
  test, `o is None`, `o is Some(_)`, `r is Err(_)`: not `o = None` (`E0608`). Or use
  `try f()` (in a routine that returns an `Option` or `Result`), `r.getOr(default)`,
  `case`. A check that leaves gives the value at once: `let n := if o is Some(v) then v else return 0`, not `if o is None then return 0` and
  then `o.value()`, which asks twice (`W0824`). `.value()` panics on `None`/`Err`: only for what is always there unless the program has a bug. An `if` expression without `else`
  gives an `Option` (but leaves the item out as the value of a `for` expression):
  `let name := if found is Some(e) then e.name` is an `Option[String]`, and
  `if r is Ok(v) then v * 2` one without the error.
- Does a lambda that gives a `Boolean` look into a variant, as to count the large circles? Then its
  body names the value as an `if` does, and `and` goes on with it:
  `shapes.count(s => s is Some(Circle(c)) and c.radius > 1.0)`. Not a loop with a `case` that counts,
  nor a routine only for the test. Under `or` or `not` there is no name (`E0809`): is the test the
  other way round? Then it is an `if` with its `else`,
  `s => if s is Some(Circle(c)) then c.radius <= 1.0 else true`.
- Does the variant hold a union itself, as the `Option` in `readln()`'s `Result`? Write its
  variant in the parentheses, as deep as it goes: `if r is Ok(Some(line)) then`, and as the
  labels of a `case`, tried from the top, `Ok(Some(line)):`, `Ok(None):`, `Err(e):`. Is it a
  number, a text or a record to look into? That isn't tested in the parentheses: name it and
  compare it, `if o is Some(n) and n = 3 then`, `Some(c): if c.r > 1 then ...`.
- Is what a variant holds to be changed, as the delay line in one of a list of effects? Then write
  `var` before the name: `Echoing(var e): e.put(sample)`, `if self.next is Some(var job) then
  job.tries := job.tries + 1`. The change goes into the union where it is, without a copy. What the
  `case` looks at is a `var`, or a field or item of one, and the arm doesn't give that a new value
  (`E0610`): do that after it. Is it only read, or is the change for a value of its own? Then the
  name is without `var`, a copy that can't change. Not a copy that is changed and put back with
  `self := Echoing(...)`, which copies the whole variant.
- Is a union used in one place, as the items of one field or what one routine takes? Then write
  it there, without a name: `pieces: List[WikiLink | String]`, `function label(self: Integer | String)`.
  Is it in several places, the error of a layer, or does it need a text or an order of its own
  (`toString`, `compare`)? Then name it, `Piece = WikiLink | String`, and write the name. The two
  are one type, in any order, so routines for `Piece` and for `WikiLink | String` clash; two unions
  that must stay apart get other variants, or one is `distinct`.
- Do all variants have a field of the same name and type, as each task its `name`? Then use it on the union, to read and to
  change: `task.name`, `inc(var tasks[i].tries)`. No `case` whose arms all give the same field.
- Does every variant do the thing in its own way, as each shape has its area? Then write the routine
  for each variant, with the same parameters and result, and call it on the union: `s.area()`,
  `s.draw(var canvas)`. It goes to that of the variant that `s` holds, and a new variant without one is
  an error at the call (`E0515`). Don't add an `area(self: Shape)` with a `case` that only passes on.
  Is the thing one rule in which the variants are cases, or does it need a default (`else`)? Then
  write it once for the union, with a `case`:

  ```pascal
  function area(self: Circle): Real
      return Pi * self.r * self.r

  function area(self: Rect): Real
      return self.w * self.h

  let total := (for s in shapes do s.area()).sum()          { shapes: List[Shape] }

  function isRound(self: Shape): Boolean                      { one rule: no routine for each }
      return self is Circle(_)
  ```

  A union is for values of several types in one list, field or variable, and its variants are all
  known. Is a routine to take any type that has an `area`, also one of another program, and each call
  with one type? Then it is generic with a trait as its bound (`[T: HasArea]`). A union whose
  variants all have the routine meets the trait too.
- `"{x}"` writes a union by the `toString` of its variants, and `=` and a key of a `Map` go by the
  variants, so an error union needs a `toString` for each error and none of its own. Should it
  show as something else? Then declare that beside the union. An order it only has with a `compare`
  of its own: `function compare(self: Shape, other: Shape): Order`.
- Calls that fail with different errors go together with `try` in a function whose error is
  a union of them: with `LoadError = NotFound | Broken`, a function that gives
  `Result[T, LoadError]` can `try` both. Declare the union; `try` converts to it.
- Does a layer above add errors of its own? Then its union names them all, flat:
  `StartError = NotFound | Broken | NoConfig`, and `try load(n)` passes a `LoadError` on as the
  variant that it holds. So does `return e` and an argument, wherever the wider union is expected.
  Not `StartError = LoadError | NoConfig`, which takes a `case` in a `case` to read. Where a
  union is a variant of another all the same, as `LoadError = FileError | GraphError` for two
  kinds of errors that are handled apart, a variant of the inner one goes into the outer one by
  itself: `let e: LoadError := UnknownTask(...)`, `return Err(Circle(...))`. Is it in two of the
  inner ones? Then say which first: `let g: GraphError := UnknownTask(...)`. A label goes down
  the same way: `Err(UnknownTask(t)):` over a `LoadError`, not `Err(GraphError(UnknownTask(t))):`;
  the inner union is named only for all of its variants at once, `Err(FileError(e)):`, or where
  the variant is in two of them (`E0603` names both ways). The other
  way, from the wide union to the small one, takes a `case`. A whole `Result` isn't converted:
  write `return Ok(try load(n))`, not `return load(n)`.
- Values that must have one type, the items of `[...]` or the branches of an `if`, get the
  union that they are variants of: `[Circle(r: 1.0), Rect(w: 1.0, h: 2.0)]` is a
  `List[Shape]`, `if n > 0 then Some(n) else None` an `Option[Integer]`, and
  `[Some(Circle(r: 1.0)), None, Some(Rect(w: 1.0, h: 2.0))]` a `List[Option[Shape]]`, also as an
  argument. With more than one such union, or only `None`s, give the type (`E0316`). One value
  alone stays what it is: a variable that gets another variant later, or goes into a list of
  `Option[Shape]`, is declared `var best: Option[Integer] := Some(3)`.
- Is the error only passed on? Then `let text := try load(n)`, and `try save(n)` for what gives nothing: not a `case` with
  `Err(e): return Err(e)` or `None: return None`, nor `if save(n) is Err(e) then return Err(e)` (`W0827`). Is something added to it, or is it handled here? Then the
  `case`.
- Where `try` doesn't fit, because the function gives no `Result` or a different error, an
  arm or a branch may leave: `let r := case load(s) of`, then `Ok(x): x` and
  `Err(e): return failure(e)`. So what the caller knows is added to an error:
  `Err(e): return Err("line {i + 1}: {e}")`. `continue` and `break` work so too, also as the
  last line of a block (*Expressions first*). Don't declare a `var` with a dummy value for a
  statement `case` to fill. Only where the `case` or `if` is the whole right side of `let`, `var`,
  `:=` or `return`.
- When every branch can fail, one `try` goes before the whole conditional: `let x := try if
  n < 5 then half(n) else third(n)`, `let y := try case kind of`. If only some can, put
  `try` in those branches, or write `Ok(x)` in the others.
- A routine that can fail but has nothing to give is a procedure with an `Err` after its
  parameters: `procedure save(self: Config): Err[String]`. Its end and a bare `return` are
  success, `return Err("...")` and `try` failure; it never returns `Ok(Done)`, and for a
  `Result` it has it writes `try r`, not `return r`. `try c.save()` alone calls it; a call is a
  `Result[Done, String]`, which can be kept first: `let saved := c.save()`, later `try saved`.
  A function that gives `Result[Done, E]` is `E0517`. Where `try` leaves something, such as an
  `Integer`, ignoring that is `E0502`, as for a call: `_ := try f()`.
- Is there one piece of work that a bug in the program may cost, while the rest goes on: one request of a server, one of many files, one
  click? Then `calm` around that whole piece, at one place. It makes an `Err(Panic(...))` of a panic, such as an index out of bounds, after the
  `defer`s and `destroy`s have run. `"{p}"` is its text and, on a line of its own, the place:

  ```pascal
  case calm handle(request) of
      Ok(answer): send(answer)
      Err(String(e)): send(refusal(e))              { handle said so }
      Err(Panic(p)): writelnError("bug: {p}")       { p.code, p.message, p.place }
  ```

  Can the input be wrong, a number that someone types, an index or key from a file? Then no `calm`, but what gives an `Option` or a `Result`:
  `Integer.parse(text)`, `m.get(key)`, and for an index `if i < xs.length()`. Does someone else's code that you call lack such a check? Then
  that is a bug in it, for `calm`. Is it a program that does one thing? Then no `calm` either: the panic ends it and says where, after its `defer`s and `destroy`s.
- `calm f(x)` is a `Result[T, Panic]`, and one layer if `f` gives a `Result` itself. What it is about can't change a variable of this routine (`E0341`)
  and has no `try` in it (`E0507`). Does the piece of work need those? Then it is a function of its own, `answer`, and the one that is called says
  `return calm answer(r)`, with the result `Result[Response, String | Panic]`. A job has its own: `jobs.add(() => calm load(file))`. It doesn't catch `halt`.
- A lambda for a function is one expression, its value: one that also does something, as writing
  a line, is a routine of its own, given by its name.
- A lambda has its own copy of the variables around it, and can't change them (`E0341`). Is something to be collected or counted
  in one? Then a `for` loop does it, or the lambda changes what a `ref` that it holds refers to.
- A lambda for a procedure is one call, or another statement that fits on one line: `(var n) => n := n * 2`, `(var p) => p.x := 0`,
  `(var n) => if n < 0 then n := 0`, `x => if x > 0 then writeln(x) else writeln(-x)`. So a routine of one line needs no name. Where a
  `procedure(T): Err[E]` is expected, the calls may be of procedures that can fail and of ones
  that can't: `each(xs, x => if x = "" then writeln("empty") else save(x))`. Not the name of one
  that can't: for `show` write `x => show(x)`.
- Does the call in such a lambda give something that isn't needed, as C's `puts` gives a number?
  Then drop it as in a statement: `each(lines, line => _ := puts(line.toCString()))`. Is the value needed? Then the lambda is for a function, without
  `_ :=`.
- Is `next` what a loop is to call, `for token in lexer do`? Then it is
  `function next(var self: Lexer): Option[Token]`, with `None` at the end, or one that gives a
  `Result[Option[Token], LexError]` for a `try for`, beside `Lexer`. A reader that gives
  something else, such as an event with an end of its own or a plain number, isn't for a loop, and
  its routine has another name: `nextEvent`, `nextId` (`E0730`).
- An iterator that can fail (its `next` gives `Result[Option[T], E]`: LibArchive's
  `entries`, Csv's `reader`) is looped over with `try for e in r.entries() do`; `e` is the
  item, and an `Err` is returned. `let names := try for e in r.entries() do e.path` gives
  the list, and without `try` a `Result` of it. What fails in the body needs its own `try`.
- `try` in a lambda leaves only the lambda, whose value must then be an `Option` or a
  `Result`. To stop the whole function at the first failure, write
  `let halves := for n in ns do try half(n)`. That is a list, so to return it: `return Ok(halves)`.

## Collections

- `List[T]` is `[1, 2]`, `Map[K, V]` is `["a": 1]` (empty: `[:]`), `Set[T]` is `[1, 2]`
  (empty: `[]`). A Set keeps the order in which its elements came.
- Change them through `var`: `xs.add(x)`, `m.remove(key)`, `xs[0] := 5`. `var ys := xs` is a
  copy, as of any value: a change of `ys` leaves `xs` as it is.
- A list is sorted in place: `xs.sort()`, by something of each item `people.sort(key: p => p.age)`,
  or in an order of your own `people.sort(less: (a, b) => a.age > b.age)`.
- What has to be there once goes in a `Set`, which looks an element up at once, not in a `List`
  with `if not (x in out) then out.add(x)`, which goes through the whole list for each item:
  `let names := xs.toSet()`, `let cities := (for p in people do p.city).toSet()`, or
  `seen.add(x)` on a `var seen: Set[String] := []`. `xs.toSet().toList()` gives a list
  without repeats.
- `m.get(k)` gives an `Option`: `if m.get(k) is Some(v) then`. To count, `m[k] := m.getOr(k, 0) + 1`; to group, `m.putIfAbsent(k, [])` and then
  `m[k].add(x)`. Each statement searches the map once.
- Are the keys wanted in order, as totals by month? Then a `SortedMap` (`uses SortedMaps`), made with `sortedMap()`
  and its type: `var totals: SortedMap[LocalDate, Decimal] := sortedMap()`. A loop goes over it by key.
  Its `m[k].add(x)` copies the list each time: in a long loop collect in a `Map` first, or in a variable. A `Map` keeps
  the order in which the keys came. A `Deque` (`uses Deques`) takes and gives at both ends, a `PriorityQueue` (`uses PriorityQueues`)
  gives the smallest first. A sorted `List` has `binarySearch`, without `uses`.
- `x in c` works on a `List`, `Array`, `Set`, `BitSet` or `Map` (its keys), not on a
  `String`.
- From the last to the first: `for x in xs.reversed() do`, of a `List`, `Array` or `Deque`; `xs.reversed().collect()` is the list turned
  round. `for i := xs.length() - 1 downto 0 do` is for a loop that uses `i` for more than `xs[i]`, or that changes `xs`.
- With the position: `for i, x in xs.indexed() do`, not `for i := 0 to xs.length() - 1 do` with `xs[i]`. Keep the counter for a loop
  that also reads `xs[i - 1]`, or that changes `xs`.
- Two lists side by side: `for a, b in zip(xs, b: ys) do`. It stops at the end of the shortest, so use it where both are as long,
  or where that is what you want.
- A map: `for k, v in m do`. Only the keys: `for k in m.keys() do`.
- Two or more loop variables are the fields of the item record, in order and all of them (`_` skips one). Use this for a `Pair`,
  as `first` and `second` say nothing: `for register, at in saved do`. And for a record of 2 to 4 fields where the loop uses all or all but
  one, several times: `let sizes := for lo, hi in ranges do if x >= lo and x <= hi then hi - lo`. Does it only save `p.` once or twice? Then keep
  `for p in ps do`, which also stays right when the record gets a field.
- In a loop that must be as fast as it can, an index is faster than `indexed()` and `zip`: about 1 ns per item.
- `xs.first()` and `xs.last()` give an `Option`, of a `String` its first or last `Char`, and so does
  `xs.indexOf(x)`:
  `if names.indexOf("fig") is Some(i) then`; `m.keys()`, `m.values()`
  (of a `Map`) and `s.toList()` a `List`.
- A part of a list is `xs.slice(start, stop: end)`, and `xs.slice(start)` to the end, as of a `String`: not `xs.skip(start).take(n).collect()`,
  nor a loop that copies item by item. A list of `n` times the same item is `[Black].repeated(count: n)`,
  not `for i := 1 to n do Black` with a counter that nothing reads.
- `any`, `all`, `find`, `count`, `sum`, `collect`, `take`, `skip`, `indexed` and `zip` take
  whatever `for` goes over: `people.any(p => p.age > 70)`, `people.count(p => p.age > 70)`,
  `prices.sum()`, `lines.skip(1).take(10)`. No `.iter()` before them, nor
  in a `for` (`W0814`, with a fix). (`it.count()` without a test is for an iterator only; a
  collection has `length()`.) A type of your own joins in with a
  `function iter(self: Team): ListIterator[String]`, whose body is `return self.members.iter()`
  (`Iterable`, SPEC §4.14).
- A routine of your own for anything with items is
  `function f[T, J: Iterator[T], C: Iterable[J]](self: C)`, with `for x in self do` in it. For a
  `List` only, write `self: List[T]`.
- A routine for any kind of list, map or set has a trait as its bound, which needs no `uses`:
  `[T, S: Sequence[T]]`, `[K, V, M: Keyed[K, V]]`, `[T, S: Distinct[T]]`. In it the trait's
  routines are called as any other, and `s[i]` and `x in s` work where the trait has
  `elementAt` or `contains`.
- `BitSet[T]` is the Pascal set: an enum or other ordinal type with at most 256 values, and
  the only set that takes ranges (`[Red..Blue]`).
- Several bounds on one type parameter are joined with `+`: `[T: Hashable + Ordered]`.
- `+`, `*` and `-` on two sets are union, intersection and difference. `<=` and `>=` test
  subset and superset.

## JSON

- Is the form of the JSON known, as a list of purchases? Then it is read into your types, by code
  that `tools/Reflect.pst` writes. The types stand in a unit with their fields exported, and a
  procedure that nothing calls names them:

  ```pascal
  unit Orders

  uses Reflect

  type
      export Purchase = record
          export item: String
          export count: Integer

  procedure reflection()
      reflect[Purchase]()
  ```

  `pst run tools/Reflect.pst -- --pst PST Orders.pst`, with `PST` the path of `pst` and the `tools` of the Pasthon checkout, writes
  `OrdersReflect.pst` beside it; run it again after a change of the types. The program has
  `uses JsonCodec, Orders, OrdersReflect`, and then `try decode[List[Purchase]](text)` and
  `encode(purchase)`. Its error is a `DecodeError`, with all wrong values and their places; in a function whose errors
  are texts write `try decode[List[Purchase]](text).message()`, with `uses Reflect`. Do you read the answer of a service?
  Then add `skipUnknown: true`, or a field that it gets later breaks your program. A field that may be missing is an `Option`. Each record in it needs its own `reflect[T]()` too.
- Is the form not known, or are only some keys of interest? Then `uses Json`: `try JsonValue.parse(text)`
  gives a `JsonValue`. To take values out, write no helpers of your own; what isn't there gives `None` or nothing:

  ```pascal
  let name := j.field("name").string().getOr("")
  let count := j.field("stock").field("count").integer().getOr(0)     { also real(), boolean() }
  for tag in j.field("tags").items() do ...
  ```

  Does each kind of value need something else, as when writing it out? Then `case`: `JsonObject(members):` (each has a `key` and a
  `value`), `JsonArray(items):`, `JsonString(s):`, `JsonNumber(digits):` (as written:
  `Real.parse(digits)`), `JsonBoolean(b):` and `JsonNull:`.

## Several things at once

- Can the work be cut into parts that don't need each other, and does a part wait (for a disk, a
  server, another program) or compute for long? Then each part is a *job*, which gives one answer
  (`uses Workers`, SPEC §11.2):

  ```pascal
  type
      Count = record
          file: Path
          lines: Result[Integer, String]

  let counts := jobs[Count](atOnce: 4)
  for file in files do counts.add(() => Count(file: file, lines: countLines(file)))
  for c in counts.awaited() do writeln("{c.file}: {c.lines.getOr(0)}")
  ```

  Does it stay, as what watches a directory, or give many answers, as what searches and shows each
  find at once? Then it is a *worker*, a procedure that sends them:

  ```pascal
  procedure search(files: List[Path], word: String, out: Sender[Path]): Err[Stopped]
      for file in files do
          if file.holds(word) then try out.send(file)

  let found := worker[Path](out => search(files, word: "TODO", out: out))
  for file in found.awaited() do writeln(file)
  ```

  Does each step need the one before, or is all of it done in a millisecond? Then it is a plain
  loop. A group of jobs costs 50 microseconds and each job a few, more than most work on a list
  in memory: `let total := (for p in prices do p * 2).sum()`.
- How many jobs at once? Without `atOnce` it is one, beside the rest of the program, and the
  answers come in the order of the jobs. That is enough to keep a window alive. To be done sooner,
  raise it: 4 to 8 for jobs that wait for a disk or a server, `coreCount()` for jobs that compute.
  Then the answers come in any order, so a job gives a record that says what its answer is about, as
  `Count` does. Never pair them with the jobs by their place.
- Must a worker have ended before the program goes on, for instance to remove the files it writes? Then
  `w.join()` after `w.close()` or `w.stop()`, and `try w.join()` for one that can fail. It drops the
  messages that nobody read, so to use them, loop over `w.awaited()`, which waits for the end as well.
- Starting programs is waiting too: for commands that mostly sleep or wait for a server, `atOnce`
  can be as high as the number of them that the machine can hold, such as 32.
- A program that also waits for something else, such as a window or its standard input, never calls
  `awaited()`. It waits for both with `wait` (`uses Sources`), which gives the places of what is
  ready, and then reads what is there:

  ```pascal
  procedure listen(search: Worker[String, Path]): Err[String]
      while not search.source().isNothing() and wait([readable([0]), search.source()]) is Ok(ready) do
          if 1 in ready then
              for file in search.ready() do writeln(file)
          if 0 in ready then
              case try readln() of
                  Some(line): search.send(line)
                  None: return
  ```

  `source().isNothing()` says that the worker has ended and all was read. Never take a `ready()`
  that gives nothing for the end: the last message and the end often come together. `wait` gives an
  `Err` only in a job or worker that was asked to stop.
- Does a server have to serve many clients at once? Then a worker or a job for each: a connection of `Net` can be sent,
  `server.send(try listener.accept())` with a `Receiver[ref Connection]`, or go along with a job. Both threads then have the same socket,
  and it closes when both have let go: don't keep the sent one in a variable that stays. So can one thread read while another writes.
  Should a resource record of your own go to a worker? Then its unit has `function duplicate(self: R): ref R`, which makes a second one for
  the same thing.
- Else only values go to a job or a worker and come back: no `ref`, `Weak`, `Ptr` or `Pointer`, nor a
  record with one in it (`E0700`, `E0839`), no function in a value (`E0700`), and no `Receiver`, `Jobs`
  or `Worker`. They share nothing, so a change that a job makes is made to its own copy. What to do
  then? A job gives what it found, and the main code changes its own state. It gets a `Path`, not an
  open file or `Database`, and opens it itself. For a tree of `ref`s it gets the part it needs, as a
  list of records. For a picture it gives `Pixels` (`decodePixels` of `Gtk`).
- Do many jobs read the same large data, which never changes? Is it the same for the whole program? Then it is a
  `const`, whose value can call the routine that loads it. Does it depend on what a routine is given, as
  the document that the user opened? Then write `frozen let`: all of them read the one value. Without it
  each job gets a copy, which is fine for what is small.

  ```pascal
  frozen let words := wordsOf(dictionary)
  for text in texts do checks.add(() => misspelt(text, words: words))
  ```

  It is never freed, so it isn't for what is made again and again, as in a loop (`W0816`) or
  for each document that is opened.
- When the last copy of a `Jobs` or a `Worker` goes, what still runs is asked to stop, and the program
  waits until it has ended; `stop()` only asks. What waits in the job then ends with an `Err`: `send`,
  `wait`, a read of `Net`, `fetch` of `Curl`, and `run`, whose program is ended too. So pass it on with
  `try`, and never throw away the result of a `wait` in a loop, which would go round without end. A job that
  computes for long asks `stopping()` now and then, and returns if so. One that is in the middle of
  `readAll` or a name lookup finishes that first. A program that must end at once, such as for `quit`, calls `halt(0)`,
  which waits for no one.

## Building

- `pst build`, `pst run` and `pst test` make a **debug build**: overflow and contract
  checks, a leak report at the end and use-after-free checks. It is for working on the
  program, not for handing out.
- A release build has no overflow checks: an `Integer` (64 bits) that gets too large goes on at the
  other end, without a word. Can the data do that, as a sum of any numbers from a file? Then
  count in `BigInt` (`uses Numbers`): `total := total + x`, and `total.toInteger()` is `None` if it
  doesn't fit.
- `pst release FILE [-o OUT]` makes the **release build**: the one to hand out, package,
  install or benchmark. A build script, a release workflow or a Makefile target that makes
  something for others uses `pst release`, never `pst build`.
- Measure speed only on a release build; to see where the time goes,
  `pst release --profile` then `perf record -g`. `pst test --release` runs the tests in a
  release build.
- There is no `--unchecked`: it became `pst release`.
