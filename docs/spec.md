# Turbo Pasthon — Language Specification

Turbo Pasthon ("Pasthon") is a statically typed, compiled language with Pascal's
vocabulary and Python's indentation-based block structure. Its goal is to be easy for AI to
read and write, and easy for people to read.

- File extension: `.pst`
- Compiler/toolchain: `pst`
- Target: Linux x86-64 (ELF executables) and Windows x86-64 (PE executables; being ported,
  §3.5), written directly, without an assembler or a linker. The code uses `popcnt` and
  SSE4.1's `roundsd`, so it needs a CPU of x86-64-v2 or later.

---

## 1. Design principles

Turbo Pasthon is made for programs that AI reads and writes, and that people read. So there is one way
to write a thing, everything that matters is in the text, and the compiler finds what it can.

```pascal
program Average

uses IO, Strings

function average(self: List[Integer]): Option[Integer]
    return if self.length() > 0 then self.sum() div self.length()

if [3, 4, 8].average() is Some(a) then
    writeln("the average is {a}")
else
    writeln("no numbers")
```

1. **One way to write it.** A construct has one syntax, and the formatter one layout, which
   can't be configured. Whether a routine is called `xs.add(3)` or `max(a, b)` is in its
   declaration (§6.6).
2. **Nothing hidden.** There are no exceptions, no null and no macros, and an error is a
   value. Nothing is converted unless it is written, except to a union that has a place for it (§4.7). The
   operators are a fixed set; on a record some of them stand for routines with a fixed name in
   its unit, so that `a + b` is `plus(a, b)` (§4.4).
3. **Contracts can be seen.** The signature of a routine has all its types, and `var` before
   what the routine changes. The call has that `var` too, except for the object before the dot:
   in `xs.add(3)` the name of the routine says it (§6.3).
4. **No surprises when it runs.** Overflow, an index out of bounds and a broken contract panic
   in a debug build. A release build (`pst release`) wraps overflow and leaves the contracts
   out, but still checks every index. Outside `unsafe` there is no undefined behaviour.
5. **A machine can check it.** `requires` checks the arguments of a routine and `assert`
   anything. Tests are part of the language. Errors have fixed codes and come as JSON, and
   `pst query`, the language server and the MCP server answer questions about the code (§15).
6. **Errors help.** A message says what is wrong and how to repair it, and has the repair
   ready where that is possible.
7. **Familiar syntax.** The words are Pascal's, and blocks are made by indentation.
8. **Safe memory.** There is no null and no `free`: references are counted, and what is copied
   is a value of its own (§11). Pointers are for `unsafe` routines only.
9. **C is close.** Pasthon calls C libraries, and they can call back. C records have the
   layout that they have in C, and are declared in `external` blocks. A string goes to C
   without a copy, but only where `toCString` says so. The declarations are written by hand;
   headers aren't imported (§10).
10. **Turbo.** The compiler is fast and simple, after Turbo Pascal: it reads, checks and
    writes machine code in few passes, and needs no forward declarations. It is written in
    Turbo Pasthon.
11. **Platforms.** Linux on x86-64 comes first, and other modern systems after it. Relying
    on libc is fine.
12. **Fast programs.** The speed of a release build is measured against the same program in
    C, compiled with `gcc -O1`. Release builds have optimization passes, on a lowered form of
    the program between checking and writing machine code (§15.2); debug builds go through the
    same form without them. The
    passes may make the compiler, building itself, at most a quarter slower.

**Not a goal:**

- That it is easy for people to write. Types, contracts and names are written out, as that helps
  whoever reads them.
- Pasthon libraries that C programs call.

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
function increased(x: Integer): Integer
    return x + 1
```

**Details**

- It is text with two forms, and no other markup: code stands between backticks, `` `like(this)` ``, and an example stands four spaces further in
  than the text, below an empty line. An editor shows both as code (§15), and all else as it is written.
- The text is without the braces. Each line after the first loses up to two spaces at its
  start, so that the lines can stand under the first.

### 2.5 Identifiers and naming

A name is a letter followed by letters, digits and underscores. Its first letter shows what
kind of thing it names, and the compiler checks that (`E0020`):

| Kind | Style | Example |
|---|---|---|
| types, traits, enum members, constants, units | UpperCamel | `Point`, `MaxCount` |
| functions, procedures, variables, parameters, fields, directives (§5.3) | lowerCamel | `restock`, `itemCount` |
| type parameters (§8) | UpperCamel, usually one letter | `T`, `K`, `V` |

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
| making a value of type `T` | the type, in lowerCamel | `deque()`, `byteReader(data)`, `localDate(2026, month: 11, day: 10)` |
| acquiring a resource | the act, a verb | `open(path)`, `connect(address)`, `compile(pattern)` |
| turning a value into an `X` | `toX` | `x.toString()`, `bytes.toHex()`, `s.toUpperCase()`, `s.toLines()` |
| the unit's type made from an `X` | `ofX` | `ofSeconds(90)`, `ofEpochDay(n)`, `ofUtf8(bytes)` |
| reading a `T` from text | `parse`, called through the type | `Instant.parse(s)`, `Integer.parse(s)` |
| a part that a value has | the part, a noun, without `get` | `d.year()`, `p.parent()`, `e.attribute("id")` |
| a question | `is` or `has` first | `p.isDirectory()`, `c.isLetter()` |
| a changed copy, or a change in place | the change, a verb | `path.normalize()`, `s.trim()`; `xs.sort()`, `xs.add(x)` |
| a copy with one part replaced | `with` and the part | `path.withExtension(".c")` |
| more than one thing | a plural | `p.names()`, `m.keys()` |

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
  - An exported type doesn't have a name that a core unit (§3.6) exports, as the name alone would then
    be ambiguous wherever the unit is used: it is `ArchiveEntry`, as `Maps` has `Entry`.
  - So a union (§4.7) whose variants would be named as Pasthon's own types has its subject, as a
    word, before its own name and those of all its variants: `JsonValue = JsonNull |
    JsonBoolean | JsonString | ...`.
- **Dot or not.** What a routine is about is its first parameter, named `self`, and the call
  has the dot: `s.trim()`, `f.close()`, `m.remove(k)`, `it.next()`. Where there is no one
  object, it has not (§6.6):
  - what makes a value, or starts from a name or a text to get something else: `deque()`,
    `open(path)`, `localDate(y, m, d)`, `ofHex(s)`. The type that is made stands before the dot
    (§4.10) where the arguments don't tell which one is meant: `Instant.parse(text)`;
  - what takes two or more of a kind that are equals: `max(a, b)`, `swap(var a, var b)`;
  - mathematics, written as mathematics writes it: `sqrt(x)`, `abs(x)`, `gcd(a, b)`,
    `isNan(x)`, `inc(var n)`;
  - what goes to the console, `writeln(s)`, and the memory and C primitives, `new(x)`,
    `deref(r)`, `addr(var x)`.
- **`self: T`, `var self: T` or `self: ref T`.** A routine that reads its object takes
  `self: T`, and one that changes it `var self: T`. Both are also called on a `ref T` (§6.6), so
  a routine takes `self: ref T` only where it needs the reference: to keep it, to pass it on or
  to compare it (`W0815`). It isn't faster for that. The same goes for a resource record
  (§11.1).
- **Reading a text.** A routine that reads a text as one type is called `parse`, whatever the type:
  `Instant.parse(text)`, `Decimal.parse(text)`. So there is one name to know, and a trait can ask
  for it (§4.10). `parse(text)` alone is `E0510` where several are in sight, which is so wherever
  `Strings` is used. A name that says the format stays, `parseQuery`. What
  gives a type of another unit, as an `Integer` or a list, is named for what it reads, `parsePort`:
  called `parse`, it would go before that of the other unit (§6.7).
- **Making a value.** A routine that makes one in another way says what it starts from, as
  `toX` and `ofX` do. Not `newT`: `new` puts a value behind a `ref` (§4.9).
- **Conversions.** `toX` also takes a text apart: `s.toBytes()`, `s.toLines()`.
  `x.toString()` is the text that interpolation uses (§2.8). There is no `asX`: `is` asks for a
  variant of a union (§9.1).
- **Parts.** What a writer holds is a part too: `w.text()` if it is text, `w.bytes()` if it is
  bytes. `c[k]` is `c.elementAt(k)` (§4.4).
- **Words that come in pairs** hint at cleaning up: `open` and `close`, `start` and `stop`,
  `begin` and `end`, `enter` and `leave`, `lock` and `unlock`, `pause` and `resume`. Where
  something has to be undone or released, the two routines have the two words of a pair, so
  that the one says to look for the other. The first word alone promises nothing: where it is
  enough that the last reference goes (§11.1), there is no second routine (`startTransfers`).
- **Copy or change.** A change in place has the verb, `sort`, and a changed copy of the same
  type beside it the participle, `sorted`: called with the dot, one name for both wouldn't
  show which it is (`E0835`, §6.6). Where there is only a copy it has the verb,
  `path.normalize()`; as the result of a function can't be ignored (`E0502`), the assignment
  shows where it goes.
- **Plurals** don't say what type they give, which is the one that is most efficient:
  `p.names()` and `s.toLines()` give a `List`, `m.entriesFrom(k)` and `xs.take(3)` an iterator.
- **Operators.** A value with an order, arithmetic, membership or indexing has operator
  routines (§4.4), not routines of other names: `a < b`, `i + d`, `x in c`, `m[k] := v`.
  `compare` is always the operator routine and gives an `Order`.
- **Failing.** A routine that can fail gives a `Result[T, String]`, the error saying what went
  wrong, and one that has nothing to give is a `procedure ...: Err[String]` (§6.1). It doesn't
  give a number that tells the caller nothing, such as 0, or the count that it was given. It
  gives an `Option[T]` only when "there is none" is the one other answer (`find`,
  `get`, `indexOf`, `env`), and never a `Boolean` for success. A `parse` that can't fail gives
  its value.
- **Measures.** Times are `Integer` milliseconds, or a `Time::Duration`. Positions in text are
  byte offsets, as `slice` takes them, in error messages too. Counts are named for what they
  count: `activeCount`, not `active`.
- **One concept, one name.** What two units share has one name in both: `power` in `Math` and
  `Numbers`, `RegularFile` and `SymbolicLink` in `Files::FileKind` and
  `LibArchive::EntryKind`.

### 2.6 Keywords

These words are part of the language. Only a field can be named with one:

```
and        assert     break      calm       case       const      continue
defer      div        do         downto     else       enum       export
external   false      for        function   if         in         is
let        mod        not        of         or         pass       procedure
record     ref        repeat     requires   return     self       Self
shl        shr        then       to         trait      true       try
type       unsafe     until      uses       var        while      xor
deref      _
```

A field may have the name that something outside the program gives it, such as the `type` of a
JSON object or a protobuf message. It is written as any other name:

```pascal
type
    Shape = record
        type: String
        unit: Integer := 1

let s := Shape(type: "circle")
writeln(s.type)
```

**Details**

- `self` and `Self` were `this` and `This` up to v0.20. Those are names like any other now, but a
  routine whose first parameter is called `this` is `E0055`, whose fix writes the new words.
- A keyword is a name in three places, where nothing but a name can come: a field of a record,
  an enum or a trait before its `:`, after a dot, and as the name of an argument before its
  `:`.
- Variables, parameters, routines, types, enum members and units can't have a keyword's name
  (`E0040`, which says where the word belongs and offers another name: `target` for `to`). The
  casing of §2.5 holds, so no field is called `Self`, and `_` is never a name.
- `program`, `unit`, `test` and `directive` are words of the language only at the start of a line
  at the outer level, where a declaration begins, after the directives that go on it: the header
  `program Name` or `unit Name` (§3.1), `test "name"` (§13) and `directive[...] name` (§5.3), also
  after `export`. There too they are names where one is assigned, called or looked into,
  `test := 3`, `unit.name`. Elsewhere they are names as any other: `let test := ...`,
  `for unit in units do`.
- `distinct` (§4.4) and `resource` (§11.1) are words of the language only after the `=` of a
  type, as `from` is only in `uses` (§3.5). Elsewhere they are names as any other.

### 2.7 Literals

A literal is a value written out.

| Kind | Examples | Notes |
|---|---|---|
| Integer | `42`, `1_000_000`, `$FF`, `%1010` | `$` is hexadecimal, `%` binary; `_` between digits only |
| Real | `3.14`, `1.0e-9`, `1e20` | has a `.` or an exponent; `2` can be a `Real` too, where one is expected (§4.1) |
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

- `0xFF` and `0b1010` are `E0007`, with the form with `$` or `%` as a fix. There are no octal
  numbers.
- A real number has a digit on both sides of its point, if it has one: `2.0` and `0.5`, not `2.` or
  `.5`. An exponent makes a number real, also one that is whole: `1e3` is never an `Integer`. An `e`
  without digits after it, `1e`, is `E0007`.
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
- The library of an `external` block and the name of a `test` can't have placeholders.

Width and decimals:

- Both are `Integer` expressions. Text that is longer than the width stays whole. The padding
  is that of `System`'s `text.justify(width)`.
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

export function area(self: Circle): Real
    return Math::Pi * self.r * self.r

test "area of the unit circle"
    assert Circle(r: Unit).area() = Math::Pi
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
after it, but not in a routine: `bump` gets `count` as an argument. What never changes can be a constant,
which every routine sees, also when it is only known once the program runs, as data read from a file (§5.1).

**Details**

- A program's variable used in a routine, wherever the routine is declared, is `E0103`. The
  fix passes the value as a parameter, or as a `var` parameter where the routine changes it.
- Statements and declarations can stand in any order. Where a declaration stands makes no
  difference to what it means (§3.4).
- A unit has no statements at its top level (`E0101`).
- The exit status is 0 when the last statement is done. `halt(code)` ends the program with
  another, and a `try` of an `Err` with 1 (§9.2).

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
  `d.elementAt(0)` where `d[0]` does.
- Two declarations of one name at the top level of a unit are `E0108`, except routines, which
  are then overloads (§6.7).

Finding a name:

- A name without a unit is looked up in this order:
  1. local variables and parameters, the innermost first;
  2. type parameters, and the members that their bounds require (§8.2);
  3. the declarations at the top level of the file;
  4. the exports of the units in `uses`, and of the core units (§3.6), which every file has without
     saying so.
- What is found first hides what comes later. Routines are the exception: those of the file
  and of all units in `uses` with one name are overloads of each other, and that of the file goes
  first where two fit a call equally well (§6.7).
- A name that two units in `uses` export is ambiguous without its unit (`E0110`). A `case`
  label is first looked up in the type of the value (§7.6).
- The core units are in every file, so an exported type of another unit that has the name of a type of
  theirs, such as `Order` or `Entry`, is ambiguous in each file that uses that unit, and has to
  be written with its unit there. It gets warning `W0819` at its declaration, where its name is
  chosen; in its own unit it goes first, as any declaration of the file.
- After its unit a name is never hidden: `Paths::path` is the routine, also where a parameter
  is called `path`.
- A routine that the language calls by itself for a value, such as `toString` for `"{x}"`, is
  in the unit of the value's type, and found there, in `uses` or not (§4.10).
- `E0109`: the unit has the name but doesn't export it. `E0126`: `::` after something that
  isn't a unit. `E0100`: `::` after a name that is unknown, also that of a unit that isn't in
  `uses`.
- A unit's name is only looked up before `::`. Elsewhere it is whatever else has that name. If
  the unit `Session` exports a type `Session`, then `var s: Session` has that type, which is
  `Session::Session` in full, and `Session.Open` is a member of it.
- `E0127`: a dot after a unit, `Net.Address`, where nothing else has the unit's name, or only
  a type that has no such member and that no function of this name gives (§4.10). The fix writes
  `::`.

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
| record | the exported fields, whether there are private ones, and whether one of those has no default | which private ones |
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

Six of them are the **core units**, which every file has without `uses`:

| Core unit | Has |
|---|---|
| `System` | the basic types and traits, the numbers, `toString`, references, directives, `halt` |
| `Lists` | `List` and `Array`, and the trait `Sequence` |
| `Maps` | `Map`, and the trait `Keyed` |
| `Sets` | `Set`, `BitSet`, and the trait `Distinct` |
| `Options` | `Option` and `Result` |
| `Iterators` | what `for` goes over, and what works on the items of any of it: `take`, `sum`, `any` |

**What the compiler provides itself** is declared there too, in blocks `external "pst"`, as C
functions are declared in theirs (§10.1). So hover, go to definition and `pst index` (§15.5)
find a declaration with its doc comment for everything:

```pascal
external "pst"
    { Number of elements. }
    export function length[T](self: List[T]): Integer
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
| `List`, `Array` | `Lists` |
| `Weak` | `System` |
| the arithmetic of the numbers: `plus`, `minus`, `times`, `divide`, `negate` (§4.4) | `System` |
| the traits `Equatable`, `Ordered`, `Hashable`, `Ordinal`, `Sendable` | `System` |
| `CString`, `Ptr`, `Pointer` | `C` |

**Details**

- Only a standard unit can have an `external "pst"` block (`E0106`).
- A type there is its name and its type parameters, without a definition. A trait is
  `= trait`, without members (with members it is `E0903`); the compiler decides which types
  satisfy it (§4.10).
- The compiler knows them by these declarations only: one that `System`, `Lists` or `C` didn't declare
  wouldn't be there. Other type parameters than the compiler gives the type, or a type
  without a definition in another `external` block, is `E0118`.
- A file `System.pst` somewhere else, as in another checkout of the standard units, takes the
  place of the standard `System` when it is checked, indexed or shown by the language server. So does another core unit
  with a `System.pst` beside it.
  One without the types that the compiler reads there or in the other core units (those of literals, `Option`,
  `Result`, `Order`, `Hasher`, `Map`, `BitSet`) is `E0125`: the name is taken.
- The names of the core units are taken too: any other unit called `Lists` or `Maps` is `E0114`.
- After its unit a name is that of the unit that has it: `Options::None`, `Lists::filled`. `System::None` is `E0100`, with the
  right unit as its fix.

---

## 4. Types

A type is declared in a `type` section, as `Name = ` and what it is:

```pascal
type
    Meters = Real
    Color = (Red, Green, Blue)
    Point = record
        x: Real
        y: Real
    Shape = Circle | Rect
```

### 4.1 Primitive types

| Type | Meaning |
|---|---|
| `Integer` | signed 64-bit (alias of `Int64`) |
| `Int8`, `Int16`, `Int32`, `Int64` | signed integers |
| `UInt8` (`Byte`), `UInt16`, `UInt32`, `UInt64` | unsigned integers |
| `Bits8`, `Bits16`, `Bits32`, `Bits64` | bits with no meaning beyond them: unsigned integers whose arithmetic wraps around |
| `Real` | IEEE-754 64-bit (alias of `Real64`) |
| `Real32` | IEEE-754 32-bit |
| `Boolean` | `true` or `false` |
| `Char` | one Unicode scalar value |
| `String` | UTF-8 text, which is iterated and not indexed (§4.5.1) |

A whole number in the source is an `Integer`, unless another number type is expected there: an
integer type that it fits in, or a real:

```pascal
let n := 5                 { Integer }
let b: Byte := 5           { Byte }
let xs: List[Byte] := [1, 2]
var r: Real := 5           { Real: 5.0 }
r := r * 2 + 1
if r > 0 then writeln(sqrt(2))
```

That is only for a number that is written there. A variable is converted by name, `Real(n)` (§9.1).

**Details**

What is expected of a number:

- For an argument it is the type of its parameter, once the other arguments have fixed the type
  parameters. It reaches into a list literal: `total([1, 2])` for `total(xs: List[Byte])`, and
  `both([1, 2], y: b)` with `b: Byte` for `both[T](xs: List[T], y: T)`.
- For an operand of `+`, `-`, `*`, `/` or a comparison it is the type of the other one: `r * 2`, `0 < r`,
  `1 + 2.5`. `(1 + 2) * r` is `E0305`: what is in the parentheses is an `Integer` of its own.
- `div`, `mod`, `shl`, `shr`, `and`, `or`, `xor` and `not` work on integers, so a real that is expected
  of their result doesn't reach their operands. `/` between two whole numbers is `E0305` everywhere,
  also in `let r: Real := 5 / 2`: it is `5 div 2` or `5.0 / 2`.
- With two routines `show(x: Integer)` and `show(x: Real)`, `show(3)` calls the first. One that takes
  another integer type goes before one that takes a real (§6.7).
- As a real it is the nearest one, as for any literal: `16777217` as a `Real32` is `16777216.0`.
- Where nothing is expected, as in `let xs := [1, 2]`, it is `Integer`.

**Bits.** Is the number a pattern of bits, whose arithmetic is meant to wrap around: the state
of a hash, a checksum or a random generator, or a field read from bytes that has a sign of its
own? Then it is one of the `Bits` types. `+`, `-` and `*` on them wrap around at their width,
without a check in a debug build too, so each is one instruction. A conversion with a `Bits`
type on either side keeps the bits:

```pascal
var h: Bits64 := $CBF29CE484222325
for b in data do
    h := (h xor Bits64(b)) * $100000001B3           { FNV-1a: wraps, never panics }
let level := Int8(Bits8(200))                       { -56: the same 8 bits }
let wide := Int16(Int8(field))                      { a signed field's value, with its sign }
```

Does the number count or measure something? Then it is an `Integer`, or a type of a given size,
whose overflow is a mistake that a debug build finds. Is it a set of flags or of small numbers?
Then it is a `BitSet` (§4.5), which names its members and says `in`.

What a value takes in memory:

| Bytes | Types |
|---|---|
| 1 | `Boolean`, `Int8`, `UInt8`, `Bits8`, an enum of at most 256 members |
| 2 | `Int16`, `UInt16`, `Bits16` |
| 4 | `Int32`, `UInt32`, `Bits32`, `Char`, `Real32` |
| 8 | the other numbers |
| 8, the address of its block | what is held by reference: a `String`, record, list, array, map, set, `ref` or union |

- An alias is stored as its type.
- The elements of a list are stored this way, so a `List[Byte]` of a million bytes takes a
  megabyte. The fields of a record and the variables of a routine take 8 bytes each.

The `Bits` types:

- They are unsigned and ordinal, as the `UInt` types are: literals from 0 to the largest
  (`E0300` outside), comparisons, `div` and `mod` (dividing by 0 panics, `P0004`), the bitwise
  operators, `shl` and `shr`, `inc` and `dec`, ranges in a `case` and a `for`, text, `hash` and
  `compare`. `Bits8` can be the element of a `BitSet`.
- `+`, `-`, `*`, unary `-`, `inc` and `dec` wrap around at the width in both builds.
- A conversion between a `Bits` type and another integer type, either way, never panics: of
  the same width it gives the same bits, to a smaller type the low bits, to a larger one the
  value, `Int16(Bits8(200))` is 200 and `Bits16(Int8(-56))` 65,480. A `Bits` type converts
  only to integer types: `Real(UInt64(b))`, not `Real(b)` (`E0300`). From a `Char`, an enum or
  a `Boolean` it takes the number, as `Integer` does.
- A literal argument of a conversion is of the type converted to, so `Bits8(300)` is `E0300`
  as `let b: Bits8 := 300` is; a constant expression is computed as when it runs.

### 4.2 Aliases

An alias is another name for a type. The two can be used for each other everywhere.

```pascal
type
    Meters = Real
```

A type of its own that holds a `Real`, and isn't one, is `distinct Real` (§4.4).

**Details**

- An alias may name a type that has the alias in a field: `Nodes = List[Node]`, where `Node` is
  a record with `sub: Nodes`. One that comes back to itself without a record or a union
  between, `Loop = List[Loop]`, is no type (`E0312`).

### 4.3 Enums

An enum is a type with a fixed set of values, its members, in order.

```pascal
type
    Color = (Red, Green, Blue)

let c := Color.Green
for each in Color do
    writeln(each)              { Red, Green, Blue }
```

| Written | Is |
|---|---|
| `Color.Red` | the member `Red` |
| `Red:`, `Red..Blue:` | in a `case` on a `Color` (§7.6), labels |
| `[Red, Blue]` | where a `BitSet[Color]` is expected (§4.5), the set of the two |
| `Integer(Color.Green)` | its place, 1 |
| `Color(1)` | the member at a place |
| `a < b` | whether `a` comes before `b` |
| `"{c}"` | the name, `Green` |

**Enums with fields.** The members of an enum can carry values of their own: the numbers that a
protocol or a C library gives them, a label, the opposite direction. Such an enum is written
with the word `enum`: first its fields, then `of` and the members, one on a line, each with its
values by name.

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

const
    ErrorCode = Status.Error.code

let back := d.opposite
```

A field can hold what a constant can (§5.1): also a list, a record or a function, and a value that a
routine gives.

```pascal
type
    Planet = enum
        names: List[String]
        color: Rgb
        weight: Real
        greet: function(String): String := (s) => "hello {s}"
    of
        Earth(names: ["Earth", "Terra"], color: Rgb(r: 0, g: 0, b: 255), weight: weightOf(1.0))
        Mars(names: ["Mars"], color: Rgb(r: 255, g: 0, b: 0), weight: weightOf(0.107))

for name in planet.names do writeln(planet.greet(name))
```

There is no lookup from a value to a member, nor from a name. A loop over the members does it:

```pascal
for s in Status do
    if s.code = n then return Some(s)
```

**Details**

Every enum:

- As a label and in a `BitSet` literal a member is written bare, and `Color.Red` there is
  `E0604`, with a fix.
- In the literal of another collection that is known to be of `Color` it can be bare too: `let warm: List[Color] := [Red]`,
  `["x": Red]` for a `Map[String, Color]`, `c in [Red, Blue]`, and an argument. There `Red` is the member, also where something else of
  that name is visible. `Color.Red` is right as well. Not in an expression inside the literal: `[Some(Color.Red)]`.
- `Color(n)` panics (`P0003`) in every build if there is no member at the place.
- An enum is `Ordinal`, `Ordered` and `Printable` (§4.10).
- A second name for a member is a constant: `const Obsolete = Status.Error`.

The fields of an enum:

- A field is declared as that of a record is (§4.4), with a type and, if it has them, a
  default, `export`, directives and a doc comment. Without `export` it is private to the unit
  (`E0321`).
- Its type is any that a constant can have, also one with the enum itself in it: nothing in it may be a
  `ref` through which a value could be changed (`E0819`, §5.1).
- A field is read on a member: `m.code`. `Status.code` names no member (`E0100`). It can't be
  assigned (`E0340`) or passed as `var` (`E0341`).
- `Status.Error.code` can be the value of a constant. If it is known when the program is compiled, it
  can also be used where such a value has to be (§5.1).
- An enum that has a field meets a trait that requires it (§4.10), where the field is visible,
  as a record does.
- A member is still its place and nothing else. `Integer(m)`, `Status(n)`, `<`, `=`, `for`,
  `inc`, `dec`, `BitSet`, hashing and `case` go by place, and a member takes a byte.
- A field of which every value is known when the program is compiled is a table in the read-only data
  of the executable, indexed by place. Any other is made as a constant is (§5.1): at its first use,
  for all members at once, and kept.

The values of the members:

- A member gives each field without a default a value, once (`E0512`) and by name (`E0513`),
  also when there is only one field. `var` on a value is `E0522`, and a name that is no field
  `E0320`.
- Known when the program is compiled are a literal, a member of an enum, a constant with such a value,
  a field of a member of another enum with one, and arithmetic, comparisons and conversions (§9.1) on
  those: `2.0 * Pi`, `Int32(5)`, `Byte(100 + 100)`. They give what they give when the program runs. A
  call, text with placeholders, a list, a record and a function aren't.
- A function is written there, as a routine's name or a lambda, as in a constant (`E0819`).
- A value of the wrong type, or that doesn't fit its type in the field or on the way there
  (`Byte(300)`, `Int32(2000000000) * 4`), is `E0300`, and so is a division by zero.
- It can name a member of its own enum, but can't read the fields of its own enum (`E0825`), nor by way of
  another enum's field (`E0312`). A lambda can, as it runs later.

An enum written with `enum` has at least one field (`E0822`), as one without is written
`(A, B)`, and at least one member (`E0823`).

### 4.4 Records

A record is a value with named fields. It is made with a value for each field that has no
default, and copied when it is assigned or passed.

```pascal
type
    Point = record
        x: Real
        y: Real
        label: String := ""

var p := Point(x: 1.0, y: 2.0)
let q := p
p.x := 5.0                       { q.x is still 1.0 }
```

A record has no routines inside it. What it can do is written as routines that take it, which
are called with the dot (§6.6):

```pascal
function length(self: Point): Real
    return sqrt(self.x * self.x + self.y * self.y)

writeln(p.length())
```

**Distinct types.** `distinct T` is a type of its own that holds one `T`:

```pascal
type
    Distance = Real                  { an alias: the same type }
    Meters = distinct Real           { a type of its own }

let m := Meters(3.0)
let d: Distance := m.value           { m alone is an error: a Meters is no Real }
```

It is made from what it holds, without a name, and `.value` is that again. Nothing of the `T`
goes over to it: `m + m` needs a `plus` for `Meters` (below). It is also for a variant of a
union (§4.7) that only carries a value, as a `case` arm (§7.6) or an `is` (§9.1) that names it
gives what it holds:

```pascal
type
    Name = distinct String
    Count = distinct Integer
    Token = Name | Count

let t: Token := Name("x")
case t of
    Name(s): writeln(s)              { s is the String }
    Count(n): writeln(n)
```

A record with one field is something else: it is made with the name of its field,
`Circle(r: 1.5)`, and an arm gives the record. So a second field changes nothing for who uses
the first.

**Who can see a field.** A field is private to its unit, unless it is marked `export`:

```pascal
type
    export SortedList = record
        export count: Integer        { other units can read and write it }
        items: List[Integer]         { only the routines of this unit can }
```

Here `items` has no default, so only this unit can make a `SortedList`. Other units go through
a function that it exports, such as `sortedList()`, and what must hold for the list can't be
broken from outside.

**Operators on records and unions.** Some operators work on a record or a union (§4.7) through a routine
with a fixed name in the unit of that type, `R` below:

```pascal
function plus(a, b: Money): Money
    return Money(cents: a.cents + b.cents)

let total := price + shipping            { plus(price, shipping) }
```

| Operator | Stands for | Declared as |
|---|---|---|
| `a = b`, `a <> b` | `equals(a, b)`, or else that of the fields | `function equals(a, b: R): Boolean` |
| `a < b`, `a <= b`, `a > b`, `a >= b` | `a.compare(b)` against `Order.Equal` | `function compare(self: R, other: R): Order` |
| `a + b`, `a - b`, `a * b`, `a / b` | `plus(a, b)`, `minus(a, b)`, `times(a, b)`, `divide(a, b)` | `function plus(a: A, b: B): C`, with `A` or `B` an `R` |
| `-a` | `negate(a)` | `function negate(a: R): T` |
| `x in c` | `c.contains(x)` | `function contains(self: R, x: T): Boolean` |
| `c[k]`, `c[i, j]` | `c.elementAt(k)`, `c.elementAt(i, j)` | `function elementAt(self: R, k: K): T`, with one key or more |
| `c[k] := v` | `c.setElementAt(k, v)` | `procedure setElementAt(var self: R, k: K, value: T)`, with one key or more |
| the hash of a `Map` key or a `Set` element | `hash(var h, x)` | `procedure hash(var h: Hasher, x: R)` |

Nothing else can give an operator a meaning, so a reader who sees `a + b` on such a value knows
which name to look for. With `equals`, `compare` and `hash` a record gets its own equality,
order and hash, such as a version with a note that doesn't count:

```pascal
function equals(a, b: Version): Boolean
    return a.major = b.major and a.minor = b.minor

procedure hash(var h: Hasher, v: Version)
    h.combine(v.major)
    h.combine(v.minor)
```

**Details**

Making a record:

- Every field is given by its name, also if there is only one: `Circle(r: 1.5)` (`E0513`
  otherwise, with a fix). Only a distinct type is made from a value alone.
- One without a default is given once (`E0512`), and a name that is no field is `E0320`.
- A record without fields is a value, written by its name: `None`. `None()` is `E0309`, with a
  fix. A routine without parameters keeps its parentheses: `deque()`.
- A field can hold a function (§4.11).

Distinct types:

- `distinct` stands before any type that a field can have: `distinct List[Tree]`,
  `distinct ref Node`, `distinct function(Integer): Integer`, `distinct Cat | Dog`. The
  type can be generic, `Held[T] = distinct T`, and hold itself through a list, a map or a `ref`:
  `Tree = distinct List[Tree]`.
- What it holds is always called `value`, and can be read wherever the type can be named. In a
  `var` it can be changed: `m.value := 4.0`. A type that hides what it holds is a record with a
  private field.
- Another name after the dot is `E0320`, with a fix.
- Apart from how it is made and what a pattern gives, it is a record in every way: two are equal
  if what they hold is, and it has operators of its own.
- `wrapper`, with the one field on a line under it, once declared one. It is `E0051`, with a fix.

Private fields:

- Another unit can't read, write or name them (`E0321`).
- It can make the record if every private field has a default, and then leaves those out:
  `Drawing(title: "x")` for a `Drawing` with a private `unknown: List[Byte] := []`. If one has
  no default, making the record is `E0330` there.
- `=` still compares all fields, the private ones too.

Other kinds of records:

- A `resource record` has a `destroy` in its unit, which runs when the last reference to it
  goes. It exists only behind a `ref` (§11.1).
- Records are stored as strings are (§11), so C can't use them. Those declared in an `external`
  block are C structs (§10.5).

Operator routines:

- Their names, places and forms are fixed, as for everything that the language calls by itself
  (§4.10): in the unit of the record, or of one of the two operands, and as in the table, `R`
  being the record itself and not a `ref`. No other parameter is `var`, and none has a default.
- Only a record has them, and a union `equals`, `compare` and `hash` (§4.7): any other, and one for
  an enum, is `E0730`.
- `+`, `-`, `*`, `/` and unary `-` stand for the same routines on numbers: `System` declares `plus`,
  `minus`, `times` and `negate` for each number type, and `divide` for `Real` and `Real32`, which the
  compiler provides (§3.6). So a number meets a trait that asks for an operator (§4.10), and `plus`
  is a function value.
- `=`, `<` and the others on numbers, `Char`, `String` and enums are the compiler's. `System` has a
  `compare` of them too, `a.compare(b)`, which gives their `Order`, so the `compare` of a record passes on to
  that of what it holds:
  ```pascal
  function compare(self: Account, other: Account): Order    { Account = distinct String }
      return self.value.compare(other.value)

  function compare(self: Money, other: Money): Order        { the commodity first, then the amount }
      let byCommodity := self.commodity.compare(other.commodity)
      return if byCommodity <> Order.Equal then byCommodity else self.amount.compare(other.amount)
  ```
  A `Boolean` has no order, so no `compare`. A `Real` that is no number (NaN) is `Greater`
  than any other, and any other than it.
- No keyword marks them. (The word `operator`, which once did, is `E0051`.)

Equality, order and hash:

- `=` and `<>` use `equals` also where the record is a field, an element of a list, a variant
  or the key of a map.
- A record has one `equals`, one `compare` and one `hash` (`E0731`).
- `compare` gives a member of `Order = (Less, Equal, Greater)`. It makes the record `Ordered`,
  so that `sort` and `SortedMap` use it. It gives the order alone: `=` is that of the fields, unless
  there is an `equals`. The two should agree, so that `a = b` where neither `a < b` nor `b < a`.
- A record with its own `=` is `Hashable` only with its own `hash`, which gives what makes
  values equal to `h.combine(x)`, for any `Hashable` `x`. Equal values must have the same hash.
- Those of a generic record take its type parameters, in order, with the bounds they need:
  `function equals[T: Equatable](a, b: Ring[T]): Boolean`. `Ring[F]` is then `Equatable` only
  if `F` meets them.
- A bound may ask for a routine of the type: `equals[T: Sized](a, b: Box[T])`. That is looked up
  where the two are compared (§8.2), so `=` works where a call of `equals` does. But a value of the
  record has one equality, order and hash in the whole program, also in a list or as a key. If two units
  see different routines, such as a `size` each for the same type, that is `E0733` when the program is
  built: export one, and leave out the other.

The other operators:

- The operator chooses among the overloads of the name in the units of the operands, as a call
  does: `2 * m` and `m * 2` need a `times` each. Two that fit equally well are `E0510`. The
  routines can be called by their names too.
- The operands needn't have the type of the result, as with a `divide(a, b: Money): Real`. A type
  that is expected of the result says what a literal in them is, as for numbers, and asks nothing
  of them: `let share: Real := (if whole then all else part) / all`.
- One operand has to be of the type for which the routine is, and the other is converted to it as an argument is: for
  a union `Formula = Integer | Sum`, `x + 1` calls `plus(a, b: Formula)` if `x` is a `Formula`. Two variants, `sum + sum`, don't
  find it.
- An enum has no operator routines.
- An arithmetic operator on such a value means only its own routine: `a - b` isn't `a + (-b)`.
- `c[k]` is one element, to read and to write: if there are an `elementAt` and a `setElementAt`
  for the same keys, what the one gives is what the other takes (`E0732`). Without a
  `setElementAt`, `c[k]` can't be changed (`E0340`, `E0341`).
- With both, `c[k]` is a place (§6.3), as `m[k]` of a `Map` is: `c[k].add(2)`, `c[k].name := "x"`, `inc(var c[k])`. That stands
  for reading the element with `elementAt`, changing it, and putting it back with `setElementAt`:
  ```pascal
  var x := c.elementAt(k)
  x.add(2)
  c.setElementAt(k, x)
  ```
  The keys are computed once, and `c` is as it was if the change panics. While the element is changed, `c` has it too, so a list or a map in it is copied for
  each change (§4.6): what adds many elements to one takes it out into a variable, and puts it back at the end.
  A `var` label (§7.6) needs a place in a variable, and `c[k]` isn't one (`E0609`).
- In a generic routine, the operators on a value of a type parameter use the operator routines
  that its bounds require (§8.2).

### 4.5 Arrays, lists, maps, sets

| Type | Holds | A literal |
|---|---|---|
| `List[T]` | elements in order, as many as there are | `[1, 2, 3]`, `[]` |
| `Map[K, V]` | a value for each key, in the order in which the keys came | `["a": 1]`, `[:]` |
| `Set[T]` | each element once, in the order in which they came | `["a", "b"]`, `[]` |
| `BitSet[T]` | each element once, from low to high, of a small ordinal type, in a few bits | `[1..9, 32]`, `[Red, Blue]` |
| `Array[T, N]` | exactly `N` elements, `N` being known when the program is compiled (§4.12) | `[1, 2, 3]`, or `filled(0)` for equal ones |

They are values like any other: a copy has nothing to do with the original (§4.6).

```pascal
var xs := [5, 3, 8]
xs.add(1)
xs.sort()
xs[0] := 9
writeln("{xs} {xs.length()}")              { [9, 3, 5, 8] 4 }

var ages := ["ann": 34, "bob": 27]
ages["cas"] := 51
for name, age in ages do
    writeln("{name} is {age}")
if "bob" in ages then
    ages.remove("bob")
```

What does the same has the same name on each of them, and on those of `Deques`,
`PriorityQueues` and `SortedMaps` (§14):

| Call | Gives or does | On |
|---|---|---|
| `c.length()` | how many there are | all |
| `c.add(x)` | adds an element | `List`, `Set`, `BitSet` |
| `c.remove(x)` | removes an element (`List`: the one at a position; `Map`: the key) | all but `Array` |
| `c.first()`, `c.last()` | an `Option[T]` | `List`, `Array` |
| `c.indexOf(x)` | the index of the first element that is `x`, an `Option[Integer]` | `List`, `Array` |
| `m.get(k)`, `m.getOr(k, default)` | the value of a key as an `Option[V]`, or `default` without one | `Map` |
| `m.keys()`, `m.values()` | a `List` | `Map` |
| `s.toList()` | a `List` of the elements | `Set`, `BitSet` |
| `c.toSet()` | a `Set` of the elements, each once | all, and any other `Iterable` (§4.14) |

**Lists.**

| Call | Does |
|---|---|
| `xs.add(x)` | puts `x` at the end |
| `xs.append(ys)` | puts the elements of `ys` at the end |
| `xs.insert(i, x)` | puts `x` at position `i`, and moves those from there up |
| `xs.remove(i)`, `xs.removeLast()` | takes the element at `i`, or the last one, out |
| `xs.sort()` | sorts from low to high |
| `xs.sort(key: p => p.name)` | sorts by what the function gives for each element |
| `xs.sort(less: (a, b) => a.size > b.size)` | sorts by a function that says whether `a` goes before `b` |
| `xs.concat(ys)` | gives a new list with the elements of both |
| `xs.slice(start, stop: end)` | gives a new list of the elements from `start` up to `end`, as `slice` of a `String`; without `stop` up to the last |
| `xs.repeated(count: n)` | gives a new list of the elements `n` times over: `[0].repeated(count: 8)` is eight zeros |

**Maps.** `m[k]` is the value of a key that is there, `m[k] := v` adds or replaces one. To
count, and to group by a key:

```pascal
for word in words do
    counts[word] := counts.getOr(word, 0) + 1
for p in people do
    byCity.putIfAbsent(p.city, [])
    byCity[p.city].add(p.name)
```

`putIfAbsent` adds an entry only if the key isn't there.

**Sets.** Both kinds have Pascal's operators:

| Written | Is |
|---|---|
| `x in s` | whether `x` is an element |
| `a + b`, `a - b`, `a * b` | union, what is in `a` and not in `b`, intersection |
| `a <= b`, `a >= b` | whether `a` is a subset of `b`, or a superset |
| `a = b`, `a <> b` | whether they have the same elements |

A `BitSet` literal can have ranges, as in Pascal. One with a range is a `BitSet` also where
nothing is expected:

```pascal
let vowels: Set[Char] := ['a', 'e', 'i', 'o', 'u']
let warm: BitSet[Color] := [Red, Green..Blue]
if b in [1..9, 32] then                      { b: Byte }
    writeln("a space or a low control character")
```

**Details**

Indexes:

- They start at 0 and are checked in every build (`P0001`). `insert` takes one from 0 up to and
  including `xs.length()`.
- For code that is generic over a collection, where the operators aren't known, `xs[i]` is
  `xs.elementAt(i)` and `x in s` is `s.contains(x)`. The traits `Sequence`, `Keyed` and
  `Distinct` (§14) say what each kind of collection has.
- `x in xs` and `xs.indexOf(x)` compare the elements of a `List` or `Array` one by one, from the
  first on: O(n). They need `Equatable` elements (§4.10), as `=` does: `x in xs` of functions is
  `E0305`, and of a `T` without that bound `E0710`.
- An `Array` has the layout of a C array inside a C record (§10.5).

Lists:

- `add` takes amortized O(1) (§4.6). `append` copies each element of `ys` once, where
  `xs := xs.concat(ys)` copies all of `xs` each time too.
- The sorts are stable merge sorts, O(n log n), and O(n) for a list that is in order. `sort()` and the result of `key` need an
  `Ordered` type (§4.10). `key` is called once for each element.

Maps:

- A key is `Hashable` (§4.10).
- `m[k]` for a key that isn't there panics (`P0008`). As a `var` argument, `inc(var m[k])`, it
  does so too.
- `remove` of a key that isn't there does nothing.
- A loop gives the entries, `for e in m` with `e.key` and `e.value`, or `for k, v in m`, in the order in which
  the keys came. For the keys alone there is `for k in m.keys()`. Replacing a value keeps the place of the key, removing and adding it again
  moves it to the end.
- `m.keys()` and `m.values()` are in that order too. They are the own lists of the map, without a
  copy, unless an entry that was removed is still in them; then they take O(n).
- `=` compares the contents, whatever their order. A map whose values are `Hashable` is
  `Hashable` too, and equal maps have the same hash.
- What works on one key takes O(1) on average. A statement that reads the entry it writes,
  `m[k] := m.getOr(k, 0) + 1` or `m[k] := m[k] + n`, searches the map once.

Sets:

- The elements of a `Set` are `Hashable`. Those of a `BitSet` are `Byte`, `Int8` or
  an enum with at most 256 members (`E0701`); for a `Char` or an `Integer` there is `Set`.
- Adding what is there, and removing what isn't, does nothing.
- The two sides of an operator have one set type. `<`, `>`, `/`, `div` and `mod` on sets are
  `E0305`, and so is a range `a..b` in a literal that isn't a `BitSet`. `[5..3]` is empty.
- In the literal of a `BitSet` of an enum, the members are written bare (§4.3). They are looked
  up in the enum first, as labels are (§7.6).
- A `Set` keeps the order in which its elements came, as a `Map` does its keys: in a loop, in
  `toList` and in its text. An element that is removed and added again moves to the end. `a + b`
  has the elements of `a` and then the new ones of `b`; `a * b` and `a - b` keep the order of
  `a`. `=` doesn't look at the order.
- A `BitSet` goes from low to high, by `Integer(x)`.
- What works on one element takes O(1) on average, the operators and `toList` O(n).

How they are made:

- A `Map` is a record in `Maps` with lists of its keys and values, in order, and a table of
  slots that points into them, each with a part of the hash of its key. A removed entry stays as a mark, and the table is built
  again without those when it is three quarters full.
- A `Set` is a record with a `Map` from its elements to `true`, a `BitSet` one with 256 bits,
  one for each possible element: element `x` is bit `Integer(x)`, less that of the first value
  of the type.
- The compiler provides the literals, `m[k]`, `in`, the set operators, the hash and the place
  of an element in the bits. Everything else is Pasthon in `Maps` and `Sets`.
- `Map(...)`, `Set(...)` and `BitSet(...)` can't be written outside their units (`E0308`).

#### 4.5.1 Strings are iterated, not indexed

A `String` has no `s[i]`. Its characters take one to four bytes each in UTF-8, so an index
couldn't go to one at once, as `xs[i]` does in a list.

```pascal
for c in "héllo" do                          { c is a Char }
    writeln(c)
let s := "name=value"
if s.find("=") is Some(at) then
    writeln("{s.slice(0, stop: at)} is {s.slice(at + 1)}")
```

| Call | Gives |
|---|---|
| `s.charCount()` | how many `Char`s there are |
| `s.byteLength()` | how many bytes there are |
| `s.slice(start, stop)` | the text from one byte offset up to, not including, another; without `stop` the rest of the text |
| `s.contains(part)` | whether `part` is somewhere in the text |
| `s.find("=")` | the byte offset where `part` starts, as an `Option[Integer]` |
| `s.iter()` | the `Char`s, as an iterator (§4.14); `for c in s` needs no `iter` |
| `s.toBytes()` | a copy of the bytes, a `List[Byte]`, which a parser can index |

**Details**

- `s[i]` is `E0310`, with a fix. `part in s` isn't there: `in` asks for one item, and `s.contains(part)` for a text.
- Positions in a text are byte offsets everywhere. One that isn't at the start of a `Char`
  panics (`P0006`).
- There is no `s.length()`: `length` counts the elements of a collection, and a string has two
  sizes to choose from. Both take O(1): they are counted when the string is made.

### 4.6 Value semantics everywhere (except `ref`)

Everything is a value: strings, records, unions, lists, maps and sets too. To assign one or to
pass it gives a copy that has nothing more to do with the original.

```pascal
var a := [1, 2]
var b := a
b.add(3)
writeln("{a} {b}")                          { [1, 2] [1, 2, 3] }
```

Only a `ref` (§4.9) lets two names stand for the same thing.

A copy costs nothing at first: both share one block of memory, and it is copied when one of the
two changes and the other still needs it (*copy-on-write*). So values can be passed and kept
freely, and what is changed in place, as by `b.add(4)`, is copied at most once.

**Details**

Lists:

- A `List` is one block with its length, its capacity and its elements, and so is an `Array`.
- A block that is full grows to at least twice its size, so `add` takes amortized O(1). Where a
  list belongs to its variable alone and has room, `add` is a store and not a call: the
  compiler writes `add` and `append` in place. (To grow by half instead measured the same, in
  time and in memory: on Linux, `realloc` grows a large block in place.)
- The compiler provides the block, the indexing, `length` and the growing. The other routines
  are Pasthon in `Lists`.

Strings:

- A `String` is one block with its length in bytes and in characters, its UTF-8 bytes and a
  NUL.
- Text that is built by adding to its end, `s := "{s}{x}"` or `s := "{s}, "`, is changed in
  place, which takes amortized O(1) for a byte, as `add` on a list does. That needs a variable
  or `var` parameter `s` that no other part of the text names, and that holds the only
  reference to its text. A full block grows to at least twice its size.
- A string whose block is at most 256 bytes is copied, and so is one that another variable, a
  list or a `toCString` (§10.2) still holds, which keeps its text.
- Any other form makes a new string of all its parts: `s := "{x}{s}"`, `s := "{s}{s}"`,
  `t := "{s}x"`, and adding to a field or an element, `r.text := "{r.text}x"`.

### 4.7 Unions (tagged)

A union holds a value of one of several types, its variants, and knows which. It is written
`A | B` wherever a type can stand, and a declaration gives it a name.

```pascal
type
    Circle = record
        r: Real
    Rect = record
        w: Real
        h: Real
    Shape = Circle | Rect

function area(self: Shape): Real
    return case self of
        Circle(c): Pi * c.r * c.r
        Rect(r): r.w * r.h

function label(self: Integer | String): String
    return case self of
        Integer(n): "#{n}"
        String(s): s

let shapes: List[Shape] := [Circle(r: 1.0), Rect(w: 1.0, h: 2.0)]
```

**One type for one set of variants.** A union is the type of its variants, in whatever order
they are written, and a declared union is a name of that type, as an alias is a name of its
type (§4.2): `Circle | Rect`, `Rect | Circle` and `Shape` are one type, and so are
`Some[Integer] | None` and `Option[Integer]`. A generic union names each union whose variants
are its own with some type arguments. Two unions that are to stay apart need variants of their
own, or one of them is a distinct type (§4.4): `Kept = distinct Circle | Rect`.

A `Circle` is converted to a `Shape` wherever a `Shape` is expected. It comes out again with
`case` (§7.6), which has to treat every variant, or with `is` for one of them (§9.1):
`if x is Circle(c) then`.

**What the variants share.** A routine that every variant has can be called on the union. The call
goes to that of the variant that the value holds:

```pascal
function scaled(self: Circle, by: Real): Circle
    return Circle(r: self.r * by)

procedure draw(self: Circle, var canvas: Canvas)
    canvas.arc(self.r)

procedure draw(self: Rect, var canvas: Canvas)
    canvas.box(self.w, height: self.h)

for s in shapes do s.draw(var canvas)       { each variant's own }
```

So the variants of a union can stand each in a unit of its own, with its routines, and nothing
that all of them have needs a `case`. `shapes[0].scaled(2.0)` is `E0515`: a `Rect` has no `scaled`.
`"{x}"` writes a union by the `toString` of its variants in the same way, and it meets a trait
(§4.10) whose routines its variants have.

**Fields that the variants share.** A field that every variant has, with one type, is a field of the
union. It is that of the variant that the value holds, to read and to change:

```pascal
type
    Task = Download | Upload

    Download = record
        name: String
        tries: Integer
        url: String

    Upload = record
        name: String
        tries: Integer
        file: String

function shown(self: Task): String
    return "{self.name}: {self.tries} tries"

for i := 0 to tasks.length() - 1 do
    inc(var tasks[i].tries)                 { the task stays the variant that it is }
```

So `task.name` is a place where `task` is one (§6.3), and it stands wherever a field of a record does, also
for a bound that asks for the field (§8.2). The order of the fields in the variants doesn't matter. A union in the
union counts with its own variants. A field that a variant lacks, or has with another type, is `E0320`,
which names that variant; one that is private to another unit in some variant is `E0321`. The fields of a C record
(§10.5) aren't shared.

**What the language calls for a union** (§4.10) can be declared for the union itself, in the unit
that declares it:

```pascal
function toString(self: Shape): String
    return "a shape of {self.area()}"

function compare(self: Shape, other: Shape): Order            { by size }
    return self.area().compare(other.area())
```

Without an own `toString`, `=` or hash the union has those of its variants, and values of
different variants are unequal. It never has an order without a `compare` of its own: `<` is
`E0305` then, and the message shows what to declare.

**A union in a wider one.** A value of a union is converted in the same way to a union that
has all its variants, and holds there the variant that it held:

```pascal
type
    ReadError = NotFound | Broken
    LoadError = NotFound | Broken | Denied

function widen(e: ReadError): LoadError
    return e                        { a NotFound stays a NotFound }
```

So the errors of one layer pass on to the next, whose union has those and its own (§9.2).

**A variant of a union in a union.** Where a union is a variant of another, a variant of the
inner one is converted to the outer one too, as deep as it goes: it is put into each union on
the way.

```pascal
type
    GraphError = UnknownTask | Circle
    LoadError = FileError | GraphError

let e: LoadError := UnknownTask(name: "link")    { a GraphError that holds an UnknownTask }
```

These, to a union from a variant, from a union with fewer variants and from a variant of a
union in it, are the only conversions that aren't written.

**Several values that must have one type** get the union, if they are different variants of it
and nothing else says their type:

```pascal
let shapes := [Circle(r: 2.0), Rect(w: 1.0, h: 3.0)]                  { List[Shape] }
let found := if n > 0 then Some(n) else None                        { Option[Integer] }
let halves := apply(4, f: n => Some(try half(n)))                   { Option[Integer] }
```

| Values | Which share a type |
|---|---|
| the items of a list literal | all of them |
| the keys, and the values, of a map literal | the keys with the keys, the values with the values |
| the branches of an `if` or `case` expression (§9.3), the values of a `for` expression (§9.4) | those that don't leave |
| the ways out of a lambda whose result isn't known yet (§4.11) | the value of its body, and the `None` or `Err` of each `try` in it |

One value alone keeps its own type: after `var best := Some(3)`, `best` is a `Some[Integer]`,
and `best := None` is `E0300`. The fix writes the union as the type of the variable:
`var best: Option[Integer] := Some(3)`.

**Details**

Writing a union:

- Each variant is a type, and no two are the same (`E0313`).
- Where a `|` would end something else, the union stands in parentheses: the result of a
  function type is `function(A): (B | C)`, a function type as a variant is
  `(function(A): B) | C` (`E0040` without them), and `ref A | B` is a `ref A` or a `B`. A union
  in parentheses as a variant of another stays one variant: `(Cat | Dog) | Bird` has two.
- Without a name, a union has type parameters in its variants only where a declared generic
  union has those variants: in a generic routine `Some[T] | None` is `Option[T]`, and
  `T | String` is `E0319`.
- A union without a name is in no unit, so none of the routines that the language calls by itself
  can be declared for it (`E0734`). It gets a name for that, and they stand beside it.
- Messages show a union as it is written where its type comes from: at the parameter, field,
  result or variable that was declared with it, by name or as `Cat | Dog`. Where the type was
  inferred, as that of `[Circle(r: 2.0), Rect(w: 1.0, h: 3.0)]`, they show its variants,
  `Circle | Rect`, or `Option[T]` and `Result[T, E]` for those of `Options`. A name that another unit
  has for the same variants is never shown for it.

Declaring a union:

- A long one is put in parentheses, so that it can go over several lines (§2.2). `(A | B)` is a
  union, `(A, B)` an enum. The formatter breaks it before `|`, each line as full as fits:
  ```pascal
  export Key = (
      Character | Control | FunctionKey | Unknown | Enter | Escape | Backspace | Tab
      | ArrowUp | ArrowDown | ArrowLeft | ArrowRight | Home | End | Delete
  )
  ```
- The variants tell a generic union's type parameters: at most one variant is a type parameter
  itself, and each parameter is in a variant (`E0317`).
- Two generic unions that would be one type with some type arguments, as `With[T] = Cat | T` and
  `Without[T] = Dog | T` are with `Dog` and `Cat`, are `E0318`, as one couldn't be told from the
  other: one of them goes, or gets other variants. A generic union that is another with some
  type arguments is a name of it: `Maybe[U] = None | Some[U]` is `Option[U]`.
- Routines of one name for `Piece` and for `WikiLink | String`, where `Piece = WikiLink | String`,
  take the same type, so a call of them is `E0510` (§6.7).

What the variants share:

- Each variant has a routine of the name, with `self` for that variant, that could be called there
  on a value of it: one in sight, or one that a bound asks for where the variant is a type
  parameter. The routines take the same other parameters and give the same type. Else the call is
  `E0515`, which names the variant that has none, or one that differs.
- A routine for the union itself, or for a wider one, goes first: with a `label(self: Shape)`,
  `s.label()` calls that, whatever the variants have.
- `self` can be `var`, if it is for every variant: `s.grow(2.0)` then changes the variant in `s`. Where
  every variant is a `ref`, `s` needs no `var`, as the change is behind the `ref` (§6.6).
- Which routine a variant has is chosen as for a call on it (§6.7), so it may be a generic one, and
  that of a variant that is a union can be one that its own variants share.
- The parameters may have other names for each variant, unless the call gives one by name or needs
  it (§6.4). A parameter that the call leaves out has the default of the variant's own routine.
- Of what the language calls by itself (§4.10) this gives a union a `toString`, and no `iter`,
  `next` or `compare`.

What the language calls for a union:

- Of the operators a union can have its own `=`, order and hash, `equals`, `compare` and `hash`, in
  the forms of §4.4; of the other routines that the language calls (§4.10) all but `destroy`.
- They hold for every value of the type, also in a list, as a key, and in a record or another union
  that has a value of it. A wider union, which has its variants, is another type and has its own.
- A `compare` gives the order alone, as for a record (§4.4): `=` is that of the variants, unless there is an
  `equals`. The two should agree. With an own `equals` the union is `Hashable` only with an own
  `hash`.
- Each unit that declares a union with the same variants has a name for the one type, and can
  declare them. If two of them declare the same one, that is `E0731` as soon as both units are in one
  program. It is so for an instance too: `Maybe = None | Some[Integer]` is an `Option[Integer]`,
  for which `Options` has the `toString`.

Where a union is expected:

- The conversion reaches into the literals of lists and maps where a `List[Shape]` or a
  `Map[K, Shape]` is expected, also for an argument, and of an overloaded routine too (§6.7).
- A number in the source is converted to a union that has `Integer` or `Real` as a variant.
- What a call changes, as a `var` argument or before the dot of a `var self` routine, is never
  converted (`E0300`): it has the union itself as its type (§6.3).
- Where a type is expected, that is the type, and each value must fit it. A variant made there,
  `Some(Circle(...))` where an `Option[Shape]` is expected, is made as one of that type, also as
  an item of a list literal or as an argument: `tally([Some(Circle(...)), None])`.
- The type arguments of a value made elsewhere are never converted: after
  `let a := Some(Circle(...))`, `a` is a `Some[Circle]`, which isn't an `Option[Shape]` (`E0300`,
  which says to declare the type of `a`). `[Some(1), Some("a")]` is `E0300` too.

A union in a wider one:

- It is converted where a variant is: as an argument, in an assignment and a declaration with a
  type, in a `return`, as an item, a field or a branch for which the wide union is expected,
  and as the error of a `try` (§9.2).
- The variants count as the declarations name them. A union that is a variant of its own in
  the small one has to be a variant of the wide one too.
- Where the small union is itself a variant of the wide one, it becomes that variant.
- Nothing is converted from the wide union to the small one (`E0300`, which names the variants
  that the small one lacks): that takes a `case`.
- A `Result` or an `Option` of the small union isn't one of the wide union, as type arguments
  are never converted. A `Result` passes its error on with `try`: `return Ok(try read(n))`.
- An argument that has to tell a type parameter of the wide union isn't converted, and `=`
  doesn't compare a value of one with a value of the other (`E0305`).
- A union with the same variants as another is the same type, so nothing is converted.

A variant of a union in a union:

- It is converted in the places, and with the limits, of a union in a wider one.
- Where the value is a variant of the outer union itself, it becomes that variant, and the
  unions in it don't count. So it is on each level: where it is a variant of a union on the way,
  it goes into that one.
- If it is in the outer union in more than one way, through two unions that both have it, it is
  `E0300` (`E0508` for a `try`), which names the ways. A value of one of them is converted:
  `let g: GraphError := UnknownTask(...)`, then `g`.
- Where two routines take it, one through fewer unions than the other, that one goes first
  (§6.7).

Several values without an expected type:

- The unions that count are those that the unit can name: its own, and those exported by the
  units it uses. If the values are variants of more than one of them, the type has to be given
  (`E0316`): `let shapes: List[Shape] := [...]`.
- The type has to be given too if the values leave a type argument of the union unknown, as
  `[None, None]` does (`E0316`). Values of one variant that has fields keep its type:
  `[Some(1), Some(2)]` is a `List[Some[Integer]]`.
- If one of the values has the union itself as its type, that is the type of all:
  `[xs.first(), None]`, where `first` gives an `Option`.
- Variants of one generic union whose type arguments differ, made there, get the union with
  the union of those as its type argument, as deep as they go: `[Some(Circle(...)), None,
  Some(Rect(...))]` is a `List[Option[Shape]]`, and `if c then Some(Circle(...)) else
  Some(Rect(...))` an `Option[Shape]`. A variable of such a variant keeps its type, as above.

### 4.8 Option and Result

An `Option[T]` is a `T` or nothing, and a `Result[T, E]` a `T` or an error. They are ordinary
unions, declared in `Options`:

```pascal
type
    Some[T] = distinct T
    None = record
    Option[T] = Some[T] | None

    Ok[T] = distinct T
    Err[E] = distinct E
    Result[T, E] = Ok[T] | Err[E]

    Done = record
```

A routine that can fail gives one of them, and its caller chooses what to do:

```pascal
function half(n: Integer): Result[Integer, String]
    if n mod 2 <> 0 then return Err("{n} is odd")
    return Ok(n div 2)

case half(7) of
    Ok(n): writeln(n)
    Err(e): writelnError(e)
```

| Written | Is |
|---|---|
| `try r` | what an `Ok` or a `Some` holds; `Err` and `None` leave the function (§9.2) |
| `r.getOr(0)` | what it holds, or else the value given |
| `r.value()` | what it holds, or else a panic (`P0005`) |
| `o is None`, `r is Ok(_)` | which of the two it is (§9.1) |
| `if o is Some(v) then` | which it is, with the value as `v` |
| `a < b`, `os.sort()` | the order of an `Option`: `None` first, and then by what each `Some` holds |

**Details**

- `Some`, `Ok` and `Err` are distinct types (§4.4): made from what they hold, `Some(3)`,
  `Err("no")`, and a `case` arm or an `is` gives what they hold.
- They are the two unions that the language itself makes and takes apart: `try` (§9.2) works
  on them only, an `if` without `else` gives an `Option` (§9.3), and a `for` expression with
  `try` gives a `Result` (§9.4). Any other union is taken apart with `case` and `is`; where it
  says what went wrong, it is the `E` of a `Result`.
- An `Option[T]` has an order if `T` is `Ordered` (§4.10), by the `compare` that `Options` declares
  for it (§4.7): `tasks.sort(key: t => t.due)` puts those without a `due` first, as the empty text
  comes before every other. To have them last, sort with a comparison of your own,
  `tasks.sort(less: sooner)`. A `Result` has no order.
- `Done` is what the `Result` holds when there is nothing to give. A call of a procedure that
  can fail, `procedure save(...): Err[String]` (§6.1), is a `Result[Done, String]`, and such a
  type also comes about where the `T` of a generic function becomes `Done`.

### 4.9 References

A `ref T` refers to a `T` that several places can share and change.

```pascal
type
    Node = record
        value: Integer
        next: Option[ref Node]

let a := new(Node(value: 1, next: None))
let b := a
b.value := 2
writeln(a.value)                { 2: a and b are the same node }
```

| Written | Is |
|---|---|
| `new(x)` | a reference to a new place that holds `x` |
| `r.field` | a field of what `r` refers to |
| `r[i]`, `for x in r`, `x in r`, `r is Some(x)`, `case r of` | the same as for what `r` refers to |
| `r.up()` | a call of a routine for `ref T`, or else of one for the `T` that `r` refers to (§6.6) |
| `deref(r)` | a copy of all of it |
| `deref(r) := x` | puts another value there |
| `sameRef(a, b)` | whether the two refer to the same place |
| `deref(a) = deref(b)` | whether what is there is equal |

**What looks inside goes through a `ref`; what needs the whole value gets `deref`.** A dot, an index, `for`, `in`, `is` and
`case` look inside. To compute with the value, compare, write, pass, store or replace it takes the whole:

```pascal
procedure addAll(total: ref Integer, xs: ref List[Integer])
    for x in xs do
        deref(total) := deref(total) + x
    if 0 in xs then writeln("{xs[0]} of {deref(total)}")
```

There is no null: a place that may have no reference is an `Option[ref T]`. What nothing refers
to any more is released at once (§11), but references that go round in a circle keep each
other. A `Weak[T]` breaks the circle: it refers to something without keeping it.

```pascal
let w := weak(a)
if w.get() is Some(node) then        { None once the last ref is gone }
    writeln(node.value)
```

**Details**

- A `let` with a reference can't get another one, but what it refers to can be changed:
  `r.value := 2`, and `r.up()` with `procedure up(var self: Node)`.
- Everywhere else a `ref T` isn't a `T`: not as an argument in the parentheses, an operand, a condition, or where a trait
  is asked for (§4.10). The error names the `deref` that gives the value.
- A place in what a `ref` refers to can be changed: `r[i] := x`, `inc(var r[i])`.
- `for` goes over what is there at its start, also if the body changes it (§4.14).
- The name in a label is a copy, `r is Some(x)`; `Some(var x)` is `E0609` there (§7.6).
- A routine `iter` or `contains` of one's own for the `ref` itself goes before that for what it refers to.
- All of these look through one `ref`: for a `ref ref T`, write `deref(r).field` and `deref(r)[i]`.
- `=` and `<>` between two `ref`s are `E0305`, as they don't say which of the two questions is asked. Inside something they
  do compare, by the place that they refer to: two records, lists or `Option`s that hold `ref`s, and `r in refs`.
- A parameter that is a `ref` can't be assigned (`E0340`), as the caller wouldn't see it. `deref(r) := x` changes the value that
  both refer to, and `var at := r` makes a variable for a walk along references. A `var` parameter can be assigned.
- `deref` is a keyword, and the only call that can stand on the left of `:=`.
- The value that a `Weak` refers to is released with the last `ref`, also while weak references
  remain. `=` on two of those is true if they refer to the same place, or both to none.

### 4.10 Traits

A trait says what a type must have: routines, and fields. It is what a generic routine asks of
its type parameters (§8).

```pascal
type
    Measurable = trait
        function area(self): Real

    Scalable = trait
        procedure scale(var self, k: Real)

    Named = trait
        name: String

    Mergeable = trait
        function merged(self, other: Self): Self

function largestArea[T: Measurable](self: List[T]): Real
    var best := 0.0
    for x in self do
        best := max(best, x.area())
    return best
```

`self` is the value itself, and `Self` its type. A type has a trait as soon as it has what the
trait asks for. There is nothing to declare: with `function area(self: Circle): Real` in sight,
`Circle` is `Measurable`.

**A trait can ask for a maker**: a function without `self` that gives the type. It is for a
generic routine that has to make a `T` and has none to start from. `T.read(text)` calls the one
of the type that is filled in:

```pascal
type
    Readable = trait
        function read(text: String): Result[Self, String]

    Item = record
        name: String

function read(text: String): Result[Item, String]
    return if text = "" then Err("no name") else Ok(Item(name: text))

function read[T: Readable](text: String): Result[List[T], String]
    return Ok(for part in text.split(",") do try T.read(part))

function load[T: Readable](file: Path): Result[T, String]
    return T.read(try file.readText())

let one := load[Item](path("one.txt"))
let all := load[List[Item]](path("all.txt"))
```

A maker is written as any other function. What makes it the one for `Item` is its result. The
one for `List[T]` goes for every list of what is `Readable`, so also for a list of lists. If
the caller should choose how a `T` is made, the routine takes a function instead (§4.11).

**A type can stand before the dot of any call**, also outside a generic routine and without a
trait. `Item.read(text)` calls the function `read` that gives an `Item`. It is for where the
arguments don't tell which one is meant, as with the two above, which only differ in what they
give:

```pascal
let item := try Item.read("pen")
let items := try List[Item].read("pen,ink")
```

Where only one function fits, its name alone will do: `read(text)`.

These need no `uses`:

| Trait | A type has it if | Asked by |
|---|---|---|
| `Equatable` | it has `=` | `x in xs` |
| `Ordered` | it has `<` | `xs.sort()`, `max(a, b)` |
| `Hashable` | it can be a key | `Map`, `Set` |
| `Ordinal` | it is an integer type, `Char` or an enum | `inc(var x)` |
| `Printable` | it has `toString(self): String` | `"{x}"`, `writeln(x)` |
| `Iterable[J]` | it has `iter`, which gives an iterator `J` (§4.14) | `for`, `xs.sum()`, `xs.any(f)` |
| `Iterator[T]`, `FallibleIterator[T, E]` | it has `next` (§4.14) | generic code over an `Iterable`; `try for` |
| `Sendable` | it can go to another thread (§11.2) | threads |

A procedure in a trait can be one that can fail (§6.1): `procedure save(self): Err[String]`.

A bound can ask for more than one, `[T: Measurable + Named]`. A trait can have type parameters,
and is then written as a type is: `[T, I: Iterator[T]]`.

**What the language calls by itself.** Some routines are called without their name in the code,
as `toString` for `"{x}"`. These are they:

| Called for | Routine |
|---|---|
| `"{x}"`, `writeln(x)` | `function toString(self: X): String` |
| `for x in c` | `function iter(self: X): J`, with an iterator for `J` (§4.14) |
| each turn of a loop over an iterator | `function next(var self: X): Option[T]`, or one that gives a `Result[Option[T], E]` for a `try for` (§4.14) |
| an operator on a record or a union, and the hash of a key | `equals`, `compare`, `hash`, `plus`, `minus`, `times`, `divide`, `negate`, `contains`, `elementAt`, `setElementAt` (§4.4) |
| the end of a resource record | `procedure destroy(var self: X)` (§11.1) |
| a `ref X` to a resource record that goes to another thread | `function duplicate(self: X): ref X` (§11.2) |

Such a routine is declared in the unit of `X`, in exactly this form. So `"{x}"`, a loop and `a + b`
call the same one in every unit, exported or not.
In another unit a routine can't have one of these names (`E0734`), nor in another form
(`E0730`): it gets another name, such as `toRoundedString(x, maxDecimals: 2)` or, for a reader
whose `next` isn't that of a loop, `nextEvent`. Or the type becomes one of its own,
`Names = distinct List[String]`.

**A trait isn't a type.** It only exists while the program is compiled, and can't be the type
of a value, a field or an element of a list (`E0420`). For a list of different things there are
unions (§4.7).

**Details**

What has a trait:

- A type `X` has it if it has each field that the trait requires, with that name and type, and
  for each routine there is one of that name whose first parameter is `X` (or `var X`) and
  whose other parameters and result are those of the trait, with `X` for `Self`.
- For `var self` in the trait the routine takes its first parameter as `var`, or it is a `ref`,
  which is changed without `var` (§6.6): `read(self: ref File, ...)` meets
  `read(var self, ...)` for `ref File`.
- The name of the first parameter doesn't count for this, only for how the routine is called
  (§6.6).
- The other parameters have `var` where those of the trait have it, and nowhere else.
- C functions, and routines that the compiler provides, count as any other.
- A `ref T` doesn't meet a trait by the routines for a `T`, although they can be called on it
  (§6.6). It is the `T` that meets it.
- A field counts where it can be seen: if it is exported, or in its own unit. That goes for the
  fields of an enum (§4.3) too.
- A type argument that is only used in a bound, as the `T` of `[T, I: Iterator[T]]`, follows
  from the routines of the type: here from what its `next` gives.

Makers:

- A routine of a trait has `self` as its first parameter, or is a function with `Self` in its
  result: `Self`, `Result[Self, E]`, `Option[Self]`, `List[Self]`. With neither, nothing would
  say which type it is for (`E0838`).
- `X` has the maker if there is a function of that name whose parameters and result are those of
  the trait, with `X` for `Self`. The result has to be just that: a function that gives a
  `Circle` is none for the union `Shape`, and one that gives a `T` none for `ref T`.
- A resource record can't be a type argument (§8), so its maker is for the `ref`: one that
  gives a `Result[ref File, E]` is for `load[ref File](...)`.
- A maker can have type parameters of its own, `function decode[D: Decoder](from: D): Self`,
  and `var` parameters. One trait can ask for makers and for routines of `self`.
- Two functions of a unit may differ only in what they give, as makers for two types do. A plain
  call `read(text)` is then `E0510` if both fit, as the type that is expected doesn't choose
  (§6.7). The message says what to write, `Item.read(text)`.
- If nothing fits, `E0700` shows the function to write. For a `List[Item]` it says what `Item`
  misses.

A call on a type, `X.name(...)`:

- `X` is written as a type is: `Item`, `Shop::Item`, `List[Item]`, `Map[String, Item]`, also an
  alias. A generic type has its arguments (`E0303`). In a generic routine it can be made with a
  type parameter, `List[T].read(text)`. For `T` alone a bound has to ask for the maker (§8.2).
- Called can be the functions `name` without `self` that have an `X` in their result, those in
  sight and those that the unit of `X` exports, as for a bound. No trait is needed. The result
  has an `X` if it is one, or in its type arguments or behind its `ref`: `Result[X, E]`,
  `ref X`, `List[X]`. The error of a `Result` doesn't count, nor does what a function type takes
  or gives.
- Of those that take the arguments, the one goes first that has the `X` least deep: for
  `Item.next()` one that gives an `Item`, then a `ref Item` or `Option[Item]`, then a
  `Result[List[Item], E]`. After that it goes as between overloads (§6.7), where the least general
  one is the one that gives an `X` itself, then a generic one that gives a `List[T]`, and
  then one that gives any `T`. Two that fit equally well are `E0510`.
- The type of the call is the whole result, `Result[Item, String]` for `Item.read(text)`.
- The type parameters of the function follow from `X`. They can also be written,
  `Item.load[Item](file)`.
- If no function of the name gives an `X`, that is `E0514`, which lists those that there are.
  `Item.read` without a call is no value (`E0314`): write `text => Item.read(text)`.
- The member of an enum goes before a function: `Color.Red`. A record without fields is a value
  too (§4.4), and `None.name()` calls a routine of `self` on it if there is one.

What the language calls by itself:

- The unit of a type is the one that declares it, for a union each that has a name for it (§4.7), for
  a `ref` that of what it refers to, and
  `System`, `Lists` or `C` for what they declare: numbers, `String`, function types, `List[Order]`. An
  alias is the type that it stands for. Of an operator with two operands it is the unit of either.
- Only a core unit has such a routine for any type, such as the `iter` of an iterator. In another
  unit one whose `self` is a type parameter is `E0734`.
- The `self` of a `next` is `var`, or a `ref`, which needs none: `function next(self: ref Cursor): Option[Integer]`.
- The form leaves the names of the parameters free. A routine for a generic type can have type
  parameters with bounds, and there can be one for `Box[Integer]` beside that for `Box[T]`, which
  goes first; but `=`, order and hash are one for all (§4.4).
- A C routine is never one: it gets another name with `symbol` (§10.1).
- A trait can ask for one, in the same form (`E0730`), but for `hash` there is `Hashable`. The
  routine that a type has for it is then that of its unit. For a number that is `System`, which
  has `compare`, `plus`, `minus`, `times`, `divide` and `negate` for the types whose operators
  are the compiler's (§4.4). So `[T: Summed]`, with a `Summed` that asks for `plus`, takes
  `Integer`, `Real` and a record with a `plus`, and `a + b` on two `T`s is for a number the
  addition itself, as fast as written for that type.
- A call by its name is a call as any other: `p.toString()` needs `toString` in sight, so
  exported, and its unit in `uses`.

Where a routine is looked for because of a type:

- The other routines that a trait requires, such as an `area`, can be
  declared in any unit. Those in sight count, and those that the unit of the type and that of
  the trait export. So `load[List[Item]](file)` finds the `read` for lists in the unit that
  declares `Readable`, also where the program doesn't use that unit.
- Of those a choice is made as between overloads (§6.7). Two that fit equally well are an error
  where the trait is checked: `E0421` in a string, `E0700` for a bound, `E0350` for a loop.

These traits:

- `Equatable`, `Ordered`, `Hashable`, `Ordinal` and `Sendable` follow from what the type is
  made of, or from its own operator routines `equals`, `compare` and `hash` (§4.4). A record is
  `Equatable` if all its fields are, and a union if its variants are. `Ordered` are the numbers,
  `Char`, `String`, enums, and what has a `compare`. A record, a union, a `List` and an `Array` are `Hashable` if
  their fields, variants or elements are, so that an `Option[String]`, a `Pair[Integer, String]`, a
  `List[List[Char]]` and an `Array[Integer, 2]` can be keys. What is `Ordinal` is also `Equatable` and `Hashable`.
- The primitive types (but not those of C) and enums are `Printable`, and every other type is
  by a `toString`. The text of an enum without one is the name of the member. In a `toString`,
  `"{self}"` calls it again.

How values print:

| Value | Prints as |
|---|---|
| a list, an array | `[1, 2]` |
| a map | `[a: 1, b: 2]`, in its order, and `[:]` if it is empty |
| a set | `[b, a]`, in the order in which they came (§4.5); a `BitSet` `[Red, Blue]`, in the order of the places |
| an `Option`, a `Result` | `Some(1)`, `None`, `Ok(12)`, `Err(no digits)` |
| a `Real` | `2.0`, `0.1`, `1500.0`, `1.0e+16`, `1.5e-07`, `inf`, `-inf`, `nan` |

- What is inside is shown by its own `toString`, so text has no quotes there.
- A `Real` has the fewest digits that read back as the same value, written as in the source.
  From 10^16 up and below 0.0001 it has an exponent. A `Real32` has up to 9 digits, and an
  exponent from 10^7 up: `0.1`, `9999999.0`, `1.0e+07`.

### 4.11 Function types

A value can be a function. Its type says what goes in and what comes out:

```pascal
type
    BinOp = function(Integer, Integer): Integer
    Callback = procedure(String)
    Check = procedure(String): Err[String]
```

The last is a procedure that can fail (§6.1).

Such a value is a routine of the top level, given by its name, or a **lambda**, which is
written where it is needed: parameters, `=>` and one expression.

```pascal
people.sort(key: p => p.name)
let found := people.find(p => p.name = wanted)
let add: function(Integer, Integer): Integer := (a, b) => a + b
let tick: function(): Integer := () => count + 1
```

A lambda keeps a copy of each variable that it uses, taken when the lambda is made. So it can't
change a variable of the routine around it, and one made in a loop keeps the value of its own
turn.

What a function may change is a `var` parameter (§6.3) in its type too. The call says `var`, and
so does a lambda, at its parameter:

```pascal
procedure updateAll(var xs: List[Integer], change: procedure(var Integer))
    for i := 0 to xs.length() - 1 do
        change(var xs[i])

updateAll(var xs, up)                       { procedure up(var n: Integer) }
updateAll(var xs, (var n) => inc(var n))
```

**Details**

- The body is one expression and never a block. For a function type it gives the result, so a
  call of a procedure there, also as a branch, is `E0306`, which says so: a routine of its own
  can do the call and give the value, and where no value is needed a procedure type is asked.
  Where the lambda is the whole right side of `:=`
  (also of `var` and `let`) or of `return`, it can be a `case` expression:
  ```pascal
  let area: function(Shape): Real := s => case s of
      Circle(c): Pi * c.r * c.r
      Rect(r): r.w * r.h
  ```
- For a procedure type the body is a call of a procedure, or an `if` or `case` expression with
  such a body in each branch. Where the procedure can fail, it may also be a `Result[Done, E]`,
  as a call of such a procedure is. A call of one that can't fail counts as success there, when
  it is done:
  ```pascal
  let show: procedure(Integer) := n => if n > 0 then writeln(n) else writeln(-n)
  let keep: procedure(String): Err[String] := s => if s = "" then writeln("empty") else save(s)
  ```
  - An `if` without `else` and a `for` are the statements here, not the expressions of §9.3 and §9.4, if each branch or body in them is a
    call or a statement: `x => if x > 0 then writeln(x)`. A value that a call gives is then `E0502`, as in any statement. With
    another value in it, it stays an expression, `E0300`.
  - Where the procedure can't fail, a call that gives something is `E0300`, also as a branch.
  - A value that isn't needed is dropped as in a statement (§7.9), with `_ :=` before the whole
    body: `each(lines, line => _ := puts(line.toCString()))`.
  - The body can also be another statement that fits on one line: an assignment, `assert`, `pass`, or an `if`, `for` or `while` with
    one simple statement (§7.2) in it. A block is `E0040`, and so is `return`:
    ```pascal
    ns.change((var n) => n := n * 2)
    ns.change((var n) => if n < 0 then n := 0)
    ```
  - A statement gives nothing, so it stands for a procedure type only (`E0300` for a function type), also
    for one that can fail, where it is success. In parentheses, or anywhere else in an expression,
    `_ := ...` is `E0040`. The `E0300` for a body that gives a value names it, with a fix.
  - This holds for lambdas only. The name of a procedure that can't fail has another type than
    that of one that can, and is `E0300` there.
- The types of the parameters come from the function type that is expected, so a lambda can
  only stand where one is (`E0806`), with as many parameters (`E0807`). That is also the element
  type of a list or the value type of a map where the literal is expected as one, as the type of
  a variable, a parameter, a result or a field: `notifyAll([m => m <> "", m => m = "x"])` for a
  `List[function(String): Boolean]`. `E0806` says what to give a type: the variable, the list or
  the map that the lambda is in.
- `var` in a function type goes for one parameter, the type after it: `function(var T, U): V`.
  `procedure(var T)` and `procedure(T)` are different types, and one is `E0300` where the other
  is expected.
  - A routine whose first parameter is `var self: T` has the type `procedure(var T)`, and is
    given by its name as any other.
  - In a lambda too each parameter has its own `var`: in `(var a, b) => ...` only `a` can be
    changed. It has `var` where the function type has it, and nowhere else (`E0837`, with a fix).
  - A `var` parameter always stands in parentheses: `(var n) => ...`. `var n => ...` is `E0040`,
    with a fix.
  - The argument in a call of such a value follows the rules of §6.3.
- If the result of that type is a type parameter that isn't known yet, as the `K` of
  `sort(key: f)`, it follows from the body, and from the `None` or `Err` of each `try` in it
  (§4.7). A function type gives a value, so a body that gives nothing, as a call of a procedure,
  is `E0306` there, which names the type; a lambda that only does something goes where a
  procedure type is.
- A body that is a condition names the value of a variant with `is` as the condition of an `if`
  does (§9.1): the `is` is the whole body or an operand of `and` in it, and the name is seen by
  the operands after it. `shapes.count(s => s is Some(Circle(c)) and c.radius > 1.0)` counts
  the circles that are larger. Under `or` or `not` it is `E0809`.
- `try` in the body leaves the lambda (§9.2).
- The variables that it has copies of can't be changed in it (`E0341`).
- A lambda that uses no variables costs no more than a routine with a name.
- No function is `Sendable`, as its type doesn't say what it keeps. One goes to another worker only
  as the argument for a `sendable` parameter (§11.2).
- A generic routine is a value only with its type arguments: `apply(max[Integer])`.
- A routine that the compiler supplies and a function of C are values too: `let root: function(Real):
  Real := sqrt`. Some can only be called (`E0841`): `addr`, `cast` and `ofHandle`, which need an
  `unsafe` routine around them, `toCString`, whose result lasts as long as the block with the call, and a
  C function with `...`.

### 4.12 Generic types

A type can have parameters, types or constant numbers, which are given where it is used:

```pascal
type
    Stack[T] = record
        items: List[T]

    Matrix[T, Rows: Integer, Cols: Integer] = record
        cells: Array[T, Rows * Cols]

var names: Stack[String] := Stack(items: [])
var turn: Matrix[Real, 3, 3] := Matrix(cells: filled(0.0))      { nine cells }
```

§8 says how generic types and routines are compiled.

**Details**

A constant argument, the number that is given for a constant parameter:

- It is an integer literal, a constant whose value is known when the program is compiled (§5.1), a
  constant parameter, or `+`, `-`, `*`, `div`, `mod`, `and`, `or`, `xor`, `not`, `shl` or `shr` on
  those: `Array[T, Rows * Cols]`, `Array[Byte, 2 * Side]`. Anything else is `E0324`, as are a number
  that has no value (`4 div 0`, or beyond an `Integer`) and one that doesn't fit the type of its
  parameter.
- A constant parameter is of an integer type (§4.1), mostly `Integer`. In a computation only
  `Integer`s can stand.
- An `Array` can't have fewer than 0 elements (`E0324`). Where the number follows from the
  parameters of a routine, as in `Array[T, N - 3]`, that is found where the parameters are known: at
  the call, or in the body when the program is built.
- Two types with a number in them are one type if the numbers are equal: `Array[Real, 2 * 3]` is
  `Array[Real, 6]`. While a parameter in them isn't known, they are if they are written the same:
  `N * 2` isn't `2 * N`.
- A list literal is no `Array` whose length is still a parameter (`E0300`), as it has one number of
  elements: `filled(x)` makes one.

### 4.13 C types (interop only)

The unit `C` has the types that C has, for calling C libraries (§10):

| Pasthon | C |
|---|---|
| `CInt` = `Int32`, `CUInt` = `UInt32` | `int`, `unsigned` |
| `CLong` = `Int64`, `CSize` = `UInt64` | `long`, `size_t` |
| `CDouble` = `Real`, `CFloat` = `Real32` | `double`, `float` |
| `CChar` = `Int8` | `char` |
| `CString` | `const char*`, text that ends with a NUL |
| `Ptr[T]` | `T*` |
| `Pointer` | `void*` |

| Written | Is | Only in `unsafe` (§10.4) |
|---|---|---|
| `NullPointer` | the null pointer, a `Pointer`, `Ptr[T]` or `CString` as expected | no |
| `isNull(p)` | whether a `Ptr[T]`, `Pointer` or `CString` is null | no |
| `sizeOf[T]()` | the bytes of a `T` in C, as `sizeof` | no |
| `xs.lend(p => f(p))` | the elements of a list of numbers as a `Ptr[T]`, while the lambda runs | no |
| `xs.lendTo(p => f(p))` | the same, for an `f` that gives nothing | no |
| `deref(p)` | what a pointer points to, to read and to write | yes |
| `addr(var x)` | the address of a variable, a `Ptr[T]` | yes |
| `cast[T](x)` | a pointer or an integer as another type | yes |

**Details**

Pointers:

- A `Ptr` or a `Pointer` can be null, and nothing keeps what it points to.
- `NullPointer` is a constant of each pointer type: of the one that is expected, and a `Pointer`
  where none is (`let p := NullPointer`). It is what C takes as "none", as an argument, a field
  of a C record or the end of the arguments of `...`. `cast[Pointer](0)` outside `unsafe` is
  `E0902`, which names it. Other pointers aren't constants (`E0819`).
- `sizeOf[T]()` is the size of a `T` in C's memory: of a number of C's, a C record (§10.5) or a
  pointer, for a C library that takes a struct with its size.

Lists as C arrays:

- `xs.lend(use)` gives C the elements of `xs`, a `var` list of `Byte` or of a number type of
  C's, without a copy: `use` gets a `Ptr[T]` to the first, and gives what the call of C gave,
  `let written := samples.lend(p => sfWritefFloat(sound, p, frames))`. The elements are packed
  as in a C array (§4.1). C may read them and write others in their places; how many there are
  stays the same. A list that another variable holds too is copied first, as for any change: so
  `use` doesn't name the list itself.
- The pointer is only good while `use` runs. Kept for later, it points to memory that may be
  gone or another list's.
- `addr` takes a variable, or a field of a C record that is in a variable (§10.5), of a type
  that C knows (§10.1). The pointer holds as long as the variable is in scope and isn't
  assigned: assigning a variable with a C record may move its bytes.
- Of an `Array[T, N]`, `addr` gives a `Ptr[T]` to the first element, as C passes arrays:
  `pipe(addr(var p.ends))`. An `Array` in a variable has 8 bytes for each element, so it can go
  to C only if `T` has 8 bytes in C: `Integer`, `Int64`, `UInt64`, `Real` and pointers. Others
  go as a field of a C record (`E0901`).

Integers of a given size:

- `Int8` to `UInt64` are checked as `Integer` is: arithmetic that leaves the range of the type
  panics (`P0002`) in a debug build and wraps in a release build. So is a conversion,
  `Int32(x)`. `Bits8` to `Bits64` wrap in both, and their conversions keep the bits (§4.1).
- `cast[T](x)` cuts off what doesn't fit, without a check.

### 4.14 Iterators

An iterator gives the items of something one by one. What has one is an `Iterable`: a `for`
loop can go over it, and routines like `sum` and `any` take it.

```pascal
let numbers := [3, 80, 5]
for n in numbers do
    writeln(n)
writeln("{numbers.sum()} {numbers.any(n => n > 70)}")       { 88 true }
```

Every collection is an `Iterable`, and so is an iterator itself. The traits are in `Iterators`:

```pascal
type
    Iterable[J] = trait
        function iter(self): J

    Iterator[T] = trait
        function next(var self): Option[T]

    FallibleIterator[T, E] = trait
        function next(var self): Result[Option[T], E]
```

`iter` gives the iterator, a record with the place where it is, and its `next` gives the next
item, or `None` at the end. With a `FallibleIterator` an item can fail to be read, as with one
of a file or an archive.

**A type of a program** is an `Iterable` as soon as it has an `iter`. Often that is the one of
a field:

```pascal
type
    Team = record
        name: String
        members: List[String]

function iter(self: Team): ListIterator[String]
    return self.members.iter()

for member in team do
    writeln(member)
```

It can also have an iterator of its own:

```pascal
type
    Countdown = record
        left: Integer

function next(var self: Countdown): Option[Integer]
    if self.left = 0 then return None
    dec(var self.left)
    return Some(self.left + 1)

for n in Countdown(left: 3) do
    writeln(n)                       { 3, 2, 1 }
```

That makes `Countdown` an `Iterator[Integer]`, and so an `Iterable` too.

**What `for` can go over:**

| `e` in `for x in e do` | Gives |
|---|---|
| `List`, `Array`, `Set`, `BitSet` | the elements |
| `Map` | the keys |
| `String` | the `Char`s |
| an enum type, `for c in Color do` | all members, in order |
| any other `Iterable` | the items of the iterator that its `iter` gives |
| an iterator | its items |

An enum type is no value, so it isn't an `Iterable`. Numbers have a `for` of their own,
`for i := a to b do` (§7.5).

**Two or more loop variables** are the fields of the items, in the order in which their record
declares them. `_` skips one:

```pascal
for key, value in stock do                    { Entry[K, V] }
for i, line in lines.indexed() do             { Indexed[T] }
for name, _, age in people do                 { the second field isn't needed }
```

**The routines of `Iterators`** take any `Iterable`. Some give an iterator, which does nothing until
its items are asked for, and others go through the items to the end. So work on items is put
together with the dot:

```pascal
let many := lines.skip(1).take(100).any(line => line = "")
let total := numbers.sum()
```

They go over `lines` itself, as `for` does, so no `iter()` is needed before them:
`lines.iter().skip(1)` means the same, and gets warning `W0814` with a fix that leaves the
`iter()` out. It is for where an iterator itself is wanted: in a variable, or for a routine
that takes an `Iterator`, as `count()` without a test.

| Gives an iterator | Of |
|---|---|
| `xs.take(n)`, `xs.skip(n)` | the first `n` items, or all but those |
| `xs.indexed()` | an `Indexed[T]` for each, with fields `index` and `value` |
| `xs.reversed()` | the items from the last to the first, of a `List`, an `Array` or a `Deque` (a `Sequence`) |
| `zip(a, b: b)` | a `Pair[A, B]` for each two, with fields `first` and `second`, until one ends |
| `xs.iter()` | the items of `xs`; the `Char`s of a string |

| Goes through it | Gives |
|---|---|
| `xs.collect()` | a `List[T]` |
| `xs.toSet()` | a `Set[T]`, each item once; `T` is `Hashable` |
| `xs.sum()` | their sum, of an `Integer` or a `Real` |
| `it.count()`, of an iterator only | how many there are; a collection has `length()` for that |
| `xs.count(f)` | for how many of them `f` holds |
| `xs.any(f)`, `xs.all(f)` | whether `f` holds for one of them, or for all |
| `xs.find(f)` | the first for which `f` holds, an `Option[T]` |

There is no `map` or `filter`, because a `for` expression (§9.4) does both:
`for x in xs do if x > 0 then double(x)`.

**Details**

What the loop does:

- `for x in e do <body>` is:
  ```pascal
  var it := e.iter()
  while true do
      case it.next() of
          Some(s):
              let x := s
              <body>
          None: break
  ```
- It goes over the collection as it was at the start. Changing the collection in the body
  copies it (§4.6), and the loop goes on over the old one.
- The `iter` of an iterator gives the iterator itself. So a loop goes over a copy of it: after
  `for x in it`, `it` is where it was. An iterator that takes its items from another one calls
  `self.source.next()` instead of looping over it.
- `for x in e.iter() do` is the same loop as `for x in e do`, and gets warning `W0814`.
- The `iter` is that of the unit of the type (§4.10). A type without one is `E0350`.
- A `List`, an `Array`, a `String` and an enum type are gone over by the compiler itself, without
  an iterator.
- Each loop is compiled for the type of its iterator, so `next` is a direct call. The iterators
  of the table above allocate nothing.

Items that can fail:

- The `next` of a `FallibleIterator` gives `Ok(Some(x))` for an item, `Ok(None)` at the end and
  `Err(e)` if reading fails.
- The loop over one is a `try for` (§7.5), or a `for` expression that gives a `Result` (§9.4).
  An `Err` ends it, and the loop variable is the item itself. The rest of this section holds
  for it, but the routines in the two tables need items that can't fail.

Loop variables:

- `for _ in e do` gives the item no name.
- There are as many as the record has fields. Items that are no record, or have another number
  of fields, are `E0351`. A field that is private to another unit can only be skipped
  (`E0321`).

Where `W0814` is given:

- Only where the program stays the same without the `iter()`: the same routine is called, for
  items of the same type. There is none where the type has a routine or a field of that name
  that goes first, where the routine asks more of its argument than an `Iterable` or gives it
  back.
- In generic code over a `Bag[T]` there is none either if there is an `iter` for some `Bag`
  beside that for any, as that one may be meant where `T` is known (§8.2).

Generic code:

- A routine that takes anything with items asks for both traits, and then goes over it with a
  `for`. What is given for `C` tells the rest (§8):
  ```pascal
  function longest[J: Iterator[String], C: Iterable[J]](self: C): String
      var best := ""
      for s in self do
          if s.byteLength() > best.byteLength() then
              best := s
      return best
  ```
- One with the bound `I: Iterator[T]` takes an iterator only, to call its `next`. For a
  collection the error has a fix that writes the `iter` (`E0700`, or `E0511` if there are
  overloads).
- A type can have a routine of its own with the name of one of these, as a tree that can
  `find` something without going through all items. That one goes first (§6.7).

---

## 5. Declarations

### 5.1 Constants

A `const` section gives names to values that never change. The type follows from the value, or
is written after the name, as for `let` and `var` (§5.2).

```pascal
const
    MaxCount = 1000
    Tau = 2.0 * Math::Pi
    Origin = Point(x: 0.0, y: 0.0)
    Weekdays = ["mon", "tue", "wed", "thu", "fri"]
    Signature: List[Byte] = [137, 80, 78, 71]
    Digits: BitSet[Byte] = [48..57]
    Missing: Option[Integer] = None
```

The value is any expression that uses only constants and routines. `const` sections are at top
level; in a routine, `let` does the same (`E0202`).

A written type is the type that the value is expected to have, as that of a parameter is for its
argument. So it is for a value that isn't of that type by itself: a number of another width, a
list of them, a `Set`, an empty `Map`, a `BitSet` with its ranges, and a variant where the
constant is of its union (§4.7). A value of another type is `E0300`.

**Known when the program is compiled** is the value of a literal, an enum member, a constant whose own value is known so, a field
of a member that is (§4.3), operators and conversions (`Byte(Size)`) on these, and a text with such whole numbers, Booleans, characters and texts in its
placeholders (`"{Name}-{Size}"`). A call of a routine isn't, also if it could be
worked out. This is what a `case` label (§7.6), the argument of a directive (§5.3) and a number in a type (§4.12) have to be.

**Data that is loaded once.** As the value can call a routine, a constant can hold what the program reads
when it runs. It is loaded at its first use, once, and every routine and every worker reads that one value:

```pascal
const
    { The presets, or why they can't be read. }
    export LoadedPresets = loadPresets()          { a Result[Presets, String] }
    export AllPresets = LoadedPresets.value()

function loadPresets(): Result[Presets, String]
```

A program that has to know at start whether that went well asks there, before anything uses `AllPresets`:
`if LoadedPresets is Err(e) then ...`. That also loads it then.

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

- What is known when the program is compiled needs no making. Anything
  else (a call, a list, map or record, text with other placeholders) is made when the constant is
  first used, and kept. So a table costs its construction once, however many routines use it,
  and a function in the value runs at most once. If a panic ends it, and `calm` catches that, the next use makes it again.
- With several threads (§11.2), the first one that uses a constant makes it, for all of them;
  another that needs it meanwhile waits. If making it waits for a thread that needs that same
  constant, the program panics (`P0015`). A constant that holds a `ref` or a function is
  made in each thread that uses it, and released at that thread's end.
- A constant whose value can be known when the program is compiled, but that has none, is `E0300`:
  `Bad = 1 div 0`, `Over = Int32(2000000000) * 4`. What `and` and `or` don't compute doesn't count.
- An embedded file is data in the executable, and using it costs nothing.
- Changing a copy of a constant leaves the constant as it is, as for any value (§4.6).
- When the program ends normally, not by `halt` or a panic, the constants that were made are
  released, the last one first. That runs the destroy hooks of the resource records in them
  (§11.1).

What a constant can hold:

- Nothing in it may be a `ref`, `Weak`, `Ptr` or `Pointer` through which a value could be
  changed (`E0819`), because every routine would then share and change it. A `ref` to a
  `const record` (§11.1) is allowed, as its fields never change.
- A function in it is written there, as a routine's name or a lambda: `[twice, x => x + 1]`. What a
  function keeps doesn't show in its type, so one that a call gives, as `counter()`, is `E0819` too: it
  could keep a `ref`. So is a lambda that keeps such a thing. The call itself is free to do anything
  and use any function: only what it gives counts, so data from a file is fine.
- So a constant never changes, with all that is in it, however deep.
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
  - Reading a variable uses it, and so does passing it as `var`. Assigning to it doesn't, but
    for the name of a `var` label, which is a place in another value (§7.6).
  - The variables of `for ... in` and the names in `case` labels count too (the fix writes
    `_`), but not yet the counter of `for i := a to b`, which can be `_` too: `for _ := 1 to 3 do`.
  - Under `pst run` and `pst test` and in the language server it is warning `W0206` instead,
    so that a program that is being written can run. `pst check` and `pst build` make it an
    error.

### 5.3 Directives

A directive is data on a declaration, for tools, generators and the compiler to read: what
Java calls an annotation, and C# and Delphi an attribute. It is only a mark: what reads it acts on
it. The compiler does so for the directives of `System`, and a tool or generator for your own.
It is checked like the rest of the program, and written in front of the declaration, as
`deprecated` is here:

```pascal
deprecated("use findPurchase")
export function purchase(id: Integer): Option[Purchase]
```

**The compiler's directives** are declared in `System`:

| Directive | On | Does |
|---|---|---|
| `deprecated(message: String := "")` | type, field, enum member, constant, routine | a use from another file is warning `W0804`, with the message |
| `embed(path: String)` | constant | gives it the contents of a file (§5.1) |
| `symbol(name: String)` | external routine | its name in C (§10.1) |
| `linkStatic(libraries: List[String])` | program | links these C libraries into the executable (§10.1) |
| `runPath(paths: List[String])` | program | says where the executable looks first for its C libraries (§10.1) |
| `anyOrder` | parameters declared together | they mean the same in any order, so a call needs no names for them (§6.4) |
| `sendable` | parameter | its function goes to another worker, so the arguments for it are checked (§11.2) |
| `frozen` | `let` | many workers read its value without copying it; it is never freed (§11.2) |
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
    reflect export Purchase = record
        jsonKey("purchase_id") export id: Integer
        jsonKey("item_count") export count: Integer := 1

get("/purchases/\{id}")
deprecated("use findPurchase")
export function purchase(query("max") limit: Integer): Result[Purchase, String]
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
  trait's or an external one), `parameter`, `let` and `test`. Without brackets it can go on
  anything. `frozen` is declared without them until a release knows the kind `let`; the compiler
  takes it on a `let` only.
- A parameter is a value (no `var`, `self` or `...`) of a number type, `Boolean`, `Char`,
  `String`, an enum, or a `List` of these. It can have a default.
- A parameter or a kind that a directive can't have is `E0828`. Its name can't be a keyword.
- No unit can declare a directive with the name of one of `System`'s (`E0113`). The compiler
  knows those eight by their declarations in `System`, and has no others.

Using one:

- It is `name`, `name(args)` or `Unit::name(args)`. The arguments are written as in a call:
  first those by position, then those by name, and one with a default can be left out.
- An argument is known when the program is compiled (§5.1), or a list of such values (`E0817`).
- `E0826`: arguments that don't fit the parameters. `E0827`: a directive twice on one
  declaration. `E0816`: one on a declaration of a kind that it isn't for.
- `@get("/x")` and `[Get("/x")]`, as other languages write it, are `E0814`, with a fix to
  `get("/x")`. An `@` before a value, `let p := @n`, is no directive but `E0006`, and the message
  names `addr(var x)` (§10.4).

Where it stands:

- On a unit or program (before `unit` or `program`), a type, a field, an enum member, a
  constant, a routine, a routine of a trait, a parameter, an external declaration, a `let` and a
  test. A variant of a union has its directives at its record. A `var` and statements have none.
- First on the line of the declaration, before `export` and `unsafe`:
  `(Small, deprecated Medium, Large)` for a member. A `let` has them only there:
  `frozen let presets := loadPresets()`.
- Or on lines of its own directly above, with the same indentation, wherever no statement can
  stand: everywhere in a unit, and in a program in `type` and `const` sections, records,
  traits and `external` blocks.
- A line above a `let` is a call, and so is one above a routine or test at the top level of a
  program (§3.3). So there the directives stay on the line of the declaration. A line with only directives there is
  `E0815`, with a fix that joins the lines. A name alone there that means nothing is
  `E0047`, which says that it is an unknown directive.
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
  offers directives outside the bodies of routines, and in them those for a `let`, and go to
  definition, references and rename know them.
- The formatter keeps them on the line of the declaration while that fits. In a routine it
  first breaks the parameter list, one parameter per line. Only if the line up to the `(` is
  still too long, it puts the directives above it, one per line, except at the top level of a
  program (§15.3).

---

## 6. Functions and procedures

### 6.1 Syntax

A `function` gives a value, a `procedure` only does something.

```pascal
function average(self: List[Real]): Real
    requires self.length() > 0
    return self.sum() / Real(self.length())

procedure greet(name: String, greeting: String := "hello")
    writeln("{greeting}, {name}")
```

**A procedure that can fail** says so after its parameters, with an `Err` of the type of its
error:

```pascal
procedure save(self: Doc): Err[String]
    if self.locked then return Err("{self.path} is locked")
    let f := try create(self.path)
    try f.write(self.text.toBytes())

try doc.save()
```

It has succeeded when it gets to its end, or to a `return` alone, and has failed with
`return Err(x)` or a `try` that returns (§9.2). What a call gives is a `Result[Done, String]`
(§4.8), which the caller handles as that of any routine that can fail.

After the name come, in this order: type parameters in brackets (§8), the parameters in
parentheses, for a function `: ` and the type of its result, and for a procedure that can fail
`: ` and its `Err`. The body is an indented block,
which may start with `requires` conditions (§6.5).

**Details**

- A function returns a value on every path (`E0501`).
- The result of a function can't be ignored, nor that of a procedure that can fail (`E0502`).
  `_ := f(x)` says that it isn't needed (§7.9).

A procedure that can fail:

- Its type is `Err[E]`, or an alias of one, and nothing else (`E0509`). `E` can be any type,
  also a union of errors (§9.2).
- It returns only an `Err`, and not `Ok(Done)` or a whole `Result` (`E0503`): for a
  `Result[Done, E]` that it has, `try r` returns the `Err` in it.
- `procedure(T): Err[E]` and `function(T): Result[Done, E]` are one type (§4.11), and the two
  forms meet the same routine of a trait (§4.10).
- A function whose result is written as `Result[Done, E]`, or as an alias of one, is `E0517`, with a
  fix that makes it such a procedure, and so is the routine of a trait and a function type.
  A function that gives a `Result[T, E]` stays one where its `T` becomes `Done`.
- A routine of C can't have the form (`E0901`, §10.1).

### 6.2 Parameters

A parameter is a variable of the routine that starts as the argument. If it is declared with
`var`, it is the variable of the caller itself.

```pascal
procedure split(seconds: Integer, var minutes, rest: Integer, size: Integer := 60)
    minutes := seconds div size
    rest := seconds mod size

var m := 0
var s := 0
split(135, var m, var s)                   { m is 2, s is 15 }
```

| Declared | Is | In the caller |
|---|---|---|
| `x: T` | a copy, which the routine can change | nothing changes |
| `var x: T` | the variable that was passed | it changes |
| `x: T := v` | a copy, or `v` if no argument is given | nothing changes |
| `a, b: T` | two parameters that play the same part | as declared |
| `self: T`, `var self: T` | what the routine is about; it is called with the dot (§6.6) | as without the name |

Since a value parameter is a copy, a routine that gives a changed copy changes its parameter
and needs no second name:

```pascal
function withVertex(self: Graph, way: Way): Graph
    self.ways.add(way)
    return self
```

**Details**

- A parameter with a default can stand before one without. Its default is then only used in a call that names
  the arguments after it: with `procedure q(a: Integer := 3, b: Integer)`, `q(b: 2)` does, and `q(2)` lacks `b` (`E0512`).
- Names before one type, `a, b: T`, say that they are *interchangeable*, as in
  `function max[T: Ordered](a, b: T): T`. A call then needs no names for them (§6.4). `var`
  goes for all of them: `procedure swap[T](var a, b: T)`.
- A parameter of a lambda can be changed only if it is a `var` one (`E0341`, §4.11).
- A `var` that only copies a value parameter which isn't read after it gets warning `W0803`
  from `pst check`, with a fix that removes the copy. One whose start is still read,
  `var i := start`, doesn't.
- A `var` that only copies a list, map, set or record from a field of a `var` parameter or
  variable, `var buffer := self.buffer`, is changed and then put back, `self.buffer := buffer`, gets warning `W0821`: while it changes
  the value has two holders, so each change copies it. The field itself can be changed, and passed
  as `var self.buffer`, also to a routine called on another field of `self`. The fix takes both
  lines away and writes `self.buffer` for `buffer`. Only where the routine's body itself has both
  statements, nothing between them leaves (`return`, `try`, `break`, `continue`, `halt`) or uses
  the variable whole or the field otherwise, and the copy isn't read after it is put back.
  `W0821` also says it of what a variant holds: `if o is Some(l) then`, `var x := l`, and later in that branch
  `o := Some(x)`. `Some(var l)` names its place (§7.6), and the fix writes that. Of `var x := o.value()`, put back in the same way, it
  has no fix, as that panics on `None`.

### 6.3 Call-site `var`

A call shows what it may change: an argument for a `var` parameter has `var` too.

```pascal
swap(var a, var b)
inc(var count)
```

The one exception is what stands before a dot. A routine declared with `var self: T` is called
`xs.add(3)`, and its name says that it changes something (§2.5, §6.6).

What is passed as `var` has to be a place that can be changed: a variable, or a field or
element of one.

**The arguments of one call mustn't get in each other's way.** The compiler finds that:

| Written | Is wrong because | Instead |
|---|---|---|
| `swap(var p, var p.x)` | one place is inside the other (`E0523`) | |
| `swap(var xs[i], var xs[j])` | `i` and `j` may be equal (`E0523`) | `xs.swapItems(i, j)`, with a routine that takes the list |
| `put(ui, ui.label("x"))`, where `label` changes `ui` | the first argument is read before the change (`E0525`) | `let l := ui.label("x")`, then `put(ui, l)` |
| `inc(var counts[try find(xs)])` | the `try` could leave halfway (`E0524`) | `let k := try find(xs)`, then `inc(var counts[k])` |

**Details**

All of this goes for what is before the dot of a `var self` routine as well.

The order:

- First the value arguments are evaluated, then the `var` places, both in the order of the
  parameters. That is so too when the arguments have names and stand in another order:
  `f(b: say(2), a: say(1))` says 1 first. So `p.items.add(p.items.length())` reads the length
  before the list changes.

The type of a place:

- It is that of the parameter as it is (`E0300`). Nothing is converted, so where a union is changed
  (§4.7) a variable of one of its variants is refused: with `var a := Circle(r: 1.0)` a
  `procedure square(var s: Shape)` could leave a `Rect` in `a`, whose type is `Circle`. Declare it with
  the union, `var a: Shape := Circle(r: 1.0)`; the fix does so for a variable without a type.

How a place is passed:

- A whole variable is passed by reference.
- Any other place, `p.x` or `xs[i]`, is copied in before the call and back after it. Its index,
  and a `ref` on the way to it, are evaluated once for both: `xs[next()].add(x)` calls
  `next` once.
- Where no program can tell the difference the compiler *moves* the value out instead of
  copying it. So `p.items.add(x)` and `p.items.add(Item(at: p.items.length()))` are O(1), and
  don't copy the list. It does so also when another `var` place of the call is in the same
  variable, `put2(var q.a, var q.b)`, but not when
  - another `var` place reads the variable for more than to name its own place:
    `var q.b[q.a.length()]` could find `q.a` empty; or
  - the place is in what a `ref` refers to, `r.items` with `r: ref T`, and the routine may
    reach that through an argument: one whose type can hold a `ref` or `Weak` to the type of
    the place, or a function, since a lambda may have captured one. For the same reason the
    place is copied if what is called is a function value itself. There are no other ways to it,
    as there are no global variables. A routine that, with what it calls, uses nothing that a
    `ref` refers to doesn't reach it either, whatever its arguments can hold.
- All that a `ref` refers to, `deref(r)`, which is also what `r.up()` passes (§6.6), isn't even
  moved then: the routine works on it where it is.

Separate places (`E0523`):

- The `var` places of one call aren't the same variable, field or element, and none is inside
  another.
- This is checked when the program is compiled, so where it can't be known, the worst is
  assumed. Any two elements of one collection may be the same. Any two `ref`s to a `T` may
  refer to the same one, so that `swap(var deref(a), var deref(b))` and
  `move(var a.pos, var b.pos)` are errors if `a` and `b` are both a `ref T`.

Reading what a later part changes (`E0525`):

- A value argument can't read a place that a later value argument changes, by a call in it that
  takes the place as `var`. The places are compared as for `E0523`, so `p.x` and `var p.y` are
  separate, and two places behind a `ref T` may be the same.
- The other way round is allowed: `f(g(var x), x)` reads `x` after the change.
- So it is for the operands of an operator, `x + bump(var x)`, the placeholders of a text, `"{x} {bump(var x)}"`, and the items of
  a list, which are computed from left to right. A `let` before it says which value is meant.
- `and` and `or` are free: `at < stop and take(var at)` says itself what comes first.

`try` in a `var` argument (`E0524`):

- The places that were bound before it would be left empty.

### 6.4 Named arguments

An argument can be given by the name of its parameter. Where two arguments in the parentheses
have the same type, it has to be, so that they can't be mixed up.

```pascal
function replace(self: String, target: String, replacement: String): String
let other := word.replace("o", replacement: "0")
let wrong := word.replace("o", "0")   { E0530: 'replacement' has the same type as 'target' }

procedure copyFile(self: Path, newPath: Path): Err[String]
_ := a.copyFile(b)               { one argument in the parentheses: no name }

function max[T: Ordered](anyOrder a, b: T): T
writeln(max(x, y))               { they mean the same in any order, so no names }
```

**Details**

Giving names:

- Any argument can have its name: `item.restock(amount: 5)`. Those without a name come first.
- Each parameter gets one argument.
- For a `var` parameter it is written `name: var place`.

When a name is needed (`E0530`, with a fix):

- Of the parameters with one type every one but the first needs its name. It makes no difference
  whether they are declared together: `a, b: T` is the same as `a: T, b: T`.
- `anyOrder` (§5.3) in front of parameters that are declared together says that they mean the same
  whichever way round they are given, as those of `max`, `sameRef` and `equals`. They need no names
  between them. On a single parameter it is `E0816`. It is a promise to the reader: nothing checks it.
- An argument behind one with a name needs its name too, so the fix names the rest of the call.
- A call of a C routine that takes any more arguments (`...`, §10.1) needs none, as nothing without
  a name can follow one.
- `self` (§6.6) doesn't count, also a `var self`: its argument is before the dot, where it can't
  be mixed up with those in the parentheses. So `line.find("=")` needs no name, for
  `find(self: String, part: String)`. It is the same for a routine of a trait, and for a
  call without the dot.
- A `var` parameter and one that isn't need no names between them, as the call shows `var` for
  one of them: `copyInto(var all, some)`.
- A variable with the name of the parameter needs no name: with `vec2(x: Real, y: Real)`,
  `vec2(x, y)` is right, and `vec2(y, x)` is `E0530`.
- The types are compared as they are declared, before type parameters are filled in.

### 6.5 Contracts

`requires` says what a routine expects of its arguments. A call that breaks it is a mistake in
the program, and panics (`P0010`).

```pascal
function text(self: Parsed, name: String): Option[String]
    requires self.declares(name)
    return self.values.get(name)
```

It is checked when the routine is entered, in debug builds only. An `assert` (§7.10) is checked
in every build. Which of the two to use depends on who breaks the condition:

| Broken by | Write | Because |
|---|---|---|
| how the program is written: an option that was never declared, a call after `close` | `requires` | running the program in a debug build finds it, and a release build loses no time on it |
| the data: a divisor, a size read from a file, a date, the width of the terminal | `assert` | tests miss it, so it tends to happen in the release build |
| anything, where `unsafe` code or the end of a loop relies on it | `assert` | without it there would be undefined behaviour |

The standard units and the libraries do so too.

**Details**

- There can be more than one `requires`. They are the first lines of the body.
- A condition on the result is an `assert` before the `return`.
- Without its `requires`, a routine in a release build may fail later and in another way, but
  still with a panic, an error or a wrong result, and not with undefined behaviour.

### 6.6 Uniform function call syntax (UFCS)

Routines stand on their own, and aren't part of a type. One that is about a value is called
with the value before a dot:

```pascal
function area(self: Circle): Real
    return Pi * self.r * self.r

procedure grow(var self: Circle, by: Real)
    self.r := self.r + by

var c := Circle(r: 1.0)
c.grow(0.5)
writeln(c.area())
```

**The declaration decides how a routine is called.** If its first parameter is named `self`,
the call has the dot, and if it isn't, the call hasn't:

| Declared | Called |
|---|---|
| `function name(self: Path): String` | `p.name()` |
| `procedure push[T](var self: Stack[T], x: T)` | `s.push(3)` |
| `function pop[T](var self: Stack[T]): Option[T]` | `let x := s.pop()` |
| `procedure relink(self: ref Node, other: ref Node)` | `n.relink(m)` |
| `function common(a, b: Path): Option[Path]` | `common(a, b)` |
| `function deque[T](): Deque[T]` | `deque()` |

So there is one way to call each. The other way is `E0516`, with a fix.

**Through a `ref`.** After the dot, a `ref` finds the routines for what it refers to as well, as
it finds the fields of that:

```pascal
let r := new(Circle(r: 1.0))
r.grow(0.5)                            { works on the circle that r refers to }
writeln(r.area())
```

A routine is first looked for that takes the `ref` itself. Only if there is none does
`r.grow(0.5)` mean `deref(r).grow(0.5)`.

**When to name it `self`.** Always, unless there is no one object that the routine is about:

- It makes a value, or starts from a name or a text to get something else: `deque()`,
  `open(path)`, `localDate(y, m, d)`.
- It takes two or more that are equals: `max(a, b)`, `swap(var a, var b)`, `common(a, b)`.
- It is mathematics, which is written as mathematics writes it: `sqrt(x)`, `abs(x)`,
  `inc(var n)`.
- It writes to the console, `writeln(s)`, or is one of the primitives for memory and C, such as
  `new(x)` and `addr(var x)`.

**What the dot means.** The parentheses tell. `a.f` is the field `f` of `a`, always. `a.f(b)`
calls the routine `f` with `a` as its first argument: it is `f(a, b)`, or `f(var a, b)` for a
`var self`. Only if the field `f` of `a` holds a function, it calls that one.

```pascal
type
    Box = record
        size: Integer
        onClick: procedure(Integer)

function size(self: Box): Integer      { beside the field: b.size, and b.size() }
    return self.size * 2

b.onClick(3)                           { calls what the field holds }
```

**Details**

`self`:

- It is the first parameter and has a type. Elsewhere `self` is `E0052`. In the routine it is a
  name like any other.
- Apart from how the routine is called it changes nothing: the routine meets a trait (§4.10) as
  one with another name would.

`var self`:

- The call doesn't mark it, as the name of the routine says that it changes something (§2.5).
- What is before the dot is a place that can be changed, a variable, or a field or element of
  one (`E0341`, with a fix for a `let`). It is evaluated and passed as a `var` argument is
  (§6.3).
- Changing what a `ref` refers to needs no `var`, as the reference itself stays as it is: `r` can
  be a `let` in `r.grow(0.5)`.
- A routine that changes its `self`, and one that gives a changed copy of it (a function of
  `self: T` that gives a `T`), can't have the same name for one type, as `xs.sort()` wouldn't
  say which of them it is (`E0835`). The one that gives a copy is named `sorted` (§2.5).

Through a `ref`:

- A routine "takes the `ref` itself" if the whole call fits it: the other arguments, and the
  bounds of its type parameters. So one of `self: ref T` for any `T` and one of any `self: C`
  go first, the latter unless `C` has a bound that the `ref` doesn't meet and what it refers to
  does, as with `xs.any(f)` for a `ref List[T]`.
- What the `ref` refers to is then the argument in everything: for type parameters (a `List[T]`
  is found for a `ref List[Integer]`), bounds, `requires` and overloads (§6.7). What §6.3 says of
  `deref(r)` goes for it too, such as `E0523`, `E0524` and `E0525`.
- It goes for what is before a dot only, and only for a routine with `self`. `up(r)` is an error
  (`E0300`), with `r.up()` as the fix.
- A routine of `self: T` has the value from before the call, and keeps it when another reference
  changes what `r` refers to. One of `var self: T` works on what `r` refers to, and at its end
  that is what the routine made of `self`: what another reference changed in it meanwhile is lost,
  as with any `var` argument that isn't a whole variable (§6.3).
- The value stays alive until the call is done, also if the routine lets the last other reference
  to it go: `h.c.up()`, where `up` empties `h.c`.
- It is for one `ref`, as with fields (§4.9). A `Weak` is asked for its `ref` first.

A `ref` that isn't needed (`W0815`): a routine of `self: ref T` gets the warning where `self: T`,
or `var self: T` if it changes it, gives the same program, as far as it is checked together:

- It uses `self` only for its fields, or before the dot of a routine that takes a `T`, or that
  can itself do without the `ref`. The fix changes those of the same file with it; one in
  another file has to change first. A lambda that captures `self`, and `deref(self)`, need the
  `ref`.
- While it works, nothing can reach the same value by another way: not through an argument, a
  field, a function that it is given, or C that calls back. If it only reads, it is enough that
  nothing *changes* the value so.
- No trait asks for a routine of its name, it isn't used as a value, no other routine of its
  name could be meant, and each call has the dot and stays allowed (`E0523`, `E0524`, `E0525`).
- It isn't given for a `ref` of any type, a resource record or a C record.

Where the compiler can't tell, there is no warning. A program that isn't checked with the unit may
use the routine in a way that only goes with the `ref`, as a function value: that is an error
there after the fix.

The wrong form:

- `E0516` goes for every routine, also one of a trait that is called on a value of a type
  parameter: `it.next()` (§8.2).
- A routine whose first parameter is `var` but not `self` can't be called with the dot at all
  (`E0520`, with a fix).
- A call is no error if only the form that it has is possible, or clear:
  - it has type arguments: `pick[Integer](xs, 1)`;
  - the value has a field with the name of the routine that holds a function;
  - the first argument is a literal whose type only the parameter gives, or it is given by
    name;
  - it names the unit, `JsonCodec::encode(x)`, and another unit in use has a routine of `self`
    with that name for the type.

A field and a routine with one name:

- A field that can't be called doesn't count before parentheses, and neither does one that is
  private to another unit. So a private field never hides a routine: `m.keys()` is the routine,
  though `Map` has a private field `keys`.
- If no routine fits either, the message says what the field is, or that it is private. If there
  is no routine of the name at all, the call is an error as a use of the field: `E0307`, or
  `E0321` for a private one.
- A routine can't have the name of a field that holds a function, if it takes the record with
  that field as `self` and both are in one unit (`E0836`, at the routine). The call with the dot
  would never mean the routine.
- Where the field is of another unit, the routine gets warning `W0818` instead: `b.onClick(1)`
  calls the field, and the routine is reached only as `onClick(b, 1)`. It is no error, so that a
  new field of a library doesn't stop a program that has a routine of its name.
- It is the same for a field that a trait promises (§8.2), where the value has the type of a type
  parameter, and for the `value` of a distinct type (§4.4).

Completion in an editor (§15.4):

- After a dot it offers the fields, and the routines of `self`. Those of `var self` are left
  out where the value can't be changed, as for a `let` or a loop variable.
- For a `ref` it offers those of what it refers to as well, with `var self` or not.

### 6.7 Overloading

Routines can have the same name if their parameters have different types. The arguments of a
call decide which one is called:

```pascal
function describe(self: Integer): String
    return "the number {self}"
function describe(self: String): String
    return "the text '{self}'"

writeln(5.describe())                 { the number 5 }
```

If more than one fits, the first of these goes before the others:

1. one that takes the arguments as they are;
2. one for which a variant is converted to its union, or a union to a wider one (§4.7), and of
   those the one whose arguments go through the fewest unions that are variants of others;
3. one for which a number in the source gets another type than `Integer` or `Real` (§4.1);
4. one for which a whole number in the source is a real.

A lambda says by its body which routine is meant: one that gives a value isn't for a routine that asks for a procedure, and
one that gives none isn't for one that asks for a function, if another routine fits.

```pascal
function timed[T](f: function(): T): T
    return f()
procedure timed(f: procedure())
    f()

let n := timed(() => 3 + 4)           { the function }
timed(() => writeln(n))               { the procedure }
```

Within each of them, the least general one goes first:

| | Example, for a `Stack[Integer]` |
|---|---|
| without type parameters | `sum(self: Stack[Integer])` |
| generic | `sum[T](self: Stack[T])` |
| generic, and the first parameter can be any type that has its bounds | `sum[J: Iterator[Integer], C: Iterable[J]](self: C)` |

So a type can have a routine of its own beside the general one of a core unit.

If two are still equal, the one goes first whose calls the other would all take too:

```pascal
function kind[A, B](a: A, other: B): String
    return "any two"
function kind[A](a: A, other: List[A]): String
    return "a list of the same"

writeln(kind(1, other: [2]))          { a list of the same }
writeln(kind(1, other: ["a"]))        { any two }
```

If they are still equal, the one that the file declares goes before one of a unit in `uses` or of
a core unit:

```pascal
uses Shapes                           { exports a describe(x: Integer) too }

function describe(x: Integer): String
    return "order {x}"

writeln(describe(1))                  { order 1 }
writeln(Shapes::describe(1))          { the other one }
```

After the dot of a `ref`, all of this is done for the `ref` itself first, and only if no routine
fits for what it refers to (§6.6).

**Details**

- For the last rule the types of all parameters count, what the bounds of the type parameters ask
  for (`[T: Ordered]` goes before `[T]`), and which arguments can be left out.
- Two that then still fit equally well are `E0510`: two of the file, or two of units in `uses`, which the
  name of the unit tells apart. If none fits it is `E0511`.
- One of a unit in `uses` that fits better, as it takes an `Integer` as it is where that of the file is
  generic, goes before that of the file.
- The routine of the file also goes first as a value, where the function type that is expected fits both
  (§4.11). It doesn't where the code doesn't name it. Two that fit equally well are an error where a type
  has to have a routine, for a trait or in a string (§4.10), and for an operator: `a + b` is the same in
  each unit (§4.4).
- What is expected of the result doesn't choose. Functions that only differ in what they give are
  called with the type before the dot, `Item.read(text)` (§4.10).
- The conversion to a union also counts inside a list or map literal, which is checked against
  the type of the parameter of each candidate.
- In a generic routine the routines that its bounds require are candidates too (§8.2).
- As the routine of the file goes first, one with the name of a routine of a unit in `uses` calls itself where that
  one was meant: a `parse` that gives an `Integer` does so with `Integer.parse(text)`. A routine that calls itself on
  every way through it gets warning `W0822` from `pst check`, which names the unit where there is such a routine.
  - A way that ends before the call is enough for no warning: a `return`, a `try`, an `assert`, `halt`, or a routine
    that has a `halt` in it. A panic of another kind isn't seen as one.
  - `a + b` in the `plus` of its type and `"{self}"` in its `toString` are such calls too. Two routines that call each
    other aren't looked into.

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
else rest.add(n)
```

After such a body the `else` can also go on, on the same line:

```pascal
if n < 0 then writeln("negative") else writeln("positive")
```

The same goes for the body after the `do` of `while` (§7.3) and `for` (§7.5):

```pascal
for x in xs do writeln(x)
while i < n and xs[i] = "" do inc(var i)
```

`if` can also give a value (§9.3), and its condition can take the value out of an `Option` or
another union: `if found is Some(e) then` (§9.1).

**Details**

- The simple statements are a call, an assignment (also `_ := e`), `try e` (§9.2), `return`,
  `break`, `continue`, `assert` and `pass`. Any other there is `E0049`, and so is one that goes on in an
  indented block, as with a `case` expression.
- `repeat`, `test` and routines always have their bodies on the lines below.
- `else` starts a line, or follows a body on the line of its `then`, also as `else if`. After a
  block it starts a line.
- An `else` on a line belongs to the nearest `if` before it that can have it, a statement or an
  expression (§9.3): in `if a then x := if b then 1 else 2` it is that of `if b`, and a second
  `else` there would be that of `if a`.
- `else if` on one line goes on with the same chain and opens no block of its own. An `else`
  with an indented `if` on the next line is a nested `if`, which the formatter rewrites to
  `else if`.
- After an `if` statement on the line of a `case` label, an `else:` on the next line belongs
  to the `case`. On the line of the `if` it is `E0040`.

### 7.3 while

`while` repeats its body as long as the condition holds. The condition is looked at before
each time, so the body may not run at all.

```pascal
while i < n do
    i := i * 2
```

With `is`, a `while` goes on as long as there is something, and its body has it under a name
(§9.1). This is how a queue, or a stream, is emptied:

```pascal
while q.pop() is Some(job) do
    run(job)
```

Where an item may have to stay, look at it first and take it out in the body:

```pascal
while q.peek() is Some(job) and job.size < limit do
    _ := q.pop()
    run(job)
```

**Details**

- What is before the `is` is evaluated again before each turn, and the name is a new one on
  each turn, seen in the body only.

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
| `for x in xs do` | each item of an `Iterable`: a collection, a string, an iterator, a type with an `iter` (§4.14); or each member of an enum type |
| `for k, v in m do` | each item, with its fields as variables: here the entries of a `Map` (§4.14) |
| `try for x in e do` | each item of an iterator whose items can fail to be read |

**`try for`** is the loop over items that can fail to be read, such as those of an archive.
When the next item is an `Err(x)`, the function returns that `Err(x)`, as with `try` (§9.2):

```pascal
try for e in archive.entries() do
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
| `Ok(Some(c)):`, `Ok(None):` | that variant, if what it holds is the variant in its parentheses |
| `Echoing(var e):`, `Ok(Some(var t)):` | that variant, whose place in the value is named `e`: a change of `e` changes the value |
| `else:` | everything that no label fits |

Over an enum, a union or a `Boolean` the labels cover every member, every variant, or `true` and `false`, or there is an `else`.
Over other types there is always an `else`.

For a union, the name in the label is the variant's record, or what a distinct type holds
(§4.4):

```pascal
case shape of
    Circle(c): return Math::Pi * c.r * c.r
    Rect(r):   return r.w * r.h
```

Where a variant holds a union, its parentheses can hold a pattern for that: a variant of it, with
parentheses of its own or without a value. So one `case` tells apart what would take a `case` in
each arm:

```pascal
case readln() of
    Ok(Some(line)): writeln(line)
    Ok(None):       writeln("the end")
    Err(e):         return Err(e)
```

A union that is a variant of another needs no label of its own on the way: as a value of its
variant becomes one of the union around it (§4.7), a label goes down to the variant by itself. With
`FileError = NotAPhoto | Unreadable` and `ImportError = FileError | CatalogError`, the arm
`Err(NotAPhoto(p)):` is `Err(FileError(NotAPhoto(p))):`, and `FileError(e):` stays for the file
errors that the arms before it leave:

```pascal
case importOne(file) of
    Ok(photo):          shown.add(photo)
    Err(NotAPhoto(p)):  skipped.add(p.path)
    Err(FileError(e)):  problems.add(e)
    Err(CatalogError(e)): return Err(e)
```

The name in a label is a copy of what the variant holds, which can't change (`E0340`). With `var`
before it, the name is the place of that in the value: what is done to the name is done to the
variant where it is, and nothing is copied. So a list of effects, each with a long delay line, is
changed in its list:

```pascal
procedure process(var self: Effect, sample: Real)
    case self of
        Echoing(var e): e.put(sample)          { e.samples[e.at] := sample, in this }
        Room(var r): r.combs[0].put(sample)
```

For one variant out of more, `if x is V(v) then` is shorter (§9.1). `case` can also give a
value (§9.3).

**Details**

Arms and labels:

- The body of an arm is one statement on the line of the label, or an indented block.
- Labels that overlap are `E0601`: a range that has a value of another label, and a member or
  a variant that is named twice, `Some(a):` after `Some(_):`.
- A member or variant without an arm, or an `else` that is missing, is `E0602`. For a union
  the message names what is missing as the labels to write, each the shortest that takes it:
  `Ok(None)` where only `Ok(Some(line)):` and `Err(e):` stand, `Err(_)` where no label names
  `Err`.
- An enum's label is the bare member. `Color.Red:` is `E0604`, with a fix.
- A label that names the variant's value has an arm of its own (`E0607`): in `X(x), Y(y):` one
  of the two names would hold nothing.

Patterns:

- In the parentheses of a variant stands a name, `_`, or a variant of the union that it holds, as
  deep as is written: `Err(ParseError(BadSyntax(e))):`. A name is for the value at its place, and
  `_` takes any. A name with a capital is a variant without a value, `Ok(None):`, as no variable
  has one (§2.5).
- A pattern tests variants only. A number, a text or the member of an enum in it is an error
  (`E0040`, `E0603`), and so are the fields of a record, `Circle(r: 3)` or `Pair(a, b)`: the label
  names the value, and the arm compares it or reads its fields.
- The labels are tried from the top, and the first that fits has the arm. `Some(Circle(c)):`
  stands before `Some(other):`, which takes the rest.
- A label that fits nothing, as those before it take all of it, gets warning `W0817`:
  `Some(Circle(c)):` after `Some(_):`, and `Some(other):` after a label for each variant in
  `Some`.
- The variants in a pattern are looked up as those of a label are, each in the union that holds
  it, and may name their unit: `Some(Xml::Node(n)):`.
- A variant of a union that is a variant of the one a label is for goes down through it: the
  label is the one with the unions on the way written out, for what it fits, what it covers and
  what it binds. Where the union has the variant itself, that is the one. Where there are two
  ways down, through two unions that both have the variant, the label is `E0603`, which names
  both written out; one of them is then written.
- What a `case` leaves out (`E0602`) is named with the unions on the way written out:
  `Left(B(_))`.

A name with `var`:

- `var` stands before a name, in a `case` label, after `is` (also with `and` and in a `while`)
  and inside a pattern: `Echoing(var e):`, `if o is Some(var list) then`, `Ok(Some(var t)):`.
  Not before `_` or a pattern (`E0040`).
- What the `case` or `is` looks at is then a place that can change where it is: a `var` variable
  or parameter, `self` of a `var self` routine, the name of another `var` label, or a field or an
  item of a list or map in one of those. A call's result, a `let`, a parameter without `var` and
  what is reached through a `ref` are `E0609`: another `ref` to it could change it while the name
  is known.
- The name is a variable of the variant's type, whose place is in the value: it is read there,
  a change of a field or an item goes there, `var e` passes that place, and `e := Echoing(...)`
  puts a whole new value of the variant there. Nothing of the variant is copied. A copy of the
  value taken before, `let before := self`, stays as it was (§5.2), and what the arm reads of the
  value has the changes.
- While the name is known (in the arm, in the `then` branch and the operands of `and` after the
  `is`, in the body of the `while`), what it is the variant of keeps that variant and its place:
  an assignment to it or to what holds it, and a call that takes one of those as `var` (also
  before the dot), are `E0610`. `self := Room(...)` in `Echoing(var e):` would leave `e` without
  a variant; `self.effects.add(x)` in a label on `self.effects[0]` may move the item. A field
  beside it can change: `self.gain := 0.5`. A call that passes the name and that place both as
  `var` is `E0523`, as for any two places (§6.3).
- The index of an item, and the key of a map's entry, are computed once, when the label is
  tried.

Which type a label belongs to:

- A label is looked up in the type of the value: an enum's among its members, a union's among
  its variants and those of the unions that are its variants, wherever those are declared. So `Node(n):` over a `Tree = Node | Text` is
  `Tree`'s `Node`, also when another unit in `uses` has a `Node` too, or when the unit of
  `Tree`'s isn't in `uses`.
- Only a name that no variant has is looked up as other names are (§3.5), for an alias of a
  variant.
- Over any other value a label is known when the program is compiled (§5.1): `Size:`, `Size + 1:`, `First..First + 9:`. Anything
  else is `E0605`. A conversion gets a name in a `const` first, as `Byte(Size):` would be the variant `Byte` (`E0603`). A name in it is looked up as other names are, and a type parameter of that name hides a constant.
- A union's label may name the variant's unit, also the unit it stands in: `Xml::Node(n):`,
  `Xml::Nothing:`.
- A union with two variants of one name, `Trees::Node | Shapes::Node`, needs the unit: there
  `Node(n):` is ambiguous (`E0110`).
- The variant after `is` (§9.1) follows the same rules.

`W0802`:

- A `case` over a union with two arms, of which one only does `pass`, gets warning `W0802`
  from `pst check`, with a fix that rewrites it to `if x is V(v) then`.
- So does a `case` expression that is an `Option` and has two arms, `None: None` and one that
  gives a `Some(x)`: `if o is Some(v) then x` without `else` is the same `Option` (§9.3). It
  stays a `case` where that `if` would be something else: where the `case` gives a union of
  the program's own that has `None`, where `x` is an `Option` itself, and after a `try`.

### 7.7 break / continue / return / pass

| Statement | Does |
|---|---|
| `break` | ends the loop it is in |
| `continue` | goes on with the next time around of the loop it is in |
| `return`, `return e` | leaves the routine, a function with the value `e`, and a procedure that can fail (§6.1) with success or with the `Err` `e` |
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
defer _ := f.close()
```

**Details**

- It takes one statement, or an indented block.
- Deferred statements run in reverse order: the last one first.
- They run at the end of the block, on `return`, `break`, `continue` and a `try` that
  returns, and on a panic and a `halt` (§12).
- A deferred statement can't leave itself: no `return` or `try` in it, and no `break` or
  `continue` of a loop outside it (`E0507`).

### 7.9 Discarding results

The result of a function, or of a procedure that can fail (§6.1), can't be ignored silently
(`E0502`), nor what a `try` leaves of it (§9.2). `_ := e` evaluates `e` and drops the value.

```pascal
_ := f.close()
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
- `_ := f()` is a statement. The one place where it stands for an expression is the whole body of
  a lambda for a procedure, `x => _ := f(x)` (§4.11).

### 7.10 assert

`assert` checks something that must be true, and stops the program if it isn't.

```pascal
assert count > 0
assert width <= MaxWidth, "{width} is too wide"
```

**Details**

- It panics with `P0020`, in release builds too. The panic quotes the condition, and then the
  message.
- The message is any `String` expression. It is evaluated only when the check fails.
- In a debug build, and so in `pst test`, a condition that compares two values with `=`, `<>`,
  `<`, `<=`, `>` or `>=` shows them too, each as `"{x}"` writes it if it is `Printable` (§4.10).
  Each side is computed once, before they are compared:

  ```
  panic P0020: assertion failed: total(cart) = 12
    left:  14
    right: 12
      at Shop.pst:9:5
  ```

  A value of several lines goes on the lines below its name. Two texts of which one has more
  lines are shown from the first line in which they differ, three lines of each, after the two
  lines before it.
- A variant compared with its union is shown as a value of the union: `Err(no)` and `Ok(5)`.
- A value that isn't `Printable` is shown there, and only there, by what it holds: a record as
  its type and its fields, private ones too, `Point(x: 3, y: 5)`, one without fields as its name,
  `None`, and one of a distinct type as `Meters(3.0)`; a union as the variant it holds; a list or
  set as `[a, b]` and a map as `[k: v]`; a `ref` as `ref` and what it refers to. Inside it, a
  value with a `toString` is written by that, and the others the same way. `"{p}"` and
  `writeln(p)` stay `E0421`. So that no side is too large to read:
  - Records, lists, maps, sets and `ref`s inside each other are shown three levels deep; further
    in, a record is `Point(…)` and a collection `[…]`. A distinct type, as `Some`, adds no level.
  - A list, map or set shows its first 10 items, then `… and 15 more`.
  - A side longer than 100 characters is laid out over lines, what is between its brackets a part
    a line, and so on inside a part that is still too long. Of a side of more than 20 lines, the
    20 from a few before the first line where the two sides differ are shown.
  - Of two sides laid out so, the panic names the path to the first place where they differ,
    `the first difference is at .lines[3].count`, or says that they differ in what isn't shown.
  - Other values, such as a function, are shown as their type: `<function(Integer): Integer>`.

  ```
  panic P0020: assertion failed: Point.parse(text) = Point(x: 3, y: 6)
    left:  Point(x: 3, y: 5)
    right: Point(x: 3, y: 6)
      at Shapes.pst:12:5
  ```
- In an `and` chain each part is checked in turn, and the panic names the part that failed
  (`failed: ...`) and shows its values.
- A release build shows only the condition and the message.
- What to check with `requires` instead, and what to return as a `Result`, is in §6.5 and §12.

---

## 8. Generics

A generic routine or type has type parameters, in brackets after its name. It is written once
and works for every type that has what it asks for.

```pascal
type
    Pair[A, B] = record
        first: A
        second: B

function largest[T: Ordered](self: List[T]): Option[T]
    if self.length() = 0 then return None
    var best := self[0]
    for x in self do
        if x > best then
            best := x
    return Some(best)

writeln("{[3, 8, 5].largest()} {["b", "a"].largest()}")        { Some(8) Some(b) }
```

| Written | Means |
|---|---|
| `[T]` | any type |
| `[T: Ordered]` | a type that has the trait (§4.10), here `<` |
| `[T: Measurable + Named]` | a type that has both |
| `[N: Integer]` | a constant number |

Which types are meant mostly follows from the arguments, or from the type that is expected.
Otherwise they are written in the call: `parse[Integer](s)`.

**The body may only use what the bounds promise.** `largest` can compare with `>` because of
`Ordered`; without it that would be an error in `largest` itself (`E0710`), also if it is only
called for numbers. So an error is always reported at the generic routine or at the call, and
never somewhere inside.

**Details**

What can be done with a `T`:

- Without a bound, a value of `T` can be copied, assigned, passed on as a `T` and put in a
  collection. All else, as `=`, `<`, `toString`, calls and fields, needs a bound that promises
  it.
- A constant parameter can be used in types and as a value: `Array[T, N * 2]` (§4.12),
  `for i := 0 to N - 1 do`. As a value it has the type that is written for it.
- A resource record can't be a type argument. A `ref` to one can (§11.1).

How the type arguments are found:

- If a type is expected (a variable with a type, a field, a `return`), they are first taken
  from that, so that a variant becomes its union: `return Ok(Circle(r: 1.0))` in a function
  that gives a `Result[Shape, String]` makes an `Ok[Shape]`. If that doesn't fit the arguments,
  only the arguments count.
- A type parameter that only a bound mentions follows from the type that has the bound: with
  `[T, J: Iterator[T], C: Iterable[J]]`, an argument for `C` tells `J` and then `T`: a
  `List[String]` has an `iter` that gives a `ListIterator[String]`, whose `next` gives a
  `String`.
- A lambda is looked at when the types of its parameters are known, after the arguments that
  tell them, and may then tell another: in `words.groupBy(w => w.byteLength())`, with
  `key: function(T): K`, `T` is `String`, so `K` is `Integer` (§4.11).
- The parameter of a call also tells what an argument that is a call itself leaves open, as `filled`
  does: in `Matrix(cells: filled(0.0))`, where a `Matrix[Real, 3, 3]` is expected, there are nine.
- A computed number doesn't tell its parameter: an argument for `Array[T, N * 2]` says nothing of `N`.
- A type parameter that nothing tells is `E0302`.

### 8.1 Instances

Each combination of type arguments gets its own copy of the routine, compiled like any other. A
generic routine is as fast as one that is written for the type, and calls in it are direct.

**Details**

- The copy isn't checked again, as the check of the body against its bounds goes for all of
  them.
- An *instance* is a generic declaration with a list of type and constant arguments. It is made
  once in a program, and all units use the same one. Only where units see different routines for what
  the bounds ask for (§8.2) does each have its own.
- Instances are made when they are needed, from a queue, after a look at those that are there.
  So routines that call themselves or each other come to an end.
- Instances in instances can go 64 deep (`E0720`, when the program is built):
  `function f[T](x: T)` that calls `f(Box(item: x))` would never end.

### 8.2 Name resolution inside generics

What a name in a generic routine means is settled where the routine is declared, and no caller
can change it. The only exception is what the bounds require: that is looked up for the type
that is filled in.

```pascal
unit Geometry

type
    export Measurable = trait
        function area(self): Real

export function totalArea[T: Measurable](self: List[T]): Real
    var sum := 0.0
    for x in self do
        sum := sum + x.area()     { of the bound: the one that T has }
    return round2(sum)            { not of the bound: the one below }

function round2(x: Real): Real
    return Real(round(x * 100.0)) / 100.0
```

```pascal
program Shapes

uses IO, Geometry, Math

type
    Circle = record
        r: Real

function area(self: Circle): Real
    return Pi * self.r * self.r   { in sight here, so a Circle is Measurable here }

writeln("{[Circle(r: 1.0), Circle(r: 2.0)].totalArea()}")
```

`Shapes` can't see `round2`, and `Geometry` knows nothing of a `Circle`, but `totalArea` uses
both.

**Operators** work in the same way. If a bound requires a routine with the name and the form of
an operator routine (§4.4), it is that operator on values of `T`:

| With the bound | Written | Is |
|---|---|---|
| `S: Sequence[T]`, which requires `elementAt(self, index: Integer): T` | `s[i]` | `s.elementAt(i)` |
| `S: Distinct[T]`, which requires `contains(self, x: T): Boolean` | `x in s` | `s.contains(x)` |
| one that requires `compare(self, other: Self): Order` | `a < b` | `a.compare(b) = Order.Less` |

**Details**

Makers (§4.10):

- `T.read(text)` calls a maker that a bound of `T` asks for, and nothing else does: without `T.`
  the name means a routine in sight, and no maker can be called on a value (`E0320`, `E0511`).
- `Item.read(text)` and `List[T].read(text)` call a function that is found where the generic
  routine is declared, as any other call there (§4.10).
- If no bound of `T` asks for one, that is `E0710`. The message names the trait in sight that
  does, or the function that one has to ask for.
- `T.read` without a call is no value (`E0314`): write `text => T.read(text)`.

The routines of the bounds:

- They are routines like others, `area(self): Real` being a routine `area` of a `T`. A call
  chooses among those of all bounds and the routines in sight, as between overloads (§6.7): in
  `[T, S: Sequence[T]](s: S, xs: List[T])`, `s.length()` is that of the bound, and
  `xs.length()` that of `Lists`.
- They don't go before the others, nor those of the file before them. Two that fit equally well are
  `E0510`, also if they come from two bounds.
- They do hide a name in sight that isn't a routine.

Operators:

- The routine of a bound has `self` where the operator routine has the record.
- For `=` and the comparisons it goes before what `Equatable` and `Ordered` (§4.10) give, as
  the own routine of a record goes before the comparison of its fields.
- A bound with a `compare` doesn't make `T` `Ordered`. To pass a `T` where `Ordered` is asked,
  that has to be a bound too.

Where they are found:

- The routine that the type has, or the field, is looked up where the trait is checked, with
  what is in sight there, and in the units of the type and of the trait; what the language calls
  by itself only in that of the type (§4.10). In the example that is the program, where `area` of
  `Circle` is.
- That also holds in what the generic routine calls: if `totalArea` passes its list on to another
  generic routine, the `area` is still that of the program. Two units that each have an `area` for the
  same type each get their own, whatever else is in the program.
- Everything else is looked up in the unit of the generic routine.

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
| 5 | `+` `-` | numbers, or sets (§4.5) |
| 6 | `*` `/` `div` `mod` `shl` `shr` | numbers; `*` also sets (§4.5) |
| 7 | unary `-`, `try`, `calm` | a number; an `Option` or a `Result` (§9.2); any call or value (§9.5) |
| 8 | call `()`, index `[]`, field `.`, name of a unit `::` (§3.5) | |

```pascal
let inside := x >= 0 and x < width         { (x >= 0) and (x < width) }
let isEven := (flags and 1) = 0            { `=` binds tighter than `and` }
let average := Real(total) / Real(count)   { both operands of one type }
let blank := line.find("x") is None
```

Right after an operator of level 4 to 7, `not` takes only the operand that follows it: `x = not y`
is `x = (not y)`, and `a = not b and c` is `(a = (not b)) and c`.

In Pascal the comparisons are lowest, so that each one beside an `and` needs parentheses. Here they bind tighter, as
that is what is nearly always meant. `and` is as strong as `*` in Pascal, and `or` and `xor` as `+`. A mix
that has another value because of that is an error (`E0325`) until parentheses say which is meant:

| Not allowed | Write | or, as Pascal reads it |
|---|---|---|
| `i + 2 and 3` | `(i + 2) and 3` | `i + (2 and 3)` |
| `x and y shl 2` | `x and (y shl 2)` | `(x and y) shl 2` |
| `x or y - 1` | `x or (y - 1)` | `(x or y) - 1` |
| `a or b xor c` | `a or (b xor c)` | `(a or b) xor c` |

What is the same in both needs none: `c shr 8 and $FF`, `bits or x shl 4`, `h * 31 xor x`, `a and b or c`.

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
  release builds; of a `Bits` type it wraps in both (§4.1). Dividing by the integer zero panics
  (`P0004`) in both.

**Converting numbers**

A conversion that keeps the value is written with the name of the type it goes to. Where the
value must be rounded, a function says how.

| Expression | Value |
|---|---|
| `Int32(x)`, `Byte(x)`, ... | the integer `x` in another integer type (`P0002` in debug builds if it doesn't fit) |
| `Int8(b)`, `Bits64(i)`, ... | with a `Bits` type on either side, the bits: the low ones, or the value to a larger type, never a panic (§4.1) |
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
if i < xs.length() and xs[i] = wanted then
    writeln("found")
let low := x and $FF
let rest := not low
```

**Comparing**

| Expression | True when |
|---|---|
| `a = b`, `a <> b` | the values are equal, or not |
| `a < b`, `<=`, `>`, `>=` | `a` comes before `b`, and so on (§4.10); on sets, subset and superset (§4.5) |
| `x in c` | the `List`, `Array`, `Set` or `BitSet` `c` has the element `x`, or the `Map` `c` the key `x` |
| `x is V(v)` | the union `x` holds its variant `V`, whose value is then named `v` |
| `x is V(_)`, `x is None` | the same, without a name |
| `x is V(W(v))`, `x is V(None)` | `x` holds `V`, and that holds the variant `W` or `None` |
| `x is V(var v)` | the same as `x is V(v)`, but `v` is the place of the value in `x`, where a change of it goes |

`=` compares what is in records, unions, lists, maps, sets and strings. Between two `ref`s it is `E0305`: `sameRef(a, b)` asks
whether both refer to the same value, and `deref(a) = deref(b)` compares the values (§4.9).

**`is`** asks which variant a union holds: an `Option`, a `Result` or a union of the program's
own. As the condition of an `if` or a `while` it can also name the value, for the `then` branch
or the body:

```pascal
if people.find(p => p.name = wanted) is Some(p) then
    writeln(p.street)
if a is Some(x) and b is Some(y) and x < y then
    writeln("{x} to {y}")
let area := if shape is Circle(c) then Math::Pi * c.r * c.r else 0.0
let missing := a is None
```

The name is for the variant's record, or for what a distinct type holds (§4.4), as in an arm of
a `case` (§7.6). With `var` before it, it is the place of that in `x`, and what is done to it is
done in `x`: `if self.lines is Some(var line) then line.put(x)`.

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
- A name stands only where the `is` is the whole condition of an `if` statement or expression
  or of a `while`, or the whole body of a lambda (§4.11), or an operand of `and` in one of them.
  Under `or` or `not` and anywhere else it is `E0809`. An `is` that names nothing is a Boolean
  expression and can stand anywhere.
- The name is seen by the operands of the `and` after it and by the `then` branch or the body
  of the `while`, not by an `else` or `else if`. It can't be assigned unless it has `var`, and
  it is a new name: one that hides another is `E0205`. A name with `var` follows the rules of
  §7.6.
- The left side is evaluated once. No name changes its type in a branch.
- A pattern can stand in the variant's parentheses, as in a label of a `case` (§7.6):
  `r is Ok(Some(line))`, `r is Err(ParseError(_))`, `r is Ok(None)`. It names at most one
  value, and not the fields of a record (`Pair(a, b)`).
- `=` or `<>` with the name of a variant without fields (`o = None`) is `E0608`, with a fix
  that writes `is`: `o <> None` becomes `o is Some(_)`. For a union of more variants, the
  opposite of `x is Empty` is `not (x is Empty)`.

### 9.2 try

**`try`** takes the value out of a `Result` or an `Option`. If there is no value, it leaves
the function.

```pascal
function load(path: Path): Result[Config, String]
    let text := try readText(path)
    let config := try Config.parse(text)
    return Ok(config)
```

| `e` is | `try e` gives | or the function returns |
|---|---|---|
| `Ok(v)` | `v` | |
| `Err(x)` | | `Err(x)` |
| `Some(v)` | `v` | |
| `None` | | `None`, or `Err(None)` where the error can be `None` |

Deferred statements (§7.8) run before the function returns.

So a function with a `try` of a `Result` gives a `Result` itself, or is a procedure that can
fail (§6.1), and one with a `try` of an `Option` gives an `Option`. A `test` (§13) is a procedure
that can fail with any error: an `Err` ends it as failed, and so does the `None` of an `Option`.
A routine whose error type is `None`, or a union with it, as `: Err[None | String]`, passes a `None` up as `Err(None)`.

**In the main code of a program** (§3.3) an `Err` ends the program: its deferred statements and destroy hooks run, then the text of the
error goes to standard error, with an end of line, and the exit status is 1:

```pascal
program Count

uses Files, IO, Paths

let text := try path("list.txt").readText()       { list.txt: No such file or directory }
writeln(text.lines().length())
```

The error has to be `Printable` (`E0421`). A `try` of an `Option` is `E0508` there, as a `None` has no text to end with.

**Different errors.** The error must be one that the function can return: of the same type, a
variant of the function's error type, a union whose variants that type all has, or a variant of
a union in it; it then converts (§4.7). So a function that calls others with different errors declares a union of them:

```pascal
type
    LoadError = NotFound | Broken

function load(n: Integer): Result[String, LoadError]
    let at := try find(n)       { Result[Integer, NotFound] }
    return Ok(try open(at))     { Result[String, Broken] }
```

A layer above adds its own to those, and `try` passes a `LoadError` on as what it holds:

```pascal
type
    StartError = NotFound | Broken | NoConfig

function start(n: Integer): Result[String, StartError]
    if n < 0 then return Err(NoConfig)
    return Ok(try load(n))      { Result[String, LoadError] }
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

**Prefer `try`.** An `Err` that is only passed on, as in these two, gets warning `W0827` from `pst check`:

```pascal
case load(n) of
    Ok(text): show(text)
    Err(e): return Err(e)
if save(n) is Err(e) then return Err(e)
```

`show(try load(n))` and `try save(n)` do the same. So too for an `Option`, with `None: return None`. There is no warning where the `Err` is changed or used
on its way, where the function can't give that error as it is, for an `if` over a variable, `if r is Err(e)` (`W0824` where its value is read next), or where the `Ok` is changed in its place (`Ok(var x)`).

**In a lambda.** `try` leaves the lambda, not the function around it, so it is the lambda's
value that is the `Option` or the `Result`. Here `half` gives an `Option[Integer]`:

```pascal
let quarter: function(Integer): Option[Integer] := n => half(try half(n))
```

To stop the whole function at the first failure, write a `for` expression instead of a lambda:
`for n in ns do try half(n)` (§9.4).

**As a statement.** `try e` stands alone when it leaves nothing to use, as with the
`Result[Done, E]` of a procedure that can fail. `e` can be the call, or any other expression
that has such a value, such as a variable with the result of an earlier call:

```pascal
procedure saveTo(text: String, path: Path): Err[String]
    let f := try create(path)
    let saved := f.writeAll(text)
    _ := f.close()
    try saved
```

**In a loop.** `try for x in e do` is a loop over items that can fail to be read (§7.5). Where
a value is expected, it is the `try` of a whole `for` expression (§9.4).

**Details**

What fits:

- A `try` in a function or lambda that gives no `Option` or no `Result` to match, or whose
  error is another that doesn't convert to the function's, is `E0508`, and so is one in a
  procedure that can't fail, and one of an `Option` in the main code. No union is made for it. For a union the message names the
  variants that the function's error type lacks.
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

- Nothing to use is `Done` (§4.8), or any other record without fields.
- Where `try e` leaves something else, such as the `Integer` of an `Option[Integer]`, it is an
  error to ignore that, as it is for the result of a call (`E0502`, with a fix). Use it, or
  write `_ := try e`.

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

A branch is an expression on the line, or a block below it (*Branches as blocks*, below), and
only the chosen one is evaluated. All branches have the same type, or are variants of one
union, which is then the type (§4.7). The arms of a `case` name the variant's value as in the
statement: `Circle(c): c.r * c.r`.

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
let size := if line = "" then continue else line.byteLength()
```

So the check of an `Option` that leaves gives the value too: `let n := if o is Some(v) then v else return 0`. `W0824` is for a check
and then `o.value()`, which asks the same again and could panic: after an `if o is None then` that leaves, in the branch of
`if o is Some(_) then` or after its `and`, and in the `else` of `if o is None then`. The same goes for a `Result`. It is said only of a variable or a field
of one that isn't reached through a `ref` and doesn't change in between, and not for `a is None or b is None`, which tests several
at once. The fix is there where the value has a name: in the label, or in a `let x := o.value()` right after the check.

**Branches as blocks.** A branch of an `if` expression, or an arm of a `case` expression, may be
an indented block below its `then`, `else` or label, of any statements, as the branch of a
statement is. Its last line gives the branch's value, or leaves with `return`, `continue` or
`break`; before it, the block does what its statements do. What it declares is seen only in it,
and its `defer`s run where it ends:

```pascal
let entry := case try entryOf(found) of
    Some(e): e
    None:
        self.skipped.add(found.relative.toString())
        continue
let rounded := if n > limit then
    let pages := (n + PageSize - 1) div PageSize
    pages * PageSize
else n
```

Whether a `case` or `if` is an expression or a statement follows from its place, so a last line
is never unclear: in an expression it is the value, and in a statement a value there is an
error, as a value isn't dropped (`E0047`). An `if` without `else` of a block gives an `Option`
of its value.

**Layout.** An `if` expression is on one line, goes over several in parentheses, or, with
blocks as branches, is laid out as the statement. A `case`
expression is laid out as the statement, so it stands only where a line can end in a block:

| Expression | May stand |
|---|---|
| `if` | anywhere a value may; as an operand in parentheses: `1 + (if a then 2 else 3)` |
| `case` | as the whole right side of `:=`, `var` or `let`, the whole operand of `return`, or the body of a lambda that is one of those (§4.11) |
| a branch as a block | where a branch may leave (below); the `if` is then laid out as the statement, each `else` on a line of its own |

In a lambda for a procedure, the branches are calls that give nothing (§4.11).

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

- A `case` expression covers every case, or has an `else`, by the rules of the statement
  (`E0602`).
- Branches of different types are `E0802`. Nothing is converted, except to a union: a variant to
  the one expected, also through a union in it, or to the one that the branches share, and a
  union to a wider one that is expected (§4.7).
- The type expected from a branch is that of the place where the whole expression stands, also
  if that is an argument, an item or the body of a lambda. So in a function that gives a
  `Result[Option[String], String]`, this is right: `return Ok(if n < 5 then Some("a") else
  None)`.
- An `if` without `else` whose branch is itself an `Option` is `E0810`: write `else None`.

Branches that leave:

- The branches with a value give the type; at least one must have one (`E0805`).
- They stand only in a conditional that is the whole right side of `:=`, `var` or `let`, or
  the whole operand of `return`, also in parentheses or after `try` (§9.2), and in a
  conditional that is itself a branch of such a one, or the item of a `for` expression that is
  such a right side (§9.4). In an operand, an argument, an item of a list or the body of a
  lambda they are `E0040`.
- Deferred statements run as for the statements (§7.8).

Branches as blocks:

- They stand where a branch may leave (above); elsewhere, also in the body of a lambda, they
  are `E0040`.
- The last line is an expression, a conditional too, or `return`, `continue` or `break`. A
  declaration, an assignment, a loop or the call of a procedure there is `E0842`.
- A branch on the line of its `then` or `else` may stand beside blocks:
  `if n > 1 then n`, then `else` on the next line and a block below it.
- A block of more than 10 lines gets warning `W0820` from `pst check`: a routine of its own,
  called in the branch, reads better.

Layout:

- The `if` expression has the lowest precedence; as an operand without parentheses it is
  `E0803`. Inside parentheses line ends don't count (§2.2).
- A `case` expression elsewhere is `E0804`; it may also be the whole body of a `for` expression
  (§9.4). As a right side or the operand of `return` it may have `try` before it (§9.2).

`W0801`:

- If the statement just above only gives the variable a value to start with, the fix removes
  it: the expression becomes `let x := if ...`, or `var x := if ...` if `x` changes later.
- There is no warning where the rewrite would lose a comment, where a branch reads `x`, or
  where the result would read worse: a line of more than 100 columns, a value that takes
  several lines, more than one `else if`, or a branch of an `if` that is itself a conditional,
  a `for` expression or a lambda.

### 9.4 for expressions

`for` can give a value too: a list, with one item for each time around. It does where a value
is expected; `do` is then followed by the expression that gives the item, or by a block below
whose last line gives it. Where a statement is expected it is the loop of §7.5.

```pascal
let names := for p in people do p.name
let squares := for i := 1 to 10 do i * i
let labels := for key, value in stock do "{key}: {value}"
let total := (for item in items do item.count * item.price).sum()
```

**Leaving items out.** An `if` without `else` after the `do` leaves out the items for which no
condition holds:

```pascal
let adults := for p in people do if p.age >= 18 then p.name
```

**A body of several lines.** Does the item need statements before it, or is it to be left out
or to end the list on what is found? Then the body is a block below `do`, as the branch of an
`if` expression can be (§9.3). Its last line gives the item, as a body after `do` would;
`continue` leaves the item out, and `break` ends the list with the items so far. A `case` may be
the whole body: each arm gives the item as a body after `do` would, on its line or as a block
below whose last line gives it, so an `if` without `else` there leaves the item out too. A branch
of an `if` there may be a block:

```pascal
let entries := for line in lines do
    let parts := line.split(separator: "=")
    if parts.length() <> 2 then continue
    if parts[0] = "end" then break
    Entry(key: parts[0].trim(), value: parts[1].trim())
let sizes := for f in files do case f.fileInfo() of
    Ok(info): info.size
    Err(_): continue
```

**Several loops.** One `for` can have several parts, with a comma between them. Each part runs once
for every item of those before it, and sees their variables. It makes one list, however many parts it has:

```pascal
let words := for line in lines, w in line.split(" ") do w      { [a, b, c] }
let table := for y := 1 to 3, x := 1 to 3 do x * y
let pairs := (
    for a in xs,
        b in neighbours(a)
    do if a < b then Pair(first: a, second: b)
)
```

A `for` as the body of another gives a list of lists: each `for` is one list.

```pascal
let words := for line in lines do for w in line.split(" ") do w   { [[a, b], [c]] }
```

The parts don't go side by side: `for a, b in zip(xs, b: ys)` does that.

**Loops that can fail.** Over an iterator whose items can fail to be read (§4.14), the value
is a `Result`: the list in an `Ok`, or the `Err` of the first item that can't be read, which
ends all the loops. `try` before it takes the list out (§9.2):

```pascal
let names := try for e in archive.entries() do e.path   { List[String] }
let result := for e in archive.entries() do e.path      { Result[List[String], String] }
```

What can fail in the expression after `do` has its own `try`, which leaves the function:
`for s in parts do try Integer.parse(s)`.

**Prefer the expression.** A loop whose body only adds to a list that the statement just above
makes empty gets warning `W0806` from `pst check`, with a fix to `let xs := for ... do e`.

**Details**

The loops:

- A part is any loop head of §7.5: `x in e`, `k, v in m`, `i := a to b`, `i := a downto b`. A comma
  before the `in` stands between the variables of one part, and one after it starts the next:
  `for k, v in m, x in v do`. Only the expression takes more than one part; in a statement that is
  `E0040`, as `break` would have two meanings there.
- Until v0.21 each part had a `for` of its own, `for a in xs for b in ys do e`. That is `E0056`, with a fix.
- The value is a new `List[T]`, `T` being the type of the expression after `do`, in the order
  of the loops. It is what these statements build, so the loop variables are new `let`
  bindings and the loop goes over a snapshot of its source (§4.14):
  ```pascal
  var r: List[T] := []
  for a in xs do
      for b in neighbours(a) do
          r.add(e)
  ```
- The loops run to their end before the value is there, unless `break` ends them. An endless
  iterator is cut off first: `for n in naturals().take(10) do n * n`. A loop that depends on
  what it has collected so far is written as a statement.
- `try` in a loop head or after `do` leaves the enclosing function, as in a statement.
- If several of the loops can fail, they fail with the same type (`E0834`).

Leaving items out:

- The value of a branch is the value of the `for` expression too, so an `if` without `else`
  leaves items out there as well, as does one that is an arm of a `case` that is the body or the
  last line of such an arm's block, and one in parentheses:
  ```pascal
  for x in xs do if x > 0 then if x < 9 then x         { those from 1 to 8 }
  for x in xs do if x > 0 then if x < 9 then x else 9  { the `else` is the inner `if`'s }
  ```
- Everywhere else such an `if` gives an `Option` (§9.3), also inside the expression, as an
  argument for example. A list of `Option`s has `else None`.
- The branches have one type, `T`, or are variants of the union `T` (§4.7), else `E0802`.
- `break` and `return` can be branches of that `if`, also on the line: `break` ends the list,
  `return` leaves the routine. `continue` on the line is `E0040`, with a fix: the `if` without it
  leaves the item out. In a block it may end any branch.

Layout:

- It is that of the `if` expression: on one line, or over several in parentheses, and in
  parentheses as an operand (`E0803`).
- The expression after `do` goes on as far as it can, so an `if` there needs no parentheses.

Bodies as blocks:

- The block is below `do`, below an arm of a `case` that is the body, or below a `then` or
  `else` of the `if` after `do` or of an `if` on the last line of such a block. Its last line is what could stand after `do`: an expression, an
  `if` that leaves items out, a `case`, or it is `continue`, `break` or `return`. A declaration,
  an assignment, a loop there is `E0842`, and the call of a procedure `E0306`.
- A `case` stands as the whole body, or as the last line of a block; as a branch of an `if` on
  the line it is `E0804`.
- What the block declares is seen only in it, as in the body of the loop that the expression is
  (above). Deferred statements run at the end of each time around (§7.8).
- A `for` expression with such a block, or with a `return`, stands only as the whole right side
  of `:=`, `var` or `let`, or the whole operand of `return`, also after `try`, or as the item of
  another such `for` expression; elsewhere, also in the body of a lambda, it is `E0040`.
- A block of more than 10 lines gets warning `W0820` from `pst check`: a function of its own
  that gives the item, called after `do`, reads better.

`W0806`:

- The fix writes `var` instead of `let` if the list changes later. What is added may be under
  an `if`, or be added by both branches of one.
- A body of more lines whose last one adds, with one loop head, becomes the block of the `for`
  expression, the item on its last line; not one of more than 10 lines (`W0820`), nor that of a
  `try for`.
- A list whose type its values don't show keeps it: `let xs: List[Byte] := ...`.
- The last line of such a block may be an `if` without `else` that adds, and an `if` may stand in a loop in a
  loop: the item gets its `if`, `for row in rows, x in row do if x > 1 then x`. These have no fix, only the message.
- There is no warning where the rewrite would lose a comment, where the loop reads the list, or where it would
  read worse in the ways of `W0801` (§9.3).

### 9.5 calm

`calm e` works out `e`. If that panics (§12), the panic becomes an error of the type `Panic`, and the program goes on:

```pascal
case calm handle(request) of
    Ok(response): send(response)
    Err(p): writelnError("{request.path}: {p}")
```

| `e` | `calm e` |
|---|---|
| gives a `T` | a `Result[T, Panic]` |
| gives a `Result[T, E]` | a `Result[T, E \| Panic]`: the variants of `E`, and `Panic`; a `Result[T, E]` if `E` has `Panic` already |
| a procedure | a `Result[Done, Panic]` |
| a procedure that can fail with an `E` | a `Result[Done, E \| Panic]` |

`Panic` is a record of `Options`, so every file has it. Its fields are `code`, as `P0001`; `message`; and `place`, as `Main.pst:12:15`, with a
second line for where std was called if it is in std. `"{p}"` is the text that the panic would have written.

**Details**

- Before `calm` gives its `Err`, the deferred statements that wait in `e` run, and what `e` owns is let go of (§12). Nothing is written.
- `calm` binds as `try` does: `calm f(x).g()` is about all of it, and `calm a + b` is `(calm a) + b`. An `if` or `case` after it is in parentheses.
- `try calm f()` gives a panic of `f` to the caller as an error.
- `e` can't change a variable of the routine that `calm` is in (`E0341`), which a panic would leave half changed. What is behind
  a `ref` can be changed, and then stays as it was when the panic came. A place given as `var` to a routine that takes a function
  too is the exception: the routine changes a copy (§6.3), which a panic leaves out.
- In a routine of a resource record, `e` can't use `self` if that isn't a `ref` (`E1103`): take `self: ref T`, or put the field
  that `e` needs in a `let` first.
- No `try` in `e` (`E0507`): do it before.
- As the value is a `Result`, it can't be ignored (`E0502`).

What it doesn't catch, so that the program ends:

- `halt`, which is no fault.
- `P0013` to `P0017`: no stack, memory that can't be trusted, or threads that wait for each other.
- A panic in another worker or job. Each has its own `calm`: `jobs.add(() => calm f())`.
- A panic in a routine that a C function called (§10.3), as C's own cleaning up would be skipped. A `calm` in that routine does catch it.
- A panic in a deferred statement or destroy hook that runs because of a first one.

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

writeln("{strlen("four".toCString())}")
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

- `symbol` goes only on a routine of an `external` block (`E0816`).
- `...`, for C's varargs, is only for external routines.
- A type that C doesn't have is `E0901`, and so is an `Err` after a procedure: what C gives to
  say that it failed is a number or a pointer, of which a routine in Pasthon makes the `Err`.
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
  those need. What they use of other libraries, libc above all, is still loaded at the start. `libm` is added if a part needs
  it. Another library that a part needs has to be one that the program uses.
- Code that such a part must have run first (`.init`, as in `libcrypto.a`) runs before the program.
- `pst check` finds `E0818`: no `external` block of the units in use names the library. The other errors come when the program is built:
  - `E0830`: nothing that the program calls is in it;
  - `E0991`: there is no archive;
  - `E0992`: a part can't be linked, because it has thread-local data or constructors
    (`.init_array`), or needs a name that is in none of the libraries.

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
    let p := getenv(name.toCString())
    if isNull(p) then
        return None
    return Some(ofCString(p))
```

| Call | Gives |
|---|---|
| `s.toCString()` | a `CString`, a pointer to the bytes of the string `s`, without a copy |
| `ofCString(p)`, of a `CString` | a `String`, a copy of C's string, up to its NUL |
| `isNull(p)`, of a `CString`, `Pointer` or `Ptr[T]` | whether `p` is null |
| `ofCBytes(p, count)`, of a `Pointer` | a `String`, a copy of `count` bytes as text, NULs included |
| `p.toBytes(count)`, of a `Pointer` | a `List[Byte]`, a copy of `count` bytes as they are |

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

unsafe procedure sortNumbers(var self: Array[Integer, 3])
    qsort(cast[Pointer](addr(var self)), count: 3, size: 8, compare: byValue)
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
  `E0901`, and reading or calling such a field of a C record is `E0907`.
- A callback has no `var` parameters (`E0901`). C passes a pointer there, which may be null or
  point to more than one value: the parameter is a `Ptr[T]`, read and changed with `deref`.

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
- `filled(x)` makes an `Array` of copies of `x`, as long as is expected (§8):
  `Termios(..., cc: filled(0), ...)`.

Function fields:

- They are for C libraries with a struct of callbacks, such as `MD_PARSER` of md4c. They are
  set when the record is made, or by an assignment, to a top-level function or a lambda that
  captures nothing (`E0808`), and are never read or called (`E0907`).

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
    let shown := for name in names do name.trim()     { a new list, gone when `report` ends }
    for name in shown do writeln(name)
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
  a circle keeps them alive: 'Node.next'
  'Node.next' closes it: what doesn't own the other holds a 'Weak', made with 'weak(r)'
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
- If blocks that are left refer to each other in a circle, the report shows one: its fields in their
  order, at most eight, and the one that closes it: the last that isn't a collection, counted from
  the block that was made first. A record of std has no fields here, and a variable that a
  lambda keeps is one. Where there is no circle, or the search for one took too long, the report
  ends with the blocks.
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

A **resource record** stands for something that has to be given back: an open file, or what a C
library made. Its **destroy hook**, the procedure `destroy` in its unit, does that. It runs by
itself when the value goes away.

```pascal
type
    export File = resource record
        fd: CInt

procedure destroy(var self: File)
    _ := close(self.fd)

export function open(path: Path): Result[ref File, String]
    let fd := try sysOpen(path.toString())
    return Ok(new(File(fd: fd)))
```

The declaration says what kind of record it is, as it can't be used like any other: a resource
record exists only behind `ref`, so that there is one file however many variables
refer to it. Copying the `ref` adds a reference, and `destroy` runs exactly once, when the
last one goes.

| For a resource record `R` | |
|---|---|
| `new(R(...))` | makes one |
| `ref R`, `Weak[R]`, `List[ref R]` | are types to use |
| `r.fd` | reads a field |
| `self: R`, `var self: R` | the first parameter of a routine, which works on the record itself |
| a variable, another parameter, a field, result or list of type `R` | is an error (`E1103`) |
| `R(...)` outside `new(...)`, `deref(r)` | is an error (`E1103`), as either gives an `R` without `ref` |

**`const record`** makes a resource record unchangeable. It is for what a C library made and
then only reads, such as a compiled pattern. A constant can hold a `ref` to one (§5.1):

```pascal
type
    export Regex = const record
        export pattern: String
        code: Pointer

unsafe procedure destroy(var self: Regex)
    pcre2CodeFree(self.code)
```

**Details**

Destroy hooks:

- The hook is in the unit of the record, and is exactly `procedure destroy(var self: R)`
  (§4.10). A `resource record` without one is `E1107`, also a generic one,
  which can't have it. It can't be called, or used as a value (`E1101`).
- Another kind of record has no hook. One with it is `E1108`: a record that isn't
  marked, with a fix that marks it, a distinct type (§4.4) and a C record (§10.5). A C record goes in a
  field of a resource record.
- `Weak` references already give `None` while it runs. After it, what the record holds is
  released and the memory is freed.
- Releasing a record releases the `ref`s in it, which can run their hooks in turn.
- It also runs on a panic and on `halt` (§12).
- A `ref` isn't moved from one owner to another: only the count says who owns a value.
- `self: R` and `var self: R` make no copy: `file.size()` through a `ref File` hands over the record that it refers to (§6.6),
  and the `ref` before the dot keeps it alive during the call. A `self: R` can't be assigned to, kept, given back or captured by a
  lambda; a routine that does one of the last three takes `self: ref R`.
- `R` can't be a type argument, except of `Weak`, whose argument is the type referred to, as
  with `ref`.

`const record`:

- It is a resource record, without the word: `const resource record` is an error (`E0040`).
- Its fields are set when it is made. After that they can't be assigned or passed as `var`, in
  its own unit either, except in its destroy hook (`E1105`).
- It has a destroy hook and a field of type `Pointer` or `Ptr`, and its other fields are
  unchangeable (§5.1). Anything else is `E1104`.
- The pointer goes only to a `const` parameter of an external routine (§10.1), directly: not
  into a variable, another routine or a result (`E1106`). The destroy hook can use it as it
  likes.
- A `ref` to it is `Sendable` only with a `duplicate`, as for any resource record (§11.2).

### 11.2 Jobs and workers

The unit `Workers` (§14) does several things at once. A *job* ends and gives one
answer. A *worker* stays, and takes and sends messages. They share nothing with the rest of the
program: what goes to them and comes from them is a value of its own.

```pascal
let sizes := jobs[Integer](atOnce: 4)
for file in files do sizes.add(() => countLines(file))
for n in sizes.awaited() do writeln(n)
```

The compiler checks what may go from one to another.

A type is `Sendable` (§4.10) if its values can: with no `ref`, `Weak`, `Ptr` or `Pointer` in them,
which both would share, and no function.

A `ref` to a resource record can go if the unit of the record says how, with `duplicate`. It makes a second record for the same thing,
and the other thread gets that one:

```pascal
export function duplicate(self: Connection): ref Connection
    return new(Connection(fd: self.fd.secondSocket()))
```

So each thread has a record of its own, with its own `destroy`.

A function goes to another worker as the argument for a parameter that is `sendable`. There the
compiler sees what it keeps:

```pascal
procedure start(sendable run: procedure())
    run()

let page := "the first"
start(() => writeln(page))            { fine: a String is a value }

let seen := new(0)
start(() => writeln(deref(seen)))     { E0839: this lambda keeps 'seen', a ref Integer }
```

What many workers read is a constant if it is the same for the whole program (§5.1): it is made once for all of them. If
it depends on what a routine is given, it can be a `frozen let`:

```pascal
frozen let world := loadWorld(file)
```

It goes to each worker without a copy. It is never freed, so it isn't for what is made again and
again.

**Details**

- Each thread has its own heap, so the counts of references stay non-atomic and fast. As there
  are no global variables (§3.3), nothing can be shared by accident.
- Sending hands the value over, which is done when the program runs and not tracked by the
  compiler. A buffer with one reference is handed over in O(1), a shared one is copied whole,
  so the receiver always has a value of its own.
- Each worker is a thread of the system. A group of jobs starts as many as it needs, `atOnce` at
  most, and these do one job after the other.
- `Stopped` of `Options` is the error of what ended because its worker was asked to stop; written,
  it is `Stopped`, as in `Err(Stopped)`. Where a unit gives errors as text, it is "the job or worker
  was asked to stop". Once asked, it stays so, and each later wait ends at once too.
- A stop ends what waits in `Workers`, `wait` of `Sources`, `Net` and `readKey` of `Terminal`, the
  questions of `Prompts`, `fetch` of `Curl`, and `run` of `Processes`, whose program it ends too. It
  doesn't end a name lookup, the reading or writing of a file or of standard input, nor what a C
  library does: the stop is seen after it.
- A panic in a worker or job ends the program, as any other. Its last line says where that was
  started or added. If more than one panics at once, one is written.
- `halt` in a worker ends the program too.
- Threads that wait for each other, so that none can go on, are a panic (`P0015`), with a line for
  each that says where it waits, and for what. Mostly it is a worker that waits for a message, as
  nobody called `close()`:

  ```text
  panic P0015: these wait for each other, so none can go on
      the program waits at Main.pst:9:5 for an answer
      the worker started at Main.pst:7:16 waits at Main.pst:3:5 for a message: call close() after the last one
  ```

  It sees the waits of `Workers` and of constants (§5.1). A thread that waits for something from
  outside, as with `wait` or in a C library, counts as one that may still go on.
- What isn't `Sendable` is `E0700` where a bound asks for it, with the field that is the reason.

`duplicate`:

- It has exactly this form, `function duplicate(self: R): ref R`, in the unit of the resource record `R`, exported or not. In another form,
  such as one that gives a `Result`, it is a routine like any other. A program can call it too.
- It can't fail, as nobody could be told where a value is sent. If there can be no second one, it gives a record whose uses
  say so, as `Net` does.
- The fields of `R` are `Sendable` themselves, or a `Pointer` or `Ptr`: that what those point to may be used in two threads is what
  the `duplicate` promises.
- It runs in the thread that sends, each time that the `ref` goes, also in a list or a record. It gives a new record, to which nothing
  else refers (`P0017`).
- In `Net` a `Connection`, a `Listener` and a `UdpSocket` have it.
- A `frozen let` can't hold one, nor a value whose type is a type parameter (`E0700`).

`sendable`:

- The argument is a lambda that keeps only what is `Sendable` (`E0839`), or the name of a routine.
  Both are written in the call. A variable that holds a function is `E0840`, but for a parameter
  that is `sendable` itself. The default of such a parameter follows the same rules.
- It goes only on a parameter with a function type and without `var` (`E0816`).
- A routine with such a parameter can't be a value (`E0840`), and fits a routine of a trait only
  if that has the directive there too: else a call could go around the check.

`frozen`:

- It means the same without the directive: the type stays what it is, and a `var` that gets the
  value changes a copy.
- The value is `Sendable` (`E0700`).
- In a loop it is `W0816`, as each turn takes new memory.
- A program that can't start threads counts and frees the value as any other.

---

## 12. Errors and panics

What can go wrong in a correct program is a value: a `Result`, which the caller handles (§4.8,
§9.2). What only a bug can cause is a **panic**: the program says what happened and where, and
stops.

```pascal
function parseAge(text: String): Result[Integer, String]
    let age := try Integer.parse(text)          { the text can be anything: a Result }
    return if age < 0 then Err("an age can't be negative") else Ok(age)

function average(self: List[Integer]): Integer
    assert self.length() > 0, "no numbers"       { the caller has a bug: a panic }
    return self.sum() div self.length()
```

A panic prints its code, what is wrong, and the file, line and column:

```
panic P0002: integer overflow
    at Main.pst:12:15
```

One in a standard unit also shows where the program called it:

```
panic P0005: value on None
    at Options.pst:40:15
    called from Main.pst:7:9
```

| Code | Cause |
|---|---|
| `P0001` | index out of bounds |
| `P0002` | integer overflow; arithmetic that is meant to wrap around is of a `Bits` type (§4.1) |
| `P0003` | `inc`/`dec` past the ends of an enum, or `Color(i)` with no member at `i` |
| `P0004` | division by zero |
| `P0005` | `value` on `None`, or on an `Err`, whose error it says, by its `toString` or else as a failed `assert` shows a value (§7.10) |
| `P0006` | string byte offset not on a `Char` boundary |
| `P0007` | `ofCString` of a null pointer |
| `P0008` | missing map key (check with `k in m`, or use `get`/`getOr`) |
| `P0009` | `Char(i)`, or `inc`/`dec` of a `Char`, giving a value that isn't a Unicode scalar value |
| `P0010` | `requires` violated |
| `P0012` | function value passed to C captures variables (§10.3) |
| `P0013` | stack overflow (too deep recursion); no place is shown |
| `P0014` | a retain or release of a freed block, in a debug build (§11): a compiler bug, or `unsafe` code |
| `P0015` | threads wait for each other, so none can go on (§11.2): its lines say where each waits, and for what |
| `P0016` | a use of a block that another thread has, in a debug build: a fault in the units that make threads, or `unsafe` code |
| `P0017` | 'duplicate' of a resource record gave one that the thread still refers to, not a new one (§11.2) |
| `P0020` | `assert` failed; a debug build shows the two values that it compared (§7.10) |

`halt(code)` ends the program, with that exit status.

**Details**

- A panic goes to standard error, and the exit status is 70. A debug build also ends with 70
  if memory leaked (§11).
- Paths are relative to the directory of the program. Of a standard unit only the file's name
  is shown.
- A `requires` or `assert` quotes the condition that failed, and an `assert` its message and, in
  a debug build, the two values that it compared (§7.10).
- On a panic and on `halt` the deferred statements that wait (§7.8) run, and what the routines own is let go of, with
  the destroy hooks for it (§11.1), from the innermost routine out. In one routine all deferred statements run first,
  the last first, and then the hooks. (On a `return` each block has its deferred statements and then its hooks.) A
  panic writes its text before that.
- That is for the thread that panics or calls `halt`. The other threads end where they are, and nothing of theirs runs.
- Nothing runs after `P0013`, `P0014`, `P0016` and `P0017`: there is no stack left, or the memory can't be trusted.
- A panic in a deferred statement or destroy hook that runs because of a panic or `halt` writes its text too. The deferred
  statements that are left still run, but no other hooks, and the program ends with 70.
- Where a C function called back into the program (§10.3), what is above it on the stack is not let go of; its deferred statements do run.
- `calm` (§9.5) stops a panic, and the program goes on. It doesn't stop a `halt`.

---

## 13. Tests

A `test` block is a piece of program that `pst test` runs. The test passes if it reaches its
end, so it says what must hold with `assert`:

```pascal
test "largest of one is that one"
    assert (try [7].largest()) = 7

test "largest of three"
    assert (try [3, 9, 4].largest()) = 9
```

`pst test` takes a file, or a directory for the `.pst` files in it, and prints a line for each
test:

```
ok   Shop.pst:10: double doubles
FAIL Shop.pst:13: half is wrong
    panic P0020: assertion failed: half(4) = 3
      left:  2
      right: 3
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
- A test is a procedure that can fail with any error (§6.1, §9.2): `try` takes the value out
  of an `Ok` or `Some`, whatever the type of the error, and an `Err` or `None` ends the test as failed. Its variables
  and deferred statements go first, as when a routine returns, and then it ends as a panic does,
  with what was tried, the error, by its `toString` or else as a failed `assert` shows a value
  (§7.10), or that it is `None`, and the place of the `try`. `assert x is Some(_)` only tests it.
  `assert x is Ok(v)` names nothing (`E0809`, §9.1); in a test its message says
  `let v := try x`, with that as its fix.
  ```pascal
  test "the sample loads"
      let dir := try tempDirectory()
      defer _ := dir.removeTree()
      try dir.resolve("sample.txt").writeText("3 apples")
      assert (try load(dir.resolve("sample.txt"))).count = 3
  ```
  ```
  FAIL Shop.pst:20: the sample loads
      try failed: load(dir.resolve("sample.txt"))
        error: Broken(line: 1, why: no price)
          at Shop.pst:24:13
  ```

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

## 14. Standard units

The standard units come with the compiler and hold what programs generally need. This chapter
says what is in each of them. The exact signatures are in the units themselves (`std/`), with a
comment on each routine, and the editor and `pst query` show them (§15).

| Unit | For |
|---|---|
| `System`, `Lists`, `Maps`, `Sets`, `Options`, `Iterators` | the core of the language, which every file has without `uses` (§3.6) |
| `IO` | text on the console |
| `Files`, `Paths`, `Streams` | files and directories, their names, data in pieces |
| `Env`, `Args`, `Processes`, `Signals` | the arguments and environment of the program, other programs, being told to stop |
| `Strings`, `Encoding`, `Unicode`, `UnicodeProperties`, `Url` | text |
| `Deques`, `PriorityQueues`, `SortedMaps` | collections beside those of the language: a row with two ends, a queue by order, a sorted map and set |
| `Math`, `Numbers`, `Random` | functions on reals, big and decimal numbers, chance |
| `Time`, `Clock` | dates and times, and what time it is |
| `TimeFormat`, `Calendars` | dates and times as text by a pattern, and dates of other calendars |
| `Binary`, `Hashes` | bytes of a file format, checksums |
| `Net`, `Sources` | TCP and UDP, waiting for several things at once |
| `Terminal` | colours, the cursor and keys |
| `Reflect` | code that is generated from types |
| `C`, `LibC` | calling C |
| `Workers` | jobs and workers: several things at once |

`ClockSystem`, `PathSystem`, `TerminalSystem`, `Win32`, `UnicodeData`, `UnicodeWidths`, `UnicodePropertyData`,
`WorkerLines`, `WorkerRuntime`, `WorkerSystem`, `WorkerStop` and `MainThread` are parts of other units, which programs don't use themselves.

Where something can fail, the routine gives a `Result[_, String]`, or is a procedure that can
fail (§6.1) if there is nothing to give. Where nothing else is said,
a unit is written in Pasthon, on the C library where it needs the system. Only a standard unit
can declare what the compiler itself implements (`external "pst"`, §3.6).

**The core units**

| What | Names |
|---|---|
| types | those of chapter 4, `Option`, `Result`, the traits (§4.10) |
| collections (§4.5) | `length`, `add`, `append`, `insert`, `remove`, `removeLast`, `sort`, `first`, `last`, `indexOf`, `get`, `getOr`, `putIfAbsent`, `keys`, `values`, `toList`, `toSet`, `xs.concat(ys)`, `slice`, `repeated`, `filled(x)` (an `Array` of copies of `x`); `elementAt` and `contains` for generic code |
| iterators (§4.14) | `iter`, `take`, `skip`, `indexed`, `reversed`, `zip`, `collect`, `count`, `sum`, `any`, `all`, `find` |
| numbers | `inc`, `dec`, `trunc`, `round`, `floor`, `ceil`, `abs`, `min`, `max`, `clamp`, `popCount` |
| references (§4.9) | `new`, `weak` |
| text | `toString`, `contains`, and `justify`, which pads to a width (§2.8) |
| the program | `halt`, which ends it |

- `min(a, b)` and `max(a, b)` take any `Ordered` type, and so does `x.clamp(low, high: h)`: `x`, or the bound that
  it is beyond. It panics (`P0020`) if `low` is more than `high`.
- `abs(x)` is of an `Integer` or a `Real`; `abs(-0.0)` is `0.0`, as in IEEE 754.
- `popCount(x)` counts the 1 bits of an integer of any type. The other operations on bits are
  operators (§9.1).
- `s.justify(width)` puts spaces in front of `s`, or after it if the width is negative, up to
  `width` characters.

**`IO`** writes and reads text.

```pascal
writeln("What is your name?")
if try readln() is Some(name) then
    writeln("hello, {name}")
```

- `write` and `writeln` go to standard output, `writeError` and `writelnError` to standard
  error.
- `readln()` gives a line, and `read(count)` exactly `count` bytes, both as a
  `Result[Option[String], String]`: `Ok(None)` at the end of the input, and an `Err` if it
  can't be read. `read` also gives an `Err` if the input ends within the `count` bytes.
- Nothing is buffered. For bytes there are `stdin()`, `stdout()` and `stderr()` in `Files`.

**`Files`** has files and directories, each named by a `Path` (`Paths`).

```pascal
let text := try path("notes.txt").readText()
try path("copy.txt").writeText(text)
for name in try path("photos").listDirectory() do
    writeln(name)
```

| To open | Gives a `ref File` |
|---|---|
| `open(path)` | for reading |
| `create(path, mode := $1A4)` | for writing; the file is made, or made empty |
| `openToWrite(path, mode)` | for writing, with what the file holds kept; it is made if it isn't there |
| `openToAppend(path, mode)` | for writing, always at the end |
| `stdin()`, `stdout()`, `stderr()` | standard input, output and error, for bytes through a pipe |

| With an open file | Does |
|---|---|
| `f.readAll(maxBytes)`, `f.readAllBytes(maxBytes)` | reads all that is left |
| `f.writeAll(text)`, `f.writeBytes(data)` | writes it |
| `f.read(var into, max)`, `f.write(data)` | reads or writes a piece; they make a `ref File` a stream (`Streams`) |
| `f.writeRaw(data, count)`, `f.readRaw(data, count)` | the same with a `Pointer` that C gave |
| `f.seek(position)`, `f.position()` | goes to a byte, or says where it is |
| `f.truncate(size)`, `f.sync()` | cuts the file off, or has it written to the disk |
| `f.tryLock()`, `f.unlock()` | takes a lock for this process alone, and gives it up |
| `f.close()` | closes it |

| With a path | Does |
|---|---|
| `p.readText(maxBytes)`, `p.readBytes(maxBytes)` | the whole file, without a `File` to open and close; the error names the file |
| `p.writeText(text)`, `p.writeBytes(data)` | makes the file hold that, as `create` makes it |
| `p.isFile()`, `p.isDirectory()` | whether it is there and is one, after following symbolic links |
| `p.fileInfo()` | a `FileInfo`: `kind`, `size` in bytes, `modified` (an `Instant`), `permissions` |
| `p.realPath()` | the absolute path, without symbolic links, `.` and `..` |
| `p.listDirectory()` | the names in it, in no particular order |
| `p.walk()` | each entry below it, however deep, as a `TreeEntry`: `path`, `relative`, `depth`, `info` |
| `p.copyFile(q)`, `p.rename(q)` | copies it with its permissions and its time, or gives it another name |
| `p.setPermissions(mode)`, `p.setModified(time)` | changes the permission bits, or the time of the last change |
| `p.makeSymlink(target)`, `p.linkTarget()` | makes a symbolic link that holds `target`, or gives the text a link holds |
| `p.owner()`, `currentUser()` | the name of the user who owns it, and of the one the program runs as |
| `p.removeFile()`, `p.removeDirectory()`, `p.removeTree()` | removes a file, an empty directory, or a directory with all that is in it |
| `p.makeDirectory(mode := $1ED)`, `p.makeDirectories()` | makes it, or makes it with each parent that isn't there |
| `tempDirectory()` | makes a new private directory under `TMPDIR` or `/tmp`, and gives its path |
| `currentDirectory()`, `changeDirectory(p)` | where the program is, and goes elsewhere |

- A file closes when the last reference to it goes. The three standard ones don't: those only
  close by `close`.
- The modes are those of POSIX: `$1A4` is octal 644 and `$1ED` octal 755.
- Writing to a file that is open for reading, or the other way round, is the `Err` that C
  gives. The error texts are those of the system, after the path.
- `listDirectory` gives names and not paths: the path of one is `p.resolve(name)`. `.`
  and `..` aren't among them.
- `walk` gives a directory before what is in it, and the entries of one directory in the order
  of their names. It is read with `try for`; its `next` can be called again after an `Err`, and
  goes on with what follows, and `skip()` after a directory leaves out what is in it. A symbolic
  link is given and not followed.
- The `kind` in a `FileInfo` is `RegularFile`, `Directory`, `SymbolicLink` or `Other`, of the
  link itself and not of what it points to.
- `tryLock` gives false if another process has the lock. It is a `flock`, which other programs
  only notice if they ask for one too.
- `maxBytes: Option[Integer] := None` is for a file that comes from others, or one without an end, as `/dev/zero`. If there
  is more, the result is an `Err`, and the rest isn't read.
- A path with a NUL character is an `Err` everywhere, and `isFile` and `isDirectory` give `false`. For C the path would end
  there, so that `ok.txt\0.png` was `ok.txt`.
- `rename` replaces the target in one step. It can't go from one file system to another, and
  says so.
- `linkTarget`, `setModified` and `owner` of a symbolic link are of the link itself, not of what it
  points to. A user that the system doesn't know, as on a file from another machine, is their
  number on Linux and their security identifier on Windows.
- `removeTree` removes a symbolic link and doesn't follow it. `makeDirectories` is content with
  one that is there.
- Neither `IO` nor `Files` buffers, so their output to one stream comes out in the order in
  which it was written, and they can take turns in reading standard input.
- On Windows the unit uses the file functions of `kernel32.dll`:
  - Files are shared for reading, writing and deleting, as on POSIX, and the error texts are
    those of Windows.
  - The only permission is the read-only attribute, which a mode without the write bit of the
    owner (`$80`) sets. `fileInfo` gives `$124` or `$1A4`, and `$1ED` for a directory.
  - `tryLock` locks one byte far past the data of the file, so that others can still read and
    write it.
  - A file that was opened to append can't be truncated.
  - A symbolic link is a link or a junction, and has size 0.
  - `tempDirectory` uses the directory for temporary files of Windows.
  - `makeSymlink` makes a link to a directory if `target` is one when it is made. It needs the
    right to make links, which administrators have, and everyone in the developer mode of
    Windows. `linkTarget` gives the text of a link or a junction.
  - `owner` gives the name of an account; what an administrator makes may be owned by the group
    `Administrators`.
  - On a console, what is written to `stdout()` and `stderr()` is taken for UTF-8, as the text
    of `IO` is. Elsewhere the bytes go as they are.

**`Paths`** has the names of files as values. A text becomes a `Path` where it comes in, and
text again where it goes out.

```pascal
let file := path("/home/ann/notes.txt")
writeln(file.name())                            { notes.txt }
writeln(file.parent().resolve("old"))           { /home/ann/old }
writeln(file.withExtension(".bak"))             { /home/ann/notes.bak }
```

| Call | Gives |
|---|---|
| `path(text)`, `path(text, style)` | a `Path` in the style of this system, or in that of another, as in an archive |
| `p.toString()`, `"{p}"` | the text, with the separator of its style; `.` for an empty path |
| `p.name()`, `p.stem()`, `p.extension()` | the last name, the same without its extension, and the extension with its dot |
| `p.parent()` | the path without the last name; a root is its own parent |
| `p.root()`, `p.names()`, `p.style()` | the parts it is made of: root, names, `Posix` or `Windows` |
| `p.withName(newName)`, `p.withExtension(extension)` | the path with another last name or extension |
| `p.resolve(r)` | `r` (a `Path` or a `String`) seen from `p`, and `r` itself if it is absolute |
| `p.relativeTo(b)` | the way from `b` to `p`, an `Option[Path]` |
| `p.normalize()` | the path without `.` and without each `..` and the name before it |
| `p.isAbsolute()`, `p.startsWith(q)` | whether it starts at a root, and whether it starts with the names of `q` |

- Only the text is looked at, never the file system. So symbolic links aren't followed;
  `realPath` in `Files` does that.
- Empty names and `.` are left out. Only the `.` that starts a relative path stays, until
  `normalize`: `./prog` is the program in this directory, and `prog` one that is looked for
  along `PATH`. A `.` that starts `rest` is left out by `resolve`.
- `..` stays until `normalize`, which keeps one at a root.
- A name that starts with a dot, `.profile`, has no extension for that.
- `relativeTo` gives `None` if the roots or the styles differ, if one is absolute and the other
  isn't, or if the way out of `base` goes through a `..`.
- In the `Posix` style `/` separates names and starts an absolute path.
- In the `Windows` style (after "File path formats on Windows systems"):
  - `\` and `/` separate names, and `\` is written.
  - A path may start with a drive (`C:`), a share (`\\server\share`) or a device path
    (`\\?\C:`, `\\.\pipe`, `\\?\UNC\server\share`), and then a root `\`. It is absolute with a
    drive and a root, or on a share; `\x` and `C:x` aren't.
  - Names are compared without regard to case, in `=`, hashing, `startsWith` and `relativeTo`.
  - For `resolve`, a `rest` on another drive is absolute too, and one that has only a root is
    on the drive of `p`.
- `hostStyle()` is the style of this system.

**`Streams`** is for data that is larger than the memory, or comes in over time. It reads and
writes in pieces:

```pascal
var file := try open(path("film.mkv"))
var hash := sha256()
_ := try copy(var file, var hash)
writeln(hash.digest().toHex())
```

- There are two traits. An `InStream` has `read(var self, var into: List[Byte], max: Integer):
  Result[Integer, String]`, which puts the next bytes in `into`, at most `max`, and gives their
  number: 0 only at the end. An `OutStream` has `write(var self, data: List[Byte]):
  Err[String]`, which writes all of `data`.
- Streams are a `ref File`, a `ref Connection` of `Net`, the hashes of `Hashes` (out),
  `Deflating` (out) and `Inflating` (in) of `Zlib`, and a `MemoryStream`. `Curl` can write a
  download to one.
- `copy(var source, var target, pieceSize := PieceSize)` reads to the end, in pieces of 65536
  bytes, and gives the number of bytes. It doesn't end the target: how that is done, with
  `finish` or `close`, is up to each kind.
- `source.readToEnd()` gives all bytes.
- `memoryStream(data := [])` is a stream in both directions. `m.bytes()` are the bytes that
  aren't read yet, and `m.take()` gives those and empties it.
- `into.fill(data, start: i, count: n)` helps to write an `InStream`: it makes `into` a part of
  `data`, and reuses its memory.

**`Env`** has what the program was started with.

```pascal
for a in args() do
    writeln(a)
let editor := env("EDITOR").getOr("nano")
```

- `args()` are the arguments, without the name of the program. `programPath()` is the running
  executable.
- `env(name)` is a variable of the environment, an `Option[String]`.
- `homeDirectory()` is the directory of the user: `HOME` if that is an absolute path, else what
  the user database says.
- `configDirectory(app)`, `dataDirectory(app)`, `cacheDirectory(app)` and `stateDirectory(app)`
  are where an application keeps its files, by the XDG Base Directory Specification: in
  `$XDG_CONFIG_HOME`, `$XDG_DATA_HOME`, `$XDG_CACHE_HOME` and `$XDG_STATE_HOME`, or else in
  `~/.config`, `~/.local/share`, `~/.cache` and `~/.local/state`. A variable that isn't an
  absolute path is ignored, as the specification says. They aren't made (`makeDirectories` in
  `Files`), and fail only without a home.

**`Args`** reads the command line by a description of it, and writes the help from the same:

```pascal
let cli := Command(
    name: "grep",
    about: "Finds lines that hold a pattern.",
    options: [
        flag("ignore-case", short: "i", help: "Ignore upper and lower case"),
        integerOption("max-count", short: "m", value: "NUM", help: "Stop after NUM lines"),
    ],
    arguments: [argument("pattern"), arguments("files", help: "Files to read")],
)
case cli.parse(args()) of
    Ok(p):
        if p.help then
            write(cli.usage(p.command))
        else
            search(
                p.text("pattern").value(),
                files: p.texts("files"),
                limit: p.integer("max-count"),
            )
    Err(e): writelnError("grep: {e}")
```

- An option is a `flag`, a `counter` (how often it is given), an `option` with text (and
  perhaps `choices`), an `integerOption` or a `realOption`. Each has a `long` name and can have
  a `short` one, a `help` text, and where it has a value also a name for that and a `default`.
- `argument` is one argument that isn't an option, `arguments` all that are left. `commands`
  are subcommands, each a `Command`. A command may have both, as `runner [TASK...]` beside
  `runner list`: a first word that names a subcommand chooses it, any other is the first
  argument, and a subcommand's name is an argument after `--` (`runner -- list`). The options
  of a command are valid after its subcommands too.
- It understands `-v`, `--out FILE`, `--out=FILE`, `-oFILE`, `-abc`, `--` and subcommands. An
  error names the argument.
- What was found is read by name: `p.flag(name)`, `p.count(name)`, `p.text(name)`,
  `p.integer(name)` and `p.real(name)` (an `Option` each), or all values with `p.texts(name)`,
  `p.integers(name)` and `p.reals(name)`. `p.command` is the subcommand, and `p.help` whether
  help was asked.

**`Processes`** runs other programs.

```pascal
let status := try run(path("sort"), ["-u"], input: Some(words), output: Some(sorted))
```

- `run(path, args)` waits until the program ends and gives its exit status, minus the signal if
  one ended it, or 127 if it couldn't be started.
- A `path` with a separator is that file: `path("./tool")` in the current directory. A name
  without one, `path("sort")`, is looked for in the directories of `PATH`, as a shell does,
  and one that isn't there is an `Err`. `findProgram("sort")` gives that file as an `Option[Path]`,
  without running it.
- With `output`, `errors` and `input` its standard output, error and input are files. Standard
  error goes with `output` if `errors` isn't given.
- `runForOutput(path, args)` takes what `run` takes but `output` and `errors`, and gives a
  `ProgramOutput`: the `status`, and what the program wrote to its standard output and error as
  the texts `output` and `errors`, read through pipes as it writes them. Output that isn't UTF-8
  is an `Err`.
- `directory` is where it runs; the paths of the files are still seen from here. `environment`
  adds variables to those of this program, or replaces them.
- It is the first of a process group of its own, which holds what it starts. After `timeout`
  milliseconds the group gets SIGALRM (14), and in a job or worker that is asked to stop SIGTERM:
  so a shell's command and what it started end together.
- Does it read this program's terminal (no `input`, and that terminal is this program's
  standard input), and has this program that in the foreground? Then its group gets the
  terminal, as a shell gives it to a command, until it ends. Ctrl-C and Ctrl-Z reach it and what
  it started, and this program goes on with the status, -2 after Ctrl-C. Ctrl-Z stops this
  program too, and `fg` lets both go on. A second program started while the first has the
  terminal doesn't get it, and stops if it reads it.
- No signal is blocked in it, also if this program has intercepted some (`Signals`).
- `openUrl(url)` opens an address in the web browser of the desktop, with `xdg-open`, without
  waiting.
- On Windows:
  - A path without an extension gets `.exe`. A name, `path("cmd")`, is looked for along `PATH`
    with `.exe` behind it, and as it is if it has an extension (`tool.bat`).
  - The arguments are quoted so that a program that takes its command line apart by the rules
    of Microsoft gets them as given.
  - `/dev/null` is `NUL`. A timeout gives -14.
  - The group is a job object, which ends what the program started at a timeout or a stop, and
    when this program ends. The console stays as it is: Ctrl-C reaches all programs on it.

**`Signals`** lets a program that is told to stop, with Ctrl-C or by the system, end as it
chooses.

```pascal
let stop := try interceptSignals([Signal.Terminate, Signal.Interrupt])
var running := true
while running and wait([stop.source(), net.source()]) is Ok(ready) do
    if 0 in ready and stop.poll().length() > 0 then
        running := false
```

- `interceptSignals` keeps the signals from ending the program: `Hangup`, `Interrupt`,
  `Terminate` or `WindowChanged`. They act again when the `Signals` goes.
- `s.source()` is for `wait` (`Sources`), and `s.poll()` gives those that came, each once.
  `raise(signal)` sends one to this program.
- It has to be called in the main code, not in a job or worker (an assertion), and before C libraries
  start threads, as one that runs already doesn't keep them back.
- On Windows they are the events of the console. `Interrupt` is Ctrl-C or Ctrl-Break,
  `Terminate` the closing of the console or the end of Windows, `WindowChanged` another size of
  the window. `Hangup` only comes from `raise`.

**`Sources`** waits for several things at once: a window, the network, a signal, a moment.

```pascal
while running and wait([ui.source(), net.source(), after(500)]) is Ok(ready) do
    if 0 in ready then
        for e in ui.poll() do
            app.handle(e)
```

- `wait(sources)` waits until at least one is ready, and gives the positions of those that are.
  If none of them waits for anything it gives `[]` at once. A signal doesn't end it.
- In a job or worker that was asked to stop it gives `Err(Stopped)` (§11.2), at once, also if a source
  is ready. The main code never gets that. A loop in a worker ends with it: one that throws the
  result away goes round without waiting.
- What can be waited for gives a `Source`, which is made again for each `wait`: `ui.source()`
  of `Gtk`, `net.source()` of `Curl`, `stop.source()` of `Signals`. The `poll` beside it never
  waits.
- `after(milliseconds)` is a moment. For libraries there are `readable(fds)`, `writable(fds)`,
  `s.within(milliseconds)`, which is ready then at the latest, `anyOf(sources)`, `nothing()`
  and `s.isNothing()`.
- On Windows the numbers for `readable` and `writable` are descriptors of the C runtime, or
  sockets and handles as `Win32` makes them. A pipe is looked at every 10 ms.

**`Strings`** works on text. Positions are byte offsets (§4.5.1).

```pascal
let fields := line.split(",")
let name := fields[0].trim().toUpperCase()
let count := try Integer.parse(fields[1])
writeln([name, "{count}"].join(separator: ": "))
```

| Call | Gives |
|---|---|
| `s.charCount()`, `s.byteLength()`, `s.slice(start, stop)` | see §4.5.1 |
| `s.find(p, start := 0)` | where `p` starts, an `Option[Integer]` |
| `s.startsWith(p)`, `s.endsWith(p)` | whether it does |
| `s.split(p)`, `parts.join(separator: p)` | the parts as a list, and one text from a list of texts or of `Char`s |
| `s.toLines()` | the lines, split at `\n` or `\r\n`; a line end at the very end starts no line |
| `s.trim()`, `s.trimStart()`, `s.trimEnd()` | the text without white space around it, before it or after it |
| `s.first()`, `s.last()` | the first or last `Char`, an `Option` |
| `s.replace(a, replacement: b)`, `s.replaceFirst(...)` | with each `a`, or the first one, replaced |
| `s.repeated(count)` | the text so many times |
| `s.toUpperCase()`, `s.toLowerCase()` | for every language; of a `Char` too |
| `s.toBytes()`, `ofBytes(data)` | the UTF-8 bytes, and the text of them |
| `Integer.parse(s)`, `Integer.parse(s, base: 16)`, `Real.parse(s)` | the number, a `Result` |
| `n.toHex(digits := 1)`, `n.toBinary(digits := 1)` | the digits of an `Integer`, with zeros in front up to that number |
| `x.toRoundedString(maxDecimals: 2)` | a `Real` with at most so many decimals, without zeros at the end: `2.5` |
| `s.globMatch(p)` | whether all of `s` fits a pattern with `*`, `?`, `[a-z]` and `[!...]` |
| `c.isLetter()`, `c.isDigit()`, ... | what kind of `Char` it is |

- The questions on a `Char` are `isLetter` (of any script), `isDigit` (`0` to `9`),
  `isLetterOrDigit`, `isAsciiLetter`, `isHexDigit`, `isWhiteSpace`, and `isUpper` and `isLower`
  (by the properties of Unicode). `UnicodeProperties` tells more.
- The case of a text is changed by the full rules of Unicode: `ß` becomes `SS`, and a `Σ` at
  the end of a word `ς`. That of a `Char` stays one character.
- `Integer.parse` takes a base from 2 to 36, with letters in either case after the 9, and no
  `0x`. `Real.parse` takes `[+-]digits[.digits][(e|E)[+-]digits]`.
- `toHex` and `toBinary` write capitals, and `-` before a negative number. `toRoundedString`
  rounds as `{x:0:d}` does (§2.8).
- `ofBytes` replaces invalid UTF-8 with U+FFFD. The separator of `split` and the target of
  `replace` can't be empty.

**`Encoding`** writes bytes as text, and back.

| To text | From text | Is |
|---|---|---|
| `data.toBase64()`, `data.toBase64Url()` | `ofBase64(s)`, `ofBase64Url(s)` | Base64 (RFC 4648); `padded: false` leaves out the `=` |
| `data.toHex(upper := false)` | `ofHex(s)` | two digits for each byte |
| `s.percentEncode(keep := "")` | `s.percentDecode()` | `%20` (RFC 3986), which leaves unreserved characters and those in `keep` |
| `s.formEncode()`, `pairs.formEncode()` | `s.formDecode()`, `s.formFields()` | form data, with `+` for a space |
| | `ofUtf8(data)` | strict UTF-8 |
| `s.toUtf16()`, `s.toUtf16Le()`, `s.toUtf16Be()` | `ofUtf16(units)`, `ofUtf16Le(data)`, `ofUtf16Be(data)` | UTF-16, as `List[UInt16]` or as bytes |

- Bytes are a `List[Byte]`, and Base64 takes a `String` too. What comes from outside can be
  wrong, so reading gives a `Result`, with the place of the first error.
- The pairs of a form are a `List[Entry[String, String]]`.
- `s.lenientPercentDecode()`, `s.lenientFormDecode()` and `s.lenientFormFields()` never fail,
  and read as the WHATWG URL Standard says: a `%` without two digits stays as it is, and bytes
  that aren't UTF-8 become U+FFFD.
- A byte order mark in UTF-16 is kept, as U+FEFF.

**`Unicode`** measures text on a terminal, and normalizes it, by Unicode 18.0.

```pascal
writeln("{name.pad(20)}{price.padStart(8)}")          { columns, also with "日本" in a name }
```

- `s.displayWidth()` is how many columns a text takes. It goes by extended grapheme clusters,
  what a reader sees as one character (UAX #29), each as wide as its widest character by East
  Asian Width (UAX #11). Wide and Fullwidth are 2, Ambiguous 1, control characters and marks 0,
  and an emoji of several code points 2.
- `s.toGraphemes()` gives the clusters, `s.fit(width)` as much of the start as fits in the
  width, and `s.pad(width)` and `s.padStart(width)` the text with spaces after or before it.
- `s.normalize(form)` gives the `NormalForm` `Nfc`, `Nfd`, `Nfkc` or `Nfkd` (UAX #15).
- `unicodeVersion()` is `18.0.0`.
- The tables are in `UnicodeData` (normalization, and the case and kinds of characters for
  `Strings`) and `UnicodeWidths`, which `tools/UnicodeTables.pst` writes from the Unicode
  Character Database.

**`UnicodeProperties`** tells what Unicode knows of a character, by the same version.

```pascal
case c.category() of
    UppercaseLetter..OtherLetter: writeln("a letter, {c.script()}")       { ж: a letter, Cyrillic }
    DecimalNumber: writeln("{c.numericValue().getOr(0.0)}")               { ٣: 3.0 }
    else: pass
for first, last in charactersWith("Script=Greek").value() do writeln("{first} to {last}")
```

| What | Gives |
|---|---|
| `c.category()` | its `GeneralCategory`, by the full names of the standard; those of a group stand together |
| `c.script()` | its `Script` |
| `c.numericValue()` | the number that it stands for, an `Option[Real]`: 3 for `٣`, 0.5 for `½` |
| `c.isIdentifierStart()`, `c.isIdentifierPart()` | whether a name can start with it, or go on with it (UAX #31) |
| `s.foldCase()` | the text for comparing without case: the same for `Straße` and `STRASSE` |
| `charactersWith(name)` | all characters with a property, as an `Option` of ranges, `List[Pair[Char, Char]]` |

- The two for identifiers are XID_Start and XID_Continue, which UAX #31 recommends. `_` can go on a
  name, but not start one.
- `foldCase` is the full folding of `CaseFolding.txt`, for no language in particular. It doesn't
  normalize.
- `charactersWith` takes the names of the standard, long or short, and matches them by UAX44-LM3:
  case, spaces, `_`, `-` and an `is` in front don't count. These are a general category or a
  group (`Lu`, `L`, `gc=L`), a binary property (`White_Space`, `Emoji`, `Alphabetic=No`), and
  `Script=`, `Block=` and `Grapheme_Cluster_Break=` with a value. Another name gives `None`.
- The binary properties are those of `PropList.txt`, `DerivedCoreProperties.txt`,
  `emoji-data.txt` and `DerivedBinaryProperties.txt`.
- A surrogate is no `Char`, so no range goes over them.
- A program carries the tables of what it calls: some 30 KB for `category`, 175 KB for
  `charactersWith`. They are in `UnicodePropertyData`, which `tools/UnicodeTables.pst` writes too.

**`Url`** takes an address apart, and puts it together (RFC 3986).

```pascal
let u := try Url.parse("https://example.org/search?q=tea&page=2")
writeln("{u.host.getOr("")} {u.queryValue("q").getOr("")}")    { example.org tea }
let next := try u.resolve("../about")
```

- A `Url` has `scheme`, `userInfo`, `host`, `port`, `path`, `query` and `fragment`, as they are
  written, so percent-encoded, and the host of IPv6 in brackets. `u.toString()` is the text
  again, and `u.isAbsolute()` says whether it has a scheme.
- `u.resolve(r)` is what the link `r` (a `Url` or text) means on the page `u` (§5.2
  of the RFC).
- The query is a list of pairs, `Entry[String, String]`, in order: `u.queryParameters()`,
  `u.queryValue(key)`, `u.withQuery(parameters)`, and for the text alone `parseQuery(query)`
  and `buildQuery(parameters)`. They are encoded as form data: `+` for a space, `%7E` for `~`.

**`Deques`, `PriorityQueues` and `SortedMaps`** have the collections that the core units haven't.

```pascal
var jobs: Deque[String] := deque()
jobs.pushBack("wash")
jobs.pushBack("dry")
while jobs.popFront() is Some(job) do
    writeln(job)

var queue: PriorityQueue[Task] := priorityQueue((a, b) => a.due < b.due)
```

| Type | Is | Made with | Unit |
|---|---|---|---|
| `Deque[T]` | a row that grows and shrinks at both ends | `deque()` | `Deques` |
| `PriorityQueue[T]` | gives the smallest first | `priorityQueue()`, or `priorityQueue(less)` | `PriorityQueues` |
| `SortedMap[K, V]` | a map in the order of its keys, which are `Ordered` | `sortedMap()` | `SortedMaps` |
| `SortedSet[T]` | a set in order | `sortedSet()` | `SortedMaps` |

- `Deque`: `pushFront`, `pushBack`, `popFront`, `popBack`, `first` and `last` (`Option[T]`),
  `length`, `d[i]` from the front (`P0001`), `in`, `indexOf`, `for`, `=` and hashing. What
  works on one element takes O(1), but `in` and `indexOf` O(n).
- `PriorityQueue`: `push`, `pop` and `peek` (`Option[T]`), and `length`. It has no `=`.
- `SortedMap` has what `Map` has (`P0008` for `m[k]` without the key), and
  - `firstKey` and `lastKey`, `first` and `last` (entries), all an `Option`;
  - parts, as iterators: `m.entriesFrom(lo)`, `m.entriesBelow(hi)`, `m.entriesUpTo(hi)` and
    `m.entriesBetween(lo, hi)`, from `lo` up to and not including `hi`;
  - `m.indexOf(key)`, how many keys are below `key`, an `Option[Integer]`.
- `SortedSet`: `add`, `remove`, `in`, `indexOf`, `length`, `first`, `last`, `for`, `toList`, and
  `elementsFrom`, `elementsBelow`, `elementsUpTo` and `elementsBetween`.
- Both are two-level B-trees with up to 128 entries in a chunk. Looking up takes O(log n),
  changing O(log n + 128) and `indexOf` O(log n + n / 128). They have `=` and hashing by
  contents, and print as `[k: v]` and `[a, b]`.
- In a sorted `List`, which needs none of these units, `xs.binarySearch(x)` gives the place of `x` as an `Option[Integer]`,
  `xs.lowerBound(x)` the first place whose element isn't below `x`, and `xs.upperBound(x)` the
  first whose element is above it.

The traits need no `uses` (§3.6), and are for code that is generic over the kind of collection, those of the language
too. All but `PriorityQueue`, whose elements only come in order by taking them out, are an
`Iterable` (§4.14) as well:

| Trait | Asks for | Had by |
|---|---|---|
| `Collection` | `length` | all |
| `Sequence[T]` | `length`, `first`, `last`, `elementAt` | `List`, `Array`, `Deque` |
| `Keyed[K, V]` | `length`, `get`, `getOr`, `keys`, `values`, `remove` | `Map`, `SortedMap` |
| `Distinct[T]` | `length`, `contains`, `toList`, `add`, `remove` | `Set`, `BitSet`, `SortedSet` |

**`Math`** has the functions of the C library on reals, with angles in radians: `sqrt`, `sin`,
`cos`, `tan`, `asin`, `acos`, `atan`, `atan2(y, x)`, `sinh`, `cosh`, `tanh`, `exp`, `ln`,
`log10`, `log2`, `power(x, y)` and `hypot(x, y)`, with the constants `Pi` and `E`.

- `isNan(x)` and `isInfinite(x)` ask for the special values.
- `round(x, decimals: 2)` gives a `Real`, rounded as `{x:0:2}` writes it:
  `round(2.675, decimals: 2)` is `2.68`.
- `sqrt`, `isNan` and `isInfinite` are an instruction or two where they are called, and so are
  `abs`, `min` and `max` of `System` on numbers.
- It is the one unit that declares libm. Others use it, rather than an `external "libm.so.6"`
  of their own.

**`Numbers`** has integers of any size and exact decimal fractions.

```pascal
let big := power(bigInt(2), 200)
let price := try Decimal.parse("19.99")
writeln("{big} {price * decimal(3)}")                    { ... 59.97 }
```

- `BigInt`: `bigInt(i)` and `BigInt.parse(s)`, also with a `base`, make one. It has `+`, `-` and `*`
  (also with an `Integer`), the comparisons and hashing; `quotient(a, b)`, `remainder(a, b)`
  and `divMod(a, b)`, which round toward 0 as `div` and `mod` do; `power(a, n)`,
  `powerModulo(a, exponent: e, modulus: m)`, `gcd(a, b)`, `abs(a)`, `sign(a)`, `isZero(a)`,
  `isOdd(a)` and `a.bitLength()`. `a.toInteger()` is an `Option`, and `a.toBase(b)` takes
  a base from 2 to 36.
- `Decimal` is a `BigInt` divided by 10 to the power of its scale. `decimal(x, scale := 0)` and
  `Decimal.parse(s)` (`[+-]digits[.digits]`) make one. `+`, `-` and `*` are exact, and the
  comparisons go by value. `quotient(a, b, scale: 2)` and `a.rescale(2)` round, by a
  `Rounding`: `HalfEven` if nothing is said, or `HalfUp`, `HalfDown`, `Down`, `Up`, `Floor`,
  `Ceiling`. `a.normalize()` takes the zeros off the end, `a.unscaled()` and `a.scale()` are
  its parts, and its text keeps the scale.

**`Random`** has pseudo-random numbers, from a `Generator`.

```pascal
var g := generator()
writeln(g.random(6) + 1)                                 { a die }
g.shuffle(var cards)
```

- `generator()` starts anywhere, `generator(seed)` gives the same numbers for the same seed.
- `g.random(n)` is from 0 to `n` - 1, each as likely. `g.random()` is a `Real` from 0 up to 1,
  `g.nextBits()` a `UInt64`, and `g.randomFrom(xs)` an element of a list.
- The numbers can be predicted (xoshiro256**, seeded through SplitMix64). For secrets there is
  `randomBytes(count)`, which comes from the system.

**`Binary`** reads and writes the fields of a file format.

```pascal
var r := byteReader(data)
let width := try r.readUInt32Be()
let name := try r.readSizedString()
var w := byteWriter()
w.writeUInt16Le(5)
```

| `read...` and `write...` | Of |
|---|---|
| `Byte`, `Int8` | one byte |
| `UInt16`, `Int16`, `UInt32`, `Int32`, `UInt64`, `Int64`, `Real32`, `Real`, each with `Be` or `Le` | a number, with the high byte first or last |
| `VarUInt`, `VarInt`, `VarZigzag` | a number in as many bytes as it needs: LEB128, and as `int64` and `sint64` of protobuf |
| `Bytes`, `String` | so many bytes, or that much UTF-8 |
| `SizedBytes`, `SizedString` | the same, after their length as a varint |

- A `ByteReader` has `position`, `remaining`, `atEnd`, `skip` and `seek`, a `ByteWriter` has
  `bytes` and `length`.
- Reading past the end is an `Err` with the offset, and leaves the reader where it was.
- A negative `VarInt` takes 10 bytes.

**`Hashes`** has checksums and hashes of bytes or a text.

```pascal
writeln(data.toSha256Hex())
var h := crc32()
h.update(first)
h.update(second)
writeln(h.value())
```

- `crc32` and `adler32` give a `UInt32`, `fnv1a64` and `xxHash64(data, seed := 0)` a `UInt64`,
  `sha1` and `sha256` a `List[Byte]`, and `data.toSha1Hex()` and `data.toSha256Hex()` text.
- Without data, `sha256()` and the others start a hash that takes its data in parts with
  `update`. `h.value()`, or `h.digest()` for the SHAs, gives what it is so far. Such a hash is
  an `OutStream` too (`Streams`).
- They aren't for passwords, keys and signatures.

**`Time`** has dates and times as values, with nanoseconds. They do what those of `java.time` in the JDK do, by the same names:
docs/java-time.md has the routine for each of its methods. `Time` knows no clock (`Clock`), and reads and writes ISO 8601 alone
(`TimeFormat` has the rest).

```pascal
let d := localDate(2026, month: 12, day: 18)
writeln(d.plusMonths(2))                                     { 2027-02-18 }
let start := try Instant.parse("2026-11-10T09:30:00Z")
writeln(start + ofHours(2))                                  { 2026-11-10T11:30:00Z }
if localTime(9, minute: 30) < noon() then
    writeln("in the morning")
```

| Type | Is | Made with |
|---|---|---|
| `Instant` | a moment, counted from 1970-01-01T00:00:00Z | `Instant.ofEpochSecond(s)`, `Instant.ofEpochMillisecond(ms)`, `Instant.now()` of `Clock` |
| `LocalDate`, `LocalTime`, `LocalDateTime` | what a calendar and a wall clock show, without a zone | `localDate(y, month: m, day: d)`, `localTime(h, minute: m, second: s, nanosecond: n)`, `d.atTime(t)`, `d.atStartOfDay()`, `midnight()`, `noon()` |
| `ZonedDateTime` | a date and time in a `ZoneId` | `i.atZone(z)`, `local.atZone(z)` |
| `OffsetDateTime`, `OffsetTime` | a date and time, or a time, with an offset from UTC | `i.atOffset(o)`, `local.atOffset(o)` |
| `Year`, `YearMonth`, `MonthDay` | a part of a date | `yearMonth(2026, month: 2)` |
| `Month`, `DayOfWeek` | `January` to `December`, `Monday` to `Sunday` | `d.month()`, `d.dayOfWeek()` |
| `Duration` | a length of time, in seconds and nanoseconds | `ofDays(n)`, `ofHours(n)`, `ofMinutes(n)`, `ofSeconds(n)`, `ofMilliseconds(n)`, `ofNanoseconds(n)`, `between(a, b)` |
| `Period` | years, months and days of the calendar | `period(years: 1, months: 2)`, `a.periodUntil(b)` |
| `Interval` | the instants from a start up to, not including, an end | `interval(start, end: e)`, `interval(start, d)` |
| `ZoneId`, `ZoneOffset` | the offsets from UTC of a place, one offset | `zoneId(name)` of `Clock`, `posixZone(rule)`, `tzif(name, data: bytes)`; `zoneOffset(hours: 1)`, `utc()` |

| To | Write |
|---|---|
| ask for a part | `d.year()`, `d.month()`, `d.dayOfMonth()`, `d.dayOfWeek()`, `d.dayOfYear()`, `t.hour()`, `t.minute()`, `t.second()`, `t.nanosecond()`, or `x.get(field)` for any field |
| go to another type | `x.toLocalDate()`, `x.toLocalTime()`, `x.toLocalDateTime()`, `x.toInstant()`, `x.toYearMonth()` |
| change a part | `d.withDayOfMonth(1)`, `t.withSecond(0)`, `x.with(field, value: n)`, `d.with(lastDayOfMonth())`, `t.truncatedTo(ChronoUnit.Minutes)` |
| count on | `x + duration`, `x - duration`, `x + period`, `x - period`, `d.plusDays(n)`, `d.minusMonths(n)`, `x.plusUnits(n, unit: u)`; `i.plusSaturating(duration)` stops at the first and last `Instant` |
| compare | `<`, `<=`, `>`, `>=`, `=` between two of a kind |
| know what lies between | `between(a, b)`, a `Duration`; `a.periodUntil(b)`, a `Period`; `a.unitsUntil(b, unit: ChronoUnit.Days)`, a number |
| calculate with durations | `a + b`, `a - b`, `-d`, `d * 3`, `d.dividedBy(2)`, `abs(d)` |
| get a number | `i.epochSecond()`, `i.toEpochMillisecond()`, `d.toEpochDay()`, `t.toSecondOfDay()`, `m.value()` of a `Month`, `duration.toMinutes()`, `duration.toMilliseconds()` |
| write it | `"{x}"` by ISO 8601 |
| read it | `LocalDate.parse(s)`, and so for each type |

Dates and times:

- The calendar is the Gregorian one, also for before it existed, and the years go from -999_999_999
  to 999_999_999.
- What doesn't exist panics (`P0020`), and so does what goes past these years. `isValidDate(y, month: m, day: d)`
  and `isValidTime(...)` ask that first, for numbers from outside.
- A day past the end of the new month becomes the last day of it. A `LocalTime` goes on after
  midnight.
- A `Period` can have negative parts, each on its own. `p.normalize()` makes whole years of the
  months. Adding one takes the years and months first, then the days.
- A field is a `ChronoField`, `IsoField` (`QuarterOfYear`, `WeekOfWeekBasedYear`), `JulianField`, or one of `WeekFields`, such as
  `isoWeeks().weekOfYear()`; a unit a `ChronoUnit` or an `IsoUnit`.
- Of an `Interval` there are `start()`, `end()` and `duration()`, `i in iv`, `overlaps(a, b)`
  and `abuts(a, b)`, and `overlap(a, b)` and `gap(a, b)`, which give an `Option`.

Zones:

- `posixZone` takes a rule of POSIX, such as `CET-1CEST,M3.5.0,M10.5.0/3`. `tzif` takes the
  data of a file in the format of RFC 8536 (versions 1 to 4; leap seconds are ignored), whose
  last rule goes for the time after its last change.
- `z.rules()` has the offsets: `offset(at)`, `isDaylightSavings(i)`, `transition(at)`, `nextTransition(i)` and others.
  `z.abbreviation(i)` is `CET` or `CEST`, and `z.id()` the name.
- `atZone` moves a time that was skipped, when the clock went forward, on by as much, and takes
  the first of two when the clock went back; `withLaterOffsetAtOverlap()` takes the second.
- A `Duration` added to a `ZonedDateTime` is an exact time. `plusDays`, `plusMonths`, `plusYears`
  and a `Period` change the date on the calendar, and then look for the instant again.
- `=` of two `ZonedDateTime`s asks that all of them is the same. `a.isEqual(b)` asks only for the same instant.

Text by ISO 8601:

- `2026-11-10T09:30:00.250Z`, `09:30` (no seconds if they are 0), `PT8H6M12.5S`, `P1Y2M3D` (`P0D` for nothing), `start/end` for
  an interval. Fractions have 3, 6 or 9 digits, and years past 9999 a `+`.
- A `ZonedDateTime` is `2026-11-10T09:30+01:00[Europe/Amsterdam]`, without brackets where the zone is an
  offset, which is `Z` if it is 0.
- An offset is read as `+01:00` or `+01`, and in an `Instant` also as `+0100`.
- Reading gives a `Result`, whose error says where the text is wrong or what doesn't exist. An interval can be `start/end`,
  `start/duration` or `duration/end`.

**`TimeFormat`** writes and reads dates and times by a pattern, as `java.time.format` does.

```pascal
writeln(d.format("EEEE d MMMM uuuu"))                        { Friday 18 December 2026 }
let day := try LocalDate.parse("18-12-2026", pattern: "dd-MM-uuuu")
writeln(localizedDate(FormatStyle.Long).format(day))         { December 18, 2026 }
```

- `x.format(pattern)` and `LocalDate.parse(s, pattern: p)`, and so for each type, also with `names`. The pattern is one of the program, so
  a wrong one panics. `readPattern(p)` gives a `Result`, for one that a user wrote.
- `ofPattern(p)` makes a `DateTimeFormatter`, which can be used many times: `f.format(x)`, `LocalDate.parse(s, formatter: f)`.
  `isoLocalDate()` and the others are the formats of ISO 8601, `rfc1123DateTime()` that of mail and HTTP. `localizedDate(style)`,
  `localizedTime(style)` and `localizedDateTime(date, time: style)` write as people of a language do.
- `f.parse(s)` gives `ParsedFields`, for a text that can be one of several types: `p.toLocalDate()`, `p.toInstant()`, `p.get(field)`.
- `dateTimeFormatterBuilder()` makes one in steps, with what no pattern can say: optional parts with a default, `parseCaseInsensitive`,
  a text for each value.
- After `parseLenient()` of a builder, one space in the pattern is any one space of Unicode in the text, as the no-break space that is
  often written before `PM`.
- The names are English. `names` is a `DateNames`, and `dateNames("nl")` of `lib/icu` gives that of another language.

| Letter | Is |
|---|---|
| `u`, `y`, `G` | year, year of the era (`uu` and `yy` are two digits, from 2000), era |
| `M`, `L` | month: `M`, `MM`, `MMM` (`Dec`), `MMMM` (`December`), `MMMMM` (`D`); `L` for a name that stands alone |
| `d`, `D`, `F`, `g` | day of the month, day of the year, the how manieth of its weekday in the month, the Modified Julian day |
| `E`, `e`, `c` | name of the weekday (`EEEE` in full), its number or name by the language's week |
| `Q`, `q` | quarter: `Q`, `QQQ` (`Q4`), `QQQQ` (`4th quarter`) |
| `Y`, `w`, `W` | week-based year, week of it, week of the month, by the language's week |
| `H`, `k`, `K`, `h`, `a`, `B` | hour from 0 to 23, 1 to 24, 0 to 11, 1 to 12, AM or PM, `in the morning` |
| `m`, `s`, `S`, `n`, `A`, `N` | minute, second, fraction, nanosecond, millisecond and nanosecond of the day |
| `VV`, `z`, `v`, `O`, `X`, `x`, `Z` | name of the zone, its abbreviation, the same without summer time, `GMT+1`, offset with `Z` for 0, offset, `+0100` |
| `'text'`, `''`, `[`, `]`, `p` | text as it is, a quote, a part that may be left out, padding |

- **`dd` is two digits, and `d` one or two.** `1-3-2026` isn't `dd-MM-uuuu`, but it is `d-M-uuuu`. `uuuu` is at least four digits.
- **A day that the month doesn't have** depends on the `ResolverStyle` of the formatter. `Smart`, which it is if nothing is said, takes the last day of the month for
  31 in a shorter one, and refuses 32. `f.withResolverStyle(ResolverStyle.Strict)` refuses 31 February, and `Lenient` counts on. `Strict` wants `uuuu` for the year,
  as `yyyy` says nothing without an era.

**`Calendars`** has the dates of the Japanese, Minguo, Thai Buddhist and Hijrah calendars, as `java.time.chrono` does.

```pascal
writeln(d.toJapaneseDate())                                  { Japanese Reiwa 8-12-18 }
writeln(d.toHijrahDate().lengthOfMonth())                    { 30 }
let f := localizedDate(FormatStyle.Long).withChronology(Chronology.ThaiBuddhist)
writeln(f.format(d))                                         { December 18, 2569 BE }
```

- `JapaneseDate`, `MinguoDate`, `ThaiBuddhistDate` and `HijrahDate` have the routines of a `LocalDate`, and `toLocalDate()` goes back. `ChronoLocalDate` is a
  date of any of them, `Chronology` the calendar itself.
- An adjuster needs the type of the date: `d.toHijrahDate().with(lastDayOfMonth[HijrahDate]())`.
- The Hijrah calendar is that of Umm al-Qura, for the years 1300 to 1600.

**`Clock`** says what time it is, and has the time zones of the system.

```pascal
writeln(LocalTime.now().format("HH:mm"))
let begun := monotonicMilliseconds()
work()
writeln("{monotonicMilliseconds() - begun} ms")
```

- `Instant.now()`, and `now` of each other type: in the zone of this computer, in a zone with `LocalDate.now(z)`, or by a `Clock` with `LocalDate.now(clock)`.
- A `Clock` tells the time: `systemClock(z)`, or for a test `fixedClock(i)`. `offsetClock` and `tickClock` change what another tells, and `clock(read)` is
  one of your own. A routine that takes a `Clock` can be tested without waiting.
- `monotonicMilliseconds()` and `monotonicNanoseconds()` count from some point and are never
  set, so they are for measuring.
- `zoneId(name)` takes a name such as `Europe/Amsterdam`, and reads it from the files under
  `TZDIR` or `/usr/share/zoneinfo`; or an offset, as `+01:00` or `UTC+1`. `availableZoneIds()` has all names. `systemDefault()` is the zone of this computer: `TZ`, which is
  a name, a file or a rule of POSIX, or else `/etc/localtime`; `GMT` if there is none.
- `ZonedDateTime.parse(s)` looks up the zone in the text by `zoneId`.
- On Windows:
  - The zones come from ICU, which Windows has since Windows 10 1903 (`icu.dll`). A program
    that reads a zone doesn't start without it.
  - The offsets are those of the tz database up to 2038, and after that by the yearly rule of
    the zone. For a zone that the database merged into another, as Europe/Amsterdam into
    Europe/Brussels, the history is that of the other.
  - Abbreviations are the short English names in ICU (`EST`, `GMT`), and else the offset
    (`+01`), where other systems have `CET`.
  - `systemZone()` is `TZ` (a name, or a rule such as `PST8PDT`), or the zone of Windows under
    its name in the tz database.

**`Net`** has TCP and UDP, over IPv4 and IPv6.

```pascal
let c := try connect("example.org", 80, timeout: Some(5000))
try c.write("GET / HTTP/1.0\r\n\r\n")
writeln(try c.readAll())
```

| Call | Does |
|---|---|
| `connect(host, port, timeout)` | makes a `ref Connection` to a name or an `Address` |
| `listen(port)`, `listen(address, port)` | makes a `ref Listener` |
| `l.accept(timeout)` | waits for the next connection |
| `c.read(var into, max)`, `c.readPiece()`, `c.readAll(timeout, maxBytes)` | reads what comes; `readPiece` a piece as text, `readAll` all until the other end closes |
| `c.write(data)`, `c.write(text)`, `c.closeWrite()` | sends bytes or text, and says that no more comes |
| `openUdp(port)`, `openUdp(address, port)` | makes a `ref UdpSocket` |
| `u.send(data, address, port)`, `u.receive(max, timeout)` | sends a message, and waits for one: a `Datagram` |
| `x.close()` | closes any of the three |
| `lookup(host)` | the `Address`es of a name |
| `ipv4(a, b, c, d)`, `Address.parse(s)` | an `Address`, with `isIpv6`, `toBytes` and `toString` |

- A `timeout` is in milliseconds, an `Option[Integer]`, and `None` waits as long as it takes.
  When it is over the error is `"timed out"`.
- `readAll` with a `maxBytes` gives an `Err` as soon as more than that has come. Without one, a sender that never stops fills the
  memory.
- A `Connection`, a `Listener` and a `UdpSocket` can go to a worker or a job (§11.2): both threads then have the same socket. It
  closes when both are closed or gone, and only then does the other side see the end, unless one calls `closeWrite`. One thread can
  read while the other writes. Without room for one more socket the other thread gets a closed one, whose first use says why.
- A `ref Connection` is a stream (`Streams`). `read` and `write` also have a form with a
  `timeout: Option[Integer]`.
- `x.fd()` is for `Sources`. `c.local()` and `c.peer()` are the two ends, each an `Endpoint`,
  and `localPort()` is the port of a listener or UDP socket.
- All three are resource records (§11.1), which close their socket when the last reference
  goes.

**`Terminal`** has colours, the cursor, and keys one at a time.

```pascal
let title := style().bold().foreground(BasicColor.Cyan)
writeln("Results".applyStyle(title, stream: Stream.Output))
let raw := try enterRawMode()
if try raw.readKey() is Some(key) and key is Character(c) then
    writeln("you typed {c}")
```

| Call | Is |
|---|---|
| `Stream.Output.isTerminal()` | whether the `Stream` (`Input`, `Output` or `Error`) is a terminal |
| `size()` | its `Size`, an `Option`: what the terminal says, else `COLUMNS` and `LINES` |
| `style()` | a `Style`, with `bold`, `dim`, `italic`, `underline`, `foreground(color)` and `background(color)` |
| `basic(c)`, `indexed(n)`, `rgb(r, g, b)`, `defaultColor()` | a `Color`; a `BasicColor` can be given as it is too |
| `s.applyStyle(style, stream: s)` | the text in that style, if the stream shows colours |
| `cursorTo(row, column: c)`, `cursorUp(n)`, `cursorDown(n)`, `cursorLeft(n)`, `cursorRight(n)`, `hideCursor()`, `showCursor()`, `clearScreen()`, `clearLine()`, `clearToEndOfLine()`, `enterAlternateScreen()`, `leaveAlternateScreen()` | text that does so when it is written; the alternate screen is a page of its own, as an editor takes, and leaving it brings the lines before back |
| `enterRawMode()` | a `ref RawMode`, in which keys come at once and aren't shown |
| `r.readKey(timeout)` | the next `Key`: `Ok(None)` if none came in so many milliseconds |

- Colours are shown if `colorEnabled(stream)`: the stream is a terminal, `NO_COLOR` isn't set
  or is empty, and `TERM` isn't `dumb`. `s.applyStyle(style)`, without a stream, always makes
  them, for who asked that once.
- A `RawMode` is a resource record, which puts the terminal back when it goes;
  `r.leaveRawMode()` does it sooner. `r.source()` is for `wait` (`Sources`), and is ready at
  once if there are bytes that aren't keys yet.
- `readKey` gives an `Err` when the input has ended or can't be read, after `leaveRawMode`, and when its
  job or worker was asked to stop.
- A `Key` is `Character`, `Control`, `Enter`, `Escape`, `Backspace`, `Tab`, `ArrowUp` and the
  other arrows, `Home`, `End`, `PageUp`, `PageDown`, `Insert`, `Delete`, `FunctionKey` or
  `Unknown`.
- `TerminalSystem` has what differs between systems: termios, or the console of Windows with
  its virtual terminal turned on.

**`Reflect`** is for programs that work with types in general, such as the reading and writing
of JSON. It isn't done while the program runs: `tools/Reflect` writes the code for the types
that are marked.

```pascal
type
    export Purchase = record
        export id: Integer
        export maxZoom: Integer := 3

procedure reflection()
    reflect[Purchase]()
    jsonKey[Purchase, Integer]((p) => p.maxZoom, "max_zoom")
```

`pst run tools/Reflect.pst -- Orders.pst` writes `OrdersReflect.pst` beside it, with a `decode` and
an `encode` for the type. A program that uses it too reads and writes a `Purchase` with the
libraries for formats (`JsonCodec`, `XmlCodec`):

```pascal
let text := JsonCodec::encode(purchase)
let purchase := try JsonCodec::decode[Purchase](text)
let all := try JsonCodec::decode[List[Purchase]](answer)
```

What goes wrong is a `DecodeError`, which has **all** the wrong values:

```pascal
case JsonCodec::decode[Purchase](text) of
    Ok(purchase): save(purchase)
    Err(Unreadable(message)): refuse(400, message)        { no JSON: `expected ',' at offset 22` }
    Err(WrongValues(wrong)):                              { JSON, but not a purchase }
        for w in wrong do writeln("{w}")                  { `items[2].price: expected a number, found a text` }
```

- What is reflected is marked in a procedure `reflection()` that nothing calls: `reflect[T]()`
  for a type (a generic one with any argument, `reflect[Page[String]]()`), `reflect(routine)`
  for a routine, and what a format says of a field, such as `jsonKey`. The field is read in a
  lambda, so that the compiler checks it. The fields of the types have to be exported.
- A type that can be read is `Decodable`: it has a maker (§8.2)
  `decode[D: Decoder](from: D): Result[T, DecodeError]`. One of your own says that a value is wrong with
  `Err(from.failure("'{text}' is no date"))`. One that can be written is `Encodable`, with
  `encode[E: Encoder](self: T, into: E)`. `Reflect` has both for `String`, `Integer`, `Real` and
  `Boolean`, and for `List[T]`, `Option[T]` and `Map[String, T]` if `T` has them. `tools/Reflect`
  writes both for each record, distinct type, enum and union that is marked; a generic one has
  them if its type arguments do. If the unit declares the `decode` of a type itself, the tool
  writes neither for it, and the unit has its `encode` too.
- The tool also writes `types()`, `routines()` and `invoke(name, args)`. With `--check` it only says
  whether the file is out of date.
- These are wrong: a value of another type, a field that is missing, a field that is given twice, and
  one that the record doesn't have. A field may be missing if it has a default, or is an `Option` (`None`) or
  a `List` (`[]`). With `skipUnknown: true` a field that the record doesn't have is passed over: use that for the
  answers of a service, which may get more fields later. A field that is `None` is left out when it is written.
- A `WrongValue` has a `message` and a `path`, a list of the keys of fields and the places of items from 0:
  `["items", 2, "price"]`. `path.pathText()` is `items[2].price`. After 100 wrong values the reading stops.
  A text that is broken anywhere is `Unreadable`, also if a value before that is wrong.
- `"{e}"` has a line for each wrong value, and `.message()` makes the error a text for `try`, where errors are
  texts: `try decode[Purchase](text).message()`.
- `Decoder` and `Encoder` are the traits for a format, which its reader and its writer have.
  `Tag`, `keyFor` and `hasTag` read what is said of a field. A `Decoder` gives an error by `failure` if the value is
  wrong, and `Unreadable` if the text is broken. After a wrong value `goPast(level)` is called: it leaves the records and
  lists that were entered since the reader was at `level`, and moves past the value. The generated codecs gather what
  is wrong in a `Collector`, and a `decode` of a record that you write yourself can do that too.
- A value whose type is only known when the program runs is a `ReflectValue`: `ReflectNone`,
  `ReflectBoolean`, `ReflectInteger`, `ReflectReal`, `ReflectString`, `ReflectList`,
  `ReflectRecord` or `ReflectVariant`. It is one more format: `x.toValue()` and
  `ofValue[T](v)`. `v.field(name)` and `v.withField(name, x: w)` read and replace a field.
- `types()` and `routines()` describe what is marked, with `TypeInfo`, `FieldInfo`,
  `RoutineInfo` and `ParameterInfo`.
- `invoke` gives what the routine gives as a `ReflectValue`: `ReflectNone` for a procedure. One
  that can fail (§6.1) has to be an `Err[String]`, which `invoke` passes on.

**`Workers`** does several things at once (§11.2). One answer and done? A job. Does it live on, or
give many? A worker.

```pascal
let loads := jobs[Tile](atOnce: 8)
for t in missing do loads.add(() => load(t))
for tile in loads.awaited() do map.show(tile)
```

```pascal
procedure search(words: Receiver[String], out: Sender[Found]): Err[Stopped]
    let index := loadIndex()
    for w in words do
        for f in index.find(w) do try out.send(f)

let searcher := worker(search)
searcher.send("tea")
searcher.close()
for f in searcher.awaited() do writeln(f.title)
```

- `jobs[T](atOnce)` is a group whose jobs each give a `T`, one at a time without `atOnce`. They
  begin in the order in which they were added. `j.add(() => ...)` never waits. The program can read
  answers while it adds jobs, and add more after it read all.
- `worker(run)` starts a worker. Its procedure has a `Receiver[In]` and a `Sender[Out]`, or only a
  `Sender[Out]`, and gives `Err[Stopped]`, or `Err` of an error of its own. With a lambda the types
  are written: `worker[String](out => scan(directory, out))`.
- The owner reads both in the same way. `x.ready()` goes through what is there now, and never
  waits. `x.awaited()` gives each as it comes, until all jobs are done, or the worker has ended.
  `x.source()` is for `wait` (`Sources`), and is ready while there is something to read, or the end
  to see. A loop over `ready()` can get the last message and the end in one go. From then on
  `x.source().isNothing()` is true, which is how to see that all is done.
- The owner sends with `w.send(message)`, which never waits. After `w.close()` the loop of the
  worker ends with the last message. `w.sender()` is a `Sender[In]` to it, for other workers.
- In the worker `for m in messages do` gives each message. `out.send(m)` waits while the line is
  full, for which there is room for 64 (`room`), and gives `Err(Stopped)` if nobody will read it. A
  `Receiver` has `ready()` and `source()` too. A `Sender` is `Sendable`, and a `Receiver` isn't.
- `x.stop()` asks to stop. Then each wait in it ends: its loop over messages, `awaited()` of
  its own jobs and workers, `send`, and `pause(milliseconds)`. One that computes long asks `stopping()`. Jobs in line never start. What
  was sent before can still be read.
- `w.join()` waits until the worker has ended, and lets go the messages that nobody read: for what may
  only happen after it, such as removing its files. For a worker that takes messages, `close` or `stop`
  comes first. For a `FallibleWorker` it gives the error of the worker, if that wasn't read yet: `try w.join()`.
- When the last copy of a group or a worker goes, it is asked to stop, and the program waits until it
  has ended. So none is left over, also after a `return` in the middle.
- A worker that gives another error than `Stopped` is a `FallibleWorker[In, Out, E]`. Its messages
  are read with `try for` (§4.14), which gets the error after the last one, once. If the owner asked it to
  stop, an error isn't passed on. A job that can fail gives a `Result`.
- The answers of a group have room for 64, as the messages of a worker: if nobody reads them, its
  jobs wait.
- A debug build says once on standard error that more than 10,000 messages are in line for a worker.
- `coreCount()` is how many threads the machine runs at once: `atOnce` for jobs that compute. For
  those that wait for a disk or a server 4 to 8 is a good number.

**`C` and `LibC`** are for calling C (§10).

- `C` has the types of §4.13, `s.toCString()`, `ofCString(p)`, `ofCBytes(p, count)`,
  `p.toBytes(count)`, `isNull(p)`, `addr(var x)` and `cast[T](x)`. `handle(r)` gives a `ref T`
  to C as the user data of a callback, and `ofHandle[T](p)` takes it back there. The pointer
  doesn't count as a reference, so the program keeps the `ref` as long as C may call.
- `LibC` has the routines of the C library (`libc.so.6`) as they are (§10.1), for the standard
  units and the libraries: memory, files and processes (`cOpen`, `cRead`, `fork`, `execv`,
  ...), `strtod`, `snprintf`, `clockGettime`, `setlocale`, and the records `Stat` and
  `Timespec`.

### 14.1 Libraries

Libraries come with the compiler too, but are less generally useful, may become a standard unit
later, or wrap one C library. `uses Json` finds them as it does a standard unit.

```pascal
uses IO, Json

let v := JsonValue.parse("\{\"user\": \{\"name\": \"Ann\"}}").value()
writeln(v.field("user").field("name").string().getOr("nobody"))
```

| For | Libraries |
|---|---|
| formats | `json`, `xml`, `toml`, `csv`, `md4c` (Markdown), `gumbo` and `libxml2` (HTML), `zlib`, `libarchive`, `qrcode`, `mvt` (map tiles) |
| the network | `curl`, `oauth2` |
| data | `sqlite`, `postgres` |
| text | `pcre2` (regular expressions), `icu` (languages and their rules) |
| a terminal | `display`, `prompts` |
| a window | `gtk3`, `cairo`, `rsvg` (SVG files), `glib`, `geoclue`, `libsecret` |
| the rest | `gexiv2` (photos), `geos` (polygons), `ecmascript` (the rules of JavaScript), `snippets` (tests), `pasthonsource` (writing Pasthon) |

**Details**

- They are ordinary Pasthon, without `external "pst"`, in `lib/NAME/` in the repository, and
  installed as `lib/` next to `units/`.
- `uses X` looks for `lib/*/X.pst` (or its platform file, §3.5) after the standard units and
  the directory of the program, so an `X.pst` of the program goes before that of a library. A
  library's `X.pst` with the name of a standard unit is never found, and a unit of the library
  that uses it is `E0114` (§3.5). A library can use the other units in its directory, and the
  other libraries.
- A library that wraps a C library is named after it, its directory and its units (`Pcre2`,
  `LibXml2`). One written in Pasthon is named after what it does (`QrCode`, `Csv`).
- Such a library has what the C library has, in a form that is comfortable in Pasthon: its types, an `Err` for a failure, memory that is
  freed by itself, and the calls that always go together as one. What the C library doesn't have, such as a widget or a behaviour of
  one program, belongs in the program, or in a library of its own. If the program can't make it, the library gets the parts
  of the C library that are missing.
- A program that uses one of the first kind needs the C library installed: it becomes a
  `DT_NEEDED` entry of the executable (§10.1).
- As in the standard units, the name of a file or directory is a `Path`, and one that can be
  left out an `Option[Path] := None`. A name inside a file, as in an archive, is a `String`.

**`json`**: `Json` has JSON as a tree, and `JsonCodec` reads it into your own types
(`Reflect`).

- `JsonValue.parse(s)` gives the tree, a `JsonNull`, `JsonBoolean`, `JsonNumber`,
  `JsonString`, `JsonArray` or `JsonObject`. `v.toString()` is the text on one line.
- Reading it never fails. `v.field(key)` gives the value of a member, and `JsonNull` if there is
  none, so that steps can follow each other. `v.string()`, `v.integer()`, `v.real()` and
  `v.boolean()` give an `Option`, which is `None` if the value is of another kind, and
  `v.items()` a list, which is then empty. `is` asks for the kind:
  `if v.field("chunks") is JsonArray(list) then`. `v.isNull()` is there too.
- `v.get(key)` gives an `Option[JsonValue]`, for where a member that is missing and one that is
  `null` differ.
- `number(x)` makes a `JsonNumber`, and `s.quote()` a text with quotes and escapes.
- It follows RFC 8259, up to 512 levels deep. An object keeps the order of its `Member`s and a
  number its text. Errors have the byte offset.
- `JsonCodec::decode[T](text, skipUnknown := false)` reads a `T` without a tree in between, and
  `JsonCodec::encode(x)` writes on one line. `T` is `Decodable` and `Encodable` (`Reflect`, §14): a
  type that `tools/Reflect` wrote them for, or a `List`, `Option` or `Map` of one.
  - A record is an object, `None` is `null` or left out, an enum member its name, and a union
    an object with the name of the variant as its one key. `jsonKey[R, F](field, key)` gives a
    field another key.
  - What is wrong is a `DecodeError` (`Reflect`, §14), with all wrong values. A key that the record doesn't have is
    one of them, unless `skipUnknown` is true, as the answers of a web service need.

**`xml`**: `Xml` has XML 1.0 with namespaces, as a tree or one thing at a time, and `XmlCodec`
reads it into your own types.

```pascal
let doc := try Document.parse("<a><b id='1'>hi</b></a>")
for b in doc.root.children("b") do
    writeln("{b.attribute("id").getOr("")}: {b.textContent()}")
```

- A `Document` has a `root: Element`, whose `children` are `Node`s: `Element`, `Text`,
  `Comment` or `Instruction`. `e.elements()` are the elements in it,
  `e.children(local, uri := "*")` those with a name, and `e.child(local)` the first of them.
  `e.attribute(local)` and `e.textContent()` give text.
- `d.toXml(indent := "")` writes it, and so does `e.toXml()` for an element. An indent is only used in elements that hold no text.
  `writer()` writes as it goes, with `writeStart`, `writeAttribute`, `writeText`, `writeCData`,
  `writeComment`, `writeEnd` and `text`.
- `reader(text)` with `r.nextEvent()` gives an `Event` at a time: `StartTag`, `EndTag`, `Text`,
  `Comment`, `Instruction`, `Doctype` or `EndOfDocument`. `<a/>` gives a start and an end. A
  name is a `QName`, with `prefix`, `local` and `uri`. In texts references are replaced, and
  line ends are `\n`; a CDATA section is a `Text` with `cdata`.
- Elements go up to 512 levels deep, and errors have the line and column. Only the five
  entities of XML itself and references to characters are read: a DTD is kept as text, and an
  entity of it is an error where it is used.
- `XmlCodec::decode[T](text)` and `XmlCodec::encode(x)` are as those of `JsonCodec`. A record is an element
  with the name of its type or field, and its fields are elements in it, or attributes by
  `xmlAttribute[R, F](field)`. A list is its element repeated, and `None` a field that is
  missing. `xmlName[R, F](field, name)` gives another name. `xmlText[R, F](field)` is for an element with attributes and
  text, `<price currency="EUR">2.50</price>`: that field is the text, and the others are attributes. An element that is read
  as a text by itself may have no attributes, unless `skipUnknown`.

**`toml`**: `Toml` has TOML 1.0. `TomlValue.parse(s)` gives the tree, a `TomlString`,
`TomlInteger`, `TomlFloat`, `TomlBoolean`, `TomlDateTime`, `TomlLocalDateTime`,
`TomlLocalDate`, `TomlLocalTime`, `TomlArray` or `TomlTable`, with the dates and times of
`Time`.

- It is read as JSON is: `t.field(key)`, `string`, `integer`, `real` (of a float or an
  integer), `boolean` and `items`, also on an `Option`; and `t.lookup("a.b")`, `t.members()`
  and `t.keys()`. `is` reads a date: `if v is TomlLocalDate(d) then`.
- `t.toString()`, `t.toInlineString()` and `s.quote()` write it.
- A key that is there twice and a table that is defined again are errors. Tables and arrays go
  up to 512 levels deep, a table keeps its order, and errors have the line and column.

**`csv`**: `Csv` has tables in text, by RFC 4180, with a separator and quote of your choice.

```pascal
try for fields in reader(text, separator: ';') do
    writeln(fields[0])
```

- `reader(text)` gives a record at a time, and `parse(text)` all of them, as
  `List[List[String]]`. A line can end in CRLF, LF or CR, and empty lines are skipped. Errors
  have the line and column.
- `records.toCsv(lineEnd := "\r\n")`, `fields.formatRecord()` and `s.formatField()` write
  it, with quotes only where they are needed.

**`zlib`**: `Zlib` compresses by deflate (RFC 1951), in Pasthon, so on every system.

- `data.compress(level := 6, format := Format.Zlib)` and
  `data.decompress(format := ..., maxSize: None)` do so at once. The level is from 0, not
  compressed, to 9. The `Format` is `Zlib`, `Gzip` or `Raw`, or `Detect` to read one of the
  first two. With `maxSize` a small file that becomes huge (a "zip bomb") is an `Err`.
- `readGzip(path)` and `writeGzip(path, data)` are for a whole file, and `openGzip(path)` with
  `read`, and `createGzip(path)` with `write` and `close`, for one in parts. A `GzWriter` is a
  resource record (§11.1), which ends and closes its file if that wasn't done.
- `deflating(target)` is an `OutStream` that writes compressed to another one, which is
  `d.target`; `d.finish()` ends it. `inflating(source)` is an `InStream` that gives what it
  reads from another one decompressed. Each piece of 64 KB is decompressed whole. `deflater()`
  and `inflater()`, with `update` and `finish`, do it for parts that you bring yourself.
- It decodes with tables, and finds repeats with hash chains (RFC 1951 §4), lazily from level 4
  up. Each block is written as it is, with the fixed codes or with its own, whichever is
  smallest. For 50 MB it took 3 to 3.5 times as long as the zlib in C (#206).

**`curl`**: `Curl` has HTTP and HTTPS, and WebSockets, on libcurl (`libcurl.so.4`, 7.87 or
later).

```pascal
let r := fetch(Request(url: "https://example.org", timeoutMs: Some(5000)))
if r.error = "" then
    writeln("{r.status} {r.text()}")
```

- `fetch(r)` sends one request and waits for it. `startTransfers()` gives a `ref Transfers`,
  whose requests go on beside the program, together with what else it does:
  ```pascal
  let net := startTransfers("my program")
  let id := net.send(Request(url: url, outputFile: Some(file)))
  while net.activeCount() > 0 and wait([net.source()]) is Ok(_) do
      for r in net.poll() do
          writeln("{r.id}: {r.status}")
  ```
- A `Request` has the options of libcurl as its fields, with their names and defaults:
  `method`, `url`, `httpHeader`, `followLocation`, `timeoutMs`, `userName`, `caInfo`, `proxy`,
  `resolve` and so on, with constants as `AuthBasic` and `TlsV12`. `net.get(url)` is for a
  plain download, which follows redirects and has time-outs. An option that the installed
  libcurl lacks ends the request with the code of curl; `features()` says what it has.
- The body to send is in `postFields`, in a file (`uploadFile`), a form (`mimePost`, a list of
  `MimePart`s), or comes from the program (`uploadPieces`, then `net.feed(id, bytes, last)`).
  That of the answer is kept, or written to `outputFile`, or taken as it comes (`outputPieces`,
  then `net.take(id)`, or `net.take(id, var into)` with an `OutStream`).
- `net.poll()` gives each `Response` that is complete: `id`, the `code` and `error` of curl (0
  and "" if it worked), `status`, `headers`, `body`, and what curl knows of it by the names of
  its `CURLINFO_*`: `effectiveUrl`, `redirectCount`, `primaryIp`, `totalTime` (in
  microseconds), `sizeDownload`, `httpVersion`, `certInfo` and more. `r.header(name)` finds one
  without regard to case, `r.text()` is the body as text, and `r.saveTo(path)` writes it to a
  file.
- `net.cancel(id)`, `net.pause(id, paused: true)` (an `Err` if there is no such request),
  `net.progress(id)` and `net.activeCount()` are about the requests that are under way.
- `maxFileSize` of a `Request` limits what comes back. A larger response ends with curl's code 63, also for `fetch`, which has no
  limit without it.
- `startTransfers` takes the name of the program (`agent`), `maxBytes`, `maxHostConnections`,
  `maxTotalConnections`, `multiplex` and `cookies`. With `cookies` the requests share their
  cookies, which `net.cookieList()` and `net.setCookieList(line)` read and change.
- A `ws://` or `wss://` address opens a WebSocket. `net.wsSend(id, text)`, or with `data` and
  `flags`, sends a message, and `net.wsReceive(id)` gives those that came, as a `WsMessage`
  with `data` and `flags` (`WsText`, `WsBinary`, `WsClose`, `WsPing`, `WsPong`). Its `Response`
  comes when it ends.
- A `Transfers` is a resource record (§11.1).

**`oauth2`**: `OAuth2` gets access tokens by OAuth 2.0, for programs on the desktop and
services. It makes the forms and reads the answers, and the program sends them, so that it can
go on with other things.

- To sign in with a browser (RFC 8252) there are `pkce()` (RFC 7636, S256),
  `authorizeUrl(...)`, and `listenLoopback()`, which waits for the browser to come back:
  `lb.redirectUri()`, `lb.source()` and `lb.poll(state)`, which answers the browser, checks the
  state, and gives the code, the error of the server, or `None` while neither came. Then
  `codeForm(...)`.
- For a device without a browser (RFC 8628) there are `deviceForm`, `DeviceCode.parse`,
  `d.deviceTokenForm(clientId)` and `DevicePoll.parse`, which gives `Pending`, `SlowDown` or
  `Granted`. A service uses `clientCredentialsForm`.
- `net.post(endpoint, form: f)` sends a form. `Token.parse(body, now)` gives a `Token`, with the
  access and the refresh token, the type, the scope and `expiresAt`. `t.authorization()` is for
  the header, `t.needsRefresh(now)` says whether it ends within a minute, and
  `t.refreshForm(clientId)` asks for a new one. As text it leaves out its secrets.
- `discoveryUrl(issuer)` and `Provider.parse(body, issuer: i)` find the addresses of a server
  (RFC 8414), and check who it says it is.

**`sqlite`**: `Sqlite` has SQL databases in a file, on SQLite (`libsqlite3.so.0`; on Windows
its own `winsqlite3.dll`).

```pascal
let db := try openDatabase(path("music.db"))
try db.executeScript("CREATE TABLE IF NOT EXISTS song (name TEXT, year INTEGER)")
_ := try db.execute("INSERT INTO song VALUES (?, ?)", ["Roxanne", 1978])
for row in try db.query("SELECT name FROM song WHERE year < ?", [1980]) do
    if row["name"] is String(name) then
        writeln(name)
```

- `openDatabase(path, mode)` opens a file, as `ReadOnly`, `ReadWrite` or `Create`, and
  `openMemoryDatabase()` a new database in memory, which is gone when it is closed. (SQLite
  takes the name `:memory:` for that too, so a file that is called so is written `./:memory:`.)
  `db.path` is the file, `None` in memory.
- `db.executeScript(script)` runs several statements without parameters,
  `db.execute(sql, parameters)` one, and gives how many rows it changed,
  `db.query(sql, parameters)` gives the rows, and `db.queryRow(sql, parameters)` the first.
- Parameters take the place of the `?`s in order, as a `SqlValue`: an `Integer`, a `Real`,
  a `String`, a `List[Byte]` or `SqlNull`. They are never put in the text of the SQL.
- `db.prepare(sql)` gives a `Statement` to run more than once, with `execute`, `query`, or
  `bind` and then `step`.
- A `Row` has `columns` and `values`, read as `row[i]` or `row["name"]`. `v.isNull()` is there
  too.
- `db.begin(mode)` starts a `Transaction` (`Deferred`, `Immediate` or `Exclusive`), which
  `t.commit()` or `t.rollback()` ends. One that is dropped is rolled back.
  `db.inTransaction()`, `db.lastInsertRowid()` and `db.changes()` ask for the state.
- Errors are the messages of SQLite. `Database`, `Statement` and `Transaction` are resource
  records (§11.1).

**`postgres`**: `Postgres` has databases on a server of PostgreSQL, on libpq (`libpq.so.5`; on
Windows `libpq.dll`).

```pascal
let db := try connect("postgresql://app@localhost/shop")
_ := try db.execute("insert into song (name, year) values ($1, $2)", ["Respect", 1967])
for row in try db.query("select name, year from song where year < $1", [1970]) do
    if row["name"] is String(name) then
        writeln(name)
```

- `connect(parameters)` takes a URI or `host=... dbname=...`, as libpq reads them. The rest comes
  from the environment (`PGHOST`, `PGPASSWORD`) and `~/.pgpass`. TLS is `sslmode` in there.
- `db.execute`, `db.query`, `db.queryRow`, `db.executeScript` and `db.prepare` are as in `Sqlite`.
  Parameters take the place of `$1`, `$2` and so on.
- A `SqlValue` is a value of Pasthon itself: a `Boolean`, `Integer`, `Real`, `Decimal`
  (`numeric`), `String`, `List[Byte]` (`bytea`), `Instant` (`timestamptz`), `LocalDateTime`,
  `LocalDate`, `LocalTime`, a `SqlArray`, or `SqlNull`. A value of another type (`uuid`, `jsonb`,
  an enum) is a `String`, and so is one that Pasthon's type doesn't have, as the date `infinity`.
- A parameter goes as a text, of which PostgreSQL finds the type by its place in the SQL. Where it
  can't, the SQL says it: `$1::integer`.
- An error is a `PostgresError`: the `message`, PostgreSQL's code in `state` (`23505` is a key that
  is there already), `detail`, `hint`, the `table`, `column` and `constraint` that it is about, the
  `position` in the SQL, and `connectionLost`. `db.reset()` makes a lost connection again.
- `db.begin(isolation)` starts a `Transaction`, which `t.commit()` or `t.rollback()` ends. One that is
  dropped is rolled back. A `commit` after a statement failed is an error with state `25P02`, as
  PostgreSQL rolls it back then without saying so.
- `db.listen(channel)` listens to `NOTIFY`, `db.notifications()` gives what came, and `db.source()` is
  what `wait` of `Sources` waits for.
- How long a statement may take is a setting of the server, `set statement_timeout = '5s'`. A job or
  worker that is asked to stop stops its statement on the server too, and gets an error.
- There is no `COPY`, and no pool: each worker opens its own connection.
- `decode[Song](rows)` of `PostgresCodec` makes records of rows, by the codecs of `tools/Reflect`
  (§14). The path of a wrong value begins with the place of its row, from 0: `[2].name`. `sqlName(field, name)` names the column of a field that is called otherwise.

**`pcre2`**: `Pcre2` has regular expressions, on PCRE2 (`libpcre2-8.so.0`), always in UTF-8.

```pascal
let number := try compile("(\\d+)-(\\d+)")
if (try number.find(line)) is Some(m) then
    writeln(m.groupText(1))
```

- `compile(pattern, flags)` gives a `ref Regex`, or an error with its place in the pattern.
  `r.matches(text)` is about the whole text, `r.find(text, start)` gives the first `Match` and
  `r.findAll(text)` all. Each gives a `Result`: PCRE2 gives up on a match that takes too many steps, as `(a+)+$` can for a text
  that was made for it, and that is an `Err`.
- `m.group(1)` and `m.group("name")` give the byte range of a group, and `m.groupText(...)` its
  text.
- `r.replaceFirst(text, replacement: t)` and `r.replaceAll(...)` put `t` in its place, in which `$1`
  and `${name}` are groups and `$$` is a `$`. `r.split(text)` splits, and `s.escape()` makes a
  pattern that fits `s` itself.
- A `Regex` never changes, so a constant can hold one (§5.1). It is a resource record, and is
  compiled to machine code where PCRE2 can.

**`icu`**: `Icu` writes numbers, dates and times as they are written in a language, by ICU 74
(`libicui18n.so.74`) and the data of CLDR, as the `Intl` of JavaScript does. The language is a
BCP 47 tag: `formatNumber("nl", 1234.5)` is `1.234,5`.

- `formatNumber(locale, x, minFractionDigits, maxFractionDigits, grouping,
  maxSignificantDigits)`, `formatInteger(locale, n)` and `parseNumber(locale, text)` are about
  numbers.
- `formatDate(locale, date, skeleton: "yMMMd")`, or with an `instant` and a `zone`, puts the
  fields that the skeleton (TR 35) names in the order of the language. `formatRelative(locale,
  value, timeUnit, numeric, style)` gives `3 days ago` and `yesterday`.
- `pluralCategory(locale, x)` is from `zero` to `other`, and `languageName(locale, code)` the
  name of a language.
- `Locale.parse(tag)` takes a tag apart as `Intl.Locale` does: a `Locale` has `language`, `script`,
  `region`, `variants` and `baseName`, with the old names replaced (`cnr` is `sr-ME`). It is
  an `Err` for what isn't a tag. `l.maximize()` adds what is most likely, for a tag or a
  `Locale`: `sr` is `sr-Cyrl-RS`.

**`display`**: `Display` has tables, progress bars and log lines in a terminal.

```pascal
var t := table(title: "Songs")
t.addColumn("Name")
t.addColumn("Year", align: Align.Right)
t.addRow(["Roxanne", "1978"])
for line in t.toText() do
    writeln(line)
```

- `t.toText(width)` gives the lines of a table, `None` being as wide as it needs. The wide
  columns share what there is. A cell that doesn't fit goes on in the next line
  (`Overflow.Wrap`), or is cut off with `…` (`Cut`). The `Borders` are `Box`, `Rounded`,
  `Ascii` or `Spaces`. `s.wrap(width)` and `s.cut(width)` do the same for a text.
- `progress(stream, perSecond)` gives a `ref Progress`, which has the last lines of the
  terminal. `p.addTask(description, total, bytes)` gives a number for a task, `None` being an
  unknown total, and `p.advance(id, amount)`, `p.setTotal`, `p.setDescription` and
  `p.removeTask(id, keep)` change it. A line has the description, the bar, the count, the speed
  and the time left.
  - It is drawn again at most `perSecond` times in a second. `p.refresh()`, and `p.source()`
    for `wait` (`Sources`), draw what was held back. `p.render(now)` gives the lines as text.
  - The speed is an average in which the last time weighs most: what was 15 seconds ago counts
    for 0.1.
- `p.log(level, message: m)` (`Debug`, `Info`, `Warning` or `Error`), `p.printLine(text)` and
  `p.printTable(t)` write above the bars. `logLine(time, level, message, color)` is how such a
  line looks.
- If the stream isn't a terminal there are no bars, and no colours if not `colorEnabled`
  (`Terminal`).
- `n.formatBytes()`, `n.formatRate()` and `d.formatDuration()`, of a `Duration`, give `12.4 MB`, `1.2 MB/s` and
  `1:05`, and `formatCount(done, total)` both.
- A `Progress` is a resource record (§11.1), which clears its bars and shows the cursor again.

**`prompts`**: `Prompts` asks questions in a terminal.

```pascal
if ask("Your name?") is Some(name) and confirm("Sure, {name}?") is Some(sure) then
    writeln(sure)
```

| Call | Gives |
|---|---|
| `ask(question, default, check)` | a line of text; `check` can refuse it, and says why |
| `askSecret(question, check)` | the same, without showing it |
| `choose(question, options, disabled)` | the number of an option, chosen with the arrows, or by typing a part of it |
| `chooseSeveral(question, options, ticked, disabled)` | the numbers of those that are ticked, with Space |
| `confirm(question, default)` | yes or no |

- Each gives an `Option`, which is `None` after Ctrl-C, Escape, or the end of the input. The
  terminal is always put back.
- `disabled` gives the options that can't be chosen, with the reason, which is shown. `ticked`
  has those that are ticked at the start.
- They are drawn on standard error. Where the input isn't a terminal they read a line, so that
  a script can answer: the text or the number of an option, several with commas, an empty line
  for those that were ticked and `none` for none of them, `y` or `n`.
- To wait for other things at the same time, `asking`, `askingSecret`, `choosing`,
  `choosingSeveral` and `confirming` give a `ref Prompt`. `p.source()` is for `wait`
  (`Sources`), `p.step()` takes the keys that came, `p.finished()` says whether it is done, and
  `p.answer()`, `p.choice()`, `p.choices()` and `p.confirmed()` are what was answered.

**`gtk3`**: `Gtk` makes windows, on GTK 3 (`libgtk-3.so.0`), and `Cairo` draws in them. Widgets
are numbers, and what the user does comes as events:

```pascal
let app := try ui(offscreen: false)
let win := app.window("Hello", width: 300, height: 100)
let button := app.button("Press me")
app.put(win, child: button)
app.show(win)
var running := true
while running do
    _ := wait([app.source()])
    for e in app.poll() do
        if e.kind = EventKind.Quit then
            running := false
        else if e.widget = button then
            app.message(win, text: "Thank you")
```

| To | There are |
|---|---|
| put widgets together | `column`, `row`, `scroller`, `split`, `expander`, `board`, `overlay`, `frame`, `popover`, `put`, `putOver`, `clear`, `remove` |
| show | `label`, `markupLabel`, `image`, `animation`, `spinner`, `separator`, `canvas` |
| let the user choose | `button`, `iconButton`, `imageButton`, `toggle`, `iconToggle`, `checkBox`, `radios`, `choice`, `combo`, `listBox`, `slider`, `calendar`, `colorButton`, `linkButton`, `iconLink`, `imageLink` |
| let the user type | `entry`, `searchEntry`, `textArea` |
| ask | `message`, `confirm`, `ask`, `openDialog`, `saveDialog`, `dialogWindow`, `menu`, `popoverButton` |
| change a widget | `setText`, `setMarkup`, `setActive` (`isActive`), `setSpinning`, `setVisible`, `setEnabled`, `setTooltip`, `setSize`, `setStyle`, `setOpacity`, `setMixed`, `setCursor`, ... |
| use icons of your own | `addIconPath(directory)`: each file in it by its name, `x-symbolic.svg` in the colour of the text |

All are called on the `ref Ui`. The fine points:

- *Events.* `ui.poll()` never waits, and `ui.source()` covers all that GLib waits for. The
  close button of a window only gives a `Quit`. `ui.remove(widget)` takes a widget away with
  all in it, as `ui.clear(container)` does with its contents. Their numbers are gone then: a
  call with one panics, and their events that weren't given yet are dropped.
- *Places.* On a `board` each widget has a place and size of its own
  (`ui.place(board, child, bounds)`, `ui.setBounds(widget, bounds)`), which stay when the
  window grows. `ui.bounds(widget, window)` says where a widget, or a menu, is. A `split` has a
  handle that can be dragged, which gives a `Change` with the position as `index`, or
  `DoubleClick`; `position` and `setPosition` read and set it. `scroller` takes a `height` that
  can be `None`, `fixedWidth`, `wholeHeight` for one that is as high as what is in it and doesn't scroll down, and `maxHeight` for one that is so up to
  a height.
- *One over another.* `ui.overlay(content)` holds a widget, and `ui.putOver(overlay, child, passThrough)` lays others over it, as big as the first: a
  canvas that darkens it, or a label. With `passThrough` the pointer's input goes on to what is under `child` where that doesn't take it, and
  `setInputShape(canvas, parts)` says which parts of a canvas do.
- *A list.* `ui.listBox()` is empty, and `put` adds any widget as a row. Choosing one gives a `Row` with its `index`; `setActivatable(list, index, false)` prevents that for
  one row. A `listBox(selection: true)` has a selected row as well (`selectRow`, `selectedRow`), and gives a `Change` when the user selects another. `remove` of the widget
  takes its row away.
- *A popover.* `ui.popover(at, content, takesFocus)` makes a small window that hangs under a widget, for `open` and `close`
  (`isOpen`). It gives `Closed`. With `takesFocus` false the focus stays where it is, as for suggestions under a text that is
  being typed; `setFocusable(list, false)` keeps a click in it from taking the focus too.
- *Sizes.* `width` and `height` are what a widget has, `naturalWidth` what it needs to show all, and `minimumWidth` the least it can
  have. A window doesn't get narrower than what is in it. For a bar that leaves out its labels where they don't fit, put
  it in a `scroller(1, fixedWidth: true, wholeHeight: true)`, and compare the `naturalWidth` of the bar with the `width` of the scroller.
- *Drawing.* `ui.present(canvas, surface)` shows a `Surface` of `Cairo`. `decodeImage(data)`
  and `loadImage(path)` read pictures.
- *Threads.* Only the main thread has windows: `ui` in a job or a worker panics (§11.2). But a job
  can decode a picture: `decodePixels(data)` gives its `Pixels`, a plain value, and
  `image(pixels)` of `Cairo` an `Image` of them, in the main thread.
- *Choosing.* Of a `choice` and `radios`, a choice gives a `Commit` with its `index`
  (`selected`, `setSelected`). The list of a `choice` or `combo` gives `Opened`, `Highlight`
  and `Closed` (`isOpen`), and Escape in a `combo` gives `Cancel`, after
  the `Closed` of an open list. The close of a menu gives `Closed` too. `setMixed` makes a
  toggle or check box neither on nor off. A `calendar` gives `Change` for a day, also one in
  the month before or after, `Browse` for another month or year, and `Commit` for a double
  click (`calendarDate`, `setCalendarDate`).
- *Typing.* An `entry` and a `textArea` give a `Change` when the user types, a `Commit` when they are done, and a `Click`. An entry or `combo` shows its `placeholder` while it is empty
  (`setPlaceholder`), and `setMaxLength` limits it; GTK has neither for a `textArea`. `trackFocus(widget)` gives `FocusIn` and `FocusOut`. A list of
  suggestions is made of an `entry`, a `popover` and a `listBox`, with `entryKeys` and `blockKeys` for the arrow keys. `hasSelectedText(window)` is whether the focus has a selection.
  `selection` and `setSelection` read and set the cursor and what is selected, in characters.
- *Keys.* `entryKeys` gives the keys typed in an entry or a `textArea`, `blockKeys(widget, keys)` keeps keys
  from it (`AllKeys` for all). `windowKeys(window)` gives those that the focus leaves alone, and `dropFocus(window)` takes the focus away. A
  canvas with the focus gives `Key` and `KeyUp`. An event has `keycode`, `baseKey` (the key on
  the first layout), `meta` and `super`.
- *Pointer and touch.* An event has a `pointerType` (`Mouse`, `Touch` or `Pen`) and a
  `pointerId`, as in the DOM: 1 is the mouse, 2 a pen, and from 3 on each touch has its own
  while it lasts. A canvas gives each touch as `MouseDown`, `MouseMove`, `MouseUp` or
  `MouseCancel`, and `LongPress` and `Pinch`. `scrollEvents(scroller, block)` gives `Scroll`, and with
  `block` the wheel doesn't scroll. `acceptFileDrops` gives `FileDrop`, with the paths in
  `files`.
- *Markup.* `markupLabel(markup, openLinks)` shows Pango markup, and what GTK can't read as
  plain text. With `openLinks` false a link gives a `Link` event, with its address in `text`.
  `s.markupEscape()` makes plain text safe for it.
- *Colours* are `$RRGGBB`. `setStyle(widget, css)` gives a widget a style in GTK's CSS, over that of the theme, and an `Err` for what GTK can't read; `""` takes it away.
- *Dialogs* for files take `FileFilter`s and give an `Option[Path]`, `None` if the user
  cancels. A `dialogWindow` keeps the user from the window behind it, and Escape gives its
  `Quit`.
- *The rest:* `setTitle`, `focus`, `hasFocus`, `copyText`, `themeIcon(name)`,
  `setRightToLeft(on)`, `setHovered`, `scrollIntoView`, `beep`.
- *Tests.* `ui(offscreen: true)` makes windows that aren't shown. `ui.snapshot(window, path)`
  writes a picture of one. The unit `GtkTest` does what a user does: `simulateClick`, `simulateKey`, `simulateTyping`,
  `simulateTouch` and others. `ui.click(widget)` of `Gtk` presses a button or chooses an item of a menu.
- *GTK itself.* `ui.gtkWidget(widget)` is GTK's pointer to a widget, for a function of GTK that `Gtk` doesn't have.
- `GdkPixbuf` and `Gdk` have the other libraries of GTK, raw. The unit keeps no memory of C:
  callbacks find their data through `handle` of `C`.

**`cairo`**: `Cairo` draws in a picture in memory, or on the pages of a PDF or an SVG file, on cairo
(`libcairo.so.2`).

```pascal
let s := surface(200, height: 100, scale: 1)
s.paint($FFFFFF)
s.setColor($CC0000)
s.circle(50.0, y: 50.0, r: 20.0)
s.fill()
try s.writePng(path("dot.png"))
```

- A `Surface` comes from `surface` or `sprite`, and an `Image` from `image`, see-through or of `Pixels`. Both are resource
  records (§11.1), held as a `ref`. Colours are `$RRGGBB`. The `width` and `height` of a `Surface` are `Real`, in the units
  of what is drawn; its `scale` is the pixels to a unit.
- `createPdf(path, width, height)` and `createSvg(path, width, height)` give a `Surface` that draws to a file, its size and
  units in points (1/72 inch), or an `Err` if the file can't be made. `pdf.showPage()` ends a page and begins the next,
  with the colour, font, clip and scale as they were; an empty last page isn't written. `finish()` completes the file, and
  gives the error of writing it, also when it is called again. Without it the file is completed when the last reference
  goes, and an error is lost. The text of a PDF stays text; that of an SVG becomes shapes.

  ```pascal
  let pdf := try createPdf(path("report.pdf"), 595.28, height: 841.89)    { A4 }
  pdf.setFont(12.0)
  for i, line in lines.indexed() do
      if i > 0 then pdf.showPage()
      pdf.drawText(72.0, y: 72.0, text: line)
  try pdf.finish()
  ```

  A page has no pixels: `pixel`, `pixels`, `writePng` and `present` of `Gtk` panic on it. So do `showPage` on
  an SVG file, which has one page, both routines on a picture and inside a group, and whatever draws or measures after
  `finish`.
- A path is made with `moveTo`, `lineTo`, `curveTo`, `closePath`, `rectangle`, `circle` and
  `roundedRect`, and then used by `stroke`, `fill` or `clip`. `setLineWidth`, `setDash`,
  `setLineCap` and others say how, and `translate`, `scale` and `rotate` move what comes.
- `setFont`, `textWidth`, `fontExtents` (`ascent`, `descent`, `height`) and `drawText`
  are for text. `textPath` adds its outlines to the path, for text with an outline or along a line.
- `drawImage`, `drawImagePart` and `drawSurface` draw another picture. `s.pixel(x, y: y)` reads
  a colour back, `setOperator` sets how what is drawn goes together with what is there (`Operator.Multiply`, `Overlay` and cairo's others), and `s.pixels()` gives all of them, as the `Pixels` that `image` takes: for a filter that cairo doesn't have.
- `s.inFill(x, y: y)` and `s.inStroke(x, y: y)` ask whether a point is in the current path, the
  first by the fill rule, its edge included, the second by the width, caps, joins and dashes of
  the line. `fillExtents` and `strokeExtents` give its `Extents`.
- `s.beginGroup()` starts a layer of its own. `endGroup(alpha)` puts it on the surface with an opacity, and
  `endGroupAsMask(rgb, alpha: 1.0)` paints what the layer covers in one colour.
- `SvgPath` adds the path data of SVG to a path.
- For units that give cairo to C, as `Gtk` does, there are the unsafe `retainHandle`,
  `releaseHandle`, `paintHandle`, `fillFrom`, `layerContext` and
  `releaseContext`.

**`rsvg`**: `Rsvg` draws SVG files on a `Surface` of `Cairo`, with librsvg (`librsvg-2.so.2`). `loadDrawing(path)` reads a
file, and `s.drawDrawing(d, x: 0.0, ...)` draws it fitted into a box. Both give an `Err` with librsvg's reason.
`d.setStylesheet(css)` gives the drawing other colours, as `"svg \{ fill: #444; color: #fff }"`, where `color` is the file's
`currentColor`. What an earlier stylesheet set stays, unless this one sets it too, and CSS that librsvg doesn't understand is
skipped without an error. For one colour, whatever the file has, draw between `beginGroup` and `endGroupAsMask` of `Cairo`.

**`glib`**: the functions of GLib for the libraries on it, raw: `Glib` (`libglib-2.0.so.0`,
with `errorMessage` to read a `GError`), `GObject` and `Gio`. `Collation` sorts as the user
expects: `collate(a, b)` by the language, and `natural(a, b)` with numbers by their value, both
giving an `Order`, after `useLocale()`.

**`geoclue`**: `GeoClue` asks the desktop where the computer is. `locate(desktopId)` starts it,
and `l.result()` gives the place once it is there.

**`libsecret`**: `LibSecret` keeps passwords in the keyring of the desktop
(`libsecret-1.so.0`), with `store`, `lookup` and `clear`, by the name of a schema and one
attribute. Without a keyring all three give an `Err`; `lookup` gives `Ok(None)` when there is no such secret.

**`libarchive`**: `LibArchive` reads and writes zip, tar (plain, or with gzip, bzip2 or xz), 7z
and others, on libarchive (`libarchive.so.13`).

```pascal
try for e in (try openArchive(path("photos.zip"))).entries() do
    writeln("{e.path}: {e.size}")
```

- `openArchive(path)` and `openArchiveBytes(data)` give a `ref Reader`, with `r.entries()` or
  `r.nextEntry()`. An `ArchiveEntry` has `path`, `kind`, `size`, `mtime`, `mode`, `link` and
  `data`. `readArchive(path)` reads all. `maxSize` is the largest entry that is read.
- `createArchive(path, format)` and `createArchiveBytes(format)` give a `ref Writer`, with
  `addFile`, `addDirectory`, `addSymlink` and `close`, and `bytes` for one in memory.
  `writeArchive` and `archiveBytes` do it at once, from a `Map[String, List[Byte]]`.
- `Reader` and `Writer` are resource records (§11.1).

**`qrcode`**: `QrCode` makes QR codes (ISO/IEC 18004), in Pasthon, but doesn't read them.
`encode(text, level)`, or with bytes, gives the smallest `Code` that holds the data, and
`code.toText()` draws it in a terminal.

- The `Level` is `L`, `M`, `Q` or `H`. The versions go from 1 to 40, and data that is too large
  for that, or empty, is an `Err`. A text is split in numeric, alphanumeric and byte parts so
  that it takes the fewest bits; there is no Kanji mode, ECI or Micro QR. The mask is the one
  of the eight with the fewest penalty points, in which the share of dark isn't rounded.
- A `Code` has `version`, `width` and `modules[y][x]`, where `true` is dark. `toText` has two
  rows on a line, with a margin of 4. It draws the light ones, for light text on a dark
  background, or with `invert: true` the dark ones.

**`md4c`**: `Md4c` reads Markdown (`libmd4c.so.0`, CommonMark 0.30). `parse(text)` gives a list
of `Block`s: `Paragraph`, `Heading`, `CodeBlock`, `HtmlBlock`, `BlockQuote`, `ListBlock` with
`ListItem`s, `ThematicBreak` and `Table`, with `Inline`s in them: `Text`, `CodeSpan`,
`Emphasis`, `Strong`, `Strikethrough`, `Link`, `Image`, `Html`, `HardBreak` and `SoftBreak`.

- With `Flavor.GitHub` it knows tables, text that is struck out, lists of tasks, and links
  without `<>`.
- `inlines.toPlainText()` gives text without its form.
- The entities are those of HTML, by the list that `tools/HtmlEntities.pst` writes;
  `name.decodeEntity()` reads one.

**`gumbo`**: `Gumbo` reads HTML as the HTML Standard and browsers do, errors included
(`libgumbo.so.2`). `parse(html)` gives `Node`s: `Element(tag, attributes, children)` and
`Text`. Names are in lower case, and `""` for a tag that gumbo doesn't know.

**`libxml2`**: `LibXml2` reads HTML and XML that break the rules, as Beautiful Soup does
through lxml (`libxml2.so.2`), into the `Document` of `Xml`. `readXml(text)` goes on after an
error, and `readHtml(text)` adds what HTML leaves out.

- Each gives a `Soup`: the `document`, and the `issues` that were found, with `line`, `column`,
  `severity` (`Warning`, `Error` or `Fatal`) and `message`; `i.describe()` is one as text.
  `readXml` is only an `Err` if there is no element at all.
- `e.findAll(local, where: ["class": "x"])` and `e.findFirst(...)` find elements at any depth,
  by name (`""` for any) and attributes, also of a `Document`.
- `readHtml` gives names in lower case, makes `html`, `head` and `body`, closes what is open,
  and reads scripts and styles as text. Without any elements it gives an empty `html`.
- Control characters that XML doesn't allow are left out, and reported. Entities of a DTD are
  replaced up to ten times the size of the text, and those outside it aren't read.

**`mvt`**: `Mvt` reads the vector tiles of maps. `readTile(data)` gives a `Tile`,
`t.layer(name)` a layer of it, `g.rings()` the rings of a geometry, and `p.lonLat(extent, ...)`
where a point is on earth.

**`geos`**: `Geos` calculates with polygons, on GEOS (`libgeos_c.so.1`). A `Geometry`, held as a `ref`, comes from coordinates (`multiPolygon(polygons)`) or WKT
(`readWkt(text)`), and gives them back (`polygons()`, `toWkt()`). It has `union()`, `a.difference(b)`, `area()`, `isValid()` and `makeValid()`. GEOS expects valid geometries, and
doesn't repair them by itself. What it can't do is an `Err` with its message.

**`gexiv2`**: `Gexiv2` says what a photo tells about itself, on gexiv2 (`libgexiv2.so.2`):
JPEG, PNG, HEIC, TIFF, WebP and raw files. `openPhoto(path)` and `openPhotoBytes(bytes)` give a
`ref Photo`. `p.latitude()` and `p.longitude()` (in degrees), `p.takenAt()` (a `LocalDateTime`,
by the clock of the camera), `p.direction()` (in degrees from north) and `p.orientation()` (1
to 8, by Exif) are `None` if it doesn't say. `p.tag(key)` is any tag of Exif, IPTC or XMP, by
its name in Exiv2.

**`ecmascript`**: the rules of JavaScript (ECMA-262), for programs that were written in it and
have to give the same answers.

- `EcmaScriptNumbers`: `parseFloat(s)` and `parseInt(s, radix := 0)` read the number at the
  start of a text, and `number(s)` a whole one (white space around it, `""` as 0, `0x`, `0o`
  and `0b`); they give `NaN` if there is none. `x.numberToString()` writes `1`, `2.5`, `1e+21`
  and `1.5e-7`. `x.toFixed(digits: 2)` rounds the value that the `Real` holds, so that `2.675`
  gives `2.67`, where `{2.675:0:2}` gives `2.68`. `mathRound(x)` rounds a half up:
  `mathRound(-2.5)` is -2.
- `EcmaScriptStrings`: `s.stringReplace(a, replacement: b)` replaces the first, with
  `$$`, `$&`, `` $` `` and `$'` in `b`. `s.encodeUriComponent()` and `s.encodeUri()` are those
  of JavaScript, and `compareCodeUnits(a, b)` the order in which it sorts text.

**`snippets`**: `Snippets` has tests as text files, after the Java library
snippets-test-junit5. A file holds the input, a line `^^^`, the output that is expected, and a
line `vvv`, with a description before it between `>>>` and `<<<`.

- `runSnippets(directory, run, filter := "", extension := ".txt")` gives each file below the
  directory to `run(name, input): Result[String, String]`, and writes the lines around the
  first difference, and `N passed, M failed`, a `Tally`.
- The input can have parts, separated by `===`, and so can the expectations, by `~~~`. A
  `SnippetFormat` changes the markers.
- A file without expectations gets those of self run, and fails once, so that they are looked
  at. With `REGENERATE_EXPECTATIONS` set every file does.
- The steps are there too: `parseSnippet`, `s.toText()`, `s.inputParts()`,
  `parts.joinExpectations()`, `s.endLine()`, `snippetFiles`, `runSnippetFile` and
  `printDifference`.

**`pasthonsource`**: `PasthonSource` is for programs that write Pasthon, as `tools/Reflect`
does.

- To write: `literal(s)` is a text in quotes, with every escape of §2.7,
  `textBlock(entries, indent, width)` a text block (§2.8), `docComment(text, indent, width)` a
  comment, and `entries.wrap(indent, width)` lines of at most that width.
  `generatedHeader(unitName, tool, sources)` is the start of a unit, with `generated` (§5.3).
- Names: `s.isKeyword()`, `s.isIdentifier()`, `s.lowerCamel()` and `s.upperCamel()`, which
  makes `MaxZoom` of `max_zoom`. `TypeName.parse(text)` takes a type apart, into a `TypeName`
  with `args`, and `s.commaSeparated()` splits a text at the commas outside brackets.
- `writeSource(file, text, compiler, check)` formats the text with `pst fmt`, and writes the
  file if it is different. With `check` it only says whether it is.
- `readDeclarations(file, compiler)` gives what a file declares, from `pst index` (§15.5), as
  `UnitDeclarations`: each `TypeDeclaration` with its kind, type parameters,
  `FieldDeclaration`s, members (`MemberDeclaration`) and variants, and each
  `RoutineDeclaration` with its `ParameterDeclaration`s and result, all with their comments,
  directives (`DirectiveUse`) and line, and whether they are exported, unsafe, external or an
  operator.
- `compilerPath()` is `$PST`, or else `pst` on the `PATH`, and `generatorOptions(args)` reads
  the `--pst PATH` and `--check` of a tool.

---

## 15. Toolchain

`pst` is the one program for everything: it compiles, runs, tests and formats, and answers
editors and AI agents.

```
pst run Main.pst            build and run a program while working on it
pst check Main.pst          only look for errors
pst test Shapes.pst         run its tests
pst fmt Main.pst            lay out its text
pst release Main.pst        make the executable to hand out
```

| Command | Purpose |
|---|---|
| `pst build FILE [-o OUT] [--target T] [--json]` | make a debug build, for working on the program (§15.2) |
| `pst release FILE [-o OUT] [--target T] [--profile] [--json]` | make a release build, to hand out and to measure (§15.2) |
| `pst run FILE [-- ARGS]` | make a debug build in a temporary directory and run it |
| `pst test PATH [-r] [--filter TEXT] [--timeout SECONDS] [--release] [--json]` | run the `test` blocks (§13) |
| `pst check PATH [-r] [--target T] [--json]` | report errors and warnings, and build nothing |
| `pst fmt PATH [-r] [--check]` | format (§15.3) |
| `pst query REQUEST ... [-r] [--json]` | answer a question about the code (§15.5) |
| `pst index [PATH] [-r]` | give everything known of the code, as JSON (§15.5) |
| `pst lsp [--root DIR]` | language server, for editors (§15.4) |
| `pst mcp [--root DIR]` | MCP server, for AI agents (§15.7) |
| `pst tokens FILE`, `pst ast FILE` | show what the lexer and the parser make of a file |
| `pst --help`, `pst --version` | the usage, the version |

**Details**

Files and directories:

- A command that takes a `PATH` takes a file, or a directory for the `.pst` files in it. With
  `-r` those in its subdirectories count too, except in directories whose names start with
  `.`.
- `pst check` checks each file by itself. An error in a unit that several of them use is shown
  once. In a directory, with `--target`, it leaves out the platform files of other targets.
- `--target T` is `linux`, `windows` or `macos`, and chooses the platform files of the units
  (§3.5). Without it, it is the machine that `pst` runs on.
- Without `-o` the executable has the name of the file, `Main`, or `Main.exe` for Windows.
- `pst` finds the standard units in `units` next to its executable, and stops with a message
  if they aren't there.
- It also stops if those units are for another version of `pst`: their file `version` has to say what this `pst` was
  built with. The message gives both, and how to repair it. The environment variable `PST_UNITS=any` allows it, for
  building a new `pst` with an older one. `pst fmt`, `tokens` and `ast` don't use the units.

What it prints and gives:

- `pst check`, `pst tokens` and `pst ast` exit with status 1 if there are errors. The last two
  have a text format of their own, with a token or node per line, and then the errors.
- A command line that `pst` doesn't take gives the usage and an error, with status 2.
  `pst --help` gives the usage, with status 0.
- `pst --version` prints the file `version` next to the executable: the tag of a release, or
  what `git describe` says of the checkout that it was built from.

Finding where the time goes:

- `pst release --profile`, then `perf record -g ./prog` and `perf report`, show where a
  program spends its time and who called. `callgrind` of valgrind counts instructions exactly,
  but slower.
- `--profile` gives each routine of the runtime and each call into C a frame of its own, so
  that its time goes to the routine that called it. That costs a little speed (about a tenth
  more instructions in a program that mostly allocates) and changes nothing else.
- Only a release build takes it. A debug build also spends time on its checks and on keeping
  freed blocks (`rt_quarantine`), which would mislead.
- Every build has a symbol table with the names of its routines, which isn't loaded. Every
  routine of the program has an rbp frame, and the outermost one ends in a return address of
  0.

The compiler itself:

- `compiler/Pst.pst` is the tool, written in Pasthon. It uses only what the latest release can
  compile.
- `scripts/bootstrap.sh` builds it into `build/pst`, with `build/units` and `build/version`,
  from a seed: `$PST_SEED`, or else the latest release on GitHub. The seed makes stage 1, a
  debug build; stage 1 makes stage 2, and stage 2 makes stage 3, both with `pst release`.
  Stages 2 and 3 must be the same; stage 1 differs if the code generation changed since the
  seed.
- `scripts/build-commit.sh COMMIT DIR` builds the compiler of an older commit into `DIR/pst`,
  with the units of that commit, to compare with it.
- A tag `v*` makes the release workflow publish `pst-linux-x86_64.tar.gz` (`pst`, `version`,
  `units/`, `lib/` and `docs/`) and `pst-windows-x86_64.zip` (the same with `pst.exe`). The
  tag is the version.
- `build/pst run tests/Run.pst` runs the cases in `tests/cases`. A case is a few shell command
  lines, whose exit status, standard output and standard error must be those in its
  `expected.out`; `-- --update` writes them instead. The case `unit-tests` runs the `test`
  blocks of the standard units, the libraries and the compiler, and `fmt.repo` checks that the
  code in `std/`, `compiler/`, `lib/`, `examples/`, `tools/` and `tests/Run.pst` is formatted.

### 15.1 Diagnostics

An error or a warning says where it is, what is wrong, and often how to repair it:

```
Main.pst:12:5: error E0502: result of 'restock' is ignored
```

With `--json` each is an object on a line of its own, with the repair as edits that a tool can
make:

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

`pst query explain E0502` explains a code.

**Details**

- A code never changes its meaning, and has only one: a mistake of another kind has another
  code.
- Positions are the same in all JSON of `pst`. `line` and `col` count from 1, and `col` counts
  Unicode code points. `endCol` is one past the last character. Paths are relative to the root
  of the project. The language server converts to what the editor wants (§15.4).
- Errors that only follow from another are left out:
  - in a file with syntax errors, unknown names (`E0100`), unused names (`E0206`) and missing
    returns (`E0501`), and a `case` that isn't complete (`E0602`) if the syntax error is in it, as
    the parser may have dropped the declaration, the use, the `return` or the arm;
  - a missing return in a routine whose body has other errors;
  - anything about the type of a malformed number (`E0007`), which has none;
  - anything about the result of a function whose result type is missing.

- Warnings are shown for the files that are checked and for the units beside them. Those in
  units of std and lib that a program uses are left out: they are for who writes the library, and
  show when its own files are checked.

### 15.2 Compilation model

There are two builds of a program:

| | Debug build | Release build |
|---|---|---|
| made by | `pst build`, `pst run`, `pst test` | `pst release`, `pst test --release` |
| is for | working on the program | handing out, installing, measuring |
| overflow (`P0002`), `inc` past an enum's end (`P0003`) | panics | wraps, goes on |
| `requires` that fails (`P0010`) | panics | isn't checked |
| leaks, use of a freed block (`P0014`) | are reported (§11) | aren't |
| index out of bounds (`P0001`), `assert` (`P0020`), division by zero (`P0004`), null pointers (`P0007`) and the other panics | panic | panic |

So a release build has no undefined behaviour outside `unsafe` either (§1).

**Details**

The builds:

- `pst build` ends by saying that it made a debug build, and that `pst release` makes the one
  to hand out.
- A program that is handed out is a release build, the releases of the compiler included, and
  so is one that is measured. CI runs the unit tests and the examples in both.

What the compiler does, in order:

1. It reads and parses every file into a tree. Indentation becomes tokens.
2. It collects the top-level names of each unit, which is why a routine can be used above its
   declaration (§3.4).
3. It checks each routine, and makes the instances of generics that are needed. That gives the
   tree its types, and the symbol index (§15.6). `pst check`, `pst lsp`, `pst query` and
   `pst index` stop here.
4. It writes x86-64 machine code. Each routine first gets a lowered form, and so do the
   statements that stand outside one. That form is simple instructions in blocks, whose values
   have no place yet, and the counting of references (§11) is among them, as are the checks of
   a debug build. Then each value gets a register, or a word of the frame if there are more
   than registers. A loop over an iterator (§4.14) takes each item straight from `next`,
   without an `Option` and, if it uses only the fields of the item, without a record in memory.

   In a release build, passes improve that form before the registers are given out: what is
   computed or read twice is computed or read once, a reference that only lasts while another
   does isn't counted, short branches become conditional moves, and what nothing uses goes. A
   small routine that only calls the lambda it gets is written where it is called, with the
   lambda's body in it. None of this changes what a program computes and prints, its panics, or
   when a destroy hook runs (§11.1): reals are computed as they are written.

   A construct that the compiler can't write code for yet is `E0990`, in both builds.
5. It writes the executable itself. For Windows that is a PE32+ file (§3.5). For Linux it is an ELF file: `/lib64/ld-linux-x86-64.so.2` as `PT_INTERP`, the dynamic
   section, a GOT for the symbols of C, and after it the words that the runtime writes. Most of
   those, such as the free lists (§11), each thread has for itself: they are thread-local data, a
   `PT_TLS` segment reached through `fs`, and in a program for Windows the block of the TLS
   directory, reached through `gs`. The runtime is written along with the program.

### 15.3 Formatter rules

`pst fmt` gives a file its one layout: there is nothing to configure. It changes the file
itself, and prints the name of each file that it changed.

```pascal
procedure report( xs:List[Integer],title : String )

    if not(title = "")  then   {with a title}
        writeln("{ title }: { xs.length()+1 :3}")
    else
        if xs.length()>1 then
            writeln( "no title" )
```

becomes

```pascal
procedure report(xs: List[Integer], title: String)
    if not (title = "") then  {with a title}
        writeln("{title}: {xs.length() + 1:3}")
    else if xs.length() > 1 then
        writeln("no title")
```

| What | Layout |
|---|---|
| indentation | 4 spaces |
| line | at most 120 columns; a longer one is broken in its brackets |
| statement | one to a line, without semicolons; but see §7.2 for a body after `then`, `else` or `do` |
| blank lines | never two in a row, nor at the start of a block, or at the start or end of the file |
| comment | stays where it is, with two spaces in front after code |

**Details**

The command:

- `--check` changes nothing, and exits with status 1 if a file would change.
- A file that doesn't parse is formatted too, as the formatter works on tokens and comments.
  One with lexical errors is left alone: its errors go to standard error, and the status is 1.
- It changes the layout only. The exceptions are a comma after the last item of a broken
  group, `else` with an `if` below it that becomes `else if`, and the parentheses that a long
  `for` or `if` expression or a long `uses` gets, or that a short `uses` loses.
- A file that parses, but whose new text wouldn't, is left alone with `E0050`. Only a bug in
  the formatter causes it.
- A file with the directive `generated` (§5.3) is left alone, as a test may compare it with
  what its program writes. The formatter says so only if the file is named in the command.
  `pst lsp` and `pst_fmt` of the MCP server leave it alone too.
- Formatting what is formatted changes nothing.

Spaces:

- None before `,` `:` `::` `.` `..` `)` `]` `}`, none after `::` `.` `..` `(` `[` `{`, and
  none after a unary `-` or `+`.
- None before `(` or `[` after a name, a string literal, `)`, `]`, `deref`, `function`,
  `procedure` or `Self`.
- One everywhere else: around binary operators and `:=`, after `:` and `,`, and between `not`
  and `(`.
- Expressions in the placeholders of a string are formatted in the same way.

Statements and comments:

- A body on the line of its `then`, `else` or `do` (§7.2) stays there if the whole fits on one
  line, and otherwise gets a line of its own. One that is written below stays below.
- An `else` on the line of its `if` stays there if the whole fits on one line. Otherwise each
  `else` of that line starts a line of its own, and after a `case` label or `defer` the `if` goes
  below that.
- An `else` whose block is one `if` chain and nothing else becomes `else if`.
- A `{ }` comment with code after it on its line stays in front of that code.
- A comment on a line of its own is indented as the next line of code. If it was written
  deeper, it is deeper, up to the depth of the line before, so that a comment that ends a
  block stays in it.

Breaking a long line:

- The widest group in brackets is broken first, preferably one in `(`: one item to a line, one
  level deeper, with a comma after each, and the closing bracket on a line of its own. That is
  repeated until the line fits or nothing more can be broken.
- If the last item is itself a group that takes more than half of the width, that one is
  broken instead, and stays against the outer brackets: `show(render(` ... `))`. Not in an
  expression in parentheses with an `and` or `or` of its own.
- A group is broken only if the text before it and after it on the line each fit, and are no
  wider than what is in it. A group of one item, without groups or `and` or `or` in it, is
  broken only if that item fits on a line. Otherwise the line stays long.
- A group of more than ten items has as many to a line as fit. Not if its items are written
  one to a line, an item has a comment, is a named argument or an entry of a map (`name:
  value`, which is read one to a line), or has a broken group in it.
- A group stays broken if it ends with a comma, has a comment in it, is a chain of calls
  written over several lines (below), or has a broken group in it that isn't its last item (in parentheses with an `and` or `or` of their own, any broken
  group). So a comma after the last item keeps a short list at one item a line, and taking it
  away joins the list.

Breaking an expression in parentheses, which are those of no call: they follow an opening
bracket, or have a space before them, as in `f((x))` and `a * (b)`:

- It gets no comma after the last item. Without commas in it, it is broken before each `and`
  and `or` of its own level.
- A `for` expression is also broken after the comma of each part, where the next part goes a level
  deeper, and before `do`.
- A chain of calls, as `(xs.sorted().first())`, without operators of its own, is broken
  before the dot of each call: what it starts from on the first line, and each call on one of
  its own, a level deeper. A chain broken anywhere before a dot of its own is kept so, and one
  written on one line stays there while it fits. Outside parentheses a chain stays on one
  line, as a line can't start with a dot.

  ```pascal
  return (
      oscillators
          .mixed(levels: levels)
          .enveloped(envelope)
          .filtered(instrument.filter, rate: rate)
  )
  ```
- An `if` expression has a line for each `if` or `else if` with its value, and one for the
  last `else`. One that doesn't fit is broken before its `then`, and a condition that still
  doesn't before its `and`s and `or`s.
- A `for` or `if` expression that is all of a `return`, of the value of a `let` or `var`, or
  of an argument, or of the body of a lambda that is one of these, and doesn't fit on its line,
  gets parentheses to be broken in; so does one that would otherwise be broken in a group
  before its `do`, as a list literal that it goes over. So does an `if` expression that is the
  value of an arm of a `case` expression. Those of `try if` come after the `try`.
- A union (§4.7) is broken before `|`, with as many variants to a line as fit.
- A long `uses` (§3.2) gets parentheses, with as many units to a line as fit, no comma at the
  end, and `)` on a line of its own. One that fits on its line and has no comments loses them.

### 15.4 Language server (`pst lsp`)

`pst lsp` gives an editor what it needs for Pasthon: errors while typing, completion,
navigation, renaming. It is part of `pst`, so it always agrees with the compiler. How to set
it up is in `docs/lsp4ij.md` for IntelliJ IDEA and the other JetBrains editors, and in
`docs/vscode.md` for VS Code, whose extension is in `editors/vscode`.

| In the editor | Gives |
|---|---|
| Diagnostics | the errors and warnings of `pst check`, after every change; unused names are warnings (§5.2) |
| Code actions | their fixes |
| Formatting | `pst fmt` of the whole document |
| Completion | the names that fit at the cursor, and keywords |
| Hover | the declaration or the type of a name, and its doc comment |
| Signature help | the parameters of the call being written |
| Go to definition | where a name is declared |
| Go to type definition | where the type of a name is declared |
| Go to implementation | the types that satisfy a trait, or the routines for one of its routines |
| Find references | every use of a name, with calls by the dot: `p.length()` is a use of `length` |
| Rename | the name changed in all files |
| Call hierarchy | who calls a routine, and what it calls |
| Document and workspace symbols | the declarations of a file, or of all |
| Semantic tokens | each name coloured by what it means |
| Inlay hints | the types and type arguments that aren't written |
| Folding ranges | blocks to fold, by indentation |

**Details**

The protocol:

- It is LSP 3.17, JSON-RPC over standard input and output. AI agents have `pst mcp` (§15.7)
  and `pst query` (§15.5) instead.
- The server gets whole documents (`textDocumentSync` 1). After each change it checks every
  open document, with the text in the editor in place of the file (§15.6), and sends the
  errors in it. Closing a document clears its errors.
- Columns are counted in UTF-16 code units.
- A request about a position is about the name there, or the name that ends just before it.
- Any other request is answered with the error `-32601`. `exit` ends the server with status 0
  after `shutdown`, and otherwise with 1, as does the end of the input.

Which files it looks at:

- References, rename, implementations, incoming calls and workspace symbols also concern files
  that aren't open, as a unit can be used from any directory. They search the open documents,
  every `.pst` file in the root and below it, and the units that those use. Directories whose
  names start with `.` are skipped.
- The root is:
  1. `--root DIR`;
  2. or else the folder that the editor sends, `workspaceFolders` or `rootUri` of
     `initialize`; a file belongs to the deepest folder that holds it;
  3. or else, without folders or for a file outside them, the directory of the file, without
     its subdirectories.
- Without `--root` it follows `workspace/didChangeWorkspaceFolders`, and says so in its
  capabilities (`workspace.workspaceFolders`, with `supported` and `changeNotifications`).
- Workspace symbols start from no file. They search `--root`, or else every folder.

Completion:

- After `X::` it offers what the unit exports. After `x.` it offers the members of an enum, the
  functions that give a type (§4.10) after its name, but not those that give any type, the
  makers that the bounds of a type parameter ask for (§8.2), or the fields of the value's record
  (of a value of a type parameter, the fields and routines that its bounds ask for) and then the
  routines whose first parameter takes the value (§6.6), without those of `var self` where the value
  can't be changed. Typing the `.` or `::` starts it.
- Elsewhere it offers the local variables declared above in the routine or the program's body,
  the top-level names of the document, the units in `uses` and their exports, and keywords.
- Where a label of a `case` or the variant after `is` is written, the members or variants of
  the type come first.
- Only names that start with the word before the cursor are offered, each with the first line
  of its hover.
- In text that doesn't parse, what is before the `.` or `::` is looked up in the text without
  the dot and the word, and then in the text with only itself on the line.

Hover and signature help:

- On a call that goes to the variant in a union (§4.7) hover shows the routine of each variant.
- Hover shows the signature of a routine, the first line of a type, constant or field, the
  type of a local variable (`let count: Integer`), or the kind and name of anything else, and
  then the doc comment. On an operator routine (§4.4) it says which operator it is.
- Signature help is about the innermost open `(` whose callee is a name. It uses the tokens
  only, so it works while the call is unfinished. It shows each routine or record that the
  name can mean, with types, `var` and defaults.
- It marks the argument at the cursor: by its name if it has one, or else by its place, where
  `a` in `a.f(...)` is the first, unless it is a type.

Navigation:

- Definition gives each overload that the name can still mean. In a generic routine, a call
  that a bound allows leads to the routine in the trait.
- Type definition also counts type arguments and `ref`: `List[ref Item]` leads to `Item`. For
  a function it is about the result.
- Implementation looks at records, enums and unions (§4.10) outside the standard units, with
  the routines that each file can see.
- Incoming calls are grouped by the routine that they are in, or by the document where they
  are in none. Outgoing calls are the routines named in a routine's declaration.

Rename:

- It changes the places that references finds.
- It refuses, with error `-32803`, a name of a standard unit, a unit (rename its file), a name
  that its kind can't have (`E0020`, §2.5), and a change that gives the files more errors than
  they had.

Symbols, colours and hints:

- The symbols of a document are its types, constants and routines, with members, fields and
  the routines of a trait under them.
- Workspace symbols are the types, constants, routines, fields and enum members outside the
  standard units whose names have the letters of the query in that order, whatever their case.
- Semantic tokens, for whole documents only, have the types namespace (a unit), type, enum,
  interface (a trait), struct (a record), typeParameter, parameter, variable, property (a
  field), enumMember and function, and the modifiers declaration, readonly (constants, `let`,
  enum members) and defaultLibrary (the standard units and what is built in). Keywords,
  numbers, strings, each part of one with placeholders, and comments are tokens too.
- Inlay hints are the type after a `let`, `var` or loop variable without one, and the type
  arguments after a generic routine that is called without them: `filled[Integer, 3]`.
- A line folds with the deeper lines after it, up to the last of them. Blank lines don't end a
  fold.

### 15.5 Query CLI for agents (`pst query`, `pst index`)

`pst query` answers one question about the code, for AI agents and people that keep no language
server open: as text, or with `--json` as JSON, for scripts. It takes a position, or a name:

```
pst query def Main.pst:12:5
pst query callers restock
```

| Request | Gives |
|---|---|
| `def WHAT` | where it is declared |
| `refs WHAT` | every place where it is used |
| `type WHAT` | the type of its value, and where that is declared |
| `hover WHAT` | what it is, with its declaration and doc comment |
| `impls TRAIT` | the types that satisfy a trait, or the routines for a routine of it |
| `callers ROUTINE`, `callees ROUTINE` | who calls it, what it calls |
| `accepts TYPE` | the routines that can be called on a value of the type with a dot (§6.6) |
| `instances GENERIC` | with which type arguments it is used, and where |
| `complete FILE:LINE:COL` | what can be written there |
| `symbols [PATH] [-r]` | the declarations in a file or a directory |
| `symbols UNIT` | what a unit of std, lib or the current directory exports: `symbols Strings` |
| `units` | the units of std and lib, and what each is for |
| `find WORD...` | what the units of std and lib export with these words in its name or comment: `find sorted map` |
| `directive NAME [PATH] [-r]` | the declarations with a directive (§5.3) |
| `explain CODE` | what an error code means |

**`pst index [PATH]`** gives everything in one document, so that an agent knows a whole
project after one call. It has `"symbols"`, every declaration, and `"references"`, every name
in the files and which symbol it means.

**Details**

What to ask about:

- `WHAT` is `FILE:LINE:COL` (§15.1) or a name: `restock`, `Geometry::middle`, `Item.count`, or
  `Instant.parse` for the function that gives an `Instant` (§4.10). `complete` takes only a
  position.
- A name is looked up among the types, traits, constants, routines, fields, enum members and
  units declared in the `.pst` files of the current directory, with `-r` also below it, and in
  the units that those use. The question is then answered at its declaration.
- The overloads of one routine are all answered, and the lists joined without repeats. A name
  that means nothing, or several other things, is an error that lists what it can mean and
  where.
- A position without a name gives an empty list.

Which files are searched:

- `refs`, `impls`, `callers` and `instances` search the `.pst` files in the directory of the
  file, and the units that they use. With `-r` they search those of the current directory and
  below instead.
- `impls` leaves out the standard units.
- `symbols`, `directive` and `index` are about the file or directory named, or else the
  current directory.

The answer:

- As text, each declaration has its comment under it, and a place is `FILE:LINE:COL`. That form is
  to be read, and can change. `nothing found` is an empty list.
- With `--json` it is one object, with `"schema": "pst-query/1"` and one list. The schema is stable and has
  a version. `pst index` is always JSON, and accepts `--json`.
- `find` takes the words in any order and case. What is called so comes first, then what has them all in its
  name, then the rest. As text it shows the first sentence of each comment, and 40 at most.
- A location has `"file"`, `"line"`, `"col"`, `"endLine"` and `"endCol"` (§15.1). A file in
  the current directory is relative to it, and another, as of a standard unit, is absolute.
- A file that can't be read, a malformed position and an unknown code are errors (status 1).

| Request | List | Each has |
|---|---|---|
| `def` | `"locations"` | a location, one for each overload that the name can mean |
| `refs` | `"locations"` | a location, and `"isDef"` for a declaration |
| `type` | `"types"` | `"type"`, of the value or of a function's result, and the `"declarations"` of the types in it |
| `hover`, `symbols` | `"symbols"` | `"name"`, `"kind"`, `"container"` (the type or routine that it belongs to), `"type"` of a value, `"declaration"` in short, `"doc"`, `"location"` |
| `units` | `"units"` | `"name"`, `"from"` (`std`, or `lib/json`), `"doc"`, `"file"` |
| `find` | `"symbols"` | as `symbols`, and `"unit"`; a unit itself has `"name"`, `"kind"` and `"doc"` |
| `directive` | `"symbols"` | the same, and `"directives"`: `"name"`, `"unit"` and `"args"`, each with `"name"`, `"type"` and `"text"` |
| `complete` | `"items"` | `"label"`, `"kind"` (of a symbol, or `"keyword"`), `"detail"` |
| `impls` | `"symbols"` | `"name"`, `"kind"`, `"location"` |
| `accepts` | `"symbols"` | `"name"`, `"kind"`, `"location"`, `"declaration"` |
| `callers` | `"callers"` | `"caller"` (name, kind, location), or `"file"` for calls outside a routine; `"calls"`, the locations |
| `callees` | `"callees"` | `"callee"`, declared in a file, and `"calls"` |
| `instances` | `"instances"` | `"instance"` (`largest[Integer]`), `"args"`, `"locations"` |
| `explain` | `"explanations"` | `"code"`, `"meaning"` as in §2.9, §12 and §16, `"section"` and `"title"` |

- `accepts` also takes a value, for its type. It gives the routines that the file of the
  position, or of the type's declaration, can see: its own, and the exports of the units in
  `uses`. Generic ones are among them if the type satisfies their bounds. A generic type
  stands for any of its instances. For a union they are also the routines that its variants
  share, that of each variant (§4.7).
- `def`, `hover` and `callees` of a call that goes to the variant in a union give the routine of each
  variant, and `callers` and `refs` of one of them the call.
- The locations of `instances` are the calls, constructions and type names that make the
  instance. One in a generic is given with the parameters of that generic, `largest[T]`; what
  follows from it when that generic is used isn't followed.

The index:

- A symbol is what `hover` gives, with an `"id"`. All that is declared or used in the files is
  there, the standard units and what is built in too. A reference is a location with the
  `"symbol"` that it means, and `"isDef"`.
- Symbols declared in a file also have fields for all that the declaration says, so that a
  tool needn't read the text of `"declaration"`. A type, a default or a value is given as it
  is written.

| Symbol | Fields |
|---|---|
| type, constant, routine, field, enum member, directive | `"exported"`: its own `export`, or for an enum member and the fields and routines of a trait, that of the type |
| type | `"typeKind"`, and `"typeParams"`, each with `"name"` and the `"bounds"` after it |
| routine | `"isUnsafe"`, `"isOperator"`, `"operator"` if it is one, `"isExternal"`, `"typeParams"`, `"params"`, and `"result"` of a function, or of a procedure that can fail, whose `Err` it is |
| routine that isn't external | `"requires"`, its conditions (§6.5); not for one of a trait |
| external routine | `"cName"` if it has another name in C, and `"libraries"`, the library for each target (`{"linux": "libc.so.6", "windows": "ucrtbase.dll"}`, §10.1) |
| parameter | `"name"`, `"type"`, `"isVar"`, `"isConst"` (§10.1), `"isThis"`, `"isVarargs"`, `"default"` if it has one, `"directives"` |
| parameter of a lambda | `"name"`, `"type"`, `"isVar"` |
| constant | `"value"`, unless it is embedded (§5.1) |
| field | `"default"` if it has one; that of an enum has the enum as its `"container"` |
| member of an enum with fields | `"values"`, by the name of the field; a field that isn't there has its `"default"` |
| directive | `"params"`, and `"targets"`, the kinds in its brackets, empty for any (§5.3) |

| `"typeKind"` | With |
|---|---|
| `"alias"` | `"aliasOf"` |
| `"distinct"` | `"distinctOf"`, the type that it holds (§4.4), which is also that of its field `value` |
| `"enum"` | `"members"`, and `"fields"`, their names, if it has any (§4.3) |
| `"union"` | `"variants"` |
| `"record"` | `"isConst"` for a `const record`, `"isResource"` for that and a `resource record` (§11.1), `"isExternal"` for a C record (§10.5) |
| `"trait"` | |
| `"builtin"` | what the compiler provides (§3.6) |

- The `"kind"` of a routine is `"function"` or `"procedure"`. Its `"operator"` is written as
  in the table of §4.4: `"a = b"`, `"a < b"`, `"hash"`, `"a + b"`, `"-a"`, `"x in c"`,
  `"c[k]"`, `"c[k] := v"`.
- There is a parameter for each name: `a, b: Integer` gives two. The name is `"self"` for that
  one, and `"..."` for C's varargs. The type of `...` and of a trait's `self` is `""`. The
  symbol of a parameter has the same fields. A routine of a trait without a parameter that
  `"isThis"` is a maker (§4.10).
- Tools such as `PasthonSource` (§14.1) are written on these fields. One can be added, but
  none is renamed or gets another meaning. **Every change to the language that adds to what a
  declaration can say (a keyword, a modifier, a part of it) adds it to the index in the same
  change**, and to this list and the case `index.declarations`.

### 15.6 Front-end requirements

The compiler, the language server, `pst query` and `pst mcp` are one front end. So that it can
serve an editor, it has to do more than a compiler needs:

| Requirement | Means |
|---|---|
| It goes on after an error | the parser starts again at the end of the line or block, and always gives a whole tree, with nodes for what is wrong; the checker gives a broken expression a type that causes no further errors |
| It knows where everything is | every token and every node of the tree has its place; comments are kept, for hover and the formatter |
| It remembers what it found | for each name in the text: the symbol that it means, its kind and type, and whether it is the declaration; also which types satisfy which traits, and the generic instances. Requests look this up, and analyse nothing again |
| It reads what is on the screen | the text in an editor goes before the file, so that the errors fit what the user sees |

**Details**

- The server never writes machine code.
- After a change it checks the open documents from the start; nothing is kept from the check
  before.

### 15.7 MCP server (`pst mcp`)

`pst mcp` gives AI agents the same answers as tools, through the Model Context Protocol. An
agent is configured with the command `pst mcp --root DIR`, or `pst mcp` if it tells the server
its folders.

| Tool | Takes | Gives |
|---|---|---|
| `pst_guide` | | `docs/writing-pasthon.md`, the mistakes that newcomers make most |
| `pst_check` | `paths?` | errors and warnings with their fixes (§15.1) |
| `pst_apply_fix` | `file`, `line`, `col`, `code`, `fix?` | makes a fix in the file |
| `pst_fmt` | `paths?`, `check?` | formats, and gives the files that changed |
| `pst_run` | `file`, `args?`, `stdin?`, `timeoutMs?` | builds a program, runs it, and gives its output |
| `pst_test` | `paths?`, `filter?`, `timeoutMs?` | runs the tests |
| `pst_rename` | `symbol` or a position, `newName`, `dryRun?` | renames in all files |
| `pst_symbols` | `file?`, `query?`, `directive?` | declarations, with signature and doc comment |
| `pst_units` | | the units of std and lib, as `pst query units` |
| `pst_find` | `words` | what they have with these words, as `pst query find` |
| `pst_index` | `paths?` | the whole index |
| `pst_def`, `pst_refs`, `pst_type`, `pst_hover` | `symbol` or a position | as `pst query` (§15.5) |
| `pst_impls` | `trait` | as `pst query` |
| `pst_callers`, `pst_callees`, `pst_instances` | `symbol` | as `pst query` |
| `pst_accepts` | `type` or a position | as `pst query` |
| `pst_explain` | `code` | what an error code means |

A position is `file`, `line` and `col`. A `symbol` is a name such as `Geometry::totalArea`, as
agents know names rather than columns.

**Details**

Safety:

- Only `pst_apply_fix`, `pst_fmt` without `check` and `pst_rename` without `dryRun` write
  files, and only in the root.
- `pst_run` runs the program, and its description says so, so that an agent can ask for
  approval.

Results:

- A result is one text with the JSON that `pst query` or `pst index` gives (§15.5). A tool
  that fails, as on a file that can't be read or a name that means nothing, gives its message
  with `"isError": true`.
- A list has at most 200 items. If there are more, the result has `"nextCursor"`, and the same
  call with that as `cursor` gives the next 200 of each list. The results of the tools that
  write files aren't split.
- The server reads the files at every call, so what was changed by other means counts.

| Tool | Result |
|---|---|
| `pst_check` | `"errors"`, their number, and `"diagnostics"` as of `pst check --json`, each once |
| `pst_fmt` | `"changed"`, the files; `"written"`, whether they were; `"diagnostics"` of files that don't parse |
| `pst_apply_fix` | `"file"`, `"edits"` (§15.1), and the new `"errors"` and `"diagnostics"` of the file |
| `pst_rename` | `"files"`, `"edits"` (the places of the old name), `"written"` |
| `pst_run`, not built | `"built": false`, `"diagnostics"` |
| `pst_run`, built | `"built": true`, `"diagnostics"`, `"exitCode"` (or `"signal"`, or `"timedOut": true`), `"stdout"`, `"stderr"`, and after a panic `"panic"` with `"code"`, `"message"`, `"file"`, `"line"` and `"col"` |
| `pst_test` | `"passed"` and `"failed"`, their numbers; `"tests"` as of `pst test --json`; the other `"diagnostics"` |

The tools:

- `pst_apply_fix` takes the diagnostic with `code` whose range has the position, and of its
  fixes the one numbered `fix`, by default 0, the first.
- `pst_rename` searches as `pst query refs -r` in the root. It refuses what the rename of the
  language server refuses (§15.4), and a change in a file outside the root.
- `pst_run` builds as `pst build --json`. The standard input is `stdin`, by default empty.
- `pst_test` runs `pst test --json` on the files of `paths`.
- `timeoutMs` is 10000 by default, for a program or for each test, and is rounded up to whole
  seconds.
- `pst_symbols` takes a file, a directory or a unit's name as `file`. `query` keeps the names that
  have its letters in that order.

The root, in which the server runs and to which paths are relative:

1. It is `--root DIR`.
2. Or else it is the folder that the client sends. If the client says in `initialize` that it
   has `roots`, the server asks for `roots/list` after `notifications/initialized`, and takes
   the first `file://` root that is a directory. Calls that come before the answer wait for
   it, at most a second.
3. Or else (no roots, none that can be used, no answer in time) it is the current directory.

- The first root stays for the session, whatever `notifications/roots/list_changed` says, and
  so do the paths, the files that may be written and the cursors.
- A unit can be used from any directory. So `pst_refs`, `pst_callers`, `pst_impls`,
  `pst_instances` and `pst_rename`, looking up a `symbol`, and `pst_symbols` without a `file`
  go over all files in the root and below it, as `pst query -r` does. `paths`, and a directory
  for `pst_symbols`, stand for the files in that directory itself.

The protocol:

- It is one JSON-RPC message to a line, over standard input and output. The server answers
  `initialize`, `ping`, `tools/list` and `tools/call`. It ignores other notifications, and
  never answers a response.

### 15.8 Implementation priority

All tools stand on the one front end, so each after the first is a thin layer. If something
has to wait, this is the order in which they matter:

1. `pst check --json`: errors, what an agent works by;
2. `pst index` and `pst query`: the symbol index, and questions about it;
3. `pst mcp`: for agents;
4. `pst lsp`: for editors.

---

## 16. Grammar (EBNF sketch)

The grammar says which text is a Pasthon file: every form that the chapters before this one
explain, in one place. What a form means, and what must hold besides, is in those chapters. A
file that breaks the grammar is a syntax error (§16.1). The other tables here list the errors
that are found later, so together with §2.9 and §12 they hold every code.

Each rule gives a name to a piece of text. This one says that a `while` statement is the word
`while`, an expression, the word `do` and a body:

```ebnf
whileStmt   = "while" expr "do" body ;
```

| Written | Means |
|---|---|
| `"while"` | this text, as it is |
| `expr` | what the rule of that name says |
| `a b` | `a`, then `b` |
| `a \| b` | `a` or `b` |
| `[ a ]` | `a`, or nothing |
| `{ a }` | `a` any number of times, also none |
| `( a )` | a group |
| `(* §5.3 *)` | a remark: where the form is explained |

The names in capitals come from the lexer:

| Name | Is |
|---|---|
| `NEWLINE` | the end of a line, outside brackets (§2.2) |
| `INDENT`, `DEDENT` | the start of deeper lines, and their end (§2.2) |
| `IDENT` | a name (§2.5) |
| `FIELD` | a name or a keyword, where a field is meant (§2.6) |
| `DISCARD` | `_` (§7.9) |
| `INTEGER`, `REAL`, `CHAR`, `STRING` | a literal (§2.7) |

**Files and declarations** (§3, §5):

```ebnf
file         = { directive [NEWLINE] } ("program" | "unit") IDENT NEWLINE
               [uses] { topDecl | stmt } ;                  (* stmt: in a program only, §3.3 *)
uses         = "uses" (usedUnit { "," usedUnit } | "(" usedUnit { "," usedUnit } ")") NEWLINE ;
usedUnit     = IDENT ["from" (STRING | IDENT "::" IDENT)] ;                          (* §3.5 *)
topDecl      = typeSection | constSection | directiveDecl | externBlock
             | { directive [NEWLINE] } (routine | testBlock) ;

directive    = [IDENT "::"] IDENT [args] ;                (* in front of what it is on, §5.3 *)
directiveDecl = ["export"] "directive" ["[" kind { "," kind } "]"] IDENT
               ["(" [params] ")"] NEWLINE ;
kind         = IDENT | "unit" | "type" | "let" | "test" ;

constSection = "const" NEWLINE INDENT constDecl { constDecl } DEDENT ;
constDecl    = { directive [NEWLINE] } ["export"] IDENT
               ("=" expr | ":" typeExpr ["=" expr]) NEWLINE ;  (* a type alone: with embed, §5.1 *)

testBlock    = "test" STRING block ;                                                  (* §13 *)
externBlock  = "external" library NEWLINE INDENT externItem { externItem } DEDENT ; (* §10.1 *)
library      = STRING | "[" STRING ":" STRING { "," STRING ":" STRING } "]" ;
externItem   = { directive [NEWLINE] } ["export"] signature NEWLINE
             | "type" NEWLINE INDENT externType { externType } DEDENT ;
externType   = typeDecl                                                 (* a C record, §10.5 *)
             | { directive [NEWLINE] } ["export"] IDENT [typeParams] NEWLINE ;       (* §3.6 *)
```

**Types** (§4):

```ebnf
typeSection  = "type" NEWLINE INDENT typeDecl { typeDecl } DEDENT ;
typeDecl     = { directive [NEWLINE] } ["export"] IDENT [typeParams] "=" typeBody ;
typeBody     = typeExpr NEWLINE                                               (* alias, §4.2 *)
             | "(" enumName { "," enumName } ")" NEWLINE                       (* enum, §4.3 *)
             | "enum" NEWLINE fields "of" NEWLINE INDENT enumMember { enumMember } DEDENT
             | typeAtom "|" typeAtom { "|" typeAtom } NEWLINE                 (* union, §4.7 *)
             | "(" typeAtom "|" typeAtom { "|" typeAtom } ")" NEWLINE
             | "distinct" typeExpr NEWLINE                                            (* §4.4 *)
             | ["const" | "resource"] "record" NEWLINE [fields]                      (* §11.1 *)
             | "trait" NEWLINE [INDENT traitMember { traitMember } DEDENT] ;        (* §4.10 *)
enumName     = { directive } IDENT ;
enumMember   = { directive [NEWLINE] } IDENT [args] NEWLINE ;
fields       = INDENT field { field } DEDENT ;
field        = { directive [NEWLINE] } ["export"] FIELD ":" typeExpr [":=" expr] NEWLINE ;
traitMember  = field | { directive [NEWLINE] } signature NEWLINE ;
               (* `self` without a type, or a function with "Self" in its result, §4.10 *)

typeExpr     = typeAtom { "|" typeAtom } ;                  (* a union without a name, §4.7 *)
typeAtom     = [IDENT "::"] IDENT ["[" typeArg { "," typeArg } "]"]
             | "Self"                                                     (* in a trait only *)
             | "(" typeExpr ")"
             | "ref" typeAtom                                                        (* §4.9 *)
             | "function" "(" [funcParam { "," funcParam }] ")" ":" typeAtom        (* §4.11 *)
             | "procedure" "(" [funcParam { "," funcParam }] ")" [":" typeAtom] ;   (* §6.1 *)
funcParam    = ["var"] typeExpr ;
typeArg      = typeExpr | expr ;                     (* an expr for a constant number, §4.12 *)
typeParams   = "[" typeParam { "," typeParam } "]" ;                                   (* §8 *)
typeParam    = IDENT [":" typeExpr { "+" typeExpr }] ;
```

**Routines** (§6):

```ebnf
routine      = ["export"] ["unsafe"] signature NEWLINE
               INDENT { "requires" expr NEWLINE } stmt { stmt } DEDENT ;
signature    = "function" IDENT [typeParams] "(" [params] ")" ":" typeExpr
             | "procedure" IDENT [typeParams] "(" [params] ")" [":" typeExpr] ;     (* §6.1 *)
params       = param { "," param } ;
param        = { directive } ["var"] "self" [":" typeExpr]                    (* first; §6.6 *)
             | { directive } ["var" | "const"] IDENT { "," IDENT } ":" typeExpr [":=" expr]
             | "..." ;                                                              (* §10.1 *)
```

**Statements** (§7):

```ebnf
block        = NEWLINE INDENT stmt { stmt } DEDENT ;
stmt         = simpleStmt | varDecl | ifStmt | whileStmt | repeatStmt | forStmt | caseStmt
             | "defer" oneOrBlock | "pass" NEWLINE | "assert" expr ["," expr] NEWLINE ;
simpleStmt   = call NEWLINE
             | "try" unary NEWLINE                                                  (* §9.2 *)
             | place ":=" rhs
             | DISCARD ":=" rhs
             | "return" (rhs | NEWLINE)
             | "break" NEWLINE | "continue" NEWLINE ;
varDecl      = ("var" | { directive } "let") IDENT [":" typeExpr] ":=" rhs ;
body         = simpleStmt | block ;                         (* after then, else and do, §7.2 *)
oneOrBlock   = stmt | block ;

ifStmt       = "if" expr "then" body { "else" "if" expr "then" body } ["else" body] ;
                                       (* no NEWLINE is needed between a simpleStmt and "else" *)
whileStmt    = "while" expr "do" body ;
repeatStmt   = "repeat" block "until" expr NEWLINE ;
forStmt      = ["try"] "for" forPart "do" body ;                            (* try for, §7.5 *)
forPart      = IDENT ":=" expr ("to" | "downto") expr
             | loopName { "," loopName } "in" expr ;
caseStmt     = "case" expr "of" NEWLINE INDENT caseArm { caseArm } DEDENT ;
caseArm      = labels ":" oneOrBlock ;
labels       = label { "," label } | "else" ;
label        = expr [".." expr] | variant ;                                          (* §7.6 *)
variant      = [IDENT "::"] IDENT "(" (["var"] IDENT | DISCARD | variant | sum) ")" ;  (* a pattern, §7.6 *)
loopName     = IDENT | DISCARD ;
```

**Expressions** (§9). Of the operators, the rule that comes first binds least (§9.1):

```ebnf
expr         = lambda | ifExpr | ["try"] forExpr | orExpr ;
orExpr       = xorExpr { "or" xorExpr } ;
xorExpr      = andExpr { "xor" andExpr } ;
andExpr      = notExpr { "and" notExpr } ;
notExpr      = "not" notExpr | comparison ;
comparison   = sum [("=" | "<>" | "<" | "<=" | ">" | ">=" | "in") sum | "is" (variant | sum)] ;
sum          = product { ("+" | "-") product } ;
product      = unary { ("*" | "/" | "div" | "mod" | "shl" | "shr") unary } ;
unary        = ("-" | "try" | "not") unary | postfix ;
postfix      = primary { args | index | "." FIELD | "::" IDENT } ;
index        = "[" typeArg { "," typeArg } "]" ;               (* a[i], or types: f[Integer] *)
args         = "(" [arg { "," arg }] ")" ;
arg          = [FIELD ":"] ["var"] expr ;                                      (* §6.3, §6.4 *)
call         = postfix ;                                          (* one that ends with args *)
place        = postfix ;            (* a name, or it ends with a field, an index or deref(r) *)
primary      = INTEGER | REAL | CHAR | STRING | "true" | "false"
             | IDENT | "self" | "deref" "(" expr ")" | "(" expr ")" | list | map ;
list         = "[" [item { "," item }] "]" ;
item         = expr [".." expr] ;                              (* a range: in a BitSet, §4.5 *)
map          = "[" ":" "]" | "[" expr ":" expr { "," expr ":" expr } "]" ;

lambda       = lambdaHead ["_" ":="] expr ;          (* `_ :=`: for a procedure type, §4.11 *)
lambdaHead   = (loopName | "(" [lambdaParam { "," lambdaParam }] ")") "=>" ;
lambdaParam  = ["var"] loopName ;
ifExpr       = "if" expr "then" branch { "else" "if" expr "then" branch } ["else" branch] ;
branch       = expr | "return" [expr] | "continue" | "break"      (* leaving: in a rhs, §9.3 *)
             | NEWLINE valueBlock ;                    (* in a rhs, else on a new line, §9.3 *)
forExpr      = "for" forPart { "," forPart } "do" expr ;                             (* §9.4 *)
```

**Right sides.** After `:=` and `return` more is possible than elsewhere, because the line can
end in a block there:

```ebnf
rhs          = expr NEWLINE
             | ["try"] caseExpr | "try" ifExpr NEWLINE                               (* §9.2 *)
             | lambdaHead { lambdaHead } caseExpr ;                                 (* §4.11 *)
caseExpr     = "case" expr "of" NEWLINE INDENT exprArm { exprArm } DEDENT ;
exprArm      = labels ":" (expr NEWLINE | "return" (rhs | NEWLINE)
             | "continue" NEWLINE | "break" NEWLINE | NEWLINE valueBlock) ;
valueBlock   = INDENT { stmt } (rhs | "return" (rhs | NEWLINE) | "continue" NEWLINE
             | "break" NEWLINE) DEDENT ;                                            (* §9.3 *)
```

**Details**

What the rules leave out:

- In brackets line ends and indentation don't count (§2.2), and a comma may follow the last
  item, as the formatter writes it (§15.3). Not after the last kind of a `directiveDecl` or
  the last variant of a union.
- A placeholder in a `STRING` holds `expr [":" expr [":" expr]]` (§2.8). The strings after
  `test`, `external` and `from` have none.
- The directives of a routine or test at the top level of a program stand on its own line
  (`E0815`, §5.3). Those on an `enumName` or a `param` have no line ends to mind, as they are
  in brackets.
- After an `is` without a name in parentheses comes the name of a variant, `None` or
  `Xml::Nothing`. The parser takes any `sum` there, and the checker says what is wrong with
  another (`E0603`).
- In the parentheses of a `variant`, a name with a capital or one after `::` or `.` is a `sum`,
  for a variant without a value: `Ok(None)`, `Some(Xml::Nothing)`. Any other name is the
  name of the value, as no variable has a capital (§2.5).
- An `ifExpr` or `forExpr` is an operand only in parentheses (`E0803`), and a `caseExpr` is
  nowhere but in a `rhs` (`E0804`).

What the parser can't know:

- `name[...]` can be an index or type arguments. Both are one node in the tree, and the checker
  decides by what `name` is.
- After a procedure stands an `Err[E]` or an alias of one, which the checker sees (`E0509`).
- In front of a declaration a lowerCamel name is a directive; that needs no lookup (§5.3).

**The codes** stand below in groups, by what is wrong, and in order within each. A code starts
with `E` for an error and `W` for a warning; those with `P` are panics, in §12. Each line says
what the mistake is, in some cases what the fix does, and where the rule is. `pst query explain
CODE` gives the same line.

### 16.1 Syntax errors

| Code | Meaning |
|---|---|
| `E0040` | something else stands here than the grammar allows; the message says what was expected, and of a word of the language where a name is expected where it belongs and another name (§2.6, §16) |
| `E0041` | a line is indented deeper, but the line before starts no block (§2.2) |
| `E0042` | an indented block is missing; one with nothing to do has a `pass` (§7.7) |
| `E0043` | comparisons in a chain, `a < b < c`: write `a < b and b < c` (§9.1) |
| `E0044` | `uses` somewhere else than directly after the header, or a second one (§3.2) |
| `E0045` | the header `program Name` or `unit Name` is missing, or there are two (§3.1) |
| `E0046` | the left side of `:=` can't be assigned: it is no variable, field, element or `deref(r)` (§7.1) |
| `E0047` | an expression stands where a statement should; only a call, an assignment or `try` (§9.2) can (§7); fix for `x = 1`: `x := 1` |
| `E0048` | a declaration inside a routine or a block: types, routines, `external` blocks and tests are at the top level (§3.2) |
| `E0049` | a body on the line of its `then`, `else` or `do` that is more than one simple statement, or any body on the line of `repeat` or `test`: start a block on the next line (§7.2) |
| `E0050` | `pst fmt` would make a file that no longer parses, so it leaves the file alone: a bug in the formatter (§15.3) |
| `E0051` | the word `operator` before a routine: its name and its record already make it an operator routine (§4.4); fix: take the word out. Also `wrapper`, which once declared a distinct type (§4.4); fix: `distinct T` |
| `E0052` | a parameter `self` that isn't the first or has no type, or one in a trait that has a type (§6.6); fix: for `plus(self, other: Money)`, the type of the parameter after it |
| `E0053` | `try` before an `if` or `case` statement, which has no value (§9.2) |
| `E0054` | `export` before a `type` or `const` section instead of on its declarations, or on a member of a trait, which is exported with the trait (§3.5) |
| `E0055` | the first parameter of a routine called `this`, as `self` was up to v0.20, and `Self` was `This` (§6.6), once for a file; fix: the new words in the whole file |
| `E0056` | a `for` in place of the comma between the parts of a `for` expression, the form until v0.21 (§9.4): `for x in xs, y in ys do e`; fix: the comma |

**Details**

- The parser also finds some errors of the tables below: `E0101`, `E0104`, `E0201`, `E0202`,
  `E0803`, `E0804`, `E0805`, `E0822`, `E0823` and `E0903`.
- After an error the rest of the line is skipped, with any block indented under it. So one
  mistake gives one error.
- A line with a lexical error (§2.9) gets no syntax error on top.

### 16.2 Name errors

| Code | Meaning |
|---|---|
| `E0020` | a name starts with the wrong case for what it names: types have a capital, routines and variables don't (§2.5); fix: rename it everywhere |
| `E0100` | nothing has this name here, or the unit or enum has no such member (§3.5); fix: a name that looks like it, or the unit that has it |
| `E0101` | a statement at the top level of a unit: move it into a routine (§3.3) |
| `E0102` | there is no such unit (§3.5) |
| `E0103` | a variable of the program's body used in a routine or a constant: pass it as an argument (§3.3) |
| `E0104` | `_` is read, but it holds nothing (§7.9) |
| `E0105` | the name after `program` or `unit` isn't that of the file (§3.1); fix: the name of the file |
| `E0106` | an `external "pst"` block outside the standard units (§3.6) |
| `E0107` | units that use each other in a circle (§3.5) |
| `E0108` | two declarations of one name in a unit, record, trait, enum or list of type parameters (§3.5) |
| `E0109` | the unit has this name, but doesn't export it (§3.5) |
| `E0110` | two units in `uses` have this name or directive, or a union two variants of it (§3.5, §7.6); fix: write the unit before it |
| `E0111` | `Self` outside a trait (§4.10) |
| `E0112` | `uses X from U::C`, where `C` isn't an exported string constant of a unit `U` earlier in the clause (§3.5) |
| `E0113` | a directive of your own with the name of one of the compiler's, such as `deprecated` (§5.3) |
| `E0114` | `uses X` takes the standard unit `X`, though there is a file for `X` in the directory of this one, which would never be read (§3.5); fix: rename that unit |
| `E0115` | a platform file `X.T.pst` of a program, or for a target `T` that doesn't exist (§3.5) |
| `E0116` | `uses X`, where `X` is a program and not a unit (§3.5) |
| `E0117` | the unit has files for other targets only, and none for this one (§3.5) |
| `E0118` | a type or trait without a definition in an `external` block that isn't the compiler's own, or with other type parameters than the compiler gives it (§3.6) |
| `E0119` | a wrong map of libraries for an `external` block: it is empty, has a target that doesn't exist or is there twice, or `"pst"` as a library (§10.1) |
| `E0120` | `uses X from "URL"`, where the URL isn't that of a repository with a tag or commit after `@` (§3.5) |
| `E0121` | the repository of a unit can't be fetched (§3.5) |
| `E0122` | `uses X from "directory"`, where the directory doesn't exist (§3.5) |
| `E0123` | two units take `X` from different places (§3.5); fix: the program says which one |
| `E0124` | a unit named twice in one `uses` (§3.2) |
| `E0125` | a file `System.pst` of your own, without the types that the compiler reads in the core units (§3.6); fix: another name |
| `E0126` | `::` after something that isn't a unit: what is in a type or a value follows a dot (§3.5); fix: write the dot |
| `E0127` | a dot after a unit, `Net.Address` (§3.5); fix: `Net::Address` |
| `E0201` | a variable without a value: write `let x := value` (§5.2) |
| `E0202` | `const` inside a routine: use `let` (§5.1) |
| `E0205` | a variable with the name of another one that is visible here (§5.2) |
| `E0206` | a variable that is never used (§5.2); fix: drop its value with `_`. While code is being written it is warning `W0206` |

### 16.3 Type errors

| Code | Meaning |
|---|---|
| `E0300` | a value of another type than is needed here (§4.7, §9.1); for numbers the message names the conversion; fix: `r.up()` for `up(r)`, if the routine takes what `r` refers to (§6.6) |
| `E0301` | an empty `[]` or `[:]` where nothing says what is in it: give the variable a type (§2.7) |
| `E0302` | the arguments don't show what a type parameter is: write it, `f[Integer](x)` (§8) |
| `E0303` | a type with more or fewer type arguments than it has parameters (§4.12) |
| `E0304` | something that isn't a type where a type should be (§4) |
| `E0305` | an operator that these operands don't have, such as `/` on integers (§9.1), or `=` between two `ref`s (§4.9) |
| `E0306` | a type, a unit or the call of a procedure where a value should be (§9) |
| `E0307` | a call of something that isn't a routine (§6) |
| `E0308` | a type called to make a value it doesn't make that way: a `List`, `Map` or set is written as a literal, a union is one of its variants, an enum one of its members (§4.5) |
| `E0309` | a record without fields made with parentheses, `None()` (§4.4); fix: `None` |
| `E0310` | an index on a string: its characters aren't all of one size (§4.5.1) |
| `E0311` | an index on a value that has none (§4.4, §4.5) |
| `E0312` | a constant or an alias that is defined by itself (§4.2, §5.1) |
| `E0313` | a union with the same variant twice (§4.7) |
| `E0314` | an overloaded or generic routine used as a value, where nothing says which one is meant (§4.11) |
| `E0315` | an index that isn't one value, `a[i, j]` or a type, where no `elementAt` takes that (§4.4) |
| `E0316` | several values that must share a type, where more than one union fits, or where they leave a type argument open, `[None, None]`: give the type (§4.7) |
| `E0317` | a union whose type parameters its variants don't tell: two variants that are type parameters, `T | E`, or a parameter in no variant (§4.7) |
| `E0318` | two generic unions that are one type for some type arguments, or a union without type parameters that is a generic one with some: as a union is a name of the type of its variants, one couldn't be told from the other (§4.7) |
| `E0319` | a union without a name whose variants have type parameters, where no declared union has those variants: declare it (§4.7) |
| `E0320` | a type has no field of this name: after a dot, in making a record (§4.4), or in a member of an enum (§4.3); a union has a field if all its variants have it with one type (§4.7), and the message names the variant that lacks it; it names the unit that has a routine of the name, if the file doesn't use it |
| `E0321` | a field that is private to its unit (§4.4) |
| `E0322` | an exported declaration shows a type that the unit doesn't export (§3.5) |
| `E0323` | `export` on a field of a record or enum that isn't exported itself (§3.5) |
| `E0324` | a number in a type that isn't an integer known when the program is compiled, that has no value or that doesn't fit; a constant parameter that isn't an integer; an `Array` of fewer than 0 elements (§4.12) |
| `E0325` | operators mixed in a way that Pascal reads otherwise, such as `a + b and c`: write the parentheses (§9.1); fix that keeps what it means here |
| `E0330` | making a record of another unit that has a private field without a default (§4.4) |
| `E0340` | an assignment to something that can't change: a `let`, a loop variable, the name in a label without `var` (§7.6), a constant, the field of an enum (§5.2), or a parameter that is a `ref` (§4.9) |
| `E0341` | something that can't change where a call changes it, as a `var` argument or before the dot (§5.2, §6.6); fix for a `let`: make it a `var` |
| `E0350` | `for ... in` over something that isn't an `Iterable` (§4.14) |
| `E0351` | two or more loop variables for items that are no records, or have another number of fields (§4.14) |
| `E0420` | a trait as the type of a value (§4.10) |
| `E0421` | a value in a string whose type has no `toString` (§4.10), or such an error of a `try` in the main code of a program (§9.2) |
| `E0422` | decimals, `{x:0:2}`, for a value that isn't a real (§2.8) |
| `E0423` | zeros in front, `{x:02}`, for a value that isn't an integer (§2.8) |
| `E0501` | a function that can end without a `return` (§6.1) |
| `E0502` | the result of a function or of a `try` is ignored, or the `Err` of a loop that can fail (§7.9, §7.5); fix: `_ := `, or `try for` |
| `E0503` | `return` without a value in a function, or with one where none is returned: in a procedure, or anything but an `Err` in one that can fail (§7.7, §6.1) |
| `E0504` | `break` or `continue` outside a loop (§7.7) |
| `E0505` | `try` on something that can't fail: a value that is no `Option` or `Result`, or a loop (§9.2, §7.5) |
| `E0506` | `continue` in a `repeat` loop (§7.4) |
| `E0507` | a deferred statement that would leave: a `return`, a `try`, or a `break` or `continue` of a loop around it (§7.8); a `try` in what `calm` is about (§9.5) |
| `E0508` | `try` in a routine or lambda that gives no `Option` or `Result` to match, or one with another error, or of an `Option` in the main code of a program (§9.2) |
| `E0509` | a procedure with another type after its parameters than `Err[E]` (§6.1); fix: `Err[E]` for `Result[Done, E]`, and else `function` |
| `E0510` | a call that fits two overloads equally well (§6.7); if they only differ in what they give, write the type before the dot, `Instant.parse(text)` (§4.10) |
| `E0511` | a call that fits none of the overloads; the message lists them (§6.7) |
| `E0512` | arguments that don't fit the parameters of a routine or the fields of a record: too many, one missing, one given twice, or a name that is no parameter (§6.4, §4.4); also a conversion without exactly one value |
| `E0513` | a field of a record or an enum member given without its name (§4.3, §4.4); fix, if it is the only one: write the name |
| `E0514` | a call on a type, `Item.read(text)`, where no function of the name gives an `Item`; the message lists those that there are (§4.10) |
| `E0515` | a routine called on a union whose variants don't all have it, or have it with other parameters or another result (§4.7); the message names the variant |
| `E0516` | a routine whose first parameter is `self` called plainly (`name(p)`, `add(var xs, 3)`), or another one called with the dot (`x.sqrt()`) (§6.6); fix: the other form |
| `E0517` | a function that gives `Result[Done, E]`, also in a trait or as a function type: it is a procedure that can fail (§6.1); fix: `procedure ...: Err[E]` |
| `E0520` | the dot before a routine that changes its first parameter, but doesn't call it `self` (§6.6); fix: `f(var a, ...)` |
| `E0521` | an argument that the routine changes, without `var` before it (§6.3); fix: write it |
| `E0522` | `var` before an argument that the routine doesn't change (§6.3), or before the value of an enum member (§4.3) |
| `E0523` | two `var` arguments of one call that are, or may be, the same place (§6.3) |
| `E0524` | `try` inside a `var` argument (§6.3) |
| `E0525` | an argument, operand, placeholder or item reads what a later one beside it changes (§6.3) |
| `E0530` | an argument of the same type as an earlier parameter other than `self`, given without its name (§6.4); fix: write the name |
| `E0601` | two `case` labels that fit the same value: ranges that overlap, or a member or variant named twice (§7.6) |
| `E0602` | a `case` that doesn't cover every value: an arm or the `else` is missing (§7.6) |
| `E0603` | a `case` label, or a variant after `is`, that the type of the value doesn't have, or has in two unions on the way down (§7.6, §9.1) |
| `E0604` | an enum member written `Color.Red` where the enum is known, as a `case` label or in a `BitSet` (§4.3); fix: `Red` |
| `E0605` | a `case` label that isn't known when the program is compiled (§7.6) |
| `E0606` | a range as a `case` label whose low end is above its high end (§7.6) |
| `E0607` | a `case` label that names its value, in an arm with other labels (§7.6) |
| `E0608` | `=` or `<>` with a variant without fields, `o = None` (§9.1); fix: `o is None` |
| `E0609` | `var` before the name in a label, where what the `case` or `is` looks at can't change where it is: a call's result, a `let`, a parameter without `var`, a place behind a `ref` (§7.6) |
| `E0610` | a new value, or a `var` argument, for what the name of a `var` label is the variant of, or what holds that, while the name is known (§7.6) |
| `E0700` | a type argument lacks what the bound asks for (§4.10, §8), or a `frozen let` holds what isn't `Sendable` (§11.2) |
| `E0701` | a `BitSet` of a type that has more than 256 values, or isn't `Ordinal` (§4.5) |
| `E0710` | a generic routine does something with a `T` that its bounds don't promise (§8) |
| `E0720` | instances of a generic in each other, more than 64 deep (§8.1) |
| `E0730` | a routine with the name of one that the language calls by itself, such as `toString`, `next` or `plus`, in another form than is called (§4.10): give it another name |
| `E0731` | a second `equals`, `compare` or `hash` for one record or union (§4.4), or a second routine that the language calls by itself for a union that two units name (§4.7) |
| `E0732` | an `elementAt` and a `setElementAt` for the same keys, but with different types of element (§4.4) |
| `E0733` | an `equals`, `compare` or `hash` of a generic type for which two units see different routines, so that `=` wouldn't be the same everywhere (§4.4) |
| `E0734` | a routine that the language calls by itself, such as `toString`, `next` or `plus`, in another unit than its type (§4.10): give it another name, or declare a type of your own |
| `E0802` | branches of an `if`, `case` or `for` expression with different types that no union joins (§9.3, §4.7) |
| `E0803` | an `if` or `for` expression as an operand, without parentheses (§9.3, §9.4) |
| `E0804` | a `case` expression that isn't a whole right side, a whole `return` value, the body of a lambda that is one, or the whole body of a `for` expression (§9.3, §9.4) |
| `E0805` | no branch of an `if` or `case` expression gives a value (§9.3, §9.2) |
| `E0806` | a lambda where no function is expected (§4.11) |
| `E0807` | a lambda with more or fewer parameters than the function that is expected (§4.11) |
| `E0837` | a parameter of a lambda with `var` where the function that is expected has none, or the other way round (§4.11); fix: as that function has it |
| `E0808` | a lambda that uses variables around it, given to C (§10.3) |
| `E0839` | a lambda for a `sendable` parameter that keeps what can't go to another worker (§11.2) |
| `E0840` | a function for a `sendable` parameter that isn't written in the call, as a lambda or a routine's name, or a routine with such a parameter as a value (§11.2) |
| `E0841` | `addr`, `cast`, `ofHandle` or `toCString` of `C`, or a C function with `...`, as a value: they can only be called (§4.11) |
| `E0842` | the last line of a block that is a branch of an `if` or `case` expression, or the body of a `for` expression, neither gives a value nor leaves: a declaration, an assignment, a loop or the call of a procedure (§9.3, §9.4) |
| `E0809` | `is` that names the value where the name can't be used: outside the condition of an `if` or `while` and the body of a lambda, or an `and` in them (§9.1, §4.11); fix, for `assert x is Ok(v)` in a test: `let v := try x` (§13) |
| `E0810` | an `if` expression without `else` whose value is already an `Option` (§9.3) |
| `E0834` | a `for` expression with loops that fail with different types of error (§9.4) |

### 16.4 Declaration errors

Directives, constants, enums and platform files.

| Code | Meaning |
|---|---|
| `E0814` | a directive with `@` or in brackets, as other languages write it (§5.3); fix: without them |
| `E0815` | a directive on a line above a `let`, or above a routine or test of a program, where it would be a call (§5.3); fix: on the line of the declaration |
| `E0816` | a directive on something that it isn't for (§5.3), such as `linkStatic` on a unit, `symbol` on a routine that isn't external (§10.1) or `frozen` on a `var` |
| `E0817` | the argument of a directive isn't known when the program is compiled (§5.3) |
| `E0818` | `linkStatic` names a library that no unit in use declares (§10.1) |
| `E0819` | a constant that holds a `ref`, `Weak`, `Ptr` or `Pointer`, through which every routine could change it, or a function that isn't written in it as a routine's name or a lambda, as it could keep one (§5.1) |
| `E0820` | the file of an `embed` constant can't be read, or isn't UTF-8 for a `String` (§5.1) |
| `E0821` | the platform files of a unit don't export the same (§3.5) |
| `E0822` | an enum written with `enum` that has no fields: write `(A, B)` (§4.3) |
| `E0823` | an enum written with `enum` that has no members (§4.3) |
| `E0825` | the value of an enum member reads a field of its own enum (§4.3) |
| `E0826` | arguments that don't fit the parameters of a directive (§5.3); for `linkStatic` and `runPath`, no list of strings (§10.1) |
| `E0827` | one directive twice on a declaration (§5.3) |
| `E0828` | a directive declared with a parameter or a kind that it can't have (§5.3) |
| `E0830` | `linkStatic` names a library of which the program calls nothing (§10.1); fix: take it out |
| `E0831` | an `embed` constant that is neither a `String` nor a `List[Byte]` (§5.1) |
| `E0832` | a constant without a value and without `embed` (§5.1) |
| `E0833` | `embed` on a constant that has a value (§5.1); fix: its type instead |
| `E0835` | a routine that changes its `self`, and one that gives a changed copy, with one name for one type (§6.6): call the copy `sorted` beside `sort` |
| `E0836` | a routine of `self` with the name of a field that holds a function, for a value of that type and in the same unit (§6.6): the call with the dot is the field's |
| `E0838` | a routine of a trait with neither `self` as its first parameter nor `Self` in its result (§4.10) |

### 16.5 C interop errors

| Code | Meaning |
|---|---|
| `E0901` | a type that C doesn't have, in a declaration for C or a call to it, or `addr` of an `Array` that C lays out otherwise (§10.1, §4.13) |
| `E0902` | something unsafe, such as `deref` of a pointer, in a routine that isn't marked `unsafe` (§10.4); `cast[Pointer](0)` there names `NullPointer` |
| `E0903` | something in the `type` section of an `external` block that is no plain C record, such as a type parameter, a default, a `distinct` type, a `resource record`, a trait with members (§10.5, §3.6) |
| `E0904` | `cast` between types other than pointers and integers (§10.4) |
| `E0905` | `addr` of something other than a variable, or a field of a C record in one (§4.13) |
| `E0906` | a `const` parameter outside an `external` block, or one that isn't a `Pointer` or `Ptr[T]` (§10.1) |
| `E0907` | reading a field of a C record that holds a function (§10.5) |

### 16.6 Build errors

Found when the program is built, after it checks: `pst check` doesn't report them.

| Code | Meaning |
|---|---|
| `E0990` | the program is right, but the compiler can't write code yet for something in it (§15.2) |
| `E0991` | there is no archive `libX.a` of a library in `linkStatic` (§10.1) |
| `E0992` | a library in `linkStatic` has a part that can't be linked: with thread-local data, constructors, or a name that no library has (§10.1) |
| `E0993` | a call of a C routine whose `external` block names no library for this target (§10.1) |
| `E0994` | a unit can't be built, only a program (§3.1) |

### 16.7 Resource errors

Destroy hooks and resource records (§11.1).

| Code | Meaning |
|---|---|
| `E1101` | a destroy hook called, or used as a value: it runs by itself (§11.1) |
| `E1103` | a resource record without a `ref` around it: as the type of something other than `self`, captured by a lambda, made outside `new`, or copied with `deref` (§11.1) |
| `E1104` | a `const record` without a destroy hook or a `Pointer` or `Ptr` field, or with a field that can change (§11.1) |
| `E1105` | a field of a `const record` changed outside its destroy hook (§11.1) |
| `E1106` | the pointer in a `const record` used otherwise than as the argument of a `const` parameter, outside its destroy hook (§11.1) |
| `E1107` | a `resource record` without a destroy hook in its unit (§11.1) |
| `E1108` | a destroy hook for a record that isn't declared `resource record`, a distinct type or a C record (§11.1); fix, for the first: `resource record` |

### 16.8 Warnings

A warning doesn't stop a build. `W0206` is `E0206` while code is being written (§5.2). The
others, `W08..`, are shown by `pst check` and the language server, not by `pst build`, `pst
run` or `pst test`.

| Code | Meaning |
|---|---|
| `W0801` | an `if` or `case` statement whose branches all only assign the same variable (§9.3); fix: the expression |
| `W0802` | a `case` that only does something for one variant (§7.6); fix: `if x is V(v) then` |
| `W0803` | a `var` that only copies a parameter that isn't read after it (§6.2); fix: change the parameter itself |
| `W0804` | a use, from another file, of something marked `deprecated` (§5.3) |
| `W0805` | a unit in `uses` that names no C library for this target, so that nothing of it can be called (§10.1) |
| `W0806` | a loop that only fills a list made empty just before it (§9.4); fix: a `for` expression |
| `W0814` | an `iter()` that isn't needed, in a loop or before a routine that takes any `Iterable`: `xs.iter().any(f)` for `xs.any(f)` (§4.14); fix: leave it out |
| `W0815` | a `self: ref T` of a routine that needs only what it refers to (§6.6); fix: `self: T`, or `var self: T` if it changes it |
| `W0816` | a `frozen let` in a loop, which takes new memory each time (§11.2); fix: load it before the loop |
| `W0817` | a `case` label over a union that is never reached, as the labels before it, with patterns in them, take every value that it fits (§7.6) |
| `W0818` | a routine of `self` with the name of a field that holds a function, of a record of another unit (§6.6): the call with the dot is the field's, and the routine is only reached as `name(b, ...)` |
| `W0819` | an exported type with the name of a type of a core unit (§3.5): each file that uses its unit has to write the unit before it |
| `W0820` | a branch of an `if` or `case` expression, or the body of a `for` expression, written as a block of more than 10 lines (§9.3, §9.4): a routine of its own reads better |
| `W0821` | a `var` that only copies a field, or what an `Option` or another variant holds, is changed and is put back into it (§6.2); fix: change the field itself, `var self.buffer`, or name its place, `o is Some(var l)` |
| `W0822` | a routine that calls itself on every way through it, so that it never ends (§6.7), often as its name hides one of a unit in `uses` that was meant: another name for it, or the unit before the call |
| `W0824` | `value()` of an `Option` or `Result` after a check that has asked whether it holds a value (§9.3): the check can give the value, `let x := if o is Some(v) then v else return 0`; fix where a name for it is there already |
| `W0826` | `if not (k in m) then m[k] := v` of a `Map`, with a `v` that is there already or is a literal (§4.5): `putIfAbsent` does it; fix: `m.putIfAbsent(k, v)` |
| `W0827` | an `Err` or `None` that is only passed on: `case f() of` with `Ok(x)` and `Err(e): return Err(e)`, or `if f() is Err(e) then return Err(e)`; so too for `Some(x)` and `None` (§9.2): write `let x := try f()` |

---

## 17. Deliberately excluded

These are left out on purpose. Most have something else that does the work:

| Not there | Instead |
|---|---|
| classes, inheritance | records, and traits for what types have in common (§4.4, §4.10) |
| trait objects, chosen when the program runs | unions (§4.7) |
| exceptions | `Result` and `try` (§4.8, §9.2) |
| null | `Option` (§4.8) |
| tuples | records |
| global variables that can change | parameters, `var` ones where the routine changes them (§3.3) |
| closures that share variables | lambdas, which copy them (§4.11) |
| conversions between number types that aren't written | `Real(i)`, `Int32(x)`, `round(r)` (§9.1) |
| compound assignment, `x += 1` | `inc(var x)` (§7.1) |
| chained comparisons, `a < b < c` | `a < b and b < c` |
| new operators, or other meanings for operators than those of a record's operator routines | those routines (§4.4) |
| macros, or other code that runs in the compiler | generators that read directives (§5.3) |
| `goto` | `break`, `continue`, `return` (§7.7) |
| `with` | a variable with a short name |
| more statements on a line, with `;` | a line for each |

---

## 18. Open questions

Questions about the language that aren't decided are in `docs/issues.md`, as issues of the
kind `language · design`. This text has only what is decided.

---

## 19. Complete example

A program that keeps a small stock. It has an enum, a record, a trait, errors as values, a
test, and statements that run from top to bottom:

```pascal
program Inventory

uses IO, Strings

type
    Status = (Active, Discontinued, Backorder)

    Item = record
        name: String
        count: Integer
        status: Status

    Named = trait
        name: String

const
    MaxCount = 1000

{ Adds `amount` to the stock of `self`, and gives the new number. }
function restock(var self: Item, amount: Integer): Result[Integer, String]
    requires amount > 0
    if self.count + amount > MaxCount then return Err("{self.name}: over capacity")
    self.count := self.count + amount
    return Ok(self.count)

{ Restocks every item, and gives the total. Stops at the first that is over capacity. }
function restockAll(var self: List[Item], amount: Integer): Result[Integer, String]
    var total := 0
    for i := 0 to self.length() - 1 do
        total := total + try self[i].restock(amount)
    return Ok(total)

function describe(self: Item): String
    return case self.status of
        Active: "{self.name}: {self.count}"
        Discontinued: "{self.name}: gone"
        Backorder: "{self.name}: waiting"

{ The names of anything that has a `name`. }
function names[T: Named](self: List[T]): String
    return (for x in self do x.name).join(separator: ", ")

test "restock refuses over capacity"
    var item := Item(name: "bolt", count: 999, status: Status.Active)
    assert item.restock(5) is Err(_)
    assert item.count = 999

var items := [
    Item(name: "bolt", count: 10, status: Status.Active),
    Item(name: "nut", count: 0, status: Status.Backorder),
]
case items.restockAll(5) of
    Ok(n): writeln("total stock: {n}")
    Err(e): writeln("error: {e}")
for item in items do
    writeln(item.describe())
writeln(items.names())
```

`pst run Inventory.pst` prints:

```
total stock: 20
bolt: 15
nut: waiting
bolt, nut
```

and `pst test Inventory.pst`:

```
ok   Inventory.pst:43: restock refuses over capacity
1 passed, 0 failed
```
