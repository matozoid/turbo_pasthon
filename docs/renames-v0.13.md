# Renames of v0.13: std and lib

The renames of #236 and #228. The rule of each line is the "Decided with the user,
2026-12-17" point with that number in #236, or #228. A `member` is written with its enum
(`NormalForm.NFC`); its new name is the member's alone. A `parameter` is every parameter of
that name in the unit, so also the name at its named arguments. A `routine` with overloads
that keep their name is written with the type of its first parameter (`Option.get`). The
windows files of a unit are renamed alike.

## Renames

| Unit | Old | New | Kind | Rule |
|---|---|---|---|---|
| System | SetIter | SetIterator | type | 2 abbreviation: Iter |
| System | BitSetIter | BitSetIterator | type | 2 abbreviation: Iter |
| System | KeyIter | KeyIterator | type | 2 abbreviation: Iter |
| System | EntryIter | EntryIterator | type | 2 abbreviation: Iter |
| System | ListIter | ListIterator | type | 2 abbreviation: Iter |
| System | ArrayIter | ArrayIterator | type | 2 abbreviation: Iter |
| System | CharIter | CharIterator | type | 2 abbreviation: Iter |
| System | TakeIter | TakeIterator | type | 2 abbreviation: Iter |
| System | SkipIter | SkipIterator | type | 2 abbreviation: Iter |
| System | ZipIter | ZipIterator | type | 2 abbreviation: Iter |
| System | EnumerateIter | EnumerateIterator | type | 2 abbreviation: Iter |
| System | pred | predicate | parameter | 2 abbreviation |
| System | Option.get | value | routine | #228: `get` is a lookup that may find nothing |
| System | Result.get | value | routine | #228: `get` is a lookup that may find nothing |
| Collections | DequeIter | DequeIterator | type | 2 abbreviation: Iter |
| Collections | SortedMapIter | SortedMapIterator | type | 2 abbreviation: Iter |
| Collections | SortedKeyIter | SortedKeyIterator | type | 2 abbreviation: Iter |
| IO | writeErr | writeError | routine | 2 abbreviation |
| IO | writelnErr | writelnError | routine | 2 abbreviation |
| C | fromCString | ofCString | routine | 7 conversion |
| C | fromCBytes | ofCBytes | routine | 7 conversion |
| C | bytesFromC | toCBytes | routine | 7 conversion |
| C | fromHandle | ofHandle | routine | 7 conversion |
| Clock | monotonicMillis | monotonicMilliseconds | routine | 2 abbreviation: Millis/Nanos |
| Clock | monotonicNanos | monotonicNanoseconds | routine | 2 abbreviation: Millis/Nanos |
| Encoding | fromBase64 | ofBase64 | routine | 7 conversion |
| Encoding | fromBase64Url | ofBase64Url | routine | 7 conversion |
| Encoding | fromHex | ofHex | routine | 7 conversion |
| Encoding | fromUtf8 | ofUtf8 | routine | 7 conversion |
| Encoding | fromUtf16 | ofUtf16 | routine | 7 conversion |
| Encoding | fromUtf16Le | ofUtf16Le | routine | 7 conversion |
| Encoding | fromUtf16Be | ofUtf16Be | routine | 7 conversion |
| Env | homeDir | homeDirectory | routine | 2 abbreviation: Dir |
| Env | configDir | configDirectory | routine | 2 abbreviation: Dir |
| Env | dataDir | dataDirectory | routine | 2 abbreviation: Dir |
| Env | cacheDir | cacheDirectory | routine | 2 abbreviation: Dir |
| Env | stateDir | stateDirectory | routine | 2 abbreviation: Dir |
| Files | currentDir | currentDirectory | routine | 2 abbreviation: Dir |
| Files | isDir | isDirectory | routine | 2 abbreviation: Dir |
| Files | listDir | listDirectory | routine | 2 abbreviation: Dir |
| Files | tempDir | tempDirectory | routine | 2 abbreviation: Dir |
| Files | changeDir | changeDirectory | routine | 2 abbreviation: Dir |
| Files | makeDir | makeDirectory | routine | 2 abbreviation: Dir |
| Files | removeDir | removeDirectory | routine | 2 abbreviation: Dir |
| Files | makeDirs | makeDirectories | routine | 2 abbreviation: Dir |
| Hashes | sha1Hex | toSha1Hex | routine | 7 conversion |
| Hashes | sha256Hex | toSha256Hex | routine | 7 conversion |
| Math | isNaN | isNan | routine | 3 acronym as a word |
| Net | Address | NetAddress | type | 4 general type name |
| Net | Connection | NetConnection | type | 4 general type name |
| Numbers | pow | power | routine | 6 one concept, one name |
| Numbers | powMod | powerModulo | routine | 6 one concept, one name |
| Numbers | normalized | normalize | routine | 1 verb for a changed copy |
| Numbers | rescaled | rescale | routine | 1 verb for a changed copy |
| Paths | normalized | normalize | routine | 1 verb for a changed copy |
| Paths | resolved | resolve | routine | 1 verb for a changed copy |
| Paths | ext | extension | parameter | 2 abbreviation |
| Processes | dir | directory | parameter | 2 abbreviation: Dir |
| Binary | toBytes | bytes | routine | 6 one concept, one name |
| Streams | contents | bytes | routine | 6 one concept, one name |
| Reflect | Tag | ReflectTag | type | 4 general type name |
| Reflect | Kind | ReflectKind | type | 4 general type name |
| Reflect | Value | ReflectValue | type | 4 general type name |
| Reflect | VNone | ReflectNone | variant | 5 subject as a word, not a letter |
| Reflect | VBoolean | ReflectBoolean | variant | 5 subject as a word, not a letter |
| Reflect | VInteger | ReflectInteger | variant | 5 subject as a word, not a letter |
| Reflect | VReal | ReflectReal | variant | 5 subject as a word, not a letter |
| Reflect | VString | ReflectString | variant | 5 subject as a word, not a letter |
| Reflect | VList | ReflectList | variant | 5 subject as a word, not a letter |
| Reflect | VRecord | ReflectRecord | variant | 5 subject as a word, not a letter |
| Reflect | VVariant | ReflectVariant | variant | 5 subject as a word, not a letter |
| Reflect | Kind.RecordKind | Record | member | 6 one concept, one name |
| Reflect | Kind.WrapperKind | Wrapper | member | 6 one concept, one name |
| Reflect | Kind.UnionKind | Union | member | 6 one concept, one name |
| Reflect | Kind.EnumKind | Enum | member | 6 one concept, one name |
| Reflect | fromValue | ofValue | routine | 7 conversion |
| Strings | fromBytes | ofBytes | routine | 7 conversion |
| Strings | hexText | toHex | routine | 7 conversion |
| Strings | binaryText | toBinary | routine | 7 conversion |
| Strings | sub | part | parameter | 2 abbreviation |
| Terminal | Stream | TerminalStream | type | 4 general type name |
| Terminal | Size | TerminalSize | type | 4 general type name |
| Terminal | Color | TerminalColor | type | 4 general type name |
| Terminal | Attribute | TerminalAttribute | type | 4 general type name |
| Terminal | Style | TerminalStyle | type | 4 general type name |
| Terminal | Key | TerminalKey | type | 4 general type name |
| Time | ofMillis | ofMilliseconds | routine | 2 abbreviation: Millis/Nanos |
| Time | ofNanos | ofNanoseconds | routine | 2 abbreviation: Millis/Nanos |
| Time | toMillis | toMilliseconds | routine | 2 abbreviation: Millis/Nanos |
| Time | toNanos | toNanoseconds | routine | 2 abbreviation: Millis/Nanos |
| Time | nanos | nanoseconds | routine | 2 abbreviation: Millis/Nanos |
| Time | ofEpochMilli | ofEpochMillisecond | routine | 2 abbreviation: Millis/Nanos |
| Time | toEpochMilli | toEpochMillisecond | routine | 2 abbreviation: Millis/Nanos |
| Time | nano | nanosecond | routine | 2 abbreviation: Millis/Nanos |
| Time | toNanoOfDay | toNanosecondOfDay | routine | 2 abbreviation: Millis/Nanos |
| Time | ofNanoOfDay | ofNanosecondOfDay | routine | 2 abbreviation: Millis/Nanos |
| Time | millis | milliseconds | parameter | 2 abbreviation: Millis/Nanos |
| Time | nanos | nanoseconds | parameter | 2 abbreviation: Millis/Nanos |
| Time | nano | nanosecond | parameter | 2 abbreviation: Millis/Nanos |
| Time | normalized | normalize | routine | 1 verb for a changed copy |
| Unicode | NormalForm.NFC | Nfc | member | 3 acronym as a word |
| Unicode | NormalForm.NFD | Nfd | member | 3 acronym as a word |
| Unicode | NormalForm.NFKC | Nfkc | member | 3 acronym as a word |
| Unicode | NormalForm.NFKD | Nfkd | member | 3 acronym as a word |
| UnicodeWidths | BreakClass.CR | Cr | member | 3 acronym as a word |
| UnicodeWidths | BreakClass.LF | Lf | member | 3 acronym as a word |
| UnicodeWidths | BreakClass.ZWJ | Zwj | member | 3 acronym as a word |
| UnicodeWidths | BreakClass.LV | Lv | member | 3 acronym as a word |
| UnicodeWidths | BreakClass.LVT | Lvt | member | 3 acronym as a word |
| Url | queryParams | queryParameters | routine | 2 abbreviation |
| Win32 | fromWide | ofWide | routine | 7 conversion |
| Curl | Request | CurlRequest | type | 4 general type name |
| Curl | Response | CurlResponse | type | 4 general type name |
| Curl | Header | CurlHeader | type | 4 general type name |
| Curl | wsRecv | wsReceive | routine | 2 abbreviation |
| Gumbo | Node | HtmlNode | type | 4 general type name |
| Gumbo | Element | HtmlElement | variant | 4 general type name |
| Gumbo | Text | HtmlText | variant | 4 general type name |
| Json | JValue | JsonValue | type | 5 subject as a word, not a letter |
| Json | JNull | JsonNull | variant | 5 subject as a word, not a letter |
| Json | JBoolean | JsonBoolean | variant | 5 subject as a word, not a letter |
| Json | JNumber | JsonNumber | variant | 5 subject as a word, not a letter |
| Json | JString | JsonString | variant | 5 subject as a word, not a letter |
| Json | JArray | JsonArray | variant | 5 subject as a word, not a letter |
| Json | JObject | JsonObject | variant | 5 subject as a word, not a letter |
| Json | Member | JsonMember | type | 6 one concept, one name |
| LibArchive | ArchiveEntryKind.File | RegularFile | member | 6 one concept, one name |
| LibArchive | ArchiveEntryKind.Symlink | SymbolicLink | member | 6 one concept, one name |
| LibArchive | addDir | addDirectory | routine | 2 abbreviation: Dir |
| LibArchive | written | bytes | routine | 6 one concept, one name |
| Md4c | Text | MarkdownText | variant | 4 general type name |
| Md4c | plainText | toPlainText | routine | 7 conversion |
| PasthonSource | wrapped | wrap | routine | 1 verb for a changed copy |
| PasthonSource | formatted | format | routine | 1 verb for a changed copy |
| Pcre2 | Regex | Pcre2Regex | type | 4 general type name |
| Pcre2 | Match | Pcre2Match | type | 4 general type name |
| Pcre2 | Group | Pcre2Group | type | 4 general type name |
| Pcre2 | Flag | Pcre2Flag | type | 4 general type name |
| Toml | TValue | TomlValue | type | 5 subject as a word, not a letter |
| Toml | TString | TomlString | variant | 5 subject as a word, not a letter |
| Toml | TInteger | TomlInteger | variant | 5 subject as a word, not a letter |
| Toml | TFloat | TomlFloat | variant | 5 subject as a word, not a letter |
| Toml | TBoolean | TomlBoolean | variant | 5 subject as a word, not a letter |
| Toml | TDateTime | TomlDateTime | variant | 5 subject as a word, not a letter |
| Toml | TLocalDateTime | TomlLocalDateTime | variant | 5 subject as a word, not a letter |
| Toml | TLocalDate | TomlLocalDate | variant | 5 subject as a word, not a letter |
| Toml | TLocalTime | TomlLocalTime | variant | 5 subject as a word, not a letter |
| Toml | TArray | TomlArray | variant | 5 subject as a word, not a letter |
| Toml | TTable | TomlTable | variant | 5 subject as a word, not a letter |
| Toml | TEntry | TomlMember | type | 6 one concept, one name |
| Xml | Node | XmlNode | type | 4 general type name |
| Xml | Element | XmlElement | variant | 4 general type name |
| Xml | Text | XmlText | variant | 4 general type name |
| Xml | written | text | routine | 6 one concept, one name |

