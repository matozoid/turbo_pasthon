# Runner

A task runner for the command line: it reads the tasks of a file, and runs those that are out of
date, several at once. It is a sample of how a Pasthon program of some size is written (#388 in
`docs/issues.md`): about 1,800 lines in 12 files, with their tests.

A *task* is a command line with a name. It says which tasks it needs first, which files it reads
and which it makes. A task runs if one of the files it makes is missing or older than one that it
reads, if a task that it needs ran, or if it makes no files at all.

```toml
default = ["test"]

[tasks.compile]
about = "Compiles the program"
run = "cc -o out/hello src/*.c"
inputs = ["src/*.c", "src/**/*.h"]
outputs = ["out/hello"]

[tasks.test]
run = "out/hello --self-test"
needs = ["compile"]
priority = 5
```

## Running it

From this directory, with `pst` for `build/pst` of the repository:

```
pst release Runner.pst -o runner

./runner                       # the tasks of 'default', or all
./runner test --why            # one task and what it needs, with the reason for each
./runner --dry-run
./runner list
./runner graph
```

- `runner [TASK...]` runs the tasks named and what they need. `--file FILE` names the task file;
  without it, it is `runner.toml` in the current directory. Commands run with `sh -c` in the
  directory of the task file, and the files of a task are relative to it.
- `--jobs N` runs N tasks at once; without it, one for each core. Of the tasks that are ready, the
  one with the highest `priority` starts first, then by name.
- What a command writes is caught and printed whole when the task has ended, under a line with
  its name and its command. The tasks are printed in the order in which they would run one at a
  time, whatever ends first: two runs print the same. On a terminal the last line says how far
  the run is and what runs now.
- `--why` says why each task ran, and which were up to date. `--dry-run` runs nothing and says
  what would run. `--times` shows how long each task took.
- A task fails if its command ends with another status than 0, if an input is missing, or if it
  didn't make an output. Then nothing new starts, and what runs ends as it would; with
  `--keep-going` everything runs that doesn't need the failed task. The status is 1.
- Ctrl-C ends the commands that run. The status is 130.
- `runner list` shows the tasks and what would become of each now; `runner graph` what needs
  what, as a tree.
- A mistake in the task file or the command line is said with its place, `runner.toml:12`, and
  the status is 2: a need that names no task, tasks that need each other in a circle, a key that
  no task has.

## Testing it

```
pst test .
```

runs the `test` blocks of the units. They make their directories under `TMPDIR`, run real small
commands in them (`sh -c`, `touch`, `cp`, `sleep`) and take them away. The one in `Commands.pst`
runs every file of `golden/`: a task file, `===`, some command lines, `^^^`, what they print, and
`vvv`. A file without `^^^` gets its expectations written, and
`REGENERATE_EXPECTATIONS=1 pst test Commands.pst` writes them all again. The case `examples.runner`
in `tests/cases` builds the program, runs it on a small project, and stops it with a signal.

It needs `/bin/sh` and `/usr/bin/touch`, so it is for Linux.

## Where to look for what

