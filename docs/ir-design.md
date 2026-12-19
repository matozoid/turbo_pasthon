# The IR for release builds (#183): design

2026-12-19. To be built as designed here; #183 in docs/issues.md says how far it is. "Measured" means on this machine (i5-6500,
other work running, so about 5% noise). The rest is estimate or plan.

## What the measurements say

I wrote by hand the machine code that this design would give, and ran it against today's release
build and C. Best of at least 4 runs, in ms. That code isn't
kept here.

| program | now | registers only | and the passes named | C, `gcc -O1` |
|---|---|---|---|---|
| Collatz to 2 million | 1380 | 932 | 416, conditional move | 583 |
| Mandelbrot 600 by 600 | 365 | 128 | 116, common subexpressions and constants out of the loop | 127 |
| sieve to 20 million | 474 | 312 | 313, count and length checked once | 292 |
| `fib(38)` | 414 | 226 | 213, registers saved only on the path with calls | 249 |
| `score`: a list of strings and one of integers | 253 | 207 | 148, 139, 46 (point 4) | 30 |

"Registers only" also has constants as operands.

What follows from them:

1. **Registers are most of the gain with numbers.** The classic passes add 0 to 10%. So the
   first version has few, and a simple allocator: `fib` with its values in the frame
   in place of callee-saved registers takes 299, against 226 with them and 414 now.
2. **Collatz is about a branch that can't be predicted**, not about registers. Computing both sides
   and choosing with `cmov` takes it from 932 to 416. `gcc -O1` doesn't do that.
3. **The bounds check in the sieve costs nothing measurable** (314 without it in the inner loop).
   Removing checks that can't fail can wait.
4. **With strings, registers alone give 18%.** In `score`, counting in place rather than by calling
   `rt_release` gives 148, not counting 139, and comparing lengths before calling `memcmp` 46.
5. **The compiler itself is of that second kind.** In its own build (2.5 s, 218 MB) `rt_release`
   takes 17% of the time, half of it in the one `dec` at its start. Of the 2,054 routines in
   `compiler/`, about 16 have only numbers in their signature and body. So the first step
   proves the machinery, and programs notice the next one.

## 1. The IR

**Form.** A routine is a list of blocks; a block has parameters, instructions, and one end (`jump`,
`if`, `return`, `panic`). Every value is defined once (SSA), with block parameters in place of phi
functions. Constants, copies, dead code, common subexpressions and live ranges are then each a short
pass, and building it is simple, as the language has no `goto`.

**In memory** the IR is a few parallel lists of `Int32` and `Byte` per routine (operation, type,
operands, line), not a record per instruction, which would be a counted block each.

**Types** are those of the machine, not of Pasthon:

| type | is |
|---|---|
| `int` | 64 bits; a narrower type is kept widened, as now, by `narrow` after arithmetic |
| `real`, `single` | in an SSE register |
| `obj` | a pointer to a counted block, or 0; either **owned** or **borrowed** |
| `addr` | an address that isn't counted: `Ptr`, `Pointer`, a place, a slot |

Generic instances are lowered one by one, as now, so the IR has no type parameters.

**Ownership is in the IR.** `y := copy x` is a retain, and gives a new owned value; `drop y` is a
release. Storing, returning or passing on an owned value consumes it. A value loaded from a block
is borrowed from it. So a retain and release that cancel are a `copy` that is only read and then
dropped while `x` is still owned: `y` becomes `x`. And a checker can prove for each path that every
owned value is consumed exactly once, which finds leaks and double releases when compiling.

**Instructions**, about 60:

- constants, addresses of data and code; `add sub mul and or xor shl shr sar neg not mulhi narrow`,
  `div mod`, `compare`, `select`; the same for reals, and conversions
- `load` and `store` with width and sign, of a field, element, length, count, slot, global or C
  memory (the kind matters for which loads may be reused)
- `copy`, `drop`, `unique`, `new`; `renew`, which is `unique` for the block that is stored at a
  place, so that a block within a block changes without being taken out; `append`, `add` on a list:
  an owned list and a value in, the owned list out, with the case that there is room in place
- `check cond, panic`: goes on, or jumps to a panic with a fixed text
- `call` of a routine, a function value, a runtime routine or a C function

**What Pasthon has, and what it becomes:**

