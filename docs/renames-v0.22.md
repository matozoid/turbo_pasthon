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
