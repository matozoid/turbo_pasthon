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

- **`Map` in release builds** (#168, 2026-12-18), instructions and ns per operation, the
  empty loop (18, 3.0) included for Pasthon, as Nim's (9, 1.2) is; C is a table of 16-byte
  entries written by hand, at `-O1`:

  | operation, 64 entries unless said | before | now | Nim | C |
  |---|---|---|---|---|
  | `getOr`, there | 197, 24 | 94, 8.7 | 83, 11 | 53, 4.5 |
  | `getOr`, not there | 165, 18 | 95, 8-11 | 89, 10 | |
  | `m[k] := i`, there | 197, 24 | 158, 17 | 83, 10 | 62, 5.0 |
  | `getOr`, then `m[k] :=` | 377, 41 | 236, 25-29; 140, 13 since #289 | 66, 6.5 (`withValue`) | |
  | filling a new map with 64 | 677, 80 | 423, 45 | 205, 22 | 223, 33 |
  | filling a new map with 4 | 983, 125 | 434, 45 | 313, 31 | 163, 14 |
  | `String` key, 1024 entries | 363, 50 | 135, 19 | 171, 21 | |
  | filling with 1024 `String` keys | 665, 83 | 422, 66 | 545, 97 | |
  | `getOr`, 1,000,000 entries | 260, 206 | 145, 96 | 110, 101 | |
  | filling with 1,000,000 | 526, 259 | 358, 139 | 259, 191 | |

  Bytes per entry of a `Map[Integer, Integer]`, before and now: maps of 1 entry 312 and
  168, of 4 90 and 50, of 8 83 and 53, of 64 44 and 35, of 1000 41 and 33, of 100,000 73
  and 41, of 1,000,000 41 and 37. The compiler building itself went from 9471 to 8122
  million instructions.

  What paid: 28 bits of the hash in the slot instead of a list of hashes (one cache miss
  less, and growing a table moves slots without reading keys); no table up to 4 entries;
  the search for number and `String` keys in registers (`mapRoutine`); one multiplication
  in place of two in `hash`, measured against the old mix on 15 kinds of key (numbers in
  a row, multiples, high bits only, packed pairs, `Real` bits: at most 3.8 probes at
  3/4 full, the old one 2.6); strings hashed and compared 8 bytes at a time; one empty
  list in data for every `[]`.
  What didn't: no table up to 8 entries, as a record key then costs 65 ns instead of 40
  at 8 entries (calls of `=`) and a `String` key more than with a table; the multiplier
  $D6E8FEB86659FD93, which gave up to 28 probes for packed pairs.
  Not changed: lookups with record keys of more than 4 entries, whose time is in `hash`
  and `=`.

- **One search for a statement that reads and writes an entry** (#289, 2026-12-18): `updated`
  and `updateEntry` in `Emit`, in checked builds too. Instructions and ns per operation in a
  release build, the loop (13, 2.1) included:

  | statement | before | now |
  |---|---|---|
  | `m[k] := m.getOr(k, 0) + 1`, 64 entries, there | 216, 22 | 140, 13 |
  | `m[k] := m[k] + 1`, the same | 212, 22 | 107, 12 |
  | the first, filling a new map with 64 | 436, 50 | 376, 44 |
  | the first, 1024 `String` keys, there | 302, 40 | 199, 27 |

  With `getOr`, a missing key is added before the value is computed, and its value after it
  (`keyEntry`, `addValue`), so nothing in between may read the map or leave the statement
  (`restFits`); else there are two searches as before. Also not for `m[k].n := m[k].n + 1` and
  `m[k] := m.get(k).getOr(0) + 1`.

- **What the runtime keeps is each thread's own** (2026-12-19, #355): the free lists and the chunk of
  the allocator, the queue of blocks to release, the place that a panic in std shows as its caller, the
  constants that were built, and in debug builds the live blocks and the quarantine. They are words
  of the thread (`X86::inWord`), through `fs` on Linux and the TLS directory on Windows. Only `args`
  is for all threads. The list is in [workers-design.md](workers-design.md).

  It costs nothing, in millions, best of some runs:

  | | shared words: instructions, cycles | words of the thread |
  |---|---|---|
  | the compiler building itself | 9379, 7099 | 9286, 7068 |
  | 100 million records and 10 million strings | 34146, 11483 | 33626, 11140 |
  | 10 million small boxes | 2787, 1099 | 2706, 1107 |
  | the same, a debug build | 7649, 3414 | 7710, 3358 |

  `fib`, the sieve and Collatz use none of them, and have the same instructions. The free list of a size is
  read as `fs:[size + place]`, one instruction less than a table whose address is computed first; with that
  it was 0.5% more for the compiler. On Windows there are two loads before it.

- **The blocks in the data aren't counted where threads may share them** (2026-12-19, #355): their count is negative
  (`Layout::immortal`), and each retain and release looks at that first. Counting them, the cores take the
  memory from each other: the same work in each of four threads took 2634 million cycles a thread instead of
  2071 for one alone; now 2067. It costs one thread up to 5%, so only programs that can start threads do it, and
  debug builds, where it lets valgrind's `drd` find races. A debug build of 10 million small boxes takes 0.7% more
  cycles for it, the compiler as a debug build 1.1%. Release builds without threads have the same bytes as
  before.

- **Threads** (2026-12-19, #355): `startThread` of `std/WorkerRuntime.pst` is `rt_start` in `Emit`, whose part "threads"
  also has the one lock of the runtime, the wait for a constant that another thread builds, and the end of a thread.
  Free blocks go to a pool that all threads share, when a thread got many in messages and at its end. All of that is
  only in programs that can start threads (`Lay::threads`, or the switch `threads`); the others have none of
  it. Starting and joining a thread takes 31 us. In debug builds each block knows its thread (`Owner`), and
  counting it in another is `P0016`.

- **How a value goes to another thread** (2026-12-19, #355): `rt_hand_over` moves the blocks that only the value has,
  and copies the others; `rt_freeze` makes the count of all its blocks negative, once and for all. Both link the blocks
  still to do through their count words, as `rt_release` does. A block of a lambda has the kind `ToCode` for its first
  field, as the distance to the code is another for a copy. A program that uses `WorkerRuntime` counts as one that can
  start threads. Numbers in [workers-design.md](workers-design.md).

## Code generator

- **What a release build did before it had the IR** stands here too, with its measurements: the
  loops over iterators, the calls in place and the integers in registers that follow were first
  done in `Emit`. `Lower` took over the idea of each, and the code in `Emit` is gone.
- **Locals in callee-saved registers don't pay off** with the stack-based `Emit`: tried
  and dropped, +2.7–3.7% instructions, +10–13 KB. Only worth it with register operands
  throughout the expression emitter.
- **Last-use moves don't pay** (tried 2026-11-23, dropped): with borrowed arguments only
  `return x`, `let y := x` and constructor fields gain, -0.18% instructions and +0.6 KB,
  while finding last uses cost +3% instructions and 11 KB in the compiler. They would
  also run `destroy` hooks at a variable's last use instead of the end of its block,
  against SPEC §11.1.

- **Loops over iterators without blocks** (2026-12-18, #283): a release build compiles
  `next` so that its `Some(x)` and `None` are stores into the loop's slots and a jump
  (`Sink` in `Lower` now), in the loop itself if `next` has at most 80 expressions, and keeps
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
  the distance to C was loads and stores of slots, which the IR ended (below).
  The compiler itself became 3% larger and its self-build takes 3.5% more instructions
  (9143 to 9471 million) in the same time: the code that looks for these calls costs more
  than they give there, as it has few.
- **Integers computed in registers** (2026-12-18, #189): an expression of variables,
  fields, list elements, arithmetic without a division, conversions and calls of routines
  that only return such an expression (`rotr32`) is computed in registers in a release
  build: no stack, no frame, no retains, constant shift counts as immediates.
  It has no effects but the panic of an index, and computes from left to right, so the
  first panic stays the first. Seconds, release builds, before and after, and C at `-O1`
  (i5-6500, which has no SHA instructions):

  | program | before | after | C |
  |---|---|---|---|
  | SHA-256 of 50 MB | 2.96 | 1.06 | 0.27 |
  | SHA-1 of 20 MB, with making the list | 0.90 | 0.37 | |
  | 10^8 calls of two one-line functions | 0.51 | 0.27 | 0.12 |
  | 10^8 times `xs[i - 1] + xs[i + 1] - xs[i]` | 0.54 | 0.28 | 0.06 |
  | 10^8 steps of xorshift on `UInt32` | 0.87 | 0.69 | 0.19 |

  `sha256sum` takes 0.13 s with its AVX2 assembly. SHA-256 went from 32.7 to 11.7 thousand
  million instructions; C takes 3.5. The compiler's self-build takes 5% fewer (8389 to 7939
  million) and it is 0.5% larger. Of SHA-256's gain, 0.07 s is from `for ... do e`, which
  adds to its list as `add(var xs, x)` does, without a call.
- **How large a routine may be to be computed where it is called hardly matters**: 80
  expressions gave the same code for the compiler and SHA-256 as 40. 12 left `rotr32` a call:
  22.3 thousand million instructions, with the compiler no smaller.
- **A routine's place in std keeps it a call** if it may panic and the caller isn't in std:
  the panic shows the caller's line, which the call sets (`enterStd`).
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

## The IR

What it is and why is in [ir-design.md](ir-design.md) (#183). A routine goes from its tree through
`Lower`, `Passes`, `Registers` and `Machine`, led by `Backend`; debug builds leave the passes out. A
construct that `Lower` doesn't know is an error (`E0990`). Until 2026-12-19 `Emit` could also write routines
straight from the tree; commit fdbaeb03 is the last one with that (`PST_IR=off` there), and the one that the
numbers below with "off" or "from the tree" are of.

- **Finding a fault**: the environment variable `PST_IR` has switches for who works on the
  compiler, with commas between. They are no feature of `pst` and may change at any time.

  | switch | the compiler |
  |---|---|
  | `no:PASS` | leaves out a pass: `params`, `counts`, `common`, `rotates`, `selects` or `dead` |
  | `check` | checks the IR after each pass (uses after definitions, types, the values for blocks, ownership), and that each operand is still in its place when it is read. The cases run with this |
  | `few:N` | gives out only N registers of each kind: those that a call destroys, those that it keeps, and xmm ones. With 0 every value is in the frame |
  | `counts` | gives a release build the runtime of a debug build: each count is checked (`P0014`), and what is left at the end is reported. The code is that of the release build, but for calls where it would count in place |
  | `threads` | writes the program as one that can start threads (`Lay::threads`): the references to the blocks in the data aren't counted, which debug builds never do, its constants are built once for all threads, and its free blocks go through the pool |
  | `show:NAME` | writes the IR of routine `NAME` (`Main.run`, or `Matrices.times` for all its instances) after each pass to the standard error |

- **Counting wrong is the fault to fear**, as a release build doesn't notice it. Valgrind doesn't
  see small blocks either. So a program that has anything to do with it is also run with `counts`,
  compared with its debug build. `PST_IR=check,counts build/pst run tests/Run.pst` does that for the
  cases that make a release build; the ones that leak on purpose then differ.
- **Programs made at random**: `tests/RandomPrograms.pst` writes programs, builds each as a
  release build with and without passes and as a debug build, three in five with only a few registers
  (`few`), and compares their output, panics and exit status; a crash or no end counts as a difference, also if
  all do it. Two debug builds, one with `few`, must do the same in everything, traces and leak reports
  included. A debug build stops at an overflow
  (`P0002`, `P0003`) where a release build goes on, so between those the output until that point is
  compared. A third of the programs compute with small numbers only, and most of those get to their end in a
  debug build too; some of them leak on purpose. An odd seed
  also gives strings, lists, records, `ref`s, `var` parameters, destroy hooks that print and
  change a box, unions with `case`, `is` and `try`, loops over lists, text, maps, sets and iterators
  of the program's own, function values, walks over linked nodes, and placeholders, and those
  programs are compared with `counts` too. A seed that is a multiple of 3 also makes a library of C at
  random and calls it, with records by value, callbacks, reals and `...`, so it needs `cc`. The case
  `build.random` does 12. After a change, do a few thousand by hand, with some passes left out too:
  `build/pst release tests/RandomPrograms.pst -o random`, then `mkdir r; ./random build/pst 1 3000 r`,
  and with `--windows` for Wine.
- **Wrong input**: `tests/BadInput.pst` damages texts and bytes at random, gives them to what std and lib read from outside,
  each in a `calm`, and writes every panic. `build/pst release tests/BadInput.pst -o bad; ./bad 1 60000` takes some ten seconds. The case
  `build.bad-input` does 1000 for each reader. A new reader gets a line in `sources` or `byteSources` there.
- **The second way to compare with** is the compiler of commit fdbaeb03, which wrote routines straight from
  the tree. `PST=~/v0.15/pst scripts/build-commit.sh fdbaeb03 ref` builds it, with the release v0.15 as the
  seed, and `./random build/pst 1 3000 --reference ref/pst r` compares the release builds, the debug builds
  and the counts with what it makes. After a change in `Lower` that is the one that counts, as a fault there is
  in each build that this compiler makes. A program that it refuses, for a form that came later, is compared
  as without it, and the last line says how many there were: if those are all, the new form is in all programs, and
  has to be in those of some seeds only.
- **Where it ended** (2026-12-19, i5-6500, best of five, ms): the compiler from before step 1, this one,
  and C at `gcc -O1`:

  | program | before | now | C | now to C |
  |---|---|---|---|---|
  | Collatz to 2 million | 1275 | 459 | 537 | 0.9 |
  | Mandelbrot of 600 by 600 | 343 | 123 | 114 | 1.1 |
  | `fib(38)` | 392 | 259 | 233 | 1.1 |
  | sieve to 20 million | 407 | 301 | 233 | 1.3 |
  | `score` of ir-design.md | 270 | 44 | 22 | 2.0 |
  | `Option`, `case`, `is` (step 3) | 561 | 187 | 87 | 2.1 |
  | SHA-256 of 50 MB | 1015 | 723 | 276 | 2.6 |

  The compiler builds itself in 10840 million instructions and 2.5 s; the one from before step 1 takes
  11479 and 2.75 for the same source. Going through the IR costs it 44% more than `PST_IR=off`
  (7544, 1.85 s), which no longer does any of the work for speed that `Emit` did. Executables in bytes:

  | program | before | `off` | now |
  |---|---|---|---|
  | the compiler | 3,403,576 | 3,344,808 | 3,438,640 |
  | `ReflectTour` | 257,824 | 263,072 | 261,320 |
  | `TimeTour` | 128,424 | 131,144 | 125,928 |
  | `Inventory` | 10,144 | 10,160 | 9,880 |
  | `Lambdas` | 17,744 | 19,344 | 16,112 |

  Step 6 took out of `Emit` what only release builds used, 1,900 of its 10,600 lines. With that the
  compiler itself became 4% smaller. The executables of 468 programs, debug and release, for Linux and
  for Windows, were the same bytes before and after.
- **Loops that start at a multiple of 32 bytes** (2026-12-19, tried, not kept): the same loop over 8
  elements takes 99 ms or 48, depending on where it falls. With `nop`s before each loop it took 48,
  `any` over 8 elements 55 instead of 105, a loop of `zip` 22 instead of 30 and the sieve 274 instead
  of 297, but `score` 55 instead of 45, and `all` and `find` 24 and 27 instead of 17 and 19. The compiler became
  1.2% larger and no faster. #346 goes on from there.
- **Records of numbers as their fields** (#400, 2026-12-21): a `let` of a record without counted fields that is
  only read by its fields needs no block, and a small function gives it in slots of the caller (`Giving.Fields`):
  Lumen 13% faster, the compiler 0.5% fewer instructions. Two ways tried and left: the same for records with
  counted fields (each field is then let go of by itself: the compiler 2% larger), and a block-giving instance
  that only calls the one that gives fields (no copy of the routine, but one that gives a record it already has,
  as `exprSpan`, then makes a new block where it only counted).
  The same for a `var` (2026-12-21) changed nothing measurable by itself (Lumen within noise, the compiler
  +0.1% instructions, +0.1% larger), as the `var`s of Lumen are given whole to operators (`sum + x`); its use is
  with the next step. A `var` that only ever borrowed records and is returned whole is left a block: kept as its
  fields it would make one at the `return`, where it was only counted.
  Such records given to routines written in place (step 2, 2026-12-21): the parameter names the caller's
  variables if the body only reads its fields, and a record made for one (`sum + filter * s`) is made in new
  variables. Lumen's tiny scene 14.24 to 11.75 thousand million instructions (-17.5%); the compiler +0.2% of
  code for the same source (second instances that give fields, more routines written in place) and +0.4%
  instructions for building itself, most of that the new questions (`plainRecord` is kept per type for it:
  without, +1%). Writing in place only routines of up to 20 expressions for such an argument, and not 80,
  made Lumen 7% slower and the compiler no smaller. A call whose result's address nothing read after it had
  that address given no register (`Registers.reads` didn't count it), which a `var` first given a record it
  never read showed: the call took its out-address from nowhere.
  Step 4, a `case` or `if` expression in such a `let` (`let hit := case nearest(...) of Some(met): met`), each
  branch kept into the same variables: Lumen 1.6% fewer instructions, as `nearest` still makes the `Hit` it gives
  (its `var best` goes whole to `search` as a `var` argument); the compiler +0.04%.
  Then a small routine is also written in place for a record made as its argument (`dot(a - b, n)`,
  `hasApart`): Lumen tiny 3.8% and room 6.4% fewer instructions, the compiler building itself +0.33%
  instructions and +15 KB (0.4%) code, as its own small routines given a made `Span` or so are written
  in place too.
  Then (2026-12-21) such records go to routines that aren't written in place, in the order of what they
  saved in Lumen, counted with `valgrind --tool=callgrind` on a `--profile` build (80x60, 4 samples:
  298 thousand blocks made, 82 of them in `nearest` and 28 in `search`): a `var` given whole as a `var`
  argument gets the address of the caller's fields, to an instance of its own (`Inst.taking`): Lumen
  tiny -4.5% instructions; a value parameter that is only read gets a block in the caller's frame
  with the count of a block in the data (`onStack`), no second instance: -4.4%; records of such records
  (`Ray`, `Bounce`) kept as all their numbers, a changed parameter given its numbers by address, and the
  item of an `Option` that a `case` statement puts in such variables: -3.9%, 188 to 109 thousand blocks.
  `FieldsGivenMax` 8 to 12: with 8 `Bounce` (9 numbers) is a block, and Lumen tiny takes 2.9% more
  instructions than with 12; 16 is the same as 12, and the compiler the same with any of the three.
  Two faults met on the way: a loop over pairs of which one is such a record named the pair's numbers
  one by one, not its fields (`for i, a in xs.indexed()` crashed); and `onlyFields` that refused a
  counted field read whole kept iterators of lists from being kept as their fields (the compiler +2%
  instructions, +1.8% code) until it only refused a record of numbers in a record of numbers.
  What is left in Lumen: `normalAt` gives a block (its `outward` goes into a conditional in `bounce`, so
  its body can't take it by fields), `point` (into `Ray(origin: point)` in `bounce`, a record made of it
  that may become a block), and in `nearest` the copies of its arguments while `ray.inverse()` is
  computed after them.
  Which `new` is left shows best with `PST_IR=show:Unit.routine` and counting `:= new ` in the first listing,
  against the compiler before; a fault in what is kept shows as "a variable without a value on every path"
  when a branch that leaves (`return` in a `case` arm) goes through `effect` instead of `value`.
  Then (2026-12-21, after a profile with `callgrind` on a `--profile` build, 80x60, 4 samples: 109
  thousand blocks made, 49 in `normalAt`, 23 in `light`, 20 in `bounce`, and 38 thousand lists in
  `Cameras.ray`), three steps, in the order of what they gave:
  - A record of numbers that is made may go on whole once, on each path and not in a loop, into a
    record that is made (`Ray(origin: point, ...)`) or as a branch of a conditional (`gathers`):
    put in the variables of that if it is kept so too, else gathered into a block there, once, as
    it would have been one where it was made. The conditional of a `let` may have branches that
    only name a record if another makes one (`let facing := if entering then outward else
    -outward`, `madePartly`). A parameter that goes on so gets the address of the caller's
    numbers (`byAddress`), as a block in the caller's frame can't go into a record. Lumen tiny
    -10.3%, room -11.3% instructions, blocks 109 to 11 thousand; the compiler the same speed for
    the same source and 7 KB (0.19%) larger.
  - The item that `x is Some(y)` takes apart in the condition of an `if` or `while` comes as its
    fields if what runs while `y` is there only reads those (`boundApart`), a `return Some(y)`
    counts as giving it back as the item's fields, and `try f()` puts the item in the variables of
    the `let` or `var` (`triedCall`). This was Synth's: each `Frame` from stage to stage was a
    block, 5.9 million in a short score, now 5 thousand; Synth -5.1% instructions, Lumen and the
    compiler the same.
  - A call of a function whose body only gives a calm expression (`ray.inverse()`, a record of
    numbers of its parameter's fields) changes nothing, so the arguments before it are borrowed
    and not copied (`calmBody`), but for what is in a box, whose borrowing a call ends in the IR
    (the checks of the IR found that in a debug build, where the call stays one): Lumen -0.4%
    (`nearest` no longer copies `self` and `solids` before `ray.inverse()`); the compiler the same
    in size and speed for the same source.

  | | before | gathers | `is Some` | calm calls | C, `gcc -O1` |
  |---|---|---|---|---|---|
  | Lumen tiny, million instructions | 9,770 | 8,765 | 8,765 | 8,731 | 8,359 |
  | Lumen room 160x120 8 samples, million | 7,181 | 6,370 | 6,370 | 6,354 | 7,081 |
  | Synth, the minute, million | 17,679 | 17,679 | 16,778 | 16,778 | |
  | the compiler building itself, million | 10,817 | 10,869 | 10,890 | 10,902 | |
  | the compiler, bytes | 3,849,912 | 3,866,304 | 3,873,368 | 3,876,952 | |

  Left in Lumen: `Cameras.ray`, two lists a ray (`[...]` given to `times`, and what `times` gives,
  which `toVec3` only reads), about 4% of the instructions with their making and freeing, and
  `times` itself, whose loops check three bounds a turn that a `for` from 0 to `Cols - 1` over an
  `Array[T, Cols]` can't break; `Random`'s `wrappedProduct` and `wrappedSum`, 5.6% (C's generator
  1.6%). `rt_release` in the compiler is 14% of its time, nearly all in waiting for memory (the
  counts of fields and the free lists), so a shorter path for blocks without references would
  gain little there.
  Then (2026-12-21) `Cameras.ray`, in four steps, each its own commit (cases build.array-bounds and
  build.lists-in-frame):
  - The index of an `Array` is checked against the length of its type, a constant, so a constant
    index needs no check, and not at all where the variable of a `for` loop from one constant to
    another keeps it inside (`highest`): `times` loses its three checks a turn. Lumen tiny -2.4%.
  - A list literal of numbers, up to `FramedMax` (32) elements, in a `let` whose block only reads
    its elements and its length, also by giving it to parameters that only do that
    (`readsElements`, `onlyElements`), or given straight to such a parameter, is a block in the
    frame with the count of a block in the data, as a record is for `onStack`: never counted or
    freed. Lumen tiny -1.9%.
  - A function whose last statement returns a `var` of the type of its result, an `Array` of
    numbers made by a list literal or `filled`, which the rest only reads and changes the elements
    of, gets a block in the caller's frame for it where the caller only reads what it gives
    (`Giving.Into`, `intoVariable`): its header is the caller's, the function writes the elements
    there and changes them in place, without `unique`, and a `return` of something else copies
    that into the block. Lumen tiny -2.1%.
  - A `for` loop from a constant to `xs.length() - 1`, or back, keeps its variable inside `xs` while
    the variable `xs` has the same value in the IR, that is, the loop doesn't change it
    (`inLength`): the compiler building the same source 0.25% fewer instructions and 0.23% smaller.
  The three steps before the last cost the compiler nothing for the same source (within 0.1%); what
  they add to its source makes it 0.5% larger. A `Map` whose values are a record of a new type costs
  the compiler about 4 KB of instances: `highest` keeps only the highest number, as a record of the
  lowest and the highest did that. The checks of the IR take a block in the frame (`Op.Slot`) for a
  borrowed one, as one in the data: a routine written in place copies its list argument where an
  index is computed after it, which the random programs found.
- **Step 1, routines with only numbers** (2026-12-19, i5-6500, best of five, ms), without and with
  the IR, and C at `gcc -O1`:

  | program | before | IR | C |
  |---|---|---|---|
  | Collatz to 2 million | 1320 | 480 | 557 |
  | Mandelbrot of 600 by 600 | 354 | 129 | 119 |
  | `fib(38)` | 407 | 269 | 243 |
  | sieve to 20 million (a list, so not yet) | 440 | 435 | 261 |

  The compiler has 50 such routines of some 2,800. With them through the IR it builds itself in
  9158 million instructions instead of 9260 (1.1% fewer, 2.29 s both). In that build, all of the
  new code takes 0.3%, most of it finding out that a routine isn't covered. The new units make
  the compiler 10% larger (2.78 to 3.07 MB).
- **Step 2, strings, lists, records, `ref` and `var`** (2026-12-19, i5-6500, best of five, ms): the
  compiler as it was before step 1, this one without and with the IR, and C at `gcc -O1`:

  | program | before | IR off | IR | C |
  |---|---|---|---|---|
  | sieve to 20 million | 450 | 447 | 323 | 261 |
  | `score` of ir-design.md | 279 | 163 | 51 | 23 |
  | SHA-256 of 50 MB | 1058 | 1042 | 798 | 284 |
  | Collatz to 2 million | 1320 | 1319 | 480 | 556 |
  | Mandelbrot of 600 by 600 | 354 | 353 | 129 | 118 |
  | `fib(38)` | 407 | 407 | 266 | 243 |

  With the IR off, `score` gains because `=` on strings compares the lengths first (#86).
  1,365 of the 3,211 routines of the compiler go through the IR (43%). The same work, its own build
  without the IR, takes it 8% fewer instructions than a compiler that `PST_IR=off` built (9671
  million to 10514). Sending the routines through the IR costs 9.9% more, so the build as a whole
  takes 10610 million, 0.9% more. An executable gets smaller: the compiler from 3.243 to
  3.228 MB, `TimeTour` by 2.3%, `ReflectTour` by 0.8%.
- **Step 3, unions, `case`, `is`, `try`, loops over lists and text, placeholders** (2026-12-19,
  i5-6500, best of three, ms), the compiler before step 1, after step 2, and now, and C at
  `gcc -O1`. The first is a program of `Option`s, `case` and `is`: a search that may find nothing, one
  `try` in another, a list of linked nodes, and a stack machine whose instructions are a union.
  The others are rows of the tables above, 10 million times:

  | program | before | step 2 | IR | C |
  |---|---|---|---|---|
  | `Option`, `case`, `is` | 590 | 585 | 205 | 91 |
  | `for e in states[i and 1023].edges`, one element | 63 | 68 | 23 | |
  | `for e in eight`, 8 elements | 201 | 203 | 58 | |
  | `s.memory[i].area is Some(_)` | 24 | 21 | 10 | |
  | `... is Some(a) and a.address = i` | 59 | 54 | 17 | |
  | `peek(s, i) is Some(_)` | 38 | 37 | 15 | |
  | a loop over a list of strings | 27 | 27 | 8 | |
  | `m.getOr(k, default: 0)`, 64 entries | 96 | 81 | 70 | |
  | `m[k] := i` | 160 | 141 | 115 | |
  | filling a new map with 64 | 425 | 420 | 315 | |

  `any` with a lambda and a loop over an iterator are as they were, and the six programs of steps 1
  and 2 take the same cycles as after step 2.
  2,701 of the 3,108 routines of the compiler go through the IR (87%). Its own build without the IR
  takes it 22% fewer instructions than a compiler that `PST_IR=off` built (8454 million to 10857).
  Sending the routines through the IR costs 32% more on top, so the build as a whole takes 11124
  million; the compiler from before step 1 takes 11153 for the same source, and as long (2.7 s).
  `ReflectTour` is 2.5% smaller with the IR, `TimeTour` 1.6%, `Inventory` 1.3% larger, and the compiler
  as large as without (3.33 MB).
- **Step 4, maps, sets, iterators, lambdas and function values** (2026-12-19, i5-6500): instructions and
  ns per iteration, the loop (7.2, 0.6) included, for the rows of the tables of #283, #156 and #289 above,
  as compiled before step 1, after step 3, and now. Times vary by some 10%, and more where a short
  loop falls differently on the cache lines:

  | body | before | step 3 | now |
  |---|---|---|---|
  | index loop over integers; over strings | 14, 2.0; 23, 2.5 | 8, 0.9; 9, 1.0 | 8, 0.9; 9, 0.7 |
  | `iter(xs)` over integers; over strings | 10, 1.8; 15, 2.7 | 10, 1.9; 15, 2.7 | 5, 0.6; 6, 0.7 |
  | `indexed()` over integers; over strings | 30, 3.6; 52, 6.5 | the same | 15, 1.6; 16, 1.7 |
  | `zip` of integers; of strings | 52, 6.0; 95, 10 | the same | 27, 2.2; 30, 2.9 |
  | `for k, v in m`, `Integer` keys; `String` keys | 55, 5.1; 73, 7.4 | the same | 23, 2.3; 24, 2.4 |
  | `chars()` | 53, 5.6 | the same | 32, 4.5 |
  | a program's own iterator; `try for` over one | 20, 3.5; 21, 3.7 | the same | 9, 1.5; 10, 1.7 |
  | `any`, one element, and with a captured variable | 64, 6.8; 64, 6.2 | the same | 24, 2.7 |
  | `all` | 72, 7.0 | the same | 25, 2.2 |
  | `find(...) is Some(e)` | 84, 11 | the same | 23, 1.8 |
  | `count` with a lambda | 65, 6.8 | 219, 25 | 21, 2.7 |
  | `any` over 8 elements | 139, 17 | the same | 68, 6.2 |
  | a call of a function value | 36, 4.1 | the same | 14, 2.1 |
  | `for e in states[i and 1023].edges`, one element | 49, 6.1 | 20, 1.8 | 20, 1.8 |
  | `for e in eight`, 8 elements | 125, 20 | 64, 4.8 | 64, 4.8 |
  | `length(xss[i and 1])` | 16, 1.8 | 12, 1.0 | 12, 0.8 |
  | `states[j].edges[k].target` for all `k` | 40, 4.4 | 22, 1.5 | 22, 2.2 |
  | `s.memory[i].area is Some(_)` | 22, 2.1 | 14, 0.9 | 14, 1.2 |
  | `... is Some(a) and a.address = i` | 42, 5.1 | 16, 1.7 | 16, 1.3 |
  | `peek(s, i) is Some(_)` | 31, 3.5 | 15, 1.6 | 15, 1.5 |
  | `m.getOr(k, 0)` | 86, 8.9 | 72, 7.8 | 72, 5.9 |
  | `m[k] := i` | 141, 15 | 125, 12 | 119, 10 |
  | `m[k] := m.getOr(k, 0) + 1` | 136, 13 | 130, 12 | 103, 8.4 |
  | `m[k] := m[k] + 1` | 103, 9.8 | 106, 8.7 | 57, 5.1 |
  | the one with `getOr`, filling a new map with 64 | 384, 43 | 307, 31 | 300, 29 |
  | the same, 1024 `String` keys, there | 130, 19 | 101, 15 | 101, 14 |
  | a walk over linked nodes | 43, 7.4 | 19, 4.8 | 13, 4.9 |

  None takes more instructions than before step 1. The program of `Option`s of step 3 takes 188 ms (205); the six
  programs of steps 1 and 2 are as they were.
  2,907 of the 2,964 routines of the compiler go through the IR (98%); the others are `halt`, `weak` and
  C. Its own build takes 11034 million instructions and 2.5 s, where the compiler from before step 1
  takes 11649 and 2.8 for the same source: 5% fewer. Sending the routines through the IR costs
  32% on top of the build without (8331), as after step 3. `TimeTour` is 0.5% smaller with the
  IR, `ReflectTour` 3.1%, `Lambdas` 4.4%, `Inventory` 1.3% larger, and the compiler 1.2% (3.51 MB).
- **Step 5, C, `unsafe`, `defer` and what stands outside routines** (2026-12-19, i5-6500, best of three,
  ms and millions of instructions), as compiled before step 1, after step 4, and now:

  | program | before | step 4 | now |
  |---|---|---|---|
  | `n + labs(n - i)`, 100 million times | 384, 2900 | 384, 2900 | 181, 1400 |
  | `floor` and `fmod` of `Real`s, 30 million | 1013, 4737 | 1013, 4737 | 570, 3326 |
  | `div`, which gives a record by value, 100 million | 2577, 22700 | 2769, 22700 | 1852, 14300 |
  | `qsort` of a million integers with a lambda, 3 times | 918, 4288 | 900, 4288 | 806, 3600 |
  | `n + Integer(deref(p + i)) xor turn`, 200 million | 683, 3894 | 684, 3894 | 188, 2049 |
  | a routine with `defer` and two `return`s, 100 million | 460, 4667 | 365, 4067 | 278, 3167 |

  The rows of step 4 and the six programs take what they took. `PST_IR=uncovered` names no routine
  of std, lib, the compiler, the tests and the tools, for either target. The compiler's own build
  takes 11277 million instructions and 2.6 s, against 11335 and 2.6 with the compiler of step 4 and
  11954 and 2.9 with the one before step 1, for the same source; sending everything through the IR
  costs 35% on top of the build without (8339). Against `PST_IR=off`, `TimeTour` is 1.8% smaller,
  `Inventory` 2.6%, `Lambdas` 9.2%, `ReflectTour` 1.7% larger, and the compiler 1.2% (3.58 MB).
- **What the random programs found with debug builds** (#347): a map's entry written back into a box that
  the call had freed (#361), and a false `P0002` of the old way (#360). Once some programs leaked,
  they showed that a `for` expression without items made no list block through the IR, so the leak report
  had fewer blocks; with checked counts it makes one.
- **What the random programs found in step 5**, all of it older than the step: a `var` argument of type `Real`
  went to C in an xmm register (#341), reading an element of an array in a C record copied the record and
  let go of it once too often (#342), and the index of one `var` argument read the place that another
  had been moved out of (#345). The last was the same with and without the IR, so nothing differed;
  only a run under Wine showed it, by chance. A program that crashes now counts as a difference, also if it
  does both ways. The cases themselves found #343 and #344, once the statements outside routines
  went through the IR too.
- **What was cheap to take out of that cost**: with the first version of step 4 it was 54%, then 39%.
  Whether a routine can be written in place asked `uncovered` about it at each call (now once for each
  instance), and `hasHook` went through everything that is reachable from a type for each new
  type (6%). A type's key is asked for so often that the list for its arguments counted (1%).
  What is left is spread out: 22.6% of the instructions are the lowering, 10% `uncovered`, 7.7% the passes,
  7.0% `Registers`, 4.6% `Machine`.
- **What the random programs found in step 4**: `movable` moved a `ref` out of its place that another
  `var` argument went through, in debug builds too (#340); a key borrowed from what the same statement
  changes; and several orders in which `Emit` let go of an item, its fields and the iterator in a
  release build, other than a debug build does. The debug build is the one that counts as right.
- **What the random programs found in step 3**: a routine written in place let go of the arguments of
  the call around it after each assignment of its own (`release(0)`). 3,000 programs without a routine
  that changes the box its argument is from didn't show it; so a new way to borrow something needs a
  routine in the programs that takes it away.
  The tests of `lib` showed another, from step 2: an argument was borrowed from a box while a default
  value after it was still to be computed by a call. The programs now have that as well.
- **Rotations** (#346, 2026-12-20, i5-6500, release builds, best of three, ms): two shifts and an `or` that turn
  the bits of a number round become one instruction (the pass `Rotates`).

  | program | without | with | C |
  |---|---|---|---|
  | SHA-256 of 50 MB | 707 | 589 | 276 |
  | its instructions, in millions | 8,495 | 6,695 | 3,667 |
  | 10^8 steps with two rotations by a variable and two by a constant | 515 | 215 | |

  `Hashes` computes in `Integer`, where the bits above the lowest 32 count, so its `rotr32` now takes
  the `UInt32` of its word first: without the pass that takes 787. If a rotation goes by a variable that
  the pass can't tell to be from 0 to the width, a comparison and a conditional move stay, as the
  language gives 0 there. What is left in SHA-256: a value has one place for its whole life, so
  some are in the frame all through the rounds, and nine are moved at the end of each. The compiler's build of
  itself takes 0.5% more instructions, with the pass.
- **Very large routines** take no more than from the tree: one of 19,000 lines, 73,000 instructions in
  the IR, takes 0.64 s against 0.61 s, 75,000 lines 3.05 against 2.94, and the code is 32%
  smaller. So there is no limit above which values go to the frame, as the design had:
  `Registers` needs no sets of live values, because the blocks of a loop stand together and a
  value from outside that is used in it is needed until its end.

- **Debug builds through the IR** (#347, 2026-12-19), against `PST_IR=off`, which writes them from the tree:

  | | from the tree | through the IR |
  |---|---|---|
  | `pst build` of the compiler | 8161 million instructions, 2.25 s | 9449, 2.6 s |
  | of `ReflectTour`; of `Hello` | 154 ms; 52 ms | 170 ms; 53 ms |
  | Mandelbrot, sieve, `fib`, Collatz | 375, 543, 416, 1679 ms | 137, 398, 277, 992 ms |
  | SHA-256; `score` | 3673; 231 ms | 2297; 64 ms |
  | the compiler as a debug build, building itself | 24371, 9.5 s | 19282, 7.7 s |
  | the compiler as a debug build | 4,008,776 bytes | 4,086,296 bytes |
  | `ReflectTour`; `Hello` | 338,536; 6,560 bytes | 310,040; 6,616 bytes |

  Of the build, 22% is the lowering, 5.7% giving out registers and 5.9% the machine code, so a simpler way to
  give out registers could save little, and the one there is is what makes the programs faster. Looking
  each routine through for what `Lower` doesn't know took 11% and is left out. The table of places
  (`.sites`, `.places`) grew, as `rt_drop` and `rt_keep` have places now; each place's text was in the program
  twice, and no longer is, which the sizes on the right have and those on the left don't.
- **The old way out of `Emit`** (#347, 2026-12-19): writing routines straight from the tree, and the walk
  that looked each one through for what `Lower` doesn't know, were 5,700 of the compiler's 50,900 lines.
  Without them the compiler is 11% smaller (3,669,960 bytes to 3,265,752) and makes a release build of itself in
  10403 million instructions instead of 11567; a debug build takes as long as before. The executables of 481
  programs, debug and release, for Linux and for Windows, were the same bytes before and after.

- **`self: T` or `var self: T` instead of `self: ref T`** costs a release build nothing that matters
  (#334, 2026-12-19). All 1093 routines of the compiler that didn't need the `ref` were changed. Its build
  of itself went from 11,353 to 11,366 million instructions, in the same time (2.55 and 2.54 s), and the
  compiler became 5.6% larger: a call of `self: T` is the same, and one of `var self: T` on a `ref` takes
  the block out of the box and puts it back.

## Tooling

- **Unchecked binaries have no symbols** unless built with `--profile` (SPEC §15); checked
  builds always name their routines (95 KB for the compiler). Local labels (thunks,
  drops, lookups) have none, so their time counts towards the routine before them, and
  under `--profile` a runtime routine appears twice in a stack where it calls C (its own
  frame and that of the C call).
- **Symbol names need quoting in gdb**: they carry a `#N` suffix and generic instances
  have spaces (`System.slotOf[String, Integer]#553`), so `break make` finds nothing and
  `break 'Main.make#0'` works. perf and objdump show them fine.
