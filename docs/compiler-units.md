# `Typecheck.pst` and `Lower.pst` in smaller units: a proposal

For #514, measured on 2026-12-27. Nothing has been moved. The user decides whether, and how far.

## In short

- `Typecheck.pst` (14,148 lines) can become five units, of which the largest keeps about 8,000 lines. `Lower.pst` (8,305 lines) can become two, with
  about 4,300 lines in the largest.
- What limits it: units can't use each other in a circle (`E0107`), and the heart of each file is one circle of routines that call each other.
- The price: a unit sees only the exported fields of another. The two records that hold all state, `Env` and `TC`, have 98 fields, of
  which 13 are exported now. Most of the others would have to be.
- Advice: do step 1 and 2, then look whether it helped. They take out about 3,500 lines, and need no change of design. Step 3 is the one with the largest gain, and
  the only one with a risk. Leave `Lower.pst` as it is until then.

## How it was measured

`pst index compiler -r` gives each call with the routine that it goes to. From that: which routines call each other in a circle, directly or
through others; which are used by the circle but don't use it ("below"); which use it but aren't used by it ("above"); and the rest ("aside").
The lines are those of the routines, without the comments between them. Calls of operators aren't in it.

| | in the circle | below | above | aside |
|---|---|---|---|---|
| `Typecheck.pst`, 767 routines | 299, 6,818 lines | 282, 2,398 lines | 104, 2,228 lines | 82, 860 lines |
| `Lower.pst`, 433 routines | 124, 3,725 lines | 292, 3,171 lines | 6, 248 lines | 11, 131 lines |

The headed sections of the files are no units as they stand: nearly each has some routines in the circle. An expression can hold a `case`, a `case`
has patterns, a pattern asks for a type, and a type can ask for the value of a constant, which is an expression.

## `Typecheck.pst`: three steps

**1. What stands above: units that nothing in the checker calls.** Each gets the environment and gives diagnostics.

| Unit | Takes | Lines |
|---|---|---|
| `NeedlessRefs` | "a `ref` that isn't needed": all of it, called only from "entry" | 633 |
| `Resources` | "resources": called from 2 places | 413 |
| `Exposure` | "exposure": what an exported routine shows of a private type | 93 |

They read the state and hardly change it, so they need few fields. They are also what one can work on without knowing the rest.
`case` is a candidate that looks better than it is: the check that a `case` is complete stands apart (258 lines), but its other half is in the circle.

**2. What stands below: `CheckTypes`.** The records (`Env`, `TC`, `Sig`, `Match`, ..., 687 lines), "helpers", and of the other sections the routines that
don't use the circle: about 2,400 lines. This is the step that needs the exports.

**3. The circle in two: `TypeRules` and `Typecheck`.** On the one side what types are: "type expressions", "declarations", "signatures", "enum fields", "traits" and "the
routines that the language calls by itself". On the other what the source does: statements, expressions, calls. Only 16 calls go from the first to the second:

| Called from the types' side | By | What to do |
|---|---|---|
| `value`, `check` | `constType`, `enumFields` | a constant without a type has that of its value, so its expression is checked. A real need: a function in `Env` that the upper unit sets |
| `ownFunctions` | `constType`, `memberValue` | the same function can do it, or it is asked after the types are known |
| `iteratorItem`, `fromBounds`, `sharedProvider`, `lacksRoutine`, `findField`, `boundCandidates`, `typeRoutines`, `typeUnits` | `satisfies`, `provider`, `boundsHold`, `structural`, `canIterate`, `boundOps`, `opRoutines` | they ask about types, not about source: they look as if they belong on the types' side. To be tried, one by one, as each brings what it calls |

If the last row works out, one function in a record holds the two halves together. If it doesn't, stop after step 2.

What is left in `Typecheck.pst` then: statements, expressions, calls, the union's variants and `value()` after a check, about 8,000 lines. Those belong together: `matchWith`,
`call`, `finish` and `expr` are the longest routines and all in the circle.

## `Lower.pst`: one step, later

What is below its circle is much (3,171 lines), but spread over all sections: 1,052 of it in "statements" and 516 in "calls", where it stands next to
the routine that uses it. Taken out as a whole it would be a unit without a subject. "arithmetic" (175 lines), "unions" (121) and the lower
halves of "C's memory" and "C's functions" (about 330) are units one could name, but together less than a tenth of the file. The files of the compiler that were split off before, `Layout`
and `Machine`, took the clear parts already.

## What it does to a build

Nothing to notice. A check of the compiler takes 1.9 s and a release build 3.4 s, and all units are read for both. The language server gains: an edit is checked in the file that is
edited only (#520), which takes 0.5 s for `Typecheck.pst`, and less for each part of it.

## Checks between the parts

`Lower` and `Machine` have the checker of the IR between them. Here no such check is proposed: the parts share one environment, and what would be checked is that it is filled in the right
order, which `warmUnions` and the caches do already.

## How to be sure that nothing changes

Only routines move, so the compiler that is built must give the same: for each step, `build/pst` before and after give the same bytes for all programs in `examples` and
`tests/cases`, the same diagnostics, and the bootstrap from the last release passes. A step is one commit.
