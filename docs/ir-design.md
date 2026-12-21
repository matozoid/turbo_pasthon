# The IR (#183, #347)

The compiler takes each routine from its checked tree through an intermediate representation, the
IR: simple instructions whose values have no place yet. In a release build, passes improve that. Then
each value gets a register. This says what it is and why it is like that. How fast it is, and how to find a fault,
is in [compiler-notes.md](compiler-notes.md); what could still be done is in #346.

| unit | does | lines |
|---|---|---|
| `Layout` | what `Lower` and `Emit` both ask: types in an instance, the routine that a call reaches, the layout of a record | 2,200 |
| `Lower` | the tree to the IR | 5,800 |
| `Ir` | the IR, its checker, and how it is printed | 900 |
| `Passes` | the passes | 500 |
| `Registers` | the place of each value, with a checker | 600 |
| `Machine` | machine code | 1,100 |
| `Backend` | the order of these, and the switches of `PST_IR` | 100 |
| `Emit` | the runtime, thunks for C, data and linking | 3,800 |

## What the design rests on

Machine code written by hand gave these times, in ms, before anything was built (i5-6500):

| program | without IR | registers only | and a few passes | C, `gcc -O1` |
|---|---|---|---|---|
| Collatz to 2 million | 1380 | 932 | 416, conditional move | 583 |
| Mandelbrot 600 by 600 | 365 | 128 | 116, common subexpressions and constants out of the loop | 127 |
| sieve to 20 million | 474 | 312 | 313, count and length checked once | 292 |
| `fib(38)` | 414 | 226 | 213, registers saved only on the path with calls | 249 |
| `score`: a list of strings and one of integers | 253 | 207 | 148, 139, 46 (below) | 30 |

1. **Registers are most of the gain with numbers.** The classic passes add 0 to 10%, so there are
   few, and the allocator is simple.
2. **Collatz is about a branch that can't be predicted.** Computing both sides and choosing with
   `cmov` takes it from 932 to 416.
3. **The bounds check in the sieve costs nothing measurable**, so nothing removes checks that can't
   fail.
4. **With strings and lists, counting is the rest.** In `score`, registers alone give 18%; counting
   in place rather than by a call 148, not counting 139, and comparing lengths before calling
   `memcmp` 46. The compiler itself is of that kind.

## 1. The IR

**Form.** A routine is a list of blocks; a block has parameters, instructions, and one end (`Jump`,
`If`, `Return`, `Panic`). Every value is defined once (SSA), with block parameters in place of phi
functions. Constants, copies, dead code, common subexpressions and live ranges are then each a short
pass, and building it is simple, as the language has no `goto`.

**In memory** the IR is a few parallel lists per routine (operation, type, operands, a number), not a
record per instruction, which would be a counted block each.

**Types** are those of the machine, not of Pasthon:

| type | is |
|---|---|
| `Int` | 64 bits; a narrower type is kept widened, by `Narrow` after arithmetic |
| `Real`, `Single` | in an SSE register |
| `Owned`, `Borrowed` | a pointer to a counted block, or 0 |
| `Address` | an address that isn't counted: `Ptr`, `Pointer`, a place, a slot |

Generic instances are lowered one by one, so the IR has no type parameters.

**Ownership is in the IR.** `y := copy x` is a retain, and gives a new owned value; `drop y` is a
release. Storing, returning or passing on an owned value consumes it. A value loaded from a block
is borrowed from it. So a retain and release that cancel are a `copy` that is only read and then
dropped while `x` is still owned: `y` becomes `x`. And a checker can prove for each path that every
owned value is consumed exactly once, which finds leaks and double releases when compiling.

**Instructions** are some 50 (`Ir.Op`; below they are in lower case, as the IR is printed): constants and addresses; arithmetic, comparison, `Select` and
conversions; `Load` and `Store`, with the kind of memory, which says when a load may be reused; `Copy`,
`Drop`, `Unique` and `New`; `Renew`, which is `Unique` for the block that is stored at a place, so
that a block within a block changes without being taken out; `Append`, `add` on a list, with the case
that there is room in place; `Check`, which goes on or panics with a fixed text; and calls of a
routine, a function value, the runtime or C.

**What Pasthon has, and what it becomes:**

