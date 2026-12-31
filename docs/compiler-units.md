# How the checker is divided

The type checker was one file of 14,148 lines. Since 2026-12-27 it is eight units (#522, from the proposal for #514). This says which part does what, why the lines run where they do, and what
stayed as it was.

| Unit | Does | Uses |
|---|---|---|
| `CheckTypes` | what the checker knows: `Env`, shared by all units, and `TC`, the check of one unit; and the questions that can be answered from that alone | |
| `TypeRules` | what types are: type expressions, declarations, signatures, enum fields, traits, the routines that the language calls by itself, and what can be changed in place | `CheckTypes` |
| `Typecheck` | what the source does: statements, expressions, calls | both |
| `Advice` | warnings that a block or routine could be written shorter, with their fixes | `Typecheck` |
| `Resources` | where a resource record may be | `TypeRules` |
| `Exposure` | what an exported declaration shows of a private type | `CheckTypes` |
| `NeedlessRefs` | `W0815`, over the whole program | `Typecheck` |
| `SeeThrough` | after the checks, for the code generator: writes a `deref` where a `ref` is looked through (`TC.through`) | `CheckTypes` |
| `Check` | the entry: `typecheck`, `checkAgain` for an editor, and a `Session` for several files. It has each of the above do its part | all |

## Where a new routine goes

- It looks at what was checked and nothing in the checker asks for it: above, as `Resources` is. This is the first choice, as such a unit can be read by itself.
- It says something of types that would be true without any statement: `TypeRules`.
- It only reads `Env` or `TC`, and more than one section wants it: `CheckTypes`. A helper that one section uses stays beside its use.
- The rest: `Typecheck`.

The code generator asks `CheckTypes` and `TypeRules`. `Lower` needs nothing of `Typecheck`; `Layout` and `Emit` still use a few of its routines.

## Two places where the lower part needs the upper one

Units can't use each other in a circle (`E0107`). `Env` holds three functions, which `Check` sets:

- **`typed`**: a constant without a type has that of its value, and an enum's field can have an expression. So `constType` and `enumFields` in `TypeRules` need an expression checked. Nothing else there does: the other calls
  that went this way asked about types, and moved.
- **`afterBlock` and `afterRoutine`**: `Advice` looks at a block when it was just checked, as it tries how an expression would be typed there, with what the routine holds at that point. Running it after the whole file would mean making that
  state again.

## Rules with one home

Two rules were written once for the checker and once for the code generator, and #528 and #345 came from a difference between two such copies. Each is one routine now:

- **Which place an expression names**, and so whether two can overlap: `placeSteps` and `overlap` in `CheckTypes`. Each side gives it its own way to find a name and a type.
- **What the label of a `case` names**: `labelHead` in `TypeRules`.

## What stayed

- **`Typecheck` has some 6,200 lines.** Statements, expressions and calls are one circle of routines that call each other: an expression can hold a `case`, a `case` has patterns, a pattern asks for a type. There is no line to cut along.
- **`Lower.pst` is one file.** What stands below its circle is much, but spread over all sections, next to the routine that uses it. Taken out it would be a unit without a subject.
- **There is no check between the parts**, as the IR has one between `Lower` and `Machine`: they share one environment.

## How it was done

`pst index compiler -r` gives each call with the routine that it goes to. From that comes which routines call each other in a circle, and which stand above or below it. Only routines moved. After each step the compiler gave the
same bytes and the same messages as before for each of the 1,644 files in `examples`, `tests`, `lib` and `std`. That is the test for a next one too.
