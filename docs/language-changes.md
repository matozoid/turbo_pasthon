# Changing the language: so that an AI finds it, and it works in every mix

Pasthon is made for programs that AI models write (SPEC §1). An AI writes what it knows from
other languages, what it reads in `writing-pasthon.md` and what it sees in the code around it.
So something new that nobody points to isn't used, or is used where it doesn't fit. These
rules go for each change of the language, and for each new routine or type of std that is
meant to replace a way of writing. The change isn't done before all six are.

1. **The guide says when, not only how.** `writing-pasthon.md` gets a rule as a question that
   can be answered while writing, with both outcomes, and an example of each:

   > A generic routine has to make a `T`. Does each type have one obvious way to do it? Ask
   > for a maker in a trait. Should the caller choose how? Take a function.

   The guide stays short: what the new form replaces goes out.

2. **Our own code shows it.** std, lib, tools and examples use the new form where it fits, and
   no longer the old one. What must wait for the next release, as the seed compiles it, gets
   an issue "After the next release".

3. **The compiler points the way where it is sure.** An error for the old form, or for a form
   from another language, names the new one. Where the compiler would have to guess what is
   meant, it says nothing: a wrong hint is worse than none. The message is enough: new automatic
   fixes wait until 1.0, as nobody outside uses the language yet (the user, 2026-12-30).

4. **It is tried on an AI that doesn't know it.** A new session gets only `writing-pasthon.md`,
   the compiler, and tasks that don't name the new form: at least one where it is right, and
   one where it looks right and isn't. If it chooses wrongly, the guide or the message is
   wrong, not the AI: repair that, and try again with another new session. The issue tells
   what was tried and how it went.

5. **The random programs write it.** `tests/RandomPrograms.pst` learns each new form that the
   compiler makes code for, beside the cases with a known answer: cases try what their writer
   thinks of, and a fault is often in a mix of things that each work alone. The new form gets its
   odd values too, and stands in the places where others of its kind can (an argument, a loop,
   behind `try`, in a lambda). It only goes into the programs of some seeds: the others are also
   compared with an older compiler that writes code in another way and doesn't know it (`--reference`,
   docs/compiler-notes.md). That comparison finds no fault in the new form itself, so its cases have
   a known answer for each thing it does. Then a few thousand programs are run by hand. What changes only
   what is accepted, a message or a warning, and a routine of std written in plain Pasthon,
   don't need it.

   v0.14 shows why: in a release build a constant beyond 32 bits, as the argument of a routine
   compiled in place, gave wrong numbers. All three had cases, but none had them together. The
   first random programs found it.

6. **The language server and the MCP tools know it.** After each change, check what `pst lsp`
   (compiler/Lsp.pst) and `pst mcp` (compiler/Mcp.pst) say of it, with `pst query` and
   `pst index` beside them: completion offers the new form where it can be written and no
   longer what is gone, hover and signature help show it, go to definition and rename find
   it, and the descriptions of the MCP tools still tell the truth.
   This goes for every change, also one that is no language change: a renamed routine of std,
   another message, a new command. What had to change gets a case; if nothing had to, the
   issue says that it was checked.

## When the compiler and std change together

`std/version` says which compiler the standard units are for, and is built into `pst`, which refuses units with another
text (#518). Raise it (`v0.23-1`, `v0.23-2`, ...) in the commit after which a `pst` built before it can't use std any more:
the compiler looks up something in std that is new, or no longer looks up what went away. Then `build/pst` has to be built again,
by `scripts/bootstrap.sh`, or with `PST_UNITS=any` once. For a release it is the tag itself, `v0.23`, which the release
workflow checks; the first such commit after it makes it `v0.24-1`.
