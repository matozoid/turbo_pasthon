# Turbo Pasthon — Language Specification

Version: 0.1 (draft) · 2026-11-07

Turbo Pasthon ("Pasthon") is a statically typed, compiled language with Pascal's
vocabulary and Python's indentation-based block structure. It is designed to be
easy for AI tools (and humans) to read, write, and verify.

- File extension: `.pst`
- Compiler/toolchain: `pst`
- Target: Linux x86-64, ELF executables, and Windows x86-64, PE executables (being ported, §3.5), emitted directly (no assembler, no external linker).
  The code uses `popcnt` and SSE4.1's `roundsd`, so it needs a CPU of x86-64-v2 or later.

---

## 1. Design principles

The main users are AI coding models; the language should be readable for humans.

1. **One obvious way.** Each construct has a single syntax. The formatter is canonical and unconfigurable.
2. **Nothing hidden.** No implicit conversions (one exception: injection into a union, §4.7), no exceptions, no null, no macros. Operators are a fixed set; on a record, some of them stand for routines of a fixed name in its unit, so `a + b` is `plus(a, b)` (§4.4). Errors are values.
3. **Contracts visible.** Function signatures are always fully typed. Mutation is marked with `var`.
4. **No surprises at runtime.** Overflow, bounds and contract failures panic in debug builds; a release build (`pst release`) wraps overflow and drops contracts, and still checks bounds. No undefined behaviour outside `unsafe`.
5. **Machine-checkable.** Built-in checks (`requires` on a routine's arguments, `assert` anywhere), built-in tests, JSON diagnostics with stable error codes, and `pst query`, LSP and MCP over one front end (§15).
6. **Good error messages.** A diagnostic says what is wrong and how to fix it, and offers a fix where it can.
7. **Familiar syntax.** Pascal's vocabulary with Python's significant indentation.
8. **Memory safety.** No null, no manual free: automatic reference counting and value semantics (§11). Raw pointers only inside `unsafe`.
9. **Good C interop.** Pasthon calls C libraries and C calls back into Pasthon. C records have exact C layout and are declared in external blocks. Strings go to C without copying, but explicitly (`toCString`). Bindings are written by hand; headers aren't imported (§10).
10. **Turbo.** The compiler is fast and simple, inspired by Turbo Pascal: few passes, no forward declarations, parse, check, emit machine code. It is written in Turbo Pasthon itself.
11. **Platforms.** Linux x86-64 first, other modern hosted platforms later. Relying on libc is fine.
12. **Fast code.** A release build's speed is measured against the same program in C
    compiled with `gcc -O1`. Release builds are to run optimization passes on a lowered
    form of the program between checking and emitting (not built yet, §15.2); debug
    builds don't. The passes may make the compiler building itself at most a quarter slower
    (#183).

Non-goals:

- C calling Pasthon libraries.

---

## 2. Lexical structure

### 2.1 Source text

A source file is UTF-8 text. Upper and lower case are different everywhere: `count` and
`Count` are two names.

**Details**

- Names are ASCII. Strings and comments can contain any Unicode character.

### 2.2 Indentation

Blocks are made by indentation: each level is 4 spaces deeper. A line ends its statement,
unless a bracket is still open.

```pascal
procedure report(names: List[String])
    for name in names do
        writeln("name: {name}")
    draw(
        "total",
        width: 20
    )
```

**Details**

- Only an open `(` or `[` lets a statement go on on the next line. In brackets, line ends and
  indentation don't count. There is no sign for it, such as a backslash.
- Blank lines and lines with only a comment don't count for the indentation.
- `E0001`: a tab outside a string. `E0002`: an indentation that isn't a multiple of 4.
  `E0003`: one that is more than one level deeper than the line before.
- The lexer passes the indentation on as tokens `NEWLINE`, `INDENT` and `DEDENT`.

### 2.3 Comments

A comment is what stands between `{` and `}`. It can go over several lines, and have comments
in it.

```pascal
{ The number of tries before giving up. }
const
    MaxTries = 3    { was { 5 } before }
```

The compiler never interprets a comment: no text in one, in any form, changes what a program
means or which errors and warnings it gives. What the compiler is to know is written in the
language, as a directive for instance (§5.3).

**Details**

- There is no other kind of comment. `#` is `E0006`, as is any character that the language
  doesn't use.
- A `{` that isn't closed is `E0011`.
- As comments nest, one that mentions a lone `{` runs on to some later `}`. So the first
  lexical or syntax error after a comment over several lines with a `{` in it says where that
  comment starts, where its inner `{` is, and where it ends.

### 2.4 Doc comments

A comment directly above a declaration is its documentation. The tools show it (§15); to the
compiler it is a comment like any other.

```pascal
{ Adds one.
  Never fails. }
function next(x: Integer): Integer
    return x + 1
```

**Details**

- The text is without the braces. Each line after the first loses up to two spaces at its
  start, so that the lines can stand under the first.

### 2.5 Identifiers and naming

A name is a letter followed by letters, digits and underscores. Its first letter shows what
kind of thing it names, and the compiler checks that (`E0020`):

| Kind | Style | Example |
|---|---|---|
| types, traits, enum members, constants, units | UpperCamel | `Point`, `MaxCount` |
| functions, procedures, variables, parameters, fields, directives | lowerCamel | `restock`, `itemCount` |
| type parameters | UpperCamel, usually one letter | `T`, `K`, `V` |

Underscores are there for names that come from another system. Otherwise names are written
without them, as in the standard units, the examples and generated code.

**Details**

- `_` alone isn't a name but the discard (§7.9). A longer word that starts with `_` is
  `E0006`.
- A C symbol that can't be a name (`_exit`, `SDL_Init`) gets another one in Pasthon, and is
  given with the directive `symbol` (§10.1).

**Naming in the standard units and libraries.** They also follow these rules, which the
compiler doesn't check:

| For | The name is | Examples |
|---|---|---|
| making a value of type `T` | the type, in lowerCamel | `deque()`, `byteReader(data)`, `localDate(2026, 11, 10)` |
| acquiring a resource | the act, a verb | `open(path)`, `connect(address)`, `compile(pattern)` |
| turning a value into an `X` | `toX(v)` | `toString(x)`, `toHex(bytes)`, `toUpperCase(s)`, `toLines(s)` |
| the unit's type made from an `X` | `ofX(x)` | `ofSeconds(90)`, `ofEpochDay(n)`, `ofUtf8(bytes)` |
| reading a `T` from text | `parseT(s)`, or `parse(s)` in a unit with one main type | `parseInstant(s)` |
| a part that a value has | the part, a noun, without `get` | `year(d)`, `keys(m)`, `children(e)` |
| a question | `is` or `has` first | `isDirectory`, `isLeapYear` |
| a changed copy, or a change in place | the change, a verb | `normalize(path)`, `trim(s)`; `sort(var xs)`, `add(var xs, x)` |
| a copy with one part replaced | `with` and the part | `withExtension(path, ".c")` |
| more than one thing | a plural | `keys(m)`, `entries(m)` |

- **Whole words.** `byteLength`, `listDirectory` and `separator`, not `byteLen`, `listDir` and
  `sep`. Shortened are only:
  - acronyms, written as words: `Url`, `Json`, `Utf8`, `Crc32`, `isNan`;
  - the names of mathematics and C: `abs`, `sqrt`, `gcd`, `min`, `max`, `cInt`, `stdin`,
    `Ptr`;
  - `temp`, `config` and `symlink`, the common names of what they mean.
- **Options of a C library.** A field or constant that only passes one on keeps the library's
  name for it (`maxRedirs` and `timeoutMs` in `Curl`), so that the library's documentation
  applies. The routines and types of the unit follow the rules here.
- **Type names** don't repeat the name or the subject of their unit: `Net::Address`,
  `Xml::Reader`, `Terminal::Key`.
  - A program that uses two units with a type of one name writes the unit before it (§3.5). A
    variant in a `case` label needs none, as the type of the value says which is meant (§7.6).
  - A word that tells a type from the others of its unit stays: `ByteReader`, `UdpSocket`,
    `LocalDate`.
  - An exported type doesn't have a name that `System` exports, as the name alone would then
    be ambiguous wherever the unit is used: it is `ArchiveEntry`, as `System` has `Entry`.
  - So a union whose variants would be named as Pasthon's own types has its subject, as a
    word, before its own name and those of all its variants: `JsonValue = JsonNull |
    JsonBoolean | JsonString | ...`.
- **Making a value.** A routine that makes one in another way says what it starts from, as
  `toX` and `ofX` do. Not `newT`: `new` puts a value behind a `ref` (§11.1).
- **Conversions.** `toX` also takes a text apart: `toBytes(s)`, `toChars(s)`, `toLines(s)`.
  `toString(x)` is the text that interpolation uses (§2.8). There is no `asX`: `is` asks for a
  variant of a union (§9.1).
- **Parts.** What a writer holds is a part too: `text(w)` if it is text, `bytes(w)` if it is
  bytes. `c[k]` is `elementAt(c, k)` (§4.4).
- **Words that come in pairs** hint at cleaning up: `open` and `close`, `start` and `stop`,
  `begin` and `end`, `enter` and `leave`, `lock` and `unlock`, `pause` and `resume`. Where
  something has to be undone or released, the two routines have the two words of a pair, so
  that the one says to look for the other. The first word alone promises nothing: where it is
  enough that the last reference goes (§11.1), there is no second routine (`startTransfers`).
- **Copy or change.** The call shows which of the two it is: `var` marks a change in place
  (§6.3), and as the result of a function can't be ignored (`E0502`), the assignment shows
  where the copy goes.
- **Plurals** don't say what type they give, which is the one that is most efficient:
  `keys(m)` and `toLines(s)` give a `List`, `entries(m)` and `toChars(s)` an iterator.
- **Operators.** A value with an order, arithmetic, membership or indexing has operator
  routines (§4.4), not routines of other names: `a < b`, `i + d`, `x in c`, `m[k] := v`.
  `compare` is always the operator routine and gives an `Order`.
- **Failing.** A routine that can fail gives a `Result[T, String]`, the error saying what went
  wrong. It gives an `Option[T]` only when "there is none" is the one other answer (`find`,
  `get`, `env`), and never a `Boolean` for success. A `parse` that can't fail gives its value.
- **Measures.** Times are `Integer` milliseconds, or a `Time::Duration`. Positions in text are
  byte offsets, as `slice` takes them, in error messages too. Counts are named for what they
  count: `activeCount`, not `active`.
- **One concept, one name.** What two units share has one name in both: `power` in `Math` and
  `Numbers`, `RegularFile` and `SymbolicLink` in `Files::FileKind` and
  `LibArchive::EntryKind`.

### 2.6 Keywords

These words are part of the language and can't be used as names:

```
and        assert     break      case       const      continue   defer
directive  div        do         downto     else       enum       export
external   false      for        function   if         in         is
let        mod        not        of         or         pass       procedure
program    record     ref        repeat     requires   return     shl
shr        test       then       this       This       to         trait
true       try        type       unit       unsafe     until      uses
var        while      wrapper    xor        deref      _
```

### 2.7 Literals

A literal is a value written out.

| Kind | Examples | Notes |
|---|---|---|
| Integer | `42`, `1_000_000`, `$FF`, `%1010` | `$` is hexadecimal, `%` binary; `_` between digits only |
| Real | `3.14`, `1.0e-9`, `2.0` | has a `.`: `2` is never a `Real` |
| Boolean | `true`, `false` | |
| Char | `'a'`, `'\n'`, `'\u{1F600}'` | one Unicode scalar value |
| String | `"a"`, `"x = {x}\n"` | what is in `{}` is filled in (§2.8) |
| List | `[1, 2, 3]`, `[]` | |
| Map | `["a": 1, "b": 2]`, `[:]` | |
| Set | `["a", "b"]`, `[Red, Green..Blue]` | where a `Set` or `BitSet` is expected; ranges in a `BitSet` only |

In a string or a char, a backslash writes what can't stand there itself:

| Escape | Is |
|---|---|
| `\n`, `\t`, `\r` | line feed, tab, carriage return |
| `\0` | the character 0 |
| `\\`, `\"`, `\'` | a backslash, a double quote, a single quote |
| `\{` | a brace that starts no placeholder |
| `\u{1F600}` | the character with that code point, in hexadecimal |

**Details**

- `0xFF` and `0b1010` are `E0007`, with the form with `$` or `%` as a hint. There are no octal
  numbers.
- `[a, b]` is a list, an array or a set, whichever is expected, and a `List` where nothing is.
- Where nothing says what is in it, an empty `[]` or `[:]` is `E0301`.
- Braces are comments (§2.3), not sets or maps.

### 2.8 String interpolation

In a string, `{e}` is replaced by the text of the value `e`. That is how strings are put
together: there is no operator for it.

```pascal
let line := "{item.name}: {item.count} left"
let next := "{item.count + 1}"
let price := "{item.price:8:2}"                    { in 8 places, with 2 decimals }
let json := "\{\"name\": \"{item.name}\"}"         { a backslash makes a literal brace }
```

After a `:` comes how the value is written:

| Placeholder | Writes | Example |
|---|---|---|
| `{x}` | the text of `x` | `{42}` gives `42` |
| `{x:5}` | in at least 5 characters, with spaces in front | `{42:5}` gives `   42` |
| `{x:-5}` | the same, with the spaces after it | `{42:-5}` gives `42   ` |
| `{x:05}` | an integer, with zeros in front | `{42:05}` gives `00042`, `{-7:04}` gives `-007` |
| `{x:8:2}` | a real, with 2 decimals in 8 characters | `{3.14159:8:2}` gives `    3.14` |
| `{x:0:2}` | a real, with 2 decimals | `{3.14159:0:2}` gives `3.14` |

**Text blocks** hold text of several lines, between `"""` and `"""`. The column of the closing
`"""` is the indentation that every line loses, so the block can stand with the code around
it:

```pascal
let page := """
    <h1>{title}</h1>
    <p class="note">{count} ads</p>
    """
```

**Details**

Placeholders:

- Any expression can be in one whose type is `Printable` (§4.10).
- An empty `{}`, or a `{` that isn't closed, is `E0030`. A `}` without a `{` is just that, and
  needs no backslash.
- A string without placeholders is a constant, and costs nothing when the program runs.
- The library of an `external` block, the name of a C symbol (`name`) and the name of a `test`
  can't have placeholders.

Width and decimals:

- Both are `Integer` expressions. Text that is longer than the width stays whole. The padding
  is that of `System::justify(text, width)`.
- Decimals are for a `Real` or `Real32` (`E0422`). There are exactly as many as asked, from 0
  (no point either) to 100; a number outside that becomes the nearest of the two.
- The number is rounded as `{x}` writes it, a half away from zero: `{2.675:0:2}` gives `2.68`,
  though the `Real` nearest 2.675 is a little lower, and `{0.125:0:2}` gives `0.13`. A result
  of only zeros has no minus sign.
- Zeros instead of spaces come from a width that is a literal starting with a zero, by itself
  (`{x:02 + n}` gives spaces). It is for integers only (`E0423`).
- The first `:` that isn't in brackets starts the width. A `::` is one symbol and doesn't:
  `{Prices::total(o):8:2}`. The formatter writes the `:` without spaces.

Lines:

- A string is on one line, its placeholders too. For a line end it has `\n`, or it is a text
  block.

Text blocks:

- The opening `"""` is the last thing on its line. The closing one comes first on its line,
  and what follows it there is code again.
- A line of the text that starts left of the closing `"""` is `E0012`, and so is anything but
  spaces after the opening one.
- The lines are joined with `\n`. There is none after the last, unless an empty line stands
  before the closing `"""`.
- Spaces at the end of a line are dropped. One that must stay is `\u{20}` or `{" "}`.
- Otherwise it is a string like any other, with the same escapes and placeholders, each
  placeholder on one line. A `"` needs no backslash, but a line that would start with `"""`
  writes `\"""`.

### 2.9 Lexical errors

These are the errors in the text itself, before anything is known of what it means:

| Code | Meaning |
|---|---|
| `E0000` | source file is not valid UTF-8 |
| `E0001` | tab character outside a string (fix: replace with 4 spaces) |
| `E0002` | indentation not a multiple of 4 |
| `E0003` | indentation increases by more than one level |
| `E0004` | unterminated string literal or text block |
| `E0005` | invalid escape sequence |
| `E0006` | unexpected character (including non-ASCII outside strings and comments, and a `_` at the start of a longer word; fix: `_` alone) |
| `E0007` | malformed number literal, or integer above 2^64 - 1 |
| `E0008` | invalid char literal |
| `E0009` | unmatched or unclosed bracket |
| `E0011` | unclosed `{` comment |
| `E0012` | text after a text block's opening `"""`, or a line of it left of its closing `"""` |
| `E0013` | source file can't be read: it doesn't exist, is a directory or may not be read |
| `E0030` | unclosed or empty string placeholder (fix: `\{`) |

**Details**

- The lexer reports every error and goes on; it always gives all tokens.
- A bracket that isn't closed doesn't take the rest of the file with it. A line that isn't
  indented deeper than the line of the bracket, and that starts as a new statement does (with
  a keyword of a statement or declaration, or `name :=`), closes it. Each such bracket is
  `E0009`, with a fix that puts what is missing at the end of the line before.

---

## 3. Program structure

### 3.1 Files

A file is a program or a unit. A program is built into an executable; a unit holds
declarations for programs and other units to use.

```pascal
program Hello
```

```pascal
unit Shapes
```

The name is the name of the file without `.pst`: `program Hello` is in `Hello.pst` (`E0105`).
A unit that differs per platform has a file for each, `Shapes.windows.pst` (§3.5).

### 3.2 Top-level layout

After the header comes `uses`, if there is one, and then the declarations in any order:

```pascal
unit Shapes

uses Math

const
    Unit = 1.0

type
    export Circle = record
        export r: Real

export function area(c: Circle): Real
    return Math::Pi * c.r * c.r

test "area of the unit circle"
    assert area(Circle(r: Unit)) = Math::Pi
```

| Part | Holds | See |
|---|---|---|
| `uses A, B` | the units it uses | §3.5 |
| `type` sections | types | §4 |
| `const` sections | constants | §5.1 |
| `function`, `procedure` | routines | §6 |
| `external` blocks | routines and types of C | §10 |
| `test` blocks | tests | §13 |
| statements | what a program does; not in a unit | §3.3 |

**Details**

- `uses` is there at most once, directly after the header (`E0044`).
- A long `uses` is put in parentheses, as lines only go on inside brackets (§2.2):
  ```pascal
  uses (
      IO, Strings, GeoVector from "../geo", GeoGeometry from "../geo",
      OsmEntity from "../osm", OsmNode from "../osm"
  )
  ```

### 3.3 Program body

The statements at the top level of a `program` file are what the program does. They run from
top to bottom, like a script; there is no main routine.

```pascal
program Hello

uses IO

const
    Greeting = "hello"

var count := 0

procedure bump(var n: Integer)
    inc(var n)

bump(var count)
writeln("{Greeting}, count = {count}")
```

There are no global variables. A `var` or `let` at the top level is seen by the statements
after it, but not in a routine: `bump` gets `count` as an argument.

**Details**

- A program's variable used in a routine, wherever the routine is declared, is `E0103`. The
  fix passes the value as a parameter, or as a `var` parameter where the routine changes it.
- Statements and declarations can stand in any order. Where a declaration stands makes no
  difference to what it means (§3.4).
- A unit has no statements at its top level (`E0101`).
- The exit status is 0 when the last statement is done. `halt(code)` ends the program with
  another.

### 3.4 Declaration order

A declaration at the top level is known in the whole file, also above the place where it
stands. So routines can call each other in any order, and there are no forward declarations.

```pascal
function isEven(n: Integer): Boolean
    return if n = 0 then true else isOdd(n - 1)

function isOdd(n: Integer): Boolean
    return if n = 0 then false else isEven(n - 1)
```

### 3.5 Exports and imports

`export` before a declaration makes it visible to other files. `uses` names the units whose
exports a file uses.

```pascal
unit Geometry

type
    export Point = record
        export x: Real
        export y: Real

export function middle(a, b: Point): Point
    return Point(x: half(a.x + b.x), y: half(a.y + b.y))

function half(x: Real): Real       { only for this unit }
    return x / 2.0
```

```pascal
program Main

uses IO, Geometry

let p := middle(Point(x: 0.0, y: 0.0), b: Point(x: 4.0, y: 2.0))
let q := Geometry::middle(p, b: p)
writeln("{q.x}, {q.y}")
```

**Names and units.** An exported name can be used alone, `middle`, or after its unit and `::`,
`Geometry::middle`. The unit is needed where two units in `uses` have the name, or where
something nearer hides it. `::` stands only after a unit. What is in a type or a value follows
a dot: `Color.Red`, `p.x`, and together `Terminal::Stream.Output`.

**What `export` covers.**

| Exported | Comes with |
|---|---|
| a record | only the fields that are marked `export` themselves (§4.4) |
| an enum | its members |
| a trait | all its routines |
| a record with operator routines (§4.4) | those routines, also without `export` |

**Where a unit is found.** `uses X` looks for `X.pst` among the standard units, then in the
directory of the file that says it, then in the libraries (§14.1). For any other place the
file says where, with `from`. There is no search through directories and there is no project
file.

```pascal
uses (
    Strings,
    Button from "ui",
    Sprites from "../gfx",
    Yaml from "https://github.com/someone/pasthon-yaml@v1.0",
    Deps,
    Toml from Deps::Toml
)
```

| Source | Is |
|---|---|
| `"ui"`, `"../gfx"`, `"/opt/x"` | a directory; a relative one starts at the file that says it |
| `"https://github.com/someone/pasthon-x@v1.0"` | the root of a git repository, at a tag or commit |
| `"file:///path/repo@v1"` | the same, for a local repository |
| `U::C` | an exported string constant `C` of a unit `U`, which holds one of the above |

With constants, one unit can list the sources for a whole program:

```pascal
unit Deps

const
    export Yaml = "https://github.com/someone/pasthon-yaml@v1.0"
    export Gfx = "gfx"
```

```pascal
program Main

uses Deps, Yaml from Deps::Yaml, Sprites from Deps::Gfx
```

**Platform units.** There is no conditional compilation. A unit that differs per platform has
one file for each, with the target's name in the file's name and the same unit name in each:

```
std/
  Strings.pst         { the same on every platform }
  Files.pst           { for every target without a file of its own }
  Files.windows.pst   { for Windows }
```

The targets are `linux`, `windows` and `macos`. The target is that of the machine that
compiles, or `--target T` of `pst check`, `pst build` and `pst release` (§15). The files of a
unit export the same, so that code that checks for one target checks for all.

**Details**

Exporting:

- An exported declaration can't show a type that the unit keeps for itself, because another
  unit must be able to name every type it gets or gives. An exported union with a variant that
  isn't exported, and an exported routine with such a type in a parameter or its result (also
  inside another, `List[Hidden]`), are `E0322`.
- The fields of a record or enum that isn't exported are private with it: `export` on one is
  `E0323`. The fields of a C record are an exception (§10.5).
- As operator routines are exported with their record, the call works where the operator does:
  `elementAt(d, 0)` where `d[0]` does.
- Two declarations of one name at the top level of a unit are `E0108`, except routines, which
  are then overloads (§6.7).

Finding a name:

- A name without a unit is looked up in this order:
  1. local variables and parameters, the innermost first;
  2. type parameters, and the members that their bounds require (§8.2);
  3. the declarations at the top level of the file;
  4. the exports of the units in `uses`, and of `System`, which every file uses without saying
     so.
- What is found first hides what comes later. Routines are the exception: those of the file
  and of all units in `uses` with one name are overloads of each other (§6.7).
- A name that two units in `uses` export is ambiguous without its unit (`E0110`). A `case`
  label is first looked up in the type of the value (§7.6).
- After its unit a name is never hidden: `Paths::path` is the routine, also where a parameter
  is called `path`.
- A routine that Pasthon calls by itself for a value, `toString` for `"{x}"` or `iter` for
  `for`, is also found in the unit of the value's type, in `uses` or not (§4.10).
- `E0109`: the unit has the name but doesn't export it. `E0126`: `::` after something that
  isn't a unit. `E0100`: `::` after a name that is unknown, also that of a unit that isn't in
  `uses`.
- A unit's name is only looked up before `::`. Elsewhere it is whatever else has that name. If
  the unit `Session` exports a type `Session`, then `var s: Session` has that type, which is
  `Session::Session` in full, and `Session.Open` is a member of it.
- A dot after a unit, `Net.Address`, is the older form, which works with warning `W0810`.
  Where a unit and a type have one name, `Session.x` is the unit's `x` if it exports one, and
  else the type's.

Finding a unit:

- `E0102`: there is no such unit. `E0116`: it is a program. `E0107`: units that use each other
  in a circle.
- A standard unit can't be replaced. If the directory of a file that says `uses X` has an `X`
  too, that file would never be read, so the `uses` is `E0114`: rename the unit. The standard
  units themselves look nowhere else for their units.
- The names of units are global in a program: it can't have two units `X`. Two paths to one
  file, also through symbolic links, are one source.
- If units name different sources for `X`, the program's own `uses X from ...` decides for all
  units that use `X` from somewhere; if it is a relative path, it starts at the program's
  file. If the program doesn't say, the second source is `E0123`.
- As every file says where its units are, a unit checked on its own (`pst check`, the language
  server) gives the same result as in a program that uses it, unless that program chooses
  another source.

Sources after `from`:

- `E0122`: the directory doesn't exist (with a hint to add a scheme, if the source has an
  `@`). A directory without `X` is `E0102`.
- A repository has its scheme, and a tag or commit after `@` (`E0120`). Only a commit pins it
  exactly.
- `pst` fetches a repository once, with `git`, into `$PASTHON_CACHE`, or else into `pasthon`
  in `$XDG_CACHE_HOME` or `~/.cache`. It never fetches it again, so a tag that is moved later
  isn't followed. One that can't be fetched is `E0121`.
- Other units of the repository are found as usual, next to `X.pst`. They can use units from
  elsewhere themselves.
- In `X from U::C`, the unit `U` comes earlier in the same `uses` (`E0112`). A directory in
  the constant starts at the file of `U`.

Platform files, which file is used:

- In each place where it looks for `X`, in the order above, the compiler takes `X.T.pst` for
  the target, or else `X.pst`, or else goes on to the next place. So the order of the places
  decides first: a program's own `X.pst` hides a library's `X.T.pst`.
- A place that has `X` only for other targets is `E0117`, so that a target never silently gets
  a unit from another place.
- `E0115`: a platform file of a program, or one for a target that doesn't exist.
- A platform file is in the directory it stands in, so code that the files share goes in a
  unit next to them.
- If only the name of the C library differs, the unit is one file, whose `external` blocks
  name the library for each target (§10.1). `Math` is one: it uses libm on Linux and UCRT on
  Windows.

Platform files, what must be the same (`E0821`):

| Exported | The same in every file | May differ |
|---|---|---|
| name | that it is there | |
| routine | names and groups of parameters, types, `var`, defaults, result, the number of overloads | the body, and `unsafe` (§10.4) |
| record | the exported fields, and whether there are private ones | which private ones |
| enum | the members, and the names and types of the exported fields | the private fields, and the values of the members |
| union, trait | the variants, the members | |
| constant | the type | the value |
| alias | | what it stands for: `CLong` is `Int64` on Linux and `Int32` on Windows |
| external routine, C record | | all of it: it may be missing where its block names no library for the targets of the file (§10.1) |

- Declarations that aren't exported may differ.
- The type of a constant is the one written, or the one that its value shows (a literal, a
  conversion `T(x)`). If the value doesn't show it, only the name is compared.
- `X.pst` is for the targets that have no file of their own. An external routine in one file
  matches a routine with its signature in another.
- Checking one of the files (`pst check`, `pst test`, the language server) compares it with
  the others next to it. Only the text of the declarations is compared; the others aren't
  checked for their targets, and one with syntax errors is left out.
- The error is at the declaration, or at the unit's name for something that only another file
  exports.

Platform files and the tools:

- `pst run` and `pst test` build only for the machine they run on. `pst build --target macos`
  checks the program and then fails.
- A platform file is always checked for its own target, whoever names it. A `--target` that
  says otherwise is an error.
- `pst test` on a directory checks every platform file, and runs only the tests for the
  machine. `pst fmt` formats every one.
- What works over the files of a directory and their units (`pst index`, `pst query` and the
  MCP tools over them; references, rename and workspace symbols of the language server) sees
  the machine's target only, next to the files without a target. A request that starts in a
  platform file of another target, as `pst query def OS.windows.pst:12:5`, answers for that
  file and its target.
- There are no files per architecture (`X.linux-x86_64.pst`), and no tool renames a name in
  all files of a unit at once.

The Windows target (not complete yet):

- It makes a PE32+ executable (`.exe`) that calls C with the calling convention of Windows and
  uses the C runtime UCRT (`ucrtbase.dll`).
- The command line is in UTF-8. The standard files are in binary mode, so `\n` is written as
  it is; text goes to a console as UTF-16.
- The standard units have Windows files where they call C differently. A library whose
  `external` blocks name no library for Windows doesn't build for it (`E0993`, §10.1).
- The compiler also runs on Windows, where the target is `windows`: `pst.exe` with `units\`
  and `lib\` beside it. It takes paths with `\` or `/`, and with a drive or a UNC root.

### 3.6 Standard units

The standard units (§14) are ordinary `.pst` files that come with the compiler. They are in
`std/` in the repository, and in `units/` next to the `pst` executable once installed.

`System` is the one that every file uses without saying so. It has the basic types and traits,
`Option`, `Result`, `length` and so on.

**What the compiler provides itself** is declared there too, in blocks `external "pst"`, as C
functions are declared in theirs (§10.1). So hover, go to definition and `pst index` (§15.5)
find a declaration with its doc comment for everything:

```pascal
external "pst"
    { Number of elements. }
    export function length[T](xs: List[T]): Integer
    type
        { Signed 64-bit integer. }
        export Int64
        export List[T]
        export Array[T, N: Integer]
        export Equatable = trait
```

| Provided | In |
|---|---|
| the primitive types (§4.1) | `System` |
| `List`, `Map`, `Set`, `BitSet`, `Array`, `Weak` | `System` |
| the traits `Equatable`, `Ordered`, `Hashable`, `Ordinal`, `Sendable` | `System` |
| `CString`, `Ptr`, `Pointer` | `C` |

**Details**

- Only a standard unit can have an `external "pst"` block (`E0106`).
- A type there is its name and its type parameters, without a definition. A trait is
  `= trait`, without members (with members it is `E0903`); the compiler decides which types
  satisfy it (§4.10).
- Only the types and traits in the table can be declared this way, with the type parameters
  that the compiler gives them, and only in `System` and `C`. Another name, other type
  parameters, or a type without a definition in another `external` block is `E0118`. One that
  `System` or `C` doesn't declare is provided by its name all the same.
- A file `System.pst` somewhere else, as in another checkout of the standard units, takes the
  place of the standard `System` when it is checked, indexed or shown by the language server.
  One without the types that the compiler reads there (`Option`, `Result`, `Order`, `Hasher`,
  `Map`, `BitSet`) is `E0125`: the name is taken.

---

## 4. Types

All type declarations live in `type` sections and have the form `Name = <type-expr>`.

### 4.1 Primitive types

| Type | Meaning |
|---|---|
| `Integer` | signed 64-bit (alias of `Int64`) |
| `Int8`, `Int16`, `Int32`, `Int64` | signed integers |
| `UInt8` (`Byte`), `UInt16`, `UInt32`, `UInt64` | unsigned integers |
| `Real` | IEEE-754 64-bit (alias of `Real64`) |
| `Real32` | IEEE-754 32-bit |
| `Boolean` | `true` / `false`, 1 byte |
| `Char` | Unicode scalar value, 32-bit |
| `String` | immutable UTF-8 text, refcounted; iterated, not indexed (§4.5.1) |

A value is stored at its type's size: 1 byte for a `Boolean`, an `Int8`, a `UInt8` or an
enum of at most 256 members; 2 for an `Int16` or a `UInt16`; 4 for an `Int32`, a
`UInt32`, a `Char` or a `Real32`; 8 for the other numbers. A value held by reference (a
`String`, record, list, array, map, set, `ref` or union) takes 8 bytes, the address of its
block. An alias is stored as its type. The elements of a list are stored
this way, so a `List[Byte]` of a million bytes takes a megabyte; a record's fields and
a routine's variables still take 8 bytes each.

An integer literal's type is `Integer` unless the expected type is another integer type
and the value fits. An argument's expected type is its parameter's, once the other
arguments have fixed any type parameters, and that reaches into a list literal:
`total([1, 2])` for `total(xs: List[Byte])`, and `both([1, 2], y: b)` with `b: Byte`
for `both[T](xs: List[T], y: T)`. Without an expected type (`let xs := [1, 2]`) it is
`Integer`.

### 4.2 Aliases

```pascal
type
    Meters = Real                 { alias: fully interchangeable with Real }
```

### 4.3 Enums

```pascal
type
    Color = (Red, Green, Blue)
```

- A member is written with its enum, `Color.Red`, but bare where the enum is known from
  what it is matched with or an element of: as a `case` label (`Red:`, `Red..Blue:`, §7.6)
  and in a `BitSet` literal (`[Red, Blue]`, §4.5). `Color.Red` there is `E0604`, with a fix.
- Enums are ordinal: a member has a place, `Integer(Color.Green) = 1`, and `Color(1)` is the
  member at a place (it panics, `P0003`, in every build, if there is none). Enums are
  comparable with `<`, usable in `for` and as `BitSet` elements.
- Enums are `Printable`: a member prints as its name.

**Enums with fields.** The members of an enum can carry values of their own: the
numbers a protocol or a C library gives them, a label, the opposite direction. Such an
enum is written with the keyword `enum`: its fields first, as a record's are (§4.4:
a type, an optional default, `export`, directives, a doc comment), then `of` and the
members, one a line, each giving its values by name:

```pascal
type
    Status = enum
        export code: Int32
        label: String := ""
    of
        Legacy(code: -1, label: "legacy")
        Unknown(code: 0)
        Error(code: 5, label: "error")

    Direction = enum
        export opposite: Direction
    of
        North(opposite: Direction.South)
        East(opposite: Direction.West)
        South(opposite: Direction.North)
        West(opposite: Direction.East)
