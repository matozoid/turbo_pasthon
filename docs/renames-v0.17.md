# From v0.16 to v0.17

What a program has to change to go from release v0.16 to v0.17, and how. It grows with each change
until the release.

`NEW` is the `pst` of v0.17, with its `units/` and `lib/` beside it. All commands run in the
program's own directory. A program on an older release first goes to v0.16
(docs/renames-v0.16.md).

1. The program checks without errors with v0.16. Commit what it has.
2. `NEW check -r .`, and change what it names (below); `NEW query explain CODE` tells what a code
   means.
3. Run the program's tests.

## The language

- **An enum's own `toString` gives its text** (SPEC §4.10). If the unit of an enum has a
  `toString` for it, `"{c}"`, `writeln(c)` and the text of a list of them use it, where they wrote the
  name of the member. No message points at it. Look for a `toString` whose `this` is an enum: where the
  name is meant, give that routine another name. One that writes `"{this}"` itself for the name now
  calls itself without an end.

## The libraries

- **`Json`'s `field` gives the value**, `JsonNull` where there is no such member, and not an `Option`
  (SPEC §14.1). Steps that follow each other, such as
  `j.field("user").field("name").string()`, stay as they are. What changes is an error in the check
  (`E0511`, `E0603`):

  | v0.16 | v0.17 |
  |---|---|
  | `j.field(k).getOr(JsonNull)` | `j.field(k)` |
  | `j.field(k) is Some(v) and v is JsonArray(list)` | `j.field(k) is JsonArray(list)` |
  | `j.field(k) is Some(v)`, `j.field(k) is None` | `j.get(k) is Some(v)`, `j.get(k) is None` |
  | `j.field(k).value()` | `j.field(k)`, or `j.get(k).value()` if a missing one must panic |

  `get` is new. It gives the `Option`, for where a member that is missing and one that is `null` differ.
  `string`, `integer`, `real`, `boolean`, `items` and `field` of an `Option[JsonValue]` are gone: write
  `o.getOr(JsonNull).string()`, or make the value a `JsonValue` from the start. A helper of your own
  that did `field(k).getOr(JsonNull)` can go. `Toml` has no null, so its `field` still gives an `Option`.
