# Renames of v0.13: std and lib

The names in std and lib that differ between commit c551759 and release v0.13, the changes
to make by hand, and how to bring a program from the one to the other. The names follow
the rules of SPEC §2.5.

## Moving a program

The program starts out checking without errors with the compiler of c551759 (`OLD`), and
ends checking with that of v0.13 (`NEW`). Both are paths of a `pst` with its `units/` and
`lib/` beside it. In a checkout of Turbo Pasthon,
`PST=V012/pst scripts/build-commit.sh c551759 DIR` makes `OLD` as `DIR/pst`, where `V012`
is the unpacked release v0.12 (`pst-linux-x86_64.tar.gz` on GitHub); v0.13 itself can't
build that commit. `TP` is the checkout of v0.13. All commands run in the program's
own directory, with absolute paths for `OLD`, `NEW` and `TP`.

1. Commit what the program has, so that each step's changes can be read and undone.
2. Format it with `NEW fmt -r .`, if it isn't kept formatted, and commit that apart.
3. See what the renames do: `NEW run TP/tools/Rename.pst -- --pst OLD --check
   TP/docs/renames-v0.13.md .` Then the same without `--check`, which writes the files.
   Run it once: some names change places (`Binary.toBytes` is `bytes` now, and
   `Strings.bytes` is `toBytes`), so a second run on the result would be wrong. Keep what
   it prints.
4. Do by hand each line `by hand:` that it printed, as **Changes to do by hand** says.
5. Look at each line `mentions:`. It is an old name in a comment, or in a string: code that
   the program generates or runs must get the new name, other text only if it means the
   renamed one.
6. Apply the compiler's own fixes: `NEW run TP/tools/ApplyFixes.pst -- --pst NEW .` It
   asks the compiler again until there is nothing left to apply, and prints the errors and
   warnings that have no fix, or several to choose from.
7. Work through what it printed. `NEW query explain CODE` tells what a code means.
   `E0110` says that two units in `uses` have a type of the same name: write the unit
   before it, or take the fix that does (see **Names that two units share**). When that is
   done, run step 6 again, as errors hide warnings. `E0307` ('bytes' is List[Byte], not a
   function) says that a variable now has the name of a routine that is called after it:
   rename the variable.
8. Generate again the files that a generator writes: the program's own with its generator,
   whose texts step 5 changed, the `…Reflect.pst` ones with `TP/tools/Reflect.pst`, and a
   parser of Lindeboom's with a Lindeboom that has moved to v0.13.
9. `NEW fmt -r .`, then `NEW check -r .` and the program's tests.

## Renames

A `member` or `field` is written with its type (`NormalForm.NFC`); its new name is the
member's alone. A `parameter` is every parameter of that name in the unit, so also the
name at its named arguments. A `routine` with overloads that keep their name is written
with the type of its first parameter (`Option.get`). The windows files of a unit have the
same names.