| in Pasthon | in the IR |
|---|---|
| integers | release builds wrap (SPEC §15.2), so `add` and `narrow`; no `P0002`, no `P0003` of `inc`, no `P0010`, no `P0014` |
| panics that stay | `P0001`, `P0003` of `Color(i)`, `P0004` to `P0009`, `P0012`, `P0020`: a `check`. `P0013` is the guard page |
| the place of a panic | part of the `check`, as text in data. A panic releases nothing, so there is no unwinding |
| "called from" for std | the word `caller` of the thread, set and put back around the call, as `enterStd` does |
| records, unions | blocks, laid out as `Layout` says. Testing a variant is a load and a compare; making one is `new` and stores |
| a change of a value | `unique`, which consumes the owned block and gives one that isn't shared, then `store` |
| strings, lists, maps | a counted pointer. Lengths, elements and the fast path of `add` are loads and stores; the rest is calls |
| `ref` | a counted pointer to a box, whose value is read and written by `load` and `store` of kind `Box`, which any call may change |
| `destroy` | runs in the last `drop`, in `rt_release`. Passes never move a `drop` that may be the last one, so hooks run at the end of the block (§11.1) |
| `var` parameters | an address. The caller stores the value in a slot, calls, and loads it. The callee loads at its start and stores at its ends; `var` places never overlap (`E0523`), and one that can be reached otherwise is passed as a copy |
| closures | a block with the code's distance and the captures, called with the block in r10 |
| `try`, `break`, `return`, leaving branches | lowering writes a `drop` for each owned value still there, and jumps |
| `defer` | its statements lowered again at each way out |
| iterators in loops, calls in place | part 2, in lowering |
| C calls | one `call` that says for each argument in which register or word it goes, by the rules of System V or Windows |
| `unsafe` memory | loads and stores of kind `Raw`, never reused over such a store or a call |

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

`select` becomes `cmov`. It takes 459 ms; without registers and passes 1275, and C 537.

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

After the passes. `s1` and `m1` are only read
while `names` and `name` hold them, so both pairs go, and `=` tests the lengths first:

```
b1(i, total):     n  := load.length names
                  check i <u n, P0001 "L.pst:9:12"
                  s  := load.element.obj names, i
                  l1 := load.length s
                  if l1 = l2 then b2 else b3            { l2 := load.length name, in b0 }
b2:               c  := call rt_str_cmp(s, name)
                  if c = 0 then b4 else b3
```

That takes 44 ms, against 270 before the IR and 22 in C, which tests no bounds.

## 2. From the checked tree to the IR

`Lower` walks the checked tree. What needs the tree is decided here: what is written in place, what is
only borrowed, and what is never made. The tree says what is a lambda, an `Option` or an iterator; an
inliner on the IR would have to take records and unions apart again.

**A union taken apart.** A routine that gives an `Option` or a `Result` and is taken apart by its
caller has three ends in lowering: one each for `Some`, `None` and `Err`, the first and last with a
value. Each `return` in it goes to one of them, so there is no `Option`. It is written in place up to
20 expressions, and up to 80 within another one that is; a larger one is an instance of its own,
which puts the item in a slot of the caller. `case` and `is` on a variable, field or element that
the arms can't change borrow it and what they name; on any other they own it, and what is named is
taken out of it. The last arm of a `case` has no test, as one of them must match.

**Records of numbers.** A record whose fields are numbers, enums and the like (none counted), or
records that are so too, at most 12 numbers in all (`numbersIn`), can be kept as its numbers, each a
variable, in a release build; a field that is such a record is kept as its own numbers inside it.
So is a `let` or `var` of one, if what comes after it in its block only reads its numbers; a record
in it read whole has to be given to a parameter that takes it so, or put in variables that are
kept so. A `var` may also have its fields changed, also as `var` arguments, and whole records put in
it, or in a record in it: each new number is computed before any is changed. A `return` of the whole
record makes a block of it, so then each record that is put in it has to be made there, as the one
of a `let` always is: by its type, by a routine written in place, or by a function of up to 80
expressions, which then puts the numbers in slots of the caller (`Giving.Fields`) and is an
instance of its own beside the one that gives a block. A routine that gives its record as its
numbers, or the item of its `Option` so, returns such a variable without a block, also as a branch
of a conditional. The record of a `let` may also be an `if` or `case` expression whose branches each
make one, leave, or give what their label names: each branch puts its record in the same variables.
If one branch makes one, the others may be variables or fields, whose numbers are read
(`madePartly`). One that is made may also go on whole, at most once on each path and not in a loop
(`gathers`), into a record that is made, as one of its fields, or as a branch of a conditional:
where that is kept as its numbers too, its numbers are put in those; where it is a block, the
record is made into a block there, once, as it would have been where it was made.
An `Option` that a `case` takes apart where it is made gives its item as its numbers
(`Giving.ItemFields`) if the arm only reads those or is the item itself, or, in a `case` statement,
puts it in variables that are kept so; so does one that `x is Some(y)` takes apart in the condition
of an `if` or `while`, where what runs while `y` is there does so (`boundApart`). Both may also
give the item back as `Some(y)`, or a variable kept so as `Some(v)`, in a routine that gives its
item as its numbers. `try f()`, where `f` gives an `Option` of such a record, puts the item in
the variables of the `let` or `var` it is the record of, and counts as made there (`triedCall`).

