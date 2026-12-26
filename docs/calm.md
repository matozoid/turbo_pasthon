# `calm`: from a panic to an error (#493)

Written 2026-12-26. The form is decided with the user, and so is a trial on a branch; the rest waits for what that shows. The types and the `case`s below were
compiled and run without `calm` itself.

## In short

`calm e` works out `e`. If that panics, the panic becomes an error, a value of the type `Panic`, and the program goes on. It is the way back of `value()`:

| Write | What it does |
|---|---|
| `try f()` | an error goes **up** to the caller |
| `f().value()` | an error becomes a **panic**: "if this fails, it is a bug" |
| `calm f()` | a panic becomes an **error** |

There stay two kinds of what can go wrong: what can happen in a correct program is an `Err`, and only a bug is a panic. So a signature hides nothing but bugs. (In Java
the line is blurred: `Integer.parseInt("abc")` throws an unchecked exception, though wrong input is normal.) A program without `calm` works as today: a panic
ends it.

On a panic that becomes an error the `defer`s and `destroy`s of what was going on do run. That is most of the work.

## What a program writes

| `e` | `calm e` |
|---|---|
| gives a `T` | a `Result[T, Panic]` |
| gives a `Result[T, E]` | a `Result[T, E \| Panic]`: one layer, with both kinds of error |
| a procedure, `Err[E]` or not | a `Result[Done, E \| Panic]` or a `Result[Done, Panic]` |

A server. A bug in one request gives that client an error, and the worker goes on with the next:

```pascal
procedure serve(requests: Receiver[Request], responses: Sender[Response]): Err[Stopped]
    for r in requests do
        let response := case calm handle(r) of
            Ok(done): done
            Err(p):
                writelnError("{r.path}: {p}")
                Response(status: 500, text: "internal error")
        try responses.send(response)
```

What can fail as well:

```pascal
case calm load(t) of
    Ok(tile): map.show(tile)
    Err(String(e)): show("Not loaded: {e}")        { expected }
    Err(Panic(p)): log("Bug: {p}")                 { a bug }
```

A job: `loads.add(() => calm load(t))`. A click in a window: `if calm handleClick(state, e) is Err(p) then ...`. And `try calm f()` passes a panic up as any error.

```pascal
type
    export Panic = record
        export code: String            { "P0001" }
        export message: String         { "index out of bounds" }
        export place: String           { "Main.pst:12:15", and where it was called from }
```

`"{p}"` is the text that the panic writes today. Nothing is written by itself. As a `Result` can't be left unused, a panic can't be swallowed without the program
saying so.

## What can be left half changed

- **Threads share nothing**, so no other worker sees a half-done change.
- **Variables**: `calm` around what changes a variable of the routine, as `calm update(var xs)`, is an error.
- **What stays possible** is a value behind a `ref`, as `state` above: one field changed and not yet the other. The guide says so. A server that gives each request its
  own values doesn't have this. A database gives back what wasn't committed, as its transaction ends with `destroy`.

## What is caught

| | Caught |
|---|---|
| index, missing key, division by zero, `value` on `None`, overflow in a debug build, `assert`, `requires` | yes |
| the stack runs out in Pasthon code (`P0013`), as a request can cause with deeply nested text | yes, if the trial shows that it can be done safely |
| a panic in another job or worker | no: each has its own `calm`, as above |
| a fault that says memory is wrong (`P0014`, `P0016`, `P0017`), and a crash in a C library | no: nothing can be trusted after it |
| threads that wait for each other (`P0015`), no memory left | no, at first |
| `halt` | no: it isn't a fault |
| a panic below a C function that called back into Pasthon | no: C's own cleaning up would be skipped. A `calm` inside the callback does work |
| a second panic, in a `defer` or `destroy` that runs because of the first | no: the program ends with both |

## How it is made

Three ways were considered:

1. **A table, read only when there is a panic (recommended).** For each call that could end in a panic, the compiler writes which values the routine
   owns there and which `defer`s are open. A panic goes up through the routines and does what the table says, until it is at the `calm`. A program that
   doesn't panic does no extra work, and one without `calm` gets no table. It costs size and work in the compiler.