| in Pasthon | in the IR |
|---|---|
| integers | release builds wrap (SPEC §15.2), so `add` and `narrow`; no `P0002`, no `P0003` of `inc`, no `P0010`, no `P0014` |
| panics that stay | `P0001`, `P0003` of `Color(i)`, `P0004` to `P0009`, `P0012`, `P0020`: a `check`. `P0013` is the guard page, as now |
| the place of a panic | part of the `check`, as text in data. A panic releases nothing, so there is no unwinding |
| "called from" for std | the global `caller`, set and put back around the call, as `enterStd` does |
| records, unions | blocks, laid out as now. Testing a variant is a load and a compare; making one is `new` and stores |
| a change of a value | `unique`, which consumes the owned block and gives one that isn't shared, then `store` |
| strings, lists, maps | `obj`. Lengths, elements and the fast path of `add` are loads and stores; the rest is calls |
| `ref` | an `obj` whose value is read and written by `load` and `store` in "box" memory, which any call may change |
| `destroy` | runs in the last `drop`, in `rt_release`. Passes never move a `drop` that may be the last one, so hooks run at the end of the block (§11.1) |
| `var` parameters | an address. The caller stores the value in a slot, calls, and loads it. The callee loads at its start and stores at its ends; `var` places never overlap (`E0523`), and one that can be reached otherwise is passed as a copy already |
| closures | a block with the code's distance and the captures, called with the block in r10, as now |
| `try`, `break`, `return`, leaving branches | lowering writes a `drop` for each owned value still there, and jumps |
| `defer` | its statements lowered again at each way out, as now |
| iterators in loops, calls in place | part 2 |
| C calls | one `call` with the C types; the back end places the arguments for System V or Windows |
| `unsafe` memory | loads and stores of kind "C", never reused over such a store or a call |

**Values give alias information for free.** A block that is shared is never changed, and `unique`
gives a new SSA value. So a load from `xs` stays valid until `xs` itself goes through `unique`,
whatever else is written. Only boxes, places by address and C memory need care.

**Order.** The first panic stays the first, and what a program wrote before it stays written: a
`check` never moves over a call or another `check`.

### Collatz

```
collatz(n: int): int
b0:               if n < 1 then b5(0) else b1(1, 0)
b1(i, best):      if i = 1 then b3(0) else b2(i, 0)
b2(x, steps):     sign  := shr x, 63
                  up    := add x, sign
                  even  := sar up, 1              { x div 2, toward zero }
                  three := mul x, 3
                  odd   := add three, 1
                  low   := and x, 1
                  x2    := select low = 0, even, odd
                  next  := add steps, 1
                  if x2 <> 1 then b2(x2, next) else b3(next)
b3(s):            best2 := select s > best, s, best
                  if i = n then b5(best2) else b4
b4:               i2 := add i, 1
                  jump b1(i2, best2)
b5(r):            return r
```

`select` becomes `cmov`, `three` and `odd` one `lea`. By hand: 416 ms.

### A list and a string

```pascal
function score(names: List[String], xs: List[Integer], name: String): Integer
    var total := 0
    for i := 0 to names.length() - 1 do
        if names[i] = name then
            total := total + xs[i] * 3
        else
            total := total + xs[i]
    return total
```

The loop as lowered; `names`, `xs` and `name` are borrowed from the caller:

```
b1(i, total):     n   := load.length names
                  check i <u n, P0001 "L.pst:9:12"
                  s   := load.element.obj names, i      { borrowed from names }
                  s1  := copy s
                  m1  := copy name
                  c   := call rt_str_cmp(s1, m1)        { borrows both }
                  drop m1
                  drop s1
                  if c = 0 then b2 else b3
b2:               k   := load.length xs
                  check i <u k, P0001 "L.pst:10:30"
                  ...
```

After the passes, with the later one that takes lengths out of loops. `s1` and `m1` are only read
while `names` and `name` hold them, so both pairs go, and `=` tests the lengths first:

```
b0:               n := load.length names                { can't change: out of the loop }
                  k := load.length xs
                  ...
b1(i, total):     check i <u n, P0001 "L.pst:9:12"
                  s  := load.element.obj names, i
                  l1 := load.length s
                  if l1 = l2 then b2 else b3            { l2 := load.length name, in b0 }
b2:               c  := call rt_str_cmp(s, name)
                  if c = 0 then b4 else b3
```

By hand, with the lengths of the lists still read in the loop: 46 ms against 253 now.

## 2. From the checked tree to the IR

A new unit `Lower` walks the checked tree as `Emit` does. What both ask (types in an instance, the
routine that a call reaches, the layout of a record: about 1,500 lines of `Emit`) moves to a unit
`Layout`, so that they can't come to differ.

