# From v0.13 to v0.14: std, lib and the language

What a program has to change to go from release v0.13 to v0.14, and how. Most of it the
compiler's own fixes do.

`OLD` is the `pst` of v0.13 and `NEW` that of v0.14, each with its `units/` and `lib/`
beside it, and `TP` the checkout of v0.14. All commands run in the program's own directory,
with absolute paths for the three.

`TP` has to be that release's own checkout, as a later `tools/` needs a later compiler:
`git clone --depth 1 --branch v0.14 https://github.com/matozoid/turbo_pasthon TP`.

1. The program checks without errors with `OLD`. Commit what it has, so that each step's
   changes can be read and undone.
2. Apply the fixes of `OLD`: `OLD run TP/tools/ApplyFixes.pst -- --pst OLD .` They
   replace `isSome(o)`, `o.isNone()` and the like by `is` (`W0808`), which `NEW`, without
   these routines, can't, and take `continue` out of `for` expressions (`W0807`).
3. Apply those of `NEW`: `NEW run TP/tools/ApplyFixes.pst -- --pst NEW .` It prints what is
   left to do by hand; `NEW query explain CODE` tells what a code means.
4. Generate again the files that a generator writes, then `NEW fmt -r .`, `NEW check -r .`
   and the program's tests.

## The language

| v0.13 | v0.14 | By |
|---|---|---|
| `o = None`, `o <> None` | `o is None`, `o is Some(_)` | the fix of `E0608` |
| `for x in xs do if c then x else continue` | `for x in xs do if c then x` | the fix of `E0040` |
| `function sdlInit(...): CInt name "SDL_Init"` | `symbol("SDL_Init") function sdlInit(...): CInt` | the fix of `E0040` |
| `Net.Address`, a name of a unit | `Net::Address` | the fix of `W0810` |
| `field(j, key)`, `items(j)`, `isNull(j)` of `Json`; `field`, `lookup`, `items`, `members`, `keys` of `Toml` | `j.field(key)`, `j.items()` | the fix of `W0809` |

A program's own helpers around `Json.field` can go, such as one that gives a member or
`JsonNull`, or a member's text: `j.field("user").field("name").string().getOr("")`.

## Changes to do by hand

| Unit | Old | New | Kind | Rule |
|---|---|---|---|---|
| System | isSome | (`o is Some(_)`) | removed | `is` reads a variant |
| System | isNone | (`o is None`) | removed | `is` reads a variant |
| System | isOk | (`r is Ok(_)`) | removed | `is` reads a variant |
| System | isErr | (`r is Err(_)`) | removed | `is` reads a variant |
