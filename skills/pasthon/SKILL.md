---
name: pasthon
description: "Write, change, review, debug or upgrade programs in Turbo Pasthon (Pasthon), the compiled language of .pst files with Pascal's words and indentation for blocks. Use before reading or writing any .pst file, before running the compiler pst, and when a pst error code such as E0100 or W0803 has to be solved."
---

# Turbo Pasthon

Turbo Pasthon ("Pasthon") is a statically typed, compiled language. It has Pascal's words, and indentation for blocks.
It isn't Turbo Pascal and it isn't Python: don't write it from what you know of either.

## Before you write

Read [writing-pasthon.md](writing-pasthon.md), all of it. It says what goes wrong most often, and which form to use when.

## The steps

`pst` is the compiler. If it isn't on the path, look for `build/pst` in a checkout of the repository.

1. **Look up, don't guess.** `pst query find WORD...` searches the standard units and the libraries by words. `pst query symbols UNIT`
   lists what a unit has, with its comments. `pst query units` lists the units.
2. **Write**, and then `pst check FILE`. It gives all errors at once. `pst query explain CODE` says what a code means and how it is fixed.
3. **Solve the warnings too.** Each names a better form.
4. **Test.** `test "name"` blocks stand in the file itself: `pst test FILE`. Run a program with `pst run FILE -- ARGS`.
5. **Format** as the last step: `pst fmt FILE`.

`pst release FILE -o OUT` makes the program to hand out. `-r` after a directory does all files in it, for `check`, `test` and `fmt`.

## Where to find more

| You need | Look in |
|---|---|
| an exact rule of the language, or of a standard unit | `docs/spec.md` of the repository. It is long: search it for the word or the section (§), don't read it whole |
| larger programs as examples | `examples/` |
| what to change for a new release | `docs/renames-vX.Y.md`, one for each release, in order |
| where Pasthon differs from Turbo Pascal | `docs/pascal.md` |

The repository is https://github.com/matozoid/turbo_pasthon.

## When the language is the problem

Is it a bug in the compiler, a standard unit or a library, or is something missing? Then say so to the user, with the smallest program
that shows it. Don't hide it with a workaround.
