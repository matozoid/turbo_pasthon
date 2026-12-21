# From v0.18 to v0.19

What a program has to change to go from release v0.18 to v0.19, and how. It grows with each change
until the release.

`NEW` is the `pst` of v0.19, with its `units/` and `lib/` beside it. All commands run in the
program's own directory. A program on an older release first goes to v0.18
(docs/renames-v0.18.md).

1. The program checks without errors with v0.18. Commit what it has.
2. `NEW check -r .`, and change what it names (below); `NEW query explain CODE` tells what a code
   means.
3. Run the program's tests.

## The language

- **A branch of an `if` expression or an arm of a `case` expression may be a block** (SPEC §9.3), below its
  `then`, `else` or label: statements, and a last line that gives the value or leaves with `return`, `continue`
  or `break`. Nothing has to change. A `case` that was asked twice, an `if x is None then` with what to do before
  it, or a `var` with a dummy value that the arms of a statement filled, can be one `let` with such arms. A
  block of more than ten lines gets the warning `W0820`, as it reads better as a routine.
- **A label goes down through a union that is a variant of the one matched** (SPEC §7.6): over `ImportError =
  FileError | CatalogError`, `Err(NotAPhoto(p)):` is `Err(FileError(NotAPhoto(p))):`. Nothing has to change; the
  unions on the way can be left out of a label. A variant that two unions on the way both have is `E0603`, which
  names both ways: there the label stays written out. Before, such a label was `E0603` in every case.
- **A union is written where a type is, without a name** (SPEC §4.7): `List[WikiLink | String]`, a parameter
  `this: Integer | String`, `function(A): (B | C)`. Two unions with the same variants are one type, in any order,
  and a declared union is a name of the type of its variants, as an alias is: `Pet = Cat | Dog` and
  `Animal = Dog | Cat` are one type, and so are `Maybe[T] = Some[T] | None` and `Option[T]`. What changes:
  - Routines of one name for two such unions take the same type, so a call of them is `E0510`: one goes.
  - Two generic unions that would be one type with some type arguments are `E0318`, a generic union whose
    variants don't tell its type parameters (`T | E`, or a parameter in no variant) `E0317`: one of the unions
    goes or gets other variants.
  - Messages may name the first of such unions for the other: a value of `Animal` is shown as `Pet` where it
    went through a routine that takes a `Pet`.
  - `distinct Cat | Dog` is a distinct type that holds a union, where it was `E0040`; with it, two unions with
    the same variants stay apart.
  - A union that was declared for one place, as a field or a parameter, can be written there instead.
- **Variants of a generic union with other type arguments get the union of those** (SPEC §4.7):
  `[Some(Circle(...)), None, Some(Rect(...))]` is a `List[Option[Shape]]`, also as an argument where one is
  expected, where it was `E0300`. Nothing has to change; a typed `let` or a variable declared only to give such a
  list its type can go.
- **A failed `assert` shows a value without a `toString` by what it holds** (SPEC §7.10), in a debug build and
  `pst test`: `Point(x: 3, y: 5)`, three levels deep, ten items of a collection, a long side over lines, and the
  path to the first difference. Nothing has to change. A `toString` written only so that a test shows a value,
  or a message that repeats a side, can go; `"{p}"` of such a record stays `E0421`.
- **`test`, `unit`, `program` and `directive` are names** (SPEC §2.6), and words of the language only at the start of
  a line at the outer level, where a declaration begins. Nothing has to change: `let test := ...`, a parameter
  `unit` or `for program in programs do` can now be written; a `testValue` or `kind` written only because the word
  was taken can be the word. A variable, routine or parameter at the outer level of a program with one of these
  names is assigned, called or looked into there (`test := 3`, `unit.name`), not begun with it alone. Another
  word of the language where a name is expected says where it belongs and offers a name: `target` for `to`.
- **A `var` that only copies a field and puts it back gets warning `W0821`** (SPEC §6.2): `var buffer :=
  this.buffer`, changed, then `this.buffer := buffer`, where the list, map, set or record is copied at each change
  while two hold it. The fix changes `this.buffer` itself and passes `var this.buffer`, also to a routine of another
  field of `this`. Nothing has to change for a program to build.

## The libraries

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

- **An `Args` command may have subcommands and arguments of its own at once** (SPEC §14): a first word
  that names a subcommand chooses it, any other is the first argument, and a subcommand's name is an
  argument after `--`. Nothing has to change. A program that looked at the first word itself, to choose
  between two `Command`s, can declare one with both; `--help` then lists the arguments and the commands.

- **`Terminal` has `enterAlternateScreen()` and `leaveAlternateScreen()`** (SPEC §14), beside `clearScreen()`.
  Nothing has to change; `"\u{1B}[?1049h"` and `"\u{1B}[?1049l"` written by hand can be these. A routine of the
  program's own of one of these names goes first.

- **`Strings` has `trimStart()` and `trimEnd()`, and `first()` and `last()` of a `String`** (SPEC §14), an
  `Option[Char]`. Nothing has to change; a loop that cut blanks or line ends off one end can be `trimEnd()`, and
  `for c in text do return c` can be `text.first()`. A routine of the program's own of one of these names, as a
  `trimEnd` many wrote, goes first.

- **A `List` has `slice(start, stop: end)` and `repeated(count: n)`** (SPEC §4.5), as a `String` has. Nothing has
  to change. `xs.skip(a).take(n).collect()` of a list can be `xs.slice(a, stop: a + n)`, and `for i := 1 to n do x`
  `[x].repeated(count: n)`. A routine of the program's own of one of these names goes first.
- **`Stopped` has a `toString`**, so a `Result` of `wait` or `send` can be written: `Err(Stopped)`. Nothing has to
  change.

- **`Files` reads and writes a whole file by its path**: `p.readText()`, `p.readBytes()`, `p.writeText(text)` and
  `p.writeBytes(data)` (SPEC §14). `(try open(p)).readAll()` can be `p.readText()`, and `create`, `writeAll` and
  `close` together `p.writeText(text)`. A routine of one of these names in the file that calls it goes first, also
  for a call with the dot. One that another unit of the program exports, as `readText(file: Path)` in a unit
  `Disk`, is `E0510` (ambiguous) where `Files` is used too: delete it, and call the one of `Files`, which does the
  same and names the file in its error.

## The tools

- **`pst fmt` breaks a chain of calls in parentheses before its dots** (SPEC §15.3), one call to a line, and keeps a
  chain that is written so; it no longer joins it. A list of more than ten items written one to a line stays so, and
  a `for` expression over a list literal that doesn't fit gets parentheses and a line for its `do`. Nothing has to
  change: `NEW fmt` on the program, once, gives the new layout. A chain that was split into `let`s only so that it
  could be broken can now be one expression, in parentheses.