Such a record goes to a routine without a block where the body of that takes its parameter so:
- written in place, a parameter of which the body only reads the fields (`readsByFields`) is a name
  for the caller's variables, and a record that is made for it, as in `a + b * s`, is made in new
  variables first. A small routine that isn't written in place otherwise is so for such an
  argument, or for a record made as its argument, as `dot(a - b, n)` (`hasApart`);
- a `var` parameter, or one that the body changes, that the body treats as such a `var`
  (`takesFields`) gets the address of the numbers in the caller's slots, the first there and each
  other 8 bytes before the last. The callee is an instance of its own (`Inst.taking`), which takes
  them into variables; for a `var` it puts them back where it leaves, as for any `var` parameter,
  and gives the same address on;
- a parameter that the body gives on whole once, as above, gets the address of the numbers so too
  (`byAddress`): a block in the caller's frame can't go into a record that may outlive the call;
- any other parameter of which the body only reads the fields, also by giving the record or one in
  it on to such parameters (`takesFields`), gets a block in the caller's frame (`onStack`), and one
  for each record in it: a header with the count of a block in the data, which never reaches 0,
  and the fields. The callee is the same instance as for any block, and never keeps or frees it.

Whether a body takes a parameter so is assumed while it is found out, for a routine that calls
itself; what was found from that is taken back if it doesn't.

**Iterators and lambdas.** An iterator is kept as its fields, each a variable, if `next` is written in
the loop and it and what it calls only use the fields; so is an item of which the loop only uses the
fields. Otherwise `next` gets the iterator in a slot and puts the item, or its fields, in slots of the
loop. A loop over the iterator of a list is the loop over its elements, which are borrowed. A lambda
is written where it is called if it is an argument of a routine of at most 80 expressions that only
calls it, once or with a body that small too, and no other argument changes a variable that it
captures. Its names then mean what they do where the lambda stands, so a captured variable is the
caller's own value. Any other function value is a block, called through r10 and r11. A routine
without code of its own, such as `sqrt`, is as a value the lambda that calls it (`suppliedValue`).

**A walk over linked nodes.** `while at is Some(node)` borrows the node from `at` until the body's one
`at := node.next`, where `node` takes over the reference that `at` lets go of.

**What is borrowed.** A field, an element or a length is read through borrowed values, without a
`copy`. An argument is borrowed from its place, if what comes after it in the call changes nothing
(a call of a function without `var` parameters whose body only gives such an expression, as
`ray.inverse()` that makes a record of numbers, changes nothing either: `calmBody`),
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

**What it doesn't know.** `Lower` is the only place that writes code for a construct of the language.
Where it meets one that it doesn't know, it says so (`missing`, which is `E0990`) and goes on, so that
one build names them all; nothing is written then. Today that is `toCString` in a default value.

**Debug builds** are lowered in the same way, but for this:

- No pass runs, and no routine is written in place of a call, so each has its own frame and panics name
  it.
