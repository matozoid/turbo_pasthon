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

- **Loops over iterators without blocks** (2026-12-18, #283): a release build compiles
  `next` so that its `Some(x)` and `None` are stores into the loop's slots and a jump
  (`Into` in `Emit`), in the loop itself if `next` has at most 80 expressions, and keeps
  the iterator's fields in slots too. ns an item, release builds, before and after, next
  to the index loop and C at `-O1` (i5-6500, lists of 10,000):

  | loop | integers | strings |
  |---|---|---|
  | `for i := 0 to length(xs) - 1` with `xs[i]` | 2.4, 2.4 (C 0.5) | 6.1, 4.1 (C 1.4) |
  | `iter(xs)` | 20.6, 2.6 | 17.4, 4.9 |
  | `enumerate(iter(xs))` | 42, 4.1 | 44, 6.5 |
  | `zip(iter(xs), b: iter(ys))` | 91, 7.2 (index 2.7, C 0.6) | 90, 10.7 (C 1.9) |
  | `for k, v in m` | 25, 5.0 (C 1.2) | 37, 9.4 |
  | `enumerate(chars(s))` | 49, 6.1 | |
  | a user's iterator giving a record | 19.7, 2.8 | |
  | `try for` over one | 34.8, 3.0 | |

  Where the gain came from, for `enumerate` over integers (42 to begin with): no
  `Option` and no item record, with `next` in place, 10.2; lengths read without a retain,
  `inc` as one instruction, and a local's reference moved into the item instead of
  retained and released, 8.3; the iterator's fields in slots, so without a check that its
  record is unshared for every change, 4.1. The compiler's own code became 0.6% smaller
  and its self-build takes 4% fewer instructions; with the new code the compiler is 2.6%
  larger. Not covered: an item made by a function that `next` calls, which returns a
  record (24 ns), and C records, which are still made.
- **Calls compiled in place for their lambda** (2026-12-18, #156, with #167 and #151):
  `any(iter(xs), e => e.low >= 5)` made a block for the lambda's captures, one for the
  iterator, and called `any` and, for every item, the lambda. Now the routine is compiled
  where it is called if it has at most 80 expressions and only calls the lambda, the lambda's
  body where that is called, and the iterator is kept as its fields. Instructions and ns an
  iteration, release builds, before and after (the empty loop is 13 and 2.1, or 17 and 3.7
  for the rows about `area`), and C at `-O1` with its own empty loop in it:

  | body | before | after | C |
  |---|---|---|---|
  | `any(iter(states[i and 1023].edges), e => e.low >= 5)`, one element | 330, 49 | 67, 7.2 | 20, 1.6 |
  | the same with a captured variable for 5 | 451, 63 | 67, 7.2 | |
  | `all` | 331, 50 | 71, 7.1 | |
  | `find(...) is Some(e)` | 355, 52 | 85, 11 | |
  | `count(iter(...))` | 295, 38 | 68, 7.4 | |
  | `any` over 8 elements | 786, 103 | 141, 19 | |
  | `for e in states[i and 1023].edges`, one element | 72, 9.8 | 56, 7.2 | 18, 1.8 |
  | `for e in eight`, 8 elements | 272, 33 | 151, 21 | 52, 5.7 |
  | `length(xss[i and 1])` | 38, 4.5 | 27, 3.0 | |
  | `states[j].edges[k].target` for all `k` | 94, 11 | 62, 5.7 | |
  | `s.memory[i].area is Some(_)` | 36, 5.1 | 24, 3.0 | |
  | `s.memory[i].area.isSome()` | 66, 11 | 24, 3.0 | |
  | `... is Some(a) and a.address = i` | 48, 7.2 | 43, 6.7 | |
  | `peek(s, i).isSome()` | 76, 11 | 31, 4.0 | |

  A loop over a list borrows its elements, as the list it holds can't change. The rest of
  the distance to C is loads and stores of slots, which needs registers (#183).
  The compiler itself became 3% larger and its self-build takes 3.5% more instructions
  (9143 to 9471 million) in the same time: the code that looks for these calls costs more
  than they give there, as it has few.
- **Compiling every small routine that gives an `Option` in place doesn't pay** (tried
  2026-12-18, dropped): with the limit of 80 expressions that loops use, the compiler's
  code grew by 7%, 2 KB a call for the largest, for no time. Outside a loop over an iterator
  the limit is 20, enough for `get` of a map.
- **A move at a `return` is not a last-use move** (above): the variable's scope ends there
  anyway, so nothing is released earlier; only the retain and the release that cancel
  each other go.
- **To check code that only release builds have for leaks**, valgrind is no help, as small
  blocks come from chunks: make a compiler that uses it in debug builds too (for #283,
  without the `not g.checked` in `forIterator`; for #156 also before `isInto`, `caseInto`,
  `wholeInPlace` and in `variantJump`), and run the cases with that as `PST`, and the
  compiler itself built with it.

## Tooling

- **Unchecked binaries have no symbols** unless built with `--profile` (SPEC §15); checked
  builds always name their routines (95 KB for the compiler). Local labels (thunks,
  drops, lookups) have none, so their time counts towards the routine before them, and
  under `--profile` a runtime routine appears twice in a stack where it calls C (its own
  frame and that of the C call).
- **Symbol names need quoting in gdb**: they carry a `#N` suffix and generic instances
  have spaces (`System.slotOf[String, Integer]#553`), so `break make` finds nothing and
  `break 'Main.make#0'` works. perf and objdump show them fine.
