# Formal verification of Pasthon: what is worth doing

The outcome of #503, 2026-12-27. "Verification" can mean four things: proving programs, the compiler, the rules of the language, or the threads of the runtime. The question was which of them would have found the bugs
that were really made here.

## In short

- **Check each program that is compiled, in the compiler itself.** Most bugs that harmed a correct program were wrong code from the compiler. The IR has a checker for that already; each rule added to it is worth more
  than a proof beside it.
- **The trial did so for `defer`**: on each path through a routine, each `defer` that was put on the list is taken off once, the last one first. It is some 85 lines with its tests, and it is in the compiler (`checkWaiting` in `Ir.pst`).
- **Next: what was moved out isn't read.** Three of the nineteen wrong-code bugs broke that one rule.
- **Not now:** proving programs with a solver, a proof of the language on paper, and a model of the threads. For each it is said below what would change that.

## Which bugs there were

Of the 448 closed issues, 77 are marked as a bug. For most of them verification has nothing to say: a message is missing, the formatter breaks a line, a widget is too low, a correct program is refused. These 24 are left:

| Kind | Bugs | Which |
|---|---|---|
| The compiler wrote wrong code for a correct program | 19 | #1, #26, #113, #302, #340 to #345, #360, #361, #363, #376, #436, #442, #457, #515, #528 |
| A rule of the language had a hole | 3 | #165 and #474 (a constant that changes), #415 (a `var` argument of a wider type) |
| A routine of std panicked on input from outside | 2 | #516, #517 |
| Two threads in an order that nobody thought of | 0 | |

The numbers are of the issues that say "bug"; a few older ones are only marked as fixed. How they were found counts too: the random programs found nine of the nineteen, and damaged input the two of std.

## The four, one by one

### The compiler: yes, a rule at a time

A proof of the whole compiler, as CompCert has for C, is years of work, and this compiler changes each day. Checking each result is within reach, and works already: the checker of the IR refused the code of #436 and
#442 before it could do harm.

It proves something for every path through a routine, also those that no test takes. It proves it for the programs that are compiled with `PST_IR=check`, not for all programs that could be written. With the random programs that is
a strong pair: they write forms that nobody thinks of, and the checker sees a fault also when the program happens to give the right answer.

What a rule in the checker would have found:

| Rule | Would have found |
|---|---|
| An owned value is let go of once on each path (is there) | #442; not #515, where the fault was in a place that the rule doesn't look at |
| **A place that was moved out for a call isn't read until it is put back** | #340, #345, #528 |
| A pass gives code that does the same | #363, #436 |

The last one is translation validation. It needs a solver or a large amount of work of our own, for two bugs, both found by the random programs. Not worth it now.

### Programs: not now

A proof that a `requires` or an index always holds would have two gains:

- **Speed: nothing to gain.** It was measured for the design of the IR: the bounds check in the sieve costs nothing that can be measured (docs/ir-design.md).
- **Safety: some.** A panic is an error that a program notices. The two panics of std would have been found, if someone had written down that no input may panic there; `tests/BadInput.pst` tests that now.

The cost is high. Nearly each loop needs a line that says what stays true in it, and each routine one that says what it gives back. Those are two new words in the language, and work for everyone who writes a program. It also
needs a solver such as Z3, which the compiler would have to bring along.

Without new words or a solver, the compiler could name a call whose `requires` can't hold, as it does for `1 div 0`: `level(12)` for a `requires level <= 9`. That is a small step with a gain for everyone. It is
an idea for later, and the user's to decide.

### The rules of the language: not as a proof

Three holes were found, all three by asking "can this rule be broken?" and writing the smallest program. The reviews do that (`docs/reviews.md`). A proof on paper needs a model of the core: records, `ref`, `var`, unions and
lambdas. It would be out of date with each change of the language. It becomes worth it once the language is stable.

### The threads: first when there is a bug, or a new queue

No bug is known in the order of events between threads. The runtime has few places where threads meet: handing over a value, the queue of a channel, stopping, and the report of a deadlock. A model checker such as TLA+ is good
at exactly this, and would take a day or two. It needs a download, so it waits for the user's yes. The moment for it is the design of serving (#489), when many tasks share a few threads.

## The trial: `defer`

A `defer` that is reached is put on a list of its thread, so that a panic or `halt` can still do it (docs/calm.md). When its block is left, it is taken off and done. If the compiler forgets one of the two on some path, nothing
is seen until a program panics after it, and then it does the `defer` of a routine that has long ended.

The checker follows the list through the IR. It knows at each point which `defer`s are waiting, from the loads and stores of the list alone, and not from what the compiler meant. It then asks:

1. One that is put on the list has the list as it was before as the rest.
2. Only the last one is taken off.
3. Where two paths meet, the same ones wait.
4. At each `return` none waits.

**It works.** Two compilers that were broken on purpose, one that forgets to put a `defer` on the list and one that sometimes forgets to take it off, are both refused, with the line where it goes wrong. The compiler
itself, the test cases and examples with a `defer` that can be built, eight units of std and lib with their tests, and 120 random programs have no fault, in debug and release builds. So it found no bug today; it is there for the next change.

**What it doesn't prove:** that the statements of the `defer` are done after it was taken off, and that the runtime does the list in order. The first is one routine in the compiler (`runDeferred`), the second one in the runtime.