```

- A member is still its place and nothing else: `Integer(m)`, `Status(n)`, `<`, `for`,
  `inc` and `dec`, `BitSet`, `=`, `hash` and `case` go by place, a member takes a byte,
  and `toString(m)` is its name. Each field is a table in the executable's read-only
  data, indexed by place.
- `m.code` reads a field of the member `m`. `Status.Error.code` is a constant: it can be
  a constant's value (`const ErrorCode = Status.Error.code`), a `case` label and a
  directive's argument. A field can't be assigned or passed as `var` (`E0340`, `E0341`).
  `Status.code` names no member (`E0100`): a field is read on a member.
- Fields are private to the unit unless marked `export`, as a record's are; a private
  field can't be read from another unit (`E0321`).
- A field's type is a number, `Boolean`, `Char`, `String` or an enum (its own too), the
  types a directive's arguments take (§5.3).
- A member gives a value for every field without a default, each once and by name, also
  when the enum has one field, as a record is built (§4.4).
- A value (and a default) is known when the program is compiled: a literal, an enum
  member, a constant with such a value, a field of another enum's member, or arithmetic,
  comparisons and conversions (§9.1) on these, reals included (`2.0 * Pi`, `Int32(5)`,
  `Byte(100 + 100)`), which give what they give when the program runs. A value that
  doesn't fit its type, in the field or on the way there (`Byte(300)`,
  `Int32(2000000000) * 4`), is an error. It can name a member of its own enum, but not
  read its own enum's fields. A call, and text with placeholders, has no such value.
- There is no lookup from a value to a member, nor by name: a loop over the members does
  it, `for s in Status do if s.code = n then return Some(s)`.
- A trait that requires a field (§4.10) is satisfied by an enum that has it, where the
  field is visible, as by a record.
- A second name for a member is a constant: `const Obsolete = Status.Error`.
- An enum written with `enum` has at least one field (`E0822`; one without fields is
  written `(A, B)`) and one member (`E0823`). A field of another type is `E0824`. A
  missing or repeated value is `E0512` and one without its name `E0513`, as for a record
  built (§4.4), and `var`
  on one `E0522`; a value of the wrong type, or that doesn't fit it, is `E0300`,
  a name that is no field `E0320`. A value not known when the program is compiled is
  `E0817`, as a directive's argument is (§5.3), and one that reads its own enum's fields
  `E0825`.

### 4.4 Records

```pascal
type
    Point = record
        x: Real
        y: Real
        label: String := ""      { field default }
