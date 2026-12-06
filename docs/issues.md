# Issues

The issue tracker of Turbo Pasthon: bugs, shortcomings and requests, for the compiler,
the tools, the language and the standard units.

- **To report one**, add it at the end of *Open* with the next number: a heading that
  says what is wrong, a line with the area (bug, runtime, code generator, tooling,
  diagnostics, language, library) and the date and who reports it, then what happens, how to see
  it and, for a request, what is asked for. One issue per problem.
- **To close one**, move it to *Closed*, newest first, with a line that says how it
  ended: `fixed in 2a9e0c7`, `won't do: why`, or `duplicate of #N`. Numbers are never
  reused.
- What was tried and didn't pay, with its measurements, goes in
  [compiler-notes.md](compiler-notes.md), not here.

## Open

None.

## Closed

### #30 The language server doesn't color comments that span lines

lsp · reported 2026-12-06 · fixed in 401d62b

A `{ ... }` comment on one line is colored as a comment; one that goes over several
lines isn't colored anymore, so it reads as code. It used to work.

Fixed: the semantic tokens left out every comment that spans lines, since a token of
LSP's is one line unless the client says otherwise; that showed once `{ }` comments
replaced lines of `#`. Each line of such a comment is now a token of its own. Case
`lsp.semantic`.

### #28 Two `var` arguments that are fields of one record copy them at every change

code generator · reported 2026-12-06, did · fixed in 2a9e0c7

A procedure that takes two `var` parameters, called with two fields of the same
record (`put2(var q.a, var q.b, key)`), copies the field it changes, the whole of it,
each time it changes it: changing a map that way is linear in its size, so filling it
is quadratic. With one such argument (`put1(var p.a, key)`) it is in place.
`~/dev/did/tests/repro/two-var-fields.pst` (a program of its own, `pst build` it
anywhere) inserts keys into a `Map[String, Integer]`:

    10000 inserts: one var field 5 ms, two var fields of one record 850 ms
    20000 inserts: one var field 7 ms, two var fields of one record 3572 ms
    40000 inserts: one var field 16 ms, two var fields of one record 26139 ms

gdb shows the time in `rt_unique` called from `rt_list_resize`: the map's lists are
shared while the call runs, presumably because the arguments are copied in and out
when two of them come from one record. Nothing says so, and the code is correct, only
slow. In did, `CoreGraph.rebase` (merging downloaded data) passed
`var base.parentWays, var base.parentRels` and took 0.5–4 s per tile of map data,
growing with the data loaded; with the two maps taken out into locals first it takes
15–60 ms. If copying is what aliasing needs, a warning at the call would help; better,
no copy where the two fields are distinct.

Fixed: a `var` argument is moved, not copied, when the other `var` places of the call name its root variable only once each: `put2(var q.a, var q.b, key)` changes the maps in place. 40,000 inserts: 26 s before, 21 ms after. Case `build.var-fields`.

### #27 A checked build doesn't notice a release of a freed block

runtime · reported 2026-12-06 · fixed in 2a9e0c7

Issue #26 released a block that had been freed, and the checked build went on: glibc
noticed only later, by chance, or not at all (the small test program exited with 0
or 245). A checked build could catch it where it happens: mark a block when it is
freed (a refcount of -1, say) and keep it from being reused for a while, and panic
when a retain or release meets the mark, with the place of the call (P0013-like).
That costs memory and time only in checked builds.

Fixed: a checked build marks a freed block (`Freed` in its refcount) and keeps it in a quarantine of up to 64 MB before freeing it for real; `rt_retain` and `rt_release` panic with `P0014` and the place of the call when they meet the mark. Case `build.freed-block`.

### #21 There is no XML library

library · reported 2026-12-05 · fixed in 2a9e0c7

Asked for: a library `lib/xml` next to `lib/json` (SPEC §14.1), to read and write XML.
Possibly a wrapper around a C library instead of a parser written in Pasthon, as `Json`
is. To decide:

