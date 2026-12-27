# From v0.23 to v0.24

What a program has to change to go from release v0.23 to v0.24, and how.

`NEW` is the `pst` of v0.24, with its `units/` and `lib/` beside it, as an absolute path. All commands run in the program's own
directory. A program on an older release first goes to v0.23 (docs/renames-v0.23.md).

1. The program checks without errors with v0.23. Commit what it has.
2. `NEW check -r .`, and change what it names (below); `NEW query explain CODE` tells what a code means.
3. `NEW fmt -r .`, and run the program's tests.

## Names in std and the libraries (#537)

The compiler names every place, as no old form means something else now.

| Unit | Was | Is |
|---|---|---|
| `Files` | `makeDirectory(p)`, `makeDirectories(p)` | `p.makeDirectory()`, `p.makeDirectories()` |
| `Net` | `c.readText()` of a connection: one piece of what comes | `c.readPiece()`. For all that comes: `c.readAll()` |
| `Net` | `c.read(var into, max: n, timeout: 50)`, `c.write(bytes, timeout: 50)` | `timeout: Some(50)`, as the others have it |
| `Pcre2` | `re.replace(text, replacement: t)`: the first match | `re.replaceFirst(...)` |
| `Icu` | `locale(tag)`: an `Option` | `Locale.parse(tag)`: a `Result` |
| `Zlib` | `r.read(count)` of a `GzReader`: a list | `r.read(var into, max: count)`: the number of bytes, 0 at the end. So `copy` takes one |
| `LibArchive` | `mtime` in seconds, as an `Integer` | an `Instant` |
| `Display` | `n.formatDuration()` of seconds, negative for unknown | `d.formatDuration()` of a `Duration`. For an unknown time the program writes its own text |
| `Gtk` | -1 for none in `selected`, `selectedRow`, `selectRow` and `ask` | `None`, and `Some(i)` |