```

- **Value type.** Assignment copies.
- Construction names every field without a default: `Point(x: 1.0, y: 2.0)`.
  A record with one field names it too, `Circle(r: 1.5)` (`E0512` otherwise, with a fix);
  only a wrapper (below) is built from its value alone: `Some(5)`.
- A record without fields is a value, written by its name alone: `None`. `None()` is
  `E0309`, with a fix. A routine without parameters keeps its parentheses (`deque()`).
- Records are stored like strings (§11), so C can't use them. Records declared in an
  `external` block are C structs instead (§10.5).
- Routines aren't declared in a record: behavior is provided by free functions (§6.6). A
  field can hold a function value (§4.11).
- A **wrapper** is declared with `wrapper` instead of `record` and has exactly one field
  (`E0811` otherwise). It is a record in every way (field access, `=`, layout), except
  that it is built from its value, `Name("x")`, and that a `case` arm (§7.6) or an `is` (§9.1) that names it as a union
  variant names its field's value, not the record: for `Name = wrapper text: String` in
  `Token = Name | Count`, `Name(s):` makes `s` the `String`. That the binding unwraps is
  written in the type's declaration; adding a field to a record variant changes no
  binding. A variant that only carries one value is a wrapper; one with fields that mean
  something on their own (`Circle` with `r`) stays a record.

**Field visibility.** Fields are private to the declaring unit unless marked `export`:

```pascal
type
    export SortedList = record
        export count: Integer        { readable and writable from other units }
        items: List[Integer]         { only this unit's functions can touch it }
```

- Outside the unit, private fields can't be read, written, or named.
- A record with any private field can only be **constructed** inside its unit. Other
  units go through an exported function (e.g. `sortedList()`), so the unit can protect
  invariants.
- `=` still compares all fields, private ones included.

**Resource records.** A record whose unit declares `procedure destroy(var r: R)` for it is a
*resource record*. It exists only behind `ref` (§11.1).

**Operator routines.** Some operators work on a record through a routine of a fixed name
in the record's unit. Nothing else can give an operator a meaning:

| Operator | Stands for |
|---|---|
| `a = b`, `a <> b` | `equals(a, b)`, or `compare(a, b) = Order.Equal` |
| `a < b`, `a <= b`, `a > b`, `a >= b` | `compare(a, b)` against `Order.Equal` |
| `a + b`, `a - b`, `a * b`, `a / b` | `plus(a, b)`, `minus(a, b)`, `times(a, b)`, `divide(a, b)` |
| `-a` | `negate(a)` |
| `x in c` | `contains(c, x)` |
| `c[k]`, `c[i, j]` | `elementAt(c, k)`, `elementAt(c, i, j)` |
| `c[k] := v` | `setElementAt(var c, k, v)` |
| a `Map` key's or `Set` element's hash | `hash(var h, x)` |

No keyword marks them, as none marks `destroy`, `toString` or `iter` (the word `operator`
that once did is `E0051`). A routine is an operator routine when it has one of these
names, is declared in the unit (or program) that declares a record, and takes one of that
unit's records, or a `ref` to one, where the operator takes its record:

- `equals`, `compare`, `plus`, `minus`, `times` and `divide` as their first or second
  parameter;
- `hash` as its second parameter, or as its first when that isn't a `Hasher`;
- `negate`, `contains`, `elementAt` and `setElementAt` as their first parameter.

An operator routine has its operator's shape, `R` being a record of its unit itself,
not a `ref`:

| Routine | Shape |
|---|---|
| `equals` | `function equals(a, b: R): Boolean` |
| `compare` | `function compare(a, b: R): Order` |
| `hash` | `procedure hash(var h: Hasher, x: R)` |
| `plus`, `minus`, `times`, `divide` | `function plus(a: A, b: B): C`, with `A` or `B` an `R` |
| `negate` | `function negate(a: R): T` |
| `contains` | `function contains(c: R, x: T): Boolean` |
| `elementAt` | `function elementAt(c: R, k: K): T`, with one key or more |
| `setElementAt` | `procedure setElementAt(var c: R, k: K, value: T)`, with one key or more |

No other parameter is `var` and none has a default. A routine of another shape is an
error at its declaration that gives the shape (`E0730`): in a unit declaring `Graph`,
`compare(g: Graph, a, b: Node): Order` takes a `Graph` first, where `compare` takes
its record, so it is `Graph`'s `<` with three parameters; it needs another name, such
as `compareNodes`. So is `divide(g: ref Em, ...)` in the unit of `Em`. A routine that
takes the unit's records only elsewhere is ordinary: `contains(xs: List[Node], n:
Node)`, or `hash(var h: Hasher, n: Integer)` in System, whose record `Hasher` comes
first. Outside a record's unit the names are free: another unit's `equals(a, b: Path)`
is an ordinary function, and `=` on a `Path` doesn't call it.

```pascal
function equals(a, b: Version): Boolean
function compare(a, b: Version): Order       { Order = (Less, Equal, Greater) }
procedure hash(var h: Hasher, v: Version)     { combine(var h, v.major) ... }
function plus(a, b: Money): Money
function times(a: Money, n: Integer): Money
function elementAt(g: Grid, x, y: Integer): Integer
procedure setElementAt(var g: Grid, x, y: Integer, value: Integer)
```

- `equals`, `compare` and `hash` give a record its own equality, order and hash: for a
  queue in a circular buffer, or a version with a note that doesn't count. `=` and `<>`
  use `equals` also where the record is a field, a list element, a variant or a map key:
  `=` on a record holding a `Version` uses it for that field. A record has one of each
  (`E0731` for a second).
- `compare` makes the record `Ordered`, so `sort` and `SortedMap` use it. Without an
  `equals`, `compare` is its `=` too; with one, they must agree.
- A record with its own `=` is `Hashable` only with its own `hash` too, which feeds what
  makes values equal to System's `combine(var h, x)`, for any `Hashable` `x`. Equal
  values must hash alike.
- A generic record's `equals`, `compare` and `hash` take the record's type parameters,
  in order, with any bounds they need: `function equals[T: Equatable](a, b: Ring[T]):
  Boolean`. `Ring[F]` is `Equatable` only if `F` satisfies them.
- The others are routines that an operator calls, and that can be called by name too.
  An operator chooses among the overloads of the name in the operands' units, which the
  operands bring, visible or not (§4.10), as for a call: `2 * m` and `m * 2` need a
  `times` each. An arithmetic operator on a record means only its routine: `-` is
  `minus` and nothing else.
- `c[k]` is one element, read or written: when a record has an `elementAt` and a
  `setElementAt` for the same keys, the one gives the type the other takes (`E0732`
  otherwise). Without a `setElementAt`, `c[k]` can't be assigned. Unlike a `Map`'s
  `m[k]`, it isn't a `var` argument.

### 4.5 Arrays, lists, maps, sets

| Type | Semantics |
|---|---|
| `Array[T, N]` | fixed length `N` (compile-time constant), a value, C-compatible inside C records (§10.5); `filled(x)` makes one |
| `List[T]` | growable, 0-based |
| `Map[K, V]` | hash map in insertion order; `K` must satisfy `Hashable` |
| `Set[T]` | hash set; `T` must satisfy `Hashable` |
| `BitSet[T]` | `T` must be an ordinal type with at most 256 values (`E0701`); stored as a bitset |

All indexing is 0-based and bounds-checked, in release builds too (panic `P0001`).

Collections that do the same thing call it the same: `first(xs)` and `last(xs)` (an
`Option[T]`) on a `List` and an `Array` as on a `Deque`, `keys(m)` and `values(m)` (a
`List`) on a `Map` as on a `SortedMap`, `toList(s)` on a `Set` and a `BitSet` as on a
`SortedSet`. The traits in `Collections` (§14) say what each kind has. `elementAt(xs, i)`
and `contains(s, x)` are `xs[i]` and `x in s` for code generic over a collection, where
the operators aren't known.

#### 4.5.1 Strings are iterated, not indexed
Indexing syntax promises O(1) access, which UTF-8 text can't provide, so `s[i]` doesn't
exist on `String` (`E0310`, with a fix suggesting `for c in s`, `toBytes` or `slice`).

- `for c in s do` / `toChars(s)` iterate over `Char`s (§4.14).
- `charCount(s)` is the number of `Char`s, computed once when the string is created (O(1)).
  `byteLength(s)` is the UTF-8 size. There is no `length(s)` for strings: `length`
  counts the elements of a collection, and a string has two sizes to choose from.
- `toBytes(s)` returns a copy of the UTF-8 bytes as a `List[Byte]`, with real O(1) indexing
  for parsers.
- **Positions are byte offsets.** `find(s, sub, start := 0): Option[Integer]` returns one, and
  `slice(s, from, to)` takes them. An offset that isn't on a `Char` boundary panics (`P0006`).

### 4.6 Value semantics everywhere (except `ref`)
`String`, records, unions, `List`, `Map`, `Set` and `BitSet` behave as **values**: assignment and parameter
passing produce logically independent copies. They are implemented as refcounted buffers
with **copy-on-write**, so copies are O(1) until mutated.

A `List` is one block holding its length, its capacity and its elements; the compiler
provides only that block, indexing, `length` and an internal `resize`; an `Array` is the
same block. `add`, `append`,
`insert`, `remove`, `removeLast`, `concat`, `sort` and `in` are ordinary Pasthon routines in
System, built on those; the compiler writes `add` and `append` in place where they are
called, so adding to a list that is its variable's own and has room is a store, not a
call. Growing at least doubles the capacity, so `add` is amortized O(1). (Growing by
half instead measured the same, in time and in memory: on Linux, `realloc` grows a large
block in place.)

- `append(var xs, ys)` adds the elements of `ys` after those of `xs`, in place, copying
  each once: building a list from parts, where `xs := concat(xs, ys)` copies `xs` each
  time.

- `insert(var xs, index, x)` puts `x` at `index` (`0 <= index <= length(xs)`, else `P0001`),
  moving the elements from there up.
- `sort(var xs)` sorts a list of an `Ordered` type ascending; `sort(var xs, less: f)` sorts
  by a function `f(a, b): Boolean` that says whether `a` goes before `b`;
  `sort(var xs, key: f)` sorts by an `Ordered` key `f(x)`, computed once per element. All
  are stable merge sorts, O(n log n).

A `String` is one block holding its length in bytes and in characters, its UTF-8 bytes
and a NUL. Text built by appending, `s := "{s}{x}"` or `s := "{s}, "`, where `s` is a
variable or `var` parameter that no other part of the text names, is appended in place
when `s` holds the only reference to its text: building a text this way costs amortized
O(1) per byte, as `add` does on a list. When the block is full it grows to at least
twice its size, so most appends only write the new bytes. A string whose block is at most
256 bytes is copied into a new one, and so is one that another variable, a list or a
`toCString` (§10.2) still holds, which keeps its text. Any other form builds a new string,
copying all of its parts: `s := "{x}{s}"`, `s := "{s}{s}"`, `t := "{s}x"`, and appending
to a field or an element, `r.text := "{r.text}x"`.

A `Map` is a record in System holding lists of keys, values and hashes, in insertion
order, plus an open-addressing slot table that points into them. The compiler provides
only the `[k: v]` and `[:]` literals, `m[k]`, `k in m`, and an internal `hash`; everything
else is Pasthon in System. `Map(...)` can't be written outside System (`E0308`).

- `m[k]` reads a value and panics `P0008` if the key is missing; `m[k] := v` inserts or
  overwrites; `m[k]` is also a `var` argument (`inc(var m[k])`), which panics `P0008`
  for a missing key.
- `k in m`, `length(m)`, `remove(var m, k)` (no-op for a missing key), `get(m, k): Option[V]`,
  `getOr(m, k, default)`. All are O(1) on average.
- `keys(m)` and `values(m)` are `List`s in insertion order. They are the map's own lists,
  without a copy, unless a removed entry is still in them; then they are O(n).
- Iterating gives keys (`for k in m`) or entries (`for k, v in m`) in insertion order;
  overwriting keeps a key's place, removing and re-adding moves it to the end.
- `=` compares contents regardless of order: System gives `Map` its own `equals` and `hash`
  (§4.4), so a map with `Hashable` values is `Hashable`, and equal maps hash the same.
- `remove` leaves a tombstone; the table is rebuilt (and compacted) when it is 3/4 full.

A `Set` is a record in System holding a `Map` from its elements to `true`; everything but
the literals, `x in s` and the operators is Pasthon in System.

- A literal lists elements: `[]`, `["a", "b"]`. A range `a..b` is `E0305` in it.
- `a + b` (union), `a - b` (in `a`, not in `b`), `a * b` (intersection), `a <= b` (`a` is a
  subset of `b`), `a >= b` (superset), `=`, `<>` (regardless of order); both sides of one
  set type. `<`, `>`, `/`, `div` and `mod` on sets are `E0305`.
- `add(var s, x)` (no-op if present), `remove(var s, x)` (no-op if absent), `length(s)`,
  `x in s`. All are O(1) on average; the operators are O(n). `toList(s)` gives the
  elements in iteration order.
- The order of iteration is unspecified (insertion order, for now). `Set(...)` can't be
  written outside System (`E0308`).

A `BitSet` is the Pascal set: a record in System holding 256 bits, one per possible
element: Boolean, Byte, Int8 or an enum with at most 256 members (`BitSet[Char]` and
`BitSet[Integer]` are `E0701`; use a `Set`). Element `x` is bit `Integer(x)` minus that of
the type's first value. The compiler provides the literals, `x in s`, the operators and
the element-to-bit mapping; the rest is Pasthon in System.

- A literal lists elements and ranges, as in Pascal: `[]`, `[1..9, 32]`; `[5..3]` is
  empty. Where a `BitSet[Color]` is expected, the members of `Color` are written bare,
  `[Red, Green..Blue]` (§4.3), and looked up in `Color` first, as labels are (§7.6). A
  literal with a range is a `BitSet` even with nothing expected: `b in [1..9, 32]` is `BitSet[Byte]` for
  a `b: Byte`; elsewhere, `a..b` is `E0305`.
- The operators, `add`, `remove`, `length`, `toList` and `in` are those of `Set`.
- Iterating gives the elements in order of their place (`Integer(x)`). `BitSet(...)` can't be written outside
  System (`E0308`).

The only aliasing in the language comes from `ref T` (§4.9).

### 4.7 Unions (tagged)

```pascal
type
    Circle = record
        r: Real
    Rect = record
        w: Real
        h: Real
    Shape = Circle | Rect
```

- Each variant is an existing type. Variant types in one union must be distinct.
- A long union is parenthesized, so it can go over several lines (§2: lines continue
  only inside brackets); `(A | B)` is a union, `(A, B)` an enum. The formatter breaks
  it before `|`, each line as full as fits:
  ```pascal
  export Key = (
      Character | Control | FunctionKey | Unknown | Enter | Escape | Backspace | Tab
      | ArrowUp | ArrowDown | ArrowLeft | ArrowRight | Home | End | Delete
  )
  ```
- A value of variant type converts implicitly to the union (`var s: Shape := Circle(r: 1.0)`).
  This is the only implicit conversion in the language.
- The conversion reaches into list and map literals wherever a `List[Shape]` or a
  `Map[K, Shape]` is expected, including arguments, also of an overloaded routine (§6.7):
  `total([Circle(r: 1.0), Rect(w: 1.0, h: 2.0)])`. A number literal converts to a union
  that has `Integer` or `Real` as a variant.
- A variant comes out with `case ... of` (§7.6), which must be exhaustive, or with
  `if x is V(v) then` (§9.1) for one variant.

### 4.8 Option and Result
Defined in `System` as ordinary unions:

```pascal
type
    Some[T] = wrapper
        value: T
    None = record
    Option[T] = Some[T] | None

    Ok[T] = wrapper
        value: T
    Err[E] = wrapper
        error: E
    Result[T, E] = Ok[T] | Err[E]

    Done = record
```

`Done` is what a `Result` holds when its routine has nothing to give but can fail:
`function save(...): Result[Done, String]` ends with `return Ok(Done)`, and is called as a
statement with `try save(...)` (§9.2).

`Some`, `Ok` and `Err` are wrappers (§4.4): a `case` arm or an `is` names what they hold,
`Some(v): use(v)`, `Err(e): writeln(e)`; they are built from it, `Some(3)`, `Err("no")`.

`is` asks which one a value holds: `o is None`, `r is Ok(_)` (§9.1). `value(o)` gives what
a `Some` or an `Ok` holds and panics on `None` and `Err` (`P0005`), and `getOr(o, default)`
gives `default` then. `isSome`, `isNone`, `isOk` and `isErr` in `System` are the older form
of `is`, and get warning `W0808`.

### 4.9 References

```pascal
type
    Node = record
        value: Integer
        next: Option[ref Node]
```

- `ref T` is a non-null, refcounted pointer to a heap-allocated `T`.
- Create with `new(value)`: `let n := new(Node(value: 1, next: None))`.
- Field access auto-dereferences: `n.value`.
- Whole-value access uses the built-in `deref`: `deref(n)` reads (copies the pointee out),
  `deref(n) := other` replaces the pointee. `deref` is a keyword, and the only call form
  allowed on the left of `:=`.
- `=` on two refs compares **identity**. Compare contents with `deref(a) = deref(b)`.
- A `let` binding of a ref can't be rebound, but the pointee can still be mutated.
- `Weak[T]` holds a non-owning reference: `weak(r)` creates it, `w.get(): Option[ref T]`.
  Use it to break cycles; strong reference cycles leak. Once the last strong reference
  goes away, `get` gives `None` (the pointee is freed even while weak references remain).
  `=` on two weak references is true if they refer to the same pointee, or both to none.

### 4.10 Traits

Traits are **compile-time constraints only**. They have no runtime representation
and cannot be used as the type of a value, field, or list element (error `E0420`).
Use a union for runtime polymorphism.

```pascal
type
    Measurable = trait
        function area(this): Real

    Scalable = trait
        procedure scale(var this, k: Real)

    Named = trait
        name: String

    Mergeable = trait
        function merged(this, other: This): This
```

- `this` stands for the first parameter of the required function. `var this` means the
  implementation takes its first parameter as `var`, or as a plain `ref` type: changing
  through a `ref` needs no `var` (§6.6), so `read(f: ref File, ...)` meets `read(var this,
  ...)` for `ref File`.
- `This` is the type being checked.
- A trait can require **fields** and **functions**. A record's or an enum's field (§4.3)
  satisfies a required field where it is visible: exported, or inside its own unit. A
  private field stays private through a trait as through a name.
- **Structural satisfaction:** type `X` satisfies trait `Tr` if `X` has every required field
  (same name and type) and, for every required function, a function with that name
  exists, visible or brought by `X` (below), whose first parameter is `X` (or `var X`)
  and whose remaining signature matches after substituting `This := X`. No `implements`
  declaration exists.
- **A type brings its own unit.** Where Pasthon looks for a routine because of a value's
  type, and not because the code names it, it looks among the routines visible there and
  also among those that the unit declaring the type exports. That is a function a trait
  requires when a type is checked against the trait (`Printable`'s `toString`,
  `Iterator`'s `next`, the members of a bound, §8.2); what the language calls for a value
  (interpolation and so `write`, §2.8; `iter` and `entries` for `for`, §4.14); and the
  operator routines (§4.4), which are those of the operands' units only. So a unit that
  gets a `Path` from `Files::currentDirectory()` writes `"{p}"` without `uses Paths`. The unit is
  the one of the type's declaration, behind a `ref` its target's: `List[Path]` brings
  System, whose `toString` for lists then checks `Path` against `Printable`, which brings
  Paths. A call by name doesn't change: `toString(p)` needs `toString` visible. The
  routines found both ways are one set, ranked as a call ranks overloads (§6.7): one
  without type parameters before a generic one. Two left that fit equally (a visible one
  and the type's own, as two visible ones) are an error where the trait is checked
  (`E0421` in a string, `E0700` for a bound, `E0350` for a loop), so a routine in sight
  never silently differs from the one the type brings.
- Combined bounds: `[T: Measurable + Named]`.
- **Generic traits** take type parameters: `Iterator[T]`. In a bound they are applied like
  types: `[T, I: Iterator[T]]`. A type argument used only in a bound (here `T`) is inferred
  from the signatures of the satisfying type (here, from `next`'s return type).

Built-in traits in `System`: `Iterator[T]` and `FallibleIterator[T, E]` (§4.14), `Sendable` (§11.2), `Equatable` (`=`), `Ordered` (`<` etc.), `Hashable`,
`Ordinal` (integers, `Char`, `Boolean` and enums: Pascal's ordinal types; also
`Equatable` and `Hashable`), `Printable` (`toString(this): String`).

`Equatable`, `Ordered`, `Hashable`, `Ordinal` and `Sendable` are decided by the compiler from the
type's structure (e.g. a record is `Equatable` if all its fields are; a record, a union
and a `List` are `Hashable` if their fields, variants or elements are, so `Option[String]`,
`Pair[Integer, String]` and `List[List[Char]]` can be map keys), or by a record's own
operator routines `equals`, `compare` and `hash` (§4.4). `Printable` is
satisfied built-in by primitives (except C types) and enums, and structurally
(a `toString`, visible or brought by the type) by everything else.
System declares `toString` for `List`, `Map`, `Set` and `BitSet` with Printable items, so
they print as `[1, 2]`, `[a: 1, b: 2]` (insertion order; `[:]` when empty), `[b, a]`
(unspecified order) and `[Red, Blue]` (in order of place); items show by their own `toString`, so strings appear without quotes. It
declares one for `Option` and `Result` with Printable contents too: `Some(1)`, `None`,
`Ok(12)`, `Err(no digits)`.
A `Real` prints with the fewest significant digits that read back as the same value,
always as a real literal would be written: `2.0`, `0.1`, `1500.0`, in full below 10^16
and with an exponent from there or below 0.0001 (`1.0e+16`, `1.5e-07`); and `inf`, `-inf`
or `nan`. A `Real32` prints the same way with up to 9 digits, in full below 10^7
(`0.1`, `9999999.0`, `1.0e+07`).

### 4.11 Function types

```pascal
type
    BinOp = function(Integer, Integer): Integer
    Callback = procedure(String)
```

A value of function type is a named top-level routine or a lambda. A generic function must
be instantiated to be used as a value: `apply(max[Integer])`.

A **lambda** writes a function value inline: its parameters, `=>`, and one expression.

```pascal
sort(var people, key: p => p.name)
let found := find(iter(people), p => p.name = wanted)
let add: function(Integer, Integer): Integer := (a, b) => a + b
let tick: function(): Integer := () => count + 1
```

Lambdas are restricted so that the common, safe cases work and the classic bugs can't happen:

- The body is a single expression, never a block. For a procedure type, it's a call with
  no value. A lambda that is the whole right side of `:=` / `var` / `let` or `return` may
  have a `case` expression as its body:
  ```pascal
  let area: function(Shape): Real := s => case s of
      Circle(c): pi * c.r * c.r
      Rect(r): r.w * r.h
  ```
- Parameter types come from the expected function type, so a lambda can only appear where
  one is expected (`E0806`), with as many parameters (`E0807`). When that type's result
  is a type parameter still to infer, as `K` of `sort(var xs, key: f)`, the type of the
  body gives it.
- `try` in the body leaves the lambda (§9.2).
- Captures are **by value**: the lambda keeps a copy of each variable it uses, taken when it
  is created. There is no shared loop-variable bug, and captured variables can't be changed
  through it (`E0341`). A lambda that captures nothing is as cheap as a named routine.
- A lambda is `Sendable` if all its captures are.

### 4.12 Generic types

```pascal
type
    Stack[T] = record
        items: List[T]

    Matrix[T, Rows: Integer, Cols: Integer] = record
        cells: Array[T, Rows * Cols]
```

See §8 for instantiation rules.

### 4.13 C types (interop only)
Available from the `C` unit:

| Pasthon | C |
|---|---|
| `CInt` = `Int32`, `CUInt` = `UInt32` | `int`, `unsigned` |
| `CLong` = `Int64`, `CSize` = `UInt64` | `long`, `size_t` |
| `CDouble` = `Real`, `CFloat` = `Real32` | `double`, `float` |
| `CChar` = `Int8` | `char` |
| `CString` | `const char*`, NUL-terminated |
| `Ptr[T]` | `T*`, unmanaged, nullable |
| `Pointer` | `void*` |

`Ptr`/`Pointer` are unmanaged and can be dereferenced (`deref(p)`, same form as for `ref`) only inside functions marked `unsafe` (§10.4).
`isNull(p)` tests a `Ptr[T]`, `Pointer` or `CString` for null, outside `unsafe` too (§10.2).
`addr(var x): Ptr[T]` gives the address of a variable, or of a field of a C record in one
(§10.5). It is allowed only inside `unsafe` functions, and only for C-compatible types
(§10.1). The pointer is valid while the variable is in scope and not reassigned (assigning
a C record variable may move its bytes). Of an `Array[T, N]` it gives a `Ptr[T]` to the
first element, as C passes arrays: `pipe(addr(var p.ends))`. An `Array` variable keeps
each element in an 8-byte word, so it may go to C this way only if `T` is 8 bytes in C
(`Integer`, `Int64`, `UInt64`, `Real`, pointers); other arrays go to C as a field of a C
record (`E0901`).

Sized integers (`Int8` … `UInt64`) are checked like `Integer`: arithmetic that leaves the
type's range panics (`P0002`) in debug builds and wraps in release ones. Conversions
between integer types (`Int32(x)`) are checked the same way; `cast[T](x)` truncates without
checking.

### 4.14 Iterators
```pascal
type
    Iterator[T] = trait                       { in System }
        function next(var this): Option[T]

    FallibleIterator[T, E] = trait            { in System }
        function next(var this): Result[Option[T], E]
```

- An iterator is an ordinary record holding its state, plus a `next` function. Satisfaction
  is structural, as for every trait.
- A type is **iterable** if a function `iter(c: C): I`, visible or brought by `C`
  (§4.10), exists where `I` satisfies `Iterator[T]`. Every iterator is iterable as itself.
- `for x in e do <body>` means:
  ```pascal
  var it := iter(e)          { or a copy of e, if e is already an Iterator }
  while true do
      case next(var it) of
          Some(s):
              let x := s         { x is a fresh let binding }
              <body>
          None:    break
  ```
  Each loop is instantiated for its concrete iterator type, so `next` is a direct call.
- An iterator whose items can fail to be read, from a file or an archive say, is a
  `FallibleIterator`: its `next` gives `Ok(Some(x))` for an item, `Ok(None)` at the end and
  `Err(e)` when reading fails. Everything said here of iterators holds for it, `iter`,
  `entries` and `for k, v` included, except that the loop can fail: an `Err` ends it, and
  the loop variable is still the item, a `T`. Such a loop is written `try for` (§7.5), or
  is a `for` expression that gives a `Result` (§9.4). The adapters and consumers below take
  an `Iterator` only.
- `for _ in e do` iterates without binding.
- `List`, `Array`, `String` (chars) and enum types (`for c in Color do`, all members in
  order) are iterated directly by the compiler, without `iter`. `Map`, `Set` and
  `BitSet` have an `iter` in System: a map's yields its keys, a set's its elements.
- Two or more loop variables bind the fields of the items, which are records, in the order
  the record declares them:
  ```pascal
  for key, value in stock do                { Entry[K, V] }
  for i, line in enumerate(iter(lines)) do  { Indexed[T] }
  for name, _, age in people do             { the second field isn't needed }
  ```
  There are exactly as many as the record has fields, and `_` skips one. Items that are no
  record or have another number of fields are `E0351`, and a field that is private to
  another unit can only be skipped (`E0321`). The items are those of `entries(x)` if an
  `entries`, visible or brought by `x`, takes it (`Map`, `SortedMap`), else those `x`
  gives itself.
- **Snapshot semantics.** An iterator holds its own copy of the collection. With
  copy-on-write (§4.6) this is O(1). Mutating the collection inside the loop copies the
  buffer, and the loop keeps iterating the original contents. Iterators never dangle and
  never observe concurrent modification.
- The same holds for an iterator: `for x in it` advances a copy, and `it` is unchanged
  after the loop. An adapter that consumes the iterator it wraps calls
  `next(var it.source)` instead of looping over it.
- Generic code accepts iterators, not collections: `count(iter(xs))`. The error for
  `count(xs)` has the fix that writes `iter` (`E0700`, or `E0511` with overloads).

```pascal
type
    CharIterator = record
        text: String        { refcounted copy, O(1) }
        pos: Integer        { byte offset }

function iter(s: String): CharIterator
    return CharIterator(text: s, pos: 0)

function next(var it: CharIterator): Option[Char]
    if it.pos >= byteLength(it.text) then
        return None
    let c := decodeUtf8At(it.text, it.pos)
    it.pos := it.pos + utf8Width(c)
    return Some(c)

function count[T, I: Iterator[T]](it: I): Integer
    var n := 0
    for _ in it do
        inc(var n)
    return n
```

**Built-in iterables:** `List`, `Array`, `Set`, `BitSet`, `Map` (keys), `String` (Chars), enum types
(all members in order). Integer ranges use `for i := a to b do` (§7.5), the only way to
loop over integers.

**Adapters in `System`.** Each one is a generic iterator record plus `next`, so loops over
them compile to direct calls with no allocation:

| Adapter | Yields |
|---|---|
| `take(it, n)` / `skip(it, n)` | first `n` / all but first `n` |
| `zip(a, b)` | `Pair[A, B]` (fields `first`, `second`) until either ends |
| `enumerate(it)` | `Indexed[T]` (fields `index`, `value`) |
| `toChars(s)` | `Char`s of a string |

**Consumers:** `collect(it): List[T]`, `count`, `sum`, `any(it, pred)`, `all(it, pred)`,
`find(it, pred): Option[T]`.

There is no `map` or `filter`: a `for` expression (§9.4) is the one way to map and filter,
`for x in xs do if x > 0 then double(x)`. A `predicate` is a named function
or a lambda (§4.11): `any(iter(xs), x => x < 0)`.

---

## 5. Declarations

### 5.1 Constants

A `const` section gives names to values that never change. The type follows from the value.

```pascal
const
    MaxCount = 1000
    Tau = 2.0 * Math::Pi
    Origin = Point(x: 0.0, y: 0.0)
    Weekdays = ["mon", "tue", "wed", "thu", "fri"]
```

The value is any expression that uses only constants and routines. `const` sections are at top
level; in a routine, `let` does the same (`E0202`).

**A file as a constant.** With the directive `embed(path)` (§5.3), a constant holds the
contents of a file, read when the program is compiled. It is written with its type and without
a value:

```pascal
const
    embed("help.txt") Help: String
    embed("logo.png") Logo: List[Byte]
```

| Type | Holds |
|---|---|
| `String` | the text of the file, which must be UTF-8 |
| `List[Byte]` | its bytes |

So a help text or a sample stays a file of its own, to edit and test as such. The path is
relative to the file of the unit.

**Details**

When the value is made:

- A literal, a name and arithmetic on those are known when the program is compiled. Anything
  else (a call, a list, map or record, text with placeholders) is made when the constant is
  first used, and kept. So a table costs its construction once, however many routines use it,
  and a function in the value runs at most once.
- An embedded file is data in the executable, and using it costs nothing.
- Changing a copy of a constant leaves the constant as it is, as for any value (§4.6).
- When the program ends normally, not by `halt` or a panic, the constants that were made are
  released, the last one first. That runs the destroy hooks of the resource records in them
  (§11.1).

What a constant can hold:

- Nothing in it may be a `ref`, `Weak`, `Ptr` or `Pointer` through which a value could be
  changed (`E0819`), because every routine would then share and change it. A `ref` to a
  `const record` (§11.1) is allowed, as its fields never change.
- A cache is therefore not a constant, but a value that its caller makes and passes.

Errors with `embed`:

- `E0820`: the file can't be read, or isn't UTF-8 for a `String`.
- `E0831`: the type is neither `String` nor `List[Byte]`.
- `E0832`: a constant without a value that has no `embed`.
- `E0833`: an `embed` on a constant that has a value.

### 5.2 Local variables

`var` declares a variable that can change, `let` one that can't.

```pascal
var count := 0               { can change; the type follows from the value }
var total: Real := 0.0       { the type is written }
let name := "bob"            { can't change }
```

**Details**

- Every variable gets a value where it is declared (`E0201`).
- A `let` can't be assigned (`E0340`) or passed as a `var` argument (`E0341`).
- A variable can't have the name of another one that is visible in the same routine (`E0205`).
- A variable that is never used is an error (`E0206`). Remove it, or drop the value: the fix
  turns `var x := f()` into `_ := f()`.
  - Reading a variable uses it, and so does passing it as `var`. Assigning to it doesn't.
  - The variables of `for ... in` and the names in `case` labels count too (the fix writes
    `_`), but not the counter of `for i := a to b`.
  - Under `pst run` and `pst test` and in the language server it is warning `W0206` instead,
    so that a program that is being written can run. `pst check` and `pst build` make it an
    error.

### 5.3 Directives

A directive is data on a declaration, for tools, generators and the compiler to read: what
Java calls an annotation, and C# and Delphi an attribute. It is checked like the rest of the
program, and does nothing by itself. It is written in front of the declaration, as
`deprecated` is here:

```pascal
deprecated("use findOrder")
export function order(id: Integer): Option[Order]
```

**The compiler's directives** are declared in `System`:

| Directive | On | Does |
|---|---|---|
| `deprecated(message: String := "")` | type, field, enum member, constant, routine | a use from another file is warning `W0804`, with the message |
| `embed(path: String)` | constant | gives it the contents of a file (§5.1) |
| `symbol(name: String)` | external routine | its name in C (§10.1) |
| `linkStatic(libraries: List[String])` | program | links these C libraries into the executable (§10.1) |
| `runPath(paths: List[String])` | program | says where the executable looks first for its C libraries (§10.1) |
| `generated` | program, unit | says that a program wrote the file, so that the formatter leaves it alone (§15.3) |

**Directives of your own** are declared with `directive`, what they may be put on in brackets,
and their parameters:

```pascal
{ The JSON key of a field; tools/Reflect reads it. }
export directive[field] jsonKey(key: String)
{ Has tools/Reflect write a codec for the record. }
export directive[type] reflect
{ A route of the web server; the generator of its routing table reads it. }
export directive[routine] get(path: String)
{ The query parameter that a routine's parameter comes from; the same generator reads it. }
export directive[parameter] query(name: String)

type
    reflect export Order = record
        jsonKey("order_id") export id: Integer
        jsonKey("item_count") export count: Integer := 1

get("/orders/\{id}")
deprecated("use findOrder")
export function order(query("max") limit: Integer): Result[Order, String]
```

The doc comment of a directive says what reads it. (`\{` is a literal brace, §2.8.) The
program itself doesn't see directives, unless a generator writes them into code:
`tools/Reflect` turns a field's `jsonKey` into a `Reflect::Tag` value, which the `fieldKey` of
a format reads. Data that belongs to the members of an enum and that the program uses is
written as fields of the enum (§4.3).

**Details**

Declaring one:

- It is `directive[kinds] name(params)`, with the name in lowerCamel (§2.5). Without
  parameters it has no parentheses. It is exported as other declarations are.
- The kinds are `unit`, `type`, `field`, `member` (of an enum), `constant`, `routine` (also a
  trait's or an external one), `parameter` and `test`. Without brackets it can go on anything.
- A parameter is a value (no `var`, `this` or `...`) of a number type, `Boolean`, `Char`,
  `String`, an enum, or a `List` of these. It can have a default.
- A parameter or a kind that a directive can't have is `E0828`. Its name can't be a keyword.
- No unit can declare a directive with the name of one of `System`'s (`E0113`). The compiler
  knows those six by their declarations in `System`, and has no others.

Using one:

- It is `name`, `name(args)` or `Unit::name(args)`. The arguments are written as in a call:
  first those by position, then those by name, and one with a default can be left out.
- An argument is known when the program is compiled: a literal, an enum member, a constant
  whose value is one of these or arithmetic on them, or a list of these (`E0817`).
- `E0826`: arguments that don't fit the parameters. `E0827`: a directive twice on one
  declaration. `E0816`: one on a declaration of a kind that it isn't for.
- `@get("/x")` and `[Get("/x")]`, as other languages write it, are `E0814`, with a fix to
  `get("/x")`.

Where it stands:

- On a unit or program (before `unit` or `program`), a type, a field, an enum member, a
  constant, a routine, a routine of a trait, a parameter, an external declaration and a test.
  A variant of a union has its directives at its record. Local variables and statements have
  none.
- First on the line of the declaration, before `export` and `unsafe`:
  `(Small, deprecated Medium, Large)` for a member.
- Or on lines of its own directly above, with the same indentation, wherever no statement can
  stand: everywhere in a unit, and in a program in `type` and `const` sections, records,
  traits and `external` blocks.
- At the top level of a program, a line above a routine or test is a call (§3.3). So there the
  directives stay on the line of the declaration. A line with only directives there is
  `E0815`, with a fix that joins the lines.
- In brackets line ends don't count (§2.2), so a parameter or an enum member can have a line
  of its own with its directives.

Names:

- Directives have names apart from all others: a directive `get` and a function `get` don't
  clash. Where a directive stands, only directives are looked up: those of the unit itself,
  then those that `System` and the units in `uses` export (§3.5).
- If two units in `uses` export one of the same name, it is written with its unit (`E0110`).
- The parser needs no lookup: in front of a declaration, a lowerCamel name, with or without
  arguments, is a directive, as no declaration starts with one.

What the tools do with them:

- Nothing runs in the compiler (§17). What `System`'s directives mean shows in the executable,
  in the value of a constant and in warnings, never in a type.
- A generator writes `generated` at the top of its files, as `generatedHeader` of the library
  `PasthonSource` does (§14.1).
- `pst ast` and `pst index` show the directives of each declaration, with their unit and for
  each argument its parameter, type and text. `pst query directive NAME [PATH] [-r]` lists the
  declarations that have one, and so does `pst_symbols` of the MCP server with `directive`.
- In an editor, hover shows the declaration and the doc comment of a directive, completion
  offers directives outside the bodies of routines, and go to definition, references and
  rename know them.
- The formatter keeps them on the line of the declaration while that fits. In a routine it
  first breaks the parameter list, one parameter per line. Only if the line up to the `(` is
  still too long, it puts the directives above it, one per line, except at the top level of a
  program (§15.3).

---

## 6. Functions and procedures

### 6.1 Syntax
```pascal
function name[TypeParams](params): ReturnType
    requires <bool-expr>          { zero or more, first lines of body }
    <statements>

procedure name[TypeParams](params)
    <statements>
```

- `function` must return a value on every path (`E0501`). `procedure` returns nothing.
- Calling a function and ignoring its result is an error (`E0502`); assign it to `_` (§7.9).

### 6.2 Parameters
- `x: T`: by value. As in Pascal, it is a variable of the routine: it starts as the
  argument, and the routine may assign it or pass it as `var`; the caller never sees the
  change, since values are copied (§11). A routine that changes its argument needs no
  second name:
  ```pascal
  function withVertex(graph: Graph, way: Way): Graph
      replace(var graph, way)
      return graph
  ```
  A lambda's parameters can't be changed (`E0340`): it has no statements. A `var` that only
  copies a value parameter which isn't read after it gets warning `W0803` from `pst
  check`, with a fix that drops the copy and changes the parameter itself; a cursor whose start is still read (`var i := start`) doesn't.
- `var x: T`: by reference, mutable; the caller sees changes.
- Default values: `sep: String := ", "`. Only trailing parameters may have defaults.
- **Parameter groups** (Pascal style): `a, b: T` declares several parameters with one type.
  Grouping declares them *interchangeable in role*, which affects named arguments (§6.4):
  `function max[T: Ordered](a, b: T): T`, `procedure swap[T](var a, b: T)`.

### 6.3 Call-site `var`
An argument passed to a `var` parameter must be marked `var` at the call site:

```pascal
swap(var a, var b)
```

There are no exceptions to this rule. Because dot syntax can't carry a `var` marker,
functions whose first parameter is `var` can't be called with dot syntax (§6.6).
Every call that may mutate an argument shows `var` at that argument.

- Arguments are evaluated in two rounds: first the value arguments, then the `var`
  places, each in the order of the parameters, also when named arguments are written in
  another order: `f(b: say(2), a: say(1))` says 1 first. So in `add(var p.items, length(p.items))` the length is read
  before `p.items` is bound.
- A `var` argument that is a whole variable is passed by reference. Any other place (a
  field `p.x`, an element `xs[i]`) is copied in before the call and copied back after it.
  Where no program can tell the difference, the compiler *moves* the value out instead
  of copying it, also when another `var` place of the call is in the same variable
  (`put2(var q.a, var q.b)`): the places are separate (`E0523`), so neither sees the
  other empty. That is unless another `var` place reads the variable beyond naming it
  as its root (`var q.b[length(q.a)]` could read `q.a` emptied), or the place is in a
  box (`r.items` with `r: ref T`) that the callee may reach through an argument: one
  whose type can hold a `ref` or `Weak` to that box's type, or a function value, since
  a lambda may have captured one. Without mutable globals, arguments are the
  only way in. So `add(var p.items, x)` and
  `add(var p.items, Item(at: length(p.items)))` are O(1), not a copy of the list.
- A `var` argument can't contain a `try` (`E0524`): returning from inside the call would
  leave the places already bound emptied. Put the value in a variable first:
  `let k := try find(xs)` then `inc(var counts[k])`.
- A value argument can't read a place that a later value argument changes, by passing
  it as `var` to a call inside it (`E0525`); places compare as for `E0523`, so `p.x` and
  `var p.y` are separate, and two places behind a `ref T` may be the same: in `put(ui, parent, label(var ui, "x"))` the
  first round reads `ui` before `label` adds the label, so `put` would get the `ui`
  without it. Put the inner call in a `let` before the call:
  `let l := label(var ui, "x")` then `put(ui, parent, l)`. The reverse order,
  `f(g(var x), x)`, reads `x` after the change and is allowed. Only arguments are
  checked: in `x + bump(var x)` or `"{x} {bump(var x)}"` the operands are evaluated
  left to right, so the first `x` is the old value.
- The `var` arguments of one call must be separate places: not the same variable, field
  or element, and not one inside the other (`E0523`): `swap(var p, var p.x)` is an error.
  The check is at compile time, so it assumes the worst where it can't know:
  - Any two elements of one collection may be the same: `swap(var xs[i], var xs[j])` is an
    error. Pass the collection and the indexes instead: `swap(var xs, i, j)`.
  - Any two refs to a `T` may point to the same `T`: `swap(var deref(a), var deref(b))`
    and `move(var a.pos, var b.pos)` are errors when `a` and `b` are both `ref T`.

### 6.4 Named arguments
- Any argument may be passed by name: `restock(item, amount: 5)`.
- Positional arguments must come before named ones.
- Each parameter is bound exactly once.
- **Required names for same-typed parameters.** If several parameters have the same type
  but are declared **separately** (not in one group), every one of them except the first
  must be passed by name (`E0530`, with a fix inserting the names):

  ```pascal
  procedure copyFile(src: Path, dst: Path)
  copyFile(a, dst: b)                 { ok }
  copyFile(a, b)                      { E0530: 'dst' has the same type as 'src'; name it }

  function max[T: Ordered](a, b: T): T
  max(x, y)                           { ok: a and b are grouped, so interchangeable }
  ```
- A `var` parameter and one that isn't need no names between them, as the `var` at the
  call tells them apart: `append(var parts, chunk)` for
  `append[T](var xs: List[T], ys: List[T])`.
- An argument that is a variable with the parameter's name counts as named: for
  `vec2(x: Real, y: Real)`, `vec2(x, y)` needs no `y: y`, while `vec2(y, x)`
  is still `E0530`. Any other expression in that place needs the name.
- "Same type" is decided on the declared parameter types, before generic substitution.
  The first argument of a dot call (§6.6) counts as positional.
- A named argument to a `var` parameter is written `name: var expr`.

### 6.5 Contracts
- A `requires` condition says what a routine expects of its arguments. It is checked on
  entry, in debug builds: a violation panics with `P0010`. Release builds drop it.
- A condition on the result is an `assert` (§7.10) before the `return`; it is checked in
  release builds too.
- A condition on the arguments is a `requires` or an `assert`, by what breaks it:
  - `requires` for a mistake in how the program is written (an option's name that was
    never declared, a call after `close`). Running the program in a debug build finds it,
    and the release build loses no time on it.
  - `assert` for what the data in use brings (a divisor, a size read from input, a date, a
    width computed from the terminal's). Testing misses it, so the failure tends to show
    up in the release build only.
  - `assert` also where `unsafe` code, or a loop that would not end, relies on it. Without
    its `requires`, a routine may fail later and otherwise in a release build, but as a
    panic, an error or a wrong result, not as undefined behaviour.

  The standard units and the libraries follow this.

### 6.6 Uniform function call syntax (UFCS)
`a.f(b, c)` is exactly `f(a, b, c)`. Resolution for `a.f`:
1. If `a` has a field named `f`, it is field access (calling it if `f` has a function type).
2. Otherwise it is a call to function `f` with `a` as the first argument.

Dot syntax is **read-only**: if `f`'s first parameter is `var`, `a.f(...)` is an error
(`E0520`, with a fix rewriting it to `f(var a, ...)`). So `p.length()` never changes `p`,
and mutation is always written `shift(var p, 1.0)`.

Mutating through a `ref` doesn't need `var`: `n.relink(other)` with `relink(n: ref Node, ...)`
is allowed, since the reference itself isn't changed. The type `ref` in the signature shows
that the pointee is shared.

**Which of the two a call is written as, the declaration decides.** A routine whose first
parameter is named `this` is called with the dot, and any other one plainly:

```pascal
export function name(this: Path): String             { p.name() }
export function common(a, b: Path): Option[Path]     { common(a, b: c) }
```

- `this: T` names the value the routine is about, as `this` does in a trait (§4.10). It is
  the first parameter, has a type and isn't `var`, as a dot never changes what is before it;
  a `this` elsewhere is `E0052`. In the routine `this` is a name as any other. The name
  changes nothing else: such a routine meets a trait's as one with another name would.
- The other form means the same and gets warning `W0809`, with a fix that rewrites the
  call. Calling a routine without `this` with the dot gets it only if the unit that
  declares the routine has at least one routine of `this`: a unit without any hasn't been
  written by this rule yet.
- A call that has only one form gets no warning: `f[Integer](xs)`, with type arguments; one
  whose value has a field of the routine's name; one of a literal whose type the parameter
  gives; one through a trait's signature, in a generic routine (§8.2).
- Completion after a dot offers the fields, the routines of `this`, and the routines of
  the units that have none.

### 6.7 Overloading
Functions may share a name if their parameter types differ. A call takes the candidate
its arguments fit: exactly, or with the one implicit conversion (§4.7), a variant where
its union is expected, also inside a list or map literal argument, which is checked
against each candidate's parameter type. A candidate that fits exactly goes first, then
one that needs the conversion, then one where a number literal takes a type other than
`Integer` or `Real` (§4.1); at each step a routine without type parameters goes before a
generic one. Two that fit equally well are an error (`E0510`); none that fits is
`E0511`.

---

## 7. Statements

### 7.1 Assignment

`:=` gives a variable, or a part of one, a new value.

```pascal
x := 5
p.x := 1.5
list[i] := "new"
deref(r) := other
```

There are no compound operators such as `+=`. A counter is changed with `inc` and `dec`:

```pascal
inc(var x)
inc(var x, 10)
dec(var x)
```

**Details**

- `inc` and `dec` take a variable of any `Ordinal` type: `inc(var color)` moves an enum to its
  next member, and `inc(var c)` a `Char` to its next code point.
- Going past the ends of an enum or of `Boolean` panics in debug builds (`P0003`). Going to a
  `Char` that isn't a Unicode scalar value panics in every build (`P0009`).

### 7.2 if

`if` runs the statements of the first condition that holds, or those after `else`.

```pascal
if x > 0 then
    writeln("positive")
else if x < 0 then
    writeln("negative")
else
    writeln("zero")
```

A body is an indented block. If it is one simple statement, it can go on the line of its
`then` or `else`:

```pascal
if n < 0 then return Err("negative")
else if n = 0 then inc(var zeros)
else add(var rest, n)
```

The same goes for the body after the `do` of `while` (§7.3) and `for` (§7.5):

```pascal
for x in xs do writeln(x)
while i < n and xs[i] = "" do inc(var i)
```

`if` can also give a value (§9.3), and its condition can take the value out of an `Option` or
another union: `if found is Some(e) then` (§9.1).

**Details**

- The simple statements are a call, an assignment (also `_ := e`), `return`, `break` and
  `continue`. Any other there is `E0049`, and so is one that goes on in an indented block, as
  with a `case` expression.
- `repeat`, `test` and routines always have their bodies on the lines below.
- `else` starts a line, because a statement ends with its line. An `else` later on a line
  belongs to an `if` expression there (§9.3).
- `else if` on one line goes on with the same chain and opens no block of its own. An `else`
  with an indented `if` on the next line is a nested `if`, which the formatter rewrites to
  `else if`.
- After an `if` statement on the line of a `case` label, an `else:` on the next line belongs
  to the `case`.

### 7.3 while

`while` repeats its body as long as the condition holds. The condition is looked at before
each time, so the body may not run at all.

```pascal
while i < n do
    i := i * 2
```

### 7.4 repeat ... until

`repeat` runs its body, and repeats it until the condition holds. The condition is looked at
after each time, so the body runs at least once.

```pascal
repeat
    let answer := ask("Again?")
until answer = "no"
```

**Details**

- `until` has the indentation of `repeat` and closes the block.
- The condition can use the variables declared in the body.
- `continue` isn't allowed in the body (`E0506`): it would go to the condition past
  declarations that didn't run.

### 7.5 for

`for` runs its body for each number from one bound to another, or for each item of something.

```pascal
for i := 0 to n - 1 do
    writeln("{i}: {names[i]}")
for name in names do
    writeln(name)
for key, value in stock do
    writeln("{key}: {value}")
```

| Form | Runs for |
|---|---|
| `for i := a to b do` | `a`, `a + 1`, ... up to and including `b` |
| `for i := a downto b do` | `a`, `a - 1`, ... down to and including `b` |
| `for x in xs do` | each item of anything that can be iterated (§4.14) |
| `for k, v in m do` | each item, with its fields as variables: here the entries of a `Map` (§4.14) |
| `try for x in e do` | each item of an iterator whose items can fail to be read |

**`try for`** is the loop over items that can fail to be read, such as those of an archive.
When the next item is an `Err(x)`, the function returns that `Err(x)`, as with `try` (§9.2):

```pascal
try for e in entries(archive) do
    writeln("{e.path}")
```

The `try` is only about getting the items. What can fail in the body needs its own `try`.

Where a value is expected, `for` is an expression that builds a list (§9.4).

**Details**

- A loop variable is new for each time around and can't be assigned (a `let`). It is known in
  the body only.
- The bounds of `to` and `downto` are evaluated once.
- What `for ... in` does step by step is in §4.14, the iterator protocol.
- Without `try`, a loop over items that can fail would ignore the `Err`, which is an error as
  it is for a call (`E0502`, with a fix). `try` before a loop that can't fail is `E0505`, with
  a fix.
- Where `try` can't be used, as in a program's body, the `for` expression gives the `Result`,
  or a `while` loop calls `next`.

### 7.6 case

`case` compares a value with labels and runs the arm that fits.

```pascal
case n of
    1, 2:
        writeln("low")
    3..9: writeln("middle")
    else: writeln("high")
```

| Label | Fits |
|---|---|
| `5:`, `"one":`, `MaxQty:` | that constant |
| `3..9:`, `'a'..'z':` | a range, both ends included |
| `1, 2, 7..9:` | any of these |
| `Red:` | that member of an enum |
| `Circle(c):` | that variant of a union, whose value is named `c` |
| `None:`, `Circle(_):` | that variant, without a name |
| `else:` | everything that no label fits |

Over an enum or a union the labels cover every member or variant, or there is an `else`. Over
other types there is always an `else`.

For a union, the name in the label is the variant's record, or what a wrapper holds (§4.4):

```pascal
case shape of
    Circle(c): return Math::Pi * c.r * c.r
    Rect(r):   return r.w * r.h
```

For one variant out of more, `if x is V(v) then` is shorter (§9.1). `case` can also give a
value (§9.3).

**Details**

Arms and labels:

- The body of an arm is one statement on the line of the label, or an indented block.
- Labels that overlap are `E0601`.
- A member or variant without an arm, or an `else` that is missing, is `E0602`.
- An enum's label is the bare member. `Color.Red:` is `E0604`, with a fix.
- A label that names the variant's value has an arm of its own (`E0607`): in `X(x), Y(y):` one
  of the two names would hold nothing.

Which type a label belongs to:

- A label is looked up in the type of the value: an enum's among its members, a union's among
  its variants, wherever those are declared. So `Node(n):` over a `Tree = Node | Text` is
  `Tree`'s `Node`, also when another unit in `uses` has a `Node` too, or when the unit of
  `Tree`'s isn't in `uses`.
- Only a name that no variant has is looked up as other names are (§3.5), for an alias of a
  variant.
- A union's label may name the variant's unit, also the unit it stands in: `Xml::Node(n):`,
  `Xml::Nothing:`.
- A union with two variants of one name, `Trees::Node | Shapes::Node`, needs the unit: there
  `Node(n):` is ambiguous (`E0110`).
- The variant after `is` (§9.1) follows the same rules.

`W0802`:

- A `case` over a union with two arms, of which one only does `pass`, gets warning `W0802`
  from `pst check`, with a fix that rewrites it to `if x is V(v) then`. So does a `case`
  expression whose arm for `None` is `None`.

### 7.7 break / continue / return / pass

| Statement | Does |
|---|---|
| `break` | ends the loop it is in |
| `continue` | goes on with the next time around of the loop it is in |
| `return`, `return e` | leaves the routine, a function with the value `e` |
| `pass` | nothing; it fills a block or an arm that has nothing to do |

```pascal
case light of
    Red: stop()
    Green: go()
    else: pass
```

**Details**

- `break` and `continue` are about the innermost loop. `continue` can't be used in a `repeat`
  (§7.4).
- `break`, `continue` and `return` can also be branches of an `if` or `case` expression
  (§9.3).

### 7.8 defer

`defer` puts off a statement until the block it is in is left, however that happens. So what
is opened and what closes it stand together:

```pascal
let f := try open(path)
defer _ := close(f)
```

**Details**

- It takes one statement, or an indented block.
- Deferred statements run in reverse order: the last one first.
- They run at the end of the block and on `return`, `break`, `continue` and a `try` that
  returns, but not on a panic.
- A deferred statement can't leave itself: no `return` or `try` in it, and no `break` or
  `continue` of a loop outside it (`E0507`).

### 7.9 Discarding results

The result of a function can't be ignored silently (`E0502`). `_ := e` evaluates `e` and drops
the value.

```pascal
_ := close(f)
for _ in items do
    writeln("one more")
```

`_` stands in exactly these places:

| Place | Example |
|---|---|
| left of `:=` | `_ := f()` |
| the name in a label of `case`, or after `is` | `Circle(_): ...`, `x is Some(_)` |
| a variable of a `for ... in` loop | `for _ in items do` |
| the parameter of a lambda | `_ => 1` |

**Details**

- `_` can't be read (`E0104`).

### 7.10 assert

`assert` checks something that must be true, and stops the program if it isn't.

```pascal
assert count > 0
assert width <= MaxWidth, "{width} is too wide"
```

**Details**

- It panics with `P0020`, in release builds too.
- The message is any `String` expression. It is evaluated only when the check fails.
- What to check with `requires` instead, and what to return as a `Result`, is in §6.5 and §12.

---

## 8. Generics

- Type parameters: `[T]`, bounded `[T: Trait]`, multiple bounds `[T: A + B]`, constants `[N: Integer]`.
- **Instantiation is monomorphization by copying** (C++-template style): each distinct
  combination of type and constant arguments produces a full copy of the function or type,
  with the arguments substituted, compiled like ordinary code. The copy isn't checked
  again: checking the body once against its bounds makes every instance valid.
- **Bounds are checked up front.** The body of a generic is type-checked once against its
  bounds, so it may only use operations the bounds guarantee (`E0710`). Errors therefore
  point at the generic's definition or the call site, never deep inside an instantiation.
- Type arguments are inferred from value arguments where possible. Otherwise write them
  explicitly: `parse[Integer](s)`.
- Where the expected type is known (a declared variable, a field, a `return`), type
  arguments are first inferred from it, so a variant argument is injected into the union:
  `return Ok(Circle(r: 1.0))` in a function returning `Result[Shape, String]` gives an
  `Ok[Shape]`. If that doesn't fit the arguments, inference falls back to the arguments
  alone.
- Constant parameters may be used in type expressions and as values: `Array[T, N * 2]`, `for i := 0 to N - 1 do`.
- Recursive instantiation depth is limited to 64 (`E0720`, reported when the program is
  built): `function f[T](x: T)` calling `f(Box(item: x))` would never end.
- Resource records can't be type arguments (use `ref R`, §11.1). An unbounded `T` supports only copying, assignment, passing to parameters of type `T`,
  and storing in generic containers. Everything else (`=`, `<`, `toString`, calls,
  fields) needs a bound that provides it.

### 8.1 Instances
- An instance is identified by (generic declaration, list of type and constant arguments).
  It is created once per program and shared by every unit that uses it.
- Instances are created on demand from a work queue during the check and emit pass.
  A cache lookup happens before every instantiation, so mutual and self recursion terminate.

### 8.2 Name resolution inside generics
A name used in a generic body is resolved in one of two ways:

1. **Bound members are resolved at the instantiation site.** Fields and functions required
   by the bounds of `T` (e.g. `area` from `T: Measurable`) are looked up where the trait is
   checked, that is where `T` is substituted, with the visibility of that place and the
   unit the type brings (§4.10). This lets a generic in unit `Geometry` call `area` for a
   `Circle` whose `area` lives in the program that uses `Geometry`.
2. **Everything else is resolved at the definition site**, once, when the generic body is
   checked against its bounds. That covers other functions, types, constants, and units
   visible in the generic's own unit. Instantiation never changes their meaning.

A name that matches a bound member, and also something visible at the definition site,
always resolves to the bound member. There is no further lookup and no overload ranking
between the two sources.

```pascal
unit Geometry

type
    export Measurable = trait
        function area(this): Real

export function totalArea[T: Measurable](xs: List[T]): Real
    var sum := 0.0
    for x in xs do
        sum := sum + x.area()     { bound member: resolved where totalArea[T] is instantiated }
    return round2(sum)            { not a bound member: resolved here, in Geometry }

function round2(x: Real): Real
    return Real(round(x * 100.0)) / 100.0
```

```pascal
program Shapes

uses Geometry, Math

type
    Circle = record
        r: Real

function area(c: Circle): Real
    return Pi * c.r * c.r         { visible here, so Circle satisfies Measurable here }

writeln("{totalArea([Circle(r: 1.0), Circle(r: 2.0)])}")
```

`round2` is not exported from `Geometry` and is not visible in `Shapes`, but the
instance `totalArea[Circle]` still uses it, because it was resolved at the definition site.

```pascal
function largest[T: Ordered](xs: List[T]): Option[T]
    if length(xs) = 0 then
        return None
    var best := xs[0]
    for x in xs do
        if x > best then
            best := x
    return Some(best)
```

---

## 9. Expressions

### 9.1 Operator precedence (lowest to highest)

The operators are a fixed set. One that stands lower in this table binds tighter, so
`a + b * c` is `a + (b * c)`, and `not a = b` is `not (a = b)`.

| Level | Operators | Operands |
|---|---|---|
| 1 | `or` | Boolean, or integers (bitwise) |
| 1a | `xor` | Boolean, or integers (bitwise) |
| 2 | `and` | Boolean, or integers (bitwise) |
| 3 | `not` | Boolean, or an integer (bitwise) |
| 4 | `=` `<>` `<` `<=` `>` `>=` `in` `is` | see below; not chained: `a < b < c` is an error (`E0043`) |
| 5 | `+` `-` | numbers, or sets (§4.6) |
| 6 | `*` `/` `div` `mod` `shl` `shr` | numbers; `*` also sets (§4.6) |
| 7 | unary `-`, `try` | a number; an `Option` or a `Result` (§9.2) |
| 8 | call `()`, index `[]`, field `.`, name of a unit `::` (§3.5) | |

```pascal
let inside := x >= 0 and x < width         { (x >= 0) and (x < width) }
let isEven := (flags and 1) = 0            { `=` binds tighter than `and` }
let average := Real(total) / Real(count)   { both operands of one type }
let blank := find(line, part: "x") is None
```

Both operands of an arithmetic operator have the same type; there is no conversion between
number types unless it is written. Strings aren't joined with `+` but with interpolation
(§2.8), and lists with `add` and `concat`. An operator on operands it isn't defined for is
`E0305`; on a record, some operators stand for routines of its unit (§4.4).

**Arithmetic**

| Expression | Value |
|---|---|
| `a + b`, `a - b`, `a * b`, `-a` | of the type of the operands, integer or real |
| `a / b` | the quotient of two reals; not for integers |
| `a div b` | the quotient of two integers, truncated toward zero: `-7 div 2 = -3` |
| `a mod b` | the remainder of `div`, with the sign of `a`: `-7 mod 2 = -1` |
| `a shl n`, `a shr n` | the integer `a` shifted by `n` bits; zeros come in |

- `a = (a div b) * b + a mod b` always holds.
- An integer result that doesn't fit its type panics (`P0002`) in debug builds and wraps in
  release builds. Dividing by the integer zero panics (`P0004`) in both.

**Converting numbers**

A conversion that keeps the value is written with the name of the type it goes to. Where the
value must be rounded, a function says how.

| Expression | Value |
|---|---|
| `Int32(x)`, `Byte(x)`, ... | the integer `x` in another integer type (`P0002` in debug builds if it doesn't fit) |
| `Real(i)` | the real nearest the integer `i` |
| `Real(x)`, `Real32(r)` | a `Real32` as a `Real`, exactly; a `Real` as the nearest `Real32` |
| `trunc(r)` | the integer toward zero: `trunc(2.7) = 2` |
| `round(r)` | the nearest integer, a half away from zero: `round(2.5) = 3`, `round(-2.5) = -3` |
| `floor(r)`, `ceil(r)` | the integer below, the integer above |
| `Integer(c)`, `Char(i)` | the code point of a `Char`; the `Char` of a code point |
| `Integer(Color.Green)`, `Color(i)` | the place of an enum's member; the member at a place |
| `Integer(b)` | 0 or 1 for a `Boolean` |
| `Integer(x)` | the place of any value `x` of a type parameter `T: Ordinal` |

**Logic and bits**

`and`, `or`, `xor` and `not` are logical on Booleans and bitwise on integers. On Booleans,
`and` and `or` evaluate the right operand only if it still matters:

```pascal
if i < length(xs) and xs[i] = wanted then
    writeln("found")
let low := x and $FF
let rest := not low
```

**Comparing**

| Expression | True when |
|---|---|
| `a = b`, `a <> b` | the values are equal, or not |
| `a < b`, `<=`, `>`, `>=` | `a` comes before `b`, and so on (§4.10); on sets, subset and superset (§4.6) |
| `x in c` | the `List`, `Array`, `Set` or `BitSet` `c` has the element `x`, or the `Map` `c` the key `x` |
| `x is V(v)` | the union `x` holds its variant `V`, whose value is then named `v` |
| `x is V(_)`, `x is None` | the same, without a name |

`=` compares what is in records, unions, lists, maps, sets and strings. On a `ref` it asks
whether both refer to the same value (§4.9).

**`is`** asks which variant a union holds: an `Option`, a `Result` or a union of the program's
own. As the condition of an `if` it can also name the value, for the `then` branch:

```pascal
if find(people, p => p.name = wanted) is Some(p) then
    writeln(p.street)
if a is Some(x) and b is Some(y) and x < y then
    writeln("{x} to {y}")
let area := if shape is Circle(c) then Math::Pi * c.r * c.r else 0.0
let missing := a is None
```

The name is for the variant's record, or for what a wrapper holds (§4.4), as in an arm of a
`case` (§7.6).

**Details**

Integers:

- `x mod -1` is 0. The lowest `Integer` `div -1` overflows.
- The bitwise operators take two operands of one integer type and the result wraps to its
  width: `not b` of a `Byte` is `255 - b`.
- The count of `shl` and `shr` is an `Integer`. Outside 0 to the width - 1 the result is 0.

Reals:

- `Real` is IEEE-754 double precision, rounding to nearest. `1.0 / 0.0` is infinity and
  `0.0 / 0.0` a NaN, without a panic.
- A comparison with a NaN is false, except `<>`, which is true, and `0.0 = -0.0`. `=` on
  records compares the reals in them in the same way, so a record with a NaN in it isn't equal
  to itself.
- `Real32` is IEEE-754 single precision: an operation is exact in double precision and then
  rounded to the nearest single, which gives the single-precision result.
- A literal is the `Real` or `Real32` nearest its decimal value, ties to even; one that is too
  large is infinity.

Conversions:

- `Integer(r)` of a `Real` is an error that names the functions that round (`E0300`).
- `trunc`, `round`, `floor` and `ceil` of a NaN, or with a result outside `Integer`, panic in
  debug builds (`P0002`).
- `Char(i)` panics if `i` is negative, above U+10FFFF or a surrogate (`P0009`), and `Color(i)`
  if the enum has no member at `i` (`P0003`), both in release builds too.

`in` and `=`:

- `x in c` also works on a record `c` whose unit has a routine `contains` for it (§4.4). A
  `String` is searched with `find` (`E0305`).
- `=` goes into what the values hold. On values nested about 100 000 deep, such as a chain of
  union values that each hold the next, it runs out of stack (`P0013`). Freeing such a value
  doesn't (§11).

`is`:

- The variant is looked up among those of the union, as a label of a `case` is, and may name
  its unit: `x is Xml::Node(n)` (§7.6). A variant of another type is `E0603`.
- A name stands only where the `is` is the whole condition of an `if` statement or expression,
  or an operand of `and` in it. Under `or` or `not`, in a `while` and anywhere else it is
  `E0809`. An `is` that names nothing is a Boolean expression and can stand anywhere.
- The name is seen by the operands of the `and` after it and by the `then` branch, not by an
  `else` or `else if`. It can't be assigned, and it is a new name: one that hides another is
  `E0205`.
- The left side is evaluated once. No name changes its type in a branch.
- One `is` names one value: not several (`Pair(a, b)`), and not one inside another
  (`Some(Circle(c))`). The same goes for `case`.
- `isSome(o)`, `isNone(o)`, `isOk(r)` and `isErr(r)`, and `=` or `<>` with a variant without
  fields (`o = None`), get warning `W0808` from `pst check`, with a fix that writes `is`:
  `not isNone(o)` becomes `o is Some(_)`. For a union of more variants, the opposite of
  `x is Empty` is `not (x is Empty)`.

### 9.2 try

**`try`** takes the value out of a `Result` or an `Option`. If there is no value, it leaves
the function.

```pascal
function load(path: Path): Result[Config, String]
    let text := try readText(path)
    let config := try parse(text)
    return Ok(config)
```

| `e` is | `try e` gives | or the function returns |
|---|---|---|
| `Ok(v)` | `v` | |
| `Err(x)` | | `Err(x)` |
| `Some(v)` | `v` | |
| `None` | | `None` |

Deferred statements (§7.8) run before the function returns.

So a function with a `try` of a `Result` gives a `Result` itself, and one with a `try` of an
`Option` gives an `Option`.

**Different errors.** The error must be one that the function can return: of the same type, or
a variant of the function's error type, to which it then converts (§4.7). So a function that
calls others with different errors declares a union of them:

```pascal
type
    LoadError = NotFound | Broken

function load(n: Integer): Result[String, LoadError]
    let at := try find(n)       { Result[Integer, NotFound] }
    return Ok(try open(at))     { Result[String, Broken] }
```

**Before `if` and `case`.** When every branch of an `if` or `case` expression (§9.3) can fail,
one `try` goes before the whole. It applies to the branch that is chosen:

```pascal
let x := try if n < 5 then half(n) else third(n)
let y := try case kind of
    Same: Ok(n)
    Half: half(n)
    Far:  Err("too far")
```

A branch `Ok(x)` or `Some(x)` gives `x`; `Err(e)` and `None` leave the function.

**In a lambda.** `try` leaves the lambda, not the function around it, so it is the lambda's
value that is the `Option` or the `Result`:

```pascal
let quarter: function(Integer): Option[Integer] := n => half(try half(n))
```

To stop the whole function at the first failure, write a `for` expression instead of a lambda:
`for n in ns do try half(n)` (§9.4).

**As a statement.** `try save(x)` stands alone when there is no value to use, that is, when
the value is a record without fields, such as `Done` (§4.8).

**In a loop.** `try for x in e do` is a loop over items that can fail to be read (§7.5). Where
a value is expected, it is the `try` of a whole `for` expression (§9.4).

**Details**

What fits:

- A `try` in a function or lambda that gives no `Option` or no `Result` to match, or whose
  error is another and no variant of the function's, is `E0508`. No union is made for it.
- `try` on something that can't fail is `E0505`.

Before `if` and `case`:

- Each branch gives an `Option` or a `Result` (`E0505`). The values in them have one type
  (`E0802`); the errors may be different variants of the function's error type.
- A branch that is only `Ok(x)`, `Some(x)`, `Err(e)` or `None` is a whole `Result` or
  `Option`, with the value type of the other branches and the function's error type. At least
  one branch must tell the type of the value (`E0805`).
- An `if` without `else` gives an `Option` (§9.3), so its `try` gives the value or returns
  `None`.
- It needs no parentheses where it is the whole right side of `:=`, `var` or `let`, or the
  whole operand of `return`. Elsewhere the `if` has them: `f(try (if c then a else b))`.
- An `if` or `case` statement has no value, so `try` before one is `E0053`.

As a statement:

- Any other value that a `try` would drop is an error, as the value of a call is (`E0502`).
  Write `_ := try e`.

### 9.3 if and case expressions

`if` and `case` can give a value. They do where a value is expected; where a statement is
expected they are the statements of §7.2 and §7.6, which have none.

```pascal
let sign := if x > 0 then 1 else if x < 0 then -1 else 0

let label := case item.status of
    Active:       "on"
    Discontinued: "gone"
    Backorder:    "wait"

return if r is Ok(_) then "ok" else "failed"
```

A branch is one expression, and only the chosen one is evaluated. All branches have the same
type. The arms of a `case` name the variant's value as in the statement:
`Circle(c): c.r * c.r`.

**`if` without `else`** gives an `Option`: `Some` of the value when a condition holds, and
`None` otherwise. With `is` it changes what is in an `Option`, if there is something:

```pascal
let big := if x > 9 then x                        { Option[Integer] }
let name := if found is Some(e) then e.name       { Option[String] }
```

As the value of a `for` expression such an `if` leaves the item out instead (§9.4).

**Branches that leave.** Instead of giving a value, a branch may be `return` (with its value,
if the routine has one), `continue` or `break`. They do what the statements do (§7.7), and the
variable on the left gets no value:

```pascal
let runtime := case runtimeOf(request) of
    Ok(r): r
    Err(e): return failure(e)
let size := if line = "" then continue else byteLength(line)
```

**Layout.** An `if` expression is on one line, or goes over several in parentheses. A `case`
expression is laid out as the statement, so it stands only where a line can end in a block:

| Expression | May stand |
|---|---|
| `if` | anywhere a value may; as an operand in parentheses: `1 + (if a then 2 else 3)` |
| `case` | as the whole right side of `:=`, `var` or `let`, the whole operand of `return`, or the body of a lambda that is one of those (§4.11) |

**Prefer the expression.** An `if` or `case` statement whose every branch only assigns the
same variable gets warning `W0801` from `pst check`, with a fix that writes the expression:

```pascal
var kind := 0
if n > 9 then
    kind := 1
else
    kind := 2
```

becomes `let kind := if n > 9 then 1 else 2`.

**Details**

Branches and types:

- A branch is never a block of statements, and the last expression of a block is never its
  value.
- A `case` expression covers every case, or has an `else`, by the rules of the statement
  (`E0602`).
- Branches of different types are `E0802`. Nothing is converted, except a variant to a union
  where the union is expected (§4.7).
- The type expected from a branch is that of the place where the whole expression stands, also
  if that is an argument, an item or the body of a lambda. So in a function that gives a
  `Result[Option[String], String]`, this is right: `return Ok(if n < 5 then Some("a") else
  None)`.
- An `if` without `else` whose branch is itself an `Option` is `E0810`: write `else None`.

Branches that leave:

- The branches with a value give the type; at least one must have one (`E0805`).
- They stand only in a conditional that is the whole right side of `:=`, `var` or `let`, or
  the whole operand of `return`, also in parentheses or after `try` (§9.2), and in a
  conditional that is itself a branch of such a one. In an operand, an argument, an item, the
  body of a lambda or the value of a `for` expression they are `E0040` (but see §9.4 for
  `continue`).
- Deferred statements run as for the statements (§7.8).

Layout:

- The `if` expression has the lowest precedence; as an operand without parentheses it is
  `E0803`. Inside parentheses line ends don't count (§2.2).
- A `case` expression elsewhere is `E0804`. As a right side or the operand of `return` it may
  have `try` before it (§9.2).

`W0801`:

- If the statement just above only gives the variable a value to start with, the fix removes
  it: the expression becomes `let x := if ...`, or `var x := if ...` if `x` changes later.
- There is no warning where the rewrite would lose a comment, where a branch reads `x`, or
  where the result would read worse: a line of more than 100 columns, a value that takes
  several lines, more than one `else if`, or a branch of an `if` that is itself a conditional,
  a `for` expression or a lambda.

### 9.4 for expressions

`for` can give a value too: a list, with one item for each time around. It does where a value
is expected; `do` is then followed by one expression. Where a statement is expected it is the
loop of §7.5.

```pascal
let names := for p in people do p.name
let squares := for i := 1 to 10 do i * i
let labels := for key, value in stock do "{key}: {value}"
let total := sum(iter(for item in items do item.count * item.price))
```

**Leaving items out.** An `if` without `else` after the `do` leaves out the items for which no
condition holds:

```pascal
let adults := for p in people do if p.age >= 18 then p.name
```

**Several loops.** With more than one `for` before the `do`, each runs once for every item of
those before it, and sees their variables:

```pascal
let pairs := (
    for a in xs
    for b in neighbours(a)
    do if a < b then Pair(first: a, second: b)
)
```

**Loops that can fail.** Over an iterator whose items can fail to be read (§4.14), the value
is a `Result`: the list in an `Ok`, or the `Err` of the first item that can't be read, which
ends all the loops. `try` before it takes the list out (§9.2):

```pascal
let names := try for e in entries(archive) do e.path   { List[String] }
let result := for e in entries(archive) do e.path      { Result[List[String], String] }
```

What can fail in the expression after `do` has its own `try`, which leaves the function:
`for s in parts do try parseInteger(s)`.

**Prefer the expression.** A loop whose body only adds to a list that the statement just above
makes empty gets warning `W0806` from `pst check`, with a fix to `let xs := for ... do e`.

**Details**

The loops:

- A `for` in the expression is any loop head of §7.5: `x in e`, `k, v in m`, `i := a to b`,
  `i := a downto b`. Only the expression takes more than one.
- The value is a new `List[T]`, `T` being the type of the expression after `do`, in the order
  of the loops. It is what these statements build, so the loop variables are new `let`
  bindings and the loop goes over a snapshot of its source (§4.14):
  ```pascal
  var r: List[T] := []
  for a in xs do
      for b in neighbours(a) do
          add(var r, e)
  ```
- The loops run to their end before the value is there. An endless iterator is cut off first:
  `for n in take(naturals(), 10) do n * n`. A loop that stops at some item, or that depends on
  what it has collected so far, is written as a statement.
- `try` in a loop head or after `do` leaves the enclosing function, as in a statement.
- If several of the loops can fail, they fail with the same type (`E0834`).

Leaving items out:

- The value of a branch is the value of the `for` expression too, so an `if` without `else`
  leaves items out there as well, and so does one in parentheses:
  ```pascal
  for x in xs do if x > 0 then if x < 9 then x         { those from 1 to 8 }
  for x in xs do if x > 0 then if x < 9 then x else 9  { the `else` is the inner `if`'s }
  ```
- Everywhere else such an `if` gives an `Option` (§9.3), also inside the expression, as an
  argument for example. A list of `Option`s has `else None`.
- The branches have one type, `T` (`E0802`).
- A branch `continue` leaves the item out too, `if x > 0 then x else continue`. It says no
  more than the `if` without it, and gets warning `W0807`, with a fix. At least one branch is
  a value (`E0805`). `break` and `return` can't be branches here (`E0040`).

Layout:

- It is that of the `if` expression: on one line, or over several in parentheses, and in
  parentheses as an operand (`E0803`).
- The expression after `do` goes on as far as it can, so an `if` there needs no parentheses.

`W0806`:

- The fix writes `var` instead of `let` if the list changes later. What is added may be under
  an `if`, or be added by both branches of one.
- A list whose type its values don't show keeps it: `let xs: List[Byte] := ...`.
- There is no warning where the rewrite would lose a comment, where the loop reads the list,
  for an `if` in a loop in a loop, or where it would read worse in the ways of `W0801` (§9.3).

---

## 10. C interoperability

### 10.1 external blocks

An `external` block declares routines of a C library, which can then be called as any other.
It names the library and gives each routine its types:

```pascal
external "libc.so.6"
    function strlen(s: CString): CSize
    function printf(fmt: CString, ...): CInt
    procedure free(p: Pointer)

writeln("{strlen(toCString("four"))}")
```

**The library** is named as the system loads it. One that differs per target (§3.5) is a map;
one string is the library for Linux:

```pascal
external ["linux": "libm.so.6", "windows": "ucrtbase.dll"]
    function cos(x: CDouble): CDouble
```

**A routine under another name.** The name in Pasthon is the name in C, unless the directive
`symbol` (§5.3) gives another. That is for C names that can't be Pasthon's, because they start
with `_` or with a capital (`E0020`):

```pascal
external "libc.so.6"
    symbol("_exit") procedure exitNow(code: CInt)
    symbol("__errno_location") function errnoLocation(): Ptr[CInt]

external "libSDL2-2.0.so.0"
    symbol("SDL_Init") function sdlInit(flags: CUInt): CInt
```

**Types.** The types of parameters and results are those that C has too:

| Type | See |
|---|---|
| numbers, `Boolean`, and the C types, `CInt` and so on | §4.1, §4.13 |
| `Pointer`, `Ptr[T]` | §4.13, §10.4 |
| `CString` | §10.2 |
| C records | §10.5 |
| function types, as callbacks (parameters only) | §10.3 |
| `Array[T, N]`, in a C record only | §10.5 |

**How the library is linked.** An executable loads its libraries when it starts, from where
the system has them. A program can choose otherwise with two directives before `program`:

```pascal
linkStatic(["pcre2-8", "sqlite3"])
runPath(["$ORIGIN/../lib"])
program Main

uses Pcre2, Sqlite
```

| Directive | Does |
|---|---|
| `linkStatic(["sqlite3"])` | puts what the program needs of `libsqlite3.a` into the executable |
| `runPath(["$ORIGIN/../lib"])` | looks for libraries in these directories first, for one that comes with the program; `$ORIGIN` is the directory of the executable |

**Details**

The library's name:

- The map has string literals: a target, and the file that the system loads there
  (`"libsqlite3.so.0"`, `"winsqlite3.dll"`). A key that isn't a target, a target that is there
  twice, `"pst"` as a library, and an empty map are `E0119`.
- One string stands for the target of the file in a platform file `X.T.pst`, and for Linux
  anywhere else. The name only says how a library is loaded, not which system has it.
- A library that differs per target only by its name is one block with a map. If the
  declarations differ, because the API is another or C's `long` has 32 bits on Windows, the
  unit has platform files (§3.5).

A target without a library:

- A call into a block that names no library for the target is `E0993` when the program is
  built, with the libraries that the block does name.
- `pst check` gives warning `W0805` at the `uses` of a unit that can't be used for the target
  at all: it has external blocks, and none of them names a library for it. So the program
  learns it there, and not at a call deep inside the unit.
- There is no warning for a unit with one block for the target, for the `uses` in another such
  unit (its own users get it), or for the standard units.

Declaring routines:

- `symbol` goes only on a routine of an `external` block (`E0816`). Older code writes
  `name "_exit"` after the declaration instead, a string without placeholders; a routine with
  both is `E0827`. `name` is a keyword only there.
- `...`, for C's varargs, is only for external routines.
- A type that C doesn't have is `E0901`.
- A parameter of type `Pointer` or `Ptr[T]` can be `const`, where the C header has
  `const T *`: `function pcre2Match(const code: Pointer, ...)`. C then leaves alone what it
  points to, which `const record` (§11.1) relies on. Elsewhere, or with another type, `const`
  is `E0906`.
- Nothing is checked against C: a declaration is right only if it says what the header says.
  They are written by hand; the compiler doesn't read headers.
- Pasthon calls C, and C calls back (§10.3). A library that C programs call can't be built.

Calls and loading:

- Calls follow the convention of the target: the System V AMD64 ABI on Linux, the x64
  convention of Windows there. How C records are passed is in §10.5.
- On Linux each library is a `DT_NEEDED` entry of the executable. The symbols are bound when
  it is loaded, through the GOT, without a PLT or lazy binding.
- On Windows each library is a DLL.

`linkStatic`:

- A name is the one in the `external` block for the target, without `lib` and from `.so` on:
  `"pcre2-8"` for `"libpcre2-8.so.0"`.
- `libNAME.a` is looked for in `/usr/lib/x86_64-linux-gnu`, `/usr/lib64`, `/usr/lib` and
  `/usr/local/lib`. The parts with what the program calls are linked in, and the parts that
  those need. What they use of other libraries, libc above all, is still loaded at the start.
- The errors come when the program is built:
  - `E0818`: no `external` block of the units in use names the library;
  - `E0830`: nothing that the program calls is in it;
  - `E0991`: there is no archive;
  - `E0992`: a part can't be linked, because it has thread-local data or constructors
    (`.init_array`), or needs the address of a shared library's symbol in its data.

`runPath`:

- The directories are searched in order. Each is a string, or a constant that holds one.
- It becomes the `DT_RUNPATH` of the ELF file, so the rules of the dynamic loader hold:
  `LD_LIBRARY_PATH` still comes first.
- Windows has no such thing. It looks for a DLL in the directory of the executable first, and
  a build for Windows leaves `runPath` out.

Both are the choice of the program, as they say how it is linked: on a unit they are `E0816`.

Units around a library, in `std/` and `lib/`:

- Every library has one unit that declares what is used of it, and other units use that one:
  `LibC` for `libc.so.6`, `Math` for `libm.so.6`, `Cairo` for `libcairo.so.2`, and so `Curl`,
  `Pcre2`, `LibArchive` and `Sqlite`. Libraries that go together share a directory, one unit
  each: `Glib`, `GObject`, `GdkPixbuf`, `Gdk` and `Gtk` in `lib/gtk3/`.
- The unit keeps the C declarations to itself, and exports a safe API: no C types, and nothing
  for which a caller needs `unsafe`. If more of the library is needed, that API grows.
- Units that are there to give C to other units export it as it is: `LibC` for the standard
  units, and `Glib`, `GObject`, `GdkPixbuf` and `Gdk` for `Gtk`. A program declares what else
  it needs itself.

### 10.2 Strings

A string goes to C with `toCString`, and comes back with `ofCString`. Neither happens by
itself.

```pascal
function env(name: String): Option[String]
    let p := getenv(toCString(name))
    if p.isNull() then
        return None
    return Some(ofCString(p))
```

| Routine | Gives |
|---|---|
| `toCString(s: String): CString` | a pointer to the bytes of `s`, without a copy |
| `ofCString(p: CString): String` | a copy of C's string, up to its NUL |
| `isNull(p)`, of a `CString`, `Pointer` or `Ptr[T]` | whether `p` is null |
| `ofCBytes(p: Pointer, count: Integer): String` | a copy of `count` bytes as text, NULs included |
| `toBytes(p: Pointer, count: Integer): List[Byte]` | a copy of `count` bytes as they are |

**Details**

- What `toCString` gives ends with a NUL. The string is kept alive until the end of the block
  that the call is in. If the string has a NUL in it, it ends there for C.
- `ofCString` of a null pointer panics (`P0007`), in release builds too. Where C can give
  null, ask `isNull` first. That reads nothing through the pointer, so it needs no `unsafe`.
- `ofCString` and `ofCBytes` read UTF-8. Each byte that isn't valid becomes U+FFFD. There is
  no routine for other encodings, such as Latin-1.
- A program ends with libc's `exit`, so what C buffered with `stdio` is still written. C and
  the unit `IO` have buffers of their own, so their output is only in order if C flushes
  (`fflush`).

### 10.3 Callbacks

Where C expects a pointer to a function, a Pasthon function is passed by its name:

```pascal
external "libc.so.6"
    procedure qsort(base: Pointer, count, size: CSize, compare: function(Pointer, Pointer): CInt)

unsafe function byValue(a, b: Pointer): CInt
    let x := deref(cast[Ptr[Integer]](a))
    let y := deref(cast[Ptr[Integer]](b))
    return if x < y then -1 else if x > y then 1 else 0

unsafe procedure sortNumbers(var numbers: Array[Integer, 3])
    qsort(cast[Pointer](addr(var numbers)), count: 3, size: 8, compare: byValue)
```

| Value | Goes to C |
|---|---|
| a top-level function that isn't generic, with types that C has (§10.1) | yes |
| a lambda that captures nothing | yes |
| a lambda that captures variables | no, as C calls it without them |

**Details**

- C may call the function any number of times, as long as the program runs.
- A lambda with captures is `E0808` where it is passed directly. In a variable of a function
  type, where the compiler can't see it, it panics (`P0012`).
- Functions only go to C: as a parameter of an external routine, or as a field of a C record
  (§10.5). C can't give one to Pasthon, as its pointer isn't a Pasthon function value. So a
  function type as the result of an external routine, or in the type of a callback, is
  `E0901`, and reading such a field of a C record is `E0907`.

### 10.4 unsafe

What can break the safety of memory is allowed only in a routine marked `unsafe`:

```pascal
unsafe function sumOf(p: Ptr[CInt], count: Integer): Integer
    var total := 0
    for i := 0 to count - 1 do
        total := total + Integer(deref(p + i))
    return total
```

| Unsafe | Does |
|---|---|
| `deref(p)` of a `Ptr[T]` | reads or changes what it points to |
| `p + n` | the pointer `n` values of type `T` further |
| `cast[T](x)` | takes a pointer or an integer for another type of these |
| `addr(var x)` | gives the address of a variable |

**Details**

- Any of these in another routine is `E0902`.
- `cast` between other types is `E0904`. `addr` takes a variable, or a field of a C record in
  one (`E0905`, §4.13).
- An `Array` variable keeps each element in 8 bytes, so `addr` of one is only for elements
  that C keeps in 8 bytes too (`E0901`). Another array is put in a C record (§10.5).
- Calling an `unsafe` routine needs no mark, also from one that isn't `unsafe`: the routine
  answers for what it does.
- So `unsafe` says something to readers and tools (`pst index` reports it, §15.5), but isn't
  part of what a routine exports. The platform files of a unit needn't agree on it (§3.5).

### 10.5 C records

A record in the `type` section of an `external` block is a **C record**: it is laid out in
memory as the struct in C is. Otherwise it is used as any record.

```pascal
external "libSDL2-2.0.so.0"
    type
        export SdlRect = record
            x: CInt
            y: CInt
            w: CInt
            h: CInt
    symbol("SDL_FillRect") function sdlFillRect(
        s: Ptr[SdlSurface],
        r: Ptr[SdlRect],
        color: CUInt
    ): CInt

unsafe procedure fill(s: Ptr[SdlSurface])
    var r := SdlRect(x: 0, y: 0, w: 8, h: 8)
    r.w := 16
    _ := sdlFillRect(s, addr(var r), color: 0)
```

It goes to C by value, or as a `Ptr[T]` with its address. Other records can't go to C.

| Field of type | Is in C |
|---|---|
| a number, `Boolean`, a C type, a pointer, another C record | the same |
| `Array[T, N]` | an array of `N` elements in the struct |
| a function type | a pointer to a function, for C to call (§10.3) |

**Details**

The record:

- The fields are in the order in which they are declared, aligned by the rules of C.
- It is a value: assigning it copies it, when one of the two is changed (§4.6). `=`, making
  one and reading its fields need no `unsafe`.
- Fields have no defaults. No `String`, union, `ref`, `List` or Pasthon record can be one.
- All fields are exported, as C reads them all. A unit hides a C record by not exporting it.

Array fields:

- `cc: Array[UInt8, 32]` is the `c_cc` of `struct termios`. Its elements are read and changed
  in place, `t.cc[VMin] := 1`, and an index outside it panics (`P0001`). Read whole, it is an
  `Array`.
- `filled(x)` makes an `Array` of copies of `x`, as long as is expected:
  `Termios(..., cc: filled(0), ...)`.

Function fields:

- They are for C libraries with a struct of callbacks, such as `MD_PARSER` of md4c. They are
  set when the record is made, or by an assignment, to a top-level function or a lambda that
  captures nothing (`E0808`), and are never read (`E0907`).

How calls and callbacks pass values on Linux (System V):

- Integers go in 6 registers and reals in 8 xmm registers, and the rest on the stack. A
  `Real32` passed to `...` becomes a `double`, as in C.
- A C record of up to 16 bytes, passed or returned by value, goes word by word: a word with
  only reals in the next xmm register, any other in the next integer register. If there are
  too few registers, the whole record goes on the stack.
- A larger one goes on the stack. One that is returned is written to memory that the caller
  passes.

---

## 11. Memory model

Memory is freed by itself. Every value that needs memory of its own counts how many places
refer to it, and goes away as soon as the last of them does. There is no `free` to write, and
no garbage collector that pauses the program.

```pascal
procedure report(names: List[String])
    let sorted := sortedCopy(names)    { a new list, which goes when `report` ends }
    for name in sorted do writeln(name)
```

Two things need care:

- **Cycles.** Values that refer to each other with `ref` keep each other alive, and leak. One
  of the references in a cycle is a `Weak[T]`, which doesn't count (§4.9).
- **Anything besides memory**, such as a file or a connection, is released by a destroy hook
  (§11.1).

A debug build tells of a leak. If something is still alive when the program, or a test,
reaches its end, it says what and where it was made, and exits with status 70:

```
leak: 4 blocks still alive at exit
  1 × Node allocated at Main.pst:9
  1 × ref Node allocated at Main.pst:9
  1 × Node allocated at Main.pst:10
  1 × ref Node allocated at Main.pst:10
```

**Details**

Counting references:

- `String`, records, unions, `List`, `Array`, `Map`, `Set`, `BitSet` and `ref T` are counted.
  The compiler writes the code that counts.
- Freeing doesn't recurse: what a freed block held is freed in the same step, from a list of
  work. So a linked list of any length goes away without using up the stack.
- The counts aren't atomic: every block belongs to one thread (§11.2).

What debug builds check:

- The leak report goes to standard error. It has a line for each type and place, most blocks
  first. A block that the runtime made itself has no place. `halt` and a panic end the program
  without the report.
- A freed block is marked, and its memory isn't used again until 64 MB of other blocks were
  freed after it. Code that counts a reference to a marked block panics (`P0014`), with its
  place. Only a bug in the compiler or `unsafe` code can cause that.

How values are stored:

| Value | Is |
|---|---|
| a number, `Boolean`, `Char`, an enum | in place: on the stack, or inside what holds it |
| a string, a record (a C record too, §10.5), a union, a collection | a pointer to a counted block, shared by copies and copied before it is changed (§4.6) |
| a record without fields | one static block |
| a record with one field that is never null | the value of that field, without a block |
| a union of a record without fields and such a one-field record, as `Option[String]` or `Option[ref Node]` | null for the first, the field's value for the second, without a block |

- A field is never null if it is a string, a list, a `ref`, a record or a union other than the
  kind in the last row. A record with one field has a block all the same if it has an `=`,
  `compare`, `hash` or destroy hook of its own.
- The block of a union's value says which variant it is. For a variant that is a record, the
  record's own descriptor does.

Where the memory comes from:

- Blocks of up to 256 bytes come from free lists, one for each multiple of 8 bytes. Those are
  filled from chunks of 64 KB from `malloc` of libc, which are never given back. Larger blocks
  use `malloc` and `free` themselves.
- A debug build uses `malloc` and `free` for every block, so that a memory checker such as
  valgrind sees each one.
- If `malloc` fails, the program prints `panic: out of memory` to standard error and exits
  with status 70.

### 11.1 Destroy hooks and resource records

A **destroy hook** is a procedure `destroy` that runs by itself when a value goes away: it
closes the file, or gives back what a C library made. A record with one is a **resource
record**.

```pascal
type
    export File = record
        fd: CInt

procedure destroy(var f: File)
    _ := close(f.fd)

export function open(path: Path): Result[ref File, String]
    let fd := try sysOpen(toString(path))
    return Ok(new(File(fd: fd)))
```

A resource record exists only behind `ref`, so that there is one file however many variables
refer to it. Copying the `ref` adds a reference, and `destroy` runs exactly once, when the
last one goes.

| For a resource record `R` | |
|---|---|
| `new(R(...))` | makes one |
| `ref R`, `Weak[R]`, `List[ref R]` | are types to use |
| `r.fd` | reads a field |
| a variable, parameter, field, result or list of type `R` | is an error (`E1103`) |
| `R(...)` outside `new(...)`, `deref(r)` | is an error (`E1103`), as either gives an `R` without `ref` |

**`const record`** makes a resource record unchangeable. It is for what a C library made and
then only reads, such as a compiled pattern. A constant can hold a `ref` to one (§5.1):

```pascal
type
    export Regex = const record
        export pattern: String
        code: Pointer

unsafe procedure destroy(var r: Regex)
    pcre2CodeFree(r.code)
```

**Details**

Destroy hooks:

- The hook is in the unit of the record, and is exactly `procedure destroy(var r: R)`
  (elsewhere it is `E1102`). It can't be called, or used as a value (`E1101`).
- `Weak` references already give `None` while it runs. After it, what the record holds is
  released and the memory is freed.
- Releasing a record releases the `ref`s in it, which can run their hooks in turn.
- It doesn't run on a panic or `halt`: the process ends, and the system takes everything back.
- A `ref` isn't moved from one owner to another: only the count says who owns a value.
- `R` can't be a type argument, except of `Weak`, whose argument is the type referred to, as
  with `ref`.

`const record`:

- Its fields are set when it is made. After that they can't be assigned or passed as `var`, in
  its own unit either, except in its destroy hook (`E1105`).
- It has a destroy hook and a field of type `Pointer` or `Ptr`, and its other fields are
  unchangeable (§5.1). Anything else is `E1104`.
- The pointer goes only to a `const` parameter of an external routine (§10.1), directly: not
  into a variable, another routine or a result (`E1106`). The destroy hook can use it as it
  likes.
- It isn't `Sendable` (§11.2), as no resource record is.

### 11.2 Concurrency (reserved design, not implemented in v0.1)

A program has one thread. The design for more is fixed, so that nothing in the language rules
it out: threads share nothing, and send each other values.

| In the unit `Threads` | Does |
|---|---|
| `spawn(worker, arg): Task[T]` | starts a thread |
| `join(t): T` | waits for its result |
| `Channel[T]` | carries values between threads |
| `send(var ch, value)`, `receive(var ch): Option[T]` | put one in, take one out |

**Details**

The design:

- Each thread has its own heap, so the counts of references stay non-atomic and fast. As there
  are no global variables (§3.3), nothing can be shared by accident.
- Only `Sendable` values go to another thread: those with no `ref`, `Weak`, `Ptr` or `Pointer`
  in them.
- Sending hands the value over, which is done when the program runs and not tracked by the
  compiler. A buffer with one reference is handed over in O(1), a shared one is copied whole,
  so the receiver always has a value of its own.
- `spawn` takes a top-level function by name, or a lambda that captures only `Sendable`
  values.

What the runtime must change for it: it can't rely on global state of its own that isn't made
per thread, or locked. It has this state:

- in release builds, the free lists and the chunk of the allocator for small blocks (`free`,
  `chunkNext`, `chunkEnd`, `chunks`);
- the queue of blocks to release (`pending`, `draining`);
- the place that a panic in a standard unit shows as its caller (`caller`, §12);
- the constants that are made at their first use (§5.1), and the marks that say they are made
  (`const/N`, `const?/N`);
- in debug builds, the list and count of live blocks (`live`, `blocks`), the place of the
  current allocation (`site`) and the queue of freed blocks (`quarantineHead`,
  `quarantineTail`, `quarantined`);
- the separate signal stack that reports a stack overflow (`guardStack`, `P0013`), of which
  each thread needs its own.

The counts of the blocks in the executable's data (string literals, static records), which all
threads would share, are changed with plain instructions too.

---

## 12. Errors and panics

What can go wrong in a correct program is a value: a `Result`, which the caller handles (§4.8,
§9.2). What only a bug can cause is a **panic**: the program says what happened and where, and
stops.

```pascal
function parseAge(text: String): Result[Integer, String]
    let age := try parseInteger(text)           { the text can be anything: a Result }
    return if age < 0 then Err("an age can't be negative") else Ok(age)

function average(xs: List[Integer]): Integer
    assert length(xs) > 0, "no numbers"         { the caller has a bug: a panic }
    return sum(iter(xs)) div length(xs)
```

A panic prints its code, what is wrong, and the file, line and column:

```
panic P0002: integer overflow
    at Main.pst:12:15
```

One in a standard unit also shows where the program called it:

```
panic P0005: value on None
    at System.pst:896:15
    called from Main.pst:7:9
```

| Code | Cause |
|---|---|
| `P0001` | index out of bounds |
| `P0002` | integer overflow |
| `P0003` | `inc`/`dec` past the ends of an enum or `Boolean`, or `Color(i)` with no member at `i` |
| `P0004` | division by zero |
| `P0005` | `value` on `None` / `Err` |
| `P0006` | string byte offset not on a `Char` boundary |
| `P0007` | `ofCString` of a null pointer |
| `P0008` | missing map key (check with `k in m`, or use `get`/`getOr`) |
| `P0009` | `Char(i)`, or `inc`/`dec` of a `Char`, giving a value that isn't a Unicode scalar value |
| `P0010` | `requires` violated |
| `P0012` | function value passed to C captures variables (§10.3) |
| `P0013` | stack overflow (too deep recursion); no place is shown |
| `P0014` | a retain or release of a freed block, in a debug build (§11): a compiler bug, or `unsafe` code |
| `P0020` | `assert` failed |

`halt(code)` ends the program at once, with that exit status.

**Details**

- A panic goes to standard error, and the exit status is 70. A debug build also ends with 70
  if memory leaked (§11).
- Paths are relative to the directory of the program. Of a standard unit only the file's name
  is shown.
- A `requires` or `assert` quotes the condition that failed, and an `assert` its message.
- Deferred statements (§7.8) and destroy hooks (§11.1) don't run on a panic or a `halt`.

---

## 13. Tests

A `test` block is a piece of program that `pst test` runs. The test passes if it reaches its
end, so it says what must hold with `assert`:

```pascal
test "largest of an empty list is None"
    assert largest[Integer]([]) is None

test "largest of three"
    assert largest([3, 9, 4]).value() = 9
```

`pst test` takes a file, or a directory for the `.pst` files in it, and prints a line for each
test:

```
ok   Shop.pst:10: double doubles
FAIL Shop.pst:13: half is wrong
    panic P0020: assertion failed: half(4) = 3
        at Shop.pst:14:5
1 passed, 1 failed
```

| `pst test PATH` with | Does |
|---|---|
| `-r` | the files in the subdirectories too |
| `--filter TEXT` | only the tests with the text in their name |
| `--timeout SECONDS` | ends a test that runs longer, and fails it |
| `--release` | runs the tests in a release build instead of a debug build (§15.2) |
| `--json` | prints one JSON object per line |

**Details**

Writing tests:

- Tests are at the top level of any file, a unit or a program. They can use what the file
  doesn't export.
- They are checked with the file, and compiled only by `pst test`.

Running them:

- The files go in the order of their names. Each is checked and built by itself, with the
  units it uses. The tests of those units don't run, and neither does the body of a program.
- Every test has a process of its own, and passes if that exits with status 0. So a panic
  fails it, and so does a `halt` with another status.
- The current directory is that of the file, so a relative path in a test is a file next to
  the unit, wherever `pst test` is started.
- The environment variable `PST` has the path of the `pst` that runs the tests, for a test
  that needs the compiler.
- The executable with the tests runs the one whose number is its argument, counting the `test`
  blocks of the file from 0.
- A test that takes longer than `--timeout` gets the signal SIGALRM, and the line
  `timed out after N s`.

The output:

- It is on standard output; errors in the files are on standard error.
- Under a test that failed is what it wrote to standard output and standard error, indented by
  4 spaces, and `exit status N`, unless it panicked (status 70) or timed out.
- The last line also counts the warnings (`W0206`), `P passed, F failed, 3 warnings`, and the
  files whose tests couldn't run: `P passed, F failed, 2 files don't compile: their tests
  didn't run`.
- The exit status is 1 if a test failed or a file couldn't be built, and else 0.
- With `--json` there is an object for each error and each test, and no last line. That of a
  test has the position of its block (§15.1), its name, and how it went:
  ```
  {"file": "Shop.pst", "line": 13, "col": 1, "endLine": 15, "endCol": 23, "test": "half is wrong",
   "passed": false, "timedOut": false, "output": "panic P0020: ..."}
  ```

---

## 14. Standard units (v0.1 scope)

The standard units are the generally useful libraries, which keep applications from
reinventing the wheel. They ship with the compiler, and only they can declare what the
compiler implements (`external "pst"`, §3.6).

| Unit | Contents |
|---|---|
| `System` (implicit) | core types, `Option`, `Result`, `Iterator`, `FallibleIterator`, `iter`, adapters (including `toChars`) and consumers (§4.14), `length`, `filled` (an `Array` of copies of one value, §10.5), `add`, `append`, `insert`, `concat`, `remove`, `removeLast`, `sort`, `first`, `last`, `keys`, `values`, `toList` (§4.5), `elementAt` and `contains` for generic code, `inc`, `dec`, `trunc`, `round`, `floor`, `ceil`, `new`, `weak`, `toString`, `min(a, b)` and `max(a, b)` of any `Ordered` type, `abs(x)` of an `Integer` or `Real` (`abs(-0.0)` is `0.0`, as IEEE 754's is), `popCount(x)` (the 1 bits of an integer of any type; the other bit operations are operators, §9.1), `justify(s, width)` (pads with spaces to `width` characters, in front, or after for a negative width; §2.8), conversions, `halt`, `assert` support |
| `IO` | the console: `write`, `writeln` (standard output), `writeError`, `writelnError` (standard error), `readln(): Result[Option[String], String]`, `read(count): Result[Option[String], String]` (exactly `count` bytes; both `Ok(None)` at the end of the input and an `Err` when it can't be read, `read` also when the input ends inside the `count` bytes). Written in Pasthon on libc's `read` and the runtime's writes, neither buffered: bytes go with `Files::stdin()`, `stdout()` and `stderr()` |
| `Files` | files and directories, each named by a `Path` (`Paths`). Files: `open(path)` (reading), `create(path, mode := $1A4)` (octal 644) (writing; creates or empties), `openToWrite(path, mode)` (writing, keeping what the file holds; creates it if missing), `openToAppend(path, mode)` (every write at the end), `seek(f, position)`, `position(f)`, `truncate(f, size)`, `sync(f)` (`fsync`), `tryLock(f): Result[Boolean, String]` (an exclusive `flock` without waiting: false if another process has it; it goes with `unlock(f)` or when the file closes), `close`, `readAll`, `readAllBytes`, `writeAll`, `writeBytes`, `writeRaw(f, data, count)` (bytes that C gave), and `read(f, var into, max)` and `write(f, data)`, which make a `ref File` a stream of `Streams` (a `ref` meets the traits' `var this`, §4.10) (writing to a file opened to read, or the reverse, is the `Err` C gives); a `File` closes when its last reference goes away. `stdin()`, `stdout()` and `stderr()` give standard input, output and error as a `ref File` (descriptors 0, 1 and 2), for bytes through a pipe: dropping one doesn't close it, `close` does. Neither `IO` nor `Files` buffers, so `IO`'s text and `Files`' bytes on one stream come out in the order they were written, and `IO::readln` and `Files::read` on standard input take turns. Directories: `currentDirectory(): Path`, `changeDirectory(path)`, `realPath(path): Result[Path, String]` (absolute, with symbolic links, `.` and `..` resolved), `isFile(path): Boolean` (a regular file, following symbolic links), `isDirectory(path): Boolean`, `fileInfo(path): Result[FileInfo, String]` (`kind`: `RegularFile`, `Directory`, `SymbolicLink` or `Other`, of the link itself and not of what it points to; `size` in bytes; `modified`, an `Instant`; `permissions`, the mode's bits), `listDirectory(path): Result[List[String], String]` (the entry names, without `.` and `..`, in no particular order: names, not paths, so an entry's path is `resolve(path, rest: name)`), `tempDirectory(): Result[Path, String]` (a new private directory under `TMPDIR`, or `/tmp`), `makeDirectory(path, mode := $1ED)` (octal 755), `makeDirectories(path, mode)` (with every missing parent; one that exists is fine), `removeFile(path)`, `removeDirectory(path)` (an empty directory), `removeTree(path)` (with all it holds; a symbolic link is removed, not followed), `rename(path, newPath)` (atomic, within one file system: across two it says so), `copyFile(path, newPath)` (with the permissions) and `setPermissions(path, mode)` (`chmod`). What can fail returns `Result[_, String]` with C's error message, after the path as the system writes it where the message names one. Written in Pasthon on libc (`open`, `read`, `write`, `close`, `getcwd`, `chdir`, `realpath`, `stat`, `mkdtemp`, `mkdir`, `unlink`, `rmdir`, `opendir`, `readdir`, `rename`, `lseek`, `ftruncate`, `fsync`, `chmod`, `flock`). On Windows, on `kernel32.dll`'s file functions with UTF-16 paths (`CreateFileW`, `FindFirstFileW`, `MoveFileExW`, ...), files shared for reading, writing and deleting as on POSIX, and Windows' messages (`FormatMessageW`): the permission bits are the read-only attribute, which a mode without the owner's write bit (`$80`) sets (`fileInfo` gives `$124` or `$1A4`, and `$1ED` for a directory, where Windows doesn't honor it); `tryLock` locks one byte far past a file's data with `LockFileEx`, so the lock stays advisory; a file opened to append can't be truncated; a symbolic link is a reparse point that names another file (a link or a junction), of size 0; `tempDirectory` makes its directory under `GetTempPathW`'s; `copyFile` is `CopyFileW`, which keeps the time of the last change too; `stdin()`, `stdout()` and `stderr()` are `GetStdHandle`'s handles, which `IO` writes to too: bytes pass as they are, except to a console, where what is written is taken for UTF-8 and written as UTF-16 (`WriteConsoleW`), as `IO` writes its text there |
| `Streams` | reading and writing in pieces (#93), for data bigger than memory or arriving over time: the traits `InStream` (`read(var this, var into: List[Byte], max: Integer): Result[Integer, String]`: makes `into` the next bytes, at most `max`, reusing its block; their count, 0 only at the end) and `OutStream` (`write(var this, data: List[Byte]): Result[Done, String]`: all of `data`, or the error; ending what was written, as `finish` or `close`, is each kind's own routine). `copy(var source, var target, pieceSize := PieceSize)` (65536) reads an `InStream` to its end into an `OutStream` (the count of bytes; the target stays open), `readToEnd(var source): Result[List[Byte], String]`, `MemoryStream` (both: `memoryStream(data := [])`, `bytes(m)`, the bytes not read yet, `take(var m)`, those, emptying it), and `fill(var into, data, start, count)` for an `InStream` of one's own. Streams: `ref File` (`Files`), `ref Connection` (`Net`), `MemoryStream`, the hashes of `Hashes` (out), zlib's `Deflating` (out) and `Inflating` (in); `Curl` writes a download to one as it comes. Written in Pasthon |
| `Env` | what the program was started with: `args(): List[String]` (without the program name), `env(name): Option[String]`, `programPath(): Path` (the running executable, from `/proc/self/exe`). The user's directories: `homeDirectory()` (`HOME` if it is an absolute path, else the user database's), and by the XDG Base Directory Specification the directory of an application `app` under each base: `configDirectory(app)` (`$XDG_CONFIG_HOME` or `~/.config`), `dataDirectory(app)` (`$XDG_DATA_HOME` or `~/.local/share`), `cacheDirectory(app)` (`$XDG_CACHE_HOME` or `~/.cache`) and `stateDirectory(app)` (`$XDG_STATE_HOME` or `~/.local/state`); a variable that isn't an absolute path is ignored, as the specification says; each a `Result[Path, String]`, an error only without a home; not made (`Files::makeDirectories`). `args` reads `argv`, which the program's entry point keeps in a writable word after the GOT (§15.2). To end the program, `halt` |
| `Processes` | `run(path: Path, args: List[String], output: Option[Path] := None, errors: Option[Path] := None, input: Option[Path] := None, directory: Option[Path] := None, timeout: Option[Integer] := None, environment: Map[String, String] := [:]): Result[Integer, String]` runs an executable and waits (`output: Some(file)`): its exit status, or minus the signal that ended it; 127 if it can't be started; with `output`, its standard output goes to that file, and its standard error too unless `errors` names another file; with `input`, it reads that file; with `directory`, it runs in that directory, while the file paths stay relative to the caller's; with `timeout` (milliseconds), it is ended with SIGALRM (14) then; it gets the caller's environment variables, with those in `environment` added or replaced. Written in Pasthon on libc (`fork`, `dup2`, `chdir`, `setenv`, `setitimer`, `execv`, `waitpid`). On Windows, on `CreateProcessW`: a `path` without an extension gets `.exe`, and one name without a root (`path("cmd")`) is looked for where Windows looks for it (the program's directory, the current one, the system directories, then `PATH`); the arguments are quoted so a program that splits its command line by Microsoft's rules gets them as given; `/dev/null` is `NUL`; a timeout ends the program with `TerminateProcess` and gives -14; `openUrl(url)` opens an address in the desktop's web browser (`xdg-open`, in the background) |
| `Strings` | `toBytes`, `ofBytes` (invalid UTF-8 becomes U+FFFD), `charCount`, `byteLength`, `slice`, `find` (byte offsets), `split(s, separator)`, `join(parts, separator)`, `trim`, `replace`, `replaceFirst` (the first occurrence only, the replacement as it is), `startsWith`, `endsWith`, `parseInteger(s, base := 10)` (bases 2 to 36, the digits after 9 letters in either case, no `0x`), `parseReal` (`[+-]digits[.digits][(e|E)[+-]digits]`), `repeated(s, count)`, `toUpperCase`/`toLowerCase` of a `String` (Unicode's full case mapping for every language: `ß` to `SS`, a word's final `Σ` to `ς`) or of a `Char` (its simple mapping, one character), `isUpper` and `isLower` (Unicode's Uppercase and Lowercase properties), `isLetter` (the letter categories, any script), `isLetterOrDigit` (a letter or `0` to `9`), `isAsciiLetter`, `isDigit` (`0` to `9`), `isHexDigit` and `isWhiteSpace` of a `Char`, `toLines` (split at `\n` or `\r\n`; a break at the end starts no line), `toHex(n, digits := 1)` and `toBinary(n, digits := 1)` (upper case, zero-padded, `-` for negatives), `toString(x, maxDecimals)` (at most so many decimals, rounded as `{x:0:d}`, without the zeros that end the fraction: `toString(2.50, maxDecimals: 2)` is `2.5`), `globMatch(text, pattern)` (the whole text; `*`, `?`, `[a-z]`, `[!...]`). `split` and `replace` require a non-empty separator. Written in Pasthon on libc's `memmem`, `memcpy`, `strtod` and `snprintf`, except `charCount`, `byteLength`, `slice` and `startsWith` (compiler intrinsics) |
| `Math` | `Pi`, `E`, `sqrt`, `sin`, `cos`, `tan`, `asin`, `acos`, `atan`, `atan2(y, x)`, `sinh`, `cosh`, `tanh`, `exp`, `ln`, `log10`, `log2`, `power(x, y)`, `hypot(x, y)` (libm's, UCRT's on Windows, angles in radians), `isNan`, `isInfinite`, `round(x, decimals)` (a `Real`, rounded as `{x:0:decimals}` writes it: `round(2.675, decimals: 2)` is `2.68`). `sqrt`, `isNan` and `isInfinite`, and `System`'s `abs`, and its `min` and `max` of two `Integer`s or `Real`s, are an instruction or two where they are called. The one unit that declares libm: a library or program uses these rather than its own `external "libm.so.6"` |
| `Paths` | file paths as values: a `Path` is a style (`PathStyle` `Posix` or `Windows`), a root and the names after it. Text becomes a `Path` where it comes in, `path(text)` in the host's style (`hostStyle()`) or `path(text, style)` in another system's (as in an archive), and text again where it goes out, `toString(p)` with the style's own separator (`.` for an empty path; `"{p}"` writes the same). By POSIX's rules `/` separates names and starts an absolute path. By Windows' ("File path formats on Windows systems") `\` and `/` both separate names and `\` is written; a path may start with a drive (`C:`), a UNC share (`\\server\share`) or a device path (`\\?\C:`, `\\.\pipe`, `\\?\UNC\server\share`), then a root `\`; it is absolute with a drive and a root, or on a share (`\x` and `C:x` aren't); and names compare without case, as Windows compares them, in `=`, hashing, `startsWith` and `relativeTo`. Empty names and `.` are left out, except the `.` that starts a relative path (`./prog` is the program in the current directory, `prog` one that a shell or Windows looks for along `PATH`) until `normalize`; `..` stays until `normalize`. The parts: `style`, `root` (as written, empty for a relative path), `names`, `name` (the last, empty for a root), `parent` (a root is its own), `extension` (with its dot; leading dots don't start one, so `.profile` has none), `stem`, `withExtension(p, extension)`, `withName(p, newName)`, `isAbsolute`. Paths from paths: `resolve(base, rest)` (`rest` a `Path`, or a `String` read in `base`'s style; `rest` itself if it is absolute, on Windows also if it names another drive, and on `base`'s drive if it has only a root; a `.` that starts `rest` is dropped), `normalize` (the leading `.` and each `..` with the name before it removed; at the root a `..` stays there), `relativeTo(p, base): Option[Path]` (of one style, both absolute or both relative; `None` across roots, or when the way out of `base` passes a `..`), `startsWith(p, prefix)` (by the names as written). Lexical only: the file system is never looked at, so symbolic links aren't followed (`Files::realPath` does that). Written in Pasthon on `Strings` |
| `PathSystem` | what `Paths` takes from the target, one file per platform; programs use `Paths`: `HostIsWindows`, true in `PathSystem.windows.pst` |
| `Collections` | Traits for code generic over the kind of collection, which System's collections satisfy too: `Collection` (`length`; all of them), `Iterable[I]` (`iter`, giving the iterator `I`; all but `PriorityQueue`, and `String`), `Sequence[T]` (`length`, `first`, `last`, `elementAt`; `List`, `Array`, `Deque`), `Keyed[K, V]` (`length`, `get`, `getOr`, `keys`, `values`, `remove`; `Map`, `SortedMap`) and `Distinct[T]` (`length`, `contains`, `toList`, `add`, `remove`; `Set`, `BitSet`, `SortedSet`). `Deque[T]`, a ring buffer: `deque()`, `pushFront`, `pushBack`, `popFront`, `popBack`, `first`, `last` (all four `Option[T]`), `length`, `d[i]` and `d[i] := x` from the front (`P0001` out of range), `x in d`, `for x in d`, `=` and `hash` element by element, `toString` as `[a, b]`; all O(1) but `in`. `PriorityQueue[T]`, a binary heap: `priorityQueue[T: Ordered]()` (smallest first) or `priorityQueue(less)`, `push`, `pop` and `peek` (both `Option[T]`), `length`; queues can't be compared with `=`. `SortedMap[K: Ordered, V]`, entries kept in ascending key order: `sortedMap()`, `m[k]` (`P0008` for a missing key, as on a `Map`), `m[k] := v`, `get` (`Option[V]`), `getOr`, `k in m`, `remove`, `length`, `keys`, `values`, `firstKey`, `lastKey` (both `Option[K]`), `entries` (an iterator of `Entry[K, V]`), `toString` as `[k: v]`; lookups O(log n); a two-level B-tree (chunks of up to 128 entries), so `m[k] := v` and `remove` are O(log n + 128); also `first`/`last` entries, `for k in m`, entries `entriesFrom`/`entriesBelow`/`entriesUpTo`/`entriesBetween` (lo ≤ k < hi), and `=` and `hash` by contents. `SortedSet[T: Ordered]`: `sortedSet()`, `add`, `remove`, `in`, `length`, `first`, `last`, `for x in s`, `elementsFrom`/`elementsBelow`/`elementsUpTo`/`elementsBetween`, `toList`, `toString`, `=` and `hash`. On a sorted `List`: `binarySearch(xs, x)` (`Option[Integer]`), `lowerBound`, `upperBound`. Written in Pasthon |
| `Random` | pseudo-random numbers from a `Generator` value (xoshiro256**, seeded through SplitMix64; not cryptographic): `generator(seed)` (the same seed gives the same numbers), `generator()` (seeded from `getrandom`), `random(var g, n)` (0 to `n` - 1, unbiased), `random(var g)` (a `Real` from 0 up to 1), `nextBits(var g)` (a `UInt64`), `randomFrom(var g, xs)`, `shuffle(var g, var xs)`; `randomBytes(count)`, straight from `getrandom`, for secrets. Written in Pasthon |
| `Threads` | reserved for §11.2; not in v0.1 |
| `C` | C interop types, `toCString`, `ofCString`, `ofCBytes`, `toBytes`, `isNull`, `addr`, `cast`, and `handle(r: ref T): Pointer` and `unsafe ofHandle[T](p): ref T`, to give a box to C as a callback's user data and have it back in the callback (the pointer doesn't count as a reference: the program keeps the box as long as C may call with it) |
| `Signals` | signals as something to wait on, so a program stopped with SIGTERM or Ctrl-C ends as it chooses, its `defer`s run: `interceptSignals(which: List[Signal]): Result[ref Signals, String]` (`Signal = (Hangup, Interrupt, Terminate, WindowChanged)`) blocks them and reads them from a `signalfd`; `source(s)` joins `wait`, `poll(s): List[Signal]` gives those that came (each once), `raise(signal)` sends one to the process. Make it before starting threads: one started earlier doesn't block them. When the `Signals` goes, they act again. On Windows the console's control events, through `SetConsoleCtrlHandler`: `Interrupt` is Ctrl-C or Ctrl-Break, `Terminate` the console closing or the system shutting down, `WindowChanged` the console's window changing its size; `Hangup` comes only from `raise` |
| `Sources` | one wait for everything a program waits on: a `Source` is descriptors to read or write and a time; `wait(sources): List[Integer]` blocks until at least one is ready and gives the positions of those that are (one `poll`; a signal doesn't end it; `[]` at once if none waits for anything). `after(milliseconds)`, and for libraries `readable(fds)`, `writable(fds)`, `within(s, milliseconds)`, `anyOf(sources)`, `nothing()`, `isNothing(s)`. Libraries give their own (`Gtk::source(ui)`, `Curl::source(net)`), made anew for each wait; their `poll` never blocks. Written in Pasthon on libc; on Windows on `WaitForMultipleObjects`, where the integers of `readable` and `writable` are C runtime descriptors, or sockets, handles and a console window size as `Win32` makes them, and a pipe is asked every 10 ms |
| `Encoding` | Base64 (RFC 4648): `toBase64`/`toBase64Url(data or string, padded := true)`, `ofBase64`/`ofBase64Url` (padding optional); hex: `toHex(data, upper := false)`, `ofHex`; percent-encoding: `percentEncode(s, keep := "")` (RFC 3986 unreserved characters stay), `percentDecode`; form data (`application/x-www-form-urlencoded`, space as `+`): `formEncode` of a string or of `List[Entry[String, String]]`, `formDecode`, `formFields`; and as the WHATWG URL Standard reads them, never failing (a `%` without two hex digits stays, bytes that aren't UTF-8 become U+FFFD): `lenientPercentDecode`, `lenientFormDecode`, `lenientFormFields`; strict UTF-8 `ofUtf8(bytes)`; UTF-16: `toUtf16`/`ofUtf16` (`List[UInt16]`), `toUtf16Le`/`toUtf16Be`/`ofUtf16Le`/`ofUtf16Be` (bytes; surrogate pairs; a BOM is kept as U+FEFF). Bytes are `List[Byte]`; decoding returns `Result[_, String]` naming the first bad offset or index. Written in Pasthon |
| `Hashes` | checksums and non-cryptographic hashes of a `List[Byte]` or a `String` (its UTF-8): `crc32` (IEEE, as zlib and PNG), `adler32` (`UInt32`), `fnv1a64`, `xxHash64(data, seed := 0)` (`UInt64`), `sha1`, `sha256` (`List[Byte]`), `toSha1Hex`, `toSha256Hex`; each also as a value taking data in parts: `crc32()` ... `sha256()` (without data), `update(var h, data)`, then `value(h)` or `digest(h)` (the SHAs), which leave `h` going; each such value is also an `OutStream` of `Streams` (`write(var h, data)`, always `Ok`), so `copy(var file, var h)` hashes a file of any size in constant memory. Not for secrets (passwords, keys, signatures). Written in Pasthon |
| `Binary` | `ByteReader` over a `List[Byte]` (`byteReader`, `position`, `remaining`, `atEnd`, `skip`, `seek`) and `ByteWriter` (`byteWriter`, `bytes`, `length`): `read`/`write` of `Byte`, `Int8`, `UInt16`/`Int16`/`UInt32`/`Int32`/`UInt64`/`Int64` with `Be` or `Le`, `Real32`/`Real` (IEEE bits, `Be`/`Le`), `VarUInt` (LEB128), `VarInt` (two's complement, as protobuf's `int64`, `int32` and enums: a negative one takes 10 bytes) and `VarZigzag` (as protobuf's `sint64`), `Bytes(count)`, `String(count)` (strict UTF-8), and `SizedBytes`/`SizedString` with a varint length prefix. Reads return `Result[_, String]`: past the end is `Err` with the offset, never a panic, and a failed read leaves the reader where it was. Written in Pasthon |
| `Unicode` | by the tables of Unicode 18.0 (`UnicodeData`, `UnicodeWidths`): `normalize(s, form)` to a `NormalForm` (`Nfc`, `Nfd`, `Nfkc`, `Nfkd`, Unicode Standard Annex #15), with Hangul syllables by arithmetic; ASCII text comes back as it is. The width of text on a terminal, by extended grapheme cluster (UAX #29, with GB9c's Indic conjuncts and GB11's emoji ZWJ sequences): `displayWidth(s)` in columns, each cluster as wide as its widest character by East Asian Width (UAX #11: Wide and Fullwidth 2, Ambiguous 1; a neutral mark, control or format character 0, nonspacing marks always 0), an emoji sequence one glyph of 2 (with U+FE0F, a flag of two regional indicators, a ZWJ sequence, a skin tone), control characters 0; `toGraphemes(s)` (the clusters as text); `fit(s, width)` (the start of `s` in at most `width` columns, not splitting a cluster); `pad(s, width)` and `padStart(s, width)` (spaces after or before, to `width` columns); `unicodeVersion()` (that of the tables, `18.0.0`). Written in Pasthon |
| `UnicodeData` | the Unicode Character Database tables `Strings`' case mapping and character classes and `Unicode`'s normalization read, as text: written by `tools/UnicodeTables.pst` from the database's files, Unicode 18.0 |
| `UnicodeWidths` | the Unicode Character Database table `Unicode`'s `displayWidth` and `toGraphemes` read (East Asian Width, Grapheme_Cluster_Break, Extended_Pictographic, Indic_Conjunct_Break), a byte a code point, as text: written by `tools/UnicodeTables.pst` with `UnicodeData`, Unicode 18.0; kept apart from `UnicodeData`, which `Strings` and the compiler read |
| `Url` | URI references after RFC 3986: `Url` (`scheme`, `userInfo`, `host`, `port`, `path`, `query`, `fragment`; parts as written, percent-encoded; IPv6 hosts in brackets), `parse(text): Result[Url, String]` (byte offset in the error), `toString`, `isAbsolute`, `resolve(base, reference)` (§5.2 of the RFC, a `Url` or text), and the query as ordered pairs (`Entry[String, String]`): `parseQuery`, `buildQuery` (encoded as WHATWG's `application/x-www-form-urlencoded`: `+` for a space, `%7E` for `~`), `queryParameters`, `queryValue`, `withQuery`. Written in Pasthon |
| `Args` | command line parsing from declarations: a `Command` (`name`, `about`, `options`, `arguments`, `commands`) of `flag`, `counter`, `option` (text, optional `choices`), `integerOption`, `realOption` (each `long`, `short`, `value`, `help`, `default`) and `argument`/`arguments` (the rest); `parse(command, args): Result[Parsed, String]` (`-v`, `--out FILE`, `--out=FILE`, `-oFILE`, `-abc`, `--`, subcommands; the error names the argument), read by name with `flag`, `count`, `text`/`texts`, `integer`/`integers`, `real`/`reals`; `Parsed.command` and `Parsed.help`; `usage(command, path)` writes the help. Written in Pasthon |
| `Numbers` | `BigInt`, integers of any size: `bigInt(i)`, `toInteger` (`Option`), `parseBigInt(s, base := 10)` (`Result`), `toString(a, base)` (bases 2..36), `+ - *` (also with `Integer`), unary `-`, comparison and `hash`, `divMod`/`quotient`/`remainder` truncating like `div`/`mod`, `power`, `powerModulo`, `gcd`, `abs`, `sign`, `isZero`, `isOdd`, `bitLength`. `Decimal`, a `BigInt` over 10^scale: `decimal(x, scale := 0)`, `parseDecimal` (`[+-]digits[.digits]`), `toString` keeping the scale, exact `+ - *`, `quotient(a, b, scale, rounding := HalfEven)`, `rescale`, `normalize`, `unscaled`, `scale`, comparison by value. `Rounding` = `HalfEven`, `HalfUp`, `HalfDown`, `Down`, `Up`, `Floor`, `Ceiling`. Written in Pasthon |
| `Terminal` | `isTerminal(stream)` (`Stream = Input \| Output \| Error`), `size(stream): Option[Size]` (`TIOCGWINSZ`, else `COLUMNS`/`LINES`), styled text: `style()` with `bold`, `dim`, `italic`, `underline`, `foreground`/`background` (`basic(BasicColor)`, `indexed(n)`, `rgb(r, g, b)`, `defaultColor()`), `applyStyle(text, style, stream)` (plain unless `colorEnabled(stream)`: a terminal, `NO_COLOR` unset or empty, `TERM` not `dumb`), `applyStyle(text, style)` (always escape sequences, for a caller that checked `colorEnabled` once); escape strings `cursorTo`, `cursorUp`/`Down`/`Right`/`Left`, `hideCursor`, `showCursor`, `clearScreen`, `clearLine`, `clearToEndOfLine`; raw input: `enterRawMode()` gives a `ref RawMode` (a resource record that restores the terminal), `leaveRawMode`, `readKey(r, timeout: Option[Integer] := None): Result[Option[Key], String]` (`Ok(None)` when no key came within `timeout` milliseconds, an `Err` when the input ended, can't be read, or after `leaveRawMode`; `Character`, `Control`, `Enter`, `Escape`, `Backspace`, `Tab`, arrows, `Home`, `End`, `PageUp`, `PageDown`, `Insert`, `Delete`, `FunctionKey`, `Unknown`), `source(r)` for `wait` (ready at once while bytes already read wait to be keys). Written in Pasthon on `TerminalSystem` |
| `TerminalSystem` | what `Terminal` asks of the system, one file per platform; programs use `Terminal`. A stream by number (0 to 2): `isTerminal`, `terminalSize` (`TIOCGWINSZ`; the console window's), `enableSequences` (always on POSIX; on Windows turns on `ENABLE_VIRTUAL_TERMINAL_PROCESSING`), `enterRaw` and `leaveRaw` with a `SavedMode` (termios; the console's modes and code pages, raw with `ENABLE_VIRTUAL_TERMINAL_INPUT` and UTF-8), `inputSource()` and `readInput(var pending, timeout): Result[Boolean, String]` (whether bytes came, an `Err` when the input ended; the bytes typed: `poll` and `read`; `ReadConsoleW`'s UTF-16 as UTF-8) |
| `Net` | TCP and UDP over IPv4 and IPv6: `Address` (`ipv4(a, b, c, d)`, `parseAddress` (`Result`), `isIpv6`, `toBytes`, `toString`), `Endpoint`, `lookup(host): Result[List[Address], String]`; `connect(address or host, port, timeout)`, `listen(port)` / `listen(address, port)`, `accept(l, timeout)`, `read(c, var into, max)` and `write(c, data)` (`Result[Done, String]`), which make a `ref Connection` a stream of `Streams` (each also with a `timeout: Integer` of its own), `readText`, `readAll`, `write(c, text, timeout)`, `closeWrite`; `openUdp(port)` / `openUdp(address, port)`, `send(u, data, address, port)`, `receive(u, max, timeout): Result[Datagram, String]`; `close`, `fd` (for `Sources`), `local`, `peer`, `localPort`. Timeouts in milliseconds, `Option[Integer] := None` for none (`"timed out"`). `Connection`, `Listener` and `UdpSocket` are resource records (§11.1) that close their non-blocking socket. Written in Pasthon on libc |
| `LibC` | The C library (`libc.so.6`) as std, the libraries and the compiler use it, raw and exported (§10.1): the heap (`malloc`, `calloc`, `realloc`, `free`, `memcpy`), files and processes (`cOpen`, `cRead`, `cWrite`, `fork`, `execv`, `waitpid`, ...), `strtod`, `snprintf`, `clockGettime`, `setlocale`, and the `Stat` and `Timespec` records |
| `Time` | dates and times modeled on Joda-Time, with nanosecond precision and the proleptic Gregorian calendar (years -999_999 to 999_999). Immutable values: `Instant` (seconds and nanoseconds since 1970-01-01T00:00:00Z), `Duration` (seconds and 0 to 999_999_999 nanoseconds), `LocalDate`, `LocalTime`, `LocalDateTime`, and the enum `Weekday`. Made with `ofEpochSecond(s, nanoseconds := 0)`, `ofEpochMillisecond`, `ofSeconds(s, nanoseconds := 0)`, `ofDays`, `ofHours`, `ofMinutes`, `ofMilliseconds`, `ofNanoseconds`, `localDate(y, m, d)`, `localTime(h, m, second := 0, nanosecond := 0)` (both panic `P0010` on invalid parts; `isValidDate`, `isValidTime` check first), `localDateTime(date, time)`, `ofEpochDay`, `ofNanosecondOfDay`. Read with accessors (`year`, `month`, `day`, `weekday`, `dayOfYear`, `hour`, `minute`, `second`, `nanosecond`, also on a `LocalDateTime` and a `DateTime` (its local date-time in its zone); `epochSecond`, `toEpochMillisecond`, `toEpochDay`, `toNanosecondOfDay`, `seconds`, `nanoseconds`, `toMilliseconds`, `toNanoseconds`). Arithmetic, as operators (§4.4): `+`/`-` with a `Duration` (a `LocalTime` wraps around midnight), `plusDays`, `plusMonths` (a day past the new month's end becomes its last day), `plusYears`, `between(a, b)`, `daysBetween`, unary `-`, `abs`, `d * n` and `n * d`; `<`, `<=`, `>`, `>=` (`compare`) on each kind of value (a `DateTime` by its instant, then its zone's name, so that it agrees with `=`). `toLocalDateTime(i, offsetSeconds := 0)` and `toInstant(dt, offsetSeconds := 0)` convert at a fixed UTC offset. `toString` writes ISO-8601 (`2026-11-10T09:30:00.250Z`, `PT8H6M12.5S` as `PT8H6M12.500S`: fractions in 3, 6 or 9 digits, years past 9999 with `+`); `parseLocalDate`, `parseLocalTime`, `parseLocalDateTime`, `parseInstant` (`Z` or `±hh:mm`), `parseDuration` (`[±]PnDTnHnMn.nS`, a day being 24 hours) return `Result[_, String]` with the byte offset of the error. Time zones: a `Zone` comes from `utc()`, `fixedZone(offsetSeconds)`, `posixZone(rule)` (a POSIX TZ rule such as `CET-1CEST,M3.5.0,M10.5.0/3`) or `tzif(name, data)` (TZif data, RFC 8536, versions 1 to 4, leap seconds ignored, with the POSIX TZ rule in its footer for instants after its last transition); the system's zones are in `Clock`; `offsetAt(z, i)`, `isDstAt`, `abbreviationAt`, `name`. A `DateTime` is an `Instant` in a `Zone`: `inZone(i, z)`, `atZone(localDateTime, z)` (in a gap the time moves forward by the gap's length, in an overlap the earlier instant is taken), `toInstant`, `zone`, `offset`, `toLocalDateTime`, `date`, `time`; `+`/`-` add exact durations, `plusDays`/`plusMonths`/`plusYears` move the local date-time and resolve it again; `toString` gives `2026-11-10T09:30:00+01:00[Europe/Amsterdam]` (no brackets for a fixed offset, `Z` for offset 0), `parseDateTime(s, find)` reads it back (the offset gives the instant, `find` the zone of a name). A `Period` is calendar years, months and days, each may be negative: `period(years := 0, months := 0, days := 0)`, `years`, `months`, `days`, `+`, unary `-`, `normalize` (whole years out of the months), `between(a, b)` for dates (adding it to `a` gives `b` when `b` isn't before `a`), and `+`/`-` on a `LocalDate`, `LocalDateTime` or `DateTime` (years and months first, clamping the day, then days; a `DateTime` is resolved again with `atZone`); `toString` gives `P1Y2M3D` (`P0D` for zero), `parsePeriod` reads `[±]PnYnMnWnD` (a week is 7 days, a part may have its own sign). An `Interval` is the instants from a start up to, not including, an end: `interval(start, end)`, `interval(start, d)`, `start`, `end`, `duration`, `i in iv`, `overlaps`, `abuts`, `overlap` and `gap` (`Option`s); `toString` gives `start/end`, `parseInterval` reads `start/end`, `start/duration` or `duration/end`. Patterns, after Joda-Time's `DateTimeFormat`: `format(x, pattern, names := English)` writes a `LocalDate`, `LocalTime`, `LocalDateTime` or `DateTime` (`format(dt, "dd-MM-yyyy HH:mm")`), with the letters `G` era, `C` century, `Y` year of era, `y` year (`yy` two digits), `x` and `w` ISO 8601's week year and week, `e` weekday number (Monday 1), `E` weekday name (`EEEE` in full), `D` day of year, `M` month (`MMM`, `MMMM` its name), `d` day, `a` AM/PM, `H` (0-23), `k` (1-24), `h` (1-12), `K` (0-11), `m`, `s`, `S` (fraction), `Z` (`+0100`), `ZZ` (`+01:00`), `ZZZ` (the zone's name), `z` (its abbreviation); a number has at least as many digits as its letter is repeated; text in single quotes, `''` a quote; another letter panics. `parseLocalDate`, `parseLocalTime`, `parseLocalDateTime(s, pattern, names := English, defaultYear := 2000)` and `parseDateTime(s, pattern, zone, find, ...)` read the same patterns into a `Result`: numbers of 1 to 9 digits, or exactly the letter's count when a number follows at once (`yyyyMMdd`); `yy` as 2000-2099; names ignoring case; a missing year is `defaultYear`, a missing month, day or time field 1 or 0; other fields given (a weekday) must fit the date; `z` can't be read (panics). `DateNames` holds the `months`, `shortMonths`, `weekdays`, `shortWeekdays`, `halfdays` and `eras` (`English` is the default). Written in Pasthon, without the system |
| `Clock` | the system's clock and time zones, for `Time`'s values: `now(): Instant`, `now(z): DateTime`, `monotonicMilliseconds()` and `monotonicNanoseconds()` (an `Integer` on the monotonic clock, which counts from a fixed point and is never set: for timing and time-outs), `zone(name): Result[Zone, String]` (an IANA name, read from the TZif file under `TZDIR` or `/usr/share/zoneinfo`), `systemZone()` (`TZ`: a name, a file, or a POSIX TZ rule; else `/etc/localtime`), `parseDateTime(s)` (`Time::parseDateTime` with `zone`), and `parseDateTime(s, pattern, zone)` (with a pattern, a zone name `ZZZ` read with `zone`). Written in Pasthon on libc's `clock_gettime` and `Files`. On Windows (#34) the zones come from the ICU Windows has had since Windows 10 1903 (`icu.dll`), which a program that reads a zone needs to start: the tz database's offsets and history as ICU has them (its main data: the history of zones the tz database merged into others, as Europe/Amsterdam into Europe/Brussels, is the other zone's), up to 2038 and then the zone's yearly rule, read from ICU's transitions where they follow one, else its transitions up to 2200; the abbreviations are ICU's English short names for a zone's present standard and daylight saving time (`EST`, `GMT`), and else the offset (`+01`, `+0530`), not tzdata's (`CET`); `systemZone()` is `TZ` (a name or a rule such as `PST8PDT`) or Windows' own zone under the IANA name ICU gives it |
| `Reflect` | reflection, phase 1 (#33): what `tools/Reflect` generates code for. A unit marks what is reflected in a procedure nothing calls, `reflection()`: `reflect[T]()` for a type (a generic one with any argument: `reflect[Page[String]]()`), `reflect(routine)` for a routine, and a format's tag routines for a field, which name the record's and the field's types and read the field in a lambda (`jsonKey[Order, Integer]((o) => o.maxZoom, "max_zoom")`), so the checker checks them. `pst run tools/Reflect.pst -- Orders.pst` writes `OrdersReflect.pst` beside it (`--check` only says whether it is out of date): per marked record, wrapper, enum and union, `decodeT[D: Decoder](d: D): Result[T, String]` and `encodeT[E: Encoder](e: E, x: T)` (a generic record's take its type arguments' codecs; a codec the unit declares itself is used instead), and `types()`, `routines()` and `invoke(name, args: List[ReflectValue])`. A missing field takes its default, `None` or `[]`, or is an error naming it; a `None` field is left out. The marked types' fields must be exported. `Decoder` and `Encoder` are the traits a format implements on its reader and writer, held as `ref`s; `decodeList`, `decodeOption`, `decodeMap` (text keys), `required`, `encodeList`, `encodeOption`, `encodeMap` cover System's types; `Tag`, `keyFor`, `hasTag` read a field's tags. The dynamic path: `ReflectValue = ReflectNone \| ReflectBoolean \| ReflectInteger \| ReflectReal \| ReflectString \| ReflectList \| ReflectRecord \| ReflectVariant`, one more format (`toValue(x, with: encodeT[ref ValueEncoder])`, `ofValue(v, with: decodeT[ref ValueDecoder])`), `field(v, name)`, `withField`, `toString`, and the descriptions `TypeInfo`, `FieldInfo`, `RoutineInfo`, `ParameterInfo`. Written in Pasthon |

### 14.1 Libraries

Units that ship with the compiler but aren't standard units: ones that may become
standard units one day, that are less generally useful, or that wrap a specific library
(a C library, mostly). They are ordinary Pasthon, without `external "pst"`, kept in
`lib/NAME/` in the repository and installed as `lib/` next to `units/`. `uses X` finds
`lib/*/X.pst` (or its platform file, §3.5) after the standard units and the user's own
directory, so a program's own `X.pst` hides a library's; a
library's `X.pst` with the name of a standard unit is never found, and one of its units
that uses `X` from its own directory is `E0114` (§3.5). A library can use the other units
in its directory, and those of the other libraries. As in the standard units, a file or
directory that a library's routine or record names is a `Path` (`Paths`), and an optional
one an `Option[Path] := None`; a name inside a file, such as an archive entry's, stays a
`String`.

| Library | Units |
|---|---|
| `json` | `Json`: `JsonValue = JsonNull \| JsonBoolean \| JsonNumber \| JsonString \| JsonArray \| JsonObject` (an object keeps its `Member`s in order; a number keeps its text), `parse(s): Result[JsonValue, String]` (RFC 8259, arrays and objects nested at most 512 deep; the error gives the byte offset), `toString(j)` (one line, no spaces), `quote(s)` (a JSON string literal), `number(x)` (a `JsonNumber` from a finite `Real`, written as `{x}` writes it, or from an `Integer`), and readers that never fail: `field(j, key)` (an `Option`, `None` if missing), `isNull`, `items` (empty if not an array); `is` reads a value (`if v is JsonString(s) then`), and `parseInteger` or `parseReal` the text of a number. Written in Pasthon. `JsonCodec`: JSON for the codecs of `Reflect`, read without a tree in between: `decode(text, with: decodeT[ref JsonCodec::Decoder], skipUnknown := false)` (a key the record hasn't is an error, or skipped with `skipUnknown`, as a web API's answers need; a top-level array is `with: (d) => decodeList(d, decodeT[ref JsonCodec::Decoder])`) and `encode(x, with: encodeT[ref JsonCodec::Encoder])` (one line); a record is an object, `None` is `null` or a missing field, an enum member its name, a union an object with its variant's name as the one key; `jsonKey[R, F](field, key)` gives a field another key; errors give the byte offset |
| `xml` | `Xml`: XML 1.0 with namespaces, UTF-8, written in Pasthon. A pull reader, `reader(text)` and `next(var r): Result[Event, String]`, with `Event = StartTag \| EndTag \| Text \| Comment \| Instruction \| Doctype \| EndOfDocument` (`<a/>` gives a start and an end; every `QName` has its `prefix`, `local` and resolved `uri`; text has its references replaced and line ends made `\n`; a CDATA section is an `Text` with `cdata`). A tree on it: `parse(s): Result[Document, String]` (a `Document`'s `root: Element` holds `children: List[Node]`, `Node = Element \| Text \| Comment \| Instruction`; elements nested at most 512 deep), read with `elements`, `children(e, local, uri := "*")`, `child`, `attribute(e, local, uri := "")` (an `Attribute`) and `textContent`. A writer: `toString(e or doc, indent := "")` (indenting only elements that hold no text) and a stream, `writer()`, `writeStart`, `writeAttribute`, `writeText`, `writeCData`, `writeComment`, `writeEnd`, `text`. Only the five predefined entities and character references are read: a DTD is kept as text, and an entity it declares is an error where it is used. Errors give line and column. `XmlCodec`: XML for the codecs of `Reflect`: `decode(text, with: decodeT[ref XmlCodec::Decoder], skipUnknown := false)` and `encode(x, with: encodeT[ref XmlCodec::Encoder])`; a record is an element named after its type or field, its fields child elements, or attributes by `xmlAttribute[R, F](field)`, a list field its element repeated, a missing `Option` field `None`; `xmlName[R, F](field, name)` renames |
| `curl` | `Curl`: HTTP and HTTPS on libcurl (`libcurl.so.4`, 7.87 or later). `startTransfers(agent, maxBytes, maxHostConnections, maxTotalConnections, multiplex, cookies)` gives a `ref Transfers`, whose requests run alongside the program on libcurl's multi interface. A `Request` holds libcurl's options for one request, as fields named after them and with libcurl's defaults (`method`, `url`, `httpHeader`, `followLocation`, `timeoutMs`, `userName`, `caInfo`, `proxy`, `resolve`, ...; `AuthBasic`, `TlsV12` and the like for the numeric ones); `send(net, r)` starts it and gives its id, and `get(net, url)` downloads, following redirects with timeouts. The body to send comes from `postFields`, a file (`uploadFile`; every file of a `Request`, such as `outputFile`, `cookieJar` or `caInfo`, is an `Option[Path]`), a form (`mimePost: List[MimePart]`) or the program (`uploadPieces`, then `feed(net, id, bytes, last)`, a `Result[Done, String]`); the one that comes back is kept in memory, written to `outputFile`, or taken as it arrives (`outputPieces`, then `take(net, id)`, or `take(net, id, var into)` to write it to an `OutStream` of `Streams`). `poll(net)` moves the requests along without waiting and gives the `Response`s that finished: `id`, curl's `code` and `error` (0 and "" when it worked), `status`, `headers: List[Header]` (`header(r, name)` finds one, ignoring case), `body` (`text(r)`, `saveTo(r, path)`), and what curl knows of the transfer, named after its `CURLINFO_*` items (`effectiveUrl`, `redirectCount`, `primaryIp`, `totalTime` in microseconds, `sizeDownload`, `httpVersion`, `certInfo`, ...). `source(net)` for `Sources::wait`, `cancel` and `pause` (`Result[Done, String]`, an `Err` for a request that isn't running), `progress`, `activeCount`; with `cookies`, one cookie engine for the requests of a net (`cookieList`, `setCookieList`, a `Result[Done, String]`). A `ws://` or `wss://` URL opens a WebSocket: `wsSend(net, id, data, flags)` (or `text`) queues a message (`Result[Done, String]`), `wsReceive(net, id)` gives the `WsMessage`s that came (`data`, `flags`: `WsText`, `WsBinary`, `WsClose`, `WsPing`, `WsPong`), and `poll` gives its `Response` when it ends. `fetch(r)` sends one request and waits for it. An option the installed libcurl lacks ends its request with curl's code; `features()` says what it has. `Transfers` is a resource record (§11.1); the C declarations are the unit's own |
| `zlib` | `Zlib`: deflate compression (RFC 1951), written in Pasthon, with no C library, so on every target: `compress(data, level, format)` (`level := 6`, from 0, stored, to 9) and `decompress(data, format, maxSize)` (`Format` `Zlib`, `Gzip`, `Raw`, or `Detect` for reading either of the first two; `maxSize: Option[Integer] := None` turns a "zip bomb" into an `Err`), in parts with a `Deflater` or `Inflater` (`update`, `finish`), gzip files (`readGzip`, `writeGzip`, or `openGzip`/`read` and `createGzip`/`write`/`close`), and as streams of `Streams`: `deflating(target, level, format)` gives a `Deflating[O]`, an `OutStream` that compresses what is written to it into the `OutStream` `target` (`finish(var d)` ends the compressed data; the target is `d.target`), and `inflating(source, format, maxSize)` an `Inflating[I]`, an `InStream` that gives what it reads from `source` decompressed (a piece of the source decompresses whole, so memory stays at what 64 KB decompress to); the checksums of whole data are in `Hashes`. A `GzWriter` is a resource record (§11.1) that ends and closes its file when dropped unclosed. Inflating decodes with tables, deflating finds matches with hash chains (RFC 1951 §4), lazily from level 4, and writes each block stored, with the fixed codes or with its own, whichever is smallest. Measured on 50 MB (#206): 3 to 3.5 times the time of libz's inflate and deflate |
| `pcre2` | `Pcre2`: regular expressions on PCRE2 (`libpcre2-8.so.0`), always UTF-8, JIT where available: `compile(pattern, flags)` gives `Result[ref Regex, String]` (the message and byte offset), `matches` (the whole text), `find(re, text, start)`, `findAll`, a `Match` with groups by number or name (`group`, `groupText`) as byte ranges and text, `replace`/`replaceAll` with a `replacement` of `$1`, `${name}` and `$$`, `split`, `escape`. `Regex` is an unchangeable resource record (§11.1), so a constant may hold one |
| `display` | `Display`: tables, progress bars and log lines on a terminal, in Pasthon on `Terminal`, widths from `Unicode`'s `displayWidth`. A `Table` (`table(title, borders)`, `addColumn(t, header, align, overflow)`, `addRow(t, cells)`) gives its lines with `toText(t, width)` (`width: Option[Integer] := None`, `None` as wide as it needs): the title centred, columns `Align.Left` or `Right` as wide as their widest cell, the wide ones sharing what `width` leaves and their cells wrapped (`Overflow.Wrap`) or cut with `…` (`Cut`), `Borders` `Box`, `Rounded`, `Ascii` or `Spaces` (none); `wrap(s, width)` and `cut(s, width)` by columns. `progress(stream, perSecond)` gives a `ref Progress` that owns the bottom lines of a terminal: `addTask(p, description, total, bytes)` (`total: Option[Integer] := None`, `None` unknown) gives an id, `advance(p, id, amount)`, `setTotal`, `setDescription`, `removeTask(p, id, keep)`; each bar line has the description, the bar, the count (`12.4/80.0 MB`, decimal units), the rate and the time left (from a rate averaged with weights decaying by time, 0.1 after 15 s), redrawn at most `perSecond` times a second (`refresh`, and `source(p)` for `Sources::wait`, draw a change the throttle held back); `render(p, now)` gives the bar lines as text. `log(p, level, message)` (`Level` `Debug`, `Info`, `Warning`, `Error`; `logLine(time, level, message, color)` is the layout), `printLine` and `printTable` write above the bars: clear them, write, draw them again, in one write. When the stream isn't a terminal (or `TERM` is `dumb`): no bars or cursor movement, only the lines; colours only when `colorEnabled`. `formatBytes`, `formatCount`, `formatRate`, `formatDuration` (`m:ss`, `h:mm:ss`). `Progress` is a resource record (§11.1) that clears its bars and shows the cursor again |
| `prompts` | `Prompts`: questions in a terminal, written in Pasthon on `Terminal` and `Unicode`: `ask(question, default, check): Option[String]` (a line edited as readline edits one, by grapheme cluster; `check: function(String): Result[Done, String]` refuses an answer with why), `askSecret(question, check)` (not shown), `choose(question, options, disabled): Option[Integer]` (arrows and Enter, typing filters; `disabled: Map[Integer, String]` maps an option that can't be chosen to why, shown dim on its line), `chooseSeveral(question, options, ticked, disabled): Option[List[Integer]]` (Space ticks, a filter, a long list scrolls; `ticked` the indexes ticked at the start, a disabled option keeps its tick), `confirm(question, default: Option[Boolean]): Option[Boolean]`. `None` on Ctrl-C, Escape, or the end of the input; the terminal is put back on every way out. Drawn on standard error; off a terminal each reads a line, so a script can answer (an option's text or number, several separated by commas, an empty line keeping those ticked at the start and `none` unticking them, a disabled option refused with its reason; `y`/`n`). Step by step, to wait on other things too: `asking`, `askingSecret`, `choosing`, `choosingSeveral`, `confirming` give a `ref Prompt`, with `source(p)` for `wait`, `step(p)` (takes the keys that came, redraws), `finished(p)`, and `answer`, `choice`, `choices`, `confirmed` |
| `qrcode` | `QrCode`: QR codes by ISO/IEC 18004, written in Pasthon, with no C library, so on every target: `encode(text, level)` and `encode(bytes, level)` (`Level` `L`, `M`, `Q`, `H`) give `Result[Code, String]`, the smallest version (1 to 40) that holds the data; a text's UTF-8 is split into numeric, alphanumeric and byte segments, whichever take the fewest bits, and bytes are one byte segment (no Kanji mode, ECI or Micro QR). The mask is the one of the 8 with the fewest penalty points, the dark share taken unrounded. A `Code` has its `version`, `width` and `modules[y][x]` (`true` is dark). An `Err` for no data or data too large for any version. `toText(code, invert := false)` draws it for a terminal in Unicode half blocks, two module rows per line, with the quiet zone of 4 modules; the characters are the light modules (for light text on a dark background), or with `invert` the dark ones. Nothing reads QR codes |
| `libarchive` | `LibArchive`: archives on libarchive (`libarchive.so.13`). Reading zip, tar (plain, gzip, bzip2, xz), 7z and more from a file or memory (`openArchive`, `openArchiveBytes`, then `try for e in entries(r) do` or `nextEntry`, or `readArchive`), each `ArchiveEntry` with `path`, `kind`, `size`, `mtime`, `mode`, `link` and `data`, with an optional largest entry size (`maxSize: Option[Integer] := None`). Writing zip, tar, tar.gz/bz2/xz and 7z to a file or memory (`createArchive`, `createArchiveBytes`, `addFile`, `addDirectory`, `addSymlink`, `close`, `bytes`, or `writeArchive`/`archiveBytes` from a `Map[String, List[Byte]]`). `Reader` and `Writer` are resource records (§11.1) |
| `sqlite` | `Sqlite`: embedded SQL databases on SQLite (`libsqlite3.so.0`; on Windows `winsqlite3.dll`, Windows 10's own): `openDatabase(path, mode)` (a file; `OpenMode` `ReadOnly`, `ReadWrite`, `Create`; a file named `:memory:` is written `./:memory:`, as SQLite takes that name alone for a database in memory) and `openMemoryDatabase()` (a new one in memory, gone when it is closed) give `Result[ref Database, String]`, whose `path` is the file (`None` in memory); `executeScript(db, script)` runs several statements without parameters (a schema, `PRAGMA`s), `execute(db, sql, parameters)` one statement and gives the rows it changed, `query` its rows and `queryRow` the first; parameters are bound to the `?`s in order as `SqlValue` = `SqlNull \| SqlInteger \| SqlReal \| SqlText \| SqlBlob`, never pasted into the SQL. `prepare(db, sql)` keeps a `Statement` to run again (`execute`, `query`, or `bind` then `step`). A `Row` has its `columns` and `values`, read with `row[i]` or `row["name"]` and `is` (`if row["name"] is SqlText(name) then`), `isNull`. `begin(db, mode)` gives a `Transaction` (`Deferred`, `Immediate`, `Exclusive`) that `commit` or `rollback` ends, rolled back if it goes uncommitted; `inTransaction`, `lastInsertRowid`, `changes`. Errors are SQLite's message. `Database`, `Statement` and `Transaction` are resource records (§11.1) |
| `csv` | `Csv`: RFC 4180 with a chosen separator and quote: a pull reader, `reader(text, separator, quote)`, for `try for fields in reader(text) do` or `next(var r): Result[Option[List[String]], String]`, and `parse` for all records (CRLF, LF or CR line ends; empty lines skipped; errors give line and column); a writer that quotes only where needed: `formatField`, `formatRecord`, `toString(records, separator, quote, lineEnd := "\r\n")`. Written in Pasthon |
| `toml` | `Toml`: TOML 1.0 into `TomlValue = TomlString \| TomlInteger \| TomlFloat \| TomlBoolean \| TomlDateTime \| TomlLocalDateTime \| TomlLocalDate \| TomlLocalTime \| TomlArray \| TomlTable` (a table keeps its `Member`s in order; dates and times are `Time`'s values), `parse(s): Result[TomlValue, String]` (duplicate keys and redefined tables are errors; nesting at most 512 deep; errors give line and column), readers that never fail: `field`, `lookup(t, "a.b")`, `items`, `members`, `keys` (`is` reads a value: `if v is TomlString(s) then`); a writer, `toString(t)`, `toInlineString`, `quote`. Written in Pasthon on `Time` |
| `ecmascript` | `EcmaScriptNumbers`: ECMAScript's (JavaScript's) own rules for numbers, after ECMA-262, for programs ported from JavaScript that must give the same answers: `parseFloat(s)` (the decimal number that starts `s`, after white space; `NaN` if none), `parseInt(s, radix := 0)` (the integer that starts `s`; radix 0 is 10, or 16 after `0x`), `number(s)` (`Number(s)`: the whole text, white space around it allowed, `""` is 0, `0x`/`0o`/`0b`; else `NaN`), `numberToString(x)` (Number::toString: `1`, `2.5`, `1e+21`, `1.5e-7`) and `toFixed(x, digits)` (rounds the value the `Real` holds: `toFixed(2.675, digits: 2)` is `2.67`, where `{2.675:0:2}` is `2.68`), `mathRound(x)` (`Math.round`: a half toward +∞, `mathRound(-2.5)` is -2). `EcmaScriptStrings`: `stringReplace(s, target, replacement)` (`String.prototype.replace` with a string target: the first occurrence, with `$$`, `$&`, `` $` `` and `$'`), `encodeUriComponent` and `encodeUri`, `compareCodeUnits(a, b)` (UTF-16 order, as JavaScript's default sort). Written in Pasthon |
| `gexiv2` | `Gexiv2`: what a photo says about itself, on gexiv2 over Exiv2 (`libgexiv2.so.2`), from JPEG, PNG, HEIC, TIFF, WebP and raw formats: `openPhoto(path)` and `openPhotoBytes(bytes)` (`Result[ref Photo, String]`), `tag(p, key)` for any Exif, IPTC or XMP tag by its Exiv2 key, and `latitude`, `longitude` (signed decimal degrees), `takenAt` (`LocalDateTime`, the camera's clock), `direction` (degrees from north) and `orientation` (Exif's 1 to 8), each `None` when the photo hasn't it |
| `gumbo` | `Gumbo`: HTML read by gumbo (`libgumbo.so.2`) as the HTML Standard reads it, errors included: `parse(html)` gives `Node`s (`Element(tag, attributes, children)`, `Text`), tags and attribute names in lower case, "" for a tag gumbo doesn't know. `toPango(html)` or `toPango(nodes)` gives Pango markup that is safe to show in `Gtk::markupLabel`: text escaped, links to http, https and mailto, bold, italics, code, struck and underlined text, line breaks, paragraphs, headings and lists kept; scripts, styles, forms and attributes dropped, other elements by their text. |
| `libxml2` | `LibXml2`: XML and HTML that break the rules, read by libxml2 (`libxml2.so.2`) as Beautiful Soup reads them through lxml, into `Xml`'s `Document` (so code reads both alike): `readXml(text)` in libxml2's recover mode, which reads on after an error, and `readHtml(text)` with its HTML parser (implied `html`, `head` and `body`, unclosed elements, attributes without quotes, HTML's entities; names in lower case; script and style as text; a text without elements an empty `html`). Each gives a `Soup`: the `document` and the `issues` libxml2 reported (`Issue`: `line`, `column`, `severity` `Warning`, `Error` or `Fatal`, `message`; `describe(i)`). A control character XML doesn't allow is left out first, and reported; entities a DTD declares are expanded up to ten times the text's size, external ones not read. `readXml` is an `Err` only without a root element. `findAll(e or doc, local, where)` and `findFirst` find elements at any depth by name ("" any) and attribute values; `Xml`'s `textContent` gives their text. Unlike `Gumbo`, which reads HTML as the HTML Standard and browsers do into a tree of its own, this reads as libxml2 does, XML too, and reports what was wrong. libxml2's tree is freed as soon as it is read |
| `icu` | `Icu`: how a locale (a BCP 47 tag) writes numbers, dates and times, by ICU 74 (`libicui18n.so.74`) and its CLDR data, after JavaScript's `Intl`: `formatNumber(locale, x, minFractionDigits, maxFractionDigits, grouping, maxSignificantDigits)`, `formatInteger`, `parseNumber(locale, text): Result[Real, String]`; `pluralCategory(locale, x)` (`zero` … `other`); `formatDate(locale, instant, zone, skeleton)` and `formatDate(locale, date, skeleton)` with the fields of a TR 35 skeleton (`yMMMd`, `EEEE`) in the locale's order; `formatRelative(locale, value, timeUnit, numeric, style)` (`3 days ago`, `yesterday`); `languageName(locale, code)`; `locale(tag)`, a tag's parts canonical by TR 35 as `Intl.Locale` has them (`Locale`: `language`, `script`, `region`, `variants`, `baseName`; CLDR's aliases replaced, `cnr` is `sr-ME`), `None` for what isn't a tag; `maximize(locale)` and `maximize(l: Locale)` (likely subtags: `sr` is `sr-Cyrl-RS`). |
| `snippets` | `Snippets`: snippet tests, each a text file holding its input and the output expected from it: an optional description between `>>>` and `<<<` lines, the input (parts separated by `===` lines), a `^^^` line, the expectations (separated by `~~~` lines) and a closing `vvv` line, the markers changeable in a `SnippetFormat`. `runSnippets(directory, run, filter := "", extension := ".txt")` runs each file below the directory through `run(name, input): Result[String, String]` and prints `N passed, M failed` (a `Tally`), with the lines around the first difference of each failure; a file without expectations, or every file with REGENERATE_EXPECTATIONS set, gets the actual output written into it and fails once, for review. `parseSnippet`, `toString`, `inputParts`, `joinExpectations`, `endLine`, `snippetFiles`, `runSnippetFile` and `printDifference` are the steps. After the Java library snippets-test-junit5. Written in Pasthon |
| `md4c` | `Md4c`: Markdown as a tree, read by md4c (`libmd4c.so.0`, CommonMark 0.30): `parse(text, flavor := Flavor.CommonMark)` gives the `Block`s (`Paragraph`, `Heading`, `CodeBlock`, `HtmlBlock`, `BlockQuote`, `ListBlock` of `ListItem`s, `ThematicBreak`, `Table`) of `Inline`s (`Text`, `CodeSpan`, `Emphasis`, `Strong`, `Strikethrough`, `Link`, `Image`, `Html`, `HardBreak`, `SoftBreak`); `Flavor.GitHub` adds tables, strikethrough, task lists and links without `<>`. Entities are decoded by HTML's list of them (`HtmlEntities`, written by tools/HtmlEntities.pst from WHATWG's), `decodeEntity`. `toPango(blocks)` gives Pango markup for `Gtk::markupLabel`, with links clickable; `toPlainText(inlines)`. |
| `cairo` | `Cairo`: drawing into an image in memory, on cairo (`libcairo.so.2`): a `Surface` from `surface(width, height, scale)` or `sprite`, colors as `$RRGGBB` integers, paths (`moveTo`, `lineTo`, `curveTo`, `rectangle`, `circle`, `roundedRect`), `stroke`, `fill`, `clip`, line and dash settings, `translate`, `scale`, `rotate`, text (`setFont`, `textWidth`, `fontExtents` (`ascent`, `descent`, `height`), `drawText`, `drawHaloText`; `textPath` adds the letters' outlines to the path, and `textAlongPath(s, xs, ys, text, startOffset, dy)` along a line, as SVG's `<textPath>`, leaving out letters whose middle is off the line), `Image`s (`image`, `drawImage`, `drawImagePart`, `drawSurface`), `paint` (the whole surface), `writePng` (`Result`), `pixel(s, x, y)` to read a color back, and hit tests on the current path: `inFill(s, x, y)` (by the fill rule; a point on the path counts as inside), `inStroke(s, x, y)` (at the current line width, caps, joins and dashes), `fillExtents` and `strokeExtents` (an `Extents`: `left`, `top`, `right`, `bottom`). `Surface` and `Image` are resource records (§11.1), held as `ref Surface` and `ref Image`. For units that hand cairo to C, such as `Gtk`, unsafe: `retainHandle`/`releaseHandle` (a surface's own reference, for C to keep), `paintHandle(cr, handle)` and `fillFrom(image, setSource)`. SVG drawings (`loadDrawing`, `drawDrawing(s, d, x, y, w, h, rgb: Option[Integer] := None, alpha)`) through `Rsvg`, librsvg's C functions (`librsvg-2.so.2`) |
| `glib` | GLib's C functions for the libraries on it (`Gtk`, `Cairo`, `GeoClue`, `LibSecret`), raw: `Glib` (`libglib-2.0.so.0`, with `errorMessage` to read and free a `GError`), `GObject` and `Gio`. `Collation`, on GLib: `collate(a, b)` compares texts as the locale sorts them and `natural` with runs of digits by value (both an `Order`), `useLocale` takes the collation from the environment |
| `gtk3` | `Gtk`: a user interface on GTK 3 (`libgtk-3.so.0`, with `GdkPixbuf` and `Gdk` for its other libraries, and `glib`'s units), using `Cairo`: `ui` (`Result`), `window`, containers (`column`, `row`, `scroller(ui, width, height: Option[Integer] := None, fixedWidth)`, `put`; a `board` holds each widget at a place and size of its own, `place(ui, board, child, bounds)` and `setBounds(ui, widget, bounds)` with a `Bounds`, and they stay there when the window grows), widgets named by number (`button`, `toggle`, `label`, `entry`, `checkBox`, `combo`, `choice`, `listBox`, `textArea`, `canvas`, ...), their texts and states, `present(ui, widget, surface)` to show a `Surface`, `poll(ui)` for the `Event`s (it never waits) and `source(ui)` for `Sources::wait` (GLib's main context: the display, its timers and idle work), dialogs, images (`decodeImage(bytes)`, `loadImage(path)`), a `split` of two widgets with a handle between them (`position`, `setPosition`; dragging it gives `Change` with the position as `index`, a double click on it `DoubleClick`), keys typed in an entry as its `Key` events (`entryKeys`) and keys kept out of it (`blockKeys(ui, widget, keys)`, `AllKeys`), a key event's `keycode`, `baseKey` (the key on the first layout), `meta` and `super`, `Opened` and `Closed` of a drop-down's list (`isOpen`) and `Closed` of a menu, `Cancel` for Escape in a `combo` (in its entry, or in its open list after its `Closed`, as in a `choice`'s) or a `completingEntry`, an `overlay(ui, window)` canvas over the whole window that takes the input but in its hole (`setHole(ui, overlay, hole: Option[Bounds])`), `bounds(ui, widget, window)` (where a widget is in a window, a menu too, as `Bounds`), `scrollIntoView`, `dialogWindow(ui, parent, title, width, height)` (modal, Escape giving its `Quit`), `radios(ui, options, selected, vertical := true)` (choosing gives `Commit` with its `index`; `selected`, `setSelected` for them and a `choice`), `iconToggle(ui, icon, tooltip)`, `isActive`, `setMixed` (a toggle or check box neither on nor off), `setBackground(ui, widget, color: Option[Integer])`, `setTint(ui, widget, color: Option[Integer])` (a translucent $RRGGBBAA laid over the theme's background), `calendar(ui, date)` (`Change` when the user picks a day, also one of the month before or after, `Browse` when the user only moves to another month or year, `Commit` on a double click; `calendarDate`, `setCalendarDate`), `animation(ui, path)` (a GIF moving), `FileFilter`s in `openDialog` and `saveDialog` (an `Option[Path]`, `None` if the user cancels), `Highlight` events of a `choice`'s open list, `rowPointer(ui, column)` (pointer events of a column with the row under the pointer as `index`, for dragging rows; `simulatePointer`), `scrollEvents(ui, scroller, block := false)` (`Scroll` events of a scroller, and with `block` the wheel doesn't move it), `setMaxLength(ui, widget, count)` (the most characters an entry or text area takes), `textArea(ui, text, placeholder := "")` (the placeholder shown dim while the area is empty and doesn't have the focus; `setPlaceholder` changes it, as an entry's), `hasSelectedText(ui, window)` (the focus is an entry, text area or selectable label with a selection), a `completingEntry` whose list of suggestions the program fills (`setSuggestions(ui, widget, options, complete := true)`, inline completion of what was typed, arrow keys and the pointer giving `Highlight` events, Enter, Tab or a click choosing one as a `Commit` with its `index`, Escape closing it and giving a `Cancel`; `highlighted`, `suggestionsOpen`), labels of Pango markup with links (`markupLabel(ui, markup, openLinks := true)`, `setMarkup`, `markupEscape`; markup GTK can't read shows as plain text; with `openLinks` false a link is a `Link` event with its address in `text`), `snapshot` of an offscreen window, `destroy(ui, widget)` (a window or any other widget, with the widgets in it and in its popovers; as after `clear(ui, container)` their numbers are gone: a call with one panics, and their events `poll` hasn't given are dropped; a window's close button gives only a `Quit`), and `simulate...` routines for tests. Touch: an `Event`'s `pointerType` (`Mouse`, `Touch`, `Pen`) and `pointerId` (1 the mouse, 2 a pen, from 3 on one per touch while it lasts, as the DOM's); a canvas gives each touch as `MouseDown`, `MouseMove`, `MouseUp` or `MouseCancel` of its own `pointerId` (not GTK's emulated mouse events), and its `LongPress` and `Pinch` gestures as well; `acceptFileDrops` gives `FileDrop` events with the paths in `files` (`List[Path]`); `colorButton`, `badgeLabel` and list rows' `badges` (colours `$RRGGBB`) and `tooltip`, `themeIcon`, `copyText`, `setOpacity`, `setRightToLeft`, `setHovered` (GTK's PRELIGHT state), `setTitle` of a window, `spinner` and `setSpinning`, `iconLink(ui, icon, uri, tooltip)` (a link shown as a theme icon), `imageLink(ui, path, size, uri, tooltip)` (as the picture in a file; empty if it can't be read). Keys: a canvas with the focus gives `Key` and `KeyUp`; `windowKeys(ui, window)` makes the window give them too for the keys its focus widget leaves alone, none while a text field has the focus; `dropFocus(ui, window)`. It holds no C memory of its own: callbacks find their hook through `C::handle`. |
| `geos` | `Geos`: polygon operations on GEOS (`libgeos_c.so.1`): `union` of a geometry's parts, `difference(a, b)` and the planar `area`, each on WKT text (`Result`, with invalid input made valid first), and `toWkt(polygons)` and `parseWkt(text)` (`Result`) between WKT and `Polygon`s, rings of `Coordinate`s. Each call has a GEOS context of its own |
| `oauth2` | `OAuth2`: OAuth 2.0 access tokens for desktop programs and services, written in Pasthon on `Curl`, `Net`, `Hashes` and `Random`. It makes the requests' forms and reads the answers, and the program sends them (`post(net, endpoint, form)`), so it keeps waiting on all its sources. Signing in from a desktop program (RFC 8252): `pkce()` (RFC 7636, S256), `authorizeUrl`, a `listenLoopback(port)` listener for the redirect (`redirectUri`, `source`, `poll(lb, state): Result[Option[String], String]` answering the browser and checking the state: the code, the server's error, or `None` while neither came), `codeForm`. The device flow (RFC 8628): `deviceForm`, `parseDeviceCode`, `deviceTokenForm`, `parseDevicePoll` (`Pending`, `SlowDown`, `Granted`). Client credentials: `clientCredentialsForm`. A `Token` from `parseToken(body, now)` (access and refresh token, type, scope, `expiresAt`), `authorization(t)` for the header, `needsRefresh(t, now)` (within a minute) and `refreshForm`; `toString` leaves its secrets out. Discovery (RFC 8414): `discoveryUrl(issuer)`, `parseProvider(body, issuer)` (endpoints, the issuer checked) |
| `pasthonsource` | `PasthonSource`: for programs that write Pasthon source, such as `tools/Reflect`, `tools/UnicodeTables` and `tools/HtmlEntities`, which are written on it. `literal(s)` writes a string literal with every escape of §2.7 (control characters and U+2028, U+2029 as `\u{...}`); `wrap(entries, indent, width)` gives entries as lines wrapped to a width, `textBlock(entries, indent, width)` as a text block (§2.8), and `docComment(text, indent, width)` a comment in braces, its paragraphs wrapped; `generatedHeader(unitName, tool, sources, doc)` starts a generated unit with `generated` (§5.3), `unit` and a doc comment naming the tool and its sources. Names: `isKeyword` (§2.6), `isIdentifier` (§2.5), `lowerCamel` and `upperCamel` (`max_zoom` as `maxZoom`); source text: `parseTypeName` (a `TypeName` and its `args`, back with `toString`) and `commaSeparated`. The compiler runs as a process, `compilerPath()` (`$PST`, else `pst` on the `PATH`) or a tool's `--pst PATH` (`generatorOptions(args)`, with `--check`): `writeSource(file, text, compiler, check)` formats the text through `pst fmt` (a first line `generated` kept out of its way) and writes the file where it differs, or with `check` only says whether it does (`Result[Boolean, String]`); `readDeclarations(file, compiler)` reads what `pst index` (§15.5) says the file declares into `UnitDeclarations`: `TypeDeclaration`s (`TypeKind`, type parameters, `FieldDeclaration`s with type, doc and default, enum members and their `MemberDeclaration`s with doc, directives and, of an enum with fields, each field's value, union variants) and `RoutineDeclaration`s (`ParameterDeclaration`s, result), each with its doc, `DirectiveUse`s, line and whether it is exported (a routine also whether it is unsafe, an operator or external, a parameter `var` or `const`, a record `const`), all read from the index's fields, not from the source. Written in Pasthon |
| `libsecret` | `LibSecret`: passwords and tokens in the desktop's keyring through libsecret (`libsecret-1.so.0`): `store`, `lookup` and `clear`, each by a schema name and one attribute; without a keyring `store` and `clear` fail and `lookup` finds nothing |

A library that wraps a C library is named after it, its directory and its units (`Pcre2`, `LibXml2`); one written in Pasthon after what it does (`QrCode`, `Csv`). A program that uses one needs that C
library installed: it becomes a `DT_NEEDED` entry of the executable (§10.1).

---

## 15. Toolchain

| Command | Purpose |
|---|---|
| `pst build Main.pst [-o out] [--target T]` | compile a debug build, an ELF executable (a PE one for Windows), for working on the program (§15.2); without `-o` it is named after the file, `Main` (`Main.exe` for Windows) |
| `pst release Main.pst [-o out] [--target T] [--profile]` | compile a release build, the one to hand out and to measure (§15.2) |
| `pst run Main.pst [-- args]` | make a debug build in a temp dir and run it |
| `pst test PATH [-r] [--filter text] [--timeout seconds] [--release]` | run `test` blocks (§13) |
| `pst check PATH [-r] [--target T] [--json]` | type-check only, emit diagnostics |
| `pst fmt PATH [-r] [--check]` | canonical formatter (§15.3) |
| `pst lsp [--root DIR]` | language server over stdio, for human editors (§15.4) |
| `pst mcp [--root DIR]` | MCP server over stdio, for AI agents (§15.7) |
| `pst query <request> [-r] --json` | one-shot semantic queries for scripts and AI agents (§15.5) |
| `pst index [path] [-r] --json` | dump the whole project's symbol index (§15.5) |
| `pst tokens FILE` / `pst ast FILE` | debugging dumps of the lexer and parser |
| `pst --help` / `pst --version` | the usage, or the version, on standard output |

`compiler/Pst.pst` is the tool, written in Pasthon. It has `check`, `build`, `release`, `run`, `test`,
`fmt`, `lsp`, `mcp`, `query`, `index`, `tokens` and `ast` so far, and finds the standard units in `units` next to its executable (without them it stops with a message saying so).
`--target T` (`linux`, `windows` or `macos`; by default the host's) chooses the platform
files of the units (§3.5). A unit's users can be in other directories (`uses X from`,
§3.5), so the commands that take a directory work on its `.pst` files, and with `-r` on
those of its subdirectories too, apart from directories whose names start with `.`.
`pst check` checks each file on its own, as `pst check FILE` would, and shows a
diagnostic in a unit that several of them use once; in a directory, with `--target`, it
leaves out the platform files of other targets. It exits with status 1 if there are
errors. `tokens` and `ast` print their own text format, one token or node per line, then
the diagnostics; they exit with status 1 if there are errors. A command line that
`pst` doesn't take prints the usage and an error, with status 2; `pst --help` prints the
usage alone, with status 0. `pst --version` prints the text of the file `version` next
to the executable, which `scripts/bootstrap.sh` writes: a release's tag, or what `git
describe` says of the checkout it was built from.

Every build has a symbol table naming its routines (not loaded; for debuggers and
profilers), and every routine of the program keeps an rbp frame, the outermost one ending
in a return address of 0. `pst release --profile` is for profilers that walk those frames
(`perf record -g`): it gives each routine of the runtime and each call into C a frame of
its own, so that their time is put on the routines that called them. It costs a little
speed (about a tenth more instructions in a program that mostly allocates) and changes
nothing else. Only a release build takes it: a debug build also spends time on its checks
and on keeping freed blocks away from reuse (`rt_quarantine`), which would mislead a
profile. `perf record -g ./prog` then `perf report` show where the time goes and who
called; valgrind's `callgrind` counts instructions exactly, slower.

`scripts/bootstrap.sh` builds the tool into `build/pst` (with `build/units`). The seed is
`$PST_SEED` if set, else the latest GitHub release. The seed builds stage 1 (a debug
build), stage 1 builds stage 2 and stage 2 builds stage 3, both with `pst release`, so
the compiler is a release build; stages 2 and 3 must be identical (stage 1 differs when
the code generation changed since the seed). A tag `v*` makes the release workflow publish
`pst-linux-x86_64.tar.gz` (`pst`, `version`, `units/`, `lib/` and `docs/`) and
`pst-windows-x86_64.zip` (the same with `pst.exe`), the version being the tag. The compiler may only use the features
that the latest release compiles. `scripts/build-commit.sh COMMIT DIR` builds an older
commit's compiler into `DIR/pst`, with that commit's units, to compare with it.

`build/pst run tests/Run.pst` runs the cases in `tests/cases`: shell command lines whose
transcript (exit status, standard output and standard error) must match the case's
`expected.out`; `-- --update` writes the transcripts instead.
The standard units and the compiler's units have `test` blocks (§13), which the case
`unit-tests` runs with `pst test`.
The code in `std/`, `compiler/`, `lib/`, `examples/` and `tests/Run.pst` is formatted with `pst fmt`;
the case `fmt.repo` checks it.

### 15.1 Diagnostics
Human format: `Main.pst:12:5: error E0502: result of 'restock' is ignored`.

JSON format (`--json`, one object per line):
```json
{
  "file": "Main.pst",
  "line": 12, "col": 5, "endLine": 12, "endCol": 24,
  "severity": "error",
  "code": "E0502",
  "message": "result of 'restock' is ignored",
  "fixes": [
    {"description": "discard the result",
     "edits": [{"line": 12, "col": 5, "endLine": 12, "endCol": 5, "text": "_ := "}]}
  ]
}
```
Error codes are stable forever, and each has one meaning: a mistake of another kind gets
a code of its own. Each has a doc page (`pst query explain E0502`).

Errors that would only follow from an earlier one are left out: in a file with syntax
errors, unknown names (E0100), unused names (E0206) and missing returns (E0501), as the
parser may have dropped the declaration, use or `return`; a missing return in a routine
whose body has other errors; and anything about the result of a function whose result
type is missing.

**Positions** in all `pst` JSON output: `line` and `col` are 1-based, and `col` counts
Unicode code points. Ranges are half-open (`endCol` is one past the last character).
Paths are relative to the project root. The language server converts to whatever
encoding the client negotiates (§15.4).

### 15.2 Compilation model
1. **Lex + parse** every file into an AST. Indentation becomes tokens.
2. **Declaration pass**: collect all top-level names per unit (this is why `forward` isn't needed).
3. **Check pass**: type-check each function and instantiate generics on demand. Produces a
   typed AST and the **symbol index** (§15.6). This is where the front end ends, and
   `check`, `lsp`, `query`, `index` stop here.
4. **Emit pass**: walk the typed AST and emit x86-64 machine code directly with a simple
   stack-based expression scheme, making simple local improvements as it goes. In a
   release build, a loop over an iterator (§4.14) takes each item straight from `next`,
   with no `Option` and, if it only uses the item's fields, no record in memory. Release
   builds are to run optimization passes on a lowered form of the program before this
   pass (§1, item 12); that form isn't built yet, so for now neither build has any.
5. **Link**: the compiler writes the ELF itself (`PT_INTERP` = `/lib64/ld-linux-x86-64.so.2`,
   dynamic section, a GOT for external symbols, writable words for the runtime after it, the
   runtime emitted along with the program).

There are two builds, after Visual Studio's Debug and Release configurations:

- A **debug build**, made by `pst build`, `pst run` and `pst test`, is the one to work on a
  program with. It panics on overflow (`P0002`), on `inc` past an enum's last member
  (`P0003`) and on a broken contract (`P0010`), reports leaks at the end (§11) and keeps freed blocks from reuse to catch a use after free (`P0014`). `pst build`
  ends by saying that it made a debug build and that `pst release` makes the one to hand
  out.
- A **release build**, made by `pst release` (and `pst test --release` for its tests), is
  the one to hand out and to measure. It drops those checks, the leak report and the
  quarantine. Bounds (`P0001`), `assert`, division by zero (`P0004`), null pointers
  (`P0007`) and the other panics stay, so it has no undefined behaviour outside `unsafe`
  either (§1).

A program that is handed out, the compiler's own releases included, is a release build,
and so is one that is benchmarked. CI runs the unit tests and the examples in both.

### 15.3 Formatter rules
`pst fmt PATH` formats a file, or the `.pst` files of a directory (with `-r`, of its
subdirectories too), in place, and prints the path of each file it changed. With `--check` it writes nothing and
exits with status 1 if a file would change. A file with lexer errors is left alone: its
diagnostics go to standard error and the status is 1. The formatter works on the tokens and
comments, so it formats a file that doesn't parse; it changes only layout, never tokens,
except for adding a trailing comma to a broken group, rewriting `else` + `if` (below), and
adding parentheses around a long `for` or `if` expression (below).
If a file parses and its formatted text wouldn't, which only a bug of the formatter
causes, the file is left alone and the error is `E0050`.
A file that starts with the directive `generated` (§5.3) was written by a program, which
a test may compare it with: `pst fmt` leaves it alone, without a word when it formats a
directory or checks, and saying why when the file is named. Editors' formatting through
`pst lsp` and the MCP server's `pst_fmt` leave it alone too.

- 4-space indent, max line length 120, one statement per line (but for a body
  after `then`, `else` or `do`, below), no semicolons.
- Spaces: none before `,` `:` `::` `.` `..` `)` `]` `}`, none after `::` `.` `..` `(` `[` `{`, none
  after a unary `-` or `+`, and none before `(` or `[` after a name, a string literal, `)`,
  `]`, `deref`, `function`, `procedure` or `This`. One space everywhere else, so around
  binary operators and `:=`, after `:` and `,`, and between `not` and `(`.
- The expressions in string placeholders are formatted the same way.
- Blank lines: a run of blank lines becomes one; none at the start of a block, the start or
  the end of the file.
- A body on the line of its `then`, `else` or `do` (§7.2) stays there if the whole fits on
  one line, and else goes on a line of its own. One written below stays below.
- An `else` whose block is a single `if` chain (and nothing else) becomes `else if`.
- Comments stay on their line. A trailing comment gets two spaces before it. A `{ }`
  comment followed by code on its line stays in front of that code. A comment on
  its own line is indented like the next line of code, or deeper (up to the previous line's
  depth) if it was written deeper, so a comment closing a block stays in it.
- A line longer than 120 columns breaks inside brackets: the widest group, preferring a
  `(` group, is printed one item per line, one level deeper, each item followed by a comma,
  and the closer on its own line. If its last item is itself a group taking more than half of
  it, that group breaks instead and hugs the outer brackets (`writeln(join(` ... `))`),
  except in a parenthesized expression with an `and` or `or` of its own.
  This repeats until the line fits or nothing more can break. A group only breaks if the
  text before and after it on the line each fit and are no wider than its contents, and a
  group of one item with no groups or `and`/`or` inside only if that item fits on its own
  line; otherwise the line stays long.
- A broken group of more than ten items fills its lines instead: as many items to a line
  as fit, each with its comma and one space after it. Not when an item has a comment, is
  a named argument or a map's entry (`name: value`, a form read one to a line), or holds
  a group that breaks.
- A parenthesized expression, a `(` that isn't a call's (it follows an opening bracket or
  is spaced from what is before it: `f((x))`, `a * (b)`), gets no trailing comma; without
  commas, it breaks before each
  `and` and `or` at its own level instead, and a `for` expression also before each `for`
  clause after the first and before `do`. An `if` expression takes a line for each `if`
  or `else if` with its value and one for the last `else`; one of those that doesn't fit
  breaks before its `then`, and a condition that still doesn't before its `and`s and
  `or`s. A `for` or `if` expression that is a whole `return` value, `let` or `var` value
  or call argument and still doesn't fit its line gets the parentheses, so it breaks so
  too; those of `try if` come after the `try`. A parenthesized union (§4.7) breaks before
  `|`, with as many variants on each line as fit. A parenthesized `uses` clause (§3.2)
  has its units after `(`, as many on each line as fit, and `)` on a line of its own,
  without a trailing comma; one that fits on its line without comments loses the
  parentheses, and one too long for its line gets them.
- A group stays broken if it ends with a trailing comma, holds a comment, or holds a broken
  group that isn't its last item (or any broken group, in a parenthesized expression with
  its own `and` or `or`). Formatting formatted code changes nothing. To keep a short list one item per line, end it with a
  comma; to join it, remove the comma.

### 15.4 Language server (`pst lsp`)
Intended for human editors. (AI agents should use `pst mcp` (§15.7) or `pst query` (§15.5).)
Built into the `pst` executable, so it is always the same version as the compiler and uses
the same front end. JSON-RPC over stdio, LSP 3.17. It has no dependencies beyond the compiler.
Editor setup: `docs/lsp4ij.md` (IntelliJ IDEA and other JetBrains IDEs) and `docs/vscode.md`
(VS Code, with the extension in `editors/vscode`).

A unit's users can be in other directories, so references, rename, implementations,
incoming calls and workspace symbols search a root: every `.pst` file in it and below it
(apart from directories whose names start with `.`), next to the open documents. The
root is found like the MCP server's (§15.7):

1. `--root DIR` of `pst lsp [--root DIR]`;
2. else the folder the client sends: `workspaceFolders` (or `rootUri`) of `initialize`; a
   file's root is the deepest of them that holds it;
3. else (no folders, or a file outside every folder) the directory of the file, without
   its subdirectories.

The server announces `workspace.workspaceFolders` (`supported`, `changeNotifications`) in
its capabilities and follows `workspace/didChangeWorkspaceFolders`, unless `--root` was
given. Workspace symbols, which start from no file, search `--root`, else every folder.

So far it synchronizes whole documents (`textDocumentSync` 1), pushes diagnostics, formats,
and answers completion, hover, signature help, definition, type definition, implementation, references, rename, code actions, document
symbols, workspace symbols, call hierarchy, semantic tokens, inlay hints and folding ranges. After each change it checks
every open document, with the open documents' texts read in place of their files (§15.6),
and pushes the diagnostics that are in that document; closing a document clears its
diagnostics. Columns are converted to UTF-16 code units. A request about a position checks
its document again and looks up the name at the position, or the name just before it:

- Completion after `x.` and `X::` (also triggered by typing `.` or `::`) offers a unit's exports, an enum's
  members, or the fields of a value's record type followed by the routines whose first
  parameter takes it (UFCS, §6.6). Elsewhere it offers the locals declared earlier in the
  same routine (or main body), the document's top-level names, the units it uses and their
  exports, and keywords. Where a `case` label or the variant after `is` is typed, the
  variants or members of the matched type come first. Only names starting with the word before the position are
  offered, each with its hover's first line as detail. Hover on an operator routine
  (§4.4) says which operator it is. When the text doesn't parse, the
  receiver is looked up in the text without the `.` or `::` and the word, and then in the text
  with the receiver alone on its line.
- Hover shows a routine's signature, the first line of a type, constant or field
  declaration, a local's type (`let count: Integer`), or the kind and name of anything
  else, followed by the doc comment.
- Signature help finds the innermost unclosed `(` before the position whose callee is a
  name, from the document's tokens, so it works while the call is unfinished. It shows each
  routine (or record, for construction) the name may mean, with parameter types, `var`
  markers and defaults, and marks the argument at the position: by name if it is named,
  else by position, counting the receiver of `a.f(...)` as the first.
- Definition gives the defining name, one per overload the name may still mean.
- Type definition gives the declarations of the types in the type of the name at the
  position: of a local, constant, field or enum member, or what a function returns. The
  type's arguments and `ref` targets count too, so `List[ref Item]` leads to `Item`.
- Implementation goes from a trait to the record, enum and union types that
  satisfy it (§4.10), and from a trait routine to the routines that provide it for those
  types. It looks at the types declared in the open documents, the files of the root and
  the units they use, apart from standard units, with the routines visible from each of
  those files.
- References searches every open document, the files of the root and the units they use.
- Rename edits the same places references finds, in files that aren't open too. It
  refuses (error `-32803`) symbols of standard units, units themselves (rename the file),
  names that break the naming rules for the symbol's kind (§2.5), and renames after which
  the searched files would have more errors than before.
- Code actions are the fixes of the document's diagnostics on the requested lines.
- Document symbols are the document's types, constants and routines, with enum members,
  fields and trait routines as children.
- Workspace symbols are the types, constants, routines, fields and enum members declared
  in the open documents, the files of the root and the units they use, apart from
  standard units, whose names contain the letters of the query in order, ignoring case.
- Call hierarchy starts from the routine at the position. Incoming calls are the uses of
  the routine in the open documents, the files of the root and the units they use,
  grouped by the routine they
  are in, or by the document for uses outside any routine. Outgoing calls are the
  routines named in the routine's declaration.
- Semantic tokens (whole documents only) give each name the type of what it means:
  namespace (units), type, enum, interface (traits), struct (records), typeParameter,
  parameter, variable, property (fields), enumMember or function; with the modifiers
  declaration, readonly (constants, `let`, enum members) and defaultLibrary (standard
  units and builtins). Keywords, numbers, strings (each part of an interpolated string)
  and comments are tokens too.
- Inlay hints show the inferred type after the name of each `let`, `var` and loop
  variable declared without a type in the requested lines, and the inferred type arguments
  of each generic routine called there without them, after its name: `concat[Integer]`.
- Folding ranges fold each line followed by more deeply indented lines, up to the last of
  them; blank lines don't end a fold.

Other requests get the error `-32601`. `exit` ends with status 0 after `shutdown`, else 1,
as does the end of the input. The table below is the full plan.

| LSP feature | Pasthon behavior |
|---|---|
| Diagnostics (push) | Same codes, messages, and fixes as `pst check` |
| Code actions | Every diagnostic `fix` becomes a quick fix |
| Hover | Declared or inferred type, doc comment, contracts (`requires`); for generics, the instance at that position |
| Go to definition | Variables, functions, types, fields, enum members, units; trait-bound calls in a generic jump to the trait member |
| Go to type definition | From any expression to its type declaration |
| Go to implementation | From a trait (or trait member) to every type and function that satisfies it in the workspace |
| Find references | All uses, including UFCS calls (`p.length()` is a reference to `length`) |
| Document / workspace symbols | Units, types, functions, constants, tests, with export status |
| Completion | Locals, parameters, unit members, keywords, snippets for block headers. After `X::`: the unit's exports. After `x.`: fields of `x`, plus every visible function whose first parameter accepts `x`'s type by value (UFCS), sorted fields first |
| Signature help | Parameter names, types, `var` markers, defaults |
| Rename | Safe across units, respects naming rules (`E0020`) and refuses on conflicts |
| Formatting | `pst fmt` (whole document only, since the format is canonical) |
| Inlay hints | Inferred types for `var x :=` / `let x :=`, and inferred generic arguments |
| Semantic tokens | Distinguishes types, traits, enum members, functions, `var` parameters, constants |
| Folding ranges | From indentation |
| Call hierarchy | Incoming and outgoing calls |

### 15.5 Query CLI for agents (`pst query`, `pst index`)
AI agents and scripts often can't hold an LSP session open. The same data is available as
one-shot commands with JSON output. Each command takes a position as `File.pst:line:col`
(same convention as §15.1), or, apart from `complete`, a symbol's name: `name`,
`Unit::name` or `Type.name`.

| Request | Returns |
|---|---|
| `pst query def File.pst:12:5` | definition location(s) |
| `pst query refs File.pst:12:5` | all reference locations |
| `pst query type File.pst:12:5` | type of the expression, and its declaration location |
| `pst query hover File.pst:12:5` | everything hover shows, structured |
| `pst query complete File.pst:12:9` | completion items with kinds and signatures |
| `pst query symbols [PATH] [-r]` | symbols of one file, or of a directory's files |
| `pst query directive NAME [PATH] [-r]` | the declarations with directive `NAME`, with their directives' arguments (§5.3) |
| `pst query impls Measurable` | types and functions satisfying a trait |
| `pst query callers restock` / `callees restock` | call graph edges |
| `pst query accepts Item` | what `x.` can call on a value of that type (§6.6) |
| `pst query instances largest` | every generic instance and where each is created |
| `pst query explain E0502` | error code documentation |

`pst index [PATH] --json` writes the complete symbol index (§15.6) in one document, so an
agent can load the whole project's structure in one call instead of opening files. It
checks the file, or the `.pst` files of the directory (by default the current one; with
`-r`, of its subdirectories too), and prints `"symbols"` and `"references"`:

- each symbol is like hover's, with an `"id"`: every symbol declared or used in the
  files, including those of the standard units and built-ins;
- each reference is a location with the `"symbol"` id it means and `"isDef"`: every name
  in the files.

A symbol declared in source also has fields for what its declaration says, after hover's,
so a tool reads them rather than the `"declaration"` text. Source text (a type, a
default, a value) is given as written:

- every type, constant, routine, external routine, field, enum member and directive:
  `"exported"`, whether it is marked `export`. A record field's is its own mark; an enum
  member and a trait's field and routine, which have none, take their type's;
- a type: `"typeKind"`, one of `"alias"` (with `"aliasOf"`), `"enum"` (with
  `"members"`, and for an enum with fields `"fields"`, their names, §4.3), `"union"` (with
  `"variants"`), `"record"`, `"wrapper"`, `"trait"` and `"builtin"` (a type or trait the
  compiler provides, declared without a definition, §3.6); a record or wrapper also
  `"isConst"` (a `const record`, §11.1) and `"isExternal"` (a C record, declared in an
  `external` block, §10.5); and `"typeParams"`, each with its `"name"` and the
  `"bounds"` written after it;
- a routine (`"kind"` is `"function"` or `"procedure"`): `"isUnsafe"`, `"isOperator"`
  (whether it is an operator routine, by §4.4's rule) and then, for one, `"operator"`,
  its operator as §4.4's table writes it (`"a = b"`, `"a < b"`, `"hash"`, `"a + b"`,
  `"-a"`, `"x in c"`, `"c[k]"`, `"c[k] := v"`), `"isExternal"`, `"typeParams"`,
  `"params"` and, of a function, `"result"`. One that is not external also has
  `"requires"`, its contracts' expressions (§6.5); an external one has
  `"cName"`, the C symbol of `symbol("...")` or `name "..."` when it is given, and `"libraries"`, its
  block's library for each target that has one (`{"linux": "libc.so.6", "windows":
  "ucrtbase.dll"}`, §10.1). A trait's routine has the fields of a routine without
  contracts;
- a parameter, in `"params"` one per name (`a, b: Integer` gives two): `"name"`
  (`"this"`, or `"..."` for C varargs), `"type"` (`""` for a trait's `this` and `...`),
  `"isVar"`, `"isConst"` (§10.1), `"isThis"`, `"isVarargs"`, `"default"` when it has one,
  and its `"directives"`. A parameter's own symbol has the same fields after hover's;
- a constant: `"value"`, unless its value is embedded (`Help: String`, §5.1);
- a field: `"default"` when it has one; an enum's field (§4.3) is a field, its
  `"container"` the enum;
- an enum member of an enum with fields: `"values"`, from the name of each field the
  member gives a value to that value, as written; a field it gives none has its
  `"default"`, which a reader takes in its place;
- a directive: `"params"` as a routine's, and `"targets"`, the kinds in its brackets
  (empty for any, §5.3).

These fields are an interface that tools such as `PasthonSource` (§14.1) are written
on: a field is added, never renamed or given another meaning. **Every change to the
language that adds to what a declaration can say (a keyword, a modifier, a part of a
declaration) adds it to the index in the same change**, with this list and the test
case `index.declarations`.

All query output has a stable, versioned schema (`"schema": "pst-query/1"`).

So far `pst query` has `def`, `refs`, `type`, `hover`, `complete`, `impls`, `callers`,
`callees`, `accepts`, `instances`, `explain`, `symbols` and `directive`. Each prints one
JSON object with `"schema"` and one list:

- `def` gives `"locations"`: the defining names, one per overload the name may mean.
- `refs` gives `"locations"` with `"isDef"`: the definition and uses of the symbol in the
  `.pst` files of the file's directory and the units they use. With `-r` it searches the
  files of the current directory and below instead, not the file's, and so do `impls`,
  `callers` and `instances`.
- `type` gives `"types"`: for each meaning of the name, the type of its value (or what a
  function returns) as `"type"`, and the `"declarations"` of the types it is made of.
- `hover` gives `"symbols"`, each with `"name"`, `"kind"`, the type or routine it belongs
  to as `"container"`, the `"type"` of a value, the `"declaration"` in short (a routine's
  signature, a declaration's first line), the `"doc"` comment and the `"location"`.
- `complete` gives `"items"`: what the editor's completion offers at the position, each
  with `"label"`, `"kind"` (a symbol kind, or `"keyword"`) and, for a symbol, its
  `"detail"` (hover's declaration).
- `impls` on a trait gives `"symbols"`, each with `"name"`, `"kind"` and `"location"`: the
  types that satisfy it. On a trait routine, it gives the routines that provide it. Both
  search the `.pst` files of the file's directory and the units they use, apart from the
  standard units.
- `callers` on a routine gives `"callers"`: one entry per routine that calls it, as
  `"caller"` (name, kind, location), or per unit level as `"file"`, each with the
  `"calls"` locations. It searches like `refs`.
- `callees` on a routine gives `"callees"`: one entry per routine declared in source that
  it calls, as `"callee"`, with the `"calls"` locations in its declaration.
- `accepts` on a type, or on a value, gives `"symbols"`, each with `"name"`, `"kind"`,
  `"location"` and `"declaration"`: the routines whose first parameter takes a value of
  that type, so `x.f()` can call them (§6.6), with generic routines whose bounds the
  type satisfies. A generic type stands for any of its instances. The routines are those
  the file of the position (or of the name's declaration) sees: its own, and the exports
  of the units it uses.
- `instances` on a generic routine or type gives `"instances"`: one per list of type
  arguments, as `"instance"` (such as `largest[Integer]`) and `"args"`, with the
  `"locations"` of the calls, constructions and type names that create it, in the `.pst`
  files of the file's directory and the units they use. A use inside a generic is given in
  that generic's own parameters (`largest[T]`); the instances it leads to once that
  generic is itself instantiated aren't followed.
- `explain CODE` gives `"explanations"`: the error or panic code's `"code"`, its
  `"meaning"` as the tables of §2.9, §12 and §16 give it, and the `"section"` and its
  `"title"` that list it. An unknown code is an error.
- `symbols [PATH]` gives `"symbols"` like hover's: the types, constants, routines, fields
  and enum members declared in a file, or in the `.pst` files of a directory (by default
  the current one; with `-r`, of its subdirectories too).
- `directive NAME [PATH]` gives `"symbols"` as `symbols` does, only those with the
  directive `NAME`, each with its `"directives"`: their `"name"`, `"unit"` and
  `"args"`, each argument's parameter `"name"`, `"type"` and `"text"` (§5.3).

A name is looked up among the types, traits, constants, routines, fields, enum members
and units declared in the `.pst` files of the current directory (with `-r`, and below)
and the units they use, qualified by the unit, or by the type or trait it belongs to. The query is then answered at
its definition. The overloads of one routine are answered at each definition, and the
answers' lists joined without repeats; renaming one (`pst_rename`) needs its position. A
name that means nothing, or more than one other thing, is an error that lists what it may
mean, with their positions.

A location is an object with `"file"`, `"line"`, `"col"`, `"endLine"` and `"endCol"`
(§15.1). Files inside the current directory are relative to it; others, such as the
standard units, are absolute. A position that names nothing gives an empty list. An
unreadable file or a malformed position is an error (status 1). `--json` is accepted;
the output is always JSON.

### 15.6 Front-end requirements
These follow from serving editors and agents, and constrain the compiler implementation:

- **Error tolerance.** The parser recovers at line and block boundaries (indentation makes
  this reliable) and always produces a full AST, with error nodes where needed. The checker
  continues past errors, typing broken expressions as an error type that suppresses
  follow-on diagnostics. Unlike classic Turbo Pascal, the compiler never stops at the
  first error.
- **Full source positions.** Every token and AST node keeps its range. Comments, including
  doc comments, are retained for hover and formatting.
- **Symbol index.** The check pass records, for every identifier occurrence: the symbol it
  resolves to, its kind, its type, and whether it is a definition or a reference. The
  index also records trait satisfaction and generic instances. LSP and query requests are
  lookups into this index, not re-analysis.
- **Incremental by unit.** On an edit, only the changed file is re-parsed. Its unit and the
  units that `uses` it are re-checked, provided its exported signatures changed (otherwise
  only the unit itself). The emit pass never runs in the server.
- **Unsaved buffers.** The front end reads source from an overlay (editor buffers) before
  the file system, so diagnostics reflect what is on screen.

### 15.7 MCP server (`pst mcp`)
The primary interface for AI agents. It is a Model Context Protocol server over stdio,
built into the `pst` executable. Every tool is a thin wrapper over the same front end and
symbol index as `pst query`, and returns the same JSON schemas (§15.1, §15.5).

Configure it in an agent with the command `pst mcp --root <project-dir>`, or with `pst
mcp` alone for a client that sends its roots.

**Tools**

| Tool | Input | Returns |
|---|---|---|
| `pst_check` | `paths?` | diagnostics with fixes (§15.1) |
| `pst_apply_fix` | `file`, `line`, `col`, `code` | applies a diagnostic's fix to disk; returns the edits made and new diagnostics |
| `pst_test` | `paths?`, `filter?`, `timeoutMs?` | per-test pass/fail, with assertion messages and positions |
| `pst_run` | `file`, `args?`, `stdin?`, `timeoutMs?` | exit code, stdout, stderr, panic code and position if any |
| `pst_fmt` | `paths?`, `check?` | formatted files, or the list of files that differ |
| `pst_index` | `paths?` | complete symbol index |
| `pst_symbols` | `file?`, `query?`, `directive?` | matching declarations with signatures, doc comments and directives |
| `pst_def` | `file`, `line`, `col` or `symbol` | definition location(s) |
| `pst_refs` | `file`, `line`, `col` or `symbol` | all references (UFCS calls included) |
| `pst_type` | `file`, `line`, `col` or `symbol` | expression type and its declaration |
| `pst_hover` | `file`, `line`, `col` or `symbol` | kind, type, declaration, doc comment and location |
| `pst_impls` | `trait` | types and functions satisfying it |
| `pst_callers` / `pst_callees` | `symbol` | call graph edges |
| `pst_instances` | `symbol` | generic instances and where they are created |
| `pst_accepts` | `file`, `line`, `col` or `type` | visible functions whose first parameter accepts that type, i.e. what `x.` can call (§6.6) |
| `pst_rename` | `symbol`, `newName`, `dryRun?` | edits across units, refused on conflicts |
| `pst_explain` | `code` | documentation for an error code |
| `pst_guide` | | `docs/writing-pasthon.md`: the mistakes newcomers make most |

**Rules**
- Tools take either a position or a qualified symbol name (`Geometry::totalArea`), because
  agents usually know names, not columns.
- Results are compact JSON. Large results are paged with `cursor`.
- Only `pst_apply_fix`, `pst_fmt` (without `check`), and `pst_rename` (without `dryRun`)
  write files, and only inside the project root. `pst_run` executes the program and is
  marked as such in its tool description, so agents can ask for approval.
- Files that the agent edited through other tools count in the next tool call: the server
  reads the files from disk on every call.

So far `pst mcp [--root DIR]` has `pst_check`, `pst_symbols`, `pst_index`, `pst_def`,
`pst_refs`, `pst_type`, `pst_hover`, `pst_impls`, `pst_callers`, `pst_callees`,
`pst_accepts`, `pst_instances`, `pst_explain`, `pst_guide`, `pst_fmt`,
`pst_apply_fix`, `pst_rename`, `pst_run` and `pst_test`. It reads
one JSON-RPC message per line and answers `initialize`, `ping`, `tools/list` and
`tools/call`; other notifications are ignored, and a message that is a response (the
client's answer to `roots/list`) is never answered. It runs in the root, so paths are
relative to it.

The root is found like the language server's (§15.4):

1. `--root DIR`;
2. else the folder the client sends: when the client says in `initialize` that it has
   `roots`, the server asks for `roots/list` after `notifications/initialized` and takes
   the first `file://` root that is a directory. Tool calls that come before the answer
   wait for it, for at most a second;
3. else (no roots, an empty or unusable list, or no answer in time) the current
   directory.

The server keeps the first root it gets and ignores `notifications/roots/list_changed`:
its paths, the files it may write and its paging cursors stay put for the session.

A unit's users can be in other directories, so the tools that search for them
(`pst_refs`, `pst_callers`, `pst_impls`, `pst_instances` and `pst_rename`), the lookup
of a `symbol` by name, and `pst_symbols` without a `file` work over every `.pst` file in
the root and below it, as `pst query -r` does there. The tools that take `paths`, and
`pst_symbols` with a directory, take a directory's own files.

- Each tool's result is one text item holding the JSON that `pst query` or `pst index`
  prints for it (§15.5). `pst_hover` is `pst query hover`; `pst_symbols` takes a file or
  directory as `file`, and its `query` keeps the names that contain its letters in order.
- A result's lists hold at most 200 items each. When one holds more, the result says
  where the next page starts as `"nextCursor"`; the call made again with that as its
  `cursor` gives the next 200 items of each list. Results of the tools that write files
  (`pst_fmt`, `pst_apply_fix` and `pst_rename`) aren't paged.
- `pst_check` gives `"errors"`, the number of errors, and `"diagnostics"` as `pst check
  --json` prints them (§15.1), each once, for the `.pst` files of `paths`.
- `pst_fmt` gives the `"changed"` files, whether they were `"written"`, and the
  `"diagnostics"` of files that don't parse.
- `pst_apply_fix` applies the fix numbered `fix` (by default 0, the first) of the
  diagnostic with `code` whose range holds the position. It gives the `"file"`, the
  `"edits"` made (as in §15.1) and the file's new `"errors"` and `"diagnostics"`.
- `pst_rename` takes `symbol`, or `file`, `line` and `col`. It gives the `"files"` it
  changes, the `"edits"` (the locations of the old name) and whether they were
  `"written"`. It searches like `pst query refs -r` in the root, and is refused like the language
  server's rename (§15.4), or when a file to change is outside the root.
- `pst_run` builds the program with `pst build --json`. If that fails it gives
  `"built": false` and the `"diagnostics"`. Else it runs the program with `args`, with
  `stdin` (by default empty) as its standard input, and ends it after `timeoutMs`
  (by default 10000, rounded up to whole seconds). It gives `"built": true`, the
  `"diagnostics"`, the `"exitCode"` (or `"signal"`, or `"timedOut": true`), `"stdout"`,
  `"stderr"` and, if it panicked, the `"panic"` with `"code"`, `"message"`, `"file"`,
  `"line"` and `"col"`.
- `pst_test` runs `pst test --json` on the `.pst` files of `paths`, with `filter`, and
  `--timeout` from `timeoutMs` (by default 10000, rounded up to whole seconds). It
  gives the numbers `"passed"` and `"failed"`, the `"tests"` as `pst test --json` prints
  them, and the other `"diagnostics"`.
- A tool that fails, such as on an unreadable file or a name that means nothing, gives
  its message with `"isError": true`.

### 15.8 Implementation priority
All tooling layers share one front end, so each layer after the first is small:

1. `pst check --json`: diagnostics, the core of the agent feedback loop
2. `pst index` / `pst query`: symbol index and one-shot queries
3. `pst mcp`: the agent interface
4. `pst lsp`: the human editor interface

---

## 16. Grammar (EBNF sketch)

`NEWLINE`, `INDENT`, `DEDENT` come from the lexer. `block = NEWLINE INDENT stmt+ DEDENT`.
`DISCARD` is `_` (§7.9).

```ebnf
file        = {directive [NEWLINE]} header [uses] { topDecl | stmt } ;   (* stmt: program only *)
header      = ("program" | "unit") IDENT NEWLINE ;
directive  = IDENT ["::" IDENT] [args] ;       (* before a declaration, §5.3 *)
annotDecl   = ["export"] "directive" ["[" IDENT { "," IDENT } "]"] IDENT
              ["(" [param { "," param }] ")"] NEWLINE ;
uses        = "uses" (usedUnits | "(" usedUnits [","] ")") NEWLINE ;   (* §3.2 *)
usedUnits   = usedUnit { "," usedUnit } ;
usedUnit    = IDENT ["from" (STRING | IDENT "::" IDENT)] ;   (* §3.5 *)
topDecl     = typeSect | constSect | annotDecl | { directive } (routine | testBlk) | externBlk ;

typeSect    = "type" NEWLINE INDENT { typeDecl } DEDENT ;
typeDecl    = { directive } ["export"] IDENT [typeParams] "=" typeBody ;
typeBody    = typeExpr NEWLINE
            | "(" {directive} IDENT { "," {directive} IDENT } ")" NEWLINE   (* enum *)
            | "enum" NEWLINE INDENT field { field } DEDENT                 (* enum with fields, §4.3 *)
              "of" NEWLINE INDENT enumMember { enumMember } DEDENT
            | typeExpr "|" typeExpr { "|" typeExpr } NEWLINE           (* union *)
            | "(" typeExpr "|" typeExpr { "|" typeExpr } ")" NEWLINE   (* union *)
            | (["const"] "record" | "wrapper") NEWLINE [INDENT { field } DEDENT]
            | "trait" NEWLINE INDENT { field | signature NEWLINE } DEDENT ;
field       = { directive } ["export"] IDENT ":" typeExpr [":=" constExpr] NEWLINE ;  (* no export in traits *)
enumMember  = { directive } IDENT ["(" [arg { "," arg }] ")"] NEWLINE ;   (* arg: [IDENT ":"] constExpr *)
typeExpr    = [IDENT "::"] IDENT [typeArgs] | "This" | "ref" typeExpr
            | ("function" | "procedure") "(" [typeExpr {"," typeExpr}] ")" [":" typeExpr] ;
typeParams  = "[" typeParam { "," typeParam } "]" ;
typeParam   = IDENT [":" bound { "+" bound }] ;
bound       = IDENT [typeArgs] ;
typeArgs    = "[" (typeExpr | constExpr) { "," (typeExpr | constExpr) } "]" ;

constSect   = "const" NEWLINE INDENT { constDecl } DEDENT ;
constDecl   = { directive } ["export"] IDENT ("=" expr | ":" typeExpr) NEWLINE ;  (* a type with embed only, §5.1 *)

routine     = ["export"] ["unsafe"] signature routineBody ;
signature   = ("function" | "procedure") IDENT [typeParams]
              "(" [param { "," param }] ")" [":" typeExpr] ;
param       = { directive } ["var" | "const"] ( "this" [":" typeExpr] | IDENT { "," IDENT } ":" typeExpr [":=" expr] )
            | "..." ;   (* this: without a type in a trait, with one in a routine, first *)
routineBody = NEWLINE INDENT { "requires" expr NEWLINE } stmt { stmt } DEDENT ;

externBlk   = "external" (STRING | "[" STRING ":" STRING { "," STRING ":" STRING } "]")
              NEWLINE INDENT { externDecl NEWLINE | externTypes } DEDENT ;
externTypes = "type" NEWLINE INDENT { typeDecl | providedDecl } DEDENT ;
providedDecl = { directive } ["export"] IDENT [typeParams] NEWLINE ;  (* external "pst" only (§3.6) *)
externDecl  = { directive } ["export"] signature ["name" STRING] ;
testBlk     = "test" STRING block ;

stmt        = varDecl | assign | callStmt | ifStmt | whileStmt | repeatStmt
            | forStmt | caseStmt | deferStmt | "break" NEWLINE | "continue" NEWLINE | "pass" NEWLINE
            | "return" (rhs | NEWLINE) | DISCARD ":=" rhs
            | "assert" expr ["," expr] NEWLINE ;
varDecl     = ("var" | "let") IDENT [":" typeExpr] ":=" rhs ;
assign      = lvalue ":=" rhs ;               (* lvalue: name, field, index, deref(r) *)
callStmt    = ["try"] call NEWLINE ;
ifStmt      = "if" expr "then" body { "else" "if" expr "then" body } ["else" body] ;
body        = bodyStmt | block ;   (* bodyStmt: a call, an assignment, return, break or continue *)
whileStmt   = "while" expr "do" body ;
repeatStmt  = "repeat" block "until" expr NEWLINE ;
forStmt     = "for" IDENT ":=" expr ("to" | "downto") expr "do" body
            | ["try"] "for" (IDENT | DISCARD) { "," (IDENT | DISCARD) } "in" expr "do" body ;
caseStmt    = "case" expr "of" NEWLINE INDENT { caseArm } DEDENT ;
caseArm     = (label { "," label } | "else") ":" (simpleStmt | block) ;
label       = constExpr [".." constExpr] | [IDENT "::"] IDENT ["(" (IDENT | DISCARD) ")"] ;   (* §7.6 *)
deferStmt   = "defer" (simpleStmt | block) ;

expr        = lambda | ifExpr | ["try"] forExpr | orExpr ;     (* orExpr: precedence levels of §9.1 *)
lambda      = (lambdaParam | "(" [lambdaParam { "," lambdaParam }] ")") "=>" expr ;
lambdaParam = IDENT | DISCARD ;
ifExpr      = "if" expr "then" branch { "else" "if" expr "then" branch } ["else" branch] ;
branch      = expr | "return" [expr] | "continue" | "break" ;   (* the last three only in a rhs, §9.3 *)
forExpr     = forClause { forClause } "do" expr ;   (* an ifExpr's branch may be "continue", §9.4 *)
forClause   = "for" IDENT ":=" expr ("to" | "downto") expr
            | "for" (IDENT | DISCARD) { "," (IDENT | DISCARD) } "in" expr ;
isTest      = addExpr "is" ([IDENT "::"] IDENT "(" (IDENT | DISCARD) ")" | [IDENT "::"] IDENT { "." IDENT }) ;  (* level 4 *)
caseExpr    = "case" expr "of" NEWLINE INDENT { exprArm } DEDENT ;
exprArm     = (label { "," label } | "else") ":" (expr NEWLINE | "return" (rhs | NEWLINE) | "continue" NEWLINE | "break" NEWLINE) ;
rhs         = ["try"] caseExpr | "try" ifExpr NEWLINE | rhsLambda | expr NEWLINE ;  (* right side of := / var / let, and return operand *)
rhsLambda   = (lambdaParam | "(" [lambdaParam { "," lambdaParam }] ")") "=>" (caseExpr | rhsLambda) ;
```

The parser can't tell `name[...]` (index) from `name[...]` (explicit instantiation)
syntactically. It produces one `Index` node, resolved in the check pass.

The codes are in groups, each a table below, and in order within it.

### 16.1 Syntax errors

| Code | Meaning |
|---|---|
| `E0040` | syntax error: expected X, found Y |
| `E0041` | unexpected indentation |
| `E0042` | expected an indented block; bodies can't be empty |
| `E0043` | chained comparison (`a < b < c`) |
| `E0044` | `uses` not directly after the header, or repeated |
| `E0045` | missing or repeated `program` / `unit` header |
| `E0046` | invalid assignment target |
| `E0047` | expression is not a statement (fix for `x = 1`: `:=`) |
| `E0048` | declaration not allowed here (types, routines, externs, tests are top level only) |
| `E0049` | body on the line of its `then`, `else` or `do` that isn't one call, assignment, `return`, `break` or `continue`, or on the line of `repeat` or `test`: start a block on the next line (§7.2) |
| `E0050` | `pst fmt` would turn a file that parses into one that doesn't, so it leaves it alone: a bug of the formatter (§15.3) |
| `E0051` | `operator` before `function` or `procedure`, which once marked an operator routine: a routine is one by its name and the record it takes (fix: remove the word; §4.4) |
| `E0052` | `this` as a parameter that isn't the first, has no type or is `var`; in a trait, one with a type (§6.6) |
| `E0053` | `try` before an `if` or `case` statement, which has no value (§9.2) |
| `E0054` | `export` where nothing can be exported by itself: before a `type` or `const` section instead of on its declarations, or on a trait's member, which is exported with the trait |

The parser also reports `E0101`, `E0104`, `E0201`, `E0202`, `E0803`, `E0804`,
`E0805`, `E0822`, `E0823` and `E0903` where they are purely syntactic.

Recovery: an error skips the rest of its line and any block indented under it, leaving an
error node, so one mistake gives one diagnostic. Syntax errors on a logical line that
already has a lexical error are not reported.

### 16.2 Name errors

| Code | Meaning |
|---|---|
| `E0020` | wrong casing for the kind of name (fix: rename the definition and its uses) |
| `E0100` | unknown name or unit, or no such member in a unit or enum (fix: similar visible names, or the unit that has the name) |
| `E0101` | top-level statement in a `unit` (move it into a routine) |
| `E0102` | unit not found |
| `E0103` | top-level variable of the program used inside a routine or `const` |
| `E0104` | a discard `_` read as a value |
| `E0105` | `program` / `unit` name doesn't match the file name (fix: rename) |
| `E0106` | `external "pst"` outside the standard units (§3.6) |
| `E0107` | cyclic `uses` |
| `E0108` | duplicate declaration in one unit, record, trait, enum, or type parameter list |
| `E0109` | name not exported by its unit |
| `E0110` | unqualified name or directive ambiguous between used units, or a label that two variants of the matched union have (fix: qualify; §7.6) |
| `E0111` | `This` outside a trait |
| `E0112` | `uses X from U::C`: `U::C` isn't an exported string constant of a unit in the same clause (§3.5) |
| `E0113` | a directive declared with the name of one of System's, the compiler's directives (`deprecated`, `linkStatic`, `runPath`, `generated`, `embed`; §5.3) |
| `E0114` | `uses X` where the directory of the file has `X.pst` or a platform file of `X` and the standard units have `X` too: the standard unit hides that file (fix: rename the unit and its file; §3.5) |
| `E0115` | a platform file `X.T.pst` of a `program`, or for a `T` that isn't a target (§3.5) |
| `E0116` | `uses X` where `X` is a program, not a unit |
| `E0117` | `uses X` where `X` has no file for the target, only platform files `X.T.pst` of other targets (§3.5) |
| `E0118` | a type or trait without a definition in an `external` block that isn't one the compiler provides there, with the type parameters it has (§3.6) |
| `E0119` | an `external` block's map of libraries with a key that isn't a target, a target twice, `"pst"` as a library, or no entry (§10.1) |
| `E0120` | `uses X from "URL"`: not the URL of a repository followed by a tag or commit (§3.5) |
| `E0121` | `uses X from "URL"`: the repository can't be fetched (§3.5) |
| `E0122` | `uses X from "directory"`: the directory doesn't exist (§3.5) |
| `E0123` | `uses X from ...` where `X` is already loaded from elsewhere (fix: the program chooses one; §3.5) |
| `E0124` | a unit named twice in a `uses` clause |
| `E0125` | a unit or program named `System` without the types the compiler reads in the standard unit of that name (fix: another name; §3.6) |
| `E0126` | `::` after something else than a unit: the members of a type or a value follow a dot (fix: write it; §3.5) |
| `E0201` | variable declared without a value (`let x := value`) |
| `E0202` | `const` inside a routine (use `let`) |
| `E0205` | variable declared again in the same routine |
| `E0206` | variable never used (fix: discard with `_`); warning `W0206` under `pst run`, `pst test` and in the language server (§5.2) |

### 16.3 Type errors

| Code | Meaning |
|---|---|
| `E0300` | type mismatch (hints: `Real(...)`, `trunc`, `round`, `Int32(...)`) |
| `E0301` | type of an empty `[]` / `[:]` unknown (declare the variable's type) |
| `E0302` | type argument can't be inferred |
| `E0303` | wrong number of type arguments |
| `E0304` | not a type |
| `E0305` | operator not defined for the operand types (`/` is Real only; `div`/`mod` integers only) |
| `E0306` | not a value: a type, a unit, or a procedure call |
| `E0307` | calling something that isn't a function |
| `E0308` | a type called to make a value it has no such call for: `List`, `Map`, `Set` and `BitSet` values are literals (`Map(...)` is written in System only), a union's are its variants, an enum's its members |
| `E0309` | a record without fields written with parentheses, `None()` (fix: `None`; §4.4) |
| `E0310` | indexing a string |
| `E0311` | indexing a type that can't be indexed |
| `E0312` | a constant or a type alias defined by itself |
| `E0313` | a variant that a union has twice |
| `E0314` | an overloaded or generic routine used as a value where nothing says which one is meant |
| `E0315` | an index that isn't one value: `a[i, j]`, where no `elementAt` takes two, or a type |
| `E0320` | no such field |
| `E0321` | field private to its unit |
| `E0322` | an exported declaration that shows a type its unit doesn't export: a union's variant, a routine's parameter or result (§3.5) |
| `E0323` | `export` on a field of a record or enum that isn't exported (§3.5) |
| `E0330` | constructing a record with private fields outside its unit |
| `E0340` | assignment to a `let`, a lambda's parameter, a loop variable, a binding, a constant, or an enum's field (§4.3) |
| `E0341` | `var` argument that isn't a mutable place, such as an enum's field (§4.3) |
| `E0350` | `for ... in` over something not iterable |
| `E0351` | loop variables that the items have no such fields for: the items are no records, or have another number of fields (§4.14) |
| `E0420` | trait used as the type of a value |
| `E0421` | interpolated value isn't `Printable` |
| `E0422` | decimals in a placeholder (`{x:0:2}`) on a value that isn't a real |
| `E0423` | zero padding (`{x:02}`) on a value that isn't an integer |
| `E0501` | function doesn't return on every path |
| `E0502` | function result, or the value of a `try` statement, ignored (fix: `_ := `), or the `Err` of a loop that can fail (fix: `try for`; §7.5) |
| `E0503` | `return` without a value in a function, or with one elsewhere |
| `E0504` | `break` / `continue` outside a loop |
| `E0505` | `try` on something that can't fail: a value that isn't an Option or a Result, or a loop (§7.5) |
| `E0506` | `continue` in a `repeat` loop (§7.4) |
| `E0507` | `return`, `try`, or a `break`/`continue` of an outer loop in a deferred statement (§7.8) |
| `E0508` | `try` in a routine or lambda that gives no matching Option or Result (§9.2) |
| `E0510` | ambiguous overloaded call |
| `E0511` | no overload of a routine takes the arguments (the candidates are listed) |
| `E0512` | arguments that don't fit the parameters of a routine or the fields of a record or an enum member (§4.3): too many, one missing, a name it doesn't have, one given twice; and `cast[T](x)` or a conversion `T(x)` without exactly one value |
| `E0513` | a field of a record or an enum member given without its name (fix, if it is the only one: name it; §4.3, §4.4) |
| `E0520` | dot call of a routine whose first parameter is `var` (fix: `f(var a, ...)`) |
| `E0521` | argument for a `var` parameter not marked `var` (fix: add `var`) |
| `E0522` | `var` on an argument whose parameter isn't `var`, or on an enum member's value (§4.3) |
| `E0523` | two `var` arguments of one call overlap (§6.3) |
| `E0524` | `try` inside a `var` argument (§6.3) |
| `E0525` | value argument reading a place that a later argument changes as a `var` argument of a nested call (§6.3) |
| `E0530` | positional argument with the same type as an earlier parameter group, unless it is a variable of the parameter's name (fix: name it) |
| `E0601` | overlapping `case` labels |
| `E0602` | non-exhaustive `case` (enum or union), or missing `else` (other types) |
| `E0603` | invalid `case` label, or variant after `is`, for the subject's type |
| `E0604` | an enum member written with its enum, `Color.Red`, as a `case` label or in a `BitSet` literal, where the enum is known (fix: `Red`; §4.3) |
| `E0605` | a `case` label that isn't a constant (§7.6) |
| `E0606` | a range as a `case` label that is empty: its low end is above its high end |
| `E0607` | a `case` label that names the variant's value, in an arm with other labels (§7.6) |
| `E0700` | type argument doesn't satisfy a bound |
| `E0701` | `BitSet` element type that isn't an ordinal type with at most 256 values (§4.5) |
| `E0710` | operation on a type parameter that its bounds don't provide |
| `E0720` | generic instances nest more than 64 deep (§8) |
| `E0730` | an operator routine (named like one, taking a record of its unit where the operator does) of the wrong shape (§4.4) |
| `E0731` | a record's second `equals`, `compare` or `hash` (§4.4) |
| `E0732` | an `elementAt` and a `setElementAt` of different element types for the same keys (§4.4) |
| `E0802` | `if` / `case` expression branches of different types |
| `E0803` | `if` or `for` expression used as an operand without parentheses |
| `E0804` | `case` expression that isn't the whole right side of `:=`, `var`, `let`, or `return`, or the body of a lambda that is |
| `E0805` | conditional without a value in any branch: they all leave (§9.3), also as `Err(e)` or `None` after `try` (§9.2), or `continue` in a `for` expression (§9.4) |
| `E0806` | lambda where no function type is expected |
| `E0807` | lambda with a different number of parameters than the function type expected |
| `E0808` | lambda that captures variables passed to C, or set to a C record's field (§10.3) |
| `E0809` | `is` that names the variant's value outside the condition of an `if` or an `and` in it (§9.1) |
| `E0810` | `if` expression without `else` whose branch is itself an `Option` (§9.3) |
| `E0811` | `wrapper` record without exactly one field (§4.4) |
| `E0834` | `for` expression whose loops fail with errors of different types (§9.4) |

### 16.4 Declaration errors

Directives, constants, enums and platform files.

| Code | Meaning |
|---|---|
| `E0814` | directive written with `@` or in brackets, as Java, Python, C# and Delphi write them (§5.3), with a fix |
| `E0815` | directive on a line above a routine or test at a program's top level, where it would be a call (§5.3), with a fix |
| `E0816` | directive where it can't stand: its kinds (`directive[field]`) don't allow it, it is on a directive's parameter (§5.3), `linkStatic` or `runPath` is on a unit, or `symbol` on a routine that isn't external (§10.1) |
| `E0817` | a value not known when the program is compiled where one must be: a directive's argument (§5.3) or an enum member's value (§4.3) that isn't a literal, an enum member, such a constant, another enum's field, or arithmetic, comparisons and (for a member's value) conversions on these |
| `E0818` | a library in `linkStatic` that no used unit declares in an `external` block (§10.1) |
| `E0819` | a constant whose type isn't unchangeable: it holds a `ref`, `Weak`, `Ptr` or `Pointer` through which every routine would share and change what it reaches, other than a `ref` to a `const record` (§5.1) |
| `E0820` | an `embed` constant whose file can't be read, or isn't UTF-8 for a `String` (§5.1) |
| `E0821` | the platform files of a unit export something otherwise: a name only one has, a routine with another signature, a type with another exported part, a constant of another type; only an exported external routine or C record may be missing, from a file for targets its block names no library for (§3.5) |
| `E0822` | an enum written with `enum ... of` (§4.3) without fields (write `(A, B)`) |
| `E0823` | an enum written with `enum ... of` (§4.3) without members |
| `E0824` | an enum's field of a type other than a number, `Boolean`, `Char`, `String` or an enum (§4.3) |
| `E0825` | an enum member's value that reads a field of its own enum (§4.3) |
| `E0826` | arguments that don't fit a directive's parameters: too many, one missing, a name it doesn't have, one given twice, one with `var` (§5.3); and `linkStatic` or `runPath` without a list of strings (§10.1) |
| `E0827` | a directive twice on one declaration (§5.3), or `symbol` beside `name "..."`, which says the same (§10.1) |
| `E0828` | a directive declared with a parameter or a kind it can't have (§5.3) |
| `E0830` | a library in `linkStatic` that nothing the program calls is in (fix: take it out; §10.1) |
| `E0831` | an `embed` constant of a type other than `String` or `List[Byte]` (§5.1) |
| `E0832` | a constant without a value and without `embed` (§5.1) |
| `E0833` | `embed` on a constant that has a value (fix: write its type instead; §5.1) |

### 16.5 C interop errors

| Code | Meaning |
|---|---|
| `E0901` | type isn't C-compatible (external signature, C record field, C varargs argument, `addr` of an `Array` variable of elements C doesn't keep in 8 bytes; §10.1) |
| `E0902` | unsafe operation outside an `unsafe` routine (§10.4) |
| `E0903` | invalid declaration in an external block's `type` section (§10.5) |
| `E0904` | `cast` between types other than pointers and integers (§10.4) |
| `E0905` | `addr` of something other than a variable or a C record field in one (§4.13) |
| `E0906` | `const` parameter outside an external block, or of a type other than `Pointer` or `Ptr[T]` (§10.1) |
| `E0907` | a C record's function field read (§10.5) |

### 16.6 Build errors

Found when the program is built, after it checks: `pst check` doesn't report them.

| Code | Meaning |
|---|---|
| `E0990` | the program checks, but uses a construct the code generator doesn't support yet |
| `E0991` | a library in `linkStatic` without its static archive `libX.a` (§10.1) |
| `E0992` | a static library in `linkStatic` with a member that can't be linked: thread-local data, constructors, or a shared library's address in its data (§10.1) |
| `E0993` | a call into an `external` block that names no library for the target being built (§10.1) |
| `E0994` | building a unit: only a program is built |

### 16.7 Resource errors

Destroy hooks and resource records (§11.1).

| Code | Meaning |
|---|---|
| `E1101` | calling a destroy hook, or using it as a value (§11.1) |
| `E1102` | destroy hook declared outside its record's unit |
| `E1103` | a value of a resource record outside `ref`: its type written elsewhere than in `ref R` or `Weak[R]`, `R(...)` not directly inside `new`, `deref` of a `ref R`, or a copy of one |
| `E1104` | `const record` that isn't a resource record, has no `Pointer` or `Ptr` field, or has a field that can be changed (§11.1) |
| `E1105` | field of a `const record` assigned or passed as `var` outside its destroy hook (§11.1) |
| `E1106` | `Pointer` or `Ptr` field of a `const record` used other than directly as the argument of a `const` parameter, outside its destroy hook (§11.1) |

### 16.8 Warnings

Codes starting with `W` are warnings: they don't stop a build. `W0206` is `E0206` where
code is being written (§5.2). The lint warnings, `W08..`, are shown by `pst check` and
the language server, not by `pst build`, `pst run` or `pst test`.

| Code | Meaning |
|---|---|
| `W0801` | `if` or `case` statement whose every branch only assigns the same variable: an expression (§9.3), with a fix |
| `W0802` | `case` that only acts on one variant of a union: an `if ... is` (§9.1), with a fix |
| `W0803` | `var` that only copies a value parameter which isn't read after it: change the parameter itself (§6.2), with a fix |
| `W0804` | use, from another file, of a declaration marked `deprecated` (§5.3) |
| `W0805` | `uses` of a unit whose `external` blocks name no library for the target being checked, in a unit that isn't such a unit itself (§10.1) |
| `W0806` | loop that only fills a list made empty just before it: a `for` expression (§9.4), with a fix |
| `W0807` | `continue` in the `if` of a `for` expression, where having no `else` leaves the item out (§9.4), with a fix |
| `W0808` | `isSome`, `isNone`, `isOk` or `isErr`, or `=` or `<>` with a variant without fields (`o = None`): `is` asks which variant a value holds (§9.1), with a fix |
| `W0809` | a routine whose first parameter is `this` called plainly (`name(p)`), or another routine of a unit that has such routines called with the dot; with a fix (§6.6) |
| `W0810` | a dot between a unit and its name, `Net.Address`: `Net::Address` (§3.5), with a fix |

---

## 17. Deliberately excluded

Classes, inheritance, exceptions, null, implicit numeric conversions, new operators,
meanings for operators beyond the operator routines of a record's unit (§4.4), macros, mutable
globals, `goto`, `with`, compound assignment, chained comparisons, semicolon-separated
statements, tuples (use records), closures that share variables (lambdas copy them),
runtime trait objects (use unions).

---

## 18. Open questions

None at the moment.

---

## 19. Complete example

```pascal
program Inventory

uses IO, Strings

type
    Status = (Active, Discontinued, Backorder)

    Item = record
        name: String
        qty: Integer
        status: Status

    Named = trait
        name: String

const
    MaxQty = 1000

function restock(var item: Item, amount: Integer): Result[Integer, String]
    requires amount > 0
    if item.qty + amount > MaxQty then
        return Err("{item.name}: over capacity")
    item.qty := item.qty + amount
    return Ok(item.qty)

function describe(item: Item): String
    return case item.status of
        Active:       "{item.name}: {item.qty}"
        Discontinued: "{item.name}: gone"
        Backorder:    "{item.name}: waiting"

function names[T: Named](xs: List[T]): String
    var parts: List[String] := []
    for x in xs do
        add(var parts, x.name)
    return join(parts, separator: ", ")

function restockAll(var items: List[Item], amount: Integer): Result[Integer, String]
    var total := 0
    for i := 0 to length(items) - 1 do
        total := total + try restock(var items[i], amount)
    return Ok(total)

test "restock refuses over capacity"
    var it := Item(name: "bolt", qty: 999, status: Status.Active)
    assert restock(var it, amount: 5) is Err(_)
    assert it.qty = 999

var items := [
    Item(name: "bolt", qty: 10, status: Status.Active),
    Item(name: "nut", qty: 0, status: Status.Backorder),
]
case restockAll(var items, amount: 5) of
    Ok(n):  writeln("total stock: {n}")
    Err(e): writeln("error: {e}")
for item in items do
    writeln(item.describe())
writeln(names(items))
```
