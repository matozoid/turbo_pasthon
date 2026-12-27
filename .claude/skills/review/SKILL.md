---
name: review
description: "Run the recurring reviews of Turbo Pasthon listed in docs/reviews.md: show the list, start an Opus agent for one check, or for each that is due, and file the results. Use when the user types /review, or asks to run, list, add or change a recurring review of this project. Not for reviewing a diff or a pull request."
---

# The recurring reviews

The checks stand in `docs/reviews.md`. Read it first: it also has what every agent is told.

## What was asked

- **Nothing, or `list`**: show a table with each check, when it last ran, and how many files under its `Read` changed since (`git diff --name-only COMMIT -- PATHS | wc -l`). Name what is due. For `programs`, whose files are in other repositories, `Last` has the commit of each program: compare with that there, and call one without git due. Start nothing.
- **One or more names**: run those.
- **`due`**: run each check with changes since `Last`, and each that never ran. If that is more than three, say which and how many first, and ask: each costs about 200,000 tokens.
- **A new check, or a change of one**: write the block in the form of the others, save it, and show what it says, so that the user can correct it.
- **An unknown name**: say so, and give the names. Don't guess.

## Running a check

1. Start one agent with the `Agent` tool: `subagent_type: "general-purpose"`, `model: "opus"`. The prompt has the path of the repository, the part "What every agent is told", and the block of the check, both word for word.
   For `guide` it has only what the block says that agent gets.
2. One agent at a time, the next when the first is back. More at once only if the user asks for it.
3. Don't do the same review yourself meanwhile. Work on something else is fine; tell the agent which files are being changed, and to read those with `git show HEAD:FILE`.

## When it is back

1. Check the main claims yourself: the line in the source, who uses it, the small program. Leave out what doesn't hold.
2. File what holds in `docs/issues.md`: one issue for the review, and one of its own for each bug. Results of an earlier review go to its issue if that is open.
3. Set `Last` in `docs/reviews.md` to the day, the commit that the agent looked at, and the issue. Commit both files. Don't push.
4. Tell the user what was found, the most important first, what was left out and why, and what you advise. Repair nothing without the user's yes.
5. When the user decides that something is no fault, add it to the `Not` of the check, with the issue.
