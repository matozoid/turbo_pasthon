# Reviews: what is looked at again and again

Each part below is one check, done by one agent. `/review` starts them (`.claude/skills/review/SKILL.md`). The list is the user's: a check is
added, changed or taken out here, by hand or by asking for it.

A check has these lines:

- **Question**: what the agent answers. One question for each check.
- **Read**: where to look. The paths count for "due": a check is due when a file there changed after `Last`.
- **Not**: what isn't a fault, or is known. Each review adds to it what the user decided, so that it isn't found again.
- **When**: when it is worth doing.
- **Last**: the day, the commit that was looked at, and the issue with the results; or "never".

## What every agent is told

1. Only read. Change no file, commit nothing, start no other agents. A check that has to write a program does so in the session's scratchpad.
2. Read the check's part in this file, and the issues that it names. Don't report what stands there.
3. If there is a `Last`, look first at what changed since that commit (`git diff COMMIT -- PATHS`), and at the rest only as far as the change touches it. Without one, look at everything.
4. Check each finding before reporting it: in the source, in the header of the C library, or with a small program. Say how it was checked. A guess is called a guess.
5. If something is in order, say so in a line. Finding nothing is a good result.
6. Report at most 900 words, in plain language. For each finding: the file and the line, what is wrong, how it was checked, whom it touches, what to do about it, and how sure it is.
   After those the doubtful ones, and then what is in order.

## c-wrappers

- **Question**: do the wrappers of C libraries have what the C library has, in a comfortable form, and no more (docs/spec.md §14.1)?
- **Read**: `lib/`, the C headers in `/usr/include`, and who uses it in `examples/` and the programs beside this repository
- **Not**: comfort: iterators, resource records, defaults, calls that always go together. All that #524 names
- **When**: a new wrapper or a new routine in one, and before a release
- **Last**: 2026-12-27, 445acf87, #524 and #525

## guide

- **Question**: does an AI that doesn't know Pasthon write good programs with only the guide and the compiler? Where does it go wrong, and is that the guide, a message or the language?
- **Read**: `docs/writing-pasthon.md`, `docs/language-changes.md` (rule 4)
- **Not**: the agent gets only the guide, `build/pst` and three tasks that don't name a form of the language; not this file, SPEC or the examples. New forms that no trial has seen go first: `calm`, `reversed()`,
  fields of an enum that are lists or functions
- **When**: after a change of the language or of the guide
- **Last**: 2026-12-25, 30cef7bd, #475

## spec

- **Question**: does the compiler do what the SPEC says? For each rule in the sections looked at: a small program that keeps it, and one that breaks it.
- **Read**: `docs/spec.md`, `compiler/`
- **Not**: three or four sections in one review, as the SPEC is long; the report says which, and the next review takes others
- **When**: before a release
- **Last**: never

## messages

- **Question**: does each error and warning say what is wrong and how to repair it, in words that the user of the language knows? Does its fix give a program that is right?
- **Read**: `compiler/Explain.pst`, `compiler/Typecheck.pst`, `compiler/Parser.pst`, `compiler/Resolve.pst`, `tests/cases/`
- **Not**: a message that says nothing about a repair because the compiler would have to guess (docs/language-changes.md, rule 3)
- **When**: after new error codes
- **Last**: never

## pascal

- **Question**: does Pasthon differ from Turbo Pascal and Free Pascal where there is no reason for it?
- **Read**: `docs/pascal.md`, `docs/spec.md`, `compiler/Parser.pst`
- **Not**: what `docs/pascal.md` gives a reason for, and what the user decided in #466
- **When**: after a change of the syntax
- **Last**: 2026-12-25, 444aea15, #466

## std-names

- **Question**: do the standard units and the libraries use one name and one form for one thing: the order of the arguments, `Option` or `Result`, a `Path` or a `String`, a procedure or a function?
- **Read**: `std/`, `lib/`
- **Not**: names that a C library or java.time gives (#452)
- **When**: before a release, as a new name breaks programs
- **Last**: never

## wrong-input

- **Question**: does everything that reads a file or data from the network give an `Err` for wrong input, and never a panic, an endless loop, or memory without a limit?
- **Read**: `std/`, `lib/`, `tests/BadInput.pst`
- **Not**: what `tests/BadInput.pst` tries at random already. Not tried yet: `Curl`, `Net`, `Sqlite`, `LibArchive`, `Gtk`
- **When**: a new reader or format
- **Last**: never as a review; `tests/BadInput.pst` does a part

## architecture

- **Question**: is the design of the compiler right, and is each feature in the right place? In particular:
  - Does each unit do one job, the one that the comment at its top names? What does it do besides?
  - Is each feature done in the right step (reading, names, types, lowering, passes, registers, machine code, the executable)? Is something decided in a later step that an earlier one knows, or decided
    twice, in two steps that can differ?
  - Do the steps go one way? Does a later one look back into the source, or an earlier one know about x86-64, Linux or Windows?
  - Does the compiler know names of std that std could say itself, by a directive or a trait? Is something in the compiler that could be plain Pasthon in std, or the other way round?
  - Do the tools (`Lsp`, `Mcp`, `Query`, `Fmt`) take their answers from the one front end, or work something out again?
  - What would one have to change for a new platform, a new directive or a new form of the language, and in how many places?
  - Do docs/spec.md §15.2 and `docs/ir-design.md` say what the code does?
- **Read**: `compiler/`, `docs/ir-design.md`, `docs/compiler-notes.md`, `docs/compiler-units.md`, and docs/spec.md §15 and §16
- **Not**: the size of `Typecheck.pst` and `Lower.pst` by itself (#514, #522). What `docs/compiler-notes.md` or `docs/ir-design.md` gives a reason for, unless the reason no longer holds. Double or
  dead code within one unit is for `simplify`. A finding names what goes wrong or costs more by the place where something is now; "elsewhere is neater" is none
- **When**: before large work on the compiler, such as #522 or a new platform, and after a new step or a large feature
- **Last**: never

## simplify

- **Question**: which code in the compiler is there twice, isn't used, or is more complicated than what it does?
- **Read**: `compiler/`
- **Not**: a saving that is small and fixed. The division of `Typecheck.pst` (#522)
- **When**: after large changes
- **Last**: never