| What | Where |
|---|---|
| a graph of `ref`s, with `Weak` for the way back, and what to do on an error so that no circle stays | `Graphs.pst` (`Node`, `planned`, `graph`) |
| a `Weak` that gives `None` once its node is gone | `Graphs.pst` (the test "a node goes with its graph") |
| `PriorityQueue` with an order of its own: the plan, and the tasks that wait for a worker | `Graphs.pst` (`readyQueue`, `planned`), `Scheduler.pst` (`start`) |
| workers that stay and take messages: `worker[Request, Report](serve)`, `send`, `ready`, `close`, `stop` | `Execution.pst` (`serve`), `Scheduler.pst` |
| jobs that each give one answer, which says what it is about | `Forecasts.pst` |
| `wait` on several things: a stop, the status line, each worker | `Scheduler.pst` (`runTasks`, `sources`) |
| a `Source` that stops the work: Ctrl-C for the program (`Signals`, `anyOf`), a timer for a test (`after`) | `Commands.pst` (`runChosen`), `Scheduler.pst` (the test "a stop ends the commands") |
| `Processes`: a command with `sh -c`, its output in a file, its status or its signal, ended when its worker is asked to stop | `Execution.pst` (`carryOut`, `endingOf`) |
| unions of errors in a union, made by `try` and taken apart by a pattern in a pattern: `Err(FileError(Unreadable(message)))` | `Tasks.pst`, `Commands.pst` (`load`, `loaded`) |
| patterns in patterns on `Result[Option[...], ...]`: `Ok(Some(reason))`, `Ok(None)`, `Err(message)` | `Execution.pst` (`carryOut`), `Forecasts.pst`, `Reports.pst` (`preview`) |
| a `case` arm that leaves the function: `Err(message): return ...` | `TaskFiles.pst`, `Execution.pst` |
| a union of records, distinct types and a record without fields; an alias for a long type | `Freshness.pst` (`Reason`), `Execution.pst` (`Ending`), `Forecasts.pst` (`Outlook`) |
| `Toml`: a value taken apart with `field`, `keys` and patterns such as `Some(TomlString(text))` | `TaskFiles.pst` |
| `Files` and `Paths`: the time of a file, listing directories, `resolve`, `parent`, a temporary directory with `defer` | `Freshness.pst`, `Patterns.pst`, `Sandbox.pst` |
| a routine that calls itself, with a `var` list that it fills | `Patterns.pst` (`gather`), `Graphs.pst` (`draw`) |
| `Time` and `Clock`: instants compared, a time measured | `Freshness.pst`, `Execution.pst` |
| `Display`: a table, and the line at the bottom of a terminal under what is printed | `Commands.pst` (`list`), `Reports.pst` (`timeTable`), `Scheduler.pst`, `Runner.pst` |
| `Args`: options with defaults, any number of arguments, three command lines | `Commands.pst` |
| a function as a parameter, and a lambda that keeps a `ref` | `Scheduler.pst` (`runTasks`), `Commands.pst` (`shownBy`) |
| `toString` for types of one's own, used by `"{...}"` in other units | `Tasks.pst`, `Freshness.pst`, `Execution.pst`, `Reports.pst` |
| a record with defaults for most fields | `Tasks.pst` (`Task`), `Reports.pst` (`Summary`) |
| text blocks as what a test expects | `Scheduler.pst`, `Graphs.pst` |
| `Snippets` for golden files, with several inputs in one file | `Commands.pst` (`golden`), `golden/` |
| tests with real processes: a slow task, a failing one, one that is stopped | `Scheduler.pst`, `Execution.pst`, `Sandbox.pst` |

## How a run goes

`TaskFiles` reads the file into `Task`s, and `Graphs` makes a node of each, tied to the nodes it
needs. The *plan* is the order of a run with one worker. `Scheduler` starts as many workers as
`--jobs` says. Each takes a task, asks its files whether it has to run (`Freshness`), runs its
command and sends a report (`Execution`). The main code alone knows the graph: it gives a task to
a worker when all that the task needs is done, and prints the reports in the order of the plan
(`Reports`). Only values go to a worker and come back, a task and a report: no worker sees a node.

`--dry-run` and `list` ask the files of every task at once, each in a job (`Forecasts`), and then
go through the plan. They see the files as they are now, so a task whose input another task
would make is said to run "as it needs" that task.

## What it doesn't do

- A command that is stopped is the shell of the task. What that shell started goes on, unless
  the command is `exec program ...`: `Processes` ends one process, not its group (#411). At a
  terminal Ctrl-C reaches them all the same, as the terminal sends it to the whole group.
- The place of a mistake is found by reading the lines of the file for `[tasks.NAME]` and
  `key =`, as `Toml` gives values without their places (#412). A task written another way, as
  `tasks.a.run = "..."`, is read, and a mistake in it has the file's name without a line.
- `runner list` and `runner graph` are words that `Commands` looks for itself: `Args` has
  subcommands or arguments, not both (#413). A task with such a name runs with `runner -- list`.

## Speed

`./bench.sh` times what the runner itself costs: 300 tasks that do nothing (`true`), in 10 layers
of 30, each needing two tasks of the layer before, against `make` on a Makefile of the same graph.
Release build, i5-6500 with 4 cores, best of five:

| | runner | `make` |
|---|---|---|
| one at a time | 465 ms | 252 ms |
| `--jobs 4`, `-j4` | 116 ms | 65 ms |
| `--dry-run`, `list` | 5 ms | |

That is 1.5 ms a task where `make` takes 0.8 ms. Nearly all of it is starting the 300 processes
and waiting for them: the program's own work, reading the file, the graph, the queue and the
messages, is the 5 ms of `--dry-run` and a little more (#411 has the numbers).