| Unit | Old | New | Kind | Rule |
|---|---|---|---|---|
| System | SetIter | SetIterator | type | abbreviation |
| System | BitSetIter | BitSetIterator | type | abbreviation |
| System | KeyIter | KeyIterator | type | abbreviation |
| System | EntryIter | EntryIterator | type | abbreviation |
| System | ListIter | ListIterator | type | abbreviation |
| System | ArrayIter | ArrayIterator | type | abbreviation |
| System | CharIter | CharIterator | type | abbreviation |
| System | TakeIter | TakeIterator | type | abbreviation |
| System | SkipIter | SkipIterator | type | abbreviation |
| System | ZipIter | ZipIterator | type | abbreviation |
| System | EnumerateIter | EnumerateIterator | type | abbreviation |
| System | pred | predicate | parameter | abbreviation |
| System | Option.get | value | routine | `get` is a lookup that may find nothing |
| System | Result.get | value | routine | `get` is a lookup that may find nothing |
| System | chars | toChars | routine | conversion |
| Binary | toBytes | bytes | routine | one concept, one name |
| C | fromCString | ofCString | routine | conversion |
| C | fromCBytes | ofCBytes | routine | conversion |
| C | bytesFromC | toBytes | routine | conversion |
| C | fromHandle | ofHandle | routine | conversion |
| Clock | monotonicMillis | monotonicMilliseconds | routine | abbreviation |
| Clock | monotonicNanos | monotonicNanoseconds | routine | abbreviation |
| Collections | DequeIter | DequeIterator | type | abbreviation |
| Collections | SortedMapIter | SortedMapIterator | type | abbreviation |
| Collections | SortedKeyIter | SortedKeyIterator | type | abbreviation |
| Encoding | fromBase64 | ofBase64 | routine | conversion |
| Encoding | fromBase64Url | ofBase64Url | routine | conversion |
| Encoding | fromHex | ofHex | routine | conversion |
| Encoding | fromUtf8 | ofUtf8 | routine | conversion |
| Encoding | fromUtf16 | ofUtf16 | routine | conversion |
| Encoding | fromUtf16Le | ofUtf16Le | routine | conversion |
| Encoding | fromUtf16Be | ofUtf16Be | routine | conversion |
| Env | homeDir | homeDirectory | routine | abbreviation |
| Env | configDir | configDirectory | routine | abbreviation |
| Env | dataDir | dataDirectory | routine | abbreviation |
| Env | cacheDir | cacheDirectory | routine | abbreviation |
| Env | stateDir | stateDirectory | routine | abbreviation |
| Files | currentDir | currentDirectory | routine | abbreviation |
| Files | isDir | isDirectory | routine | abbreviation |
| Files | listDir | listDirectory | routine | abbreviation |
| Files | tempDir | tempDirectory | routine | abbreviation |
| Files | changeDir | changeDirectory | routine | abbreviation |
| Files | makeDir | makeDirectory | routine | abbreviation |
| Files | removeDir | removeDirectory | routine | abbreviation |
| Files | makeDirs | makeDirectories | routine | abbreviation |
| Hashes | sha1Hex | toSha1Hex | routine | conversion |
| Hashes | sha256Hex | toSha256Hex | routine | conversion |
| IO | writeErr | writeError | routine | abbreviation |
| IO | writelnErr | writelnError | routine | abbreviation |
| LibC | ITimerVal.micros | microseconds | field | abbreviation |
| LibC | ITimerVal.intervalMicros | intervalMicroseconds | field | abbreviation |
| Math | isNaN | isNan | routine | acronym as a word |
| Net | udp | openUdp | routine | a resource is acquired by a verb |
| Net | bytes | toBytes | routine | conversion |
| Numbers | pow | power | routine | one concept, one name |
| Numbers | powMod | powerModulo | routine | one concept, one name |
| Numbers | normalized | normalize | routine | verb for a changed copy |
| Numbers | rescaled | rescale | routine | verb for a changed copy |
| Paths | normalized | normalize | routine | verb for a changed copy |
| Paths | resolved | resolve | routine | verb for a changed copy |
| Paths | ext | extension | parameter | abbreviation |
| Processes | dir | directory | parameter | abbreviation |
| Reflect | Value | ReflectValue | type | the union of values has its subject, as its variants |
| Reflect | VNone | ReflectNone | variant | subject as a word, not a letter |
| Reflect | VBoolean | ReflectBoolean | variant | subject as a word, not a letter |
| Reflect | VInteger | ReflectInteger | variant | subject as a word, not a letter |
| Reflect | VReal | ReflectReal | variant | subject as a word, not a letter |
| Reflect | VString | ReflectString | variant | subject as a word, not a letter |
| Reflect | VList | ReflectList | variant | subject as a word, not a letter |
| Reflect | VRecord | ReflectRecord | variant | subject as a word, not a letter |
| Reflect | VVariant | ReflectVariant | variant | subject as a word, not a letter |
| Reflect | Kind.RecordKind | Record | member | one concept, one name |
| Reflect | Kind.WrapperKind | Wrapper | member | one concept, one name |
| Reflect | Kind.UnionKind | Union | member | one concept, one name |
| Reflect | Kind.EnumKind | Enum | member | one concept, one name |
| Reflect | fromValue | ofValue | routine | conversion |
| Signals | signals | interceptSignals | routine | a resource is acquired by a verb |
| Streams | contents | bytes | routine | one concept, one name |
| Strings | fromBytes | ofBytes | routine | conversion |
| Strings | hexText | toHex | routine | conversion |
| Strings | binaryText | toBinary | routine | conversion |
| Strings | sub | part | parameter | abbreviation |
| Strings | bytes | toBytes | routine | conversion |
| Strings | upperCase | toUpperCase | routine | conversion |
| Strings | lowerCase | toLowerCase | routine | conversion |
| Strings | lines | toLines | routine | conversion |
| Strings | realText | toString | routine | conversion |
| TerminalSystem | TerminalSize | Size | type | #292: a type name doesn't repeat its unit |
| Time | ofMillis | ofMilliseconds | routine | abbreviation |
| Time | ofNanos | ofNanoseconds | routine | abbreviation |
| Time | toMillis | toMilliseconds | routine | abbreviation |
| Time | toNanos | toNanoseconds | routine | abbreviation |
| Time | nanos | nanoseconds | routine | abbreviation |
| Time | ofEpochMilli | ofEpochMillisecond | routine | abbreviation |
| Time | toEpochMilli | toEpochMillisecond | routine | abbreviation |
| Time | nano | nanosecond | routine | abbreviation |
| Time | toNanoOfDay | toNanosecondOfDay | routine | abbreviation |
| Time | ofNanoOfDay | ofNanosecondOfDay | routine | abbreviation |
| Time | millis | milliseconds | parameter | abbreviation |
| Time | nanos | nanoseconds | parameter | abbreviation |
| Time | nano | nanosecond | parameter | abbreviation |
| Time | normalized | normalize | routine | verb for a changed copy |
| Unicode | NormalForm.NFC | Nfc | member | acronym as a word |
| Unicode | NormalForm.NFD | Nfd | member | acronym as a word |
| Unicode | NormalForm.NFKC | Nfkc | member | acronym as a word |
| Unicode | NormalForm.NFKD | Nfkd | member | acronym as a word |
| Unicode | graphemes | toGraphemes | routine | conversion |
| UnicodeWidths | BreakClass.CR | Cr | member | acronym as a word |
| UnicodeWidths | BreakClass.LF | Lf | member | acronym as a word |
| UnicodeWidths | BreakClass.ZWJ | Zwj | member | acronym as a word |
| UnicodeWidths | BreakClass.LV | Lv | member | acronym as a word |
| UnicodeWidths | BreakClass.LVT | Lvt | member | acronym as a word |
| Url | queryParams | queryParameters | routine | abbreviation |
| Url | params | parameters | parameter | abbreviation |
| Win32 | fromWide | ofWide | routine | conversion |
| Csv | CsvReader | Reader | type | #292: a type name doesn't repeat its unit |
| Csv | csvReader | reader | routine | made values are named after their type |
| Curl | wsRecv | wsReceive | routine | abbreviation |
| Curl | transfers | startTransfers | routine | a resource is acquired by a verb |
| Json | JValue | JsonValue | type | subject as a word, not a letter |
| Json | JNull | JsonNull | variant | subject as a word, not a letter |
| Json | JBoolean | JsonBoolean | variant | subject as a word, not a letter |
| Json | JNumber | JsonNumber | variant | subject as a word, not a letter |
| Json | JString | JsonString | variant | subject as a word, not a letter |
| Json | JArray | JsonArray | variant | subject as a word, not a letter |
| Json | JObject | JsonObject | variant | subject as a word, not a letter |
| JsonCodec | JsonDecoder | Decoder | type | #292: a type name doesn't repeat its unit |
| JsonCodec | JsonEncoder | Encoder | type | #292: a type name doesn't repeat its unit |
| LibArchive | ArchiveEntryKind.File | RegularFile | member | one concept, one name |
| LibArchive | ArchiveEntryKind.Symlink | SymbolicLink | member | one concept, one name |
| LibArchive | addDir | addDirectory | routine | abbreviation |
| LibArchive | written | bytes | routine | one concept, one name |
| LibArchive | ArchiveFormat | Format | type | #292: a type name doesn't repeat its unit |
| LibArchive | ArchiveEntryKind | EntryKind | type | #292: a type name doesn't repeat its unit |
| LibArchive | ArchiveEntries | Entries | type | #292: a type name doesn't repeat its unit |
| LibArchive | ArchiveReader | Reader | type | #292: a type name doesn't repeat its unit |
| LibArchive | ArchiveWriter | Writer | type | #292: a type name doesn't repeat its unit |
| Md4c | plainText | toPlainText | routine | conversion |
| Mvt | MvtPoint | Point | type | #292: a type name doesn't repeat its unit |
| Mvt | GeomType | GeometryType | type | abbreviation |
| Mvt | MvtFeature | Feature | type | #292: a type name doesn't repeat its unit |
| Mvt | MvtLayer | Layer | type | #292: a type name doesn't repeat its unit |
| Mvt | MvtTile | Tile | type | #292: a type name doesn't repeat its unit |
| OAuth2 | loopback | listenLoopback | routine | a resource is acquired by a verb |
| PasthonSource | wrapped | wrap | routine | verb for a changed copy |
| PasthonSource | formatted | format | routine | verb for a changed copy |
| PasthonSource | TypeDeclaration.params | parameters | field | abbreviation |
| PasthonSource | RoutineDeclaration.params | parameters | field | abbreviation |
| Rsvg | RsvgRectangle | Rectangle | type | #292: a type name doesn't repeat its unit |
| Sqlite | memoryDatabase | openMemoryDatabase | routine | a resource is acquired by a verb |
| Sqlite | exec | executeScript | routine | says what it runs |
| Sqlite | params | parameters | parameter | abbreviation |
| Toml | TValue | TomlValue | type | subject as a word, not a letter |
| Toml | TString | TomlString | variant | subject as a word, not a letter |
| Toml | TInteger | TomlInteger | variant | subject as a word, not a letter |
| Toml | TFloat | TomlFloat | variant | subject as a word, not a letter |
| Toml | TBoolean | TomlBoolean | variant | subject as a word, not a letter |
| Toml | TDateTime | TomlDateTime | variant | subject as a word, not a letter |
| Toml | TLocalDateTime | TomlLocalDateTime | variant | subject as a word, not a letter |
| Toml | TLocalDate | TomlLocalDate | variant | subject as a word, not a letter |
| Toml | TLocalTime | TomlLocalTime | variant | subject as a word, not a letter |
| Toml | TArray | TomlArray | variant | subject as a word, not a letter |
| Toml | TTable | TomlTable | variant | subject as a word, not a letter |
| Toml | TEntry | Member | type | #292: a type name doesn't repeat its unit |
| Toml | entries | members | routine | one concept, one name |
| Toml | TTable.entries | members | field | one concept, one name |
| Toml | valueText | toInlineString | routine | conversion |
| Xml | written | text | routine | one concept, one name |
| Xml | XmlAttribute | Attribute | type | #292: a type name doesn't repeat its unit |
| Xml | XmlEvent | Event | type | #292: a type name doesn't repeat its unit |
| Xml | XmlWriter | Writer | type | #292: a type name doesn't repeat its unit |
| Xml | XmlReader | Reader | type | #292: a type name doesn't repeat its unit |
| Xml | xmlWriter | writer | routine | made values are named after their type |
| Xml | xmlReader | reader | routine | made values are named after their type |
| XmlCodec | XmlDecoder | Decoder | type | #292: a type name doesn't repeat its unit |
| XmlCodec | XmlEncoder | Encoder | type | #292: a type name doesn't repeat its unit |
| Zlib | ZlibFormat | Format | type | #292: a type name doesn't repeat its unit |

