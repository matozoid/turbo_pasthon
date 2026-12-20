# From v0.17 to v0.18

What a program has to change to go from release v0.17 to v0.18, and how. It grows with each change
until the release.

`NEW` is the `pst` of v0.18, with its `units/` and `lib/` beside it. All commands run in the
program's own directory. A program on an older release first goes to v0.17
(docs/renames-v0.17.md).

1. The program checks without errors with v0.17. Commit what it has.
2. `NEW check -r .`, and change what it names (below); `NEW query explain CODE` tells what a code
   means.
3. Run the program's tests.

## The libraries

- **`wait` of `Sources` gives a `Result[List[Integer], Stopped]`** (SPEC §11.2, §14), as a job or a
  worker that was asked to stop no longer waits. In the main code it is always `Ok`. Where the positions
  are used, the check gives an error:

  | v0.17 | v0.18 |
  |---|---|
  | `while running do` and in it `let ready := wait([...])` | `while running and wait([...]) is Ok(ready) do` |
  | `let ready := wait([...])` in a routine that can fail with `Stopped` | `let ready := try wait([...])` |
  | `if 0 in wait([...]) then` | `if wait([...]) is Ok(ready) and 0 in ready then` |
  | `assert wait([...]) = [0]` | `assert wait([...]) = Ok([0])` |

  `_ := wait([...])` stays as it is, and no message points at it. In the main code that is fine. In a
  loop of a job or a worker it isn't: after a stop it no longer waits, so the loop goes round without
  end. Write `while ... and wait([...]) is Ok(_) do` there.
- **A stop ends more of what a job or worker waits for** (SPEC §11.2). Nothing has to change, but these
  now give an error there where they went on: the waits of `Net` and `readKey` of `Terminal`, with the text
  "the job or worker was asked to stop"; `fetch` of `Curl`, with curl's code 42; `run` of `Processes`,
  which ends its program. The questions of `Prompts` give `None`.
- **`interceptSignals` of `Signals` in a job or a worker is a panic.** Signals come to the main thread only. Call
  it in the main code.
