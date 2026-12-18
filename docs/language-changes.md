# Changing the language: so that an AI finds it

Pasthon is made for programs that AI models write (SPEC §1). An AI writes what it knows from
other languages, what it reads in `writing-pasthon.md` and what it sees in the code around it.
So something new that nobody points to isn't used, or is used where it doesn't fit. These
rules go for each change of the language, and for each new routine or type of std that is
meant to replace a way of writing. The change isn't done before all four are.

1. **The guide says when, not only how.** `writing-pasthon.md` gets a rule as a question that
   can be answered while writing, with both outcomes, and an example of each:

   > A generic routine has to make a `T`. Does each type have one obvious way to do it? Ask
   > for a maker in a trait. Should the caller choose how? Take a function.

   The guide stays short: what the new form replaces goes out.

2. **Our own code shows it.** std, lib, tools and examples use the new form where it fits, and
   no longer the old one. What must wait for the next release, as the seed compiles it, gets
   an issue "After the next release".

3. **The compiler points the way where it is sure.** An error for the old form, or for a form
   from another language, names the new one, with a fix if there is one right repair. Where
   the compiler would have to guess what is meant, it says nothing: a wrong hint is worse than
   none.

4. **It is tried on an AI that doesn't know it.** A new session gets only `writing-pasthon.md`,
   the compiler, and tasks that don't name the new form: at least one where it is right, and
   one where it looks right and isn't. If it chooses wrongly, the guide or the message is
   wrong, not the AI: repair that, and try again with another new session. The issue tells
   what was tried and how it went.