- `AddExact`, `SubExact`, `MulExact` and `DivExact` compute and then panic if the result doesn't fit in
  64 bits (the processor's flag says so); the checker and the passes take them for something that
  can't go. For a narrower type, what `Narrow` makes of the result is compared with it, and so is
  what a conversion gives. The ends of an enum and `requires` are ordinary `Check`s.
- Each value knows the line that it is for (`Fun.sites`). A call of the runtime that makes, copies, keeps or
  drops a block is followed by an entry in the table of places (`Lay.callSites`), which gives the leak
  report and `P0014` their places.
- Counts are checked: `rt_keep` and `rt_drop` count, and panic at a block that was freed. A `for`
  expression makes its list at its start, also if nothing comes into it, so that the leak report has it.

## 3. Passes

Each is one walk over the routine, in this order, after what lowering does with constants, copies and
simple algebra, such as `mod 2 = 0` as a bit test:

| pass | does |
|---|---|
| `Params` | a block parameter that gets the same value along each edge is that value |
| `Counts` | `Copy` with its `Drop`s goes where another reference lasts as long |
| `Common` | what was computed, loaded or checked on every path here isn't again |
| `Rotates` | `x shr n or x shl (32 - n)`, its mirror and those of 64 bits are one `Rotate`, with a `Select` for 0 if n is a variable that may be outside 0 to the width |
| `Selects` | short branches without loads, calls or checks, at most 3 instructions a side, become `Select`. It can lose on a branch that predicts well |
| `Dead` | what nothing uses goes |

Counting in place (`dec`, and a call only at 0) is the back end's work.

Only release builds run them, and those have no overflow checks to remove. Reals are computed in the order written, without
fused or regrouped operations: both builds give the same bits.

## 4. Registers

**Linear scan over live ranges.** Graph colouring gives slightly better code for much more compile
time. A value has one place for as long as it is needed: a register, or a word of the frame, which
x86 instructions can mostly use directly. If no register is free, the value with the fewest uses,
weighted by loop depth, goes to the frame.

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
- **Live ranges** need no sets of live values, which can take a second for a large routine. The
  blocks of a loop stand together in the code, so a value is needed from its definition to its last
  use or, if it comes from outside a loop in which it is used, to the end of that loop. Lowering and
  the passes keep the blocks of a loop together; the checker, which follows the paths, finds it if
  they don't.

**The convention of calls** is the same for routines and the runtime, on both platforms, so calls go every way without stubs: arguments in rdi, rsi, rdx, rcx, r8, r9 and then the
stack, result in rax, reals as bits in general registers, arguments borrowed, `var` by address, r10 for
a closure's block. A routine keeps rbx and r12 to r15.

**C.** A routine that calls C aligns its frame once, at the start. On Windows, C expects rdi, rsi and
xmm6 to xmm15 back from a callback: `winThunk` keeps them.

**Panics, `--profile`, symbols**: a `Check` jumps to the stubs that `Emit` writes, and each routine has the
rbp frame that profilers follow.

## 5. Being right

- **A checker of the IR** (`Ir.check`), after lowering and after each pass: every use after its
  definition on every path, types, the number of block arguments, and ownership: every owned value is
  consumed exactly once on each path, and nothing borrowed is used after its owner went. On in the
  tests, off otherwise.
- **A checker of the allocation** (`checkPlaces`): follows what each register holds, and reports a
  wrong read.
- **The suite** makes all its builds with both.
- **Programs made at random** (`tests/RandomPrograms.pst`), for Linux and for Windows: a debug build and
  release builds with and without passes must do the same, and so must builds with only a few registers
  (`PST_IR=few:N`), which have values in the frame in small routines too. What they can't show is a fault of
  `Lower` itself, which is in all of them.
- **The last compiler that wrote routines straight from the tree**, commit fdbaeb03, is the second way
  for that: the random programs compare with what it makes (`--reference`). It shares the checker and
  `Layout` with this one as they were then, so a mistake in those can be in both; only a crash, the counts
  of the debug runtime and what a case expects show that (#345). It doesn't know what came into the
  language later. For that there are cases with a known answer, for each new construct.
- **Counting.** Valgrind doesn't see small blocks of release builds, so the code can also be written
  against the debug runtime, with its counts, leak report and `P0014` (`PST_IR=counts`).
- **The seed.** All of it is compiled by the latest release. Stage 2 is written by that, stage 3 by code
  that the IR made, so their being equal tests the IR.

## 6. Limits that were set

- Compile time: the compiler builds itself at most 25% slower, net of what the faster code gains. It
  became 6% faster; going through the IR itself cost 44% more than writing from the tree did without
  any of the work for speed.
- Size: executables at most 10% larger. They are 1.4% larger to 9% smaller than before.
- Debug builds: the compiler at most 30% slower to build than straight from the tree; it became 16% slower
  (2.6 s for 2.25).