## Changes to do by hand

`tools/Rename.pst` prints the places of a `changed` or `removed` name, as the code around
them changes too. A `moved` one only loses its unit where a call names it (`Math.abs(x)`),
which the tool does; `uses Math` goes where nothing else of it is used.

| Unit | Old | New | Kind | Rule |
|---|---|---|---|---|
| Math | abs | System.abs | moved | beside `min` and `max` |
| Json | field | (gives `Option[JsonValue]`, `None` where it gave `JNull`) | changed | one concept, one name |
| Json | asString | (`is JsonString(s)`) | removed | `is` reads a variant |
| Json | asBoolean | (`is JsonBoolean(b)`) | removed | `is` reads a variant |
| Json | asInteger | (`is JsonNumber(n)` with `parseInteger(n)`) | removed | `is` reads a variant |
| Toml | asString | (`is TomlString(v)`) | removed | `is` reads a variant |
| Toml | asInteger | (`is TomlInteger(v)`) | removed | `is` reads a variant |
| Toml | asBoolean | (`is TomlBoolean(v)`) | removed | `is` reads a variant |
| Toml | asDateTime | (`is TomlDateTime(v)`) | removed | `is` reads a variant |
| Toml | asLocalDateTime | (`is TomlLocalDateTime(v)`) | removed | `is` reads a variant |
| Toml | asLocalDate | (`is TomlLocalDate(v)`) | removed | `is` reads a variant |
| Toml | asLocalTime | (`is TomlLocalTime(v)`) | removed | `is` reads a variant |
| Toml | asReal | (`is TomlFloat(v)`) | removed | `is` reads a variant |
| Sqlite | asInteger | (`is SqlInteger(v)`) | removed | `is` reads a variant |
| Sqlite | asReal | (`is SqlReal(v)`; an integer column: `SqlInteger(n)`, then `Real(n)`) | removed | `is` reads a variant |
| Sqlite | asText | (`is SqlText(v)`) | removed | `is` reads a variant |
| Sqlite | asBlob | (`is SqlBlob(v)`) | removed | `is` reads a variant |
| Terminal | styled | (`applyStyle(text, s, stream: …)`; a call without `stream` writes `stream: Stream.Output`, as without one `applyStyle` always gives escape sequences) | changed | verb for a changed copy |

