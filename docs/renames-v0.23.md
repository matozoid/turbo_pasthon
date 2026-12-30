# From v0.22 to v0.23

What a program has to change to go from release v0.22 to v0.23, and how.

`NEW` is the `pst` of v0.23, with its `units/` and `lib/` beside it, as an absolute path. All commands run in the program's own
directory. A program on an older release first goes to v0.22 (docs/renames-v0.22.md).

1. The program checks without errors with v0.22. Commit what it has.
2. `NEW check -r .`, and change what it names (below); `NEW query explain CODE` tells what a code means.
3. `NEW fmt -r .`, and run the program's tests.

## The language

- **`calm` is a word of the language** (#493, SPEC §9.5): `calm e` does `e`, and gives a panic in it as an `Err`. A variable, a routine or a field of the
  program's own called `calm` needs another name; `NEW check` gives `E0040` there. Nothing else has to change. `docs/writing-pasthon.md` says when to use
  it: around a whole request, job or click, and not in place of a check.
- **`defer` and `destroy` also run when the program ends with a panic or with `halt`** (SPEC §7.8, §11.1), on Linux and on Windows. What they
  do is done after the text of the panic. A program that called its own cleaning up before `halt` as well as in a `defer` now does it twice, so take the
  first away. A test that compares what a program writes as it panics or halts may have to be recorded again.
- **A constant that can't have a value is an error when compiling** (SPEC §5.1): `Bad = 1 div 0` and `Over = Int32(2000000000) * 4` are `E0300`. They
  were a panic at the first use, or in a release build a number that was cut off. For a hash that has to wrap, compute with `Bits32` or `Bits64`.
- **A field of an enum holds what a constant can** (#223, SPEC §4.3): also a list, a record, a function, and what a call gives. Nothing has to
  change. `E0824` is gone, and `E0817` is for directives only.
- **A second `for` in a `for` expression is an error** (#521, SPEC §9.4), `E0056`; it was warning `W0825`. `for x in xs for y in ys do e` becomes
  `for x in xs, y in ys do e`. The error has a fix.
- `if not (k in m) then m[k] := []` gets warning `W0826`: `m.putIfAbsent(k, [])` does it.
- A stack that is full (`P0013`) and memory that can't be trusted (`P0014`, `P0016`, `P0017`) still end the program at once.

## The standard units

- **`System` is divided** (#482) into `System`, `Lists`, `Maps`, `Sets`, `Options` and `Iterators`. Every file has all six without `uses`, so
  most programs change nothing.
- A name that is written after `System::` and is in another of the six now gets that unit: `System::None` is `Options::None`. `NEW check`
  gives `E0100` with the right unit, and a fix for it.
- **`xs.reversed()`** (#511) goes from the last item to the first, for a `List`, an `Array` and a `Deque`: `for x in xs.reversed() do`, in place of a counting `downto`.
- **New** (#527), for which many programs have a routine of their own: `s.contains(part)`, `s.slice(start)` and `xs.slice(start)` up to the end,
  `x.clamp(low, high: h)`, `join` of a list of `Char`s, and `findProgram(name)` of `Processes`. A routine of the program's own with the same name goes on
  working. `[].join()`, of a list without items or a type, needs a type now.
- `pst` refuses standard units of another version (#518), and says which it needs. So put the new `pst` in place together with its `units/` and `lib/`.
- A unit of the program's own called `Lists`, `Maps`, `Sets`, `Options` or `Iterators` is `E0114`: it needs another name, and so does its file.
- The panic of a routine of std names the new file, `Options.pst:40:15` in place of `System.pst:896:15`. A test that compares such a text has to be
  recorded again.

## The libraries

**The wrappers of C libraries have what the C library has, and no more** (#524). What was made of it besides is out. The programs that use it got the old code, made of
what the libraries offer, in their folder `donated/`: did and dungeonvillage. What goes, and what there is in its place:

| Gone | In its place |
|---|---|
| `Gtk`: `completingEntry`, `highlighted`, `suggestionsOpen`, and `complete` and `open` of `setSuggestions` | an `entry`, a `popover`, a `scroller(maxHeight: ...)` and a `listBox(selection: true)` |
| `Gtk`: `listBox(rows)`, `Row`, `Badge`, `badgeLabel` | `listBox()`, to which `put` adds any widget as a row; `setActivatable`, `selectRow`. It has no frame of its own any more: `frame(list)` |
| `Gtk`: `overlay(window)`, `setHole` | `overlay(content)` with `putOver`, and `setInputShape` |
| `Gtk`: the `placeholder` of a `textArea`, also with `setPlaceholder` | an `overlay` with a label over the text, and `trackFocus` |
| `Gtk`: `setMaxLength` of a `textArea` | cut the text at its `Change`, with `selection` and `setSelection` |
| `Gtk`: `rowPointer` | no program used it |
| `Gtk`: `setTint`, `setBackground` | `setStyle(widget, css)` takes any CSS that GTK can read: `ui.setStyle(save, "* \{ background-color: #cc3333; background-image: none; }")` |
| `Gtk`: `askText` | no program used it; a `dialogWindow` with an `entry` |
| `Gtk`: `simulateClick`, `simulateKey` and the other `simulate...` | the same names in the unit `GtkTest`: add it to `uses`. To press a button from the program itself there is `click(widget)` in `Gtk` |
| `Cairo`: `overlaySurface` | `setOperator(Operator.Overlay)`, `drawSurface`, `setOperator(Operator.Over)` |
| `Cairo`: `filterColors`, `blur` | compute with `s.pixels()`, and draw `image(pixels)` |
| `Cairo`: `textAlongPath`, `drawHaloText` | `textPath`, `textWidth`, `strokePreserve`, `translate` and `rotate` |
| `Gumbo` and `Md4c`: `toPango` | the tree that `parse` gives, written by the program |
| `Geos`: `parseWkt`, `toWkt(polygons)`, and `union`, `difference` and `area` of texts | a `Geometry`: `multiPolygon(polygons)`, `readWkt`, `g.polygons()`, `g.union()`, ... `makeValid` is a call of its own now |

- **Three of these still compile, and panic when they run**: `setPlaceholder` and `setMaxLength` of a `textArea`, and `overlay` of a window.
- **`windowKeys` gives keys also while a text has the focus**: those that the text leaves alone, such as Escape or Ctrl+S, and the `KeyUp` of what is typed. The compiler says nothing of it. A program with
  an `entry`, a `combo` or a `textArea` in such a window asks `hasFocus` of them first.
- `ui.gtkWidget(widget)` gives GTK's own pointer, for a function of GTK that `Gtk` doesn't have.
- An `entry` gives a `Click` now, as a `textArea` does: a program that takes each `Click` as one of a button has to look at `widget`.

- **`LibSecret.lookup` gives an error when the keyring fails** (#525), as when it stays locked: a `Result[Option[String], String]` in place of an `Option[String]`, which gave `None`. `Ok(None)`
  is that there is no such secret. `lookup(...).getOr(None)` does what it did; better is to show the error.
- **`linkStatic` works for `sqlite3`, `crypto` and `ssl`** (#494). A program that left one of them out can put it in. A library that needs a name which
  the program's libraries don't have is `E0992` when it is built; before, the executable didn't start.

- **`XmlCodec` reads an element with attributes and text** (#390): `<price currency="EUR">2.50</price>` is a record in which `xmlText` marks the field
  that is the text. A program that worked around it with `skipUnknown` or by reading the text only can use that.
- An element that is read as a text and has an attribute is now an error that names both. Before, the attribute was taken for a field of the record
  around it. With `skipUnknown` it is passed over.
- **`Gtk` has the parts for a list of suggestions under any text** (#523): `popover` with `open` and `close`, `selection` and `setSelection`, `setFocusable`,
  and `entryKeys` and `blockKeys` for a `textArea`. A `textArea` now gives a `Change` for each change by the user and a `Click`, besides its `Commit`: a
  program that takes every `Change` or `Click` as one of another widget has to look at `widget`.

## v0.23.1

Repairs only, and one new library. Most programs change nothing.

- **`r[1]` on a `ref List`, `ref Array` or `ref Map` is an error** (#539), `E0311`. It compiled, and read the wrong memory. Write `deref(r)[1]`.
- **`maxBytes` of `Curl` counts what is unpacked** (#536), and no longer only what comes over the line. A program that sets it close to the size of a
  compressed answer needs a larger one.
- `decodeImage` and `loadImage` of `Gtk` give `None` and an `Err` for a picture wider or higher than 32767 pixels; they panicked. SQL with a NUL in it is an
  error in `Sqlite`; the part after it was left out without a word.
- `inc` and `dec` past the end of an enum go on at the other end in a release build, as the SPEC says. They gave a value that is no member.
- A constant whose making panicked under `calm` no longer stays locked for the other threads.
- **New: `Postgres` and `PostgresCodec`** (#52), for databases on a server of PostgreSQL.
- Errors say how Pasthon writes what comes from other languages, such as `!=`, `elif`, `print` and `n++`. A test that compares the text of an error may have to
  be recorded again.
