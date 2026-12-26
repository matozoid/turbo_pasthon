# From v0.21 to v0.22

What a program has to change to go from release v0.21 to v0.22, and how. It grows with each change
until the release.

`NEW` is the `pst` of v0.22, with its `units/` and `lib/` beside it, and `TP` a checkout of v0.22, as absolute paths. All commands
run in the program's own directory. A program on an older release first goes to v0.21 (docs/renames-v0.21.md).

1. The program checks without errors with v0.21. Commit what it has.
2. `NEW check -r .`, and change what it names (below); `NEW query explain CODE` tells what a code means.
3. `NEW fmt -r .`, and run the program's tests.

## The language

- **`this` and `This` are no words of the language any more**, but names like any other: the words are `self` and `Self`. v0.21
  still read the old ones, with warning `W0823`. A routine whose first parameter is called `this` is `E0055` now, once for a file, and
  `NEW run TP/tools/ApplyFixes.pst -- --pst NEW .` writes the new words, as it did with v0.21.
- **`W0824`**, new: `o.value()` after a check that could have given the value (#477). `if o is None then return 0` and then `let n := o.value()` is
  `let n := if o is Some(v) then v else return 0`. ApplyFixes does those where the value has a name already; the others it leaves, and the
  warning names the form. A large program can have some hundreds.
- **`W0825`**, new: the parts of a `for` expression have a comma between them (#488), `for a in xs, b in f(a) do e`, and no `for` of their own.
  The old form still works; ApplyFixes writes the comma, and `NEW fmt` lays out those over several lines.
- **`W0821`** also says it now of what an `Option` or another variant holds (#476): `if o is Some(l) then`, a copy of `l` that is changed and put
  back, is `if o is Some(var l) then`. With a fix.
- **`try` of an `Option` in a test** fails the test on a `None` (#478), so a test needs no `.value()` for it.
- **A `resource record` `R`**: its routines may take `self: R` or `var self: R`, as those of another record do (#328). `self: ref R` stays right, and
  is still needed to keep the reference and where a trait asks for the routine. Nothing has to change.
- **Connections go to workers** (#355): a `ref Connection`, `ref Listener` or `ref UdpSocket` of `Net` can be sent to a worker or go along with a job.
  A resource record of the program's own can too, with `function duplicate(self: R): ref R` in its unit. Nothing has to change, but for a
  `frozen let` in a generic routine whose type is a type parameter: that is `E0700` now.
- **`C` has `lendTo`**, `lend` for a call of C that gives nothing, as `qsort`.

## The standard units

- **`Collections` is gone** (#482): `Deque` is in `Deques`, `PriorityQueue` in `PriorityQueues`, `SortedMap` and `SortedSet` in `SortedMaps`. Put the
  units a file needs in its `uses` in place of `Collections`: `NEW check` names them for each name it doesn't know. What was in it for a list
  (`binarySearch`, `lowerBound`, `upperBound`) and the traits `Collection`, `Sequence`, `Keyed` and `Distinct` need no `uses` any more, so a file that only
  used those takes `Collections` out.
- A type of the program's own called `Collection`, `Sequence`, `Keyed` or `Distinct` that a unit exports gets `W0819` now, and another unit writes it with
  its unit, `Tiles::Sequence`. Another name saves that.