## Changes to do by hand

`tools/Rename.pst` prints the places of a `changed` or `removed` name, as the code around
them changes too; a `moved` one needs nothing but losing its unit where a call names it
(`Math.abs(x)`), which the tool does.

| Unit | Old | New | Kind | Rule |
|---|---|---|---|---|
| Math | abs | System.abs | moved | 8 home |
| Json | field | (gives `Option[JsonValue]`) | changed | 6 one concept, one name |
| Json | asString | (`is JsonString(s)`) | removed | 7 conversion |
| Json | asBoolean | (`is JsonBoolean(b)`) | removed | 7 conversion |
| Json | asInteger | (`is JsonNumber(n)` with `parseInteger(n)`) | removed | 7 conversion |
| Toml | asString | (`is TomlString(v)`) | removed | 7 conversion |
| Toml | asInteger | (`is TomlInteger(v)`) | removed | 7 conversion |
| Toml | asBoolean | (`is TomlBoolean(v)`) | removed | 7 conversion |
| Toml | asDateTime | (`is TomlDateTime(v)`) | removed | 7 conversion |
| Toml | asLocalDateTime | (`is TomlLocalDateTime(v)`) | removed | 7 conversion |
| Toml | asLocalDate | (`is TomlLocalDate(v)`) | removed | 7 conversion |
| Toml | asLocalTime | (`is TomlLocalTime(v)`) | removed | 7 conversion |
| Toml | asReal | (`is TomlFloat(v)`) | removed | 7 conversion |
| Sqlite | asInteger | (`is SqlInteger(v)`) | removed | 7 conversion |
| Sqlite | asReal | (`is SqlReal(v)`; an integer column: `SqlInteger(n)`, then `Real(n)`) | removed | 7 conversion |
| Sqlite | asText | (`is SqlText(v)`) | removed | 7 conversion |
| Sqlite | asBlob | (`is SqlBlob(v)`) | removed | 7 conversion |