| now in `Emit` | becomes |
|---|---|
| `toReg`, `loadDirect`, `direct`, `lateArg`, `pathLoad`, `callToReg` | nothing: every value is in a register |
| `divideByShift`, `divideByConstant`, compare and jump, element addressing | choice of instructions in the back end |
| `borrow`, `borrowable`, `steadyPath`, `isElementPath`, `moves` | the pass on `copy` and `drop`; but that a read or an argument is only borrowed is decided in lowering (below) |
| `unique`'s inline test | the instruction; a pass drops it where the block is known to be unshared |
| `Into`: where an `Option` goes that is taken apart | stays, in lowering, and gets simpler: the labels become blocks, and the slots their parameters |
| `forIterator`, `wholeInPlace`, `inPlace`, lambdas where they are called, an iterator as its fields | stay decisions of lowering, with the same limits of 80 and 20 expressions; fields become plain values |
| `updated`, `updateEntry` (#289), `appended` | stay in lowering |
| `movable`, `keepsApart`, copies for `var` places | stay in lowering |

Calls in place stay in lowering because the tree still says what is a lambda, an `Option` or an
iterator. An inliner on the IR would have to take records and unions apart again, so none is planned.

**A union taken apart.** A routine that gives an `Option` or a `Result` and is taken apart by its
caller has three ends in lowering: one each for `Some`, `None` and `Err`, the first and last with a
value. Each `return` in it goes to one of them, so there is no `Option`. It is written in place up to
20 expressions, and up to 80 within another one that is; a larger one is an instance of its own,
which puts the item in a slot of the caller. `case` and `is` on a variable, field or element that
the arms can't change borrow it and what they name; on any other they own it, and what is named is
taken out of it. The last arm of a `case` has no test, as one of them must match.

**Iterators and lambdas.** An iterator is kept as its fields, each a variable, if `next` is written in
the loop and it and what it calls only use the fields; so is an item of which the loop only uses the
fields. Otherwise `next` gets the iterator in a slot and puts the item, or its fields, in slots of the
loop. A loop over the iterator of a list is the loop over its elements, which are borrowed. A lambda
is written where it is called if it is an argument of a routine of at most 80 expressions that only
calls it, once or with a body that small too, and no other argument changes a variable that it
captures. Its names then mean what they do where the lambda stands, so a captured variable is the
caller's own value. Any other function value is a block, called through r10 and r11 as the old
emitter does.

**A walk over linked nodes.** `while at is Some(node)` borrows the node from `at` until the body's one
`at := node.next`, where `node` takes over the reference that `at` lets go of.

**What is borrowed.** A field, an element or a length is read through borrowed values, without a
`copy`. An argument is borrowed from its place, if what comes after it in the call changes nothing,
no `var` argument is in the same variable, and the routine can't reach a box on the way to it. In
each other case lowering takes a `copy`, as it has the tree to see that by; the pass then removes
those that turn out to be only read. What is borrowed from a box lasts until the next thing that may
change a box: a call, a store in one, or a `drop` that may run a destroy hook.

**A changed place.** The variable goes through `unique`, and each block on the way through `renew`,
anew for every statement that changes it. So a value read before has another operand than one read
after, and no pass can take one for the other. A `var` parameter is a variable that is loaded from
its address at the start and stored there at each end. A `var` argument that is a variable gets a slot
for the call; another place is moved to a slot, or copied if the routine could see it gone.

**What is put off.** A `defer` stands among the variables of its block as one without a value. Where
they go, last to first, its statements are lowered again, with the names as they were where it
stands. On a panic and at `halt` nothing goes, so they don't run.

**C.** A variable whose address the routine takes with `addr` is in a slot all the time, and read and
written there. What C has is at an address: the fields of a record and the elements of an array are
inside each other there, without blocks on the way. Reading a record or an array from it makes a
block; a field or an element of one is read in place. A call names for each argument its register
or word on the stack, by the rules of the target, so the back end only moves values; a record that C
takes in registers goes in word by word. A routine or a lambda becomes an address for C through the
thunk that `Emit` writes for it. The string of `toCString` is a variable of the block around it.

**Outside routines.** The statements of a program, and those of each test block, are a procedure that
the start of the program calls.

Conditions, `and`, `or` and `is` are lowered to jumps. A `while` is lowered as a test before the loop
and one at its end, if the condition has at most 20 expressions, else once at the top.

## 3. Passes

**In the first version**, each one walk over the routine:

| pass | gives | measured or expected |
|---|---|---|
| constants, copies, simple algebra, while lowering | operands as constants, `mod 2 = 0` as a bit test | part of "registers only" |
| common subexpressions, also of loads, down the dominator tree | Mandelbrot's squares, lengths | Mandelbrot 128 to 116, with the constants below |
| `select` for short branches without loads, calls or checks, at most 3 instructions a side | unpredictable branches | Collatz 932 to 416; can lose on a branch that predicts well |
| `copy`/`drop` pairs | no counting where a value is only read | `score` 148 to 139 |
| dead code | what the others leave | not measured |

Counting in place (`dec`, and a call only at 0) is the back end's work, and took `score` from 207 to
148.

**Later**, each only if it pays for its time:

- Constants and loads of lengths out of loops: part of Mandelbrot's 10%, nothing in the sieve. Live
  ranges get longer.
- `unique` once before a loop: nothing measurable in the sieve, and it may copy a list that then
  isn't changed.
- Registers saved only on paths with calls: `fib` 226 to 213.
- Reals passed in SSE registers, once the old emitter calls none of these routines. Not measured.
- Checks that can't fail: nothing in the sieve, and the most code of all.

Release builds have no overflow checks to remove. Reals are computed in the order written, without
fused or regrouped operations: both builds give the same bits.

## 4. Registers

**Linear scan over live ranges.** Graph colouring gives slightly better code for much more compile
time, and the measurements say that the last bit of quality is worth little. In the first version a
value has one place for its whole life: a register, or a slot in the frame, which x86 instructions
can mostly use directly. If no register is free, the value with the fewest uses, weighted by loop
depth, goes to the frame. Splitting a range comes later, if SHA-256 asks for it: it is the test of
register pressure, and I haven't measured it by hand.

| registers | use |
|---|---|
| rax, rcx, rdx, rsi, rdi, r8, r9, r10 | values that live over no call |
| rbx, r12, r13, r14, r15 | values that live over calls; saved at the start if used |
| r11, xmm15 | kept free, for moves and slots |
| xmm0 to xmm14 | reals; one that lives over a call is in the frame |
| rbp, rsp | the frame, as SPEC §15 promises profilers |

- **Fixed registers.** `div` (rax, rdx), shifts by a variable (rcx), arguments and results reserve
  their register at their place; a live range that crosses it gets another. Values that end up in
  one have it as a hint, so most moves vanish.
- **Slow paths don't cost registers.** The call of `rt_release` at count 0, `rt_unique` of a shared
  block and `rt_list_resize` of a full list are written after the routine, and save there the
  registers that are live. For the fast path they are no call. `rt_release` keeps the general
  registers already, but not the SSE ones, so those that live are saved too.
- **Moves between blocks** are done as one parallel move, with r11 or xmm15 to break cycles.

**Beside the old emitter.** The internal convention stays what it is, on both platforms: arguments in
rdi, rsi, rdx, rcx, r8, r9 and then the stack, result in rax, reals as bits in general registers,
arguments borrowed, `var` by address, r10 for a closure's block. One rule is added: a routine keeps
rbx and r12 to r15. The old emitter's routines do that already, as they never touch them, and the
runtime's routines save those they use. So calls go both ways without stubs.

**C.** The old emitter aligns the stack around each C call, as it may have pushed anything. A routine
of the IR pushes nothing in between, so it aligns its frame once at the start, if it calls C. On
Windows, C expects rdi, rsi and xmm6 to xmm15 back from a callback. `winThunk` keeps the first two;
it must also keep the others, as from now on Pasthon routines may change them. Only a Windows program
with a callback and reals would show that mistake.

**Panics, `--profile`, symbols** need nothing new: a `check` jumps to the same stubs, and the rbp
frame stays, as do the frames of `--profile`.

## 5. The way there

A routine goes through the IR if `Lower` knows every construct and type in it. A function `covered`
walks the tree first, as `fitsRegisters` does for `toReg`, as lowering itself queues instances and
writes data. The old emitter writes all other routines. With each step `covered` allows more.

The shares come from a rough search of the source text of `compiler/`, so they only show the order
of size.

| step | what | shows it |
|---|---|---|
| 0 | `Layout` out of `Emit`; missing instructions in `X86`, written without a list for each | executables are the same, byte for byte |
| 1 | numbers, calls, loops, `if`: IR, checker, allocator, back end, switches, random programs | `fib`, Collatz, Mandelbrot |
| 2 | strings, lists, records read and changed, `ref`, `var`, counting, calls of everything, `for` expressions over a range | sieve, SHA-256, `score`; about 35% of the routines |
| 3 | unions, `case`, `is`, `try`; `for` over lists and text; interpolation | the compiler's own build; about 80% |
| 4 | other `for` expressions, maps, iterators and lambdas in place, closures | the tables of #283, #156 and #289 in the notes, none slower; over 90% |
| 5 | C calls, callbacks, `unsafe`, `defer`, the main code | SQLite and Cairo's `blur`; all |
| 6 | what only release builds used goes out of `Emit` | the compiler is smaller |
| 7 | later passes, one by one | each its own benchmark |

Master works after each step. Until step 5, a change to the language is made in both, or left out of
`covered`, which is always allowed.

**The old emitter in the end.** After step 6 it writes debug builds only, and there are two ways from
tree to code for good: every new construct is written twice, and each way can have bugs that the
other hasn't. The way out is to send debug builds through the IR too, without passes, with overflow
checks and the places of allocations as instructions. `Emit` then keeps the runtime (its last 2,900
lines), thunks and data. The price: the independent translation that every test now compares with is
gone, and debug builds may take longer to make. I propose to decide it after step 6, with the numbers
known. Until then the IR only needs room for a checked `add`.

## 6. Being right

- **A checker of the IR**, after lowering and after each pass: every use after its definition on
  every path, types, the number of block arguments, and ownership: every owned value is consumed
  exactly once on each path, and nothing borrowed is used after its owner went. On in the tests,
  off in the released compiler.
- **A checker of the allocation**: follows what each register holds, and reports a wrong read.
- **The suite** in both builds; 79 of the 709 cases make a release build themselves, and those about
  running programs need one too. Added: a compiler built with the IR must write the same bytes as
  one built without it.
- **Programs made at random**, by a program in `tests/`: typed, always ending, printing their
  values. Compared are a release build with the IR and one without, which must be the same in
  everything, wrapping included. Against a debug build only where nothing overflows. Numbers first,
  then lists, strings, records and unions with each step.
- **Leaks.** Valgrind doesn't see small blocks of release builds (notes). The back end therefore can
  also write its code against the debug runtime, with its counts, leak report and `P0014`, for tests
  only. It replaces the hand-made compilers of #283 and #156.
- **Finding the fault.** Switches in an environment variable, for developing only: no IR, no pass X,
  and only the first N routines. Halving N finds the routine, then the pass. Another prints the
  IR after each pass, for cases (docs/compiler-notes.md).

## 7. Cost

**Compile time.** The compiler builds itself in 2.5 s, so a quarter is 0.6 s. It has 2,858 routines and
2.2 MB of code, which I take for 250,000 to 500,000 IR values. A small program in Pasthon
did numbering, liveness, linear scan and writing bytes on 260,000 made-up values:
0.10 to 0.12 s in routines of 100 values, 0.28 s in routines of 1,000. It has no lowering, which
replaces what `Emit` does now (about 9% of the build with `X86`, without the runtime's share), and no other
passes. So the budget looks enough.

Liveness is the part that can run away: six routines of 8,000 values took 0.3 to 1.4 s, depending on
the method and how wild the jumps were. So no sets of live values are made. The blocks of a loop
stand together in the code, so a value is needed from its definition to its last use or, if it comes
from outside a loop in which it is used, to the end of that loop. Lowering and the passes must
keep the blocks of a loop together; the checker of the allocation, which does follow the paths, finds
it if they don't. A routine of 19,000 lines takes no longer than without the IR.

**Code to write**, in lines, by comparison with what is there:

| unit | lines |
|---|---|
| `Layout` (moved) | 1,500 |
| `Ir`, its checker and printing | 900 |
| `Lower` | 5,000 to 6,000 |
| passes | 1,000 |
| allocator and its checker | 800 |
| back end and new instructions in `X86` | 1,700 |
| programs made at random | 600 |

About 10,000 new lines, beside the 12,500 of `Emit`, of which some 1,200 can go in step 6 (#183).

**Seed.** All of it is compiled by v0.14: no features newer than that, and no std routines that
v0.14 can't compile. Stage 2 is written with the IR, and stage 3 by code that the IR made, so their
being equal tests the IR.

**Risks**, the worst first:

1. **Counting wrong** in a rare path: a leak or a freed block in a release build. The checker of
   ownership and the tests with the debug runtime are against that.
2. **Steps 3 and 4 are the bulk**, and full of special cases now spread over `Emit`. Something that
   #283 or #156 made fast may get slower; their tables are the test.
3. **Two lowerings** for a language that changes every day.
4. **Compile time of large routines**, as above.
5. **Windows**: the registers that C wants back; CI runs few programs there.
6. **`select`** where a branch predicts well can cost time.
7. **Code size**: counting in place and slow paths. Proposed limit: 10% more.

## Found on the way, apart from the IR

- `=` on strings calls `memcmp` even if the lengths differ. Testing them first took `score` by hand
  from 139 to 46 ms. The present emitter can do that now, in both builds.
- `Resolve.checkCasing` takes 6% of the compiler's own build: for each file it goes through the
  references of all files, and retains each. A list per file would end that.
