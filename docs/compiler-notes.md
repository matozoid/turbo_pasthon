# Compiler notes

What was tried and dropped while optimizing the compiler, with the measurements, and why
some things are the way they are. Open problems are in [issues.md](issues.md).

## Runtime

- **Valgrind shows leaked blocks as "still reachable"** in checked builds, since the
  live-block list points at them; the runtime's own leak report is what catches them.
- **A lower map load factor doesn't pay** (tried 2026-11-23): growing at 1/2 full
  instead of 3/4 cut the self-build by 0.9% instructions but not in time, and took 6%
  more memory. Map time is mostly cache misses on `slots` and `hashes` in big tables
  (the symbol index by span, the types per expression).
- **Integer span keys in the symbol index don't pay** (tried 2026-11-23): keying it per
  file by an Integer (start and end) instead of a record was +0.7% instructions: the
  file still needs a String hash, and the second map level costs more than it saves.

## Code generator

- **Locals in callee-saved registers don't pay off** with the stack-based emitter: tried
  and dropped, +2.7–3.7% instructions, +10–13 KB. Only worth it with register operands
  throughout the expression emitter.
- **Last-use moves don't pay** (tried 2026-11-23, dropped): with borrowed arguments only
  `return x`, `let y := x` and constructor fields gain, -0.18% instructions and +0.6 KB,
  while finding last uses cost +3% instructions and 11 KB in the compiler. They would
  also run `destroy` hooks at a variable's last use instead of the end of its block,
  against SPEC §11.1.

## Tooling

- **Unchecked binaries have no symbols** unless built with `--profile` (SPEC §15); checked
  builds always name their routines (95 KB for the compiler). Local labels (thunks,
  drops, lookups) have none, so their time counts towards the routine before them, and
  under `--profile` a runtime routine appears twice in a stack where it calls C (its own
  frame and that of the C call).
- **Symbol names need quoting in gdb**: they carry a `#N` suffix and generic instances
  have spaces (`System.slotOf[String, Integer]#553`), so `break make` finds nothing and
  `break 'Main.make#0'` works. perf and objdump show them fine.
