# Edit

A small modal text editor for the terminal, in the manner of vi: normal mode, insert mode and a
command line, counts, operators and motions, undo and redo, search. It is a sample of how a
Pasthon program of some size is written (#388 in `docs/issues.md`): about 2,400 lines in twelve
units, a quarter of them tests, and eleven golden files.

## Running it

From this directory, with `pst` for `build/pst` of the repository:

```
pst release Edit.pst -o edit

./edit notes.txt
./edit --keys ../../tests/cases/examples.edit/change.keys notes.txt --size 50x10
```

- `edit FILE` edits the file on the terminal; a file that isn't there is made by `:w`.
- `edit --keys KEYS FILE` types the keys of the file KEYS, with no terminal, and prints the screen
  at the end, `--size COLUMNSxROWS` big (80x24 without it). A key file is written as vi's help
  writes keys: a character stands for itself, other keys have a name, `<Esc>`, `<Enter>`, `<BS>`,
  `<Tab>`, `<Up>`, `<C-r>`, `<PageDown>`, and `<lt>` is a `<`. Line ends in it are left out:

  ```
  jjdd/plumber<Enter>cwelectrician<Esc>
  :wq<Enter>
  ```

## The keys

| Normal mode | Does |
|---|---|
| `h` `j` `k` `l`, the arrows | a cluster left or right, a line up or down (`j` and `k` keep the column) |
| `w` `b` `e` | to the next word, the start of this one or the one before, the end of this one or the next |
| `0` `^` `$` | to the start of the line, its first non-blank, its end |
| `<C-f>` `<C-b>` | a screen down or up |
| `G` `42G` `gg` | to the last line, to line 42, to the first |
| `/text` `?text`, `n` `N` | search forward or back, again the same way or the other; it goes round at the ends |
| `d` `c` `y` with a motion, `dd` `cc` `yy` | delete, change (delete and insert) and yank: `dw`, `c$`, `y2j`, `dn` |
| `x` `X` `D` `C` `s` `S` `Y` | `dl` `dh` `d$` `c$` `cl` `cc` `yy` |
| `p` `P` | put what was deleted or yanked after the cursor or before it; whole lines below or above |
| `i` `a` `I` `A` `o` `O` | insert before or after the cursor, at the start or the end of the line, on a new line below or above |
| `u` `<C-r>` | undo, redo |
| `:w` `:w FILE` `:q` `:q!` `:wq` `:x` `:42` | write, quit (refused with unsaved changes), quit anyway, write and quit, go to line 42 |

A count before a command or a motion repeats it: `3dw`, `d3w`, `2d3w` (six words), `5j`, `3p`.
In insert mode the keys type, Backspace joins lines, Enter splits them, the arrows move, and
Escape goes back to normal mode. Everything that a command and the insert after it change is one
step of undo.

What it doesn't have: registers by name, `.`, visual mode, marks, regular expressions (a search
is for the text as it is typed), counts on insertions, and wrapping. A file is read as UTF-8 and
written with a line end after each line, also the last; `\r\n` becomes `\n`.

## How the text is held, and what is on the screen

The text is a list of lines (`Buffers.pst`, where its description says why): what such an editor
does goes by line, typing changes one short string however large the file is, and an edit over
many lines builds the list again, a few milliseconds for 180,000 lines.

The cursor steps over grapheme clusters: `e` with a combining accent, a flag, a family of emoji
joined by ZWJ is one step and one `x`. East Asian wide characters and emoji take two columns, a
tab goes to the next stop of eight, a control character is shown as `^A`, and a mark with nothing
before it after a blank (`Cells.pst`). A line longer than the screen isn't wrapped: the whole
screen moves sideways to keep the cursor on it, and a wide character cut by an edge is shown as
blanks (`Screens.pst`, `Editors.scroll`).

## Where to look for what

| What | Where |
|---|---|
| `Terminal`: raw mode, keys, the size, styles, cursor movement, the alternate screen; a screen drawn by the rows that changed | `Terminals.pst`, `KeyNames.pst` (`nameOf`) |
| `Signals`: `WindowChanged` (SIGWINCH) read beside the keys with `wait`, and SIGTERM | `Terminals.pst` (`editOnTerminal`) |
| `Unicode`: grapheme clusters, display widths, `fit` and `pad` | `Cells.pst`, `Screens.pst` (`statusLine`) |
| unions of commands, and nested patterns that take them apart: `Change(Motion(WordForward))`, `Motion(ToLine(_))` | `Commands.pst`, `Editors.pst` (`perform`), `Motions.pst` (`isLinewise`) |
| a parser of keys into those unions, by hand, with counts | `Commands.pst` (`parseKeys`, `parseCommandLine`) |
| function types in records: a key map from keys to actions, with lambdas that take `var` | `KeyMaps.pst` (`KeyMap`, `InsertKeys`) |
| an own `iter` and `contains`: `for line in buffer`, `pattern in buffer` | `Buffers.pst`, `Motions.pst` (`find`) |
| an own `compare` (and `hash`) by two fields, with `compare` of `System` | `Buffers.pst` (`Position`) |
| typed constants: maps from keys to motions and commands | `Commands.pst` (`Motions`, `Simple`) |
| a record with private fields and defaults, made with `History()` | `History.pst` |
| procedures with `Err` whose messages end on the status line | `Editors.pst` (`execute`, `perform`) |
| a walker over clusters and lines, copied to look ahead | `Motions.pst` (`Walker`, `extend`) |
| `Files`: reading and writing the text | `Buffers.pst` (`load`, `save`) |
| `Args` with an option that takes a value | `Edit.pst` |
| `Snippets`: golden files of keys and screens | `Sessions.pst`, `golden/` |
| a test that undoes every command, and one with wide characters and emoji | `Sessions.pst` |

## Tests

`pst test .` runs the tests of the units, the golden files among them. Each golden file in
`golden/` holds a file, one or more key files typed on it, and the screens after them, with the
file where the keys wrote it. The case `examples.edit` of `tests/cases` also runs the editor on a
terminal that `script` makes, and makes that terminal smaller in the middle.

## Speed

`bench.sh` times it on a file of 10 MB (184,000 lines of words, some CJK, accented or emoji, and
tabs), each a key file replayed with `--keys`, which makes the screen after each key as on a
terminal, 80x24. A release build on an i5-6500, best of three:

| Keys | ms |
|---|---|
| open and `:q` | 152 |
| `G` | 153 |
| `<C-f>` 1,000 times | 403 |
| `j` 10,000 times | 2,605 |
| `w` 10,000 times | 2,719 |
| a search for what isn't there | 163 |
| `92000Gix<Esc>`: a character typed in the middle | 153 |
| 1,000 characters typed in the middle | 696 |
| the same, then `u` | 695 |
| a character typed in the middle, then `:wq` | 269 |
| `vim.tiny -es`, open and quit, for comparison | 45 |

So a key costs about 0.25 ms, nearly all of it making the screen: the clusters of each row are
found by `toGraphemes`, and each is measured again by `displayWidth`. Opening reads the file and
checks its UTF-8, then cuts it into lines; a character typed in the middle costs as much as one at
the start.
