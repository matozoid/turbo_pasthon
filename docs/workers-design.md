# Jobs and workers: how #355 is built

#355 in [issues.md](issues.md) says what jobs and workers are; its twelve points are decided. This is
the plan for building them: the runtime, the compiler, the unit `Workers`, the steps, and what is still
to be asked. [The steps](#the-steps) say what is built. The numbers were measured on 2026-12-19 with small experiments,
on a machine with 4 cores that also did other work, so they are cycles or the best of some runs.

## In short

- Each worker is a thread of the system with its own heap. The words of the runtime that belong to a
  thread go into thread-local data, reached through `fs` on Linux and `gs` on Windows. That costs a
  program with one thread nothing.
- A value is handed over by walking it: what nothing else refers to moves, the rest is copied.
- `jobs` and `worker` are plain Pasthon in `std/Workers.pst`, on the line in `std/WorkerLines.pst`, some routines that
  the compiler supplies, and a small unit per platform.
- Lines live in C's memory, under a lock. Each thread has one semaphore on which it sleeps.
- The compiler gets three things: what a lambda captures is checked, a directive for it, and a rule that
  chooses the special one of two overloads.
- Some of the twelve points can't be built to the letter. They are under
  [Where the decided points don't fit](#where-the-decided-points-dont-fit).

## The state of the runtime

All of it was words after the GOT. With step 2 those that are "per thread" below became words of the
thread, for which `Assembler` has `loadWord`, `storeWord`, `leaWord` and `inWord`.

| state | used in | becomes |
|---|---|---|
| `args` | `Emit` start, `Env` | shared: written once, before anything else runs |
| `free/0..`, `chunkNext`, `chunkEnd`, `chunks` | `rtMemory`, `rtFree` | per thread |
| `pending`, `draining` | `rtRelease` | per thread |
| `caller` | `rtPanicStd`, `Lower`'s `enterStd` and `leaveStd` | per thread |
| `const/N`, `const?/N`, `const#/N`, `constCount` | `Lower`'s `built`, `rtConsts` | per thread |
| `live`, `blocks`, `site`, `quarantineHead`, `quarantineTail`, `quarantined` | debug builds | per thread |
| `guardStack` | `rtGuard` | per thread |
| counts of the blocks in data (literals, `[]`, `None`, function values) | `Layout`'s `Immortal` | shared, see below |
| the C locale while a real is printed | `numbersInC` | nothing to do: `uselocale` is per thread |

### Thread-local data

A program gets a `PT_TLS` segment, and `[rip+global]` becomes `fs:[offset]`. The offset is known when linking, as the program is never a shared library. libc
makes the block for each thread and fills it with zeros, which is an empty heap, so nothing has to be
set up. On Windows it is the TLS directory of the PE file: `gs:[58h]` is the address of the thread's table of such
blocks, and entry 0 of it is that of the executable, as Windows reads its directory before those of the DLLs. Compilers
such as LLVM count on that too.

| tried | result |
|---|---|
| `fs`, the compiler building itself | +0.5% instructions, +0.55% cycles |
| `fs`, a program that mostly makes records and strings | +0.8% instructions, +0.4 to 0.7% cycles |
| `fs`, size of the compiler | +0.3% |
| a reserved register (`r15`), the compiler building itself | +0.25% instructions, +1.4% cycles, +0.8% size |
| making and freeing one block, Linux | 2.5 ns now, 2.7 to 2.9 with `fs` |
| the same on Windows | 2.5 ns now, 2.83 with the TLS directory, 2.91 with `TlsAlloc` |

So `fs`, not a register: a register is missed everywhere, the words are needed in few places. These numbers are of
the experiment, which first computed where a word is. What was built reads the free list of a size with one
instruction, `fs:[size + place]`, and the compiler builds itself with 1.0% fewer instructions and 0.4% fewer
cycles than before ([compiler-notes.md](compiler-notes.md)). With the experiment, threads that Pasthon code started through `pthread_create` made maps, strings and
records and gave the right results with 1, 2 and 4 of them, in release and debug builds. Without it two
threads crash.

Windows was tried with wine, with code of mingw: the index, a block of zeros per thread,
`_beginthreadex` and `SetThreadStackGuarantee` work there. **It wasn't tried on a real Windows.**

### The blocks in data

Literals, the empty list and the like are shared by all threads, and each count is a plain add to the same
memory. That is safe: an add that gets lost doesn't matter to a count of 2^62. But it is slow, as the cores
take the line of memory from each other. A thread that does the same work, with literals and empty lists:

| cycles a thread, millions | 1 thread | 2 threads | 4 threads |
|---|---|---|---|
| counted, as now | 2074 | 2466 | 2840 |
| counted, each block on its own 64 bytes | 2072 | 2413 | 2751 |
| not counted: the count is negative, and is looked at first | 2106 | 2100 | 2081 |

Looking first isn't free with one thread. Measured against counting, both with `fs`:

| | instructions | cycles |
|---|---|---|
| the compiler building itself | +2.1% | +0.6% |
| records and strings | +1.4% | +3.9% |
| a loop that does little but count | +5.9% | +5.3% |

That is more than the 1% we allow. So **only a program that can start a worker looks first**. The compiler
knows: it uses a unit that declares `startThread` (`Lay::uncounted`). Debug builds always look, as it lets
valgrind's race finders be used: without it they report each literal. The tables are of the experiment. As built, the
same work takes, in millions of cycles of all threads together:

| | 1 thread | 2 threads | 4 threads |
|---|---|---|---|
| counted | 2071 | 4902 | 10537 |
| not counted | 2091 | 4140 | 8270 |

**What isn't counted is said by the block, not by where it is**: a negative count. That is the base of `frozen`, whose
blocks come from the heap. Nothing compares a count with 2^62, and what changes a value in place asks first whether
its count is 1, so a frozen value is copied before a change, as any shared one. Built with step 4 is the routine
`freeze(value)` of `WorkerRuntime`, which does that for a value and all that it refers to:

- What something else refers to as well is frozen too, not copied: the others then don't count it either, and who
  changes it gets a copy. It only lives as long as the program, which it would anyway, being in the value.
- In a debug build the blocks leave the list and the count of live ones, or each would be a leak.
- It gives the value back out of memory, so no pass takes it for a fresh one that may be changed in place.
- A program with `WorkerRuntime` looks at the sign, whether it starts a thread or not.

`frozen let` (built, step 6) is a call of it:

- A program that can't start a thread doesn't look at the sign, so there the compiler leaves the call out.
- In a release build valgrind finds no value itself, as blocks come out of chunks. In a debug build the frozen blocks are
  linked to one word of the program, so that it sees them in use.

Handing over (step 4) treats every negative count as "stays where it is".

### The heap

The fast path stays as it is: a free list per size, per thread. Two things are new, both on the slow path, and only in
programs that can start threads.

- **A pool of free blocks**, shared, under a lock (`rt_share`, `Emit::fromPool`). A block that came with a message is freed
  into the heap of the thread that got it. If messages go one way, one heap grows and the other starves. So a
  thread that has taken over more than 256 KB since the last time gives its free lists to the pool, whole, without
  walking them, and a thread looks in the pool before it asks C for a new chunk. It takes at most 64 blocks of the
  size that it needs and leaves the rest: a thread that took a whole list for one block starved the other, and the program grew without end (#554). Each message has the number of its
  bytes with it, which `handOver` adds up. 300,000 messages of seven blocks one way: the program has 2 MB at most, and 122
  MB without the pool.
- **The end of a thread** gives its free lists, and what is left of its chunk, to the pool. Chunks are never
  given back to C, as now.

Large blocks come from `malloc`, which may be freed by another thread.

### Constants

In a program with threads, a constant without a `ref` or a function in it is built once for all threads, and frozen.
Each thread has its own two words for it, as before, so a use costs nothing more than in a program without threads. Only
the first use in each thread goes to the shared word of the constant, under the lock of the runtime
(`rt_const_begin`): the first thread builds the value, without the lock, and another that needs it sleeps until it
is there. Nobody lets go of it. Those with a function count as having a `ref`, as a lambda may keep one.

**Can it hang?** There is no lock around the building, but a state per constant, so a constant may use another, and
may be built by threads that need others. What can't work is one that waits for a thread which needs that same
constant. `E0312` finds that when the program is compiled if the constant names itself, not when it does so
through routines. In one thread that runs out of stack (`P0013`). Through other threads it is a panic, `P0015`, with the name of the
constant, and never a silent hang: before a thread
sleeps, for a constant or for the end of a thread (`joinThread`), the runtime follows who waits for whom (`rt_waits`),
under the lock, and panics if that comes back to the thread itself. Both orders are found, and circles through more
constants and threads. It only panics for a real circle: a thread that just takes long is waited for.

**A panic while it is made**, caught by `calm`, sets the shared word back to 0 and wakes those that wait, so that the next one makes it
again. For that the word after it links the constants that a thread is making, the last one first in the thread's word `making`, and
`rt_calm` takes off those that came after it began (#539).

For the waits of `Workers` (step 8) this has to be joined with "every thread sleeps": a thread that sleeps for a
constant counts as asleep, and `awaited()` while a constant is built waits for any thread of its group, not for one.

A constant with a `ref` or a function is built by each thread at its first use and let go of at that thread's end.
A `const record` with a `destroy` then has one per thread.

## Threads

Built: `startThread` and `joinThread` of `WorkerRuntime`.

- Linux: `pthread_create` with a stack of 8 MB, as the main thread has, and 64 KB of guard below it. Only what is used
  takes memory. Windows: `_beginthreadex`, 8 MB reserved, with Windows' own guard page.
- A thread starts with the signals blocked, all but those for a fault of its own, so that `Signals` and the program's end
  stay with the threads that were there.
- If the system has no thread left, `startThread` gives null, and what was handed over is still the caller's. `jobs` can
  then go on with the threads that it has.
- **Stack overflow.** The thread sets up what `rtGuard` does now for the program: its own `sigaltstack`, or
  `SetThreadStackGuarantee`. Without one the thread is killed by signal 11; with one it is our panic. Tried.
- Starting and joining one, eight at a time, takes 31 us, without the eventfd that `Workers` adds. So
  a job shouldn't be smaller than about a millisecond, and the threads of a group are kept.
- A group starts a thread when a job is added, no thread is free and there are fewer than `atOnce`.
- The thread gets a name (`pthread_setname_np`), from the place where it was started, for gdb and `top`.

## Handing a value over

Built: two routines of `std/WorkerRuntime.pst`, which work on a value through its descriptor, as releasing does:

- `handOver` lets the sender's thread take a value out of its heap. A block with count 1 moves. A shared one
  is copied, with what is in it. A block in data stays where it is, and so does a frozen one. A list of numbers is
  one block, so any size of it moves at once. The message is a block with the value and the number of its bytes: it
  has a descriptor, so `letGo` can let any message go.
- `takeOver` makes it the receiver's. In a release build it only adds up the bytes, for the pool.

The walk doesn't recurse: it links the blocks through their count words, as a deep value would overflow the
stack. What the message itself refers to twice is copied but for the last time, when its count is 1. In a debug
build the blocks leave the sender's list of live blocks and join the receiver's. In between they are linked to the
message alone, so a message that is lost is in no leak report: `Workers` has to let go of what is left in a line.

| per block, of 100,000 records with a text and a list | ns |
|---|---|
| walked and moved | 6 |
| copied, as it was shared | 50 to 60 |
| frozen | 7.5 |

**What moves is what nobody else has**, so it depends on how a value gets to `handOver`:

- `handOver(job())` moves the answer. That is how `jobs` has to be written: the answer mustn't be in a variable first.
- `handOver(x)` copies, even if `x` isn't used again, as the variable still has it at that time. `send(message)` is
  such a routine: it borrows `message` from its caller, so whatever is sent is copied once, also what
  was made for it. At 50 ns a block that is less than the waking of a thread for a small message. For a large one
  the compiler could let go of a variable at its last use before such a call; not needed before step 7 shows it.

**A second hold on a resource** (decided 2026-12-19, built 2026-12-25): the descriptor of a box of a resource record has a word for
its `duplicate` (`DTwin`), beside that for its `destroy`. The walk calls it instead of copying or moving the box, puts the box it
gives in its place, and lets go of the old one. That box has to be new, with a count of 1 and no weak references, or it is a panic
(`P0017`), as two threads would count it. A connection that nothing else refers to is duplicated too, and the first one then
closed: moving it would leave its weak references behind.

A megabyte of bytes is copied in 44 us if it is shared, and moves by one look at its count if not.

A lambda is a block with what it captures, so it goes the same way. A large list that a lambda of each
job captures is copied for each job, as the main code still has it. The guide says so: give a job only its part.

### What the compiler checks

Built, in step 6. `Sendable` was there (SPEC §4.10), with one fault: a function type counted as `Sendable`, though
the lambda may have captured a `ref`. Now **a function value isn't `Sendable`**. Then a message can't hold a
function, and `jobs` and `worker` need another way to take one. That is a directive for a parameter, in `System`:

```pascal
{ For a function that goes to another worker or job: a lambda there may only keep what is
  `Sendable`. The compiler reads it. }
export directive[parameter] sendable
```

The argument for such a parameter must be a lambda or a top-level routine, written there. The compiler looks at
what the lambda captures. A variable that holds a function is an error, as what it captured can't be
seen, but for a parameter that is `sendable` itself. The messages, with numbers from SPEC §16.3:

| code | text |
|---|---|
| `E0839` | this lambda keeps 'cache', which can't go to another worker: it is a ref Cache |
| `E0839` | this lambda keeps 'page', which can't go to another worker: Page has the field 'cache', a ref Cache |
| `E0840` | write the lambda or the name of the routine here: what the function in 'f' keeps can't be seen |
| `E0840` | 'start' takes a 'sendable' function, so it can only be called: as a value, nothing would see what that function keeps |
| `E0700` | Tile can't go to another worker: it has the field 'box', a ref Box |
| `E0700` | a 'frozen let' can't hold Tile, which can't go to another worker: it has the field 'box', a ref Box |
| `W0816` | a 'frozen let' is never freed, so in this loop 'presets' takes new memory each time; load it once, before the loop |

A routine also doesn't fit a trait's where its parameter is `sendable` and the trait's isn't, as a call through the
trait would go around the check.

## The line

A line is a block of C's memory, so that no heap owns it: a lock, a ring of messages, how many there is room for,
who sleeps on it, whether it is closed or stopped, and how often it was used.

- **A lock, not a ring without locks.** A message costs 0.75 to 5 us one way, and 6 to 8 us there and back.
  Nearly all of that is the system waking a thread. A ring without a lock could save little of it (a guess, not
  measured), and is hard to get right.
- **Sleeping.** Each thread has one semaphore (an event on Windows), on which it sleeps wherever it waits. Who
  changes the line takes the sleeper from it and wakes it. There is no condition variable: our programs have no
  versions of symbols, so glibc gives them its oldest `pthread_cond_wait`, which the race finders don't
  understand. It is also what #354 needs: a task sleeps in the same place.
- **Full.** A worker sleeps until there is room. For the owner the ring grows. In a debug build one line on
  standard error, once, when an owner has more than 10,000 in it. The line of jobs doesn't warn, as any number
  may be added.
- **A source for `wait`.** The first call of `source()` makes an eventfd (an event on Windows), which is readable just as
  long as the line has something or has ended. A line whose source nobody asks for pays nothing.
- **`stop`** sets a word that `stopping()` reads, wakes the thread if it sleeps, and writes to an eventfd of the
  worker, if one was asked for. The waits of std watch that one too. It is never reset. `stopping()` reads the word under
  the lock of the worker, so the passes of the IR can't reuse an earlier read.
- **A `Sender`** is the address of a line and how often that line was used, two numbers. So it is `Sendable` and
  needs no count. Memory of a line is used again but never freed, so a `Sender` that is too old sees another
  number and gives `Err(Stopped)`. A `Receiver` holds a `ref`, so the compiler keeps it in its worker.

**When a group or a worker goes** (its last copy): set stop, let go what is in line, wake, join, then let go what
nobody read, and give back the line. Locals go last to first, so a group that feeds a worker and was made after it
ends first.

**The answers of jobs** have room for 64, by point 5, unless question 4 is answered with no limit. With the limit, a
program that reads something else first can hang.

The model of this in C (the line, the heaps, the pool) was clean under ThreadSanitizer, helgrind and drd, and so is the
line itself under the last two.

### Waiting for each other

Built, in the runtime (`rt_sleeps` and `rt_stuck` of `Emit`), as constants and the end of a thread are waited for there. Before a
thread sleeps without an end it says which thread could wake it:

| it waits | who could wake it |
|---|---|
| for a message to a worker | the owner, or any thread once `sender()` was called |
| for what a worker sends | the worker, or any thread once its `Sender` may have gone elsewhere |
| for the answer of a job | each thread of its groups |
| for room in a line | the one that reads it |
| for a constant, for the end of a thread | that thread |

In the first four the one that started it could too, by `stop`. If all that could wake it sleep, and all that could wake
those, and so on, none will ever go on: the panic `P0015`, with where each of them waits. The last thread that ends looks too,
for the main code. What isn't such a sleep (`wait`, `pause`, a C library) counts as awake, so a program that goes on is never
ended by this, but one with a thread that just waits outside isn't found.

- **When a `Sender` may have gone elsewhere.** A worker's own thread has it first. It gives it away at the earliest when it starts
  a job or worker, or sends something to another line. If its messages can have a `Sender` in them (`mayHold`, which
  the compiler answers from the type), it counts as given away from the start.
- Who sleeps while that changes is woken, and sleeps again with more that could wake it.

## Panics, the end, leaks

Built.

- **The first panic wins.** It sets a word (`rt_claim`); a thread that panics after it sleeps. It writes its text, then the
  line `in a job added at Main.pst:14` or `in a worker started at Main.pst:12`.
- **How the program ends.** A panic, and `halt` with other threads running, end with `_exit`, not `exit`: the
  functions that C runs at `exit` would meet threads that still use what they free. What a C library wrote with
  `printf` and didn't flush is then lost. `writeln` writes at once, so nothing of ours is.
- At the normal end no thread runs any more, as the main code's groups and workers are gone by then.
- **Leaks** are counted per thread, when it ends, after its constants went. One report, exit code 70, as now.
- `defer` and `destroy` run in a thread as anywhere, as a stop is an `Err` that goes up through `try`.

## The other units

What is said here of C's libraries comes from their documentation and our bindings. `Gtk`'s waking was tried, and in step
11 the libraries that a job may use: 3000 jobs, eight at once, gave what plain calls give, and helgrind saw 24 of them.
It found nothing but in cairo, GLib, fontconfig, librsvg and libcurl, whose atomic counts and locks it doesn't know.
What is installed here says nothing on threads for cairo, gumbo, md4c, libarchive, librsvg's handles and gexiv2, so there
our bindings and that test are all there is. Not tried: libsecret and GeoClue, which need a desktop.

| unit | with threads |
|---|---|
| `Signals` | New threads start with all signals blocked but those of faults, so a signal goes to the main thread. `interceptSignals` in a worker is an `assert` that fails: it would miss them (done). |
| `Processes` | `fork` copies only the thread that calls it, and another may hold the lock on Pasthon's or C's memory. So all that the child needs is made before `fork` (done, with step 12), but for `setenv`, whose memory glibc keeps usable in a child. It ends with `_exit`, and sets the signals free since #370. A stop ends the child with `SIGTERM` (Windows: `TerminateProcess`), and `run` gives an `Err` once it has ended. A child that ignores `SIGTERM` is waited for. What the child started itself gets no signal. |
| `Sources` | `wait` also watches the stop of its worker, and gives `Err(Stopped)`. Windows can wait for 64 things, so it keeps one for that. |
| `Net`, `Terminal` | Their own wait also watches the stop, and gives an `Err` with a text. `lookup` can't be broken off, so nor can that of `connect`. |
| `Prompts` | A question ends at a stop as if it was given up: `None`. Off a terminal it reads a whole line, which can't be broken off. |
| `Files`, `IO` | Reading and writing, also `readln`, can't be broken off. |
| `Env` | `getpwuid` gives memory that all threads share: `getpwuid_r`. `setenv` isn't safe beside threads; std only calls it in a child. |
| `IO` | Each `writeln` is one `write`, so lines don't mix, but for a partial write to a pipe. |
| `Gtk`, `Gdk` | Only the main thread, says GDK's documentation. A `Ui` holds `ref`s, so the compiler keeps it from a job. Making one there, and `setRightToLeft`, the only routine that calls GTK without a `Ui`, is an `assert` that fails. `ui` sets C's locale, for all threads, so it comes before the first job. |
| gdk-pixbuf | Any thread, with each pixbuf in one: it leaves out loaders that aren't marked as safe for that. `decodePixels`. |
| `Cairo`, `Rsvg` | Any thread, with each surface, image and drawing in one, which the `ref`s see to. |
| `Curl` | One `Transfers` per thread, which the compiler sees to. `fetch` in a job ends at a stop, with curl's code 42; its name lookup may be finished first. It already asks curl for no signals. Its set-up at the first use is safe if it has the feature `threadsafe`, as here. |
| `Sqlite` | A `Database` is a `ref`, so it stays in its thread. Two threads each open one. |
| `Gexiv2` | `gexiv2_initialize` must have run before a second thread uses it: it is a constant, which is built once for all threads. |
| `LibXml2` | Its place for errors is per thread. |
| `Geos` | Uses the reentrant calls, with a context for each geometry that is read or made. |
| `Icu` | Any thread: `u_init` isn't needed for that (`uclean.h`). Each call opens what it uses. |
| `Pcre2` | Has no state of its own (`pcre2api`). A `Regex` is a `ref`, so a constant one is compiled in each thread. |
| `LibArchive` | Any thread. Its names need the locale `C.UTF-8`, which `setlocale` gave to all threads: now `uselocale`, for its own. |
| `Collation` | Any thread. `useLocale` is for all of them, so it comes before the first job. |
| GLib's main context (`GeoClue`, `Gio`) | Only the main thread, as `Gtk`. `locate` in a job is an `assert` that fails. |

**GTK's loop.** `wait([ui.source(), files.source()])` works as it is: with a thread that wrote to an
eventfd, all 200 wakes came through, after 27 us on average and 1.6 ms at worst. A dialog runs a loop of its own,
in which the program doesn't come back to its `wait`, so answers wait until it is closed. That is so today for
everything else in `wait`. Not tried: dialogs, and Windows.

A picture is a `ref Image`, so a job can't give one. It gives `Pixels` (`Cairo`): width, height and a `List[Byte]` in
cairo's own format. `decodePixels` of `Gtk` makes it and `image(pixels)` of `Cairo` takes it. A picture of 256 by 256
takes 1.2 ms with `decodeImage`, and 1.55 ms in this way. A hundred of them in four jobs took 39 ms instead of 120.

## The unit `Workers`

The declarations, without the private fields and the bodies. They pass `pst check` in a stand-in unit, with one rule added
to the compiler (the overloads, below). `System` has `Stopped`, beside `Done`, as `Sources` and `Net` need it
too, and `sendable`.

```pascal
unit Workers

{ Several things at once. Workers do jobs: a job ends and gives one answer, a worker stays and
  takes messages. They share nothing with the rest of the program. What goes to them and comes
  from them is a value of its own (SPEC §11.2).

  ```pascal
  let loads := jobs[Tile](atOnce: 8)
  for t in missing do loads.add(() => load(t))
  for tile in loads.awaited() do map.show(tile)
  ```

  One answer and done? A job. Does it live on, or give many? A worker. }

uses Sources

type
    { A group of jobs that each give a `T`, made with `jobs`. When the last copy of it goes, the
      jobs that run are asked to stop, and the program waits until they have ended. }
    export Jobs[T] = record

    { A worker that takes messages `In` and sends messages `Out`, made with `worker`. When the last
      copy of it goes, the worker is asked to stop, and the program waits until it has ended. }
    export Worker[In, Out] = record

    { A `Worker` whose procedure can fail with an `E`. Its messages are read with `try for`. }
    export FallibleWorker[In, Out, E] = record

    { Where a worker puts its messages, or another sends messages to it. It can be sent to other
      workers and kept by their lambdas. }
    export Sender[T] = record

    { Where a worker gets its messages: `for c in commands do`. It stays in its worker. }
    export Receiver[T] = record

    { What a worker takes that takes nothing: there are no values of it. }
    export NoMessages = record

    { What `ready` and `awaited` go through. }
    export Messages[T] = record

    { The same for a worker that can fail. }
    export FallibleMessages[T, E] = record

{ ---------------------------------------------------------------------- jobs }

{ A group for jobs that each give a `T`. It does `atOnce` of them at a time; the others wait in
  line, and begin in the order in which they were added. }
export function jobs[T: Sendable](atOnce: Integer := 1): Jobs[T]
    requires atOnce > 0

{ Adds a job. It never waits. }
export procedure add[T: Sendable](self: Jobs[T], sendable job: function(): T)

{ The answers that are there now, perhaps none. It never waits. }
export function ready[T](self: Jobs[T]): Messages[T]

{ Each answer as it comes, until all jobs that were added are done and read. }
export function awaited[T](self: Jobs[T]): Messages[T]

{ Asks the jobs that run to stop. Those in line never start. }
export procedure stop[T](self: Jobs[T])

{ Ready when there is an answer to read, or when all jobs are done. }
export function source[T](self: Jobs[T]): Source

{ ------------------------------------------------------------------- workers }

{ Starts a worker that does `run`, which takes messages and sends messages. Each of its lines has
  room for `room` messages: who sends to a full one waits, but for the owner. }
export function worker[In: Sendable, Out: Sendable](
    sendable run: procedure(Receiver[In], Sender[Out]): Err[Stopped],
    room: Integer := 64,
): Worker[In, Out]

{ Starts a worker that only sends messages. With a lambda, write what it sends:
  `worker[Tile](out => scan(directory, out))`. }
export function worker[Out: Sendable](
    sendable run: procedure(Sender[Out]): Err[Stopped],
    room: Integer := 64,
): Worker[NoMessages, Out]

{ Starts a worker that takes and sends messages, and can fail. }
export function worker[In: Sendable, Out: Sendable, E: Sendable](
    sendable run: procedure(Receiver[In], Sender[Out]): Err[E],
    room: Integer := 64,
): FallibleWorker[In, Out, E]

{ Starts a worker that only sends messages, and can fail:
  `worker[Tile, ScanError](out => scan(directory, out))`. }
export function worker[Out: Sendable, E: Sendable](
    sendable run: procedure(Sender[Out]): Err[E],
    room: Integer := 64,
): FallibleWorker[NoMessages, Out, E]

{ Sends `message` to the worker. It never waits, however many are in line. If the worker has ended,
  the message is let go. }
export procedure send[In: Sendable, Out](self: Worker[In, Out], message: In)

export procedure send[In: Sendable, Out, E](self: FallibleWorker[In, Out, E], message: In)

{ A `Sender` to the worker, for another worker or a job. It waits when the line is full. }
export function sender[In, Out](self: Worker[In, Out]): Sender[In]

export function sender[In, Out, E](self: FallibleWorker[In, Out, E]): Sender[In]

{ Says that no more messages come: the worker's loop ends after the last one. }
export procedure close[In, Out](self: Worker[In, Out])

export procedure close[In, Out, E](self: FallibleWorker[In, Out, E])

{ Closes the worker when all jobs in `after` are done: for a worker that they feed through its
  `sender`, while the owner reads what it makes. }
export procedure close[In, Out, T](self: Worker[In, Out], after: Jobs[T])

export procedure close[In, Out, E, T](self: FallibleWorker[In, Out, E], after: Jobs[T])

{ Asks the worker to stop. Each wait in it ends at once with `Err(Stopped)`. }
export procedure stop[In, Out](self: Worker[In, Out])

export procedure stop[In, Out, E](self: FallibleWorker[In, Out, E])

{ The messages that are there now, perhaps none. It never waits. }
export function ready[In, Out](self: Worker[In, Out]): Messages[Out]

export function ready[In, Out, E](self: FallibleWorker[In, Out, E]): FallibleMessages[Out, E]

{ Each message as it comes, until the worker has ended and its last one is read. A worker that
  failed gives its error after that. }
export function awaited[In, Out](self: Worker[In, Out]): Messages[Out]

export function awaited[In, Out, E](self: FallibleWorker[In, Out, E]): FallibleMessages[Out, E]

{ Ready when there is a message to read, or when the worker has ended. }
export function source[In, Out](self: Worker[In, Out]): Source

export function source[In, Out, E](self: FallibleWorker[In, Out, E]): Source

{ --------------------------------------------------------------- in a worker }

{ Sends `message`. Waits while the line is full, and gives `Err(Stopped)` if this worker was asked
  to stop, or if nobody will read the line any more. }
export procedure send[T: Sendable](self: Sender[T], message: T): Err[Stopped]

{ The messages that are there now, for a worker that also does something else. }
export function ready[T](self: Receiver[T]): Messages[T]

{ Ready when there is a message, or when no more come. }
export function source[T](self: Receiver[T]): Source

{ The next message, for `for`. `None` when no more come, or if this worker was asked to stop. }
export function next[T](var self: Receiver[T]): Option[T]

export function next[T](var self: Messages[T]): Option[T]

export function next[T, E](var self: FallibleMessages[T, E]): Result[Option[T], E]

{ Waits `milliseconds`. }
export procedure pause(milliseconds: Integer): Err[Stopped]

{ Whether this job or worker was asked to stop: for one that computes long without a wait. In the
  main code it is always false. }
export function stopping(): Boolean

{ How many threads the machine runs at once: for `atOnce` of jobs that compute. }
export function coreCount(): Integer
```

Not in the twelve points, and so to be asked (below): `FallibleWorker`, `close(after:)`, and `ready` and `source` of
a `Receiver`.

### What the compiler supplies

`jobs` and `worker` can be plain Pasthon. They need these, which a program can't write itself (`external "pst"`):

| routine | does |
|---|---|
| `handOver[T](value: T): Pointer` | takes `value` out of this thread's heap, in a block of its own (built) |
| `takeOver[T](message: Pointer): T` | makes it this thread's (built) |
| `letGo(message: Pointer)` | lets a message go that nobody will read, whatever its type (built) |
| `freeze[T](value: T): T` | `value`, not counted from now on: what `frozen` is built on (built) |
| `startThread(run: Pointer, place: Integer): Pointer` | starts a thread that calls the `procedure()` in `run`, which `handOverRun` made (built) |
| `joinThread(thread: Pointer)` | waits for its end (built) |
| `ownWord(): Pointer` | a word of this thread, which points to what `Workers` has for it: its semaphore, its stop (built) |
| `sharedWord(): Pointer` | a word of the program, which points to what it has for all: the lines to use again (built) |
| `isDebugBuild(): Boolean` | for the warning about a long line (built) |
| `callerPlace(): Integer` | where the program called std, for the trace (built) |
| `sleeps(waker, reason)`, `rouse(thread)` | who sleeps, and who could wake it; the panic `P0015` (built) |
| `thisThread()`, `doesJob(place)` | this thread, and the job that it does, for a panic (built) |
| `isMainThread()` | whether this is the main thread, for `Gtk`; in a unit of its own, `MainThread`, as a program that uses `WorkerRuntime` counts as one with threads (built) |
| `mayHold(example, part)` | whether a type can have another in it, such as a `Sender` (built) |

What starts and ends a thread (the signal stack, the constants, the leaks, the pool) is in `Emit`, inside
`startThread`. The lock, the semaphore and the eventfd are plain calls of C in `WorkerSystem.pst` and
`WorkerSystem.windows.pst`, which `Workers` uses and no program should. So a program could write its own `Workers`,
but only by being `unsafe`.

### Two changes in the compiler for the overloads

`worker` has four forms: with and without messages in, and with `Err[Stopped]` or `Err[E]`.

- `worker(serve)` with a procedure that gives `Err[Stopped]` fits both of the last, and was `E0510`. Since step 6:
  **of two overloads that fit, the one goes first whose calls the other would all take too** (SPEC §6.7). It decides
  only between two that were ambiguous before, and also decides `awaited` and the others for the two types of worker.
- A lambda as `worker(out => scan(directory, out))` gives `E0511`, as nothing says what `out` is. The type has to be
  written: `worker[String](out => ...)`, as `jobs[Tile]()` has it too. That works today.

## Examples

All five pass `pst check` with the stand-in unit. `Both` and `Feeding` need the rule above.

**Loading files with jobs.**

```pascal
program Loading

uses IO, Files, Paths, Env, Strings, Workers

type
    Counted = record
        file: String
        lines: Result[Integer, String]

function countLines(file: Path): Result[Integer, String]
    let f := try open(file)
    return Ok((try f.readAll()).toLines().length())

function counted(file: String): Counted
    return Counted(file: file, lines: countLines(path(file)))

let counts := jobs[Counted](atOnce: 4)
for file in args() do counts.add(() => counted(file))
for c in counts.awaited() do
    case c.lines of
        Ok(n): writeln("{c.file}: {n}")
        Err(e): writelnError("{c.file}: {e}")
```

**A worker with messages both ways.**

```pascal
program Both

uses IO, Strings, Workers

type
    Command = Add | Report
    Add = record
        word: String
    Report = record

    Answer = record
        word: String
        count: Integer

{ Keeps the counts, and gives them when it is asked. }
procedure count(commands: Receiver[Command], answers: Sender[Answer]): Err[Stopped]
    var counts: Map[String, Integer] := [:]
    for c in commands do
        case c of
            Add(a): counts[a.word] := counts.getOr(a.word, 0) + 1
            Report:
                for word, n in counts do try answers.send(Answer(word: word, count: n))

let counter := worker(count)
for word in "to be or not to be".split(" ") do counter.send(Add(word: word))
counter.send(Report)
counter.close()
for a in counter.awaited() do writeln("{a.word}: {a.count}")
```

**A scan**, which only sends, and can fail.

```pascal
program Scan

uses IO, Files, Paths, Workers

type
    Unreadable = record
        directory: String
        reason: String
    ScanError = Stopped | Unreadable

{ Sends each file in `directory` and the directories in it. }
procedure scan(directory: Path, out: Sender[String]): Err[ScanError]
    let names := case directory.listDirectory() of
        Ok(all): all
        Err(e): return Err(Unreadable(directory: directory.toString(), reason: e))
    for name in names do
        let entry := directory.resolve(name)
        if entry.isDirectory() then
            try scan(entry, out)
        else
            try out.send(entry.toString())

procedure show(directory: Path): Err[ScanError]
    let found := worker[String, ScanError](out => scan(directory, out))
    try for file in found.awaited() do writeln(file)

if show(path(".")) is Err(e) and e is Unreadable(u) then
    writelnError("{u.directory}: {u.reason}")
```

**A feeder**: jobs that feed a worker. `close(after: feeders)` is needed here. With a loop over `feeders.awaited()` first,
the searcher's line of answers fills up, so it waits, so the feeders wait, so the loop never ends. The answers of
the feeders are read last, so there must be room for all of them (question 4).

```pascal
program Feeding

uses IO, Files, Paths, Env, Strings, Workers

type
    Found = record
        line: String

{ Sends the lines of `file`. It waits when the searcher can't keep up, so a large file doesn't
  fill the memory. }
procedure feed(file: String, lines: Sender[String]): Err[String]
    let f := try open(path(file))
    for line in (try f.readAll()).toLines() do
        if lines.send(line) is Err(_) then return

procedure search(lines: Receiver[String], found: Sender[Found]): Err[Stopped]
    for line in lines do
        if line.find("TODO") is Some(_) then try found.send(Found(line: line))

let searcher := worker(search)
let feeders := jobs[Result[Done, String]](atOnce: 2)
let lines := searcher.sender()
for file in args() do feeders.add(() => feed(file, lines))
searcher.close(after: feeders)
for f in searcher.awaited() do writeln(f.line)
for fed in feeders.awaited() do
    if fed is Err(e) then writelnError(e)
```

**A program with a window.**

```pascal
program Window

uses IO, Files, Paths, Env, Strings, Sources, Workers, Gtk from "lib/gtk3"

type
    Opened = record
        file: String
        text: Result[String, String]

function read(file: String): Opened
    return Opened(file: file, text: readText(path(file)))

function readText(file: Path): Result[String, String]
    let f := try open(file)
    return f.readAll()

let ui := ui(offscreen: false).value()
let win := ui.window("Files", width: 400, height: 300)
let box := ui.column(spacing: 4, margin: 8)
ui.put(win, child: box)
ui.show(win)

let files := jobs[Opened](atOnce: 4)
for file in args() do files.add(() => read(file))

var open := true
while open and wait([ui.source(), files.source()]) is Ok(_) do
    for e in ui.poll() do
        if e.kind = EventKind.Quit then
            open := false
    for f in files.ready() do
        let size := if f.text is Ok(t) then "{t.byteLength()} bytes" else "can't be read"
        let line := ui.label("{f.file}: {size}")
        ui.put(box, child: line)
        ui.show(line)
```

## The steps

Each can be merged by itself, and the suite passes after each. Sizes are guesses, in lines without tests.

| | step | size | risk |
|---|---|---|---|
| 1 | Children of `Processes` start with the signals free: done, #370 | 15 | low |
| 2 | The words of a thread go into thread-local data: done | 250 | middle: real Windows |
| 3 | Blocks in data aren't counted in programs with workers, nor in debug builds: done | 80 | low |
| 4 | Handing over, and freezing: done | 400 | high: the heart of it |
| 5 | Starting and ending threads, the pool, overflow, leaks, constants once: done | 400 | high |
| 6 | The compiler: `Sendable`, `sendable`, the overloads, `Stopped`, `frozen`: done | 250 | low |
| 7 | `Workers` on Linux: done | 700 | high |
| 8 | Panics with their place, and waiting for each other: done | 200 | middle |
| 9 | Windows: done, but for a real one | 250 | middle |
| 10 | A stop ends the waits of std and lib: done | 300 | middle: ports change |
| 11 | `Gtk`, pictures as values, the other libraries: done | 200 | low |
| 12 | The guide, SPEC, our own code: done; the trial on a fresh AI | text | low |

**2.** `X86`, `Elf`, `Pe`, `Emit`, and `ThreadWord` in the IR. Case build.own-words starts threads from Pasthon, on both
platforms. It wasn't run on a real Windows. The routines of the table above, which the compiler supplies, come with
the steps that build them, so the release for step 10 has to have those.

**3.** `Layout`, `Machine`, `Emit`. No unit declares `startThread` yet, so for now only debug builds do it, and release builds
with the switch `threads` of `PST_IR`. The suite passes with that too, but for `bootstrap`, which compares the compiler with one
built without it. drd finds nothing in the debug build of build.own-words.

**4.** `Lower`, `Emit`, and the new unit `std/WorkerRuntime.pst`. Case build.messages does it in one thread with each kind
of type, shared and not, deep and large, and lambdas with what they keep, and then with threads of the system, which read
frozen words together. memcheck and drd find nothing in it. The random programs whose seed ends in 1 or 5 hand values
over and freeze them, all types but those with a `ref` or a function.

**5.** `Emit` (its part "threads"), and `built` in `Lower`. `startThread` has no parameter for the stop, as the function that
`Workers` hands over can put that in the thread's own words. Case build.threads, on both platforms: eight threads that
share constants and give back messages; what ends the program from a thread; messages that go one way; and how the
compiler sees that a program can start threads, by the count of a text in its data. Debug builds check in each count
that the block is this thread's: `P0016`, a fault of ours. memcheck (with its leak check), drd and helgrind find nothing
in it. Wine can't show the stack overflow in a thread, as it can't in the main one: the job on a real Windows
does (tests/windows), with the other programs of the case.

**6.** `Typecheck`, `Parser`, `System`. Cases check.sendable, check.special-overloads and build.frozen. As a function isn't
`Sendable`, `WorkerRuntime` has `handOverRun` and `takeRun` for the one that a thread runs; what it keeps is up to the
`sendable` parameter of the routine that calls them. `frozen` is
`directive[let] frozen` since v0.17, which knows that kind, builds the compiler.

**7.** `std/Workers.pst` has the types and routines, `WorkerLines` the line and how a thread sleeps, `WorkerSystem` the
calls of Linux. The limit on the answers of jobs (question 4) is the constant `AnswerRoom`. `close(after:)` isn't there. Case build.workers
does all of it with answers that are known. Its `Long.pst` makes, uses, stops and drops groups and workers at random moments, for
as many rounds as it is given; the case does five. drd, helgrind and memcheck find nothing in it, so the model of the
line in C isn't kept: they check the line itself. Where threads start threads, as in
`Jobs.pst`, helgrind reports glibc's cache of stacks (`get_cached_stack`), as it does for such a program in C. The numbers are under [What it costs](#what-it-costs).

**8.** In `Emit` and `WorkerLines`. `Ends.pst` and `Stuck.pst` of case build.workers have each panic, each circle, and programs that only
look stuck.

**9.** `WorkerSystem.windows.pst`: an `SRWLOCK`, a semaphore for each thread, and an event for a source. The cases and the random
programs do it in Wine. tests/windows has the programs of build.workers for the job on a real Windows, which has to pass **before a
release**.

**10.** `WorkerStop` has the part of a thread's record that each unit that waits looks at, apart from `WorkerRuntime`,
which would make every program one with threads. The main code has no such record and pays nothing. `Waits.pst` and
`Fetch.pst` of case build.workers stop each wait. docs/renames-v0.18.md has what changes. In the ports one place breaks: `Watchers.pst` 68 in deflower.
The six others (did 3, deflower 2, tweedehands-zoeker 1) throw the result away, and go on as they are. In std and lib
it is `Curl`, `Prompts`, `Terminal`, `Net` and `OAuth2`.

**11.** Each library has a sentence about threads in its doc comment, which begins with "Threads:".

**12.** docs/language-changes.md: the guide has the question, "Several things at once", and `examples/Duplicates.pst` shows
jobs. Of our own code `tests/Run.pst` runs its cases as jobs, where it started itself again as worker processes. The
other tools have nothing to gain: `Reflect` handles a unit or two, `ApplyFixes` runs the compiler once for a whole
directory, `Rename` and `UnicodeTables` run once per release or less and change one state as they go. Nor have the
libraries: each is called from a job of the program, which knows what can go at once. Left: the trial on a fresh AI.

### What it costs

Release builds, the best of five runs, on the machine with 4 cores of the top of this document (2026-12-19):

| | |
|---|---|
| a message from a worker, while its owner reads | 0.34 us |
| one to a worker and back, with many in line | 0.52 us |
| one there and back, each waiting for the other | 8.2 us |
| a job that does nothing, 1, 2 and 4 at once | 0.62, 0.66 and 1.4 us |
| a group with one job, from `jobs` to its end | 48 us |
| `stopping()` | 21 ns |

Reading and parsing 392 JSON files, 86 MB: 1.54 s in a plain loop, 1.56 s with one job at once, 0.84 s with two and 0.49 s
with four, which is 3.2 times as fast.

### Tools

- **`pst test`** needs nothing: each test is done in the program, and its groups are gone when it ends. A test that
  hangs is ended by `--timeout`, as now.
- **The debugger.** The line information is the same. gdb finds the words through `fs`. Each thread has a name.
- **valgrind.** memcheck works on the program with threads, with no errors. helgrind and drd are of use with
  debug builds once step 3 is there.
- **The random programs** write jobs whose answers are compared with the same calls made plainly, with `atOnce` 1 and 4.
- **Races in our own runtime**: the owner in each debug block finds a block that two threads have, on any run
  that counts it.

## What stays open for #354

- A thread sleeps in one place, on its own semaphore. A task would be set aside there instead.
- What is per thread is reached through `fs`. If a task stays on its thread, that stays right.
- The stop and the semaphore of a worker are a block (`Sleeper`) that `ownWord` points to, not words of the thread itself:
  with tasks they belong to the task.
- The guard and the overflow check ask for the bounds of the stack at one place, so a small stack is possible.
- Nothing in `Workers` names a thread, or gives its number.

## Where the decided points don't fit

1. **Point 1**: `Jobs[T]` and `Worker[In, Out]` can't be resource records themselves, as a generic record can't have a `destroy`
   (`E1107`). They are records around a `ref` to a private resource record. They behave as decided, and a program writes
   `Worker[Command, Event]` without `ref`.
2. **Point 3**: the types come from a procedure with a name, but not from a lambda. `worker(out => scan(directory, out))` has to be
   `worker[String](out => ...)`. Question 1.
3. **Point 10**: `Worker[In, Out]` has no place for the type of the error, which `try for` needs. So a second type,
   `FallibleWorker[In, Out, E]`. Question 2.
4. **Point 8**: `wait` has no `Err` today: it gives a `List[Integer]`. Question 3.
5. **Points 5 and 6 with jobs that feed**: if 64 answers of jobs fill the line of their group, the example of the feeder
   hangs from some 65 files on, as its owner reads the searcher first. Question 4.

Two more don't contradict, but say less than it seems:

- **Point 9** is sure only as long as nobody asked for a `sender()`. After that, only the case that all threads sleep is
  found.
- **Points 1 and 8 together**: an early `return` waits for what runs. If a job is in a slow `lookup` or on a dead disk,
  the `return` waits for that too, and a window stands still meanwhile.

## Questions for the user

**1. Do we write the type with a lambda?** *Decided, 2026-12-19: yes*, `worker[String](out => scan(directory, out))`,
as `jobs[Tile]()` has it. The message for one without it says what to write.

**2. What does a worker that can fail look like?** *Decided, 2026-12-19: one name, `worker`*, and the rule for the whole
language: of two overloads that fit, the one goes first whose calls the other would all take too.
`FallibleWorker[In, Out, E]` only shows where a program writes the type, as in a field.

**3. What does `wait` give when its worker is asked to stop?** Follows from point 8, which is decided: an `Err`. So
`Result[List[Integer], Stopped]`, and a main loop is `while wait([...]) is Ok(ready) do`. One place in the ports breaks
(`Watchers.pst` in deflower); the six others throw the result away.

**4. How does a program feed a worker with jobs and read it at the same time?** Two things are needed for it, or the example of
the feeder hangs. `searcher.close(after: feeders)`, so that the worker is closed while the owner reads it. And no
limit on the answers of jobs that wait to be read: the owner added each job, so it knows how many come. The cost: if a
window reads slowly, answers such as pictures pile up. *Advice: both, and the guide says to add jobs with large
answers a few at a time.* Without them such a program has to use `wait` with two sources.

**5 to 8.** *Decided, 2026-12-19: yes to all four.*

- A worker can look at its own messages without waiting: `commands.ready()` and `commands.source()`.
- The directive is called `sendable`: `sendable job: function(): T`.
- The program panics when all its threads wait for each other, also in a circle of workers.
- A stop ends a child program that a job runs: it gets `SIGTERM`, and `run` gives an `Err`.