- Which C library, if any: expat (`libexpat.so.1`, small, reports events through
  callbacks, which Pasthon can give it when they capture nothing, §10.3) or libxml2
  (`libxml2.so.2`, builds a tree, much larger). Either becomes a `DT_NEEDED` entry of
  every program that uses the unit, so that program needs the library installed.
- What the unit gives: a tree like `JValue` (elements with attributes and children,
  text), events for large documents, or both.
- How much of XML: namespaces, entities, encodings other than UTF-8, DTDs.

Decided (2026-12-06): a parser written in Pasthon, as `Json`, in layers: a pull reader, a tree with a writer on it, and later a JAXB-like binding to records on reflection (SPEC §18a item 12).

Fixed: `lib/xml` (SPEC §14.1): XML 1.0 with namespaces; `reader`/`next` give events, `parse` a `Document`, `toText` and the stream `XmlWriter` write. Only the predefined entities and character references are read, so a DTD's entities can't blow up; errors give line and column. Reads some 16 MB/s unchecked, writes back what it read. The binding waits for item 12.

### #17 `System`'s `min(Integer, Integer)` isn't exported

language · reported 2026-11-22 · fixed in 2a9e0c7

`Math.min` works, but needs `uses Math`.

Fixed: `min` and `max` are exported from `System`, generic over `Ordered`, and gone from `Math`.

### #15 `case` on an `Option` takes 5–6 lines

language · reported 2026-11-22 · fixed in 2a9e0c7

That is for "if there is a value, do X"
(`case f() of Some(s): ... None: pass`); Emit.pst is full of it. A short form such as
`if Some(s) := f() then` would cut many lines.

Fixed: as SPEC §18a item 11 planned: `if f() is Some(s) then` (§9.1), with the names of `and` chains, and an `if` expression without `else`, which gives an `Option` (§9.3); `wrapper` records, whose field a `case` arm or `is` names directly (§4.4); and warning `W0802` from `pst check`, with a fix, for a `case` that only acts on one variant. Errors `E0809`, `E0810`, `E0811`. Cases `build.is`, `build.wrapper`, `check.is-errors`, `check.case-pass`. After v0.7, which knew them, `Some`, `Ok` and `Err` became wrappers and std, the compiler and `lib/` moved over: 804 `.value`/`.error` reads dropped by a type-directed rewrite, 277 `case`s turned into `if ... is` by W0802's fix.

### #14 A record declared outside a `type` section gets a confusing error

diagnostics · reported 2026-11-22 · fixed in 2a9e0c7

It gives `expected an expression, found 'record'`, followed by unrelated errors (an ambiguous `add`). It could say that type
declarations go in a `type` section.

Fixed: `Name = record` (or `= (`, `= |`) at the start of a statement is `E0040`: "'Name = ...' declares a type, which goes in a 'type' section: 'type' on a line of its own, then the declaration indented under it", and nothing more. Case `check.type-outside`.

### #13 Building an old commit for comparison is clumsy

tooling · reported 2026-11-22 · fixed in 2a9e0c7

A worktree or export needs `units` and `lib` links. A script that builds commit X into directory Y would help.

Fixed: `scripts/build-commit.sh COMMIT DIR` builds that commit's compiler, by itself, into `DIR/pst` with the commit's `units` and `lib` beside it (SPEC §15).

### #11 Tests fail when the compiler runs outside `build/`

tooling · reported 2026-11-22 · fixed in 2a9e0c7

`check.length-of-string` has the units path in its expected text, and `unit-tests` fails with E0106 (std not
recognised) from an exported tree. The runner could normalize the path.

Fixed: the runner writes the compiler's units directory as `units/`, so `check.length-of-string` holds no path of one machine. `unit-tests`, `check.repo` and `tool.no-units` pass from an exported copy of the tree with its own `build/pst` and from a compiler outside `build/` whose `units` is a link; the E0106 was a units directory that wasn't the tree's own `std`.

### #10 A compiler copied out of `build/` panics

tooling · reported 2026-11-22 · fixed in 2a9e0c7

