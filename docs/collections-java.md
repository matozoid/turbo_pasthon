# Java's collections and Pasthon's

The report of #138, 2026-12-26. Each statement is marked where it matters: *measured* (on this machine, for this report),
*read* (in Java's sources or documentation, or in our code) or *remembered* (not checked).

## Conclusion

- **Pasthon stands well.** Of the 48 measurements below, it is as fast as Java or faster in 29, to within a tenth. With a million entries, a
  `Map`, `Set` or `SortedMap` takes 0.1 to 1.1 of Java's time, and less than half of its memory. `List` is faster in
  adding, going through and changing, as Java makes an object of each number.
- **It is behind in a few places, most of them small to repair.** Taking an element out of the middle of a list, or putting one in, takes 21
  times as long. Sorting a list that is in order takes 5 times as long. A `Deque` takes 2 to 5 times as long, a small map
  whose keys come and go 2.6 times. Looking for a key that isn't in a small map takes 2 to 3 times as long, and
  for that nothing was found.
- **A fault was found**: a `Deque` keeps what was taken out of it. A file that was popped stays open.
- **The types are complete enough.** An enum map, a multimap, immutable collections and `Comparator` would help almost nowhere in
  the 272,000 lines of `.pst` that were searched. One thing of Java 21 would: `reversed()`, for 51 loops that count down through a list.
- **The order of a `Map` costs nothing in a small map.** With a million entries a search takes 1.8 times as long in C; going through all
  entries is then 15 times as fast. The decision to promise the order stands on good numbers.
- **A `SortedMap` of several levels is faster**, from 1,000 keys on, and much faster for `indexOf`. No program here has such a large
  one, so it can wait.

What is worth doing, in this order: the `Deque` that keeps its elements; moving list elements in one go; the
`Deque` and `PriorityQueue` without divisions and swaps; `remove` of a `Map`; sorting what is in order; `reversed()`.

## Types

What a program here would use was judged by searching std, lib, compiler, tools and examples, and did and lindeboom
(*read*; the counts are of lines that match a pattern, so they are rough).

| Java | Pasthon | Would it help? |
|---|---|---|
| `ArrayList` | `List` | is there |
| `LinkedList` | none | no; decided before |
| `HashMap`, `HashSet` | none without order | no: see *A map without order* |
| `LinkedHashMap`, `LinkedHashSet` | `Map`, `Set` | is there |
| `TreeMap`, `TreeSet` | `SortedMap`, `SortedSet` | is there; used in 3 places, all in the example Ledger |
| `ArrayDeque` | `Deque` | is there; used nowhere |
| `PriorityQueue` | `PriorityQueue` | is there; used once, in the example Runner |
| `EnumSet` | `BitSet` | is there |
| `EnumMap` | `Map` | no: below |
| `SequencedCollection` (21) | `first`, `last` of some | `reversed` would: below |
| `LinkedHashMap` by access | `Map`: `remove`, then put again | 1 place; slow today: below |
| `List.of`, `unmodifiableList` | every value; `let`, `const` | no: a copy can't change the original |
| `subList`, `keySet`, `values` as views | `slice`, `keys()`, `values()` | no: below |
| `Comparator` | `sort(key:)`, `sort(less:)`, `compare` | no: below |
| `Collection`, `List`, `Map` as interfaces | traits `Collection`, `Sequence`, `Keyed`, `Distinct` | is there |
| `Iterator`, `Iterable` | the same | is there |
| `Collections.reverse`, `shuffle`, `max` | none | `reverse`: see `reversed` |
| a multimap (not in the JDK) | `Map[K, List[V]]` | no: below |
| `WeakHashMap`, `IdentityHashMap`, the concurrent ones | none | no: values aren't shared between threads (§11.2) |

**A map keyed by an enum.** Java keeps the values in an array by the member's place (*read*). Here 11 lines name such a map: 10
are the `Map[TextStyle, List[String]]` of `TimeFormat` and `Icu`, and one is a test. A `Map` of up to 4 entries has no table and is
searched from the front, which is as short. No type is needed. For a set of an enum there is `BitSet`; `Backend.without` in the compiler is a
`Set[Stage]` and could be one.

**`reversed()`.** Java 21 gave every collection with an order `reversed()`, a view (*read*). A view on a value needs no rules
about writing through it: as an iterator, like `indexed()`, it reads the list as it was. 51 loops here are
`for i := xs.length() - 1 downto 0 do`. Ten only make the list the other way round, as
`for i := points.length() - 1 downto 0 do points[i]` in did's `OsmRelation`, and six more add each item to a list. did has a routine
`reversed` of its own three times. Of the others many use only `xs[i]`: the search through scopes in `Resolve` and
`Xml`, the undo of `History` in the example Edit, `lastToken` in lindeboom.

**The last N entries.** One place has it: `store` in did's `RendererTileLayer` keeps at most `MaxImages` tiles, with a list of keys
beside the map. A `Map` can do it alone: take the key out and put it in again when it is used, and drop the first. But today
the search for the first goes over all entries that were removed before it (*measured*, ns a use; Java with
`accessOrder`):

| Entries kept | `Map` now | `Map` that knows its first entry | Java |
|---|---|---|---|
| 100 | 247 | 104 | 76 |
| 1,000 | 1,072 | 96 | 82 |
| 10,000 | 5,701 | 116 | 91 |
| 100,000 | 7,908 | 122 | 146 |

One number more in the `Map` solves it. No type for it is needed.

**A multimap.** 111 lines name a `Map[K, List[V]]`. `putIfAbsent(k, [])` and `m[k].add(x)` is two lines, and `groupBy` was
turned down (#267). did never uses `putIfAbsent`: it was written before. That is a matter for its own upgrade.

**`Comparator`.** 51 lines call `sort(less:)`. In about ten the order is that of one thing from high to low,
`(a, b) => a.score > b.score`, which is short and clear. In about sixteen two things count, as
`a.score > b.score or (a.score = b.score and a.name < b.name)`. `comparing(...).thenComparing(...)` would be as long, and
needs a word for "from high to low" at each step. About ten go up by one thing and could have been `sort(key:)`.

**Views.** `subList` in Java can change the list below it. With values that can't be, and shouldn't. What is left is
the cost of the copy, and `xs.slice(a, stop: b)` makes one block for it. `m.keys()` gives the map's own list without a copy, if nothing was removed.

## Speed

**How it was measured.** i5-6500, 4 cores, Linux; Java 21.0.13.1 with `-Xms1g -Xmx1g` and its own choice of collector; Pasthon
at 4295a801 with `pst release`. The same program in both languages: numbers from the same generator, the same work,
and a sum of the results that is printed. All 48 sums were the same. Each measurement had a process of its own. Java
first repeated the work for at least 5 seconds and 10 times, Pasthon 3 times; then 15 rounds were timed inside the program. The table
gives the median and, in brackets, the least and the most, in ns for one element. The load of the machine was 1.2 at the start.
`remove` of the sorted map has 5 rounds to warm up in Java, and in Pasthon its time has the copy of the map in it, which Java's hasn't.

Two warnings. For a loop of less than 2 ns, where it falls on the cache lines counts for more than what it does: `change each`
took 0.9 in one build and 1.6 in another, with the same source (known from #346). And small maps are asked for keys in an order that
doesn't repeat: with 1,000 keys asked again and again in one order, the processor learned the order, and C took 4 ns for what takes 14.

| | Pasthon | Java | Pasthon / Java |
|---|---|---|---|
| **List** | | | |
| `add`, 1,000 | 2.5 (2.4-2.6) | 6.7 (6.4-7.0) | 0.4 |
| `add`, 1,000,000 | 2.2 (2.2-2.4) | 51 (13-73) | 0.04 |
| `xs[i]` in a loop | 0.6 (0.6-0.7) | 0.6 (0.6-0.7) | 1.0 |
| `for x in xs` | 0.4 (0.4-0.5) | 0.7 (0.7-0.7) | 0.6 |
| change each in a loop | 0.9 (0.9-1.0) | 5.2 (5.0-5.6) | 0.2 |
| `insert` and `remove` in the middle of 10,000 | **16,697** (16,314-17,381) | 808 (783-895) | **21** |
| `sort`, 1,000,000 in no order | 150 (147-158) | 373 (367-404) | 0.4 |
| `sort`, 1,000,000 in order | **66** (64-97) | 14 (13-17) | **4.7** |
| `sort`, 200,000 texts | 544 (538-574) | 453 (433-475) | 1.2 |
| `sort(key:)`, 200,000 records | 296 (289-331) | 203 (197-211) | 1.5 |
| **Map, Integer keys** (Java: `HashMap`) | | | |
| fill, 1,000 | 47 (46-49) | 42 (41-46) | 1.1 |
| fill, 1,000,000 | 107 (105-121) | 179 (165-327) | 0.6 |
| a key that is there, 1,000 | 11.8 (11.6-12.4) | 8.6 (8.4-9.2) | 1.4 |
| the same, 1,000,000 | 73 (73-76) | 82 (79-83) | 0.9 |
| keys 0 to 999,999 | 77 (77-81) | 72 (69-76) | 1.1 |
| a key that isn't, 1,000 | **17.0** (16.7-17.4) | 7.8 (7.7-8.4) | **2.2** |
| the same, 1,000,000 | 44 (44-47) | 49 (47-53) | 0.9 |
| go through, 1,000 | 1.9 (1.8-2.0) | 3.9 (3.7-4.0) | 0.5 |
| go through, 1,000,000 | 2.0 (1.9-2.2) | 14 (14-15) | 0.14 |
| count, `m[k] := m.getOr(k, 0) + 1` | 14.3 (14.1-15.0) | 20.0 (18.8-21.3) | 0.7 |
| one in and one out, 1,000 | **75** (70-81) | 29 (28-31) | **2.6** |
| the same, 1,000,000 | 360 (356-364) | 494 (322-611) | 0.7 |
| **Map, String keys** | | | |
| fill, 1,000 | 53 (52-55) | 43 (42-45) | 1.2 |
| fill, 1,000,000 | 127 (124-149) | 182 (169-412) | 0.7 |
| a key that is there, 1,000 | 20 (20-21) | 21 (21-22) | 1.0 |
| the same, 1,000,000 | 193 (188-198) | 209 (162-210) | 0.9 |
| a key that isn't, 1,000 | **26** (25-26) | 8.8 (8.6-9.0) | **2.9** |
| go through, 1,000 | 1.8 (1.8-2.0) | 4.3 (4.2-4.4) | 0.4 |
| **Set** (Java: `HashSet`) | | | |
| `add`, 1,000 | 50 (49-51) | 39 (38-50) | 1.3 |
| `add`, 1,000,000 | 86 (85-92) | 170 (161-351) | 0.5 |
| `x in s`, 1,000 | 12.7 (12.3-13.0) | 7.8 (7.7-8.1) | 1.6 |
| `x in s`, 1,000,000 | 66 (60-67) | 71 (65-72) | 0.9 |
| **SortedMap** (Java: `TreeMap`) | | | |
| fill, 1,000 | **235** (229-243) | 112 (110-116) | **2.1** |
| fill, 1,000,000 | 864 (853-903) | 1,086 (950-1,162) | 0.8 |
| fill in order, 1,000,000 | 100 (99-103) | 202 (192-257) | 0.5 |
| get, 1,000 | 59 (58-60) | 71 (70-73) | 0.8 |
| get, 1,000,000 | 596 (589-651) | 919 (913-977) | 0.6 |
| go through, 1,000 | 4.8 (4.7-5.1) | 4.8 (4.6-5.1) | 1.0 |
| go through, 1,000,000 | 5.7 (5.6-6.1) | 15.9 (15.9-16.0) | 0.4 |
| `remove`, 1,000,000 | 817 (808-910) | 1,075 (1,049-1,119) | 0.8 |
| ten entries from a key on, 1,000,000 | 724 (717-757) | 1,334 (1,252-1,435) | 0.5 |
| fill, 1,000 texts | **422** (417-453) | 179 (168-181) | **2.4** |
| get, 1,000 texts | 191 (189-194) | 146 (139-161) | 1.3 |
| **Deque** (Java: `ArrayDeque`) | | | |
| take from the front, put at the back, 1,000 | **15.2** (15.0-15.4) | 7.5 (6.6-8.0) | **2.0** |
| go through, 1,000 | **5.7** (5.6-6.1) | 1.2 (1.1-1.3) | **4.6** |
| **PriorityQueue** | | | |
| push all and pop all, 1,000 | 176 (174-182) | 128 (127-136) | 1.4 |
| the same, 1,000,000 | 379 (375-386) | 1,008 (958-1,047) | 0.4 |
| records by an order of one's own, 1,000 | 221 (219-223) | 132 (125-134) | 1.7 |

`LinkedHashMap`, which keeps the order as `Map` does, took 1.0 to 2.1 times as long as `HashMap` and half its time for going
through a million entries. Against that one Pasthon's `Map` looks better still.

A difference of less than a tenth, and any with overlapping brackets, is noise.

**Memory**, bytes for each of 1,000,000 entries with integers (*measured*: what the process grew by; in Java the
heap in use after a collection):

| | Pasthon | Java |
|---|---|---|
| list | 8 | 29 |
| map | 33 | 89 (`LinkedHashMap` 98) |
| set | 26 | 66 |
| sorted map | 36 | 88 |

### Where the time goes

Found with `perf` on `pst release --profile` (*measured*), and by reading Java's sources (*read*).

- **`insert` and `remove` of a list** move one element a turn, with a check of the index and of the count at each: 1.4 ns an element.
  Java calls `System.arraycopy`. The sorted map does it in its pieces, which is why a small one fills slowly.
- **`sort`** merges from pieces of one element up, whatever the order was. Java's TimSort finds the runs that are in order.
- **`Deque`** finds a place with `mod`, a division, once or twice for each call. Java compares and subtracts.
- **`PriorityQueue`** swaps at each level, two writes where one is enough, and divides by 2 with `div`.
- **`remove` of a `Map`** searches twice, and calls `rt_list_resize` each time to make `gone` one longer. Every removed entry leaves
  a mark in the table that later searches go past.
- **A key that isn't there.** The place in the table is found at once, but then the loop goes on until a free slot, and
  how far can't be foreseen: 0.7 to 0.8 wrong guesses of the processor for each search. The same table in C takes 13.6 ns, so 3.4 of the 17 ns are ours.
  Java's chains mostly end at once, in an empty place of the table. For a `String`, Java also keeps the hash in the object.
- **In the compiler** (building itself, *measured*): all routines of `Map` and the hash are 10.7% of its time, `rt_release` is 14%, `sort`
  0.02%. So lists and sorting are no part of what makes the compiler slow.

### What was tried and helped

In a copy of std and the compiler. "Now" and "tried" are ns as above.

| | Now | Tried | Java |
|---|---|---|---|
| `insert` and `remove` in the middle of 10,000 | 16,697 | 1,234 | 808 |
| `SortedMap`, fill, 1,000 | 235 | 147 | 112 |
| the same, 1,000,000 | 864 | 656 | 1,086 |
| the same, 1,000 texts | 422 | 272 | 179 |
| `SortedMap`, `remove`, 1,000,000 | 817 | 692 | 1,075 |
| `sort`, 200,000 integers in order | 64 | 1.6 | |
| `sort`, 200,000 texts in order | 673 | 29 | |
| `sort(key:)`, 200,000 records in order | 178 | 6.2 | |
| `Deque`, take and put | 15.2 | 10.4 | 7.5 |
| `Deque`, go through | 5.7 | 3.9 | 1.2 |
| `PriorityQueue`, 1,000 | 176 | 143 | 128 |
| the same, 1,000,000 | 379 | 311 | 1,008 |
| the same, records by an order of one's own | 221 | 159 | 132 |
| `Map`, one in and one out, 1,000 | 75 | 58 | 29 |

- **List**: one routine in the runtime moves an element to another place and those between by one, with `memmove`. No count
  changes, as each element is still there once.
- **`sort`**: it first looks whether the list is in order, and then does nothing. In no order that ends after a few comparisons, and
  no difference was measured.
- **`Map`**: one search; no mark where the next slot is free, as no search goes past it; `gone` as long as the table at once.

With all of this the compiler builds itself in as many instructions as before (13,717 million against 13,713), to the same
bytes twice, and is 7 KB (0.2%) larger. The tests of the four units pass, as debug and as release build. The case suite and the random
programs were not run.

### A sorted map of several levels

A B-tree with at most 64 keys in a node and the number of entries in each, written in Pasthon, against `SortedMap`, both with the faster
`insert` (*measured*, ns, medians):

| Keys | fill: now, tree | get: now, tree | `indexOf`: now, tree |
|---|---|---|---|
| 100 | 102, 105 | 32, 39 | 41, 41 |
| 1,000 | 151, 140 | 64, 52 | 72, 57 |
| 10,000 | 196, 179 | 101, 80 | 183, 94 |
| 100,000 | 287, 235 | 200, 138 | 925, 167 |
| 1,000,000 | 683, 502 | 599, 399 | 36,364, 348 |
| 4,000,000 | 1,208, 722 | 1,112, 551 | 294,716, 536 |

It is better in nearly everything from 1,000 keys on. The three sorted maps and sets in our programs hold the accounts and currencies of a ledger, tens to
hundreds of keys, where the two are equal. The tree also needs `remove` and an iterator that knows its way back up, which
weren't written, so going through it isn't measured.

### A map without order

Written twice in C (`gcc -O1`) with the same hash and the same rule for growing: one as `Map` is, one with key, value and a byte of the hash
in the table itself (*measured*, ns):

| | 1,000: with order, without | 1,000,000: with order, without |
|---|---|---|
| fill | 12.7, 14.2 | 105, 64 |
| a key that is there | 8.8, 9.0 | 54, 30 |
| a key that isn't | 13.6, 14.1 | 35, 18 |
| go through | 0.4, 7.3 | 0.6, 8.7 |
| bytes an entry | 33, 35 | 34, 36 |

(The fill of 1,000 uses the same keys each time, so its numbers are too good, for both.) In a map that fits in the cache the order is free. In a large one each search waits for memory twice
instead of once. In Pasthon the gain would be smaller, as a record in a list is a block of its own, so key and value can't
stand side by side. Not worth a second type.

## Tried, and gave nothing

- **Finding the runs in `sort`**, as TimSort does, with pieces of 12 sorted by insertion: integers in no order 148 against 141, texts 651
  against 551, records by key 392 against 329. Lists of 10 got faster (25 against 34). Without the insertion: texts 568, records 345, lists
  of 10 slower (52). It wins when a sorted list gets 100 more at its end, 30 against 63, but that is much more code than one look at the start.
- **`Map` that knows its first entry**, for anything but dropping the first: 61 against 57 for one in and one out, the rest noise.
- **A lower load factor** wasn't tried again: docs/compiler-notes.md has it, with no gain in time for the compiler.

## Not measured

- The case suite, `tests/RandomPrograms.pst` and Windows with the patches.
- Maps with records as keys; Java's `HashMap` with keys that collide (its bins become trees from 8 entries on, *read*).
- Going through a B-tree, and taking keys out of it.
- Java with other collectors; `ArrayList` against lists of 32-bit numbers.

Also seen: SPEC §4.5 says that a `Map` has lists of its "keys, values and hashes"; the hashes have been in the table since #168.
