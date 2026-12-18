# From v0.14 to v0.15: calls with the dot

What a program has to change to go from release v0.14 to v0.15, and how. Nearly all of it
the compiler's own fixes do.

`NEW` is the `pst` of v0.15, with its `units/` and `lib/` beside it, and `TP` the checkout of
v0.15. All commands run in the program's own directory, with absolute paths for the two. A
program on an older release first goes to v0.14 (docs/renames-v0.14.md).

`TP` has to be that release's own checkout, as a later `tools/` needs a later compiler:
`git clone --depth 1 --branch v0.15 https://github.com/matozoid/turbo_pasthon TP`.

1. The program checks without errors with v0.14. Commit what it has, so that the changes can
   be read and undone.
2. Change the texts of a generator that writes Pasthon, and generate its files again at the
   end: a fix doesn't look in a string, such as `"    add(var xs, {x})"`.
3. Apply the fixes: `NEW run TP/tools/ApplyFixes.pst -- --pst NEW .` It prints what is left to
   do by hand; `NEW query explain CODE` tells what a code means.
4. `NEW fmt -r .`, as many calls fit on a line again, then `NEW check -r .` and the program's
   tests.
5. Give the program's own routines a `this` (below). It can be done later, unit by unit.

## The language, std and lib

| v0.14 | v0.15 | By |
|---|---|---|
| `Net.connect(host, 80)`, a name of a unit | `Net::connect(host, 80)` | the fix of `E0127` |
| `add(var xs, 3)`, `length(xs)`, `name(p)`, `readAll(f)`, `iter(xs)` | `xs.add(3)`, `xs.length()`, `p.name()`, `f.readAll()`, `xs.iter()` | the fix of `W0809` |
| `x.sqrt()`, `n.half()`, where the routine has no `this` | `sqrt(x)`, `half(n)` | the fix of `W0809` |

A routine is called with the dot always, unless it has no clear single object or is
mathematics (SPEC §2.5). Its declaration says which: the first parameter is named `this`
(SPEC §6.6). Without the dot stay:

- what makes something: `open(path)`, `parse(text)`, `deque()`, `path("a")`, `ofHex(s)`;
- what takes equals: `max(a, b)`, `swap(var a, var b)`, `concat(a, b)`, `between(a, b)`;
- printing: `writeln(x)`, `write(x)`;
- mathematics: `abs(x)`, `sqrt(x)`, `round(x)`, `gcd(a, b)`, `isNan(x)`, `inc(var n)`;
- memory and C: `new(x)`, `deref(p)`, `addr(var x)`, `isNull(p)`.

`b.size` is the field and `b.size()` the routine (SPEC §6.6), so that `keys(m)` becomes
`m.keys()`, and `children(e, "a")` of `Xml` `e.children("a")`, by the same fix.

An argument no longer needs its name because it has the type of `this` (SPEC §6.4):
`s.find(part: "x")` can be `s.find("x")`, and `a.copyFile(newPath: b)` `a.copyFile(b)`. The
names may stay, and no fix takes them out. `s.replace("o", replacement: "0")` still needs its
second one, as `target` in the parentheses has the same type.

## Changes to do by hand

| Where | Old | New | Why |
|---|---|---|---|
| a call that names the first parameter | `maximize(l: x)` | `x.maximize()` | it is `this` now (`E0511`, `E0512`) |
| a routine of the program like one of std | `sort(this: List[T]): List[T]` | `sorted(this: List[T]): List[T]` | `System` has a `sort` that changes the list (`E0835`) |
| an own routine that a local variable has the name of | `x.half()`, beside `let half` | `function half(this: Integer)` | without the dot the name is the variable (`W0809` without a fix) |

## The program's own routines

Where one is about its first parameter, call that `this`, in the declaration and the body:
`function name(this: Person): String`. `NEW check` then warns at each call that is still
plain, and step 3 changes them. `W0809` is a warning in this release, and is meant to be an
error in the next.

- The first parameter is about the object if the call reads as a question to it, a part of
  it, or a change of it. Two that play the same part (`a, b: T`) are equals.
- A record of which the routines change it through `var` gets `var this`.
- In a trait `this` is there already.
- A routine can't have the name of a field that holds a function, for the same record and in
  one unit (`E0836`): rename the one that isn't exported, or else the routine.