Building the compiler with it gives `panic P0005: get on None` from `Typecheck.pst:3256` (std units not found). It should be a diagnostic.

Fixed: a compiler without its standard units says so: `the standard units aren't next to this compiler: no '…/System.pst'; keep 'pst' beside its 'units' directory, or link one there`. Case `tool.no-units`.

### #9 Code that was never reviewed

code generator · reported 2026-11-22 · fixed in 2a9e0c7

Weak refs and `get` returning a nullable `Option[ref T]`,
`callValue` with more than 6 arguments, the thunk's release of C records, the ELF RW
segment's filesz/memsz, AsmDump.

Reviewed (2026-12-06). Fixed what the review found: a C record nested in a C record is passed and returned as C does (the classes of its leaves, `cLeaves`), `=` on such records, a function value going to C anywhere but as an external routine's parameter (now `E0901`), and `AsmDump` covering the SSE, shift and 64-bit move encodings (case `asm.sse`, checked against objdump). Cases `build.c-nested-record`, `check.c-function-value`. And `AsmDump`, which puts a bound name in place of every argument written as it, refuses a label or data name that is a condition code, a number or `true`, so `new_label e X` can't turn `jcc e L` into nonsense.

### #8 The inline retain's "3 bytes" comment relies on `mem()` emitting no displacement for `[rax + 0]`

code generator · reported 2026-11-22 · fixed in 2a9e0c7

True today, fragile.

Fixed: the inline retain jumps over its increment with `jccOver` and `landHere`, which measure the jump; `landHere` asserts that it fits in a short jump.

### #7 `isTransparent` uses `userOp` where `recordDesc` uses `heldOp`

code generator · reported 2026-11-22 · won't do: as designed

Conservative, not wrong; one of the two in both places would be simpler.

Won't do: `isTransparent` decides the layout, which must be the same in every unit that uses the record, so it asks `userOp` (the record's own operators, visible everywhere); `recordDesc` is per build. A comment above `isTransparent` now says why.

### #6 Whether a record that only holds a cycle is transparent depends on query order

code generator · reported 2026-11-22 · fixed in 2a9e0c7

In `transparent`. Both layouts work and each build is deterministic. Fixing it means
forcing false only from the record reached again upwards.

Fixed: `transparent` keeps the records it is deciding on a stack; when it reaches one again, only the records from that one upward are forced not to be transparent, so the answer no longer depends on which record was asked first.

### #5 `rt_hash` accepting 0 may be dead code

runtime · reported 2026-11-22 · fixed in 2a9e0c7

Unions and records holding them aren't `Hashable` (E0700). Not checked whether a user `hash` can reach it. It returns
`FnvOffset` unmixed, which is negative: if unions ever become `Hashable`, it needs the
mix, or `rehash` drops such an entry (it takes a negative hash for a removed one).

Fixed: not dead, only documented: `rt_mix` makes every hash non-negative, 0 included, so a hashable union would need nothing more. A comment at `rt_hash`'s 0 case says so.

### #4 The leak report scans `.sites` linearly per leaked block

runtime · reported 2026-11-22 · fixed in 2a9e0c7

In `rtLeak`. Slow only for very large reports.

Fixed: a new routine `rt_site` finds a block's site by binary search over `.sites`, which is sorted by address; `rt_freed` (#27) uses it too.

### #3 The leak report leaks its own scratch table

runtime · reported 2026-11-22 · fixed in 2a9e0c7

In `rtLeak`, 16 bytes per leaked block, which valgrind shows as definitely lost. Only on the way to exit 70.

Fixed: the report frees its table of pairs and its table of groups before it exits; valgrind shows nothing lost there.

### #2 Small blocks are 8 mod 16 aligned

runtime · reported 2026-11-22 · fixed in 2a9e0c7

The small-block allocator (`rtMemory`) starts blocks at chunk + 8 in steps of 8, where malloc gave 16. Matters only if a block's
payload goes to C code that needs 16-byte alignment (SSE, `long double`); no program
found that does. Unchecked builds only.