The first parameter of the style routines in `Terminal` (`bold`, `dim`, `italic`,
`underline`, `foreground`, `background`) is now `this`: they are called with the dot
(`style().bold()`), which the fix of `W0809` does.

## Names that two units share

A type name doesn't repeat its unit, so units that a program uses together can have a type
of one name. Where the plain name is used and nothing tells which is meant, that is
`E0110`, and the program writes the unit before it: `Xml.Node`, `Gumbo.Node`. A label in a
`case` needs no unit, nor does a program's own type, which goes before the imported ones.

| Name | Units |
|---|---|
| `Decoder`, `Encoder` | `Reflect` (the traits), `JsonCodec`, `XmlCodec`: a program that writes a codec by hand, or reads JSON and XML both, qualifies: `decodeOrder[ref JsonCodec.Decoder]` |
| `Element`, `Node` | `Xml` and `Gumbo` |
| `Text` | `Xml`, `Gumbo` and `Md4c` |
| `Event` | `Xml` and `Gtk` |
| `Attribute` | `Xml` and `Terminal` |
| `Member` | `Json` and `Toml` |
| `Reader` | `Xml`, `Csv` and `LibArchive` |
| `Writer` | `Xml` and `LibArchive` |
| `Format` | `Zlib` and `LibArchive` |
| `Image` | `Cairo` and `Md4c` |
| `Table` | `Display` and `Md4c` |
| `Progress` | `Display` and `Curl` |
| `Align` | `Display` and `Gtk` |
| `Level` | `Display` and `QrCode` |
| `Row` | `Gtk` and `Sqlite` |

A type of the program's own can now have the name of one of std's or lib's too. In its own
unit it hides the other, which then needs its unit (`Net.Address`); in a program that uses
both units, the plain name is `E0110`.

Routines that two units share are overloads, which the arguments tell apart: `toBytes`
(`Strings`, `Net`, `C`), `bytes` (`Binary`, `Streams`, `LibArchive`), `text` (`Xml`,
`Curl`, `Args`, `Gtk`), `toHex` (`Strings`, `Encoding`), `normalize` (`Paths`, `Numbers`,
`Time`, `Unicode`), `resolve` (`Paths`, `Url`), `wrap` (`PasthonSource`, `Display`),
`format` (`PasthonSource`, `Time`), `power` (`Math`, `Numbers`). `reader(text)` is in both
`Csv` and `Xml`, with a `String` first: a program that uses both writes `Csv.reader(text)`.
A program's own `abs(x: Real)` or `abs(x: Integer)` is `E0510` beside `System`'s, which does
the same: take it out. One of another integer type is an overload: `abs(-5)`, a literal,
takes `System`'s, and `abs(CInt(-5))` the program's own.
