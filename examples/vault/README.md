# Vault

A backup program for the command line that stores every piece of a file once. It is a sample of
how a Pasthon program of some size is written (#388 in `docs/issues.md`): about 2,700 lines in
22 files, with their tests.

A file is cut into *chunks* where its bytes say so, not every so many bytes, so that a few bytes
put in near the start of a file change one chunk and not all that follow. A chunk is named by the
SHA-256 of its bytes and stored once, compressed, in a *pack* of many chunks. A *snapshot* is the
list of the files of a directory, each with its chunks, its mode, its time and its owner. A second
snapshot of the same files costs a list.

## Running it

From this directory, with `pst` for `build/pst` of the repository:

```
pst release Vault.pst -o vault

./vault init ~/backups
./vault backup ~/backups ~/documents --name monday
./vault snapshots ~/backups
./vault list ~/backups monday
./vault restore ~/backups latest /tmp/documents
./vault verify ~/backups
./vault export ~/backups monday monday.tar
```

- `init REPO` makes a repository. `--chunk KIB` is the usual size of a chunk (64), `--pack KIB`
  the size at which a pack is full, `--level N` how hard to compress.
- `backup REPO DIR` stores a snapshot, named after the time or by `--name`, with a job for each
  core or `--jobs N`. Ctrl-C stops it: the pack that was being written is ended, no snapshot is
  stored, and the next backup finds the chunks that were stored.
- `snapshots REPO` shows the snapshots, and `list REPO SNAPSHOT` what one holds. `latest` is the
  snapshot taken last.
- `restore REPO SNAPSHOT DIR` writes a snapshot into a new or empty directory.
- `verify REPO` reads every chunk and compares it with its name. For damage it says which files
  of which snapshots can't be restored, and ends with status 1.
- `export REPO SNAPSHOT FILE.tar` writes a snapshot as a tar archive. It needs libarchive
  (`libarchive13`) to run.

Only one vault works in a repository at a time: a second one says so and ends.

## Testing it

```
pst test .
```

runs the `test` blocks of the units. They make their directories under `TMPDIR` and take them
away. The one in `Commands.pst` runs every file of `golden/`: some command lines, `^^^`, what they
print, and `vvv`. A file without `^^^` gets its expectations written, and
`REGENERATE_EXPECTATIONS=1 pst test Commands.pst` writes them all again. The case `examples.vault`
in `tests/cases` builds the program, runs it, stops a backup with a signal and damages a pack.

`pst check --target windows .` checks it for Windows. It was not run there: see below.

## Where to look for what

| What | Where |
|---|---|
| an iterator that can fail, over any `InStream`, with a type parameter: `try for chunk in chunks(file)` | `Chunking.pst` |
| an own iterator that walks a directory tree, with `next` and `skip` | `FileTrees.pst` |
| own `InStream`s: a part of a file (`Section`), the bytes of a stored file (`Contents`) | `Packs.pst`, `Contents.pst` |
| an own `OutStream` that is a resource record, with `destroy` | `SafeFiles.pst` |
| a trait with a maker and a routine of `this`; the maker for `List[T]` beside it; `T.read(reader)` | `Records.pst` |
| makers that differ only in what they give, called as `ChunkId.read(...)`, `List[SnapshotEntry].read(...)` | `Ids.pst`, `Snapshots.pst`, `Packs.pst` |
| an enum with fields, and finding a member by one | `Snapshots.pst` (`EntryKind`, `kindOf`) |
| a distinct type as the key of a `Map`, with its own `toString` | `Ids.pst` |
| a resource record for a lock (`tryLock` of `Files`), given up by `destroy` | `Locks.pst` |
| platform files: one unit, a file for Linux and one for Windows | `Owner.*.pst`, `FileExtras.*.pst`, `Tar.*.pst` |
| `external` blocks of a program's own, a C record, `LibC`, `unsafe`, `defer` with a block | `FileExtras.linux.pst`, `Owner.linux.pst`, `Owner.windows.pst` |
| jobs that share nothing: a union as their answer, answers in any order, a limit on how many wait | `Backup.pst` |
| a `Source` that stops the work: a signal for the program, anything for a test | `Backup.pst` (`backup`, `isReady`) |
| `Signals`: Ctrl-C as something to wait on, and raised in a test | `Commands.pst` (`back`), `Backup.pst` (`interruptedBackup`) |
| a function as a parameter with a default, and a lambda that keeps a `ref` | `Backup.pst`, `Restore.pst`, `Commands.pst` |
| a `ref` to what several values see change | `Contents.pst` (`reader`) |
| `Binary`: varints, sized strings, a reader and a writer | `Snapshots.pst`, `Packs.pst`, `Records.pst` |
| `Zlib`: `deflating` and `inflating` as streams, `compress` | `Records.pst`, `Packs.pst` |
| `Hashes` (SHA-256), `Encoding` (hex) | `Ids.pst` |
| `LibArchive`: writing a tar file, reading it back with `try for` | `Tar.linux.pst` |
| `Display`: a progress bar, a table, sizes as text | `Commands.pst` |
| `Args` with subcommands | `Commands.pst` |
| `Time` and `Clock`: instants, a pattern for a date, the time of a file | `Snapshots.pst`, `Vault.pst`, `FileExtras.*.pst` |
| a text block with placeholders | `Repositories.pst` (`toConfig`) |
| `Snippets` for golden files, with a directory made for each | `Commands.pst` (`golden`), `golden/` |
| tests that make a tree, compare two trees and damage a file | `TestTrees.pst`, `Restore.pst`, `Verify.pst` |

## How it is kept whole

Files of a repository are only ever added, each whole or not at all (`SafeFiles`), in this order:
a pack, its index, and at the end the snapshot that refers to their chunks. Whenever the program
stops, what is there is right. A program that is killed between a pack and its index leaves a
pack that nothing refers to, which the next one takes away (`openRepository`).

## Speed

`./bench.sh` makes a tree of 300 MB (4,024 files: 120 MB of random bytes, 180 MB of text) and
times a backup of it into a new repository, in a release build. On an i5-6500 with 4 cores, while
other work kept the machine busy:

| | elapsed | processor time |
|---|---|---|
| 1 job | 33 s | 34 s |
| 2 jobs | 19 s | 35 s |
| 4 jobs | 15 to 28 s, in five runs | 35 to 40 s |
| the same tree again (nothing new), 1 job | 7.5 s | 7.1 s |
| `verify`, `restore` | 11 s, 13 s | |
| for scale: `tar \| gzip -6`, `sha256sum` | 19 s, 1.2 s | 16.6 s, 1.1 s |

Where the time of one job goes (`pst release --profile`, `perf record`): compressing 69% (`Zlib`,
written in Pasthon; `longest`, which looks for a match, alone 36%), SHA-256 8%, cutting chunks
5%, reading and writing files 7%, memory 8%. The program's own thread has 12% of it and the job
88%, so four jobs on a free machine should take 10 s or so. #408 in `docs/issues.md` has the table.

## What it had to work around

Each is a comment where it happens, with the number of its entry in `docs/issues.md`:

- `Files` has no walk through a directory tree (#406): `FileTrees.pst` is written to move into it;
- `Files` can't read or make a symbolic link, set the time of a file, or say who owns it (#407):
  `FileExtras.*.pst` and `Owner.*.pst` declare the C functions themselves;
- `LibArchive` takes a file whole, and names its library for Linux only (#409): `export` has a file
  in memory at once, and on Windows says that it can't;
- an arm of a `case` expression can't do something and then leave (#410): an `if` before the `case`
  asks the same question (`walkTree` in `Backup.pst`, `differences` in `TestTrees.pst`).

On Windows nothing was run: wine 9 has no `icu.dll`, which `Clock` loads, and makes no symbolic
links. `Owner.windows.pst` and `setModified` of `FileExtras.windows.pst` ran there in programs
of their own. Reading a symbolic link on Windows is left out, and says so.
