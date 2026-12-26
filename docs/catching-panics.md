# Catching a panic: a proposal (#493)

Written 2026-12-26, at the user's request. Nothing of it is built. The programs below were compiled and run with a stand-in for the new routine,
one that never catches. What isn't tried is said.

## In short

One new routine of std, `catchPanic(f)`. It calls `f` and gives a `Result`: what `f` gave, or the panic. No new word in the language, no new kind of
error, and no change in `Workers`. A program that doesn't call it works as today: a panic ends it.

On such a panic the `defer`s and `destroy`s of what was going on do run. That is most of the work, and it is why a trial comes first.

## What a program writes

A server. A fault in one request gives that client an error, and the worker goes on with the next:

```pascal
procedure serve(requests: Receiver[Request], responses: Sender[Response]): Err[Stopped]
    for r in requests do
        let response := case catchPanic(() => handle(r)) of
            Ok(done): done
            Err(p):
                writelnError("{r.path}: {p}")
                Response(status: 500, text: "internal error")
        try responses.send(response)
```

Jobs. One that has a bug doesn't take the others with it:

```pascal
let loads := jobs[Result[Tile, Panic]](atOnce: 4)
for t in missing do loads.add(() => catchPanic(() => load(t)))
```

A window. A click that hits a bug shows a message, and the window stays, as the events of `Gtk` come in a loop:

```pascal
for e in app.poll() do
    if catchPanic(() => handleClick(state, e)) is Err(p) then app.message(win, text: "Something went wrong: {p.message}")
```

The declaration:

```pascal
type
    export Panic = record
        export code: String            { "P0001" }
        export message: String         { "index out of bounds" }
        export place: String           { "Main.pst:12:15", and where it was called from }

export function catchPanic[T](run: function(): T): Result[T, Panic]
export procedure catchPanic(run: procedure()): Err[Panic]          { for what gives nothing }
```

`"{p}"` is the text that the panic writes today. Nothing is written by itself: the program decides. As a `Result` can't be left unused, a panic can't
be swallowed without the program saying so.

## Why this is safer than in Java

In Java a caught error can leave anything half changed. Here:

- **Threads share nothing**, so no other worker can see a half-done change.
- **A lambda has copies of its variables.** So `f` can't leave a variable of the routine around it half changed.
- **What stays possible** is a value behind a `ref`, such as `state` above: `f` may have changed one of its fields and not yet the other. The guide says so. A
  server that gives each request its own values doesn't have this. A database gives back what wasn't committed, as its transaction ends with
  `destroy`.

## What is caught

| | Caught |
|---|---|
| index, missing key, division by zero, `value` on `None`, overflow in a debug build, `assert`, `requires` | yes |
| the stack runs out in Pasthon code (`P0013`), as a request can cause with deeply nested text | yes, if the trial shows that it can be done safely |
| a panic in another job or worker | no: each has its own `catchPanic`, as above |
| a fault that says memory is wrong (`P0014`, `P0016`, `P0017`), and a crash in a C library | no: nothing can be trusted after it |
| threads that wait for each other (`P0015`), no memory left | no, at first |
| `halt` | no: it isn't a fault |
| a panic below a C function that called back into Pasthon | no: C's own cleaning up would be skipped. A `catchPanic` inside the callback does work |
| a second panic, in a `defer` or `destroy` that runs because of the first | no: the program ends with both |

## How it is made

Three ways were considered:

1. **A table, read only when there is a panic (recommended).** For each call that could end in a panic, the compiler writes which values the routine
   owns there and which `defer`s are open. A panic goes up through the routines and does what the table says, until it is at the `catchPanic`. A program that
   doesn't panic does no extra work, and one without `catchPanic` gets no table. It costs size and work in the compiler.
2. **Each call says whether it panicked**, as `try` does. Simpler, but each call gets slower, in every program that uses it.
3. **Throw the thread's memory away**, and only run the `destroy` of what was open. No table, but what the thread shared with others stays counted, so memory
   leaks with each panic: whoever finds a bad request could fill the memory. It also can't work in the main thread.

What is hard in the first, and what the trial must show:

- **A value that is on its way**: a `var` argument that the called routine is changing, or a list that std is making longer. At every place where a
  panic can happen there must be exactly one owner. The checker of the IR already proves that for the normal ways out, and would have to for this one.
- **Values in registers** have to be found again while going up.
- **Size**: the compiler itself has some 68,000 calls. How much larger a program gets isn't known.
- **Windows**, whose stack has other rules, and the end of the stack.

The proof is the leak report and valgrind: random programs that panic at a random place inside a `catchPanic`, and must then have lost nothing and
closed everything once.

## Decided with it

- **The name.** `catchPanic` says what it does. `attempt` was considered, but is too near to `try`, which is for errors that are expected.
- **When to use it**, for the guide: at one place, around a whole request, job or click. What can go wrong in a correct program stays a `Result`.
- **SPEC** §7.8, §11.1 and §12 change: `defer` and `destroy` run on a panic that is caught.

## Steps

0. #513: with a form for functions and one for procedures, the compiler now takes the second for every lambda. The window above was compiled with both, the
   server and the jobs with the first alone. It has to be repaired first, whatever is decided here.
1. A trial on a branch, on Linux only: the table, `catchPanic`, `defer` and `destroy`, with a few programs. It measures size and speed, and answers the hard
   points. It ends with a report, and the user decides whether to go on.
2. All of it, with Windows, the end of the stack, the random programs, SPEC and the guide.
3. The service of #489 uses it from the start.

## For the user

1. Is `catchPanic(f)`, which gives a `Result[T, Panic]`, the form?
2. Is it right that only what is caught this way goes on, and every other panic still ends the program?
3. May the trial start?
