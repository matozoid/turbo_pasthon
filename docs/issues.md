# Known issues

Shortcomings found while optimizing the compiler (2026-11-22): from the Fable reviewer's
reads of the optimization commits and from working on the compiler. Each entry says
where it is and how much it matters.

## Bugs

- **A record's own `equals` is ignored inside a union or `Some`.** With an `equals(Key,
  Key)` that compares lengths, `Some(Key("abc")) = Some(Key("xyz"))` is false. Older
  than the optimizations; the compiler before them does the same.

## Runtime

- **Small blocks are 8 mod 16 aligned.** The small-block allocator (`rtMemory`) starts
  blocks at chunk + 8 in steps of 8, where malloc gave 16. Matters only if a block's
  payload goes to C code that needs 16-byte alignment (SSE, `long double`); no program
  found that does. Unchecked builds only.
- **The leak report leaks its own scratch table** (`rtLeak`, 16 bytes per leaked block),
  which valgrind shows as definitely lost. Only on the way to exit 70.
- **Valgrind shows leaked blocks as "still reachable"** in checked builds, since the
  live-block list points at them; the runtime's own leak report is what catches them.
- **The leak report scans `.sites` linearly per leaked block** (`rtLeak`). Slow only for
  very large reports.
- **A lower map load factor doesn't pay** (tried 2026-11-23): growing at 1/2 full
  instead of 3/4 cut the self-build by 0.9% instructions but not in time, and took 6%
  more memory. Map time is mostly cache misses on `slots` and `hashes` in big tables
  (the symbol index by span, the types per expression).
- **Integer span keys in the symbol index don't pay** (tried 2026-11-23): keying it per
  file by an Integer (start and end) instead of a record was +0.7% instructions: the
  file still needs a String hash, and the second map level costs more than it saves.
- **`rt_hash` accepting 0 may be dead code**: unions and records holding them aren't
  `Hashable` (E0700). Not checked whether a user `hash` can reach it. It returns
  `FnvOffset` unmixed, which is negative: if unions ever become `Hashable`, it needs the
  mix, or `rehash` drops such an entry (it takes a negative hash for a removed one).

## Code generator

- **Whether a record that only holds a cycle is transparent depends on query order**
  (`transparent`). Both layouts work and each build is deterministic. Fixing it means
  forcing false only from the record reached again upwards.
- **`isTransparent` uses `userOp` where `recordDesc` uses `heldOp`.** Conservative, not
  wrong; one of the two in both places would be simpler.
- **The inline retain's "3 bytes" comment relies on `mem()` emitting no displacement for
  `[rax + 0]`.** True today, fragile.
- **Locals in callee-saved registers don't pay off** with the stack-based emitter: tried
  and dropped, +2.7–3.7% instructions, +10–13 KB. Only worth it with register operands
  throughout the expression emitter.
- **Last-use moves don't pay** (tried 2026-11-23, dropped): with borrowed arguments only
  `return x`, `let y := x` and constructor fields gain, -0.18% instructions and +0.6 KB,
  while finding last uses cost +3% instructions and 11 KB in the compiler. They would
  also run `destroy` hooks at a variable's last use instead of the end of its block,
  against SPEC §11.1.
- **Not reviewed yet:** weak refs and `get` returning a nullable `Option[ref T]`,
  `callValue` with more than 6 arguments, the thunk's release of C records, the ELF RW
  segment's filesz/memsz, AsmDump.

## Tooling

- **A compiler copied out of `build/` panics** building the compiler: `panic P0005: get
  on None` from `Typecheck.pst:3256` (std units not found). It should be a diagnostic.
- **Unchecked binaries have no symbols**; only checked builds name their routines (95 KB
  for the compiler). Local labels (thunks, drops, lookups) have none, so their time
  counts towards the routine before them.
- **Symbol names need quoting in gdb**: they carry a `#N` suffix and generic instances
  have spaces (`System.slotOf[String, Integer]#553`), so `break make` finds nothing and
  `break 'Main.make#0'` works. perf and objdump show them fine.
- **Tests fail when the compiler runs outside `build/`.** `check.length-of-string` has
  the units path in its expected text, and `unit-tests` fails with E0106 (std not
  recognised) from an exported tree. The runner could normalize the path.
- **Building an old commit for comparison is clumsy**: a worktree or export needs `units`
  and `lib` links. A script that builds commit X into directory Y would help.

## Diagnostics

- **A record declared outside a `type` section** gives `expected an expression, found
  'record'`, followed by unrelated errors (an ambiguous `add`). It could say that type
  declarations go in a `type` section.

## Language and standard units

- **`case` on an `Option` takes 5–6 lines** for "if there is a value, do X"
  (`case f() of Some(s): ... None: pass`); Emit.pst is full of it. A short form such as
  `if Some(s) := f() then` would cut many lines.
- **An unused `let` is an error (E0206)**, which gets in the way in probes and
  half-finished code; a warning under `run` might do.
- **`System`'s `min(Integer, Integer)` isn't exported**, and `Math.min` needs `uses Math`.
- **A second parameter of the same type must be passed by name** (`lt(1, b: x)`). By
  design; listed because it is the rule most often broken when writing code.