## Not decided: left as they are

Names where the decided rules point two ways, or say nothing clear. None is renamed.

- **Abbreviations that the decision doesn't name**: `temp` and `config` in
  `Files.tempDirectory` and `Env.configDirectory` (only `Dir` was written out);
  `LibArchive.addSymlink` (its entry's kind is now `SymbolicLink`); `params`
  (`Url.buildQuery` and `withQuery`, `Sqlite`'s `bind`, `execute`, `query` and `queryRow`,
  `PasthonSource`'s `TypeDeclaration.params` and `RoutineDeclaration.params`);
  `Sqlite.exec` beside `execute`; `Mvt.GeomType`; `LibC.ITimerVal.micros` and
  `intervalMicros`.
- **libcurl's own option names** as fields of `CurlRequest`: `timeoutMs`, `maxRecvSpeed`,
  `maxRedirs`. The unit says it keeps libcurl's names; §2.5 wants whole words.
- **`…Text` routines** whose `to…` name isn't clear: `Strings.realText(x, maxDecimals)`
  (`toReal` would be wrong; an overload of `toString`?) and `Toml.valueText(t)` (one value
  on a line, where `toString(t)` writes a document).
- **`bytes` as a conversion**: `Strings.bytes(s)` and `Net.bytes(a)` turn a value into
  bytes (`toBytes` by the conversion rule), or read a part (`bytes` by the rule for parts).
- **General type names that the decision doesn't list**: `Xml.Document`, `Comment`,
  `Instruction`, `Doctype`, `StartTag`, `EndTag`; Md4c's other variants (`Link`, `Image`,
  `Html`, `Heading`, `Table`, ...) with `Inline` and `Block`; `TerminalKey`'s variants
  (`Enter`, `Home`, `Delete`, `Unknown`, ...); `Curl.Progress` beside `Display.Progress`;
  `Display.Table` beside `Md4c.Table`; `Display.Level` beside `QrCode.Level`;
  `Display.Align` beside `Gtk.Align`; `Curl.Features`; `OAuth2`'s `Token`, `Provider` and
  `Pending`; `Gtk.Event`, `Row`, `Bounds` and `Cursor`; `Sqlite.Row`, `Statement` and
  `Transaction`.
- **`Toml.entries` and `TomlTable.entries`** give `TomlMember`s now; `JsonObject` has
  `members`.
- **Verbs for changed copies**: `Terminal.styled(text, s, stream)` is a participle; its verb,
  `applyStyle`, is taken by the routine that ignores the stream.
- **Acquiring a resource**: `Net.udp`, `Signals.signals`, `Curl.transfers`,
  `OAuth2.loopback` and `Sqlite.memoryDatabase` acquire one, but are named after the value
  they make, which §2.5 asks of making a value.
- **`C.toCBytes`** (was `bytesFromC`) is renamed as decided, but reads against the rule: it
  copies *from* C memory into a Pasthon list, where `toX(v)` turns `v` into an `X`, and
  `toCString` beside it goes the other way. By the rule it would be `ofCBytes` too, which
  `fromCBytes` has (giving a `String`).

## Names that now stand in two units often used together

All are overloads that the argument types tell apart, so no call becomes ambiguous:

- `toHex`: `Strings` (an `Integer`) and `Encoding` (a `List[Byte]`).
- `normalize`: `Paths`, `Numbers`, `Time` and `Unicode`; `resolve`: `Paths` and `Url`;
  `wrap`: `PasthonSource` and `Display`; `format`: `PasthonSource` and `Time`; `power`:
  `Math` and `Numbers`.
- `bytes`: `Strings`, `Net`, `Binary`, `Streams` and `LibArchive`; `text`: `Xml`, `Curl`,
  `Args` and `Gtk`.
- `abs` in `System`: a program's own `abs` of another integer type is now an overload beside
  it. `abs(-5)`, a literal, takes `System`'s; `abs(CInt(-5))` the program's own.
- `TerminalSize`: `Terminal` and `TerminalSystem`, which only `Terminal` uses.
- Parameters `extension`, `directory` and `nanosecond` hide the function of that name inside
  the routine only.
