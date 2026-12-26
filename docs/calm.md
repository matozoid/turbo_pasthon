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
- **The word is `calm`**, the opposite of a panic (the user's idea). Not `catch`, which sounds as if it belongs with `try` (the user), and which who knows Java would
  write as `try ... catch`. Not `unpanic`, as what was done isn't undone. Who writes `catch` gets an error that names `calm`.
- **Two kinds stay, with one `Result` for both** (the user asked to bring them together). An `Err` for all would ask a `try` at each `xs[i]`; a `try` that also
  takes panics would pass bugs on as if they were normal errors.

## What the trial showed (2026-12-26)

**It works, and I recommend going on with it.** The branch `calm-trial` has the table, `defer` and `destroy`, on Linux. It is some 550 lines in the compiler. The
word `calm` isn't in it yet: the programs call `calmed(() => e)`, which does what `calm e` would.

| | Measured |
|---|---|
| a program without `calm` | the same file, byte for byte (4 programs compared) |
| speed of a program with `calm`, without panics | the compiler, with one `calm` added, does as many instructions as without (7.55 thousand million each) |
| size | the compiler grows by 20%, from 4.32 to 5.17 MB: 0.91 MB of table for 39,361 places, while its code gets 2% smaller. A program of one line goes from 4 to 21 KB, with std's `Calm` |
| a panic that is caught | about 1.5 millionths of a second; 3.5 with 100 routines in between |

**The proof.** In random programs every check of an index, a key and so on was made to fail in turn, 60 in each program. Of some 210 programs, built both for debugging
and for release, 17,951 panics were caught. None crashed, and none lost more memory than the same program without panics. valgrind found nothing in the six it ran.
Many of these programs have `defer`, `destroy`, maps, boxes, `var` arguments and jobs.

What was hard, and how it was solved:

- **A `var` argument.** It was moved out of its place for the call, which would leave a hole after a panic. In a program with `calm` the called routine now
  works on the value in its place, so there is a whole value at any time. A first version copied it, which made the compiler too slow to use.
- **`defer`.** It is kept with copies of its variables, for the case of a panic. A `defer` that itself changes a variable doesn't run then yet, and one sees a
  variable as it was at the `defer`, also if it changed later. All of it must be solved, or be an error, before this is finished.

What still ends the program, though the panic is below a `calm`:

- A panic in `equals` or `hash` when the runtime calls it, as for `x in xs` or a map with a record as key. The table doesn't know those routines of the runtime yet. This has
  to be solved: it is an ordinary bug in a program.
- A panic in `destroy`, or in a `defer` that runs because of a panic. For the second that is what was decided.
- A panic below a C function that called back, as was decided.
- The end of the stack (`P0013`). Not tried.

And one rule for std: where it holds a lock, as for the queue of a worker, no panic may happen, or the lock stays closed and the program waits for ever. A made one showed it; no real one is known.

## Steps

1. **Done**: a trial on the branch `calm-trial`, on Linux only: the table, `calm`, `defer` and `destroy`, with a few programs. It measures size and speed, and answers the hard points.
   It ends with a report, and the user decides whether to go on.
2. All of it, with Windows, the end of the stack, the random programs, SPEC (§7.8, §9, §11.1 and §12), the guide, and a check that std and lib never panic on bad
   input from outside. The guide says when: at one place, around a whole request, job or click.
3. The service of #489 uses it from the start.
