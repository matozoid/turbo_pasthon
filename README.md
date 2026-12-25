# Turbo Pasthon

A programming language designed by AI, for AI to read and write, and for people to read.

## What it is

Turbo Pasthon ("Pasthon", files `.pst`) is a statically typed, compiled language with
Pascal's words and Python's indentation. Like Turbo Pascal, its compiler goes straight
from source to machine code: `pst` writes Linux x86-64 ELF executables and Windows
x86-64 PE ones without an assembler or linker, and runs on both. The compiler is written in Pasthon and builds itself: about 30,000
lines, compiled in a few seconds.

## Why

Code is more and more written by AI models and read by people. The language is designed
for both:

- **One obvious way.** Each construct has one syntax, and the formatter can't be
  configured.
- **Nothing hidden.** There are no exceptions, no null, no macros and no implicit
  conversions. Errors are values, and a change to an argument is marked with `var` at the
  call.
- **Checked by machine.** Contracts (`requires`) and tests are part of the language, and
  error messages have stable codes and say how to fix the problem.
- **Tools for agents.** `pst query` for code questions, an MCP server, a language server
  and JSON diagnostics all run on one front end.
- **Safe by default.** Memory is managed by reference counting with value semantics. A
  checked build panics on overflow and out-of-bounds indexes. Raw pointers exist only in
  `unsafe` code.
- **Easy C interop.** C records have exact C layout, and C libraries are called directly
  (cairo, curl, GTK 3, PCRE2, ...).

## What it looks like

```pascal
program Shapes

uses IO, Strings

type
    Circle = record
        radius: Real
    Rect = record
        width: Real
        height: Real
    Shape = Circle | Rect

{ `case` over a union must cover every variant. }
function area(self: Shape): Real
    return case self of
        Circle(c): 3.14159 * c.radius * c.radius
        Rect(r): r.width * r.height

{ Errors are values; `try` returns an `Err` to the caller. }
function parseSize(text: String): Result[Integer, String]
    let n := try Integer.parse(text.trim())
    if n < 0 then
        return Err("size {n} is negative")
    return Ok(n)

{ Contracts are checked at run time in checked builds. }
procedure grow(var self: Rect, by: Real)
    requires by > 0.0
    self.width := self.width + by
    self.height := self.height + by

test "a unit square has area 1"
    assert Rect(width: 1.0, height: 1.0).area() = 1.0

var box := Rect(width: 2.0, height: 3.0)
box.grow(1.0)
let shapes: List[Shape] := [box, Circle(radius: 1.0)]
for s in shapes do
    writeln("area {s.area()}")
case parseSize(" 42 ") of
    Ok(n): writeln("size {n}")
    Err(e): writeln("bad size: {e}")
```

```console
$ pst run Shapes.pst
area 12.0
area 3.14159
size 42
$ pst test Shapes.pst
1 passed, 0 failed
```

Mistakes are caught before the program runs:

```console
$ pst check Shapes.pst      # with `let box`
Shapes.pst:36:1: error E0341: 'grow' changes what is before the dot, which can't be let binding 'box' (declare it with 'var')
$ pst check Shapes.pst      # without the `Rect` arm
Shapes.pst:15:12: error E0602: 'case' doesn't cover Rect; add arms for them, or 'else'
```

## Getting started

`scripts/bootstrap.sh` builds the compiler into `build/pst`. It starts from the latest
release on GitHub, or from `$PST_SEED` if that is set. Run `build/pst` without arguments
to list its commands: `check`, `build`, `run`, `test`, `fmt`, `lsp`, `mcp`, `query` and
others. The test suite runs with `build/pst run tests/Run.pst`.

## Documentation

- [docs/spec.md](docs/spec.md): the language specification, covering syntax, types, the standard
  units, C interop, the toolchain and every error code.
- [docs/writing-pasthon.md](docs/writing-pasthon.md): common mistakes for people and AI
  coming from other languages. Start here when writing Pasthon.
- [skills/pasthon](skills/pasthon/SKILL.md): a skill for Claude Code, which then knows how to work with Pasthon. To install it,
  link the directory in a checkout: `ln -s "$PWD/skills/pasthon" ~/.claude/skills/pasthon`.
- [docs/vscode.md](docs/vscode.md) and [docs/lsp4ij.md](docs/lsp4ij.md): the language
  server in VS Code and in JetBrains IDEs.
- [docs/platforms.md](docs/platforms.md): what each platform Pasthon may target offers,
  and which standard units each can have.
- [docs/pascal.md](docs/pascal.md): where Pasthon differs from Turbo Pascal and Free Pascal,
  and why.
- [docs/language-changes.md](docs/language-changes.md): what each change of the language
  has to do so that an AI finds it and uses it rightly
- [docs/issues.md](docs/issues.md): the issue tracker, with open issues and closed ones
  and how they were fixed.
- [docs/compiler-notes.md](docs/compiler-notes.md): what was tried in the compiler and
  runtime, with measurements and the reasons behind the choices.

## In the repository

| Directory | Contents |
|---|---|
| `compiler/` | the compiler, in Pasthon: lexer, parser, type checker, x86-64 code generator, ELF writer, formatter, LSP and MCP servers |
| `std/` | the standard units: `IO`, `Files`, `Paths`, `Env`, `Strings`, `Time`, `Net`, `Terminal`, `SortedMaps` and more |
| `lib/` | libraries on C: `Cairo`, `Gtk`, `Curl`, `LibArchive`, `Pcre2` (PCRE2), and in Pasthon: compression (`Zlib`) and parsers for JSON, TOML, XML and CSV |
| `examples/` | small example programs |
| `tests/` | the test runner and its cases |
| `editors/` | the VS Code extension |
| `skills/` | the skill for Claude Code |
| `scripts/` | bootstrap, packaging and release builds |