Fixed: `rtMemory` and `rtFree` round sizes up to 16 and a chunk's first block starts at +16, so every small block is 16-byte aligned, as malloc's are.

### #1 A record's own `equals` is ignored inside a union or `Some`

bug · reported 2026-11-22 · fixed in 8673788

With an `equals(Key, Key)` that compares lengths, `Some(Key("abc")) = Some(Key("xyz"))` is false. Older
than the optimizations; the compiler before them does the same.

Fixed: in 8673788, which compares a union's and an `Option`'s contents with the record's own `equals`; this batch adds case `build.equals-inside`.

### #29 `Json.parse` reads 4–5 MB/s

library · reported 2026-12-06, did · fixed in fe7624d

`lib/json`'s `parse` takes about 600 ms for a 2.7 MB answer of the OSM API
(`/api/0.6/map.json` for one tile of central Amsterdam: 9,650 elements), which did
reads on the thread that handles input: dragging the map stops for that long when a
tile arrives. The reader holds the text as a `List[Char]` and builds each string and
number from one-character strings joined at the end (`text`, `number`), so every
character of a string costs an allocation. Asked for: a parser that takes runs of
plain characters as one slice of the text (bytes, not decoded characters), which
should be some ten times faster. To try it: any large JSON file, `Json.parse` of its
text.

Fixed: the reader takes the text's bytes in place (through `toCString`, no copy), and a
string's run of plain characters and a number are each one `slice`. On did's 6 MB
`data/imagery.json`, unchecked: 1,100 ms before, 250 ms after (24 MB/s), the same
`JValue`s and error messages. The rest is building the tree: the values, strings and
lists, which any parser that gives `JValue`s has to make. A C library doesn't help: on
the same file `json_loadb` (jansson) takes 240 ms, `json_tokener_parse` (json-c) 235 ms
and `cJSON_ParseWithLength` 165 ms, before turning their tree into `JValue`s, and
jansson and cJSON keep numbers as `double`, not as their text. Parsing off the thread
that handles input comes with threads (§11.2, §18a item 10).

### #16 An unused `let` is an error (E0206), also in unfinished code

language · reported 2026-11-22; more from did, 2026-12-05 · fixed in 6451244

It gets in the way in probes and half-finished code; a warning under `run` might do. Porting the iD editor to Pasthon
(did, 2026-12-05, some 30,000 lines) it was one of the two most common causes of a
failed build, nearly always in code that was right but not finished: a routine
written top-down, a value kept for the next step, a line commented out while
searching for a bug (which then makes its inputs unused, one after another). Each
costs a round of the compiler and an edit that is undone a minute later. The same
holds for an ignored result and an unused `uses`. Asked for: an error only in
`build` without a flag, or only in what `pst check --strict` or the tests run; a
warning otherwise.

Decided (2026-12-06): an unused variable is warning W0206 under `pst run`, `pst test`
and in the language server, and stays error E0206 under `pst check` and `pst build`,
so unfinished code runs and is tested while a finished program has no unused names.
`pst test`'s summary line counts the warnings, so they aren't lost in its output. An
ignored result (E0502) stays an error everywhere: a dropped `Result` is a bug more
often than unfinished code, and its fix (`_ :=`) isn't undone a minute later.

Fixed: as decided; case `check.unused-warning`.

### #18 A second parameter of the same type must be passed by name

language · reported 2026-11-22; more from did, 2026-12-05 · fixed in 6451244

As in `lt(1, b: x)`. By design; listed because it is the rule most often broken when writing code. In did
(2026-12-05) it was the other most common cause of a failed build (E0530), and it
shapes the code in ways that don't help the reader:
- It reads badly where the order is the meaning: `vec2(x, y: y)`, `min(a, b: b)`,
  `geoExtent(min, max: max)`, `substring(s, start, end: end)`. The name then repeats
  the variable.
- Grouping the parameters (`a, b: T`) switches the rule off, so signatures get grouped
  to make calls bearable, not because the parameters belong together. Whether a call
  needs names thus depends on how the declaration happens to be written, which the
  caller can't see.