2. **Each call says whether it panicked**, as `try` does. Simpler, but each call gets slower, in every program that uses it.
3. **Throw the thread's memory away**, and only run the `destroy` of what was open. No table, but what the thread shared with others stays counted, so memory
   leaks with each panic: whoever finds a bad request could fill the memory. It also can't work in the main thread.

What is hard in the first, and what the trial must show:

- **A value that is on its way**: a `var` argument that the called routine is changing, or a list that std is making longer. At every place where a
  panic can happen there must be exactly one owner. The checker of the IR already proves that for the normal ways out, and would have to for this one.
- **Values in registers** have to be found again while going up.
- **Size**: the compiler itself has some 68,000 calls. How much larger a program gets isn't known.
- **Windows**, whose stack has other rules, and the end of the stack.

The proof is the leak report and valgrind: random programs that panic at a random place inside a `calm`, and must then have lost nothing and
closed everything once.

## Decided with the user, 2026-12-26

- **`defer` and `destroy` run on every panic and on `halt`**, also without a `calm` (the user asked why not; "people write `defer` with the expectation that these get used, not
  ignored"). The old rule said that the system takes everything back, but it doesn't put the terminal back or remove a temporary directory. The message is written first. `calm`
  doesn't catch a `halt`. After a fault that says memory is wrong nothing runs, as before. Open: what the other threads do meanwhile.
- **The table is in every program with a `destroy`**, not only in one with `calm`, so that `destroy` always runs (the user). Without it `destroy` would depend on whether there is a `calm`
  somewhere; on a list as `defer` has, it could run in the wrong order. It costs 11 to 13% in size.
- **Go on with `calm`** on the branch, with a `defer` that uses the variables themselves and not copies of them.
- **A feature of the language, as `try` is**, and not a routine of std (Claude's first proposal, `catchPanic(f)`).
- **At the call, not on a function** (the user asked whether `calm function f()` would be easier). There the function would decide for each caller, also for a test that wants to see the
  panic, and `calm xs[i]` or a job would need a function of its own. It wouldn't be less work: that is in the cleaning up. For a larger piece of work: `return calm answer(r)` as the
  only line of a function, with `answer` beside it.
- **The word is `calm`**, the opposite of a panic (the user's idea). Not `catch`, which sounds as if it belongs with `try` (the user), and which who knows Java would
  write as `try ... catch`. Not `unpanic`, as what was done isn't undone. Who writes `catch` gets an error that names `calm`.
- **Two kinds stay, with one `Result` for both** (the user asked to bring them together). An `Err` for all would ask a `try` at each `xs[i]`; a `try` that also
  takes panics would pass bugs on as if they were normal errors.

## What the trial showed (2026-12-26)

**It works.** The branch `calm-trial` has the table, `defer` and `destroy`, on Linux. The word `calm` isn't in it yet: the programs call `calmed(() => e)`, which does
what `calm e` would.

| | Measured |
|---|---|
| a program without `destroy` and `calm` | the same size (one small program compared) |
| size with the table | the compiler grows by 13%, from 4.35 to 4.91 MB, of which 0.56 MB is the table, for 39,969 places. A small program that reads a file grows by 11%, from 64 to 71 KB |
| speed with the table, without panics | the compiler does 1.5% more instructions, in 0.4% more time |
| a panic that is caught | about 1.5 millionths of a second; 3.5 with 100 routines in between (measured with the first version) |

**How `defer` works.** Each `defer` that is reached puts itself on a list, and the end of its block takes it off and runs it. A panic and `halt` run what is on the list, the last
first. It works on the variables themselves, not on copies, and needs no table.

**How `destroy` works.** The table says, for each place where a panic can start or come by, which values the routine owns there. A panic and `halt` go up through the routines and
let go of them.

**A `var` argument** stays in its place while the called routine works on it, so that a panic finds a whole value. That is where the 1.5% comes from, at least in part: two records that are exchanged
are counted now, and weren't before.

**The checks.**

- The checker of the IR (`PST_IR=check`) also shows that each owned value is where the table says. It was tried on a fault put back on purpose, and found it.
- Random programs, each with checks that are made to fail in turn: 140 with the last version, built for debugging and for release. None crashed. The first 100 showed one fault, in a `defer` that
  takes the address of a variable; it is solved.
- The whole suite: what differed is what was meant to (`build.ir`: `destroy` and `defer` run on a panic and on `halt`), and numbers of lines.

What still ends the program, though the panic is below a `calm`:

- A second panic, in a `defer` or `destroy` that runs because of the first. The other `defer`s still run.
- A panic below a C function that called back. The `defer`s still run.
- The end of the stack (`P0013`), where nothing runs. Not tried otherwise.
- A panic in a job, which has its own thread, unless the job has a `calm` itself.
- A panic in the value of a `const` of the program: it is computed before the main code starts.

Windows needed nothing of its own (2026-12-26): the runtime goes up through the frames by the program's own table and never asks Windows. The programs of
`tests/cases/build.calm` do the same there under Wine, in both builds, also with panics in 16 jobs at once and in a routine that C calls. CI runs a part on Windows
itself (`tests/windows`), with a full stack in a `calm`, which stays P0013.

One rule for std: where it holds a lock, as for the queue of a worker, no panic may happen,
or the lock stays closed and the program waits for ever. A made one showed it; no real one is known.

## The word, and the trial on an AI (2026-12-26)

The word `calm` is on the branch, with SPEC §9.5, the guide, cases, random programs (348 with `calm` in them, built in several ways: no difference) and a case for the language server, which
needed no change. `calm e` is a call of a routine of `CalmRuntime` with `e` as a lambda, so the rules for a lambda's variables hold for it. The release v0.22 builds this compiler. An `if` or `case` after it is in
parentheses, which `try` doesn't always ask.

A new Sonnet got only the guide, the compiler and three tasks that don't name `calm`:

| Task | Right | What it did |
|---|---|---|
| reports of a night, made by code of another team that has mistakes | `calm` | `case calm report(sale)`, with an arm for each kind of error |
| positions from the command line, some wrong | no `calm` | `Integer.parse`, and a check of the index |
| a temporary folder that must go, however the program ends | no `calm` | `defer`, and `Signals` for Ctrl-C |

It got no compiler error in the three programs. The guide didn't say that a `defer` runs on a panic without `calm`, what to do when code of someone else lacks a check, and that a panic's text has a second line. It does now.
Not tried again with another AI.

Found on the way: #515. And a correction: `for var x in xs`, named above as still to solve, isn't a form of the language. What was refused was a `defer` that uses the name of
`if xs[i] is Duo(var d)`; that is solved.

**Wrong input from outside** (2026-12-26): `tests/BadInput.pst` gave 11 million damaged texts and bytes to 48 readers of std and lib, each in a `calm`. Two of them
panicked, `Url.parse` (#516) and the times of `OAuth2` (#517); both are solved, and 10 million more gave nothing. Nesting 200,000 deep and huge exponents are an `Err` in
`Json`, `Toml`, `Xml` and `Decimal`. One panic stays on purpose: a pattern of `Pcre2` that repeats a repetition can need more steps than PCRE2 takes, and its comment says so.
Not tried: `Curl`, `Net`, `Sqlite`, `LibArchive` and what `Gtk` gives.

## Steps

1. **Done**: a trial on the branch `calm-trial`, on Linux only: the table, `calm`, `defer` and `destroy`, with a few programs. It measures size and speed, and answers the hard points.
   It ends with a report, and the user decides whether to go on.
2. **Done** (2026-12-26, in master): all of it, with Windows, the end of the stack, the random programs, SPEC (§7.8, §9, §11.1 and §12), the guide, and a check that std and lib never panic on bad
   input from outside. The guide says when: at one place, around a whole request, job or click.
3. The service of #489 uses it from the start.
