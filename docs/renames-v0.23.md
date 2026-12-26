# From v0.22 to v0.23

What a program has to change to go from release v0.22 to v0.23, and how. It grows with each change
until the release.

`NEW` is the `pst` of v0.23, with its `units/` and `lib/` beside it, as an absolute path. All commands run in the program's own
directory. A program on an older release first goes to v0.22 (docs/renames-v0.22.md).

1. The program checks without errors with v0.22. Commit what it has.
2. `NEW check -r .`, and change what it names (below); `NEW query explain CODE` tells what a code means.
3. `NEW fmt -r .`, and run the program's tests.

## The standard units

- **`System` is divided** (#482) into `System`, `Lists`, `Maps`, `Sets`, `Options` and `Iterators`. Every file has all six without `uses`, so
  most programs change nothing.
- A name that is written after `System::` and is in another of the six now gets that unit: `System::None` is `Options::None`. `NEW check`
  gives `E0100` with the right unit, and a fix for it.
- A unit of the program's own called `Lists`, `Maps`, `Sets`, `Options` or `Iterators` is `E0114`: it needs another name, and so does its file.
- The panic of a routine of std names the new file, `Options.pst:40:15` in place of `System.pst:896:15`. A test that compares such a text has to be
  recorded again.