- A positional argument can't follow a named one, so one such parameter early in a
  list forces names on all that follow.
- In translated code (iD's `f(a, b, c)` everywhere) every such call has to be changed,
  and the port drifts from its source.

Asked for: no names needed where the arguments are in declaration order and the call
has as many as there are parameters without a default; or the rule only for
parameters marked so; or at least the fix offered by E0530 applied by a `pst fix`.

Decided (2026-12-06): an argument that is a variable named as its parameter counts as
named: `vec2(x, y)` for parameters `x, y: Real` needs no `y: y`, while `vec2(y, x)`
is still E0530. Literals and other expressions in such a place still need the name.

Fixed: as decided; case `check.arg-names`.

### #19 `f(x, g(var x))` passes the old `x`

language · reported 2026-12-05, did · fixed in 6451244

As the SPEC says (value arguments are read first), and what a reader of the call should expect; still a trap where `x` is a
record that other languages would pass as a reference. In did it gave two bugs that
compiled cleanly: `put(ui, parent, label(var ui, …))` handed `put` the `ui` from
before the label was made. A diagnostic could catch it: a variable passed by value in
a call that also passes it as `var` in a nested call.

Decided (2026-12-06): an error: a variable passed by value in a call that also passes
it as `var` in a nested call, with a fix that moves the nested call into a `let`
before the call, so the order of the two shows in the code.

Fixed: as decided, as `E0525`, without the fix: moving a call out of a `while`'s
condition or an `else if` would change what the code does, so the message says what to
do instead. Case `check.stale-var-read`.

### #26 A list's buffer is freed twice: "corrupted double-linked list" at exit

bug · reported 2026-12-06, did · fixed in c3c42e4

A program of safe code (no `unsafe`, no C library) aborts in a checked build when it
exits: glibc reports `corrupted double-linked list` from `free`, called by `rt_free`
from `rt_release`. The unchecked build of the same program exits with 0, which may
mean its allocator hides the same double free.

To see it: copy `~/dev/did/tests/repro/double-free-after-undo.pst` into
`~/dev/did/src/` (it uses did's units), `pst build src/ProbeMain.pst -o probe`, run
`./probe`. It makes did's context with a small graph, runs the circularize operation
on three ways that form a ring (the operation adds a temporary way, circularizes it and
deletes it again), and undoes it. Without the undo it exits cleanly, but asking the
history for its changes instead (`changes(history)`, which also builds a
`coreDifference`) aborts the same way, in did's test of that operation. Small changes to
the data hide it (one more way in the graph, or glibc's `MALLOC_CHECK_=3`), so it
depends on where blocks land.

What gdb shows (heap addresses with ASLR off, as under gdb):
- The chunk that glibc finds damaged is a freed block whose links hold what looks like
  a hash table's entry: a hash value, a pointer and the address of code in
  `System.rehash[String, Change]`.
- Watching it: the block at 0x535b00 is the buffer of a list. During `undo`,
  `CoreDifference.coreDifference` → `checkEntityID` → `System.entryOf[String, Change]` →
  `System.add[String]` → `rt_list_resize` grows it from 336 to 576 bytes, and `realloc`
  moves it. At exit `rt_release` frees 0x535b00 again.
- So some value still held the old buffer after it was handed to the map in
  `checkEntityID`: most likely a release that went one too far earlier, which freed the
  buffer while it was in use, after which `malloc` gave it to the new map. Before the
  undo, the same address was freed and reused by `CoreGraph.arrayDifference`,
  `CoreGraph.children`, `CoreGraph.updateParents`/`updateOwn`/`updateCalculated` (via
  `replace`) and `ActionCircularize`: one of those releases is the likely culprit, not
  found yet.

Fixed: calling a function value in a record's field, `o.run(x)`, released the function
value after the call without having retained it, so every call dropped a reference
that wasn't there. In the repro, `o.run(context)` freed the closure of the operation's
`run` while `o` still held it; its memory went to a list that `checkEntityID` grew with
`realloc`, and at exit releasing `o` released the moved list. The type checker didn't
record the callee's type for this form (`(o.run)(x)` and `let f := o.run` were
right), so the code generator took the field for an unmanaged value and left out the
retain. Case `build.field-call`. Found with valgrind and a gdb script that listed, at
each growth of the block, the live blocks that held it: two holders for a refcount
of 1.

### #22 `Cairo` and `Curl` hand out C handles that can be freed twice

library · reported 2026-12-05 · fixed in 3e79d38

`Surface`, `Image` (`lib/cairo/Cairo.pst`), `Net` and `Response` (`lib/curl/Curl.pst`)
are ordinary records holding C pointers, freed by hand with `destroy(s)` or
`release(r)`. A record is a value, so a copy of one followed by two frees is a double
free, and a forgotten free is a leak that the leak report doesn't see. As resource
records (SPEC §11.1) they would be freed once, when the last reference goes.

`Cairo`'s `destroy(s: Surface)` and `destroy(i: Image)` are also ordinary routines with
the name of the destroy hook, `procedure destroy(var r: R)`, one `var` away from being
it. If they stay ordinary routines they need another name.

Fixed: `Surface`, `Image`, `Net` and `Response` are resource records, held behind `ref`
and freed by their destroy hooks; `destroy(s)` and `release(r)` are gone. `Gtk` keeps the
surface that `present` showed last, since GTK draws it later.

### #23 `Curl` never frees its multi handle and can't cancel a download

library · reported 2026-12-05 · fixed in 3e79d38

Nothing calls `curl_multi_cleanup` for the handle that `newNet` makes, and a transfer
that `get` started can only run to its end or its timeout (120 s).

Fixed: `Net`'s destroy hook ends the downloads still running and calls
`curl_multi_cleanup`; `cancel(net, id)` ends one download.

### #24 `Curl` loses what went wrong

library · reported 2026-12-05 · fixed in 3e79d38

A download that fails gives a `Response` with `status` 0 and nothing else: curl's result
code (`CurlMsg.code`) is dropped. The results of `curl_easy_setopt`,
`curl_multi_add_handle` and `curl_multi_init` (which can be null) are ignored too.

Fixed: a `Response` has curl's `code` and its message in `error`. A download that can't
start (a failed `curl_easy_setopt` or `curl_multi_add_handle`, no memory) gives such a
response from the next `poll`; `newNet` panics if `curl_multi_init` gives null.

### #25 The libraries have no tests

library · reported 2026-12-05 · fixed in 3e79d38

`Curl`, `Cairo` and `Gtk` have no `test` blocks, and no case in `tests/cases` uses them. `Cairo` can be tested by drawing and reading the pixels back; `Gtk`
has `newUi(offscreen: true)` and `simulate...` routines made for it; `Curl` can fetch a
`file://` URL. CI needs the three C libraries installed for that.

Fixed: `Cairo` (5 tests, reading pixels back with the new `pixel`), `Curl` (4, over
`file://` URLs) and `Gtk` (2, which check nothing where there is no display) have
`test` blocks; case `unit-tests` runs `pst test -r lib`, and CI installs the C libraries
and runs the tests under `xvfb-run`.

### #12 `pst test` on a unit that doesn't compile ends with "0 passed, 0 failed"

tooling · reported 2026-12-05, did · fixed in 3a6ed08

It prints that after the errors (exit code 1). A script that reads the last line takes it for a run without
failures: did's test script lost 39 tests that way without a word (2026-12-05). The
summary line could say that nothing ran, or be left out.

Fixed: the summary line then ends with `, N files don't compile: their tests didn't
run`.

### #20 A `const` that isn't a plain literal is built again at every use

code generator · reported 2026-12-05, did · fixed in 66f36b6

A constant whose value is a function call, a map literal or a list literal was evaluated
where it was used, not once: 57 µs per use for a generated set of some hundred keys. It
is now built at its first use and kept (SPEC §5.1).
