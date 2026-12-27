# Issues

The issue tracker of Turbo Pasthon: bugs, shortcomings and requests, for the compiler,
the tools, the language and the standard units.

- **To report one**, add it at the end of *Open* with the next number: a heading that
  says what is wrong, a line with the area (bug, runtime, code generator, tooling,
  diagnostics, language, library) and the date and who reports it, then what happens, how to see
  it and, for a request, what is asked for. One issue per problem.
- **To close one**, move it to *Closed*, newest first, with a line that says how it
  ended: `fixed in 2a9e0c7`, `won't do: why`, or `duplicate of #N`. Numbers are never
  reused.
- **A change to the language** comes in steps: the new form is accepted next to the old
  one until a seed release knows it, then std and the compiler move over and the old
  form goes.
- What was tried and didn't pay, with its measurements, goes in
  [compiler-notes.md](compiler-notes.md), not here.

## Open

### #48 `Crypto` and `Tls`: cryptography, on OpenSSL

library · request · low priority · reported 2026-12-06

Two units in `lib/openssl`, one per library: `Crypto` on `libcrypto.so.3` (SHA-2,
HMAC, AES-GCM and ChaCha20-Poly1305, Ed25519 and X25519, PBKDF2 and scrypt, random
bytes from the system, constant-time comparison) and `Tls` on `libssl.so.3` (a TLS
client and server over `Net`'s sockets, with certificate checking on by default). Uses:
passwords, tokens and signatures, encrypted files, HTTPS servers, any protocol over
TLS. (libsodium is the smaller alternative for `Crypto`; OpenSSL has TLS too.)

2026-12-26, from #56: a service needs a part of `Crypto` first: HMAC, comparing in constant time, scrypt and PBKDF2, and checking RS256 (#198). Argon2 where OpenSSL has
it. `Tls` can wait, as a proxy in front of a service does it.

### #49 `Pango` and `PangoCairo`: text layout, on Pango

library · request · medium priority · reported 2026-12-06

Two units in `lib/pango`, one per library: `Pango` (`libpango-1.0.so.0`: fonts,
layout of paragraphs with wrapping, alignment, markup, bidirectional text, measuring)
and `PangoCairo` (`libpangocairo-1.0.so.0`: drawing a layout with a `Cairo` surface).
Cairo's own text calls lay out nothing and handle few scripts. Uses: labels on maps
(did draws street names), charts, generated images and PDFs, custom GTK widgets.

### #50 `Sdl2` and its companions: games and media, on SDL2

library · request · low priority · reported 2026-12-06

SDL2 and the libraries made to go with it, together in `lib/sdl2` as GTK's are in
`lib/gtk3`, one unit per shared library:

- `Sdl2` (`libSDL2-2.0.so.0`): a window with a renderer or a pixel buffer, keyboard,
  mouse, gamepad and touch events as values (polled, as `Gtk`'s are), audio output
  from a buffer the program fills, and timing. A source for #32's `wait`.
- `Sdl2Image` (`libSDL2_image-2.0.so.0`): loading PNG, JPEG, WebP and other images into
  surfaces and textures.
- `Sdl2Mixer` (`libSDL2_mixer-2.0.so.0`): sound effects and music (WAV, OGG, MP3, FLAC,
  MOD) mixed on channels, with volume and fades.
- `Sdl2Ttf` (`libSDL2_ttf-2.0.so.0`): drawing text with TrueType and OpenType fonts.
- `Sdl2Net` (`libSDL2_net-2.0.so.0`), only if `Net` (#43) doesn't cover a game's needs.

Uses: games, emulators, visualizations and media tools, where GTK's widgets aren't
wanted.

### #51 `Proj`: coordinate transformations, on PROJ

library · request · low priority · reported 2026-12-06

A library on PROJ (`libproj.so.25`), in `lib/proj`: a transformation between two
coordinate reference systems (EPSG codes, WKT, PROJ strings) as a resource record,
applied to one point or a list, with the axis order made explicit. Uses: maps and GIS
(did shows imagery in other projections than Web Mercator), surveying data, GPS
tracks.

### #52 `Postgres`: a PostgreSQL client, on libpq

library · request · high priority · reported 2026-12-06

A library on libpq (`libpq.so.5`), in `lib/postgres`: a connection as a resource
record, queries with bound parameters, rows read as typed values, transactions,
`LISTEN`/`NOTIFY`, and the connection as a source for #32's `wait` (libpq's
non-blocking calls). Uses: web services and tools that work with a shared database.

2026-12-26, from #56 (docs/backend.md): this is the one thing that stops a first backend service. To add to what is asked: rows into records by `Reflect`; `numeric` as `Decimal`,
`timestamptz` as `Instant`, `uuid`, `jsonb`, arrays, null as `None`; the `SQLSTATE` of an error as a field; an error that tells a lost connection; a time
limit for a statement, and a wait that ends when the worker is stopped. No pool: each worker has its own connection. Needed on this machine: libpq with
its headers, and a PostgreSQL server for the tests.

Decided with the user, 2026-12-26: high priority, and PostgreSQL with libpq's headers may be installed on this machine for it.

### #54 `Sdl3` and its companions: SDL3

library · request · low priority · reported 2026-12-06

SDL3 and its companion libraries, together in `lib/sdl3`, one unit per shared library,
as #50 has them for SDL2. SDL3 is SDL's current line; SDL2 gets fixes only. They differ
enough to be units of their own rather than one unit over both: SDL3 renames most
calls, gives errors as `false` returns, adds a GPU API, properties, storage, file and
camera access, and its audio streams replace SDL2's callback.

- `Sdl3` (`libSDL3.so.0`): windows, the 2D renderer, the GPU API, events (polled, as
  `Gtk`'s are), audio streams, gamepads, timing. A source for #32's `wait`.
- `Sdl3Image` (`libSDL3_image.so.0`), `Sdl3Mixer` (`libSDL3_mixer.so.0`) and `Sdl3Ttf`
  (`libSDL3_ttf.so.0`): as their SDL2 versions in #50; all three have stable 3.x
  releases.
- `Sdl3Net` (`libSDL3_net.so.0`): only once it has a stable release, and only if `Net`
  (#43) doesn't cover a game's needs.

Ubuntu 24.04, which CI runs on, doesn't package SDL3 as far as I know, so its tests
need SDL3 built or a later Ubuntu. Which of #50 and #54 to do first is open: SDL2 runs
everywhere today, SDL3 is where new programs go.

### #55 Qt, through a C layer

library · request · low priority · reported 2026-12-06

Qt is C++ and has no C interface, and Pasthon only calls C (SPEC §10): its classes are
C++ name-mangled symbols, vtables and object layouts that depend on the compiler,
signals and slots come from moc, and much of the API is subclassing (`QWidget` with
overridden virtual methods) and templates. None of it can be declared in an `external`
block. The ways to it:

1. **Calling the C++ symbols directly:** tied to one compiler's ABI, broken by each Qt
   release, and no subclassing. Not done.
2. **An existing C layer:** DOtherSide (a C library over QML/Qt Quick, as Nim uses
   Qt): the UI in QML, the program's logic and models behind it through calls and
   callbacks, which fits Pasthon's model. One unit for its `.so` in `lib/qt6`. It isn't
   packaged in Ubuntu as far as I know, and Qt Widgets stay out of reach.
3. **Our own C glue over Qt Widgets:** a C++ library that exposes the widgets,
   layouts and signals as C functions and callbacks, built with a C++ compiler and
   shipped as its own `.so` in `lib/qt6`, with a unit over it shaped as `Gtk` (as Go's
   miqt binds Qt). The most work, and CI needs a C++ toolchain and Qt's development
   packages.

Plan: 2 first, to try Qt cheaply; 3 if Qt is to stay. Not urgent: `Gtk` covers native
desktop programs.

### #59 wxWidgets, through a C layer

library · request · low priority · reported 2026-12-06

wxWidgets (named wxWindows until 2004) draws with each platform's own widgets: GTK on
Linux, Win32 on Windows, Cocoa on macOS. One unit would give native-looking desktop
programs on all three, where `Gtk` looks foreign outside Linux. Like Qt (#55) it is C++
with no C interface, so Pasthon (SPEC §10) needs a C layer under it:

1. **wxC,** the C layer wxHaskell built (and wxEiffel before it): a flat C function per
   method, with callbacks for events. It is old and follows wxWidgets 3.0 at best, and
   it isn't packaged in Ubuntu.
2. **Our own C glue:** a small C++ library exposing the frames, sizers, controls and
   events that programs use, built with a C++ compiler and shipped as its own `.so` in
   `lib/wx`, with a unit over it shaped as `Gtk`. CI then needs a C++ toolchain and
   `libwxgtk3.2-dev`.

Plan: 2, if a native look on Windows and macOS is wanted before #57's multiplatform
work decides how Pasthon draws its UIs. Not urgent: `Gtk` covers Linux desktop programs.

2026-12-26, from #57: the user chose widgetlink (docs/multiplatform-ui.md), whose display servers can use each platform's own widgets. So this isn't needed any more for the look on Windows and macOS.

### #89 Reflection, phase 2: what phase 1 showed the language needs

language · request · medium priority · from #33, 2026-12-08

Phase 1 (#33) is in: `Reflect`, `tools/Reflect`, `JsonCodec`, `XmlCodec`,
`examples/reflect`. Using it showed where the language makes it awkward. Each point
below is its own decision, with phase 1's code to judge it by:

- **Lambda parameters can't have types.** So `jsonKey((o: Order) => o.maxZoom, "k")`
  doesn't parse, and a tag names both types instead:
  `jsonKey[Order, Integer]((o) => o.maxZoom, "k")`. The other way would be partial
  type arguments (`jsonKey[Order]`, the rest inferred). Phase 2's marks as syntax would
  make this moot.
- **Function types can't have `var` parameters.** So a codec can't be a
  `function(var D): ...` value. Readers and writers live behind a `ref`, and the traits
  take `this`, not `var this`.
- **A generic routine is a value only once instantiated.** The entry point therefore
  names the format: `decodeOrder[ref JsonDecoder]`. The trait function without
  `this` (below) would remove that.
- **Inference doesn't widen to the union.** `Entry(key: "a", value: VInteger(1))` is an
  `Entry[String, VInteger]`, and so is a `List` of `Entry(key, TString(...))`, so
  `Toml` kept its own `TEntry`. The expected type could guide the type arguments.
- **A user type named as one of `System`'s** (`Order`) is ambiguous, so the generated
  code qualifies the unit's types (`Orders.Order`).
- From #33's plan, still to decide: the generated code made by the compiler (nothing to
  go stale, non-exported fields reachable); marks and tags as syntax (#58); a trait
  function without `this` (`Json.decode[Order](text)`); generic trait functions for a
  typed field visitor; per-instance generics.

2026-12-17, from deciding #217: a JSON (or XML) name per enum member is a tag on the
member, which `tools/Reflect` turns into its `case`; its enum codecs now write a member
only by its Pasthon name.

Looked at again, 2026-12-18. Solved by now: inference widens to the union
(`List[Pair[String, Value]]` takes `Pair(key: "a", value: Num(n: 1))`), and a program's own
`Order` hides `System`'s, and function types have `var` parameters (#325). Still open:
lambda parameters with types, a trait function without `this`, and what is listed as "still
to decide".

Decided with the user, 2026-12-19: lambda parameters get no types. `key[Order, Integer](...)`
or a type at the variable says it already.

### #95 Text in other encodings

library · request · low priority · reported 2026-12-08

`String` is UTF-8 only, and `fromBytes` turns invalid UTF-8 into U+FFFD. `Encoding`
converts UTF-16 (#35), but text in a legacy 8-bit encoding (Latin-1, Windows-1252) from
a file or an old server can't be read as written. Free Pascal has code page units and
`cwstring`. A conversion to and from UTF-8 (iconv in libc, or tables for the few that
matter) would be enough. Wait for a need.

### #139 Investigate: plugins, as a text editor written in Pasthon would load them

language · request · low priority · reported 2026-12-14, from the user

A program that others extend, such as a text editor with plugins for languages,
formatters and commands, needs a way to load code that wasn't built with it. Pasthon has
none: `pst build` writes executables only, each with its own runtime (reference
counting, allocation, panics) laid out for that program, and a program calls only C
(SPEC §10). Find out which way fits Pasthon, and file the pieces as issues. The ways to
weigh:

- **Plugins as processes**, speaking a protocol over pipes or a socket (JSON messages,
  as the Language Server Protocol does): a crash or a hang stays in the plugin, any
  language can write one, and nothing new is needed in the compiler. Calls cost a
  message each, and the plugin sees only what the protocol sends.
- **Plugins as shared libraries**, loaded with `dlopen`: fast calls and access to the
  editor's values. It needs `pst build` to write a shared library, one runtime shared by
  the program and its plugins, a stable layout for what crosses between them (records,
  strings, lists, `ref`s, traits), and a version check. Native code loaded at run time
  is outside what the compiler can check (SPEC §1, no undefined behaviour outside
  `unsafe`).
- **Plugins as WebAssembly**, run in a sandbox (wasmtime's C API): any language, limits
  on memory and time, no access but what the editor gives. It needs Pasthon to compile
  to WebAssembly, or plugins in other languages only.
- **Plugins as Pasthon source**, built into the editor (the editor rebuilt with them)
  or run by an interpreter of Pasthon in it: one language and full checking, at the
  cost of a rebuild, or of an interpreter to write.

For each: how a plugin is found and loaded, what API the editor offers it (a trait a
plugin implements, events it subscribes to), how versions of that API are kept apart,
what a plugin may touch, and whether it can be reloaded without restarting the editor.

**Decided by the user, 2026-12-27:** what loads code into a running program is built once, for plugins and for the REPL (#526).

### #140 `Ini`: reading and writing INI files

library · request · low priority · reported 2026-12-14, from the user

INI files hold the settings of many programs: Windows' `.ini` files, freedesktop's
`.desktop` files and `~/.config` files, systemd's units, git's config, PHP's and
Mercurial's. Pasthon reads TOML (#44) and JSON, but not these. A library in `lib/ini`,
written in Pasthon as `Toml` is: sections (`[name]`), keys with values (`key=value`),
comments (`;` and `#` at the start of a line), and keys before the first section.

INI has no one standard, so the dialects that matter are named and chosen, not guessed:
the Windows profile rules (`GetPrivateProfileString`: no quotes or escapes, case-blind
names, the first of repeated keys), the Desktop Entry Specification (groups,
`key[locale]`, escapes `\s \n \t \\`, lists split at `;`, case-sensitive) and git's
(`[section "sub"]`, quoted values with escapes, `\` continuing a line, repeated keys as
several values). Also: values read as text, with typed getters for numbers and booleans
(each dialect's spelling of true and false); and writing a file back with its comments,
order and blank lines kept, so a program can change one setting in a file a person
edits.

### #141 `Usb`: talking to USB devices, on libusb

library · request · low priority · reported 2026-12-14, from the user

A library on libusb (`libusb-1.0.so.0`, installed here), in `lib/libusb`: finding
devices (vendor and product id, bus and address, their descriptors: configurations,
interfaces, endpoints, and the strings for maker, product and serial number), opening
one as a resource record, claiming an interface (detaching the kernel's driver where
asked), and transfers: control, bulk and interrupt, with a timeout and libusb's errors
as text. Synchronous calls first; libusb's asynchronous transfers and hotplug
notifications later, with its file descriptors as a source for #32's `wait`, as `Gtk`'s
main context is. Uses: programming and reading microcontrollers and their boards,
measuring instruments, MIDI and HID devices without a kernel driver, firmware updates.
Linux allows a device only to users the udev rules let in, which the docs should say.

### #142 Protocol buffers: messages from `.proto` files

library · request · low priority · reported 2026-12-14, from the user

Protocol buffers are how many services and file formats encode their data: gRPC,
Mapbox vector tiles (`Mvt` reads them by hand), OSM's PBF, Google's and others' APIs.
Pasthon has the pieces (`Binary`'s varints and zigzag, #38) but no messages. Asked for:

- **A generator** that writes a unit per `.proto` file: a record per message, an enum
  per enum, a union per `oneof`, and `decodeT(bytes)` and `encodeT(x)` for each. It
  covers proto2, proto3 and editions: messages, nested ones, enums, `repeated`, `map`,
  `oneof`, `optional`, `import`, packages and options. The way protobuf's other
  languages are made is a `protoc` plugin, `protoc-gen-pasthon`: `protoc` parses the
  files and hands the plugin their descriptors (a `CodeGeneratorRequest`, itself a
  protobuf message, which the plugin decodes with code written once by hand or
  generated from `descriptor.proto`). That leaves the language's rules to `protoc`. A
  parser of its own, as `tools/Reflect` reads Pasthon, would work without `protoc` but
  must follow those rules itself; decide between them.
- **A runtime unit**, `Protobuf`, written in Pasthon on `Binary`: the wire format
  (varint, 64-bit, length-delimited and 32-bit fields, packed and unpacked repeated
  fields), unknown fields kept and written back, defaults as each syntax gives them,
  proto3's open enums, and the well-known types where they meet std (`Timestamp` and
  `Duration` as `Time`'s, wrappers as `Option`).
- Errors as `Result` with the field and offset, never a panic on bad input.

Then `Mvt` can read its tiles through it. gRPC is a step after this: it needs HTTP/2
(`Curl` has it), streaming, and the generator writing clients and servers, and belongs
with #56's services.

Needed now, 2026-12-17, by widgetlink (`~/dev/widgetlink`), whose second implementation,
in Pasthon, speaks its protocol (`widgetlink-protocol/src/main/proto/protocol.proto`):
proto3 messages, one enum, `oneof`, `repeated`, `string` and `int32`, no maps or
imports, each message sent with a varint length in front, as Java's `writeDelimitedTo`
does. That subset is enough for a first version, and widgetlink's Java side gives bytes
to test against. The runtime wants `readDelimited`/`writeDelimited` for such streams.
`protoc` 3.21.12 is installed here. Its package doesn't ship `plugin.proto`, only
`descriptor.proto`.

2026-12-17: the user gave #142 to the widgetlink session, and Pasthon provides what it
needs. The first version is in the worktree `~/dev/turbo_pasthon-protobuf`, branch
`protobuf`, `lib/protobuf/` (not committed yet):

- `Protobuf`: the wire format (`readField`, the `...Of` readers per type, which check the
  wire type, and the `write...Field` writers), packed fields both ways, unknown fields
  kept (`writeField`), and `delimited`/`DelimitedReader` for length-prefixed messages on a
  stream. 9 tests.
- `ProtocPlugin`: `CodeGeneratorRequest`, `CodeGeneratorResponse` and the part of
  `descriptor.proto` they need, written by hand, in the shape the generator writes. 3 tests.
- `ProtocGenPasthon`: the plugin. Decided: protoc's plugin, not a parser of our own.
  Mapping: a record per message, fields with presence as `Option`, `List`, `Map`, a
  oneof as an `Option` of a union of wrappers, enums as enums with `number(e)` and a
  lookup by number (until #217), keywords plus `Field` (#220), `unknownFields`
  exported (#222). Not yet: groups, extensions, editions, `[default = ...]`, imports from
  other directories.
- `tests/`: three .proto files, their generated units, and bytes from `protoc --encode`
  that the units read and write back byte for byte. 8 tests. Widgetlink's
  `protocol.proto` also comes through protoc's `--decode` and `--encode` unchanged.

Next: generating `ProtocPlugin` from `descriptor.proto` and `plugin.proto`, and Mvt on
`Protobuf`. SPEC §14.1 needs its row.

2026-12-18: the user moved this work to widgetlink: it lives in widgetlink's worktree
`~/dev/widgetlink-pasthon`, branch `pasthon`, `pasthon/protobuf/`, not in Pasthon's
`lib/`. Programs reach it with `uses Protobuf from "DIR"`, and the plugin's
`--pasthon_opt=runtime=DIR` writes that into the generated units. So nothing for
`lib/` or SPEC §14.1 for now; Pasthon's part stays the gaps (#217, #220, #221, #222).

Found while porting widgetlink (2026-12-17): `Binary`'s `readVarInt`/`writeVarInt` are
zigzag (`sint64`), while `int32`, `int64` and enum fields are plain two's-complement
varints (a negative `int32` takes 10 bytes), and `Binary`'s `signed()`/`unsigned()` aren't
exported. `Mvt.pst` has a private field reader the runtime could take over.

### #143 Lindeboom in Pasthon: the parser generator, written anew

tooling · request · medium priority · reported 2026-12-14, from the user

Lindeboom (`~/dev/lindeboom`, the user's) is a parser generator written in Nim, about
8,200 lines with its tests: a grammar in ANTLR 4's syntax in, a lexer and a
recursive-descent parser out. Asked for: Lindeboom written anew in Pasthon, generating
Pasthon. It lives in Lindeboom's repository, and the work is described in the `issues/`
there: 31 is the overview, with the decisions and the order; 32 to 35 rewrite what
exists; 36 adds lexer modes, predicates and hooks, which the Nim version doesn't have
either; 37 is a grammar for Pasthon itself, compared with the compiler's hand-written
lexer and parser.

To be decided here, once 37 has its results: whether the compiler uses the generated
parser. It would make the grammar the source of truth that SPEC §16 now only sketches,
and would need a copy of Lindeboom's runtime here, to build from the seed.

Results (2026-12-15; Lindeboom's issue 37 has the details). The grammar is 222 lines,
with 900 lines of Pasthon for what a grammar can't say (comments that nest, end
markers, text blocks, the checks that aren't about the tree's shape, the compiler's
codes and words), against 3,665 lines of `Lexer.pst` and `Parser.pst`:

- It accepts and rejects the same files: all 799 test files, and 3,000 damaged copies
  of them. On the damaged ones both reject, the first error has the same code and
  place in 93%, the same words in 68%. What differs is mostly where the compiler words
  a particular mistake (E0801, E0803, E0814, "needs a result type", "goes in a 'type'
  section", "names starting with '_'").
- Comments: 4,118 of 4,119 are where `Lexer.pst` has them.
- With a 1,560-line conversion to `Ast` (Lindeboom's
  `pasthon/examples/pasthon/compiler/`, with a patch for `Parser.parse` and a script
  that sets it up here), the 636 valid test files give the same syntax tree, spans
  included; the compiler builds itself with it (stages 2 and 3 the same); and 553 of
  the 583 test cases pass. The 30 others are broken input: 23 compare the tree of a
  broken file, whose error nodes differ, 6 the wordings above, 1 a broken text block.
- It is slower. Parsing alone: 3.6 s for the 636 files against 2.1 s, and 7.1 s with a
  prediction cache per file, which is what `parse` can do without globals.
  `pst check compiler/Pst.pst` takes 12.5 s instead of 2.5 s, 10 s with one cache for
  all files. In this checked build of the compiler, `rt_quarantine`, `rt_retain` and
  `rt_release` take half of it: the generated parser allocates a node per token and
  rule, and the conversion a second tree. Damaged files are worse: 39 s against 1.3 s
  for 3,000, as a syntax error makes the parser go over the file again with full
  context.

So it can stand for the grammar in SPEC §16 and check it against the compiler, but it
is not ready to replace the parser: it would make every compile slower, and the
language server slowest, on files with errors. What would change that: a tree built
straight into `Ast` by the generated code (actions as hooks), a cheaper first pass on
broken input, and a way for the compiler to keep one cache (#165 is how it can be done
today, and shouldn't be).

### #195 `linkStatic` can't link a C++ library, so a program can't carry TDLib

tooling · request · reported 2026-12-16, from the Beeldvangst port

Beeldvangst (`~/dev/telegram_downloader/pasthon`) calls TDLib, a C++ library with a C
interface of four functions (`td_json_client.h`). No distribution packages it, so a
download for other people must bring it along: today as `lib/libtdjson.so` beside the
program, found by `runPath` (#192). One executable would be simpler to hand out, but
`linkStatic(["tdjson"])` can't work: TDLib's archives (`libtdjson_static.a` and the
dozen it needs: `libtdclient.a`, `libtdcore.a`, `libtdnet.a`, `libtdutils.a`, ...) have
constructors (`.init_array`) and thread-local data, both E0818 (SPEC §10.1), and need
the C++ runtime (`libstdc++`, `libgcc_eh`: exceptions and unwinding tables, `.eh_frame`)
and OpenSSL and zlib in turn.

Asked for: linking such an archive in. What it takes, as far as the port can tell:
running `.init_array` before the program's own start, a TLS segment (`PT_TLS`) for the
main thread and the threads the library starts itself, `.eh_frame` kept and registered
so C++ exceptions unwind, COMDAT groups and weak symbols, and a way to name the archives
one library consists of. `libstdc++.a` linked in too, or left to load at the start, is
a choice to make. If that is out of proportion, the answer could be that pst hands the
final link to the system's linker when a program asks for a library like this.

Not urgent: the tarball with `lib/` works. It decides whether a Beeldvangst download is
one file or a folder; on Windows (#34) the same question comes back for `tdjson.dll`.

### #196 `BigInt`: integers of any size

library · request · low priority · reported 2026-12-16, from the Beeldvangst port

There is no integer beyond 64 bits. Asked for: a unit `BigInt` in std, written in
Pasthon: a value type of any size with sign, from and to `Integer`, decimal and hex
text and big-endian bytes (`List[Byte]`, of a given length too); `+ - * div mod`,
comparison, shifts, `gcd`; and for cryptography `modPow(base, exponent, modulus)` and
`modInverse`, with a `modPow` whose time doesn't depend on a secret exponent.

Uses: RSA (#198) and Diffie-Hellman with 2048-bit numbers; exact arithmetic on large
counts and money; parsing numbers in JSON and databases that don't fit 64 bits.
Where it comes from: whether Telegram's protocol could be written in Pasthon instead of
calling TDLib (key exchange is Diffie-Hellman modulo a 2048-bit prime, the password
check is SRP with 2048-bit numbers, the server's first answer is a 64-bit product to
factor). Nothing is waiting for it: the port stays on TDLib.

### #197 AES as a block cipher, with the modes of older protocols

library · request · low priority · reported 2026-12-16, from the Beeldvangst port

#48 asks for `Crypto` on OpenSSL with AES-GCM. A protocol that defines its own modes
needs less and more: AES itself, one 16-byte block at a time, for 128-, 192- and 256-bit
keys, encrypting and decrypting, and on it the modes CBC, CTR and IGE (Telegram's
MTProto uses AES-256-IGE for messages and AES-256-CTR for its obfuscated transport and
for files from CDNs).

Asked for: either in #48's `Crypto` (OpenSSL's `EVP_aes_256_ecb` without padding gives
the block operation; CTR and CBC are there, IGE is not and is twenty lines on the block
operation), or a unit in Pasthon without a library. In Pasthon it must not be the table
version, whose time depends on the key; without CPU instructions for AES (AES-NI) from
Pasthon that means a bitsliced one, slower. Say which in the unit's comment.

Where it comes from: the same question as #196. Nothing is waiting for it.

### #198 RSA: encrypting and checking signatures with a public key

library · request · low priority · reported 2026-12-16, from the Beeldvangst port

#48's `Crypto` lists Ed25519 and X25519, not RSA. Asked for: reading a public key (PEM,
PKCS#1 and SubjectPublicKeyInfo), the raw operation `m^e mod n` on a block the size of
the key, and on it the paddings: OAEP and PKCS#1 v1.5 to encrypt, PSS and PKCS#1 v1.5 to
check a signature. The raw operation must be reachable: Telegram's MTProto encrypts its
first message with RSA and a padding of its own. Private-key operations (signing,
decrypting) can wait, or come from OpenSSL only, as they are the ones that must be
constant-time.

In `Crypto` on OpenSSL (#48), or in Pasthon on `BigInt` (#196): the public-key side is
`modPow` and byte handling.

Where it comes from: the same question as #196. Nothing is waiting for it.

2026-12-26, from #56: something waits for it now: the tokens of login servers (OpenID Connect), whose keys come as a modulus and an exponent in JSON, not only as PEM.

### #199 Building a shared library: a DLL or `.so` that exports C functions

tooling · request · low priority · reported 2026-12-16, by the user, from a question
about .NET

`pst build` only makes programs. Asked for: building a unit as a shared library (`.so`
on Linux, `.dll` on Windows, #34) whose marked routines are exported under C's calling
convention, so that other languages can call Pasthon: .NET through P/Invoke, C, Rust,
Python's ctypes. It needs a way to mark a routine as exported to C (a design question:
discuss before writing), only C types at that boundary, the runtime started on the first
call (or by the library's initializer) instead of by `_start`, panics that don't end the
host process unasked, and position-independent code or relocations (ELF `ET_DYN`, a PE
`.reloc` and export table).

The other direction, Pasthon calling .NET, would be a `lib/` unit on .NET's hosting API
(`hostfxr`/`nethost`) and methods marked `[UnmanagedCallersOnly]`; compiling Pasthon to
CIL was set aside as out of proportion. Nothing is waiting for either.

2026-12-26, from #57: Android needs it, as an app there is a `.so` that Java loads. Besides what is listed: thread-local data can't be reached as in a program, the parts must be aligned to 16 KB
(Google Play, for updates from February 2027), and the exported names are Java's (`Java_...`). SPEC §1 has "Pasthon libraries that C programs call" under *Not a goal*, which has to change first.

### #200 `linkStatic` on Windows

tooling · request · low priority · reported 2026-12-16, left over from #34

`linkStatic` (SPEC §10.1) reads ELF archives (`libNAME.a`) from the Linux library
directories and links their members into an ELF executable. A Windows build has no such
step: every library an `external` block names is a DLL, loaded when the program starts,
so a program for Windows that uses zlib or SQLite needs `zlib1.dll` or `sqlite3.dll`
beside it. Asked for: linking COFF archives (`.lib`/`.a` from mingw or MSVC) into the
`.exe`: their sections, relocations (`IMAGE_REL_AMD64_*`) and the DLLs they call in turn,
with the same refusals as on Linux (constructors, thread-local data: E0818). Where the
archives are found on Windows, which has no system library directory, is a design
question. Nothing was waiting for it; batchpad is now (2026-12-16, see #202): its Linux build
links zlib in, and its Windows release is one `.exe` today.

### #201 Debug symbols in a Windows `.exe`

tooling · request · low priority · reported 2026-12-16, left over from #34

On Linux every build has a symbol table naming its routines (SPEC §15.2), for gdb, perf
and valgrind; a `.exe` has none, so a debugger or profiler on Windows shows addresses
only, and a panic's stack trace (`at File.pst:12:5`) comes from Pasthon's own tables,
not from the debugger. Asked for: names for the routines in a form Windows' tools read.
A COFF symbol table in the image is the small step (gdb and mingw's tools read it,
WinDbg and Visual Studio don't); a PDB file, what Microsoft's tools read, is the large
one. `--profile` frames work already: every routine keeps an rbp frame. Nothing is
waiting for it.

### #202 The libraries in lib/ on Windows

library · request · low priority · reported 2026-12-16, left over from #34

The units in `lib/` that wrap a C library name Linux's (`libz.so.1`, `libsqlite3.so.0`,
`libcurl.so.4`, `libgtk-3.so.0`, ...); a Windows build that calls one is E0818 at the
call (SPEC §10.1). Those whose library exists for Windows as a DLL with the same C API
(zlib, SQLite, PCRE2, libxml2, libcurl, Cairo, ...) can each get a platform file, or
less: the DLL's name for the `windows` target, if the declarations hold on LLP64 (C's
`long` is 32 bits there). Asked for: per library, when a user needs it on Windows;
which DLL a program then ships beside its `.exe` goes in that library's row of SPEC §14.
`Json`, `Xml` and the others written in Pasthon already build for Windows.

Needed now, 2026-12-16, by batchpad (`~/dev/batchpad/pasthon`): `Zlib` is the only thing
between it and a Windows build (`pst release Batchpad.pst --target windows` stops with
E0818 at `Zlib.pst:325`, `libz.so.1`); it uses `decompress` with `maxSize`, for zlib and
gzip data. It replaces a Nim program released for Windows as one `.exe`, so it waits on
#200 as well, or ships `zlib1.dll` beside the `.exe` until then.

### #249 "called from" in panics for libraries too

language · design · low priority · reported 2026-12-17, from the study of what could be directives (an agent)

A std routine's panic names the user's line it was called from; only std gets this
(`Emit.pst:5176` tests `isStd`, §12), so a panic in lib or a user's library points into the
library. A directive declared in System (e.g. `reportsCaller` on a unit) would give it to any
unit, as Rust's `#[track_caller]` and C#'s `[CallerLineNumber]` do; each call into such a unit
passes its position. No library has asked yet.

2026-12-17, the user: it waits until a library asks for it.

### #255 Consider: a money library after Joda-Money

library · request · reported 2026-12-17, by the user

To consider porting Joda-Money (https://www.joda.org/joda-money/), as `Time` follows
Joda-Time: amounts in a currency (`Money` at the currency's scale, `BigMoney` at any),
`CurrencyUnit` with ISO 4217 codes and their decimal places, arithmetic that keeps the
currency and refuses to mix two, rounding by a stated mode, allocation without losing a
cent, and formatting and parsing. To decide: std or lib; built on `Numbers.Decimal`;
where the currency data comes from (ISO 4217's list, as `Time` takes its zones from the
system) and how it is kept current; what of Joda-Money's API to keep and what to name in
Pasthon's way (§2.5).

2026-12-26, the user: consider what Ledger has made for money too. Taken as the accounting program ledger-cli (https://ledger-cli.org, C++). From its manual and the
comments in its source (`amount.h`, `balance.h`, `commodity.h`):

- **A commodity, not a currency**: euros, shares, hours and kilobytes are all one. Joda-Money only has currencies of ISO 4217.
- **Two types**: an amount is of one commodity, and adding another is an error. A *balance* may hold several at once, each kept apart: `10 EUR` and `5 AAPL`. Joda-Money
  has nothing like it, and a program that adds up a purse or an account needs it.
- **Exact inside, rounded when shown**: a product or a quotient keeps the digits it needs, and the commodity says how many are shown. `Money` rounds at each step.
- **How a commodity is written** (the symbol before or after, the decimals, the thousands) is learned from how the user first wrote it. Handy in a program, but
  hidden state for a library; here it would be part of the commodity.
- **Prices with a time**: what one commodity was worth in another, so that a balance has a value on a date.

To decide with the rest: whether the type is of a currency or of any unit, whether there is such a balance, and whether prices belong in it.

### #258 Consider: what of ThreeTen-Extra to port

library · request · reported 2026-12-18, by the user

To consider porting ThreeTen-Extra (https://www.threeten.org/threeten-extra/), the
library of what Java's `java.time` left out, as `Time` follows Joda-Time: a range of
dates (`LocalDateRange`), a year's week and quarter (`YearWeek`, `YearQuarter`,
`Quarter`), a day of the month or year on its own (`DayOfMonth`, `DayOfYear`), amounts in
one unit (`Days`, `Weeks`, `Months`, `Years`, `Hours`, `Minutes`, `Seconds`), a period
and a duration together (`PeriodDuration`), working days and other adjusters
(`Temporals`), the UTC and TAI time scales with leap seconds (`UtcInstant`, `TaiInstant`),
and other calendars (Julian, Coptic, Ethiopic, accounting, International Fixed, ...). To
decide: which of these are worth having; in `Time` or a lib of its own; what `Time`'s own
`Interval` and `Period` already cover; and where the leap seconds come from, and how they
are kept current, as `Time` takes its zones from the system.

The user, 2026-12-18: ThreeTen-Extra was written for `java.time`, the reworked Joda-Time that is in the JDK. So this
waits for #452, which makes our dates and times follow `java.time`. Then the question is only what ThreeTen-Extra adds
to that, as it does for Java. `Interval` is in it, and not in `java.time`.

### #301 What SPEC planned for editors and isn't built

tooling · request · low priority · filed 2026-12-18, by the agent of #294

SPEC §15.4 and §15.6 had a plan beside what the language server does. The new text says only
what it does. Left of the plan:

- hover shows a routine's `requires`, and of a generic the instance at the position;
- completion has snippets for the heads of blocks;
- the symbols of a document and of the workspace include units and tests, and say what is
  exported;
- semantic tokens tell `var` parameters from others;
- after a change only the changed file is read again, and only the units that use it are
  checked again, if what it exports changed. `checkAll` in `Lsp` checks every open document
  from the start.

### #308 `uses X from "https://..."` can't fetch on Windows

tooling · filed 2026-12-18, by the agent of #205, from reading the code

The compiler runs `git` through `/usr/bin/env`, and `/bin/mkdir`, `/bin/rm` and `/bin/mv`
around it (`fetch` in `Resolve.pst`), and Windows has none of them. `Files` has
`makeDirectories`, `removeTree` and `rename` now, and `git` is found by its name there.

### #309 Investigate: HTTP for Pasthon, on every platform

library · design · requested 2026-12-18, by the user, on closing #205

`Curl` isn't Pasthon's way to do HTTP: it is one of the first libraries that were wrapped, to
have something that works, and it is for Linux only. To find out: is there an HTTP library
that Pasthon can use on every platform it is for, or do we build our own?

To look at:
- What a program needs: requests and answers, headers, redirects, compressed bodies, large
  bodies in pieces, several requests at once beside a user interface (`Sources`), time
  limits, cookies, proxies, HTTP/2, WebSocket; and whether serving HTTP belongs to it.
- What the users of `Curl` use of it today.
- Libraries with the same API on Linux and Windows: how each is delivered on Windows, its
  size, its licence, and who keeps it up to date.
- The system's own service behind one Pasthon API with platform files, as elsewhere in std:
  WinHTTP or WinINet on Windows, and what Linux has.
- Our own, in Pasthon on `Net`: HTTP/1.1 is a modest amount of work, TLS is the hard part.
  TLS could be the system's (Schannel on Windows, OpenSSL on Linux, #48) or our own, with
  what that asks of cryptography and of upkeep. How others did it: Go wrote both in Go, Rust
  has `rustls`, Java its own in the JDK, .NET takes the system's TLS.
- Where it goes: std, as a thing most programs reach for, or lib; and what becomes of `Curl`.

The findings and a proposal go to the user before anything is built.

**Research, 2026-12-19** (by an agent that read only; nothing was run against a network). What
is marked "from memory" wasn't looked up.

- **Needed first:** methods, headers, a body, redirects, gzip, time limits, a size limit, a body
  in pieces, several requests at once beside a window, cancelling, connection reuse, the
  system's proxy and roots. Later: cookies, multipart, progress, client certificates, WebSocket.
  did keeps 14 maps from request number to what the request was for; the interface should do that.
- **One C library for both** (libcurl, Mbed TLS, BearSSL) has to be linked into the `.exe`, so it
  waits for #200, and each security fix of it means new releases of the programs.
- **WinHTTP** has redirects, connection reuse, and as options gzip (Windows 8.1) and HTTP/2
  (Windows 10 1607). Its callbacks come on any thread: one may touch nothing of Pasthon's heap,
  and sets an event that `Sources` waits on, as `Signals.windows.pst` does, with a queue in C
  memory. It has time limits per step only. WinINet doesn't work in services.
- **Linux:** `libcurl.so.4` has had that name since 2006, but a minimal system may lack it.
  OpenSSL is `libssl.so.3` on some systems and `.so.4` on others (Fedora 45), and an `external`
  block names one file: a question for #48.
- **Our own HTTP/1.1 on `Net` with the system's TLS:** a guess of 4,000 to 6,000 lines; `lookup`
  and `connect` of `Net` block; Schannel has TLS 1.3 only from Windows 11; no HTTP/2.
- **TLS of our own: no.** Go's is about 14,000 lines, with 8,000 for certificates and 73,000 of
  cryptography; constant-time code needs a compiler that promises it; a mistake is silent.
- **HTTP/2** carried 85% of web requests in 2024 (HTTP Archive, with HTTP/3). Servers normally
  still answer HTTP/1.1 (from memory); the loss is in many small requests to one server.

Designs: **A**, the system's service behind one interface (WinHTTP, libcurl); **B**, libcurl on
both, linked in on Windows; **C**, our own HTTP/1.1 with the system's TLS; **D**, all our own.
The agent proposes A, in std as `Http`, client only. The interface names neither library, so C
could replace what is behind it. Its form, which `pst check` accepts:

```pascal
let http := client(agent: "Sketch/1.0", timeout: 30_000)
let response := try http.fetch(Request(url: "https://example.org/"))

let loads := loading[Wanted](http)              { several at once; Wanted is the program's type }
_ := loads.send(Request(url: tile), about: Tile(x: 3, y: 5))
for done in loads.poll() do                     { after wait([window, loads.source()]) }
    ...                                         { done.about, done.result }
```

To decide by the user: the design; std or lib; what becomes of `Curl`; `about` or a number;
whether agent and time limit are required; a `Failure` with a kind or a text; leaving serving to
#56 and `Tls` to #48. Not settled: WinHTTP under wine, and its HTTP/3.

Decided with the user, 2026-12-19: design A, a unit `Http` for clients on what the system has,
WinHTTP on Windows and libcurl on Linux, with an interface that names neither. The other
points are still to be decided.

Decided with the user, 2026-12-19: `Http` starts in lib, and moves to std later, once it has
proven itself. Until then docs/writing-pasthon.md has to say where HTTP is, as an AI looks in
std first.

Decided with the user, 2026-12-19: `Curl` stays, as the thin wrapper of libcurl, for Linux and with
libcurl's names, and `Http` is built on it there. Its docs and the guide point to `Http` for what
`Http` can do, and to `Curl` only for the rest (FTP and the like).

2026-12-19: the user sees `about` as a workaround for how Pasthon waits. Light tasks, which would
take the cause away, were looked into (#353) and decided against: they are green threads. Several
requests at once go by threads that share nothing (#355): a worker fetches and sends on what it made, so
`Http` only has the part for one request at a time.

2026-12-25: the user wants to design the unit `Http` themselves with Claude, from the start: the form sketched above is a proposal of the research
and not decided. No single points of it are to be asked before that.

2026-12-26, from #56: serving has an issue of its own, #489, to design with this. A service needs the client too, to fetch the keys of a login server.

2026-12-26, from #57: widgetlink's toolkit wants one request at a time in a job, as is decided here. In a browser that is `fetch`, on macOS and iOS the system's own: the interface should leave room for those.

Decided with the user, 2026-12-26: the client and the server (#489) are designed together, in one session.

2026-12-26, the user: OkHttp (https://okhttp.org/) is state of the art for Java, so look at it for this design. From its site: one client object keeps the connections and shares them between requests; HTTP/2 where the
server has it; gzip without asking; an optional cache on disk by HTTP's own rules; it tries another address when one fails; a request is a value that doesn't change; *interceptors*, one place for logging,
tokens and retries; WebSocket and server-sent events; and a server for tests that gives prepared answers and records the requests. To look at in the design: which of these come first, and whether interceptors
are the same thing as what a server needs around each request (#489).

Decided with the user, 2026-12-26: **blocked by #505.** `Http` isn't designed before that report is there and the user has read it.

### #346 What could still make release builds faster

code generator · request · filed 2026-12-19, from #183

What the IR of release builds (docs/ir-design.md) doesn't do yet, with what is known of each. Times
in ms, i5-6500, C at `gcc -O1`.

Expected to pay most, in this order:

1. **Rotations**: done 2026-12-20, by the pass `Rotates`. `x shr n or x shl (32 - n)` and its mirror are one
   instruction, on `UInt32`, `UInt64` and `Integer` (64 bits). SHA-256 of 50 MB went from 707 to 589, and from 8,495
   to 6,695 million instructions (C: 276, 3,667); a loop of xorshift-like rotations by constants and
   variables from 515 to 215. docs/compiler-notes.md.
2. **What doesn't change in a loop, out of it**: constants, and lengths of lists that the loop doesn't
   change. By hand: Mandelbrot 128 to 116 and nothing in the sieve; for `score` (44, C 22) the length
   of the string that is compared. It helps the most programs, each a little. A value that moves out
   needs a register for the whole loop, so it can also lose.
3. **Loops on cache lines.** A short loop can take twice as long if it falls badly: the same loop over
   8 elements 48 or 99, `score` 44 or 55 with the same instructions. Starting every loop at a multiple of
   32 bytes was tried: some short loops became up to 2 times as fast, others up to 1.4 times as slow, the
   compiler became 1.2% larger and no faster (docs/compiler-notes.md). So the rule has to be a better one,
   such as only for loops that fit in one or two lines, at the block that the loop jumps back to.

Smaller, or not measured:

- **Values that live in two places** (splitting live ranges): a value has one place for its whole life,
  so in SHA-256 some stay in the frame all through the rounds, and nine are moved at the end of each.
- **Registers saved only on the paths with calls**: `fib(38)` 226 to 213 by hand.
- **Reals passed in SSE registers** between routines. The runtime and function values follow the same
  convention. Not measured.
- **Large tables written as literals**: the address of constant data, such as a string, goes through a word
  of the frame on its way into a record or list. Functions that only build a table of constants are half as
  large again as straight from the tree in a debug build (#347).
- **C records by value**: a call of `div` takes 143 instructions, as a block is made for the record. If
  only its fields are used, it could stay in the slot.
- **`rt_release`** is 15% of the time of the compiler's build of itself, `rt_memory` 4%. A routine for each type that
  lets go of its fields, in place of one that reads the descriptor, hasn't been tried.
- **The compiler's own time**: going through the IR cost 44% on top of a build without it, spread over
  lowering, the passes, `Registers` and `Machine`.

- **Calls of `var this` through a `ref`** (#334): each takes the record's block out of the box, passes
  the place of a slot and puts the block back, 8 instructions that a call of `this: ref T` doesn't have.
  Writing it back once after several such calls, or passing the place in the box where nothing can
  reach it, would save them. It costs the compiler's build of itself 0.1%.

Measured by hand or in the programs, and not worth it: leaving out bounds checks that can't fail
(nothing in the sieve), and `unique` once before a loop (nothing).

### #355 Jobs and workers: threads that share nothing, in the unit `Workers`

language · runtime · high priority · decided with the user, 2026-12-19, from #309 and #353

Pasthon's way to do several things at once: threads that share nothing and send each other values, as
SPEC §11.2 plans. Each is a real thread of the system, on any core. It does its whole job and just waits
where it has to, so it knows all the time what it is for, and what it gives is complete. So `Http`
needs neither `about` nor a request's number, decoding goes beside the window, and what blocks (a name
lookup, a slow file, TDLib's `td_receive`) blocks only its own thread.

The design, each point decided with the user. **Workers do jobs**: a job ends and gives one answer, a worker
stays and takes messages. The guide asks: one answer and done? A job. Does it live on, or give many? A
worker. ("A job is what others call a task or a future.")

```pascal
let loads := jobs[LoadedTile](atOnce: 8)
for t in missing do loads.add(() => load(t))          { load: a plain function }
for done in loads.ready() do map.show(done)

let telegram := worker(serve)
telegram.send(Download(file))
for e in telegram.ready() do show(e)

procedure serve(commands: Receiver[Command], events: Sender[Event]): Err[Stopped]
    for c in commands do try events.send(done(c))

let found := worker(out => scan(directory, out))      { only sends }
```

1. **Nothing lives on.** `Jobs[T]` and `Worker[In, Out]` are resource records. When one goes, also by an early
   `return` or a `try`, it asks what runs in it to stop and waits until that has ended. A job can't be
   started without a group. What runs as long as the program has its group or worker in the main code.
2. **Jobs.** Any number may be added. The group does one at a time, and `atOnce` raises that (the user's idea):
   the others wait in line and begin in the order in which they were added. So without `atOnce` the answers come
   in that order too, it goes the same on every machine, and more at once is a deliberate choice for speed. The
   guide says how to choose: a server, 4 to 8; computing, `coreCount()`. A job that can fail gives a
   `Result`, as any function, so one that fails doesn't stop the others.
3. **Workers.** One starts at once, with its own line of messages in and one out. Two forms, told apart by what the
   procedure takes: in and out, or only out, which has no `send` for its owner. The types come from the procedure
   (tried with stand-ins: v0.15 finds them). One that only takes messages uses the first, with `Done` as what it
   sends. What takes and sends nothing, as a feeder of another worker, is a job.
4. **Built on one thing.** The compiler and the runtime only know the worker; `jobs` is Pasthon on top of it, in the
   same unit: so many workers that share one line of jobs. The routine that makes a shared line isn't
   exported until a program needs it: with one, nobody knows which worker gets a message, and their order is
   lost.
5. **A full line.** A line has room for so many messages (64, unless the program says otherwise; a lower number for
   large ones). A worker waits when a line is full, the owner of a line never does: it is often the main thread,
   whose window would freeze, and a loop that first sends everything and then reads would hang as soon as there
   is more than fits. A debug build warns when a line that an owner fills gets very long (some 10,000).
6. **Feeding.** `telegram.sender()` gives a `Sender[Command]` for another worker or a job, which waits when the line is full.
   So the pressure of a slow reader goes through a whole chain, without the main thread in between.
7. **Reading** says whether the program waits; there is no plain `for` over a group or a worker. `ready()`: what is
   there now, perhaps nothing, for a window. `awaited()`: each answer as it comes, until all jobs that were added are
   done and read, or the worker has ended and its last message is read. Both have a source for `wait` (#357).
8. **The end.** `close()` says that no more messages come: the worker's loop ends after the last one. `stop()`, or letting it
   go, is a request, and never kills, so `defer` and `destroy` run as always. Each wait in it then ends at
   once: `send` gives `Err(Stopped)`, which `try` passes on, a loop over messages ends, the waits of std and lib
   (`wait`, `fetch`, `pause(500)`) give their `Err`. A job still in line never starts. What only computes asks now
   and then: `if stopping() then return`. A slow call of C, or a file on a dead network disk, can't be broken off;
   SPEC has to say so.
9. **Waiting for each other.** If the owner waits in `awaited()` for a worker that waits for a message which only the owner
   could send, the program panics and says so.
10. **Errors.** A worker whose procedure can fail (`Err[ScanError]`) is read with `try for`, which the compiler asks for:
    its error comes last, after all its messages. A stop that the owner asked for is no error. One that
    has to go on after a bad item sends that as a message (`Failed(file)`); the guide says so.
11. **Panics** end the whole program, as anywhere, with a line in the trace that says where the job was added or the
    worker started. Whether a server wants it otherwise is for #56: looser can come later, stricter can't.
12. **Names.** The unit is `Workers`, not `Threads`, as many may share a thread of the system later (#354), without
    a change in programs: nothing in the form may promise that each is one.

What has to be there: a heap per thread, with counts that stay non-atomic; constants built at first use,
per thread or before threads start; handing a value over without a copy where nothing else refers to it, and
a copy where something does; panics, traces, stack overflow and the leak report with threads; `Signals`,
`Processes` and `Sources` beside them; Linux and Windows; which C libraries may be used from which thread;
checks of `Sendable` by the compiler, also of what a lambda captures; `pst test`; the random programs and the cases.
SPEC §11.2 is written anew. The rules of docs/language-changes.md hold, the trial on a fresh AI above all.

To do first: a plan in docs/, with the steps, what each changes in the runtime and how it is tested, and a small
program in C or Pasthon for what isn't sure (a heap per thread on Windows, waking GTK's loop). The
research is under #353.

The plan is docs/workers-design.md, with its questions. Decided since, 2026-12-19: with a lambda, a worker's types
are written, `worker[Photo](out => scan(directory, out))`; a routine with a name tells them itself.
One name `worker` for those that can fail and those that can't, by a new rule for overloads (SPEC §6.7): of two that
fit, the one goes first whose calls the other would all take too.
A `Receiver` has `ready()` and `source()` too; the directive for a lambda that goes to another thread is `sendable`; a
program panics when all its threads wait for each other; a stop ends the child program of a job. Left to decide:
question 4 of the plan, feeding a worker with jobs.

Open, 2026-12-19, from widgetlink (`~/dev/widgetlink-pasthon`), found by reading, not by trying: **a connection
that is used both ways at once**. Its display server reads commands from a `Connection` and writes events to the
same one, whenever either comes. With workers, one would sit in `read` while another thread writes. But a
resource record isn't `Sendable` (SPEC §11.1, §11.2), so a connection stays in the thread that made it.
The worker that opens it then has to wait for two things, bytes and messages to send, and point 7 only gives
a source to what an owner reads, not to a worker's `Receiver`. A server meets the same wall: what `accept`
gives in one thread can't go to a worker of its own. Two ways out:

- **A source for `Receiver`**: the worker owns the connection and has one `wait` on both. The smaller change, but it
  keeps `wait` in programs, which #357 wants to be rid of, and doesn't help the server.
- **A connection in two halves**, one to read and one to write, each of which can be handed to another thread,
  after which the first can't use it. Each thread then just waits, as the design wants, and the server
  works if a whole connection can be handed over too. It needs a rule for handing over a resource record, and for when
  the socket closes: after both halves are gone. Widgetlink's preference.

Open, 2026-12-19, from did, which would decode vector tiles, read large downloads and load its presets and
names in jobs; all freeze its window today:

- **Large data that never changes.** Its edit graph, presets and translations are built once and only read afterwards.
  A job that needs them gets a copy, as the main code still has them. Asked for: a way to give such data to
  many threads without copying it, a frozen value. To weigh: what makes a value frozen and what the compiler checks
  (`const record`, SPEC §11.1, is near), how it is counted or when it is freed (blocks in data have a count that
  isn't touched, docs/workers-design.md), and what reading it costs.
  Sizes, from did: 445 MB in use after the start with a small map, nearly all of it such data and GTK (files: presets
  18 MB, translations 14, names 13, imagery 6). Matching presets and names needs those and `t()`, in many small
  jobs, but not the graph. Decoding tiles and reading downloads need none of it. Only validation and drawing need the
  graph: many small pieces, of which each edit shares most with the one before; did guesses tens of MB.
- **Constants built at first use, per thread**: a job that translates a word builds its own tables. If there are frozen
  values, such constants may be ones, built once for all threads.
- `files.source()` beside `ui.source()` and Curl's in one `wait`: works in the plan, and was tried with GTK.
- **Which C libraries from which thread**: in the doc comment of each library since step 11, after "Threads:". A job
  decodes a picture with `decodePixels` (`Gtk`).

**Data that never changes: decided, 2026-12-19: the directive `frozen` on a `let`.** `frozen let presets := loadPresets()`
holds the same value, of the same type, in blocks that aren't counted, as those of literals. So it goes to any number of
threads without a copy, and the program means the same without the directive. It is declared in `System` and is
for a `let` only, a new kind of declaration for directives (the parser, SPEC §5.3, `pst index`), not for a `var` or a
type. In a loop it is a warning, as each turn keeps its memory. A change of a `var` that got the value makes a copy first. It takes what is `Sendable`, so nothing with a `ref`
in it: threads never share state that can change. It is never freed, so it is for what a program loads once; the guide
has to say so, as a call in a loop only eats memory. Constants built at first use are built once for all threads in the
same way, but for those that hold a `ref`, such as a `const record`, which stay one per thread. This changes "Constants"
in the plan. To try first: that no routine writes in a block that it only reads, and what `frozen` costs. A type
`Shared[T]` with a count across threads is turned down: its name promises state that can change. did's graph stays
in the main thread. Built, 2026-12-19, with step 6 of the plan.

**Connections: decided, 2026-12-19: what goes over is a second hold on the same connection** (`dup`;
`WSADuplicateSocket` and `WSASocket`), with a record of its own in each thread, so no memory is shared. The connection
closes when the last hold goes. A resource record can go to another thread only if its unit has a routine that makes the
second hold, as it has `destroy`; `Connection` gets one, and without one it stays an error. That routine is called
`duplicate` (decided with the user, 2026-12-25), for every resource record that can have it, not only for connections: the three sockets
of `Net` first, `File` when a program asks for it. The docs say: let one thread write and one read, and don't keep a hold that isn't used, as the other side then
waits for the end. Tried with a C program, on Linux and in Wine: one thread read 50 MB while the other wrote 50 MB, and
the other side saw the end only after both holds were closed. Not on a real Windows. Two halves, one to read and one to
write, are turned down: using a half that was given away would only show when the program runs, and a server needs to
hand over a whole connection anyway.

**Step 10 of the plan, 2026-12-20: a stop ends the waits of std and lib.** `wait` of `Sources` gives a
`Result[List[Integer], Stopped]`; `Net`, `readKey`, `fetch` and `run` give an error, and `run` ends its program
(SPEC §11.2, docs/renames-v0.18.md). Not settled by the plan, and now the simplest thing: a program that ignores
`SIGTERM` is waited for, as long as it takes; what it started itself gets no signal; on Windows it is ended at
once with `TerminateProcess`, as it has no `SIGTERM`. Not ended by a stop: a name lookup, reading and writing files
and standard input, and what a C library does.

2026-12-20, from the sample Wiki (examples/wiki): its HTTP server would give each connection to a job or a worker of
its own, and can't until the second hold is built. It serves all connections in one worker instead, with one `wait` on
the listener, each connection and a timer (`loop` in examples/wiki/Server.pst). That works and is small, but a page
that takes long to make, or a client that doesn't read what it is sent, holds up all the others (a write waits up to
10 s there). With a hold that can go to another thread, the worker that accepts would hand each connection to a job.

2026-12-25, **connections go to other threads: done**, as decided: `function duplicate(self: R): ref R` in the unit of a resource record (SPEC §11.2),
which the runtime calls when a `ref R` is sent. `Connection`, `Listener` and `UdpSocket` of `Net` have it, on Linux (`F_DUPFD_CLOEXEC`) and Windows
(`WSADuplicateSocketW`). Decided with the user that day (Claude's proposal): it can't fail, so it gives no `Result`. Without room for another
socket the other thread gets a closed one, whose first use says "Too many open files"; a server that ran out would else have to panic. Case
build.duplicate, on both platforms (Windows in Wine): a server that gives its clients to a worker, 5 MB each way over one connection that
is read in one thread and written in the other, resource records in lists, records and each other, and, on Linux, no more sockets.

On Windows two threads that wait for the same socket take the event of `WSAEventSelect` from each other, so a wait on sockets there looks
again every 50 ms (`SocketSlice` in `Sources`). It isn't tried on a real Windows.

Still to do: `File`, when a program asks for it; examples/wiki could give each connection to a job, instead of its one loop; the random
programs, which send no resource records yet; and the trial on a new AI session.

### #354 Many tasks on each real thread

runtime · low priority · decided with the user, 2026-12-19, from #353; after #355

As Java's virtual threads (final since Java 21): a few real threads, one per core, and many tasks that take turns
on them; a task that waits lets another go on. Programs written for #355 don't change. It pays from
thousands of tasks at once, such as a server with many connections, which no program has yet.

Known from the research of #353: a switch takes 14 to 61 ns, a waiting task at least 4.5 KB, so a
million takes 4.5 GB or more. Java copies the part of the stack in use to its heap, which needs all
pointers into it; with C's frames on it ours can't. A task in the middle of a call of C holds on to its
real thread, as in Java. What tasks share nothing makes simpler: no task sees another's changes while it
waits, so nothing that the compiler assumes about a routine's boxes changes. If each task stays on
the thread where it began, the heap can be the thread's.

### #357 `Sources` out of programs, once workers are proven

library · design · requested 2026-12-19, by the user, from #355; after #355

`Sources` and its `wait([...])` (#32) are there because one thread has to watch many things. With workers
(#355) each thing has a thread that just waits, so a program may no longer need them:

- The network, a child program's output, a name lookup: a worker or a task that blocks.
- A pause that can be broken off, as in deflower's `Watchers.pst`
  (`wait([after(PollInterval), stop.source()])`): `try pause(PollInterval)`, as a stop ends each wait.
- Signals and timers: messages.
- **A window together with something else** is the hard one: `wait([ui.source(), readable([connection.fd()])])`
  in widgetlink's `DisplayServer.pst`, and did's main loop. The messages of workers would come in through the
  window, as a click does: GTK's main loop can be woken by other threads, and Windows has `PostMessage`.

Inside std and lib something like it stays: a wait on the network also has to end when the worker is asked to
stop, so it waits for two things.

#355 is built with `Sources` in place. Then did's loading is tried with workers, in a copy, and widgetlink's
loop. If that reads well, `Sources` leaves the public part, with steps for the ports.

2026-12-26, from #57: in widgetlink's toolkit for Pasthon (its issue 098) the toolkit owns the loop and brings the answers of jobs in as messages, so a window together with something else needs no `wait`.

### #372 What the AI trial of jobs and workers asks of std and the tools

std · tools · questions · filed 2026-12-19, from the trial of #355

An AI that knew no Pasthon wrote four programs with the guide and the compiler only: a spelling check (jobs and
`frozen let`), a search that listens while it goes on (a worker and `wait`), a lowest balance (a plain loop, as each
step needs the one before), and commands run at once (jobs). It chose the right one all four times, and all work. What
the guide lacked is in it now. Left, each to decide:

- **The end of a worker** is seen with `w.source().isNothing()`, which is right but hard to find. The AI had its worker
  send a `Finished` message instead. A routine with a name of its own would say it.
- **A shell command line, and the output of a program as a `String`**: `Processes::run` has neither, so each program
  writes both with temporary files, as `tests/Run.pst` does.
- **Errors of `readAll`** don't name the file ("Is a directory"), those of `open` and `listDirectory` do, and no doc
  comment says so.
- **`pst query symbols`** gives only JSON on one line. A person or an AI at a terminal wants the declarations as text.

### #383 Freeing a large tree takes 4 times as long as in Nim: `rt_release` in Lindeboom's parsers

runtime, code generator · speed · filed 2026-12-20, from Lindeboom (`~/dev/lindeboom/pasthon`), from measurements

Lindeboom's generated parsers, built with v0.17 `pst release`, against the Nim version's (`-d:release`), with the
same algorithm. The best of five parses of the same input, in one program:

| input | Pasthon | Nim | v0.12, Pasthon |
|---|---|---|---|
| 1.9 MB of Lua | 1.15 s | 0.73 s | 4.0 s |
| 2.4 MB of JSON | 0.31 s | 0.15 s | 0.8 s |

The gap went from 3 times to 1.6 to 2 since v0.12 (#155, #156, #167). The whole program (`perf stat`,
five parses and freeing their trees): Lua 35.2 against 25.9 billion instructions and 19.5 against 13.1 billion
cycles; JSON 9.2 against 5.3 billion instructions, 5.3 against 3.3 billion cycles. What is left is mostly letting
go of blocks (`perf record`, share of the whole program):

| | Lua | JSON |
|---|---|---|
| `rt_release` | 17% | 33% |
| of that, freeing the parse trees at the end of each round | 7% | 25% |
| `rt_memory` + `rt_free` | 9% | 10% |
| `rt_unique` | 4% | 7% |
| Nim: destroying its trees (`eqdestroy`) | 2.3% | 9.3% |
| Nim: `rawAlloc` + `dealloc` | 12% | 15% |

Allocating costs about what it does in Nim; freeing is the difference. The trees are `ParseNode` records with a
`List` of sons (Lindeboom's `LindeboomParser`), one node a token or rule. Freeing them takes about 1.3 billion
cycles for JSON against Nim's 0.31 (4.3 times), and 1.4 against 0.30 for Lua (share times cycles). Lua's other 10%
of `rt_release` is the stacks and sets of prediction (`LindeboomPrediction.predictInContext`), made and dropped for
each prediction.

In `rt_release` 29% of the samples are the `dec` of the count, the first touch of the block, which Nim pays as
well. The rest is the path of a block whose count reaches 0. Each such block, also one that an outer
call will free, pushes and pops all caller-saved registers, links into `pending`, and its slots are walked by the
descriptor, a kind compared for every slot, with a call to `rt_release` for each counted one.

Suggested, in the order that seems cheapest:

- A block that dies while `draining` is set goes on `pending` without saving all registers: only `pending` and
  its count word are touched.
- In the slot walk, decrement a child's count in place and call nothing when it stays above 0; when it reaches
  0, link it into `pending` there.
- The routine for each type of #346, which knows its counted slots, so it doesn't compare kinds: for a list of
  records, a loop over the elements.

Measured with Lindeboom's `pasthon/examples/lua` (the JSON one alike, with `parseJson`), built after
`pasthon/build.sh`, and the Lua sample repeated to 1.9 MB:

```pasthon
program SLua

uses Clock, Env, Files, IO, LuaParser from "<lindeboom>/pasthon/examples/lua",
    LindeboomDiagnostics from "<lindeboom>/pasthon/runtime", LindeboomParser from "<lindeboom>/pasthon/runtime", Paths

let source := open(path(args()[0])).value().readAllBytes().value()
for i := 1 to 5 do
    let start := monotonicMilliseconds()
    let r := parseChunk(source)
    writeln("{monotonicMilliseconds() - start} ms {r.tree.sons.length()} {errorCount(r.diagnostics)}")
```

2026-12-20, the first two done in release builds: the slots of a dead block are walked without calls (`letGo` in
compiler/Emit.pst), a child whose count becomes 0 goes on `pending` there, the elements of a list are walked without looking
at kinds, and a small block goes on its free list in place. With five parses of 1.9 MB of Lua and 2.4 MB of JSON made here:
Lua 35.95 to 34.10 billion instructions and 20.3 to 19.3 billion cycles, JSON 10.11 to 9.37 and 6.05 to about 5.65; the compiler's
build of itself 10.02 to 9.78 and 7.02 to 6.84. `rt_release` is still 29% of the JSON run, and about 35% of that is the first
touch of a block, its `dec`. Tried without effect: asking for the memory of the next blocks ahead (`prefetcht0`).

Left: a routine for each type (#346), and the order. A dead block's children are all touched, and later each again
when it is freed itself; Nim frees a child at once, while it is still in the cache. That needs a way back to the parent
without the stack, such as the slot that was just emptied.

### #394 Messages that don't name the repair, met while writing Ledger

diagnostics · filed 2026-12-20, from the sample Ledger (#388); after #387

Each cost a look into SPEC, and came back two or three times, as the wrong form is what other languages write:

- An `if` expression over several lines without parentheses, `let x := if c then` with the branches under it: `E0040`
  "expected an expression, found end of line", and for each `else` "'else' without a matching 'if'". It should say that
  an `if` expression is on one line or in parentheses (SPEC §9.3), or to write the statement.
- A `for` expression with its body on the next line, `let xs := for x in ys do` and the value under it: the same `E0040`.
  It is on one line or in parentheses too (SPEC §9.4), and the message should say so.
- A type on the parameter of a lambda, `(text: String) => ...`: `E0040` "expected ')', found ':'". A lambda takes its
  types from where it is used, so one that is kept in a `let` to be called can't be written: say that, and to declare a
  function.
- A distinct type or record that got a `compare` of its own, as the key of a `Map` or in a `Set`, or given to
  `h.combine`: `E0700` "Commodity doesn't satisfy Hashable, required by 'Map'". It was `Hashable` until the `compare`
  came. It should say that a type with its own `equals` or `compare` needs its own `hash` (SPEC §4.4), with its form.
- `Decoder` in a unit that uses `Reflect` and `XmlCodec`, which every unit with an own `decode` beside `xmlName` does:
  `E0110`, ambiguous. The repair is `Reflect::Decoder`; the message could say which of the two is the trait that a
  bound wants. `XmlCodec`'s and `JsonCodec`'s own `Decoder` and `Encoder` records could also have other names.

### #395 Small things that std and lib lack, met while writing Ledger

library · requests · filed 2026-12-20, from the sample Ledger (#388)

- `Files` has no routine that gives the text of a file by its path. Each program writes
  `let f := try open(file)` and `return f.readAll()` in a function of its own, or `(try (try open(file)).readAll())`: Ledger twice (`Journal.pst`,
  `Commands.pst`), `tests/Run.pst`, `tools/Reflect.pst`. Asked: `file.readText()` and `file.writeText(text)` on a `Path`.
- An `Option` has no `any` or `all`, nor a way to make another `Option` of its value but `if o is Some(x) then f(x)`.
  "Not before `first`, if there is one" is `if first is Some(d) then t.date < d else false`, where
  `first.any(d => t.date < d)` reads as the sentence does (`between` in `Journal.pst`).
- A `Table` of `Display` has no line between its rows, so a row with the total stands among the others
  (`balanceTable` in `Reports.pst`). Asked: `t.addRule()`, or a footer row.
- `xmlName[BookedEntry, List[EntryDetails]]((e) => e.details, "NtryDtls")`: the type of the field is written again for
  each of the 19 fields of `Camt.pst`, though the lambda tells it. `xmlName[BookedEntry]((e) => e.details, "NtryDtls")`
  would do, if a type argument that follows from the others could be left out.
- `Csv`'s `Reader` doesn't say on which line a record started, so an error in a record can only count records
  ("record 3"), which isn't the line of the file once a field holds a line end or a line is empty.

2026-12-20, from Lumen: the first of these again, for bytes: `readBytes(file)` and `writeBytes(file, bytes)` are two
routines of examples/lumen/Lumen.pst, around `open` and `readAllBytes`, and `create`, `writeBytes` and `close`.

2026-12-20, from Vault: `readText` and the same for bytes once more, as private functions `textOf` and `bytesOf` in
examples/vault/SafeFiles.pst, Repositories.pst and TestTrees.pst, and a write of a whole file in three steps (`create`,
`writeBytes`, `close`) in TestTrees.pst, Verify.pst and Commands.pst.

2026-12-21: the first point done: `p.readText()`, `p.readBytes()`, `p.writeText(text)` and `p.writeBytes(data)` in
`Files` (both platforms), on a `Path`, with the file's name in the error (SPEC §14). The private copies went from
Ledger, Lumen, Vault, Runner, Synth, Wiki, Edit, Photos, `Duplicates.pst`, `tools/Reflect.pst`, RouteTable, Snippets,
PasthonSource and Curl. Left as they are: helpers that end the program on an error (`readText` of tests/Run.pst,
tools/Rename.pst, tools/ApplyFixes.pst, tests/RandomPrograms.pst, `textOf` of tools/UnicodeTables.pst) and the
compiler's own reads, whose messages are their own. A unit that exports a routine of one of these names makes a call
ambiguous where `Files` is used too: deflower's `Disk` and lindeboom's `OutputFiles` (docs/renames-v0.19.md). The
guide says when. `pst query` lists them for a `Path`; `pst lsp` and `pst mcp` had nothing else to change. Left: the
other points.

### #398 `tools/Reflect` knows only the types of the unit that it reads

tools · shortcoming · filed 2026-12-20, from the sample Lumen (#388)

Lumen has a `Vec3` in its unit `Vectors`, and a scene in `Scenes` whose records have fields of it. In JSON a vector is
`[0, 1, 0]`, so `Vec3` wants its own `decode` and `encode`, which stand in its own unit. `tools/Reflect` then says of
`Scenes.pst`: "no codec for Vec3: mark it with reflect[Vec3](), or declare its 'decode' and 'encode'". It has them, but
the tool looks for them among the routines of the one unit it was given, and `reflect[Vec3]()` there is "no type 'Vec3'
in the unit". With that check taken out for a type that isn't of the unit, the generated unit doesn't compile: it has
`uses Reflect, Scenes`, and writes `Vec3` in `Option[Vec3]` and `Vec3.decode(from)`, a name it can't see. A default is
copied as it is written, so `export sky: Vec3 := Zero` gives `fieldSky.getOr(Zero)`, and `Zero` is of `Vectors` too.

So a reflected record can only hold types of its own unit and those that `Reflect` has codecs for. Lumen has
`Triple = distinct Vec3` in `Scenes.pst`, with a `decode` and `encode` there, `.value` wherever a scene is used, and an
`Option` where the default would name `Zero`. Ledger had the same with `Decimal` and `LocalDate` (`Amount` and `Day` in
examples/ledger/Camt.pst), where it reads as a choice. Asked: the generated unit gets the `uses` of the unit it is made
from, and a type that the unit doesn't declare is left to the compiler, which says so if it has no `decode`.

2026-12-20, from the sample Wiki: its own generator meets the same, the other way round. `tools/RouteTable.pst`
writes `dispatch(var site: Site, request: Request)` for the routines of `Handlers.pst`, and `Site` is of another unit,
`Sites`. Neither `pst index` nor `PasthonSource` says what a unit has in `uses`, so the tool reads the `uses` clause
from the text of the file and copies it (`usesOf` there). Asked as well: the `uses` of a unit in what `pst index` gives,
and in `UnitDeclarations`.

2026-12-26, from #56: a service meets this at once, as `Decimal` and `Instant` are types of other units.

### #399 Small things that std lacks, met while writing Lumen

library · requests · filed 2026-12-20, from the sample Lumen (#388); see #395 for Ledger's

- A `List` has no `slice(start, stop)`, which a `String` has. A part of a list is `xs.skip(start).take(count).collect()`,
  item by item, or a loop. `Zlib` has a private `part` and a `cut`, `Hashes` a `parts`, and Lumen a `part` in the tests of
  `Png.pst` and a loop in `encode`, where `rows.writeBytes(bytes.slice(from, stop: to))` was meant.
- No list of `n` times the same item: `filled` gives an `Array` only. A black picture is
  `for i := 1 to width * height do Black` (examples/lumen/Images.pst), with a counter that nothing reads.
- `Random` has no generator that follows from another one, for streams that mustn't overlap (xoshiro's `jump`, or a
  `split`). Lumen draws a seed for each tile from a first generator (`tiles` in `Images.pst`), which is good enough
  for a picture and proves nothing.

2026-12-20, from Vault: a part of a list again, `whole.take(5000).collect()` in examples/vault/Verify.pst, and the
bytes of a chunk moved one by one in `Chunking.next` (#408).

2026-12-20, from Wiki: the part of a list again, `part` in examples/wiki/Requests.pst, which copies a request's head
and body out of the bytes that came, byte by byte.

2026-12-21: the first two points done: `xs.slice(start, stop: end)` and `xs.repeated(count: n)` of a `List` in `System`,
as a `String` has them (SPEC §4.5; `filled` stays the maker of an `Array`). The private copies went: `part` and `cut` of
Zlib, `parts` of Hashes, `part` of Lumen's Png.pst and its loop in `encode`, `part` of Wiki's Requests.pst and of
compiler/Pe.pst, `zeros` of Numbers, the `take`/`skip` of a list in Edit, Lumen, Photos, Synth, Vault and Wiki where the
bounds are known, and lists of one value made with a counter that nothing reads (Lumen's black picture, Zlib, QrCode,
Cairo, Synth, Vault, compiler/Ir.pst, Registers.pst, Difflib.pst). The guide says when. `pst query accepts` lists them
(case query.calls); completion, hover, `pst lsp` and `pst mcp` had nothing else to change. Left: the third point
(`Random`).

### #400 Lumen takes 1.8 times as long as its C twin at `gcc -O1`: 39% of it is counting and freeing small records

code generator · speed · filed 2026-12-20, from the sample Lumen (#388); see #346

examples/lumen and its twin examples/lumen/c/lumen.c do the same sums in the same order and give the same pixels.
`examples/lumen/bench.sh`, i5-6500, best of three, in ms:

| | `room.json`, 320x240, 16 samples | `tiny.json`, 320x240, 16 samples |
|---|---|---|
| C, `gcc -O1` | 9,396 | 1,277 |
| Pasthon, 1 job | 16,844 | 2,262 |
| Pasthon, 4 jobs | 4,244 | 577 |

For `room.json` at 160x120 and 32 samples: C 4,592 ms and 28.3 thousand million instructions (`gcc -O2`: 1,974 ms),
Pasthon 8,443 ms and 48.7. Where Pasthon's time goes there (`pst release --profile`, `perf record`):

| | |
|---|---|
| `Geometry.span`, a ray against a block | 28.8% |
| `rt_release` | 24.2% |
| `Bvh.search` | 10.1% |
| `rt_memory`, `rt_new`, `rt_alloc`, `rt_drop` | 5.3%, 3.7%, 3.4%, 2.6% |
| `Geometry.meets` | 4.8% |
| the rest of the tracer | 12% |
| `sin`, `cos` | 1.8% |

In C `span` and `along`, which it calls, are 57% of 4.6 s, which is about what Pasthon's `span` takes (29% of 9.9 s
with the profile): the arithmetic is as fast as gcc's at `-O1`. The operators of `Vec3` are written in place and don't
show in the profile. The difference is the 39% of the runtime: every `Span`, `Ray`, `Hit`, `Bounce`, `Option[Real]` and the `Vec3`s
that are kept in them is a block that is allocated, counted and freed, where C has them on the stack. Who lets go of
them (callers of `rt_drop`): `meets` 9.0% (the `Span` it got from `span`), `light` 4.7%, `distanceAlong` 4.2%,
`normalAt` 1.8%. None of these values outlives the routine that asked for it.

Asked: a record that a routine makes or gets back, and that doesn't leave it, without a block: its fields in slots or
registers, as the IR already does for an `Option` that is taken apart at once (`Giving.Item`). Lumen is the measure:
`span` gives a record of two reals to `meets`, which reads both and drops it.

Smaller, from a loop that only adds vectors made of random numbers (12 million turns, 2.1 s): `stopping()` takes a
lock, 1% for the call and 7% for `pthread_mutex_lock` and `unlock` when it is asked every turn; and `Random`'s
`wrappedProduct` and `wrappedSum`, which do by hand what one `imul` does, were 8%. In Lumen they are under 1%, as it
asks `stopping()` once for a row of pixels.

2026-12-20, from Synth: a minute of music (64 s, 2.8 million frames of about nine voices, each one to three oscillators
into an envelope into a filter, then an echo and a reverb; `examples/synth/bench.sh`, i5-6500) takes 2,397 ms, 27 times
as fast as it plays; 1,814 ms without the effects. Every sample goes through `next` of five iterators as an
`Option[Real]`, and every frame through four as an `Option[Frame]`, a record of two reals. Where the time goes
(`bench.sh --profile`): `sin` 12.9%, the delay lines (`Effects.put`) 10.7%, `next` of the oscillator 9.8%, of the filter
8.7%, the waveform 7.7%, of the envelope 6.2%, `rt_release` 6.0%, the mixer 6.0%, and `rt_memory`, `rt_new`, `rt_drop`
and `rt_alloc` 2.2% together. So counting and freeing is 8% here, where it was 39% in Lumen: an `Option[Real]` that is
taken apart at once costs nothing, and what is left is the `Frame` of each stage.

2026-12-21, the first step: a `let` of a record of numbers (no field counted, at most 8), after which its block
only reads its fields, is kept as its fields, each a variable, in a release build, if the record is made there, by
a routine written in place (also an operator's), or by a function of up to 80 expressions; that one then has an
instance that puts the fields in slots of the caller (`Giving.Fields`, `keptApart` and `fieldsOut` in
compiler/Lower.pst, `givesApart` in Layout.pst) beside the one that gives a block, which the other callers keep
using. So `meets` now calls `span` with a place for two reals, and nothing is made or freed. Debug builds are as
they were. Measured (i5-6500, best of three), the compiler of master and this one:

| | master | now | C, `gcc -O1` |
|---|---|---|---|
| Lumen, `room.json`, 160x120, 8 samples, 1 job | 2,072 ms | 1,806 ms | 1,161 ms |
| Lumen, `bench.sh scenes/tiny.json` (320x240, 16), 1 job | 2,376 ms | 2,045 ms | 1,287 ms |
| Synth, `bench.sh`, the minute | 2,093 ms | 2,142 ms (noise: no such `let` there) | |
| the compiler building itself, instructions | 10,892 million | 10,840 million | |

The compiler grows by 0.5% (3,745,720 to 3,764,512 bytes, with #429). `rt_release` in Lumen went from 22% to 14%;
what is left: `light` 4.8%, `normalAt` 2.5%, `distanceAlong` of a block 2.1%, `bounce` 1.7%. Case build.records-apart.
To do, in this order:

1. A `var` of such a record kept as its fields: an assignment of the whole record puts new values in them
   (`found`, `filter` in `light`, `normal` in `normalAt`, `sum` in `render`); a change of one field, or the field
   as a `var` argument, writes that one.
2. A parameter of a routine written in place that its body only reads by fields gets the caller's fields when the
   argument is kept so (`a + b * s` on `Vec3`s): now such an argument is gathered into a new block. Then the same
   for the parameters of small functions that aren't written in place (a `Taking.Fields`, as `Giving.Fields`).
3. Records of such records (`Ray`, `Bounce`: two `Vec3`s), kept as all their numbers, gathered only where one is
   read whole.
4. A `case` or `if` expression in such a `let` (`let hit := case ... of Some(met): met`), each branch kept into
   the same variables.
5. Records with counted fields: tried and left, as each such field is then let go of by itself, which made the
   compiler 2% larger; and a block-giving instance that only calls the one that gives fields made routines that
   give a record they already have (`exprSpan`) allocate a new one.

2026-12-21, step 1 done: a `var` of such a record is kept as its fields too, in a release build, if the rest of its
block only reads or changes its fields (also as `var` arguments), puts whole records in it, or returns it. A whole
record put in it is computed into new variables first, as it may read the old fields (`keepAgain`). If it is
returned whole to a caller that takes a block, each record put in it must be made there (`isMade`), as for a
`let`: one that only borrowed records would make a block at the `return` where it only counted. Alone this
changes little (Lumen within noise; the compiler +0.1% in size and instructions), as Lumen's `var`s are given
whole to operators: `sum := sum + x`. Case build.records-apart.

2026-12-21, step 2, first half: such a record kept as its fields is given to a routine written in place without a
block, if the body only reads the fields of that parameter and doesn't change it (`readsByFields`, which also
looks through the routines it gives it to): the parameter names the caller's variables (`sharedArgs`). A record
that is made for such a parameter, as `filter * s` in `sum + filter * s`, is made in new variables first, and a
small routine that would be called otherwise is written in place for an argument kept so (`hasApart`, up to 80
expressions; 20 made Lumen 7% slower). With `let x := f(a)` where `f` is written so, its `return`s put the
fields in `x` (`Exit.fields` with a `goal`). Lumen's tiny scene takes 17.5% fewer instructions. The compiler
building itself showed a fault from step 1: a call whose result nothing read had no register for the address of
its result (`Registers.reads`), fixed with a case. Left of step 2: `Taking.Fields`, the same for small routines
that aren't written in place (Lumen's `span`, given `ray.inverse()`).

2026-12-21, step 4 (before 3, see below): the record of a `let` may be an `if` or `case` expression whose
branches each make one, leave, or give what their label names (`isMade`); each puts its record in the `let`'s
variables (`keepBranches`, `caseOf` with `into`), and a `case` on a call that gives an `Option` has its item
given as its fields (`Giving.ItemFields`) if the arm only reads them or is the item (`itemApart`). In Lumen
`light`'s `hit` is so now: 1.6% fewer instructions, as `nearest` still makes the `Hit` (its `var best` goes
whole to `search` as a `var` argument). Case build.records-apart.

2026-12-21, step 2 again: a small routine is also written in place for a record made as its argument, as
`dot(a - b, n)` (`hasApart`): Lumen tiny 3.8% and room 6.4% fewer instructions; the compiler +0.4% code.

2026-12-21, where this stands: against master before step 1, Lumen tiny takes 21.9% fewer instructions (1912 to
1540 ms; C at gcc -O1 1238 ms) and room 160x120 8 samples 19.1% fewer (1783 to 1535 ms; C 1148 ms), Synth the
same, the compiler building itself 0.8% more instructions and its code 0.6% bigger (same source). Left, in this
order: (a) `Taking.Fields`, a small routine that isn't written in place given the fields (Lumen's `span`, given
`ray.inverse()`, `nearest`); (b) a `var` record given whole as a `var` argument (`search(var best)` in
`nearest`), which keeps `best` a block; (c) step 3, records of such records (`Ray`, and `Bounce` with 9 numbers,
past `FieldsGivenMax` 8), done before 4 was not as 4 was smaller and `light` needed it first; (d) counted fields.
The rest of Lumen's time is `span` 25%, `rt_release` 16% (blocks made in `light`, `nearest`, `Cameras.ray`,
`normalAt`) and `Bvh.search` 14%.

2026-12-21, (a) to (c) done, in the order of what they saved: a profile (`valgrind --tool=callgrind` on a
`--profile` build, 80x60, 4 samples) counted 298 thousand blocks made, 82 of them in `nearest` (its `best` and
`ray.inverse()`) and 28 in `search` (each `best := Hit(...)`), then `bounce` 65, `normalAt` 49 and `Cameras.ray`
38. So (b) first, then (a), then (c), each in its own commit:

- (b) A `var` kept as its fields that is given whole as a `var` argument, to a routine whose body treats that
  parameter as such a `var`, gets the address of its fields in the caller's slots; the callee is an instance of
  its own (`Inst.taking`) that takes them into variables, puts them back where it leaves, and gives the same
  address on to itself. Whether a body does is assumed while it is found out, for a routine that calls itself
  (`takesFields`, `Lay.assumed`). `nearest` and `search` make no block now.
- (a) Not as planned with a second instance (`Taking.Fields`): a value parameter that the body only reads the
  fields of, also by giving it on so, gets a block in the caller's frame (`onStack`) with the count of a block in
  the data, which never reaches 0, so the callee is the same code as for any block. My decision: no copy of the
  routine and the same speed, as the callee reads through a pointer either way.
- (c) Records of such records (`Ray`, `Bounce`) are kept as all their numbers (`numbersIn`), up to
  `FieldsGivenMax`, now 12: with 8 `Bounce` (9) stays a block and Lumen tiny takes 2.9% more instructions; 16 is
  the same as 12, and the compiler the same with all three. With them came what Lumen needed for it: a
  parameter that the body changes gets its numbers by address too (`light`'s `ray`), and a `case` statement
  gives the item of an `Option` as its numbers where the arm puts it in such variables (`ray := bounced.next`).

Measured (i5-6500, instructions best of three, ms best of three on a loaded machine), master and each step:

| | master | (b) | (a) | (c) | C, `gcc -O1` |
|---|---|---|---|---|---|
| Lumen tiny, 320x240, 16 samples, 1 job, million instructions | 11,120 | 10,625 | 10,155 | 9,770 | 8,359 |
| the same, ms | 1,537 | 1,474 | 1,465 | 1,318 | 1,243 |
| Lumen room, 160x120, 8 samples, 1 job, million instructions | 7,834 | 7,556 | 7,349 | 7,181 | 7,081 |
| the same, ms | 1,536 | 1,505 | 1,539 | 1,435 | 1,152 |
| Synth, the minute, million instructions | 17,679 | 17,679 | 17,679 | 17,679 | |
| the compiler building itself, million instructions | 10,646 | 10,697 | 10,726 | 10,793 | |
| the compiler, bytes | 3,816,208 | 3,827,640 | 3,836,752 | 3,840,936 | |

Lumen tiny -12.1%, room -8.3%; blocks made 298 to 109 thousand. The compiler grows by 0.65% and takes 1.4% more
instructions to build itself; the source of master it builds in 0.55% more (10,771 to 10,831 million), the
new questions. Case build.records-apart.
Left: `normalAt` gives a block, as its `outward` goes into a conditional in `bounce` (`facing`), so no body takes
it by its fields; `point` goes into `Ray(origin: point)` in `bounce`, a record that may become a block, and a
record named as a field of a record made there counts as read whole; in `nearest` the copies of `this`, `solids`
and `ray`, as `ray.inverse()` is computed after them; and (d), counted fields. Where Lumen's time goes now
(tiny, `--profile`): `span` 22%, `light` 12% (with `nearest` written in it), `Bvh.search` 12%, `rt_release` 7%
(was 14%).

2026-12-21, the rest, in the order of what a profile (`callgrind`, `--profile` build, tiny at 80x60, 4 samples:
109 thousand blocks, 49 of them in `normalAt`, 23 in `light`, 20 in `bounce`; 38 thousand lists in `Cameras.ray`)
said they would give, each its own commit, case build.records-apart:

- A record of numbers that is made may go on whole once, on each path and not in a loop, into a record that is made
  or as a branch of a conditional (`gathers`): `Ray(origin: point, direction: direction)`, `if ... then facing
  else ...`. Where that is kept as its numbers too they go into its variables; where it is a block, it is made
  there once, as it would have been where it was made. The conditional of a `let` may have branches that only name
  a record if another makes one (`let facing := if entering then outward else -outward`), and a parameter that
  goes on so gets the address of the caller's numbers (`byAddress`). So `normalAt`, `bounce` and `light` make no
  block: 109 to 11 thousand.
- Then Synth, the other program with records in a hot loop, which none of that changed: the item that `x is
  Some(y)` takes apart in an `if` or `while` condition comes as its fields where `y` is only read by them or given
  back as `Some(y)` (`boundApart`), and `try f()` puts the item in the variables of a `let` or `var` that is kept
  so (`triedCall`). Its `Frame`s no longer are blocks: 5.9 million in a short score to 5 thousand.
- A call of a function whose body only gives a calm expression (`ray.inverse()`) changes nothing, so `nearest` no
  longer copies `this` and `solids` before it (`calmBody`); not for what is in a box, whose borrowing the IR ends
  at a call.

| | before | gathers | `is Some` | calm calls | C, `gcc -O1` |
|---|---|---|---|---|---|
| Lumen tiny, 320x240, 16 samples, 1 job, million instructions | 9,770 | 8,765 | 8,765 | 8,731 | 8,359 |
| the same, ms | 1,323 | 1,228 | 1,226 | 1,233 | 1,244 |
| Lumen room, 160x120, 8 samples, 1 job, million instructions | 7,181 | 6,370 | 6,370 | 6,354 | 7,081 |
| the same, ms | 1,438 | 1,350 | 1,345 | 1,353 | 1,153 |
| Synth, the minute, million instructions | 17,679 | 17,679 | 16,778 | 16,778 | |
| the compiler building itself, million instructions | 10,817 | 10,869 | 10,890 | 10,902 | |
| the compiler, bytes | 3,849,912 | 3,866,304 | 3,873,368 | 3,876,952 | |

Lumen tiny -10.6%, room -11.5%, now fewer instructions than C for room; Synth -5.1%. The compiler grows by 0.7%
with the new source; built from the source of before, it is the same speed (10,943 and 10,941 million to build
that source) and 7.7 KB (0.2%) larger, nearly all from the first step; the new questions cost it 0.2%. In ms
Lumen tiny is now level with C, and room 17% behind it though it runs fewer instructions.
Left: (a) `Cameras.ray`, two lists a ray (`[...]` given to `times`, and what `times` gives, which `toVec3` only
reads), with making and freeing them about 4% of Lumen's instructions, and in `times` three bound checks a turn
that a `for` from 0 to `Cols - 1` over an `Array[T, Cols]` can't fail; (b) `Random`'s `wrappedProduct` and
`wrappedSum` (5.6% of Lumen, C's generator 1.6%), which need a wrapping product in the language (#438); (d)
counted fields, not done: no program measured here makes such records in a hot loop any more, and the compiler's
`rt_release` (14% of its time) is waiting for memory, not the work of counting. `pst lsp`, `mcp`, `query` and
`index` are not touched by these: no change of the language.

2026-12-21, (a) done, in four steps, each its own commit (cases build.array-bounds and build.lists-in-frame). A
profile (`callgrind`, tiny at 80x60, 4 samples) gave `Cameras.ray` and `times` 6.4% and 4.7% of the instructions,
and the two lists a ray 3.3 million more in `rt_drop` (86 instructions to free one) and 1 in `rt_list_new`:

- The index of an `Array` is checked against the length of its type, a constant, and not at all where the
  variable of a `for` loop from one constant to another keeps it inside: `times` reads without a check.
- A list literal of numbers (up to 32 elements) in a `let` whose block only reads its elements and its length,
  also by giving it to parameters that only do that (`readsElements`), or given straight to such a parameter, is
  a block in the frame with the count of a block in the data, never counted or freed, as `onStack` does for
  records. `[...]` in `Cameras.ray`.
- A function whose last statement returns a `var` of its result's type, an `Array` of numbers made by a literal
  or `filled`, of which the rest only reads and changes the elements, writes it in a block of the caller's frame
  where the caller only reads what it gives (`Giving.Into`); a `return` of something else is copied there. What
  `times` gives to `toVec3`.
- Not for Lumen but asked with it: a `for` loop from a constant to `xs.length() - 1`, or back, reads `xs[i]`
  without a check while the loop doesn't change `xs`. The compiler itself gains from it.

Measured (i5-6500, instructions best of three; ms best of three on a loaded machine):

| | master | `Array` bounds | literals in the frame | `Array`s given into it | loops to a length | C, `gcc -O1` |
|---|---|---|---|---|---|---|
| Lumen tiny, 320x240, 16 samples, 1 job, million instructions | 8,380 | 8,179 | 8,021 | 7,854 | 7,853 | 8,359 |
| the same, ms | 1,186 | 1,168 | 1,138 | 1,122 | 1,115 | |
| Lumen room, 160x120, 8 samples, 1 job, million instructions | 6,175 | 6,150 | 6,130 | 6,109 | 6,109 | 7,081 |
| the same, ms | 1,324 | 1,326 | 1,334 | 1,319 | 1,320 | |
| Synth, the minute, million instructions | 16,662 | 16,662 | 16,662 | 16,662 | 16,662 | |
| the compiler building master's source, million instructions | 11,090 | 11,092 | 11,104 | 11,105 | 11,077 | |
| what it builds from that, bytes | 3,900,448 | 3,900,088 | 3,900,248 | 3,900,248 | 3,891,424 | |

Lumen tiny -6.3%, room -1.1%; no list is made for a ray any more. The compiler built from its own new source is
3,922,608 bytes (+0.57% on master), which the new code is; for the same source it is 0.23% smaller and 0.12%
faster. Found on the way by the random programs, fixed in its own commit: the checks of the IR took a list in the
frame that an inlined routine copies for an index for an address where a block goes. `pst lsp`, `mcp`, `query`
and `index`: checked, nothing to change, no change of the language. (b) came with #438. Left: (d), counted
fields, as before; and
`rt_drop` costs 86 instructions to free a small block, as `rt_release` saves all the registers a call destroys
and goes through the pending list also for a block without references.

### #401 Small things of the language and its messages, met while writing Lumen

language · diagnostics · filed 2026-12-20, from the sample Lumen (#388); see #394 for Ledger's

- `return if distance > least then Some(distance)` in a function that gives an `Option[Real]`: `E0300` "expected Real,
  found Some[Real]". An `if` without `else` already makes the `Option` (SPEC §9.3), so the value is written bare. The
  message is right and doesn't say so; who knows `Option` from elsewhere writes the `Some` each time. It could say:
  "an 'if' without 'else' gives the Option itself: write 'distance'".
- JSON in a text: every opening brace needs a backslash, as it would start a placeholder, and there is no text without
  placeholders. The scene in the test of examples/lumen/Worlds.pst has thirteen of them; the other tests there make the
  records in code to avoid it. A test of anything that reads JSON, a template or C will meet this. To decide: a form
  of text block that takes braces as they are.
- `requires` stands before the first statement, so a contract on something that the routine works out first writes it
  twice: `requires cross(b - a, b: c - a) <> Zero`, and then `let edgeB := b - a` (`facet` in `Geometry.pst`).
- A line that goes on with an operator, `assert complaint(shapes)` and under it `= "the scene has no shapes"`, is `E0041`
  "unexpected indentation" and `E0040` "expected an expression, found '='". The message could say that an expression
  goes on to the next line only inside parentheses or brackets.
- `function unit(this: Axis): Vec3`, the unit vector of an axis: `E0040` "expected function name, found 'unit'". It
  could say that `unit` is a keyword.

### #404 Rethink: what a distinct type has without writing it, `=` and the hash

language · question · low · filed 2026-12-20, asked by the user with #389

The user's view: a distinct type is a new type, so it should take nothing from what it holds. What it has today isn't taken
from the held type: it is the rule for records (SPEC §4.10), `=` if every field has it and a hash likewise, and a distinct
type is a record with one field, `value`. It has no order, no arithmetic and none of the held type's routines. Kept as it
is on 2026-12-20, with this issue to think it over again.

What hangs on it:

- `Some[T]`, `Ok[T]` and `Err[E]` are distinct types. `Some(3) = Some(3)`, `=` on any `Option` or `Result`, and an
  `Option[Integer]` as the key of a `Map` come from this rule. Without it `System` writes `equals` and `hash` for the three.
- A type for an id, `UserId = distinct Integer`, is a key of a `Map` or in a `Set` without code. Without the rule each
  writes two routines.
- A record with one field would have `=` where a distinct type of the same thing has none.

To weigh: whether records should have `=` and a hash by themselves at all, since the same thought goes for them (#253's
rethinking of `wrapper` and records with one member is near); a way to ask for them in one word where they aren't given;
and how often an `=` that nobody wrote compares something that shouldn't be compared, in our own code and the ports.

Added by the user, 2026-12-20, on order: for `Some` the order belongs a level higher, with the union. An `Option[T]` is
ordered where `None` goes before all the `Some`s, or after them all, and two `Some`s as what they hold. So the order isn't
something that `Some[T]`, the distinct type, takes from its `T`: it is a rule of `Option`, or of unions in general (the
variants in the order in which the union names them, and two values of one variant by that variant's own order). To find
out: what an `Option` and a `Result` do with `<` and `sorted()` today, and whether this rule for unions is the one to have.

**Decided with the user, 2026-12-21 (Claude's proposal), the order of `Option`:** `System` declares
`compare[T: Ordered](a, b: Option[T]): Order` with `None` before every `Some` and two `Some`s by what they hold (#433: a
union's order is its own declared `compare`, never derived). `Result` gets no order. Why `None` first: nothing sorts below a
value as the empty text does, and Rust's `Option` orders so. Data that wants missing values last sorts by its own
comparison. The rest of this issue (what a distinct type has by itself) stays open, low.

Done 2026-12-21, the order of `Option`: `System` has that `compare`, so `<`, `sort`, `min`, `max` and the sorted collections
take an `Option` of anything `Ordered` (SPEC §4.8; case build.option-order). `<` on an `Option[Plain]` says that `Plain`
isn't `Ordered`. Left: what a distinct type has by itself.

### #408 Vault backs up 300 MB in 33 s with one job: 69% of it is `Zlib`'s deflate, 1.4 times `gzip -6`

libraries · speed · filed 2026-12-20, from the sample Vault (#388); see #346, #400

A tree of 300 MB (4,024 files: 120 MB of random bytes, 180 MB of pieces of SPEC.md) into a new repository of
examples/vault, release build, i5-6500 with 4 cores; `examples/vault/bench.sh` makes the tree and times it. The machine
was busy with other work all the while (load 5 to 8), so the elapsed times of more than one job say little; processor
time is steadier.

| | elapsed | processor time |
|---|---|---|
| backup, 1 job | 33.3 s | 34.3 s |
| backup, 2 jobs | 18.6 s | 34.7 s |
| backup, 4 jobs | 15.3 s to 27.6 s, in five runs | 34.6 s to 40.3 s |
| the same tree again (cut and hashed, nothing stored), 1 job | 7.5 s | 7.1 s |
| `verify` (inflate and hash 186 MB of packs) | 11.2 s | 9.6 s |
| `restore` | 13.0 s | 11.5 s |
| `tar cf - tree \| gzip -6` | 19.0 s | 16.6 s |
| `tar cf - tree \| sha256sum` | 1.2 s | 1.1 s |

It never held more than 23 MB. Where the time of one job goes (`pst release --profile`, `perf record`, 11,005 samples):

| | |
|---|---|
| `Zlib.longest`, the search for the longest match | 36.2% |
| `Zlib.filePosition` | 11.1% |
| `Zlib.gather` | 7.8% |
| `Zlib.deflater`, making one for each chunk: tables of 32,768 entries filled by `add` | 3.3% |
| the rest of `Zlib` (`literal`, `writeBlock`, `put`, `writeSymbols`, `adlerOf`) | 10.7% |
| `Hashes.sha256Block` | 8.4% |
| `Chunking.next`, the rolling hash, a byte at a time into a list | 4.5% |
| `memmove`: 1.6% for `rt_unshare` in `Zlib.filePosition`, 0.5% for handing chunks to jobs | 3.9% |
| `Files.fillFrom`, `Files.writeBytes` | 2.6% |
| `rt_list_resize`, `rt_extend`, `rt_memory`, `rt_release`, `rt_grow`, `removeLast[Byte]` | 3.7% |
| the kernel | 4.2% |

The thread of the program itself, which reads, cuts and writes, has 12% of it and the job 88%, so on a free machine
four jobs should come to 10 s or so; here they shared the processors with other programs.

What it says:

- Deflate is 69%, about 23.5 s for 300 MB where `gzip -6` takes 16.6 s for the same bytes: 1.4 times. `longest` is
  where both spend their time. Half of the data is random, which no level compresses; zlib gives up early on such data
  and `Zlib` could too.
- A `deflater` costs 0.16 ms to make, which doesn't matter for a file and is 3% for chunks of 64 KiB. A `reset`, or
  tables that are cleared instead of made, would take it away for everyone who compresses many small things (`Png` of
  Lumen, a zip writer).
- SHA-256 is 2.9 s for 300 MB, 100 MB/s, where `sha256sum` takes 1.1 s with the processor's own instructions for it. Good
  enough.
- The rolling hash goes at 200 MB/s although it adds each byte to a list with `add`. A `List` has no way to take a
  part of another list at once (#399), so the bytes of a chunk are moved one by one, in `Chunking.next` and in
  `Streams.fill`.
- `Files.read` allocates a buffer, reads into it and then copies it into the list (`fillFrom`), and a list that gets
  shorter is cut by `removeLast` one item at a time (`Files.fillFrom`, `Streams.fill`): 2% and 1%.
- `Zlib.filePosition` changes a list that something else still holds, so each call copies it first (`rt_unshare`,
  1.6% in `memmove` alone). The code doesn't show that there are two holders; a profile does.
- A chunk goes to its job by a copy (`rt_copy` in `rt_hand_over`, 0.5%), as the loop that cut it still holds it when
  the lambda takes it: `for data in chunks(...) do ... work.add(() => hashed(file, place: at, data: data))`. SPEC §11.2
  hands over a buffer with one reference; nothing in the code says that here there are two.

### #409 `LibArchive`: a file goes in and comes out whole, and the unit names its library for Linux only

library · shortcoming · filed 2026-12-20, from the sample Vault (#388)

- `addFile(path, data: List[Byte], ...)` takes the bytes of a file at once, and `nextEntry` gives them at once in
  `ArchiveEntry.data`. A file of some gigabytes has to be in memory to be archived or unpacked, though libarchive
  itself writes and reads in pieces (`archive_write_data`, `archive_read_data`). Vault never has more than a chunk of
  a file in memory, except in `vault export` (`exportTar` in examples/vault/Tar.linux.pst), which reads each file to
  its end first. Asked: an entry written from an `InStream` of `Streams` with its size given, and read as one:
  `w.addFile(path, source: var contents, size: n, ...)`, and an entry whose data is a stream until the next entry.
- `addFile` and `addDirectory` take a `mode` and an `mtime` in seconds; `addSymlink` takes no mode, and none of them an
  owner, which tar has a field for. Vault knows who owned each file and can't put it in the archive.
- The `external` block names `libarchive.so.13` only, so `pst check --target windows` of a program that uses the unit
  gives `W0805`, and such a program can't be built there. Vault has a platform file for its one use
  (`Tar.windows.pst`, which says that it can't). libarchive exists for Windows (`libarchive-13.dll` of MSYS2); to
  decide whether lib names it.
- `Format` is the name of a type in `LibArchive` and in `Zlib`, which a program that packs things uses together:
  `LibArchive::Format.Tar` (`E0110` says so well). SPEC §2.5 lets it be; noted as it is the first such pair met.

### #410 Small things of the language, std and their messages, met while writing Vault

language · library · diagnostics · filed 2026-12-20, from the sample Vault (#388); see #394, #395, #399 and #401

- An arm of a `case` expression is one expression, so one that leaves can't first do something:

      let entry := case try entryOf(found) of
          Some(e): e
          None:
              this.summary.skipped.add(found.relative.toString())     { E0040 }
              continue

  "an arm of a case expression takes one expression on the same line" is right and names no repair. What is left is to
  ask twice, an `if x is None then` with the two statements before the `case` (`walkTree` in
  examples/vault/Backup.pst, `differences` in TestTrees.pst), or `.value()` after it. To decide: a block as the arm of a
  `case` or `if` expression when its last statement leaves (`return`, `continue`, `break`).
  Decided with the user 2026-12-20, wider than asked: an arm of a `case` expression and a branch of an `if` expression may
  be an indented block, of any statements; its last line either leaves (`return`, `continue`, `break`) or is an
  expression, whose value is the arm's. A last line that does neither is an error that says so. One-line arms as now.
  Which form a `case` or `if` is follows from its place, as now; a value as the last line of a statement arm stays an
  error, as a value can't be dropped, so the last line is never unclear. `if` without `else` gives an `Option` of the
  block's value. With it, a warning when such a block is longer than about ten lines, with the advice to make it a
  routine. To build after #416; the trial on a fresh AI (rule 4) checks that AI writes it as Rust and Kotlin do.
- A unit in `uses` that nothing of the file needs gets no word. Three of Vault's files had one after their code moved
  (found by taking each out and checking again). A warning with a fix would keep `uses` true; `W0805` is already
  given there.
- A signal that came and was never read with `poll` acts when the `Signals` goes, as its unit says. For a program that
  ends its work on Ctrl-C and then says what it did, that is at the end of the routine that holds the `Signals`: it is
  killed before its last line, with nothing to see why. The test of a stopped backup died with "exit status -2"
  (`interruptedBackup` in Backup.pst). The guide has no word on `Signals`; a line there, "read the signal with `poll()`
  before you go on", and the same in the unit's example, would have saved the search.
- A keyword as a name: `let to := toWide(target)` is `E0040` "expected variable name, found 'to'", and `let then :=`
  the same. As #401 has it for `unit`: say that it is a keyword.
- `W0809` for a call whose arguments go over several lines says "it is called with the dot: '...'", with three dots
  where the repaired call should be.
- `writeln(wait([...]))` is `E0700`: `Stopped` has no `toString`, so a `Result` of `wait` can't be printed while
  looking for a mistake.
  2026-12-21: done: `toString` of `Stopped` in `System`, beside that of `Done` (SPEC §11.2); `"{wait(...)}"` writes
  `Err(Stopped)`.
- `toHex` of an `Integer` (`Strings`) gives capitals, `1A4`, and `toHex` of bytes (`Encoding`) small letters, with
  `upper: Boolean := false`. One of the two surprises.
- Permissions are octal everywhere else, and Pasthon has no octal: `Files` writes `$1A4 (octal 644)` in each comment,
  and so does Vault. `mode.toString(base: 8)` or an octal literal would let 644 be written as 644.
- `pst test A.pst B.pst` is a usage error: one path a call, where a file or a directory is all there is to choose.
- A new golden file for `Snippets` must have no `^^^` line. With one and nothing under it the message is "The
  expectations don't end with a line 'vvv'", which doesn't say that leaving the line out gets them written.

2026-12-20, from Runner: the arm that does something and leaves, once more. `graph` in examples/runner/Graphs.pst has
to let the nodes of a circle go of each other before it returns the error, so it keeps the `Result`, asks `is Err(_)`,
and writes `try plan` further on.

2026-12-21: the first point done, as decided: a branch of an `if` expression or an arm of a `case` expression may be an
indented block of any statements, whose last line gives the value or leaves (SPEC §9.3). Where a branch may leave, and
only there (the narrowest reading: a block in the body of a lambda is `E0040`, as a leaving branch is); the last line
may be a conditional too, `if` with blocks or `case`, as it stands where a value does. A last line that is a
declaration, an assignment, a loop or the call of a procedure is `E0842`; a block of more than 10 lines (from its first
line to its last, comments and blank lines in it counted) gets `W0820`, with the advice to make it a routine. An `if`
whose branches are blocks is laid out as the statement, and a branch on the line of its `then` or `else` may stand
beside blocks. Cases build.block-branches (debug and release under valgrind, `defer`, a held index, `try`, generics,
`var` labels, patterns), check.block-branches, fmt.block-branches; ast.case-expr-arms now parses. The samples ask once:
`walkTree` (Backup.pst, `entryOf` takes the kind), `differences` (TestTrees.pst), `graph` (Graphs.pst), `serve`
(Server.pst, without `start` and `Started`), `parsePitch` (Scores.pst); and Display's `bar`, Md4c's blocks and
PasthonSource's `collect` lost a `.value()` or a dummy `var`. Synth's `expected(...)` stays: nine calls share it. The
compiler's own such places wait for the seed (#430). tests/RandomPrograms.pst writes such arms and branches for the
seeds that end in 3 or 7; 500 programs (seeds 1 to 500) agree in all builds. Seed 415 differed, also before the
change: a debug build shows the two sides of a failed `assert`, a release build doesn't, and the comparison now leaves
them out. `pst lsp`, `pst mcp`, `pst query` and `pst index` checked: hover, definition,
references and completion know the names of a block, and nothing had to change. Still to do: the trial on a new AI
session (rule 4); the other points of this issue.

### #412 `Toml`: a value doesn't know where it was written

library · request · declined · filed 2026-12-20, from the sample Runner (#388)

`parse` gives a tree of values, and an error of the syntax says its line and column. A program that reads settings
finds most mistakes later: a task that needs a task that doesn't exist, a number where a text belongs, two entries that
contradict each other. Then it has the value and not its place, and "runner.toml: task 'link' needs 'compile', which
is no task" sends the reader to search a file of some hundred lines. Runner was asked to name the place, so
examples/runner/TaskFiles.pst reads the text a second time, line by line, for `[tasks.NAME]` and `key =` (`linesOf`,
20 lines). That knows one way of writing a file: `tasks.a.run = "x"`, an inline table and the items of a list that goes
over several lines have no line, and a `needs` on three lines is named by its first.

Asked: the place of each value and each key, a line and a column, kept while reading. Either in the tree (a
`Member` with `line` and `column`, and the same for the items of an array), or beside it: `parseWithPlaces(text)` that
gives the tree and a routine `placeOf("tasks.link.needs[1]")`. `Json` and `Xml` have the same gap, and whoever reads
them into records with `Reflect` gets an error without a place for a value of the wrong kind.

Small, met with it: `items` takes an `Option[TomlValue]`, so `t.field("tasks").items()` reads without an `if`;
`members` and `keys` don't, and a table is what a settings file has most.

**Decided with the user, 2026-12-20: no.** `Toml`, `Json` and `Xml` exist to read data as fast and with as little memory as
can be, and nothing else: their values carry no place. A program that wants places reads the text itself, as Runner does.
The small point (`members` and `keys` taking an `Option`, as `items` does) is still open.

### #414 Small things of the language, std and their messages, met while writing Runner

language · library · diagnostics · filed 2026-12-20, from the sample Runner (#388); see #394, #395, #399, #401 and #410

- A type with the name of one of `System`: examples/runner had `Order = record` for what a worker is told to do. Its
  own unit compiles without a word, as its own name goes first. Every unit that uses it gets `E0110`, "'Order' is
  ambiguous: declared in units Execution, System; qualify it", also in `Worker[Order, Report]`, and the same would
  happen with `Entry`, `Done`, `Stopped`, `Hasher` or `Range`. `System` is in every unit, so such a name is never
  usable bare outside its unit. A warning at the declaration, "'Order' is also a type of System: other units will have
  to write Execution::Order", would say it where the choice is made. Runner's type is now `Request`.
- A variant doesn't go two unions up. With `GraphError = UnknownTask | Circle` and `LoadError = FileError |
  GraphError`, `let e: LoadError := UnknownTask(...)` is `E0300`, "expected LoadError, found UnknownTask". `try` does
  each step for an error, so only tests met it (`loading` in examples/runner/Tasks.pst, a function that does nothing
  but give the type). #391 decided a union to a wider union; this is the same thought for a variant, to build with it.
- `is` can't name what it finds in an `assert`: `assert made is Err(Circle(c)) and c.names = ["a", "b"]` is `E0809`,
  "only as the condition of an 'if' or a 'while'". A test of what is in an `Err` is then an `if` around the `assert`
  with an `else` that fails, or a function that makes a text of the result to compare (`failure` in Graphs.pst and
  TaskFiles.pst). After an `assert` that passed, the name could stay known in the lines that follow, as it does
  inside the `if`.
- A test that wants a procedure with `Err` to have worked: `put(dir, name: "a").value()` is `E0502`, as `value()`
  gives a `Done`, so it is `_ := put(...).value()` or `assert put(...) is Ok(_)`, which doesn't show the error when it
  fails. `value()` of a `Result[Done, E]` could be a call that needs no `_ :=`, or a routine `expect()` could be.
- `for _ in w.awaited() do pass` is `E0049`: `pass` isn't among what may stand on the line of `do`. Reading a worker to
  its end, to know that it has ended before its files go, is three lines (`runTasks` in Scheduler.pst). A `w.join()`
  or `w.finished()` that waits for the end would say what is meant.
- `Strings` has `trim` for both ends and nothing for one. `Display` has a private `trimEnd`; Reports.pst writes
  `withoutLastLineEnds` to print what a command wrote without its last line end and with the indentation of its first
  line. Asked: `trimStart` and `trimEnd`.
- A `Progress` bar always has a count, a rate and a time left. For a run of tasks the line reads
  `compile, link ━━━━ 2/7 2.5/s 0:01`, where the rate and the time say nothing. Asked: a task without them
  (`addTask(..., rate: false)`), or a plain status line that `Progress` keeps at the bottom.
- A `Progress` can't be read by a test: what `printLine` writes goes to the stream. So a routine that prints through
  it takes a second parameter for the tests (`show` beside `bars` in `runTasks` of Scheduler.pst and `execute` of
  Commands.pst), and the program passes `text => bars.printLine(text)`. A `Progress` that keeps its lines, as its own
  tests have with `capturing`, would take that away.
- A keyword as a name again (#401, #410): `let test := file.tasks[1]` is `E0040`, "expected variable name, found
  'test'".

2026-12-20, from Edit: the first two points again. An enum `Entry` for where `i`, `a` and `o` start to insert compiled
in examples/edit/Commands.pst and was `E0110` in each unit that used it (now `Insertion`). And `Span = Motion |
WholeLines`, the span of an operator, with `Delete = distinct Span`: `Delete(Right)` is `E0300`, "expected Span, found
Right". Commands.pst has `span(m: Motion): Span`, which only gives the type, and writes `Delete(span(Right))` and the
like twenty times, in the table of keys and in tests. The patterns go down the three levels without help:
`Change(Motion(WordForward)):`. And `trimEnd` once more: Screens.pst has `withoutTrailingBlanks`.

2026-12-20: the first point done: an exported type with the name of a type of `System` gets warning `W0819` at its
declaration, not in `System` itself (SPEC §3.5, case check.type-beside-system). std, lib, tools and examples had none;
two cases had one, renamed. Checked with `pst lsp`, `pst mcp` and `pst query`: the warning comes with the others, and
nothing else had to change.

2026-12-20: the second point done: a variant converts to a union that has a union with it, as deep as it goes, in the
places and with the limits of #391 (SPEC §4.7, case build.union-deep). In two ways up it is `E0300` (`E0508` for a `try`)
naming both; a call that two routines take goes to the one through fewer unions (§6.7). examples/runner/Tasks.pst lost
`loading`. `pst query accepts` and completion after the dot offer the routines of the outer union (case
query.union-accepts); hover, signature help, definition and rename had nothing to change. tests/RandomPrograms.pst
writes it for odd seeds that end in 9; 500 programs (seeds 1001 to 1500) gave no difference. Left: the other points.

2026-12-21: `trimStart` and `trimEnd` in `Strings`, for the same white space as `trim` (SPEC §14). The private copies
went: Display's `trimEnd`, Runner's `withoutLastLineEnds`, Edit's `withoutTrailingBlanks`, and the loops of Curl and
LibXml2; compiler/Parser.pst keeps its own (spaces and tabs only), as another change works there. The guide says when.
`pst query complete` offers them after the dot; `pst lsp` and `pst mcp` have nothing else to change.

**Decided with the user, 2026-12-21 (Claude's proposal):** `w.join()` waits until a worker has ended. It drops the messages
that nobody read, and gives the error of a worker that can fail (`Err[E]`). Why: to wait for the end took a loop over
values that nobody wants, and `join` is the word for it in Java, POSIX and Rust. Done the same day, in `Workers`; Runner
uses it. It doesn't close the worker: one that takes messages needs `close` or `stop` first.

### #419 Small things of the language and its messages, met while writing Synth

language · diagnostics · filed 2026-12-20, from the sample Synth (#388); see #394, #401, #410 and #414

- A hint that points the wrong way. `E0040` "an arm of a case expression takes one expression on the same line" got
  the addition "(the comment at line 5 has a '{' in it at 7:15, and comments nest, so it ends only at line 8: was it
  meant to end sooner?)", for a comment at the top of the file whose braces are in pairs, a grammar in EBNF, and that
  has nothing to do with the `case` sixty lines on:

      { A grammar in a comment, with its braces in pairs:

            score = { "tempo" number | "track" name { item } }
      }

      function sign(n: Integer): String
          let text := case n of
              0: "zero"
              else:
                  return "other"
          return text

  The addition should come only where the comment can be what is wrong: where it ends after the place of the error, or
  holds what looks like the code that is missed.
- The parameter of a lambda can't have the name of a variable of the routine: `this.run(c => c.isDigit())` under a
  `let c := ...` is `E0205`, "'c' is already declared in this routine". The lambda's `c` is seen only in the lambda;
  one letter for it is the habit, and for a `Char` in a lexer that letter is taken.
- `let shift := if chars.length() = 2 then 0 else case chars[1] of` is `E0804`, a `case` only as a whole right side
  (#394 has it). Here the `case` has an arm that leaves, so it can't go into a function either: the sample has a
  `var shift := 0` and an `if` around the `case` (`parsePitch` in examples/synth/Scores.pst).
- A keyword as a name again (#401, #410, #414): `var pass := Allpass(...)` is `E0040`, "expected variable name, found
  'pass'".
- An arm that does something and leaves, once more (#410): in a parser nearly every `None:` arm returns an error with
  a message that doesn't fit the line. examples/synth/Parsing.pst has a function `expected(what, found)` for it, which
  is well; without it each such `case` would be an `if x is None then` before it.

2026-12-20, from Wiki: the hint about a comment came four more times, each time for a comment whose braces are in
pairs and an error far from it: an arm of two statements, `Ok(0):` as a pattern, and `directive` as a name. Once it was
right that a comment didn't end, but it named another one: a comment that said "with `\"`, `\\` and `\{`" (whose `\{`
is a brace, as a comment has no escapes) was the one, and the hint pointed to the comment at the top of the file.

### #420 `Processes` on Windows: a child inherits the handles that another `run` opened at the same time

library · shortcoming · filed 2026-12-20, found while building `runForOutput` (#411)

`run` on Windows hands the child its files, and `runForOutput` the writing ends of its pipes, as inheritable
handles, and `CreateProcessW` with `bInheritHandles` gives a child every inheritable handle of the process. A job or
worker that starts a program at the same moment as another gets the other's handles too. For a pipe of
`runForOutput` that is a wait: its end comes only when every holder has closed it, so a run waits for the
program that another job started at that moment to end. Linux has no such gap (`O_CLOEXEC`, `dup2` in the
child). Asked: `STARTUPINFOEXW` with `PROC_THREAD_ATTRIBUTE_HANDLE_LIST`, so that a child inherits only the
handles meant for it. Not seen on Windows itself; under wine the tests start one program at a time.

### #422 Small things of the language, std, lib and their messages, met while writing Wiki

language · library · diagnostics · filed 2026-12-20, from the sample Wiki (#388); see #394, #401, #410, #414 and #419

- `Md4c` doesn't offer md4c's links between pages: with `MD_FLAG_WIKILINKS` md4c reads `[[Page Name]]` and
  `[[Page Name|label]]` itself, as a span `MD_SPAN_WIKILINK` with its target. Without it `[[...]]` stays in the text, and
  examples/wiki/Render.pst finds the brackets there (`wikiParts`), after joining the pieces of text that md4c may give.
  Asked: a `WikiLink` inline (target and children) and a flag or a flavor for it. And `Md4c` has no HTML writer, as #388
  said: Render.pst is one, 200 lines, which others would want too, as `toHtml(blocks)`.
- A character's length in UTF-8: a loop `for c in text do` that keeps the byte offset, to `slice` the text later, wrote
  `"{c}".byteLength()`, which makes and frees a string for each character of a page (`escaped` in Render.pst; with it
  gone, a page came nearly twice as fast in one run). The sample has `utf8Size(this: Char)`. Asked: that in `Strings`, or a loop over a text that gives
  each character with its offset.
- A keyword as a name again: `Some(to)` (`to` is a keyword) is "expected a name for the variant's value, '_', or a
  variant of it", which doesn't say why `to` isn't a name; `function directive(...)` is "expected function name, found
  'directive'". The message for a keyword where a name is expected could say that it is a keyword, and offer `to_`.
- `Ok(0):` as a pattern, which #414 has, met twice more (examples/wiki/Server.pst and tools/Load.pst): reading from a
  connection is `Ok(0)` for the end, `Ok(n)` for bytes and `Err` for a failure, which is three arms by nature.
- A union written where a type is, `List[WikiLink | String]`, is "expected ']', found '|'". It has to be declared, as
  `Piece = WikiLink | String`; the message could say so.
  Decided with the user 2026-12-20: "a union is a type, it should be allowed wherever a type is allowed". `A | B` stands
  wherever a type may: parameters, results, fields, type arguments, `let`, also `this` of a routine. Two unnamed unions
  with the same variants are one type, in any order. A named union is the same type as the unnamed one with its variants
  (decided the same day): `Piece = WikiLink | String` is a name, not a type of its own; to keep two apart, `distinct`.
- In a procedure that can fail, a `case` arm can't pass on what another such procedure gave: `Err(e): return
  out.send(Failed(e))` is `E0503`, and `try out.send(...)` and `return` are two statements, which an arm of a `case`
  expression can't hold (#410). examples/wiki/Server.pst has a function `start` that gives a `Result` instead, and
  `serve` takes it apart.

2026-12-21: the union written where a type is, done: `A | B` stands wherever a type may, two unions with the same
variants are one type, a declared union is a name of the type of its variants (SPEC §4.7, E0317, E0318, E0319), and
`distinct` takes a union. Rule 6 checked: hover and `pst query type` show it (the declarations of a union without a name
are its variants'; case build.nameless-unions), completion, definition and rename find the variants in it, `pst index`
gives its text as written, the MCP tools' descriptions needed no change. Read narrowly, and to be confirmed: a generic
union has at most one variant that is a type parameter, and two generic unions that are one type with some arguments
are refused (E0318), where they could be one type in a way that the checker can't keep (its instances are by name);
a union without a name has type parameters only where a declared one has those variants (E0319). Of two declared unions
with the same variants, messages name the one read first. Follow-ups: #432, #433. Left: the other points above.

### #423 The wiki serves a page 4,500 times a second over one connection: `join` checks the UTF-8 it made, `Json.quote` makes a string of each character

library · speed · filed 2026-12-20, from the sample Wiki (#388); see #346 and #400

examples/wiki/bench.sh asks the server for a page over and over with keep-alive (`tools/Load.pst`, on the same machine,
i5-6500, a release build). Requests a second, best of three, while other builds ran (a load of 4 to 10):

| | 1 connection | 4 | 16 |
|---|---|---|---|
| `/wiki/Home`, Markdown rendered at each request | 4,500 | 5,800 | 10,400 |
| `/style.css`, only written | 12,500 | 21,000 | 27,700 |
| `/api/pages/Home`, JSON | 3,100 | 4,900 | 5,300 |

Where the time of `/wiki/Home` goes (`pst release --profile`, `perf`): rendering the HTML 39%, reading the page's file
18% (nothing is cached), md4c 11%, sending 14%, reading the request 6%, `wait` 5%. Of all of it, `rt_utf8_len` is 17%
and `rt_from_bytes` 7%, nearly all under `Strings.join`: it copies the parts into a block of its own, and then
`ofCBytes` copies that again and checks that it is UTF-8, which parts that are strings always are. The HTML of a page is
joined at each level (inlines, blocks, the page around it), so each byte is checked several times. Of `/api/pages/Home`,
`JsonCodec`'s `encode` is 29%, most of it `Json.quote`, whose `quoteInto` makes a string of each character
(`rt_char_to_str`, `rt_str_from`).

Asked: `join` (and `ofBytes` of what is known to be UTF-8, such as a text block's parts) without the second copy and
the check; `Json.quote` that copies the runs of characters that need no escape as they are.

### #424 Small things of the language, std and their messages, met while writing Edit

language · library · diagnostics · filed 2026-12-20, from the sample Edit (#388); see #394, #401, #410, #414, #419 and #422

- `Terminal` has no alternate screen. A program that takes the whole terminal (an editor, a pager, `top`) writes
  `\e[?1049h` when it starts and `\e[?1049l` at its end, so that the lines of the shell come back.
  examples/edit/Terminals.pst writes both by hand. Asked: two routines beside `clearScreen`, or an option of
  `enterRawMode`; which is the user's.
  Decided with the user 2026-12-20: two routines beside `clearScreen`, `enterAlternateScreen()` and
  `leaveAlternateScreen()` (the terminals' own name; "full screen" would say that it fills the display); on Windows the
  console's alternate buffer. Then Edit's escape codes go.
- The first character of a text: `String` has no `first`, and `text.iter().next()` is `E0341`, "'next' changes what
  is before the dot, which can't be 'this.text.iter()', which isn't a variable". `first` in examples/edit/Cells.pst is
  `for c in this.text do return c`. Asked: `first()` of a `String`, an `Option[Char]`, as a `List` has.
- `E0520` names a repair that isn't the one meant. For `procedure replay(var editor: Editor, keys: List[String])`
  called as `e.replay(keys)` it says "'replay' changes its first argument, so it can't be called with a dot; write
  'replay(var e, keys)'". What was meant, and what the guide teaches (*Calls*), is a first parameter named `this`. Met
  twice (`press` in KeyMaps.pst, `replay` in Sessions.pst); the message could offer the rename first.
- A field copied out, changed and put back: `var buffer := this.buffer`, `this.history.apply(var buffer, ...)`,
  `this.buffer := buffer`, written in the belief that `var this.buffer` can't go to a routine called on
  `this.history`. It can. While `apply` changed it, the list of 184,000 lines had two holders, so each character typed
  copied it: 6.5 ms a character on a file of 10 MB, where it costs nothing now. Nothing said so. A warning as `W0803`
  for a `var` that only copies a field and is assigned back to it, with a fix that passes `var this.buffer`, would have.
- A keyword as a name once more (#401, #410, #414, #419, #422): `let to := case span of`, the place that a motion
  reaches, is "expected variable name, found 'to'".
  Decided with the user 2026-12-20: `test`, `directive`, `unit` and `program` are words of the language only at the start
  of a line at the outer level, where a declaration begins, and names everywhere else (as `distinct` and `resource` are
  only after `=`). `to`, `then`, `do`, `pass` and the rest stay reserved, and a reserved word where a name is expected gets
  a message that says it is a word of the language, where it belongs, and offers another name.

2026-12-20, from Photos: four more, before the decision was built: `let to :=` and `let of :=`, `Some(to)` in a
pattern ("expected a name for the variant's value, '_', or a variant of it", which doesn't say that `to` is a word of
the language), and a function named `until`.

2026-12-21: the first point done, as decided: `enterAlternateScreen()` and `leaveAlternateScreen()` in `Terminal`,
beside `clearScreen()`, text to write as the others are (SPEC §14). On Windows it is the same sequence, which the console
takes for its alternate screen buffer once it processes escape sequences (`ENABLE_VIRTUAL_TERMINAL_PROCESSING`, which
`colorEnabled` and `enterRawMode` turn on); `CreateConsoleScreenBuffer` would need the program's writes to go to another
handle. examples/edit lost its escape codes; the guide says when. `pst query`, `pst lsp` and `pst mcp` checked: the two
come with the unit's other routines, and nothing had to change. Left: the other points.

2026-12-21: the second point done: `first()` and `last()` of a `String` in `Strings`, an `Option[Char]` as a `List` has;
`last` is found from the end. examples/edit/Cells.pst and `firstChar` of compiler/Resolve.pst use it; the guide and
SPEC §14 say it. Checked as above.

2026-12-21: the field copy and the keywords done. `W0821` warns of a `var` that only copies a list, map, set or record
from a field of a `var` parameter or variable, is changed, and is put back, where the routine's body itself has both
lines, nothing between them leaves or uses the field or the whole otherwise, and the copy isn't read after; the fix
drops both lines and writes the field for the copy (SPEC §6.2). `test`, `unit`, `program` and `directive` are names,
and words of the language only where a declaration begins at the outer level and not followed by `:=`, `(`, `.`,
`::` or (but for `directive`) `[` (SPEC §2.6); another keyword where a name is expected (`E0040`) says where it belongs
and offers a name, `target` for `to`. RandomPrograms gives four of its names these words. Left: `E0520`'s repair.

### #425 Edit takes 0.25 ms a key, nearly all of it making the screen: `Unicode` gives clusters as texts and measures each again

library · speed · filed 2026-12-20, from the sample Edit (#388); see #400 and #423

`examples/edit/bench.sh` types key files with `edit --keys` on a file of 10 MB (184,000 lines of words, some of them
CJK, accented or emoji, and tabs), a release build, i5-6500, best of three; the screen, 80x24, is made after each key
as on a terminal:

| Keys | ms |
|---|---|
| open and `:q` | 152 |
| `j` 10,000 times | 2,605 |
| `w` 10,000 times | 2,719 |
| 1,000 characters typed in the middle | 696 |
| `vim.tiny -es`, open and quit | 45 |

Where the time of 2,000 times `k` goes (`pst release --profile`, `perf`): making the screen 74%, of which the rows
(`Screens.rowOf`) 70%. In those: `Cells.clustersOf` 33%, which is `toGraphemes`, a string for each cluster;
`Unicode.displayWidth` 21%, which runs the rules of clusters again on the text of each cluster to measure it; and
`rt_release` 18% for those strings. `Unicode` has what such a loop needs, a cluster as its byte offsets and its width
(`Cluster` and `clusters`, both private), and its own `fit` uses it. Asked: an iterator of those clusters over a text,
exported, for editors, tables and anything that lays text out in columns.

Opening: `Files.readAll` is 61% of the 152 ms, most of it checking that the 10 MB are UTF-8 (`rt_utf8_len` 38% of all,
`rt_from_bytes` 16%), about 170 MB a second; `toLines` is the rest, a string for each line. A check that goes over a run
of ASCII several bytes at once would take most of it away, here and in `join` (#423).

### #427 Small things of the language, std, lib and the guide, met while writing Photos

language · library · docs · diagnostics · filed 2026-12-20, from the sample Photos (#388); see #394, #401, #410, #414, #419, #422 and #424

- The guide (*Values*, enums with fields) and SPEC §4.3 (the same line) show `for s in Status do if s.code = n then
  return Some(s)`, and that is `E0049`: only a call, an assignment, `try`, `return`, `break` or `continue` goes on the
  line of `do`. Written so from the guide in examples/photos/Exif.pst (`orientationOf`). Either the line or the rule;
  which is the user's.
- A pattern doesn't go down through a union in a union, where construction goes up through it. With `ImportError =
  FileError | CatalogError` and `FileError = NotAPhoto | Unreadable`, `return Err(NotAPhoto(...))` is right where an
  `ImportError` is expected, but the arm `Err(NotAPhoto(e)):` is `E0603`, "'NotAPhoto' is not a variant of
  ImportError (variants: FileError, CatalogError)"; it takes `Err(FileError(NotAPhoto(e))):`. The sample handles the
  two file errors alike, so it writes `Err(FileError(e)):` (examples/photos/Catalogs.pst, `importDirectory`), which reads
  well; but the message could name the way down, `FileError(NotAPhoto(e))`, as it knows it.
- A thumbnail made in a job or a worker: `Gtk`'s `decodePixels` decodes a whole picture from its bytes, so a photo of
  24 megapixels becomes 96 MB of `Pixels` before it can be made small. GdkPixbuf decodes a JPEG at a size
  (`gdk_pixbuf_new_from_file_at_size`, which leaves detail out in the decoder), and `GdkPixbuf` declares it, but the
  `Pixels` of a pixbuf are made by `Gtk`'s private `pixelsOf`: examples/photos/Thumbnails.pst copies it. Asked: a
  `Pixels` of a picture file at most so many pixels wide and high, beside `decodePixels`.
- `Gexiv2` reads no size of the picture (`gexiv2_metadata_get_pixel_width` and `_height`, which read the image, not the
  Exif tags that an edit leaves wrong). examples/photos/Exif.pst reads a JPEG's frame header with `Binary` for it, which
  is fine for JPEG only.
- The error of a `Result` as a value: there is `getOr` for the value but nothing for the error, so
  `Err(NotAPhoto(path: file, reason: readFacts(bytes).errorOr("")))` became a `case` with two arms
  (`hashAndFacts` in Catalogs.pst). Small; an `error()` that gives an `Option[E]` would do.

2026-12-21: the second point done, as decided: a label goes down by itself through a union that is a variant of the one
it is for, as a value goes up (SPEC §7.6): `Err(NotAPhoto(e)):` over a `Result[T, ImportError]` is
`Err(FileError(NotAPhoto(e))):`, in what it fits, covers and binds, also after `is`, with `var` and through a generic
union. Where the union has the variant itself, that is the one; where two unions on the way have it, the label is
`E0603` naming both ways written out. What a `case` leaves out (`E0602`) is named written out, `Left(B(_))`. Photos
had no label with a level written out to drop: its `Err(FileError(e)):` takes both file errors at once and stays.
Cases build.union-down (debug and release under valgrind) and check.union-down; tests/RandomPrograms.pst goes down
into `Stack` for the seeds that end in 4 or 9 and are odd. `pst lsp`, `pst mcp`, `pst query` and `pst index` checked:
hover, definition, references and completion know such a label, and nothing had to change. Still to do: the trial on a
new AI session (rule 4); the other points of this issue.

### #446 Consider: a `Matrix` in std, and whether it should have to do with the GPU

std · question · filed 2026-12-21, asked by the user

Pasthon has no arrays of more dimensions. There is `Array[Array[Real, 3], 2]`, read with `m[1][2]`, where each row is a
block of its own, and a record of one's own around one block with an `elementAt` of two numbers, for which `m[1, 2]`
works. Programs mostly compute the place in one flat list by hand, `pixels[y * width + x]`: a search on 2026-12-21 found
22 such lines (did 5, batchpad 12, lib/qrcode 3, Lumen 2). A column that is too large then silently gives an element of
the next row.

Claude proposed a type `Grid[T]` in std for it, one block with a size known when the program runs, `g[row, column]`, and a
panic outside it. The user: call it matrix, and look first at whether it should be related to what a GPU does.

To find out, before a proposal:

- **What it is for**: a table of anything (a board, a picture, the cells of a sheet), or numbers to compute with (`plus`,
  `times`, `transposed`), or both. A table of texts has no product. Are these one type or two, and which is `Matrix`?
- **The size**: known when the program runs, or in the type as `examples/lumen/Matrices.pst` has it
  (`Matrix[T, Rows, Cols]`), where the compiler refuses a wrong product. Whether one can be made from the other.
- **More than two dimensions**, and a view of a row, a column or a part without a copy.
- **The GPU**: what computing there asks of the type (one block, `Real32`, the order of rows and columns, alignment), so
  that a `Matrix` could be handed over without a copy; which way there is to a GPU on Linux and on Windows (OpenGL, Vulkan,
  OpenCL, CUDA), what is a C library that we could wrap; and what it would take to write the code that runs there in
  Pasthon. Whether that is a unit of its own that takes a `Matrix`, or changes what a `Matrix` is.
- **The processor first**: what the vector instructions of x86-64 give for a product of matrices, measured against gcc.
- Who would use it: the ports, and the samples of #388.
- **An example, from the user, 2026-12-26**: Joda-Collect (https://www.joda.org/joda-collect/). Its one collection is a `Grid`, a table of any
  values found by row and column, as Guava's `Table` but with integers for both. It comes dense and sparse, each mutable and immutable. It doesn't compute.

### #447 More of Unicode, when a program needs it: words, sentences and lines, names, look-alikes, order, direction

library · request · low · filed 2026-12-21, what #403 left

`UnicodeProperties` (#403) has the kinds, scripts, numbers, identifiers, case folding and the characters with a property.
The rest of that list waits, as decided there, until a program asks for one of them:

- the boundaries of words and sentences (UAX #29), next to `toGraphemes` of `Unicode`, and where a line may break (UAX #14);
- the name of a character and the character with a name (`GREEK SMALL LETTER ALPHA`): large, so perhaps a library;
- Script_Extensions, and confusable characters and mixed scripts (UTS #39), for checking names that strangers choose;
- the order of texts for people (UCA, UTS #10): large as well, and by language it needs CLDR. `lib/icu` is on ICU, which has
  it;
- the writing direction of characters (Bidi_Class, mirroring), for drawing text without a library that does it.

`tools/UnicodeTables.pst` reads the files of the Unicode Character Database; each of these needs others of them, and UTS #39
and UTS #10 have files outside it.

### #483 After the next release: `W0815` for resource records, and `self: File` in std

compiler · std · cleanup · filed 2026-12-25, from #328

`W0815` still says nothing of a needless `ref` to a resource record, as v0.21 refuses `self: File` (`E1103`) and builds the compiler with `Files`.
Tried by leaving out the exception in `refRoutine` (compiler/Typecheck.pst): 76 in std (`Files` 14, `Net` 20, `Signals` 2, each also in its Windows
file; `Terminal` 3, `Workers` 1). To look at then:

- A `ref File` is an `InStream` or `OutStream` only by a `read` or `write` that takes the `ref`. For a unit checked alone the warning said to change
  `Net`'s `read`, after which a `ref Connection` was no `InStream`, and `write` of examples/vault/SafeFiles.pst. Either a routine that
  a trait could ask for keeps its `ref`, or a `ref R` satisfies a trait by a routine of `R`.
- The two files of a platform unit need the same `self`: `RawMode` and `Signals` change it on one platform only.

### #487 The compiler's keywords, for programs and tools

compiler, library · request · filed 2026-12-26, from the user, by Claude while bringing Lindeboom to v0.21

The keywords are in three lists, kept apart by hand: the compiler's table in `compiler/Tokens.pst`, which the lexer uses;
`Keywords` of `lib/pasthonsource`, behind `isKeyword`; and Lindeboom's own in its `Identifiers`, which in v0.21 lacked `enum`
and `self` and still had `wrapper` and `ensures`. Each release that adds or drops one has to find the copies. `PasthonSource`
also mixes in `program`, `unit`, `test` and `directive`, which are keywords only where a declaration starts (#460): its list
means "can't name a declaration", which is another question.

Asked for: the compiler gives a program its table, as a constant in `System` filled from the same place as the lexer's, so that
`PasthonSource`, Lindeboom and every code generator read it and match the compiler they are built with, which is the one their
code is for. Beside it, in constants of their own, the former keywords (`this`, `This`, with `W0823`) and the words that are
keywords only where a declaration starts. For tools that aren't Pasthon programs (an editor's highlighting, a tree-sitter
grammar), the same list from `pst query`, such as `pst query keywords`.

### #489 An HTTP server for services

library · design · high priority · filed 2026-12-26, from #56

There is no HTTP server in lib. #96 was closed as a duplicate of #56, and #309 is about the client and leaves serving to #56. A
program copies `Requests.pst` and `Responses.pst` of examples/wiki and writes its own loop. The trial service of docs/backend.md
did so; its first loop had a fault that every such loop will have: four clients that each sent half a request kept
all four workers busy, and the next one waited 4.8 s.

What a backend needs, for the design that the user makes with Claude (no form is proposed here):

- A request is read whole before it takes a worker; a silent connection costs no thread.
- Bodies in chunks, both ways, and large bodies in pieces.
- Safe defaults for the size of head and body, for times, and for the number of connections.
- Every status and header; the client's address from proxies that the program names.
- Handlers on workers that keep something of their own, such as a database connection.
- Something around each request, for tokens, logs, metrics and a request's number.
- A stop that finishes what runs, within a set time.
- Handlers that can be tested without a socket.
- Routes as directives, with the tool that reads them, as `Routes.pst` and `tools/RouteTable.pst` of the Wiki.

Not needed first: TLS and HTTP/2, which a proxy in front does. docs/backend.md says why our own code on `Net` is recommended over
libmicrohttpd and h2o, and that nghttp2 fits on `Net` later.

Decided with the user, 2026-12-26: designed together with `Http` (#309), in one session: our own HTTP/1.1 on `Net`, with a proxy in front for TLS.

Decided with the user, 2026-12-26: **blocked by #505**, as `Http` (#309) is, with which it is designed.

### #490 `JsonCodec`: an error names its field, and all errors come at once

library · request · medium priority · filed 2026-12-26, from #56

`decode[NewPurchase]` of `{"item":1,"count":"x"}` gives `expected '"' at offset 8`. A missing field is named (`the field 'count' is
missing at offset 14`), a wrong type isn't, and only the first error is given. The client of an API needs to know which field is wrong,
and a form shows an error beside each field.

Asked:

- The path of the field in each error of a type or a codec of one's own: `items[2].price: 'x' is no amount`.
- A way to get all errors of a text as a list of path and message, so that a service can answer 400 with them. An error of the syntax
  still ends the reading.
- No cost for a text that is right: the path is only made when something is wrong. (Not the places of values, which #412 declined.)
- Codecs for `Decimal`, `Instant` and `LocalDate`, so that not each program has its own `Amount` and `Day`, as Ledger and the trial
  have. To decide with it: a `Decimal` as a JSON text or a number.

### #491 `Log` and `Metrics`: what a running service tells

library · request · medium priority · filed 2026-12-26, from #56

A service writes its log as one JSON object per line, for the program that collects it, and gives numbers to Prometheus. Both are
written by hand now, 40 lines in the trial. `Display` has `logLine`, for people at a terminal, without fields.

Asked, two units:

- `Log`: a level, a message and named fields; JSON lines, or readable lines at a terminal; a lowest level that is set at the start.
  From any job or worker, and from libraries. Fields that belong to a request, such as its number, are in each line written for it.
- `Metrics`: counters, gauges and histograms with labels, that any job or worker adds to, and their text for Prometheus.

The question to solve first: threads share nothing and there are no global variables, so where do the lowest level and the counters
live? In the trial the workers send messages to the main thread, which counts. That works, but a library
that wants to count something has to be given a `Sender`. `writeln` keeps lines whole with four jobs at once (tried, 8,000 lines).

### #492 Settings as a record, from a file and the environment

library · request · medium priority · filed 2026-12-26, from #56

A service has its settings in a file and gets some from environment variables, above all secrets and addresses. Each program reads them by
hand with `Toml` and `Env`: the trial took 32 lines for five settings, and stops at the first that is wrong.

Asked: a record marked for `Reflect` is filled from a TOML file and then from the environment, whose variables go first. The name of a
variable follows from the field (`SHOP_DATABASE_URL` for `database.url`). At the start, all errors at once: a key that the record doesn't have, a missing
one without a default, a wrong type. A secret is read from the file that a variable names, and is of a type that writes itself as `***`.
A tool or `--help` lists the settings from the doc comments of the fields. It needs a `Decoder` for TOML, which `Reflect` lacks.

### #496 A program with a window on Windows: no console, a manifest, an icon

tooling · request · medium priority · filed 2026-12-26, from #57; needed by widgetlink's display server for Windows (its issue 099)

`Pe` writes each `.exe` as a console program (`SubsystemConsole`), so one that has a window gets a black console window too when it is started from the desktop. The
image has no resources either: without a manifest Windows gives a program the old look of its widgets and scales its window up blurred on a sharp screen,
and there is no icon and no version to see in the Explorer.

Asked for: a way for a program to say that it has a window, the subsystem for that, and a `.rsrc` section with the manifest, an icon and the version. How it says
so is a question of design for the user: directives before `program`, as `linkStatic` is, are the first thought, and macOS, Android and iOS will ask for the same
facts (name, icon, version) later. Where a panic is written when there is no console is part of it.

### #497 Calling a function that C gives: function pointers in C records

language · request · medium priority · filed 2026-12-26, from #57

A function field of a C record can be set, for C to call, but never read (`E0907`), and C can't give a function in any other way (SPEC §10.3). So what C offers
as a table of functions is out of reach: JNI, through which a program reaches everything on Android; COM on Windows (WebView2, Direct2D); what `dlsym` finds, which
plugins (#139) would need. The only way around it is a C library in between.

Asked for: that an `unsafe` routine can call such a function, with the convention of the target, as a routine of an `external` block. It isn't a Pasthon function value,
which has a block with captures behind it, so either it gets a type of its own, or only the call `deref(table).release(p)` is allowed. A null pointer there has to panic.
Discuss the form with the user before writing.

### #498 The runtime in Pasthon instead of in instructions

code generator · request · medium priority · filed 2026-12-26, from #57; before any second processor

The runtime (counts, memory, lists, strings, equality, hashes, threads, the leak report) is written in `Emit` as x86-64 instructions: 74 routines in 4,369 lines,
2,892 of which give an instruction. That is twice `Machine` and `X86` together. arm64 (macOS, phones, Linux) and WebAssembly would each need all of it again, while the
code of programs already goes through the IR, which knows no processor.

Asked for: the runtime as `unsafe` Pasthon on pointers, which nothing counts, compiled through the IR with the program, and only what is used. It is worth it without a second
processor too: less code, the checkers of the IR and of the registers on it, and one text for Linux and Windows.

- Routine by routine; those with loops and text first (`rt_real_to_str`, `rt_leak`, `rt_deadlock`, `rt_eq`, `rt_hash`), the hot ones last.
- Measured each time: `rt_release` is 15% of the compiler's own time (#346). It also keeps the caller's registers, which a Pasthon routine doesn't. A routine that gets slower stays
  as it is for x86-64, beside one in Pasthon for the other targets.
- Numbers as text go through C's `snprintf` and `strtod`. In a browser there is no C library, so in the end those are Pasthon as well.
- The compiler's own code for it may only use what the latest release supports.

### #499 Building for WebAssembly

compiler · library · request · low priority until the runtime is in Pasthon · filed 2026-12-26, from #57

A program for a browser runs on every device, without a store, a signature or an account, and can be tried on Linux. `--target web` would write a `.wasm`, a small `.js` and an `.html`.

- **The writer:** from the IR to WebAssembly. It has variables of its own, so `Registers` isn't needed; blocks go back into `loop` and `if`, which is possible as the language has
  no `goto`. A variable whose address is taken goes on a stack in memory. The garbage collector of WebAssembly isn't needed.
- **C calls** become imports. An `external` block names the module for the target.
- **std:** the units that docs/platforms.md gives a system without files, processes and sockets, which has no column for a browser yet.
- **Workers:** each a Web Worker with a copy of the program and memory of its own, whose messages are copied. Waiting in it is by JSPI (Chrome 137, Firefox 153, Safari 27). To be tried
  first, as it decides whether `Workers` can keep its interface.
- **The screen:** widgetlink's page (its issue 100) as the display.

A page can show a program that runs elsewhere without this, so this is only for programs that run in the page itself. It needn't come before arm64 (#500).

### #500 Building for arm64: Linux first, then macOS

compiler · library · request · low priority until the runtime is in Pasthon · filed 2026-12-26, from #57

arm64 is what macOS, iOS, Android phones and small Linux computers have; macOS 27 is the last to run x86-64 programs fully. #34 left it out as it needs a second code generator.

1. **Linux arm64:** an arm64 `Machine` beside today's, the registers and the C convention (AAPCS64) as tables per target, and `Elf` and `Link` for it. `Compare` in the IR has a condition number of
   `X86` today, and `CFunction` names x86-64's registers. It needs no new system, and CI can have arm64 Linux.
2. **macOS:** a `Mach-O` unit beside `Elf` and `Pe`, the simple signature without which arm64 Macs start nothing, Apple's rule for `...` (always on the stack), and std's platform files.
   Declaring `objc_msgSend` once for each form passes `pst check --target macos`, so AppKit needs nothing new from the language.
3. **The screen:** a display server of widgetlink on AppKit, which is widgetlink's work.

Architectures in the names of platform files (`X.linux-arm64.pst`) were named in #34, and are only to be added if a unit needs them.

### #503 Investigate: formal verification of Pasthon

language · compiler · design · low priority · filed 2026-12-26, from the user

To consider: where a proof could take the place of a test, and what it would cost. "Verification of Pasthon" can mean four things, which don't need each other:

1. **Programs.** The compiler proves that a `requires` or an `assert` always holds, or that an index is in bounds, as SPARK does for Ada and Dafny for its own language. Pasthon has `requires` (SPEC §6.5), but
   nothing that says what a routine gives back (`ensures`) or what stays true in a loop. To find out: how much can be proved without new words in the language; whether an SMT solver such as Z3 is needed; and
   what a proof gives beside safety, as a release build could leave out the bounds checks that were proved.
2. **The compiler.** That the executable does what the source says. CompCert proved a C compiler, which is a very large work. The smaller way is to check each result: the IR has a checker of its rules
   (docs/ir-design.md), and one that compares the code before and after a pass would go further (translation validation).
3. **The language.** Its rules on paper: that a program without `unsafe` can't read freed memory, that counts come out right, and that values sent to another thread are never shared. SPEC says so in words. A small
   model of the core would show whether the rules have a hole.
4. **The runtime's threads.** Channels, jobs, stopping and the deadlock report are small and hard to test. A model of them in a tool such as TLA+ can go through every order of events.

What is there now: `requires` and `assert`, checked while running; the checkers of the IR and of the registers; `tests/RandomPrograms.pst`; and the test cases.

As outcome: which of the four is worth doing, judged by bugs that were really made here (the closed issues show which kind each was, and which of the four would have found it), a small trial of the best one, and
issues for what follows. No prover or model checker is installed on this machine: ask before one is.

The user, 2026-12-26: all four interest them, so the investigation looks at each.

2026-12-26, the user asks whether `defer` can be verified. Yes, and it is a good first case, now that it is a list (#493, docs/calm.md): each `defer` that is reached is done exactly once, the
last first, while its variables are still there. Two ways, which add to each other: a small model of the list with blocks, `return`, panics and `halt`, proven for every program; and a check of
each program that is compiled, that each way out of a block takes off the list what was put on it, as the checker of the IR does for owned values. The second first: it finds faults in
the compiler too. For `destroy` the trial has such a check: that each owned value is where the table says. It finds the fault that crashed the compiler on `halt`.

### #505 Investigate: how a modern network stack is designed, with a fresh view

library · design · medium priority · filed 2026-12-26, from the user

To shop around: which designs of networking are the best now, from sockets up to HTTP and beyond, and what makes them good. **What Pasthon has today is left out of it**, by the user's wish: not `Net`, `Curl`, `Sources`
or `Workers`, not what was decided for `Http` (#309) and serving (#489), and not what would be easy to build. The report says what a language would do that starts today. Only a later step compares that with
Pasthon.

Where to look (a start, not a limit; each is to be read at its source and not told from memory):

- **Clients:** OkHttp with Okio; Java's own `HttpClient`; Rust's `reqwest` and `hyper`; .NET's `HttpClient`; Swift's `URLSession`; Ktor; Elixir's Finch and Mint; curl.
- **Servers:** Go's `net/http`; .NET's Kestrel; Rust's `axum` on `tower`; Netty; Erlang's Cowboy; Caddy, for certificates that need no setup.
- **Below HTTP:** Apple's Network framework and the IETF's Transport Services, where a program says what it needs and not which socket; SwiftNIO; .NET's Pipelines; Zig's `Io` that is passed along; io_uring; `rustls`.
- **Protocols:** HTTP/2 and HTTP/3, QUIC, WebSocket, WebTransport, server-sent events, gRPC and Connect, Cap'n Proto.

Questions for each:

- What is the smallest program, for a client and for a server? What does it do right without being asked (time limits, TLS, more than one address, reuse of connections, compression)?
- How does it wait, stop and give up: threads, tasks, callbacks? How does a time limit or a stop reach everything below it?
- How do bytes flow, and who waits when one side is slow? How often are they copied?
- Where do logging, tokens, retries and caching go? Is that one idea for client and server?
- Is the protocol apart from the reading and writing ("sans I/O"), so that it can be tested without a network?
- How are errors told: what may be tried again, and what not?
- How is it tested, and what do its own makers and users regret?

As outcome: a report in `docs/`, first the handful of ideas that come back in the best designs and those that were tried and left, then the designs one by one, and last a sketch of the stack one would design today, in layers. No
issues for Pasthon are made from it before the user has read it.

Decided with the user, 2026-12-26: the design of `Http` (#309) and of serving (#489) waits for this.

2026-12-26: the report is there (an agent, without a look at Pasthon): docs/network-stacks.md. Five ideas come back in the best designs, and it ends with ten open choices for the user. This stays open, and `Http` blocked, until the
user has read it.

### #522 Split `Typecheck.pst`, as docs/compiler-units.md proposes

compiler · request · filed 2026-12-27, from #514

**Decided by the user, 2026-12-27: all three steps**, after the crash of #528 is repaired. Step 1 with the fourth unit that the review proposes (#531).

Asked of the user: whether to do it, and how far. Claude's advice is step 1 (`NeedlessRefs`, `Resources`, `Exposure`) and step 2 (`CheckTypes`), and then to look whether it helped before step 3, which cuts the circle of
types and expressions in two. The review of the architecture, which the user wanted first, is done: the cuts are right, with two additions (#531).

### #524 The wrappers of C libraries have what the C library has, and no more

lib · cleanup · filed 2026-12-27, from #523

The rule is the user's, 2026-12-27, for all libraries that wrap a C library; it is in docs/spec.md §14.1. An agent read all wrappers in lib/ for what breaks it.

**Done 2026-12-27.** The user decided: "proactively donate code to the projects depending on the code we will cut, then cut it. They will figure it out."

- Out of `Gtk`: `completingEntry` (#127, #187, #467), the fixed rows and badges of `listBox`, `overlay(window)` with `setHole` (#130), the placeholder (#186) and the length limit (#170) of a `textArea`, and `rowPointer` (#134). In: a `listBox`
  that takes any widget as a row, `overlay(content)` with `putOver`, `setInputShape`, `trackFocus`, `frame`, `maxHeight` of a `scroller`, and a `Click` of an `entry`.
- Out of `Cairo`: `filterColors`, `blur`, `textAlongPath` (#121) and `drawHaloText`. In: `s.pixels()`.
- Out of `Gumbo` and `Md4c`: `toPango` (#172, #136).
- `Geos` has a `Geometry` of GEOS itself, made of coordinates or read from WKT, in place of a reader and writer of our own; `makeValid` is a call of its own.
- The old code, made of what the libraries offer, is in `donated/` of did (nine units) and dungeonvillage (one), each with a README. It isn't committed there. In a scratch copy of did with all of it put in, its unit tests of the changed
  files pass and its edit script gives what is expected. Real clicks weren't tried: the hole of the curtain, and a click in the list of a combobox.
- docs/renames-v0.23.md says what goes and what there is in its place.

**Decided by the user, 2026-12-27**, of the doubtful ones below. Programs that lose something get the old code, as before:

- `setTint` and `setBackground`: a routine that gives a widget any CSS style in their place.
- `windowKeys` gives all keys, also while a text has the focus. `askText` goes.
- The `simulate...` routines move to a unit `GtkTest`, and `Gtk` gets a `click`.
- `overlaySurface`: a routine that sets any of cairo's operators in its place.

The others in the list stay as they are.

Doubtful, as they were found:

- `Gtk`: `setTint` and `setBackground` (each one CSS rule of ours; GTK's part is a style for a widget), `windowKeys` (silent while a text has the focus), the fixed looks of `textArea`,
  `scrollEvents` (two things in one), `askText` (a dialog of our own, no uses), the answers that `confirm`, `ask` and `askText` give off screen, and the `simulate...` routines, which could be a unit `GtkTest`; did
  presses its own buttons with `simulateClick`, so it needs a `click` then.
- `Cairo`: `overlaySurface` (one operator of the many that cairo has). `SvgPath` is no part of cairo, and stands in its directory.
- `LibXml2`: `findAll` and `findFirst`, after Beautiful Soup, work on an `Element` of `Xml` and fit there.
- `Md4c`: `decodeEntity` and `toPlainText` are exported without uses.

`Curl`, `Icu`, `Pcre2`, `Sqlite`, `LibArchive`, `Gexiv2`, `GeoClue`, `Glib` with `GObject` and `Gio`, `Gdk`, `GdkPixbuf`, `Rsvg` and `Collation` follow the rule.

### #526 A REPL: an interactive shell to try out Pasthon

tooling · request · filed 2026-12-27, asked by the user

A simple shell in which people write small programs and see at once what they do, to try out the syntax. Lisp implementations have one. It is usually called a REPL (read, evaluate, print, loop), as the user said, so that is the word here. There is none now: the
smallest try is a file with `program` and `uses`, and `pst run`.

Ideas by Claude, nothing is decided:

- **What it does.** `pst repl` gives a prompt. An expression shows its value and its type; a statement is done; `let`, `var`, `type` and routines stay for the lines after it. No `program` line is
  needed, and a name of a standard unit adds its `uses` by itself, as the compiler knows already which unit has a name. An error shows as `pst check` shows it, with the repair, and what was there before stays.
- **Blocks.** A line that opens a block goes on until an empty line, with the indentation filled in.
- **Commands** for what isn't Pasthon: show the program so far, save it as a file, take back the last line, begin anew, look something up (`pst query`), stop.

How it could work:

1. **Compile the whole again for each line.** The shell keeps a program and runs it. That is simple, and fast enough: a program of a few lines is compiled and run in 0.08 s. But each line does all lines before it again: their
   output has to be left out, and a file that was written is written again, the time and random numbers differ, and input is asked again.
2. **Keep the process, and add code to it.** Each line is compiled to code that is loaded into a running process, which keeps the variables. Nothing is done twice, but the compiler has to write code that can be loaded, and
   a type that is declared anew needs a rule. Near to what plugins need (#139).
3. **An interpreter** of the IR or the tree. Nothing is done twice, but it is a second way to run a program, which can differ from the first; calls of C are hard.

Claude's advice: begin with 1, as it needs nothing new from the compiler, and do only the new line where that can be seen to be enough: a line without `var`, files or input in what stands before it is the common case when trying
out syntax. To decide first: whether doing earlier lines again is acceptable.

**Decided by the user, 2026-12-27:** way 2, each line runs once, and it is built together with plugins (#139), which need the loading of code too.

To be used by people, so it is tried by people: the user first. Line editing with history isn't in std; `Prompts` has the parts for a line of text.

### #527 What the eight programs show: what Pasthon lacks, and what nobody finds

language · library · docs · filed 2026-12-27, from the review `programs` (docs/reviews.md), done by an agent; the main counts were done again

Some 185,000 lines in did, lindeboom, batchpad, deflower, dungeonvillage, telegram_downloader, widgetlink and tweedehands-zoeker. "Programs" says in how many of them. The user said yes to the guide, the five routines and the warnings on 2026-12-27; what is done stands at the end.

**It is there, and nobody finds it.** The guide doesn't name it:

- **Reading JSON of which the form isn't known**: `j.field(k).string().getOr("")`, `integer`, `real`, `boolean`, `items`. Three programs made about 50 small routines for it, did about 40 of those. The guide names only `case` on the variants.
- **Bytes to standard output**: `stdout().writeBytes(bytes)`. batchpad does it with C's `write`; it and lindeboom open `/dev/stdin` as a file for the input. The guide names only `stdin()`.
- **`Binary`**, for whole numbers in bytes, in both orders: 13 routines in 2 programs.

**It isn't there:**

| What | Programs | Places | Proposed |
|---|---|---|---|
| The rest of a text or list, `s.slice(n, s.byteLength())` | 7 | 107 | `stop` gets a default |
| Whether a text has another in it, `s.find(x) is Some(_)` | 6 | 210 | `s.contains(x)`. On 2026-12-23 the user agreed to only a message (#458), as `in` asks it already; but `in` doesn't work on a text |
| A number kept between two bounds, `min(max(...))` or a routine for it | 5 | 65 | a routine, such as `x.clamp(low, high: h)` |
| Characters to a text, `(for c in cs do "{c}").join()` | 4 | 9 | `join` of a `List[Char]`; `s.take(n).collect()` gives such a list |
| Whether a program is on the `PATH` | 3 | 4 | `findProgram(name): Option[Path]`, mostly for a test that needs one |
| An object of JSON from pairs | 3 | 12 routines | a shorter maker; its form is to be thought of |
| Hexadecimal digits in small letters | 2 | 5 | #410 asks this |

**The compiler could say it**, with a warning and a fix:

- `for i := 0 to xs.length() - 1` where `i` only stands in `xs[i]`. **Wrong count**: not 97 places but 6. The script missed an `i` inside a text (`"{if i < n ...}"`) and items passed with `var`.
- `if not (k in m) then m[k] := []`: 32 places or more in 4 programs, and `putIfAbsent`, which the guide names, isn't used at all.

**To decide by the user:** a routine that takes a type of the program first is mostly written without `self`, so it is called as `f(x)`: some 4,900 against 490. The guide asks for `self` and the dot. dungeonvillage, the newest, does it nearly
always (421 of 474), so new programs follow the guide; most others are older or ports. Leave it, or make a fix that rewrites it when asked.

**Not used by any program**, without a sign that something is wrong: `JsonCodec` with `Reflect` (four programs use `Json`; perhaps as it needs a tool of the checkout, to ask them), `resource record`, `Weak`, `lend`, `frozen let`,
`SortedMaps`, `Deques`, `PriorityQueues`, `Numbers`, `Csv`, `XmlCodec`, `LibArchive`. `calm` isn't in a release yet.

**Done 2026-12-27:**

- The guide names the routines of `Json` with an example, `stdin()` and `stdout()` for bytes, and `Binary`.
- `s.contains(part)` and `x.clamp(low, high: h)` in `System`, `slice(start)` of a `String` and a `List`, `join` of a `List[Char]`, `findProgram(name)` in `Processes`. `contains` stands in `System` as the language
  asks it there of every type; `part in s` still isn't there, and its message names `contains`. Our own code uses them, in some 230 places.
- Warning `W0826` with a fix for `putIfAbsent`: did has 14 places, deflower 10, widgetlink 1. Not where making the value costs something, as `putIfAbsent` always makes it. Case `check.put-if-absent`.
- No warning for the counting loop: it was written and tried, and named 1 place in did, for some 140 lines in the type checker. In the other loops an item is changed or passed with `var`, which needs the index.
- Completion, `pst query` and the fixes know the new things without a change.

**Open:** a maker for JSON objects, `self` in the older programs, and the trial with an AI that doesn't know the new routines (rule 4 of docs/language-changes.md).

### #528 A crash: a `var` label and an index that reads the same subject, both passed with `var`

compiler · bug · high priority · filed 2026-12-27, from the review `architecture` (#531); tried again by hand

A valid program ends with a segmentation fault, in debug and release builds:

    case a.opt of
        Some(var n): join(var n.text, var a.xs[size(a)])   { size reads a.opt }

`n.text` is moved out for the call (docs/spec.md §6.3), and then `size(a)` reads it. `movable` in `Layout.pst` has to refuse the move when another place reads the variable, but it counts the uses of `n`, and the index
names `a`. That `n` is a place inside `a.opt` stands in `Env.inPlace`. The checker's `placePath` and `rootOf` in `Lower.pst` follow it; `movable`, `countUses` and `placePath` in `Layout.pst` don't. With the index in a `let`
first, or with a plain field in place of the label, it is right.

To do: let these three follow `inPlace`, with a case, and this form in the random programs.

### #529 Completion offers local names of a block that has ended

compiler · bug · filed 2026-12-27, from the review `architecture` (#531); tried again by hand

`names` in `Lsp.pst` offers each local that is defined earlier in the routine, also a `let` inside an `if` that has ended. `Resolve` knows the scopes, but doesn't keep where each ends. To do: keep it, and use it here.

### #530 `pst check` and the editor don't report a wrong name in `linkStatic`

compiler · bug · filed 2026-12-27, from the review `architecture` (#531); tried again by hand

`linkStatic(["nosuch"])` passes `pst check`, and `pst build` gives `E0818`: `Emit.pst` finds it, while the names in the `external` blocks are known once the units are read. The same holds for its `E0826`, a list that isn't
written out. To do: both in the checker, with the other directives. `E0830`, `E0991` and `E0992` need the files of the libraries, and stay in the build.

### #531 What the review of the compiler's architecture found

compiler · cleanup · filed 2026-12-27, from the review `architecture` (docs/reviews.md), done by an agent at ad9849af

The design is sound: the steps go one way, and the tools share one front end. The three bugs are #528, #529 and #530. The rest:

- **Which place an expression names, and what overlaps it**, is worked out in the checker and again in `Layout.pst`. #528 and #345 both come from the two that differ. Proposed: one home for these rules.
- **What a `case` label names** is worked out in `labelHead` (`Typecheck.pst`) and `labelHeadOf` (`Layout.pst`). No program is known where they differ. Proposed: share it.
- **Names of std in the compiler**: `Deques`, `PriorityQueues` and `SortedMaps` for the report of leaks and `Sender` of `Workers` in `Layout.pst`, and in `Emit.pst` the routines that mean that a program has threads. A new
  one is missed without a word. A directive of `System` could say it, which is a question of language design. The user wants to see a design first (2026-12-27): build nothing before that.
- **Documents**: the numbers of lines in docs/ir-design.md are old, docs/spec.md §15.2 names only the ELF file as output, and the comment of `Layout.pst` says that nothing there writes code, but `callFrom` does.
- Doubtful: `pst check --target windows` says nothing of a call that has no library on Windows, as the spec says; and `Machine.pst` skips each routine whose name starts with `Worker` for the switch `PST_CALM=faults`.

**On #522**: the cuts of docs/compiler-units.md are right. Two additions: step 1 can take a fourth unit with the advice on forms and needless copies, some 940 lines by a rough count, which would run after a routine is
checked; and step 3 is worth the most, as the types' side is nearly all that the backend and the tools ask of the checker.

## Closed

### #525 `LibSecret`: `lookup` gives `None` when the keyring fails

lib · bug · filed 2026-12-27, from the scan for #524 · closed 2026-12-27

`lookup(schema, key, value)` gives an `Option[String]`. When libsecret fails, as with a locked keyring or without a service, it frees the error and gives `None`, as if there is no such secret. `store` and `clear` give an `Err`.
It should be a `Result[Option[String], String]`. That breaks its callers, so it needs a migration note.

**Done**, with the user's yes. The test in the unit asks it with and without a keyring. docs/renames-v0.23.md has the note.

### #521 `W0825` an error, once no program in use has the old form

cleanup · filed 2026-12-27, from #504 · closed 2026-12-27

The parts of a `for` expression have a comma between them since v0.22 (#488); a `for` in its place was `W0825`. No program has it any more: did and batchpad wrote the
comma on 2026-12-27, and a search of the source of those on older releases finds none.

**Done**, with the user's yes: it is `E0056`, from the parser, with the same fix. docs/renames-v0.23.md tells it. Case `check.for-parts`.

### #523 Gtk: a pop-up under any widget, and the cursor and selection of a text field (for a list of suggestions in did)

lib · request · high priority · filed 2026-12-27, from did (its #122) · closed 2026-12-27

iD's changeset editor hangs its combobox on the comment's `textarea` (changeset_editor.js: `uiCombobox(context, 'comment')`
on `.form-field-comment textarea`): the user's recent changeset comments are offered as one types, filtered and completed
inline as in any other combobox. did ports combobox.js on `completingEntry` (`setSuggestions`, the `Highlight`, `Commit`,
`Click` and `Cancel` events), but the comment is a `textArea` (several lines, wrapped), and there is nothing like it for one:
did offers the comments in a popover button under the field for now.

Asked for: the list of `completingEntry` for a `textArea`, with the same routines and events (`setSuggestions` with
`complete:` and `open:`, the selection of a completed part), the list under the area. Or a parameter of `completingEntry`
that makes it several lines high and wraps. A test as that of `completingEntry`, with a text of more than one line.

Changed 2026-12-27, by the user's rule that a wrapper has what the C library has (docs/spec.md §14.1, #524): `Gtk` doesn't get a completing `textArea`. It gets what a program
needs to make one, and did makes iD's list in its own code:

- a popover on any widget (`GtkPopover`), which the program opens and closes, and which can leave the focus where it is;
- the cursor and the selection of an `entry` and a `textArea`, to read and to set;
- `entryKeys` and `blockKeys` for a `textArea` too, if they don't work there yet.
- an event for each change of the text of a `textArea` (`changed` of `GtkTextBuffer`): it gives a `Commit` only when the focus leaves, and a `Key` for Ctrl+Enter;
- an event for a click in a `textArea`.

The last two are from did, 2026-12-27, which compared iD's `combobox.js` with `Gtk` and says that this is all it needs. did agrees with this and with #524, with a migration note first.

Done 2026-12-27: `popover` (`open`, `close`, `isOpen`, `Closed`), `selection` and `setSelection` with a `TextSelection`, `entryKeys` and `blockKeys` for a `textArea`, and its `Change` and
`Click`. One part more than asked: `setFocusable`, GTK's `can_focus`. Tried with real clicks and keys on a shown window: without it a click on a row takes the focus from the text, which then
gives its `Commit`.

### #494 `linkStatic` fails for `sqlite3` and `crypto`: `E0992`, a panic of the compiler, and an executable that doesn't start

tooling · bug · medium priority · filed 2026-12-26, from #56 · closed 2026-12-27

Tried with the archives of Ubuntu 24.04 (SQLite, OpenSSL 3.0.13):

1. `linkStatic(["sqlite3"])`, which docs/spec.md §10.1 has as its example, in a program that uses `Sqlite`: `E0992`, `libsqlite3.a(func.o) needs the
   address of 'trunc' from a shared library in its data`. #190 was the same with `malloc` in libxml2, and was closed because its program
   no longer needed it.
2. `linkStatic(["crypto"])` in a program that calls `PKCS5_PBKDF2_HMAC`: the compiler panics, `P0008: missing map key at Link.pst:477`,
   where a stub's name isn't in `got`.
3. `linkStatic(["crypto"])` in a program that calls only `OPENSSL_cleanse`: it builds, and then says `undefined symbol: _GLOBAL_OFFSET_TABLE_`.

Asked: the address of a shared library's function in an archive's data, through a relocation for the loader; and for 2 and 3 a program that
works, or an error of the compiler. A service in one file is easier to deliver, but an image can carry the `.so` files, so this comes last.

Decided by the user, 2026-12-27: both must work, `sqlite3` and `crypto`. A clear error for `crypto` isn't enough; the issue stays open until it works.

Done 2026-12-27: both work, in a debug and in a release build, and so does `ssl`. Tried with a query with functions of libm, a key from a password compared with another
implementation, random bytes, an RSA key and a TLS context. What was missing: relocations for the loader in the data; the names that a linker makes itself; weak names; `libm` and
`libc_nonshared.a` (`atexit`); and the `.init` code of `crypto`. One more fault came out, for every static library: the linked part began at a multiple of 16, also when its constants
need 32 or more, so a program could crash depending on its size.

### #390 `XmlCodec` can't read an element that has an attribute and text: `<Amt Ccy="EUR">61.15</Amt>`

library · shortcoming · filed 2026-12-20, from the sample Ledger (#388) · closed 2026-12-27

A record is an element whose fields are attributes or child elements, and a text is an element without attributes. An
element with both, which XML formats have for a number with its unit (CAMT.053's `Amt` with `Ccy`, the `<price
currency="EUR">` of many others), fits neither:

- as a record with `xmlAttribute` for `Ccy`, `nextField` meets the text: `text '61.15' among the fields`;
- as a `String` or a type with an own `decode` that calls `readString`, the text is read and the attribute stays behind in
  the decoder. The next `nextField` of the record around it gives `Ccy` as a field of that record: `no field 'Ccy' in this
  record`, which blames the wrong element, or with `skipUnknown` it is passed over without a word.

Ledger reads the amount as text with `skipUnknown`, and takes the currency from the account of the statement
(`parseCamtStatement` in examples/ledger/Statements.pst), which is wrong for a statement with entries in another currency.
Asked: a mark for the field that is the text of its element, beside `xmlAttribute` and `xmlName`, such as
`xmlText[Amount, Decimal]((a) => a.value)`; the name is the user's to choose. And `readString` on an element with
attributes that nobody read should say so, naming the element, unless `skipUnknown`.

Decided by the user, 2026-12-27, from options that Claude gave: the mark is `xmlText`; and an element read as text whose attribute nobody read is an error that names the element and the attribute, unless `skipUnknown`.

Done 2026-12-27, as decided. Text before a child element of such a record is an error; space there isn't. Ledger reads the currency of each amount now.

### #514 Investigate: `Typecheck.pst` and `Lower.pst` in smaller units

compiler · investigation · medium priority · filed 2026-12-26, proposed by Claude, agreed by the user · closed 2026-12-27: investigated

`compiler/Typecheck.pst` has 13,933 lines and `compiler/Lower.pst` 8,075; together they are 40% of the compiler. The user asked whether agents that each work on one part of the
code could focus better. A language change goes through most parts of the compiler, so the work stays divided by issue; but smaller units, each with one task, help
whoever works on it, and make it easier to see what a change can break.

To find out, before anything is moved:

- Which parts can stand on their own. Both files have headed sections, which are a start: in `Typecheck.pst` for example "directives", "resources", "`value()` after a check", "what the
  variants of a union share", "traits" and "a `ref` that isn't needed"; in `Lower.pst` "conditions", "unions", "text", "calls" and "C's memory".
- What each of them needs of the others, and what to do where two call each other: the checker of expressions calls itself through almost every form.
- What has to be exported for it, and whether that stays small. A split that exports most of the state of `TC` or `Lowering` gains little.
- Which checks between the parts are worth having, as the checker of the IR is between `Lower` and `Machine`.
- What it does to the time of a build.

The result is a proposal: the units, the order to split them off in, and what stays together. Only routines move; what they do stays the same, so the compiler that is built has to give
the same programs, byte for byte. Not at the same time as #493, which changes `Lower.pst` a lot.

The proposal is in docs/compiler-units.md, 2026-12-27: `Typecheck.pst` in five units, by three steps of which the first two are plain moves; `Lower.pst` as it is. The user hasn't decided yet; the work is #522.

### #504 After the next release: the comma in the compiler's own `for` expressions, and `W0825` an error

cleanup · filed 2026-12-26, from #488 · closed 2026-12-27

v0.21 doesn't read `for p in paths, o in ...`, and it builds the compiler. So `select` in compiler/Link.pst fills its list with a loop and `append` until the release after it. When no program in use has the old form any more,
`W0825` becomes an error.

Done 2026-12-27, the first half: `select` in compiler/Link.pst has the comma. A program in use still has the old form, so the second half is #521.

### #480 After the next release: `try` of an `Option` in the tests of std and Json

cleanup · filed 2026-12-25, from #478 · closed 2026-12-27

v0.21 refuses `try` of an `Option` in a test (`E0508`), and it builds the compiler with the units of std and `lib/json/Json.pst` that that
uses. So their tests keep `let x := ....value()` until the release after it.

Done 2026-12-27, as v0.22 takes `try` of an `Option` in a test: each `let` in a test of std, lib and the examples whose whole value was `....value()`. An `assert` about a part of it keeps `value()`, which reads better there.

### #508 `Deque` and `PriorityQueue`: no division for a place, and no swaps

std · speed · low priority · filed 2026-12-26, from #138 · closed 2026-12-27

`Deque` finds each place with `mod`, a division, where Java's `ArrayDeque` compares and subtracts. `PriorityQueue` swaps an element at each
level, where moving the others up and putting it down once is enough. In ns an element, with 1,000 elements unless said:

| | now | changed | Java |
|---|---|---|---|
| `Deque`: `popFront` and `pushBack` | 15.2 | 10.4 | 7.5 |
| `Deque`: a loop over it | 5.7 | 3.9 | 1.2 |
| `PriorityQueue`: push all, pop all | 176 | 143 | 128 |
| the same, 1,000,000 | 379 | 311 | 1,008 |
| the same, records with a `less` of one's own | 221 | 159 | 132 |

It is no more code than now. Patch: `trials/138/138-deque-heap.patch` on the branch `collections-trial`, std only; the tests of both units pass. Best done together with the `Deque` that keeps its
elements. Low, as only the example Runner has one of the two.

2026-12-26: the `Deque` part is done with #506, in another form than the patch. The `PriorityQueue` part is left.

Done 2026-12-27, the `PriorityQueue` part, from the patch: pushing 1,000 integers and taking them out again takes 30% less time. Equal elements come out in the same order as before, compared for 40 mixed runs.

### #520 Investigate: check only what an edit touched, for the language server

compiler · investigation · filed 2026-12-27, out of #519; the user asked how other language servers approach this · closed 2026-12-27: done

After #519 an edit still costs one check of the document and all it uses, the standard units too: 0.07 s for a small program, 0.35 s for `Convert.pst` of lindeboom (803 lines), 1.0 to 1.4 s for our `Typecheck.pst` (14,000 lines). What others do:
gopls and clangd keep what the imported files gave and check only the edited one; rust-analyzer, Roslyn and TypeScript's server also keep results inside a file and compute only what is asked for. `pst test -r` and
`check -r` already check the units of a run once (`newSession`), so keeping the units that didn't change is the nearest step.

To look at too: checks that a later edit has made useless are still done one by one; completion after a `.` makes one or two checks of its own; and in one session the time of a check of `Lower.pst` grew from 1.6 s to
2.2 s over ten edits, while the memory stayed at 242 MB.

Done 2026-12-27, as gopls does it: after an edit of a document that is all that changed, only that file is loaded, resolved and checked again, with the units it uses as they were (`checkAgain` in Typecheck.pst). All of it is checked
as before if `uses` changes, a unit it uses has an error, a union is one of two units at once (its name depends on the order), or after 50 such edits, as each leaves a little behind. Completion after a `.` gains by it too.

| An edit of | before | now |
|---|---|---|
| lindeboom's `Convert.pst` (803 lines) | 0.40 s | 0.04 s |
| `examples/ledger/Ledger.pst` (23 lines, with many units) | 0.79 s | 0.04 s |
| `examples/lumen/Geometry.pst` (227 lines) | 0.08 s | 0.01 s |
| our `Typecheck.pst` (14,100 lines) | 1.0 to 1.4 s | 0.5 s |

Compared with the server before it: 1,215 random edits (words changed, lines moved or taken out, `uses` added, types and routines added) in the examples, lib and the test cases, with 4,860 answers. None differed, but for the order of
18 lists of references.

Not done: edits that a later one has made useless are still checked one by one, which matters little at this speed; and an edit of a unit still means a whole check of the open documents that use it. The growth from 1.6 to 2.2 s wasn't looked into.

### #518 A compiler with the units of another version panics, and doesn't say what is wrong

compiler · bug · reported 2026-12-27, by the user, with seven times this output · closed 2026-12-27:

```
panic P0005: value on None
    at System.pst:1123:15
    called from Typecheck.pst:7670:12
```

Found the same day: v0.21 gives exactly this, for any program, when the `units` beside it are the std of today. With its own units it works. The compiler looks up something in `System` that isn't there any more (#472 and
the split of `System.pst` changed it). Older compilers panic in the same way, at other lines. A language server that keeps running while `std` changes under it could get there too; that is not tried.

The user, 2026-12-27: "it is gone after bootstrap". So it was a checkout with a newer `std` than its `build/pst`, which `scripts/bootstrap.sh` builds again. That happens to anyone who pulls and doesn't build.

Proposal: `pst` compares the version of its units with its own when it starts, and says in one line that they differ, with both versions and the directory, and in a checkout that `scripts/bootstrap.sh` solves it. A panic with a place in the compiler tells the user nothing.
It helps from the release that has it: an older `pst` stays as it is.

Decided by the user, 2026-12-27, from options that Claude gave: `pst` stops with one error, with both versions and the directory, and in a checkout names `scripts/bootstrap.sh`.

Done 2026-12-27: `std/version` says which compiler the units are for, and is built into `pst`, which compares them when it starts. It isn't what `git describe` says, as a compiler and the units it is used with here are seldom
of the same commit: it is raised only when the two no longer fit (docs/language-changes.md). `PST_UNITS=any` allows another version, for a seed. Case `cli.units-version`.

### #513 A lambda that gives a value takes the overload for a procedure

compiler · bug · medium priority · filed 2026-12-26, from #493 · closed 2026-12-27

```pascal
function run[T](f: function(): T): Result[T, String]
procedure run(f: procedure()): Err[String]

let r := run(() => 3 + 4)          { E0300: expected no value (the lambda is a procedure), found Integer }
```

With both there, each lambda without parameters takes the second, in whichever order they are declared, also if a `Result[Integer, String]` is expected. A lambda
whose body gives a value fits only the first; one that calls a procedure fits only the second (`E0306` with the first alone). 

Done 2026-12-27: of the routines that fit a call, those for which a lambda gives a value where a procedure is asked, or none where a value is, fall away if another is left (`byLambdas`, SPEC §6.7). A body with an
error counts as one that gives a value, so that only its own error is reported. Case `build.overload-lambda`.

### #519 The language server checks the whole program again for every request

compiler · bug · high priority · reported 2026-12-27, by the user: "The LSP is pretty slow, about a second per 100 lines in a pst file" · closed 2026-12-27

An editor asks for about ten things after an edit: diagnostics, colours, hints, symbols, quick fixes. `pst lsp` made a check of the whole program for each, and after an edit one for each open document. For lindeboom's `Convert.pst` (803 lines)
one took 0.35 to 0.5 s, so about 5 s for an edit. The user's own file wasn't measured.

Done: the check of an open document is kept, with the texts, files and directories that it read, and used until one of those differs (`isCurrent` in Lsp.pst). A request on that file takes less than 0.01 s now, but for completion after a `.`,
which checks a changed text. An edit still takes one check, and only documents that use the edited one are checked again. The old and the new server gave the same answers to 293 mixed messages with edits. Case `lsp.kept`.

Left, in #520.

### #223 Lists and records as constants of enum fields and directive arguments

language · request · reported 2026-12-17, by the user, while deciding #217 · closed 2026-12-27: done

An enum's fields (#217) and a directive's arguments (§5.3, E0817) take constants of the
simple types only: numbers, `Boolean`, `Char`, `String` and enum members. A list or
record constant is built the first time it is used (§5.1), which a table per field and
a directive's argument, both read without running code, don't fit. Asked for: list and
record constants made at compile time, in read-only data as strings are, so that an
enum's field can be a `List[String]` or a `Rgb` record, and a directive can take a list
(`linkStatic(["z"])` does, as its one special case) or a record.

2026-12-17, the minimalism study: user-declared directives have 0 declarations in real
code, against 279 compiler lines, the most of any feature measured; don't grow them ahead
of a user.

The user, 2026-12-18: this waits for #268, the investigation of what Nim runs while
compiling, as that may change how it is built.

2026-12-19: #268 is set aside for later, and this with it.

2026-12-27, the user, asked whether to build it: "what would it take to allow in an enum field what is allowed in a const?" An answer from the code: a field of which each value is known when compiling
stays the table it is; any other becomes a constant that nobody sees, a list with the value of each member by place, made at its first use as §5.1 says (`Lower.built`). Then a list, a record, a
function and a call all work, threads and `E0819` included, and nothing runs while compiling. Tried by hand with such constants: right, also from four jobs at once.

Decided with the user, 2026-12-27, and done: a field of an enum holds what a constant can, also a function (SPEC §4.3). `E0824` is gone. Lists as the arguments of directives stay out: nobody has needed them. `Axis` of
`examples/lumen` has its direction as a field now, which was a `case` that gave three records.

### #268 Investigate: running more of a program while compiling, as Nim does

language · design · requested 2026-12-18, by the user, while deciding #257 · closed 2026-12-27: not needed

Nim's compiler has an interpreter for its own language, so a `const` may call ordinary
functions and the result is in the program. In Pasthon the compiler only folds arithmetic
on constants: a `const` that calls a function is built at first use (§5.1), and an enum
field's value can't call one at all (#257). To look at: what Nim runs while compiling and
what it refuses (C calls, files, endless loops), and what it costs in compile time and
compiler size; how Zig's `comptime`, D's CTFE, C++'s `constexpr` and Rust's `const fn`
draw the line; and what it would give Pasthon: enum fields and `case` labels from
functions, tables in the program instead of built at first use (speed is a goal), checks of
literals such as regular expressions when compiling. And how: an interpreter over the
checked tree or the IR (#183), or building and running the code on the host, which doesn't
work when cross-compiling. To be discussed with the user before anything is built.

Findings, 2026-12-19 (an agent; rough counts over our code and the ports, tests included):
- Four places decide what is known when compiling, and they disagree: `fixedValue` and
  `fixedOf` in Typecheck.pst, `plainValue` and `fixedText` in Emit.pst. `Int32(5)` is right for
  an enum's field and `E0817` for a directive. `const Bad = 1 div 0` passes `pst check`.
- Of about 1,960 constants 929 cost nothing now, 247 are number conversions (a flag is tested
  at each use), 299 are lists, maps and records without calls, 488 call something. Of those
  about 29, in std and lib, are tables that an interpreter could make; most others are
  generated, or use C or files.
- Building a table once is cheap (a CRC table: 50,000 instructions); the cost is at each use:
  a constant list in a loop took 38 instructions a round, a local one 15.
- Nim, Zig, D, C++ and Rust refuse C calls and limit the work or its time in some way; the
  complaints found are about time and memory. In none of the cases looked at would an
  interpreter have removed one of our generators.

Designs: (1) one evaluator in place of the four, and an error for a constant that can't be
computed, as `1 div 0`; (2) with it, fixed lists and records as data in the program, which is
#223 and runs no code (an estimated 300 to 600 lines); (3) with that, an interpreter for
functions that only compute, where a value must be known (2,000 to 3,500 lines, and a second
meaning of the language to keep equal); (4) that for every constant, falling back to first
use, which is hidden. The agent recommends 1 and 2, and 3 to be looked at again when the IR of
#183 exists; its work would use that of 2. To be decided by the user.

2026-12-19, the user: set aside for later. The reason to look at Nim: people will find
expressions for constants that need evaluating, and will be frustrated if the rules are this
simple. So counts of present code, which was written around the limits, say little here. The
proposal put to the user, to start from when it comes up again: where a value must be known
while compiling (an enum's field, a directive's argument, a `case` label), any routine that
only computes may be called, without a mark on it; not files, C, `unsafe` or output; with a
limit on the steps; first fixed lists and records as data (#223), then an evaluator.

2026-12-27, the user, asked whether a routine may be called where the value must be known: "i think we just did this for constants", so by making it at first use (#223). Where the compiler does it: later.
Decided with the user that day: a constant that the compiler can work out, and that has no valid value, as `Bad = 1 div 0`, is an error when compiling (it passes `pst check` now).

Decided with the user, 2026-12-27: closed. A call in the value of an enum's field works by making it at first use (#223), so nothing runs while compiling. A `case` label and the argument of a directive still take
only what the compiler knows by itself. Done with it: a constant that can't have a value is `E0300` (SPEC §5.1), and one evaluator, `fixedOf`, in place of three of the four: `plainValue` stays, as it asks something else,
what is cheap to compute at each use.

### #402 Investigate: destructuring in a `case`

language · investigate · filed 2026-12-20, asked by the user with #348 · closed 2026-12-27: not built

#348 lets the variants in a label nest and leaves the fields of a record out. To look into: whether a label, and an `is`,
can take a record apart, giving names to its fields and asking things of them:

```pascal
case shape of
    Circle(radius: r): area := Pi * r * r
    Rectangle(width: w, height: h): area := w * h

case event of
    Key(code: KeyEscape): quit()            { a constant asked of a field }
    Click(at: Point(x: x, y: y)): move(x, y)
```

To find out and report, before a proposal to the user:

- What Pascal's descendants and the languages with unions do: the forms, and what their users write most (Rust, Swift, Kotlin's
  `when`, Scala, F#, C# and Java record patterns, Nim's `case` and its pattern-matching proposals).
- What Pasthon has already: `for a, b in pairs` takes the fields of the item in order, and a variant with one field binds it by
  position. Whether a pattern takes fields by name, by order, or both, and how that sits with the rule for calls (names where
  two neighbours have one type, `E0530`).
- Which things could stand in a field's place: a name, `_`, a variant, a constant, a range (`0..9`), a text; and whether a
  guard (`Circle(r) if r > 10:`) belongs with it.
- What it does to the check that a `case` covers everything, and to the messages for what is missing.
- How often our own code and the samples of #388 would use it: count the places where a label is followed at once by reads of
  the fields of what it bound.
- Whether it is one idea with `let Point(x, y) := p`, and whether that should then exist too.

2026-12-27, investigated, with functional languages and Scala as the user asked: docs/destructuring.md. Most of them go to fields by name. `Circle(r):` names the whole record here, so fields by order
would give one form two meanings. In our own code 100 of 4,528 patterns would gain, 87 of them in the compiler. Claude recommended not to build it.

Decided with the user, 2026-12-27: it stays unbuilt. What could bring it up again: programs that go through trees of their own and test fields in many labels.

### #493 A panic in one request ends the whole service

language · runtime · design · filed 2026-12-26, from #56 · closed 2026-12-26: done

A panic in a job or worker ends the program (#355, point 11, which left the case of a server to #56). In the trial an index out of bounds in one
handler ended the service with status 70: the client got no answer, nor would any other request that ran. Whoever finds such
a request can send it again after each restart.

As threads share nothing, the values of the others can't be half changed. But `defer` and `destroy` don't run on a panic, so files and
connections of the thread stay open, and a C library may hold a lock.

To decide: whether a program can ask that the owner of a worker gets its panic as a message, and starts a new one; and what happens
to the heap and the resources of the one that ended. Recommended: leave it as it is for the first service, which starts again in about 16 ms;
decide before one that strangers can reach; and only where a program asks for it, so that a bug is never hidden by itself.

2026-12-26, the user: it always bothered them that in Pasthon nothing can be done about a panic, while in Java almost nothing can end a running program: everything can be caught, and
the worst errors can be caught at a high level, to do something about them. So this isn't left as it is; the form is to be decided with the user.

2026-12-26, asked for by the user: a proposal. One routine, `catchPanic(f)`, gives a `Result[T, Panic]`; `defer` and `destroy` run on a panic that is
caught; one that isn't ends the program as now. 

2026-12-26, the user on the form: it should be a feature of the language, as `try` is, and not a routine. Not `catch`, which sounds as if it belongs with `try`, but
`unpanic`, `calm` or `pacify`, as calm is the opposite of panic. Claude recommends `calm e`, a `Result[T, Panic]`: without a lambda, so it needs no #513, and a `calm` around what
changes a variable of the routine is an error.

Decided with the user, 2026-12-26: `calm`, with one `Result[T, E | Panic]` for both kinds of error, and a trial on the branch `calm-trial`: docs/calm.md.

2026-12-26, the trial is done: it works, without cost in speed, and with 20% on the size of a program as large as the compiler that uses it (docs/calm.md). The user decides whether to
go on. First to solve then: a panic in an `equals` or `hash` that the runtime calls, and a `defer` that changes a variable.

Decided with the user, 2026-12-26: go on; and `defer` and `destroy` run on every panic and on `halt`, with or without `calm`.

2026-12-26, done, and merged with the user's yes: `calm e` (SPEC §9.5), `defer` and `destroy` on every panic and on `halt` (§7.8, §11.1), on Linux and Windows. A program with a
`calm` or a `destroy` gets some 11 to 13% larger and 0.4% slower. What still ends the program at once: `P0013` to `P0017`, a second panic while the first cleans up, and a panic
that goes up through C. docs/calm.md has the whole report. For `Curl`, `Net`, `Sqlite`, `LibArchive` and `Gtk` it wasn't tried whether wrong input makes them panic.

### #517 `OAuth2`: a huge `expires_in` or `interval` from a server is a panic

lib · bug · high priority · filed 2026-12-26, found while testing #493 · closed 2026-12-26

`Token.parse` and `DeviceCode.parse` counted the seconds in a server's answer on from now, so `"expires_in": 3922337203685408600` went past the last `Instant`: `P0020`. A number
further away than some three hundred years, or an `interval` that long, is an `Err` now.

### #516 `Url.parse`: a letter outside ASCII in the scheme is a panic

std · bug · high priority · filed 2026-12-26, found while testing #493 · closed 2026-12-26

`Url.parse("mailtéo:a@b")` must be an `Err`, but the text of the error took one byte of the `é`: `P0006`. The same in `resolve`. Now the error names the whole letter.

Found with 11 million damaged inputs for the 48 readers of std and lib (numbers, dates, `Json`, `Toml`, `Xml`, `Zlib` and others): #516 and #517 were the only panics.

### #515 A key that is made for a `var` name is freed twice in a loop

compiler · bug · high priority · filed 2026-12-26, found while testing #493 · closed 2026-12-26

```pascal
for k in keys do
    if m["{k}{k}"] is Duo(var d) then d.a := d.a + 1
```

The text of the key was let go of at the end of the statements around the loop and not of the block that `d` is in: a debug build stops with `P0014`, and
a release build loses memory or frees it twice. The same for a `case` and a `while`. Without a loop, or with a key that is a variable, nothing was wrong. Now the key is a value of that block.

### #511 `reversed()`: a loop from the last to the first

std · request · medium priority · closed 2026-12-26: done · filed 2026-12-26, from #138

`for x in xs.reversed() do`, an iterator beside `indexed()`, for `List` and `Array`, and perhaps `Deque`, `Map` and `Set`, as Java 21's `SequencedCollection`
has it. 51 loops in std, lib, compiler, tools, examples, did and lindeboom are `for i := xs.length() - 1 downto 0 do`. Ten of them only turn a list round
(`for i := points.length() - 1 downto 0 do points[i]`: QrCode, OsmRelation, OsmMultipolygon, OsmWay, ActionConnect, ActionReverse, SvgLabels,
UtilTiler, NodeDiff3, LindeboomPrediction), six more add each item to a list, and many of the others use only `xs[i]`, as the search through scopes in
`Resolve` and `Xml`. did has a `reversed` of its own three times. A loop that needs the place as well, or that changes the list, stays as it is.

To be decided by the user first: whether it comes, and that it gives an iterator and not a list (`xs.reversed().collect()` is the list). To measure:
that a release build makes it as fast as the loop, as it does `indexed()`.

Decided with the user, 2026-12-26 (Claude's proposal): it comes, and gives an iterator.

2026-12-26: **done**, one routine in `Iterators` for every `Sequence`: `List`, `Array` and `Deque`. A `Map` or `Set` has none: nothing here asked for it. In a release build a loop over it
takes 1.3 ns an item, as the loop by hand does (1.1 to 1.3). 18 loops in std, lib, compiler and examples use it; the others need the place, or change the list. The random programs
write it. The compiler has no hint for the old form, nor has it for `for i := 0 to xs.length() - 1`. Completion, hover and `pst query find` show it as any routine. Not done: the trial
on an AI that doesn't know it (docs/language-changes.md, rule 4).

### #482 Split `System.pst` into smaller units, imported everywhere as `System` is

std · compiler · request · closed 2026-12-26: done · filed 2026-12-25, by the user

`std/System.pst` has 1,795 lines about many things. It is to become several units, each about one, that every file has without `uses`, as
it has `System` now. The parts it has today, by its own headings: lists, the operators as routines, maps, sets, bit sets, refs, `Option` and
`Result`, iterators, consumers, parts of collections, directives, and values in a failed `assert`.

To look at first:
- The compiler knows `System` by name: 51 lines with `"System"`, in Typecheck (26), Layout (8), Resolve (7), Lower (4), Fmt, Types, Query and Emit.
  Among them are which unit is always there, and where the types and routines that the compiler provides are declared (`external "pst"`).
- What the parts use of each other that isn't exported, and whether they use each other in a circle.
- `System::name` in programs, and what a routine that the language calls by itself needs: it stands in the unit of its type (`E0734`).
- The seed builds the compiler with this checkout's std, and v0.21 has only `System` without `uses`. So this may need two steps: a release
  that can have several such units, and the split after it.

Decided with the user, 2026-12-25 (Claude's proposal): a unit for each type: `Lists`, `Maps`, `Sets` (with bit sets), `Options` (`Option` and
`Result`), `Iterators` (with the consumers), and `System` for the rest: the operators, refs, directives and values in a failed `assert`.
The user adds: look at the unit `Collections` too.

Decided with the user, 2026-12-25 (Claude's proposals): what moves has one full name, that of its new unit; `System::toSet` is an error that names
`Lists::toSet`, with a fix. `Collections` is divided in the same way: binary search goes to `Lists`; `Deques`, `PriorityQueues` and
`SortedMaps` (with sorted sets) are units that need `uses`.

Decided with the user, 2026-12-25: the unit `Collections` goes away, as it would have no collection in it. Its traits go with their types, and so are
there without `uses`: `Sequence` in `Lists`, `Keyed` in `Maps`, `Distinct` in `Sets`, `Collection` in `System`. (Claude proposed a unit `CollectionTraits`, as a
program's own type of such a name then has to be written with its unit; did has a `Sequence` and a `Collection`.)

2026-12-25, **the compiler is ready for it**; the division itself waits for the next release, as the seed has to know of it. `CoreUnits` in
compiler/Resolve.pst has the names of the units that every file gets without `uses`; one that std doesn't have is skipped, so the same compiler
takes `System` whole and divided. What asked whether a routine or type is `System`'s asks `isCore` of its symbol now, which goes by the file and
not by the name, as a program can have a unit `Lists` until then. `System::toSet` is `E0100` with `Lists::toSet` as its fix. A unit with the name of
one that std has is `E0114`; a program may have it. Case check.core-units, with one such unit in a copy of std.

Tried on the branch `system-split`: `System` divided by a script (scripts/divide-system.py, which can run again when `System` has changed) into
`System` (642 lines), `Lists` (336), `Maps` (319), `Sets` (230), `Options` (109) and `Iterators` (175). They use each other in a circle, which only `uses` forbids.
Std, lib and the compiler needed no change, and the compiler built with it builds itself byte for byte. In the test suite the messages have other files
and lines, and four programs that write `System::None` or `System::Ok` need `Options::`.

To do after the release: the division on master, SPEC §3.5 and what names `System` in SPEC and the guide, docs/renames, the cases again, and the binary search and
the traits, which are in `System` until then, in `Lists`, `Maps` and `Sets`.

2026-12-26, **`Collections` is divided**: `Deques`, `PriorityQueues` and `SortedMaps`, with the binary search and the traits in `System`, where they need no
`uses`, as in the units they go to later. So a program changes its `uses` once. The test of the traits on every collection is the case
build.collection-traits, as no unit has them all. An unknown type says its unit now, as an unknown routine did: "unknown name 'Deque'; it is in unit Deques".

2026-12-26: **done, with v0.22 as the seed.** `System` has 647 lines, `Lists` 459, `Maps` 362, `Sets` 239, `Options` 109 and `Iterators` 166. The binary
search and `Sequence` are in `Lists`, `Keyed` in `Maps`, `Distinct` in `Sets`. No program here or in the applications needs a change: none writes `System::` or has a unit with
one of these names. `W0819` names the unit that has the type. SPEC §3.5, §3.6 (the core units) and §14, the guide, docs/renames-v0.23.md. The script that divided it isn't kept.

### #510 `sort` does nothing to a list that is in order

std · speed · low priority · closed 2026-12-26: done · filed 2026-12-26, from #138

The three sorts merge from single elements up whatever the order was, and copy the list. Java's finds what is in order. Three lines at the start of
each, which stop at the first element that is less than the one before it, give for 200,000 elements in order, in ns an element: integers 64 to
1.6, texts 673 to 29, records by a key 178 to 6.2, by `less` 151 to 4.9. In no order there is no difference that can be measured. Patch:
`trials/138/138-sort.patch` on the branch `collections-trial`. Low, as no program here was found where sorting takes time: it is 0.02% of the compiler's.

Finding all runs, as Java does, was tried and made texts and records in no order up to a fifth slower (docs/collections-java.md).

2026-12-26: done, with the patch: 200,000 integers in order 78 ns an element before and 1.6 after, in no order the same (160 and 155). SPEC §4.5 says it.

### #509 `remove` of a `Map` searches twice, and the first entry of a map is slow to find after removals

std · speed · medium priority · closed 2026-12-26: done · filed 2026-12-26, from #138

1. `remove` calls `find` and then `slotOf` for the same key, makes `gone` one longer at nearly each call, and leaves a mark in the table also where
   none is needed. A map of 1,000 entries where one goes in and one comes out takes 75 ns for the two; Java 29.
   Changed: one search, a free slot in place of a mark if the next slot is free, and `gone` as long as the table at once: 58.
   Patch: `trials/138/138-map-remove.patch` on the branch `collections-trial`.
2. A loop over a map starts at entry 0 and goes past all that were removed. A map that keeps the last N keys used, by taking a key out and putting it in
   again, and dropping the first, takes 5,701 ns a use for 10,000 entries and 7,908 for 100,000. With the number of the first entry that is
   there in the `Map` it is 116 and 122 (Java's `LinkedHashMap` by access: 91 and 146). It costs a word a map; filling and counting were the
   same within the noise, one in and one out took 61 instead of 57. Patch, on top of the first:
   `trials/138/138-map-first.patch` on the branch `collections-trial`. did's `RendererTileLayer.store` keeps a list of keys beside its map for this.

The tests of `System` pass with both. To do: the random programs, and SPEC §4.5, which still says that a `Map` has a list of hashes.

2026-12-26: done, both patches. In ns, before and after: one in and one out of 1,000 75 and 61; the keys used last, 10,000 entries 5,643 and 109, 100,000 entries 7,861 and 123. A loop over 1,000 integers went from 1.5 to 2.1 and a key
found from 11.6 to 12.7, with the same instructions in the loops: only their place in memory differs. A test in `System` compares a map with two lists.

### #507 `insert` and `remove` of a `List` move the elements one by one: 21 times as slow as Java

std · compiler · speed · medium priority · closed 2026-12-26: done · filed 2026-12-26, from #138

`insert` and `remove` in std/System.pst are loops with `self[i] := self[i - 1]`, each turn with a check of the index and of the
count. One of each in the middle of a list of 10,000 takes 16.7 microseconds; Java, with `System.arraycopy`, takes 0.8. `SortedMap` does it for
each key it adds, so filling one with 1,000 keys takes 235 ns a key, against 112 for `TreeMap`.

Tried in a copy, and it works: a routine of the compiler, `carry(var self: List[T], start, target: Integer)`, private to `System`, that moves
one element to another place and those between by one, with `memmove` (`rt_list_carry`). Each element is still there once, so
nothing is counted. In ns:

| | now | with `carry` |
|---|---|---|
| `insert` and `remove` in the middle of 10,000 | 16,697 | 1,234 |
| `SortedMap`, fill, 1,000 integers | 235 | 147 |
| the same, 1,000 texts | 422 | 272 |
| the same, 1,000,000 integers | 864 | 656 |

The compiler takes as many instructions for itself as before (with the patches of the issues below in it too). Patch:
`trials/138/138-list-carry.patch` on the branch `collections-trial`. To do with it: the random programs and the cases. `System` uses a routine that the seed doesn't know, so
it takes two steps: a release whose compiler has `carry`, and std after it.

2026-12-26: done, in one step: `carry` has an ordinary body in `System`, which a compiler that doesn't know it builds, and the compiler puts `rt_list_carry` in place of a call, as it does for `add`. The body can go
once the release that is the seed knows `carry` (v0.22 doesn't). Two things differ from the patch: the stack is at a multiple of 16 where C is called, and `insert` adds the element at the end and moves it, so no empty place is moved. In ns,
before and after: the middle of 10,000 17,956 and 1,225; `SortedMap`, 1,000 integers 251 and 137, 1,000 texts 404 and 256. The random programs insert and remove in lists now.

### #512 Gtk: a bar in `scroller(1, fixedWidth: true)` loses its height when it has to share the column's height

lib · bug · high · closed 2026-12-26: fixed · filed 2026-12-26, from did (its #148)

#459 gave `naturalWidth` for a bar that leaves out its labels where they don't fit; the bar stands in
`scroller(1, fixedWidth: true)`, so that the window can be narrower than the bar. Its height can still
scroll (GTK_POLICY_AUTOMATIC), so the scroller's least height is that of a scroll bar and it asks for no
more. In a column where something else takes the height (did: the bar above the map, whose canvas asks
for its size), the box gives the scroller its least height and the bar is cut off at the bottom: the
labels under the tools are gone. With room to spare it is fine, which is why the test of #459 (a window
with only the scroller in it) didn't show it.

Asked for: with `fixedWidth`, the height doesn't scroll (GTK_POLICY_NEVER), so the scroller is as high as
what is in it; or a parameter for that. A test: the scroller in a column over an `expand` widget that asks
for more height than the window has, and its height then equals the bar's.

2026-12-26: fixed with a parameter: `scroller(1, fixedWidth: true, wholeHeight: true)`. Not by `fixedWidth` alone, as that is also for a side bar that
scrolls down (did's `UiSidebar`), which would then no longer scroll. A test in `Gtk.pst` has both, over a widget that asks for more than the window has.

### #506 A `Deque` keeps what was taken out of it, so a popped file stays open

std · bug · medium priority · closed 2026-12-26: fixed · filed 2026-12-26, from #138

`popFront` and `popBack` give the element and move on, but its place in `items` keeps it until another one is put there ("the slots
after the last element hold old values until they're reused", std/Deques.pst). A `ref` to a resource record is so not let go of. This
program (`trials/138/DequeKeeps.pst` on the branch `collections-trial`) pushes handles `a` and `b`, pops both, and then
says that the deque is empty:

    took a
    after the pop
    the deque is empty: true
      b closed
      a closed

Both close only when the deque itself goes. A large value stays in memory in the same way, and a `Weak` to it goes on giving it. Java's
`ArrayDeque` empties the place (`es[h] = null`). `Map.remove` does so too here, with `vacate`.

Asked: both pops empty the place. `vacate` is private to `System`, so `Deques` can't call it today: it needs a way for a unit of std
to reach it. A test with a resource record whose `destroy` counts.

2026-12-26: fixed: both pops empty the place, by a `vacate` that `Deques` declares for itself, which the compiler knows there as it does in `System`. While measuring, a second fault was found: with nothing taken out, each `pushBack` and
`pushFront` on a full ring copied it whole, and it grew by one place, so five queues of a million elements weren't done in 100 seconds. The ring now doubles, and its size is a power of two, so a place is found without a division. In ns an
element, before and after: a queue of 1,000 integers 13.3 and 11.1, of a million: not finished, and 12.4; a loop over it 3.1 after. Tried and left: two lists, one for each end (23.5; 47 with ten elements), and a ring of
`Option`s (25.0).

### #501 The compiler panics on a call of a C record's function field

compiler · bug · closed 2026-12-26: fixed · filed 2026-12-26, from #57

`pst check` accepts it, and `pst build` ends with `panic P0001: index out of bounds at Layout.pst:430:12`:

```pascal
program Field

uses C

external "libc.so.6"
    type
        Table = record
            compare: function(CInt): CInt

    function abs(n: CInt): CInt

let t := Table(compare: abs)
_ := t.compare(CInt(-3))
```

Reading the field, `let f := t.compare`, is `E0907`, so the call has to be too, until such calls are allowed (the issue on function pointers above).

2026-12-26: fixed: the call is `E0907`, as reading the field is (SPEC §10.5). Case CInterop.function_fields.

### #488 A `for` expression of several parts: `for line in lines, w in line.split(" ") do w`, so that each `for` is one list

language · design · closed 2026-12-26: done · filed 2026-12-26, by the user, from a question about `map`, `filter` and `flatMap` (#267)

A flat list of what several loops give (`flatMap`) is written with two `for`s before one `do`, and a list of lists with a `do` after each (SPEC §9.4):

```pascal
for line in lines for w in line.split(" ") do w      { [a, b, c] }
for line in lines do for w in line.split(" ") do w   { [[a, b], [c]] }
```

The user: this extra `do` feels like a flaw in the design. One small word changes what the expression gives, the first has two `for`s and makes one
list, and the second looks like two loops inside each other, which give their items one after the other. Claude wrote the second where it meant the
first. The guide doesn't speak of either.

**Decided with the user, 2026-12-26 (the user's proposal):** each `for` makes one list, and the parts of one `for` have a comma between them:

```pascal
for line in lines, w in line.split(" ") do w
for t in teams, p in t.members do if p.age >= 18 then p.name
for y := 1 to 3, x := 1 to 3 do x * y
```

- Each part runs once for every item of those before it, and sees their variables, as the loops of the present form do.
- A list of lists stays `for ... do for ... do`: two `for`s, two levels.
- Several `for`s before one `do` get a warning with a fix that writes the comma, and are an error in a later release. A rough count found about 100 of
  them in this repository, did and Lindeboom, and 10 to 20 lists of lists.

Why this form. Scala, where `for` is `map` and `flatMap` too, has `for (a <- xs; b <- f(a)) yield b`: several generators in one `for`. Left out: parentheses
around the inner `for` of a list of lists (Claude's; the user: they don't show which of the two it is), another word than `do` for a `for` that gives a value (the
user: not very readable), a semicolon, a word or sign for "all of these" (`do all line.split(" ")`), a routine `flattened()`, which makes the small lists first,
and `do for` as the flat list, which would change what programs mean without a word.

To look at while building it:

- `for k, v in m, x in v do`: a comma also stands between the variables of one part. A part starts with its names, up to `in` or `:=`.
- The comma could be read as going through both side by side, as `zip` does; the guide has to say that it doesn't.
- A part that can fail, with `try` before the `for`, and `break` in a block body, which ends the whole list, stay as they are.
- `pst fmt`: a long one over several lines, a part on each.
- The six rules of docs/language-changes.md. The compiler, std and lib/json can write the comma only after the release that knows it.

Open: whether a loop that is a statement takes the comma too. Then `break` has to have a meaning there: out of the innermost part, or out of the whole loop.

Decided with the user, 2026-12-26: build it now, for `for` expressions only. The old form with two `for`s gets a warning with a fix. Loops that are statements stay as they are.

2026-12-26: done, for `for` expressions (SPEC §9.4). The parser takes the comma, and still a `for` in its place, with warning `W0825` and a fix; `W0806` writes the comma. In a statement the comma is `E0040`, which says what to
write. `pst fmt` breaks a long one after the comma of each part, and no longer between the variables of one, as in `for first, last in`. The language server, the MCP tools and the index needed nothing: a variable of a later part
is found, shown and renamed as any other. The random programs don't write it, as it makes no code of its own. Cases build.for-parts, check.for-parts, fmt.for-parts.
Tried on a new session of Sonnet with the guide alone, on five tasks: two flat lists, one with a filter and one with a counting loop, two lists of lists or side by side: all right at the first try, without a message of the compiler. It
wasn't sure of a counting loop and an `if` with the comma, so the guide got an example of both. Left for after the next release: #504. Open still: whether a loop that is a statement takes the comma.

### #138 Investigate: Java's collections, for their types and their speed

library · request · medium priority · closed 2026-12-26: investigated · reported 2026-12-14, from the user

Pasthon has `List`, `Map` (insertion order), `Set`, `BitSet` and `Array`, written in
Pasthon in System on the compiler's blocks (SPEC §4.6). Java's collections framework is
a well-tried design with fast implementations, and worth learning from on two counts:

- **Types.** What Java has that programs here would use, and how it fits value
  semantics: a double-ended queue (`ArrayDeque`), a sorted map and set with range
  queries (`TreeMap`, `NavigableMap`), a priority queue (`PriorityQueue`), maps and sets
  keyed by an enum (`EnumMap`, `EnumSet`, next to `BitSet`), views (`subList`,
  `keySet`), and the interfaces they share (`Collection`, `Iterator`, `Comparator`), set
  against Pasthon's traits.
- **Speed.** `ArrayList` and `HashMap` are fast. Measure `List` and `Map` against them
  for adding, indexing, iterating, putting and looking up, and find where Pasthon's time
  goes: `add` as a routine in System, copy-on-write's check of the refcount on each
  change, bounds checks, hashing, the growth factor, `Map`'s three lists for its
  entries and its probing. What can be done is limited to the data structures and their
  routines and to simple local improvements in the emitter (SPEC §1, #86); since
  #183, also to the passes it decided.

Then file what is worth doing as issues.

2026-12-18, from #318: to measure here as well, a `SortedMap` as a B-tree of several levels
that keeps counts in its nodes, beside the present one of two levels (pieces of at most 128
keys). In the present one a piece that splits shifts the list of pieces, and `indexOf` adds
up the lengths of all pieces before the key.

2026-12-18, from the user's question what the order of a `Map` costs: to measure, a map without
order (keys and values in the table itself) against the present one, whose table points into
lists. Finding a key takes one step more there, going through the entries less. `Set` promises
its order since the same day (§4.5), as `Map` did.

2026-12-26, investigated (an agent): docs/collections-java.md. In 29 of 48 measurements Pasthon is as fast as Java 21 or faster, to within a tenth; with a million entries `Map`, `Set` and `SortedMap` take less than half its memory.
Behind: `insert` and `remove` in a list, sorting what is in order, `Deque`, and a small map whose keys come and go. Of Java's types only `reversed()` would help much. A `SortedMap` of several levels is faster from 1,000 keys on, but no
program here has one that large; a map without order isn't worth a second type. Filed from it: #506 to #511. The patches and the programs that measured are on the branch `collections-trial`, in `trials/138/`.

### #502 A display server of widgetlink in the browser

library · request · medium priority · closed 2026-12-26: moved to widgetlink · filed 2026-12-26, from #57; after #495

The program runs on a server or on the user's own machine, and a page in the browser is its display server: it gets the commands, makes HTML elements, and sends back what the user does. It needs no
new target of the compiler, and gives a screen on every device with a browser.

Tried (docs/multiplatform-ui.md §6, on the branch `views-trial`): 171 lines of Pasthon and a page of 21 lines showed the program of the report in Firefox, with JSON in place of widgetlink's protocol.

Asked for, after the design with the user:

- The protocol over WebSocket, as a page can't open a plain TCP connection, and the page, which runs nothing that comes from the program.
- Who may connect, also on the user's own machine, where any page can send requests to `localhost`.
- Typing on a slow line: an old answer may not overwrite newer text.
- More than one user, each with a state of their own, and what happens to it when the connection is lost.

Decided with the user, 2026-12-26: one protocol, widgetlink's; and a browser may be a display of widgetlink.

2026-12-26: widgetlink's issue 100.

### #495 `Widgetlink`: windows on Linux and Windows, by widgetlink's protocol

library · request · high priority · closed 2026-12-26: moved to widgetlink · filed 2026-12-26, from #57

A program can only have a window on Linux: `Gtk` names `libgtk-3.so.0`, and a build for Windows that calls it is `E0993`. The way chosen is widgetlink (`~/dev/widgetlink`,
docs/multiplatform-ui.md), the user's own project: a program describes its windows in a protocol, and a display server shows them with the widgets of the platform.

Asked for, in this order:

1. **The protocol**, in widgetlink, designed with the user: text fields, tables with selection, removing and changing widgets, layout in half the height of the font, actions in place of
   clicks, and which of the user's changes a command has seen (§3 of the report, with the numbers of widgetlink's issues).
2. **The toolkit**, the unit `Widgetlink`: `run(state, window, update, first)`. A function gives the window from the state; the toolkit compares it with the one before, and sends the
   commands for what changed. What the user does, and the answer of a job, come to `update` as messages. Nothing of a platform shows in it.
3. **The display server on GTK**, widgetlink's own in Pasthon, with what the protocol gets.
4. **A display server for Windows**, on `user32.dll` and `comctl32.dll`.

The program of docs/multiplatform-ui.md §4 is the example, tested on both (Windows with Wine and on CI's Windows machine), and timed with a table of 10,000 rows. A screen reader has to find the
widgets, and an input method and right-to-left text have to work in the text field: that is why the platform's widgets were chosen, so it is to be tried and not assumed.

To design with the user: whether `Button[Message](...)` can do without its type, the focus when a page changes, several windows, and whether a program may hold its display itself (§1).

Decided with the user, 2026-12-26: widgetlink is the way, with its words and not those of another toolkit (the first draft was called `Views`).

2026-12-26: the user keeps widgetlink's work in widgetlink. Its issues 097 (the protocol), 098 (the toolkit) and 099 (Windows) ask for this; Pasthon provides what they need, first #496.

### #57 Investigate: a multiplatform UI, as Kotlin Multiplatform has

language · request · medium priority · closed 2026-12-26: investigated · reported 2026-12-06

Find out how one Pasthon program could run, with its user interface, on Linux,
Windows, macOS, Android, iOS and the web, as Kotlin Multiplatform does (shared code,
with Compose Multiplatform for a shared UI): what it takes, which way fits Pasthon,
and in what order; then file the pieces as issues.

Kotlin's model, for comparison: common code with `expect` declarations and an `actual`
for each platform; the UI either shared (Compose, drawn by Skia on every platform) or
native per platform behind the shared logic. Pasthon's platform units (`X.T.pst`,
§3.5) are already its `expect`/`actual`.

Questions, with what is known today:

- **Targets first:** the compiler emits Linux x86-64 only (#34). Windows (PE, the
  Win64 calling convention), macOS (Mach-O, arm64), Android (ELF arm64, a library
  loaded by an app) and iOS (arm64, no JIT, linked into an app) each need a back end
  or an object format; the web needs WebAssembly. Which order, and how much of the
  runtime is per platform?
- **Calling the platform:** C covers Linux, Windows and much of macOS; Android needs
  JNI (Java's UI is reached through it), iOS and macOS's UI need the Objective-C
  runtime (`objc_msgSend`) or Swift, the web needs JavaScript imports. Can each be
  done as units over C (one unit per library, §10.1), or does the language need
  more?
- **Which UI:** (a) native widgets per platform behind one Pasthon API (GTK, Win32 or
  WinUI, AppKit, UIKit, Android views): looks native, most work, lowest common
  denominator; (b) one toolkit drawn by Pasthon itself on a GPU or canvas surface
  (`Sdl3` #54's GPU API, or Skia through a C layer as #55): looks the same
  everywhere, as Compose and Flutter do, but text input, accessibility and platform
  conventions are ours to build; (c) a web view everywhere with the UI in HTML; (d)
  an existing cross-platform toolkit with a C interface (Slint, Qt through #55's
  layer).
- **The UI model:** declarative (a function of the state, as Compose, SwiftUI and
  Flutter) or widgets changed by the program (as `Gtk` today); how it fits Pasthon's
  values, `ref` records and #32's single `wait` loop, and whether it needs language
  support (lambdas that capture, #33's reflection for bindings).
- **Packaging:** an app per platform (APK/AAB, an iOS bundle, a macOS `.app`, an MSI or
  MSIX, a web bundle), signing, and how `pst build` makes them.
- **Tools:** the language server and tests across targets; running a program for
  another platform from Linux (emulators, cross-building).

Outcome: a short write-up in `docs/` choosing a way, with one small example as the
yardstick (a list with a detail view, text input and a network call, on two platforms
besides Linux), and the issues it finds.

2026-12-26, investigated (an agent, and a look at widgetlink that the user asked for): docs/multiplatform-ui.md. Decided with the user: widgetlink is the way. Its protocol is completed, and Pasthon gets
a toolkit for it and display servers. The order of work is in §9. Filed from it: #496 to #501 here, and 097 to 100 in widgetlink's own tracker. Android and iOS get theirs when arm64 is there.

### #56 Investigate: what building enterprise backend software takes

language · request · medium priority · closed 2026-12-26: investigated · reported 2026-12-06

Find out what a team needs to write and run backend services in Pasthon (HTTP and
messaging services over a database, deployed in containers), what of it exists, what
is planned, and what is missing; then file the missing pieces as issues, in the order
they block a first real service.

Questions, with what is known today:

- **Serving requests:** an HTTP/1.1 server (routing, headers, bodies, keep-alive,
  limits), and HTTP/2 or a proxy in front. Nothing yet; `Net` (#43) and `Tls` (#48)
  are the base, and a library such as libmicrohttpd or h2o could carry it.
- **Concurrency:** many requests at once. Threads (§11.2) are designed but not built;
  #32's single `wait` serves many connections from one loop. Is one loop per process,
  with several processes, enough, or do threads come first?
- **Data:** `Postgres` (#52), `Sqlite` (#46); connection pools, transactions across
  calls, migrations, and mapping rows to records (#33). Money and exact decimals
  (#41).
- **Interfaces:** JSON (`Json`, #33's binding), OpenAPI documents written from the
  code, request validation with errors per field, gRPC and protobuf (`Binary`, #38;
  protobuf-c, or the C++ library through a C layer as #55).
- **Messaging:** Kafka (librdkafka), RabbitMQ (rabbitmq-c), Redis (hiredis): all C, so
  one unit per library.
- **Security:** TLS, password hashing, JWT and OAuth2/OpenID Connect clients (#48),
  secrets from the environment or files, never in logs.
- **Running it:** configuration from files and the environment (#44), structured logs
  (JSON lines), metrics (Prometheus' text format), tracing (OpenTelemetry), health and
  readiness endpoints, graceful shutdown on `SIGTERM` (signals aren't in std yet).
- **Delivery:** one executable plus its `.so` dependencies, a small container image,
  reproducible builds, versioned remote units (§3.5) as the dependency manager.
- **Working in a team:** tests against a real database, contracts (`requires`/
  `ensures`) at service boundaries, the language server and `pst query` on a code base
  of many units, compile times at that size.

**Inspiration: Quarkus.** Its ideas fit Pasthon closely, and the write-up should say
for each whether and how it carries over:

- **Work at build time, not at start:** Quarkus moves what Java frameworks do when a
  service starts (scanning, reflection, wiring, proxies) into the build, so a
  service starts in milliseconds with little memory. Pasthon has no run-time
  reflection to begin with; #33's generated codecs, and routes, injection and
  configuration resolved by the compiler or a generator, are the same idea and
  check at compile time.
- **Dev mode and continuous testing:** a change is live on the next request, and the
  affected tests run as you type. For Pasthon: `pst run --watch` that rebuilds and
  restarts, and tests rerun from `pst query`'s call graph.
- **Dev Services:** in development and tests, a PostgreSQL, Kafka or Redis that the
  service needs is started in a container by itself, with nothing configured.
- **One configuration:** one file, profiles (`dev`, `test`, `prod`), environment
  variables overriding keys, checked against what the code reads, with defaults
  and documentation written from the code.
- **Extensions:** each integration (a database, a broker, OpenAPI, health, metrics,
  JWT, fault tolerance) is a library that plugs into the build and the
  configuration, all with one style; for Pasthon, units in `lib/` with shared
  conventions.
- **Standards it implements:** REST endpoints declared on routines (JAX-RS), build-time
  dependency injection (ArC), entities with a simple active-record layer (Panache),
  SmallRye's health, metrics, OpenAPI, fault tolerance (retry, timeout, circuit
  breaker) and JWT, OpenTelemetry. Which of these are worth having, and as what in
  a language without directives (#33's `reflection()` declarations, or syntax)?
- **Imperative and reactive together:** request handlers written as plain blocking
  code on worker threads, or on the event loop (Vert.x) for many connections, in one
  service. For Pasthon: #32's loop and threads (§11.2), and which a handler runs on.
- **A native executable** is Quarkus' heaviest step (GraalVM); Pasthon builds one
  always, so small images and fast starts come for free.

Outcome: a short write-up in `docs/` (what exists, what is planned, what is missing,
with one small example service as the yardstick: a JSON API over PostgreSQL with
authentication, logs and metrics) and the issues it finds.

2026-12-26, investigated (an agent): docs/backend.md. A JSON API with tokens, a log, metrics and a clean stop was written and run on SQLite, 412 lines and 402 of
the Wiki's units for HTTP; the program is on the branch `backend-trial`. What stops a first service is `Postgres` (#52). Filed from it: #489 to #494.

### #486 A skill for Claude Code, and SPEC.md in `docs`

docs · tools · closed · filed 2026-12-26, asked by the user

How to work with Pasthon stood only in the user's own settings, which every project reads. Decided with the user, 2026-12-26 (Claude's proposals; that `SPEC.md`
belongs in `docs`, with a name like the others there, is the user's): `skills/pasthon` has a `SKILL.md` of a page with the steps, and `writing-pasthon.md`, a
symbolic link to the one in `docs`, so that there is one copy. `SPEC.md` is `docs/spec.md` now. "SPEC §4.5" stays the way to name a section of it.

Tried on a new session (Sonnet), asked for a program without a word about the skill: it took the skill first, read the guide, looked units up with
`pst query`, and had a right program with tests in half a minute.

### #485 What markup a comment has: backticks around code, and indented examples

language · language server · closed · filed 2026-12-25, when the user saw Markdown in the comments of `Workers`

SPEC §2.4 gave a comment no markup, while the comments of std and lib had backticks (some 9,000 lines), and 12 of their files ``` fences. The language
server sent them to the editor as Markdown, so that a `*`, `_`, `<` or `#` in one could be shown as something else.

Decided with the user, 2026-12-25 (Claude's proposal): two forms and nothing else. Code stands between backticks, and an example stands four spaces
further in than the text, below an empty line. No bold, headings, links or tables, as a comment is mostly read in the source.

Done the same day: the fences are gone, and `commentMarkdown` in compiler/Lsp.pst makes both forms code for hover and signature help, and
puts a `\` before what else Markdown would take for its own. Case lsp.comments. A warning for a name in backticks that doesn't exist any more
was named, and isn't decided: it isn't known how many false ones it would give.

### #484 Questions left by the AI trials: `query symbols` as text, a leak check that says it looked, `lend` for a procedure

language · std · tools · questions for the user · closed · filed 2026-12-25, from #387

- `pst query symbols` as text (#372): both AIs of 2026-12-20 wrote a script to read its JSON. Decided with the user, 2026-12-25: `--text`, a declaration
  on each line with the first line of its doc; JSON stays the default. It was there already: since #451 the answers of `pst query` are text, and
  `--json` gives JSON. Nothing to do.
- A debug build that finds no leak says nothing, so one can't see that it looked. Decided with the user, 2026-12-25: it stays silent.
- `lend` of `C` takes a `function(Ptr[T]): R`, and a C procedure such as `qsort` gives nothing: `xs.lend(p => qsort(p, ...))` is `E0306`, whose advice (a
  procedure type) leads nowhere there. The AI wrote a function around `qsort` that returns `Done`. Decided with the user, 2026-12-25 (Claude's
  proposal): a `lend` with `procedure(Ptr[T])` beside each. Tried the same day and taken back: with both, each `xs.lend(p => f(p))` of today
  goes to the procedure and is `E0300`, "expected no value (the lambda is a procedure)". Of two routines of one name that take a lambda, what the
  lambda gives doesn't choose. So it needs a rule for overloads (SPEC §6.7), or a name of its own. To decide with the user.

2026-12-25: done. Decided with the user (Claude's proposal): the one for a call that gives nothing has a name of its own, `xs.lendTo(p => qsort(p, ...))`,
for the same ten kinds of list as `lend` (SPEC §4.13), on both platforms.

### #331 Try what is new in v0.15 on an AI that doesn't know it

documentation · closed · decided with the user, 2026-12-19: docs/language-changes.md goes for every change

Rule 4 of docs/language-changes.md for what came before the rule was there, before v0.15 is
tagged: procedures that can fail (`: Err[E]`), `distinct`, `resource record`, `Iterable` and no
needless `iter()`, `indexed`, `indexOf`, `count`, `toSet`, `var` in function types, routines
through a `ref` (when `this: T`, when `ref T`), `try` before a kept result, and makers (#329).
Rules 1 to 3 are to be checked for each as well.

2026-12-25: tried, with the trials of #328 and #387: seven programs of new AI sessions with the guide and the compiler only, all of which work. Right
at the first attempt: procedures with `: Err[E]`, `procedure(var State)` as a type and a maker of such routines, `resource record`, a loop over
an own collection through its `iter` (no needless `iter()`), `toSet`, `indexed`, `count`, `try` in tests and before a result, and which `self` a routine takes. Two
currencies that must not be added became two records with a `plus` each, not `distinct`, which keeps them apart as well. What the guide lacked is in #387.

### #387 What the AI trials of 2026-12-20 found: gaps in the guide, and messages that don't name the repair

docs · compiler · lib · closed · filed 2026-12-20, from the trials of #378, #374, #362, #335 and #330 (docs/language-changes.md, rule 4)

Two new AI sessions with the guide and the compiler only wrote eight programs (sources in the trial's scratchpad, copied
below where needed). All eight work. Chosen right at once: `toString`, `iter` and `equals` in the unit of the type and
unexported (#378), `toTable(this: List[Order], width)` under a name of its own (#378), the own `describe` beside
`Shapes::describe` (#374), a `Weak` parent in a tree, and after a leak made on purpose the report was called excellent (#335),
`Json::parse` for JSON of unknown form (#330), and no `printf` as a value (#362). Not tried by them: a routine of the
compiler as a value, as they wrote `for x in xs do sqrt(x)`, which is right too.

What went wrong, to repair:

The guide lacks:
- **JSON by type** (#330): the one sentence promises `JsonCodec::decode[List[Item]](text)`, and nothing says that the record
  stands in a unit with exported fields, that `procedure reflection()` with `reflect[Item]()` asks for the codecs, the command
  of `tools/Reflect.pst` with `--pst`, and `uses JsonCodec, Items, ItemsReflect`. The AI had to read `std/Reflect.pst`. And one
  line for which unit: `Json` and `parse` for an unknown form, `JsonCodec` for a known one.
- **C**: no example of an `external "libc.so.6"` block, of `...`, of `uses C` and `"text".toCString()`.
- Small: a real literal needs a `.` (`1.0e20`); a list, option and so on print with `writeln` as `[a, b]`; `sort(less:)` and
  `sort(key:)`; `{x:-8}` pads after; `x.toRoundedString(maxDecimals: 2)` beside `{x:0:2}`; a program that ends with an error
  (`writelnError`, `halt(1)`, `try` only in a routine); the body of an own `iter` (`return this.items.iter()`); that a list
  assigned is a copy; that a parameter can be assigned (W0803 asks for it).
- The guide's example record `Order` is also a type of `System`: in a unit each use is `E0110`. Another name in the guide.

Messages that don't lead to the repair:
- `E0700` for `Decodable` or `Encodable` says to write a `decode`; it should name `reflect[T]()` and `tools/Reflect.pst`.
- `E0300` "expected CString, found String" doesn't name `.toCString()`.
- `E0300` "expected procedure(Integer), found overloaded function" for `each(writeln)` doesn't say `x => writeln(x)`.
- `E0320` "no function 'join' is visible" for a `List[Item]` doesn't say that `join` is in `Strings`, for a `List[String]`.
- `E0300` "found Integer; convert with Real(...)" after `E0007` for `1e20`: a follow-on with wrong advice.
- A label `Ok(Some(line)):` gives `E0040`, and `Ok(None):` gives `E0020` "'none', not 'None'", which would bind anything.
  Patterns don't nest yet (#348): both should say so.
- A lambda for a `procedure(T)` whose body calls a function: "expected no value, found Int32" names no repair, and
  `x => _ := f(x)` is `E0104` "'_' is a discard and can't be read" with `E0040`. See the question below.
- Every check of a program that uses `Json` prints five `W0812` of `lib/json/Json.pst` (`wrapper`). The seed is v0.17 now,
  so `Json` can be written with `distinct` (#315), and a program shouldn't see warnings of a library at all.

Questions for the user:
- How a lambda drops the result of a function where a procedure is expected: allow `x => _ := f(x)`, or let such a lambda
  drop it. The AI declared C's `printf` as a procedure to get on.
  Decided with the user 2026-12-20: `x => _ := f(x)` is allowed as the body of a lambda where a procedure is expected, and
  nothing else of statements; the message for a body that gives a value there names it. To build after #348, which changes
  the parser too.
- `pst query symbols` as text (#372): both AIs wrote a script to read its JSON.
- A debug build that finds no leak says nothing, so one can't see that it looked.

2026-12-20: done, but for the questions above, which are left for the user, and the lambda that calls a function, which
waits for the first of them.
2026-12-20, the lambda: `x => _ := f(x)` is the body of a lambda where a procedure is expected, also one that can fail
(SPEC §4.11); the value is dropped as by the statement. `_ :=` stands only before the whole body: in a branch, or anywhere
else in an expression, it is `E0040`, which says so, where it was `E0104` with a second error. For a function type it is
`E0300`. The `E0300` "expected no value (the lambda is a procedure)" names `_ := ...` and has the fix, if the body is a
call; a branch gets neither, as `_ :=` can't stand there. The guide has the rule, `pst ast` shows `drops=true`, `pst fmt`
keeps it, and tests/RandomPrograms.pst writes such lambdas for the seeds that end in 4 or 9, with `var` parameters and
values that are counted. No routine of std, lib, tools or examples only dropped a value for a lambda. The language server
and the MCP tools (rule 6): the fix is a code action as any other, and hover, definition, references and completion in such
a body work as in any expression; nothing in `Lsp` or `Mcp` had to change. Cases build.dropping-lambdas and
check.dropping-lambdas; 500 random programs (seeds 2000 to 2499) agree in all their builds. Still to do: the trial on a new
AI session.
- The guide has a section *JSON* with both ways and when (`JsonCodec` with `tools/Reflect.pst` for a known form, `Json` and
  `parse` for an unknown one), an `external` block with `...` and `toCString()` and when to write one, the program that
  ends on an error, and the small things. Its example record is `Purchase` of a unit `Orders`, as in examples/reflect,
  also in the SPEC and the doc comments of `Reflect`, `JsonCodec`, `XmlCodec` and tools/Reflect.pst. Its examples were
  compiled and run. Nothing else in them clashes with `System`: the own `filled` goes before that of `System`.
- `E0700` for `Decodable` and `Encodable` of `Reflect` says what is still to do: `reflect[T]()` in `reflection()`, the
  command of `tools/Reflect.pst`, the generated unit in `uses`; for a type of a program, that it has to be in a unit. The
  compiler knows the two traits by their unit and name, as it knows `toCString` of `C`.
- `E0300` for a `String` where a `CString` is expected says `.toCString()`, with a fix if the file uses `C`. For a routine
  with several of its name where a function type is expected it gives the lambda, `item => writeln(item)`, with a fix,
  if one of them can be called so: as many parameters, `var` at the same ones, a procedure for a procedure. The names
  of the lambda's parameters are ones that the file doesn't have.
- `E0320` names the unit that the file doesn't use and the program has loaded, if its routine takes the value
  ("it is in unit Strings"), or takes the same generic type of something else ("the 'join' of unit Strings ... takes
  List[String]"). A program without `uses IO` has not loaded `Strings`, and gets no hint.
- A malformed number has no type, so nothing follows from it; `1e20`, `0x1F` and `0b101` have a fix.
- `Ok(Some(line)):`, `Ok(None):` and the same after `is` are the new `E0055`, which shows the form in two steps (SPEC §7.6).
- Warnings in units of std and lib are left out of the check of a program (SPEC §15.1). They were already, but for a unit
  that only another unit of its library uses, as `Json` through `JsonCodec`: it wasn't known as one of the library. `Json`
  has `distinct` now (#315).
The language server and the MCP tools (docs/language-changes.md, rule 6): the new fixes are code actions and are applied
by `pst_apply_fix`, and `pst_check` leaves out the same warnings; the two cases have that. Nothing in `Lsp` or `Mcp` had to
change. Checked by hand: hover, completion, `pst query symbols` and `pst index` show the types of `Json` as
`JsonNumber = distinct String`, with `distinct` as their `typeKind` where it was `wrapper`.
Cases check.repair-hints, check.library-warnings and reflect.codecs. Still to do: the trial on a new AI session
(docs/language-changes.md, rule 4).

2026-12-25: the trial (four programs: orders, steps that may fail, settings in JSON, C's `qsort`). `_ := ...` as the body of a lambda was used at once,
and right. Repaired of what it found: the guide says that a lambda has its own copy of what is around it, that each record in one needs its own
`reflect[T]()`, that tools/Reflect.pst takes `--pst`, and how a test looks at the text of an `Err`; `E0341` for a captured
variable names a `ref` or a `var` parameter; `E0809` names the `if` expression that takes the value first; and a text block on one line is one
error (`E0012`), not three. The questions that are left are #484.

### #328 Two questions left by #327: `this: R` for a resource record, and a needless `ref`

language · questions for the user · closed · filed 2026-12-19, by the agent of #327

- Since #327 `r.up()` finds a routine for a `T` through a `ref T`. A resource record exists only
  behind `ref`, and a parameter of type `R` is `E1103`, so its routines still take `this: ref R`,
  while `destroy` takes `var this: R`. Should `this: R` and `var this: R` be allowed for it? It
  can't be copied, so such a routine always works in place, also where it can reach the same
  record another way.
- Should a routine that takes a `ref T` and needs only its fields get a warning? Counted over
  `pst ast`, routines whose first parameter is a `ref` to no resource record, and those of
  them that use only fields, or call only others that do: std 27 of 27, lib 106 of 106,
  compiler 779 of 1194, the ports about 109 of 165. Not each of them can change: where another
  reference changes the same value during the call, `var this: T` gives another result.

Decided with the user, 2026-12-19, on the first: yes, for every resource record, if it doesn't
mislead an AI. `this: R` and `var this: R` are allowed, for `this` only; a variable, another
parameter, a field, a result or a list of type `R` stays `E1103`, whose message says `ref R` and
has the fix. The condition is tested by rule 4 of docs/language-changes.md before it is merged,
on a new AI session: a task that writes a resource record with routines that read it and that
change it; one that keeps one in a field and passes one to a routine as an ordinary argument
(where `R` without `ref` would be the mistake to expect); and one that changes an existing
unit in which some routines take `ref R`. If the sessions go wrong more often than with
`ref R` for all, or need more rounds with the compiler, it isn't merged, and the user hears why.

On the second, measured 2026-12-19 for the user's question whether `ref` is faster (release
build, a record of 16 numbers and 4 strings, 100 million calls, ms): reading `this: Big` 336,
`this: ref Big` 360, `this: Big` through a `ref` 359; changing 456, 397, 397; putting a copy in
a list 512, a `ref` 413. So a routine isn't faster for taking a `ref`; keeping or sharing large
values is where it pays.

Decided with the user, 2026-12-19, on the second: yes, where the compiler is sure: the routine
uses only fields of `this`, and nothing it does can reach the same value another way, so that
`this: T` or `var this: T` gives the same result. With a fix. Where it isn't sure it says
nothing. Not for resource records, as long as the first isn't settled.

2026-12-19: the second is done: warning `W0815`, with a fix that writes `this: T` or
`var this: T` (SPEC §6.6). "Sure" is worked out over the program that is checked: how `this` is
used, what the routine and all it calls can reach through arguments, fields, functions and C
that calls back, and at each call whether it stays allowed and works on the same value. The fix
takes the routines along that are called for the same `this`; ApplyFixes does fixes that share an
edit at once. Found: std 2, lib 34, all changed; compiler 669 of its 1194, applied to a copy that
then builds the same compiler byte for byte, as fast (#334). In copies of the ports, moved to
v0.15 and with their first parameters named `this`, of the routines of a `ref`:
telegram_downloader 16 of 72, lindeboom 10 of 10, deflower 10 of 11, widgetlink 0 of 1, batchpad
has none, did 21 of 63 (counted with the errors that moving it leaves to do by hand). Most of the
others are for resource records, or a trait asks for them. Still to do: the first question, and
rule 4 of docs/language-changes.md for the warning and the guide's question.

The warning was tried on two new AI sessions, 2026-12-19: an account that two customers share had
`ref Account` in the customer and `var this: Account` in the routines, right in one go. A tree of
folders had `this: ref Folder` only where the reference is kept, after one `W0815`. It leaked at
first, as it followed the guide's own example, which had a strong `parent`; the guide has `weak`
now. See #335.

2026-12-25: the first question is done: `self: R` and `var self: R` (SPEC §11.1). The trial came first, with two new AI sessions, the same three
tasks (those above) and each a guide and compiler of its own. With the new form no error was about a resource record, and each routine had the
`self` that fits it: `add(var self: Log, ...)`, `lineCount(self: Log)`, `shareWith(self: ref Pool, other: ref Pool)`, which keeps it. With
`ref R` for all, the session wrote `procedure flush(var self: Log)` anyway, got `E1103`, and had to move what `destroy` and `flush` share to a routine
that takes the fields, as `destroy` could call neither. Both found the sentence of the guide by which every other parameter is a `ref R`.

A `self: R` can't be changed, as it says which routines do; nor captured by a lambda, which would copy it (`E1103`, names `self: ref R`). The guide
has the two gaps they met: the value of a `return` is no condition for `is`, and when a resource of a top-level `let` goes. `lib` and the samples
take the new form; `std` and `W0815` for resource records wait for the release (#483). Cases build.resource-self and
check.resource-self; tests/RandomPrograms.pst writes both forms.

### #477 A warning for `.value()` after a check that could have given the value

compiler · request · closed · filed 2026-12-25, when the user asked whether `.value()` can go altogether

`if o is None then return 0`, and then `return o.value() + 1`, asks twice, and the second asks with a panic. The language takes the
value at the check: `let n := if o is Some(x) then x else return 0`, or `if o is Some(x) then` around what uses it. By a rough count
of the text, about 700 of some 1,700 uses of `.value()` in compiler/, lib, examples and did stand within six lines of a check with `is`.

Decided with the user, 2026-12-25 (proposed by Claude): `.value()` stays, for what is always there unless the program has a bug, and
this, #478 and #479 take away the uses that aren't that. The warning has a fix where it surely does the same. Then count again.

2026-12-25: done, as decided: `W0824` (SPEC §9.3), after an `if o is None then` that leaves, in the branch of `if o is Some(_) then` and after its
`and`, and in the `else` of `if o is None then`; the same for a `Result`. It is said once for each check, and only of a variable or a field of one, not
through a `ref`, that doesn't change in between (in a loop: anywhere in it). Not for `a is None or b is None`, and not of what a lambda does. The
`askedTwice` walk in compiler/Typecheck.pst. The fix is there where the value has a name: the one in the label, or that of a
`let x := o.value()` right after the check. Case check.asked-twice.

It said this of 103 places here (compiler 90, std 6, lib 7, examples and tools 0) and 260 in a copy of did. The fixes changed 29 and 53, and what
was left here was changed by hand; the copy checks without errors after its fixes. Counted again, uses of `.value()`: compiler 406, now 312; std
231, now 225; lib 187, now 179; examples 150.

### #411 `Processes`: a program that runs beside this one, its output as text, and stopping all that it started

library · request · closed · filed 2026-12-20, from the sample Runner (#388)

`run` starts a program, waits for it and gives its status. That is all there is, and a task runner, a test runner (as
`tests/Run.pst`), an editor that calls a compiler and a server that starts helpers each need a little more:

- **Stopping reaches one process.** A worker that is asked to stop ends the program that its `run` waits for, with
  SIGTERM. For `run(path("/bin/sh"), args: ["-c", "sleep 20; echo done"])` that is the shell: the `sleep` goes on for
  its 20 seconds, with the output file open. The tests of examples/runner left four of them behind before their commands
  became `exec sleep 20`, and the README of the sample says that a stopped task may leave what its shell started. Asked:
  the child in a process group of its own (`setpgid` between `fork` and `exec`), and the signal to the group, as an
  option of `run` or always. The same goes for `timeout`.
- **The output only goes to a file.** Runner wants what a command wrote as a text, to print it whole. It names a file
  in a temporary directory for each task, reads it back and removes it (`carryOut` and `caught` in
  examples/runner/Execution.pst), and so does `tests/Run.pst`. Asked: a `run` that gives the output with the status,
  through a pipe, perhaps with a limit on its size.
- **No program that runs on while the caller does something else.** A child is waited for in a job or a worker, which
  is fine for Runner, as it wants several at once anyway. A handle for a started child, with a `source()` for its end,
  `stop()` and its status, would let one `wait` watch a child beside a window or a socket without a thread for it.
  To weigh: with jobs and workers there it may not be needed.
- **`path` is a file, not a name.** `run` calls `execv`, so `run(path("touch"), ...)` fails with status 127 unless the
  program is in the current directory. Runner writes `/bin/sh` and its tests `/usr/bin/touch`, which is `/bin/touch` on
  another system. Asked: a name without a `/` looked for in `PATH` (`execvp`), or a `findProgram(name): Option[Path]`.

Measured with it, `examples/runner/bench.sh`: 300 tasks that each run `true`, in 10 layers of 30, release build, i5-6500,
best of five, against `make` on a Makefile of the same graph:

| | runner | `make` |
|---|---|---|
| one at a time | 465 ms | 252 ms |
| 4 at once | 116 ms | 65 ms |
| `runner --dry-run` (reads the file, makes the graph, a job for each task that asks its files) | 5 ms | |

1.5 ms a task against 0.8 ms. `strace -c -f` of the run with one worker: 300 `clone` and 300 `execve` (0.07 ms each),
600 `wait4`, 600 `poll` of which 300 are broken off by the end of the child and started again, 300 `pidfd_open`, and 1,500 `openat`; 0.15 s in the program and its
children, 0.21 s in the kernel. `make` starts its children with `vfork` or `posix_spawn`; `run` forks a program with
threads, and waits with `poll` on a pidfd and two `wait4`. Low priority: it is half a millisecond for each program
started, which no task that does anything notices.

**Decided with the user, 2026-12-20, the first point:** `run` puts the child in a group of its own, and a stop or a timeout
ends the whole group, the child and all that it started; a job object on Windows; always, no option.

**Decided the same day, the last point:** `run` looks for a name without a `/` (or a `\` on Windows) in the directories of
`PATH`, on Windows also with `.exe` behind it; a name with a separator is a file, as it was, so a `tool` in the current
directory is `path("./tool")`. Not found is an `Err` that says so, in place of the status 127. 
**Decided the same day, the second point:** `runForOutput` takes what `run` takes but `output` and `errors`, and gives a
record with `status`, `output` and `errors`, the last two as `String`; output that isn't UTF-8 is an `Err`. `run` stays as
it is.

**Decided the same day, the third point: no handle.** A program that runs beside this one is a `run` or `runForOutput`
inside a job or worker, which gives the `source()`, the `stop()` (of the whole group) and the result. One way, not two.

2026-12-20: the last point and the second are done: `run` and `runForOutput` look for a name in `PATH`
(`programFor` in std/Processes.pst and Processes.windows.pst), and `runForOutput` gives a `ProgramOutput`, read
through two pipes at once (`poll` on Linux; on Windows `PeekNamedPipe`, as anonymous pipes can't be waited for).
Runner's `Execution` and tests/Run.pst use it in place of their files; `compilerPath` of `PasthonSource` no longer
searches `PATH` itself. Left: the first point, the process group, which waits for the user's answer on what a
child that reads the terminal and Ctrl-C at the terminal should do (with it, Runner's tests can drop
`exec sleep 20`), and the handle for a running child.

**The first point again, decided with the user 2026-12-20** after the builder found that a group of its own, always, stops a
child that reads the terminal (SIGTTIN: `pst run` of a program with `readln()` would hang) and keeps Ctrl-C from the child
and all it started: as shells do. A child that reads this program's terminal while this program has it in the foreground
gets a group of its own and the terminal with it (`tcsetpgrp`), and `run` takes the terminal back when the child ends;
Ctrl-C then reaches the child and its children, and this program goes on with the status. A second `run` at the same time
doesn't get the terminal, and waits on it if it reads it. A child that doesn't read the terminal gets a group of its own and
nothing more. A stop or a timeout ends the whole group in both cases. To build; then Runner's `exec` workaround goes.

2026-12-20: the first point is done. `launch` in std/Processes.pst puts the child in a group of its own
(`setpgid` in the child and in this program, whichever comes first), and gives it the terminal with
`tcsetpgrp`, SIGTTOU blocked in that thread alone, when it has no `input`, the standard input is a terminal
and this program's group has it in the foreground; it takes it back when the child ends, also after a stop
or a failure. A timeout is now this program's: SIGALRM to the group at the deadline (`kill(-pid, ...)`), in
the place of the child's `setitimer`, which reached the child alone; a stop sends SIGTERM and SIGCONT to the
group. Decided by the builder: a child with the terminal that is stopped (Ctrl-Z) stops this program's group
too (`kill(0, SIGTSTP)`), and after `fg` gets the terminal back and SIGCONT, as without that the terminal
hung with this program waiting for a stopped child; it is noticed by asking each 20 ms, as a pidfd doesn't
wake for a stop. On Windows the child starts suspended, goes into a job object with
`JOB_OBJECT_LIMIT_KILL_ON_JOB_CLOSE`, and a timeout or a stop is `TerminateJobObject`; when the child ends
by itself the limit is taken off before the job is closed, so what it left running goes on, as on Linux. Tests:
the unit's "a timeout ends what the program started too" (`run` and `runForOutput`, by a marker in `ps`),
and the case processes.groups: a worker that is stopped leaves no `sleep`, `pst run` of a program that reads
a line under script(1), and Ctrl-C there. Runner's tests and examples.runner no longer write `exec`. `pst
lsp`, `pst mcp`, `query` and `index` were checked: nothing to change, as nothing of the language changed and
hover shows the new text of `run`. Left: the handle for a running child, still a question.

Closed, 2026-12-25: all four points are decided and done (the handle for a running child: decided against).

### #385 After the next release: `System`'s `contains(x, xs)` and the external `hash` get other names

library · closed · filed 2026-12-20, from #378

The names of what the language calls only take the form that it calls, but the code generator of v0.17 calls these two of
`System` by their names, so the seed needs them: `contains[T](x: T, xs: List[T])` for `x in xs`, and the external
`hash[T](x: T)`. The check leaves them alone. Once the seed has #378, rename them here and in compiler/Lower.pst, and take
the exception out of `misuse` in compiler/Typecheck.pst.

2026-12-24: the seed is v0.20, but its code generator looks for both by these names too: #378 only changed which forms the check takes. So it takes
two steps. The compiler of v0.21 looks for `isAmong(x, xs)`, which `System` has beside `contains(x, xs)`, and knows an external `hashOf(x)`. Once the seed
is v0.21: `contains(x, xs)` goes, `hash(x)` becomes `hashOf(x)` in `System`, and the exception goes out of `misuse`.

Done, 2026-12-25, with v0.21 as the seed: `System`'s `contains(x, xs)` is gone, as `isAmong` is what the code generator looks for, and the
external `hash(x)` is `hashOf(x)`. `misuse` names neither any more; what it still lets through in `System` are the operators and what is for any type.

### #448 A member of an enum can't be named through an alias of the enum

compiler · bug · closed · filed 2026-12-21, found while building #403

With `export Script = Inner::Script`, `Script.Greek` is `E0306`, "'Script' is a type, not a value". SPEC §4.2 says that an
alias and its type can be used for each other everywhere, and #194 mended the same for records without fields. So
`std/UnicodeProperties.pst` writes its enums out by hand, next to the tables that a tool writes, with a test that they
agree. After the fix, see whether those can become aliases (std is built by the seed only where the compiler uses it).

Done, 2026-12-25: `enumOf` in compiler/Resolve.pst follows an alias to its enum, through other aliases and units, and `Alias(1)`
makes a member. Hover and go to definition show the enum's member. The enums of `UnicodeProperties` stay written out: they
are what a reader looks up, and as aliases their members would stand among the generated tables; the test keeps the two in step.

### #481 `try` of an `Option` gives `Err(None)` where the routine's error can be `None`

language · request · closed · filed 2026-12-25, by the user, who expected it

A procedure can't use `try` on an `Option` (`E0508`), as it has no `None` to return. Where its error type is `None`, or a union with it,
`: Err[None | String]`, or a function's is, `Result[Integer, None]`, a `None` is to go up as `Err(None)`. A routine that gives an `Option` still gives
`None`, and with another error type it stays `E0508`: a missing value has no text.

Decided with the user, 2026-12-25.

### #479 The panic of `.value()` on an `Err` doesn't say what the error was

std · bug · closed · filed 2026-12-25, with #477

`Integer.parse("abc").value()` stops with `panic P0005: value on Err`. The text of the error is what one needs to know. It is to be in
the message where the error has a text.

Decided with the user, 2026-12-25 (proposed by Claude).

Done, 2026-12-25: `panic P0005: value on Err: 'abc' is not an integer`, by the error's `toString`, else as a failed `assert` shows a value. The compiler is no larger for it.

### #478 `try` of an `Option` in a test fails the test on `None`

language · request · closed · filed 2026-12-25, with #477

`let x := try [1].first()` in a test is `E0508`, whose message says to write `.value()`. A `try` of a `Result` there fails the test with
the `Err` (#443). On an `Option` it is to fail the test too, and say that the value was `None`, and of what. About 600 uses of `.value()` are in tests.

Decided with the user, 2026-12-25 (proposed by Claude).

Done, 2026-12-25: the test says `try failed: names.first()` and `it is None`. 13 lines in the tests of lib and examples say `try` now.

### #476 W0821 for what an Option or a union variant holds

compiler · request · high · closed · filed 2026-12-25, from did (its #85)

W0821 sees a `var` that copies a field, is changed and is put back. It doesn't see the same done
with what a `Some` or another variant holds, where `Some(var x)` (§9.5) changes it in place:

```pascal
if loco is Some(l) then
    var registered := l
    register(var registered, set)
    loco := Some(registered)       { fix: if loco is Some(var l) then register(var l, set) }
```

The Option still holds the old value while the copy is changed, so each change copies all of it.
did had this in four places on its location store (maps of thousands of entries): while a data
set loaded in slices, every slice copied the whole store (did eedae62 fixed them with `Some(var
l)`). Also wanted for `var x := o.value()` that is changed and put back with `o := Some(x)`, and
for a `case` arm `Variant(v):` whose copy goes back as `Variant(changed)`. The fix the warning
gives: the `var` pattern.

Tried on 2026-12-25, a release build: adding 20,000 numbers one by one to a list in a record in an `Option` takes 53 ms with the copy
and 1 ms with `Some(var l)`; `pst check` says nothing of the first. `fieldCopy` in compiler/Typecheck.pst is what sees a field.

Done, 2026-12-25: `heldCopies` in compiler/Typecheck.pst. The fix is there for a label's name, in an `if`, a `while` or a `case`, also in a
pattern inside another; not for `value()`, which panics on `None`. Not said where something else of the same variable changes in the branch, as
`var l` doesn't allow that there (`E0610`). did still has 38 such places, as a check of a copy of it shows: 31 with the fix, after which the copy still checks.

### #472 After the next release: `this` and `This` go

language · request · closed · filed 2026-12-25, from #471

v0.21 reads `self`, so the compiler and the units that it uses say `self` too. `this` and `This` are names like any other. A routine
whose first parameter is called `this` is `E0055`, once for a file, with the fix that `W0823` had; an unknown `this` or `This`
elsewhere is told the new word. `W0823` is gone. A program that still has the old words follows docs/renames-v0.22.md.

### #475 What the AI trial of 2026-12-25 found: gaps in the guide

docs · closed · filed 2026-12-25, from the trial of #468 to #474 (docs/language-changes.md, rule 4)

A new AI session (Sonnet) with the guide and the compiler only wrote four programs. All four were checked without an error or a
warning at the first attempt, and their tests pass. Chosen right at once: data loaded once as a `const` whose value calls the loader,
with `is Err(e)` at start (#468), `self` (#471), whole numbers as reals (#469), parentheses where `or`, `and` and `shl` meet (#470),
a table of lambdas in a `const`, and a counting command made in a routine with a `ref` (#474). It then tried the wrong ways
on purpose, and called the messages of `E0103` and `E0819` clear. Not met: the messages for Pascal's words (#473), as it wrote none.

The guide lacked, and says now: that a constant can hold functions, and which (it had guessed); that a count needs a parameter in every
routine on the way (asked to count behind a fixed signature, it printed a number that it derived); that `this` in the declarations of
std is `self`; that a program can have tests; that `pst test FILE` leaves out the units it uses; where a relative path
starts under `pst test` and `pst run`; `m.get(k)`.

### #474 A function in a constant can keep a `ref`, so that the constant changes

language · bug · closed · found 2026-12-25, when the user asked whether a constant is read only all the way

`Next = counter()`, where `counter` gives `() => bumped(n)` with `n` a `ref`, gave 1, 2, 3 for three calls of `Next()`: a hidden
global variable, which #165 was to rule out. `E0819` looked at the types in a constant, and what a function keeps isn't
in its type. All else held: no part of a list, map, record or union in a constant can be changed, and a copy is a copy.

Decided with the user, 2026-12-25 (proposed by Claude): a function in a constant is written there, as a routine's name or a
lambda, as for a `sendable` parameter (`E0840`). Done, at any depth: in lists, maps, records with their defaults, unions, branches and
`for` expressions; a lambda there keeps nothing that can change. A call that gives data can do what it likes. No constant in
compiler/, std, lib, examples, tools, did or Lindeboom breaks the rule.

### #473 An error for a word or form of Pascal should name Pasthon's own

language · request · closed · filed 2026-12-25, from #466 (decided with the user)

`ord(c)`, `nil`, `exit` and `longint` are only an unknown name, and `//`, `(*`, `+=`, `#13` and `'text'` "expected an expression"
or an unexpected character. Each gets a message that names what Pasthon has: `Integer(c)`, `None`, `return`, `Int32`, `{ text }`,
`x := x + 1`, `'\r'`, `"text"`. So do `chr`, `succ`, `pred`, `writeln(a, b)`, `begin`, `array[0..9] of T`, `(* *)` and
`var x: T = 5`. A fix only where one repair is surely right. The language doesn't change.

Done, for all of these and for `sizeof`, `dispose`, `IntToStr`, `StrToInt`, `set of T` and Pascal's names of number types, in any
case of letters. A likely name of the program's own, as `result`, `word`, `low` or `copy`, gets none: the hint would mostly be wrong.

### #466 Investigate: where Pasthon differs from Turbo Pascal and Free Pascal without need

language · request · closed · filed 2026-12-25, from the user

Pasthon has Pascal's words, but each rule was decided by itself, and none was held next to Pascal's as a whole. Asked for: a
comparison of the language with Turbo Pascal (7.0) and Free Pascal (its own mode and `objfpc`), to find deviations that aren't
needed. For each difference in words, operators and their priorities, declarations, statements, types, literals, and the names
of the routines of `System` that Pascal has too:

- what Pascal does, from the manuals of both, not from memory;
- what Pasthon does, with its section of SPEC, and the reason, if SPEC §1 or an issue here gives one;
- whether it is needed: it follows from indentation, from safety or from another decision; or it is a deviation without a
  reason, with what it would take to go back to Pascal's way.

The result is a list for the user to decide on, not a change. Known to start with: `not` binds tightest in Pascal, and above
the comparisons here (#463).

2026-12-25: compared, in [pascal.md](pascal.md). Most differences follow from SPEC §1 or an issue. To decide:

1. A whole number is a `Real` where one is expected, or beside one: `let r: Real := 5`, `r * 2`. Proposed: yes. A variable
   still isn't converted.
2. `1e20` is a real number. Proposed: yes.
3. `i + 2 and 3` and `a or b xor c` need parentheses, as Pascal gives them another value. Proposed: yes; compiler/, std, lib,
   tools and examples have none.
4. Pascal's words and forms get a message that names Pasthon's: `ord`, `chr`, `succ`, `nil`, `exit`, `longint`, `//`, `(*`,
   `+=`, `#13`, `writeln(a, b)`, `'text'`. Proposed: yes.
5. `self` and `Self` instead of `this` and `This`. Proposed: only if Pascal's word is to go first here; nothing else is gained.
6. `;` between groups of parameters. Proposed: no.

Decided with the user, 2026-12-25:

- 3: such a mix needs parentheses: an error that shows both readings.
- 5: `self` and `Self`, as Turbo Pascal's word is `Self`. `this` was the user's choice, to stay away from Python's `self`, as
  Python is no example for the language; that Pascal has the word too wasn't seen then.
- 1 and 2: yes. The user asked what the rule that a real has a point is good for: for an AI, or for inferring types. It is
  in the first lexer (2026-11-08) without a reason. What it gives is that the text alone tells the type; inferring doesn't need
  it, as a literal already takes another integer type, and an AI writes `r * 2`. Built as #469.
- 3 is #470, 5 is #471, 4 is #473 (yes, for all of them). 6: no.

### #468 Data loaded once at start can't be read where it is needed without passing it through every caller

language · request · closed · reported 2026-12-25, from did (the user asks to consider a new mechanism)

There are no global variables (SPEC §3.3), and a `const` can't hold data that is read from a file
when the program runs, nor a `ref` (E0819). So data that is loaded once at start and never
changes after that has to be handed down as a parameter to everything that might, somewhere
below it, read it.

Seen in did (a port of the iD map editor), its issue #85. iD keeps one shared
`LocationConflation`: the regions (location sets) that presets, the name-suggestion index
and the community index are valid in. They are registered once at start and then only read.
The one routine that needs them, matching a preset to a map feature
(`match(presets, entity, graph)`), is called from about forty places: validations,
actions, fields, the sidebar, labels. In iD it reads the shared object. In did the choices are:

- pass the store as a parameter to every caller of `match`, and to their callers, though
  only `match` reads it;
- put a copy in each structure that is already passed around (the preset index, the
  name-suggestion matcher, the community index), so three copies are built from the same
  data (what did does now: src/Did.pst:396-397, src/lib/CommunityIndex.pst:86);
- build one value at start as a `frozen let` (#355, SPEC §11.2) and put it into those
  structures: one value, never copied, readable by every worker. That settles the cost,
  but each structure, and so each routine that reaches `match`, still has to carry it.

Other data of the same kind in did: the presets themselves, the translations (did's
`CoreLocalizer` gets around this with a `MainLocalizer` default parameter), the country
borders, the icon directory, and the preferences directory.

`frozen let` (#355) already makes such data one shared value for all threads; what it
doesn't change is where the value can be read: it is a top-level `let`, which routines don't
see (§3.3), so it still goes down as a parameter. This issue is only about that reach.

Asked for: consider a mechanism for reading such a `frozen` value anywhere, keeping what "no globals" protects: no hidden changing state, routines that
can be tested alone, and work that can run beside the main thread (#217's jobs in did).
Some forms to weigh:

- a `frozen` unit-level value, given once by the program before first use (an error to
  read it before or to set it twice); being `frozen`, it is immutable and already safe to
  share between threads;
- an implicit or context parameter: declared on a routine, filled from the caller's own
  context parameter or from a value the program puts in scope, as Scala's `using`, Odin's
  `context` or Haskell's implicit parameters do;
- or nothing new: passing the `frozen` value down stays the way, and SPEC says so.

The result is a decision for the user, not yet a change.

Decided with the user, 2026-12-25: a global is fine as long as it is a `const`, whose value can then come from code that
runs with the program. That is how constants work already: the value can call any routine, is made at its first use, once for
all threads, and never changes (SPEC §5.1). Tried with a file, from another unit, in three jobs at once, and with a file
that isn't there. SPEC §3.3 and §5.1 and the guide say so now; before, only a detail of §5.1 did.
`frozen let` stays (the user asked): it is for what depends on what a routine is given, as the world that Lumen is told to draw and
the names that the wiki's `Export` gets.

### #471 `self` and `Self` instead of `this` and `This`

language · request · closed · filed 2026-12-25, from #466 (decided with the user)

Turbo Pascal's word is `Self`. The seed, v0.20, only reads `this`, so in two steps: first both are read, with a warning and
a fix on the old ones, and compiler/ and the units of std that it uses keep `this`; after the next release the old words go.

Done, the first step: `self` and `Self` are the words in std, lib, tools, examples, tests and all texts and messages. The old ones are
read as the same words, with `W0823` once for a file and one fix for all of it (SPEC §2.6). Completion offers only the new
ones. The rest is #472.

### #470 A mix of operators that Pascal reads differently should need parentheses

language · request · closed · filed 2026-12-25, from #466 (decided with the user)

`i + 2 and 3` is `(i + 2) and 3` here and `i + (2 and 3)` in Pascal, where `and` is as strong as `*`, and `or` and `xor` as
strong as `+`. An error that shows both readings, for:

- `and` with `+` or `-` on either side, and `or` and `xor` with one on their right: `a + b or c` is the same in both;
- `and` with `*`, `/`, `div`, `mod`, `shl` or `shr` on its right: `x and y shl 2` is `(x and y) shl 2` in Pascal;
- `or` with `xor` on its right: `a xor b or c` is the same in both.

What stays: comparisons (`x >= 0 and x < width`), `a and b or c`, and mixes that mean the same in both (`c shr 8 and $FF`,
`bits or x shl 4`). compiler/, std, lib, tools and examples have none of those that become errors.

Done: `E0325`, on Booleans and on integers, with a fix that keeps what the program does (SPEC §9.1, docs/renames-v0.21.md).

### #469 A whole number should be a real where one is expected, and `1e20` is a real number

language · request · closed · filed 2026-12-25, from #466 (decided with the user)

`let r: Real := 5`, `r * 2`, `r > 0`, `sqrt(2)` and `[1.5, 2]` were `E0300` or `E0305`, and `1e20` was `E0007`, though a
literal does take another integer type and `1e20` can be nothing but a real.

Done: a whole number in the source is a `Real` or `Real32` where one is expected, and beside one (SPEC §4.1). A variable is
still converted by name. Of overloads, one for an integer goes first (§6.7), so no call that was right calls another
routine now. `5 / 2` stays an error, also where a real is expected: it would be 2.5 there and an error in `let x := 5 / 2`.

### #467 Gtk: a click in a `completingEntry` as an event, and filling its list without opening it

library · request · high · filed 2026-12-25, from did (its #122), porting iD's `combobox.js`

iD opens the whole list on a click in the field (its `mouseup`: the left button, no text selected), and fetches the options
when the field gets the focus, without showing them. `completingEntry` gives no event for a click, and `setSuggestions` always
opens the list of an entry with the focus. So a field such as Surface shows no choices until one types, and did keeps `combo`
there, which has a button.

Done 2026-12-25: such a click gives a `Click` event; the entry opens nothing by itself, as iD first fetches all options for an
empty text, which only the program can. `setSuggestions(widget, options, complete:, open: false)` leaves a closed list
closed, for Up, Down or a click to open, and an open one open. `simulateClick` clicks in a `completingEntry` too. Checked for
rule 6 of language-changes.md: nothing to change. In release v0.21.

### #465 An `if` statement can't have its `else` on the same line, and an `if` expression can

language · request · filed 2026-12-25, from the user, while looking at #464

`let a := if n > 100 then "big" else "small"` is right, and `if n > 100 then writeln("big") else writeln("small")` is
`E0040`: an `else` had to start a line, "because a statement ends with its line". The same words on one line are then allowed
or not by whether they are a value, which is inconsistent.

Decided with the user, 2026-12-25: the `else` of an `if` statement may stand on the line of its `then`, where the body before
it is on that line too, also as `else if`. It may still start the next line. An `else` belongs to the nearest `if` that can
have it, as before: in `if a then x := if b then 1 else 2` to `if b`. An `else:` stays an arm of the `case`. The formatter
keeps the form that is written, and gives each `else` a line of its own where the whole doesn't fit on one.

Done 2026-12-25: the parser takes such an `else` where the body before it is a simple statement on the line of its `then`
(`afterThen` in `Parser`), and tells the formatter where those of statements are. Elsewhere, after `else f()`, `do f()` or a
call, it stays `E0040`. The formatter had a bug here that is gone with it: a last line of a block with `if c then a else b`
as its value, too long for a line, was `E0050`; its `else` now goes on the next line. SPEC §7.2 and §15.3 and the guide
have it. The syntax tree is that of the form over two lines, so the random programs, `pst lsp`, `pst mcp`, `pst query` and
`pst index` needed nothing. The compiler itself can write it after the next release. Not tried on a new AI: it is the form
that they expect. Cases: build.else-on-line, fmt.else-on-line.

### #464 `else` after a one-line branch may start the next line

language · request · low · filed 2026-12-25, from the user, by Claude while bringing Lindeboom's grammar of Pasthon to v0.20 · won't do: as decided with the user

Lindeboom (#143) has a grammar of Pasthon, `pasthon/examples/pasthon/pasthon.ldb`, that accepts and rejects the same 1,593
files of v0.20 as the compiler. What a grammar can't say, it asks a hook in Pasthon, which looks ahead at the tokens or their
text. A tool that reads Pasthon with a grammar of its own (an editor's highlighting, tree-sitter, Lindeboom) pays for it; the
compiler barely does.
One of its 23 hooks is for `else`: after a branch on the `if`'s line, `else` may start the next line, so the grammar has to
look three tokens ahead to see that `else:` there is an arm of the `case` around the `if`, not its `else`. `else` only on the
branch's line, or only at the start of a line, would need none.

Asked for: whether `else` keeps both places.

Decided with the user, 2026-12-25: `else` keeps its places, and gets one more, on the line of an `if` statement (#465). Asked
as well: `_:` instead of `else:` in a `case`, so that an `else` always belongs to an `if`. The user prefers Pascal's word.

### #463 `not` has two priorities

language · request · low · filed 2026-12-25, from the user, by Claude while bringing Lindeboom's grammar of Pasthon to v0.20 · won't do: it keeps both, now in SPEC §9.1

Lindeboom (#143) has a grammar of Pasthon, `pasthon/examples/pasthon/pasthon.ldb`, that accepts and rejects the same 1,593
files of v0.20 as the compiler. What a grammar can't say, it asks a hook in Pasthon, which looks ahead at the tokens or their
text. A tool that reads Pasthon with a grammar of its own (an editor's highlighting, tree-sitter, Lindeboom) pays for it; the
compiler barely does.
Two of its 23 hooks are for `not`: after an operator it takes the next operand only (`x = not y`), elsewhere all of
`not a = b`. One priority would need none; `x = not y` would then need its parentheses, as Python wants them too. (Pascal
also has one priority, but there `not` binds tightest.) The table of SPEC §9.1 has only the one above comparisons.

Asked for: whether `not` keeps its second priority.

Decided with the user, 2026-12-25: `not` keeps both places, as `x = not y` makes sense as it is read. SPEC §9.1 didn't
mention the second; it does now.

### #462 A pattern is told from a value by its capital

language · request · low · filed 2026-12-25, from the user, by Claude while bringing Lindeboom's grammar of Pasthon to v0.20 · won't do: as decided with the user

Lindeboom (#143) has a grammar of Pasthon, `pasthon/examples/pasthon/pasthon.ldb`, that accepts and rejects the same 1,593
files of v0.20 as the compiler. What a grammar can't say, it asks a hook in Pasthon, which looks ahead at the tokens or their
text. A tool that reads Pasthon with a grammar of its own (an editor's highlighting, tree-sitter, Lindeboom) pays for it; the
compiler barely does.
Four of its 23 hooks are for patterns: `Ok(v)` binds `v`, `Ok(Max)` compares with `Max`, and `Ok(Some(x))` is a pattern in a
pattern, told apart by the capital and by what follows. Marking one of them, `Ok(var v)` or `Ok(= max)`, would need none,
and would let a value in a pattern have a lower-case name.

Asked for: whether a binding or a value in a pattern gets a mark.

Decided with the user, 2026-12-25: no mark. The capital decides it, as no variable can have one (`E0020`), a pattern
tests variants only, never values, and `var` in a pattern already means a name that can be changed.

### #461 A directive on the line above a declaration looks like a call

language · request · low · filed 2026-12-25, from the user, by Claude while bringing Lindeboom's grammar of Pasthon to v0.20 · won't do: as decided with the user

Lindeboom (#143) has a grammar of Pasthon, `pasthon/examples/pasthon/pasthon.ldb`, that accepts and rejects the same 1,593
files of v0.20 as the compiler. What a grammar can't say, it asks a hook in Pasthon, which looks ahead at the tokens or their
text. A tool that reads Pasthon with a grammar of its own (an editor's highlighting, tree-sitter, Lindeboom) pays for it; the
compiler barely does.
Six of its 23 hooks are for directives, and before the hooks they were most of the work in prediction. `route("GET", "/")`
on the line above a routine is a directive in a unit and a statement in a program; `inline let x := ...` is told from a call
only by the `let` further on; a header may have directives before it. #58 chose this so that the parser needs no names
resolved, and decided against `@`. A grammar sees it differently: it has to read past the directive to see what follows.
Directives only on the line of what they qualify would need no hook; #58 makes that exception already for a program's top
level.

Asked for: whether directives stay allowed on lines above a declaration.

Decided with the user, 2026-12-25: they stay allowed. Several directives, or one with long arguments, keep short lines
that way, and the compiler has no trouble reading them.

### #460 Words that are keywords in one place only

language · request · low · filed 2026-12-25, from the user, by Claude while bringing Lindeboom's grammar of Pasthon to v0.20 · won't do: as decided with the user

Lindeboom (#143) has a grammar of Pasthon, `pasthon/examples/pasthon/pasthon.ldb`, that accepts and rejects the same 1,593
files of v0.20 as the compiler. What a grammar can't say, it asks a hook in Pasthon, which looks ahead at the tokens or their
text. A tool that reads Pasthon with a grammar of its own (an editor's highlighting, tree-sitter, Lindeboom) pays for it; the
compiler barely does.
Eight of its 23 hooks are for words that are keywords only where a declaration starts: `program` and `unit` in the header,
`test`, `directive`, `operator`, `resource` before `record`, and `distinct`. As keywords, as `enum` and `wrapper` became,
they would need none. A program could then no longer have a variable `test` or `unit`; #220 already lets keywords be field
names and named arguments, which takes much of that cost.

Asked for: whether these become keywords, all or some.

Decided with the user, 2026-12-25: they stay names. They are good names for variables (`unit` in `Time` and
`TimeFormat`, `distinct` in the compiler's `Lower`), and only a tool with a grammar of its own would gain.

### #315 After the next release: `wrapper` goes, and a `destroy` needs a `resource record`

language · filed 2026-12-18, from #254 and #175

v0.14, which builds the compiler, can't read `distinct T` (SPEC §4.4) or `resource record`
(§11.1). So what it has to build still has the old forms: `wrapper` for `Some`, `Ok` and `Err` in
`System`, five types in lib/json (`Json`) and eleven in `Ast`, `Tokens` and `Types`; and `File` in
`Files` and `Files.windows` isn't marked. When the seed is a release that has #254 and #175:

- `pst run tools/ApplyFixes.pst` on those files rewrites them. The case check.repo then stops
  leaving out their `W0812` and `W0813`. In `System` and `Json` the field is called `value`
  already, so nothing changes for who uses them.
- `wrapper` goes, as the user decided in #254: the keyword, `W0812`, `E0811`, `isWrapper` in
  `Ast`, and `"wrapper"` as a `typeKind` of `pst index`, in `PasthonSource` too. SPEC §2.6, §4.4,
  §15.5, §16 and the grammar name it, and the case check.is-errors has one. To look at then:
  whether to say how to write it, for who still has one.
- A `destroy` for a record that isn't marked becomes an error, as the user decided in #175.
  `E1108` says that of a distinct type already; `W0813` goes.

Decided with the user, 2026-12-18: a C record (§10.5) may not have a `destroy`, and can't be a
`resource record`: it says what memory looks like to C. It goes in a field of a resource
record. So `W0813` becomes an error for it too.

2026-12-20: the five types of `Json` are written with `distinct` (#387): the seed is v0.17, which
reads it, and builds `Json` for the compiler's `Lsp` and `Query`. Nothing changes for who uses
them, and the case check.repo no longer leaves out its `W0812`. The rest is still to do.

**Done 2026-12-24**, for v0.21. `wrapper` is a name like any other. Where a list of fields follows it, it is `E0051`, the error for a word that is no longer
written, which says how to write it and has a fix; proposed by Claude and agreed with the user, for who knows only the old form. `W0813` is `E1108`,
for a C record too. `E0811` is gone.

### #311 After the next release: the compiler's procedures that can fail, and `W0811` becomes an error

language · filed 2026-12-18, from #184

v0.14, which builds the compiler, can't read `procedure save(...): Err[String]` (SPEC §6.1). So
compiler/ and the standard units that it loads still write functions that give
`Result[Done, String]`: seven in `Resolve`, `Link`, `Mcp` and `Query`, and 49 in `Binary`,
`Files`, `Processes` and `Time`, with their Windows files. When the seed is a release that has
#184:

- `pst run tools/ApplyFixes.pst` on those files makes them procedures. A call of one gives the
  same type, so no caller changes. The case check.repo then stops leaving out their `W0811`,
  and check.done-functions counts them in `Files` (19 now).
- `W0811` becomes an error with a code of its own in chapter 16, as the user decided in #184,
  and the docs/renames file of that release says so. To look at then: the function that the
  fix leaves alone, with a `return f()` inside an expression.

**Done 2026-12-24**, for v0.21: the compiler and std have such procedures now, and `W0811` is `E0517`, with the same fix. A function
with a `return f()` inside an expression has no fix: it is written anew by hand.

### #304 The release after v0.15: `W0809` becomes an error

language · filed 2026-12-18, by the agent of #286, as decided there

Since #286 the rule of the dot holds for every routine: one whose first parameter is `this` is
called with the dot, and any other isn't. In v0.15 the other form is a warning with a fix, so
that programs can apply it (docs/renames-v0.15.md). After that release it becomes an error
with a code of its own in chapter 16's E05xx, and `W0809` goes. The compiler, std, lib and
tools have none. To look at then: the calls where both forms stay possible (SPEC §6.6), and
a local variable with the name of a routine without `this`, which has no fix.

**Done 2026-12-24**, for v0.21: `E0516`, with the same fixes. It counts for the units of a library too, where the warning was only for who checks it.
While the compiler tries which overload a literal fits, it doesn't count, as the call has its type all the same.

### #322 After the next release: `System` loops over an `Iterable` without `iter()`

library · filed 2026-12-18, from #317

v0.14 compiles `System`, and can't go over a `C: Iterable[J]` with a `for`. So `sum`, `any`,
`all`, `find` and `collect` there say `for x in this.iter() do`. Once the seed is v0.15 they can
say `for x in this do`, as SPEC §4.14 tells others to. Measure it first: a loop over a list is
then the compiler's own also in a debug build. Until then the case check.repo leaves out their
warnings `W0814` (#324); take that out of it too.

**Done 2026-12-24**, also in `count` and `toList`. Measured over a list of 2 million numbers, in ms, before and after: in a debug build `sum` 8.1 and 1.3, `any` 11.0
and 3.8, `all` 10.4 and 4.4, `count` 11.1 and 5.9, `find` 10.5 and 5.5, `collect` 18.1 and 12.8. A release build is as fast as it was.

### #310 After the next release: the compiler's calls without names that aren't needed, and `m.keys()`

language · filed 2026-12-18, from #306 and #305

`this` no longer counts for `E0530` (#306), but v0.14, which builds the compiler, still asks
for the name in `s.find(part: "x")`, `s.startsWith(prefix: "he")`, `s.split(separator: ",")`,
`p.relativeTo(base: dir)` and the like. They keep it in compiler/ and in the standard units that
the compiler loads: `Clock`, `Encoding`, `Files`, `Paths`, `Processes`, `Strings` and `Time` have
such calls, also in their tests. When the seed is a release that has #306:

- Take these names out there, where nothing else needs them: about 280 calls. `percentEncode(keep:
  "/")`, `toHex(digits: 4)` and `join(separator: ", ")` keep theirs, as they tell something.
  `p.resolve(rest: "a")` goes with them, though `rest` was never asked for with a text.
- v0.14 takes a name before parentheses for the field, also one that can't be called (#305).
  So `System` avoids `m.keys()` in `toList` and writes `keys[String, Integer](m)` in the test
  of removing from a map, and the compiler calls its routines `runtime`, `labels`,
  `operatorOf`, `embedded` and `fieldValues` without the dot. Those get the fix of `W0809`, and
  the case check.repo stops leaving these warnings out.
- tools/Rename.pst keeps the names as long as a program may have to run it with v0.14 or older.

**Done 2026-12-24**: 318 names in the compiler, std and Json, of `find`, `startsWith`, `endsWith`, `split`, `relativeTo`, `resolve` and `globMatch`, and those of
tools/Rename.pst. The routines that have the name of a field are called with the dot, and `m.keys()` is written so in System.

### #440 After the next release: `plus`, `minus`, `times` and `negate` of the `Bits` types in System

std · filed 2026-12-21, from #438

System has the routines that the operators are (SPEC §4.4) for each number type, so a number meets a trait that asks
for an operator. The `Bits` types (#438) have none yet: their bodies would be `a + b` on a `Bits8`, which v0.19, the
seed that builds the compiler with System, refuses (`E0305`). So a generic routine whose trait asks for `plus` doesn't
take a `List[Bits64]`. After the release: the four routines for each `Bits` type, and SPEC §4.4 and System's comment
lose "but the `Bits` types".

**Done 2026-12-24**, in another way than planned. The plan was `function plus(a, b: Bits8): Bits8` with the body `a + b`, as the other number types
had it. The user pointed out that this is the wrong way around, as `+` is what stands for `plus`. So the arithmetic of all 14 number types is
declared in `System`'s block `external "pst"`, without a body, and the compiler makes the same instructions for the routine and for the operator. The checker
still types the operands of an operator on numbers by itself, and doesn't look `plus` up among its overloads: the rules and messages for operators stay
what they were. The compiler, Ledger,
Synth and TimeTour came out byte for byte the same, in debug and release.

### #444 After the next release: the compiler's routines that only pass on to the variants go

cleanup · filed 2026-12-21, from #433

v0.19 builds the compiler and doesn't know a call on a union that goes to its variant (#433), so compiler/AstDump.pst keeps
two routines whose `case` only passes on: `typeOrExpr(this: TypeOrExpr, ...)` and `armBody(this: ArmBody, ...)`. After the
release: give the variants' routines one name each and call that on the union, and look for others in compiler/ and the units
of std that it uses. Also `withType` in Typecheck and `with` in Lsp, which stand for the body of a `for` expression as a
block (#439).

**Done 2026-12-24**: the four routines of AstDump that print a part of the tree are all `tree`, and `typeOrExpr` and `armBody` are gone. A search for others in
compiler/ and std found none. `withType` stays: it now serves three places. So does `with` in Lsp, as it returns out of a loop, which a block can't do for
its item.

### #439 After the next release: `for` expressions with blocks in the compiler and `Paths`

cleanup · filed 2026-12-21, from #437

v0.19 builds the compiler and can't read the body of a `for` expression that is a block (#437), so compiler/ and the
units of std that it uses keep the `for` statements that only fill a list because the item needs lines before it.
`W0806` points at them with "write '... := for ... do', with the lines below it and the item on the last", and
check.repo leaves those warnings out for compiler/ and std/Paths.pst (`later` in its case). After the release: take
the fixes where the block reads better, as std, lib and examples did, and drop that filter.

**Done 2026-12-24**: all 14 loops of the compiler and that of Paths read better so. `check.repo` no longer leaves `W0806` out.

### #443 After the next release: `try` in the tests of the units that the compiler uses

cleanup · filed 2026-12-21, from #431

v0.19 builds the compiler and checks the tests of the units that it uses, and refuses `try` in a test (#431). So the
tests of those units keep taking the values of their setups with `.value()` on a `Result`, which fails without the
error, where std, lib and examples now write `let x := try f()`: System, Files, Paths, Env, Processes, Time and Clock
of std, lib/json, and the others that the seed compiles with the compiler. After the release: their
`let x := ....value()` of a `Result` in a test become `try`, as `pst check` tells which `.value()` are of an `Option`
(`E0508`).

**Done 2026-12-24**: 29 setups, in Files, Clock, Processes and Json. The other `let x := ....value()` in tests take the value of an `Option`.

### #459 `Gtk`: the width that a widget needs

library · request · high · filed 2026-12-24, by did

iD hides the labels of its toolbar when the bar doesn't fit. did can't see that: it knows only the width that a widget has (`width`). did
proposed `ui.naturalWidth(widget)`, and the minimum too.

**Done 2026-12-24**, both: `naturalWidth` and `minimumWidth`. They aren't enough alone: a button never gets narrower than its label, so a window
with the bar in it doesn't either, and nothing overflows. The bar goes in a `scroller(1, fixedWidth: true)`, and its natural width is compared
with the width of the scroller. The test does so.

### #458 `contains` on a `Map` is an error that doesn't say to write `key in m`

diagnostics, or library · request · filed 2026-12-23, found by Claude while building a game

```pascal
program HasMap

uses IO

var m: Map[Integer, String] := [:]
writeln("{m.contains(3)}")
```

`E0511`: "no overload of 'contains' takes (Map[Integer, String], integer literal); candidates: contains(Set[T], T) ...;
contains(BitSet[T], T) ...". What is meant is `3 in m`, which works on a `Map` as it does on a `Set`. The message names only the other
two types, so it reads as if a `Map` can't be asked for a key; the game got a helper with `m.get(key) is Some(_)` because of it.

`"cottage".contains("cot")` and `indexOf` on a `String` get the same bare message with the same candidates, while `"cot" in "cottage"` has a good
one: "search a string with Strings' 's.find(part: ...)'". The calls could say that too.

Asked for, one of the two:

- the message says it: "to ask whether a 'Map' has a key, write '3 in m'"; or
- `contains` for a `Map` too, next to those of `Set` and `BitSet` in `System`, so that all three can be asked in the same two ways.

**Done 2026-12-23**, the message only, as Claude proposed and the user agreed: a routine would be a second way to ask what `in` asks. `m.contains(k)` of a
`Map`, a `List` or an `Array` now says `write 'k in m'`, with a fix for editors and `pst_apply_fix`; `s.contains(part)` and `s.indexOf(part)` of a `String` say
`s.find(part: ...)`.

### #453 Investigate: the date and time features of the JDK that ThreeTen-Backport doesn't have

library · request · filed 2026-12-22, by the user

`java.time` came with Java 8, and the backport, whose source #452 reads, has the features of then. The JDK has gone on since. To
investigate: what is new in `java.time` and its subpackages in the later versions, up to the newest JDK and not only the installed
Java 21, and what of it ours should have.

Known so far, from comparing the public methods of the backport with Java 21 for #452:

- `Duration`: `isPositive`, `truncatedTo`. `LocalDate`: `datesUntil`, `ofInstant`, `toEpochSecond`. `LocalTime`: `ofInstant`,
  `toEpochSecond`. `OffsetTime`: `toEpochSecond`. `Clock`: `tickMillis`. The interface `InstantSource`.
- `DateTimeFormatter`: `localizedBy`, `ofLocalizedPattern`. `DateTimeFormatterBuilder`: `appendDayPeriodText`, `appendGenericZoneText`.
- Behaviour that changed without a new method, such as the rounding of `Duration.toMillis` and an `Instant` read with an offset: see
  #452.

**Looked into 2026-12-23** with Java 27.0.1.1, installed by the user beside 21. How: the public methods of all classes of `java.time` in both; the Java
programs of the case std.java-time run in both (17,960 lines, the calendars' texts besides); each pattern letter at 1 to 6 long, the styles and a
dozen skeletons, written and read, in three locales. Oracle's release notes can't be read by a program; what a search shows of them agrees.

From 9 to 21: the methods listed above are all in ours since #452, `InstantSource` as a `Clock` without a zone. From 21 to 27:

| New or changed | In | Ours |
|---|---|---|
| ISO texts take short offsets: `+01` in each type, and `+0100`, `+010030` in an `Instant` | 27 (JDK-8210336) | as Java 21: only `+01`, and not in an `Instant` or `OffsetTime` |
| A lenient formatter reads any kind of space for a space, as the no-break space that newer CLDR writes before `PM` | 23 (JDK-8324665) | no |
| `Instant.plusSaturating(duration)`: the first or last instant instead of an overflow | 26 (JDK-8368856) | no |
| `Duration.MIN` and `Duration.MAX` | 26 (JDK-8366829) | no |
| `Instant.until(instant)`, a `Duration` | 23 (JDK-8331202) | `Duration.between(a, b)` does it |
| The range of `InstantSeconds` is that of an `Instant`, not of a 64-bit number | after 21 (JDK-8212895) | as Java 21 |
| Names from a newer CLDR: 00:30 is `in the morning`, not `at night`; without a locale `CE` and `GMT+02:00`, not `AD` and `CEST` | the data | English is as Java 21 |
| `DateTimeFormatterPatternProvider`, for a program that brings its own locales | after 21 | `DateNames` is that |

Nothing else differs, also not in the zones, the calendars' dates and the messages of mistakes.

**Done 2026-12-23**, proposed by Claude, with the user's yes: all of the table but `until`, the names and the provider, and Java 27 is the measure from now on.
`Newer.java` of the case std.java-time makes 892 lines of calls in Java 27, and ours gives the same, as it does for the older programs of the case. It
found a fault of ours: `isoInstant()` read an offset past 18 hours. Two things differ in words only: what an error says of an offset that there can't be,
and the English names, which stay those of Java 21.

### #457 A `Real` constant with a conversion in it is 0.0 in a program that uses `Workers`

compiler or runtime · bug · filed 2026-12-23, found by Claude while building a game

```pascal
program RealConv

uses IO, Workers

const
    Hours = 16
    X = Real(Hours)

let work := jobs[Integer](atOnce: 1)
work.add(() => 1)
for n in work.awaited() do writeln("job {n}")
writeln("X: {X}")
```

`pst run` writes `X: 0.0`, and should write `X: 16.0`. Without `Workers` and the job it is right. No error or warning: the program goes on with the
wrong number. In a larger program with the constant in a unit, `10.0 / Real(HourTicks)`, the value was also seen as 16.0 instead of 0.625, and as 0.0
with a slightly different main program, so it isn't always 0.

- Wrong: `Real(Hours)`, `10.0 / Real(Hours)`; in the program or in a unit; in a job and in the main thread, also before the first job.
- Right: `0.625`, `10.0 * 2.0`, `6 * Hours`, `"h{Hours}"`, `[Hours, 2]`.
- Seen in debug and release builds of v0.19-84-g4cb69a9d, and in v0.19 and v0.17 with `10.0 / Real(Hours)`.

**Done 2026-12-23.** The cause: in a program with threads such a constant is worked out once and put in a word that all threads share. For
that word the compiler wrote only the last byte of the instruction (`inGlobal` in `X86.pst`): right for whole numbers, but the `movsd` of a `Real`
became `adc`, so nothing was stored or read. A `Real32` was wrong too. What the compiler works out itself, as `10.0 * 2.0`, never took this way.
The test is `Constants.pst` of `build.workers`.

### #454 A check looks into the routines of std that a program doesn't use

compiler · speed · filed 2026-12-22, measured for #452

`pst check` and `pst build` check the body of each routine of each unit that a program uses, directly or not, at some 35 µs a line. A program
that uses only `Files` checks the 4700 lines of `Time` for one type: 0.17 of its 0.32 s. Release builds leave the code out, so what is made is the
same.

Proposed by Claude: for a unit of std or lib that the program doesn't have in its own directory, check the bodies only of what is called, from the
program on. A fault in another body is then not reported, but those are std's own, and `pst check std` finds them. To look at first: what
`Reflect`, hooks and the language server need of a body that nobody calls.

**Closed 2026-12-23, not done.** The user: not worth the extra code, as programs are usually large, the saving comes once per build, and nobody
notices 0.1 s. It was built for `pst check` and the language server (4cb69a9d) and taken out again. That saved 0.1 s whatever the size of the program
(one with `Files` 0.22 to 0.12 s, the compiler 1.76 to 1.66 s), for a second way to check that each later change would have to keep in mind. W0815,
references and callers need the bodies of std; the tests for that stay (`Callback.pst` of `check.needless-ref`, `query.std`).

### #455 A program with the name of a standard unit takes the place of that unit for `toString`

compiler · filed 2026-12-22, found by the case build.ir while building #452

`program Numbers` with a unit in `uses` that shows a `BigInt` was `E0421`, "BigInt can't be shown in a string: its unit, 'Numbers', has no 'function
toString'", in the file of that unit: the compiler looked for the unit of a type by its name, and found the program. It came up as `Time` uses
`Numbers` now.

**Done 2026-12-22:** the unit of a type is found by its file.

### #452 All of date and time after `java.time`: the types of the JDK, and what they do

library · request · filed 2026-12-22, by the user; split from #258

The dates and times of std were made after Joda-Time. Its author reworked it into `java.time`, which is in the JDK (JSR 310), and
mended what was wrong in it. Ours has to follow that. The user, 2026-12-22: it is about all the classes that came from
Joda-Time, to be converted to those of the JDK, or all of the date and time code is written anew. And the rule: **it
functions the same**. What a type of the JDK does with a value or a text, ours does; where Joda-Time differs, the JDK is right.

#258 put this as a comparison of "`Time` and `Clock`", which reads as two classes. They are our two units, which hold all of
it: `Instant`, `Duration`, `LocalDate`, `LocalTime`, `LocalDateTime`, `Weekday`, `Zone`, `Period`, `Interval`, `DateTime`,
`DateNames`, and the clock and zones of the system; some 2300 lines with their tests.

What the JDK has, against ours:

| JDK | Ours |
|---|---|
| `Instant`, `Duration`, `Period`, `LocalDate`, `LocalTime`, `LocalDateTime` | the same names, by Joda-Time's rules |
| `ZonedDateTime` | `DateTime` |
| `ZoneId`, `ZoneOffset`, `ZoneRules`, `ZoneOffsetTransition` | `Zone`, for all of them |
| `DayOfWeek`; `Month` | `Weekday`; a month is an `Integer` |
| `Clock`, `InstantSource` | `now()` in the unit `Clock`; no clock as a value, to give a test |
| `OffsetDateTime`, `OffsetTime`, `Year`, `YearMonth`, `MonthDay` | none |
| `DateTimeFormatter` and its builder, `ResolverStyle`, `FormatStyle`, `TextStyle` | patterns as a text, with Joda-Time's letters, and `DateNames` |
| `ChronoUnit`, `ChronoField`, `TemporalAdjusters`, `IsoFields`, `WeekFields` | `daysBetween`, `plusDays` and the like |
| `java.time.chrono`: the Japanese, Minguo, Thai and Hijrah calendars | none |
| none (ThreeTen-Extra has it) | `Interval` |

Known to differ, tried in Java 21 with the pattern `dd-MM-yyyy`: `1-3-2026` and `1-1-26` are errors there and dates here, as
`dd` is two digits and `yyyy` at least four; `31-02-2026` is 28 February there and an error here. Without a pattern,
`2026-02-31` is an error there too. `ResolverStyle.STRICT` makes it an error with one.

**Decided with the user, 2026-12-22** (Claude's proposals, but for the rule in 2):

1. The main types of `java.time` and the formatter, and as the last stage the Japanese, Minguo, Thai and Hijrah calendars.
2. The JDK's names for the types (`ZonedDateTime`, `DayOfWeek`), and Pasthon's style for the routines (SPEC §2.5):
   `localDate(y, m, d)` for `LocalDate.of`. The user: the style is Pasthon's, but **no functionality is lost**. So each public
   method of a JDK type gets its counterpart, or a line here that says which routine or operator does the same.
3. What throws in Java gives a `Result` where it comes from a text, and a panic where the program is wrong (§12).
4. `Interval` stays, by ThreeTen-Extra's rules.

**Proposal (Claude's): write it anew**, type by type from the JDK's, and take from the present code what gives the same: the
arithmetic of the calendar, and reading the zones of the system.

How to know that it functions the same: the tests that exist, and Java's own answers. Both suites were looked up, not
downloaded, on 2026-12-22:

- **OpenJDK 21**, `test/jdk/java/time` in openjdk/jdk21u: `tck` (105 Java files, 2.4 MB), what every `java.time` has to
  do, and `test` (79 files, 0.9 MB), of the JDK's own implementation. GPL version 2; the header of `TCKLocalDate` also gives
  the BSD notice that its first version had.
- **ThreeTen-Backport**, `src/test/java` in ThreeTen/threetenbp: 86 files, 1.7 MB, by the same author, BSD 3-clause. It has
  a test class for nearly every type wanted here, the formatter and the zones among them.

Proposed: port the tests of ThreeTen-Backport, with its notice, and its source is the one to read. It is in `~/dev/threetenbp` since
2026-12-22, outside this repository. Of 35 types, it lacks some 15 public methods of Java 21, and `InstantSource`. The name of
each method in Pasthon is in docs/java-time.md, agreed the same day. Where the JDK has
gone on since, the installed Java 21 is asked, and its answers are kept as the expected ones, so that our tests don't need Java.

**Done 2026-12-23**: all of it is built, and stands in the place of the old `Time` and `Clock`: `Time` has the types and their arithmetic, `Clock` the
clocks, `now` and the system's zones, `TimeFormat` the formatter, its builder and `DateNames`, with English built in (`dateNames(locale)` of `lib/icu`
gives other languages), and `Calendars` the Japanese, Minguo, Thai Buddhist and Hijrah calendars. What differs between Linux and
Windows is in `ClockSystem`. The case std.java-time makes the same calls in Java and in Pasthon and compares the answers. What it found:

- The JDK of now isn't ThreeTen-Backport in all: `Duration.toMillis` and `Instant.until` round toward zero, quarters are added as years
  first, an `Instant` is read with an offset. Java 21 is followed.
- **A fault of the JDK**: `LocalDateTime.plus(256, HALF_DAYS)` adds 1 day, where 128 is right, as its `Instant` does. Its newest source
  has it too. The user, 2026-12-22: ours is correct, so it adds 128.
- `until` is a word of the language, so `until(end, unit)` is `unitsUntil`, and `until(date)` is `periodUntil`.
- `Period.parse` of the JDK lets an `ArithmeticException` out for some numbers that are too large. Ours is an `Err`, as for each text.
- Two more faults of the JDK, which ours hasn't: `LocalDateTime.with` of a week-based year throws a `ClassCastException`, and `range` of a
  week field throws for a date in the outermost weeks of the range.
- `ofDays` and `ofHours` are of `Duration` alone. A `Period` of days is `period(days: n)`, an offset `zoneOffset(hours: 1, minutes: 30)`.
- The calls that panic have the JDK's messages, with our names of the fields (`NanosecondOfSecond`).
- The tests of ThreeTen-Backport are translated by a program, `port/port.sh` in the case std.java-time-tests: 1281 tests, and those that
  expect an exception, which make 756 calls (std.java-time-mistakes). 1228 tests or rows are left out, each with its reason in
  `port/skipped.txt`: most give a `null` or are about Java's serialized form. The tests of the calendars are translated by hand, 26 of
  them (`JdkCalendars.pst`); the backport's tables of Hijrah dates are of another method than the JDK's, so they aren't. They found
  two faults that the comparison hadn't: `Duration` plus an amount overflowed at the very edge where the result fits, and
  `LocalTime.ofInstant` panicked for the first and the last instants. The tests of the formatter's inner classes are in
  `port/parsers.pst`, written by hand through the public builder, and `Rows.java` adds the rows of the backport's own providers.
- The formatter follows Java 21 where the backport is older: 12 patterns (`DD`, `F`, `A`, `n`, `N` and longer ones) and the offsets `+H` and
  `+HMM`. `FormatDamage.pst` of the case std.java-time gives it patterns, texts and numbers at random. That found an instant whose
  date in its zone is after the year 999999999, and numbers of 19 digits, which panicked; now they are an `Err`, as in Java.
- Where the formatter differs from Java, on purpose: `z` reads `BST` as `Europe/London`, where Java makes it `Pacific/Bougainville`. The
  long names of zones (`zzzz`, `Central European Time`) aren't built in: without `lib/icu` they are `GMT+01:00`. `ChronoField.DayOfMonth` has the
  name `day`, where Java has forgotten it. Added, as a pattern can come from a user: `readPattern`, which is `ofPattern` with a `Result`.
- The names of `lib/icu` are of a newer CLDR than Java 21's, so a text can differ (`n.Chr.` for `n. Chr.` in Dutch, `Monday 3 August` for
  `Monday, 3 August` in British English); of 377 texts in 13 languages 31 do. For `ofLocalizedPattern` ICU gives the lengths that were asked
  (`maandag 3 augustus` for `MMMMEEEEd`), where Java gives the nearest that it has (`ma 3 aug`).
- The calendars, compared with Java 21: dates, date-times and fields (`CalendarDates.java`), calls that panic (`CalendarMistakes.java`), and 3152 texts written
  and read (`CalendarText.java`). What differs are faults of Java's, listed in docs/java-time.md; the comparison leaves them out. With `lib/icu`, 924 texts in 11
  languages: 12 differ, by the newer CLDR (`Hijri Calendar` for `Islamic Calendar`, and the spelling of a month in Persian).
- Zones, compared for the 591 that Java 21 and the system both have, at tzdata 2026f. 477 have the same offsets at all times. The
  others differ almost only before 1970, where Java's data gives one zone the history of another (Amsterdam that of Brussels).
- A TZif file has less than Java's own data, so three things can differ. The **standard offset** has to be derived from the flag for
  daylight saving time; it isn't Java's in Paris in 1945, in Montevideo in 1923 and 1942, in Rarotonga in 1978, in Dublin from
  1968 to 1971, and in Windhoek since 2017. The time in a rule is always the one on the clock (`Wall`), where Java's may be in UTC. And
  `transitions` goes on for a year more in 25 zones before the rules take over. The offsets are the same in each case.
- Two `Clock`s are equal as in the JDK: the same kind, instant or step, and zone. One made from a function of your own equals only itself. `tick` of the JDK divides by zero in `millis` for a step under a
  millisecond, which ours doesn't.
- Input of a user: every `parse` gives an `Err`, whatever the text. Numbers that are out of range (`localDate(2026, month: 2, day: 30)`,
  `date.plusDays(999_999_999_999)`) panic, where a Java program can catch the exception; `isValidDate` and `isValidTime` ask first.
  Proposed by Claude: `LocalDate.checked(...)`, `checkedPlus` and `checkedMinus`, each a `Result`. The user, 2026-12-22: no, keep it
  like this for now.
- The type that a formatter's `parse(text)` gives is called `ParsedFields`. `Parsed`, its name inside the JDK, is also a type of `Args`, so a program with
  arguments that writes a date couldn't use both.
- The Windows form of the zones was run on Linux, on the ICU here, against tzdata: of 597 zones 42 differ, as that ICU is of 2023. Wine has no
  ICU, so there only the clock is run.
- A check of a program that uses `Files` takes 0.32 s, where it was 0.15: `Time` is twice as long, and `Files` uses it for the time of a file
  (#454).
- `with` takes a `Month`, `DayOfWeek`, `Year`, `YearMonth`, `MonthDay` or an offset too, as in Java, and `Month`, `DayOfWeek` and
  `ZoneOffset` have `get` of their field.

It changes std's types, so programs that use them change: did, telegram_downloader, deflower and our own examples and libs. The
release notes tell how.

### #456 `Gtk`: an icon of the program's own in the colour of the theme

library · request · high · filed 2026-12-23, by did (its #160 waits on it)

did wants iD's `iD-icon-info-filled.svg` on a button. `setIcon(widget, path, size)` draws the file as it is, black, beside icons of the theme that take
the colour of the text, also in a dark theme. did proposed either a `symbolic` argument of `setIcon` and `iconButton` with a path, or a
directory of icons that are found by name.

**Done 2026-12-23**, the second: `ui.addIconPath(directory)`. It serves whatever takes the name of an icon, so buttons, toggles, links and menus. A
file gets the colour if its name ends in `-symbolic.svg`; GTK decides that by the name. The test compares pictures of the same red square under
three names, and did's own icon was drawn in the dark theme.

### #451 What the AI trial of 2026-12-22 found: no way to find a unit, `pst query` as one line of JSON, gaps in the guide

tools · docs · filed 2026-12-22, from the trial on a new AI session (docs/language-changes.md, rule 4) for #350, #403 and #449

One agent, with only the guide and the compiler, wrote four programs: totals by month from lines with an amount and a date,
a port number with messages of its own, names in any script, and checks in several routines with one count. All four
passed `pst check` the first time. It wrote `Decimal.parse`, `LocalDate.parse` and `Expense.parse`; it named its reader of a
port `parsePort`, as the guide says, so `W0822` had nothing to say; it used `UnicodeProperties`; and it gave the count to
the routines as `var this`, though it thought of a top-level variable. As nothing went wrong, the trial says nothing of
the messages. What it lacked:

- **It couldn't find a unit**: it knew that it wanted exact decimals and `normalize`, and guessed `Numbers` and `Unicode`.
- **`pst query symbols` was one line of JSON**, 47 KB for `Time`; it wrote a script to read it.
- **The guide** didn't name `Decimal`, `SortedMap` or `normalize` where they are wanted, nor say that a routine doesn't see a
  top-level variable.
- **`LocalDate.parse` with `dd-MM-yyyy` takes `1-1-26`**, as the year 26. The user: `Time` is to do what `java.time` in the JDK does.
  That gives an error here, and reads `31-02-2026` as 28 February, which is an error in `Time`. See #452.

**Decided with the user, 2026-12-22 (Claude's proposals):** `pst query units` and `pst query find WORD...`; `pst query` gives text,
and JSON with `--json`; the four gaps in the guide.

**Done 2026-12-22**, but for the dates:

- The text is written from the JSON (compiler/QueryText.pst), so every request has it and the MCP tools stay as they were. New
  there are `pst_units` and `pst_find`. `pst index` stays JSON, as tools read it.
- `find` checks one program that uses all units, which takes a second; one check for each unit took ten.
- The cases that read the answers ask for `--json`. Case query.text has each request as text.

### #450 `E0814` takes the `@` of an address for a directive

compiler · diagnostics · filed 2026-12-22, found when the user asked to check `E0814`

`let p := @n`, as Pascal takes an address, said "directives are written without '@'", with a fix that left `let p := n`:
that compiles, and is the number instead of its address. And in a program, `@staticmethod` above a routine ended, after
the fix, in `E0047`, "this expression is not a statement", where a unit has "unknown directive 'staticmethod'".

**Done 2026-12-22:** an `@` is a directive's where it is the first on its line, or stands before a name and what that is for
(`(@id key: Integer)`). Elsewhere it is `E0006`, as `^` and `&` are, and names `addr(var x)`, without a fix. A name alone
on the line above a routine or test of a program that means nothing is still `E0047`, but says "unknown directive": as
`E0100` it would be left out, since that is taken for a result of the syntax error, and the program would pass. The
language server shows both as any error. Case check.directives.

### #449 Nothing is said of a routine that can only call itself

compiler · request · filed 2026-12-21, found while building #350

A program's own routine goes before that of std (SPEC §6.7), so this compiles without a word and ends with `P0013`, a stack
overflow without a place:

```pascal
function parse(text: String): Result[Integer, String]
    case Integer.parse(text) of
        Ok(n): return Ok(n)
        Err(_): return Err("no number: {text}")
```

It meant the `parse` of `Strings`. The case build.is had such a `parse`, which called `parseInteger` before #350, and an AI
may well write it. There is also no way to write which one is meant: `Strings::parse(text)` is `E0510`, as `Strings` has
one for `Integer` and one for `Real`.

Proposal: a warning for a call that a routine makes of itself on every path before it returns, whatever the arguments,
since it can't end; where the name also fits a routine of a unit in `uses`, the warning names that one, and says to give the
own one another name (`parsePort`). To look at too: whether a type and a unit can be written in one call.

**Decided with the user, 2026-12-22 (Claude's proposal):** the warning, as proposed.

**Done 2026-12-22:** `W0822`, at the first such call, where every way through a routine calls it again before it leaves
(`endless` in compiler/Typecheck.pst; SPEC §6.7). Where a unit in `uses` has a routine that takes the same and gives the
same type, or a `Result` of it with another error, the warning names that unit and says to give the own one another name;
where the unit has only one of the name, also `Strings::ofBytes(...)`. Operators and `"{this}"` in a `toString` count as calls.

- No warning where a way ends first: `return`, `try`, `assert`, `halt`, or a call of a routine with a `halt` in it. What
  isn't seen: a `halt` two routines away, which would give a warning that is wrong, and two routines that call each other.
- There is no fix: whether the name or the call has to change is the writer's choice.
- **A type and a unit in one call** (`Strings::parse` for an `Integer`) isn't added: another name for the own routine
  always works.
- Tried on compiler, std, lib, examples, tools and seven ports: none has such a routine. The trial found one wrong
  warning, `"{this}"` in System's `toString` for a type parameter, which is none now.
- The language server shows it as any warning, with `pst query explain W0822`. Case check.endless.

### #350 Whether `parseInstant(text)` and the like become `Instant.parse(text)`

std · question for the user · filed 2026-12-19, from #332

A maker is named after what it makes where a unit has several: `parseInstant`, `parseDuration`,
`parseLocalDate` and four more in `Time`, `parseBigInt` and `parseDecimal` in `Numbers`, as the table of
SPEC §2.5 has it. They take a text and differ only in what they give, so with #332 they could all be
`parse`, called `Instant.parse(text)`.

- For it: a generic routine can ask for one `parse` by a trait (§4.10), which `parseInstant` doesn't meet,
  and an AI that knows one knows them all. It is what it would guess from other languages.
- Against it: every program that uses them changes (a fix can do it), and `parse(text)` alone is `E0510` in
  a unit with several, where `parseInstant(text)` is right at once.

Proposal: yes, together with #330, which names its makers in the same way.

**Decided with the user, 2026-12-21 (Claude's proposal):** a routine that reads a text as one type is called `parse`, and
is called through its type: `Instant.parse(text)`, `Decimal.parse(text)`, `Integer.parse(text)`. A name that says the
format and not the type stays (`parseWkt`, `parseQuery`, `parseSnippet`), as do the names that EcmaScript has
(`parseFloat`, `parseInt` in lib/ecmascript). The old names go. Why: one name to know, which an AI guesses for a type it
hasn't seen, and a trait can ask for it. The price: `parse(text)` alone is `E0510` where several are visible.
Done 2026-12-21: `Integer`, `Real` (`Strings`), `BigInt`, `Decimal` (`Numbers`), `Instant`, `Duration`, `LocalDate`,
`LocalTime`, `LocalDateTime`, `DateTime`, `Period`, `Interval` (`Time`, `Clock`), `Address` (`Net`), `TypeName`
(`PasthonSource`), `Token`, `DeviceCode`, `DevicePoll` and `Provider` (`OAuth2`) are read by `parse`, called through the
type; the old names are gone. `parseNumber` of `Icu` stays, as it gives a `Real` and is named with `formatNumber`.
`Integer` and `BigInt` have a `parse(s)` and a `parse(s, base)` instead of a default, as only a routine with just the
parameters of the trait meets it. The examples name their readers so too. v0.19 builds it, so nothing waits for the next
release. The messages: `E0100` for `parseInstant` names `Instant.parse(...)`, with a fix, and the unit of std if it is
not in `uses`; so does `E0514` for `Integer.parse` without `Strings`, and `E0100` for a type of std in a unit that is
not used (`Instant.parse` without `Time`); `E0510` names the types to write also where one of the routines has more
parameters, with defaults, and lists six routines at most. `pst query def Instant.parse` and the MCP tools find a
function by the type that it gives; completion after a type, hover, signature help and `pst index` knew the form
already. The random programs read numbers and an enum so, also through a trait. `tools/Rename.pst` with the table in
docs/renames-v0.20.md moves a program, and writes `JsonValue.parse(text)` and the like for a `parse(text)` that is
ambiguous now. A `parse` of a program that gives an `Integer` goes before that of std, so `Integer.parse` in it calls
itself: #449. Cases build.parse, check.parse, query.parse. The trial on a new AI session is still to be done
(docs/language-changes.md, rule 4).

### #403 What Unicode knows of characters, available to programs: properties by name, as sets and as questions

library · request · filed 2026-12-20, from Lindeboom (`~/dev/lindeboom/pasthon`, its issue 42)

Asked for by the user: "anything useful from unicode should be made available to users". std has the data that its own
routines use (`isLetter`, the case mappings, `normalize`, `displayWidth`, `toGraphemes`); a program can't ask for the rest.
`UnicodeData` and `UnicodeWidths` are for std itself. `lib/icu` needs the C library.

Lindeboom needed the sets of `\p{...}` in a grammar, such as `\p{Nd}`, `\p{Script=Greek}` and `\p{White_Space}`, and now
carries 200 KB of tables and a tool of its own for them. That is a second copy of what `tools/UnicodeTables.pst` reads
from the same files, and it can get behind std's version of Unicode.

**What Lindeboom needs**: the characters with a property, by its name, as sorted ranges of code points; `None` for an unknown
name. A lexer generator, a regex or a font subset wants the set, not an answer for one `Char`. Roughly
`charactersWith("Script=Greek"): Option[List[...]]`. Names as the standard matches them (UAX #44, UAX44-LM3: case, `_`, `-` and
spaces don't count; long and short names), from `PropertyAliases.txt` and `PropertyValueAliases.txt`:

- General_Category and its groups (`Lu`, `L`, `LC`);
- the binary properties of `PropList.txt`, `DerivedCoreProperties.txt`, `emoji-data.txt` and `DerivedBinaryProperties.txt`;
- Script, Block and Grapheme_Cluster_Break.

**What else would be useful**, to weigh one by one; none of it is in std as far as a look at `Unicode` and `Strings` shows:

- questions about one `Char`: its general category as an enum, its script, whether it has a property, its numeric value (`٣` is 3,
  `½` a half);
- identifiers by UAX #31 (`ID_Start`, `ID_Continue`, and the `XID` ones), for whoever writes a language;
- case folding (`CaseFolding.txt`), to compare texts without case: lower case isn't the same (`ß` and `SS`);
- the boundaries of words and sentences (UAX #29), next to `toGraphemes`, and where a line may break (UAX #14);
- the name of a character and the character with a name (`GREEK SMALL LETTER ALPHA`): large, so perhaps a library;
- Script_Extensions, and confusable characters and mixed scripts (UTS #39), for checking names that strangers choose;
- the order of texts for people (UCA, UTS #10): large as well, and by language it needs CLDR;
- the writing direction of characters (Bidi_Class, mirroring), for drawing text without a library that does it.

**Where**: a program that doesn't use a table doesn't carry it, so size counts only for who asks. The sets by name are one
table of text in Lindeboom, which a program carries whole, also for one property that it names with a constant. Tables
for each property, or a constant name resolved when compiling, would avoid that.

**What there is to take**: `pasthon/tools/WriteUnicodeSets.pst` (230 lines), `fetch-ucd.sh` and `pasthon/generator/Properties.pst`
(the lookup and its tests), not committed there yet. The sets were compared with the general categories of Python's Unicode 15.0:
equal for the characters of 15.0 but for U+0295 and U+1171E. Scripts, blocks and grapheme breaks each cover every code
point once. Some names in it are ANTLR's and stay in Lindeboom: `Control` for all of `C`, `EmojiPresentation=...`, `In` before a
block. With this in std, Lindeboom drops its tables and the tool.

**Decided with the user, 2026-12-21 (Claude's proposal; that useful things of Unicode should be available is the user's
wish):** a unit `UnicodeProperties` in std. Its first part: for one `Char` `category()`, `script()`, `numericValue()`,
`isIdentifierStart()` and `isIdentifierPart()`; for a text `foldCase()`; and `charactersWith("Script=Greek")`, the
characters with a property as sorted ranges, `None` for an unknown name. A unit of its own, so that a program that doesn't
use it doesn't carry its tables. The name is a text, so who calls `charactersWith` carries the tables of all properties
(about 200 KB). The rest of the list above waits until a program needs it: words, sentences and lines, names of
characters, look-alikes, the order for people, the writing direction.

**Done 2026-12-21:** `std/UnicodeProperties.pst`, its tables in the generated `std/UnicodePropertyData.pst`, both of
Unicode 18.0 as the rest of std: `tools/UnicodeTables.pst` writes them from the same directory of files. What waits is
in #447.

- **Kinds**: `GeneralCategory` has the full names in the order of UAX #44, so a group is a range of a `case`. The
  members of `GeneralCategory` and `Script` are written in the unit itself, not in the generated one, because a member
  can't be named through an alias (`Script.Greek` is `E0306`); a test fails when they and the tables differ.
- **Identifiers** are XID_Start and XID_Continue: UAX #31 recommends them over the ID ones, as a name stays one when
  it is normalized to NFKC. `charactersWith("ID_Start")` has the others.
- **Ranges** are `Pair[Char, Char]`, which a loop takes apart (`for first, last in ...`): std has no type for a range.
  A surrogate is no `Char`, so none holds them, and `Cs` is known but has no characters.
- **Names**: a script or a block needs its property in front, as `Greek` is both. `White_Space=No` gives the rest.
- **Tables**: a property with a value for each character is a text of runs, which serves the question about one `Char`
  and `charactersWith` alike. Uppercase, Lowercase, Cased and Case_Ignorable come from `UnicodeData`, and the foldings
  are only those that differ from its lower case. Two things are there twice, for the size of programs: the letters of
  `isLetter` (6 KB instead of the 30 of all categories), and Grapheme_Cluster_Break (12 KB, 56 in `UnicodeWidths`).
- **Size** of a release build, 4 KB when empty: 49 KB with `category`, 34 with `script`, 31 with `numericValue` or
  `isIdentifierStart`, 67 with `foldCase` (54 with `toLowerCase`), 239 with `charactersWith`. Case
  build.unicode-properties checks that only the tables in use are there.
- **Speed**, over 2.9 million characters of mixed scripts: `category`, `script` and `isIdentifierStart` 3 to 4 ns
  each, `isLetter` 18, `numericValue` 19; `foldCase` 94 a character, `toLowerCase` 61. Reading a table the first time
  takes under a millisecond.
- **Checked** against the files for each code point and for 2453 names, all equal, and against Python's Unicode 15.0:
  the differences are changes of the standard since (U+0295 and U+1171E have another category; U+200C, U+200D, U+30FB
  and U+FF65 may stand in names; 18 more characters have a number).
- `pst query`, `pst index`, completion and hover know it as any unit of std; nothing had to change in the server or
  the MCP tools.

### #431 What the AI trial of 2026-12-21 found: a list of `Some`s, a name in a lambda's `is`, messages without the unit

language · library · diagnostics · filed 2026-12-21, from the trial on a new AI session (rule 4) for #348, #391, #392, #389, #386, #416, #410, #427, #406, #411

Eleven tasks written by a new session from the guide, SPEC and the compiler alone (scratchpad trial-1221, t1 to t11). All
check and run. Eight on the first or second try. What was meant came naturally: `while try readln() is Some(line)`,
`return Ok(try parseSettings(text))` widening the error (#391), `Err(BadSyntax(e)):` over the wider union (#427), a two-key
`compare` (#389), `Savings(var s):` in a loop over a list (#416), typed constants of a `BitSet[Byte]` and an empty list
(#392), `walk` (#406), `runForOutput` and `path("git")` from PATH (#411). Not met by the tasks: blocks as arms (#410; the
task was written with a statement `if`, which is right there) and `_ :=` in a lambda. What stood in the way:

- **A list of `Some`s of different variants isn't a `List[Option[Shape]]`**, also as an argument whose parameter says so:
  `tally([Some(Circle(..)), None, Some(Rect(..))])` is `E0300`, "expected List[Option[Shape]], found [Some[Circle], None,
  Some[Rect]]". The guide says items get their common union; with the expected type known it should simply be that type.
  A bug; the message names no repair either.
- **A name bound by `is` in a lambda**: `shapes.count(s => s is Some(Circle(c)) and c.radius = 1.0)` is `E0809` (names only
  in the condition of an `if` or `while`), and its advice `_` loses the value. To decide: whether a lambda whose body is such
  a condition may bind, as `and` after `is` does in an `if`.
- **`try` in a `test` block** is `E0508`, whose message speaks of functions and procedures. To decide: a `test` as a
  procedure that can fail, so `try` fails the test with the error; or at least a message that says to write
  `assert x is Ok(_)`.
- **Messages without the unit**: `file.readText()` without `uses Files` is `E0320` "Path has no field 'readText', and no
  function 'readText' is visible", and `args()` without `uses Env` is `E0100`. #387 made `E0320` name the unit for some;
  not for these.
- **A trait's form copied into a routine**: `function plus(this, other: Money)` is `E0052` "'this' needs its type here";
  the message could show `plus(this: Money, other: Money)`. The `E0700` after it has the placeholders `B` and `C`.
- **An own `compare` gives `=` too**, so two employees of one department and salary are equal whatever their names. That is
  SPEC's rule (#389 says why); the guide doesn't say it where it shows a `compare`.
- **Standard input whole**: no routine reads all of it at once; the program gathered `readln` lines.
- **A temporary file in a test**: none found by the AI (`tempDirectory` exists; the guide could name it where tests are).
- A failed `assert` on records showed no values (decided, being built: #393).

2026-12-21: the first point done. Variants of a generic union whose type arguments differ, made where they stand, get
the union with the union of those as its argument, as deep as they go: `[Some(Circle(..)), None, Some(Rect(..))]` is a
`List[Option[Shape]]` without a type, as an argument (also of a generic routine) and in a typed `let`, and an `if` of
`Some(Circle(..))` and `Some(Rect(..))` an `Option[Shape]`; `Result` and any other generic union the same. Each such
item is then checked again as the union is expected. A variable of such a variant keeps its type: the `E0300` says to
declare it, `'a' is Some[Circle] as declared, so declare its type: 'let a: Option[Shape] := ...'`, with that as its fix
(SPEC §4.7, the guide, case build.variants-of-generic-union). `pst lsp` and `pst mcp` take the fix as any other;
nothing else to change.

2026-12-21: the messages done, no language change. #387's `E0320` looked only in the units that the program had
loaded, and `E0100` nowhere: a file that uses neither `Files` nor anything that uses it has no `Files` loaded. Now
both also look in the units of std, read from their files for the target the first time a message asks
(`stdExports` in Resolve; parsed, not loaded, about 0.1 s): `readText` names `Files` for a `Path`, `args` names `Env`,
`sqrt` `Math`, and a routine of a loaded unit that the file doesn't use names that one too; every such message ends
with `'uses X'`. `E0052` for `function plus(this, other: Money)` shows `plus(this: Money, other: Money)`, with the
type of the parameter after `this` as its fix (not for one that is `var` or mentions `This`). The `E0700` after it
shows the routine as the trait asks for it, `function plus(this: Money, other: Money): Money`, for the routines of
operators whose types the language's form can't tell (the others keep theirs). `E0508` for `try` in a test says
`assert half(4) is Ok(_)`, or `if half(4) is Ok(x) then`; whether a test may use `try` stays to decide. The guide says
that an own `compare` is `=` too, and why, where it shows one, and names `tempDirectory()` and `removeTree()` where
tests are (SPEC §9.2, §16; case check.messages-of-trial; re-recorded: check.out-of-sight, check.repair-hints,
check.type-brings-unit). `pst lsp` shows the new fix of `E0052` as a code action, as any other; `pst mcp` and
`pst query` had nothing to change. Left of this issue: the name bound by `is` in a lambda, `try` in a test, and
reading standard input whole, to decide.

**Decided with the user, 2026-12-21:** a lambda whose body is a condition may bind names with `is`, as the condition of
an `if` or `while` does, a name seen after its `and` (not after `or` or `not`); `E0809` goes for it there. A lambda's
only restriction is that it is one expression (see #437); everything that works in an expression works in it.

**Decided with the user, 2026-12-21 (Claude's proposal):** `try` may stand in a `test` block, which acts as a procedure
that can fail with any error type (`E0508` goes there). An `Err` ends the test as failed, the next test runs, and the
report shows the place of the `try` and the error: by its `toString`, else field by field as a failed `assert` (#393).
Why: a test's setup calls routines that can fail (temporary directories, files, fixtures); failing at the `try` points at
the cause, and the trial's AI wrote it by itself.

2026-12-21: the name bound by `is` in a lambda done. A lambda whose body is a condition names a variant's value as
the condition of an `if` does: the `is` is the whole body or an operand of `and` in it, and the operands after it see
the name; under `or` or `not` it stays `E0809`, whose message now names the body of a lambda too. With `count`, `any`,
`all`, `find`, a generic routine's `function(T): Boolean`, a lambda kept in a variable or a list, captures and lambdas
in it; debug, release and `PST_IR=check` the same (SPEC §4.11, §9.1, §16, the guide, docs/renames-v0.20.md; cases
build.lambda-binds-is, check.is-errors). lib/xml's `onlyElements` is two `any` instead of a loop with a `case`; std,
tools and examples had no loop or helper that only existed for it. The random programs write such lambdas for the
seeds that end in 3 or 7 (500 programs, 0 differ). `pst lsp`, `pst mcp` and `pst query`: hover, definition,
references, type and completion know the name, with nothing to change.

2026-12-21: `try` in a test done. A test is a procedure that can fail with any error: `try` of a `Result` takes the
value, and an `Err` ends the test where it is. Its variables and deferred statements go first, as when a routine
returns, and then it ends as a panic does, with `try failed:` and what was tried, `error:` and the error by its
`toString`, else as a failed `assert` shows a value (#393), and the place of the `try`; the next test runs, and
`pst test --json` has the same in `output`. Also `try` before an `if` or `case`, `try for`, and the `try` of a
procedure that can fail. A `try` of an `Option` stays `E0508`, as a test has no `None`; its message says
`assert x is Some(_)` or `x.value()`. `assert x is Ok(v)` in a test is `E0809` with the fix `let v := try x`
(SPEC §9.2, §13, §16; the guide, where tests are; docs/renames-v0.20.md; cases test.try, debug, release and
`PST_IR=check`, and check.try-in-test; check.messages-of-trial lost its part on this). The tests of std, lib and
examples take the values of their setups with `try` instead of `.value()` (331 lines), and a `case` whose `Err`
arm was `assert false` in Gexiv2, Gtk and Binary is a `try`; not in the units that the compiler uses (#443).
`pst lsp` offers the fix of `E0809` as any other; `pst mcp`'s `pst_test` gives the new output as it is; nothing
else to change. The random programs have no tests, so they don't write it. Left: reading standard input whole, to
decide.

2026-12-21: **reading standard input whole** needed no decision: `stdin().readAll()` of `Files` does it, and the AI hadn't
found it. The comment of `readln` and the guide name it now. That was the last point.

### #445 An `Array` has no text: `"{a}"` is `E0421`

library · question · filed 2026-12-21, from #396

A `List`, a `Set` and a `Map` can stand in a text, and `writeln([1, 2])` works, but an `Array` can't: with `let a:
Array[Real, 4] := filled(1.0)`, `"{a}"` is `E0421`, "'System' has no 'toString' for Array[Real, 4]". It has `=`,
`length`, `first`, `last` and `indexOf`, so the text looks forgotten, and SPEC doesn't say that it has none. #396 took
it for a matter of `Array[Real, Cols]` in a generic routine; it is the same for every length. It is no `Hashable`
either, so `Set[Array[Integer, 2]]` is `E0700`, where a `List` can be a key (SPEC §4.10). Asked: a `toString` in
`System` for `[T: Printable, N: Integer]`, with the form of a `List`, `[1.0, 1.0]`. A list literal is an `Array` where
one is expected, so the form is that literal's. And a `hash` for `[T: Hashable, N: Integer]`, or a line in SPEC that
says why not.
**Decided with the user and done, 2026-12-21 (Claude's proposal):** an `Array` has a `toString` in `System` and is
`Hashable` when its items are, both as a `List`. The hash needed no code of its own: an `Array` is a block as a `List` is, and
only the check refused it. Case: build.hashable-parts.

### #396 Constant type parameters: an expression as an argument stays text, and a field doesn't tell `filled` its length

compiler · bugs · filed 2026-12-20, from the sample Lumen (#388); after #382

Met while writing a `Matrix[Rows, Cols]`:

- `cells: Array[T, Rows * Cols]`, the example of SPEC §4.12, and the `Array[T, N * 2]` of §8: a constant argument that
  isn't a number or a name is kept as the text of its tree and never worked out. So
  `var m: Matrix[2, 3] := Matrix(cells: filled[Real, 6](0.0))` is `E0300`: "expected Array[Real, (Binary * (Name Rows)
  (Name Cols))], found Array[Real, 6]", which also shows the tree to the reader. No value of such a type can be made.
  Lumen's `Matrix` holds `Array[Array[Real, Cols], Rows]`, which costs nothing, but a type whose size is a sum or a
  product of its parameters can't be written.
- A field of a generic record doesn't tell `filled` how many: with `Grid[N: Integer] = record` and `cells: Array[Real,
  N]`, `let g: Grid[4] := Grid(cells: filled(1.5))` and `Grid[4](cells: filled(1.5))` are `E0302`, "can't infer 'N' for
  'filled'". So is `Box(items: filled(1.5))` for `Box[T]` with `items: Array[T, 2]`, where nothing is open but `T`. A
  list literal in the same place is fine, and so is a record that isn't generic. What works is a `let` with the type
  first: `let cells: Array[Real, N] := filled(0.0)`, then `Grid(cells: cells)`.
- `pst query type FILE:LINE:COL` on a constant parameter used as a value gives no type; it is an `Integer`.
- An array whose length is a parameter has no text: `"{row}"` for a `row: Array[Real, Cols]` in a routine with `[Cols:
  Integer]` is `E0421`, "'System' has no 'toString' for Array[Real, Cols]", though every `Array[Real, 4]` has one.
  `toString` of `Matrix` in examples/lumen/Matrices.pst goes through the numbers one by one.

Done 2026-12-21: a constant argument is worked out as soon as its parameters are known (SPEC §4.12), and what can't be
one is E0324; a call as an argument, as `filled(x)`, takes what it leaves open from the parameter (§8), also in a
generic record; `pst query type` gives the type of a constant parameter. The fourth point is wrong: no `Array` has a
`toString`, also not `Array[Real, 4]`. Lumen's `Matrix` holds one `Array[T, Rows * Cols]` now.
Checked for rule 6: `pst query type` and `complete` know a constant parameter's type now; signature help, `pst index` and the MCP
tools show it as before. Cases build.constant-parameters and check.constant-arguments; tests/RandomPrograms.pst writes them.

### #384 An operator's operands are checked against the type that its result should have

compiler · bug · filed 2026-12-20, found by the random programs of #378

`operands` in compiler/Typecheck.pst gives both operands the type that is expected of the result, as a literal needs it:
`let x: Real := 2.0 * (1.0 + y)`. For an operator of a record that is another type, and an `if` among the operands takes
it as a demand. With `divide(a, b: P): Integer` this is `E0300`, "expected Integer, found P", for each branch:

```pascal
let y: Integer := (2 * (if b then p else q)) / x
```

Without the `: Integer` it is right. In tests/RandomPrograms.pst `oneOf` goes around it.

Done 2026-12-21: what is expected of an operator's result is only a hint for its operands (SPEC §4.4): it says what a
literal in them is, and an `if` or `case` that can't be it is what it is by itself. So it is for the right operand
too, which was held to the type of the left one: `p * (if b then 2 else 3)` with a `times(a: P, b: Integer)` was
`E0300`. A sum of literals or a generic call that the hint made another number, `let z: Byte := (2 + 3) * r` with a
`times(a: Integer, b: R): Byte`, is typed again without it where no routine takes that. `-x` with a `negate` goes the
same way. Without a routine for the operands the branch that is of another type is named as before, and two types that
no operator joins are `E0305` for a record. `oneOf` is gone from tests/RandomPrograms.pst, which writes such an `if`
as an operand. Checked for rule 6: nothing in the language server or the MCP tools depends on it. Case
build.operator-operands.

### #381 `x in xs` doesn't ask that the items are `Equatable`

compiler · bug · high · filed 2026-12-20, found with #379

`f in [f]` for a function value, and `x in xs` in `function has[T](x: T, xs: List[T]): Boolean` without a bound on `T`,
pass the check and compare the blocks. SPEC §4.10 says that `x in xs` asks for `Equatable`, as `xs.indexOf(x)` does.
`inOp` in compiler/Typecheck.pst only checks the type of `x` for a `List` and an `Array`. So a record whose `equals` has a
bound that isn't met is compared by its fields there, where `=` is `E0305`.

Done 2026-12-21: `x in xs` for a `List` or an `Array` asks that the items are `Equatable`, as `=` and `indexOf` do:
`E0305` for functions, for a record or a union that holds one and for a record whose `equals` has a bound that isn't
met, and `E0710` for a `T` without the bound. A trait of one's own that asks for an `equals` isn't that bound, as for
`indexOf`. The compiler, std, lib, tools, examples and the ports had none. Checked for rule 6: the language server and
the MCP tools show the errors as they are, and have nothing of their own for `in`. Case check.in-equatable. The random
programs need nothing, as this only refuses.

### #415 A `var` argument is converted to the union of the parameter: `set(var circle)` for a `var s: Shape`

compiler · bug · filed 2026-12-20, found while building #391

A variable of a variant is taken as the `var` argument for a parameter of its union:

    procedure set(var w: Wide)          { Wide = A | B | Integer }
        w := 3

    var a: A := A
    set(var a)                          { accepted }

The routine can then put any other variant in a variable whose type says that it holds an `A`. A debug build runs it
without a word. A `var` argument should have the type of its parameter as it is (`E0300`), as a function type with
`var` has to (SPEC §4.11). #391 doesn't convert a union to a wider one for a `var` argument; the variant is left as it
was, since refusing it may break code that the ports have. To do: refuse it, and look in the ports for what it breaks.

Done 2026-12-21: what a call changes has the type of the parameter as it is (SPEC §6.3), so a variable of a variant,
or of a smaller union, is `E0300` for a union: as a `var` argument, before the dot of a `var this` routine, as a
field, an item, through a `ref`, as the name of a `var` label or lambda, for a generic parameter, and for a function
value with `var`. The message says why. For a variable declared without a type the fix declares it with the union, as
in `var s: Option[Integer] := Some(3)`; one with a type is left to the writer. The compiler, std, lib, tools, examples
and the ports had none. The language server (rule 6): `pst query accepts` and completion already left out the `var
this` routines of a union for a variant, so they now say what the compiler does. Case check.var-variant. The random
programs need nothing, as this only refuses (rule 5).

### #426 `Cairo` draws only into pictures: no PDF file of pages

library · shortcoming · filed 2026-12-20, from the sample Photos (#388)

A contact sheet, a report or a map to print is a PDF file. cairo writes one (`cairo_pdf_surface_create`,
`cairo_show_page`, and SVG and PostScript beside it, all in `libcairo.so.2`), but `Cairo` makes a `Surface` only of an
image in memory (`surface`, `sprite`), and its `cr` is private, so a program can't draw on another kind.
examples/photos/PdfFiles.pst declares the C functions itself, draws each page with `Cairo` on an image of 1,190 by
1,684 pixels and paints it whole onto a PDF page. So the text of a sheet can't be selected or searched, a page is a
picture, and half the time of a sheet of 50 pages (2.9 s) is zlib compressing those pictures, where the thumbnails
alone would be a fraction of it. Asked: a `Surface` whose drawing goes to the pages of a PDF file, with a routine for
the next page and one that finishes the file, so that `PdfFiles.pst` goes; the names, and whether SVG comes with it, are
the user's.

**Decided with the user, 2026-12-21 (Claude's proposal):** `createPdf(path, width, height)` and `createSvg(...)` (sizes in
points, `Real`) give a `Surface` that draws to the file, `showPage()` begins the next page, and `finish()` completes the
file and gives the error of writing it. All of it is cairo's own (`cairo_pdf_surface_create`, `cairo_svg_surface_create`,
`cairo_show_page`, `cairo_surface_finish`), where a picture, a PDF and an SVG are one type too, so there is no type of its
own for pages: what needs pixels (`pixel`, `blur`, `filterColors`, `writePng`) panics on one and says so.
`PdfFiles.pst` goes from Photos.

Done 2026-12-21: `createPdf`, `createSvg`, `showPage` and `finish` in lib/cairo/Cairo.pst, as decided. The `width` and
`height` of a `Surface` are `Real` now, as a page of 595.28 by 841.89 points has no whole size; `scale` is 1 on a page.
`showPage` panics on an SVG file: cairo 1.18 writes a second page as `<pageSet>`, which is no SVG, and librsvg shows
nothing of it. A second `finish` gives what the first gave, whatever draws or measures after it panics, and a file whose
last reference goes without it is completed, its error lost. `present` of `Gtk` refuses a page. In Photos `PdfFiles.pst`
is gone: a sheet of 50 pages takes 1.5 s instead of 2.8 s, 31 MB of memory instead of 57 MB, and is 690 kB instead of
5.0 MB, with its text as text (read back with pdftotext). Case lib.cairo-pages, under valgrind too, and tests in the
unit; the guide says when to draw on a page. `pst lsp` was not run; `pst query` (completion, hover, symbols) and
`pst index` were checked and know the routines, and nothing had to change.

### #433 A union without a name has no unit: no `toString`, no codec, no routine that a trait asks for

language · design · filed 2026-12-21, from #422

The routines that the language calls (`toString` for `"{x}"`, `equals`, `hash`, ...) and those that a trait asks for
stand in the unit of their type (SPEC §4.10). A union written without a name (#422) is in no unit, so
`function label(x: Integer | String): String` can't `return "{x}"` (`E0421`, whose message says to name the union), a
`List[Integer | String]` can't be written with `writeln`, and tools/Reflect can't give a field of such a type a codec (it
says so). A declared union with the same variants is the same type and has them in its unit. Asked: whether a union
without a name is `Printable` (and `Equatable`, `Hashable`, `Encodable`) where each of its variants is, as `Option[T]`
is through `System`'s routines for any `T`, or whether naming it stays the way.

2026-12-21, two more points that the build of #422 left, to decide with this one:
- **Which name a message shows.** Of two declared unions with the same variants the one read first is the type, so a
  message about the other can show the first one's name (build.union-deep: `Wrap[UnknownTask]` where the program wrote
  `GraphError`). A message should show the name that the code at that place wrote.
- **Whose unit is "the unit of its type"** (#378) when two units name the same union: today the one read first, which
  depends on the order of reading. A `toString` for `Piece` in one unit and for `Shown` (the same variants) in another are
  then one routine twice, or one refused, by accident of order.

**Decided with the user, 2026-12-21 (the user's rule; Claude had proposed only `toString`, `=`, `hash` and `compare`):** the
interface of a union is the signature its variants share. On a union, named or not, a call `u.abc(x)` is allowed when
every variant has an `abc` visible at the call with that variant as `this` and the same other parameters and result type;
it goes to the variant's own `abc` (a `case` on the variant). `toString`, `=`, `hash` and `compare` follow from it, so
`"{piece}"` works and a union can be a key. A union's own routine with the union as `this` goes first. A variant that
lacks it, or has another result type, makes the call an error naming that variant. Why (the user): unions do most of the
work that objects do in Java, without forcing everything into objects. TypeScript does the same with the members a union's
types share.

**Decided with the user, 2026-12-21 (Claude's proposal), which name a message shows:** a message, and hover, name a union
as the code at that place wrote it (the type of a parameter, field, result or typed `let`); where the type was inferred,
they write out its variants (`UnknownTask | Cycle`). Never a name from another unit that the code there didn't write.
Why: a message uses the words of the code it points at, and written-out variants don't depend on the order of reading.

**Decided with the user, 2026-12-21 (Claude's proposal, after the user's Option example), whose unit:** a union may declare
the routines the language calls by itself (`toString`, `=`, `hash`, `compare`, `next`) in the unit that declares it. Where it
declares none, `toString`, `=` and `hash` come from its variants through the shared signature (values of different variants
are unequal). `compare` is never derived: a union without its own `compare` has no order (an order between variants is the
union's decision, as `None` against `Some(3)` shows; the user turned down a default by the order of the declaration as too
implicit, and it would clash with #422's variants having no order). Two units that declare one of these for the same set of
variants are an error as soon as both are in one program, whatever the order of reading. A union without a name has no unit
and declares none; it gets a name for that.
Done 2026-12-21, as decided: (1) a call on a union of a routine that each variant has goes to that of the variant, `E0515` where one
has none or one that differs, and a union meets a trait so (SPEC §4.7; cases build.shared-routines and lsp.union-shared); (2) a union
declares `equals`, `compare` and `hash` in its unit too, and two units that declare one of the routines for the same variants are
`E0731`, whichever is read first (case build.union-own); (3) messages and hover name a union as the declaration that its type comes
from writes it, and an inferred one by its variants (case build.union-names; build.union-deep says `GraphError`). Read so: a value's
type comes from the parameter, field, result or variable that declares it, so `let v := parse(text)` is a `JsonValue`; `Option` and
`Result` keep their names where they are inferred. A `compare` of a union gives no `=`, unlike that of a record: `=` stays that of
the variants until there is an `equals`. The routine takes exactly the variant as `this`, no conversion. Of what the language calls
only `toString` follows from the variants besides `=` and the hash, not `iter` or `next`. The examples lost their six routines that only
passed on to the variants; those of the compiler wait for the release (#444). The random programs write shared calls and a union with
its own `=`, hash and order. `pst query`, `index` and the MCP tools give the routine of each variant for such a call, and completion
offers what the variants share. A label `List(x)` over `List[Integer] | String` no longer makes the compiler panic. tools/Reflect still
asks for a name, since a decoder has to make the union.

### #442 "b66 is reached with other owned values" in a random program, on master too

compiler · bug · filed 2026-12-21, from the random programs while doing #400

Seed 6083 (`RandomPrograms build/pst 6000 500`): `PST_IR=check pst release Random6083.pst` stops with "fault in the
IR of Random6083.build#32: the lowering: b66 is reached with other owned values: if v1468 then b66(v1464, v832) else
b65(v1464, v1445)", with the compiler of master (7301787c) as with the one of #400. Not looked into further: the
program is RandomPrograms' seed 6083, and its `build` is where to start.
Done 2026-12-21: `Lower` finds what a loop changes, to carry it round as a value of the loop's blocks, from the assignments in its statements and in the blocks of branches (`changedIn`), but not from those in the body of a `for` expression, which can be a block since #437. Seed 6083 assigns `v84` in such a body inside a `for` loop: the loop went on with the value from before it, which the checks of the IR saw as an owned value that wasn't carried; with a number nothing saw it, and the program computed with the old value (`n := n + k` in a `for` expression in a loop gave 6 where 12 is right). `changedIn` now also takes the assignments in the loops of a `for` expression in what it looks at, without counting its items as a change of the list of the `for` expression around it; `staysIn` and `movesOn`, which ask the same, see them too. Case build.for-block-assigns (a list, a number and a record; debug and release with the IR checked, valgrind); seed 6083 builds and agrees.

### #441 The random programs write a `for` expression whose arm ends in an `if` without `else`

tests · bug · filed 2026-12-21, from the random programs while doing #400

Seeds 6343, 6457 and 6463 (`RandomPrograms build/pst 6000 500`) give programs that the compiler refuses, the
compiler of master too: `E0300` "expected Duo, found Option[Duo]" (and `Shape`, `function(Integer): Integer`). Each
is a `for` expression with a `case` whose `else` arm is a block (#437) that ends in an `if ... then Duo(...)` without
`else`, which gives an `Option` (SPEC §9.3), or in a statement. The writer of those arms (tests/RandomPrograms.pst)
should end such a block with a value of the item's type, or `continue`.
Done 2026-12-21: the compiler was wrong, not the writer. SPEC §9.4 says the last line of a block in a `for` expression is what could stand after `do`, an `if` that leaves items out among them, and that the value of a branch is the value of the `for` expression; the arms of a `case` that is the body were still checked as those of a `case` expression, where such an `if` gives an `Option`. The parser now makes that `case` a `case` statement whose arms give the item as a body after `do` does: an `if` without `else` as an arm, or as the last line of an arm's block, leaves the item out; `continue`, `break` and `return` there are statements; an arm's block counts for `W0820` as a block of the body. SPEC §9.4 says it of the arms in so many words. Case build.for-blocks (debug and release, valgrind); seeds 6343, 6457 and 6463 now build and agree. `pst lsp`, `pst mcp`, `query` and `index` were checked: they see the arms as before, nothing to change.

### #438 `Random` multiplies and adds `UInt64`s that wrap around by hand: 5.6% of Lumen

std, language · speed · filed 2026-12-21, from #400

A `UInt64` that leaves its range panics in a debug build (SPEC §4, "No surprises when it runs"), so `std/Random.pst`
computes the product and the sum that wrap around at 2^64, which xoshiro256** and SplitMix64 are made of, by
hand: `wrappedProduct` as three products of 32-bit halves and `wrappedSum`, which compares first. In Lumen
(tiny at 80x60, 4 samples, `callgrind` on a `--profile` build) `nextBits`, `wrappedProduct`, `random` and
`wrappedSum` are 8.3 of 149 million instructions, 5.6%; C's generator in `examples/lumen/c/lumen.c`, the same
numbers, 2.1 million: one `imul` and one `add` each. Not a matter of the code generator: the arithmetic asked
for is different.

To decide with the user: how a program says that a sum or a product of unsigned integers is meant to wrap
around, so that it is one instruction in both builds: routines in System (`wrappingPlus`, `wrappingTimes`, or
as Pascal has none, a name of our own), or a type whose arithmetic wraps (`Word64`?). Then `Random` uses it,
and so can `Hashes`, which has the same two routines by hand.

**Decided with the user, 2026-12-21:** types whose arithmetic wraps, not routines: a variable that is to wrap around is used
for that case and always needs it, so the type says it once and the operators stay `+`, `-` and `*`. Each operation is
the bare instruction, without a check, in both builds.

**Decided with the user, 2026-12-21, the types:** `Bits8`, `Bits16`, `Bits32` and `Bits64`, unsigned, declared in
`System` with their docs: a number of bits with no meaning beyond them. `+`, `-` and `*` wrap around in both builds
without a check; `div` and `mod` as on the unsigned types (by 0 panics). A conversion with a `Bits` type on either side
keeps the bits and never panics: of the same size the same bits (`Int8(Bits8(200))` is -56, `Bits8(Int8(-56))` is 200),
to a smaller type the low bits, to a bigger type the value (no sign: `Int16(Bits8(200))` is 200; through the signed type
of the same size for the sign, `Int16(Int8(b))`). Other conversions keep their meaning. `Random` and `Hashes` keep their
state in `Bits64` and drop `wrappedProduct`/`wrappedSum`; the guide says when (hashes, checksums, random generators,
signed fields read from bytes). The docs say how `Bits64` differs from `BitSet`.
Done 2026-12-21: `Bits8`, `Bits16`, `Bits32` and `Bits64` are declared in System with their docs. Unsigned and ordinal like the `UInt` types (literals, comparisons, unsigned `div` and `mod`, bitwise operators, shifts, ranges, `case`, text, hash, `compare`, `BitSet[Bits8]`); `+`, `-`, `*`, unary `-`, `inc` and `dec` wrap in both builds, the bare instruction; a conversion with a `Bits` type on either side keeps the bits and never panics, and one between a `Bits` type and a real is `E0300` naming the way through an integer type. Constants are computed as when the program runs. `Random` and `Hashes` (FNV-1a, xxHash64) keep their state in `Bits64`; `wrappedSum`, `wrappedProduct`, `plus64` and `times64` are gone; `nextBits` gives a `Bits64`, the other routines keep their types; the same numbers for each seed and the same hashes. Release builds, instructions (perf): 20 million `random(1000)` 3.66 to 2.24 billion, 20 million `nextBits` 2.44 to 1.02 billion, FNV-1a, two xxHash64 and CRC-32 of 10 MB 1.25 to 0.71 billion; Lumen, tiny.json at 320x240, 16 samples, one job, 8.73 to 8.38 billion (4.0%), the same pixels. examples/vault's gear hash is a `Bits64`. SPEC §4.1, §9.1, §4.13, §4.4, §12 (`P0002` names the `Bits` types); the guide; cases build.bits (debug, release, valgrind) and check.bits; the random programs use them for the seeds that end in 2 or 6 and aren't multiples of 3 (500 programs, 0 differ). Waiting for the release after v0.19: System's `plus`, `minus`, `times` and `negate` for them (#440).

### #437 What the second AI trial of 2026-12-21 found: blocks in a `for` expression, lambdas in a list argument

language · diagnostics · guide · filed 2026-12-21, from the trial on a new AI session (rule 4) for #410, #422, #387

Seven tasks from the guide, SPEC and the compiler alone (scratchpad trial-1221b). All check and run; two of them first
or second try would have been more with clearer messages. Came naturally: a `case` arm as a block with `continue`
(#410), `List[WikiLink | String]` and a result `Circle | Rect` going into a `Shape` parameter (#422),
`for v in values do if v is Some(n) then n * 2 else -1`, `E0320` naming `uses Strings` (#431). `_ :=` in a lambda wasn't
met. What stood in the way:

- **A block in a `for` expression.** Twice the AI wrote a `for` expression whose body is a `case`, or an `if` with a
  block branch (warn, count, `continue`), as the guide's block arms suggest. That isn't the language (#410 is for `case`
  and `if` expressions; SPEC §9.4 keeps a `for` expression's body one expression), but the messages don't say so:
  `E0040` "expected an expression, found end of line", then `E0003` and "'else' without a matching 'if'"; and `E0804`
  for `case` as the body names the places a `case` expression may stand without saying a `for` body isn't one. To
  decide with the user: whether a `for` expression's body may be a `case` expression or a branch block as #410 allows
  for `let`; until then the message says that a `for` expression's body is one expression and offers a routine or a
  statement loop.
- **Lambdas in a list literal as an argument** aren't given the parameter's element type: `notifyAll([m => ..., ...])`
  for `List[function(String): Boolean]` is `E0806` "give the variable a type", where there is no variable. Variant
  values in a list take the parameter's type (#431); lambdas should too. A bug, and the message's word "variable".
- **A lambda that only does something, where a function with a result is asked** (`m => writeln(m)` for
  `function(String): Boolean`) is `E0306` with no repair; it could say that a lambda is one expression and that a
  routine does both. The guide says nothing on it.
- **No HTML escape in std**: the AI found `escapeText`/`escapeAttribute` in lib/xml by grep. (Whether std wants an Html
  unit is a question of its own.)

2026-12-21: built what needed no decision. Lambdas in a list or map literal get the element type
that is expected, also as an argument, and `E0806` names the variable, list or map to give a type.
A block or `case` as a `for` expression's body or a branch of its `if` is one error (`E0040`,
`E0804`) that offers a function for the item or a `for` statement, and so is an `else` that starts
the next line. `E0306` for a lambda whose body is a procedure call, where a function with a result
is asked, says a lambda is one expression and offers a routine or a procedure type. The guide says
it of `for` expressions and of lambdas for functions. `pst lsp`, `pst mcp`, `query` and `index`
were checked: they report the new messages as they are, nothing else changed for them. Open: whether
a `for` expression's body may be a `case` or have branch blocks (to decide with the user), and the
Html unit.

**Decided with the user, 2026-12-21:** the body of a `for` expression may be a block or a `case`, as #410 lets the arms of
`case` and `if` expressions: after `do` a block on the lines below, or a `case`; an `if` in it may have block branches.
The last line gives the item; `continue` leaves this item out; `break` ends the loop, the list holding what it had.
`W0820` counts such a body as it counts an arm.

**Decided with the user, 2026-12-21:** a lambda's body stays one expression, never a block. The rule came from Claude,
when the user asked which features would make a language that AI writes well: it is there to keep AI from making mistakes.
Its reason wasn't written down then (not in SPEC §1 or §4.11); it is here now. More lines go in a routine of their own,
as the message of `E0306` says.

**Decided with the user, 2026-12-21:** a `case` expression stays where it is (the whole right side of `:=`, `var`, `let`
or `return`, `E0804` elsewhere), not inside an argument or an operator expression: a `let` names its value.
Done 2026-12-21: the body of a `for` expression is a block below `do`, or a `case`, and a branch of its `if` a block below `then` or `else`; the last line gives the item, `continue` leaves it out, `break` ends with the list so far, `return` leaves the routine (SPEC §9.4). Such a `for` is the whole right side of `:=`, `var`, `let` or `return` (E0040); a block that ends in neither is E0842, a `case` as a branch on the line E0804, a body longer than 10 lines W0820. W0806 now also offers the block form for a loop that only fills a list. Lambdas and the `case` expression stay as they were. std, lib and examples use it where a loop only filled a list; compiler/ and std/Paths wait for the release after v0.19.

### #432 After the next release: unions without a name in the compiler

cleanup · filed 2026-12-21, from #422

v0.18 builds the compiler and can't read a union written where a type is (#422), so compiler/ and the units of std that it
uses keep naming each union. None of theirs reads better without its name now (each is used in three places or more:
`BlockLine`, `TokenValue`, `MatchResult`, `ExternItem`, ...), so nothing waits to be rewritten; after the release, new
code there may write one where it is used once, as the guide says.

2026-12-21: v0.18 is the seed now, but it doesn't read them either: #422 (84404f38, 02:07) came after its tag
(00:05), and v0.18 says `E0040` "expected ')' to close the parameter list, found '|'" to
`function label(x: Integer | String)`. So new code in compiler/ and its units of std names each union until v0.19.
Done 2026-12-21: looked again with v0.19 as the seed, nothing to change. Each union that compiler/ and its units of std name is used in three places or more, and the least used ones are in a field and in routines' results (`BlockLine`, `ExternItem`, `MatchResult`, `TypeBody`) or have routines of their own (`TokenValue`'s `valueOf`), which a union without a name can't have (#433). New code there may write one where it is used once, as the guide says.

### #430 After the next release: blocks as branches in the compiler

cleanup · filed 2026-12-21, from #410

v0.18 builds the compiler and can't read a branch of an `if` or `case` expression that is a block (#410), so the
compiler's own places that ask twice, an `if x is None then` with something to do before the `return` and a `.value()`
after it, stay as they are. After the release they become a `case` whose `None:` arm is the block:

- `forIterator` (compiler/Lower.pst, `planned`), `iteratorIn` (Lower.pst, `plan.made`) and the conversion to a string
  in Lower.pst (`found`, before `labelOf`);
- the call of a trait's routine in compiler/Layout.pst (`found`, before `fd`).

The units of std that the compiler uses had none.

2026-12-21: v0.18 is the seed now, but it doesn't read them either: #410 (bf08fe7f, 01:23) came after its tag
(00:05), and v0.18 says `E0040` "an arm of a case expression takes one expression on the same line" to a block as an
arm. So this waits for v0.19.
Done 2026-12-21: built by v0.19. The four places are a `case` whose `None:` arm is the block (`forIterator`'s plan, `iteratorIn`'s `made`, `textOf`'s callee in Lower.pst, the trait's routine in Layout.pst), and so are the `var`s with a dummy value that an `if` or `case` filled where an arm had statements: Lower.pst's shown text of an `assert` (`text`), the result of `fails` (`w`) and `addressIn` (`v`, and `block` in it); Parser.pst's result type of a routine type; Resolve.pst's text of a unit beside another, the `Remote`, the fetched directory and both unit files; X86.pst's `target` of a fixup; Time.pst's `hour` of a parsed time. Left as they were: a pair of `var`s that arms fill together (`values` and `bounds`, `want` and `style`, ...), the one-line `if x is None then return` with `.value()` after it (a `case` there is longer and says no more), Lexer's `hint`, whose `@` arm is eleven lines, and Fmt's `k`, which changes after. The compiler building itself: 10.878 to 10.867 billion instructions, 3877560 to 3873704 bytes. Re-recorded: unit-tests, unit-tests.release (lines of Time.pst).

### #428 After the next release: `NullPointer` and `lend` in the units of the compiler

library · cleanup · filed 2026-12-20, from #418

v0.17 builds the compiler and the units it uses (`C`, `Files`, `Processes`, `Strings`, `LibC`, `Win32`, ...), and it
knows neither `NullPointer` as a pointer nor the builtin under `lend`: it types `NullPointer` as an `Integer`, and its
`Lower` stops at `elementsOf` ("no such instruction"). So those units keep their 73 casts to a null pointer (in `C`,
`Env.windows`, `WorkerStop`, `Files` and `Files.windows`, `Win32.windows`, `Processes` and `Processes.windows`,
`Sources.windows`, `LibC` and `LibC.windows`, `Strings`, `WorkerSystem.windows` and compiler/Explain.pst), the private
`null()` of `Files.windows`, and std/C.pst its `sizeOf` with a cast; C.pst has no test of `NullPointer` either (case
build.c-null-size-lend has it). After the release:

- the casts become `NullPointer`, `null()` goes, and `unsafe` goes where it was only for them;
- `NullPointer` is declared as what it is, a constant of type `Pointer` (it is written `= 0` now, which the compiler
  turns into a pointer), with the test of each kind back in C.pst;
- `Files`' `writeBytes` lends its list to `write` instead of copying it into memory of `malloc`:
  `data.lend(p => writeFd(fd, p, n: n))`. Vault's backup of a tree of 60 MB, one job, best of three: 5.43 s with the
  copy, 5.37 s lent (5.78 s and 5.66 s of user time). `read` doesn't fit: lending a list as large as the most that can
  come, and cutting it to what came, was slower (5.55 s, 6.45 s of user time); it would need a list whose length can be
  set without filling it, which only `System` can do.

2026-12-21: v0.18 is released and is the seed from now on, so this can be done. With it: `NullPointer` is known to the
compiler by its unit and name, as `const export NullPointer = 0`, because v0.17 couldn't read more. Declare it in `C` as
what it is, so that the compiler matches the declaration and not a name (as directives are declared in `System`).

2026-12-21: not yet after all: v0.18 (4802e119, tagged 00:05) came out before #418 (c3312fde, 00:21), so it knows
neither `NullPointer` nor `elementsOf` under `lend`. Built with it, `NullPointer` is an `Integer` and every use in a
unit that it builds is `E0300` ("expected CString, found Pointer"); `NullPointer: Pointer = cast[Pointer](0)` in `C`
is `E0902` and `E0819` there. So this waits for v0.19. Tried, and to do again then: `C` declares
`NullPointer: Pointer = cast[Pointer](0)`, its value checked as in an `unsafe` routine; `Resolve` keeps that
declaration of std's `C` (as `systemDirectives`), and the compiler matches it, not the unit's name; `Lower` makes a
constant that is a `cast` of a literal where it is used, as it does `= 0`, so each use stays a 0 (else it is a word
that is filled the first time); hover shows the declaration as written. Nine routines needed `unsafe` only for the
casts: `Processes::handTerminal`, `Strings`' `commaLocale` and `threadLocale`, and on Windows `Win32`'s `toUtf8` and
both `ofWide`, `Files`' `makeDirectory` and `makeDirectories`, and `WorkerSystem::wake`.

The work described above is on the branch `after-v0.19/428-nullpointer` (pushed), one commit on top of `fadf34ef`.
Done 2026-12-21: the branch's work, on master, built by v0.19 to the fixpoint. `C` declares `NullPointer: Pointer = cast[Pointer](0)`, its value checked as in an `unsafe` routine; `Resolve` keeps that declaration of std's `C` and the compiler matches it; `Lower` writes a constant that is a `cast` of a literal where it is used, so a `NullPointer` is a 0 (a program passing it to `strtol` builds to the same bytes as one passing `cast[Ptr[CString]](0)`). The casts to a null pointer in std are `NullPointer`, `null()` of `Files.windows` is gone, the nine routines lost the `unsafe` they had only for the casts, `sizeOf` takes a `NullPointer`, C.pst tests it of each kind, and `writeBytes` lends its list to `write`. Hover and completion show the declaration as written (`const NullPointer: Pointer = cast[Pointer](0)`). The compiler building itself: 10.90 to 10.88 billion instructions, 3876952 to 3877560 bytes. Cases re-recorded: build.c-null-size-lend, check.std-strings, resolve.std-strings, check.build.OsAndFiles (three), unit-tests and unit-tests.release.

### #405 After the next release: the compiler's tests in two steps become patterns in patterns

compiler · filed 2026-12-20, from #348

A pattern can stand in a pattern since #348, which the seed, v0.17, can't parse. So compiler/ still tests in two steps
where one pattern says it. About 25 places, found by looking for a name that a label or an `is` gives and that the next
line tests: `if item is Decl(d) then` with `if d is Routine(r) then` under it, nine times in Resolve, Typecheck,
PlatformFiles, Pst and Emit (`item is Decl(Routine(r))`); `Ok(item):` with `if item is Some(_) then` in Parser, Lsp and
Mcp; `Stmt(s):` and `Expr(e):` with a `case` or an `is` in Typecheck and Resolve; `x.message is Some(m)` and then
`m is StringLit(sl)` in Lower. Once the seed has #348, write those as one pattern, and look again in the std units that the
seed builds (System, C, Encoding, Env, Files, IO, LibC, PathSystem, Paths, Processes, Sources, Strings, Time), where the
search found none.
Done 2026-12-21: v0.18 reads patterns in patterns, so compiler/ tests in one step where it tested in two: `item is Decl(Routine(r))` and the like sixteen times (Ast, Emit, Pst, Query, Resolve, Typecheck; two of them now a list made by `for ... do if ... then`, as W0806 then asked), `is Some(TypeName(tn))` and `is Some(FuncT(ft))` in Typecheck and Lsp, `is Some(StringLit(sl))` and `is Some(ConstT(c))` in Lower, `Stmt(ExprStmt(x))` in Resolve, and as case labels `Ok(Some(body))`/`Ok(None)` in Lsp and Parser, `Ok(JsonObject(o))` in Mcp, `Decl(TypeSection(ts))` and the rest in PlatformFiles' `exportsOf`, `Expr(Name(n))` and the rest in Typecheck's `exprToType` and `Stmt(Pass(_))` in `onlyPass`. Left as they are, as the value of the outer pattern is used as well or the `case` would need an `else` it doesn't have now: `laterMessage` in Lower, `typeArg` and `onlyAssign` in Typecheck. The std units that the seed builds had none. The compiler building itself: 10,799,811,331 instructions before, 10,799,321,278 after; 3,841,984 bytes before, 3,842,776 after (a nested pattern makes the same IR as the two steps).

### #436 The pass `Rotates` makes a rotation by 0, which the IR check refuses

compiler · bug · filed 2026-12-21, from a random program while doing #400

`x shl (64 - n) or x shr n` where `n` turns out to be 0 (`n := list.count(_ => false)`) becomes `rotate x, 0`
after the constants are known, and `PST_IR=check` refuses the routine: "fault in the IR of Random8305.r6#36:
Rotates: it turns by 1 to 63 places: v805: int := rotate v147, 0 [64]". So a check build doesn't build it. Master
does the same (RandomPrograms seed 8305, `rp pst 8305 1 dir`). With `n` 0, `x shl 64` is 0 and the expression is
`x`, so the pass should give `x` there, or leave the shifts.
Done 2026-12-21: `Rotates` folds a rotation whose places are a constant once `Params` has made them one: by none or the whole width it is `x`, beyond the width 0, else a `Rotate` without the `Select`. Debug, release and `PST_IR=check` agree; RandomPrograms seed 8305 differs no more (case build.rotations, with four such routines).

### #435 Gtk: Key events from a `dialogWindow`

lib · gtk3 · request · high · filed 2026-12-21, from did

did asks for `EventKind.Key` events from a `dialogWindow` as from the main window, Escape staying its `Quit`: iD's modal
also closes on Backspace (modal.js:64), and did would look for `KeyBackspace` itself. `onDialogKey` passes on only
Escape.

Closed 2026-12-21: it was there already. A dialog window is a window, so `ui.windowKeys(dialog)` gives its other keys as Key and KeyUp events of it; `onDialogKey` takes Escape before them, so Escape stays its Quit alone. `dialogWindow`'s comment says so now, and the test "a dialog window gives its keys after windowKeys, and Escape stays its Quit" shows it with Backspace.

### #429 A lambda without a value is taken for `function(...): R`, and the routine then has no value to return

compiler · bug · filed 2026-12-20, met while building `lend` (#418)

    function apply[R](f: function(Integer): R): R
        return f(3)

    apply(n => writeln(n))

checks without a word, and runs (it prints 3), but `R` is inferred as no value: `PST_IR=check pst run` says "fault in
the IR of V.apply[<no value>]#1: the lowering: v2 isn't defined: return v2". A lambda whose body is a procedure call
gives nothing, so it doesn't fit a `function` type; `C`'s `lend` (`lend[R](var this: List[X], use: function(Ptr[X]):
R): R`) meets it with `xs.lend(p => fill(p))` for a procedure `fill`. Asked: `E0300` or the like at the lambda, or an
`R` of no value made to work as a procedure (which `lend` would want, as a call of C that gives nothing is common:
now it needs a function around it).
Done 2026-12-21: such a lambda is now `E0306` at its body, "this lambda gives no value, as 'writeln(n)' is a procedure call, and 'function(Integer): R' asks for one; a lambda that only does something goes where a procedure type is" (`lambdaFit` notes the body that gives nothing, `lambda` reports it once the call is chosen; the type parameter is unknown meanwhile, so nothing else is said). Where an overload takes a procedure type, the lambda goes there as before. A routine's name or a routine value was `E0300` already ("expected function(Integer): R, found procedure(Integer)"), and there are no method values. The other way the issue offered, an `R` of no value that works as a procedure, was not taken. SPEC §4.11; case check.valueless-lambdas. LSP and MCP: checked, nothing to change (the diagnostic goes through `check`).

### #434 Gtk: a list box row with `current: true` isn't drawn as selected in did

lib · gtk3 · high · filed 2026-12-21, from did

did (v0.18, GTK 3, Adwaita, broadway) makes its preset list with exactly one `Row(current: true)`, confirmed by
printing, and in a snapshot of the window that row looks like the others. did's guess: GtkListBox owns the SELECTED
state of its rows and clears what `gtk_widget_set_state_flags` set; `gtk_list_box_select_row` or a style class of our
own would hold.

2026-12-21: not reproduced in lib alone. A program that shows such a list, on X11 (xvfb) and on broadway, also put into
a shown window afterwards with `ui.clear`/`ui.put`/`ui.show` as did's `fill` does, and with an icon and a subtitle,
draws the row selected in `ui.snapshot`. The test "a disabled row isn't chosen..." also sees the flag. What differs in
did's case is asked of did (the script lines up to the snapshot); the fix waits for that.

Closed 2026-12-21: not a fault. did's snapshot came from a build of did made before its change; rebuilt, the current row is drawn selected on broadway.

### #393 A failed `assert a = b` doesn't show the two values

tooling · request · filed 2026-12-20, from the sample Ledger (#388)

    panic P0020: assertion failed: balanceTable(journal, depth: Some(1), borders: Borders.Ascii).toReport() = """
            +----------+-------------+
            ...

The message has the text of the source, which the test already shows, and not what the left side was. For a test that
compares a report with a text block that is all one wants to know: Ledger's author wrote a program beside the test to
print the value, three times. `assert x = y, "{x}"` shows one of them, if one thinks of it before the test fails. Asked:
when the condition of an `assert` is a comparison with `=`, `<>`, `<` and so on of two `Printable` values, the panic of a
debug build and of `pst test` shows both, each on its own lines, as `printDifference` of `Snippets` does for a golden file.

2026-12-20, from Lumen: and where the values are records there is no `"{x}"` to add by hand either, as a record has no
text unless it declares a `toString` (`E0421`). For `assert decode(file) = Ok(picture)` in examples/lumen/Png.pst the
test was taken apart into a `case` to see that the error was "incorrect data check" (#397). A text for every record,
made of its fields as `=` is, would let the panic show any two values.

2026-12-20, from Vault: three more times, among them `assert first.byteCount = 600_000 + 11 + 11 + 4 + 5 + 14 + 9 +
10 and deref(seen) = first.byteCount`, where the two numbers differed by 2 and the panic showed neither, and a list of
16 lines of a tar archive compared with its first line, shown by adding `, lines.join(separator: "\n")` to the
`assert` and taking it out again.

2026-12-20, from Runner: twice more, for the text that a run printed against a text block of twelve lines
(examples/runner/Scheduler.pst), seen by adding the text as the message of the `assert` and taking it out again.

2026-12-20: the request done. In a debug build, and so in `pst test`, a failed `assert` whose condition compares two
`Printable` values shows them, `left:` and `right:`, each computed once; a value of several lines goes below its name,
and two texts of which one has more lines are shown from the first line that differs, after the two before it
(`assertedSides` in System). In an `and` chain it names the part that failed. A variant compared with its union is
shown as the union, `Err(no)` against `Ok(5)`. A release build says what it said (SPEC §7.10, case build.assert-values;
re-recorded: the panics of test.shop, cli.test, Panics.*, StringsUnit.test_split_needs_a_separator, and the Windows
recording of build.workers' Ends). `pst mcp`'s `pst_run` keeps the lines in its `message` and still finds the place
(case mcp.run); `pst lsp` and `pst query` had nothing to change. Three messages that only repeated a side went (Gtk,
Ledger, Synth). Left, to decide with the user: a text for every record, made of its fields as `=` is, so that a record
without `toString` is shown too (Lumen's paragraph above); now it isn't shown.

**Decided with the user, 2026-12-20, the part for records:** in the panic of a failed `assert`, and only there, a value
without a `toString` is written as its type and its fields, `Point(x: 3, y: 5)`; inside it a value with a `toString` uses
that, the rest goes the same way; records, unions, lists and maps. `"{p}"` and `writeln(p)` stay `E0421`. The user added:
no massive nested structures. So with limits, to be chosen when building and stated in SPEC: a few levels deep, then `…`; a
list or map shows its first items and how many more there are; a whole side stays within some lines. Where the two sides
differ deep inside, showing the path to the first difference may say more than both values whole.
Done 2026-12-21 (the day it is): the part for records, as decided. In the panic of a failed `assert` (debug build, `pst test`), and only there, a value without a `toString` is shown by what it holds: a record as `Point(x: 3, y: 5)` with its private fields, one without fields as its name, a distinct type as `Meters(3.0)`, a union as its variant, lists and sets as `[a, b]`, maps as `[k: v]`, a `ref` as `ref` and its target, anything else as its type in angle brackets; inside, a value with a `toString` by that. The limits, stated in SPEC §7.10 (my choice): three levels of records, collections and `ref`s (a distinct type adds none), then `Point(…)` or `[…]`; ten items, then `… and N more`; a side longer than 100 characters laid out over lines, a part a line, recursively; of more than 20 lines the 20 from a few before the first differing line; and for sides laid out so the path to the first difference, `the first difference is at .lines[3].count`, or `the two differ in what isn't shown`. `"{p}"` and `writeln(p)` stay `E0421`. Built as `assertShown[T]` and its helpers at the end of System (so no line of System that cases cite moved), with `shownParts`, which the compiler supplies per type (Lower `shownParts`, `shownRecord`, `shownVariant`). The guide says it where tests are. Case build.assert-records (debug, release, `PST_IR=check`, valgrind); re-recorded build.assert-values (`Plain` is shown now), check.std-strings and resolve.std-strings (the new routines of System). `pst mcp`'s `pst_run` keeps the lines in its message as before; `pst lsp` and `pst query` had nothing to change.

### #413 `Args`: a command has subcommands or arguments, not both

library · request · filed 2026-12-20, from the sample Runner (#388)

#388 asked for `runner [TASK...]`, `runner list` and `runner graph`: a program that does its main thing with any
number of names, and has a few words that do something else. `make`-like tools, `git stash` (`git stash`, `git stash
list`) and `npm run` have this form. `Args` says "a command with subcommands takes the subcommand as its first
positional argument and has no arguments of its own", so `Command(arguments: [arguments("task")], commands: [list,
graph])` reads `runner compile` as an unknown command.

Runner has three `Command`s and looks at the first word itself (`execute` in examples/runner/Commands.pst). What is lost:
the usage of `runner --help` doesn't list `list` and `graph` (the sample names them in `about`), an option before the
word (`runner --file x list`) isn't seen as a subcommand, and the options that all three share are written in each.

Asked: a command with both. The first positional argument is a subcommand if it names one, else it is the first
argument; `--` before it makes it an argument (`runner -- list` runs the task `list`).

2026-12-20, from Synth: `synth SCORE`, `synth check SCORE` and `synth info FILE...` are the same form, and
examples/synth/Commands.pst looks at the first word as Runner does.

**Decided with the user, 2026-12-20:** a command may have subcommands and arguments of its own at once. If the first word
names a subcommand, that one takes the rest; otherwise the words are the command's own arguments. A word that is a
subcommand's name is given as an argument after `--` (`runner -- list`). `--help` shows both. Then Runner and Synth lose
their look at the first word.

Done 2026-12-21: as decided. A first word that names a subcommand chooses it, any other is the first of the command's
own arguments; after `--` a word is an argument where the command has arguments (a command with subcommands alone still
takes one after `--`, as before). A command with both needs no subcommand. `usage` writes two usage lines, the
arguments, the options and the commands, and a last line "An argument with the name of a command goes after '--'."
(SPEC §14, the unit's test "a command with subcommands and arguments of its own"). examples/runner and examples/synth
are one `Command` each and choose by `p.command`; the guide says when to declare both. `pst lsp`, `pst mcp` and
`pst query` checked: they show the unit's comments, which say it; nothing else had to change.

### #416 What a `case` takes out of a union can't be changed where it is: a union of things with state copies them

language · decided · filed 2026-12-20, from the sample Synth (#388)

Synth has two effects on the whole sound, an echo and a reverb, each with delay lines: lists of the last 20,000 or so
samples, of which one is replaced for every frame. The natural type for "the effects of a score, in its order" is a
list of a union:

    type
        Echoing = record
            samples: List[Real]
            at: Integer
        Room = record
            combs: List[Echoing]
        Effect = Echoing | Room

    procedure put(var this: Echoing, sample: Real)
        this.samples[this.at] := sample
        this.at := (this.at + 1) mod this.samples.length()

    procedure process(var this: Effect, sample: Real)
        case this of
            Echoing(e): e.put(sample)             { E0341 }
            Room(r): r.combs[0].put(sample)       { E0341 }

`E0341`: "'put' changes what is before the dot, which can't be case binding 'e'". The name that a `case`, an `is` or
a `while ... is` gives is a value of its own, also when the union is a `var`. What is left is to copy it out, change
the copy and put it back, `var changed := e`, `changed.put(sample)`, `this := changed`: while `this` still holds the
record the change copies the whole list, 6 µs a step for a line of 20,000 samples (a few ns in place), which is
0.27 s for each second of sound at 44100 Hz. The same holds for state in an `Option`: `lines: Option[Line]` can't be
changed either.

A record in a list or in a field can be changed where it is (`this.combs[i].process(x)`, `this.left.put(x)`), so the
sample has no union: `Echoed[S]` and `Reverberated[S]` are records with a field `active`, put together in a fixed
order, and a score has one echo and one reverb at most (examples/synth/Effects.pst). A `ref` in each variant would
work too, at the price of shared state.

To decide: whether a variant of a `var` union can be changed in place, and how it is written (a `var` before the name
in the label, as `(var n) =>` in a lambda, is one way). #402 looks at what a label may take apart; this is about
what may be done with what it names.

**Decided with the user, 2026-12-20:** `var` before a name in a label, in `case`, `is` and `while ... is`, also inside a
nested pattern: `Echoing(var e):`, `x is Some(var l)`, `Ok(Some(var t)):`. Allowed where what is looked at can itself be
changed (a `var` variable or parameter, or a field or list item of one); not on the result of a call. Changes to the name go
into the union in place. While the name is known, the arm may not give a new value to what it points into (an error that
says why). Without `var`, as before.
Done 2026-12-21: `var` before a name in a label, in the labels of `case` statements and expressions, after `is` (with `and`, in `while`) and inside a nested pattern; before `_` or a pattern it is `E0040`. What is looked at has to be a place that can change where it is: a `var` variable or parameter (`this` of a `var this` routine too), or a field or an item of a list or map of one. A call's result, a computed value, a `let`, a parameter without `var`, a loop variable and a place reached through a `ref` are the new `E0609`, which says why and what to write. While the name is known, an assignment to what it is the variant of or to what holds that, and a call that takes one of those as `var`, are the new `E0610`; the name and its place as two arguments of one call are `E0523`, as for any two overlapping places. In `Lower` the name is the place itself (`aliases`): the spot of what is looked at, with a step for each block on the way to the variant, computed once when the label is tried (an index checked, a map's entry found) and reached again at each use, so nothing of the variant is copied (case build.var-labels: an echo of 441,000 frames in 36 ms and 24 allocations). A new value of the name counts as a use (`W0206`); `E0340` and `E0341` on a name without `var` say to write it only where `var` could stand. Language server: hover says the name is the place of the variant, completion after it offers the routines that change it (case lsp.var-labels); `pst mcp`, `pst query` and `pst index` needed nothing. SPEC §5.2, §7.6, §9.1, §16 and the grammar; the guide (*Values*). The random programs write `var` labels in the seeds that end in 3 or 7, on `var` places and new `var` locals, with changes and new values in the arm; 816 ran, 500 of them with `var` labels, none differed (all `PST_IR` checks, debug and release). examples/synth: a score has any number of effects, in order, run as a `List[Sounding]` (`Sounding = Echoing | Room`) changed through `var` labels; the golden files are the same, and bench.sh's minute took 2088 to 2179 ms before and 2119 to 2233 ms after, within the noise. The compiler and the std units the seed builds don't use it yet. Open: the trial on a new AI session (rule 4).

### #417 `pst fmt` puts a chain of calls on one line, however long, and a line can't go on before a dot

tooling · shortcoming · filed 2026-12-20, from the sample Synth (#388)

Iterators that take their items from each other are put together with the dot, which is what Synth is there to show.
Written as the eye wants it,

    return (
        oscillators
            .mixed(levels: for partial in instrument.partials do partial.level)
            .enveloped(shape(instrument.envelope, seconds: seconds, rate: rate))
            .filtered(instrument.filter, rate: rate)
    )

compiles, as it is in parentheses, and `pst fmt` makes of it one line of 190 characters between the parentheses:
`oscillators.mixed(levels: for ...).enveloped(shape(...)).filtered(instrument.filter, rate: rate)`. It breaks a call
that is too long at its arguments, and a list at its items, but never a chain at its dots. Without the parentheses a
line that starts with a dot is `E0041` "unexpected indentation" and `E0040` "expected an expression, found '.'"
(#401 has the same for a line that starts with an operator).

The sample has a `let` for each step or two instead (`voice` in examples/synth/Mixing.pst, `rendition` in
Rendering.pst), which names things that need no name.

Asked: `pst fmt` breaks a chain that doesn't fit its line before each dot, one call a line, and keeps such breaks. To
decide with it: whether a line that starts with a dot goes on the line before without parentheses.

**Decided with the user, 2026-12-20:** no line that starts with a dot outside parentheses. The way to break an expression
over lines is parentheses around it, as it is: `let voice := (Oscillator(...)` and `.mixedWith(sub)` on the next line, up
to the `)`. What is wrong is `pst fmt`, which joins such a chain into one line, also one that the writer broke and that is
far too long: it keeps the lines of a chain in parentheses as they are written, one call per line, and breaks one that is
too long so. (A first answer of the same day, a leading dot without parentheses, was taken back by the user.)

2026-12-20, from Photos: `pst fmt` also fills a list of calls that doesn't fit one line into packed lines, so the
thirteen values of a row (`values` in examples/photos/Catalogs.pst, one a line as the columns of the SQL beside it) are
now four lines that have to be counted; and a `for` expression over a list literal that is too long breaks the literal,
one item a line, with `do (if ...)` after its `]`. The sample names the list first.
Done 2026-12-20: `pst fmt` breaks a chain of calls in parentheses before the dot of each call, what it starts from on the first line and each call on one of its own, a level deeper (`chainDots` in compiler/Fmt.pst; SPEC §15.3). A chain broken anywhere before one of its dots is kept so; one on one line stays while it fits. A chain is a parenthesized expression without an operator of its own (`try` allowed), so `(a.f() + b.g())` is no chain and is broken as before. The two from Photos fitted the same rule, the source's lines kept or a better break chosen: a list of more than ten items written one to a line stays so (`fills`), and a `for` expression that would be broken in a group before its `do`, as a list literal, gets parentheses and a line for its `do` instead (`brokenInClauses`). `voice` in examples/synth/Mixing.pst and `rendition` in Rendering.pst are one chain each again, and `values` in examples/photos/Catalogs.pst has one value a line. fmt.repo changed nothing else in the repository. Tried and left out: breaking the arguments of a call when breaking the last item that holds it doesn't help (it changed lines in eleven files of the repository, none for the better). `pst lsp` and `pst mcp` format with the same routine; `query` and `index` know no layout. Case fmt.chains.

### #418 Calling C from a program: the size of a C record, a null pointer, and a list as a buffer

library · requests · filed 2026-12-20, from the sample Synth (#388)

The unit `Sndfile` of examples/synth wraps libsndfile as a program would wrap a library that `lib/` doesn't have. The
`external` block, the C records, the record of callbacks (`SF_VIRTUAL_IO`), `handle` and `ofHandle` worked as SPEC §10
says, the first time. Three things had to be made by hand:

- **The size of a C record.** `sf_command(sound, SFC_GET_FORMAT_INFO, &info, sizeof (info))`, as many C libraries
  take a struct with its size. There is no `sizeOf`. `std/WorkerLines.pst` has a private one,
  `cast[Integer](p + 1)` of a `Ptr[T]` that is 0, and `Sndfile.pst` now has the same lines. Asked: `sizeOf[T]()` in
  `C`, for the types that C has.
- **A null pointer.** `sf_strerror(NULL)` gives the error of the last `sf_open`, and a closed sound is a handle that is
  null. `cast[Pointer](0)` needs an `unsafe` routine, so `Sndfile.pst` has `unsafe function nullPointer(): Pointer`,
  and each routine that only passes a null on would be `unsafe` without it. `isNull` already needs none. Asked: a
  null `Pointer` (and `Ptr[T]`, `CString`) that is written without `unsafe`, as it can't be read through.
- **A list as a buffer.** `sf_writef_float` takes a `float *` to the samples and `sf_readf_float` fills one. A
  `List[Real32]` doesn't go to C, so the sound keeps memory from `malloc` and copies each sample with
  `deref(buffer + i) := samples[done + i]`, and back with `samples.add(deref(buffer + i))` (`write` and `read` in
  Sndfile.pst; `writeBytes` and `read` of `Files` do the same for bytes, 2.6% of Vault's time in #408). From C
  there is `p.toBytes(count)` for bytes only. Asked: a list of numbers as a `Ptr[T]` for the time of a call, to read
  and to fill, or block copies both ways for all number types of C.

Small, with them: the constants of a C header are `Integer`s in Pasthon, so each call writes `CInt(ModeWrite)`;
a constant that states its type (decided, being built) takes that away.

2026-12-20, from Photos: a null pointer once more, for C's variadic `gdk_pixbuf_save(..., NULL)` in
examples/photos/SamplePhotos.pst, written `cast[Pointer](0)` as 125 places of lib and std do; `Gtk` and `Icu` each have a
private `nil()` for it.

**Decided with the user, 2026-12-20:** `C` gets all three. `sizeOf[T]()` for the types that C has (its numbers, C records,
pointers). `NullPointer`, for `Pointer`, `Ptr[T]` and `CString`, written without `unsafe`; reading through a pointer still
needs it. `lend`: a list of a C number type gives C a pointer into its own memory for the time of a lambda,
`samples.lend(p => sfWritefFloat(sound, p, frames))`; C may read it and write numbers into it, not change its length; no
copy. The doc says that the pointer is only good while the lambda runs. Then the 125 `cast[Pointer](0)` and the private
`nil()`s go, and `Files`' byte copies use `lend`.
Done 2026-12-20 (the day it is): `C` has `NullPointer`, `sizeOf[T]()` and `lend` (SPEC §4.13). `NullPointer` is a constant that the compiler knows by its unit and name (`isNullPointer` in compiler/Typecheck.pst): it has the pointer type that is expected, `Pointer` where none is, and E0819 doesn't hold for it. It is written `NullPointer = 0` in std/C.pst, as v0.17 builds C.pst and knows no constant of a pointer; a generic function would have needed parentheses and fits only `Ptr[T]`, and three constants three names. `sizeOf[T]()` is plain Pasthon in C. `lend` is ten overloads in C, for `Byte` and each number type of C, around a private builtin `elementsOf` that makes the list the variable's own (a copy only if another holds it) and gives the address of its first element (`addressIn` in compiler/Lower.pst); the test "a list lent to C..." of std/C.pst sees the same address twice in a release build. `cast[Pointer](0)` outside `unsafe` is E0902 with a hint, and a fix for a `Pointer`. 133 casts of std (outside the compiler's units), lib and the examples became `NullPointer`, the private `nil()` of Gtk and Icu and `nullPointer()` and `sizeOf` of Sndfile and WorkerLines went, and 32 routines that were `unsafe` only for a cast no longer are. Sndfile's `write` and `read` lend their lists, without the buffer of `malloc`. Left for after the release (#428): the 73 casts of the compiler's std units and Files' `writeBytes` with `lend`, which v0.17 can't build; Files' `read` doesn't fit, as a list can't be given a length outside System. Vault's backup of a tree of 60 MB with one job, best of three: 5.43 s before, 5.37 s with `writeBytes` lending (5.78 and 5.66 s of user time). `pst lsp`, `pst mcp`, `query` and `index`: hover and completion said `const NullPointer = 0`, now `const NullPointer: Pointer` (`headOf` in compiler/Lsp.pst; case build.c-null-size-lend); the rest needed nothing.

**Decided with the user, 2026-12-20, the pattern:** a pattern goes down through a union inside a union by itself, as a value
goes up: `Err(NotAPhoto(p)):` on an `ImportError`. Two ways down are an error that names both, as for building; the check
that a `case` covers everything works as if the levels were written out.

### #388 Sample projects that together need all of Pasthon

examples · proposal · filed 2026-12-20, asked by the user; ideas by an agent that read the guide, SPEC, std and lib

Eight programs of 1,200 to 3,000 lines, each with tests that need no person at the screen. Which to build is the user's.

| | Program | What it is | Needs most |
|---|---|---|---|
| 1 | Ledger | bookkeeping in plain text; imports CSV and bank XML by rules in TOML | `Decimal`, operators of a `Money` record, distinct types, `Args`, `Csv`, `Toml`, `XmlCodec`, `Pcre2`, `embed`, `linkStatic` |
| 2 | Lumen | a path tracer, a job per tile, PNG by its own encoder, a C twin for timing | `Vec3` operators, `Matrix[Rows, Cols]`, jobs, `frozen`, `JsonCodec`, `Zlib`, `Random` |
| 3 | Vault | a backup that stores chunks once, in packed files | own streams and iterators, `try for`, makers, enums with fields, resource record, platform files, `Binary`, `Hashes`, `LibArchive` |
| 4 | Runner | runs tasks from TOML that are out of date, several at once | workers, `wait`, `Signals`, `Processes`, `Weak`, `PriorityQueue` |
| 5 | Wiki | a web server on `Net` for Markdown pages, with a JSON API | own directives and a generator, `uses X from`, `Reflect`'s `invoke`, `Md4c`, `Gumbo`, `Url`, `Curl` |
| 6 | Synth | a score in text rendered to WAV through libsndfile | `external`, C records and callbacks, `unsafe`, own iterators, traits with fields |
| 7 | Edit | a small modal text editor in the terminal, with replayed keys for tests | `Terminal`, `Unicode`, unions of commands, function types in records, own `iter` and `contains` |
| 8 | Photos | a photo catalogue: SQLite, EXIF, a GTK grid, a contact sheet by Cairo | `Gtk`, `Cairo`, `Sqlite`, `Gexiv2`, a worker read beside the window |

Proposed order: as numbered, the cheapest check of the guide first and the most C libraries last.

Fits none of them: `runPath`, `deprecated`, `uses X from "https://..."`, `BigInt` itself, `EcmaScript`, `LibXml2`, UDP, and
the units that did uses and that need a service or a desktop (`OAuth2`, `GeoClue`, `LibSecret`, `Mvt`, `Geos`).

Expected to hurt, from reading only: #382 (`N` as a value, for `Matrix`), #386 (a trait that asks for `plus` and `Real`), #348
(no pattern in a pattern), #383 and #346 (speed). New: `Files` has no walk through a directory tree, which four of them need;
`Md4c` has no HTML writer; a connection of `Net` can't go to a job, and there is no HTTP server (#309, #56); a lambda is one
expression, which key and GTK handlers will feel. A Lua plug-in host (#139) would be the best C sample, but `liblua5.4-dev`
isn't installed.

2026-12-20: Ledger is built, in examples/ledger with its README, and the case examples.ledger runs it. It needed no
`BitSet[Char]`, which doesn't exist (#392), and found #389 to #395 and more of #348. Left: samples 2 to 8.

2026-12-20: Lumen is built, in examples/lumen with its README, a twin in C (`c/lumen.c`) and `bench.sh`; the case
examples.lumen renders with it. The C twin gives the same pixels, bit for bit. One job takes 1.8 times as long as
`gcc -O1` (#400). It found a wrong code in `Zlib` (#397, repaired), repaired #382, and found #396 and #398 to #401. Its
`Matrix` holds reals only (#386). Left: samples 3 to 8.

2026-12-20: Vault is built, in examples/vault with its README; the case examples.vault runs it, stops a backup with a
signal and damages a pack. It has every feature of its row but one in part: on Windows it only checks, as wine has no
`icu.dll` and makes no symbolic links. It found #406 to #410, and more of #393, #395, #399 and #401. A tree of 300 MB
takes 33 s with one job (#408). Left: samples 4 to 8.

2026-12-20: Runner is built, in examples/runner with its README and `bench.sh`; the case examples.runner runs it on a
small project and stops it with a signal. It has every feature of its row. It found #411 to #414, and more of #393 and
#410. A task that does nothing costs 1.5 ms where `make` takes 0.8 ms (#411). Left: samples 5 to 8.

2026-12-20: Synth is built, in examples/synth with its README, a score (`scores/evening.txt`) and `bench.sh`; the
case examples.synth renders with it, and CI installs `libsndfile1-dev`. It has every feature of its row, and `Real32`,
`Math`, `Random`, `Binary`, `Hashes`, `Args`, enums with fields, a pattern in a pattern and `requires` beside them. The
C side worked at once; it found #416 to #419, and more of #400, #410 and #413. A minute of music with about nine
voices takes 2.4 s. Left: samples 5, 7 and 8 (Wiki, Edit, Photos).

2026-12-20: Wiki is built, in examples/wiki with its README and `bench.sh`; the case examples.wiki tests it, checks
its two generated units, and serves the sample pages to `curl`. Its routes are a directive of its own, `route("GET",
"/wiki/\{name}")`, with `query` and `form` on parameters, which its `tools/RouteTable.pst` reads to write the dispatch.
It has every feature of its row but `Reflect`'s `invoke`, which doesn't fit: the routines need the wiki's state, which no
`ReflectValue` holds. Its generator has the sample's `Routes` by `uses ... from ".."`, and the pages are found by
`Files`' `walk` (#406). One worker
serves all connections, as a connection can't go to another yet (#355). It repaired #421, and found #422 and #423 and
more of #355, #398, #399 and #419. A rendered page is served about 4,500 times a second over one connection. Left:
samples 7 and 8 (Edit, Photos).

2026-12-20: Edit is built, in examples/edit with its README and `bench.sh`; the case examples.edit tests it, types key
files with the debug and the release build, and runs it on a terminal that `script` makes, made smaller in the middle
(SIGWINCH through `Signals`). Its text is a list of lines, and the screen moves sideways for a long line. It has every
feature of its row, and `Signals`, typed constants, `compare`, `Files`, `Args` and `Snippets` beside them. It found #424
and #425, and more of #414. A key costs about 0.25 ms on a file of 10 MB, nearly all of it making the screen, and opening
that file 152 ms. Left: sample 8 (Photos).

2026-12-20: Photos is built, in examples/photos with its README and `bench.sh`; the case examples.photos tests it
(the window on xvfb), imports forty photos that it makes, finds a moved, a copied, a changed and a removed one on a
second import, and makes a contact sheet. It has every feature of its row, with `walk`, `Hashes`, `Time`, `Binary`,
`Args`, jobs, error unions with nested patterns, typed constants and `compare` beside them. The window's thumbnails
come from a worker, read beside GTK's events with `wait`. The test photos are made by the tests: GdkPixbuf encodes the
pixels and `SamplePhotos.pst` writes their Exif with `Binary`. It found #426 and #427, and more of #417, #418 and #424.
Importing 1,000 small photos takes 0.1 s, the window shows its first thumbnails after 80 ms and all 1,000 after 0.5 s,
and a contact sheet of 50 pages takes 2.9 s, half of it compressing pages that are pictures (#426). All eight are built.
Done 2026-12-20: all eight samples are built, each in examples/ with its README and a case examples.NAME; what they found is in #389 to #427.

### #380 Smaller differences in how names are found

compiler · tools · filed 2026-12-20, from the review of name resolution

- `a + b` takes the same way as a call by name, so since #374 the own routine also goes first there. An operator is
  not a call by name: two that fit equally well should be `E0510` wherever it stands.
- Completion after `x.` for an `x: T` gives nothing: neither the routines that the bounds of `T` ask for, nor the fields.
- An unexported directive is `E0100`, "unknown directive", also as `D1::name`; other names get `E0109`.
- `i.quiet()` for an unexported routine only says that no function `quiet` is visible, not that it isn't exported.
- `Item.read("x")` without the unit of `Item` in `uses` says that `read` is in unit `IO`.
- In the unit `Ways`, `Ways::way(...)` is `E0100` with the advice "write 'way' alone", also where a parameter `way` hides it.
  The advice there has to be another name for the parameter.
- `E0836`, a field and a routine that are called alike, is only given if one unit has both.

2026-12-20: done, but for the last point. An operator that two routines fit equally well is `E0510` again (case
build.own-routine). Completion after `x.` gives what the bounds ask for (case query.bound-members). `D1::name` of an
unexported directive is `E0109`; without its unit it stays `E0100`, as for any other name. A call with the dot says that
the routine isn't exported, or which unit has it, `Item.read` which unit has the type, and `Ways::way` in `Ways` what
hides the name (case check.out-of-sight).

Left: `E0836`. SPEC §6.6 has it on purpose only where the field and the routine are in one unit (decided 2026-12-18). If
the field is of another unit, `b.onClick(1)` calls it and never the own routine, without a message. An error there too
would mean that a new field in a library can break a program that has a routine of that name. To decide with the user.

**Decided with the user, 2026-12-20:** a warning, at the routine, where the field is of another unit: the call with the dot
is the field's, and the routine is reached only as `onClick(b, 1)`. Not an error, so that a library's new field doesn't stop
a program. To build.
Done 2026-12-20 (the day it is): warning `W0818` at a routine of `this` whose name is that of a field holding a function of a record of another unit; `E0836` stays for one unit (SPEC §6.6, §16.8, case build.field-and-routine). Checked with `pst lsp`, `pst mcp` and `pst query`: completion after the dot offers only the field, and the warning comes with the others; nothing else had to change.

### #421 `PasthonSource` drops the directives of a parameter

library · bug · filed 2026-12-20, from the sample Wiki (#388)

`pst index` gives each parameter of a routine its directives (`"directives"` in `params`, SPEC §15.5), and
`PasthonSource`'s `ParameterDeclaration` has no field for them, so a generator that reads a unit through it can't see
`query("q") words: String`. The routes of examples/wiki mark parameters so, and `tools/RouteTable.pst` there reads them.
Asked: `directives: List[DirectiveUse]` on `ParameterDeclaration`, read as those of a routine are.
Done 2026-12-20: `ParameterDeclaration` has `directives`, read from `pst index` as a routine's are; the test "what a unit declares, from pst index" has a parameter with a directive of its own.

### #407 `Files` can't read or make a symbolic link, set a file's time, or say who owns it

library · request · filed 2026-12-20, from the sample Vault (#388)

`fileInfo` says that an entry is a `SymbolicLink`, when it was changed and what its permissions are. Putting a file back
as it was needs the other direction, and `Files` has `setPermissions` only. Vault declares the C functions itself, in
platform files of its own (examples/vault/FileExtras.linux.pst and `.windows.pst`, `Owner.linux.pst` and `.windows.pst`),
which is what a program can do, but each is a few lines that every program that copies, syncs, unpacks or installs
files writes again, with the layouts of `struct stat` and of Windows' calls:

- `linkTarget(this: Path): Result[String, String]`, the text that a link holds. `LibC` has `readlink`, which nothing
  of std calls. On Windows it is a reparse buffer (`DeviceIoControl`), which Vault left out.
- `makeSymlink(this: Path, target: String): Err[String]`. `LibArchive` can unpack a link only into its `link` field for
  the same reason.
- `setModified(this: Path, time: Instant): Err[String]` (`utimensat` with `AT_SYMLINK_NOFOLLOW`; `SetFileTime` through
  a handle). Without it a restored or copied file is as new as the copy, and `copyFile` of `Files` leaves it so.
- `owner(this: Path): Result[String, String]`, the name of the user, and `currentUser()`. Perhaps the number too
  (`FileInfo` has room for `owner` and `group`), which is what `chown` would take; Vault only shows the name.

Also met: `FileInfo` of a symbolic link made by `CreateSymbolicLinkW` under wine 9 is "File not found"; wine makes no
link there, so this says nothing of Windows, where it wasn't run.

**Decided with the user, 2026-12-20:** `Files` gets the four with these names: `linkTarget()`, `makeSymlink(target:)`,
`setModified(time)` and `owner()`, on Linux and Windows, or with an error that says that the system can't. `copyFile` then
keeps the time. To build with #406; Vault's platform files go.
Done 2026-12-20: `linkTarget()`, `makeSymlink(target:)`, `setModified(time)`, `owner()` and `currentUser()` in `Files`, on Linux (`readlink`, `symlink`, `utimensat`, `getpwuid_r`) and Windows (`FSCTL_GET_REPARSE_POINT`, which Vault had left out, `CreateSymbolicLinkW`, `SetFileTime`, `GetNamedSecurityInfoW`); each can do it on both, so none says that the system can't. `linkTarget` of what isn't a link says "not a symbolic link" on both. `copyFile` keeps the time on Linux too. `currentUser()` came along, as Vault compares `owner()` with it; a user the system doesn't know is their number on Linux and their security identifier on Windows. Vault's FileExtras and Owner platform files went. Hover and completion were checked and know them with no change.

### #406 `Files`: a walk through a directory tree

library · request · filed 2026-12-20, from the sample Vault (#388)

`listDirectory` gives the names of one directory. Every file below a directory, however deep, is what a backup, a search,
a build tool and a catalogue of photos want, and each writes the loop with a list of directories still to do: Vault did,
and three of the later samples of #388 need it too (Runner, Wiki, Photos), as `removeTree` of `Files` itself does.

Proposed, as it stands and is tested in examples/vault/FileTrees.pst, which uses nothing of the sample and can move into
`Files` as it is:

    type
        export TreeEntry = record
            export path: Path           { starts with the root that `walk` was given }
            export relative: Path       { from the root on: `sub/a.txt` }
            export depth: Integer       { 1 for what is in the root itself }
            export info: FileInfo

        export TreeWalk = record        { private fields }

    export function walk(this: Path): TreeWalk
    export function next(var this: TreeWalk): Result[Option[TreeEntry], String]
    export procedure skip(var this: TreeWalk)

`try for entry in root.walk() do` reads it: a `TreeWalk` is a `FallibleIterator`. What it does, each to be confirmed:

- A directory comes before what is in it, and the names of one directory in the order of their text, so that two walks
  of one tree give the same order. `listDirectory` gives them "in no particular order", so the walk sorts; a caller
  that doesn't care pays for it.
- The root itself isn't given. A symbolic link is given as a link and never followed, so there is no circle.
- `skip()` after a directory leaves out what is in it (`.git`, `node_modules`); after another entry it does nothing.
- After an `Err` (a directory that can't be listed, an entry that went meanwhile) `next` can be called again and goes on
  with what follows. `try for` ends at the first, so a program that wants to go on writes the `while` itself.
- Each entry has its `FileInfo`, which every caller so far wanted, at the price of an `lstat` each; `readdir`'s
  `d_type` could save it for callers who only want the kind.

Not in it, and asked for by nobody yet: following links, a largest depth, giving a directory after its entries (which
`removeTree` wants).

**Decided with the user, 2026-12-20:** `Files` gets `walk`: each entry below a directory, one at a time, read with `try for`;
symbolic links reported and not followed; the entries of one directory in the order of their names. To build from
examples/vault/FileTrees.pst, which Vault then uses from std.
Done 2026-12-20: `walk`, `next`, `skip`, `TreeEntry` and `TreeWalk` in `Files`, on Linux and Windows, as examples/vault/FileTrees.pst had them, which went; Vault, `Snippets`, examples/Duplicates.pst and tools/Rename.pst walk with it. The compiler's own walks in Lsp.pst and Query.pst follow links to directories and give a directory's files before its subdirectories, so they stay. Hover, definition and `pst query symbols` were checked and know it with no change.

### #386 What can no longer be written since #378

language · library · questions for the user · filed 2026-12-20, by the agent of #378

- The text of a `Result[Done, String]`: `"{file.close()}"` needs a `toString(this: Done)`, which is now only possible in
  `System`, and it has none. Six test programs had one of their own. Proposal: `System` gets one that gives `Done`.
  Decided with the user and done 2026-12-20: `System` has it, so `writeln(file.close())` prints `Ok(Done)`.
- A trait of a program that asks for an operator, such as `Summed = trait` with `function plus(this, other: This): This`,
  can't be met by `Integer`, as no unit but `System` can declare a `plus` for it. What is left is another name, `added`,
  or a `distinct Integer`.
  Decided with the user 2026-12-20: `System` declares `plus`, `minus`, `times`, `divide` and `negate` for each built-in
  number type, as it does `compare` (#389), so a number meets such a trait. `1 + 2` stays built in. To build with #389;
  Lumen's `Matrix` can then hold any such `T`.
  Done 2026-12-20, with #389: `System` has `plus`, `minus`, `times` and `negate` for each of the ten number types, and
  `divide` for `Real` and `Real32`, the types that have `/` (an own reading: an `Integer` has no `/`, so a `divide` for
  it would give a trait an operator that the type hasn't; to decide if it should be `div`). They are written in Pasthon,
  `return a + b`, and the operators don't call them. A routine for `[T: Summed]` made for `Integer` is the same code as
  one written for `Integer`: the release build's IR of the two is the same, an `add` and a `mul` in the loop, and so for
  `Real`. A program that doesn't call them is byte for byte as large as before. Lumen's `Matrix[T, Rows, Cols]` holds any
  `T: Scalar`, a trait of `Matrices` that asks for `plus`, `times` and the makers `zero` and `one`, which that unit has
  for `Real` and `Integer`; the picture and the time of a render are as before (2.15 s both). tests/RandomPrograms.pst
  sends numbers through such a routine for the seeds that end in 4 or 9: 500 programs, seeds 6000 to 6499, agree in
  all their builds. Case build.operator-traits.
- A `toString[T: Named](this: T): String` in the unit of the trait `Named`. The task said that this unit may have one,
  but a type that has its own routine for `Named` doesn't know that unit, so it would be found where `Named` is in `uses`
  and nowhere else. std needs none, so only `System` may.
  Decided with the user 2026-12-20: it stays an error (`E0734`); each type has its own one line in its own unit.
- `next`, which a `for` calls too, isn't among the names of #378. It can still be declared in any unit.
  Decided with the user 2026-12-20: `next` joins the list: only in the unit of its type (`E0734`) and only in the forms
  that `for` and `try for` call (`E0730`). Check the ports for a `next` that means something else, and tell them.
  Done 2026-12-20: `next` is one of the names (SPEC §4.10): `function next(var this: X): Option[T]`, or one that gives a
  `Result[Option[T], E]`, in the unit of `X`. Own readings: the `this` of a `ref` needs no `var`, as for the trait
  (`next(this: ref Cursor)`); a trait can ask for `next` only in these forms; an unexported `next` now serves a loop in
  every unit, as an unexported `iter` does. Refused in this repository and renamed: `Xml`'s `next(var this: Reader):
  Result[Event, String]` is `nextEvent` (it gives an event with an `EndOfDocument` of its own, not what a loop calls), a
  routine of `compiler/Lower.pst`, and counters called `next` in six test programs. In the ports, read only: did
  `src/lib/XmlPull.pst:50` (`next(var r: XmlReader): XmlEvent`, `E0730`; called in `src/DidOsmFile.pst:42` and `:60`) and
  deflower `mpu6502/tests/Semantics.pst:48` (`next(var random: Random, limit: Integer): Integer`, `E0730`; called at
  `:106` to `:110` and `:193`). The `next` of `LindeboomSets.pst` (lindeboom, and its copy in deflower) is as a loop calls
  it. No port calls `Xml`'s `r.next()`. The guide, docs/renames-v0.18.md and `pst query explain` have it; `pst index`,
  hover and references show a `next` as before, and nothing in `Lsp` or `Mcp` knows the names (rule 6: checked, nothing
  to change). tests/RandomPrograms.pst wrote `next` in both forms already. Case check.next-routines.
Done 2026-12-20: each point above has its decision and what was done. Still to do: the trials on a new AI session (docs/language-changes.md, rule 4), and telling did and deflower of their `next`.

### #389 The order of two texts or numbers as an `Order`: an own `compare` has nothing to pass on to

library · request · filed 2026-12-20, from the sample Ledger (#388)

A `distinct String` such as `Account` gets no order from what it holds (SPEC §4.4), so it writes a `compare`. That one
wants to give the order of the two texts, and no routine does: `compare(a.value, b.value)` is `E0511`, as `System` has a
`compare` for no type of its own. What is left is

    return if a.value < b.value then Order.Less else if a.value = b.value then Order.Equal else Order.Greater

which compares twice, and stands twice in Ledger (`Accounts.pst`, `Money.pst`). std has it too: `Time` has a private
`sign(a, b: Integer): Order` for its own `compare`s. Asked: `compare` in `System` for every `Ordered` type that it
declares, numbers, `String`, `Char`, `Boolean` and enums, so that `compare(a.name, b.name)` works in an own `compare` and
a second key reads as in `Money.pst`:

    let byCommodity := compare(a.commodity, b.commodity)
    return if byCommodity <> Order.Equal then byCommodity else compare(a.amount, b.amount)

Related, to decide with it: a distinct type takes `=` and the hash from what it holds, and not `<`. Once it has a
`compare` it has to have a `hash` too, three routines for "ordered as its text". A way to say "ordered as what it holds"
would take them all away.

**Decided with the user, 2026-12-20:** `System` gets `compare(a, b): Order` for every type of its own that has `<`: the
numbers, `String`, `Char`, `Boolean` and enums. `<` doesn't start to call it. `Time`'s private `sign` and Ledger's long lines
then go. To build after #348 is merged (it moves `System`'s lines). A distinct type gets no order from what it holds (decided the same
day): it has `=` and a hash as a record with one field has them (SPEC §4.10), and an order only with its own `compare`,
which is then `return compare(a.value, b.value)`. To look at without a question: whether an own `compare` on a distinct type
or record has to bring an own `hash` with it, where the `=` that it gives agrees with that of the fields. #404 keeps the
wider question.

Looked at, 2026-12-20, the `hash` that an own `compare` asks for: the requirement has a reason, and stays. A record or
distinct type with a `compare` and no `equals` has the `=` of that `compare`: `a = b` is `compare(a, b) = Order.Equal`
(SPEC §4.4), and no longer that of its fields. The hash that the fields would give agrees with that `=` only if the
`compare` calls nothing equal that differs in a field, and the compiler can't see that: a `compare` by a name without
regard to case, or by one field of two, makes equal keys with different hashes, and a `Map` would then hold both. For
`return compare(a.value, b.value)` on a distinct type the two do agree, and the `hash` is three lines that say nothing
new; what would take them away is a way to say "ordered as what it holds", which #404 keeps.
Done 2026-12-20: `System` has `compare(a, b): Order` for the integers, `Char` and the enums (one routine for any `T: Ordinal + Ordered`), for `Real`, `Real32` and `String` (SPEC §4.4). `<` doesn't call it: the release build's IR of a loop with `<` or `+` is the same as before, and `compare(x, limit) = Order.Less` in a loop is compiled in place, two comparisons and two selects. Own readings: a `Boolean` has no `<` (`E0305`), so it gets no `compare`, though the decision names it; a NaN is `Greater` on either side; `String` compares twice where the texts aren't in order, as the line it replaces did (a routine of the runtime that gives the order at once would halve that). `Time`'s `sign` is gone, and so are the long lines of Ledger's `Accounts` and `Money`, of `Numbers` (`BigInt`, `Decimal`) and of lib/glib's `Collation`. The guide and docs/renames-v0.18.md have it. The language server and the MCP tools (rule 6): `pst query symbols System`, hover, completion and `pst index` show the new routines as any other of `System`, and `pst query accepts` on a number lists them beside `min` and `max` (case query.calls); nothing in `Lsp` or `Mcp` had to change. Case build.operator-traits. Still to do: the trial on a new AI session (docs/language-changes.md, rule 4).

### #391 `try` doesn't pass an error union on to a wider union

language · decided · filed 2026-12-20, from the sample Ledger (#388)

`try` converts an error that is a variant of the function's error type (SPEC §9.2). An error that is itself a union, all of
whose variants are variants of the function's, isn't converted:

    type
        Small = A | B
        Wide = A | B | C

    function wide(n: Integer): Result[Integer, Wide]
        return Ok(try small(n))         { small gives Result[Integer, Small] }

is `E0508`, "an error of type Small, which isn't a variant of Wide". This is what layers do: `parseJournal` fails with
`SyntaxError | Rejected`, and `loadJournal` with those or `Unreadable`. Without the conversion the function takes the
error apart and puts it together again, an arm for each variant. What works today, and what Ledger does, is the union as
a variant: `LoadError = Unreadable | JournalError`, which `try` converts, at the price of a `case` in a `case` for whoever
wants a `SyntaxError` out of a `LoadError` (#348). Neither SPEC §4.7 nor the guide says that a union can be a variant, or
that this is the way. To decide: convert a union to a wider one, in `try` and where a `Wide` is expected, or say in SPEC
§9.2 and the guide to nest them.

**Decided with the user, 2026-12-20:** a union converts by itself to a wider union that has all its variants: in `try`, in a
`return`, as an argument and in an assignment. Where the small union is itself a variant of the wide one, that goes first, as
today. Nothing converts from wide to small: that takes a `case`. To build after #348.
Done 2026-12-20: a value of a union is converted to a union that has all its variants, wherever that one is expected (SPEC §4.7): as an argument, in an assignment or a declaration with a type, in a `return`, as an item, a field or a branch, and as the error of a `try` (§9.2). It holds there the variant that it held; a variant that is a block of its own is the same value, and the others are put in a block of the wide union. Where the small union is itself a variant of the wide one, it becomes that variant. A routine that takes the argument as it is goes before one that takes it converted, and two that both convert are `E0510`, as for a variant. Not converted: from wide to small (`E0300` and `E0508` name the variants that are lacking), a whole `Result` or `Option` (the message says `Ok(try ...)`), a `var` argument, and the two sides of `=`. Own decisions, the narrowest reading each: the variants count as declared, so a union inside the small one must be a variant of the wide one too; an argument that would have to tell a type parameter of the wide union isn't converted; several values without an expected type, `[small, wide]`, get no union from it; two unions with the same variants convert both ways. Ledger's `LoadError` names its three variants and `try` passes a `JournalError` on. tests/RandomPrograms.pst writes it for the odd seeds that end in 9 (a `Fault` as a `Shape`), and the guide and docs/renames-v0.18.md have it. The language server and the MCP tools (rule 6): `pst query accepts`, `pst_accepts` and completion after a dot now also give the routines of a union for a variant of it and for a smaller union, which they didn't for a variant either (case query.union-accepts); hover and the types that `pst query type` shows needed nothing. Cases build.union-wider and check.union-wider; 650 random programs agree in all their builds (seeds 3000 to 3499, and 150 that end in 9 from 4009 on). Found with it: #415. Still to do: the trial on a new AI session (docs/language-changes.md, rule 4).

### #392 A constant can't say its type, so a `BitSet` constant needs a function around its literal

language · request · filed 2026-12-20, from the sample Ledger (#388)

A lexer wants its character classes as constants: `Digits`, `NameStart`. A constant has the type of its value (SPEC §5.1)
and only an `embed` constant is written with a type, so

    const
        Digits: BitSet[Byte] = [Byte('0')..Byte('9')]       { E0042, E0040 }
        Digits = [Byte('0')..Byte('9')]                     { E0305: a range works only in a BitSet literal }

are both errors, and without the range the second is a `List[Byte]`. The same goes for a `Set`, an empty `Map`, a
`List[Shape]` of one variant and an `Option`. Ledger has a function that does nothing but give the type,
`function bytes(set: BitSet[Byte]): BitSet[Byte]`, and `Digits = bytes([Byte('0')..Byte('9')])` (examples/ledger/Lexer.pst).
Asked: `Name: Type = value` in a `const` section, as `let` and `var` have it.

With it: #388 asked for "`BitSet[Char]` ranges in the lexer", and a `BitSet` holds no `Char` (`E0701`), so the lexer goes
over the UTF-8 bytes of a line and its sets are of `Byte`. That works well, as every byte of a character beyond ASCII is
128 or more, but each element is written `Byte('a')..Byte('z')`. A `Char` literal where a `Byte` is expected, for a
character of ASCII, would make it `['a'..'z', '0'..'9']`.

2026-12-20, from Lumen: the same for a `List[Byte]`. `Signature = [137, 80, 78, 71, 13, 10, 26, 10]` is a `List[Integer]`,
which `writeBytes` doesn't take, so examples/lumen/Png.pst has the same function `bytes` around its two constants.

**Decided with the user, 2026-12-20:** a constant may state its type, `Name: Type = value`, as `let` and `var` do. To build
after #348. The `Char` literal where a `Byte` is expected is not decided.
Done 2026-12-20: `Name: Type = value` in a `const` section (SPEC §5.1). The type is what the value is expected to have, as for `let`: a number of another width, a `List[Byte]`, a `Set`, a `BitSet` with ranges, an empty `Map` (`[:]`), a variant for its union. A value of another type is `E0300`; a type without a value stays for `embed`. A constant whose value has no type by itself is told the declaration with one: `E0301` for `[]` and `[:]`, `E0305` for a range. The `bytes` functions of examples/ledger/Lexer.pst and examples/lumen/Png.pst are gone; the guide has the rule, docs/renames-v0.18.md the note, and tests/RandomPrograms.pst writes such constants for the seeds that end in 4 or 9. The language server and the MCP tools (docs/language-changes.md, rule 6): hover, `pst query hover`, `type`, `def`, `symbols` and `pst index` show the declaration with its type, completion offers types after the colon, `pst fmt` keeps the form and `pst ast` shows the type; nothing in `Lsp` or `Mcp` had to change. Cases build.const-typed and check.const-typed; 500 random programs (seeds 2000 to 2499) agree in all their builds. Not decided and left: a `Char` literal where a `Byte` is expected. Still to do: the trial on a new AI session (docs/language-changes.md, rule 4).

### #348 A pattern inside a pattern: `x is Some(JsonArray(_))`

language · decided · high · filed 2026-12-19, from batchpad

A pattern names a variant and gives a name to what it holds. A variant inside another can't be
asked for in one: `x is Some(JsonArray(_))` is `E0040`. Batchpad's move to v0.15 met it 8 times,
on the `Option[Json]` that Json's readers give, and wrote `x.getOr(JsonNull) is JsonArray(_)`.
That needs a default that is surely another variant, and gives no name to the list where one is
wanted: that takes a second `is`, `if x is Some(v) and v is JsonArray(items) then`.

2026-12-20, from the sample Ledger (#388): met six times in 1,800 lines, as `Ok(Some(t))` of a lexer, `Err(SyntaxError(e))`
and `is Err(Unbalanced(_))` of error unions, and `Some(TomlString(s))` of `Toml`. It is the form that is written first.

To decide: whether patterns nest, in `is` and in the labels of `case`; whether the fields of a
record can be in one; and what the check that a `case` covers everything (and the warning for a
label that can't be reached) then says of `Some(JsonArray(_))` beside `Some(_)` and `None`. To
look at first: how often std, lib, the compiler and the ports have two tests where one nested
pattern would do. #349 takes away batchpad's 8 places, which asked for it.

**Decided with the user, 2026-12-20:** patterns nest, for variants only, in `is` and in the labels of `case`, as deep as
is written: `x is Some(JsonArray(items))`, `Ok(Some(token)):`, `Err(SyntaxError(e)):`. A plain name binds the whole value,
`_` takes any. A `case` must still cover everything, and the error names a form that is missing (`Ok(None)`). Labels are
tried from the top; one that can't be reached, as `Some(JsonArray(_))` after `Some(_)`, gets a warning. No patterns on the
fields of a record, and no numbers or texts inside one. `E0055`, which says that patterns don't nest, goes.
Done 2026-12-20: a pattern stands in the parentheses of a variant, as deep as is written, in the labels of a `case` statement and expression and after `is` (SPEC §7.6, §9.1, §16). The check of a `case` works on the rows of its labels: `E0602` names what is missing as the shortest labels to write (`Ok(None)`, and `Err(_)` where it said `Err[String]`), a label that those before it leave nothing for is the new `W0817`, and a variant named twice without a pattern stays `E0601`. The code tests each variant once on the way to an arm, as a tree. `E0055` is gone; a number, a text, an enum's member or the fields of a record in a pattern get `E0040` or `E0603` with what to write. The guide has the rule, `Prompts`, `Toml`, `Reflect` and Ledger's `Rules` use it, and the compiler's own two steps wait for the seed (#405). The random programs write patterns in the seeds that end in 3 or 7, with two new unions; 500 ran, none differed. Language server and MCP checked: completion offers the variants of what the variant around it holds (new, case lsp.nested-patterns); hover, definition, rename, `pst query`, the fixes of `W0802` and `E0206` and `pst ast` needed nothing; `pst index` and the MCP tools' descriptions say nothing of patterns. Open: the trial on a new AI session (rule 4).

### #397 `Zlib` compresses a few bytes of 144 or more to data that no one can read

library · bug · filed 2026-12-20, from the sample Lumen (#388)

`let one: List[Byte] := [200]`, and `one.compress().decompress()` is `Err(incorrect data check)`; Python's zlib says the
same of the bytes. So is every input short enough for a block with the fixed code (RFC 1951 §3.2.6) that holds a byte
from 144 on: a PNG of a few pixels, in Lumen's first test. The codes were worked out over 286 symbols, and the fixed code
has lengths for 288: the last two are never written, but take their 8 bits codes before the 9 bits ones of the bytes
from 144 on, which so came out 4 too low. v0.17 has it too. The case lib.zlib compared one byte, `a`, and texts that
are long enough for a dynamic block.

Done 2026-12-20: `writeSymbols` works the codes out over all the lengths it is given. A test in `Zlib.pst` for single
bytes around 144 and a short list of high ones; the case lib.zlib has the set "few high bytes", both ways against the
system's zlib and gzip. Nothing of the language changed, so the language server and the MCP tools have nothing to follow.

### #382 A constant type parameter can't be used as a value

compiler · bug · filed 2026-12-20, found with #377

`for i := 0 to N - 1 do` in `function upTo[N: Integer](xs: Array[Integer, N]): Integer` is the example of SPEC §8, and is
`E0990` when the program is built: "type parameter 'N' as a value is not supported by the code generator yet". So are
`return N + 1` and `"{N}"`. `pst check` says nothing.

Done 2026-12-20: the lowering gives the number that the instance has for the parameter, so `for i := 0 to N - 1 do`, `N + 1`,
`"{N}"` and `requires row < Rows` work, also in a lambda and a `for` expression; case build.const-type-parameter. Bootstrapped
from v0.17, stages 2 and 3 equal. `pst query hover` and `instances` already said the right thing of `N`, so the language server and the MCP tools needed
no change; `pst query type` on it gives nothing (#396). Not part of this: an expression as a constant argument, the
`Array[T, Rows * Cols]` of SPEC §4.12, stays text and equals no number (#396).

### #378 A routine of one's own for what the compiler does itself: `toString` of an `Integer`, `iter` of a `List`

language · decided · high · filed 2026-12-20, from the review of name resolution

The text of numbers, strings and enums without a `toString`, and a loop over a `List`, are built in. Another routine for them
can be declared, and is then used in some places and not in others, without a message:

- an imported enum `Color` and an own `toString(this: Color)`: `c.toString()` gives the own text, `"{c}"` gives `Red`;
- an own `iter(this: List[Integer])`: `for x in xs` doesn't use it, `for x in xs.iter()` and `xs.sum()` do;
- an own `toString(this: Integer)`: the same. `n.toString()` was `E0510` until #374, and now takes the own one. In
  `show[T: Printable](x: T)`, `x.toString()` for an `Integer` is then `E0990` from the code generator, which is a bug.

Proposal: such a declaration is an error, as a `destroy` outside the unit of its record is: `toString`, `iter` and
`entries` can't be declared for a type whose text or loop the compiler makes, which holds for an enum outside its own unit.
To decide with the user. A related thing to settle with it: an own `toString(this: List[String])` changes `"{names}"` in the
units that see it and not in the others, as it is less general than that of `System`.

**Decided with the user, 2026-12-20, wider than the proposal:** a routine that the language calls by itself, with no name in
the code, can only be declared in the unit of its type. These are `equals`, `compare`, `hash`, `plus`, `minus`, `times`,
`divide`, `negate`, `contains`, `elementAt`, `setElementAt`, `toString`, `iter`, `entries` and `destroy`. Anywhere else it is an
error at the declaration. It works the same in every unit, with or without `export`. The types of `System` (numbers, `String`,
`List`, ...) have theirs in `System` only. Of an operator with two operands, the unit of one of them is enough. An enum follows
the same rule as a record: its `toString` is in its own unit, and without one its text is the name of the member. A routine
that a trait asks for and that code calls by its name (`size`, `decode`) stays free. So `"{names}"` no longer depends on
where it stands.

**Decided with the user, 2026-12-20, too:** these names only take the exact form that the language calls, everywhere: no other
parameters, also not with a default, and no other result. `E0730` asked it only of the operator routines in the unit of the
record (SPEC §4.4). A wrong form is an error at the declaration that shows the right one. So `toString(x, maxDecimals: 2)`,
`compare(x, y: List[Integer]): Integer` and `destroy(ui, widget: w)` need another name.

The exported routines that this takes the name of, with the new names, decided with the user on 2026-12-20:

| Now | New |
|---|---|
| `x.toString(maxDecimals: 2)` of a `Real` (`Strings`) | `x.toRoundedString(maxDecimals: 2)` |
| `n.toString(base: 16)` of a `BigInt` (`Numbers`) | `n.toBase(16)` |
| `rows.toString(separator: ';')` (`Csv`) | `rows.toCsv(separator: ';')` |
| `e.toString(indent: "  ")` and `doc.toString(indent, declaration)` (`Xml`) | `toXml` with the same parameters, and `toString()` without any |
| `s.toString(format)` (`Snippets`) | `s.toText(format)`, and `toString()` without any |
| `ui.destroy(widget)` (`Gtk`) | `ui.remove(widget)` |

Done 2026-12-20. The wrong unit is the new `E0734`, also for `destroy`, so `E1102` is gone; a wrong form is `E0730`. SPEC §4.10
has the rule. A general routine, whose `this` is a type parameter, only belongs in `System`: one in the unit of a trait would be
found in some units and not in others. A call by name still needs the unit in `uses`, and the routine exported. The enum's
own path, the loops that skipped an own `iter`, and the part of #376 for these names are gone, and so is the `E0990` (cases
check.language-routines and build.language-routines). What is left: #385 and the questions of #386.

### #376 One generic instance for places that see different routines

compiler · bug · high · filed 2026-12-20, from the review of name resolution

The routine that a bound asks for is looked up where the trait is checked (SPEC §8.2). But `labelOf` in
compiler/Layout.pst compiles an instance once per routine and type arguments (`instKey`), with the routines of the
first place that asks. `Outer` has its own unexported `size` and `toString` for `Things::Thing` and calls the generic
`deep(x)` of `Inner`; program `P` has others for the same type. With `P`, `own()` of `Outer` gives
`size 111 text P's text`; a program without them gets `size 222 text Outer's text` from the same call. So what a program
declares changes what another unit does, without a message. SPEC decides it: each place gets its own routines, so the
instance has to be told apart by the routines that were chosen too, where they differ.
Done 2026-12-20: places that see different routines for what the bounds ask for get instances of their own, also of the generic routines that those call (SPEC §8.1, §8.2); all others go on sharing one. The key of an instance (`instKey` in compiler/Layout.pst) has, for the file that each type argument comes from, the routines in sight there that a trait could choose and that not every unit sees (`ownAnswers`), without those that nothing in the instance can ask for (`seenFrom`). For most programs that is nothing: the compiler and did have no more instances than before. Case build.sites.

### #379 An own `equals` with a bound doesn't see the routines of the place that compares

compiler · bug · filed 2026-12-20, from the review of name resolution

`Boxes` exports `equals[T: Sized](a, b: Box[T])`, and a program has a type `Thing` with a `size`. `equals(a, b: b)` works,
and `a = b` is `E0305`, "'=' doesn't work on Box[Thing]: it isn't Equatable". `opHolds` in compiler/Typecheck.pst checks the
bounds from the unit of the record, and not from where the comparison stands. The same for `compare` and `hash`.
Done 2026-12-20: what the bounds of an `equals`, `compare` or `hash` ask for is looked up from where two values are compared (SPEC §4.4). A record has one equality in the program, also in a list or as a key, so it is the same for a value that another unit made. Two units that see different routines for it can't both have theirs: that is `E0733` when the program is built. Case build.bounded-equals.

### #377 A bare constant in a `case` label is looked up in another way than elsewhere

compiler · bug · high · filed 2026-12-20, from the review of name resolution

- In `function pick[N: Integer](xs: Array[Integer, N], n: Integer)` with a constant `N = 5` in the file, the label `N:` is
  5 and not the type parameter: SPEC §3.5 looks at type parameters first. It is silent. Without the constant it is `E0100`,
  "unknown name 'N'".
- A label that two units in `uses` export is `E0100`, "unknown name", and should be `E0110`.

`constLabel` in compiler/Typecheck.pst uses `visible`, which only knows the level of the unit; the fallback of
`bareVariant` does the same.
Done 2026-12-20: the name of a constant in a label is looked up as it is anywhere else (SPEC §7.6): a type parameter hides it (`E0605`), and one that two units in `uses` export is `E0110`, with the fixes. The same for the alias of a variant. A label that names a constant text also made the check of the IR fail, as the label had no type. Case build.label-names.

### #374 A unit can't name its own routine where an imported one is like it

compiler · language · question · high · filed 2026-12-20, from did

A unit has `describe(x: Integer)` and uses `Shapes`, which exports one with the same parameters. The unit can't call its
own:

- `describe(1)` is `E0510`, "ambiguous": the routines of the file and of the units in `uses` are overloads of each
  other (SPEC §6.7), and neither fits better.
- `Mid::describe(1)`, in unit `Mid` itself, is `E0100`: "this is unit Mid itself: write 'describe' alone", which leads
  back to the first error.

`Shapes::describe(1)` works, so only the unit's own one is out of reach. What is left is to rename it. A program has the
same.

Proposal: the name of the file's own unit or program may stand before `::`, and finds what the file declares, exported
or not. The message of `E0510` can then name both forms, with a fix for each. The other choice: the own routine wins from
an imported one that fits equally well. That needs no writing, but then a routine added to the file silently changes what
a call does. To decide with the user.
Done 2026-12-20, decided by the user: the unit's own routine goes first where an imported one, also one of `System`, fits equally well (SPEC §6.7), in a call and as a value. No name of the unit itself before `::`: it would make code less readable and is almost always redundant. One that fits better still goes first, two imported ones that fit equally well are still `E0510`, and so is one of a bound beside one in sight. Where a type has to have a routine (a trait, a string) two that fit equally well stay an error (§4.10). Case build.own-routine.

### #375 `Gtk`: the looks and icons that did's windows still lack

lib · high · filed 2026-12-20, from did

None of it is urgent, says did. `Gtk` has no way to do these:

- **An entry with a wrong value**: GTK's style class `error`, put on and taken off as `setSuggested` does with
  `suggested-action`.
- **An icon in a `menuItem`**: it has only a text now.
- **Another icon on an icon button** that is there already: `iconButton` takes it only when it makes the button.
- **Rows of a `listBox` that look current or disabled**: the list has no selection (mode 0), and a `Row` has no field for
  either. Whether a disabled row can still be chosen is to be settled with it.
- **A key code for Shift**: pressing it gives a key event with key 0, as `keyOf` knows `Alt` but not `Shift`
  ($FFE1, $FFE2). Control gives 0 too and belongs with it.
Done 2026-12-20, in `Gtk`: `setError(widget, on)` for an entry; `menuItem(text, icon)` with one of the desktop's icons and `menuItem(text, path, size)` with a picture file; `setIcon(widget, icon)` and `setIcon(widget, path, size)` for a button that has an icon or picture (setting the same again does nothing); `Row` has `current` (the desktop's colours for what is selected) and `disabled` (dim, no `Row` event by mouse or keys, but its tooltip and `Hover` events stay, as did asked); `KeyShift` and `KeyControl`. Tests in the unit, and the looks seen in a snapshot.

### #373 JSON and XML of an enum that has a `toString` can't be read back

library · bug · found 2026-12-20, on reviewing #330

The units that tools/Reflect writes gave an enum as `"{x}"`. Since #351 that is the text of its own `toString`, and
`decode` expects the member's name: `{"color":"warm red"}` was `'warm red' isn't a Color`. v0.17 has it.
Done 2026-12-20: the generated `encode` names each member itself. A `...Reflect.pst` of v0.17 has to be written again (docs/renames-v0.18.md). Case reflect.codecs.

### #330 JSON and XML reading by makers

library · decided with the user, 2026-12-19, from #329

`decodeList(d, item: decodeOrder)`, `decodeOption` and `decodeMap` of `Reflect` are given the
reader of each item. With #329 they become makers that a trait asks for, found by the type:
`List[Order].decode(d)` for any `T` that can be decoded. The code that tools/Reflect writes,
`JsonCodec`, `XmlCodec` and examples/reflect follow, and writing (`encodeList`, ...) goes by a
trait in the same way. It shows in std when a maker is right, which an AI copies. Comes after
#329, whose agent tries it on a copy; how a program calls it outside a generic routine
depends on the question that #329 reports.

The design, from the trial on a copy by the agent of #329 (2026-12-19): traits `Decodable`, with
`function decode[D: Decoder](from: D): Result[This, String]`, and `Encodable`, with
`procedure encode[E: Encoder](this, into: E)`, in `Reflect`, which has both for the basic types,
`List[T]`, `Option[T]` and `Map[String, V]`; `decodeList`, `encodeList` and the like go. The tool
writes a `decode` and an `encode` for each type. A program writes
`try JsonCodec::decode[List[Item]](text)` and `JsonCodec::encode(x)`. After #332, so that no
`uses Reflect` is needed and the generated code can say `Orders::Item.decode(from)`. The records
`Decoder` and `Encoder` of the two codecs keep their names: where both are in sight the unit
tells them apart (`JsonCodec::Decoder`), as the user wants for such names.
Done 2026-12-20: as designed, without a change of the language. `Reflect` has `Decodable` and `Encodable`, and both for `String`, `Integer`, `Real`, `Boolean`, `List[T]`, `Option[T]` and `Map[String, V]`; tools/Reflect writes a `decode` and an `encode` for each marked type, and takes the ones a unit declares itself. `JsonCodec::decode[List[Item]](text)`, `JsonCodec::encode(x)`, the same of `XmlCodec`, `x.toValue()` and `ofValue[T](v)`. As fast as before. `E0700` now also says for a routine of `this` what a `List[T]` misses: that `Item` has no `encode`. docs/renames-v0.18.md has what a program changes. Case reflect.codecs. The trial on a new AI session is still to be done (docs/language-changes.md, rule 4).

### #335 The leak report of a debug build doesn't say that a circle is the cause

runtime · messages · filed 2026-12-19, from the trial of #328

A parent and its kids that refer to each other are never released. A debug build reports the
blocks at the end, with their types and lines (exit 70), but not that they keep each other, nor
that `Weak` is for that. The trial's session had to search std for it. Where blocks that are left
refer to each other in a circle, the report can say which field closes it, and name `weak`
(docs/language-changes.md, rule 3). Where it finds no circle it says nothing more.
Done 2026-12-20: the report shows the fields of one circle in their order and the one that closes it, with `Weak` and `weak(r)` (SPEC §11). It starts at the block that was made first and prefers a field that isn't a collection, so that of a parent and its kids it is the parent's reference, whichever was made first. It says nothing without a circle, for one of more than a million blocks, or after fifty million references. Each thread's report looks at its own blocks. The names of the fields are in debug builds and in those with `PST_IR=counts` only: a release build stays as it was. Case build.leak-circle. The trial on a new AI session is still to be done (docs/language-changes.md, rule 4).

### #362 A routine that the compiler supplies can't be a value

code generation · request · low priority · found 2026-12-19, with #347

`let f: function(Real): Real := sqrt` passes `pst check` and is E0990 when it is built: the routines that the
compiler supplies itself (`sqrt`, `trunc`, `toString` of a number) have no code of their own to
point to. `x => sqrt(x)` does it. `Lower` could make that lambda itself where such a name stands as a value.
From #347 step 2 until step 4 a debug build stopped there with an assertion of the compiler instead of E0990.
Case build.supplied-values.
Done 2026-12-20: the name is the lambda that calls it, which `Lower` makes (`suppliedValue`), for what the compiler
supplies and for functions of C, also with type arguments (`writeln[Integer]`, `new[Node]`). Those that can only be
called are an error in the check, `E0841`: `addr`, `cast` and `ofHandle`, which need an `unsafe` routine around them,
`toCString`, whose result lasts as long as the block with the call, and a C function with `...`. Case
build.supplied-values; the random programs have `popCount[Integer]` as a value.

### #86 More local improvements in the emitter, after #82

code generator · low priority · reported 2026-12-07, from #82

Matching C isn't a goal (SPEC §1: no optimization passes, only simple local
improvements). Within that, #82's benchmark (`Cairo.blur`, now about 270 ms) still shows
some waste that the emitter could avoid at the spot where it writes the code:

- A constant operand is first loaded into a register (`mov ecx, 4; imul rax, rcx`);
  `add`, `sub`, `imul` and `cmp` have forms that take it directly.
- In `c + (i - r) * 4` the left side is pushed and popped around the right; when the
  left is a variable or a constant, the right can be computed first, for `+`, `*` and
  comparisons.
- An element's address is four instructions (`shl`, `add`, `lea`, `mov`) where a
  scaled-index load (`mov rax, [rax + rcx*8 + 32]`) is one; `X86` can't encode it yet.

Not asked for: locals in registers across a routine, or bounds checks lifted out of
loops. Both need knowledge of the whole routine, which is the kind of pass §1 leaves
out; they would need a decision first. Measure with #82's benchmark and the compiler's
own build time, and keep an improvement only where it is clearly simpler or faster.

2026-12-19, found while designing #183, apart from it: `Resolve.checkCasing` takes 6% of the
compiler's build of itself: for each file it goes through the references of all files. A list per
file would end that. (The other point found there, that `=` on strings called `memcmp` also if the
lengths differ, is done: 2.7% fewer instructions in that build, and a loop that compares 10,000
strings with one took 75 ms instead of 120.)
Done 2026-12-20: `checkCasing` goes through the references once, for all files together: the compiler's build of
itself takes 9,348 million instructions instead of 9,475 (1.3% fewer) and 6.10 thousand million cycles instead
of 6.38. The three points above it no longer hold, seen in the code of a routine with
`c + (i - r) * 4 + xs[i] * 1000`, as builds write it since #183 and #347: constants are operands
(`cmp r12, 0x64`, `imul rax, rax, 0x3e8`), nothing is pushed around the right side (`lea r12, [r12+rax*4]`; checked operations in a debug build),
and an element is one load (`mov rax, [rbx+r13*8+0x20]`).

### #371 In CI, Wine wrote a page fault beside a program with threads

tests · Windows · filed 2026-12-19, from the CI runs of 17a1d530 and 9b24c2c5 (#355)

Case build.frozen and then build.messages failed on `wine: Unhandled page fault on read access to
0000000000000008 at address 00006FFFFB542600 (thread 008c)` on standard error. The program's output was whole and its
exit status 0.

It is Wine's own. Its threads 008c and 0094 start before the program does, and 008c was one of `winedevice.exe` in
three logs. That process loads `ntoskrnl.exe`, which reads at offset 8 of a pointer at just that place (`...2600`), in
`IoCreateDevice`: the driver that makes the device isn't there yet. Read from the machine code of wine 9.0, as Ubuntu
24.04 has it; the crash itself never came here, in 84 runs. Wine starts that process each time its server starts, and
the server stops soon after the last program, so nearly every Windows case of the suite took the chance.
Done 2026-12-19: the CI and release jobs start Wine's server once, before the suite, and keep it (`wineserver -p`). If the message comes back, the reason above is wrong.

### #364 `c.toString()` is an error for an enum without a `toString`

language · filed 2026-12-19, found with #351

`"{c}"` writes the name of the member, and `x.toString()` gives it in a routine with `[T: Printable]`, but
`Color.Red.toString()` is `E0511`: `System` has one for each primitive type and none for enums. SPEC §2.8
says that `x.toString()` is the text that interpolation uses. To do: let `System` have one for any enum,
which gives way to the enum's own.
Done: `System` has `toString[T: Ordinal + Printable]`, so each enum and each integer type has one; an enum's own goes first, as it is less general. Case build.enum-text.

### #352 A type with an error in it makes right calls ambiguous

compiler · messages · filed 2026-12-19, from the trial of #332

`Level = distinct 1..5` is `E0040`. After it, `read(text): Result[Level, String]` fits every type, so
a right `Color.read("a")` beside it is `E0510`, "ambiguous", which makes a newcomer doubt the form.
A routine whose types have errors should be left out of the choice, or the call say nothing
(as elsewhere for a type with an error). And `E0040` at a number where a type is expected could say
that there are no types such as `1..5`.
Done: where more than one routine fits equally well, those with an error in their types are left out, and the call says nothing if none is left. `E0040` at a number before `..` says that no type is a range. Case check.ambiguous-after-error.

### #349 `Json`'s `field` gives the value, `JsonNull` where it is missing

library · decided with the user, 2026-12-19, from batchpad's move to v0.15

`j.field(key)` gives an `Option[JsonValue]` (#236), and since #296 the readers chain on one. That
is right before `string()` and the like, and wrong where a program wants the value itself: as the
argument of its own routine, in a `case`, or with `is`. Batchpad's move has `.getOr(JsonNull)` at
18 of its 44 calls of `field`, as in `valueText(p.field("value").getOr(JsonNull))`. Beeldvangst
(`part`), batchpad (`member`) and compiler/JsonFields.pst each wrote a helper for it. JSON
has a word for nothing, `null`, and an `Option` around it makes two.

Decided:

- `j.field(key)` gives a `JsonValue`: the member, or `JsonNull` if there is none or `j` isn't an
  object. So `valueText(p.field("value"))`, `case j.field("data") of`,
  `if j.field("chunks") is JsonArray(list) then`, and chains as they are now.
- `j.get(key)` gives the `Option[JsonValue]`, as `get` of a `Map` does, for where a missing member
  and one that is `null` differ. The doc comments of both say which to use when.
- `field`, `string`, `integer`, `real`, `boolean` and `items` for an `Option[JsonValue]` go.
- `Toml` has no null, so its `field` stays an `Option`, with its readers on one.

With it: compiler/JsonFields.pst loses its helper, and tools/Rename, PasthonSource and
what else has `getOr(JsonNull)` after a `field` loses that (the compiler's part as the seed
allows). docs/renames-v0.16.md gets the steps: `j.field(k).getOr(JsonNull)` is `j.field(k)`, and
`j.field(k) is Some(v)` is `j.get(k) is Some(v)`, which keeps what a program does; a compiler's
fix for them if it can be sure. The rules of docs/language-changes.md hold.
Done as decided. `compiler/JsonFields.pst` is gone, and the compiler, the tools and the libraries use `field` directly. What a program wrote for the `Option` is an error now (`E0511`, `E0603`), so nothing changes in silence; docs/renames-v0.17.md has the steps. No fix of the compiler for them: it would have to know `Json` by name. The rules of docs/language-changes.md: SPEC and the doc comments say when `get` is meant; no trial on an AI, as the plain way now is the shorter one.

### #356 No fix for a plain call on a `ref` where the routine takes `var this: T`

compiler · fixes · high priority · reported 2026-12-19, from did's move to v0.15

ApplyFixes of v0.15 turned `poll(lb, ...)`, with `lb: ref Loopback`, into `OAuth2::poll(lb, ...)`, which
is `E0300`: expected Loopback, found ref Loopback. `lb.poll(...)` is right. `poll` takes `var this: Loopback`
there, and a plain call doesn't go through a `ref`, only one with the dot.

Found, 2026-12-19: did's code was `OAuth2.poll(lb, ...)` before, so that the fix of `E0127` made `OAuth2::poll`
of it is right. In v0.15 `poll` takes `var this: Loopback` instead of the `ref`, and the call is `E0300`,
whose text says `write 'lb.poll(...)'` but has no fix, so it was left to do by hand. `E0300` should carry the fix
that its text names, with and without a unit before the name.
Done. In v0.16 the plain call has the fix already; a call with the unit before the name, `OAuth2::poll(lb, ...)`, now has it too, unless another unit in use has a routine of that name for the same type. Case check.ref-routines-unit.

### #351 A `toString` for an enum is called by name, but not by `"{c}"`

language · decided with the user, 2026-12-19 · filed 2026-12-19, from the trial of #332

A program can declare `function toString(this: Color): String` for its own enum. `c.toString()` then
calls it, but `"{c}"`, `writeln(c)` and `"{[c]}"` write the member's name, as an enum is `Printable`
by itself (§4.10). So one value has two texts, and nothing says so; the trial's session found
it by a test that failed. The guide says that `"{x}"` uses the `toString` of any type that has one.

Decided: `"{c}"`, `writeln(c)` and the text of a collection use the enum's own `toString` if the unit of the
enum has one, as for a record. An enum without one still writes the name of its member.
Done as decided: `Env.enumText` finds the `toString` in the unit of the enum, exported or not. `x.toString()` in a generic routine, which was `E0990` for an enum, gives the same text. Case build.enum-text; the random programs write one.

### #370 A child program had the signals blocked that its parent intercepts

library · bug · found 2026-12-19, with the plan for #355

After `interceptSignals([Signal.Terminate])`, a program started with `run` couldn't be stopped with SIGTERM: a
child keeps the set of blocked signals, also when it becomes another program. With the threads of #355, which block
all signals, every child would have had it.
Done 2026-12-19: the child unblocks all signals just before it becomes the program. Case build.child-signals.

### #363 A map in a record was read as it was before a change of one of its entries

code generation · bug · high priority · found 2026-12-19, by the random programs of #347

After `b.rows[1].xs.add(7)`, `b.rows[1].xs.length()` gave the old length if the map `b.rows` had another
owner too. The key was looked for in the shared map, which was then copied for the change; `Common` took the next
read of `b.rows` for that first one, as both read the same field of the same record. Only in release
builds, v0.15's too. A debug build was right, as no pass runs there.
Done 2026-12-19: the map is copied, if it is shared, before its key is looked for (`Lower::reach`). Case
build.map-read-after-change.

### #347 Debug builds through the IR, without its optimizations

compiler · decided with the user, 2026-12-19, from #183

A construct of the language is written twice now: in `Emit` for debug builds (8,800 lines with the
runtime and linking) and in `Lower` for release builds. Decided: debug builds take the same route as
release builds, skip the optimizations, and keep their checks.

Measured 2026-12-19, with the IR and no passes (`PST_IR=no:params,no:counts,no:common,no:selects,no:dead`)
against a debug build of today: a small program builds in 0.07 s instead of 0.06, the compiler in
2.75 s instead of 2.2 (10,059 million instructions against 7,834; with all passes 10,805). The programs
run faster: Mandelbrot 132 ms instead of 376, `fib(38)` 294 (421), the sieve 459 (571), Collatz 777
(1757), though that is without the checks of overflow, which a debug build has.

The steps, each with the full suite and the random programs:

1. `Lower` and `Machine` learn what only debug builds have: the checks (overflow, conversions and
   the others of SPEC §15), the places of panics and what a trace shows, the places of allocations, the counts
   checked by the runtime, and the leak report. Behind a switch first, so that both ways can be compared.
2. Debug builds switch over. Every panic, its text and its place stay as they are, and so does the order
   in which things are released, as the debug build is the reference for it.
3. The random programs compare the old way, debug through the IR and release, some thousands of them,
   for Linux and, as far as it runs, Windows.
4. Last, what `Emit` has for routines goes, with the switches that need it (`off`, `first:N`). What `Lower`
   doesn't know is then an error in the compiler (an internal one, with the place), not slower code.

To watch:

- The time of `pst run` and `pst build`. Most of the difference is lowering and giving out
  registers, not the passes; a simpler way to give out registers may do for a debug build.
- The random programs lose their independent second way. What stays to compare is the IR with and
  without passes, and C for what C has too. A fault of `Lower` itself shows in both, so cases with a known
  answer have to cover each construct (docs/language-changes.md). What else can stand in for the
  old way is worth thinking about before step 4.

Steps 1 to 3 done 2026-12-19; step 4 is left. The suite gives the same output both ways, and so do
4,500 random programs for Linux and 400 for Windows, with each panic, its place, its trace and
the leak report. The compiler builds in 2.6 s instead of 2.25 (9449 million instructions against
8161, 16%), a small program in 53 ms instead of 52. Giving out registers is 5.7% of it, so it
stays as it is for release builds. What was cheap to leave out was looking each routine through for
what `Lower` doesn't know (11%): `Lower` now says so itself (`E0990`). With their checks, debug
builds run Mandelbrot in 137 ms instead of 375, the sieve in 398 (543), `fib` in 277 (416) and
Collatz in 992 (1679), and the compiler as a debug build builds itself in 7.7 s instead of 9.5.
Executables are 2% larger than before to 8% smaller (docs/compiler-notes.md). Of the ports,
built to look at and not changed, `did` is 0.8% smaller and builds in 12% more instructions, others
are between 17% smaller and, with large tables of constants, 14% larger.

On the way the random programs found two bugs that v0.15 has too: #360 and #361.

What can stand in for the old way in step 4, in the order in which I would do it:

1. **The last compiler that has the old way**, kept as the reference: its commit gets a tag, and
   `RandomPrograms` takes a second compiler that builds each program with `PST_IR=off`. That is
   as independent as today and needs no code here. It only knows the language of that day, so the programs
   compared with it can't use what is newer, and a fault in the checker that is mended later has to be
   left out by hand.
2. **The IR with and without passes**, which is debug against release, in the random programs already. It finds
   faults of `Passes`, and of `Registers` and `Machine` where the code differs.
3. **Other registers**: a switch that gives out only a few. The same program with 3 and with 14
   shows faults of `Registers` and `Machine`, also in routines too small to run out of them.
4. **An interpreter of the checked tree**, for tests only, if 1 gets too old. It shares the checker and parts of
   `Layout` with the compiler, but nothing of `Lower`, and needs neither registers nor counting; when a destroy
   hook runs it would have to do by counting too. It is the only one that learns new constructs, at
   the price of writing each twice again, though in a few lines.

C can only stand in for numbers, where 1 and 3 do as much.
Step 4 done 2026-12-19: `Emit` has the runtime, the thunks for C and linking; `Lower` is the only place that writes code for a construct, and says E0990 in both builds for one that it doesn't know. The switches `off`, `first:N` and `uncovered` went, and with them 5,700 of the 50,900 lines of the compiler, which is 11% smaller. Every other program has the same bytes. In place of the old way came 1 and 3 above: `RandomPrograms --reference` compares with the compiler of commit fdbaeb03, the last one that has it, and `PST_IR=few:N` gives out only a few registers. A debug build stopped with an assertion of the compiler at a routine that it supplies itself as a value (`sqrt`), where a release build said E0990; both say it now (#362).

### #361 A `var` argument that is an entry of a map in a box was written back after the box was freed

code generation · bug · high priority · found 2026-12-19, by the random programs of #347

`exchange(owner, count: var owner.held.counts[named(1)])` gets the entry's value in a slot, which goes
back in the map after the call. If the routine puts another `ref` in `owner.held`, the one with the map may
have no other owner; it was freed, and the entry was written to freed memory. The box was kept for
the call, but not if the key was computed by one. Only in release builds, v0.15's too; straight
from the tree it was right.
Done 2026-12-19: the box is kept unless it is held already. Case `build.var-entry-in-box`.

### #360 `Integer(c)` panics for an overflow that another instruction had

code generation · bug · high priority · found 2026-12-19, by the random programs of #347

In a debug build, v0.15's too, `Integer('Z')`, or another conversion to a type of 64 bits, looked at the
processor's overflow flag without having computed anything. If the instruction before it had set it, as
`abs` of a `Real` does, it panicked with `P0002`. Through the IR a conversion that always fits has no check.
Done 2026-12-19: straight from the tree such a conversion has none either. Case `build.converted-flags`.

### #353 Investigate: light tasks on one thread, for a program that waits on many things

language · design · requested 2026-12-19, by the user, from #309

A program has one thread and one `wait` (#32). What it starts gives its answer later and on its own,
so the program has to find out again what the answer was for: did keeps some 14 maps from a request's number
to that, and the sketch of `Http` (#309) had each request carry a value `about` for it. The user:
"this seems a workaround for our funny concurrency system". In a language where code can wait while other
code runs, the code itself remembers. The idea, not its syntax:

```pascal
for tile in missing do
    start
        let image := try http.fetch(Request(url: tile.url))
        map.show(tile, image)
```

To find out, before anything is built:

- **Light tasks on one thread**: one runs until it has to wait, then another goes on. Two never run at
  once, so the counts stay non-atomic and tasks share data. Whether each has a stack of its own, or the
  compiler turns a routine that waits into a state (with or without marking it, as `async` does). Cost per
  task in memory and time, on Linux and Windows, in debug and release builds.
- **What others do, and what they learnt**: Go, Java's virtual threads, Kotlin's and Lua's coroutines, Zig,
  C# and JavaScript (`async`), Erlang, Free Pascal and Delphi; structured concurrency (Trio, Java, Swift).
- **Meeting what Pasthon has**: `wait`, `Sources`, Gtk's main loop and callbacks from C (a task can't be
  left in the middle of one), `try`, panics, `defer`, `destroy`, `ref` and `var` across a wait, the leak
  report, stack overflow, traces, and the threads that share nothing of SPEC §11.2.
- **Safety**: what another task may change while one waits; how a reader sees that a call can wait;
  how a task ends early (cancel, the window closes), and who waits for it; where its `Err` goes.
- **What it makes of real programs**: did's loading of tiles and the maps of `UiInit`, beeldvangst's
  TDLib, widgetlink's server, each with and without it.

The findings and a proposal go to the user, one question at a time. Until then `Http` is built
without its part for several requests at once.

**Research, 2026-12-19** (by an agent that read only; small experiments in C on Linux, nothing on
Windows, and neither GTK nor libcurl was run on a task's stack).

- **Ways.** A stack per task: a switch routine, a scheduler in std, and the compiler has to know which
  calls wait; measured 14 to 61 ns a switch, 23 to 64 ns to start and end one from a pool, 4.5 KB per
  task (8 KB or more expected in debug builds). A state machine made by the compiler: 2 to 4 ns and
  perhaps 100 to 500 bytes, but a transformation of 3,000 to 5,000 lines (a guess). Each wait ends in
  the network or a system call, so only the memory would count, from some 100,000 tasks on. Callbacks:
  a lambda is one expression here, so a sequence of requests falls apart. Threads (§11.2) are for work
  that blocks or computes; they can't touch the window's state.
- **Stacks have to be large**: librsvg used 132 KB for one picture. 1 MB reserved, of which only touched
  pages cost memory, with a guard page. On Windows fibers (`CreateFiberEx`).
- **Others.** Own stacks: Go, Java's virtual threads, Lua. Marked routines: Kotlin, Swift, C#,
  JavaScript. Rust took green threads out, as two models had to share one interface; Zig made waiting a
  matter of an interface that is passed, with an error for cancelling. Kotlin, Java and Swift came to
  groups that wait for their tasks. The case against own stacks (C++, P1364): one call that
  blocks stops all tasks.
- **The serious meeting in the compiler**: `Layout.movable` and the lending of arguments rest on a
  routine reaching a box only through its arguments. A call that waits has to count as reaching every
  box, or another task sees a moved-out list, or frees what was lent. `W0815` mustn't advise
  `var this: T` for a routine that waits.
- **Also**: a `Source` goes stale when another task changes the window, so it has to be made anew;
  `Net` and `TerminalSystem` call `poll` themselves and have to go through `wait`; destroy hooks and
  callbacks from C may not wait; two tasks that write to one connection need turns.
- **Programs**: did's request maps and the long `if response.id in ...` go, but `App` and `TileLayer` have to
  move behind `ref`. Beeldvangst gains partly, as `td_receive` blocks and gives nothing to wait on, which
  needs a thread. Widgetlink, one window and one connection, should keep its loop.

Proposal:

```pascal
procedure load(this: ref Layer, http: ref Client, url: String) waits
    case http.fetch(Request(url: url)) of
        Ok(r): this.arrived(url, r)
        Err(e): if not e.stopped then this.failed.add(url)

runTasks(tasks => app.run(tasks))        { returns when every task in it has ended }
tasks.start(() => layer.load(http, url))
tasks.stop()                             { each wait in the group gives Err(Stopped) }
```

Tasks run on one thread and only a wait switches; a task belongs to a group; a routine that can wait
says `waits`, calls have no mark; a `var` place behind a `ref` can't go to a call that waits. In steps: `waits`
and its checks (600 to 900 lines), stacks and `Tasks` on Linux (700 to 900), Windows (200 to 300),
`Net`, `TerminalSystem` and `Gtk` (300), `Http` for several at once (200 to 300), the guide and a trial. First a
throw-away trial of did's window on task stacks. Bad sides: one call that blocks (`lookup`, a file,
a dialog of GTK) stops all; a value read before a wait can be out of date after it, which no check finds in
general; `waits` spreads through signatures. The alternative is `about` (about 200 lines), which
doesn't help where requests follow each other.

For the user, in this order: tasks at all; stacks or a state machine; `waits` in the signature; a group
always; a lambda or a `start` block; stopping as an `Err` of each wait; no `var` place behind a `ref` across
a wait; threads next, for what blocks.
Decided with the user, 2026-12-19: no. Light tasks on one thread are green threads, and Pasthon doesn't get those. One thread with one `wait` stays (#32), and the threads that share nothing of SPEC §11.2 stay the plan for work that blocks or computes. Several things at once go by threads that share nothing (#355), with many tasks on each real thread as a later step (#354).

### #334 After the next release: the compiler's routines without a needless `ref`

compiler · filed 2026-12-19, from #328

`W0815` finds 669 routines in compiler/ whose `this: ref T` could be `this: T` or `var this: T`.
v0.14 doesn't find a routine of `this: T` for a `ref T` (#327), so they wait until the seed is
v0.15. Then apply the fixes, `ApplyFixes compiler` (with a compiler that shows only `W0815`, if
the fixes of other warnings have to wait), take `W0815` out of the case check.repo, and look
whether the bootstrap and the speed of the compiler stay the same, as they did in a copy
(2026-12-19). The units of std that the compiler is built with have none.
Done 2026-12-19: all 1093 fixes of `W0815` in compiler/, by then more than the 669 of the issue, and the case check.repo no longer leaves the warning out. From v0.15 the bootstrap gives a stage 2 and 3 with the same bytes. The compiler's build of itself went from 11,353 to 11,366 million instructions (0.1%) in the same time, and what it builds is the same; the compiler itself is 5.6% larger, as a call of `var this` on a `ref` is longer (#346, docs/compiler-notes.md).

### #332 Questions left by makers: calling one outside a generic routine, and the unit of the trait

language · questions for the user · filed 2026-12-19, by the agent of #329

- Two functions of one unit that differ only in what they give, `read(text): Result[Item,
  String]` and `read(text): Result[Color, String]`, can be declared as makers, but a plain call
  `read(text)` is `E0510`. Proposal: `Item.read(text)` calls the one that gives an `Item`, chosen
  as a bound does (§4.10), also for `List[Item].read(text)` and, in a generic routine,
  `List[T].read(text)`. The other way, letting the expected type choose, works only where one is
  given (`let x: Result[Item, String] := read(text)`), and not under `try`, which is where most
  of these calls stand.
- A routine that a trait asks for is looked for in the unit of the type and in sight. For a
  `List[Item]` or an `Integer` the unit of the type is `System`, so a program that calls
  `JsonCodec::decode[List[Item]](text)` has to name `Reflect` in `uses`, where the maker for lists
  is, though it uses nothing else of it. Proposal: the unit that declares the trait counts too.
  Without it, #330 asks for one more unit in each program.

2026-12-19: the trial of #329 ran into the first. The session had makers for `Integer`,
`Boolean` and `String` in one unit and wanted to test each: `fromSetting("true")` is `E0510`,
and it then tried just the proposed `Boolean.fromSetting("true")`, which is `E0306`, "is a type,
not a value", without a hint.

Decided with the user, 2026-12-19, on the first: yes. A type may stand before the dot of a call
anywhere, and the function of that name whose result has the type is called, chosen as for a
bound: `try Order.read(text)`, `List[Color].read(text)`, and `List[T].read(text)` in a generic
routine. No trait is needed for it. `read(text)` without the type stays right where only one
fits.

Decided with the user, 2026-12-19, on the second: yes. A routine that a trait asks for, maker or
not, is looked for in the unit of the type, in the unit that declares the trait, and in sight.
Two that fit equally well are an error where the bound is checked, as now.
Done 2026-12-19: `Item.read(text)` calls the function without `this` that has an `Item` in its result, in sight or exported by the unit of `Item`, for every way to write a type, and `List[T].read(text)` in a generic routine (SPEC §4.10). The one that has the type least deep in its result goes first, and the error of a `Result` doesn't count. `E0514` says that none gives the type and lists what there is; `E0510` for calls that only differ in what they give names the types to write. A routine that a trait asks for is also looked for in the unit of the trait. Completion after a type, signature help and `pst query` know such calls, and the random programs write them, also in generic routines. docs/writing-pasthon.md says when to write the type and when not; docs/renames-v0.16.md what can change for a program. std has no functions yet that only differ in what they give: #330 brings the first, and #350 asks about others. The trial on new AI sessions is still to be done (docs/language-changes.md, rule 4).
Tried on two new AI sessions, 2026-12-19 (docs/language-changes.md, rule 4), with only the guide and the
compiler. Three types read by functions of one name: `Color.read(text)` and the others right at the
first attempt, without a trait. A circle made from a radius, a text or two points: `Circle(radius: ...)`,
`parseCircle(text)` and `circle(a, b)`, no type before the dot, as is right. Their errors came from what the
guide didn't say: `export`, tests, a private field for a checked value, a loop over an enum; it does
now. The rest is #351 and #352.

### #183 The compiler's architecture for optimizations

code generator · high priority · reported 2026-12-15, from the user

Collects the open speed issues and is where the architecture for them, and for the ones
after them, is decided. Today (SPEC §1, §15) the compiler has no IR and no optimization
passes: the emitter walks the typed AST and writes x86-64 with a stack-based expression
scheme, making only local improvements as it goes. "The fastest generated code" is a
non-goal. Whatever is decided here may change that line of §1, which then changes first.

**The issues, by what they need**

| | issue | what costs | needs |
|---|---|---|---|
| reference counts | #151 | `x.isSome()` on a field retains and releases the field, where `is Some(_)` reads only the tag | knowing a value is only read during a call: borrowing across calls, or inlining |
| | #167 | `length(xs)`, and each element of a `for`, retain and release | the same, for reads of a list and its elements |
| | #156 | `any(iter(xs), lambda)` is 9 times the loop: an iterator and a closure made, `rt_release` 40% | inlining a small generic routine and its lambda, then the reads it borrows |
| calls | #155 | `add` is 5 times an element write: a call to `rt_list_resize` that grows by one | a capacity in the list (runtime) and an inlined fast path |
| | #168 | `Map` is 2.5 to 8 times Nim's `Table` | partly the hashing and probing (library), partly `Option` results and calls per operation |
| instructions | #86 | constants loaded into registers, push and pop around a simple right side, 4 instructions for an element's address | local improvements in the emitter, as now |
| library only | #158, #159 | appending a list in place; `Json.toString` copying per level | no compiler change |

Closed ones of the same kinds: #102, #103, #104, #105, #106, #82, #20, #28: each was
fixed in the emitter, at the spot. What was tried and didn't pay is in
docs/compiler-notes.md: locals in callee-saved registers (more instructions, as long as
expressions go through the stack) and last-use moves (cost more in the compiler than they
gained).

**What is to be decided**

Most of the open cost is reference counting and calls, not instruction choice: the
emitter sees one expression at a time, so it can't tell that a value is only read, or
that a call is small enough to write in place. The ways open:

1. **Keep the AST-walking emitter**, and add analyses on the typed AST that it asks:
   "is this value only read here", "is this routine small and not recursive". Cheapest;
   each optimization is its own analysis, and they don't combine.
2. **A lowered IR between check and emit**: a tree or linear form with explicit
   retain, release, calls and temporaries, on which passes run (inlining, removing a
   retain followed by its release, constants), and from which the emitter writes code.
   New optimizations become passes on one form. Costs a layer the compiler builds for
   every routine, and the "Turbo" goal (§1, item 10) bounds how much it may slow
   compiling the compiler.
3. **2, and registers**: an IR in which values live in registers, with an allocator.
   The notes say registers only pay with register operands throughout; this is where they
   would come from. The largest change, and the farthest from §1.

Questions: which of these; whether §1's non-goal changes and to what; how much compile
time each may cost (measured on the bootstrap); whether release builds alone run the
passes; which issue goes first to prove the choice (#167 and #151 share the most).

Decided 2026-12-15, by the user:

- **Option 2**: a lowered IR between check and emit, with retain, release, calls and
  temporaries explicit, and passes on it; the emitter writes code from it and stays
  stack-based. No register allocator for now. The C calls stay in the emitter, so the
  Windows calling convention (#34, step 2) is written once.
- **Speed is a goal** (SPEC §1, item 12, in place of the non-goal): a release build is
  measured against the same program in C at `gcc -O1`, as #158 measures. No ratio to
  reach is set yet; it comes once a benchmark set of the issues' programs is measured.
  Reaching C at `-O1` will probably need registers in the end (option 3), which is a
  decision of its own.
- **Compile time**: the passes may make the bootstrap, built as a release, at most 25%
  slower. A pass that doesn't pay for its time is dropped.
- **Release builds only** run the passes; debug builds emit as now. The suite already
  tests both builds.
- **First**: #167 and #151, a pass that drops the retain and release around a read that
  only borrows. SPEC §15's "no IR and no optimization passes" changes when it is built.

2026-12-18: #283 did loops over iterators in the emitter, without the IR: `next` is
compiled in the loop, and its item and the iterator are kept in slots. `length`,
`byteLength` and `charCount` of a variable or a field no longer retain it (part of #167).

Decided with the user, 2026-12-19, in place of option 2: **option 3**, the IR with values in
registers and an allocator from the start. What option 2 was to begin with, #167 and #151, is
done in the emitter, as are #155, #156 and #168; what is left of the distance to C is loads and
stores of slots. Adding registers later would mean writing the way from the IR to code twice.
Release builds, best of three, against C at `gcc -O1` (i5-6500), seconds:

| program | Pasthon | C | |
|---|---|---|---|
| `fib(38)`, calls | 0.41 | 0.27 | 1.5 |
| sieve to 20 million, a list | 0.50 | 0.33 | 1.5 |
| Collatz to 2 million, integers | 1.34 | 0.57 | 2.4 |
| Mandelbrot of 600 by 600, reals | 0.38 | 0.12 | 3.2 |
| SHA-256 of 50 MB (2026-12-18) | 1.06 | 0.27 | 3.9 |

As decided before: release builds only; the bootstrap at most 25% slower; debug builds emit as
now. It goes in bit by bit: first routines with only numbers, while the emitter goes on
writing every other routine, until the IR covers it. Every case runs in both builds. The
design of the IR goes to the user before it is built. High priority, by the user, the same day:
the design starts at once, and building it goes before other work, v0.15 included.

2026-12-19: a design is in docs/ir-design.md, proposed to the user and not decided yet. Machine
code written by hand as the design would give it, against now and C at `-O1`, ms: Collatz 416
(1380, 583), Mandelbrot 116 (365, 127), the sieve with its bounds checks 313 (474, 292),
`fib(38)` 213 (414, 249), a loop over strings 46 (253, 30). To decide: the design as a whole;
what debug builds do in the end; after which step v0.15 goes out; how the 25% is counted; a
limit on the size of executables; conditional moves for short branches.

2026-12-19, the user: "finish #183", given as the goal after the design was explained. So the
design of docs/ir-design.md is built, steps 0 to 6. For what the user didn't speak about, the
proposals of the design hold until they say otherwise: the 25% is counted net on the bootstrap,
with the cost of the passes reported beside it; executables at most 10% larger; conditional moves
for short branches. Whether debug builds go through the IR too is asked after step 6. The release
of v0.15 is asked by itself.

| step | state |
|---|---|
| 0, `Layout` out of `Emit` | built 2026-12-19: every program is the same, byte for byte |
| 1, numbers, calls, loops | built 2026-12-19: Collatz 480 ms (1320 before, C 557), Mandelbrot 129 (354, 119), `fib(38)` 269 (407, 243); more in docs/compiler-notes.md |
| 2, strings, lists, records, `ref`, `var` | built 2026-12-19: the sieve 323 ms (450 before, C 261), `score` 51 (279, 23), SHA-256 798 (1058, 284); 43% of the routines of the compiler; more in docs/compiler-notes.md |
| 3, unions, `case`, `try`, `for`, interpolation | built 2026-12-19: a program of `Option`s and `case` 205 ms (590 before, C 91), loops over lists 2.7 to 3.5 times as fast; 87% of the routines of the compiler, whose own build takes as long as before step 1; more in docs/compiler-notes.md |
| 4, maps, iterators, lambdas | built 2026-12-19: loops over iterators and maps and calls with a lambda 1.2 to 6 times as fast, none of the rows of #283, #156 and #289 slower; 98% of the routines of the compiler, whose own build takes 5% fewer instructions than before step 1; more in docs/compiler-notes.md |
| 5, C calls, `unsafe`, `defer`, main code | built 2026-12-19: every routine goes through the IR, here and for Windows, and so does what stands outside routines; bytes of C memory 3.6 times as fast as after step 4, calls of C 1.1 to 2.1 times; the compiler's own build takes 6% fewer instructions than before step 1; more in docs/compiler-notes.md |
| 6, what only release builds used out of `Emit` | built 2026-12-19: 1,900 lines less, the compiler 4% smaller, every other program the same bytes; `PST_IR=check` makes a routine that doesn't go through the IR an error |

Done 2026-12-19, with the commits that name #183; the last is "What only release builds used is gone
from `Emit`". Programs are 1.1 to 6 times as fast as before it, and take 0.9 to 1.3
times as long as in C for numbers and the sieve, 2 for strings and unions and 2.6 for SHA-256; the compiler builds itself with 6% fewer
instructions. docs/ir-design.md says how it works and docs/compiler-notes.md has the measurements. What
could still be gained is in #346, and whether debug builds go through the IR too in #347.

### #345 A crash when the index of a `var` argument reads the place of the one before it

code generation · bug · high priority · found 2026-12-19, by the random programs of #183

`both(var m["a"], count: var counts[m["a"].n])` crashed, or used the wrong index: the first argument was moved out of `m` for the call, and then the index of the second one read it there. An index in the same variable as the first argument was already taken into account, but not one in another variable.
Done 2026-12-19: an argument stays in its place if the place of another `var` argument reads its variable in an index. Case `build.var-through-ref`.

### #344 `popCount` of a negative `Int8`, `Int16` or `Int32` in a release build

code generation · bug · high priority · found 2026-12-19, while building step 5 of #183

In a routine of a release build `popCount(Int8(-1))` gave 64, not 8: the bits above those of the type were counted too. It came with the IR of release builds, so no release has it. The statements outside routines still went straight from the tree, where the case that tests it has them.
Done 2026-12-19: only the bits of the type count. Case `Sets.test_bits`, now also in a routine.

### #343 A crash in a release build in a loop over a parameter whose type has an `iter` and a `next`

code generation · bug · high priority · found 2026-12-19, while building step 5 of #183

A routine that is called with a `Both`, which has a `next` and also an `iter` that gives another iterator, and that loops over it once, crashed in a release build: the loop took the parameter for the iterator. It came with the IR of release builds, so no release has it.
Done 2026-12-19: the fields of a parameter are only used for a loop that calls its own `next`. Case `build.iterable`, now also in a routine.

### #342 Reading an element of an array in a C record released the record once too often

code generation · bug · high priority · found 2026-12-19, by the random programs of #183

`r.cells[i]`, of a C record `r`, took the record apart from all others that had it first, as a change does. If `r` was a parameter, and something else had the record too, such as an argument before it in the same call, the routine let go of a record that was the caller's: `P0014` in a debug build, and a crash in a release build.
Done 2026-12-19: reading an element copies nothing, unless computing the index could change the record: then the array is read first. Case `build.c-arrays`.

### #341 A `var` argument of type `Real` goes to C as a real

code generation · bug · high priority · found 2026-12-19, by the random programs of #183

`function modf(x: Real, var whole: Real): Real` crashed, on Linux and on Windows, as the address for `whole` went to C in an xmm register, as a real does. So no C function could give a real back through a pointer, unless it was declared with `Ptr[Real]`.
Done 2026-12-19: the address of a `var` argument is an integer for C, whatever it is of. Case `build.c-var-real`.

### #340 A crash when a `var` argument goes through a `ref` that another one holds

code generation · bug · high priority · found 2026-12-19, by the random programs of #183

`r(var b.node, d: var b.node.xs)`, with a `ref` in `b.node`, crashed in every kind of build, also for an element of a list or a map (`var m["a"]` and `var m["a"].xs`). The places are separate (SPEC §6.3): the first is the `ref`, the second is in the record it refers to. But the first was moved out for the call before the second was looked for, which went through the empty place.
Done 2026-12-19: a place isn't moved out, but copied, if another `var` place of the call goes through a `ref` in it (`readsThrough`), also when they come to it from two variables. Case `build.var-through-ref`.

### #336 A Gtk button with a picture from a file before its text

library · request · high priority · reported 2026-12-19, from did (its issue #197)

iD's selection list has rows that are a button with a geometry's picture (an SVG file), the
type and the name. `button` has only text, `iconButton` only a picture of the theme, and
`imageLink` is a link. Asked for: a button with a file's picture and a text, for several lists.
Done 2026-12-19: `ui.imageButton(path, size, text: "Line")`, named as `imageLink` is: a picture from a file is an image, one of the theme an icon. The picture shows whatever the desktop's setting for pictures in buttons is; `setText` changes the text and leaves it.

### #333 Gaps in the guide and the messages, found by the trials of #329

documentation · compiler · filed 2026-12-19

- An `else "x"` without its colon in a `case` expression gives `E0602`, "needs an 'else' arm", and
  only then `E0040` with the real cause. The first should stay away when an arm didn't parse.
  The guide shows no `else:` arm.
- The guide doesn't name `toLines()`, nor show how to add to an error what the caller knows,
  such as a line number: a `case` with `Err(e): return Err("line {i + 1}: {e}")`.
- `pst query symbols` without a path says nothing of std: where a program should look up what a
  unit offers isn't clear from the guide.
- A `ref` doesn't make a call faster (#328): the guide should say what it is for.
Done 2026-12-19: `E0602` stays away where a syntax error is in the `case` itself (SPEC §15.1), and the guide shows an `else:` arm. The guide names `toLines`, adds what the caller knows to an error with `Err(e): return Err("line {i + 1}: {e}")`, and says what a `ref` is for (#328). `pst query symbols Strings` takes a unit's name, of the current directory, std or lib, and gives what it exports; so does `pst_symbols` of the MCP server; the guide tells it.

### #329 A trait may ask for a maker: a function without `this` that gives the type

language · decided with the user, 2026-12-19, from #89

A trait can only ask for routines that start from a value, so a generic routine that has to
make a `T` must be given a function for it. But the type is known at `load[Order](path)`, and
its unit with it:

```pascal
type
    Readable = trait
        function read(text: String): Result[This, String]

function read(text: String): Result[Order, String]        { next to Order }

function load[T: Readable](path: Path): Result[T, String]
    let text := try readAll(path)
    return T.read(text)
```

A trait's function may leave `this` out if `This` is in its result. `T.read(text)` calls the
one whose result has `T` there, found in the unit of the type and in sight, as the other
routines of a bound are (§4.10). One for `List[T]` with `T: Readable` makes lists work. A maker
is written as a normal function; there is no word for it, such as `constructor`. Two makers of
one name in a unit that differ only in what they give may be declared now, but a plain call
is `E0510`: to work out whether the expected type, or `Order.read(text)`, tells them apart.

The user: how will an AI know when to use this? docs/writing-pasthon.md has to say when, not
only how, and std has to show it.
Done 2026-12-19: a routine of a trait may leave out `this` if `This` is in its result (`E0838` with neither), and `T.read(text)` calls the one of the type that is filled in (SPEC §4.10, §8.2). It is found by its name, parameters and result, in the unit of the type and in sight, with type parameters and `var` parameters of its own, for lists to any depth. `E0700` shows the function to write, `E0710` the trait to ask for. Two mistakes that were there before are repaired: a routine without `var` where the trait has it no longer meets the trait (it read an address as a number), and C functions do. docs/writing-pasthon.md says when to ask for a maker and when to take a function. How to call one outside a generic routine is #332, the codecs are #330, and the trial on a new AI session goes with #331.

Tried on two new AI sessions, 2026-12-19 (docs/language-changes.md, rule 4), with only the guide
and the compiler. Settings read as the type the caller asks for, open to types of other units:
a trait with a maker, also for lists, in three rounds with the compiler. A file read into a list where one
type has two formats: a function as parameter, in one round; it named the guide's question as
what settled it. What they ran into is in #332 and #333.

### #326 `try r` as a statement, where `r` is a variable

language · low · found under #324, 2026-12-19

SPEC §6.1 and docs/writing-pasthon.md say that a procedure that can fail returns the `Err` of a
`Result[Done, E]` that it has with `try r`. The parser refuses that where `r` is a name, as in
`let wrote := writeFile(file, text)` and later `try wrote`: `E0047`, "this expression is not a
statement". `_ := try wrote` works. Either the statement is allowed, or the two texts say
`_ := try r`.

Decided with the user, 2026-12-19: `try saved` is a statement, where `try` leaves nothing to
use (a `Result[Done, E]`). With something left, such as an `Integer`, it stays an error, which
says so.
Done 2026-12-19: `try` before any expression is a statement where it leaves nothing to use (SPEC §9.2): a name, a field, an element, `deref(r)`, parentheses. Where it leaves something, `E0502` says it as for a call, "result of 'try saved' is ignored", with `_ := ` as its fix. The fixes of `W0811` and `E0503` write `try r`, and keep `_ := try` only before an `if` or `case`, where a statement can't start with `try` (`E0053`).

### #327 A routine after the dot goes through a `ref`, as a field does

language · decided with the user, 2026-12-19

`r.n` finds the field through a `ref Counter`, but `r.up()` doesn't find a routine for a
`Counter`, so an author has to choose between `var this: Counter` and `this: ref Counter`, or
write both. The user: `var` and `ref` overlap. They say different things ("I may change yours",
"we both hold the same one") and both stay; what goes is the choice:

```pascal
procedure up(var this: Counter)
    inc(var this.n)

let r := new(Counter(n: 1))
r.up()                          { works on what r refers to }
```

After the dot, a `ref T` also finds the routines whose `this` is a `T`, with or without `var`.
A routine for `ref T` itself goes first. No `var` is written, as for `r.n := 5`, and `r` may be
a `let`. The rule for authors, in SPEC §2.5 and docs/writing-pasthon.md: `this: T` or
`var this: T`; `ref T` only where the routine keeps the reference. To work out: `Weak`, traits
and bounds that a `ref T` then satisfies or not, what `new` and `=` on a `ref` mean for it,
resource records (which exist only behind `ref`), and changing `r`'s value while a routine
works on it through another reference.
Done 2026-12-19: after the dot, a `ref T` also finds the routines of `this: T` and `var this: T` (SPEC §6.6), after those that take the `ref` itself; through one `ref`, as a field does, and not for a resource record or a `Weak`. `r.up()` is `deref(r).up()`, with the rules of §6.3 for it: the routine works on what it got and that is put back, but in place where nothing can tell the difference, so that it costs no more than a routine of `this: ref T`. `up(r)` (`E0300`) has `r.up()` as its fix. Found with it: an assignment released the old value before it stored the new one, so a destroy hook that changed the same place released it again (`P0014`).

### #325 `var` parameters in function types and lambdas

language · decided with the user, 2026-12-18, from #89

A routine can have a `var` parameter, but its type can't be written: `procedure(var Integer)`
is `E0040`. To be allowed:

```pascal
procedure updateAll(var xs: List[Integer], change: procedure(var Integer))
    for i := 0 to xs.length() - 1 do
        change(var xs[i])

updateAll(var xs, up)
updateAll(var xs, (var n) => inc(var n))
```

`var` stands before the type of a parameter in `procedure(...)` and `function(...)`; a call says
`var`, as everywhere; a lambda says it at its parameter. `procedure(var T)` and `procedure(T)`
are different types.
Done 2026-12-19: `var` before the type of a parameter in `procedure(...)` and `function(...)`, in a call of such a value and in a lambda, `(var a, b) => ...`, where it goes for one parameter (SPEC §4.11). `E0837`, with a fix, where a lambda's `var` isn't as the type has it. A callback for C has none (`E0901`, §10.3): it takes a `Ptr[T]`. Before this, a routine with a `var` parameter was taken for a `procedure(T)`, and the program crashed in the call.

### #324 A warning for an `iter()` that isn't needed

language · decided with the user, 2026-12-18, from #317

`people.iter().any(p => p.age > 70)` says no more than `people.any(p => p.age > 70)`. Where a
routine takes any `Iterable`, and the value before `.iter()` would do as well and mean the
same, a warning with a fix takes the `.iter()` out; so too in `for x in xs.iter() do`. None
where the iterator itself is needed: kept in a variable, or given to a routine that takes an
`Iterator`, such as `count()` without a test. It should work together with the fix of `W0809`,
which makes `xs.iter().any(...)` of `any(iter(xs), ...)`.
Done 2026-12-19: `W0814`, with a fix, for an `iter()` before a routine of which only an `Iterable` is asked, and in a `for`. Only where the same routine is chosen for the same types without it (SPEC §4.14 says where it isn't given). Also for `iter(x)` without the dot, where `W0809` leaves that. The loops of `System` keep their `iter()` until the seed is v0.15 (#322).

### #267 Compare the expression forms with other languages' functional operations

language · design · requested 2026-12-18, by the user, while deciding #256

Compare the expression forms of `for` and `if` (§9.3, §9.4) with the usual functional
operations of other languages: `filter`, `map`, `zip`, `take`, `flatMap`, and the like
(`takeWhile`, `drop`, `fold`, `any`, `all`, `groupBy`, `partition`, `enumerate`, ...), in
for instance Haskell, Scala, Kotlin, Rust, F#, C#'s LINQ and Java's streams. For each: how
it is written in Pasthon now, whether that reads well, what it costs (the forms build their
list at once and use no function values), and whether something is missing, in the
language or in std. Found under #256: stopping early on a condition (`takeWhile`) now takes
a loop. To be discussed with the user before anything is built.

Findings, 2026-12-18 (an agent; rough counts over std, lib, compiler, tools and the ports).
Good as they are: map, filter, flatMap, take, drop, any, all, find, sort by a key, join, and as
a loop fold, partition and scan. Rare or fine as a loop, so left alone: takeWhile, dropWhile,
chunks, windows, a sorted copy. The gaps, each to be decided by the user:
- `for i, name in names.indexed() do`, in place of `.iter().enumerate()` (about 298 loops).
- A routine over an `Iterator` also takes what `for` takes: `people.any(p => p.age > 70)`
  without `.iter()`. A change to the language; decide it first, as it changes how the others
  are written.
- `names.indexOf("fig")`, giving an `Option` (about 30 loops).
- `count` with a condition; now it goes through a list, at 22 ms against 8 ms for a loop over
  2 million records.
- The largest and the smallest, also by a key, giving an `Option`.
- `groupBy`, and leaving out repeats (not named `distinct`, #254).
The last two need #313 first.

2026-12-18, the user: the second gap is solved by a trait `Iterable`, #317.

Decided with the user, 2026-12-18: `indexed` in place of `enumerate` (#317), `indexOf` (#318)
and `count` with a test (#319) come. No `largest` and `smallest`: about 39 loops in 249,000
lines look for one, and most of them want the largest value (`width := max(width, ...)`), not
the item it belongs to.
Done 2026-12-18. What came of it: `Iterable` and `indexed` (#317), `indexOf` (#318), `count` with a test (#319), `toSet` (#320). The user left out `largest` and `smallest`, and `groupBy` (about 14 loops, by a rough count): a loop with `putIfAbsent` does it.

### #323 `toChars` goes, as a `String` has an `iter`

library · decided with the user, 2026-12-18, from #317

`s.toChars()` and `s.iter()` gave the same iterator. `iter` is what every type has, and
`toChars` sounded like a finished list, as `toList`.
Done 2026-12-18; docs/renames-v0.15.md has the row for tools/Rename.pst.

### #320 `toSet`: a set of anything that gives items

library · decided with the user, 2026-12-18, from #267

```pascal
let names := xs.toSet()              { each once }
```

A routine in `System` beside `toList`, over any `Iterable` (#317) whose items are `Hashable`.
There is none for leaving out repeats in a list: `xs.toSet().toList()` does it. About 74 loops
write `if not (x in out) then out.add(x)`, a set written by hand, which looks through the
whole list for each item; docs/writing-pasthon.md should show the set for it.

Done 2026-12-18: `toSet` is in `System` and always gives a `Set[T]`, also of a `BitSet`. It takes as
long as a loop that adds to a set; 20,000 numbers of which 5,003 differ take 0.8 ms, and 92 ms with
`if not (x in out) then out.add(x)`. It is used in the compiler, `ApplyFixes` and `tests/Run.pst`
where a loop only filled a set, and docs/writing-pasthon.md shows it for what has to be there
once. An own `toSet` for a list goes first. Case `build.to-set`.

### #319 `count` with a test

library · decided with the user, 2026-12-18, from #267

```pascal
let old := people.count(p => p.age > 70)
```

Beside `any`, `all` and `find`, over any `Iterable` (#317), without making a list. The `count`
without a test goes on taking an iterator only: a collection has `length()` for that.

Done 2026-12-18: `xs.count(f)` is in `System`, and used in the compiler where a loop did just that.
In a release build it takes about a tenth more time than the loop (3.2 ms for a million numbers,
against 2.9), and less than making a list of them (4.4). `xs.count()` on a collection still says
to write `xs.iter()`. An own `count` whose first parameter has a type of its own goes first. Case
`build.count-with-test`.

### #318 `indexOf`: at which place something is

library · decided with the user, 2026-12-18, from #267

```pascal
if names.indexOf("fig") is Some(i) then
```

For what has an order: `List`, `Array` and `Deque` (the first element that is equal, looked for
one by one), `SortedMap` (the place of a key) and `SortedSet`. It gives an `Option[Integer]`,
counted from 0. The sorted two find the piece and the key by halving, and add up the lengths
of the pieces before it. `Map` and `Set` don't get it, as a place means nothing there. The
doc comments say what it costs, as others here do, without advice. `X86.pst` in compiler/
and `Display` have routines of their own for it; did has 10.

Done 2026-12-18: `indexOf` is in `System` for `List` and `Array`, and in `Collections` for `Deque`,
`SortedMap` and `SortedSet`. `Sequence` doesn't ask for it: it would then need `Equatable`
elements. The last key of a million is found in a `SortedMap` in 0.1 ms, nearly all of it for the
lengths of the pieces before it, and in a `List` in 2.1 ms, as with a loop. The one of `X86.pst`
is gone, as are such loops in `Typecheck`, `Emit`, `Query`, `Sources`, `Sqlite` and
`UnicodeTables`; `Display` keeps its tasks in a map by their ids, and needs none. An own
`indexOf` for a type, such as `List[String]`, goes before that of `System`; one for any `List[T]`
is `E0510` beside it. Case `build.index-of`.

### #317 `Iterable`: what `for` can go over, and `any`, `sum` and the others take

library · language · decided with the user, 2026-12-18, from #267

`System` gets a trait for what has an iterator, as Java's `Iterable` and Free Pascal's
`IEnumerable`:

```pascal
type
    Iterable[J] = trait
        function iter(this): J

export function any[T, J: Iterator[T], C: Iterable[J]](this: C, predicate: function(T): Boolean): Boolean
```

- `any`, `all`, `find`, `count`, `sum`, `collect`, `take`, `skip`, `zip` and `enumerate` take an
  `Iterable`, so `people.any(p => p.age > 70)` and `numbers.sum()` need no `.iter()`.
- An iterator is an `Iterable` too: its `iter` gives itself. So `xs.skip(1).any(...)` goes on
  working, and `xs.take(3)` still gives an iterator.
- `for x in e do` goes over any `Iterable`: one rule in place of "an iterator" and "a type
  with a routine `iter`". An enum type (`for c in Color do`) stays apart, as it is no value,
  and so does `try for`. Loops over std's collections stay as fast as they are.
- `String` gets an `iter`, which gives its `Char`s.

(Rejected: the compiler putting in `iter()` by itself where an `Iterator` is expected.) To be
measured before and after: the speed of these routines and of `for`, and compile time.

Decided with the user, 2026-12-18: `enumerate` is renamed to `indexed`, as what it gives is an
`Indexed[T]` and it changes nothing: `for i, name in names.indexed() do`.

Done 2026-12-18: `Iterable` is in `System` (it was in `Collections`), with an `iter` for every
iterator, which gives itself. `for` goes by it, also over a `C: Iterable[J]` in generic code, and
`E0350` and `E0700` say what makes a type one. `any`, `all`, `find`, `sum`, `collect`, `take`,
`skip`, `zip` and `indexed` take one; `count` takes an iterator (#319). Of two generic routines that
fit, the one whose first parameter names a type goes before one that takes any (SPEC §6.7), so a
type's own `any` goes before that of `System`. In a release build the `iter` of an iterator costs
nothing, and all routines are as fast as before with `.iter()`. `String` had an `iter` already, of
the same type as `toChars`. Cases `build.iterable` and `check.iterable`.

### #321 A list is broken where the first lambda shares its block with the empty list

compiler · filed 2026-12-18, by the agent of #317

Adding to an empty list crashes in a debug build when the type of the first list literal of the
program has the first descriptor in the data, and a lambda that captures nothing is the first
function value. The block of the empty list and that of the lambda are then the same bytes
before their addresses are filled in, so the two share one block, and the length of the empty
list is the distance to the code of the lambda. v0.14 has it too.

Done 2026-12-18: the block of an empty list, or of a record without fields, differs from that of
any function value before the addresses are filled in. Case `build.empty-list-and-lambda`.

### #316 `if` and `case` with procedure calls in a lambda for a plain procedure

language · decided with the user, 2026-12-18, from #314

Where a lambda is expected to be a plain `procedure(...)`, its body may be an `if` or a `case`
whose branches are calls of procedures, as #314 allows it where the procedure can fail:

```pascal
visit(xs, x => if x > 0 then writeln(x) else writeln(-x))     { E0306 now }
```

The `else` is required (a `case` covers everything): an `if` without one in an expression
gives an `Option` (§9.3), and shouldn't mean something else here.

Done 2026-12-18: the body of a lambda for a plain procedure, and each branch of an `if` or `case`
that is the body, is a call that gives nothing, nested too; SPEC §4.11 has one rule for it and
#314. An error that comes from an `if` without `else` there says to write the `else`. `pst fmt`
puts a long `if` that is a lambda's body, or the value of an arm of a `case` expression, in
parentheses and breaks it at its clauses. Cases `build.branching-lambdas`,
`check.branching-lambdas` and `fmt.branching-lambdas`.

### #299 Investigate: `Option` and `Result` without rules of their own

language · design · requested 2026-12-18, by the user, while deciding #298

`Option[T] = Some[T] | None` and `Result[T, E] = Ok[T] | Err[E]` are unions declared in
`System`, but the language knows them by name in several places: `try` and its forms
(§9.2), `try for` and a `for` expression that gives a `Result` (§4.14, §9.4), an `if`
without `else` as an `Option` (§9.3), and whatever else the compiler tests for them. To
find out: every such place, in SPEC and the compiler; which of them a general rule for
unions could replace, as #298 did for the type of several values; what a program's own
union would gain (a `try` on it, say); how a union in `System` would say what it takes
part in, as directives are declared in std and matched by symbol; and which places should
stay as they are, and why. The findings go to the user before anything is built.

Findings, 2026-12-18 (an agent). The names are matched by symbol, but for W0802 (#312). What
needs them: `try` (which variant goes on, and how an error converts), an `if` without `else`,
`try for` and a `for` expression that gives a `Result`, `next`. Only `try` could get a general
rule; the others make a value, so they need one named type. A program's own union would gain
`try` and nothing else, and no arms were found that pass a failure variant on unchanged (the
search saw one-line arms only). Designs: (A) the names stay, and SPEC says that `Option` and
`Result` are the two unions that the language itself makes; (B) a directive in `System` on
the variant that goes on, so that `try` works on any union with one such variant, against
§5.3's rule that a directive never shows in a type; (C) a trait that says "go on" or "leave",
which needs a result type that traits can't say. The agent recommends A. To be decided by the
user.
Done 2026-12-18, as the user decided: design A. `try` stays for `Option` and `Result`, and SPEC §4.8 says that they are the two unions the language itself makes and takes apart. W0802 matches them by symbol now (#312).

### #314 A lambda whose body can't fail, where a procedure that can fail is expected

language · decided with the user, 2026-12-18, from #184

Where a lambda is expected to be a `procedure(...): Err[E]`, its body may also be a call of a
procedure that can't fail; when that is done, it counts as success:

```pascal
each(xs, x => save(x))          { save can fail }
each(xs, x => writeln(x))       { E0306 now; to be allowed }
```

"Can fail" means that it may, and a named procedure with `Err[E]` may do only a `writeln` too.
It holds for lambdas only: the name of a procedure that can't fail, `each(xs, show)`, has
another type and stays an error.

Done 2026-12-18: in the body of such a lambda, and in each branch of an `if` or `case` expression
that is the body, also if none of them can fail. The error type has to come from somewhere:
where only a call that can't fail is there to tell `E`, it is `E0302`. Cases
`build.succeeding-lambdas` and `check.succeeding-lambdas`.

### #313 A lambda's result isn't inferred in a generic routine over an iterator

compiler · filed 2026-12-18, by the agent of #267

`function groupBy[T, K: Hashable, I: Iterator[T]](var this: I, key: function(T): K): Map[K, List[T]]`
called as `words.iter().groupBy(w => w.byteLength())` is `E0302`, "can't infer 'K'": the lambda
is looked at before `T` is known from the bound `I: Iterator[T]`. With a `List[T]` as `this` it
works. Every routine over an iterator that takes a function with a free result has this.

Done 2026-12-18: a call takes from each argument also what the bounds of its type parameter tell,
in as many steps as the bounds depend on each other, before the next argument is looked at. A
lambda waits for the arguments that tell its parameters. Any trait counts, so
`FallibleIterator` and a program's own too, for records with bounds as well. The search for a
trait's routine does the same: an iterator whose `next` has `T` only in its bounds gave `T`
itself as its items. Cases `build.bound-inference` and `check.bound-inference`.

### #312 W0802 advises an `if` that doesn't compile, for a program's own union with `None`

compiler · filed 2026-12-18, by the agent of #299

With `Perhaps[T] = Some[T] | None`, a `case` on it with the arm `None: None` gets W0802, whose
`if p is Some(n) then ...` without `else` gives an `Option`, so it is `E0300`. `Typecheck.pst`
tests the names of the arms, not that the type is `System`'s `Option`.

Done 2026-12-18: W0802 for a `case` expression only where the `if` is the same `Option`, with
`System`'s `Some` and `None` by symbol. It also stays silent now where the value is itself an
`Option` (the `if` is `E0810`) and after `try`. The other place that went by name, whether W0801 may
drop a variable's first value, takes any record without fields. Case `check.case-pass`.

### #175 Resource records as values

language · design · low priority · reported 2026-12-15, split from #174

A design to review, and maybe to drop. A resource record (§11.1) exists only behind `ref`.
It could instead be a value, refcounted as a `String` is: a copy shares it, and `destroy`
runs once, when the last copy goes. As copies share one resource and can't be copied before
they're changed (§4.6), its fields would be fixed after it is made; "only behind `ref`",
E1103 and "the constructor only as `new`'s argument" would go.

Against it:
- #174 doesn't need it: a constant holds a `ref R` of an unchangeable `R`.
- Most resource records change after they're made (Curl's `Transfers` holds its requests,
  Gtk's widgets their tints, `Deflater` and `Connection` their state). They would stay
  `ref R`, so there would be two forms, not one.
- `destroy(var r: R)` takes the record as `var`, which fixed fields forbid: it would need
  an exception or another signature.
- Moving over touches 10 units with 18 `destroy`s, did and tweedehands-zoeker, and must
  land in steps under the seed rule (new form first, old one removed after a release).
- `ref R` stays needed for identity and `Weak[R]`.

2026-12-17, the consistency study: a record's kind is said four ways (`wrapper`, `const
record`, inside `external`, and a `destroy` elsewhere in the unit), and the most restrictive,
a resource record, shows nothing in its declaration (`File = record`), while `const record`
already requires one (E1104). Whatever this issue decides, the kind belongs in the
declaration, and `destroy` follows from it.

Decided with the user, 2026-12-18: the kind is said in the declaration, and the design above
(a resource record as a value) is dropped.

```pascal
type
    File = resource record
        handle: Integer
```

A `resource record` must have a `destroy` in its unit, and any other record may not have one:
both are errors. The rest stays as it is: it exists only behind `ref`, and `destroy` runs when
the last `ref` goes. As the seed has to build the compiler, a `destroy` for a record that
isn't marked gets a warning with a fix first, and is an error in the release after.

Done 2026-12-18: `File = resource record` (SPEC §11.1). One without a `destroy` in its unit is `E1107`, a distinct type with one `E1108`, and a `destroy` for a record that isn't marked `W0813`, with a fix that marks it; that becomes an error with #315. A `const record` is one without the word. std, lib and tests are marked, except `File` in `Files`, which v0.14 has to build (cases build.resource-records, check.resource-records).

The user, 2026-12-18: `const record` stays as it is written, and doesn't become
`const resource record`.

### #254 Rethink: wrappers and records with one field

language · design · reported 2026-12-17, by the user, while deciding #234

#234 keeps `wrapper` and makes positional construction a wrapper's alone: a record with
one field, and an enum member with one field (#217), name their value. The user wants the
whole of it thought through again: what a wrapper is for (`Some`, `Ok`, `Err`, a name for
one value), whether a record with one field should differ from it at all, whether the
binding rule of §4.4 (a pattern unwraps a wrapper, never a record, so adding a field
changes no binding) is the right way to keep that safe, and what other languages do
(Haskell's `newtype`, Rust's tuple structs, Kotlin's value classes, Scala's case classes).
71 wrappers exist (the minimalism study's count).

Decided with the user, 2026-12-18: a wrapper is close to an alias, but a type of its own, and
is written so. `wrapper` and its field go:

```pascal
type
    Distance = Real              { an alias: the same type }
    Meters = distinct Real       { a type of its own, that holds a Real }
    Some[T] = distinct T
```

It is made and matched as a wrapper is now: `Meters(3.0)`, and a `case` arm or an `is` gives
the value. Elsewhere the value is `m.value`, always under that name and never private; a type
that hides what it holds is a `record` with a private field. A `Real` isn't a `Meters`, nor
the other way round, and `Meters + Meters` stays an error, as now. A record with one field
stays a record, made with the name of its field: adding a second field then changes no
binding. (Rejected: `type Real`, which says little and in Free Pascal still mixes with the
old type; `newtype`, as a record is a new type too; `opaque`, as the value isn't hidden;
`new`, which makes a `ref`; `wrapper Real`.)

As the seed has to build the compiler, `wrapper` gets a warning with a fix first, and is
removed in the release after.

Done 2026-12-18: `Meters = distinct Real` (SPEC §4.4), also generic, as a variant and holding itself through a list, a map or a `ref`. It is a word only after the `=` of a type, so it isn't reserved. `wrapper` is `W0812`, whose fix rewrites the declaration and its uses in the file; in other files the fix of `E0320` writes `.value`. What an `Err` holds is `value` now, not `error`. std, lib, tools and tests have the new form, except what v0.14 has to build: that, and the end of `wrapper`, is #315 (cases build.distinct, check.distinct-errors, check.wrappers, lsp.distinct).

### #243 `if` without `else` as an `Option`

language · design · reported 2026-12-17, from the minimalism study (an agent's review of the language, with counts over 239k lines: the ports, std, lib, compiler); and the consistency study

§9.3's `if` expression without `else` gives an `Option` (about 22 uses), while in a `for`
expression the same form is an error (E0801), and it is a second implicit wrap beside the
union injection §4.7 calls "the only implicit conversion". It brings E0810. Removing it:
those 22 write `else None`.

The user, 2026-12-17: the `if` without `else` giving an `Option` stays; what is to be
looked at again is the form inside a `for` expression (#256).
Closed 2026-12-18 by the user: an `if` without `else` keeps giving an `Option`; the form inside a `for` expression was settled in #256.

### #246 Unwrap or leave: an early exit that binds

language · design · reported 2026-12-17, from the minimalism study (an agent's review of the language, with counts over 239k lines: the ports, std, lib, compiler)

`is` binds only inside its `then`, so "take the value or leave" is a test and then a
panicking `.get()`: `if isNone(x) then return/continue/break` followed by `x.get()` 145 times
(39 in the compiler); 1,104 `.get()` outside tests; 370 two-arm `case`s over Some/None or
Ok/Err. The `.get()` is a second proof the compiler doesn't check. To design with #221, as
one answer to where `is` may bind.

2026-12-17, the user: delayed. (The form put to the user: `let Some(x) := o else return`,
the `else` part bound to leave, as Swift's `guard let` and Rust's `let … else`.)
Done 2026-12-18, closed by the user: `let user := if find(id) is Some(u) then u else return` binds or leaves, with `continue` in a loop too (§9.3). A shorter form, `let Some(u) := o else return`, is not added: it would be a second way to say the same.

### #184 Reconsider: a function giving `Result[Done, E]` as a procedure that can fail

language · design · reported 2026-12-15, from the user, while deciding #177

With #177, a routine that can fail but gives nothing on success is a `function` giving
`Result[Done, E]`, and its body ends with `return Ok(Done)` (decided: written, not
implied). But such a routine does what a `procedure` does, and only its failure is a
value: it feels like it should have been a procedure of some kind, not a function whose
result carries nothing.

To reconsider: whether Pasthon gets a form for a procedure that can fail, what its
signature says (its error type), how a call to it reads (with `try`, and where its error
is handled instead), and how it relates to `Result[Done, E]` values that are stored or
passed on. Pascal has no precedent: its procedures fail by raising exceptions, which
Pasthon doesn't have (SPEC §1, item 2).

2026-12-17, counts from the studies: 124 `return Ok(Done)`, 119 `Result[Done, E]`
signatures, 945 bare `try f()` statements; and 71 exported std/lib routines still give
`Result[Integer, String]`, often a meaningless 0 (`Files.close`, `removeFile`, `makeDir`,
Reflect's `readNull`, `beginRecord`, `skip`, `Net.close`), against 33 giving `Done`.
Deciding this first spares those 71 two moves.

Decided with the user, 2026-12-18: a procedure that can fail says so after a colon:

```pascal
procedure save(this: Doc): Err[String]
    if this.locked then
        return Err("locked")
    try this.file.write(this.text)
```

Reaching the end, or a bare `return`, is success; `return Err(x)` is failure, and `try` in it
returns the `Err`. A call gives a `Result[Done, String]`, so callers are as they were:
`try doc.save()`, `if doc.save() is Err(e) then`, and a call whose result is ignored is
E0502. `Err[...]` is the only type a procedure may have there. (Rejected: a word of its own,
`fails String`; `or Err[String]`; the whole `Result[Done, String]`.)

Decided with the user, 2026-12-18: the old way goes. A function that writes `Result[Done, E]`
as its own result gets a warning with a fix that makes it a procedure (the `return Ok(Done)`
at the end goes, any other becomes `return`), and an error in the release after. A generic
function whose `T` becomes `Done` stays right. Traits' signatures and function types have the
form too: `procedure(String): Err[String]`. The routines of std and lib that give a
`Result[Integer, String]` whose number means nothing (`close`, `removeFile`, ...) become such
procedures; where the number means something they stay functions.
Done 2026-12-18: `procedure save(...): Err[String]` (SPEC §6.1), also in traits and as a function type, is one type with the function that gives a `Result[Done, E]`. Another type there is `E0509`, a `return` of anything but an `Err` in it `E0503`, and the function form `W0811`, with a fix. In std and lib 46 exported routines whose `Integer` meant nothing changed (docs/renames-v0.15.md lists them), and the reading ones, `copy`, `run`, `parseInteger` and `Sqlite.execute` stay functions. What v0.14 has to build waits for #311 (cases build.failing-procedures, check.failing-procedures, check.done-functions, lsp.failing-procedures).

### #305 A private field of another unit hides a routine after the dot

language · question for the user · filed 2026-12-18, by the agent of #286

`m.keys()` on a `Map` is an error: `Map` has a private field `keys`, and the checker takes a
field before a routine, also a field that the calling unit can't see. So `keys(m)` and
`values(m)` are the two routines of `System` that should take `this` by the rule of #286 and
don't; `SortedMap`'s and `Toml`'s do. To decide:

1. After a dot a field that isn't visible doesn't count, so that the routine is found
   (recommended: a private name then never shows outside its unit, in any library), or
2. the fields of `Map` get other names. `Emit` reads them by name, so this needs a release in
   between.

Then `keys` and `values` take `this`, and docs/renames-v0.15.md and SPEC §4.6 lose the
exception.

Decided with the user, 2026-12-18, a better rule than either: the parentheses tell. `b.size`
is the field, always. `b.size()` is the routine, unless the field `size` holds a function
(`b.onClick(3)`): a field that can't be called doesn't count, private or not. A field that
holds a function and a routine of the same name that takes the record as `this`, in one
unit, is an error at the routine. From another unit a private field never counts; where no
routine fits, the message still says that the field is private. Then `keys` and `values` of
`Map` take `this`, and `Xml`'s `elements(local, uri)`, renamed in #286 only for the field
`children`, is `children` again.
Done 2026-12-18: `b.size` is the field and `b.size()` the routine, unless the field holds a function and can be seen (SPEC §6.6). The error for such a field beside a routine of its unit is `E0836`. `Map`'s `keys` and `values` take `this`, and `Xml` has `children(local, uri)` again, beside `elements()`. W0809 now also holds for a value with a field of the routine's name that can't be called; the compiler's own such calls wait for #310 (case build.field-and-routine).

### #306 A name is asked for an argument that has the type of `this`

language · question for the user · filed 2026-12-18, by the agent of #286

`E0530` asks for the name of an argument with the same type as an earlier parameter, so that
two can't be swapped. It counts `this` too: `s.find(part: "x")`, `s.startsWith(prefix: "he")`,
`parts.join(separator: ", ")`, `p.copyFile(newPath: q)`. What stands before the dot can hardly
be swapped with what is in the parentheses, and these calls are many. Should `this` not count,
so that `s.find("x")` is right? The names could stay where they are written.

Decided with the user, 2026-12-18: `this` doesn't count. An argument needs its name only if
another parameter in the parentheses before it has the same type: `s.find("x")` and
`name.startsWith("Dr.")` are right, and `s.replace("o", replacement: "0")` keeps the second
name.
Done 2026-12-18: the parameter `this`, also `var this`, doesn't count for `E0530`, in a call with the dot or without, also of a routine of a trait (SPEC §6.4). No fix takes out a name that isn't needed. Std, lib, the tools, tests and docs lost these names, but for a few that help the reader (`percentEncode(keep: "/")`, `toHex(digits: 4)`); the compiler's calls follow with #310.

### #307 Constants that are defined by each other overflow the compiler's stack in a directive

compiler · filed 2026-12-18, by the agent of #205

`runPath([A])` before a program with `A = B` and `B = A` in its `const` section ends
`pst check` with `panic P0013: stack overflow`, as `fixedValue` in `Typecheck.pst` follows
the names of constants without end. So does any directive with such an argument. Without the
directive the constants are `E0312`, which is all that should be said here too.
Done 2026-12-18: each constant is looked at once where a directive's argument or default needs its value, and `E0312` is all that is said (case check.const-circle). The same overflow was there for a constant that gives the C name in `symbol(A)`, and for a value of an enum's field; both are covered too.

### #205 C libraries Windows doesn't have: downloaded, with pinned hashes

tooling · design · reported 2026-12-16, by the user

How a unit stays one API when the C libraries differ per system, decided with the user
after looking at Go (rewritten in the language), Java, .NET, Free Pascal's LCL, Kotlin's
`expect`/`actual` and Flutter (one API, each OS's own facility behind it), Rust's
vendored `-sys` crates, Zig and .NET's per-platform native assets (the library bundled
per target), and .NET's `SupportedOSPlatform` (availability declared):

- Small libraries, or tables: written in Pasthon (`Zlib`, #206; `TextWidth`).
- A service each OS has its own way: platform files on the OS's own API (`Secret` on
  Credential Manager, `Intl` on Windows' `icu.dll`, `Sqlite` on `winsqlite3.dll`).
- Large C libraries Windows doesn't have (curl, PCRE2, libxml2, libarchive, Cairo):
  the DLL, downloaded by pst on first use from a fixed address and checked against a
  hash pinned in the library's unit (as Go's modules are), and put beside the `.exe`
  by `pst build`; later linked in from an archive the same way (#200).
- Only on one system (`Geoclue`): declared so (#208), not faked.

To design: where a unit names its DLLs and hashes (a directive next to `external`?),
the cache (as for `uses ... from` git sources), and what `pst build` does offline.

Decided with the user, 2026-12-18: no library is downloaded. Only curl's project publishes a
current Windows build; PCRE2, libarchive and libxml2 give source only, and the known build
of Cairo is one person's, of 2020. So `Curl`, `Pcre2`, `LibArchive`, `LibXml2` and `Cairo` are
for Linux only. Their doc comments say so, and a Windows program that uses one gets W0805
and E0993. A directive `download` (an address, a SHA-256 and the files for a target) was
built in d68a8ec2 and taken out again, as nothing would have used it: the commit has it, with
a reader for zip and tar.gz, if that changes.
Done 2026-12-18: the five units are for Linux only and say so.

### #294 SPEC.md is hard to read

docs · high priority · reported 2026-12-18, by the user, on reading §9.2 (`try`)

A section gives the main rule, rare cases and error codes in one run of long bullets:
§9.2 has the `try` of an `Option` after the fine print of `try` before `if` and `case`.

Decided with the user, 2026-12-18: the whole SPEC is written anew in one style. Each
section says first what the thing does, in a sentence or two, then shows an example, then
a table where there are several cases, and has the fine print (parentheses, error codes,
rare cases) last, under "Details". No rule is lost. It goes chapter by chapter after v0.13,
starting with chapter 9. In §9.2, `try` before an `if` or `case` statement is `E0053`, not
`E0047`.

2026-12-18: all chapters are done but 16. Chapters 4, 6, 8 and 14 came with #286.
Done 2026-12-18: chapter 16 says how to read the grammar, which was compared with the parser on 852 programs of `tests/`, and its tables have a line of plain words and the section for each code. The whole text was then read from start to end, and contradictions and wrong references put right.

### #286 After the next release: `System`'s `value` and `getOr` take `this`

language · library · filed 2026-12-18, from #234

A routine whose first parameter is `this: T` is called with the dot (W0809, SPEC §6.6). v0.12,
which builds the compiler, doesn't parse `this: T` in an ordinary routine, so `System`,
`Strings`, `Paths`, `Files`, `Time` and the other units the compiler uses can't declare any
yet, also not `value` and `getOr`, the clearest ones (930 of their 981 calls have the dot).
Once a release knows it: declare those two with `this`, and the others of these units that
the user picks from the proposal made with #234; apply the fixes of W0809. With that, every
routine of `System` without `this` is called plainly, and the warning covers dot calls such as
`xs.length()` in the ports too. A release later both directions become errors, and the
exception for units without any `this` goes.

The proposal, with dot/plain calls in the repository and then in the ports (to be
discussed with the user):
- Clear: `value` of `Option` (355/9, 707/0) and of `Result` (476/0, 746/0); `getOr` of
  `Option` (69/37, 21/126) and of `Result` (30/5, 18/67).
- They fit the rule, but are written plainly today: `Args`' readers of a `Parsed`; `Paths`'
  `name`, `parent`, `stem`, `extension`, `names`, `root`, `isAbsolute`, `normalize`,
  `withName`, `withExtension`, `resolve` (0/162, 0/162), `relativeTo`; `Time`'s parts,
  conversions and `plusX`; `Json.field` (0/21, 0/402), `items`, `isNull`; `Toml`'s and
  `Xml`'s readers; `Url`'s `resolve`, `queryValue`, `queryParameters`, `isAbsolute`,
  `withQuery`; `Pcre2`'s `groupText`, `group`; `Curl`'s `text` and `header` of a response;
  `Numbers`' `isZero`, `isOdd`, `sign`, `bitLength`, `toInteger`; `Hashes`' `digest`,
  `value`; `Gexiv2`'s readers of a `Photo`.
- Better plain: `Map`'s `get` (17/130, 0/182), `length`, `toString`, `abs`, `floor`,
  `collect`, and everything that acts on a handle (`Gtk`, `Cairo`, `Files`, `Net`, `Sqlite`).
- Open: whether routines on a `ref` ever take `this`, and whether calls through a trait's
  `this` follow the dot rule.

Decided with the user, 2026-12-18, instead of the proposal above: a routine is called with
the dot always, except where there is no clear single object (`max(a, b)`, a maker such as
`deque()`, `writeln(s)`), and mathematics is written as mathematics writes it (`sqrt(x)`,
`abs(x)`). So `xs.length()`, `s.trim()`, `s.toBytes()`, and also what acts on a handle:
`f.close()`, `db.execute(sql)`. It holds for a `ref` and for a trait's `this` too. A
routine that changes its object takes the dot as well, without a mark (`!` was considered
and is the kind of operator noise the language avoids): it is declared with `var this: T`
and called `xs.add(3)`, `let x := q.pop()`. A `let` before the dot stays an error (E0341),
a `var` argument other than the object still shows `var` (SPEC §6.3), and a result still
can't be ignored (E0502). A routine that changes `this` and one that gives a changed copy
may not share a name for one type, as the call wouldn't show which it is: an error at the
declaration; a copy then has another name, such as `sorted`, and §2.5 follows.

v0.13 takes `this: T` but not `var this: T` (E0052): that goes into v0.14, and the std units
that the compiler uses declare it once v0.14 is the seed.

The language part is done, 2026-12-18 (SPEC §6.3, §6.6): `var this: T` is called `xs.add(3)`,
with the rules of a `var` argument for what is before the dot (E0341 has a fix for a `let`);
W0809 both ways, also for calls through a trait's `this`; E0835 for a change in place and a
changed copy of one name. Left, for the library-wide change:
- The routines of std and lib get `this` by the rule above. The units that the compiler uses
  can have `this: T` now (v0.13 reads it) but `var this: T`, and the dot calls of those, only
  with v0.14 as the seed. The other units of std, and lib, can have both now.
- `putIfAbsent` in `System` (#289) has a plain `var m` only because the seed can't read `var this`:
  it is to be called `people.putIfAbsent(city, [])`. SPEC §4.5 and docs/writing-pasthon.md show it.
- A unit's first routine of `this` makes W0809 ask for the plain form of its other routines
  (`adoptedThis`), and for the dot at the calls through its traits, so a unit is best changed as
  a whole. `Iterator`'s `next` and `Printable`'s `toString` follow when `System` has one.
- Pairs of one name that E0835 will refuse then: a copy becomes `sorted` and the like.
- W0809's fixes rewrite the calls in the repository and the ports. W0806 knows `xs.add(x)`.
- Then SPEC's and docs/writing-pasthon.md's examples, and later both directions of W0809 as
  errors, and `adoptedThis` goes.
Done 2026-12-18: std, lib, the compiler, the tools and the tests follow the rule (SPEC §2.5, §6.6), and `W0809` goes for every routine, also a program's own. No pair needed another name; `Xml`'s `children` with a name is `elements`, as an `Element` has a field `children`. docs/renames-v0.15.md says how a program moves. Left for later: the error (#304), `keys` and `values` of `Map` (#305), and the names that E0530 asks for after `this` (#306).

### #297 After the next release: the dot after a unit's name goes

language · request · reported 2026-12-18, by me, from #295

`Net.Address` works next to `Net::Address`, with warning `W0810`, as the seed v0.13 can't
read `::`. When the seed is v0.14, without waiting for the ports:

- `tools/ApplyFixes.pst` moves compiler/ and the standard units it uses, where `Clock` and
  `Files` have such a dot. The case check.repo stops leaving their warnings out.
- The dot after a unit's name becomes an error with the same fix, and SPEC §3.5 loses it.
  In `Resolve` `lookup` needs no `member`, `Unit` no `quiet`, and a unit's name that stands
  alone is never the unit.
- What reads both stops doing so: `PlatformFiles` (`agree`, `typeOfForm`), `pst query`'s
  names, tools/Reflect's tags.
- tools/Rename.pst and tools/ApplyFixes.pst avoid naming anything by its unit, so that
  v0.13's compiler runs them. That can go when no program moves to v0.13 any more.
Done 2026-12-18: compiler/ and std write `::`, and the dot after a unit's name is the error `E0127` with the fix of the former `W0810` (SPEC §3.5). A unit's name is only looked up before `::`. tools/Rename.pst and tools/ApplyFixes.pst still name nothing by its unit, as their comments say, so that an older compiler runs them.

### #296 Reading JSON with defaults: every port writes the same helper

library · design · reported 2026-12-18, by me, from the ports' moves to v0.13

Since #236, `Json.field(j, key)` gives an `Option`. Moving to v0.13, beeldvangst wrote
`part(j, key)` and batchpad `member(j, key)`, both of them the member or `JsonNull`, for 50
and 67 places; batchpad has `integerOf`, `textOf` and `booleanOf` beside it. did has 379
such places. To discuss with the user: whether `Json` should have this itself, and in what
form, or whether such programs are better off with `JsonCodec` and records.

Decided with the user, 2026-12-18: `Json` gets `string()`, `integer()`, `real()` and
`boolean()`, each an `Option`, `None` if the value is of another kind; those four, `field`
and `items` are there for an `Option[JsonValue]` too, so that they chain and a missing step
gives `None`: `j.field("user").field("name").string().getOr("nobody")`. `Toml` gets the
same. The doc comments say that a missing value and one of another kind can't be told
apart this way, and point to `JsonCodec` for where that matters.
Done 2026-12-18: `Json` and `Toml` have `string`, `integer`, `real` and `boolean`, and those, `field`
and `items` also on an `Option`. Their readers take `this` (`isNull`, and `Toml`'s `lookup`,
`members` and `keys` too), so W0809 asks for the dot, with a fix; the calls in the repository have
it. `Toml`'s `real` gives `None` for an integer, a kind of its own there; `Json`'s reads any
number. Writing (`toString`, `toInlineString`, `quote`) is left to #286.

### #289 Reading and writing one entry of a `Map` searches twice

performance · design · reported 2026-12-18, by the agent that did #168

`m[k] := getOr(m, k, 0) + 1` finds the entry twice (about 27 ns, against 6.5 for Nim's
`withValue`); `inc(var m[k])` searches once, but panics on a key that isn't there. Either
the compiler sees the pair of one key and keeps the place, or std gets a routine that
updates an entry or adds it with a first value. A new routine is to be discussed with the
user.

Decided with the user, 2026-12-18, two parts. (A) The compiler searches once for a
statement that reads and writes one entry, `m[k] := m.getOr(k, 0) + 1` and the like
(`m[k] := m[k] + n`), where the key is the same and nothing between can change the map; the
source stays as it is. (B) `System` gets `putIfAbsent`, which adds an entry only if the key
isn't there, for grouping: `people.putIfAbsent(city, [])`, then `people[city].add(name)`.
Not Java's `computeIfAbsent`, whose result would be a copy here, and no map with a default
that reading adds. `putIfAbsent` is declared with `var this` (#286).
Done 2026-12-18. (A) `updated` and `updateEntry` in Emit: `m[k] := v` with `m[k]` or
`m.getOr(k, d)` in `v` searches once, if `m` and `k` are variables or fields, or `k` is computed
from those without a call, and nothing else in `v` can see or change the map. A count of an entry
that is there went from 22 to 13 ns, of a `String` key among 1024 from 40 to 27
(docs/compiler-notes.md). (B) `putIfAbsent(var m, k, x)` in System, with a plain `var m` until the
seed reads `var this` (#286).

### #298 A lambda that gives `Some(x)` to a generic parameter is no `Option`

language · design · reported 2026-12-18, by the agent that did #279

In `apply(4, n => Some(try half(n)))`, with `function apply[T, R](x: T, f: function(T): R):
R`, `R` becomes `Some[Integer]`, the variant, not `Option[Integer]`, so the `try` is E0508,
and the caller gets a value that is no `Option`. To be decided with the user: whether a
type parameter found from `Some(x)`, `Ok(x)` or `Err(e)` becomes the union, and for which
unions.

Decided with the user, 2026-12-18: a general rule, for every union and not only `Option`
and `Result`. Where several values must have one type (the items of a list or map literal,
the branches of an `if` or `case` expression, the ways out of a lambda, a `try` in it
among them), and they are different variants of one union, that type is the union:
`[Circle(r: 2), Square(side: 3)]` is a `List[Shape]`. An error that asks for the type where
they are variants of more than one visible union, or where a type argument stays unknown
(`[None, None]`). One value alone keeps its own type, also for a `var`
(`var best := Some(3)` is a `Some[Integer]`); assigning another variant to it stays E0300,
with a fix that writes the union as the variable's type. SPEC §4.7 says it.
Done 2026-12-18: `sharedType` in Typecheck finds the union that the types of several values are
variants of, for the items of list and map literals, the branches of `if` and `case` expressions
(also after a `try` before them), the values of a `for` expression and the ways out of a lambda;
E0316 asks for the type if there are more such unions or a type argument isn't known. A value
that already is of the union makes it the type too. E0300 for another variant in a variable
declared without a type has the fix. `pst check` of the compiler takes as long as before (1.32 s).
Also: a lambda that gives `Some(x)` fits a `function(T): Option[R]`.

### #220 A name from outside that is a keyword

library · request · reported 2026-12-17, by the user, while writing `protoc-gen-pasthon` (#142)

A generator that turns another system's names into Pasthon's meets names that are
keywords: a protobuf field or oneof called `type` (widgetlink's protocol has
`oneof type`, and `descriptor.proto` has `FieldDescriptorProto.type`), and others called `unit`,
`record`, `test`, `to` or `in`. Pasthon has no way to write a keyword as a name (Kotlin's
backquotes, Rust's `r#type`, C#'s `@type`), so each generator picks its own other name.
`PasthonSource.lowerCamel` leaves a keyword as it is (its comment says so), and
`isKeyword` only tells. For JSON, a hand-written record renames the field and gives the key
with `jsonKey("type")`. A generator has to make the name up itself.

`protoc-gen-pasthon` adds `Field` for now: `type` becomes `typeField`, `unit`
`unitField`. Asked for: one rule, in `PasthonSource`, that every generator uses (a
`fieldName(word)` beside `lowerCamel`?), so that the same outside name comes out the same
in protobuf, a JSON or XML schema, or a C binding. Or a way in the language to write a
keyword as a name, if that is wanted for other reasons too.

Decided with the user, 2026-12-18: a field may have a keyword as its name, written as it
is, without a sign (Kotlin's backquotes and C#'s `@` are noise). A keyword is a plain name
in three places, where only a name can come: a record's field before its `:`, after a dot
(`s.type`), and as a named argument (`Shape(type: "circle")`). The casing rule (E0020)
holds. Variables, parameters, routines, types and enum members still can't have a
keyword's name. `pst fmt`, `pst index`, the language server's colors and completion, and
PasthonSource follow: `lowerCamel` of an outside name is a field's name as it is, and
tools/Reflect and the generators need no other name for a field.
Done 2026-12-18: the parser takes a keyword before a `:` in a field or an argument, and one after a
dot, as a name (`fieldName`, SPEC §2.6), and hands it on as an identifier in its tokens, which the
formatter uses; the language server colors it as a field. `pst index`, `tools/Reflect` and
`PasthonSource` needed no change but `lowerCamel`'s comment. `protoc-gen-pasthon` (in
widgetlink) can drop its `typeField` and `unitField`.

### #222 A record with a private field can't be made outside its unit, even with a default

language · request · reported 2026-12-17, by the user, while writing `protoc-gen-pasthon` (#142)

A record with a private field can only be constructed in its own unit (E0330), even when
that field has a default and the caller doesn't name it. A generated protobuf message
keeps the fields it doesn't know in `unknownFields`, which only its own decode and encode
should touch. Private, it makes `Drawing(title: "x")` impossible outside the unit, so
`protoc-gen-pasthon` exports it, and any program can change it.

Asked for: a constructor call outside the unit may leave private fields to their
defaults (E0330 only when the record has a private field without a default). Or a field
that other units can read but not set, if that is wanted elsewhere too.

Decided with the user, 2026-12-18: a constructor call outside the unit leaves private
fields that have a default to it. Naming a private field there stays an error, as does
reading one, and a private field without a default keeps the record to its own unit
(E0330, whose text names that field). SPEC §4.4 says that leaving out a default is how a
unit keeps the making of a record to itself. To check when building it: the records of std
and lib that count on E0330 today and have defaults for all their private fields.
Done 2026-12-18: E0330 is for a private field without a default, which it names; naming a private
field in a constructor call is E0321. Signature help leaves the private fields of another unit
out, and platform files must agree on whether one has no default (E0821). No record of std or lib
counted on E0330 with defaults for all its private fields, so none changed.

### #221 `while x is Some(v) do`

language · request · reported 2026-12-17, by the user, while writing `Protobuf` (#142)

`is` with a binding can be the condition of an `if`, not of a `while` (E0809). Taking items
out of something until there are none is then a `while true` with a `break`:

```pascal
while true do
    if nextMessage(var reader).get() is Some(message) then
        handle(message)
    else
        break
```

Every reader of a stream writes this loop: `Protobuf.nextMessage` over a socket's bytes,
a queue's `poll`, a tokenizer's next token. Asked for: `while e is V(v) do`, with the
names of `and` chains as for `if` (§9.1), bound for the body and `e` evaluated again on
every turn, as Swift's and Rust's `while let`.

Decided with the user, 2026-12-18: yes. The condition of a `while` takes `is` with names,
also in an `and` chain, as that of an `if` does (§9.1). It is evaluated again before every
turn, and the names are those of the body. SPEC §7.3 shows the two ways to empty a queue:
`while q.pop() is Some(job) do`, and, where an item may have to stay,
`while q.peek() is Some(job) and job.size < limit do` with the `pop` in the body.
Done 2026-12-18: a `while` whose condition names values opens the scope of an `if` branch on every
turn (`branchCond`), which its end, `continue` and `break` leave. SPEC §7.3 and §9.1.

### #291 An alias that reaches itself isn't reported, or isn't known inside its own record

type checker · bug · reported 2026-12-18, while doing #259

`Loop = Other` with `Other = Loop` gets no error: `pst check` accepts a program using
`Loop`, and the build ends in E0990 "converting <error> to a string is not supported by the
code generator yet". The message for it (E0312, "refers to itself") is in `decl` of
Typecheck.pst, but can't be reached: the declaration is in `declCache` before its alias is
read. A check must leave alone an alias that comes back to itself through a record, which is
fine but fails now too:

```pascal
type
    Nodes = List[Node]
    Node = record
        sub: Nodes
        n: Integer
let s: Nodes := [Node(sub: [], n: 2)]   { E0301: the type of '[]' isn't known here }
```

`sub: List[Node]` works. The fields of `Node` are read while `Nodes` has no type yet.
Done 2026-12-18: the fields and variants of a type that an alias names are read once the alias is
known (`typeParts`), and an alias named while it is being read is E0312.

### #300 P0012 names the wrong file

compiler · bug · reported 2026-12-18, by the agent of #294, while checking SPEC §10.3

A function value that captures variables, passed to C in a variable, panics with `P0012` at
the right line and column but, when the program uses a unit such as `Env`, in the wrong
file: `at Env.pst:13:67` for line 13 of `W.pst`. With only `IO` and `C` in `uses` it says
`W.pst:13:67`. To see it: a program with `uses IO, C, Env` that passes a parameter
`f: function(Pointer, Pointer): CInt` on to libc's `qsort`, called with `(x, y) => n`,
where `n` is `CInt(length(args()))`.
Done 2026-12-18: the code that looks up a function value's thunk, and the thunks, are compiled
at the end, with the file of whichever routine came last; they now keep the file they are for.

### #303 A default of a generic record's field fails in the build

code generator · bug · reported 2026-12-18, by me, testing #286

`Stack[T] = record` with `items: List[T] := []` passes `pst check`, and `pst build` says
"E0990: a value of type List[T] is not supported by the code generator yet" at the `[]`, as
soon as `Stack[Integer]()` is made. v0.13 does the same. The default has to be generated for
the type arguments of the constructor call.
Done 2026-12-18: `argument` in `Emit` computes a default, of a field or a parameter, with the type
parameters of what is called as they are in the call. A lambda in a field's default (`v => v`)
was E0100: the resolver gives a default a context of its own, as it did a constant.

### #302 The index of a `var` place with a call in it is evaluated twice

compiler · bug · reported 2026-12-18, by me, from #286

```pascal
push(var stacks[say(0)], "x")      { `say` writes its argument: writes `say 0` twice }
```

A `var` argument that is a field or an element, and isn't moved out (`movable`), is copied in
before the call and back after it, and `callRoutine` in `Emit` computes the place's address
both times, so what its index does is done twice, and if it gives something else the second
time, the value goes to another element. v0.13 does so too. The indexes (and a `ref` on the
way, `f().items`) are to be computed once, into slots, for both.
Done 2026-12-18: `holdPlace` in `Emit` computes the indexes, and the `ref`s and pointers on
the way, into slots (`Frame.held`) before the place is bound, and the copy back uses them.

### #287 After the next release: one-line bodies in the compiler and std

language · cleanup · filed 2026-12-18, from #234

A body of one simple statement can follow `then`, `else` and `do` on their line (SPEC §7.2),
which v0.12 doesn't parse, so compiler/ and the units of std it uses have all theirs below.
Once a release knows the form, use it where it reads better (`if x then return y`); nothing
warns about the other form, so it is a choice by hand.
Done 2026-12-18: a guard, an `if` without `else` whose body is only a `return`, `continue` or `break`, is on one line where it takes at most 80 columns: 1,540 places in compiler/ and std. Other bodies stay below.

### #278 After the next release: the compiler and std use branches that leave

language · cleanup · filed 2026-12-18, from #261, #273 and #274

`return`, `continue` and `break` as branches (#261), `try if` and `try case` (#273) and
`try` to a union of errors (#274) can't be used yet in compiler/ and the standard units it
uses, which v0.12 builds. Once a release knows them, some 25 places in the compiler (in
Emit, Mcp, Query, Resolve, Link, Lsp, Parser and Typecheck) that give a `var` a value only
to have it replaced by a `case` or `if` with a branch that returns can be a `let`, as can
those in `std/Args.pst`. #260's W0801 would find them if it knows these branches.
Done 2026-12-18: in Emit, Link, Mcp, Query, Resolve, Typecheck and Args, as a `let` whose branch leaves, or as `try` where the branch only handed the error on. Left as they were are those whose leaving branch first reports an error, which is a statement more.

### #285 After the next release: `isSome`, `isNone`, `isOk` and `isErr` go

language · cleanup · filed 2026-12-18, from #234

`is` asks which variant a value holds; the four routines of `System` and `=` or `<>` with a
variant without fields (`o = None`) get W0808, with a fix. After a release of warnings the
routines leave `System`, `docs/renames-v0.13.md`'s successor says so, and the comparison
becomes an error with the same fix. The compiler and std no longer use them, so the seed
isn't in the way, only the ports: 27 uses in telegram_downloader, 252 in batchpad, 190 in
lindeboom, 111 in deflower and 1,062 in did, which the fixes rewrite.
Done 2026-12-18: `isSome`, `isNone`, `isOk` and `isErr` are gone from `System`, `=` or `<>` with a variant without fields is E0608 with the fix that W0808 had, and docs/renames-v0.14.md says how a program moves.

### #281 After the next release: std's builtins under the names before #236 go

std · reported 2026-12-18, by me, from #236

The compiler does `C.ofCString`, `ofCBytes`, `toBytes` and `ofHandle`, and `IO.writeError`
and `writelnError` itself, and v0.12, the seed, knows them only by their names before #236.
So `std/C.pst`, `C.windows.pst` and `IO.pst` declare the old names in `external "pst"`, not
exported, and the new ones with a body that calls them; `isCompilers` in `Emit` takes the
new ones' calls all the same. When the seed is a release that knows the new names:

- declare the new names in `external "pst"`, and take the old declarations and the bodies out;
- take `isCompilers`, and the old names in `builtin`, out of `Emit`.
Done 2026-12-18: the new names are the ones in `external "pst"`, and `isCompilers` and the old names are gone from `Emit`.

### #284 After the next release: the compiler's loops that leave items out

language · cleanup · filed 2026-12-18, from #260

W0806 asks for `let out := for x in xs do if c then x` instead of a loop that adds to an
empty list under an `if`. v0.12, which builds the compiler, doesn't know an `if` without
`else` there (#256), so 27 such loops in compiler/ are still statements, and the case
check.repo leaves their warnings out. Once a release knows the form, apply the fixes of
`pst check compiler`, and take the filter out of check.repo. `present` in `System`, which
every program's check sees, skips the removed entries with `continue` to stay without the
warning; it can be a `for` expression too.
Done 2026-12-18: the fixes are applied in compiler/, `present` in `System` is a `for` expression, and check.repo leaves only W0810 out (#297).

### #275 After the next release: `continue` in a `for` expression goes

language · cleanup · filed 2026-12-18, from #256

Since #256 an `if` without `else` as the value of a `for` expression leaves the item out,
and the branch `continue`, which did that, has warning W0807 with a fix. v0.12, which
builds the compiler, needs the `else`. Once a release knows the short form:

- make `continue` there an error like `break` (E0040, with W0807's fix and wording), and
  take out W0807, E0805 for a `for` expression (an `if` then always has a value; #261 uses
  the code for other conditionals), `leftOut` in `Typecheck`, the `Continue`s in `Ast.ForExpr`'s loops, and what SPEC §9.4, §16 and §16.8 say of it; the
  cases check.for-continue, fmt.for_expr, fmt.long-conditionals, ForExpressions.test_errors
  and ast.parser.Expressions.test_for_expr still use it;
- the compiler and the standard units it uses may then leave items out in a `for`
  expression: none did with `else continue`, so nothing has to move (#260's W0806 can
  rewrite their loops). One test in `System` gave its items an `else` to stay without the
  warning: `if isEven(x) then x else 0`.
Done 2026-12-18: `continue` in a `for` expression is E0040 with the fix that W0807 had; W0807 and E0805 for a `for` expression are gone.

### #270 After the next release: the trailing `name "…"` goes

language · cleanup · filed 2026-12-18, from #250

Since #250 an external routine's C symbol is the directive `symbol("SDL_Init")`, declared
in `System`; the trailing `name "SDL_Init"` still works, as v0.12 builds the compiler and
knows no `symbol`. Once a release knows it:

- move all uses of `name "…"`: 94 in `std`, 466 in `lib`, 34 in `tests` (not those that
  test the old form), and those in the ports (telegram_downloader has 4);
- make the old form an error with a fix that writes the directive, and remove the
  contextual keyword `name` from the parser, `ExternDecl.symbol` (`cSymbol` in `Typecheck`
  then reads only the directive), the E0816 for both on one routine, and what SPEC §2.8,
  §10.1, §15.5 and §16 and docs/writing-pasthon.md say of it.
Done 2026-12-18: std, lib and the tests write `symbol("...")`; `name "..."` after the declaration is E0040, with a fix that writes the directive, and `name` is an ordinary identifier everywhere.

### #253 The types and traits the compiler provides, declared in `System`

language · request · reported 2026-12-17, by the user

`std/System.pst`'s header says that the compiler provides, without a declaration: the
primitive types `Int8` to `Int64`, `UInt8` to `UInt64`, `Real32`, `Real64`, `Boolean`,
`Char` and `String`; the generic types `List[T]`, `Array[T, N]` and `Weak[T]`; and the
traits `Equatable`, `Ordered`, `Hashable`, `Ordinal` and `Sendable`. So they have no doc
comment, hover shows no declaration, go-to-definition finds nothing, and `pst index`
doesn't list them. As with the compiler's directives (#224), they are to be declared in
`System`, each with a doc comment saying what it is and what the compiler does with it,
and the compiler knows them by those declarations, not by a name list. To settle while
writing: the form of a declaration whose meaning the compiler supplies (a primitive type,
a list's layout, a built-in trait that the compiler decides for a type, §4.10), as
`external "pst"` blocks already are for routines; which of these the v0.11 seed can read
in `System` now, and which wait for the next release.

Also `C`'s `CString`, `Ptr[T]` and `Pointer`, which §3.6 lists as provided too.
2026-12-17, decided with the user: such a type or trait is declared without a definition
in an `external "pst"` block, as the compiler's routines are (`export Int64`, `export
List[T]`, `export Equatable = trait`, each with its doc comment): `external` means the
compiler supplies it, for types as for routines, and only std may write it (E0106).

Settled with the user, 2026-12-17:
- In two steps, as v0.11 and v0.12 can't parse a type without a definition (E0903):
  first the compiler learns the form and knows the built-ins by those declarations, in a
  release (v0.13); then `System` and `C` declare them, and the compiler's name lists go
  (`Resolve.pst`'s primitives, `SystemTraits`).
- The five built-in traits are declared empty (`export Ordered = trait`), the rule by
  which the compiler decides them (§4.10) in their doc comments; a routine in them would
  read as the ordinary structural rule and be wrong for `Integer`.
- `Integer`, `Real` and `Byte` stay aliases. A program's own `String` or `Done` already
  shadows System's, and still does. SPEC §3.6 points to the declarations.

Step 1 done 2026-12-17: the compiler reads a type or trait declared without a definition
in the `type` section of an `external "pst"` block (`export Int64`, `export List[T]`,
`export Array[T, N: Integer]`, `export Equatable = trait`; `TypeSection.provided` in
`Ast`), and knows a built-in by its declaration in `System` (or `C`, for its C types) when
there is one, by `Resolve.pst`'s name lists when not. Hover, go to definition and `pst
index` (`"typeKind": "builtin"`) find the declaration. Another name, other type
parameters than the compiler gives it, or the form in another external block is E0106;
a trait with members there is E0903. Tested by `check.provided-types` (a copy of the
compiler beside a copy of std whose `System` declares four of them), and by building the
compiler with a std whose `System`, `C` and `C.windows` declare them all: the same
compiler, but for `System`'s line numbers in panic locations.

Step 2, once a release with step 1 (v0.13) is the seed: `System` declares its primitive
types, `List`, `Array`, `Weak` and the five traits, and `C` and `C.windows` `CString`,
`Ptr` and `Pointer`, each with a doc comment; their header comments no longer say the
compiler provides them undeclared; `Resolve.pst`'s `SystemTypes`, `CTypes` and
`SystemTraits` go, with `collect`'s fallback, and SPEC §3.6's sentence about it. What
then tells that a declared name is not one the compiler provides (E0106, now checked
against those lists) is to settle then.
Done 2026-12-18: step 2. `System` declares its primitive types, `List`, `Array`, `Weak` and the five traits, and `C` and `C.windows` `CString`, `Ptr` and `Pointer`, each with a doc comment, and the compiler has no list of their names. Nothing then tells that a declared name is not one the compiler provides: only std can write the form (E0106), as with a routine in `external "pst"` that the compiler does not implement. E0118 is for other type parameters, and for the form in another block.

### #277 What a generic routine over a collection can't write

language · design · reported 2026-12-18, by me, writing #230's traits

In `procedure check[T: Equatable, S: Sequence[T]](s: S, expected: List[T])`:
- `length(expected)` is E0300 ("parameter 'this' of 'length': expected S, found List[T]"):
  a name of a bound's member is always that member, with no further lookup (SPEC §8.2).
  `Collections`' own test goes round it with a second generic, `size[C: Collection]`. With
  traits whose members are called as System's routines are, this comes up in nearly every
  generic over a collection.
- `s[i]` and `x in s` don't work on a bound with `elementAt` or `contains`, which then have
  to be called by name, although a record's operators are those routines (§4.4).

To decide: whether a member's name also finds the visible routines when the argument isn't
the bound type, and whether the operators use a bound's routines.

Decided with the user, 2026-12-18: the members of a bound are ordinary routines, and the
ordinary rules of overloading (SPEC §6.7) choose between them and the visible routines of
the same name; §8.2's "no further lookup" goes. Two that fit equally well are E0510, in a
generic as elsewhere: the bound's member gets no preference. The operators (`s[i]`,
`x in s`, `<`, `+`, ...) use a bound's operator routines, as they do a record's (§4.4).
Done 2026-12-18: the members of the bounds in scope and the visible routines of a name are the
candidates of a call together (`candidates` in `Typecheck`), and the operators (`s[i]`,
`s[i] := v`, `x in s`, `+ - * /`, unary `-`, `=`, `<` and the others) use a bound's members
that have an operator routine's shape (§4.4), before what `Equatable` and `Ordered` give. A
member of another shape is called by name only; a `compare` in a bound doesn't make the type
`Ordered` for another routine's bound.

### #293 W0808 about a value that couldn't be typed

compiler · bug · reported 2026-12-18, by me, from trying the ports with v0.13's names (#282)

`if isNone(asInteger(j)) then`, where `asInteger` is unknown (`E0100`), also gives `W0808`:
"there is nothing to ask: this is always <error>". `variantTest` in `Typecheck` tells only
a missing type (`known`) from a union; what holds an error's type should say nothing more,
as other diagnostics do.
Done 2026-12-18: `W0808` says nothing about a value whose type holds an error.

### #279 `try` in a lambda passes the check and fails in the build

language · bug · reported 2026-12-18, by me, testing #273

`let f: function(Integer): Option[Integer] := m => Some(try half(m))`, in a function that
gives an `Option`, passes `pst check`, and `pst build` says "E0990: 'try' outside a
function is not supported by the code generator yet". The checker holds the `try` against
the result of the function around the lambda, while it would return from the lambda. Either
the lambda's own result type decides, or `try` in a lambda is an error of the checker.

2026-12-18: the SPEC doesn't settle it. §9.2 says that the enclosing function returns, and
§4.11 doesn't say whether a lambda is one; §9.4 says of a `for` expression that `try` in it
returns from the enclosing function as "no function values are involved". To be decided
with the user.

Decided with the user, 2026-12-18: `try` in a lambda leaves the lambda, as it leaves a
function, with a `Result` or an `Option` alike. A lambda whose value is neither gives an
error at `check`, whose text points to a `for` expression with `try` for stopping the
whole function. SPEC §9.2 says it.
Done 2026-12-18: `try` in a lambda leaves the lambda (SPEC §9.2, §4.11), also in the program's body and in a `defer`. A lambda with another value is `E0508`, whose text points to a `for` expression with `try`. Where the lambda's type is inferred from its body, `n => Some(try half(n))` gives a `Some[Integer]`, which is no `Option`: the error asks for type arguments or a variable's type.

### #272 A type with its unit's name can't be named without the unit

language · request · reported 2026-12-18, by the user, while writing widgetlink's display server

`unit Session` declares `export Session = record`. In a program with `uses Session`,
`var s: Session` is `E0304` ('Session' is a unit, not a type): it has to be
`Session.Session`. A unit around one type of the same name is common (Java's class per
file; widgetlink's Java display server has `Session`, `IdRegistry`, `DsWindow`), and a
program then has to stutter, or the unit gets another name (`Sessions`) only to avoid the
clash.

Asked for: where a type is expected, a unit's name that is also a type the unit exports
means that type. Or, if that's a bad idea, an `E0304` with a hint to write
`Session.Session`.

Decided with the user, 2026-12-18, by #295: a unit's name is followed by `::`, so a plain
`Session` is the type, and `Session.Open` is looked up in the type. While the dot after a
unit still works, `Session.x` is first the unit's `x`, then the type's.
Done 2026-12-18: by #295, a unit's name is only looked up before `::`, so `Session` alone is the type (SPEC §3.5).

### #295 A separator of its own between a unit and its names

language · request · reported 2026-12-18, by the user, while deciding #272

`Net.Address` (a name of a unit), `Color.Red` (a member of a type) and `point.x` (a field)
are all written with a dot. The user would like the first to look different from the other
two. It would also settle #272: with `Session::Session` or the like for the unit, the plain
`Session` and `Session.Open` can only be the type. About 750 places in the repository and
the ports name something by its unit (a count by text search). To be decided with the user:
which separator, and whether the dot goes at once or after a release of warnings.

Decided with the user, 2026-12-18: `::`, as in `Net::Address`, `Session::close(s)` and
`Terminal::Stream.Output`. The dot stays for what is in a type or a value: `Color.Red`, `p.x`.
`#` is free too, but reads as a character code to Pascal's users and as a comment to
others. In two steps: the next release (v0.14) takes both, with a warning and a fix on the
dot after a unit's name, which tools/ApplyFixes.pst applies; the release after it drops
the dot. compiler/ and the std units it uses keep the dot until v0.14 is the seed.

The two steps are only for the seed, as v0.13 can't parse `::`: the dot is dropped in the
release right after v0.14, without waiting for the ports.
Done 2026-12-18: `::` stands between a unit and its names wherever the dot did (SPEC §3.5). The dot still works, with lint warning `W0810` and a fix; after anything but a unit, `::` is `E0126` with a fix to the dot. Lint warnings don't show when something is built, and a program's check doesn't show those of the standard units, so compiler/ and `Clock` and `Files` in std keep the dot for the seed, and the case check.repo leaves them out. The rest of the repository has `::`. The dot goes after the next release (#297).

### #282 Names that #236 didn't decide

library · design · reported 2026-12-18, by me, from #236

Left as they are, as §2.5 or the decisions of #236 point two ways or don't say:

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

Decided with the user, 2026-12-18, one by one:
- `C.toCBytes(p, count)` → `toBytes(p, count)`: it makes a `List[Byte]`, and `toCString`
  beside it goes the other way.
- `params` → `parameters` (`Url`, `Sqlite`, `PasthonSource`), `Mvt.GeomType` →
  `GeometryType`, `LibC`'s `micros` → `microseconds`. Kept: `temp` and `config`
  (`tempDirectory`, `configDirectory`), and `addSymlink`: "symlink" is a common name.
- `Sqlite.exec` → `executeScript`: it runs many statements without parameters, where
  `execute` runs one with them.
- `Curl`'s options keep libcurl's names (`maxRedirs`, `timeoutMs`). SPEC §2.5 gets the
  rule: a field or constant that only passes on a C library's option keeps the library's
  name; routines and types follow §2.5.
- `Strings.realText(x, maxDecimals)` → `toString(x, maxDecimals)`, an overload;
  `Toml.valueText(v)` → `toInlineString(v)`.
- `Strings.bytes(s)` and `Net.bytes(a)` → `toBytes`: a conversion, with `ofBytes` the other
  way. Likewise the others that turn a text into its pieces: `chars(s)`, `lines(s)` and
  `Unicode.graphemes(s)` → `toChars`, `toLines`, `toGraphemes`. What a writer holds stays
  `bytes(w)` (#236), and so do the parts of a collection or record (`keys(m)`,
  `names(p)`, `children(e)`): those are in it already.
- `upperCase(s)`, `lowerCase(s)` → `toUpperCase`, `toLowerCase`.
- Acquiring: `Net.udp` → `openUdp`, `Sqlite.memoryDatabase` → `openMemoryDatabase`,
  `OAuth2.loopback` → `listenLoopback`, `Curl.transfers` → `startTransfers`,
  `Signals.signals` → `interceptSignals`. And for §2.5 (the user): what needs cleaning up can
  be shown by words that come in pairs (open/close, start/stop, begin/end, enter/leave,
  lock/unlock, pause/resume), so that the one is a hint to look for the other. It isn't a rule that every such word
  has its partner, where nothing needs cleaning up: no `stop` or `release` is added for
  transfers and signals, which end with their last reference.
- `Terminal.styled(text, s, stream)` becomes an overload of `applyStyle`, with `stream`
  required: with a stream it checks whether that shows color, without one it always
  applies the style. Calls of `styled` without a stream write `stream: …Output`.
- `Toml.entries(t)` → `members(t)`, as `Json` has it.
- General type names get no prefix: the opposite is done, in #292. `Progress`, `Table`,
  `Level`, `Align`, `Event`, `Row`, `Document`, `Link` and the others listed stay.
Done 2026-12-18: the names decided are in std, lib, the compiler, tools and examples, and SPEC §2.5 has the rules. `LibC`'s `intervalMicros` is `intervalMicroseconds` with `microseconds`, and `TomlTable.entries` is `members` as the routine. docs/renames-v0.13.md is the one table from c551759, with the steps a port takes; `tools/ApplyFixes.pst` applies the compiler's fixes. `C.toBytes` has its old name inside std until the next release (#281).

### #292 Type names repeat their unit's name

library · design · high priority · reported 2026-12-18, by the user, while deciding #282

#236 gave general type names their unit's subject (`NetAddress`, `TerminalKey`,
`CurlRequest`, `Pcre2Match`, `XmlNode`). The user: that was a bad decision, as a name can
already be qualified by its unit where it has to be clear (`Net.Address`); the prefixes
that only repeat the unit are to be reduced instead. Since then a `case` label is also
looked up in the matched type first, and may be qualified (#263), so variants of two units
don't clash there. Own declarations hide imported ones; two used units with one name give
E0110 where the plain name is used.

A limit, tested: a type named as a built-in one (`String`, `Integer`, `Boolean`, `Array`)
makes the plain name ambiguous in every file that uses the unit (E0110 on `String`). That
is what the variants of `JsonValue`, `TomlValue`, `SqlValue` and `ReflectValue` would have.

Decided with the user, 2026-12-18: a type name doesn't repeat its unit's name or subject;
where two used units share a name, the program writes `Net.Address`. So `NetAddress` →
`Address`, `TerminalKey` → `Key`, `CurlRequest` → `Request`, `Pcre2Regex` → `Regex`,
`XmlElement`, `XmlText`, `XmlReader` → `Element`, `Text`, `Reader`, `MarkdownText` →
`Text`, and so on through std and lib, also where the prefix is older than #236. One
exception: a union with variants that would be named as a type Pasthon has keeps the
prefix, on itself and all its variants: `JsonValue = JsonNull | JsonString | …`,
`TomlValue`, `SqlValue`, `ReflectValue`. SPEC §2.5 follows, and docs/renames-v0.13.md is
changed so that the ports, which haven't moved yet, rename once.
Done 2026-12-18: in std and lib a type name no longer repeats its unit's name or subject: #236's prefixes are gone, and the older ones too (`XmlReader`, `CsvReader`, `ArchiveWriter`, `MvtTile`, `ZlibFormat`, `JsonDecoder`, ...), with the routines named after such a type (`xmlReader`, `xmlWriter`, `csvReader` → `reader`, `writer`). `JsonValue`, `TomlValue`, `SqlValue` and `ReflectValue` keep theirs, and `ArchiveEntry`, as `System` exports `Entry`. Kept, as the prefix tells something within the unit: `UdpSocket`, `WsMessage`, `GzReader`/`GzWriter`, `ByteReader`/`ByteWriter`, C's `CInt` and the like. SPEC §2.5 has the rule; docs/renames-v0.13.md lists the names two units now share. Left, as the rule doesn't decide: names made of another type of the unit (`FileKind`, `FileInfo`, `PathStyle`, `SnippetFormat`, `SnippetTest`) and GLib's `GError`.

### #189 SHA-256 is 25 times slower than `sha256sum`: calls to small functions

code generator · speed · reported 2026-12-16, from #93's measurement for Beeldvangst's port

Beeldvangst hashes videos of several gigabytes (#93). `Hashes.sha256Hex` of 50 MB takes
4.28 s in a release build; `sha256sum` takes 0.17 s (it uses the CPU's SHA instructions;
OpenSSL without them is about 0.3 s). The profile: 46% in `rotr32`, a one-line function
called six times per round, 41% in `sha256Block`. What costs is the call: a function of
one expression is called, with its frame, where C inlines it. The same holds for every
small helper in the standard units. For #183's IR: inlining small non-recursive
functions in release builds; `sha256Block` should then be within a few times of C.

Done 2026-12-18: a release build computes integers from variables, fields, elements,
arithmetic and calls of routines that only return such a value in registers, without the
stack or a call. SHA-256 of 50 MB went from 2.96 s to 1.06 s, 3.9 times C at `-O1` (0.27
s; `sha256sum` 0.13 s on the same processor, which has no SHA instructions); small calls
and elements take about half the time they did. What is left is variables kept in slots,
for #183. Measurements in docs/compiler-notes.md; case build.registers.

### #290 `PasthonSource.compilerPath` can't find the compiler on Windows

library · bug · low priority · reported 2026-12-18, by the agent that did #218

It splits `PATH` at `:` and looks for `pst` without `.exe`. `$PST`, which `pst test` sets
since #218, does work.
Done 2026-12-18: on Windows `compilerPath` looks for `pst.exe` in the directories of `PATH` between semicolons, where quotes keep a semicolon in a directory (`searchDirectories`, with a test for both systems); tried with Wine.

### #288 `pst index` panics on a copy of `System.pst`

tooling · bug · low priority · reported 2026-12-18, by the agent that built #228

`pst index` on a `System.pst` that isn't the one beside the compiler (a copy in another
directory) ends in `panic P0005: value on None`, called from Typecheck.pst:968. It should
index the file, or say that it declares what the compiler's own `System` does. Check
`pst check` and the language server on such a file too.
Done 2026-12-18: a file `System.pst` that isn't the compiler's own is checked, indexed and shown by the language server in the place of the standard `System` (`resolveInto`, SPEC §3.6), and files checked in the same run still use the standard one, which they didn't: a run over a directory took the copy for every file. One without a type the compiler reads there is the new error E0125, and is indexed without its types. Case check.system-copy.

### #259 Codes with several meanings, after #237's seven

tooling · request · reported 2026-12-18, while doing #237

#237 decided that each meaning of a code gets its own code, the oldest meaning keeping
the old one, and did it for E0818, E0820, E0105, E0306, E0511, E0510 and E0700 (E0822 is
#257's). These have several meanings too, by SPEC §16's own tables:

- E0106: `external "pst"` outside the standard units; a type without a definition in an
  `external` block; an external block's map of libraries with a key that isn't a target,
  a target twice, or no entry.
- E0302: a type argument that can't be inferred; an overloaded or generic routine used as
  a value.
- E0505: `try` on something that isn't an `Option` or `Result`; `try` in a function that
  doesn't give a matching one.
- E0730: an operator routine of the wrong shape; a record's second `equals`, `compare` or
  `hash`; an `elementAt` and a `setElementAt` of different element types.
- E0816: a directive where its kinds don't allow it; with wrong arguments; twice on one
  declaration; declared with a parameter type or kind it can't have.
- E0901: a type that isn't C-compatible; reading a C record's function field.
- E0112, perhaps: `uses X from` whose source isn't an exported string constant, whose URL
  has no tag or commit, that can't be fetched, whose directory doesn't exist, or whose
  `X` is loaded from elsewhere. One feature, but the fixes differ.
Done 2026-12-18: each of these meanings has a code of its own, the oldest keeping the old one, and so have the ones that going through §2.9, §16 and the calls for each code found. New: E0013 (a file that cannot be read; was E0000), E0053 (`try` before a statement; E0047), E0054 (`export` where it cannot stand; E0048), E0116 and E0117 (a program in `uses`, no file for the target; E0102), E0118 and E0119 (a type the compiler does not provide, the map of libraries; E0106), E0120 to E0123 (the URL, the fetch, the directory, a unit loaded from elsewhere; E0112), E0124 (a unit twice in `uses`; E0108), E0312 (a constant or alias defined by itself; E0300, E0304), E0313 (a variant twice; E0300), E0314 (a routine as a value; E0302), E0315 (an index that is not one value; E0311), E0351 (loop variables; E0350), E0508 (`try` in a routine without a matching result; E0505), E0513 (a field without its name; E0512), E0605, E0606 and E0607 (a label that is no constant, an empty range, a binding label that shares its arm; E0603), E0731 and E0732 (a second `equals`, different element types; E0730), E0826, E0827 and E0828 (a directive's arguments, twice, its declaration; E0816), E0907 (a C record's function field read; E0901), E0994 (building a unit; E0990). Judged to be one meaning: E0110, E0115, E0300 for a value that does not fit its type (§4.3), E0305 for a range outside a `BitSet`, E0309, E0502, E0604, E0805, E0820 and E0906. Case check.definition-errors for those no case had.

### #234 Two spellings of one thing

language · design · reported 2026-12-17, from the consistency study (an agent's review of the language); and the minimalism study

- `None` and `None()` (any record without fields) are both accepted and equal; std never
  writes `()`.
- Enum members as `case` labels: `Red:` and `Color.Red:` both work, and a `BitSet` literal
  can mix them.
- Testing a variant: `o is None`, `o = None`, `isNone(o)`, `o.isNone()`, `not (o is
  Some(_))` and `case`. Counts: `isSome` 804, `isNone` 968, `isOk` 124, `isErr` 398, `is
  None` 11, `is V(_)` 68. A lint with a fix, as W0801 and W0802 do for other pairs.
- A one-field record is built positionally (`Circle(1.5)`), but only a `wrapper` binds its
  field in `case` and `is`. #217's one positional field should follow what is decided here.
- Dot calls (§6.6) give every call two spellings: 2,331 in the ports, few in std and lib;
  `.get(` 807 against 4 plain. §6.6 states no convention; write one.
- `inc`/`dec` (759) beside `x := x + 1` (518; the compiler writes the latter 222 times, `inc`
  3 times).
- One-line bodies are allowed after a `case` label and `defer`, not after `then` and `do`
  (E0049), with no reason in §7.2.

Decided with the user, 2026-12-17, point by point:
- A record without fields (`None`, `Done`, an empty variant, a user's `Empty`) is written
  only by its name: `Name()` is an error with a fix removing `()`. A routine without
  parameters still needs `()`.
- An enum member as a `case` label and in a `BitSet` literal, where its enum is known, is
  written bare (`Red:`, `[Red, Blue]`); `Color.Red` there is an error with a fix.
- Which variant a value holds is asked with `is` (`o is None`, `r is Ok(_)`), the one form
  for every union. `isSome`, `isNone`, `isOk`, `isErr` and `= None` first warn with a fix
  that rewrites them, then go (about 2,300 uses; the compiler's own under the seed rule).
- `wrapper` stays (whether a pattern unwraps is said in the declaration, §4.4). Only a
  wrapper is made positionally; a record with one field names it (`Circle(radius: 1.5)`),
  as it is matched by its whole value.
- An enum member names its value too (`None(number: 0)`), as #217's one positional field
  followed the record rule; #254 rethinks the whole of it.
- The declaration decides how a routine is called: one whose first parameter is named
  `this` (`function name(this: Path): String`) is called with the dot (`p.name()`), every
  other one plainly (`add(var xs, 1)`); the other spelling is an error with a fix, after
  a release of warnings (the compiler's own calls and the v0.12 seed). As in a trait,
  `this` names the value the routine is about; completion after `x.` offers fields and
  `this` routines. did may break (the user: no problem; 2,331 dot calls).
- `inc`/`dec` and `x := x + 1` both stay, without a warning (`inc` also moves enums and
  `Char`).
- One-line bodies: after `if … then`, `else`, `else if … then`, `while … do` and `for … do`
  too, as after a `case` label and `defer`: one simple statement (a call, an assignment,
  `return`, `break`, `continue`) on the same line; anything longer starts a block. `repeat`,
  `test` and routine bodies keep theirs below. E0049 shrinks to those.
Done 2026-12-18: `Name()` of a record without fields (E0309), `Color.Red` where its enum is known (E0604) and a lone field or an enum member's value without its name (E0512) are errors with a fix; `isSome`, `isNone`, `isOk`, `isErr` and `= None` get W0808, with a fix to `is`; a routine whose first parameter is `this: T` is called with the dot and the others of its unit plainly (W0809, with a fix; a misplaced `this` is E0052), for now only in units that declare such a routine, in std `Terminal`'s styles; and one simple statement may follow `then`, `else` and `do` on their line (E0049 for another), which the formatter keeps where it fits. What waits for a release is in #285, #286 and #287.

### #168 `Map` is 2.5 to 8 times slower than Nim's `Table`

library · runtime · speed · reported 2026-12-15, from porting Lindeboom (`~/dev/lindeboom/pasthon`), from measurements

A `Map[Integer, Integer]` of 64 entries (keys `i * 7`), measured as in #167, the empty
loop being 11 for both (Nim: `-d:release`, `Table[int, int]`):

| body | Pasthon | Nim |
|---|---|---|
| `getOr(m, k, 0)`, a key that is there | 204 | 81 (`getOrDefault`) |
| `if get(m, k) is Some(v) then total := total + v` | 350 | |
| `m[k] := i`, a key that is there | 202 | |
| `get` and then `m[k] := v + 1` | 540 | 65 (`withValue`) |
| `m[i] := i`, with a new map every 64 | 1158 | 201 |

Where it goes:

- In a lookup, `slotOf` is 54% of the time. Its loop keeps every value on the stack and
  reads `m.slots`, `m.hashes` and `m.keys` through the map for each probe; it also retains
  and releases `m.slots` for its `length` (#167).
- `get` allocates its `Option` and frees it (`rt_new`, `rt_free`, `rt_release`): 146
  instructions more than `getOr`.
- Updating a value needs `get` and then `m[k] :=`, which hash and probe twice. Lindeboom's
  `closure` does this for every configuration.
- Inserting calls `add` twice and `resize` once, each growing its list by one element
  (#155); a new map starts at 8 slots and rehashes at 6, 12, 24, ... entries, building
  the new lists with `add`. Building small maps is 13% `add` and 14% `rt_list_resize`.

Suggested, the simplest first:

- `get` returning its `Option` without a heap block, if an `Option` of a value that
  holds no references can be one; otherwise say in SPEC that `getOr` is the fast way.
- One probe for a read and a write: `update(var m, key, default, f)` or `inc(var m[k])`
  changing the value in place.
- A capacity for a map that will be filled, as `mapOf(capacity: n)`, and `rehash`
  resizing its lists once and storing into them.
- `slotOf` with the lists in locals, borrowed for the loop.

#138 investigates `Map` against Java's `HashMap`; this is what a program that uses it in
its inner loop runs into now.
Done 2026-12-18: a lookup takes 8.7 ns instead of 24 (Nim 11), one with a `String` key 19 instead of 50 (Nim 21), and
filling a map of 64 entries 45 instead of 80 an entry (Nim 22). The hashes are in the table's slots, maps of up to 4
entries have no table, and release builds search for number and `String` keys in registers; an entry takes less memory
at every size. Numbers and what didn't help are in docs/compiler-notes.md. A read and a write of one entry
(`m[k] := getOr(m, k, 0) + 1`) still search twice; `inc(var m[k])` searches once, for a key that is there.

### #151 `isSome()` on a field retains and releases its value

code generator · speed · reported 2026-12-14, from porting Deflower (`~/dev/deflower/pasthon`), from measurements

`xs[i].area.isSome()` costs far more than the same test as `xs[i].area is Some(_)`: the
argument is retained, passed to a generic routine and released, though only the tag is
read. Instructions an iteration (`perf stat -e instructions:u`, `--unchecked`, a list of
65,536 records with a field `area: Option[Area]`, 100 rounds, with `inc(var count)` in
the `if`), where an `if` on an Integer instead is 30:

| condition | instructions | over the empty loop |
|---|---|---|
| `s.memory[i].area is Some(_)` | 49 | 19 |
| `s.memory[i].area.isSome()` | 80 | 50 |
| `s.memory[i].area is Some(a) and a.address = i` | 67 | 37 |
| `s.peek(i) is Some(a) and a.address = i` | 78 | 48 |
| `s.peek(i).isSome()` | 91 | 61 |

`peek` is `return s.memory[i].area`. The count also has to be read and written in the
record's own block, a cache line the test doesn't need. Deflower walks 64K such records
some twenty times a run; in its profile `peek` is 22% of the time, 78% of that on one
load through the record's pointer, and `rt_release` is 20%.

Suggested, the simplest first:

- `isSome`, `isNone`, `isOk` and `isErr` on a place emitted as the tag test `is Some(_)`
  already gets.
- More generally, an argument that is a place, passed to a routine that only reads that
  parameter, borrowed as #103 does for a field read. The compiler would need to know per
  routine which parameters it never keeps, returns or assigns, so this needs measuring
  against the cost of finding that out.
Done 2026-12-18: `isSome`, `isNone`, `isOk` and `isErr` are the test of the variant that `is` is, and both only borrow a place: `xs[i].area.isSome()` and `is Some(_)` are 24 instructions, 7 more than the empty loop (66 and 36 before). On a call, `s.peek(i).isSome()`, and for `is Some(a)` and `case`, a release build takes the `Option` apart without a block for it (76 to 31, 58 to 44). Case build.calls-in-place; measurements in docs/compiler-notes.md.

### #167 Reading a list retains and releases it: `length(xs)`, and each element of a `for`

code generator · speed · reported 2026-12-15, from porting Lindeboom (`~/dev/lindeboom/pasthon`), from measurements

#103 made a field read of a list element borrow the record. Reading the list itself
still counts a reference: `length(xs)` retains `xs` and releases it after, and a `for`
over a list retains and releases every element, also when the element is a record of
Integers only. Instructions an iteration (`perf stat -e instructions:u`, `--unchecked`,
10 million rounds), where the empty loop, which adds to a total, is 11:

| body | instructions | `rt_release` |
|---|---|---|
| `total := total + length(xs)`, `xs` a global `var` | 31 | 46% |
| `length(xss[i and 1])` | 39 | 50% |
| `for e in one do total := total + e.target`, `one` a local list of one `Edge` | 75 | 35% |
| the same over 8 elements | 320 | 35% |
| `for e in states[i and 1023] do ...`, one element each | 83 | 29% |
| `for k := 0 to length(states[j]) - 1 do ... states[j][k].target` | 101 | 41% |

`Edge` is a record of two Integers. System's own routines pay it as well: `Map`'s
`slotOf` retains and releases `m.slots` on every lookup for its `length` (#168).

In Lindeboom's parsers this is the largest single cost. Parsing Lua spends 95% of its
time in prediction, whose `closure` is a `for edge in net.states[c.state]` and some
`length` calls; `rt_release` is 21% of the time on its own and 25% with what it calls.
The Nim version does the same work in a third of the time, with no such cost in its
profile.

Suggested: `length` of a place read without retaining it, as a built-in; and a `for`
over a place that the loop's body can't change borrowing the list for the loop and each
element as it reads it, by the rule #103 uses for `xs[i].f` (`steadyPath`). #151's
general suggestion, borrowing a place passed to a routine that only reads it, would cover
`length` too.
Done 2026-12-18: a loop over a list borrows its elements, since the list it holds can't change (75 instructions for one element became 46 here, 320 for 8 became 151, with the empty loop in them), and `length` and reads through elements of lists (`states[j].edges[k].target`, 101 to 62) borrow the lists and records on the way; `length` of a variable was #283. What is left is slots in memory (#183). Case build.calls-in-place; measurements in docs/compiler-notes.md.

### #156 `any(iter(xs), ...)` costs nine times the loop it stands for

code generator, library · speed · reported 2026-12-15, from porting Lindeboom (`~/dev/lindeboom/pasthon`), from measurements

With `states: List[State]`, whose `edges: List[Edge]` has one element, `Edge` being a
record of three Integers (measured as in #155, the empty loop being 11):

| body | instructions | ms for 10 million |
|---|---|---|
| `for e in states[i and 1023].edges do total := total + e.low` | 69 | 116 |
| `if any(iter(states[i and 1023].edges), e => e.low >= 5) then inc(var total)` | 601 | 1041 |

For the `any`, 40% is `rt_release`, 15% `next`, 10% `rt_unique`, and the rest `any` itself
and the making and freeing of the iterator. A `for` over a list has a loop of its own,
but `any`, `all` and the other routines that take an iterator go through `ListIter`,
whose `next` checks for sharing, retains the element and wraps it in an `Option`.

The clearest way to write a test is so the one to avoid in a hot routine, which nothing
tells the reader. Suggested, the simplest first:

- `any` and `all` (and perhaps `count` and `find`) with an overload for `List[T]`, whose
  `for` is the fast one: `any(xs, e => e.low >= 5)`. It is also shorter to write.
- A `for` over `iter(xs)` in a generic routine, with `I` a `ListIter`, compiled as the
  `for` over a list that it is. All routines that take iterators would gain.
Done 2026-12-18: a release build compiles a call of a small routine in place if an argument is a lambda that the routine only calls, or an iterator that it loops over once: the lambda's body where it is called, the iterator as its fields, without blocks for either. So `any`, `all`, `find`, `count`, `sum` and routines of one's own. One element: 330 instructions and 49 ns became 67 and 7.2, next to 56 and 7.2 for the loop; `for x in iter(xs)` makes no iterator either. No overload for lists was needed. Case build.calls-in-place; measurements in docs/compiler-notes.md.

### #218 `pst test` gives its tests the compiler

tooling · request · reported 2026-12-17, while writing `PasthonSource` (#216)

`PasthonSource`'s tests that format, check or read `pst index` run the compiler, which
they find as `$PST` or `pst` on the `PATH`. `tests/Run.pst` sets `PST`, so the cases pass,
but a plain `pst test -r lib` where `pst` isn't on the `PATH` fails those three. Asked
for: `pst test` runs a test program with `PST` set to its own path. Neither `Env` nor
`Processes.run` can set a variable yet, so this needs one of them to (`Env`'s
`setVariable`, or an `environment` for `run`, which programs want too).
Done 2026-12-18: `Processes.run` has `environment: Map[String, String] := [:]`, the variables added to those the program inherits, or in their place; `pst test` gives its tests the path of the running `pst` in `PST` with it. Not `Env.setVariable`: that changes the whole program for one child, with threads in C libraries reading the same table, and what programs want of it is a child with other variables. An empty name, a `=` in a name and a NUL are an `Err`. On Windows the block for `CreateProcessW` is made in UTF-16, sorted by name, upper and lower case alike. Taking a variable away isn't in it. Cases test.compiler-path and build.windows (Wine); SPEC §13 and §14.

### #283 A loop over `enumerate` or `zip` takes 15 to 30 times an index loop

performance · reported 2026-12-18, by me, measuring #242

`for i, x in enumerate(iter(xs)) do` reads better than `for i := 0 to length(xs) - 1 do`
with `xs[i]`, and #242 made it possible, but it is much slower. In a release build, adding
up `i * x` over 100,000 integers (ns an item): index loop 2.6, `enumerate` 43; with a list
of strings 5 to 8 and 45; `xs[i] * ys[i]` 3, with `zip` 94. `for x in xs` with `inc(var i)` is
3.4. Each item is put in a record, which the loop takes apart at once, and in an `Option`.
Until this is better the loops that use `xs[i]` should stay. Two ways: the loop over these
two adapters on a `List` compiled directly, as a loop over a `List` is, or records that
don't leave the loop kept off the heap, which helps every iterator.
Done 2026-12-18: the general way, for every iterator. In a release build `next` gives the loop its item without an `Option`, and without a record if the loop uses only the item's fields (`for i, x in`, or `e.key` of one variable); a small `next` is compiled in the loop itself, and the iterator's fields are kept in slots. ns an item, integers: `enumerate` 42 to 4.1 and `zip` 91 to 7.2, next to 2.4 and 2.7 for the index loops; strings 44 to 6.5 and 90 to 10.7, next to 4.1 for the index loop over one list. A map's entries went from 25 to 5.0, a user's iterator from 20 to 2.8, `try for` from 35 to 3.0. Debug builds still call `next` and make its item. Case build.iterator-items; measurements in docs/compiler-notes.md.

### #228 `get` means five things

library · design · reported 2026-12-17, from the consistency study (an agent's review of the language)

§2.5 says "`get` is the operator `c[k]`", but in std `get` is also `Map`'s lookup giving an
`Option` (while `m[k]` panics, P0008), `Option`'s and `Result`'s panicking unwrap (P0005),
`Weak`'s lookup giving an `Option`, and `Curl.get`, an HTTP GET. For the main collection the
name and the operator disagree. To decide: a name for the panicking unwrap other than `get`
(it is written 807 times as `.get(`, so the change is mechanical but wide), and whether
`get(m, k)` and `m[k]` on a map should mean the same.

Decided with the user, 2026-12-17: since #226 `get` is no longer the indexing operator;
the panicking `get` of `Option` and `Result` becomes `value` (`o.value()`), so `get`
always means a lookup that may find nothing (`Map`, `SortedMap`, `Weak`). About 1,100
calls move; System's routine is plain Pasthon, so the seed reads the new name at once.
Done 2026-12-18: the panicking `get` of `Option` and `Result` is `value` (`o.value()`), in System and at its 1,008 uses in the repository; `get` is a lookup that may find nothing (`Map`, `SortedMap`, `Weak`). `docs/renames-v0.13.md` has it, and `tools/Rename.pst` tells the overloads of one name apart by the type of their first parameter (`Option.get`).

### #260 Warnings that point to the expression forms of `if`, `case` and `for`

tooling · request · reported 2026-12-18, by the user

The expression forms of `if`, `case` (§9.3) and `for` (§9.4) are neat, and AI doesn't use
them without a little motivation. So `pst check` warns where a statement could be one, with
a fix that rewrites it:

- `W0801`, in SPEC §9.3 since the first draft and never built (found under #238): a
  statement `if` or `case` whose every branch only assigns the same variable, to
  `x := if c then a else b`; where the `var` just above is only given its value there, to
  `let x := ...`.
- `W0806`, new: a `for` whose body only adds to a list that was made empty just before it
  (`var xs: List[T] := []`, then `add(var xs, e)`), to `let xs := for ... do e`, or `var` if
  the list changes later.

No warning where the rewrite would change what the program does (a branch or item that
reads the variable being built), drop a comment, or not fit in the line length. A loop
that leaves items out (`if c then add(...)`) waits for #256, which looks at how that is
written. std, lib, the compiler, tools and examples are rewritten by the fixes, and
docs/writing-pasthon.md shows the forms first.
Done 2026-12-18: W0801 (SPEC §9.3) and W0806 (§9.4), both with fixes, and no warning for a line of more than 100 columns, a value over several lines, more than one `else if`, a conditional, `for` expression or lambda as a branch of an `if` or a value of the loop, a filter in a loop in a loop, or a loop with `try` around another. std, lib, the compiler, tools, examples and tests/Run.pst are rewritten by the fixes, 178 places; 27 loops in compiler/ that leave items out wait for a release (#284). docs/writing-pasthon.md has the forms first. Case check.expression-forms.

### #242 Two loop variables only for map entries

language · design · reported 2026-12-17, from the minimalism study (an agent's review of the language, with counts over 239k lines: the ports, std, lib, compiler)

`for k, v in` takes only `Entry[K, V]`; `for i, x in enumerate(iter(xs))` and `for a, b in
zip(...)` are E0350, so `zip` has 0 uses, `enumerate` 1, `sum` 1, and `Indexed`, `ZipIter`
and `EnumerateIter` sit in System's namespace for nothing. Meanwhile 581 loops are
`for i := 0 to length(xs) - 1`, 476 of them using `xs[i]`. Either one rule (two loop
variables bind the two fields of a two-field item record), or remove the adapters.

Decided with the user, 2026-12-17: any number of loop variables. One binds the whole
item, as now; two or more bind the item record's fields in declaration order, their
count exactly the fields' (`_` skips one), so `Entry[K, V]` is the two-field case and
`enumerate` and `zip` work. Reordering two fields of one type swaps the variables: the
cost of binding by order, accepted.
Done 2026-12-18: two or more loop variables bind the fields of the item record in order (SPEC §4.14), in `for`, `try for` and every clause of a `for` expression, over C records too; a wrong number is E0350 with the field names, and a field private to another unit E0321, unless `_` skips it. Cases build.loop-fields and check.loop-fields. `enumerate` and `zip` are much slower than an index loop: #283.

### #280 `try case` with an arm that only gives `Ok(...)`

language · bug · reported 2026-12-18, by the agent that built #273

Under `try if` and `try case` each branch must give an `Option` or a `Result`, and a branch
that is `Ok(n)` gives only the variant `Ok`: E0505, with advice to put `try` in the other
branches. It is a natural thing to write, where one arm can't fail:

```pascal
let x := try case kind of
    Kind.Same: Ok(n)
    Kind.Half: half(n)
```

`Ok(n)` there should count as a `Result` that is good, and `Some(n)` as an `Option` with a
value, by the type the other branches give (#276 does so for an argument); `Err(e)` and
`None` likewise leave the function.
Done 2026-12-18: under `try if` and `try case`, `Ok(x)`, `Some(x)`, `Err(e)` and `None` are whole branches (SPEC §9.2), with the value type of the other branches, whichever comes first, and the error type of the function, so an `Err` of a variant of its union converts. A conditional of only `Err(e)` and `None` is E0805. Cases build.try-variant and check.try-variant.

### #236 Names that break §2.5

library · design · reported 2026-12-17, from the consistency study (an agent's review of the language)

What remains after #79 and #88:
- Changed copies named as verbs: `Strings.trim`, `replace`, `replaceFirst`;
  `System.concat`, `justify`; `Unicode.normalize`, `pad`, `fit`; `Url.resolve`;
  `Icu.maximize`. Next to `Paths.normalized`, `Paths.resolved` and others.
- Abbreviations: `Dir` (`listDir`, `makeDir`, `isDir`, `homeDir`), `Iter` (`ListIter`,
  `KeyIter`, beside `Iterator`), `Ptr[T]` beside `Pointer`, `Millis`/`Nanos` beside
  `milliseconds`, `wsRecv`, `queryParams`, `FileInfo`, `stdin`/`stdout`/`stderr`,
  `writeErr`; argument names `sub`, `pred`, `ext`.
- Acronyms not as words: `Math.isNaN`, `NormalForm = (NFC, NFD, NFKC, NFKD)`.
- Type names too general to stand alone, as the rule itself says (`Terminal.Attribute` is
  its example): `Color`, `Style`, `Size`, `Stream`, `Key`, `Net.Address`, `Connection`,
  `Reflect.Value`, `Kind`, `Tag`, `Curl.Request`, `Response`, `Header`, `Pcre2.Match`,
  `Group`, `Flag`; `Text` in Xml, Gumbo and Md4c; `Element`, `Node` in Xml and Gumbo.
- Variant prefixes of a letter (`JNull`, `TString`, `VBoolean`) and of a word (`SqlNull`,
  `XmlEvent`, `MvtPoint`).
- One concept, several names: `FileKind (RegularFile, Directory, SymbolicLink, Other)`
  against `ArchiveEntryKind (File, Directory, Symlink, Other)`; `Reflect.Kind (RecordKind,
  ...)` against `PasthonSource.TypeKind (Record, ...)`; `Math.power` against
  `Numbers.pow`; a writer's text as `written`, `toBytes`, `contents`, `text`;
  `Json.field(): JValue` against `Toml.field(): Option[TValue]`; `Json.Member`,
  `Toml.TEntry`, `System.Entry`.
- Conversion prefixes `of…`, `from…`, `to…`, `as…`, `…Text`, `…Hex` without a rule;
  `C.fromCBytes` with `C.bytesFromC`; `Strings.fromBytes` (replaces bad UTF-8) against
  `Encoding.fromUtf8` (gives `Err`).
- Homes: `min`, `max` in System, `abs` in Math; `Zone` in Time, `zone(name)` in Clock.
- §2.5 doesn't say that acquiring a resource is a verb (`open`, `connect`, `compile`).

Decided with the user, 2026-12-17, point by point:
- The opposite of the first bullet: a routine that gives a changed copy is named as a verb,
  as a change in place is (`normalize(path)`, `trim(s)`); a function's result can't be
  ignored (E0502), so the assignment shows where the result goes. §2.5 is rewritten so.
  Renamed: `Paths.normalized` and `resolved`, `Numbers.normalized` and `rescaled`,
  `Time.normalized`, `PasthonSource.wrapped` and `formatted` (to `normalize`, `resolve`,
  `rescale`, `wrap`, `format`). `Strings.repeated` stays (`repeat` is a keyword).
  Overloads differing only by `var` are E0510 now; should a copy and a change in place ever
  share a verb, the call's `var` could choose between them (not needed yet).
- Abbreviations written out: `Dir` → `Directory` (`listDirectory`, `makeDirectory`,
  `isDirectory`, `homeDirectory`, …), `Iter` → `Iterator` in type names, `Millis`/`Nanos`
  → `Milliseconds`/`Nanoseconds`, `wsRecv` → `wsReceive`, `queryParams` →
  `queryParameters`, `writeErr` → `writeError`, argument names `sub`, `pred`, `ext` →
  `part`, `predicate`, `extension`. Kept: `stdin`/`stdout`/`stderr`, `FileInfo`, `Ptr[T]`.
- Acronyms stay written as words (§2.5 unchanged; all caps was considered and turned
  down): `Math.isNaN` → `isNan`, `NormalForm` → `(Nfc, Nfd, Nfkc, Nfkd)`.
- General type names take their unit's subject, as §2.5 asks: Terminal's `Attribute`,
  `Color`, `Style`, `Size`, `Stream`, `Key` → `Terminal…`; Net's `Address`, `Connection` →
  `Net…`; Reflect's `Value`, `Kind`, `Tag` → `Reflect…`; Curl's `Request`, `Response`,
  `Header` → `Curl…`; Xml's, Gumbo's and Md4c's `Text`, `Element`, `Node` → `Xml…`,
  `Html…`, `Markdown…`. Pcre2 takes its own name, leaving the plain names to a regex unit
  in std one day: `Pcre2Regex`, `Pcre2Match`, `Pcre2Group`, `Pcre2Flag`.
- A union and its variants carry their subject as a word, not a letter: `JValue = JNull |
  JString | …` → `JsonValue = JsonNull | JsonString | …`; Toml's `TValue`, `TString` →
  `TomlValue`, `TomlString`; Reflect's `Value`, `VBoolean` → `ReflectValue`,
  `ReflectBoolean`; and wherever else a letter prefix appears.
- One concept, one name: `ArchiveEntryKind` takes `FileKind`'s member names
  (`RegularFile`, `SymbolicLink`); Reflect's kind (`ReflectKind`) drops "Kind" from its
  members (`Record`, …) as PasthonSource's `TypeKind` has; `Numbers.pow`, `powMod` →
  `power`, `powerModulo` as `Math.power`; what a writer holds is named after the part,
  `text(w)` for text and `bytes(w)` for bytes (Xml's `written`, Binary's `toBytes`,
  Streams' `contents`); `Json.field` gives an `Option` as Toml's does; `Json.Member` and
  `Toml.TEntry` → `JsonMember`, `TomlMember`.
- Conversions: `toX(v)` turns `v` into an `X` (`toString`, `toHex`, `toBytes`); `ofX(…)`
  makes the unit's type from an `X` (`ofSeconds(90)`, `ofUtf8(bytes)`); `parseX(s)` reads
  text and can fail. `from…` becomes `of…`, `…Text` and `…Hex` become `to…`, and `as…`
  goes (`is` reads a variant): `C.fromCBytes`/`bytesFromC` → `ofCBytes`/`toCBytes`.
  §2.5 states the rule.
- `abs` moves into System beside `min` and `max`. `zone(name)` stays in `Clock`: `Time` is
  pure computation, `Clock` reads the system (its zone database).
- §2.5 adds: a routine that acquires a resource (a file, a connection, a compiled pattern)
  is named by the act, as a verb: `open(path)`, `connect(address)`, `compile(pattern)`.
Done 2026-12-18: 152 names in std and lib renamed by the points above, and §2.5 rewritten; `abs` is in `System`, `Json.field` gives an `Option`, and `Json`'s, `Toml`'s and `Sqlite`'s `as…` are gone. `tools/Rename.pst` applies a table of renames to a program by what `pst index` of the compiler before them says each name means. The names that the compiler knows itself keep their old ones inside std until the next release (#281). What the rules don't decide is #282.

### #261 `return` in an arm of a `case` expression

language · request · reported 2026-12-18, by the user, while writing widgetlink's protoc plugin (#142)

A `case` expression's arm is an expression, so it can't `return`: `E0040` (expected an
expression, found 'return'), and without that arm `E0602`. Taking the value out of a
`Result` whose error isn't the routine's own type then needs a `var` and a statement
`case`:

```pascal
var runtime: Option[String] := None
case runtimeOf(request.parameter) of
    Ok(r): runtime := r
    Err(e): return CodeGeneratorResponse(error: Some(e))
```

`try` doesn't help: the routine gives a `CodeGeneratorResponse`, not a `Result`. Asked
for: `return` (and `break`, `continue`, `panic`) as an arm of a `case` or a branch of an
`if` expression, of a type that fits any other, as Rust's `let r = match ... { Err(e) =>
return ... }`:

```pascal
let runtime := case runtimeOf(request.parameter) of
    Ok(r): r
    Err(e): return CodeGeneratorResponse(error: Some(e))
```

Decided with the user, 2026-12-18: an arm of a `case` expression or a branch of an `if`
expression may be `return ...`, `continue` or `break` instead of a value, with the meaning
the statement has:
- only as the whole arm or branch, never as an operand or argument;
- only where the expression is the whole right side of `let`, `var` or `:=`, or of a
  `return`; not in a `for` expression's value, where `break` and `continue` go (#256);
- at least one arm gives a value, and the arms that do give the type.
Counted in std, lib, the compiler, tools and the ports: 28 times a `var` with a dummy
value and a `case` whose other arm returns, 2 times one that continues.
Done 2026-12-18: `return`, `continue` and `break` as branches (SPEC §9.3), also in
parentheses, after `try` and in a conditional that is a branch itself. E0805 is now any
conditional without a value; elsewhere such a branch is E0040. Cases
build.leaving-branches, check.leaving-branches, fmt.leaving-branches and
ast.leaving-branches. The compiler and std follow with #278.

### #273 `try if` and `try case`

language · design · requested 2026-12-18, by the user, while deciding #261

With `try for` (#269) the question came what `try` before an `if` or `case` would do.
`try (if c then f(a) else g(a))` works; without the parentheses it is E0803, and `try
case` is E0804 in any form, so each arm needs its own `try`.

Decided with the user, 2026-12-18:

```pascal
let x := try if n < 5 then half(n) else third(n)
let y := try case kind of
    Kind.Half: half(n)
    Kind.Third: third(n)
```

- `try` is the ordinary `try` (§9.2), over the value of the branch or arm chosen; no
  parentheses are needed where the `try` is the whole right side of `let`, `var` or `:=`,
  or of a `return`, as for a `case` expression.
- Only before the expression forms: a block of statements has no value, and `try` before
  one is an error. `try` in single arms stays.
- The arms' types follow §9.3's rule, and #261's `return`, `continue` and `break` arms may
  stand beside them.
Done 2026-12-18: `try if` and `try case` as the right side of `:=`, `var`, `let` and
`return` (SPEC §9.2). Each branch is tried by itself, so they can fail with different
errors (#274), also in `try (if ...)`. Before a statement `try` is E0047. Every branch
must give an Option or a Result: `Same: Ok(n)` gives an `Ok`, and is E0505. Cases
build.try-if, check.try-if, fmt.try-if and ast.try-if.

### #274 `try` doesn't convert an error to the function's union of errors

language · design · requested 2026-12-18, by the user, while deciding #273

With `LoadError = NotFound | Broken`, a function that gives `Result[Integer, LoadError]`
can't `try find(n)`, which gives `Result[Integer, NotFound]`: E0505, though a `NotFound`
converts to a `LoadError` anywhere else (§4.7). So arms or steps that fail in different
ways can't be combined with `try`; a `case` per call rewraps each error. To be discussed
with the user.

Decided with the user, 2026-12-18: `try` converts the error to the error type of the
function's `Result` when that is a union which has it as a variant, as §4.7 does
elsewhere; so with `try if` and `try case` (#273), arms may fail with different errors.
- The union is the one the function's head names; the compiler makes none by itself.
- Only the error converts: the arms' good values are of one type.
- Without `try`, arms of different `Result` types stay an error (E0802), and an error that
  isn't in the union stays E0505, naming the variant that is missing.
Done 2026-12-18: `try` and `try for` convert the error to the function's union (SPEC §9.2);
E0505 says which error isn't a variant of it. Cases build.try-union and check.try-union.

### #276 An `if` or `case` expression inside `Ok(...)` doesn't get its expected type

language · bug · reported 2026-12-18, by me, testing #269

In a function that gives `Result[Option[String], String]`,
`return Ok(if n < 5 then Some("a{n}") else None)` is E0802 ("this branch is None, but the
first is Some[String]"), while `return if n < 5 then Some("a{n}") else None` works where an
`Option[String]` is returned. The argument's expected type, `Option[String]`, follows from
the function's result as it does for `Ok([])`, and should reach the branches. It is the
shape a `next` that can fail gives (#269).
Done 2026-12-18: an argument with branches that don't agree by themselves is typed by its
parameter, whose type may come from what is expected of the call: in `Ok`, `Err`, `Some`,
records, nested and overloaded calls, list and map literals and lambda bodies. A number in
a branch takes the expected integer type too (`Ok(if c then 1 else 2)` as a
`Result[Byte, E]`). Cases build.branch-types and check.branch-types.

### #230 The collections offer uneven routines

library · design · reported 2026-12-17, from the consistency study (an agent's review of the language)

- `SortedMap` has `keys`, `values`, `first`, `last`; `Map` has none of them.
- `SortedSet` has `toList`; `Set` hasn't.
- `Deque` has `first`/`last`; `List` has neither.
- `for x in arr` and `for c in s` work, `x in arr` and `c in s` are E0305, whose message
  ("needs a Set, List or Map") also leaves out `BitSet` and records with `contains`.
- `for` takes a collection, a routine over an iterator doesn't: `count([1, 2])` is E0700 "no
  visible function 'next' takes List[Integer]", with no hint to write `iter(xs)`.
- Plural nouns give a `List` (`lines`, `bytes`, `keys`, `names`, `graphemes`) or an iterator
  (`chars`, `entries`), with no rule saying which.

Decided with the user, 2026-12-17: the gaps are filled (`Map` gets `keys` and `values`,
`Set` `toList`, `List` `first` and `last`, `x in arr` works on an `Array`, `count(xs)`
hints at `iter(xs)`), and the shared shapes become traits in std (such as `Sequence[T]`:
`length`, `first`, `last`, `elementAt`; a keyed one: `keys`, `values`, `get`), with a std
test that uses every collection with them, so a missing or misnamed routine stops it
compiling. Which routines each trait holds is settled while writing. Whether a plural
name gives a list or an iterator is asked separately.
The user, on plural names: a plural name gives more than one thing, in whatever type is
most efficient for it (a `List` or an iterator); no rule ties the name to the type, and
`chars` and `entries` stay iterators.
Done 2026-12-18: `List` and `Array` have `first`, `last` and `elementAt`, `Map` `keys` and `values` (the map's
own lists, uncopied, unless a removed entry is still in them), `Set` and `BitSet` `toList`
and `contains`; `x in a` works on an `Array`, and E0305 names all that `in` takes. A
collection given for an iterator gets "write 'iter(xs)'" with a fix (E0700, E0511), where
that would compile. The traits are in `Collections`: `Collection`, `Iterable`, `Sequence`,
`Keyed` and `Distinct`, and its test "every collection has what the traits ask" holds each
collection to them. Found on the way: a bound's member that the compiler provides for the
type (`length` of a `List`, `inc`) was E0990; it works now. What a generic over a
collection still can't write is #277.

### #239 Failure reported in other ways than §2.5 says

library · design · reported 2026-12-17, from the consistency study (an agent's review of the language)

- `Option` where §2.5 asks for `Result`: `IO.readln()` and `IO.read(count)` (end of input
  and a read error are the same `None`), `Icu.parseNumber`, `Terminal.readKey`.
- `Boolean` for success: `Curl.cancel`, `pause`, `wsSend`, `setCookieList`.
- Sentinels: `timeout: Integer := -1` (Net, Terminal), `maxSize := 0` (Zlib, LibArchive),
  beside `Option` parameters elsewhere.
- Nesting: `Result[Option[T], String]` (Csv `next`, Sqlite `step`, `nextEntry`; forced by
  `Iterator`) against `Option[Result[T, String]]` (`LibArchive.next`, `OAuth2.redirected`).

Decided with the user, 2026-12-17: `IO.readln` and `read` give `Result[Option[String],
String]` (`Ok(None)` at the end, `Err` on an error); `Icu.parseNumber` and
`Terminal.readKey` a `Result` with the reason; Curl's `cancel`, `pause`, `wsSend`,
`setCookieList` `Result[Done, String]`; `-1` and `0` meaning "none" become `Option`
parameters defaulting to `None`; `Option[Result[…]]` becomes `Result[Option[…]]`, as
iterators have it.

2026-12-18: done but for one part. `IO.readln`, `IO.read`, `Icu.parseNumber`,
`Terminal.readKey` (`Result[Option[Key], String]`: `Ok(None)` is the timeout) and Curl's
`cancel`, `pause`, `wsSend`, `setCookieList` (and `feed`, which was alike) give a `Result`;
"none" is `None` for the timeouts of Net, Terminal, `Processes.run` and Curl's `Request`
(with its speed limits), Zlib's and LibArchive's `maxSize`, LibArchive's `mtime`, Icu's
`maxSignificantDigits`, Display's totals and `width`, Cairo's `rgb` and Gtk's `scroller`
height; `OAuth2.redirected` and `poll` and `GeoClue.result` give `Result[Option[…]]`.
Left, for the user: `LibArchive.next` still gives `Option[Result[ArchiveEntry, String]]`.
It is an `Iterator`'s `next`, which must give an `Option` (§4.14), so with the other
nesting `for e in entries(r)` no longer compiles; `nextEntry` already gives
`Result[Option[ArchiveEntry], String]`. Either `next` stays, or it and `entries` go.

Decided with the user, 2026-12-18: `LibArchive.next` follows the rule too, and gives
`Result[Option[ArchiveEntry], String]`; `try for` (#269) loops over it. This closes with
#269.
Done 2026-12-18: `LibArchive.next` gives `Result[Option[ArchiveEntry], String]`, and
`try for` (#269) goes over `entries(r)` and over Csv's `csvReader(text)`. Case
build.try-for-libs.

### #269 `try for`: a loop over something that can fail

language · design · requested 2026-12-18, by the user, while deciding #239

A `for` takes an iterator whose `next` gives an `Option` (§4.14). One whose items can fail
to be read gives `Result[Option[T], E]` by §2.5's rule, as the CSV reader's `next` does,
and can't be looped over; `LibArchive.next` turned the two round so that it could.

Decided with the user, 2026-12-18 (`try for` is the user's form):

```pascal
try for e in entries(r) do
    writeln(e.name)

let names := try for e in entries(r) do e.name   { List[String] }
let result := for e in entries(r) do e.name      { Result[List[String], String] }
```

- A `for` over an iterator whose `next` gives `Result[Option[T], E]` gives a `Result`: the
  loop variable is a `T`, `Ok(None)` ends the loop, and an `Err` ends it with that `Err`.
  The expression gives `Result[List[U], E]`; the statement's value is only whether it
  failed. Other loops stay as they are.
- `try` before it is the ordinary `try` (§9.2): it returns the `Err` from the function.
- As a statement such a loop needs `try`; without it, it is an ignored `Result`, an error
  with a fix that adds `try`. `try` before a loop that can't fail is an error.
- `try` covers only getting the next item: what can fail in the body needs its own `try`.
- With several clauses, the `for` can fail if any of its iterators can; their error types
  must be the same.
- `LibArchive.next` gives `Result[Option[ArchiveEntry], String]`, and `Csv`'s reader works
  in a `for`.
Done 2026-12-18: an iterator that can fail is one of System's `FallibleIterator[T, E]`
(`next(var this): Result[Option[T], E]`), of itself or by `iter` or `entries`. `try for`
without need is `E0505`, a loop without it `E0502`, both with a fix; clauses that fail with
different types are `E0834`. In a program's body, where `try` can't be used, the `for`
expression gives the `Result`. Case build.try-for.

### #256 Re-evaluate: `if` inside a `for` expression

language · design · reported 2026-12-17, by the user, while deciding #243

Inside a `for` expression an `if` needs `else` (E0801), and `else continue` leaves the
item out: `for p in people do if p.age >= 18 then p.name else continue` (§9.4). Elsewhere
an `if` without `else` gives an `Option` (§9.3, kept by #243). So the same form is an
error in one place and a value in another, and leaving an item out is spelt with a
statement word inside an expression. To look at: whether an `if` without `else` there
should leave the item out (the filter it reads as), whether `else continue` then goes,
how `break` there fits (#244 found it unused), and how other languages filter in their
comprehensions (Haskell's guards, Scala's `for … if …`, Kotlin's `filter`).

Decided with the user, 2026-12-18: an `if` without `else` as the value of a `for`
expression leaves the item out when its condition is false (E0801 today):
`for p in people do if p.age >= 18 then p.name`. Elsewhere such an `if` still gives an
`Option` (#243); a list of `Option`s writes `else None`. `else continue` gets a warning
with a fix now, and goes after a release. #260's W0806 can then rewrite loops that leave
items out too.

And `break` goes there too (decided with the user, 2026-12-18), at once, as nothing uses
it: a list that stops early is written as a loop, or takes a known number of items with
`take`. `break` and `continue` in loops stay.
Done 2026-12-18: an `if` without `else` as the value of a `for` expression leaves the item out, and so does one in a branch of it (`if a then if b then x`), an `else if` chain without a last `else`, and one in parentheses there; E0801 is gone. `continue` there has warning W0807, with a fix that drops `else continue` or turns the condition round (`then continue else e`). `break` there is E0040. The compiler, std, lib, tools and examples had one `else continue`, in a test of `System`, which gives those items an `else` value now, so nothing in the repository warns. The end of `continue` there is #275. Cases build.for-left-out, check.for-continue.

### #263 A union's `case` labels are ambiguous between units

language · design · high priority · reported 2026-12-18, by the DiD session (did #94)

In a `case` over a union whose type is known, a label is still looked up among all used
units: with `uses Xml` beside a unit declaring `Entity = Node | Other`, `Node(n)` in a
`case` over an `Entity` is E0110 (and E0602 with it). An enum's labels are found in the
matched type (SPEC §5.2's bare `Red:`). did's suggestions, any of which would do: find
union labels in the matched type; a `uses` of only some names; or an escape for XML text
in std, so that did needs no Xml there. #236 takes one cause away (`Xml`'s own variants
get a prefix), not the rule. To be discussed with the user.

A label can't be qualified at all: `Shapes.Node(n)` in a `case` or after `is` is E0603
("labels over Entity must be names"), though E0110 says to qualify it.

Decided with the user, 2026-12-18, both:
- a label in `case` or after `is` is looked up first among the variants of the type being
  matched, as an enum's labels are, so `Node(n)` over an `Entity` isn't ambiguous and a
  new `uses` can't break it;
- a label may be qualified by its unit, `Xml.Node(n)`, which a union holding two variants
  of one name (`Xml.Node | Shapes.Node`) needs: there the plain name is ambiguous.
Done 2026-12-18: the type checker looks up a label without a unit among the matched union's variants, then as an alias of one (`bareVariant`); E0110, with fixes that qualify it, where two variants have its name. A label may name the variant's unit, or the own unit's name in the unit that declares it. Completion offers the matched type's variants and members where a label is typed. E0020's fixes are now made after type checking, as that is where labels are resolved. Cases build.union-labels, check.union-labels, query.union-labels, lsp.union-labels.

### #231 Misuse of std panics differently per build

language · design · reported 2026-12-17, from the consistency study (an agent's review of the language)

A built-in check panics the same in every build (`5 div 0` is P0004). Std's preconditions
are `requires` (58 of them), which release builds drop (§1.4), so a misuse then fails
somewhere else, by accident: `Numbers.quotient(bigInt(5), bigInt(0))` is P0010 in debug and
`P0001 index out of bounds at Numbers.pst:187` in release. Also: P0003 is debug-only for
subranges and `inc`, but `Color(i)` panics with it in every build; `removeLast` on an empty
list reports P0001. Direction the study gives: `assert` (kept in release) for the
preconditions of exported std routines.

The user, 2026-12-17: the choice is per check, by whether its failure tends to show up
only in release builds. The debug build is there to see that a program is well made; the
release build should run fast. So a check against a mistake in how the program is written
stays `requires` (debug only: testing finds it); a check against what the data in use
brings (a divisor, a size read from input) is `assert`, active in every build. Std's 58
`requires` are gone through one by one with that test; a `requires` that stays may fail
otherwise in release, which is still a panic (bounds stay checked), never undefined.
Done 2026-12-18: 48 of the 114 `requires` in std and lib are `assert`s now, two of them in
part, as the data can break them or `unsafe` code relies on them: a divisor, a date, a count or width, a `find`
start, the most bytes to read. The others, on how the program is written, stay `requires`
(`Args`, a widget of the wrong kind, a use after `close`). SPEC §6.5 and
docs/writing-pasthon.md have the rule. A `find` costs 4 ns more in a release build, a
`localDate` 5 ns.

### #271 Gtk: what widgetlink's display server misses

library · request · reported 2026-12-18, by the user, while writing widgetlink's display server

Widgetlink's display server (`~/dev/widgetlink-pasthon`, `pasthon/displayserver/`) shows
an application's buttons and labels on a `board`, each at the bounds the application
gives. It works, but:

- A button's `Click` has no position: `x` and `y` are 0. Widgetlink's `MouseClicked`
  gives where in the button the user clicked (the Java test app shows it). `onClicked`
  already has the event GTK is handling (`gtkGetCurrentEvent`, for `pointerType`); its
  `x`, `y` are where in the widget's window the button went up.
- `text(ui, widget)` reads an entry, combo box or text area, and gives "" for a label
  or a button, though `setText` sets theirs. A test can't check what a label shows.
- A label's text is always at the left (`gtkLabelSetXalign(l, 0.0)`). Widgetlink centres
  it in its bounds. Asked for: an alignment, as `label(ui, text, align := Align.Start)`
  or `setAlignment(ui, label, ...)`, `Start`, `Center`, `End`.
- No beep: widgetlink's `BeepCommand` (`gdk_display_beep`, or `gtk_widget_error_bell`).
Done 2026-12-18: a `Click` has `x` and `y`, from the button's top left corner (0 when a key
or `simulateClick(ui, widget)` pressed it), and `simulateClick(ui, button, x, y)` clicks
there in a test. `text` reads what `setText` sets: also labels (without markup), buttons,
toggles and window titles. `setAlignment(ui, label, Align.Center)` stands a label's text
at the `Start`, `Center` or `End` of its width, and `beep(ui)` beeps.

### #257 Enums with fields: the implementation's own choices, reviewed

language · request · reported 2026-12-17, by the user, reviewing what #217's
implementation decided without them

Decided one by one:
1. A field's value is anything a `const` may be, through the same evaluator, real
   arithmetic included (the implementation took only a literal for a `Real`); anything
   else is the error a `const` gives.
2. A field satisfies a trait's field only where it is visible (exported, or inside its
   own unit), for records and enums alike. Records don't check this today: a private
   field of `Shapes.Box` is read from another unit through a trait (a bug, found while
   reviewing; a test program printed the field's value).
3. E0822's seven meanings each get their own code (#237: one meaning a code), reusing an
   existing code where the mistake is the same elsewhere (a value not known when
   compiling is what a `const` gives).
4. Platform files agree on an enum's members and exported fields (name and type); its
   private fields may differ, as a record's do.
5. `pst index` gives a member's `values` as it writes them; a field's `default` stays with
   the field, and a reader combines the two (the index reports what a declaration says).

Settled by other decisions: a value without its field name goes (#234), and
`{ end enum T }` with all end markers (#235).

2026-12-18: points 2 to 5 are done. Of point 1, arithmetic on reals and comparisons are:
a field takes every value that a constant computes where it is used (a literal, a name,
arithmetic on those). Left to decide: a constant may also be a call, text with
placeholders or a conversion (`Int32(5)`), which §5.1 builds when it is first used, and a
`const` gives no error for a value that isn't known when compiling. A field's values are
a table in read-only data, and `Status.Error.code` is a `case` label and a directive's
argument (#217), so these are `E0817` for now.

Decided with the user, 2026-12-18, on point 1: a field's value may also be a conversion
the compiler can work out, such as `Int32(5)` or `Byte(255)`; one that doesn't fit its
type is an error. Calls and text with placeholders stay E0817, since the value must be
known when compiling (#268 looks at whether that limit has to be there).

Done 2026-12-18, the rest of point 1: a field's value may be a conversion, between integer types and reals, to and from a `Char`'s code point and an enum member's place, of any value the compiler knows. A value that doesn't fit its type is `E0300`, also one that arithmetic gives (`Int32(2000000000) * 4`), which was cut to the field's size in silence; whole arithmetic is now done in the operands' type, `UInt64` included. Calls and text with placeholders are `E0817` (#268). Cases build.enum-fields and check.enum-fields.

### #265 Gtk: `iconLink` with a picture from a file

library · request · high priority · reported 2026-12-18, by the DiD session (did #151)

`Gtk.iconLink(ui, icon, uri, tooltip)` takes a theme icon's name only. did needs a link
that shows a picture file (a `Path`), for osm-community-index's logos.

Done 2026-12-18: `imageLink(ui, path, size, uri, tooltip)`, a routine of its own rather than an overload of `iconLink`: the library calls a theme's picture an icon (`themeIcon`) and one from a file an image (`image(ui, path, size)`), and a file's picture needs its size. A file that can't be read gives an empty picture, as `image` does, and the link still works.

### #264 `Url` doesn't encode form data as WHATWG says

library · bug · high priority · reported 2026-12-18, by the DiD session (did #113)

`Url.buildQuery` says it encodes "as HTML forms do", but keeps `~` and encodes `*`
(`encodeForm`, std/Url.pst). WHATWG's `application/x-www-form-urlencoded` percent-encode
set is the opposite: `*`, `-`, `.`, `_` and ASCII letters and digits stay, all else is
encoded, so `~` becomes `%7E`.

Done 2026-12-18: `buildQuery` leaves only ASCII letters and digits, `*`, `-`, `.` and `_` as they are, as the URL Standard's set says (read at url.spec.whatwg.org and cited), so `~` is `%7E`. `Url.withQuery` and `OAuth2` (the authorization address and its forms) use it: OAuth 2.0 asks for this very encoding (RFC 6749 appendix B). Nothing in std or lib needs RFC 3986's for a query; the doc comment says that OAuth 1.0 signatures do.

### #266 An unknown unit in a qualified type gives no error of its own

diagnostics · bug · high priority · reported 2026-12-18, by the DiD session

`procedure f(r: Regex.Regex, s: String)` without a unit `Regex` gives only E0510 at a
later `find(r, s)` ("ambiguous"), far from the cause. The type itself should get the error
that the unit is unknown, with the unit that has a type `Regex` as a hint, and what
follows from it should stay silent.

Done 2026-12-18: the cause was that `Regex` is also a type there (of `Pcre2`), so the name was known and nothing was said. A qualifier that is no unit in use is now `E0100` "unknown unit 'Regex'; 'Regex' is in unit Pcre2" in a type, a bound or a directive, with a fix; a unit that is there but not in `uses`, or one that only a used unit uses, is named too, and `Enum.Member` as a type is `E0304`. For values and calls the `E0100` or `E0306` gets the same hint. A call with an argument in error no longer gives `E0510`, `E0511` or `E0530` for it, and its result is unknown, so nothing after it is an error for that reason. Case check.unknown-unit.

### #250 `name "sym"` as a directive

language · design · low priority · reported 2026-12-17, from the study of what could be directives (an agent)

An external routine's C name is a trailing `name "sym"`, the only contextual keyword after
a declaration (§10.1). As a directive, `symbol("_exit") procedure exitNow(code: CInt)`, it
would be uniform; but it has 721 uses and the seed needs two releases. Only if external
syntax is reopened.

Decided with the user, 2026-12-17 ("releases are cheap"): it becomes a directive declared
in System, `symbol("SDL_Init") function sdlInit(flags: CUInt): CInt`, and the trailing
`name "…"` and its contextual keyword go. In two steps under the seed rule: the directive
first, beside the old form, in a release; then the 721 uses move and the old form is an
error.
Done 2026-12-18, the first step: `symbol(name: String)` is declared in `System` beside the other directives and recognised by that declaration. It goes on external routines only (an `external` block declares no variables or constants), takes a constant as well as a literal, and `pst index` gives its value as `"cName"`. Elsewhere, or beside `name "…"`, it is E0816. `name "…"` works as before. Moving the uses and the end of `name` are #270. Case build.c-symbol.

### #262 `pst check PATH -r` checks shared units once per file

tooling · bug · high priority · reported 2026-12-18, by me, checking did after #239

`pst check PATH [-r]` (#237) loads and checks the whole program again for each file:
`pst check did/src -r` (379 files) was stopped after 5 minutes, while `pst check
did/src/Did.pst`, which checks every unit did uses, takes 7 seconds. Each unit should be
loaded and checked once for the whole run, with the same diagnostics as now. `pst test
PATH -r` builds a program per file; if its checking can share the same way, that too.
Done 2026-12-18: the files of one `pst check` share a checker (`checkNext` in `Typecheck`, `resolveInto` in `Resolve`): each loads, resolves and checks only the units that the ones before it did not. Units are shared while every unit name a unit uses stands for the file it would in a check of that unit alone; when one does not (two directories with a unit `Utils`, a program that gives a unit another source), the run starts anew from that file. There is a checker per target, and a program leaves it after its check. The language server and the MCP server kept nothing between requests; the MCP check of a directory now shares too, and so does `pst test`, which keeps the checked units for the code generator. Release builds, seconds and peak memory:

| | before | after |
|---|---|---|
| `check std -r` | 6.9 s, 42 MB | 0.9 s, 96 MB |
| `check lib -r` | 10.3 s, 64 MB | 1.3 s, 136 MB |
| `check compiler -r` | 16.0 s, 187 MB | 1.3 s, 156 MB |
| `check tests -r` | 94 s, 46 MB | 6.5 s, 70 MB |
| `check did/src -r` (379 files) | over 5 min | 7.0 s, 465 MB |
| `test std -r` | 19.2 s, 44 MB | 5.7 s, 114 MB |
| `test lib -r` | 39.9 s, 94 MB | 12.6 s, 166 MB |

The output is the same, except that "unit not found" (E0102) always says where was looked; before, the second place that named the unit got a shorter message. Cases cli.check-shared and check.repo, which checks whole directories now.

### #244 Small features nobody uses

language · design · reported 2026-12-17, from the minimalism study (an agent's review of the language, with counts over 239k lines: the ports, std, lib, compiler)

`break` in a `for` expression (0), `defer`'s block form (0 of 45), `_name` discards (1),
`This` (0), `Real64` (only `Real = Real64`), `UInt8` beside `Byte` (14 against 1,790).

Decided with the user, 2026-12-17, one by one: `defer`'s block form stays.
`_name` discards go; `_` alone is the discard.
`This` stays: no trait could require an operation between two values of one type without
it (#230's traits will likely use it).
`Real64` and `UInt8` stay, as the sized family C bindings use (#253 declares them);
`break` in a `for` expression is #256's.

Done 2026-12-18: `_name` is an error (`E0006`, with a fix to `_`); `_` alone is the
discard. The rest stays or is another issue's, as decided above.

### #241 Subranges: unused

language · design · reported 2026-12-17, from the minimalism study (an agent's review of the language, with counts over 239k lines: the ports, std, lib, compiler)

No subrange is declared in 239k lines; `BitSet` is used over enums and `Byte` only. They cost
44 compiler lines, a run-time check (P0003, see #231), and rows in the `Ordinal`,
`Printable`, `BitSet` and `inc` rules. Wirth dropped them from Modula-2 to Oberon. Nothing
breaks; no seed cost.

Decided with the user, 2026-12-17: subranges go (with their run-time check and their
rows in the `Ordinal`, `Printable`, `BitSet` and `inc` rules; PasthonSource's
`TypeKind.Subrange` and the index's `"subrange"` with them). Ranges in `BitSet` literals
stay.

Done 2026-12-18: gone, with `TypeKind.Subrange` and the index's `"subrange"`. `P0003`
stays for `inc`/`dec` past the ends of an enum or `Boolean`, and now says which
(`'inc' past the ends of Color`), and for `Color(i)` without a member at `i`.

### #240 `ensures`, `old` and `result`: unused

language · design · reported 2026-12-17, from the minimalism study (an agent's review of the language, with counts over 239k lines: the ports, std, lib, compiler)

`ensures` 0 uses, `old(` 0; `requires` 114, nearly all in std and lib. They cost a keyword,
two contextual words, E0342 (a parameter `ensures` names can't change, which touches #31's
value parameters) and P0011. `assert` before `return` covers the rare case. Removing them
changes §1's principle 5, breaks nothing, and costs the seed nothing. See also #231.

Decided with the user, 2026-12-17: `ensures`, `old` and `result` go (with E0342 and
P0011; `ensures` stops being a keyword), `requires` stays (#231). §1's principle 5 is
reworded; an `assert` before `return` checks a result where one is wanted.

Done 2026-12-18: `ensures`, `old(...)`, `result`, `E0342` and `P0011` are gone, with
`"ensures"` in `pst index`; the three words are ordinary names. A value parameter may
always be changed. §6.5 describes `requires`, and an `assert` before the `return`.

### #235 End markers: unused, and a misspelt one passes silently

language · design · reported 2026-12-17, from the minimalism study (an agent's review of the language, with counts over 239k lines: the ports, std, lib, compiler); and the consistency study

End markers (§2.4) appear 0 times in 239k lines outside `tests/`. They cost 77 compiler
lines, E0010 and an exception in the indentation rule (§2.2). And only a known form is
checked: `{ end recrod P }`, `{ end enum Color }` and `{ end type }` pass as comments; §2.4's
table also lacks `wrapper`. Either remove them (nothing breaks, no seed cost; #217 item 2
would drop its `{ end enum T }`), or make any `{ end <word> ... }` alone on a line that isn't a
valid marker E0010.

Decided with the user, 2026-12-17: removed. They came with the first draft, to give back
a checked `end` for long blocks so that a line moved a level in or out is caught; but no
code uses them, the AI-written code they were for included. Such a comment becomes an
ordinary comment; E0010, the lexer's handling and §2.4 go, and #217's `{ end enum T }`
with them.
And a rule with it (the user): the compiler never interprets a comment, for any reason;
SPEC says so where comments are described (§2.3).

Done 2026-12-18: end markers and `E0010` are gone; a `{ end ... }` comment is a comment like
any other, and takes no part in the indentation. SPEC §2.3 says that the compiler never
interprets a comment, and §2.4 is now "Doc comments".

### #248 Text built by appending

docs · request · reported 2026-12-17, from the minimalism study (an agent's review of the language, with counts over 239k lines: the ports, std, lib, compiler)

`s := "{s}…"` occurs 215 times (61 in the compiler). The SPEC doesn't say whether appending
this way is linear or copies each time. A sentence, or a lint pointing to a builder.

Decided with the user, 2026-12-17: measure it; if appending copies the text each time,
the compiler appends in place when the variable holds the only reference to its text;
SPEC states the guarantee. No builder is pointed to.

Done 2026-12-18: appending copied the whole text each time. Measured in a release build, `s := "{s}{piece}"` n times, against a buffer in C that doubles (gcc -O1), in ms:

| piece | n | before | after | C |
|---|---|---|---|---|
| 1 byte | 40 000 | 29 | 0 | 0 |
| 1 byte | 10 000 000 | - | 193 | 77 |
| 10 bytes | 40 000 | 2758 | 0 | 0 |
| 10 bytes | 10 000 000 | - | 224 | 136 |
| 100 bytes | 20 000 | 11861 | 3 | 3 |
| 100 bytes | 1 000 000 | - | 81 | 128 |

Now `s := "{s}…"` appends in place (`rt_str_append`) when `s`, a variable or `var` parameter that no other part names, holds the only reference; a block over 256 bytes keeps its size after the NUL and at least doubles when full. SPEC §4.6 states the guarantee. Fields and elements (`r.text := "{r.text}x"`, 7 uses in std, lib and the compiler) still copy. Case build.string-append counts how often the bytes move in 100 000 appends, instead of timing them.

### #232 A `ref` doesn't satisfy a trait's `var this`

language · design · reported 2026-12-17, from the consistency study (an agent's review of the language)

§6.6: mutating through a `ref` doesn't need `var`. But a trait routine declared with
`var this` isn't satisfied by one taking `r: ref R` (E0700). So `Files.read` and `write`
(`std/Files.pst:242`, :256) take `var f: ref File`, a `var` that marks no change, while every
other routine of the unit takes the ref plain, and a file read as a stream must be a `var`
variable. Also `Net.Connection`'s `read(c, max, timeout)` has another shape than
`InStream`'s, so a socket isn't a stream while a file is.

Decided with the user, 2026-12-17: a routine taking `r: ref R` satisfies a trait's `var
this` for `ref R`, as mutating through a `ref` needs no `var` (§6.6); `Files.read` and
`write` drop the `var`. And `Net.Connection` gets `InStream`'s and `OutStream`'s shapes,
so a socket is a stream as a file is.

Done 2026-12-18: a routine taking a plain `ref` meets `var this` (§4.10), in generics and in
`for` loops; `Files.read` and `write` take the file without `var`; `Net`'s `read(c, var into,
max)` and `write(c, data)` make a connection a stream, each with an overload that takes a
`timeout`. Case traits.ref.

### #233 Visibility holes

language · design · reported 2026-12-17, from the consistency study (an agent's review of the language)

- An exported union with a private variant compiles; a user's `case` then gets "doesn't
  cover Circle" and "unknown name 'Circle'" together, and only `else` works.
- An exported routine can give a private type: callers hold and print the value but can't
  name its type (`List[Hidden]` is E0100).
- An `export` field in an unexported record is private, silently (E0321 only on use).
- A C record's fields are all exported (§10.5), an ordinary record's private, with no reason
  given.
- `unsafe` is part of an exported signature, though callers need no marker (§10.4); platform
  files must agree on it, so the libc file's detail binds the Windows file.
- An unexported operator routine works from other units through its operator but not by
  name (`d[0]` works, `get(d, 0)` is E0511); std writes `export` on some and not others.
Direction: errors at the declaration for the first two.

Decided with the user, 2026-12-17: errors at the declaration for an exported union with a
private variant, an exported routine giving (or taking) a private type, and `export` on a
field of an unexported record.
The user: a C record's fields stay always exported; a C struct's fields are all its
layout, and a unit hides them by not exporting the record. §10.5 says so.
The user: `unsafe` stays on the declaration, where readers and tools see it, but is no
longer part of the exported signature; platform files needn't agree on it.
The user: an operator routine is exported whenever its record is, so the operator and
the call by name always work together; `export` on it is neither needed nor an error.
Done 2026-12-18: an exported union's variant and an exported routine's parameter or result of a type that isn't exported are `E0322`, `export` on a field of an unexported record or enum `E0323`; an operator routine is exported with its record; platform files needn't agree on `unsafe`; §10.5 says why a C record's fields are all exported. Nothing in std or lib broke either rule.

### #238 Stale passages in SPEC and the compiler

docs · request · reported 2026-12-17, from the consistency study (an agent's review of the language); and the directives study

- §15.2 "No IR and no optimization passes" against §1.12 (speed, #183).
- §7.5 "Map only" against §4.14.
- §16's grammar: no `uses ... from`, no parenthesized `uses`, no `unsafe operator`, and
  end markers cited as §2.2. (The directive brackets and the external map were fixed in #225.)
- §15.5's "so far" list lacks `directive`.
- `compiler/Symbols.pst:30` and :62 cite §6.7 for directives; it is §5.3.
- §14.1's line between std and lib, as the user put it under #245.
Done 2026-12-18: §15.2 and §1's item 12 agree that release builds are to run passes on a lowered form that isn't built yet (#183); §7.5's two-variable `for` takes entries as §4.14 says; §16's grammar has `uses` with `from` and parentheses, `for` expressions and a constant with a type (`embed`), and cites §2.4 for end markers (`operator` is no longer a word, so there is no `unsafe operator`); §15.5 describes `pst query directive`; the comments in `Symbols`, `Ast` and `Resolve` cite §5.3 for directives; §14 and §14.1 draw the line between std and lib as the user did under #245. Also corrected, found by reading SPEC through: arrays and C records are refcounted blocks, not inline (§4.1, §11); a record's field can hold a function value (§4.4); `length` is also a `Map`'s and a `Set`'s (§4.5.1); the `repeat` and `defer` examples compile (§7.4, §7.8); discards also stand in `is` and as a lambda's parameter (§7.9); the C calling convention is the target's (§10.1, §10.5); `pst test -r` (§13); `--target` of `pst release` (§3.5); the MCP server reads files on every call and doesn't watch, and its table has `pst_hover` and `directive` (§15.7).

### #237 The `pst` command's surface

tooling · request · reported 2026-12-17, from the consistency study (an agent's review of the language); and the minimalism study

- `pst check` takes one file: `pst check d` prints `d:1:1: error E0000: Is a directory`
  (E0000 means not valid UTF-8). `test`, `fmt`, `index` and `query symbols` take a path and
  `-r`; §15 writes `pst check [path]`.
- §15.1's `pst explain E0502` is `pst query explain`.
- No `--help` or `--version`: both print the usage as an error.
- `query` and `index` are always JSON and accept `--json`.
- Codes with several meanings, against §1.5: E0818 (four `linkStatic` failures and a call
  into a block without a library), E0820 (four), E0105 (a name mismatch and platform files),
  E0306 ("not a value" and `Map(...)` outside System), E0511, E0510 (directive ambiguity,
  where names use E0110), E0700 (bounds and `BitSet` elements). §16 puts E0814 to E0821
  under "Type errors", E0820 before E0819, W-codes among them.
- Hints: `Integer("12")` and `String(12)` say "can't convert" without naming
  `parseInteger` or `toString`.
- `tokens` and `ast` could be one `dump`; `index` and `query symbols` overlap.

Decided with the user, 2026-12-17: `pst check` takes a path and `-r`; SPEC says `pst query
explain`; `pst --help` prints the usage without an error and `pst --version` the version;
each meaning of a code used for several gets its own code, the oldest keeping the old one;
§16's tables sorted into groups, in order; conversion hints name `parseInteger` and
`toString`. `tokens` and `ast` stay two commands; `index` (declarations for generators)
and `query symbols` (lookup for editors) both stay.
Done 2026-12-18: `pst check PATH [-r]` checks a file or a directory's `.pst` files (with `-r` its subdirectories'), showing a diagnostic of a unit several use once, and with `--target` leaving out other targets' platform files (`checkCommand` in Pst.pst; case cli.check-path). `pst --help` prints the usage with status 0; `pst --version` prints the file `version` next to the executable, which `scripts/bootstrap.sh` writes from `$PST_VERSION` (the release workflow sets the tag) or else `git describe --tags --always --dirty`, and `package.sh` packs (case cli.usage). SPEC §15 and §15.1 (`pst query explain`, one meaning a code). New codes, the oldest meaning keeping the old one: E0115 (platform file of a program or of no target; was E0105), E0308 (a type called that has no such call: `Map(...)`, a union, an enum; was E0306), E0512 (arguments that don't fit one routine or record, and the `cast` and conversion forms; was E0511), E0701 (`BitSet` element; was E0700), E0830 (`linkStatic` library nothing calls), E0991 (no archive), E0992 (archive member can't be linked), E0993 (a call into a block without a library for the target; all four were E0818), E0831, E0832, E0833 (`embed`'s type, a constant without value or `embed`, `embed` with a value; were E0820); a directive ambiguous between units is E0110 as names are (was E0510), and `linkStatic`'s argument forms E0816 as `runPath`'s. §16's tables are grouped and in order: names, types, declarations (E0814 to E0833), C interop, build, resources, warnings; Explain.pst follows. `Integer("12")` names `parseInteger` (`Real`: `parseReal`), `String(12)` names `toString` (case check.conversion-hints); case check.argument-errors for E0512, check.directives for the directive's E0110. `tokens`/`ast` and `index`/`query symbols` stay. The other codes with several meanings are #259.

### #247 A character literal where a byte is expected

language · design · reported 2026-12-17, from the minimalism study (an agent's review of the language, with counts over 239k lines: the ports, std, lib, compiler)

`Integer('c')` or `Byte('c')` is written 367 times, 228 in lib's parsers. §4.1 lets an integer
literal take the expected integer type; the same for an ASCII character literal would be no
conversion.
Dropped 2026-12-17 (the user): the parsers read UTF-8 bytes, in which a byte below 128 is always that character; `Byte('<')` says exactly that, so no literal rule is added.

### #217 Enums whose members carry constants

language · request · reported 2026-12-17, by the user, while porting widgetlink

An enum member's number is its place (`Integer(Color.Green) = 1`, SPEC §4.3), with no way
to give it another. Numbers that come from outside often have gaps and negatives, and
the enum then can't say them:

- Protobuf's enums (#142): `NO_SELECTION = 0; SINGLE_SELECTION = 1; MULTI_SELECTION = 2`
  in widgetlink's protocol fits, but `UNKNOWN = 0; ERROR = 5; LEGACY = -1` doesn't. A
  proto3 enum is also open: a number that the `.proto` doesn't name must come through a
  decode and an encode unchanged.
- C's enums in `external` blocks, and protocols and file formats (HTTP status codes,
  GTK's constants, which `Gtk` now writes as integers).

Without it, a generator writes the enum and two functions per enum, member to number and
number to `Option` of a member, and a field of an open enum becomes a union of the
member and the plain number. That works, but every generator and binding repeats it.

To decide: Free Pascal's form, `Status = (Unknown = 0, Error = 5, Legacy = -1)`, with
`Integer(e)` giving the number and `Status(n)` taking only the numbers named (a `case` over the
members stays exhaustive). Or no change, with the two functions as the way, written by
#216's library for each generator to use. Which holds for `BitSet`, `for` over an enum and `inc`,
when the numbers have gaps.

**Decided with the user (2026-12-17)**, after the proposal (a look at Java's, Kotlin's and
Scala's enums) was reviewed and discussed point by point:

```pascal
type
    Status = enum
        export code: Int32
        label: String := ""
    of
        Legacy(code: -1, label: "legacy")
        Unknown(code: 0)
        Error(code: 5, label: "error")
```

1. A member stays its place: `Integer(m)`, `Status(n)`, `<`, `for`, `inc`/`dec`,
   `BitSet`, `=`, `hash` and `case` go by place, as now, and a member takes a byte. Each
   field is a table indexed by place, in read-only data.
2. `enum` is a reserved keyword (one parameter in `compiler/Resolve.pst` is renamed).
   Fields come first, as record fields are written (§4.4: types, defaults, `export`,
   directives), then `of`, then the members, one a line, each giving its values by name.
   An end marker `{ end enum Status }` is allowed as for other long blocks (§2.4). The
   one-line form `Color = (Red, Yellow)` stays for an enum without fields.
3. Fields are private unless `export`ed, as record fields are.
4. Field types: numbers, `Boolean`, `Char`, `String` and enum members, the types a
   directive's arguments take (E0817's evaluator). Lists and records later (#223).
5. `m.code` reads a field; `Status.Error.code` is a constant, usable in `const` and as a
   `case` label. Fields are read-only (`:=` and `var` are errors).
6. No lookup from a value to a member, no `unique`, no lookup by name: a loop over the
   members does it (`for s in Status do if s.code = n then return Some(s)`). A generic
   one in a library would need `for` over a type parameter's members (E0306 now), an
   issue of its own when someone asks.
7. Errors: `enum ... of` without fields (use the one-line form) or without members; a
   member without a value for a field that has no default; a value that isn't constant;
   a field value that reads the enum's own fields (a member may name another member of
   its own enum, `North(opposite: Direction.South)`).
8. One field may be given without its name, as a record with one field (§4.4).
9. A trait requiring a field (§4.10) is satisfied by an enum with that exported field.
10. Two names for one member: a constant, `const Obsolete = Status.Error`.
11. Platform files (§3.5, #207): the members and the fields' names, types and `export`
    must match; the values may differ (`Signal`'s numbers on Linux and Windows).
12. SPEC §5.3 states the line: a directive is data for tools, which the program sees only
    when a generator writes it into code (as `tools/Reflect` writes a field's `jsonKey`
    into `Tag` values that a format's `fieldKey` reads); a field is the program's own data.
13. The compiler and the std units it uses can't use the form before the release after
    v0.11 (the seed); lib and the other std units can at once.

Protobuf (#142): an open proto3 enum keeps the number beside the enum (a union of the
enum and an `Int32`), which the generator decides.

2026-12-17, the minimalism study judges it weak on the evidence: 13 functions in 239k lines
map an enum to constants with a `case` (checked complete already); with lookup dropped,
protobuf's open enums still need a union and a function. It suggests waiting for #142's
generator to show the count. The design stands as decided; this is for when to build it.

Done 2026-12-17: `Status = enum` with fields, `of` and a member a line, as decided above.
`enum` is a keyword; a field is a table by place in read-only data, `Status.Error.code` a
constant (in `const`, `case` labels and directive arguments); the errors are E0822 (and
E0340, E0341, E0320, E0321, E0300, E0700 where they fit); platform files compare the
fields' names, types and `export`; `pst index` gives an enum's `fields` and each member's
`values`, which `PasthonSource` reads into `MemberDeclaration`s. `Signals` and
`Curl.HttpVersion` use the form; `GeoClue.level` and `Display.levelName` could too.
Decided here: a positional value only in an enum with one field; a `Real` field's value is
a literal (no arithmetic on reals when compiling); an enum's field satisfies a trait's
when marked `export` itself, even in a program.

### #252 After the next release: the word `operator` goes

language · request · reported 2026-12-17, while doing #226

Since #226 an operator routine is known by its name and the record it takes (SPEC §4.4),
but the v0.11 seed knows one only by the word `operator`, and only `get` and `set` for
indexing. So the compiler still takes the old form for one release: `opOf` in
`Typecheck.pst` treats a routine marked `operator` as an operator whatever it takes, maps
an `operator` `get` and `set` to `elementAt` and `setElementAt`, and keeps the E0730
messages for an `operator` routine of another name or for another unit's record. The
seed-built units keep the word: `System`'s `equals` and `hash` for `Map`, `Paths`' for
`Path`, and `Time`'s operator routines (`Files` uses `Time`), each unit with a comment
pointing here.

Once a release with #226 is the seed:

- `System`, `Time` and `Paths` drop the word, and their comments about it go.
- The old form leaves the compiler: the `r.isOperator` branch of `opOf`, the `found =
  None` cases of `ownOp` and `callOp` and their messages, the E0730 meaning's "until the
  next release" part (SPEC §16.3 and `Explain.pst`), §4.4's paragraph on it and §16's
  grammar note; the test case `Records.operators-old-form` and the old-form part of
  `check.typecheck.Errors.test_own_equality`.
- Then `operator` before `function` or `procedure` becomes an error with a fix that
  removes it (a new code), and `Ast`'s `isOperator`, the parser's `atOperator`, `Fmt`'s
  case for the word, `AstDump`'s flag and `PlatformFiles.routineShape`'s go with it.
  `pst index`'s `"isOperator"` stays: it says what the rule says.
Done 2026-12-17: `System`, `Paths` and `Time` drop the word and their comments about it; the old form left `opOf`, `ownOp` and `callOp` (with their messages for it), §4.4's paragraph, §16's grammar note and E0730's "until the next release" part (SPEC and `Explain.pst`); `operator` before `function` or `procedure` is now `E0051` (§16.1), with a fix that removes the word and its space, and `Records.operators-old-form` became that error's case, `check.operator-word`. `Ast`'s `isOperator`, `AstDump`'s flag, `Fmt`'s case and `PlatformFiles.routineShape` are gone; the parser keeps `atOperator` only to report E0051. The word is no longer in the grammar; `pst index`'s `"isOperator"` and `"operator"` stay, and §15.5 no longer mentions the word.

### #227 After the next release: `System`'s file directives declared `directive[unit]`

compiler · request · reported 2026-12-17, while declaring the compiler's directives in `System` (#224)

`linkStatic`, `runPath` and `generated` go on a unit or program only, but `System`
declares them without kinds: the parser took `type` and `test` as kinds and not the
keyword `unit`, and the v0.11 seed, which reads this checkout's `System`, still doesn't
(E0040). So `checkDirectives` in `Typecheck.pst` adds `unit` to their kinds by hand.
The parser takes `unit` since #224; once a release with that is the seed, `System`
declares the three `directive[unit]`, that line in `Typecheck.pst` goes, and so does
the sentence about it in `System`'s comment.
Done 2026-12-17: `System` declares `linkStatic`, `runPath` and `generated` as `directive[unit]`, and the line in `Typecheck.pst`'s `checkDirectives` that added `unit` to their kinds, and the sentence about it in `System`'s comment, are gone.

### #229 `SortedMap` can be assigned by index but not read by it

library · bug · reported 2026-12-17, from the consistency study (an agent's review of the language)

`m["a"] := 1` works on a `SortedMap` (`set`, `std/Collections.pst:320`), `writeln(m["a"])`
doesn't: its `get` (:358) is a plain function giving `Option`, and the error names the wrong
type: "parameter 'd' of 'get': expected Deque[T], found SortedMap".

2026-12-17: the message is fixed: an operator stands only for the operator routines of its
operand's own record, so `m["a"]` is "E0311: SortedMap[String, Integer] can't be indexed: no
operator function 'get' takes it". Reading by index waits for #226 (`elementAt`).
Done 2026-12-17: `SortedMap` has `elementAt`, so `m[k]` reads the value and panics `P0008` on a missing key, as on a `Map` (#226).

### #226 No `operator` marker: an operator routine is known by its name and shape

language · request · reported 2026-12-17, by the user, from the consistency and minimalism studies

§4.4 makes `equals`, `compare`, `hash`, `plus` and the other operator routines count only
when declared `operator`, and calls one without it ordinary. So forgetting the word gives
no error and a wrong program: `=` then compares field by field (the consistency study
ran it). The marker was meant to prevent mistakes; it makes one. And `toString`, `iter`,
`entries`, `next` and `destroy` are called by the language by name alone. The user:
`operator` means a symbol (`<`, `=`, `+`), and `destroy` isn't one; drop the marker.
Decided: a routine with an operator's name in the record's unit, with the shape §4.4
gives that operator, is that operator, as the other names are. A routine with an
operator's name in the record's unit but another shape is an error at its declaration,
saying the shape the operator needs (the user); outside the record's unit the names are
free. To settle while writing: the steps for the seed (std keeps `operator` until a release that doesn't
need it, so the compiler accepts the word and ignores it meanwhile, then reports it).

2026-12-17, the consistency study: `unsafe` and `operator` can't be combined in either
order, and `export unsafe operator function` gives "expected procedure name, found
'function'"; that goes with the marker. `hash` is an operator routine though no operator
stands for it.

2026-12-17, decided with the user: `get` and `set` are too general for names that make an
operator by themselves (`SortedMap`'s `get(m, key): Option[V]` would become `m[k]`, and
`Curl.get(net, url)` would make `net[url]` download). The indexing routines are named
`elementAt(c, k)` and `setElementAt(var c, k, v)` (no routine of those names in std, lib,
the compiler or the ports); and when a record has both, `elementAt`'s result type is
`setElementAt`'s value type. `get`, `getOr` and Curl's `get` are then ordinary routines.
`SortedMap` gets `elementAt` giving the value (panicking on a missing key, as `Map`'s
`m[k]` does), which fixes the read of #229.

The other names stay (the user): `equals`, `compare`, `hash`, `plus`, `minus`, `times`,
`divide`, `negate`, `contains`. Every unmarked routine of these names in the ports taking a
record of its unit first means the operator (`contains(extent, point)`; did's
`GeoExtent.equals`, which `=` ignores today), except three `compare`s of another shape,
which become errors to rename: did's `BehaviorLasso.compare(graph, node1, node2)`,
deflower's `Emulator.compare(var mpu, ...)`, lindeboom's `Cases.compare(var r, ...)`.
Done 2026-12-17: no marker; a routine named like an operator in a record's unit, taking one of its records where the operator takes it (or a `ref` to one), is that operator and must have its shape (E0730 otherwise, naming the shape). Indexing is `elementAt` and `setElementAt`, of one element type; `get`, `getOr` and `Curl.get` are ordinary. `pst index` gives `isOperator` by the rule and `operator`; hover says which operator. The old form stays for one release for the seed (System, Paths, Time keep `operator`): #252.

### #251 `pst index`: a C record's fields have no `container`

tooling · bug · reported 2026-12-17, while doing #225

Fields of a record declared in an `external` block appear in the index without the
`container` an ordinary record's fields have.
Done 2026-12-17: the fields of a record in an `external` block are recorded as belonging to it, as an ordinary record's are, so the index gives them their `container` and, with it, their `type`. Case index.declarations.

### #245 A program's own unit named as a std unit is silently ignored

language · bug · reported 2026-12-17, from the minimalism study (an agent's review of the language, with counts over 239k lines: the ports, std, lib, compiler)

Std is searched before a program's directory, so 32 names are taken: a program's own
`Url.pst` is ignored in favour of std's, and the error is "E0100: unknown name 'mine'". At
least a diagnostic. And §14.1's rule (std is what needs `external "pst"`) isn't what std
holds: Net, Numbers, Collections, Binary, Reflect, Args, Url, Hashes, Random, Terminal and
Unicode could move to lib (`uses X` reads the same; the compiler uses none of them, so no
seed cost). Rarely used: Net (0 ports), Numbers (0), Collections (1), Binary (0), Reflect (0).

2026-12-17, decided with the user: when the directory of the file that says `uses X` has
`X.pst` (or a platform file of it) and the standard units have `X` too, `uses X` is an error
saying that the file is hidden by the standard unit and should be renamed. Std stays first
and can't be replaced. Moving units from std to lib is a later question.
Done 2026-12-17: `uses X` is `E0114` when the standard units have `X` and the directory of the file that says it has `X.pst` or a platform file of `X`: "'Url.pst' next to this file is hidden by the standard unit 'Url': rename the unit and its file" (`hiddenByStd` in `Resolve.pst`; a standard unit's own `uses`, and a file in the standard units' directory, are left alone). SPEC §3.5 (the search order and the platform-file paragraph), §14.1 and §16.2 say so, as does `pst query explain E0114`. The repository, lib and the ports have no such file. Case check.resolve.Units.test_unit_not_found_and_program.
The user, 2026-12-17, on moving units: no. std is the set of standard units: generally
useful libraries that keep applications from reinventing the wheel. lib holds units that
may move into std one day, are less generally useful, or wrap a specific library. SPEC
§14.1 is to say that, not "std is what needs `external "pst"`" (with #238's fixes).

### #225 `pst index` reports keyword modifiers

tooling · request · reported 2026-12-17, by the user, from a study of what could be directives

`pst index` reports a declaration's names, types, docs, defaults and directives, but not
its keyword modifiers: `unsafe`, `operator`, `wrapper`, `const record`, `var` and `const`
parameters, an external routine's `name`. `PasthonSource` finds `unsafe` by searching the
declaration's text and cuts parameters out of it by counting brackets. Decided (the
user): the index reports them as fields, `PasthonSource` reads them, and from now on
every change to what a declaration can say updates the index with it.
Done 2026-12-17: `pst index` gives each symbol declared in source fields for what its declaration says, after hover's, which stay as they were (SPEC §15.5 lists them): `exported` on every type, constant, routine, external routine, field, enum member and directive (a record field's own mark; an enum member and a trait's members take their type's); a type's `typeKind` (alias, enum, subrange, union, record, wrapper, trait) with `aliasOf`, `members`, `low`/`high` or `variants`, a record's `isConst` and `isExternal` (C record), and `typeParams` with their bounds; a routine's `isUnsafe`, `isOperator`, `isExternal`, `typeParams`, `params` and `result`, `requires` and `ensures`, and an external one's `cName` and `libraries` per target (#208); a parameter's `name`, `type`, `isVar`, `isConst`, `isThis`, `isVarargs`, `default` and directives, also on its own symbol; a constant's `value`; a field's `default`; a directive's `params` and `targets`. Function or procedure was already the `kind`. `PasthonSource.readDeclarations` reads them instead of the source (no `unsafe ` search, no bracket counting, no source read), with `isOperator`, `isExternal`, a parameter's and a record's `isConst`, and `TypeKind.Subrange`. SPEC §15.5 states the rule: a change that adds to what a declaration can say adds it to the index in the same change. §16's grammar now has the directive's brackets and the external block's map. Case index.declarations.

### #219 After the next release: `UnicodeData` marked `generated`

tooling · request · reported 2026-12-17, while writing `PasthonSource` (#216)

`tools/UnicodeTables.pst` leaves the `generated` directive out of `std/UnicodeData.pst`
only: the v0.11 seed doesn't know the directive (E0100), and the compiler reads
`UnicodeData` through `Strings`. Once a release that knows `generated` is the seed, the
tool writes it there too, as it does for `UnicodeWidths`, and the comment in the tool
saying why goes.
Done 2026-12-17: with `generated` declared in `System` (#224) the v0.11 seed reads it as an ordinary directive, so the tool writes it into `UnicodeData.pst` too; the bootstrap with the seed builds.

### #224 The compiler's directives declared in `System`

language · request · reported 2026-12-17, by the user, from a study of what could be directives

`deprecated`, `linkStatic`, `runPath`, `generated` and `embed` are a name list in
`compiler/Resolve.pst` (`builtinDirective`), their parameters written out by hand in
`Typecheck.pst`, and their effects found by matching the bare name in Emit, Fmt and
Typecheck. Only `deprecated` has hover and completion (a string in `Lsp.pst`); `pst index`
doesn't list them; and a unit's own directive of one of these names is found first while
the compiler still does the built-in thing. Decided (the user): they are declared in
`std/System.pst` like any directive, each with a doc comment, the compiler knows them by
that declaration, their names can't be declared again, and no directive is ever again
kept in the compiler alone. Maybe #219 can then close at once: the v0.11 seed would see
`generated` as an ordinary directive of `System`.
Done 2026-12-17: `std/System.pst` declares `deprecated`, `linkStatic`, `runPath`, `generated` and `embed` with doc comments; the compiler knows them by those symbols (`isSystemDirective`, `directiveIs` in `Resolve.pst`; `pst fmt`, which reads one file alone, by `generated` or `System.generated`), and `builtinDirective`, the hand-written parameters and Lsp's `deprecated` string are gone. A directive of one of their names elsewhere is `E0113`. SPEC §5.3 says so, with a new meaning paragraph and an example without `range`. The three that go on a unit only wait for `directive[unit]` in the seed: #227.

### #216 A library for programs that write Pasthon

library · request · reported 2026-12-17, by the user

The generators in tools/ each write code their own way: `Reflect` has its own string
literals, reads `pst index` with its own types and formats its output with `pst fmt`;
`UnicodeTables` and `HtmlEntities` each wrap entries into a text block with their own
loop, write their own header, and leave out the `generated` directive (§5.3), so
`pst fmt` takes their output for hand-written and nothing tells that it is stale; only
`Reflect` has `--check`. Decided (the user): a lib unit for writing Pasthon source:
literals, text blocks, doc comments, the `generated` header naming the tool and its
sources, writing a file through `pst fmt` or only checking that it is up to date, and
`pst index`'s JSON read into typed records; the three tools rewritten on it.
Done 2026-12-17: `PasthonSource` in lib/pasthonsource, named after what it handles, Pasthon source, both written and read through `pst index` (SPEC §14.1). `literal` with every escape of §2.7, control characters and U+2028/U+2029 as `\u{...}` (a test runs the literals through the compiler); `wrapped` and `textBlock` for entries, `docComment`, `generatedHeader` (`generated`, `unit`, the doc and "Written by TOOL from SOURCES: don't edit it here."); `isKeyword`, `isIdentifier`, `lowerCamel`, `upperCamel`, `parseTypeName`, `commaSeparated`; `compilerPath` (`$PST`, else `pst` on the `PATH`), `generatorOptions` (`--check`, `--pst`), `writeSource` (through `pst fmt`, the `generated` line kept out of its way; writes only a file that differs, or with `check` only says so) and `readDeclarations` (`pst index` into `UnitDeclarations`, `TypeDeclaration`, `FieldDeclaration`, `RoutineDeclaration`, `ParameterDeclaration`, `DirectiveUse`). tools/Reflect, UnicodeTables and HtmlEntities are rewritten on it, each with `--check`; their output is the same apart from the header. std/UnicodeData.pst goes without `generated` until the release after v0.11: `Strings`, and so the compiler, uses it, and v0.11 doesn't know the directive. reflect.repo runs Reflect with `--check`; the other two read data the repository doesn't hold.

### #213 Bytes from standard input and to standard output

library · request · reported 2026-12-17, by the user, while porting widgetlink

`IO` reads standard input only as text (`readln`, `read(count)`), and writes only text.
A program that is given or gives binary data through a pipe has no portable way to
do it: a `protoc` plugin (#142) reads a protobuf `CodeGeneratorRequest` on stdin and
writes the response on stdout, and the same goes for a filter of images or archives.

On Linux it works through the device files, which isn't portable (Windows has none):

```pascal
if open(path("/dev/stdin")) is Ok(f) and readAllBytes(f) is Ok(bytes) then
    ...
if create(path("/dev/stdout")) is Ok(out) then
    _ := writeBytes(out, bytes)
```

Asked for: standard input, output and error as `ref File` values (`stdin()`, `stdout()`,
`stderr()` in `Files`?), so that `readAllBytes`, `read` and `writeBytes` work on them
too. Text written through `IO` and bytes written through `Files` must stay in order.

Done 2026-12-17: `stdin()`, `stdout()` and `stderr()` in `Files` give a `ref File` on
descriptors 0, 1 and 2 (on Windows `GetStdHandle`'s handles), so `read`, `readAllBytes`,
`writeBytes` and the rest work on them; dropping one doesn't close it, `close` does.
`IO` doesn't buffer, so its text and `Files`' bytes stay in order. On Windows bytes to
a pipe or file pass as they are; to a console they are taken for UTF-8 and written as
UTF-16, as `IO`'s text is. Case io.bytes, and the same program in build.windows and
tests/windows.
### #215 `Gtk`: a window or widget can't be destroyed

library · request · reported 2026-12-17, by the user, while porting widgetlink

The only way to get rid of a window is to hide it (`setVisible`). Widgets go only all
together, with `clear` on their container. A long-running program that opens and closes
windows keeps every window it ever made: widgetlink's display server opens a window
whenever an application asks, and closes it when that application asks or leaves.

Asked for: `destroy(ui, widget)` for a window or any widget, with its children: the
numbers can't be used any more after that, as after `clear`. Closing a window by its
close button stays a `Quit` event and nothing more, so that the program decides.
Done 2026-12-17: `destroy(ui, widget)` destroys a window or any other widget, with the widgets in it, in the popovers that hang from them and the dialog windows of a window. Their numbers are gone, after `clear` too: a call with one panics ("widget N is gone"), their hooks, styles, radio groups, suggestions and other kept state are let go, and their events that `poll` hasn't given yet are dropped. A window's close button still gives only a `Quit`.

### #214 `Gtk`: widgets at fixed places

library · request · reported 2026-12-17, by the user, while porting widgetlink

`Gtk` lays widgets out only in rows, columns, scrollers and splits. There is no way to
put a widget at a given x and y with a given size, as GTK's `GtkFixed` does (with
`gtk_widget_set_size_request`). Widgetlink's display server places its widgets at
coordinates that the application sends (its issue 002, a static coordinates layout).
Without such a container it has to draw every widget itself on a `canvas`, giving up
GTK's own buttons, entries and their accessibility.

Asked for: `fixed(ui)`, a container, `place(ui, fixed, child, x, y, width, height)`
and `move` to change both, as GTK has them. When the window is wider or higher, the
widgets stay where they are.
Done 2026-12-17: `board(ui)`, on `GtkFixed`, holds each widget at a place and size of its own: `place(ui, board, child, bounds)` puts it there with a `Bounds` (the record `bounds` gives, x and y from the board's top left corner, -1 for a size as the widget needs) and `setBounds(ui, widget, bounds)` moves and sizes it, doing nothing when it is there already. The widgets stay where they are when the window grows. Named `board` rather than `fixed`, a noun as the other containers are (`column`, `row`, `scroller`); `setBounds` rather than `move`, as a setter of both place and size. `gtk_widget_set_size_request` is a least size: a widget whose content needs more gets more.

### #212 `for c in s` allocates for every character

compiler · speed · reported 2026-12-17, from writing `Unicode.displayWidth` (#209)

Going through a `String` with `for c in s` makes an `Option[Char]` for each character,
on the heap, through the string's iterator: about 160 ns a character for a width
measurement where 8 to 28 are possible. `Unicode.displayWidth` and its cluster walk
read the bytes from `toCString(s)` instead, which makes them `unsafe`. Asked for: a
`for` over a `String` decoded in place, without an iterator or an `Option`, so that
`displayWidth` can go back to an ordinary loop.
Done 2026-12-17: Emit compiles `for c in s` over a String as a loop over its bytes (`forString`): an offset into the string and its own reference to it, an ASCII character read inline and a longer one decoded by `rt_next_char`, with no iterator or `Option`, in debug and release builds alike. Counting the characters of 50 MB of text went from 25 to 3.3 ns a character for ASCII and from 31 to 7.5 for mixed text. `Unicode.displayWidth` and its cluster walk are ordinary `for` loops again and no longer `unsafe`, as fast as before or faster (8.9 ns a character for ASCII, 30 for mixed, from 9.4 and 34). The case is build.string-loops.

### #211 A unit that wraps a C library is named after it

library · request · reported 2026-12-17, by the user

SPEC §14.1 names a library's directory after the C library it wraps, but eight units in
them are named after what they do. The user: the units in lib/ that wrap a C library are
named after that C library. So `Regex` becomes `Pcre2`, `Intl` `Icu`, `Html` `Gumbo`,
`Markdown` `Md4c`, `TagSoup` `LibXml2`, `Exif` `Gexiv2`, `Archive` `LibArchive` (in
`lib/libarchive`) and `Secret` `LibSecret` (in `lib/libsecret`): the project's name,
written as a unit name as `Glib` and `Sqlite` are. The other way round, a directory
whose units are written in Pasthon is named after its unit: `lib/qrencode` becomes
`lib/qrcode`. `TextWidth` wraps no C library either, so by the user's decision it went to
std's `Unicode` rather than to `lib/textwidth`, and lib/utf8proc is gone; its tables
are std's `UnicodeWidths`, written with `UnicodeData` by tools/UnicodeTables.pst.
Breaking; the ports adapt.
Done 2026-12-17: the units in lib/ that wrap a C library are named after it (`Pcre2`, `Icu`, `Gumbo`, `Md4c`, `LibXml2`, `Gexiv2`, `LibArchive` in lib/libarchive, `LibSecret` in lib/libsecret), and SPEC §14.1 says so; `QrCode` is in lib/qrcode. TextWidth, no longer a wrapper, went into std's `Unicode` (the user's choice), its tables into std/UnicodeWidths.pst, written with std/UnicodeData.pst by one generator, tools/UnicodeTables.pst; lib/utf8proc is gone.

### #209 `TextWidth` written in Pasthon

library · request · reported 2026-12-17, from the Beeldvangst port

`pst check --target windows` of Beeldvangst warns W0805 at `TextWidth`
(`libutf8proc.so.3`), which `Display` and `Prompts` use. Per #205, a library that is
mostly tables is written in Pasthon: display width by UAX #11 (East Asian Width) and
emoji presentation, grapheme clusters by UAX #29, from the Unicode Character Database
with a generator in tools/, as std's `UnicodeData.pst` is made. Same API.
Done 2026-12-17: `TextWidth` is written in Pasthon, without utf8proc, so it works on every target and `pst check --target windows` of Display and Prompts gives no W0805. Its tables, from the Unicode 18.0 database, are in `TextWidthData` (written by tools/TextWidthTables.pst): a byte a code point in blocks of 128, a repeated block stored once. Widths by UAX #11 (Wide and Fullwidth 2; marks, controls and format characters 0, as before). Grapheme clusters by UAX #29 of 18.0 (GB9c and GB11 to GB13 too); all 853 lines of GraphemeBreakTest.txt pass. Compared with utf8proc (15.1) on the code points 15.1 assigns, the widths differ only where 18.0's East Asian Width changed from N to W: the Yijing trigrams, digrams and hexagrams, Tai Xuan Jing symbols and counting rods (188 code points, now 2). The clusters differ only by 18.0's data and rules: GB9c joins a linker and a consonant of the scripts InCB has added, with no consonant needed before the linker, and U+11A3A is a linker rather than Prepend. displayWidth is 8 ns a character on ASCII and 28 on mixed text, where utf8proc took 75. The directory keeps its name `lib/utf8proc`, so `uses` keeps working. SPEC §14.1; tests in `TextWidth`.

### #210 `QrCode` written in Pasthon

library · request · reported 2026-12-17, from the Beeldvangst port

`QrCode` (`libqrencode.so.4`) is Beeldvangst's other W0805 on Windows. QR codes are
specified by ISO/IEC 18004 (versions 1 to 40, numeric, alphanumeric and byte modes,
Reed-Solomon error correction, masks chosen by the penalty rules); written in Pasthon
per #205, with the same API.
Done 2026-12-17: `lib/qrencode/QrCode.pst` in Pasthon by ISO/IEC 18004:2015, no `external` block, same API; `pst check --target windows` has no W0805 and a program printing a code runs under Wine. Versions 1 to 40, levels L/M/Q/H, numeric, alphanumeric and byte segments (a text split by the fewest bits, found by trying every split per byte; bytes one byte segment), Reed-Solomon blocks of Table 9, the masks scored 64 modules at a time. Against libqrencode 4.1.1 over about 11 000 inputs (every level, prefixes up to version 40 and the exact lengths where its version changes): digits, upper case, lower case, UTF-8 and bytes give the same modules but in 8 codes, where libqrencode rounds the dark share to a whole percent before the N4 rule (the standard takes it as it is) and so picks another mask; mixed texts never need a larger version (457 smaller, 16 that fit only here), as libqrencode splits by its own rules and not by the fewest bits. The empty text is "there is no data to encode", not "Invalid argument". Encoding a version 40 code takes 7.5 to 8.5 ms in a release build, libqrencode 3.9 ms. CI installs `libqrencode4` only for this unit.

### #208 An `external` block names its library per target

language · design · reported 2026-12-16, by the user

A wrapper of a library that only one system has (`Geoclue`, D-Bus on Linux) fails on
Windows only at a call (E0818), deep in the unit, and E0818 decides by the file name's
form (`.so`, `.dll`), which says how a library is loaded, not whether a system has it
(FreeBSD loads `.so` files and has no GeoClue). Decided with the user, after a
directive on the unit (`platforms([...])`, as .NET's `SupportedOSPlatform`) and
availability derived from file names were weighed:

```pascal
external ["linux": "libsqlite3.so.0", "windows": "winsqlite3.dll"]
    ...
```

- An `external` block names its library per target (the names of `Resolve.Targets`);
  `external "libz.so.1"` stays and means Linux only.
- A target the block doesn't name can't use it: `uses` of the unit, checked for that
  target, warns, naming the library; a call into the block is E0818, as now.
- One file serves every target where only the library's name differs (SQLite, ICU);
  platform files stay for declarations that differ (LLP64's `long`, another OS API).
- E0821 (#207): an exported declaration of a block limited to some targets may be
  missing from the platform file of another target; every other export must match.
  Until this exists, E0821 lets any exported `external` routine or C record be missing.
- SPEC's library table (§14.1) and the downloads of #205 come from the same names.
Done 2026-12-17: `external ["linux": ..., "windows": ...]` (keys from `Resolve.Targets`; an unknown or repeated key, an empty map or "pst" is E0106); the short form names a platform file's own target, else Linux. Codegen, `linkStatic` and the Windows imports take the library for the target being built; a call into a block without one is E0818 (once per block, naming the libraries it has), and `pst check` warns W0805 at a `uses` of a unit whose non-runtime blocks all lack the target (not inside such a wrapper itself, not for std units). E0821 lets an exported external routine or C record be missing only from a file for targets its block names no library for. Converted: `Math` (libm / ucrtbase.dll, so it works on Windows) and `Sqlite` (winsqlite3.dll); case check.external-targets.

### #204 `"{p}"` needs the unit of `p`'s type in `uses`

language · design · reported 2026-12-16, from the Beeldvangst port (after #203)

A record is `Printable` by a visible `toString` (SPEC §4.10), so interpolating a `Path`
in a unit that gets it from `Files` or `Env` without `uses Paths` is E0421, though the
value's own unit declares `toString`. Operators don't work that way: `a + b` and `=`
are chosen among the routines of the operands' units (§4.4), visible or not. Proposed:
`toString` for `Printable` and interpolation is looked for in the unit of the value's
type too, as an operator routine is. To discuss with the user before writing (a rule of
the language). Both the Beeldvangst and the #203 compiler agent ran into it.

The user agreed (2026-12-16) and asked for it as a general rule. Proposed: *a type brings
its own unit*: where Pasthon looks for a routine because of a value's type (an
operator; a routine a trait requires, as `Printable`'s `toString` and `Iterator`'s
`next`; what the language calls for it, as interpolation and `for`), it looks among the
visible routines and the exported ones of the unit that declares the type. A call by
name still needs the unit in `uses`. The user agreed to the rule (2026-12-16): to write.
Done 2026-12-17: a type brings its own unit (SPEC §4.10, referred to from §3.5, §4.4, §4.14 and §8.2). A routine Pasthon looks for because of a value's type (a trait's routine when the type is checked against it: Printable's toString, Iterator's next, a bound's members; iter and entries for for) is found among the visible routines and those the declaring unit exports; operators share the unit lookup. A call by name still needs the unit in uses. Both found and fitting equally (no generic to rank below) is an error, E0421/E0700/E0350 naming both, as two visible overloads are for a call. Case check.type-brings-unit.

### #206 `Zlib` written in Pasthon

library · request · high priority · reported 2026-12-16, from the batchpad port; decided by the user

`Zlib` is the only thing between batchpad and a Windows build (#202). Decided: deflate
and inflate (RFC 1951), the zlib and gzip formats (RFC 1950, 1952) and the gzip files
of `Zlib`, all in Pasthon on every target, with the same API; no `libz.so.1`. Speed
against libz to be measured and recorded (a goal, #183).

Measured 2026-12-16 on an i5-6500, release builds, 50 MB (30 MB of `/usr/include` and
20 MB of `/usr/lib/x86_64-linux-gnu` without its `.so` files, as tar), gzip format,
level 6: `Zlib` deflates in 5.1 s to 11 523 098 bytes and inflates in 0.62 s; libz 1.3
(Python's `zlib`) takes 1.49 s (11 541 171 bytes) and 0.21 s, GNU gzip 1.12 1.62 s and
gunzip 0.28 s. So 3.4 times libz to deflate and 3 times to inflate. Deflating spends
about two thirds of its time searching the hash chains (`longest`) and filing positions,
mostly in loads of the window that miss the cache, the rest in code the compiler doesn't
keep in registers yet (#183); inflating in decoding the symbols and copying matches a
byte at a time, and the CRC-32 (8 bytes a step).
Done 2026-12-16: `lib/zlib/Zlib.pst` is Pasthon with no `external` block, the same exports, and zlib's words for invalid data: inflate with root and subtables per code, deflate with hash chains, lazy matching from level 4, each block stored, fixed or dynamic, whichever is smallest (length-limited Huffman codes), zlib and gzip formats with Adler-32 and CRC-32 (8 bytes a step), multiple gzip members, gzip files on `Files` (`gzip`'s trailing garbage left out, as `gunzip` does). It builds for Windows and ran under Wine. The case lib.zlib checks both directions against the system's zlib (Python's `zlib`, `gzip -9`, `gunzip`) on empty, 1-byte, text, random, repeated, 64 KiB and 1 MiB data, and the errors. build.link-static and build.windows use PCRE2 instead; `Deflater`, `Inflater` and `GzReader` hold nothing to free, so only `GzWriter` is a resource record now.
### #207 A unit's platform files must export the same

compiler · request · reported 2026-12-16, by the user

SPEC §3.5 lists as not done that the platform files of a unit (`X.pst`, `X.windows.pst`)
export the same signatures; nothing checks it, so one can drift from the other until a
program for the other target fails to build. Decided: an error when they differ (the
compiler compares the exported names, routine signatures, types and constants of the
files of one unit), as Kotlin checks `expect` against `actual`.
Done 2026-12-16: checking a unit file (`pst check`, `pst test`, the language server) parses the other platform files of its unit next to it and compares the exports by their declarations' text (`PlatformFiles`), without checking them for their targets: names, routine signatures (parameters, `var`, defaults, result, `unsafe`, overloads), the exported part of types and the types of constants; a difference is E0821. What mirrors the platform may differ: an alias's target (`CLong`), and exported external routines and C records, which one file may have alone and which match a routine `unsafe` or not, so `LibC.windows.pst` stays the subset of `LibC.pst` it was made as. The one real difference in std: `LibC.cRead` and `cWrite` gave `CLong` on Linux and `Int64` on Windows; both give `Int64` now. SPEC §3.5 and §16; case `check.platform-files`.

### #203 A `Path` type, apart from the OS's way of writing paths

library · design · high priority · reported 2026-12-16, by the user

`Paths` is two forwarding files (`Paths.pst` to `PosixPaths`, `Paths.windows.pst` to
`WindowsPaths`, as there are no re-exports), every unit takes a path as native text,
and the compiler has a third implementation of its own (`HostPaths`, and since #34 a
Windows one that writes `/`). Decided with the user, after Java's `java.nio.file.Path`:

- `Paths` is one unit with a value type `Path`: a style (`PathStyle = (Posix,
  Windows)`), a root (`""`, `/`, `C:`, `C:\`, `\\server\share\`) and the names after it.
  Text becomes a `Path` where it comes in (`path(text)` in the host's style, `path(text,
  style)` for another system's, as in an archive) and native text where it goes out
  (`toString(p)`: `\` on Windows). In between nothing deals with separators.
- Joining is `resolved(base, rest)`, not an operator: SPEC §2's operators are for
  arithmetic, order and membership. `=` follows the file system: Windows paths compare
  without case, as Windows does and Java's `WindowsPath.equals`.
- The host's style comes from a small platform unit, as `TerminalSystem` holds
  `Terminal`'s OS part; no language change, no re-exports.
- `PosixPaths` and `WindowsPaths` go: a `Path` of either style replaces them on every
  target.
- `Files`, `Processes`, `Env` and the libraries take and give `Path`, not `String`, at
  once: the ports adapt (the user's decision).
- The compiler uses `Paths`; `HostPaths` goes.
Done 2026-12-16: `Paths` is one unit with the value type `Path` (POSIX and Windows styles, the host's from `PathSystem`), and `Files`, `Env`, `Processes` and the libraries in lib/ take and give `Path`; `PosixPaths`, `WindowsPaths`, `Paths.windows.pst` and the compiler's `HostPaths` are gone, the compiler uses `Paths` too and writes `\\` paths on Windows. A relative path keeps a leading `.` (`./prog` isn't `prog`); `Sqlite` got `memoryDatabase()`. The ports adapt themselves.

### #34 Platform units: the rest

tooling · request · high priority · from SPEC §18a, moved here 2026-12-06

Platform units (SPEC §3.5, §15) are done: one file `X.T.pst` per target OS, and
`--target T` for `pst check` and `pst build`. std and the compiler have no platform
files yet, and get them (`OS.linux.pst`) once a second target exists. Still to do:
building for another target than `linux`, architecture variants
(`X.linux-x86_64.pst`), checking that the platform files of a unit export the same
signatures, and renaming a name in all of them at once.

With the second target, from #76: its list in `Emit`'s table of C functions
(`StandardC`, and its own beside `LinuxC`), with its replacements for `dprintf` and
`write` in panics (`_write` on Windows, a board stub on newlib), for the C locale
(`newlocale`/`uselocale`: other calls on Windows, none on newlib) and for catching a
stack overflow (`sigaction`/`sigaltstack`: a vectored handler on Windows, a stack limit
on WASI and bare metal); a `LibC` platform file per C library (`errnoLocation` is
`__error` on macOS and `__errno` on Android and newlib; `termios`, `stat` and `addrinfo`
are laid out differently); and Windows' calls in a `Win32` unit per DLL.

Decided 2026-12-14: Windows x86-64 is the second target, as it keeps the code generator
(ARM64, and so macOS, needs a second one). `.exe` files are built on Linux as Linux
programs are, run with Wine while working on them, and tested on a Windows runner in
CI before a release. The parts, in order:

1. **PE output.** A `Pe` unit beside `Elf`: the headers, the code and data sections,
   and an import table per DLL, whose address table takes the place of the GOT slots
   (`call [rip + slot]` stays). `--target windows` writes it.
2. **The Windows x64 calling convention** for C calls and callbacks, beside System V:
   arguments in rcx, rdx, r8, r9 (or xmm0 to xmm3, by position), 32 bytes of shadow
   space, records over 8 bytes passed by address, and a variadic `Real` in both
   registers. Pasthon's own calls stay as they are.
3. **The runtime on the C runtime (`ucrtbase.dll`) and `kernel32.dll`**: what
   `StandardC` gives on Windows, the replacements for `LinuxC` named above, the command
   line (`GetCommandLineW`, not `argv` on the stack), and a stack overflow caught with a
   vectored handler.
4. **std's platform files** (`OS.windows.pst`, `LibC.windows.pst`): files, processes,
   time, environment, sockets (Winsock). Units that wrap Linux-only libraries say so
   when built for Windows.
5. **CI**: building the tests with `--target windows` on Linux, and running them on a
   `windows-latest` runner. The compiler building itself for Windows comes after.

2026-12-16, by the user: Windows goes before #183's speed work. Started with step 1.

Progress 2026-12-16: steps 1 to 3 are in for what a program without std's C calls needs.
`Pe` writes the executable (no base relocations: it is loaded at 0x400000). The
runtime's C calls keep System V's registers and `winCall` moves them (at most four, no
reals); `snprintf` and `dprintf`, which UCRT has only as header inlines, format with
`__stdio_common_vsprintf`; `write` is `_write`; there is no locale switching, as a
program's locale stays "C" until it calls `setlocale`. External calls (`winExtern`) and
callbacks (`winThunk`) take Windows' convention: positions, home slots, records of 1, 2,
4 or 8 bytes as an integer, others by the address of a copy, a hidden result pointer.
`_start` builds Linux's argc/argv words from `CommandLineToArgvW`, in UTF-8. A stack
overflow is caught by a vectored handler with `SetThreadStackGuarantee`: Wine 9 ends the
program before the handler runs, so CI's Windows job checks it (P0013 there). A quotient
of `lldiv` that looked cut to 32 bits was the runtime printing integers with `%ld`, 32
bits on Windows: it uses `%lld` and `%llu` now. Not yet: `linkStatic` on Windows, debug
symbols in the `.exe`.
Case `build.windows` runs with Wine. Next: step 4, std's platform files.

Step 4 started 2026-12-16: `C.windows.pst` (`CLong` is 32 bits: LLP64), `Win32.windows.pst`
(kernel32, shell32, bcrypt; UTF-8 to UTF-16 and back; environment variables read as
UTF-16; known folders), `LibC.windows.pst` (what the generic units call, on UCRT:
`_read`, `_write`, `memmem` written out, no thread locales, `getrandom` on
`BCryptGenRandom`), and `Env.windows.pst` (the home directory is the profile folder;
settings and data in `%APPDATA%\app`, the cache in `%LOCALAPPDATA%\app\cache`, state in
`%LOCALAPPDATA%\app`). IO, Strings and Random need no file of their own. Still to come:
Files, Clock (time zones), Processes, Terminal (the console), Net (Winsock), Signals and
Sources.

`Processes.windows.pst`: `run` starts the program with `CreateProcessW`, which finds a
name without a path as Windows does (the program's own directory, the current one, the
system directories, `%PATH%`, `.exe` added), and builds the command line by Microsoft's
rules for C programs ("Parsing C command-line arguments"), so arguments with spaces,
quotes and backslashes arrive as given. `dir` is `lpCurrentDirectory`; `input`, `output`
and `errors` are inheritable handles from `CreateFileW` given with `STARTF_USESTDHANDLES`
(the others inheritable copies of the program's own), `/dev/null` is `NUL`. The wait and
the timeout are `WaitForSingleObject`, a timed-out program is ended with
`TerminateProcess` and gives -14 as on Linux, the exit code is `GetExitCodeProcess`'s
whole 32 bits, and a program that can't be started gives 127. `openUrl` is
`ShellExecuteW` with "open". Not yet: the child inherits every inheritable handle of the
program (`PROC_THREAD_ATTRIBUTE_HANDLE_LIST` would limit it to its three, once threads
can open handles meanwhile); `openUrl` with a real address isn't tested, as Wine would
open a browser on the host.
`Files.windows.pst`: kernel32's file functions with UTF-16 paths; a `File` holds a
`HANDLE`, opened sharing reading, writing and deleting as a POSIX file is, not inherited.
Messages are `FormatMessageW`'s, in English when Windows has it (`Win32.errorMessage`,
for every unit). Permissions are the read-only attribute (`$80` decides; `fileInfo` gives
`$124`, `$1A4`, or `$1ED` for a directory, where Windows doesn't honor it); `removeFile`
clears it first, as unlink ignores a file's mode. `tryLock` locks one byte far past the
data (`LockFileEx` locks are mandatory), so it stays advisory. Appending is
`FILE_APPEND_DATA` alone, so `truncate` on such a file fails. `realPath` is
`GetFinalPathNameByHandleW` without `\\?\`; `rename` is `MoveFileExW` without
`MOVEFILE_COPY_ALLOWED`, so it stays atomic and fails across volumes as on Linux. A
symbolic link is a name-surrogate reparse point, of size 0. Case `build.windows` tests it
in Wine, which doesn't copy the read-only attribute in `CopyFileW`; links aren't tested.
Not yet: paths over `MAX_PATH` (`\\?\`). `WindowsPaths` cut UTF-8 characters when
looking for `:`, `.` and separators: it compares bytes now.
`Clock.windows.pst`: `now` from `GetSystemTimePreciseAsFileTime`, the monotonic clock
from `QueryPerformanceCounter`, and the time zones from ICU's C API in `icu.dll`
(Windows 10 1903 and later; ICU's data is the tz database, kept current by Windows
Update). Windows has no tzdata files, and its own API (`GetDynamicTimeZoneInformation`,
`EnumDynamicTimeZoneInformation`, `GetTimeZoneInformationForYear`) knows only Windows'
zones, one for many IANA zones, with no IANA names (mapping them takes CLDR's table, or
ICU's `ucal_getTimeZoneIDForWindowsID`) and rules a few years back at most, so ICU is
the only source of IANA names with their history. `zone(name)` walks ICU's transitions
(`ucal_getTimeZoneTransitionDate`) up to 2038, reads the zone's yearly rule from those
of 2038 and keeps it if it gives the same as ICU for 28 years (else the transitions go
up to 2200), and writes it all as TZif data for `Time.tzif`. Checked on Linux against
ICU 74 there: every zone's offsets match tzdata 2026f from 1900 to 2600 but where the
tz versions (2023c in ICU 74) or tzdata's backzone differ. Not tzdata's abbreviations:
ICU's English short names (`EST`, `GMT`) for a zone's present times, else `+01`.
`systemZone` is `TZ` or `ucal_getDefaultTimeZone`. A program that reads a zone imports
`icu.dll`; the others don't (unused external routines import nothing), so Net and
Sources don't need it. Wine 9 has no `icu.dll`, so case `build.windows` runs the clock
and only builds a program with zones: to test on Windows itself.
`Sources`, `Signals` and `Terminal` on Windows (2026-12-16). The integers of
`readable`/`writable` are, below 2^32, C runtime descriptors (`_get_osfhandle`, with the
invalid-parameter handler silenced, so `readable([0])` is standard input as in
`Prompts`); above, a kind in bits 32 and up over a 32-bit value, made by `Win32`'s
`socketWait(SOCKET)`, `handleWait(HANDLE)` and `windowSizeWait(columns, rows)`. Net's
Windows file gives `socketWait(s)` where Linux gives the descriptor. `wait` is
`WaitForMultipleObjects` on the console input, handles and one `WSAEventSelect` event per
socket (selected before the first look, so nothing is missed; sockets stay non-blocking,
as Net's are anyway), then asks each without waiting: console input by its records (key
presses that give bytes; the rest taken out), pipes by `PeekNamedPipe` every 10 ms,
sockets by `WSAPoll` plus `WSAEnumNetworkEvents`, a window size every 250 ms. At most 64
handles. Its monotonic clock is `QueryPerformanceCounter`, not `Clock`'s, until Clock has
a Windows file. `Signals`: a `SetConsoleCtrlHandler` handler sets a named event per signal
(`Local\pst-signal-PID-N`: the handler, on Windows' thread, finds it without globals and
without Pasthon's heap); Ctrl-C/Ctrl-Break are `Interrupt`, close/shutdown `Terminate` (the
handler sleeps, so the program has Windows' time limit to end), `WindowChanged` a change of
the console window's size, `Hangup` only from `raise`; `raise` without a `Signals` ends the
program with `STATUS_CONTROL_C_EXIT`. `Terminal`: the console's modes, VT processing turned
on by `colorEnabled` and raw mode, VT input and code page 65001 in raw mode, keys read with
`ReadConsoleW`. Tested with Wine (case `build.windows`, the console under `script`). Wine 9
gives no escape sequences for the arrows and other special keys in VT input mode, and a
Ctrl-C typed on its terminal stays a signal in raw mode: both only checked against
Microsoft's documentation. The runtime writes to a console as UTF-16 with
`WriteConsoleW` (`rt_win_console`), so text shows whole whatever the console's code page;
to a file or pipe it writes the UTF-8 bytes. `Terminal.pst` is one file for every
target; what differs per OS (terminal or not, size, escape sequences, raw mode, reading the
bytes typed) is in `TerminalSystem.pst` and `TerminalSystem.windows.pst`, so styles,
cursor and key decoding are written once. Not done: a pipe's wait polls.
`Net.windows.pst` (2026-12-16): Winsock 2. Winsock is started (`WSAStartup` 2.2) by the
first call that gets `WSANOTINITIALISED` (no globals to remember it in), and never
stopped. Sockets come from `WSASocketW` with `WSA_FLAG_NO_HANDLE_INHERIT` (accepted ones
get `SetHandleInformation`), made non-blocking with `FIONBIO`; every wait is
`Sources.wait` on `socketWait(s)`, which also sees a failed connection where `WSAPoll`
doesn't, and `fd` gives `socketWait(s)`. Names are looked up with `GetAddrInfoW` (UTF-16,
so names beyond ASCII work); an empty name is an error, as on Linux, where
`GetAddrInfoW` would give this machine's addresses. Constants and layouts from mingw's
headers: `AF_INET6` 23, `IPV6_V6ONLY` 27 (on by default on Windows, turned off as on
Linux), `ADDRINFOW` with `ai_canonname` before `ai_addr`. No `SO_REUSEADDR` on a
listener: on Windows it lets another socket take the port. A UDP receive passes over
`WSAECONNRESET` (an earlier datagram nobody took, which Linux doesn't report) and gives
a datagram cut to `max` on `WSAEMSGSIZE`. Messages are `errorMessage`'s. Case
`build.windows` tests it on Wine's loopback (TCP, UDP, refused, timeouts, closed
sockets, waits). Not checked on Windows itself: a refused connection takes about two
seconds there (Windows tries again), and `WSAPoll`'s missing report of a failed
connection on older Windows 10 is covered only by `Sources`' network events. Wine binds a
UDP socket to an address that isn't this machine's, and has no message for some Winsock
codes ("error 10048").

Step 5 started 2026-12-16: CI's Linux job builds the programs of `build.windows` for
Windows (`tests/windows/build.sh`), and a `windows-latest` job runs them
(`tests/windows/run.sh`, with Git Bash) and compares with `tests/windows/expected.out`.
That holds Wine's output so far, so the job may fail without failing the run
(`continue-on-error`) until its first output is checked and recorded: Windows words
its error messages its own way, and `zones.exe` reads ICU's time zones, which Wine lacks.
Then `continue-on-error` goes.

The compiler on Windows (2026-12-16): `pst release compiler/Pst.pst --target windows`
gives `pst.exe`, which runs with `units\` and `lib\` beside it. `HostPaths.windows.pst`
takes `\` and `/`, drive and UNC roots, and gives paths with `/`; `HostSystem` there makes
the host's target `windows`, so `build` names its output `X.exe` and `test` and `run`
build for Windows. Mcp waits for input with `Sources` instead of `poll`. Under Wine,
`pst.exe` checks, builds, tests, formats and runs programs, and builds itself into the
same bytes as the Linux compiler's `pst.exe`; `build.windows` builds and runs a program
with it, and the CI Windows job rebuilds the compiler with itself and compares. Releases
attach `pst-windows-x86_64.zip`. Left: the Windows job's first output checked and
recorded, then #34 closed.
Done 2026-12-16: programs build for Windows x86-64 (`--target windows`, PE32+ on UCRT), std has its Windows platform files, and the compiler runs on Windows and builds itself there into the same bytes as on Linux. CI runs `build.windows` under Wine and the programs and the compiler on `windows-latest` (tests/windows); releases attach `pst-windows-x86_64.zip`. Not done, for when a user needs it: `linkStatic` on Windows, debug symbols in the `.exe`, the libraries in lib/ that wrap Linux libraries (E0818 at the call).

### #193 Gtk's "leaves the source quiet" test fails under load again

library · bug · reported 2026-12-16, from three runs of `unit-tests` beside agents' builds

#97 made `quiets` wait for three quiet waits of 30 ms in a row. On 2026-12-16 the test
(`Gtk.pst:4161`, "setting a widget to what it shows leaves the source quiet") failed
three times in full or parallel runs, now as `quiets(ui): GTK kept the source ready`,
while other worktrees were building and testing; run alone it passes. The Gtk agent of
#186 to #188 measured 1 failure in 12 release runs, the same on master before its
changes. A flaky test can fail CI, which a tag needs to pass. Find what GTK does that
keeps the main context ready for 90 ms under load (redraws held back, an entry's
cursor blink, the frame clock), and make the test tell that apart from a setter's wake
for certain, not by a longer wait.
Done 2026-12-16: `ui(offscreen: true)`, which is for tests, turns off what moves by itself: the cursor's blinking and GTK's animations (`gtk-cursor-blink`, `gtk-enable-animations`), and the accessibility bridge (`NO_AT_BRIDGE`), whose retries on a machine without its bus (CI) woke the source. The combo's Escape test (#188), which failed once on CI, has the same cause. Sixteen runs of both, eight at a time under load, passed.

### #194 An alias of a record without fields isn't a value

language · bug · reported 2026-12-16, from porting Terminal to Windows (#34)

With `unit Core` exporting `Enter = record` and `Key = Character | Enter`, and `unit
Front` exporting `Enter = Core.Enter` and `Key = Core.Key`, a program using `Front`
that writes `let e: Key := Enter` gets E0306 "'Enter' is a type, not a value". SPEC §4
says an alias is fully interchangeable with its type, and the record's own name is a
value. It kept `Terminal.windows.pst` from sharing `Terminal.pst`'s types through a unit.
Done 2026-12-16: the type checker gives a name of an alias of a record without fields the record's type as a value, as the record's own name has. Case `build.alias-empty-record`, built and released.

### #192 A program can't say where its shared libraries are

tooling · request · 2026-12-16, from the Beeldvangst port

A library named in `external "libtdjson.so"` is found only on the loader's own path.
A library that no distribution packages (TDLib must be built by its user) then needs
`LD_LIBRARY_PATH` at every start, a file in `/etc/ld.so.conf.d`, or a copy in
`/usr/local/lib`. Asked for: a way to give the built program a run path, such as
`$ORIGIN/../lib`, on the `external` block or as an option of `pst build`.
Done 2026-12-16: as the user decided, a compiler directive beside `linkStatic`: `runPath(["$ORIGIN/../lib"])` before `program` writes the directories, joined by `:`, as the executable's `DT_RUNPATH`; `$ORIGIN` is the executable's directory, by the dynamic loader's rules. Each directory is a string or a constant holding one (SPEC §5.3). On a unit it is E0816; a Windows build leaves it out, as Windows looks for a DLL beside the executable first (SPEC §10.1). Case `build.run-path`.

### #191 `chooseSeveral` can't start with options ticked, or show one that can't be picked

library · request · 2026-12-16, from the Beeldvangst port

Beeldvangst's channel picker shows every channel with the ones that are switched on
already ticked, and the ones that forbid saving greyed out with the reason (Python's
`questionary.checkbox` with `checked` and `disabled`). `Prompts.chooseSeveral` and
`choosingSeveral` take only the options' texts, so every list starts with nothing ticked.
The port works around it: it writes `[on]` in the option's text and reads the picked
ones as "switch these over", which is harder to follow than ticks that show the state.

Asked for: `chooseSeveral(question, options:, ticked: List[Integer] := [], disabled:
Map[Integer, String] := [:])` or the like: the indexes ticked at the start, and options
shown dimmed with a reason that Space doesn't tick. Off a terminal an empty line would
then keep what was ticked.

Done 2026-12-16: `chooseSeveral(question, options:, ticked: List[Integer] := [],
disabled: Map[Integer, String] := [:])`, and `choosingSeveral` the same; `choose` and
`choosing` take `disabled` too. `ticked` holds the indexes ticked at the start; a key of
`disabled` is an option's index, its value the reason. A disabled option shows dimmed
with its reason after it, `  [ ] blue (no ink)`, wherever the cursor is, so the list
says why at a glance; the cursor can rest on it. In `chooseSeveral` it keeps the tick it
starts with: Space, Tab and Ctrl-A (which ticks or unticks only the enabled options
shown) leave it, so a ticked disabled option is one that is on and stays on. In
`choose`, Enter on it does nothing. Off a terminal the list shows `4) dark, deep purple
(out of stock)` and the question shows the start ticks as a line's default, `?
Channels? [red, green]`; an empty line keeps them, `none` unticks all (unless an option
is called that), and naming a disabled option that isn't ticked is refused with its
reason, `"blue" can't be picked: no ink`, and asked again; a ticked one stays ticked,
named or not. Beeldvangst's picker: `chooseSeveral("Channels", options: names, ticked:
on, disabled: [3: "forbids saving"])`. Parameters rather than a record per option:
existing calls keep their `List[String]`, `choose` shares `disabled`, and `ticked` means
nothing to `choose`.

### #186 Gtk: a placeholder on `textArea`

library · request · high priority · reported 2026-12-16, from did

`entry` takes a placeholder, `textArea` doesn't: GTK3's GtkTextView has none of its own.
did's custom background and custom data dialogs (iD's `custom_background.js` and
`custom_data.js`, did #143) use text areas with one ("Enter a URL template", "Enter a
URL"), and show none for now. Asked for: `textArea(ui, text, placeholder: String := "")`,
grey text shown while the area is empty and unfocused, as a browser's textarea shows its
placeholder.

Done 2026-12-16: `textArea(ui, text, placeholder := "")` shows `placeholder` in the
theme's dim colour (GTK's `dim-label` class) and the area's fixed-width font, where its
text starts, while the area is empty and doesn't have the focus; `setPlaceholder` sets
it on a text area too. GtkTextView has none of its own, so the area's view sits in a
GtkOverlay with a label over it that lets the pointer through; the label shows and hides
on the buffer's `changed` and the view's focus events, which are connected only once a
text area has a placeholder. did's custom background and custom data dialogs pass theirs
as `textArea(ui, "", placeholder: "Enter a URL template")`.

### #187 Gtk: Escape in a `combo` or `completingEntry` as an event

library · request · high priority · reported 2026-12-16, from did

iD's combobox dispatches `cancel` on Escape, and the role boxes of its membership and
member editors (`raw_membership_editor.js` line 727, `raw_member_editor.js` line 425) put
the original role back then. `completingEntry` closes its list on Escape without telling
the program, and `combo` gives nothing. Asked for: an event for the widget on Escape,
such as `EventKind.Cancel`, with the list closing as now. did #185 and #191 wait on it.

Done 2026-12-16: Escape gives the new `EventKind.Cancel` of the widget: in a
`completingEntry` (its list closing as before, also when it was closed already), in a
`combo`'s entry, and in a drop-down's open list (a `combo`'s or a `choice`'s), after the
list's `Closed`. A program puts the value from before back on `Cancel`, as iD's role
boxes do. Escape with no list open still goes on to the window, so a `dialogWindow`
still gives its `Quit` too.

### #188 Gtk: `calendar` gives Change when the user only browses to another month

library · bug · high priority · reported 2026-12-16, from did

`calendar` gives a Change on GTK's `day-selected`, and GTK sends that also when the user
only moves to another month or year with the arrows (`gtk_calendar_select_day` runs
after `month-changed`). A program can't tell "picked a day" from "browsed to another
month", so did's date field (iD's date picker in `input.js`, did #171) would write the
tag while the user browses; it takes a day on Commit (a double click) for now. Asked
for: Change only when a day is clicked, or an event of its own for moving to another
month or year.

Done 2026-12-16: a `calendar` gives `Change` only when the user picks a day: a click in
its grid of days or Space, also on a day of the month before or after, which it then
shows. Moving to another month or year (the arrows, an arrow held down, Ctrl with the
arrow keys, the wheel) gives the new `EventKind.Browse` instead, though GTK selects the
same day of the new month there (`calendarDate` gives it). GTK's documentation doesn't
give the order of its signals; the library tells the two apart by the day's month (a
day selected in the month shown is a pick) and, after a move, by the event GTK is
handling (a press in the grid's window or Space). did's date field writes on `Change`
and can ignore `Browse`. `simulateKey` now goes through `gtk_main_do_event`, as a real
key does.

### #190 `linkStatic` can't link libxml2: its `globals.o` holds `malloc`'s address

tooling · request · reported 2026-12-16, from porting batchpad (`~/dev/batchpad/pasthon`) · won't do: batchpad keeps `Xml`, so it doesn't need libxml2

A program that uses `TagSoup` and says `linkStatic(["z", "xml2"])` doesn't build:

```
error E0818: /usr/lib/x86_64-linux-gnu/libxml2.a(globals.o) needs the address of 'realloc'
from a shared library in its data, which static linking doesn't support
```

`globals.o` sets libxml2's allocator hooks in its data (`xmlMalloc = malloc`,
`xmlRealloc = realloc`, `xmlFree = free`, and the same for `xmlMallocAtomic` and
`xmlMemStrdup`), and `xmlReadMemory` needs that member. Nothing else in libxml2.a
(Ubuntu's 2.9.14) is in the way: no member has thread-local data or constructors. Its
`xmlIO.o` and `xzlib.o` call zlib and liblzma, so those archives come along. Asked for:
a pointer to a shared library's function in an archive member's data, as `ld` does
with a GOT entry or a copy relocation, so batchpad can link the XML reader in and stay
a binary that needs only libc. Until then batchpad links `TagSoup` against
`libxml2.so.2`, or keeps `Xml`.

Closed 2026-12-16, by the user. libxml2's recover mode didn't bring batchpad closer to
its Nim version: the XML it would read is `compare.py`'s own damaged copies (control
characters, a broken declaration), which `Xml` is right to refuse. First filed as #189,
a number the SHA-256 issue also took.

### #154 Files embedded in the executable

language · request · reported 2026-12-14, from porting Deflower (`~/dev/deflower/pasthon`)

Deflower's executable holds its help text and 12 built-in `.flo` files, which are source
files of their own, edited and tested as such. Nim has `staticRead("help.txt")`, as Go has
`//go:embed` and Rust `include_str!`. Pasthon has nothing like it, so the port has a
program (`tools/Embed.pst`) that writes them into a unit as text blocks, escaping `\`,
`{` and `"""`, the unit checked in next to its sources (700 lines), and a test that fails
when the two differ.

Asked for: a constant whose value is a file's contents, read when compiling, with a path
relative to the unit: as a `String` (an error when it isn't UTF-8) and as a `List[Byte]`.
A change of the file has to count as a change of the unit.

Decided 2026-12-15, by the user: a directive on the constant (SPEC §5.3), as compile-time
data is (`linkStatic`, #178's `generated`), not functions, which would look like calls
made when the program runs. The constant then has a type and no value:

```pascal
const
    embed("help.txt") Help: String
    embed("logo.png") Logo: List[Byte]
```

The type chooses how the file is read: a `String` (an error when the file isn't UTF-8) or
a `List[Byte]`. A constant without `= value` is allowed only with `embed`. The path is
relative to the unit, and the file counts as part of the unit when deciding what to
build again. (First decided as `fileText` and `fileBytes` functions; changed the same
day.)
Done 2026-12-16: as decided: `embed(path)` on a constant written with its type and no value. A `String` holds the file's text (E0820 when it isn't UTF-8), a `List[Byte]` its bytes; the path is relative to the unit. The compiler reads the file when it checks the unit, and the executable holds it as an immortal block in its data, as a string literal is, so using the constant costs nothing and a changed copy is copied first. A type without a value elsewhere, `embed` with a value, another type and a file that can't be read are E0820 (SPEC §5.1, §5.3). pst has no build cache, so a changed file is read again by the next build. Case `build.embed`.

### #148 `Env`: the user's directories

library · request · low priority · reported 2026-12-14, from the user, for Beeldvangst's port

A program keeps its settings, its data and its cache in the user's directories, and
`Env` gives only `env(name)`, so each program reads `HOME` and the `XDG_*` variables
itself and gets the rules half right. Asked for: `homeDir()`, and `configDir(app)`,
`dataDir(app)`, `cacheDir(app)` and `stateDir(app)` by the XDG Base Directory
Specification (`$XDG_CONFIG_HOME` or `~/.config`, `$XDG_DATA_HOME` or `~/.local/share`,
`$XDG_CACHE_HOME` or `~/.cache`, `$XDG_STATE_HOME` or `~/.local/state`; a variable that
isn't an absolute path is ignored), each as a `Result` when there is no home. `did`
would use them too. Windows has `%APPDATA%` and `%LOCALAPPDATA%`; for #34.

Decided 2026-12-15, by the user: built, as asked.
Done 2026-12-16: in `Env`: `homeDir()` (`HOME` if absolute, else the user database's `pw_dir`), and `configDir`, `dataDir`, `cacheDir` and `stateDir` of an application by the XDG Base Directory Specification, ignoring a variable that isn't an absolute path; each a `Result`, an error only without a home. They don't make the directory: `Files.makeDirs` does.

### #176 `pst fmt` leaves a long `for` expression on one line

formatter · suggestion · low priority · reported 2026-12-15, from the Lindeboom port

A `for` expression with no brackets of its own stays on one line, however long. Its only
groups are the indexes inside it, and §15's rule doesn't break those, so the line stays at
127 columns:

```pascal
function groupsIn(nfaStates: List[State], nfaAccepts: List[Accept], threads: List[Integer]): List[Integer]
    return for t in threads do if nfaStates[t div 2].accept >= 0 then nfaAccepts[nfaStates[t div 2].accept].group else continue
```

The same expression put in parentheses by hand is broken at its clauses, as commit c13d199
says ("a for expression breaks at its clauses however long"):

```pascal
    return (
        for t in threads
        do if nfaStates[t div 2].accept >= 0 then nfaAccepts[nfaStates[t div 2].accept].group else continue
    )
```

Suggestion: when a line is still too long, `pst fmt` could add those parentheses itself
around a `for` expression (and maybe an `if` expression) that is a whole `return`, `let`
or argument, and then break it at its clauses. The Lindeboom port worked around it with
a loop.

Decided 2026-12-15, by the user: yes. When a `for` or `if` expression that is a whole
`return` value, `let` or `var` value or argument still doesn't fit, `pst fmt` puts it in
parentheses and breaks it at its clauses, as it does for ones written in parentheses.
Done 2026-12-16: when a line still doesn't fit, `pst fmt` puts a `for` or `if` expression that is a whole `return`, `let` or `var` value or call argument in parentheses and breaks it at its clauses. A parenthesized `if` now breaks too: a line for each `if` or `else if` with its value and one for the last `else`, before `then` only for a clause that still doesn't fit, and at `and`/`or` only for a condition that still doesn't (SPEC §15.3). Five places in the repository changed. Case `fmt.long-conditionals`.

### #179 A test can't find the files next to its unit

library, tooling · request · reported 2026-12-15, from porting Deflower (`~/dev/deflower`)

`pst test` runs the tests in the current directory, so a path in a test is relative to
wherever `pst test` was started. `mpu6502/Specification.pst` checks its opcode table
against `opcodes.txt` next to it, and reads `mpu6502/opcodes.txt`: the test passes from
the project root and fails from `mpu6502/` (`panic P0005: get on Err`). Go runs each
package's tests in the package's directory; Rust has `env!("CARGO_MANIFEST_DIR")`.

Asked for: a way for a test to name a file relative to its own unit, such as the unit's
directory as a constant known when compiling, or `pst test` running each unit's tests in
that unit's directory.

Decided 2026-12-15, by the user: `pst test` runs each unit's tests with the unit's
directory as the current one, as Go does, so a relative path in a test is next to its
unit wherever `pst test` starts. Tests that read paths relative to the start directory
change with it.
Done 2026-12-16: `pst test` runs each file's tests with the file's directory as the current one (SPEC §13), so `opcodes.txt` in a test of `mpu6502/Specification.pst` is the one next to it, from the project root or from `mpu6502/`. None of the repository's tests read paths from the start directory. Case `test.unit-directory`.

### #178 `pst fmt -r` can't leave a directory alone

tooling · request · reported 2026-12-15, from porting Deflower (`~/dev/deflower`)

Deflower checks in the parser Lindeboom generates (`src/flo/`: `FloLexer.pst`,
`FloParser.pst`, `FloTree.pst`, `lindeboomRuntime/`), and a test fails when it differs
from a fresh generation. `pst fmt . -r` reformats those files too, so after every format
they have to be generated again, and `pst fmt . -r --check` always lists them.

Asked for: a way to keep files out of `pst fmt -r`, such as an `--exclude PATH` option, a
marker at the top of a generated file (as Go's `// Code generated ... DO NOT EDIT.`), or
a file listing what to skip; `pst check` and `pst test` needn't change.

Decided 2026-12-15, by the user: a `generated` directive at the top of the file, as
`linkStatic` is written, says it is generated; `pst fmt -r` and `pst fmt --check` skip
it, and `pst fmt FILE` on it says why. Lindeboom's generator writes it.
Done 2026-12-16: the directive `generated`, on the first line before `program` or `unit`, without arguments: `pst fmt` on a directory and `--check` skip the file silently, `pst fmt FILE` says why, and `pst lsp` and the MCP server's `pst_fmt` leave it alone too (SPEC §5.3, §15.3). Elsewhere it is E0816. Case `fmt.generated`. Lindeboom's generator is to write it.

### #185 An `if` of two variants in a list literal argument isn't fitted to the union

typecheck · bug · reported 2026-12-16, by the agent that wrote `Sqlite` (#46)

A list literal given for a `List[U]` parameter passes `U` on to plain items but not to
an `if` among them whose branches are different variants of `U`, so the `if` has no
type of its own and fails:

```pascal
procedure show(xs: List[U])  { U = A | B }
    ...
show([if flag then B() else A(2)])        { E0802: this branch is A, but the first is B }
show([A(1), if flag then B() else A(2)])  { E0300: expected A, found B }
```

The same `if` works as a `U` argument and in `let xs: List[U] := [A(1), if ...]`. Close
to #182, which fitted map literal arguments to each overload.
Done 2026-12-16: a list literal argument with an `if` among its items, for a routine with one candidate, is typed with the parameter's type, as a declared variable's is; others are fitted as before. Case `check.conditional-list-items`.
### #93 Reading and writing in pieces

library · request · low priority · reported 2026-12-08

`Files`, `Zlib`, `Archive`, `Json` and `Xml` work on whole buffers (`readAll`,
`compress(data)`). That holds until data is bigger than memory, or arrives over time (a
download). Free Pascal's answer is `TStream` and its subclasses. Pasthon's would be a
small reader and writer trait (as `Reflect`'s `Decoder` is), that files, memory,
decompression and `Curl` implement. Wait for a program that needs it.

A program that needs it (2026-12-14): the port of Beeldvangst (see #144) takes the
SHA-256 of videos of several gigabytes, and `Files` reads a piece only into a `Pointer`
(`readRaw`). The least it needs: `readBytes(f, count): Result[List[Byte], String]`,
which `Hashes`' `update` then takes piece by piece.

Decided 2026-12-15, by the user:

- Two traits, in a new std unit `Streams`: `InStream` to read from and `OutStream` to
  write to, not one stream for both as Free Pascal's `TStream`: what a kind can't do
  isn't there to call. A file opened to read is an `InStream`, one opened to write an
  `OutStream`.
- Reading fills a list the caller keeps between reads:
  `read(var s, var into: List[Byte], max): Result[Integer, String]`, the count, 0 at the
  end, so reading gigabytes makes no list per piece.
- Implemented where it pays: `File`, a buffer in memory, `Zlib` (compressing and
  decompressing as a stream), `Curl` (a download's body as it arrives) and the `Hashes`
  (as `OutStream`s). `Json`, `Xml` and `Archive` keep whole buffers until a program needs
  more.

Done 2026-12-16: a std unit `Streams` with the traits `InStream` (`read(var this, var into: List[Byte], max: Integer): Result[Integer, String]`) and `OutStream` (`write(var this, data: List[Byte]): Result[Done, String]`: all of the data or the error, so a count would say nothing; no `flush` or `finish` in the trait, as ending differs per kind, `finish` for a compressor, `close` for a file, `digest` for a hash, and `copy` mustn't end a target more may follow into), `copy(var source, var target, pieceSize)`, `readToEnd`, a `MemoryStream` (both ways; `contents`, `take`) and `fill` for one's own `read`. `Streams` uses only memory. `Files` gives `ref File` `read` and `write` itself (one type for both, so writing to a file opened to read is C's error, not a compile error), without using `Streams` (traits are structural), and still builds with v0.11. The hashes of `Hashes` are `OutStream`s (`write`). zlib: `deflating(target)` is an `OutStream` that compresses into another (`finish(var d)`), `inflating(source)` an `InStream` that decompresses what it reads from one. `Curl`: a download can't be an `InStream`, as `poll` never blocks and gives every request's responses, so `read` would have to wait and keep the others; `take(net, id, var into)` writes what came to an `OutStream` instead. `System`'s `resize` isn't exported, so a `read` reuses the list's block by setting the elements it has and `add`/`removeLast` for the rest. Hashing a 500 MB file with `copy(var file, var hash)`: 1.7 MB largest RSS; reading it alone takes 1.4 s, the SHA-256 31 s.
### #149 `Display`: tables, progress bars and log lines in a terminal

library · request · low priority · reported 2026-12-14, from the user, for Beeldvangst's port

`Terminal` gives styles and cursor movements as text, and a program builds everything
else itself. Python programs use rich for it, which is Python and can't be wrapped, so
what it does is written in Pasthon, on `Terminal`. Beeldvangst uses three things of it,
which most command-line programs want:

- **A table**: a title, columns with a header, each aligned left or right and as wide as
  its widest cell, cells cut or wrapped when the terminal is narrower, and borders in
  box-drawing characters or none. `toText(table, width)` gives the lines, so a table
  also goes to a file.
- **Progress bars**: one or more lines redrawn in place at the bottom, each with a
  description, a bar, a count (as bytes: `12.4/80.0 MB`), a rate and the time left;
  tasks are added, advanced and removed. Redrawn at most some times a second, whatever
  the number of updates.
- **Lines printed above the bars** while they show: a log line clears the bars, is
  written, and the bars are drawn again under it. This is what makes a unit of it: the
  bars and the log must go through one writer. With it, a log line's layout: the time,
  a level in its colour, the message.
- When the output isn't a terminal (a pipe, a file, systemd's journal): no bars, no
  colours, no cursor movements, plain lines; `NO_COLOR` as `Terminal.colorEnabled` has it.

It needs something std doesn't have: **the width of text on a terminal**, in columns,
`displayWidth(s)` in `Unicode` or `Terminal`: wide East Asian characters and most emoji
take two columns, combining marks and joiners none (UAX #11 and the emoji sequences;
`UnicodeData` gets the table). Channel names are full of emoji, and a table or a bar
that counts characters comes out crooked. #146's line editing needs it as well.

Not asked for: rich's markup language (`[bold]text[/bold]`; `Terminal.styled` does
that), syntax highlighting, Markdown, trees, panels and tracebacks.

Decided 2026-12-15, by the user: built, in `lib/`, not std. There is no C library like
rich; before writing it, alternatives are to be considered, in C (libfort for tables,
notcurses) and as designs from other languages (Rust's indicatif and comfy-table, Go's
lipgloss and bubbles). `displayWidth` on utf8proc's `charwidth` (current Unicode; libc's
`wcwidth` has old tables and no emoji sequences); needs the libutf8proc-dev headers.

2026-12-15: displayWidth is done: `TextWidth` in `lib/utf8proc`, on utf8proc's
`charwidth` and `grapheme_break_stateful` (Unicode 15.1 here). `displayWidth(s)` counts
by grapheme cluster, each as wide as its widest character, an emoji sequence (U+FE0F, a
flag, a ZWJ sequence, a skin tone) 2 and control characters 0; `graphemes(s)` gives the
clusters for #146's cursor; `fit(s, width)` cuts without splitting a cluster, `pad` and
`padStart` fill with spaces to a width in columns; `unicodeVersion()`. The tables,
progress bars and log lines are still to be written.

Done 2026-12-16: `Display` in `lib/display`, in Pasthon on `Terminal` and `TextWidth`.
Tables: `table(title, borders)`, `addColumn(t, header, align, overflow)`, `addRow`, and
`toText(t, width)` giving the lines: the title centred, each column as wide as its
widest cell; when that is too wide, the narrow columns keep their width and the wide
ones share the rest equally, their cells wrapped between words (`Overflow.Wrap`) or cut
with `…` (`Cut`); borders `Box`, `Rounded`, `Ascii` or `Spaces` (none, two spaces
between columns). Progress: `progress(stream, perSecond)` gives a `ref Progress`
(standard error by default, 10 redraws a second at most) with `addTask(p, description,
total, bytes)` (total -1 is unknown: a part of the bar goes to and fro), `advance`,
`setTotal`, `setDescription`, `removeTask(p, id, keep)`; a bar line is description, bar
(in half columns, `━` and `╸`), count, rate and time left, each part as wide as its
widest over the tasks so they line up, and the bar what is left. An advance redraws only
when the last redraw is `1000 div perSecond` ms old; `refresh(p)` draws a held-back
change and `source(p)` says when for `Sources.wait`. `log(p, level, message)`,
`printLine` and `printTable` clear the bars, write and draw them again in one write;
`logLine(time, level, message, color)` is the layout (`hh:mm:ss`, the level in its
colour padded to 7, the message). Not a terminal: only the lines, and a task kept at
removal as a line without the bar. Sizes are decimal (`12.4/80.0 MB`, kB = 1000 B):
what SI and IEC 80000-13 mean by kB and MB, and what rich's download column, GNOME and
macOS show; powers of 1024 would have to be written KiB and MiB. `Terminal.applyStyle`
is now exported, for a caller that checks `colorEnabled` once. The evaluation, from
their documentation: libfort makes tables well, but counts widths with its own simple
UAX #11 logic (no emoji sequences, unless a width function is passed in), has no
wrapping to a width, and would be a C dependency for some 300 lines of Pasthon; notcurses
is a whole terminal library (planes, explicit rendering, terminfo and libunistring at
least) whose CLI mode might keep bars at the bottom, far more than three things need.
Neither is clearly better, so it is Pasthon. From indicatif: one owner of the bottom
lines through which everything is written (`MultiProgress::println`: clear the bars,
write, draw them again), bars hidden when the stream isn't a terminal or `TERM` is
`dumb`, a redraw limit instead of a redraw per update (indicatif's 20 a second, here 10),
and its rate estimate: an average of the rates between updates weighted by how long each
lasted, decaying with age to 0.1 after 15 seconds, divided by the weight it has so far
(it starts at 0), and the time since the last update counted as a stall; so the time
left doesn't jump with how often a task advances. Not taken: its template language for
the line (a fixed layout is what was asked) and its second smoothing. From comfy-table:
a table of columns with an alignment each, a width to fit in, presets for the borders,
and wrapping by word and then by character; its constraint per column is left out. From
lipgloss: styles as values built by chained calls, which `Terminal` already has, and
colour decided once from the stream and dropped when it isn't a terminal; its table's
style function per cell is left out (`toText` gives plain lines, for a file too). From
bubbles: `ViewAs(percent)`, a bar rendered as text from a given state without the
terminal, here `render(p, now)` with the time passed in, which is what the tests use; its
spring animation of the bar is left out.
### #146 `Prompts`: questions in a terminal

library · request · low priority · reported 2026-12-14, from the user, for Beeldvangst's port

`Terminal` has styles, the cursor, raw mode and keys, and `IO.readln` reads a line. A
command-line program asks more than that, and each program would write it anew.
Beeldvangst uses questionary for it (what it shows with rich is #149). A unit `Prompts`,
written in Pasthon on `Terminal`:

- `ask(prompt)`: a line with editing (arrows, Home, End, Backspace, Delete, pasted text,
  characters of any width), a default, and a check that says why an answer is refused.
- `askSecret(prompt)`: the same without echo, for a password. Nothing in std reads
  without echo today except raw mode's single keys.
- `choose(prompt, options)`: one of a list, with the arrows and Enter; and
  `chooseSeveral`, with Space to tick, a filter typed in, and a list longer than the
  screen scrolling. Beeldvangst ticks the channels to download among all the user's.
- `confirm(prompt)`: yes or no.
- Each gives `None` on Ctrl-C or the end of input, puts the terminal back as it was,
  and reads plain lines when standard input isn't a terminal, so a script can answer.
  The keys come through `wait` (#32), so a program can go on with its network while it
  asks; `Terminal.readKey` has a timeout but no source.

Decided 2026-12-15, by the user: built, in `lib/`, not std. Written in Pasthon on
`Terminal`: libedit and readline edit a line with history but have no choosing from a
list, and ncurses' menus take the whole screen. Uses #149's `displayWidth`.

Done 2026-12-16: unit `Prompts` in `lib/prompts`, written in Pasthon on `Terminal` and `TextWidth`: `ask`, `askSecret`, `choose`, `chooseSeveral`, `confirm`, each blocking, and `asking`, `askingSecret`, `choosing`, `choosingSeveral`, `confirming` giving a `ref Prompt` to drive with `source`, `step` and `finished` beside other sources, its answer from `answer`, `choice`, `choices` or `confirmed`. Drawn on standard error, so standard output can go to a pipe; lines edited by grapheme cluster with readline's keys, a default shown dimmed, a check's reason shown under the line; lists filtered by what is typed and scrolled. `None` on Ctrl-C, Escape, Ctrl-D on an empty line or the end of the input; raw mode left and the cursor shown on every way out, a `Prompt` dropped early too. Off a terminal each reads a line (an option's text or number, several separated by commas, y/yes/n/no). `Terminal.source(r)` added for `wait`. The editing, the lists and the frames are pure and tested in the unit; case `lib.prompts` answers from a pipe, a release build under valgrind.

### #145 Signals as a source: ending cleanly on SIGTERM and Ctrl-C

library · request · medium priority · reported 2026-12-14, from the user, for Beeldvangst's port

A program that runs as a service is stopped with SIGTERM, and one in a terminal with
Ctrl-C (SIGINT). Today both end a Pasthon program at once: deferred statements don't
run, a file being written stays half, a database transaction is lost, a terminal in raw
mode stays raw. #32 left signals out until a program needs them, and #56 names the same
gap. Asked for, in `Sources` or a unit `Signals`: `signals([Signal.Terminate,
Signal.Interrupt])` gives a resource record that blocks those signals and reads them
from a `signalfd`; `source(s)` joins `wait`, and `poll(s)` gives the signals that came.
The program then leaves its loop and its `defer`s run. Also `Signal.Hangup` (reload the
configuration) and `Signal.WindowChanged` (a terminal's new size, for #146). Windows has
`SetConsoleCtrlHandler` instead, which calls on another thread; for #34.

Decided 2026-12-15, by the user: built, as asked.
Done 2026-12-16: unit `Signals` in std, as asked: `signals(which)` blocks them and reads them from a `signalfd`, `source` and `poll`, `raise` for tests; when the `Signals` goes the signals act again. Case `build.signals` stops a waiting program with SIGTERM from outside and its `defer` runs.

### #144 `Files`: renaming, permissions, locks, and writing at a place

library · request · medium priority · reported 2026-12-14, from the user, for Beeldvangst's port

`Files` opens a file to read or creates it anew, and removes it. A program that keeps
files safe needs more, all of it one libc call each. Beeldvangst
(`~/dev/telegram_downloader`, the user's: it downloads the photos and videos of chosen
Telegram channels) is to be ported from Python to Pasthon, and needs these:

- `rename(path, to)` (`rename`): a download is written as `name.part` and gets its real
  name when it is whole. Atomic within one file system; says so when it isn't one.
- Opening a file to append, and to write without truncating, with `seek(f, position)`
  and `position(f)`: a broken download goes on where it stopped. `truncate(f, size)`.
- `sync(f)` (`fsync`), for what must be on disk before the database says it is.
- `setPermissions(path, mode)` (`chmod`) and the mode in `FileInfo`: a session file is
  as good as a password and gets `$180`, its directory `$1C0`.
- `makeDirs(path)`: the directory with every parent that is missing (`makeDir` makes
  one level and fails on an existing one).
- A lock on a file, `tryLock(f): Result[Boolean, String]` and `unlock` (`flock`, not
  blocking), released when the file closes: one process per session.
- `copyFile` and `removeTree` aren't needed here, but belong in the same list if they
  are missing.

Windows has all of these under other names (`MoveFileEx`, `LockFileEx`,
`FlushFileBuffers`), permissions excepted; for #34's platform file.

Decided 2026-12-15, by the user: built, as asked.
Done 2026-12-16: in `Files`: `rename(path, newPath)` (says when the two are on different file systems), `openToWrite` and `openToAppend`, `seek`, `position`, `truncate`, `sync`, `tryLock` and `unlock` (`flock`), `setPermissions` and `FileInfo.permissions`, `makeDirs`, and also `copyFile` (with the permissions) and `removeTree` (not following links). The new ones give `Result[Done, String]`.

### #159 `Json.toString` copies the text once per level

library · speed · reported 2026-12-15, from porting batchpad (`~/dev/batchpad/pasthon`), from measurements

`toString` of an array or object joins the texts of its items, which were joined from
their items, so every character is copied (and counted, in `rt_utf8_len`) once for each
level it is in. `quote` also makes a `String` of every character, for keys too. A file of
4.3 MB with 160,000 objects `{"code":12,"color":3}`, four levels deep (`--unchecked`,
less the time of parsing it):

| | time | instructions |
|---|---|---|
| `toString(j)` | 0.81 s | 3.65 billion |
| the same with one list of parts | 0.19 s | 1.13 billion |
| Nim's `$` | 0.08 s | |

The second line is a trial outside the library, with the same text as a result: a
procedure `put(var parts: List[String], j: JValue)` that adds the pieces of every level to
one list, which is joined once at the end, and that adds a string between two quotes as it
is when no character in it needs an escape. `quote` could have that second part as well,
and for strings that do need escapes add the stretches between them, not characters.

Decided 2026-12-15, by the user: now, with #158: one list of parts for the whole text.
Done 2026-12-15: `toString` adds every piece to one list, joined once, and a string with nothing to escape is added whole. A 3.5 MB file of 160,000 objects four levels deep: 548 ms to 311 ms, 4.1 to 2.5 billion instructions; deeper documents, as batchpad's, gain more. What is left is mostly releasing the parts and `join`.

### #158 `List`: appending a whole list, and what `add` costs per byte

runtime · library · speed · reported 2026-12-15, from porting batchpad (`~/dev/batchpad/pasthon`), from measurements

There is no way to append a list to another one in place. `xs := concat(xs, ys)` copies
`xs` every time, so building a file from parts that way is quadratic, and a loop with
`add` pays for every byte: `add` calls `rt_list_resize`, which grows by one element and
clears it, and then stores `x`. `Files.readAllBytes` is such a loop too.

50 million bytes, `user` time less that of making the source list, checked and
`--unchecked` (C: `gcc -O1`):

| | checked | `--unchecked` | C |
|---|---|---|---|
| `for b in source do add(var out, b)` | 0.9 s | 0.7 s | 0.07 s |
| `readAllBytes` of a file of that size | 0.9 s | 0.8 s | |
| `concat(source, source)`, 100 million | 0.3 s | 0.15 s | 0.04 s |
| the source: `for i := 1 to count do 7` | 0.77 s | 0.65 s | 0.01 s |

In batchpad, writing a preview picture of 6.6 million pixels is 0.9 s, 58% of it in
`System.add[Byte]` and what it calls (68% for a BMP); the Nim version takes 0.5 s.

Suggested, the simplest first:

- `append(var xs, ys: List[T])` in `System`: one resize that keeps the spare room `add`
  relies on, and a `memcpy` when `T` holds no references. `concat` can use the same copy.
- `readAllBytes` resizing once and copying the buffer (and `Zlib`'s `append`, the same
  loop over C memory).
- `add` storing straight into spare room, and calling the runtime only to grow.
- A comprehension over a range has a known length: resize once, then store.

Decided 2026-12-15, by the user: now, with #159, and feeding #138's List measurements:
a capacity, growth by a factor, and appending a list in place. Before choosing, a wide
evaluation of the algorithms: growth factors and what other languages' lists use (Java's
`ArrayList`, Go's slices, Rust's `Vec`, Nim's `seq`, CPython's list), with measurements.
Done 2026-12-15: `append(var xs, ys)` in System, written in place by the compiler as `rt_list_append`: the list grows once and the elements are copied with `memcpy`, retained only when they are counted. `add` gained #155's fast path. `C.bytesFromC(p, count): List[Byte]` copies C memory into a list with one `memcpy` (Zlib uses it; `Files.readAllBytes` can once the seed has it). Measured: 100,000 parts of 500 bytes appended in 0.04 s (was 0.19 s; CPython's bytearray 0.064 s). Growth, surveyed: Java 1.5x from 10, CPython about 1.125x, Nim 2x to 32 KiB then 1.5x, libstdc++ 2x; in Pasthon 1.5x and 2x measured the same in time and memory, as glibc's `realloc` grows a large block in place, so doubling stays. Also: a `var` parameter and one that isn't need no names between them (E0530, SPEC §6.4).

### #155 `add` to a list costs five times an element write

code generator, runtime · speed · reported 2026-12-15, from porting Lindeboom (`~/dev/lindeboom/pasthon`), from measurements

Instructions an iteration (`perf stat -e instructions:u`, `--unchecked`, 10 million
rounds), where the empty loop, which adds to a total, is 11:

| body | instructions |
|---|---|
| `ys[i and 1023] := i` | 24 |
| `add(var ys, i)`, `ys` growing to 10 million | 117 |
| `add(var ys, j)`, a new list for every 16, with its making and freeing | 152 |

`System.add` is `resize(var xs, n + 1)` and then `xs[n] := x`. Of the 117, 32% is
`rt_list_resize`, 29% `add` itself, 16% `rt_release` and 13% libc's `memset`, called to
clear one element that is written right after. In the parser generator it was the
second or third thing in every profile: building Lua's lexer spent 47% of its time in
`add[Integer]`, what it calls included, and parsing Lua 14%.

Suggested: a fast path in `add`. When the list is unshared and has room, write the
element behind the last one and raise the length; no clearing, and nothing to release,
as there was no element. Only the other cases call the runtime, which then needn't clear
the element that `add` fills either. `for ... do x` as an expression may gain from the
same path.
Done 2026-12-15: the suggested fast path, written in place by the compiler where `add` is called (SPEC §4.6): a list that is its variable's own and has room gets the element stored behind the last one and its count raised; only a shared or full one calls `rt_list_resize`. `add(var ys, i)` growing to 10 million went from 117 instructions an iteration to 24 (0.22 s to 0.10 s; C at -O1 0.08 s, Nim 0.33 s).
### #46 `Sqlite`: an embedded database, on SQLite

library · request · medium priority · reported 2026-12-06

A library on SQLite (`libsqlite3.so.0`), in `lib/sqlite`: a database as a resource
record, prepared statements with bound parameters (never text pasted into SQL),
rows read as typed values, transactions, and errors with SQLite's message. Uses:
application data, caches (did's tiles and presets), queues, test fixtures, reading
other programs' databases.

Needed by the port of Beeldvangst to Pasthon (2026-12-14, see #144), which keeps its
channels, the media it has seen (with each file's SHA-256 as text) and the bytes
downloaded per day in SQLite. Beyond the list above it uses: `Integer`, `String` and
null as parameters and columns, a script of several statements at once (its schema), and
`PRAGMA`s as ordinary statements (WAL, a busy timeout, `table_info` read as rows).

Done 2026-12-15: `lib/sqlite/Sqlite.pst` binds SQLite 3 as the issue asks: `openDatabase`
(a file or `":memory:"`, read-only, read-write or creating) gives a `Database`;
`exec` runs a script of statements, `execute` one statement with parameters and gives
the rows it changed, `query` and `queryRow` read rows. Parameters are `SqlValue`s
(`SqlNull`, `SqlInteger`, `SqlReal`, `SqlText`, `SqlBlob`) bound to the `?`s in order,
counted against the statement's; a `Row` is read with `row[i]` or `row["name"]` and
`asInteger`, `asReal`, `asText`, `asBlob`, `isNull`. `prepare` keeps a `Statement` to run
again, or to `bind` and `step` through its rows. `begin` gives a `Transaction` that
`commit` or `rollback` ends and that is rolled back when it goes uncommitted;
`lastInsertRowid`, `changes` and `inTransaction` read the connection. Errors are
SQLite's message; `Database`, `Statement` and `Transaction` are resource records. SPEC
§14.1 has its row.
### #147 `QrCode`: QR codes

library · request · low priority · reported 2026-12-14, from the user, for Beeldvangst's port

Telegram logs a new device in by a QR code that the phone scans; other programs show
one for a link, a Wi-Fi network or a payment. A unit in `lib/qrcode`: `encode(text,
level)` and `encode(bytes, level)` give the code as a square of dark and light modules,
with the smallest version that fits and the error correction asked for; `toText(code)`
draws it for a terminal with half-block characters and the quiet zone around it, in
both colour orders, as terminals are dark or light; `Cairo` can draw the modules as
squares. To decide: written in Pasthon (Reed-Solomon over GF(256), the eight masks and
their penalties, the format and version bits: some 600 lines, no dependency) or on
libqrencode (`libqrencode.so.4`, installed here). Reading a QR code from an image is
not asked for.

Decided 2026-12-15, by the user: a binding to libqrencode (`libqrencode.so.4`), in
`lib/qrencode`, with `toText` drawing it in Pasthon. Needs the libqrencode-dev headers.

Done 2026-12-15: `lib/qrencode/QrCode.pst`, on libqrencode. `encode(text, level)` (`QRcode_encodeString`, 8-bit mode for what is not digits or upper-case letters, so UTF-8 stays UTF-8; a text with a NUL goes as its bytes) and `encode(bytes, level)` (`QRcode_encodeData`), `Level` `L`, `M`, `Q`, `H`, give `Result[Code, String]` in the smallest version: a `Code` holds `version`, `width` and `modules[y][x]` (`true` dark), copied out and the `QRcode` freed at once. `ERANGE` is "the data doesn't fit in a QR code at level X", any other failure errno's message (empty data is "Invalid argument"). `toText(code, invert := false)` draws two module rows per line in half blocks with the quiet zone of 4 modules; by default the characters are the light modules, for a dark terminal, and `invert` makes them the dark ones. CI installs `libqrencode4`. The module matrix was not compared with `qrencode -t ASCII`: the tool isn't installed.
### #161 `Xml`: no way to read a text that breaks a rule of XML

library · request · reported 2026-12-15, from porting batchpad (`~/dev/batchpad/pasthon`)

`parse` stops at the first mistake: for a control character in text or in an attribute
value it gives "a control character, which XML doesn't allow at line 3, column 92". That
is what XML 1.0 says, and expat and libxml2 refuse the same texts. Nim's `parseXml` reads
on, so a Tiled map with one damaged byte in a name that Nim's batchpad still converts is
refused by the port. It came up with files damaged on purpose, for a test; no real file
with this is known, so it isn't urgent.

Asked for, if it's wanted at all: a choice to read on, off unless given, as libxml2 has in
`xmllint --recover` (which leaves the character out and goes on), for instance
`parse(s, recover: true)`. Strict should stay the default.

Decided 2026-12-15, by the user: Beautiful Soup has no C version; what it uses to read
broken markup is lxml, which is libxml2. So: a binding to libxml2 (`lib/libxml2`): XML
with its recover mode, and its HTML parser, giving a tree. `Xml` itself stays strict.
Needs the libxml2-dev headers.

Done 2026-12-15: `lib/libxml2/TagSoup.pst`, on `libxml2.so.2`. `readXml(text)` reads XML
in libxml2's recover mode and `readHtml(text)` with its HTML parser; both give a `Soup`,
`Xml`'s `Document` (so code reads both trees alike) with the `Issue`s libxml2 reported
(line, column, severity, message). The tree is built in Pasthon and libxml2's freed at
once. libxml2 2.9.14 drops the rest of an element whose attribute holds a control
character, so those characters are left out before libxml2 reads the text, each
reported: the Tiled map of the report keeps its layers. Entities a DTD declares are
expanded within ten times the text's size, external ones not read. `findAll` and
`findFirst` find elements by name and attribute values.

### #177 No type for "nothing", so a routine that can fail but gives nothing has no `Result`

language · request · reported 2026-12-15, from porting Deflower (`~/dev/deflower`)

A routine that can fail needs a `Result[T, String]`, but when it has nothing to give on
success there is no `T` for it: no unit type, no `Ok()`. The Deflower port declares its
own empty record for it (`Results.Done`, in 6 units), and its port of Mpu6502 returns a
count nobody reads (`Assemblers.add` and `assemble` give `Result[Integer, String]`),
where Nim has `Result[void, string]`, Rust `Result<(), E>` and Java a `void` method that
throws. Every program that does this invents its own name.

Asked for: a standard type with one value (`Done`, `Unit`, `()`), with `Ok` taking no
argument for it, and `try` on such a result as a statement.

Done 2026-12-15, as the user decided: System exports `Done`, a record without fields
(one static block), for `Result[Done, E]` and `return Ok(Done)`. `try e` alone is
allowed when its value is a record without fields; any other value it drops is E0502,
like an ignored call: `_ := try e` (the compiler's parser had 60, now written so). Falling
off the end stays an error: `return Ok(Done)` is written; #184 reconsiders such a
function as a procedure that can fail. A unit's own `Done` is now ambiguous with
System's where both are visible. SPEC §4.8, §9.2; case check.try-statement.

### #182 A map literal argument isn't checked against each overload's parameter

language · high priority · reported 2026-12-15, from did (#76: iD's localizer port)

With `Replacement = String | Integer` and `t(id: String, r: Map[String, Replacement] :=
[:])` alone, `t("a", ["k": "v"])` compiles: the literal's values become `Replacement`s.
When another unit's `t(x: Integer, s: String)` is visible too, the same call is `E0511: no
overload of 't' takes (String, Map[String, String])`: the map literal is typed on its own
before an overload is chosen. A list literal whose items have one type is checked against
each candidate (`u("a", ["v"])` works there), but one with items of several variants
isn't (`u("a", ["v", 1])`: `E0511`), nor is a map literal with values of several
(`["k": 1, "j": "w"]`). did has about 130 such calls.

Asked for: list and map literal arguments, empty ones included, checked against each
candidate's parameter type, so a variant becomes its union under overloading too.

Done 2026-12-15: a map literal argument is fitted to each candidate's parameter, as a list
literal is (typed quietly first, then checked as the chosen parameter's type), and a
number literal item fits a union with `Integer` or `Real` as a variant, so a list mixing
them does too. With one candidate the parameter's type is still the literal's hint. SPEC
§6.7 says how a call picks its candidate (it said exact only), and §4.7 that the
conversion reaches into map literals. Case build.overloaded-literal-arguments.

### #181 `Intl.formatNumber` to a number of significant digits

library · request · high priority · reported 2026-12-15, from did (#76: iD's `util/units.ts`,
`toLocaleString(locale, { maximumSignificantDigits })`)

Asked for: `formatNumber` with `maxSignificantDigits`, as JavaScript's
`maximumSignificantDigits`: `("en", 1234.5678, 4)` is `1,235`, `("en", 0.123456, 4)` is
`0.1235`, `("en", 12.5, 4)` is `12.5`. And to confirm that a negative number that rounds to
zero keeps its sign, as in JavaScript: `("en", -0.1)` with no fraction digits is `-0`.

Done 2026-12-15: `formatNumber` takes `maxSignificantDigits` (above 0: ICU's significant
digits, at least 1, at most that many, as JavaScript's `maximumSignificantDigits`). A
negative number that rounds to zero is `-0`, as in JavaScript; a test says so.

### #180 `Intl`: a locale tag's parts, as JavaScript's `Intl.Locale`

library · request · high priority · reported 2026-12-15, from did (#108: iD's
`utilExpandLocaleCode`, `util/localizer.ts`)

Asked for: `locale(tag: String): Option[Locale]`, with `Locale(language, script, region,
variants, baseName)`. `script`, `region` and `variants` are "" when absent, and `baseName`
is the canonical tag without extensions, aliases replaced: `cnr` is `sr-ME`, `tl` is `fil`,
`cmn-SG` is `zh-SG`, `mi-u-sd-nzwko` is `mi`, `en-gb` is `en-GB`. `None` for what isn't a
tag (`""`, `"123invalid"`). And `maximize` of a `Locale`, giving one, so the script and
region of the maximized form can be read.

iD's spec, which did will port: `en` → `[en-Latn-US, en-US, en-Latn, en]`; `cnr` →
`[cnr, sr-Latn-ME, sr-ME, sr-Latn, sr]`; `cmn-SG` → `[cmn-SG, cmn, zh-Hans-SG, zh-SG,
zh-Hans, zh]`; `en-GB-oxendict` → `[en-GB-oxendict, en-Latn-GB, en-GB, en-Latn, en]`; `tl`
→ `[tl, fil-Latn-PH, fil-PH, fil-Latn, fil]`.

Done 2026-12-15: `Intl.locale(tag)` gives a `Locale` (`language`, `script`, `region`,
`variants`, `baseName`), canonical by Unicode TR 35 Annex C over CLDR's alias data in
ICU (`metadata`, `alias`): ICU's C API doesn't replace aliases, only its C++ does, so the
rules are in Pasthon. `maximize(l: Locale)` gives a `Locale`; `maximize(tag)`
canonicalizes first, so `cnr` is `sr-Latn-ME`.

### #162 `Xml` takes control characters in comments, CDATA and instructions, and any XML declaration

bug · library · reported 2026-12-15, from porting batchpad (`~/dev/batchpad/pasthon`)

A control character is refused in text and attribute values, but `upTo`, which reads
comments, CDATA sections and processing instructions, doesn't look for them. And what is in
`<?xml ...?>` is only searched for another encoding. `parse` gives `Ok` for all of these
(`^A` stands for the byte 1), which expat and libxml2 refuse:

```
<a><!--^A--></a>
<a><![CDATA[^A]]></a>
<a><?p ^A?></a>
<?xml?><a/>
<?xml nonsense?><a/>
<?xml version=1.0"?><a/>
<?XML version="1.0"?><a/>
```

Found by comparing with expat on 60,000 copies of a small document with one or two bytes
changed: 11,847 that expat refuses were read, all of them damaged in the declaration (the
document had no comment, CDATA section or instruction; those were tried by hand). The other
way round, 134 were refused for a name such as `:`, which is right with namespaces
(expat wasn't asked for them).

Done 2026-12-15: comments, CDATA sections and processing instructions refuse a control
character as text does, and the XML declaration is read by its grammar (XML 1.0 §2.8):
`version` with a `1.` number, then `encoding` (UTF-8 or ASCII) and `standalone` (`yes`
or `no`) if there, in that order, quoted, with white space between. `<?XML` and the
other cases of `xml` are reserved names. Tests in lib/xml/Xml.pst.

### #164 `pst test` refuses a program with `linkStatic` when its tests don't call the library

bug · tooling · reported 2026-12-15, from porting batchpad (`~/dev/batchpad/pasthon`)

`pst run` works for this program, but `pst test` on its folder doesn't compile it, and
exits 2:

```
linkStatic(["z"])

program Packs

uses IO, Zlib

writeln("{length(compress([1, 2, 3]))}")
```

```
Packs.pst:1:13: error E0818: nothing this program calls is in 'libz.so.1'; take 'z' out of 'linkStatic'
1 passed, 0 failed, 1 file doesn't compile: its tests didn't run
```

The program's own statements aren't part of a test build, so nothing calls zlib there, and
the advice is wrong: `z` is needed to build the program. So `pst test DIR -r` can't pass on
any folder that holds such a program. Asked for: no `E0818` for an unused library in a
test build.

Done 2026-12-15: a test build no longer reports E0818 for a library in `linkStatic` that
nothing it builds calls; the library is only not linked into it. Case build.link-static.

### #153 An unbalanced `{` in a comment gives an error far from it

diagnostics · reported 2026-12-14, from porting Deflower (`~/dev/deflower/pasthon`)

Comments nest (SPEC §2), so a comment that mentions a single `{` runs on into the code,
up to a `}` somewhere else, which may be inside a string:

```
{ A block starts with { on its own line. }
procedure first()
    writeln("one")

procedure second()
    writeln("'}' ends it")
```

The only messages are `E0008: unterminated char literal` and `char literal must contain
exactly one character` on the last line. In Deflower the two places were 120 lines apart,
and finding the cause took cutting the file in half repeatedly. `\{` in a comment doesn't
help either, though it is how a string writes the brace.

Asked for: when a lexical or syntax error follows a comment that nests and spans lines, a
note at that comment, as "the comment that starts at line 1 ends here". The guide
(`docs/writing-pasthon.md`) doesn't mention nesting; one line there would help too.

Done 2026-12-15: a comment records where its first nested `{` is, and the first lexical
or syntax error after a comment over several lines with one says where the comment
starts, where that brace is and where it ends. SPEC §2.3 and docs/writing-pasthon.md say
that comments nest and to write braces in pairs in them. Case check.nested-comment.

### #152 `Some(x)` of a union's variant doesn't fit a generic `add`

language · reported 2026-12-14, from porting Deflower (`~/dev/deflower/pasthon`)

With `Term = Number | Name`, `Some(Number(value: 1))` is accepted where an `Option[Term]`
is expected: as an argument of `procedure show(term: Option[Term])` and in an assignment.
But not here:

```
var terms: List[Option[Term]] := []
add(var terms, Some(Number(value: 2)))
```

`E0511: no overload of 'add' takes (List[Option[Term]], Some[Number])`. The list already
fixes `T` as `Option[Term]`, so the second argument could be checked against that. Now it
takes a variable in between: `let term: Term := Number(value: 2)`, then
`add(var terms, Some(term))`. If it stays as it is, the message could suggest that.

Done 2026-12-15: when a call argument doesn't fit its parameter as typed on its own, but
its type is a generic record that the parameter's type, once the other arguments fixed it,
is too (or has as a variant: `Some[Number]` and `Option[Term]`), the argument is checked
as that type is expected, as it is when the parameter's type is known from the start. The
trial check leaves no diagnostics or index entries behind (`Symbols.truncate`). Case
build.variant-in-generic-call.

### #157 A comprehension in a constant doesn't know its own variable

bug · reported 2026-12-15, from porting Lindeboom (`~/dev/lindeboom/pasthon`)

```
type
    Color = (Red, Green)

const
    Colors = for c in Color do c
    Squares = for i := 1 to 4 do i * i
```

`E0100: unknown name 'c'` and `unknown name 'i'`, at the uses after `do`. The same
expressions work in a `let`, and as a constant through a function (`Colors = colors()`,
with `return for c in Color do c`), which is the way round it. SPEC §5.1 says a constant
can be a call, a list, a map or a record, built when it is first used, so a
comprehension should fit. A use of such a constant then gives a second, misleading error:
`length(Colors)` is `E0510: call to 'length' is ambiguous`.

If it stays an error, it should say that a constant can't hold a comprehension.

Done 2026-12-15: a constant's value is resolved in a context of its own, as a routine's
body is, so the variables of a `for` expression are known after `do`; the misleading
E0510 that followed is gone with it. Case build.comprehension-constants.

### #163 A record that holds a `Map` of itself overflows the compiler's stack

bug · reported 2026-12-15, from porting Lindeboom (`~/dev/lindeboom/pasthon`)

```
program T

uses IO

type
    Tree = record
        sons: Map[String, Tree]

let t := Tree(sons: [:])
writeln("{length(t.sons)}")
```

`pst build` ends with `panic P0013: stack overflow`, with no place in the program; the
seed compiler does too. `pst check` accepts this one, but overflows as well when a union
that holds such a map is compared with `=`. With `List[Tree]` or `Map[String, ref Tree]`
in its place it builds and runs.

Such a type is an ordinary thing to write: the variables a closure keeps, in an
interpreter (`Closure = record` with `variables: Map[String, Value]`, where `Value` is
`Number | Closure`), or a JSON object. Lindeboom's MiniML example keeps a
`List[Binding]` because of it.

Done 2026-12-15: the guard that ends the built-in trait check of a recursive type was kept
per checker, and `boundsHold` (through an operator routine's bounds, such as `Map`'s
`equals`) made a new checker each time, so the check started over without end. The guard
is now in `Env`, shared by all checkers. Case build.map-of-itself.

### #150 `pst fmt` adds a comma that breaks a parenthesised comprehension

tooling · bug · high priority · reported 2026-12-14, from porting Deflower (`~/dev/deflower/pasthon`)

A comprehension in parentheses of its own that doesn't fit on its line comes out of
`pst fmt` joined to one line and with a comma after it, which no longer compiles:

```
writeln(join(
    (
        for name in names
        do if startsWith(name, prefix: "f") then "{name} starts with the letter f" else "{name} does not at all"
    ),
    separator: ", ",
))
```

becomes

```
        for name in names do if startsWith(...) then "..." else "...",
    ),
```

and `pst check` says `E0040: expected ')', found ','`. Parentheses around one expression
aren't a list, so they take no trailing comma. The line break before `do` is also lost,
which leaves a line of 130 characters; breaking there again would keep it readable.
`pst fmt` could check that what it wrote still parses, and leave the file alone if not.

Done 2026-12-15: a `(` right after an opening bracket (`join((`, `[(`) is taken for a
parenthesized expression, not a call's arguments, so it gets no trailing comma and its `for`
expression breaks before `for` and `do` (case fmt.paren-expr-in-call). And `pst fmt`
now parses what it would write: if the file parsed and the result wouldn't, it leaves the
file alone with E0050, as the issue suggested.

### #165 A constant that holds a `ref` is a mutable global

language · bug · high priority · reported 2026-12-15, from porting Lindeboom (`~/dev/lindeboom/pasthon`)

```
program C

uses IO

type
    Box = record
        count: Integer

function box(): ref Box
    return new(Box(count: 0))

const
    Shared = box()

procedure bump()
    inc(var Shared.count)

bump()
bump()
writeln("{Shared.count}")
```

prints `2`, with no error or warning. SPEC §3.3 says there are no mutable global
variables, and §11.2 builds on that: threads share nothing, so refcounts needn't be
atomic. A constant built by a call at its first use (§5.1) that returns a `ref` is
shared by every routine, can be changed through, and would be shared by threads.

Found while looking for a way to give the compiler's `parse` one prediction cache for
all files (#143): it works, and takes `pst check compiler/Pst.pst` with the generated
parser from 12.5 s to 10 s. Either a constant's type must be `Sendable` (no `ref`,
`Weak`, `Ptr` or `Pointer`), or what is reached through one must be read-only. If
caches like this one are wanted, a deliberate form (per thread) would be better than
this hole.

Decided (the user, 2026-12-15): a constant's type must be `Sendable` (§11.2: no `ref`,
`Weak`, `Ptr` or `Pointer` in it), a compile error otherwise; constants of records, lists,
maps and strings are unaffected. No language form for shared caches: a cache like the
parser's is a value its caller makes and passes, as the compiler passes its other state.

Found 2026-12-15 while implementing it: the check (E0819) rejects 54 constants in did,
all compiled regexes (`ref Regex`, which holds PCRE2's code and a match buffer that every
match writes into). Waits on #174 (unchangeable resource records as
constants), whose rule replaces this one: a constant's type must be unchangeable, not
`Sendable`. Landed with #174 in 9387a73: E0819 now rejects a constant whose type can be
changed through a `ref`, `Weak`, `Ptr` or `Pointer` in it; a `ref` to a `const record`
(Regex) is allowed.

Closed 2026-12-15 by #174 (9387a73): a constant's type must be unchangeable (E0819).

### #173 Debug and release builds in place of `--unchecked`

tooling · request · medium priority · reported 2026-12-15, by the user

`--unchecked` (SPEC §15.2, §15.4) is a flag each `build`, `run` and `test` may be given,
and nobody gives it: not the release workflow, not scripts/, not did or
tweedehands-zoeker. So every program that is handed out, the compiler's own releases
included, is the checked build that is meant for developing it, and nothing says which
build a program should be shipped as. Asked for: as in Visual Studio, two builds, a debug
build and a release build, so that the build made to hand out is a choice of its own and
not a flag that is forgotten.

To decide:
- the names (`--release`, and what the default is), and whether `--unchecked` goes;
- what a release build drops and keeps: today `--unchecked` drops overflow, subrange and
  contract checks and `rt_quarantine` and keeps `assert`, division by zero and null
  pointers (§1 item 4, §11);
- where a program's release build is made: the release workflow, and did's and
  tweedehands-zoeker's builds;
- testing both: `pst test` and tests/Run.pst in each build, so that the release build is
  the one that is tested before it is handed out.
- `--profile` (SPEC §15.4), the third flag: it keeps the symbol table and gives the
  runtime's routines and calls into C frames of their own, and SPEC says to profile an
  `--unchecked --profile` build, as the time a checked one spends on its checks misleads.
  Whether it stays a flag that only a release build takes, becomes a build of its own (a
  release build with frames and symbols, as Visual Studio's profiling of a release
  build), or goes with release builds keeping their symbols.

Decided (the user, 2026-12-15), after Visual Studio's Debug and Release configurations, and
so that an agent (or a person) ends up with the right build without having to remember it:
- *Two commands.* `pst build` makes a debug build, as `run` and `test` do; `pst release`
  makes the build to hand out, with `build`'s arguments. Making something to ship is a
  command of its own, which `pst help` and the docs list next to `build`. `--unchecked`
  goes.
- *Visible.* `pst build` ends its output with a line saying it made a debug build and that
  `pst release` makes the one to hand out: agents read command output when they decide.
  docs/writing-pasthon.md, which agents read first, and SPEC §15 say to ship and to
  benchmark only release builds; the release workflow and did's and tweedehands-zoeker's
  builds use `pst release`.
- *What release drops:* what `--unchecked` drops today (overflow, subrange and contract
  checks, the leak report, the quarantine of freed blocks); `assert`, bounds, division by
  zero and null checks stay.
- *Profiling and testing.* A release build keeps its symbol table, as Visual Studio's
  Release writes its symbols. `--profile` only adds the frames, and is refused on a debug
  build, so that a profile is never of the wrong build. CI runs the unit tests and the
  examples in both builds; the release workflow builds with `pst release`.

- *Tests in a release build:* `pst test --release`, a flag on `test` only, as tests are run
  and never handed out; tests/Run.pst passes it on for the cases CI runs in both builds.

Done 2026-12-15: `pst release` and `pst test --release`; `pst build` says it made a debug
build; `--unchecked` and `--profile` on a debug build are usage errors that name `pst
release`. A release build keeps its symbol table, and, unlike `--unchecked`, its bounds
checks (list elements and `slice`), so that it has no undefined behaviour outside `unsafe`
(SPEC §1). Bootstrap makes stages 2 and 3 with `pst release`; CI runs the unit tests and
the examples in both builds (unit-tests.release, examples.*). SPEC §15.2 and
docs/writing-pasthon.md describe the two builds.

### #174 Unchangeable resource records as constants

language · design · high priority · reported 2026-12-15, by the user, from #165 · fixed in 9387a73

A design to review before any code. Decided so far, by the user, 2026-12-15: one mechanism
for cleanup, `destroy` (§11.1), kept (widening it to resource records as values is #175);
a C function that leaves what a pointer points to alone takes it as a `const` parameter; a
resource record is unchangeable only when its unit declares it so; a constant needs a type
that can't be changed, which is not the same as `Sendable`. Then, 2026-12-15: the syntax is
`R = const record`; a constant's `destroy` runs when the program ends normally; only a
resource record with a `Pointer` field can be unchangeable; Regex moves first, the others
when needed.

**The problem.** Every C object a unit wraps is a resource record (§11.1): a record holding
a `Pointer`, behind `ref`, whose `destroy` frees it. Regex (PCRE2's code and match data),
Curl, Gtk's objects, Html (gumbo's output) all have this shape. #165 makes a constant's
type `Sendable`, so none of these can be a constant: did's 54 compiled regexes
(`const X = compile("...")`) fail with E0819. Yet a compiled pattern is read-only: C's
`pcre2_match` takes a `const pcre2_code *`. (`Intl` opens ICU's formatters again on every
call; it could keep them in a `ref` record its caller passes, but chose not to.)

`Sendable` holds two properties: a value may cross threads, and what it reaches can't be
changed. A constant needs only the second if constants are built per thread. That isn't
decided: §11.2 says the constants built at first use must be made per-thread or locked
once there are threads. Per-thread is assumed here; with a lock, an unchangeable resource
record would also have to be safe to use from several threads at once.

**The design.**

1. *`const` parameters.* A routine of an `external` block may take a `Pointer` (or `Ptr[T]`)
   parameter as `const`, where the C header has `const T *`: C leaves what it points to
   alone. The compiler doesn't read C headers (§10), so, as with layouts and signatures,
   `const` is the binding's claim and nothing checks it: an unchangeable record is only as
   sound as the bindings it goes to.
2. *Unchangeable resource records.* A unit declares a resource record unchangeable as
   `R = const record`: the keyword `const`, which needs no new reserved word. It must hold
   a `Pointer` (or `Ptr[T]`) field; a record of other values, such as a `File` with its
   descriptor, can't be declared so, as what the OS keeps for it changes with every use
   and nothing in C marks it read-only. Its fields are set when it is made and can't be assigned or passed as `var`
   afterwards, also in its own unit (`destroy` aside). The compiler checks, in that unit,
   which alone can read its private fields, that its other fields are `Sendable` values or
   unchangeable resource records, and that the value of a `Pointer` field goes only to
   `const` parameters: wherever it goes, not just where `r.code` is written, so also when
   it is first put in a local, passed to a routine of the unit, or returned from one.
3. *Constants.* A constant's type must be unchangeable: `Sendable` values, `ref R` of an
   unchangeable resource record `R`, and records, lists and maps of those. Through such a
   `ref` nothing can be changed, so sharing it shares no state. This replaces #165's rule.
   `Sendable` stays "may cross threads" (§11.2) and doesn't take in resource records.

Regex then splits as Java's `Pattern` and `Matcher` do:
```
type
    Code = const record
        code: Pointer
    MatchData = record
        data: Pointer

procedure destroy(var c: Code)
    pcre2CodeFree(c.code)
```
A `Pattern` holding a `ref Code` may be a constant (`const X = compile("...")`). Each match
makes its own `MatchData`, or a `Matcher` holds one.

*At exit.* A constant built at first use is kept to the end. When the program ends
normally, the constants built are released, last built first, so their `destroy` runs (it
frees pcre2's code) and the checked build's leak report (§11) stays exact. `halt` and
panics skip this, as they skip every `destroy` (§11.1).

*First unit.* Regex: `Pattern` holds a `ref Code`, matching makes its own `MatchData`.
Intl, Curl and Html follow when one of them needs it.

**Open point.** Threads (§11.2): whether constants are per-thread or locked (see above),
and whether an unchangeable resource record may be sent, as its refcount isn't atomic.
This waits for threads and doesn't hold up the rest.

#165 waits on this: its check (E0819) is written but not committed, and it lands with the
rule of point 3.

Done 2026-12-15: `const` parameters (E0906), `const record` (E1104 to E1106), the constant
rule (E0819, which lands #165 with it) and the release of constants at the end of the
program, in both builds. Regex is a `const record`: each match makes its own match data,
so its API stays as it was. The rule that a `const record`'s pointer goes only to `const`
parameters is kept by allowing it only directly as such an argument (or in its destroy
hook), not by following it through variables.

### #172 HTML fragments as sanitized Pango markup

library · request · high priority · reported 2026-12-15, from did (its issue #135) · fixed in 90a6813

OSM note comments come with an `html` field (`<p>See <a href="https://…"
rel="nofollow">this</a><br/>and more</p>`), which iD shows through its
`utilSanitizeHTML` (DOMPurify) with the links clickable. did can't turn HTML into markup
for `Gtk.markupLabel`. Asked for: a unit that reads an HTML fragment as browsers do,
forgiving errors (libxml2's HTML parser or another Linux library), and gives Pango markup
that is safe to show: text escaped, `<a href>` kept for http, https and mailto only,
`<b>`/`<strong>`, `<i>`/`<em>`, `<code>`/`<tt>`, `<br>` as a line break, `<p>` as
paragraphs, lists as bullets, and everything else (scripts, styles, attributes)
dropped, as `Markdown.toPango` does for Markdown: `Html.toPango(html)`.
lib/gumbo/Html.pst over gumbo 0.12 (`libgumbo.so.2`, the HTML Standard's parsing): `parse(html)` gives `Node`s (`Element`, `Text`), `toPango(html)` or `toPango(nodes)` sanitized Pango markup: text escaped, `<a href>` for http, https and mailto only (no nested links), `b`/`strong`, `i`/`em`, `code`/`tt`, `s`, `u`, `sub`/`sup`, `br`, paragraphs, headings in bold, lists with bullets or numbers, `pre` kept; scripts, styles, forms and attributes dropped, other elements by their text, whitespace collapsed as HTML does. Gumbo's options are built in Pasthon (its allocator and deallocator as function fields, #166), as C keeps `kGumboDefaultOptions` where Pasthon can't take its address. CI installs libgumbo2.

### #94 Translation and locales

library · request · high priority · reported 2026-12-08 · fixed in 9a7308c

Programs show English text, and numbers and dates as `toString` writes them. Free Pascal
has `gettext` for translated strings and `FormatSettings` for the locale's way of writing
numbers and dates. Wait for a program with users in another language.

did is now such a program (2026-12-15): its issues #76 and #109 need the locale's way of
writing numbers, its plural rules, and its date, month, weekday and relative-time patterns
(iD uses `Intl`). Decided (the user): wrap ICU (`libicui18n`/`libicuuc`): `unum` for
numbers, `uplrules` for plurals, `udat`/`ureldatefmt` for dates and relative times,
`uloc` for likely subtags. ICU's C symbols carry its version (`unum_open_74`), so the
binding names the version the distribution has.
lib/icu/Intl.pst over ICU 74: `formatNumber`, `formatInteger`, `parseNumber` (unum), `pluralCategory` (uplrules), `formatDate` from a TR 35 skeleton in a `Zone` or for a `LocalDate` (udatpg + udat), `formatRelative` (ureldatefmt, with `numeric` and `style`), `languageName` (uldn), `maximize` (likely subtags). CI installs libicu74. Translated strings (`gettext`) are not part of it: did brings iD's own translations, and no program asks for a catalog format.

### #171 `Gtk`: a translucent tint over a widget's theme background

library · request · high priority · reported 2026-12-15, from did (its issue #140) · fixed in 0e68ea3

`setBackground` (#134) paints an opaque colour in place of the theme's background. iD's
save button is instead tinted on top of it: `background-image: linear-gradient(0,
var(--accent-color), var(--accent-color))`, the accent going from `#fff0` through `#ff08`
(yellow, alpha $88) at 50 changes to `#f008` (red) at 100. Asked for: `setTint(ui,
widget, color: Option[Integer])` with a colour as $RRGGBBAA, laid over the theme's
background (its background-color left alone); `None` takes it away.
`setTint(ui, widget, color: Option[Integer])`: a CSS provider of its own on the widget (above `setBackground`'s) with `background-image: linear-gradient(rgba, rgba)` of the colour, the theme's background-color left as it is; `None` removes it. Checked in snapshots: $FF000088 over the theme's white button gives (255, 127, 127). `setBackground` and `setTint` share `restyle`.

### #170 `Gtk`: the most characters an entry or text area takes

library · request · high priority · reported 2026-12-15, from did's issue #135 · fixed in 3cb966b

iD's note editor caps a comment at 1000 characters (its textarea's `maxlength`); did's
judgment of its issue #135 says the text area has no maximum length, and Turbo Pasthon
had no issue for it. Asked for: a maximum number of characters for a `textArea` (GTK's
text view has none) and an `entry`, typing and pasting past it cut off where they go.
`setMaxLength(ui, widget, count)`: an `entry` or `combo` by `gtk_entry_set_max_length`; a `textArea` cuts what its buffer holds past `count` characters just before the cursor, where it was typed or pasted, on each change. 0 for no limit.

### #169 `Gtk`: a scroller's scroll events, and keeping it from scrolling

library · request · high priority · reported 2026-12-15, from did's issues #202–#205 · fixed in 3cb966b

iD's walkthrough keeps the inspector from scrolling while a step waits (`wheel.intro`
cancelled, building.js, point.js). did's judgments of its issues #202–#205 list "scroll
events on a scroller" among the Pasthon features they need; #130 and #131 gave the
others (the overlay, widget positions, blocked keys, a drop-down's open state), but not
this. Asked for: `Scroll` events from a scroller, as a canvas gives them, and a way to
keep the wheel and touchpad from moving it while the events still come.
`scrollEvents(ui, scroller, block := false)`: a scroller's `Scroll` events (`delta` as a canvas has it), and with `block` its "scroll-event" handler stops GTK's, so the wheel and touchpad don't move it while the events still come; called again it changes `block`. `simulateWheel` for tests.

### #134 `Gtk`: small widget features

library · request · high priority · reported 2026-12-14, from did · fixed in a480b45

- a check box's mixed state (`gtk_toggle_button_set_inconsistent`): iD's map features
  shows a feature kind hidden by zoom as neither on nor off (did #192);
- a toggle button with an icon, for the geolocate button that stays on (did #149);
- radio buttons, for iD's radio fields (did #173);
- a widget's background colour (a CSS provider per widget): the save button's colour
  grows with the number of changes (did #140);
- file filters in `openDialog` (`gtk_file_filter`): GPX, KML, GeoJSON (did #143);
- a calendar (GtkCalendar, in a popover) for date fields (did #171);
- an animated image (GdkPixbufAnimation) for the field help's GIFs (did #134);
- the hovered item of a drop-down (did #185);
- pointer events or drag-and-drop on rows of a box, to reorder relation members by
  dragging (did #191).
In `Gtk`: `setMixed(ui, widget, on)` (GTK's inconsistent state) and `isActive`; `iconToggle(ui, icon, tooltip)`; `radios(ui, options, selected, vertical := true)`, a group with a hidden button so that none can be on (-1), giving `Commit` with the `index` chosen, `selected` and `setSelected` (for a `choice` too); `setBackground(ui, widget, color: Option[Integer])`, a CSS provider on the widget; `FileFilter(name, patterns)` for `openDialog` and `saveDialog`, the patterns in either case; `calendar(ui, date: LocalDate)` (`Change` on a day, `Commit` on a double click, `calendarDate`, `setCalendarDate`), for a `popoverButton`; `animation(ui, path)` (GdkPixbufAnimation); a `choice`'s open list gives `Highlight` with the option under the pointer (-1 off it); `rowPointer(ui, column)`: `MouseDown`, `MouseMove` and `MouseUp` of a column with the row under the pointer as `index`, for did to drag relation members (pointer events chosen over GTK's drag-and-drop), and `simulatePointer` for tests.

### #136 A Markdown parser

library · request · high priority · reported 2026-12-14, from did · fixed in fd78fae

iD shows Osmose's issue texts and the help pages from Markdown (marked). Asked for: a
CommonMark parser giving a tree, or Pango markup (with #128), with paragraphs, lists,
emphasis, code and links. did issue #112.
lib/md4c, `Markdown` on md4c (`libmd4c.so.0`, CommonMark 0.30): `parse(text, flavor := Flavor.CommonMark)` gives a tree of `Block`s and `Inline`s, as Json's `JValue` is one; `Flavor.GitHub` adds tables, strikethrough, task lists and links without `<>`, as marked reads by default. `toPango(blocks)` gives markup for `Gtk.markupLabel` (#128): headings larger, emphasis, code in `<tt>`, links clickable, list items after a bullet, number or ballot box, tables as rows between bars, raw HTML shown as written. Entities by WHATWG's list (`HtmlEntities`, from tools/HtmlEntities.pst), `decodeEntity`. CI installs libmd4c0. Needed #166.

### #166 A C record's field of a function type

language · request · high priority · reported 2026-12-15, from the user, for #136 · fixed in fd78fae

C libraries take their callbacks in a struct of function pointers (md4c's `MD_PARSER`,
GLib's `GSourceFuncs`), and Pasthon had no way to fill one: a function type as a C
record's field was `E0901`, and `cast` doesn't take a function. Asked for: a C record
may have a field of a C-compatible function type, set by construction or assignment to a
top-level function or a lambda that captures nothing (`E0808` otherwise), with the
callback's signature checked; reading it back is an error, as C's pointer is no Pasthon
function value.
SPEC §10.3 and §10.5: a field of a function type in a C record holds the thunk C calls the routine through (`callback` in Emit, as for an external routine's parameter), set by construction or assignment; a capturing lambda set to it is `E0808`, reading it `E0901`. Case CInterop.function_fields; `Markdown` (#136) fills md4c's `MD_PARSER` with it.

### #160 `pst fmt`: a long list of short items fills its lines, not one per line

tooling · request · high priority · reported 2026-12-14, from the user · fixed in 0523e72

When a bracketed group doesn't fit on its line, `pst fmt` (SPEC §15.3) puts each item on
a line of its own. For a long list of short items that wastes the page: Deflower's
`pasthon/mpu6502/Specification.pst` has the 6502's mnemonics as an enum of about 80
names of three letters, one per line. Asked for: when a group must break and has more
than ten items, put as many on a line as fit, each with its comma and a single space
after it (no padding into columns, which only line up in a fixed-width font). Items with
a comment, named arguments and map entries (`name: value`, a form), and items holding a
group that breaks stay one per line.
When a broken group has more than ten items, its items fill the lines, as many as fit, each with its comma and one space after it (`fills`, `renderFilled` in compiler/Fmt.pst); named arguments, map entries, items with comments and items holding a broken group stay one per line. The repository is formatted by it; the two lists of a document's lines in tests (Args' help text, Toml's example) became text blocks. Case fmt.columns.

### #131 `Gtk`: key events from text entries, blocking keys, menu closing and combo open state

library · request · high priority · reported 2026-12-14, from did · fixed in e361f35

Key events come from canvases and the window (#119), not from entries. iD's raw tag
editor moves on when `=` is typed in a key; the walkthrough blocks typing in the search
while it waits. A menu's closing and its place, and a drop-down's being open, are steps
of the walkthrough too. Asked for: Key events from an entry (with the entry as widget,
and a way to stop a key from reaching it), a menu's closed event (`deactivate`) and
rectangle, and a combo's open state (`popup-shown`). did issues #184, #201–#205.
`entryKeys(ui, widget)`: an entry's keys as `Key`/`KeyUp` events of the entry, before it types them. `blockKeys(ui, widget, keys)`: keys (as `Event.key` has them, or `AllKeys`) that don't reach the entry or the window, given as events still. A menu gives `Closed` when it goes (`deactivate`), and its place is `bounds(ui, menu, window)` (#130). A `combo` or `choice` gives `Opened` and `Closed` with its list (`notify::popup-shown`), and `isOpen` says which it is.

### #130 `Gtk`: an overlay over the window, modal windows, and widget positions

library · request · high priority · reported 2026-12-14, from did · fixed in e361f35

iD's walkthrough curtain darkens the whole page except a hole around the part it
explains, with a tooltip box beside it; the loading screen blocks the page; iD's own
modals (confirm, shortcuts, custom background) hold any content and close on Escape.
`Gtk` has only `message`, `ask`, `askText` and `confirm`. Asked for:
- a drawing layer over the whole window (GtkOverlay) that passes input through a hole
  (an input shape), drawn by the program like a canvas;
- a widget's position and size in the window (`gtk_widget_translate_coordinates`, its
  allocation), to put the hole around a sidebar part;
- a modal window holding the program's widgets, transient for the main window,
  answering through the normal event loop (no nested loop), closed by Escape;
- scrolling a widget into view inside a scroller (its vadjustment).
did issues #131, #136, #144, #168, #201–#208.
`overlay(ui, window)`: a canvas laid over the window's content (a GtkOverlay put between the window and it), hidden until `setVisible`, drawn with `present`; it takes the input but inside its hole, `setHole(ui, overlay, hole: Option[Bounds])`, through its GDK window's input shape. `bounds(ui, widget, window): Option[Bounds]`: where a widget is in a window, by translating coordinates, or for a widget in another window (a menu `popup` showed) by the windows' places on the screen. `scrollIntoView(ui, widget)`: the scroller it is in clamps its page to it. `dialogWindow(ui, parent, title, width, height)`: a modal window transient for `parent`, filled and shown as a `window`, Escape giving its `Quit` as its close button does; its events come through `poll`, with no loop of its own.

### #132 `Gtk`: key events with the hardware key and Meta/Super

library · request · high priority · reported 2026-12-14, from did · fixed in 1186021

iD's util/keybinding.ts matches a shortcut by the character typed and, failing that,
by the key's code (`event.code`), so ⌘Z works on any layout, and it knows the Meta
key. A Key event has the keyval and Shift/Ctrl/Alt only. Asked for: the hardware
keycode, or the keyval of the layout's first group (`hardware_keycode`, `group`), and
the Meta and Super modifiers. did issue #102.
A `Key` or `KeyUp` event has `keycode` (the hardware key) and `baseKey` (what the first layout's group gives on that key without modifiers, in `key`'s form), so a shortcut can be found by its place on any layout, and `meta` and `super` (the state with GDK's virtual modifiers added). `simulateKey` takes `state` and sends the hardware code of the key.

### #133 `Gtk`: whether the focused widget has selected text

library · request · high priority · reported 2026-12-14, from did · fixed in 84ac538

iD's Ctrl+C copies the selected features only when no text is selected on the page.
Asked for: `hasSelectedText(ui, window)`: whether the focus widget is a label, an entry
or a text view with a selection (`gtk_label_get_selection_bounds`,
`gtk_editable_get_selection_bounds`, `gtk_text_buffer_get_has_selection`).
did issue #99.
`hasSelectedText(ui, window)`: whether the window's focus is an entry (any GtkEditable), a text area or a selectable label with text selected.

### #129 `Gtk`: a resizable split (GtkPaned)

library · request · high priority · reported 2026-12-14, from did · fixed in 84ac538

iD's sidebar has a resizer: dragged to set its width, dragged to the edge to collapse
it, double-clicked to toggle it. Asked for: a paned of two widgets with its position
set by the program and reported when the user drags it (`notify::position`), and a
double click on its handle. did issue #130.
`split(ui, first, second, position, vertical := false)`: a GtkPaned, `first` keeping its size when the window grows, both able to shrink to nothing (to collapse). The handle's position changing gives `Change` with the position as `index` (`notify::position`; the program's `setPosition` doesn't), and a double click on the handle's window a `DoubleClick`. `position`, `setPosition`, `simulateHandleDoubleClick`.

### #127 `Gtk`: an entry with a completing drop-down list

library · request · high priority · reported 2026-12-14, from did · fixed in bbffd75

iD's combo fields (ui/combobox.js, about 570 lines) are an input whose list opens under
it as one types, filled and filtered by the program (from taginfo, as answers come),
with the typed text completed inline (the rest selected), arrow keys moving through the
list, Enter or Tab accepting, Escape closing, and the hovered item highlighted. `Gtk`
has `combo`/`choice` drop-downs only. Asked for: an entry with a program-filled list
(GtkEntryCompletion with a match function that accepts all, or an entry with a popover
list), events for typing, moving through and choosing items and for the hovered item,
and inline completion. did issues #122, #137, #170, #185, #190.
`completingEntry(ui, text, placeholder)`: an entry with a list in a popover under it, which doesn't take the focus. The program fills it with the existing `setSuggestions(ui, widget, options, complete := true)`, which now also takes a completing entry, so did's calls for combos stay as they were. With `complete`, after typing at the end the first option starting with the typed text (in either case) completes it inline, the rest selected and the option highlighted; deleting doesn't complete. Up and Down move through the list (opening it), and the pointer over it highlights: the new `Highlight` event with `index`. Enter, Tab or a click chooses the highlighted option: the entry holds it, and a `Commit` gives its `index`. Escape and leaving the field close the list. `highlighted`, `suggestionsOpen`, and `simulateTyping` for tests.

### #128 `Gtk`: labels with Pango markup and links

library · request · high priority · reported 2026-12-14, from did · fixed in 939adcd

`label` and `setText` escape every text through `markup` (Gtk.pst:948-958). iD shows
much text as HTML: help pages with links and keys, the note comments with author
links, a changeset's id as a link, the privacy paragraph, Osmose's descriptions,
field help with emphasis. Asked for: `markupLabel(ui, markup)` and `setMarkup`, taking
Pango markup as given (the caller escapes), with `<a href>` links that open in the
browser (`activate-link`, or as an event if the program wants to handle it).
did issues #126, #134, #135, #147, #150, #151.
`markupLabel(ui, markup, openLinks := true)` and `setMarkup(ui, widget, markup)` show Pango markup as given, with `<a href>` links; `markupEscape(text)` escapes text for it, attribute values included. Markup GTK can't read is shown as plain text, tags and all, rather than an empty label (checked with Pango, links read as spans, as GTK reads them). With `openLinks` false a link comes as the new `Link` event, its address in the new `Event.text`, and GTK doesn't open it. `simulateLink(ui, widget, uri)` for tests.

### #137 `Strings`: character classes by Unicode

library · request · high priority · reported 2026-12-14, from the user · fixed in c725602

Since #135 `upperCase` and `lowerCase` follow Unicode, but `isUpper`, `isLower`,
`isLetter` and `isLetterOrDigit` are still ASCII only: `isUpper('É')` is false while
`lowerCase('É')` is `é`. They should follow Unicode too: `isUpper` and `isLower` its
Uppercase and Lowercase properties, `isLetter` the letter categories (L). `isDigit`
stays `0` to `9`, as number parsing reads only those. What needs ASCII, as identifiers
(SPEC §2) and unit names do, gets `isAsciiLetter`.
`isUpper` and `isLower` follow Unicode's Uppercase and Lowercase properties, `isLetter` the letter categories of every script, `isLetterOrDigit` a letter or `0` to `9`; ASCII characters take a fast path. New `isAsciiLetter`, which the Lexer (identifiers), Resolve (unit names) and Time (zone names) now use. The ranges come from `tools/UnicodeTables.pst`, which now also fills in the ranges UnicodeData.txt gives by their first and last code points (CJK, Hangul, Tangut). `isLetter` was checked against the general categories of every code point: equal but for CJK Extension I, new in 15.1.

### #135 Unicode: normalization and full case mapping

library · request · high priority · reported 2026-12-14, from did · fixed in aa8624e

iD strips diacritics for its searches (`utilStripDiacritics`: NFD, then the marks
taken out with `\p{Dia}`), lower-cases with full Unicode rules, and cleans tag values
to NFC (`utilCleanOsmString`). `Strings.lowerCase` is ASCII only and nothing
normalizes. glib has both (`g_utf8_normalize`, `g_utf8_strdown`, `g_utf8_strup`).
Asked for: `normalize(s, form)` (NFC, NFD, NFKC, NFKD) and full lower and upper
casing. did issues #111, #113.
Decided: in std with tables of its own, not on glib, whose casing follows the process locale; and full casing in `Strings` itself. `Strings.upperCase`/`lowerCase` of a String follow Unicode's full case mapping for every language (SpecialCasing's unconditional mappings and Final_Sigma); of a Char, the simple mapping. ASCII text keeps its fast path. New `Unicode.normalize(s, form)` with `NormalForm` (NFC, NFD, NFKC, NFKD). The tables are in `std/UnicodeData.pst`, written by `tools/UnicodeTables.pst` from the Unicode 15.1 database files; a program that doesn't use them doesn't carry them. Checked against an independent implementation for every code point and Unicode's normalization test cases: all equal. Diacritics as iD strips them: `normalize(s, NFD)`, then PCRE2's `\p{Dia}`.

### #123 `Gtk`: which touch a pointer event comes from

library · request · reported 2026-12-14, from did · fixed in 6b57dca

Pointer events carry `pointerType` (Mouse, Touch, Pen) but no id, so two fingers on
the canvas can't be told apart. iD's behavior/select.js keeps its events per
`pointerId`: with one finger on the selection, a tap with a second adds to it. GTK gives
every touch its own `GdkEventSequence` (`gdk_event_get_event_sequence`), from
TOUCH_BEGIN to TOUCH_END or TOUCH_CANCEL. Asked for: a `pointerId: Integer` on pointer
events: the same number for the mouse each time, and one per touch sequence while it
lasts, as the DOM's `pointerId` is. The canvas would also need touch events turned on
(`GDK_TOUCH_MASK`) and the touches passed on as pointer down, move, up and cancel.
Decided: touches and gestures both. A canvas takes touch events (GDK_TOUCH_MASK, "touch-event") and gives each touch as `MouseDown`, `MouseMove`, `MouseUp` or the new `MouseCancel`, with `pointerType` Touch and the new `Event.pointerId` (1 the mouse, 2 a pen, from 3 on one per GdkEventSequence while it lasts). Its handler lets GTK's own handling go on, so `LongPress` and `Pinch` still come; GTK's emulated mouse events of a touch are left out, so the first finger doesn't come twice. Moves merge in the queue only per pointer. `simulateTouch(ui, widget, finger, phase, x, y)` for tests.

### #125 Reading a photo's EXIF data

library · request · reported 2026-12-14, from did · fixed in 5ec9443

iD's svg/local_photos.ts shows the user's own photos on the map, with exifr reading
from each JPEG (and PNG, HEIC) its GPS position, the time it was taken, and the
direction the camera faced (`GPSImgDirection`), and the orientation to show it the right
way up. Pasthon can't read EXIF. The system has libexif and gexiv2 (on Exiv2), and GDK's
pixbuf reads only the orientation. Asked for: a library that reads a photo's EXIF tags,
with at least latitude and longitude (as decimal degrees, signed by their references),
the date taken, the image direction and the orientation; missing tags as None.
Decided: on gexiv2 (Exiv2), which reads JPEG, PNG, HEIC and more where libexif reads JPEG only, and gives any tag as well as the asked ones. New library `lib/gexiv2`, unit `Exif`: `openPhoto(path)`, `openPhotoBytes(bytes)`, `tag(p, key)` by Exiv2 key, and `latitude`, `longitude`, `takenAt` (DateTimeOriginal as a `LocalDateTime`), `direction` (GPSImgDirection) and `orientation` (1 to 8), each an `Option`. The tests write their own tagged JPEG with gexiv2. CI and the release workflow install `libgexiv2-2`.

### #126 Profiling: `perf` can't follow the call stack of a Pasthon program

tooling · request · reported 2026-12-14, from did · fixed in 9a45a79

`perf record -g` on did gets each function's own time (the symbols are good, as
`SvgLabels.drawLabels#1970`), but not who called it: the call chains stop after one
frame or end in raw addresses (`0x7fff…`), and `perf record --call-graph dwarf` has
nothing to unwind with, since Link.pst leaves out `.eh_frame`. So the runtime's
reference counting (`rt_retain` 22 %, `rt_quarantine` 13 %, `rt_release` 11 %, malloc
16 % of a run in did) can't be put on the code that causes it, and did profiles with
hand-written timers. Asked for: call stacks perf can walk. Either every function keeps
a frame pointer (`push rbp; mov rbp, rsp`, the runtime's functions too), always or
with a build option such as `pst build --profile`; or the linker keeps the unwind
tables for `--call-graph dwarf`. A note in the docs on how to profile would help.
`pst build --profile` (and `run`): keeps the symbol table in unchecked builds, and gives every runtime routine a frame (an entry that pushes rbp and calls the routine, which then sees the stack as its callers leave it; `rt_freed`, reached by jumps, reads the caller's return address through that frame) and every call into C a proper frame (`callC` calls the code that aligns the stack). Every build now starts with an outermost frame whose saved rbp and return address are 0, so stacks end there instead of in `argv`'s address (the 0x7fff… frames). Frames, not unwind tables: one rule for all the code, which perf -g, gdb and valgrind all walk. About 11 % more instructions in a program that mostly allocates; SPEC §15 says to profile `--unchecked --profile`, since `rt_quarantine` and the checks are a checked build's only. Case `build.profile`.

### #124 `Cairo`: whether a point is in the fill or the stroke of the path

library · request · reported 2026-12-14, from did · fixed in 193d15f

did draws iD's map with Cairo and has to say what the pointer is over, as SVG does
from the elements' shapes: the stroke at its CSS width (a line's 6 px target, an area's
fill band of 20, 15 or 10 px, the pen's 18 and touch's 32 px), or the whole fill,
topmost first. did now measures distances by hand, with fixed widths. Cairo answers
this itself for the current path with the current line width, cap, join and fill rule.
Asked for: `inFill(s, x, y): Boolean` and `inStroke(s, x, y): Boolean`
(`cairo_in_fill`, `cairo_in_stroke`), and maybe `strokeExtents`/`fillExtents`
(`cairo_stroke_extents`) to skip shapes far from the point. These work on any surface,
and a small one (1×1) would do for the tests.
`Cairo.inFill(s, x, y)` and `inStroke(s, x, y)` (`cairo_in_fill`, `cairo_in_stroke`: the current path with the current fill rule, line width, caps, joins and dashes; a point on the path counts as inside the fill), and `fillExtents`/`strokeExtents` giving an exported `Extents` (`left`, `top`, `right`, `bottom`).

### #122 `Gtk`: changing a window's title

library · request · reported 2026-12-14, from did · fixed in 193d15f

`window(ui, title, width, height)` sets the title once. iD's behavior/hash.js keeps the
document's title up to date: the selected feature's name, "and N more", and the count
of changes. Asked for: `setTitle(ui, window, title)` (`gtk_window_set_title`).
`Gtk.setTitle(ui, window, title)`: nothing when the window already has the title, as the other setters.

### #121 `Cairo`: text as a path, the font's extents, and text along a path

library · request · reported 2026-12-14, from did · fixed in c6aac5d

did is porting iD's svg/labels.js, which draws SVG `<text>` and `<textPath>`. `Cairo`
can only show text (`drawText`) or show it with a fixed halo (`drawHaloText`: 3 px at
0.9), and measure its advance (`textWidth`). Missing:
- **the outline of a text as the current path** (`cairo_text_path`), so it can be
  stroked and filled with the caller's widths, colours and opacities. iD draws all the
  halos first (white, 5 px, miter limit 1, the group at 0.7) and the letters over them.
  Asked for: `textPath(s, x, y, text)`, adding to the path as `moveTo`/`lineTo` do.
- **the font's extents** (`cairo_font_extents`): ascent, descent, height. SVG's
  `dominant-baseline: middle` puts the middle of the letters on the y given. Asked for:
  `fontExtents(s)` returning a record with `ascent`, `descent`, `height`.
- **text along a path** (SVG `<textPath>`): a name is written along a road, each letter
  turned with the road. Asked for: `textAlongPath(s, points: List[Vec2]` (or two lists
  of reals) `, text, startOffset: Real, baselineShift: Real := 0.0)`, adding the
  outlines of the glyphs to the current path: each glyph placed by its advance
  (`cairo_scaled_font_text_to_glyphs`), centred on the polyline at its distance from
  the start, rotated to the segment's direction, and moved `baselineShift` across it.
  Glyphs past the path's end are left out, as SVG does. The caller strokes or fills.
`Cairo.textPath(s, x, y, text)`, `fontExtents(s)` (an exported `FontExtents`: `ascent`, `descent`, `height`) and `textAlongPath(s, xs, ys, text, startOffset, dy := 0.0)`: each letter measured by its own advance (cairo's toy text API has no kerning, so this is where `cairo_show_text` would put it), its middle placed at its distance along the line, turned with the segment there, moved `dy` along the letter's own +y (towards its bottom, across the line), as SVG's `dy`, which is what did asked for (SVG's `baseline-shift` would go the other way); letters whose middle is off the line are left out. Two lists of reals, as `Cairo` has no point type.

### #120 `Gtk`: a spinner, and a link shown as an icon

library · request · reported 2026-12-14, from did · fixed in 3f9c6ee

Two widgets iD's footer and map have that `Gtk` can't make:
- a spinner while something loads (iD's `.spinner` over the map): `GtkSpinner`, as
  `spinner(ui)` with `setSpinning(ui, widget, on)` (`gtk_spinner_start`/`stop`);
- a link that is an icon with a tooltip (iD's "report a bug" and "help translate"
  links): `linkButton` takes only text. Asked for: `iconLink(ui, iconName, uri,
  tooltip)` (a `GtkLinkButton` with a `GtkImage` as its child, or
  `gtk_button_set_image` on it), or an icon file path variant, as `image` takes.
`Gtk.spinner(ui)` and `setSpinning(ui, widget, on)` (GtkSpinner, started and stopped; GTK itself does nothing when it already turns or stands), and `iconLink(ui, icon, uri, tooltip)`: a GtkLinkButton with a theme icon instead of text, as `iconButton` takes one; `setUri` works on it. Theme icons, as did's other buttons use.

### #119 `Gtk`: key events for the whole window, except in text fields

library · request · reported 2026-12-14, from did · fixed in 48636d0

A key reaches a program only through the canvas that has the focus (`canvas`'s
`key-press-event`). iD binds its shortcuts on the document and skips only INPUT, SELECT
and TEXTAREA targets (util/keybinding.ts), so Esc, Ctrl+Z, 1/2/3 and the rest work
after clicking a sidebar button or list. GTK can do this with a `key-press-event`
handler on the toplevel window that returns FALSE (lets the key through) when the
focus widget is a `GtkEditable` or `GtkTextView`, and otherwise pushes a Key event and
returns TRUE. Asked for: `windowKeys(ui, window)`, giving Key and KeyUp events with the
window as the widget, for keys not meant for a text field. A way to drop the focus
(`gtk_window_set_focus(window, NULL)`, for iD's "browse mode blurs the focused
element") would go with it.
`Gtk.windowKeys(ui, window)`: the window's key-press and key-release handlers run after its default handler (G_CONNECT_AFTER), so they get only the keys the focus widget left alone: a button keeps Space, a list its arrows, Tab still moves the focus, and a canvas with the focus gives its own events, so none comes twice. While an entry or text area (`GtkEditable`, `GtkTextView`) has the focus the window gives none. `dropFocus(ui, window)` clears the focus. `simulateKey(ui, window, keyval)` for tests sends a key press and release through GTK, as a typed key goes.

### #118 `Gtk.setHovered`: show a widget as if the pointer were over it

library · request · reported 2026-12-14, from did · fixed in 48636d0

iD's `sidebar.hoverModeSelect` marks a row of the selection list (a button) as hovered
while its feature is hovered on the map (the `hover` CSS class). In GTK that is the
PRELIGHT state: `gtk_widget_set_state_flags(w, GTK_STATE_FLAG_PRELIGHT, FALSE)` and
`gtk_widget_unset_state_flags`. `Gtk` has `setActive` for toggles but no way to set this
state. Asked for: `setHovered(ui, widget, on: Boolean)`. GTK may clear the state again
when the real pointer crosses the widget, which is fine for this use.
`Gtk.setHovered(ui, widget, on)`: sets or unsets GTK_STATE_FLAG_PRELIGHT, and does nothing when the widget already shows it, as the other setters.

### #117 `EcmaScriptStrings`: JavaScript's string rules for ported code

library · request · reported 2026-12-13 by did, after #114 · fixed in c45288b

A sibling of `EcmaScriptNumbers` in `lib/ecmascript`, with JavaScript's rules where they
differ from Pasthon's, after ECMA-262:

- `String.prototype.replace` with a string target: the first occurrence only, and `$$`,
  `$&`, `` $` ``, `$'` in the replacement are patterns (with a string target there are
  no groups, so `$1` stays as written).
- `encodeURIComponent` and `encodeURI`: which characters each leaves as they are
  (`A–Z a–z 0–9 - _ . ! ~ * ' ( )`, and for `encodeURI` also `; , / ? : @ & = + $ #`).
  did's copy in ServiceOsm is `Encoding.percentEncode(s, keep: "!'()*")`. Named after
  SPEC §2.5 (`encodeUriComponent`), or kept as JavaScript spells them: to decide.
- Lenient `%XX` decoding, which keeps a `%` not followed by two hex digits as it is.
  did has two copies (URLSearchParams in RendererBackgroundSource, Taginfo's decode),
  because `Encoding.percentDecode` and `formDecode` give an error there. The rule is
  not ECMAScript's (`decodeURIComponent` throws on a bad `%`) but the WHATWG URL
  Standard's percent-decode and `application/x-www-form-urlencoded` parser, which
  `URLSearchParams` uses; so it may belong in `Encoding` or a WHATWG-named unit rather
  than here: to decide.
- Low priority: comparing strings by UTF-16 code units, as the default `Array.sort`
  does, unlike Pasthon's code-point order (they differ above U+FFFF against
  U+E000–U+FFFF). did doesn't depend on it yet.
Decided: `EcmaScriptStrings` in `lib/ecmascript` with `stringReplace` (GetSubstitution's `$$`, `$&`, `` $` ``, `$'`; an empty target occurs at the start), `encodeUriComponent` and `encodeUri` (spelled after SPEC §2.5; on `percentEncode`), and `compareCodeUnits(a, b)`. The lenient decoding is the WHATWG URL Standard's, so it went to `Encoding`: `lenientPercentDecode`, `lenientFormDecode` and `lenientFormFields`, which never fail.

### #116 `Strings.replaceFirst`: only the first occurrence

library · request · reported 2026-12-13 by did, after #114 · fixed in c45288b

`Strings.replace` replaces every occurrence of a text. Replacing only the first is a
general need, not JavaScript's: did has `replaceFirst` and `replaceFirstOf` in
RendererBackgroundSource. `replaceFirst(s, target, replacement): String`, the
replacement taken as it is. JavaScript's `$&`, `$1` and `$$` patterns are #117's.
`Strings.replaceFirst(s, target, replacement)`, the replacement as it is; `target` must not be empty, as in `replace`.

### #115 `EcmaScriptNumbers.mathRound`: JavaScript's `Math.round`

library · request · reported 2026-12-13 by did, after #114 · fixed in c45288b

JavaScript's `Math.round(x)` takes a half toward +∞ (`Math.round(-2.5)` is -2,
`Math.round(2.5)` is 3), where `System.round` takes it away from zero (-3). did has
`jsRound` in UtilUnits and uses plain `round` where iD has `Math.round`, which differs
for negative halves. `mathRound(x: Real): Real` in `EcmaScriptNumbers`, after ECMA-262:
`NaN`, the infinities and `-0.0` stay, a value in [-0.5, 0) gives `-0.0`.
`EcmaScriptNumbers.mathRound(x)`, after ECMA-262: a half toward +∞, NaN, the infinities and zeros as they are, `-0.0` from -0.5 up to 0, whole numbers from 2^52 on as they are.

### #114 A unit for code ported from JavaScript: its lenient number reading

library · request · reported 2026-12-13, from #100 · fixed in c6a4258

#100 asked for two of JavaScript's ways of reading numbers. Neither fits `Strings`, whose
readers take a whole text or give an error: `parseFloat` reads whatever number starts
a text (`"12px"` is 12, `"  .5e3x"` is 500), and `Number(text)` takes white space around
it, `""` as 0, `.5`, `5.`, `0x1f` and `Infinity`. A program ported from JavaScript, as
did is, has to give the same answers as the original, so it needs them as JavaScript
defines them (ECMA-262), not as approximations. did has them as `parseFloatJs` (a
regular expression) and two 30-line copies of `jsNumber`.

A unit of its own keeps them apart from the language's predictable readers, and its name
tells a reader that the rules are JavaScript's: for example `lib/javascript`, with
`parseFloat`, `parseInt(s, radix)` and `number(s)` under JavaScript's own names and
results (`NaN` where JavaScript gives it). To decide: the unit's name and place, and
which other JavaScript behaviours a port needs (did's other `*Js` helpers would show).

What did has had to copy, by behaviour (added 2026-12-13 from a search of did's source).
A unit name in brackets is where the copy lives in did.

- **`parseFloat(s)`**: four copies, each with its own rules. One is a regular expression
  (ToGeoJson `parseFloatJs`, UiFieldRoadspeed `jsParseFloat`). Another tries every
  prefix until `parseReal` stops accepting it (Sexagesimal `parseFloat`), which is
  quadratic. Their answers differ on `"1e"`, `".5"`, `"-.5"` and `"Infinity"`.
- **`parseInt(s, radix)`**: two copies (OsmWay `jsParseInt`, UiFieldRoadspeed
  `jsParseInt`). They need the whole of JavaScript's rule: leading white space, a sign,
  digits up to the first non-digit, `0x` when no radix is given, and NaN when no digit
  comes. They must not overflow on long digit runs; OsmWay stops counting digits.
- **`Number(s)` and unary `+s`**: three copies (ActionReverse `jsNumber`, ActionSplit
  `jsNumber`, ToGeoJson `converted`). JavaScript trims white space around the number.
  It reads `""` as 0 and accepts `.5`, `5.`, `0x1f`, `0b1`, `0o7` and `Infinity`. It
  gives NaN for anything else, including `"12px"`. `isNaN(text)` is `isNaN(Number(text))`
  (RendererBackgroundSource).
- **`Number.prototype.toString()` and `String(x)`**: seven copies (ToGeoJson,
  RendererBackgroundSource, UiSuccess, UiFieldRoadspeed, ActionReverse, ActionJoin,
  RendererBackgroundMetadata). Each is "whole numbers without `.0`, else `{x}`". #99's
  `Strings.numberText` now does this properly, so did will switch to it. In the
  JavaScript unit it would only need an alias, `toString(x)`.
- **`x.toFixed(d)`**: three copies (UiSectionBackgroundOffset, RendererBackgroundMetadata,
  LocationConflation). Each is `round(x * 10^d) / 10^d` and then writes the number
  out. JavaScript rounds the exact binary value: `(1.005).toFixed(2)` is `"1.00"` and
  `(1.45).toFixed(1)` is `"1.4"`. #99's `realText` and `round(x, decimals:)` round the
  number as written, so they give `1.01` and `1.5`. That is the better rule for
  Pasthon, but not JavaScript's, so `toFixed` belongs in this unit. The idiom
  `+x.toFixed(d)` (drop the trailing zeros) is then `numberText` of the result.
- **`Math.round(x)`**: halves go towards +∞, so `Math.round(-2.5)` is `-2`. Pasthon's
  `round` goes away from zero, which gives `-3`. did has `jsRound` (UtilUnits) and uses
  plain `round` in other places where iD has `Math.round`; on negative halves those
  answers differ.
- **`s.replace(string, string)`**: JavaScript replaces only the first occurrence, and
  `$&`, `$1` and `$$` in the replacement are patterns even when the target is a string.
  did has `replaceFirst` and `replaceFirstOf` (RendererBackgroundSource). A
  `replaceFirst` in `Strings` would be generally useful on its own. The `$` patterns
  belong in the JavaScript unit.
- **`encodeURIComponent` and `encodeURI`**: did has its own copy in ServiceOsm, though
  `Encoding.percentEncode(s, keep: "!'()*")` is the same thing. Named after JavaScript
  in this unit, the mapping would be obvious to the next porter. (did will switch.)
- **`Array.prototype.sort()` with no comparator**: this compares UTF-16 code units, so
  characters from U+E000 to U+FFFF sort after astral ones. Pasthon's code-point order
  puts them before. did doesn't depend on this yet. A `compareUtf16` in the unit would
  cover it.

Not needed in the unit:
- `localeCompare`: lib/gtk3 Collation covers it.
- `String.length`: iD counts code points with `utilUnicodeCharsCount`, which is
  `charCount`.
- `JSON.stringify` of numbers: `Json.number` (#99) covers it.
Decided: one unit, `EcmaScriptNumbers` in `lib/ecmascript`, named for ECMA-262's rules and what they are about. `parseFloat`, `parseInt(s, radix := 0)`, `number(s)` (JavaScript's `Number(s)`), `numberToString` (from `Strings.numberText`, #99) and `toFixed(x, digits)`, which rounds the value the Real holds as JavaScript does (2.675 gives 2.67), exactly, through `Numbers`' BigInt. Results that don't fit a Real are Infinity, no number is NaN, as in JavaScript. did's other `*Js` helpers can come here when a port needs them.

### #100 Reading numbers: other bases, the number at the start of a text, JavaScript's `Number`

library · request · reported 2026-12-08 by did · fixed in eca66d5

`parseInt` and `parseReal` read a whole text in base 10 and nothing else. did needed
more and wrote it itself:

- **An integer in another base**: `hexValue` three times (ToGeoJson for KML colours,
  ServiceTaginfo, RendererBackgroundSource), each a loop over the digits. `Strings` has
  `hexStr` and `isHexDigit` but nothing that reads `"ff"` back; `Numbers.parseBigInt`
  takes a base, for `BigInt` only. Asked for: `parseInt(s, base: 16)`.
- **The number at the start of a text** (C's `strtod`, JavaScript's `parseFloat`: `"12px"`
  is 12, `"  .5e3x"` is 500): ToGeoJson's `parseFloatJs` does it with a regular
  expression. Asked for: a function that gives the number and where it ended, e.g.
  `parseRealPrefix(s): Option[Pair[Real, Integer]]`.
- **JavaScript's `Number(text)`** (white space around it is fine, `""` is 0, `".5"` and
  `"5."` are numbers): ActionReverse and ActionSplit have `jsNumber`, 30 lines each.
  This one may belong in a unit for porting JavaScript rather than in `Strings`; at
  least `parseReal` could accept `".5"` and `"5."`, which C's `strtod` does.
Done: `parseInteger(s, base := 10)`, bases 2 to 36, letters in either case, no `0x`. Not done, by decision: reading the number at the start of a text, and `parseReal` taking `.5` or `5.`: `Strings`' readers take the whole text or give an error. JavaScript's lenient readers (`parseFloat`, `Number(text)`) are #114, a unit for code ported from JavaScript.

### #99 Writing a `Real`: without `.0`, with a fixed number of decimals, rounded to decimals

library · request · reported 2026-12-08 by did · fixed in 6fb7a6c

`"{r}"` writes the shortest text that reads back as `r`, which is good, but always with a
fraction (`1.0`, `3.0`) and with Pasthon's exponent (`1.0e+21`). Programs that write
numbers for other programs or for people need three more forms, and did wrote each of
them itself, several times over:

- **As JSON and JavaScript write it**: a whole number without `.0` (`1`, `-3`), else the
  shortest round-trip text, an exponent as `1e+21`. did has `jsNumber`/`jsNumberText`
  four times (ActionReverse, ToGeoJson, UiSuccess, RendererBackgroundSource) and
  `numberText` three times (UiFeatureList, UiSectionBackgroundOffset, ServiceOsm), all
  `if r = Real(floor(r)) and abs(r) < 1.0e15 then "{floor(r)}" else "{r}"`, which is
  wrong past 1e15 and for `-0.0`. `Json` needs it too: a `JNumber` built from a `Real`
  has to go through text the caller makes.
- **With a fixed number of decimals** (`toFixed(2)`: `3.14`, `2.50`), and with at most
  so many (trailing zeros dropped). did's CoreLocalizer writes this by hand for its
  number formatter.
- **Rounded to decimals as a `Real`** (`round(x, decimals: 2)`), half away from zero:
  did's LocationConflation has `round2`.

Asked for: `formatReal(x, decimals)` (fixed), `formatReal(x, maxDecimals:)` (at most),
a JSON/JavaScript form (perhaps `Json.number(x)` returning a `JValue`), and
`round(x: Real, decimals: Integer): Real`.

Note: fixed decimals are there already, in interpolation: `"{x:0:2}"` writes `3.14` and
`2.50` (SPEC §3, rounded half to even as C's `%.*f`). What's missing is the at-most form,
the JSON form and `round` to decimals.
Decided: rounding to decimals rounds the number as `{x}` writes it, half away from zero, everywhere: `{x:0:d}` (through `System.fixedText`, which replaces the runtime's `%.*f`), `Math.round(x, decimals)` and `Strings.realText(x, maxDecimals)` (at most so many decimals). `Strings.numberText(x)` writes a Real as JSON and JavaScript do (ECMA-262's Number::toString), and `Json.number(x)` makes a `JNumber` of a finite Real or an Integer. Mvt's own copy of the JavaScript form went.
Revised with #114: `Strings.numberText` was ECMAScript's Number::toString, JavaScript's convention rather than Pasthon's, and moved to `EcmaScriptNumbers.numberToString` (#114). `Json.number(x)` writes `{x}` (valid JSON that reads back as `x`); a port that must match `JSON.stringify` makes `JNumber(text: numberToString(x))`. `Mvt` writes its numbers with `numberToString`, as vector-tile-js gives them.

### #88 After the release after v0.10: `byteLen` becomes `byteLength`

library · reported 2026-12-07, from #79 · fixed in f86acee

The naming rules of SPEC §2.5 (#79) were applied to every unit but those the compiler
uses, which the release that builds it must still know by their old names: `Strings`,
`Json`, `IO`, `Files`, `Net`'s reading. Once a release has #79, rename, in the compiler
too, and with `Emit`'s intrinsics (`byteLen`):

- `Strings`: `byteLen` → `byteLength`, `parseInt` → `parseInteger`, `sep:` →
  `separator:` in `split` and `join` (as in `Csv`), and `hexStr`/`binStr` → `hexText`
  and `binaryText` (`Encoding.toHex` is for bytes); `pos` → `find`.
- `Json`: `toText` → `toString`, `JBool` → `JBoolean`, byte offsets in its errors.
- Reading: `read` gives bytes and `readText` text in every unit; `readAll` gives all of
  the text and `readAllBytes` all of the bytes (`Files.readBytes` and `Net.readAll` today;
  `IO.read(count)` reads text, `Binary.readBytes(count)` keeps its count).

Done after v0.10, in std, lib, the compiler, the tools, the examples, the tests and SPEC:
`parseInteger`, `find`, `separator:`, `hexText`, `binaryText`, `Json.toString`,
`JBoolean`, `Json`'s errors in byte offsets, and `Files.readAllBytes`. Reading needed no
other change: `Net` has `read` (bytes), `readText` and `readAll` (text) already. These
are plain routines, which the seed compiles from this checkout's std, so one step was
enough. `byteLen` isn't: `Emit` recognizes it by name. Step 1 is done: `Emit` knows
`byteLength` too. Step 2, after a release that has step 1: rename `byteLen` in
`Strings`, `System` and everywhere, and drop the old name from `Emit`.
Step 2 done after v0.11: `byteLen` is `byteLength` in Strings, System, the compiler, std, lib, the tools, the tests and SPEC, and Emit knows only the new name. Programs that call `byteLen` (did, tweedehands-zoeker) rename it.

### #87 After the release after v0.10: `argv` in `Env`, and `OS` goes

library · reported 2026-12-07, from #74 · fixed in c3566ce

`Env.args` calls `OS.arguments`, because the `argv` built-in is still declared in `OS`:
the compiler uses `Env`, and the release that builds it knows `argv` only in a unit
named `OS`. Once a release has #74: declare `argv` in `Env` (`external "pst"`), let
`Emit` know it there (`u = "Env"`), and delete `OS`.

Step 1 is done: `Emit` knows `argv` in `Env` as well as in `OS`. v0.10 didn't, because
#74 left `Emit` alone, so `Env` can't declare it until a release has step 1. Step 2,
after that release: declare `argv` in `Env`, drop `OS` from `Emit` and delete the unit.
Step 2 done after v0.11: Env declares `argv` itself and `args` reads it, Emit knows it only in Env, and OS is deleted.

### #101 A monotonic clock in milliseconds

library · request · reported 2026-12-08 by did · fixed in 388f2c6

Timing animations, debouncing and time-outs needs "milliseconds since some fixed point"
from a clock that doesn't jump. did defines
`function milliseconds(): Integer return toEpochMilli(Clock.now())` in seven units
(UiInit, UiInfo, UiPaneIssues, UiSectionOverlayList, CoreValidator, ServiceNsi, and
ServiceTaginfo through `toEpochMilli(Clock.now())`), and that is wall time: when the
system clock is set, a 250 ms fade or a 300 ms debounce waits for hours or ends at once.

Asked for: `Clock.monotonicMillis(): Integer` (and perhaps nanoseconds) on
`clock_gettime(CLOCK_MONOTONIC)`, or a `Stopwatch`/`Deadline` type built on it.

Note: `Sources` has this function already, unexported (`clock()`, milliseconds on
`CLOCK_MONOTONIC`, for `after` and `within`). It moves to `Clock`, exported, and
`Sources` uses it.
`Clock.monotonicMillis()` and `Clock.monotonicNanos()`, on `clock_gettime(CLOCK_MONOTONIC)`: an `Integer` counted from a fixed point (on Linux the system's start, without suspended time), never set back or forward. `Sources` and `Net` each had their own copy of the millisecond one, unexported (`clock`, `nowMillis`); both use `Clock`'s now. No `Stopwatch` or `Deadline` type: a difference of two `Integer`s is all the uses in did need. SPEC §14's `Clock` row names them; test "the monotonic clock" in `Clock`. did can replace its seven `toEpochMilli(Clock.now())` functions with `Clock.monotonicMillis()`.

### #106 A list element takes 8 bytes, whatever its type

code generator · speed · reported 2026-12-09, from measurements; rewritten 2026-12-12 · fixed in 9bf2923

A `List[Boolean]`, `List[Byte]` or `List[Char]` stores each element in 8 bytes. The
sieve over 20 million entries needs 160 MB where C needs 20 MB, and its loop is now the
store, waiting on memory: 1.45 s against 0.65 s for gcc `-O0`. `List[Byte]` is what
`Binary`, `Zlib`, `Encoding` and file reading use for data, so they move 8× the memory
they need.

Decided with the user: a general rule, in SPEC, that a value is stored at its type's own
size: 1 byte for `Boolean`, `Byte`, `UInt8`, `Int8` and an enum of at most 256 values; 2
for `Int16` and `UInt16`; 4 for `Int32`, `UInt32`, `Char` and `Real32`; 8 for
`Integer`, `UInt64`, `Real` and every value held by reference (`String`, records,
lists, maps, `ref`, unions), which stay a pointer to their counted block. #106 applies
it to list elements. Record fields and the entries of maps and sets follow it later, in
issues of their own, if a measurement shows they need it; records stored inside a list
instead of by reference are a different change.

Indexing, `add`, slicing, the runtime's list routines (making, growing, copying and
releasing a list), generic code over lists and the C interop for `List[Byte]` all
change. The element size comes from the list's type where code is emitted, and from its
descriptor in the runtime.
A list element takes its type's size (`elemSize` in `Emit`, of the type an alias or subrange stands for): indexing scales by it and loads and stores that many bytes, widened as the type is signed or not; so do `for`, list literals, `filled`, map values, `C` arrays, and `var` and `inc` on an element (their places are copied in and back, SPEC §6.3). A list's descriptor holds the size where a record's holds the block's, and the runtime reads it there to make, grow, copy and free lists; `=` and hashing load each slot at its width. Freeing or copying a list of values that hold no references no longer walks its elements. Nothing outside the compiler changed: the std units and libraries move bytes between lists and C one element at a time. SPEC §4.1 states the rule. The sieve: 1.45 s and 158 MB to 0.97 s and 21 MB (gcc `-O0`: 0.65 s); n-body unchanged; the compiler building itself, built `--unchecked`: 211 MB to 167 MB. Built checked, its peak grows (316 to 351 MB): the quarantine of freed blocks holds 64 MB of them counted without malloc's overhead per block, and the blocks are now smaller and more. Found writing the case: #113. Case `build.list-element-sizes`: lists of each size through each operation, aliases and subranges, checked, unchecked and under valgrind.

Measured afterwards (2026-12-12), against the compiler before #106: `=` and hashing had
become 32% slower on records and lists of `Integer`s (unchecked), because each slot
found its width. They are back to the 8-byte loops; only a list of elements smaller
than 8 bytes takes its own path, decided once per call: `=` is a `memcmp` of the
elements (a `Real32`'s are compared as numbers), the hash is over their bytes (no list
of reals is `Hashable`). Now the same instructions run as before (8.60 against 8.62
billion), with 5% more cycles unchecked and none checked, which is code layout, not
work. 50 MB of bytes written, read, compressed and decompressed with `Zlib`: 3.84 s and
1.18 GB to 2.92 s and 149 MB.

### #113 A negated real literal of type `Real32` is the double's bits

type checker · bug · found 2026-12-12, writing the case for #106 · fixed in 2010b0e

`Real32(-7.0)` is `-0.0`, and so is `let x: Real32 := -7.0`. The checker gives the
negation `-7.0` the type `Real32`, but never checks the literal `7.0` inside it, which
keeps the default type `Real`: the code makes the double `7.0` and flips bit 31 of it,
which leaves the low 32 bits (a single's) zero but for the sign.

Fix: check the literal under the negation with the negation's type.
The checker now checks the literal under a negation with the negation's type (`unary` in `Typecheck`), so the emitter writes the single's bits for it. Integer literals are untouched: their negation already gives the value, and checking the bare literal would reject `-128` as an `Int8`. Case `build.real32-negative-literal`.

### #105 Every write to a list element calls the copy-on-write check

code generator · speed · reported 2026-12-09, from measurements · fixed in 7588151

`xs[i] := v` calls `rt_unique` (to copy the list if it is shared) before every store,
also in a loop where the list is known to be the only copy after the first write. In the
sieve (20 million entries, `composite[j] := true` in the inner loop) this call is most of
the loop's work, apart from memory.

Fix: emit the check inline: compare the list's count with 1 and fall through when it
is, calling `rt_unique` only for a shared list. In the common case this is two
instructions instead of a call.
Every write that needed a block of its own called `rt_unique`; now `unique` in `Emit` compares the block's count with 1 where it writes, and calls `rt_unique` only for a shared block: a load, a compare and a jump in the common case. All eight places that called it do this (list elements, record fields, map values, a list's length). n-body: 4.01 s to 3.46 s. The sieve: 1.51 s to 1.45 s only, because its loop is now the store itself, missing the cache over 160 MB of 8-byte `Boolean`s: that is #106. Case `build.copy-on-write`: lists, records, maps, fields of elements and nested lists, shared and not, checked, unchecked and under valgrind.

### #104 Math functions that x86-64 has an instruction for are calls

code generator · speed · reported 2026-12-09, from measurements · fixed in a90e925

Several of the Real functions in `Math` and `System` are calls although x86-64 does
them in one or two instructions:

- `Math.sqrt` calls libc's `sqrt` through its address in the GOT; `sqrtsd` gives the
  same correctly rounded result. In n-body, `sqrt` takes 5% of the time.
- `Math.abs(x: Real)` is a call and a branch. Clearing the sign bit (`andpd` with a
  mask) is one instruction, and it also makes `abs(-0.0)` `0.0`, as IEEE 754's `abs`
  does; now it gives `-0.0`. `abs(x: Integer)` is a call too, where `neg` and `cmov`
  will do.
- `Math.isNaN` is a call, and `isInfinite` a call that calls `isNaN` twice. `ucomisd` of
  `x` with itself and the parity flag give the first; comparing `abs(x)`'s bits with
  infinity's the second.
- `System.min` and `max` are generic calls. For `Real` they are `minsd` and `maxsd`,
  which return the second operand when one is NaN: with the operands in the order
  `if b < a then b else a` compares them in, the result is the same as now. For
  `Integer`, a compare and `cmov`.
- `floor`, `ceil`, `round` and `trunc` are built-ins already, but `floor` and `ceil`
  convert and then branch to correct by one. `roundsd` (SSE4.1) rounds in the wanted
  direction first. `Emit` already uses `popcnt` for `popCount`, so it already needs a
  CPU of that generation (x86-64-v2), which has SSE4.1. Say so in SPEC.

The others stay calls to libm: `sin`, `cos`, `tan`, `asin`, `acos`, `atan`, `atan2`,
`sinh`, `cosh`, `tanh`, `exp`, `ln`, `log10`, `log2`, `power` and `hypot` have no SSE
instruction. x87's `fsin`, `fcos`, `fptan`, `fpatan` and `fyl2x` are slower than glibc's
code, and `fsin` is wrong in many bits near multiples of Pi. For these the call's own cost
is small next to the work.

Fix: `Emit` emits these as built-ins. `sqrt` (an external) and the routines written in
Pasthon (`abs`, `isNaN`, `isInfinite`, `min`, `max`) take two steps, as #87 and #88
did: first `Emit` knows them, then, after a release, `Math` and `System` declare them in
`external "pst"`. Tests: `abs(-0.0)`, NaN and infinities for each, and `min`/`max`
with a NaN on either side.
In one step, not two: `Emit` recognises the calls by unit and name (`instruction` in `Emit`) and the routines keep their declarations and their code, which a function value of them still runs, so no release has to know them first and nothing moves to `external "pst"`. `Math.sqrt` is `sqrtsd`; `abs(x: Real)` clears the sign bit, and its own code now gives `0.0` for `-0.0` too (`0.0 - x`), as IEEE 754's `abs` does; `abs(x: Integer)` is `neg` and `cmovs`, overflowing on `Integer.min` as before; `isNaN` is `ucomisd` and the parity flag; `isInfinite` compares the bits without the sign with infinity's; `System.min` and `max` of two `Integer`s are `cmp` and `cmov`, of two `Real`s `minsd` and `maxsd` with `b` first, which give `a` when either is a NaN, as the routines do. `floor` and `ceil` round with `roundsd` and then truncate. SPEC says the code needs x86-64-v2 (`popcnt`, SSE4.1). n-body: 4.15 s to 4.01 s. `X86` has `sqrtsd`, `minsd`, `maxsd`, `roundsd` and `cmovcc`, their bytes checked against GNU `as`; case `build.math-instructions` compares each with the routine called as a function value over NaNs, infinities and zeros of both signs, checked and unchecked.

### #103 Reading a field of a list element retains and releases the whole record

code generator · speed · reported 2026-12-09, from measurements · fixed in ee66dcd

`bodies[i].x`, with `bodies: List[Body]`, loads the record, increments its count, reads
the field, and then calls `rt_release` on the record. In n-body, which only reads and
writes the fields of five records in a list, `rt_release` takes 23% of the time and the
program runs 3.2× as long as gcc `-O0` (6.4 s against 2.0 s).

Fix: a field read from a place (an element, a field of a field, a `ref`'s target) borrows
the record: it reads the field through the place without counting a reference, and
retains only the field's value if that is refcounted.
A field of `xs[i]`, or a field of such a field, is read borrowed when `xs` is a path that computing `i` can't change: `isElementPath` and `elementLoad` in `Emit`, by the rule `eIndex` already used for `xs[i]` itself (`steadyPath`). Only the field read is retained, when it is counted. n-body went from 6.81 s to 4.15 s, with the same output, and `rt_release` from 23% of its time to 0.2%; what is left over gcc `-O0`'s 2.0 s is mostly `rt_unique` on writes (#105) and `sqrt` as a call (#104). An index that changes the list, as `xs[grow(var xs)]`, still retains the element. Case `build.element-fields`: counted fields kept after the list goes, a `ref` element, nested records, such an index, out of bounds; under valgrind too.

### #102 Division and `mod` by a constant use a divide instruction

code generator · speed · reported 2026-12-09, from measurements · fixed in 4fc1b72

`s mod 1000003` and `n div 2` emit `idiv` (or `div` when both fit in 32 bits), some 25
cycles in a loop's dependency chain. gcc, even at `-O0`, multiplies by the divisor's
reciprocal instead. A loop doing `s := (s + i * 7) mod 1000003` 300 million times takes
4.0 s, against 2.1 s for gcc `-O0`. spectral-norm's `(i + j) * (i + j + 1) div 2` pays
the same price on every call.

Fix: when the divisor is a constant, emit a shift for a power of two and the
multiply-high sequence otherwise (Granlund–Montgomery), keeping `div`'s and `mod`'s
rounding as SPEC defines them. A constant divisor of 0 is reported as it is now.
A divisor that is an integer literal from 3 to 2^62, not a power of two (those were already shifts), is now a multiply: `divideByConstant` in `Emit`, Granlund and Montgomery's signed method (1994, figure 5.1), the multiplier worked out at compile time by `multiplierOf`. `mod` is n - q * d. It serves every signed type and the unsigned ones up to 32 bits; `UInt64` keeps the division. The issue's loop, `s := (s + i * 7) mod 1000003` 300 million times, went from 3.33 s to 1.74 s (gcc `-O0`: 2.1 s), with the same result. A divisor in a `const` still divides: only literals are seen. `X86.imulWide` is the one-operand signed `imul`. Case `build.div-by-constant` compares each constant with the same divisor in a variable over the edges of every type and 60000 random values, checked and unchecked; with the shift made wrong on purpose it reported 245552 differences.

### #112 WebSockets in `Curl`

library · request · split from #85, 2026-12-11 · fixed in 9b36ec1

#85 decided that `Curl` covers WebSockets, as part of HTTP: `CONNECT_ONLY` 2 on a
`ws://` or `wss://` URL, then `curl_ws_send`, `curl_ws_recv` and `curl_ws_meta` on the
connection, which `Curl` would wait on through `source(net)` as on any transfer. They
were experimental until libcurl 8.11, and the libcurl 8.5 here is built without them
(`features().protocols` has no `ws`), so nothing could be tested. Checked with a C program
against it: the `curl_ws_*` symbols are there, as stubs, but `curl_ws_send` gives 4
(`CURLE_NOT_BUILT_IN`) and a `ws://` transfer with `CONNECT_ONLY` 2 gives 1
(`CURLE_UNSUPPORTED_PROTOCOL`). So this waits for a
libcurl that has them, or a program that needs them. To decide then: a WebSocket's
messages through `poll` (as `take` gives a body's pieces) or a unit of their own, and
what `send` gives for a closed one.
Built after all, to libcurl's documented API, as #85 decided: `send` with a `ws://` or `wss://` URL sets `CONNECT_ONLY` 2; when the handshake is done the handle stays in the multi handle (`curl_ws_send` and `curl_ws_recv` find the connection there) and `source` waits on its socket (`CURLINFO_ACTIVESOCKET`). `wsSend(net, id, data, flags)` queues a message that `poll` sends as the socket takes it; `wsRecv(net, id)` gives the whole messages that came, `WsMessage(data, flags)`, fragments put together. `poll` gives the one `Response` for the id when the WebSocket ends: code 0 after a close frame, curl's code otherwise; messages that came before stay for `wsRecv`. `fetch` refuses a WebSocket (43). Tested here only where libcurl lacks them (code 1, and `wsSend` refusing); the test "a WebSocket's messages both ways, and its end" runs a handshake, a masked text frame, an answer and a close against a server of its own, but only where `features().protocols` has `ws`: not on this libcurl 8.5, nor on CI's if that is the same. It was run once by hand on libcurl 8.23, the Flatpak runtime's (`org.freedesktop.Platform` 26.08), as a program through that runtime's own loader (`ld-linux-x86-64.so.2 --library-path`): every assertion held, the handshake, the masked "hi", the "ok" and the close, and the response's status 101.

### #85 Wrap all of libcurl in `Curl`

library · request · reported 2026-12-07, from the user · fixed in 3a35abf

`Curl` runs HTTP requests alongside the program, on the multi interface: `get(net, url)`
and `request(net, method, url, headers, body)` (any method, request headers, a body of
text or bytes; added for OAuth2, #73), with a user agent per `Transfers`, redirects
followed, compressed answers accepted, fixed timeouts (15 s to connect, 120 s in all)
and a limit on the body's size (`maxBytes`). A `Response` has curl's code and message,
the status, the headers (#110, with `header(r, name)`) and the body, kept in memory;
`cancel` ends a request, and `file://` URLs work too. Make the rest of libcurl (8.5
here; say which version is the minimum) usable from Pasthon. As #66 decided, that means
the safe API grows to cover it; the C declarations stay private.

What is done is marked as such in the list below; the rest is open.

What libcurl has, by area:

- **Requests:** done: any method (`CUSTOMREQUEST`), request headers (`HTTPHEADER`), a
  body from bytes (`READFUNCTION` over a list in memory), `ACCEPT_ENCODING`. Open: HEAD
  without a body (`NOBODY`), a body streamed from a file (`UPLOAD`,
  `INFILESIZE_LARGE`), multipart forms (`curl_mime_*`), ranges and resume (`RANGE`,
  `RESUME_FROM_LARGE`), HTTP versions (1.1, 2, 3).
- **Responses:** done: the headers (`HEADERFUNCTION`, #110). Open: what
  `curl_easy_getinfo` knows besides the status: the effective URL, the content
  type and length, the redirect count and URL, the primary IP and port, the times
  (DNS, connect, TLS, first byte, total), sizes and speeds, the HTTP version used, the
  certificate chain (`CERTINFO`). A body streamed to a file or a function instead of
  kept in memory. (Done: bodies over `maxBytes` end the request, `MAXFILESIZE_LARGE`.)
- **Behaviour:** done: redirects followed, fixed timeouts, `cancel`. Open: per-request
  timeouts (total, connect, `LOW_SPEED_*`), redirect limits
  and which protocols may be followed (`MAXREDIRS`, `REDIR_PROTOCOLS_STR`), allowed
  protocols, progress (`XFERINFOFUNCTION`), pausing (`curl_easy_pause`), speed limits
  (`MAX_SEND_SPEED_LARGE`, `MAX_RECV_SPEED_LARGE`).
- **Authentication:** user and password with the method (`HTTPAUTH`: basic, digest,
  NTLM, negotiate, any), bearer tokens (`XOAUTH2_BEARER`), `.netrc`, and for proxies
  the same.
- **TLS:** CA file and path, or the system's store, verifying peer and host (on unless
  turned off, per request), client certificates and keys, pinned public keys, minimum
  TLS versions, ciphers, and the certificate info above.
- **Connections:** proxies (HTTP, HTTPS, SOCKS4/5, `NOPROXY`, from the environment as
  curl does), DNS (`RESOLVE` overrides, DNS servers, IPv4 or IPv6 only, DNS-over-HTTPS),
  the local interface and port, Unix sockets (`UNIX_SOCKET_PATH`), keep-alive, the
  multi interface's connection limits and HTTP/2 multiplexing
  (`CURLMOPT_MAX_HOST_CONNECTIONS`, `MAX_TOTAL_CONNECTIONS`, `PIPELINING`; now fixed at
  4 per host and 8 in all).
- **Cookies:** a cookie engine per `Net` (`COOKIEFILE`, `COOKIEJAR`, `COOKIELIST`),
  shared between transfers with the share interface (`curl_share_*`, which can also
  share DNS, TLS sessions and connections).
- **Other protocols** curl was built with, through the same options: FTP and SFTP
  (listings, uploads, `QUOTE` commands), SMTP (sending mail: `MAIL_FROM`, `MAIL_RCPT`),
  IMAP and POP3, `file://`, and more; `curl_version_info` says which this libcurl has.
- **WebSockets** (`CONNECT_ONLY` 2 with `curl_ws_send`, `curl_ws_recv`, `curl_ws_meta`;
  experimental before 8.11, so maybe not in 8.5's build).
- **Helpers:** URL escaping (`curl_easy_escape`, `curl_easy_unescape`), the URL API
  (`curl_url_*`, against std's `Url`), `curl_easy_reset`, `curl_easy_duphandle`,
  verbose output and `DEBUGFUNCTION` for tracing.

To decide when this starts:

- The shape of a request: `request(net, method, url, headers, body)` growing named
  options, or a `Request` record (method, url, headers, body, options) given to
  `send(net, request)`, with `get` staying as its shortest form. And a `Response` that
  keeps growing (it has the headers now; the `getinfo` facts next), or a second record
  for the details.
- Streaming: bodies in and out through files or callbacks (§10.3), without breaking
  `Curl`'s model where nothing calls into the program (#32); and
  whether a `Net` stays the only way in, or there is a blocking form for scripts.
- Which areas are worth wrapping at all: all of the HTTP(S) list, and of the other
  protocols what a program would use (SMTP, FTP/SFTP), or truly everything.
- How the options' numbers come in (by hand from `curl.h`, or checked against it in a
  test), and how a missing feature of the installed libcurl is reported (an error
  from `send`, or a check up front).
- Tests that don't need the network: against a server of the test's own on `Net.listen`
  (HTTP; TLS needs a certificate), and `file://`.

Related: #73 (OAuth2 needs bodies, headers and the response's headers), #66, #48.

Decided (2026-12-11), with the user:

- **Scope:** HTTP and HTTPS only: everything libcurl has for them (authentication, TLS,
  proxies, cookies, DNS, connections, HTTP/2 and 3, timeouts, progress), and WebSockets,
  which are HTTP. Other protocols (FTP, SFTP, SMTP, IMAP, POP3) wait until a program
  needs them.
- **Follow libcurl's structure,** so that its documentation explains Pasthon's names: a
  request's settings are the fields of a `Request` record, named after the `CURLOPT_*`
  options (`CURLOPT_MAXREDIRS` → `maxRedirs`), and what curl knows after a transfer
  are flat fields of `Response`, named after the `CURLINFO_*` items
  (`CURLINFO_EFFECTIVE_URL` → `effectiveUrl`, `CURLINFO_TOTAL_TIME_T` → `totalTime`).
  A setting that belongs to the multi handle or the share interface in libcurl
  (connection limits, shared cookies) belongs to `Transfers` here.
- **Requests:** `httpRequest(method, url)` gives a `Request` with libcurl's defaults;
  the program sets the fields it needs and calls `send(net, r)`, which gives the id.
  `get(net, url)` stays as the shortest form; `request(net, method, url, headers,
  body)` goes. `Curl` exports `response(id, ...)` with defaults, for programs and tests
  that build a `Response` themselves.
- **Streaming,** through `Sources` as now, with nothing calling into the program
  (#32): a body read from a file and written to a file (`Curl` does the I/O), and in
  pieces: `poll` gives a download's pieces as they arrive, and `feed(net, id, bytes)`
  gives an upload the next ones while `Curl` keeps the transfer paused for them
  (`CURL_READFUNC_PAUSE`, `curl_easy_pause`).
- **A blocking form** for scripts: `fetch(r): Response` sends one request and waits for
  it (`curl_easy_perform`), without a `Transfers`.
- **What the installed libcurl lacks** (HTTP/3, WebSockets, a TLS feature) ends the
  request at once with curl's own code and message (`CURLE_NOT_BUILT_IN`,
  `CURLE_UNKNOWN_OPTION`) in the `Response`, as other failures do; `features()` says
  what this libcurl has, from `curl_version_info`.
Done for HTTP and HTTPS, as decided, with these departures. `Request` and `Response` have field defaults (SPEC §4.4), so `Request(url: u, timeoutMs: 5000)` is the request with libcurl's defaults and a program builds a `Response` with only the fields it needs: no `httpRequest` and no `response` constructor. A body arrives in pieces through `take(net, id)`, not through `poll`, which still gives only finished `Response`s; what came after the last `take` is in the response's `body`, so nothing is lost or out of order. `code`, `error`, `status`, `headers` and `body` keep their names; the new fields are named after `CURLINFO_*`. WebSockets are #112: this libcurl is built without them. `Curl` needs libcurl 7.87 (`CURLOPT_PROTOCOLS_STR`, `feature_names`). A test checks every option's number against libcurl's own (`curl_easy_option_by_name`); the `CURLINFO_*` numbers come from `curl.h` by a script, and the tests read most of them. `request(net, method, url, headers, body)` is gone: `send(net, Request(method: "POST", url: u, httpHeader: h, postFields: bytes(b)))`; OAuth2's `post` does that. `Files.readRaw` is new, for a body sent from a file. 22 tests in `Curl`, against a server of their own on `Net.listen` and `file://` URLs.

### #107 No multi-line string literal: HTML, CSS and scripts become lists of lines

language · request · reported 2026-12-10, tweedehands-zoeker · fixed in 0b01f7c

A string literal must fit on one line (SPEC §2.8) and strings can't be joined with `+`,
so a template of a page has to be written as a `List[String]` of one-line literals and
`join(lines, separator: "\n")`. tweedehands-zoeker (`Zoeker.pst`) writes an HTML page
with a stylesheet and a small script that way: 60 lines of `"...",` with every `"`
escaped as `\"` and every `{` of the CSS and the JavaScript as `\{`. It works, but the
markup is hard to read and to edit, and any program that writes HTML, SQL, a shell
script or a help text meets the same.

Asked for: a multi-line string literal, for example one that starts with `"""` on a line
of its own and takes its indentation from the closing `"""` (as Java's text blocks and
Swift's multi-line strings), still interpolating `{expr}`. A form in which `{` is literal
unless written another way (`\{expr}`, or a raw variant) would spare templates of CSS
and JavaScript, which are full of braces.

Decided (2026-12-10): a text block. `"""` ends its line; the text starts on the next line
and ends at a closing `"""` on a line of its own, whose column says how much indentation
every line loses (a line further left is an error). Every literal is a template, so a
text block is one too: `{expr}` interpolates and `\{` is a literal brace, as in §2.8.
This is Delphi 12's form (`'''`) with Pasthon's quote; Free Pascal has it since 2025,
beside its own backtick strings. As in Delphi, the last line has no line break of its
own: an empty line before the closing `"""` gives one. No raw form. Spaces at the end of
a line are dropped (editors and `pst fmt` drop them anyway, so keeping them would let
formatting change the program; a space that must stay is `\u{20}` or `{" "}`), and
every line break is `\n`, whatever the source file uses. Fifth of #107-#111.
Text blocks, as decided: `"""` ends its line, the closing `"""` first on a line of its own sets the indentation the lines lose (a line further left, or text after the opening `"""`, is `E0012`; no closing line is `E0004`), spaces at line ends are dropped, lines are joined with `\n`, and the last has no line break of its own. They interpolate and escape like other strings; `"` needs no escape. The lexer scans them as one string (`textBlock` in `Lexer`); a placeholder still fits on one line, and one left open skips to the block's end, so nothing after it cascades. `pst fmt` keeps the block's lines as written; the language server colours each of its lines (semantic tokens per line). SPEC §2.8 and §2.9; cases `build.text-blocks`, `tokens.text-blocks`, `check.text-block-errors`, `lsp.semantic`. The compiler doesn't use them yet: v0.10, its seed, can't read them.

### #111 `Time` writes only ISO-8601, with every digit of the nanoseconds

library · request · reported 2026-12-10, tweedehands-zoeker · fixed in b666c3e

`toString(now())` gives `2026-12-10T22:42:52.825304395Z`. To show a person the time
("10-12-2026 23:42", "10 dec 23:42") a program picks the parts out with `year`, `month`,
`day`, `hour` and `minute` and pads them itself (#108). Asked for: a way to write a date
and time with a pattern (`format(dt, "dd-MM-yyyy HH:mm")`, as Joda-Time, which `Time`
follows, has), and month and weekday names, at least in English.
`Time.format(x, pattern, names := English)` writes a `LocalDate`, `LocalTime`, `LocalDateTime` or `DateTime` with all of Joda-Time's pattern letters (`G C Y x w e E D M d a K h H k m s S z Z`), quoted text and `''`. `parseLocalDate`, `parseLocalTime`, `parseLocalDateTime` and `parseDateTime` with a pattern read the same patterns into a `Result`: adjacent numbers by their count (`yyyyMMdd`), `yy` as 2000-2099, names ignoring case, a missing year as `defaultYear` (2000, as Joda; "10 dec" needs the current year passed), other fields checked against the date; `z` can't be read, as in Joda. `DateNames` (`English` the default) gives another language's names. `Clock.parseDateTime(s, pattern, zone)` reads zone names from tzdata. A letter that isn't a pattern letter, or a field the value hasn't, panics. SPEC §14; tests in `Time` (with round trips) and `Clock`.

### #110 `Curl` gives no response headers

library · request · reported 2026-12-10, tweedehands-zoeker · fixed in 665e976

A `Response` has the status and the body, not the headers. tweedehands-zoeker stops at a
429 from Marktplaats and would like to honour `Retry-After`; other programs need
`Content-Type` (to know how to read a body), `Location`, `ETag`/`Last-Modified` (for
conditional requests), `Set-Cookie`, or rate-limit headers. The OAuth2 work found them
not needed (#73); this is a use that needs them. Asked for: the headers on the
`Response`, as a list of name and value pairs in their order (names can repeat), and
`header(r, name): Option[String]` that ignores case.

Decided (2026-12-10): as asked. `Response.headers` lists the name and value pairs in the
order received (of the last response, after redirects), and `header(r, name)` finds the
first, ignoring case. Third of #107-#111.
`Curl.Response` has `headers: List[Header]` (`name`, `value`), in the order they came, from curl's header callback: a status line starts them anew, so after a redirect they are the last response's; an obsolete folded line continues the value before it. `header(r, name): Option[String]` finds the first, ignoring case. SPEC §14; tests in `Curl` over loopback and on the line rules. A program that builds a `Response` itself (tweedehands-zoeker's `Zoeker.pst`) adds `headers: []`.

### #109 `Files` can't tell when a file was last changed

library · request · reported 2026-12-10, tweedehands-zoeker · fixed in eb93ea8

There is no way to read a file's modification time (or its size) without `LibC.stat` in
unsafe code. tweedehands-zoeker keeps a cache of web answers that expire after an hour;
it now writes the time into the first line of each cache file and reads it back.
`make`-like tools, caches and "is this newer than that" checks all need it. Asked for:
`modified(path): Result[Instant, String]` and `fileSize(path)`, or a `fileInfo(path)`
record with both (and the kind: file, directory, link).

Decided (2026-12-10): `fileInfo(path): Result[FileInfo, String]`, a record with `size`,
`modified` (an `Instant`) and `kind` (file, directory, link, other); a link is not
followed. Second of #107-#111.
`Files.fileInfo(path): Result[FileInfo, String]`: `kind` (`FileKind`: `RegularFile`, `Directory`, `SymbolicLink`, `Other`), `size` in bytes and `modified` (a `Time.Instant`, to the nanosecond). It uses `lstat` (new in `LibC`), so a symbolic link is described as itself. `Files` now uses `Time`. SPEC §14; test "file info" in `Files`.

### #108 Interpolation pads only with spaces: no zero padding

language · request · reported 2026-12-10, tweedehands-zoeker · fixed in 658c6b8

`{x:width}` pads with spaces, and `justify` too. Writing an amount as `12,05` needs the
cents with a leading zero, and tweedehands-zoeker writes `if cents < 10 then "0{cents}"
else "{cents}"` for it. Times (`09:05`), dates, file names with numbers and fixed-width
hexadecimal (`hexText(n, digits)` exists for that one case) need the same. Asked for:
zero padding in the format, for example `{cents:02}` (a width written with a leading
zero pads with zeros, as C's `%02d`), on integers.

Decided (2026-12-10): `{x:02}`. A width written as a literal with a leading zero pads an
integer with zeros, after a minus sign; on anything but an integer it is an error. First
of #107-#111, before #102-#106.
A width written as a literal with a leading zero pads an integer with zeros, after its minus sign, as C's `%05d`: `{cents:02}` gives `05`, `{-7:04}` gives `-007`. Only the literal by itself does it (`{x:02 + n}` pads with spaces); on anything but an integer, or with decimals, it is `E0423`. The parser marks the placeholder (`FormatPart.zeros`), `Emit` calls `System.zeroPadded` instead of `justify`. SPEC §2.8 and §16.3; cases `Strings.test_format_specifiers`, `check.typecheck.Format.test_errors`, `ast.parser.Expressions.test_format_specifiers`.

Decided (2026-12-10): `format(dt, pattern)` with Joda-Time's pattern letters, month and
weekday names in English by default, and a parameter for the names in another language;
`parse(text, pattern)` reads with the same patterns and returns a `Result`, as Joda's
`DateTimeFormatter` does both. Fourth of #107-#111, after #108, whose zero padding it
uses.

### #84 After the next release: the formatter parenthesizes a long `uses` clause

tooling · reported 2026-12-07, from #80 · fixed in ef7a420

A `uses` clause can be parenthesized since #80, but the formatter leaves one that is too
long and written without parentheses as it is, because the compiler's own long clauses
(`Pst`, `Lsp`, `Emit`, `Mcp`, `Query`) would get them and v0.9.1, which builds the
compiler, can't read them. Once a release has #80: let the formatter put a `uses`
clause longer than its line in parentheses and fill it, reformat the compiler, and drop
the sentence about it from SPEC §15.3.
`pst fmt` now parenthesizes a `uses` clause that is too long for its line, and fills the lines with units. The last unit's comment moves after the `)`. The compiler's `Pst`, `Emit`, `Lsp`, `Mcp`, `Query` and `Resolve` were reformatted, and they build from the v0.10 seed. SPEC §15.3 no longer leaves such a clause as written. The `fmt.uses` case has a long clause written without parentheses (`Bare.pst`).

### #97 Gtk's test "setting a widget to what it shows leaves the source quiet" fails under load

bug · reported 2026-12-08 · fixed in c7998d4

Run alone it passes (6 of 6), but in a run of `unit-tests` beside other cases it once
failed: `assertion failed: ready = [1]: setter 2 woke the source`. Setter 2 is
`setText` on an entry. Something in GTK, perhaps an entry's cursor blink or a deferred
redraw, makes the main context ready, and the test then sees it as a wake from the setter. Find
what woke it and make the test wait for it or tell it apart.
Reproduced with 12 runs in parallel: 10 failed, each blaming a different setter, so GTK's own work woke the source, not the setters. `quiets` now waits for three quiet waits of 30 ms in a row, not one. A setter now fails only when all three of its rounds wake the source, which one that really wakes it does every time. After the change, 12 of 12 parallel runs pass, and a setter changed to set a new text each round still fails the test.

### #98 C functions declared outside their library's unit

library · bug · reported 2026-12-08 · fixed in 1bdf2a9

A scan of every `external` block found that `std` keeps to the rule (libc in `LibC`, libm
in `Math`), but `lib` doesn't, all around GLib:

- `Gtk` declares `g_filename_from_uri`, `g_strfreev` and `g_error_free` (GLib) and
  `gdk_event_get_source_device`, `gdk_device_get_source` and `gdk_event_free` (GDK) in
  its `libgtk-3` block, where they're found only because GTK loads those libraries.
- `Collation` has a `libglib` block of its own, `g_free` again among it.
- `Cairo` declares `g_object_unref` and `g_error_free`, and librsvg's functions.
- `GeoClue` declares `g_cancellable_new` and `g_cancellable_cancel` (GIO) and
  `g_error_free`; `Secret` declares `g_error_free`.
- `Cairo`, `GeoClue`, `Secret` and `Gtk` each read a `GError`'s message their own way,
  two by a byte offset.

To do: each C function in its library's unit (`Glib`, `GObject`, `Gdk`, a new `Gio`, a
new `Rsvg`), and a `GError` read once, in `Glib`. `Glib`, `GObject` and `Collation` move
from `lib/gtk3` to `lib/glib`: they aren't GTK's, and `uses` finds a unit in any folder.
Each C function is now in its library's unit. `Glib` has `g_error_free`, `g_filename_from_uri`, `g_strfreev`, the collation calls and `GError`, plus `errorMessage(error, otherwise)`, which reads and frees a `GError`; `Cairo`, `GeoClue`, `Secret` and `Gtk` now read errors with it. `Gdk` has the device and event calls. The new `Gio` has the cancellable calls, and the new `Rsvg` (in `lib/cairo`) has librsvg's. `Glib`, `GObject`, `Gio` and `Collation` now live in `lib/glib`; the `uses` lines of did and of the libraries stay as they are. Cairo's `loadDrawing` error now carries librsvg's reason. A rescan finds no C function outside its library's unit.

### #91 `Math`: the rest of libm

library · request · medium priority · reported 2026-12-08 · fixed in 6b5719d

`Math` has `Pi`, `sqrt`, `sin`, `cos` and `abs`; `System` has `trunc`, `round`, `floor`,
`ceil`, `min` and `max`. Missing are what libm gives and programs commonly need, map
projection for one (did's tiles, `Mvt`): `tan`, `asin`, `acos`, `atan`, `atan2`, `exp`,
`ln`, `log10`, `log2`, `pow`, `hypot`, `sinh`/`cosh`/`tanh`, `E`, and `isNaN`/`isInfinite`.
They are thin calls to libm, in the style of `sqrt`. Free Pascal's `Math` goes further
(statistics, rounding modes); those wait for a use.
All of the list, in `Math` on libm: `tan`, `asin`, `acos`, `atan`, `atan2`, `sinh`, `cosh`, `tanh`, `exp`, `ln` (libm's `log`), `log10`, `log2`, `power` (`pow`; a whole word, as SPEC §2.5 and Free Pascal have it), `hypot`, `E`, and `isNaN` and `isInfinite` in Pasthon. `Mvt` no longer declares `atan` and `exp` itself. Decided: `Math` is the one unit that declares libm, and SPEC says so.

### #96 An HTTP server

library · request · low priority · reported 2026-12-08 · duplicate of #56

`Net` has TCP and `Curl` is a client; there is no way to answer HTTP requests, which
Free Pascal's `fcl-web` gives. Useful for a local service or a callback page (OAuth2's
redirect is served today by hand on `Net`). Wait for a program that needs more than that.

### #92 SQLite

library · request · medium priority · reported 2026-12-08 · duplicate of #46

A desktop program keeps data between runs: did's cache and places, for one. Nothing in
`std` or `lib` stores more than a file. A `lib/sqlite` on `libsqlite3.so.0`, in the style
of `Regex` (no C types in the API, `Result` for what can fail): open a database, run a
statement with parameters, step through rows with typed columns, transactions. No general
database layer like Free Pascal's `SQLDB`: one engine, used directly.

### #90 Reflection: what did's first use showed

tools · report · from DiD, 2026-12-08 · fixed in cde9504

DiD decoded OSM Calendar's events JSON with `tools/Reflect` and `JsonCodec`: nested
records, an `Option` record that is `null` or missing, `List[Real]`, defaults and the
API's extra keys all worked, and the generated code compiled first time. The friction:

1. Without `pst` on `PATH`, `tools/Reflect` failed with "pst index … failed: " and no
   reason (the exit status 127 of a program that couldn't start).
2. A top-level array took a hand-written loop over `beginList`/`nextItem`.
3. Unknown keys are an error unless `skipUnknown`, which a web API's answers need but the
   doc of `decode` doesn't lead with.
4. `Option[Record]` can't be interpolated (E0421), so a debugging print needs a `case`.
1: `tools/Reflect` now tells a program that can't start (status 127: "can't run 'pst': give the compiler's path with --pst") from one that failed (its status and output). It still finds `pst` on `PATH`, because a program doesn't know which compiler ran it. 2: no new entry point is needed. `decode`'s `with` gives a lambda its parameter type, so a top-level array is `with: (d) => decodeList(d, decodeEvent[ref JsonDecoder])`. `decode`'s doc and SPEC now show this, and the tour runs it. 3: `decode`'s doc now opens with unknown keys: an error, as a configuration's typo should be, or skipped with `skipUnknown`, as a web API's answers need. Decided: the default stays strict. 4: as designed (§4.10): a record is `Printable` only with a `toString` of its own, and so is an `Option` of it. Generating `toString` for marked records is left for #89.

### #33 Reflection: a generator first, then the language support it shows is needed

language · request · from SPEC §18a, moved here 2026-12-06; rewritten 2026-12-06 · fixed in bdc632f

A program asks at run time which types and routines a unit has, and reads and builds
values of them by name. It has to fit every probable use, not only did's:

| Use | Needs |
|---|---|
| JSON, XML, YAML/TOML configuration, binary formats | field names and types, defaults, mapping to a schema it doesn't control (`"@id"`, `"max_zoom"`, attribute or element) |
| database rows, CSV columns | the same, plus a field's position and column name |
| RPC, MCP tools, command line subcommands | routines by name, their parameters, `invoke` |
| JSON Schema, MCP tool descriptions, `--help` | doc comments, types, which fields may be missing |
| debug printing, structural diff, property editors | reading and setting fields, enum members, union variants |
| generic code over "any decodable `T`" | a trait function that builds a `This` from nothing |

Left out on purpose: types made at run time, proxies, an `Any` type, and reaching
into types that aren't marked. Each goes against §17 or the opt-in model.

**Checked at compile time wherever it can be.** Only the data is checked when the
program runs: a missing key, a string where a number belongs. Mistakes in the program
are compile errors: a misspelled tag, a tag for a field that doesn't exist, a tag with
an argument of the wrong type, a field read as the wrong type, a converter that doesn't fit its
field. So the generator validates nothing that the checker can: it writes code, and
checking that code is the check. The run-time `Value` path is only for what is dynamic
by nature (an RPC call by name, a property editor), at the program's boundary.

**Phase 1: a code generator, with no compiler support.** A Pasthon program (`tools/`)
that ships without a seed release and fixes nothing in the language, to find the
design by using it.

- **What is reflected** is declared in code, never in comments: comments stay
  comments, for people. A unit has a procedure that nothing calls, which the generator
  reads and the checker checks as any code:
  ```pascal
  { What tools/Reflect generates code for; never called. }
  procedure reflection()
      reflect[Order]()                                { a type }
      reflect(restock)                                { a routine }
      Json.key((o: Order) => o.maxZoom, "max_zoom")   { a field's tags }
      Xml.attribute((o: Order) => o.id)
  ```
  Each library declares its own tag routines, with typed parameters. A field is named
  by a lambda that reads it, so a field that doesn't exist, a tag for the wrong type
  or an argument of the wrong type is a compile error; the routines do nothing when
  called. The generator finds the procedure by its name and reads its calls.
- **Input:** the compiler's own units, as `ResolveDump` uses them (or `pst index FILE
  --json` and `pst ast`): resolved types, aliases and types of other units, doc
  comments (as text for the descriptions, never as instructions), locations.
- **Output:** a unit of its own next to the source, `OrdersReflect.pst` for `Orders`,
  rewritten on each run; the source file is never edited. That unit sees only what
  `Orders` exports, so in phase 1 a marked type must export its fields, and the
  generator says so when one doesn't. Phase 2 lifts this: then all fields of a marked
  type are reflected, since the mark is the type's author's consent.
- **Typed codecs, the main path.** `Reflect` (std) declares two traits that a format
  implements on its reader and writer: `Decoder` (`readString(var this)`,
  `readInteger`, `readReal`, `readBoolean`, `beginRecord`, `nextField(var this):
  Option[String]`, `beginList`, `nextItem`, `skip`, ...) and `Encoder` (the writes to
  match). For each marked type the generator writes `decodeOrder[D: Decoder](var d: D):
  Result[Order, String]` and `encodeOrder[E: Encoder](var e: E, x: Order)`: each field
  read and written with its own type, nested types through their own codecs, and the
  record built with every field named. No intermediate tree: values go straight from
  the reader into records (serde's model). A missing field takes its default, or is an
  error naming it; the decoder's options say whether an unknown field is an error or is
  skipped.
- **Your own codec wins:** a `decodeT` or `encodeT` that the unit declares itself is
  used for every field of that type, for data that doesn't fit the generated mapping
  (did's presets write `'area'` for `['area']`). It is checked against the signature
  the generated code calls it with.
- **Generics:** a marked `Page[T]` gets codecs that take `T`'s codec as a parameter,
  since the generator doesn't know which instances the program makes; passing one that
  doesn't fit is a compile error. `List`, `Option`, `Map`, `Set`, enums and unions are
  covered by `Reflect` itself.
- **The entry point names the type:** `Json.decode(text, with: decodeOrder)`, since
  without the trait form a result type can't choose the codec.
- **Bindings:** `Json` and `Xml` implement `Decoder` and `Encoder` (a record is an
  object; or an element whose fields are child elements, or attributes with
  `Xml.attribute`, a `List` field repeated elements, an `Option` one that may be
  missing).
- **The dynamic path, for what can only be run-time checked:** the descriptions,
  `TypeInfo` (name, unit, doc, kind: record, wrapper, union, enum or alias; fields;
  variants; enum members), `FieldInfo` (name, type, doc, its tags, its default or
  none) and `RoutineInfo` (name, doc, parameters with name, type, `var` and default;
  result); `Value = VNone | VBool | VInteger | VReal | VString | VList | VMap |
  VRecord | VVariant`, with `toValue`/`fromValue` generated through the same codecs (a
  `Value` is one more format); field reads and writes by name; and `invoke(name,
  args: List[Value]): Result[Value, String]` as a `case` over the marked routines.
- **Staleness:** a removed, renamed or retyped field, or a new one without a default,
  makes the generated code fail to compile. A new field with a default doesn't: it
  goes unread and unwritten until the generator runs again, which a test case catches
  by rerunning it on the repository and failing on a difference, as `fmt.repo` does.
  Only phase 2's hidden unit closes this at compile time.
- Steps: `reflect` and the tag routines, and the generator's reading of them; `Decoder`,
  `Encoder` and the codecs; the `Json` binding, with one of did's decoders moved over
  to judge it; the `Xml` binding and writing; then the dynamic path and `invoke`.

**Phase 2: language support for what phase 1 shows hurts.** Each is its own decision,
made with phase 1's code in hand. The likely ones:

- **The generated code made by the compiler,** as the AST of a hidden unit after the
  check pass, checked and emitted as source is; `pst reflect FILE` prints it. Nothing
  to run and nothing to go stale, so a new field is always encoded: the one check that
  phase 1 can't make at compile time. Being part of the unit, it reaches non-exported
  fields too.
- **Marks and tags as syntax** next to what they mark, instead of a procedure
  elsewhere in the unit: directives (#58), `jsonKey("max_zoom") maxZoom: Integer`,
  checked where they are written.
- **A trait function without `this`,** chosen by `This` where the generic is
  instantiated: `Decodable = trait` with `function decode[D: Decoder](var d: D):
  Result[This, String]`. Then `Json.decode[Order](text)` is ordinary generic code and
  the explicit `with:` goes. Worth having on its own: `parse(s): This`, `default():
  This`.
- **Generic trait functions,** for a typed field visitor (`function field[F](var this,
  name: String, value: F)`), so generic code walks a record's fields with their own
  types instead of through `Value`.
- **Per instance generics,** once the compiler knows which `Page[T]` a program uses.
Phase 1 as planned, with no compiler change. `std/Reflect`: `reflect[T]()` and `reflect(routine)`; the `Decoder` and `Encoder` traits; codecs for `List`, `Option` and `Map`; `Tag`; `Value` with `ValueDecoder` and `ValueEncoder` as one more format; `field` and `withField`; the `TypeInfo`, `FieldInfo`, `RoutineInfo` and `ParameterInfo` descriptions. `tools/Reflect.pst` reads `pst index` and `reflection()`'s calls, and writes and formats `XReflect.pst`: `decodeT` and `encodeT` for marked records, wrappers, enums and unions (external tagging), and for generic records taking their type arguments' codecs; a unit's own `decodeT` wins; `types()`, `routines()` and `invoke`. It reports unexported fields, unmarked types without a codec, and `var` parameters. `--check` backs the new case `reflect.repo`. `lib/json/JsonCodec` is a pull reader with no `JValue` in between, plus a writer and `jsonKey`. `lib/xml/XmlCodec` maps attributes (`xmlAttribute`) and repeated elements for lists, plus `xmlName`. Both are units of their own beside `Json` and `Xml`, because the compiler uses `Json` and must keep building with the release. `examples/reflect` shows all of it, run by `examples.reflect-tour`. Decided, as the plan left open: a missing `List` field is `[]` (XML can't write an empty repeated list); a `None` field is left out; a union is an object with its variant's name as the one key; nested types are marked one by one, keeping reflection opt-in. Changed from the plan, because the language can't do it yet: a tag names its types (`jsonKey[Order, Integer]((o) => o.maxZoom, "k")`), readers sit behind a `ref`, and the entry point names the instance. These and the rest of phase 2 are in #89. Not done: moving one of did's decoders over to judge it, which is DiD's to try.

### #73 `OAuth2`: an OAuth 2.0 client, for desktop programs and services

library · request · reported 2026-12-07 by the user, for DiD · fixed in 76acdb8

DiD will need to sign in to services. A unit, `OAuth2` in `lib/oauth2`, written in
Pasthon on `Curl`, that gets and keeps access tokens:

- **Authorization code with PKCE** (RFC 7636, RFC 8252 for native apps): opens the
  system browser at the authorization URL, takes the redirect on a loopback port
  (`http://127.0.0.1:PORT/`, `Net.listen`), checks `state`, exchanges the code.
- **Device authorization** (RFC 8628): a code for the user to enter elsewhere, polled
  until granted; for programs without a browser at hand.
- **Client credentials**, for services.
- **Refresh tokens**: an access token is renewed before it expires, and a request
  that comes back 401 is tried once more with a new one.
- **Discovery** from `/.well-known/openid-configuration` (RFC 8414), so a provider is
  set up by its issuer URL. ID token checking (OpenID Connect) needs signatures:
  after #48.

Tokens are values the program keeps (a file of its own, or the desktop's secret store
later); they never go into logs or `toString`.

Needs first, each worth an issue of its own when this starts: `Curl` sending a body
and headers (`post(net, url, headers, body)`, today it only does `get`) and giving
the response's headers and status; random bytes from the system for `state` and the
PKCE verifier (`Random` reads `getrandom` only for its seed); a way to open a URL in
the browser (`OS`, `xdg-open` on Linux; per platform, #71). Has: SHA-256
(`Hashes`), Base64url (`Encoding`), `Json`, `Net.listen`. Related: #48, #56.
DiD's session had already written `Curl.request` (any method, headers, body), `lib/oauth2` with PKCE, the loopback redirect and the token answer, and `lib/secret` for the keyring (606b70f, c48f4ff, 5bb71cb); I built on those. Added the rest of the issue. The device flow: `deviceForm`, `parseDeviceCode`, `deviceTokenForm`, `parseDevicePoll` (`Pending`, `SlowDown` growing the interval, `Granted`). Client credentials. A `Token` record from `parseToken(body, now)`, with `needsRefresh` (a minute ahead), `refreshForm` (keeping the old refresh token when the answer has none), `authorization`, and a `toString` without the secrets. Discovery after RFC 8414 (`discoveryUrl`, `parseProvider` checking the issuer). `post(net, endpoint, form)` on `Curl`. The needs: `Random.randomBytes(count)` from `getrandom`, `Processes.openUrl` (`xdg-open` through `sh`, the URL passed as `$1`; other platforms with #71). Decided: the unit stays free of I/O as DiD made it, making forms and reading answers while the program sends them, so it waits on all its sources at once; a 401 is retried after a refresh by the program, as the unit's comment says; the response headers aren't needed. SHA-256 comes from `Hashes` now, not GLib, so OAuth2 doesn't need GTK's libraries. The forms and parsers follow #79 (`codeForm`, `parseToken` for DiD's `tokenRequestBody` and `accessToken`). ID tokens wait for signatures (#48). SPEC §14 and §14.1.

### #79 Naming across std and lib is inconsistent

library, language · reported 2026-12-07, by a review the user asked for · fixed in b65a833

A review of every exported name in std and lib (2026-12-07). The spec has no rule on
abbreviations, constructors or changed copies (§2.5 covers only case), so most of this
is judgment; the first step is to write those rules, then rename. The findings, most
important first:

- **Time contradicts SPEC §4.4:** `compare(a, b): Integer`, `plus`, `minus`, `times` and
  `contains` aren't `operator` routines, so `a + d` and `a < b` don't work on its values,
  and `compare` means two things in std (Numbers returns `Order`). `DateTime` is the
  zoned type, but `dateTime(...)` and `parseDateTime` give a `LocalDateTime`
  (`parseZoned` gives a `DateTime`); Toml's `asDate`/`asTime` are local types too.
- **Missing rules in §2.5:** full words (`byteLen`, `parseInt`, `sep:` in
  `split`/`join` against `separator` in Csv, `hexStr`/`binStr` against
  `Encoding.toHex`); constructors named after their type (`newCrc32` in Hashes,
  `newNet`, `newSurface`, `newUi` in lib, `reader()` in Xml and Csv beside
  `xmlWriter()`; `randomize()` returns a `Generator`); a changed copy as a participle
  (`normalized`, `repeated`, `filled`, but `Paths.normalize`).
- **Bytes and text:** `read`/`readAll`/`readBytes` mean different things in `IO`,
  `Net`, `Binary` and `Zlib`; `timeout` is seconds in `OS.runFor` and milliseconds
  elsewhere; "at offset N" in errors counts characters in Json, Url and Time but bytes
  in Encoding, Binary and Regex, while `slice` takes bytes.
- **Clashing type names:** `Toml.Entry` and `Archive.Entry` against `System.Entry`;
  `Archive.Reader`, `Writer`, `Entries` and `Zlib.Format` unprefixed; `Xml.Attribute`,
  `Event`, `Text` against `Terminal.Attribute` and `Gtk.Event`. Form and query pairs are
  `Url.QueryParam` in one unit and `Pair[String, String]` in another, where
  `System.Entry` would do.
- **Duplicates and lone exceptions:** `OS.exit` beside `halt`; `SortedMap.put` and
  `hasKey` beside no `[]` operators; `Net.parseAddress` returns `Option` where every
  other `parse` returns `Result`, and `Url.parseQuery` can't fail; `Gtk.getText` (the
  only `get...`); `Json.JBool` beside `TBoolean`; `Cairo.writePng` and `Gtk.snapshot`
  return `Boolean` and `Gtk.loadImage`/`newUi` an `Option` where std uses
  `Result[_, String]`; `Zlib.crc32` returns `Integer` and `Hashes.crc32` a `UInt32`;
  `Archive`'s `perm` against `mode` in `IO` and `OS`; `Curl.active` is a count;
  `Cairo.clear` fills while `Gtk.clear` empties; `Regex.replace`'s `template` against
  `replacement`; `toText` in the libraries against `toString` in std (`"{j}"` then
  doesn't work).

The full report, with file and line for each name, is in this session's transcript;
redo the review before starting, as names move. Several of these units are used by the
compiler, so their renames wait for a release as #78 does.
Redid the review, then wrote the rules first: SPEC §2.5 now has whole words, a value made by the routine named after its type (no `newT`: `new` is the built-in), parts read without `get`, changed copies as participles and changes in place as verbs, operators for order and arithmetic (`compare` always returns `Order`), `toString`/`parse`, `Result[T, String]` for what can fail (`Option` only for "there is none", never a `Boolean`), times in milliseconds and positions in bytes, and no type names that hide `System`'s or each other's. Then renamed, in every unit the compiler doesn't use. `Time`: `+ - * <`, unary `-` and `in` through operator routines (`isBefore`, `isAfter`, `isLonger`, `isShorter` gone); `localDate`, `localTime`, `localDateTime`, `parseLocalDate`, `parseLocalTime`, `parseLocalDateTime`, and `parseDateTime` for the zoned one (`parseZoned`; also in `Clock`); decided: a `DateTime` orders by its instant, then its zone's name, so that `<` agrees with `=`. Constructors: `Hashes.crc32()` ... `sha256()`, `Curl.transfers()` (the type `Net` is `Transfers`, `active` is `activeCount`), `Cairo.surface`, `sprite`, `image`, `Gtk.ui`, `xmlReader`, `csvReader`, `Random.generator()` (`randomize`). `Gtk.text` (`getText`); `Paths.normalized`; `SortedMap`'s `m[k] := v` and `k in m` (`put`, `hasKey`). `Result` from `Net.parseAddress`, `Cairo.writePng`, `Gtk.ui`, `loadImage` and `snapshot`. `toString` in `Xml`, `Toml` and `Csv`; `Toml.asReal`, `asLocalDate`, `asLocalTime`. Types: `ArchiveEntry`, `ArchiveEntryKind`, `ArchiveReader`, `ArchiveWriter`, `ArchiveEntries`, `Toml.TEntry`, `XmlEvent`, `XmlAttribute`, `ZlibFormat`; `Url`'s query and `Encoding`'s form fields are `Entry[String, String]` (`QueryParam`, `Pair`). `Zlib.crc32`/`adler32` went (`Hashes` has them), `Archive`'s `perm` is `mode`, `Cairo.clear` is `paint`, `Regex`'s `template` is `replacement`; `Url` and `Time` give byte offsets. `OS.exit` and `runFor`'s seconds went with #74. Left for after the release, as the compiler uses them: `Strings`, `Json` and the reading routines, in #88.

### #76 The runtime's C calls and `LibC`, per target

code generator, library · request · reported 2026-12-07, from #71 (docs/platforms.md) · fixed in 8fe5c87

The generated code calls glibc-only functions: `strverscmp` (write it in Pasthon),
`dprintf` and `write` for panics (`_write` on Windows, a board stub on newlib),
`newlocale`/`uselocale` (other calls on Windows, none on newlib), and
`sigaction`/`sigaltstack` for stack overflow (a vectored handler on Windows, a stack
limit on WASI and bare metal). Gather them in one table per target in `Emit`, so a
target is one place to fill in, and give `LibC` a platform file per C library
(`errnoLocation` is `__error` on macOS, `__errno` on Android and newlib; the layouts of
`termios`, `stat` and `addrinfo` differ). Windows calls go in a `Win32` unit per DLL.
Do the parts that need no second target now (`strverscmp`, the table) so Linux code
doesn't grow more of them.
Done what needs no second target, as the issue asked: the leak report no longer calls `strverscmp`: the compiler sorts the places in Pasthon (`naturalLess`, digit runs as numbers) and writes them in that order, so the report compares their addresses. The runtime's C calls go through `ccall`, which only takes a name from one table in `Emit`: `StandardC` (in every C library) and `LinuxC` (`dprintf`, `write`, `newlocale`, `uselocale`, `sigaction`, `sigaltstack`); the program's own C calls go through `callC`. The rest needs the second target, and is in #34: its list of C functions, `LibC`'s platform files and the `Win32` units.

### #77 `Paths` for Windows

library · request · reported 2026-12-07, from #71 (docs/platforms.md) · fixed in 22fa52f

`Paths` is lexical and POSIX: `/` separators, absolute from `/`. Windows paths have
drive letters (`C:\x`, and the drive-relative `C:x`), `\` and `/` both as separators,
UNC paths (`\\server\share`) and `\\?\` paths. Give `Paths` a `Paths.windows.pst` with
the same API and Windows' rules, and decide whether a program can also handle the
other platform's paths (`Paths.posix` on Windows), as tools that read archives need.
Decided: both rule sets as units of their own, usable on every target, and `Paths` as the target's. `PosixPaths` is the old `Paths`; `WindowsPaths` has the same routines with Windows' own rules for file paths (drives, UNC shares, `\\\\?\\` device paths, `\\` and `/`, names compared without case; `\\x` is rooted but not absolute). `Paths.pst` forwards to `PosixPaths`, `Paths.windows.pst` to `WindowsPaths`. The compiler's own `PosixPaths` (a different API) is now `HostPaths`, so the std unit doesn't hide it. SPEC §3.5, §14.

### #75 Split the clock and the zones out of `Time`

library · request · reported 2026-12-07, from #71 (docs/platforms.md) · fixed in 22fa52f

Date arithmetic works everywhere; `now`, `zone(name)` and `systemZone` need a clock and
time zone data that bare metal and WASI lack, and that differ per platform (TZif files
on Linux and macOS, a packed file on Android, Windows zone names). Keep values,
arithmetic, parsing, `utc` and fixed offsets in `Time`; move `now`, `zone` and
`systemZone` to a new `Clock`, with platform files for where the zones come from.
`Time` keeps the values, arithmetic, parsing, `utc` and `fixedZone`, and now makes zones from data: `tzif(name, data)` for TZif bytes and `posixZone(rule)` for a POSIX TZ rule, so a platform's zones can come from anywhere. `parseZoned(s, find)` takes the lookup of a zone name. The new `Clock` has `now()`, `now(z)`, `zone(name)` (the tzdata files), `systemZone()` and `parseZoned(s)`. `Time`'s tests use `posixZone` and no longer need the system; the ones on the tzdata files moved to `Clock`, which checks each zone against its POSIX rule. Platform files for `Clock` come with a second target (#76). SPEC §14.

### #74 Split `IO` and `OS` by what platforms can do

library · request · reported 2026-12-07, from #71 (docs/platforms.md) · fixed in 22fa52f

`IO` mixes the console with files, and `OS` mixes the command line and environment with
directories and processes; no platform but the desktop ones has all of either, so by
#71's rule a phone or a board would have neither. Cut them: `IO` keeps the console
(`write`, `writeln`, `readln`), a new `Files` has file and directory routines (from
`IO`: `open`, `create`, `readAll`, `writeAll` and the rest; from `OS`: `currentDir`,
`changeDir`, `listDir`, `isFile`, `isDir`, `makeDir`, `removeDir`, `removeFile`,
`tempDir`, `realPath`), `Env` has `args`, `env`, `exit` and `programPath`, and
`Processes` has `run` and `runFor`. `IO` and `OS` are used by the compiler, so the
compiler moves after the release that has the new units (as #69).
`IO` keeps the console (`write`, `writeln`, `writeErr`, `writelnErr`, `readln`, `read`). New: `Files` (the `File` routines from `IO`, the directory ones from `OS`), `Env` (`args`, `env`, `programPath`) and `Processes` (`run`). Decided with #79 in mind, as the units were new anyway: no `exit` (`halt` does it), and `runFor` is `run`'s `timeout`, in milliseconds like the rest of std (`setitimer` in `LibC`). The compiler moved too, except for one thing: the release that builds it knows the `argv` built-in only in a unit named `OS`, so `OS` stays with that alone and `Env.args` calls it until the next release (#87). Every user in the repository moved (a script added the units that each file's unknown names came from). SPEC §14, README, docs.

### #82 A loop over bytes costs about 245 instructions an iteration

code generator · reported 2026-12-07, did · fixed in e6e595d

Cairo's new `blur` (three box blurs, a running sum per line: per pixel and channel a
`deref` read into a `List[Integer]`, two list reads, an add, a `div` and a `deref`
write) takes 475 ms for a 940 by 720 surface, `--unchecked` 440 ms. Under callgrind a
200 by 200 surface takes 235 million instructions for about a million steps of the
inner loops, 71% of them in one routine (`boxLine`). C does the same in a few ms. In
did the background's sharpness option blurs the imagery on every frame of the map, so
it can't be used while panning.

To see it:

```
program Bench
uses IO, Time, Cairo
let s := newSurface(940, 720, scale: 1)
clear(s, $336699)
let t0 := now()
blur(s, 3.0)
writeln("blur {toMillis(between(t0, now()))} ms")
```

Asked for: inner loops of integer arithmetic, list indexing and `deref` that compile
to tight code (registers for the locals, no checks or calls per iteration that can be
proved away).
Three of the costs are gone. A list element read from a variable (or a field path of one) that the index can't change is read borrowed: no retain and release calls around it, which were two calls per read. A division whose operands both fit in 32 bits without a sign uses a 32-bit `div` after a quick check, as clang does; the 64-bit `idiv` was half the loop's time on an i5-6500. Conditions of `if`, `while` and `if` expressions that compare integers, characters, Booleans, enums or pointers are a `cmp` and a jump, `and` two jumps, without a Boolean in between; and `Ptr + n` scales by a shift, nothing for bytes. The issue's benchmark: 514 ms to about 270 ms (`--unchecked` 449 to about 260), and the 200 by 200 surface from 235 to 145 million instructions. Locals in registers and the rest are #86.

### #81 A unit named twice in a `uses` clause passes without a word

diagnostics · reported 2026-12-07, did · fixed in 4ed40ff

`uses Lib from "../b", Lib from "../b"` (or `uses A, A`) checks and builds without an
error or warning. In did an edit run twice left `UiScale, UiScale` in a long `uses`
line, unnoticed until a later edit missed it. Asked for: a warning (or an error, as
for a name declared twice) for a unit named twice in one clause.
A unit named a second time in a `uses` clause is `E0108` at that mention, as a name declared twice: "'X' is already in this 'uses' clause; take this one out". An error rather than a warning, as the second mention means nothing (with another source it was already `E0112`). SPEC §16, Explain; case `check.uses-twice`.

### #83 `pst fmt` panics with "index out of bounds" at Fmt.pst:547

bug · tooling · reported 2026-12-07, did · fixed in 4f079dd

`pst fmt` on did's `src/actions/ActionUpgradeTags.pst` (which checks and builds) stops
with `panic P0001: index out of bounds` at `Fmt.pst:547:17` and leaves the file as it
was. Reduced, keeping only lines that still parse (`pst check` gives no E00xx syntax
error; the names are undeclared, which the formatter doesn't mind), it is this file:

```
unit X

function run(graph: Graph, entityId: String, oldTags, replaceTags: Tags): Graph
    for oldTagKey, oldValue in oldTags do
        if not (oldTagKey in tags) then
            if length(vals) = 1 or oldIndex = -1 then
                if oldTagKey in replaceTags and replaceTags[oldTagKey] <> "" then
                    semiIndex := oldIndex
        else
            if getOr(tags, replaceKey, "") <> "" and replaceKey in oldTags and oldTags[replaceKey] <> "" and semiIndex <> -1 then
                if indexOf(existingVals, replaceValue) = -1 then
                    tags[replaceKey] := join(existingVals, ";")
    return case entity of
        Relation(r): replaced(graph, update(r, tags: tags))
```

Asked for: the formatter formats it (or, if it can't, says why without a panic).
Merging an `else` whose block is one `if` into `else if` put the `else` before the line's atoms without moving their brackets' partners (`close`, `open`) one place on; a merged line long enough to break then broke at the atom before a bracket. They move with it now. did's file formats; case `fmt.else-if-merge`, with a merged line that breaks.

### #80 A long `uses` clause can't go over several lines

language · reported 2026-12-07, did · fixed in 5e43125

Since units can be in directories, a `uses` clause names a source for each unit of
another directory, and gets long: did's `ModeSelect` has 31 units from 7 directories on
one line of about 1400 characters. None of the ways to break it is accepted: a newline
after a comma (`E0040` expected unit name, found end of line), a second `uses` (`E0044`
at most once), or a parenthesized list (`E0040` found '('). SPEC §1 continues lines only
inside `(` and `[`.

Asked for: a way to write a `uses` clause over several lines, for instance continuing
after a trailing comma, so that each source directory can have its line:

```pascal
uses Math, Strings,
    GeoVector from "../geo", GeoGeom from "../geo",
    OsmEntity from "../osm", OsmNode from "../osm"
```

A shorter form for several units of one source (`uses GeoVector, GeoGeom from "../geo"`
meaning both) would shorten the lines too, but changes what the clause says now.
Decided: parentheses, as long unions (#61): lines still continue only inside brackets; one `from` per unit, as now. Done: `uses (` ... `)` may go over several lines, with a trailing comma or not. The formatter puts the units after `(` as many on a line as fit and `)` on its own line, keeps one with comments, and drops the parentheses when the clause fits on one line. It doesn't add them to a long clause written without them yet: the compiler has such lines, and v0.9.1 can't read the parenthesized form, so that waits for the next release (#84; the commit message says #81, a number did had already used). SPEC §3.2, §15.3; case `fmt.uses`.

### #78 After the next release: let the compiler use what v0.8 can't build

tooling · reported 2026-12-07, from #69 and #72 · fixed in 8dd1981

The compiler and the std units it uses (`C`, `IO`, `LibC`, `OS`, `Strings`,
`PosixPaths`, `Json`) are built by the latest release, so they wait for it (#72). Once
a release has #61, #63 and #69:

- Parenthesize the long unions in `Ast` (`Expr`, `Stmt`), `Types` (`Type`) and
  `Symbols` (`DeclNode`) again (#61).
- Write `cc: filled(0)` again in `LibC`'s `offsets` test (#63).
- Move the compiler and those units to `Real(i)`, `trunc(r)` and `Integer(c)`, then
  remove `toInt`, `toReal` and `ord` from System, and the note about them in SPEC §9.1
  (#69).
Done after v0.9.1, whose compiler builds this one. The long unions of `Ast`, `Types` and `Symbols` are in parentheses again and `LibC`'s `offsets` test writes `filled(0)`. The compiler, `Strings` and `Json` write `Integer(c)` where they had `ord(c)` (no `toInt` or `toReal` was left); `ord`, `toInt` and `toReal` are gone from System, with SPEC §9.1's note on them, and the type errors' hints name `Real(...)` and the rounding functions.

### #70 Link static C libraries into the executable

language, tooling · reported 2026-12-07 by the user · fixed in 9aed03b

pst writes dynamically linked executables only: each library an `external` block names
becomes a `DT_NEEDED` entry, loaded by `ld-linux` at start (SPEC §10.1). SPEC lists
"static linking of C libraries" as a non-goal (§1), and §10.1 says pst doesn't link
`.a` or `.o` files. But it is useful: a program that uses a library the target machine
doesn't have installed (or has in another version) could still ship as one file, and a
library with no shared build could be used at all.

What it takes: pst would read ELF relocatable objects (in `ar` archives for `.a`), lay
out their sections (`.text`, `.data`, `.rodata`, `.bss`) next to the program's, resolve
their symbols against each other, against the program, and against the shared libraries
still linked dynamically (libc above all), and apply their relocations
(`R_X86_64_PC32`, `PLT32`, `GOTPCREL` and the like). That is a small linker in `Elf`,
in the spirit of compiling without an external linker. C++ objects, TLS, and
constructors (`.init_array`) are a further step.

To decide: how a program asks for it (`external static "libz.a"`, or a build option
naming the archive); whether glibc itself may be linked statically (it is meant to be
loaded dynamically; a fully static executable would need another libc, such as musl);
and which relocations are supported first. Then drop the non-goal from SPEC §1 and the
sentence in §10.1.

- Decided (2026-12-07): the program decides, not the wrapper unit. Pasthon has no
  project file, so it says so in its source, with a compiler directive before
  `program` (§5.3, read by the compiler as `deprecated` is): `linkStatic(["z",
  "pcre2-8"])` names the libraries to link statically, each checked against the
  `external` blocks of the units it uses. A library named there that the program never
  uses is an error: no unit it uses declares it, or nothing the program calls, itself
  or through those units, is in it. Units can't have it. A target that can only link statically (newlib, iOS) links everything so,
  whatever the program says. Still to settle in the work: how a name ("z") matches an
  external block's library (`"libz.so.1"`) and finds its archive.
Done as decided. `linkStatic(["z", "pcre2-8"])` before `program` is a directive the compiler knows, as `deprecated` (on a unit it is `E0816`). A name is the library an external block names without `lib` and `.so`; pst reads `libNAME.a` from the usual directories. The new `Link` unit reads the archive's ELF objects, takes the members that define what the program calls and what those need, lays out their code and read-only data after the program's code and their data after its data, and applies their relocations (64-bit, PC-relative, PLT, GOT-relative); what they take from shared libraries becomes an import as the program's own C calls are, called through a stub. `Elf` writes the address of a statically linked function into its GOT slot, with no relocation for the loader. `E0818` (when the program is built, as only then is it known what it calls): a name no used unit declares, a library nothing called is in, no archive, or a member pst can't link (thread-local data, constructors, a shared symbol's address in data). Tried with zlib and PCRE2 (with its JIT): only `libc.so.6` is needed, valgrind is clean. Still to do, when targets need them: archives for other targets (#34, #71), constructors, thread-local data. SPEC §1, §5.3, §10.1. Case `build.link-static`; CI installs `zlib1g-dev` and `libpcre2-dev` for it.

### #71 Investigate: which std units every platform can have

language, library · request · reported 2026-12-07 by the user · fixed in f55c974

std is written for Linux with glibc: LibC's records are glibc's, the runtime calls GNU
functions (`dprintf`, `strverscmp`, `newlocale`/`uselocale`, `sigaltstack`), and units
like `OS`, `Net`, `Terminal`, `Sources` and `Time` assume POSIX. Scan the platforms
Pasthon may target, and define the set of std units that works on all of them, and
which units, or parts of units, only some platforms have.

Platforms: Linux (glibc, and musl), Windows, macOS, iOS, Android (bionic), embedded ARM
and RISC-V (newlib, bare metal or an RTOS), and possibly WebAssembly (WASI, and the
browser) and the BSDs.

For each, find out:

- **What is there:** files and directories, processes and their arguments and
  environment, clocks and time zones, sockets, a terminal, threads, signals, a locale,
  a heap (how big), standard input and output. Which C library, and which of the C
  functions the runtime calls it has.
- **What a unit's API can promise everywhere:** `IO` without a console (Android, iOS,
  embedded), `OS.args()` without a command line, `Time` without a clock (bare
  metal), paths with drive letters (Windows) or inside a sandbox (iOS).
- **How a unit is split:** one unit whose platform files (`X.T.pst`, §3.5) give the
  same API everywhere; a core unit plus a hosted one; or a unit some targets lack, an
  `E0102` at `uses` there, so a program that needs it fails to compile, not to run.

Result: a table of units by platform, the rule that decides where a new unit belongs,
and issues for the changes: platform files for `LibC` (which can differ per target, as
#66 keeps raw C private), a per-target table for the runtime's C calls, and the moves
between units. Related: #34 (building for other targets), #57 (a multiplatform UI,
which asks the same of the UI), #70 (static linking, which newlib and iOS need).

- Decided (2026-12-07): a unit keeps one API on every target that has it, through
  platform files; a target that can't support a unit doesn't have it, so `uses Net`
  there is `E0102` when the program is compiled, not a failure when it runs. The scan
  decides which units those are, and how units are cut so that what every platform can
  do isn't lost with what some can't.
The scan is docs/platforms.md: Linux, macOS, Windows, iOS, Android, WASI and embedded (newlib) by what they offer (command line, console, files, processes, sockets, terminal, waiting, clock, zones, entropy, signals), the runtime's C calls that aren't everywhere, and std unit by unit with what each needs and which targets get it. Facts not yet tried on a platform are marked. The cuts it asks for are issues: #74 (`IO` and `OS` into `IO`, `Files`, `Env`, `Processes`), #75 (`Clock` out of `Time`), #76 (the runtime's C calls and `LibC` per target), #77 (`Paths` for Windows).

### #69 Conversions are named in two styles that don't pair up

language · reported 2026-12-07 by the user · fixed in edb51e4

Conversions mix a type's name with verbs, taken from different languages:
`Integer(x)` and `Int32(x)` between integer types (Pascal/Delphi typecast syntax, here
checked), `Char(i)` from a code point (Delphi; Pascal has `chr`), `round(r)` (Pascal),
`toInt(r)` (Kotlin; Pascal has `trunc`), `toReal(i)` (Kotlin; Pascal converts
implicitly) and `ord(c)` (Pascal, Python). The directions don't match: `Char(i)` goes
back with `ord(c)`, `toReal(i)` with `toInt(r)`. An enum has `ord(Color.Green)` but
nothing back from an integer (`Color(1)` is an error). The rule the compiler follows,
that a type's name converts only between integer types or to `Char`, is written down
nowhere.

A consistent rule could be:

- The type's name for every conversion that keeps the value: `Int32(x)`, `Real(i)`,
  `Char(i)`, `Integer(c)`, and `Color(i)`, each checked (panics when the value has no
  counterpart).
- A verb only where how to round must be chosen, from `Real` to an integer: `trunc`,
  `round`, `floor`, `ceil`.

To decide: whether `ord` stays (Pascal's name, also for enums) or gives way to
`Integer(c)` and `Integer(Color.Green)`; whether `Color(i)` is allowed; what replaces
`toInt` and `toReal`. Touches SPEC §4.1 and §9.1, `convert` in the type checker, the
`E0300` hints, docs/writing-pasthon.md, and every use in std, lib and the compiler.

- Decided (2026-12-07): a type's name for every conversion that keeps the value, in both
  directions: `Real(i)`, `Int32(x)`, `Char(i)`, `Integer(c)` (a code point),
  `Integer(Color.Green)` (a member's place) and `Color(i)`, each checked (panics when
  the value has no counterpart). From `Real` to an integer, the rounding is named:
  `trunc(r)` (toward zero), `round(r)` (half away from zero), `floor(r)`, `ceil(r)`.
  `toInt`, `toReal` and `ord` go.
Done as decided, in two steps because the compiler is built by the last release (#72): the new conversions are in, and std (but for the compiler's units), lib, the examples, the tests and the docs use them; the compiler's move and the removal of `toInt`, `toReal` and `ord` are #78. `Real(i)` (also from a `UInt64` above `Int64`'s range), `Integer(c)`, `Integer(b)` of a `Boolean`, `Integer(x)` of a `T: Ordinal`, `Integer(Color.Green)` and `Color(i)` (`P0003` in every build when there is no member there); `trunc`, `floor` and `ceil` joined `round` in System, and `Math`'s `floor` and `ceil` went. `Integer(r)` of a `Real` is `E0300`, naming the four. SPEC §4.3, §9.1, the units table, `E0300` and `P0003`; docs/writing-pasthon.md. Case `build.conversions`.

### #72 The latest release can't build the compiler: CI broken since #61

bug · tooling · reported 2026-12-07, found while starting #69 · fixed in 5605a69

`scripts/bootstrap.sh`, as CI runs it, builds the compiler with the latest release
(v0.8) and this checkout's std. Since #61 the compiler parenthesized its long unions
(`Expr`, `Stmt` in `Ast`, `Type` in `Types`, `DeclNode` in `Symbols`), which v0.8
can't parse (`E0040`), and since #63 `LibC`, which the compiler uses, wrote
`filled(0)` with its length from the expected type, which v0.8 can't infer (`E0302`).
The compiler and the units it uses may use only what the latest release supports
(bootstrap.sh's own rule).

The three unions are on one line again, as before #61, and `LibC` writes
`filled[UInt8, 32](0)`; after the next release both can go back. Checked by
bootstrapping from a v0.8 built with `scripts/build-commit.sh v0.8`: stage 2 and
stage 3 are identical.

### #63 `Array[T, N]` in C memory

language · reported 2026-12-06, while writing `Terminal` (#42) and for #32 · fixed in 14081db

An `Array` field in a C record (`c_cc: Array[Byte, 32]` in `termios`) and an `Array`
local passed with `addr` are `E0990` ("Array[...] in C memory is not supported by the
code generator yet"), and a local `Array[CInt, 2]` can't go to `pipe` (`E0901`).
C structs are full of fixed arrays; `Terminal` uses raw `UInt64` words instead, and
`Cairo`'s dash lengths (#32) want an `Array[Real, 64]`. Lay an `Array` out inline, as C
does, in C records and for `addr`.

- Decided (2026-12-07): an `Array` is laid out inline in C records, and `addr(var a)` on
  an `Array` gives a `Ptr[T]` to its first element, in unsafe code only, as for a
  record. No implicit decay to a pointer. Then `Terminal` and `Cairo` drop their words.
Done as decided, with one limit the decision didn't foresee: an `Array` variable keeps each element in an 8-byte word (a list block), not packed as in C, so `addr(var a)` on a variable is allowed only for 8-byte elements (`Integer`, `Real`, `UInt64`, pointers); other arrays go to C as a field of a C record (`E0901` says so). In C memory an `Array` is laid out as C does (`cLayout`, and `cLeaves` for the System V classes); its elements are read and written in place with a bounds check (`P0001`), a whole one is copied between the packed bytes and an `Array` value, and `addr(var r.arr)` gives a `Ptr[T]` to its first element. New `filled(x)` in System makes an `Array` of copies of `x`, its length from the expected type; for that, an argument of a call with a single candidate now gets its parameter's type as a hint (`Termios(..., cc: filled(0))`). LibC's `Termios` is glibc's struct (`line`, `cc: Array[UInt8, 32]`, `ispeed`, `ospeed`) and Terminal sets `cc[VMin]` and `cc[VTime]`; Cairo's dash lengths are an `Array[Real, 64]` (the two stand-in records are gone); a new LibC `PipeEnds` record replaces Sources' `UInt64` for `pipe`. SPEC §4.13, §10.5. Case `build.c-arrays` (valgrind).

### #60 A list literal argument takes its element type from the parameter

language · reported 2026-12-06, while writing the std units of #35 to #44 · fixed in fe24b64

`f([1, 2])` with `f(xs: List[Byte])` is `E0300` ("expected List[Byte], found
List[Integer]"), and `add(var bs, 61)` with `bs: List[Byte]` finds no overload
(`E0511`); `[Enter, Tab]` compared with a `List[Key]` is typed `List[Enter]`. The same
literal works where a `let`'s type or a comparison gives the expected type. Arguments
are typed before the overload is chosen, so they don't get the parameter's type; a
literal (integer, list of integers, a union's variant) should take it when every
candidate agrees, as it does for `let` (§9). The units work around it with `Byte(...)`,
typed constants and test helpers (`byteList`, `bs`, `ks`).

- Decided (2026-12-07): the arguments that aren't literals are typed first and give
  the generic parameters (`T = Byte` from `bs`); then each literal takes its
  parameter's type. That covers `f([1, 2])` and `add(var bs, 61)`.
- Done: `add(var bs, 61)` and union variants already worked; a list literal's integer and real literal items now take the element type, after the other items and arguments. `Binary` and `Net` dropped their helpers.

### #61 A union over several lines

language · reported 2026-12-06, while writing `Terminal` (#42) · fixed in e3326f6

A union with many variants can't be broken over lines: a leading `|` on the next line
is `E0041` ("unexpected indentation"), so `Terminal.Key` is one line of some 200
characters, which the formatter can't break either. Allow, and format as:
```pascal
export Key = Character | Control | FunctionKey | Unknown
    | Enter | Escape | Backspace | Tab
```
or with each variant on a line of its own after `=`, as the formatter breaks a list.

- Decided (2026-12-07): as everywhere else, a line continues only inside brackets
  (§2): a union may be parenthesized, `export Key = (Character | Control | ...)`, and
  the formatter breaks it before `|`, as before `and`/`or`, filling each line:
  ```pascal
  export Key = (
      Character | Control | FunctionKey
      | Enter | Escape | Backspace | Tab
  )
  ```
  Not taken: leading `|` lines without brackets, the only continuation outside them.
- Done: `(A | B ...)` is a union, told from an enum by the `|` after its first type; the formatter fills lines, breaking before `|`. The long unions in std, lib and the compiler are broken so.

### #64 Two loop variables over a type of one's own

language · reported 2026-12-06, while writing `Collections` (#40) · fixed in c8ef244

`for k, v in m` needs a `Map` (`E0350`), so `SortedMap` can't be iterated so: it takes
`for e in entries(m)`. Let a type whose iterator gives `Entry[K, V]` (or a `Pair`) take
two loop variables too.

- Decided (2026-12-07): `for k, v in x` takes apart the `Entry[K, V]` that `x`'s
  iterator gives, whatever `x`'s type; `Map` already does so. Nothing new to declare.
- Done: two loop variables take apart the Entry items of `entries(x)` when a visible `entries` takes `x` (so `SortedMap`, whose own iterator gives keys as `Map`'s does, works like `Map`), else of `x`'s own items (a `List[Entry[K, V]]`, an iterator).

### #65 `List[T]` is `Hashable` when `T` is

language · reported 2026-12-06, while writing `Numbers` (#41) · fixed in 9cbcaf9

`combine(var h, xs)` on a `List[Integer]` is `E0700`, so `BigInt`'s `hash` feeds its
limbs one by one. Lists (and `Option`, `Pair`) of hashable values should be hashable,
element by element, as their `=` is.

- Decided (2026-12-07): `List`, `Option`, `Pair` and `Entry` of hashable values are
  `Hashable`, as records whose fields are already are (§4.4); a record with its own
  `equals` still needs its own `hash`.
- Done: lists and unions are `Hashable` by their parts (records already were; `Pair` and `Entry` are records); `rtHash` already walked them. `BigInt`'s hash combines its limbs as one list.

### #66 Are a library's raw C declarations exported?

library · reported 2026-12-06, while writing `Zlib`, `Regex` and `Archive` (#45, #47, #53) · fixed in 9a8a217

§10.1 says a library's C declarations are exported, raw, as `LibC`'s are, but `Curl`,
`Cairo`, `Zlib`, `Regex` and `Archive` keep theirs private and export a safe API, while
`lib/gtk3`'s small units (`Glib`, `GObject`, ...) export theirs for `Gtk`. Settle the
rule: a unit per `.so` with its raw declarations exported, used by the safe unit, or
private declarations in the safe unit.

- Decided (2026-12-07): a library unit exports only its safe API and keeps its C
  declarations private; a unit that needs more of the library grows the safe API.
  Exceptions are units that exist to give other units C: `LibC` for std, and
  `lib/gtk3`'s `Glib`, `GObject`, `GdkPixbuf` and `Gdk` for `Gtk`. To do: §10.1 says
  so, and units exporting raw declarations otherwise stop.
- Done: the units already did so (one unit per `.so`, C declarations private except `LibC` and `lib/gtk3`'s helpers); §10.1 now says it.

### #67 `1.0e20` prints as `1e+e.00` under valgrind

bug · reported 2026-12-06 · fixed in cb295fe

`writeln(1.0e20)` prints `1.0e+20`, but under valgrind `1e+e.00`; v0.8 does the same.
`rtRealToStr` tries `%.1g` (`1e+20`), finds the exponent and inserts `.0`; under
valgrind the insertion goes to the wrong place, so a register it relies on across a C
call (`strtol`, `memmove`) is probably not kept, which valgrind's different code for
libc shows. Look at `r8`/`r9`/`r13` around those calls.
- Done: `rtRealToStr` read `r8` after `memmove`, which C may change (valgrind's does); it keeps it now. A scan of the runtime found no other register read after a C call.

### #68 A Gtk program that sets its widgets each turn never waits

bug · library · reported 2026-12-07 by did · fixed in d4522ce

did burns 60-75% CPU while idle (reported under broadway; X11 too): each turn it sets
its status label, toolbar, sidebar and menus, and `Gtk.setText` hands GTK the text even
when it is unchanged. GTK lays the widget out and draws it again, so `source(ui)` is
ready at once and the next `Sources.wait` returns without waiting. A label set to the
same text each turn wakes a program about 60 times a second under broadway and 120 on
X11; an idle window wakes a few times in 3 seconds.

- Setters given what a widget already shows do nothing, so a program may set its
  widgets on each turn: `setText` (compare with what GTK shows: a label's markup, a button's label, a title),
  `setOptions` (rebuilds the list each time), and check `setTooltip`, `setVisible`,
  `setEnabled`, `setActive`, `setSuggested`.
- Test: setting each widget to its value leaves `wait([source(ui), after(200)])` idle.
- Done: `setText`, `setOptions` and `setTooltip` compare with what the widget shows; the others GTK already skips. A test sets each to its value and waits for quiet.

### #62 `assert` with a message that has placeholders

language · reported 2026-12-06, while writing `Zlib` (#45) · fixed in c0732c8

`assert c, "text {x}"` is `E0990` (the code generator takes only a literal message).
The message is built only when the assertion fails; build it then, as for `panic`.

- Decided (2026-12-07): the message is any `String` expression, evaluated only when the
  assertion fails, as `panic`'s.

### #32 One wait for everything a program waits on

library · request · from SPEC §18a, moved here 2026-12-06 · fixed in 1b8f6bb

One wait for everything a program waits on. Today each library that waits has its
own blocking call (`Gtk.poll(ui, wait: true)`, `Curl.wait(net, ms)`), and a program
can be in only one of them: DiD, which shows a window and downloads map tiles,
polls the window without waiting while tiles load and then waits 10 ms in curl, so
it wakes 100 times a second and answers a click up to 10 ms late. Threads (§11.2)
don't help: a worker that downloads makes "wait in curl" "wait on a channel", and
the main thread still can't wait on that and the window together. The plan keeps
the model that `Gtk` and `Curl` already have, where nothing calls into the program:
a library hands over what happened as values when the program asks (`poll`), and
the program finds a reply by the id that the request gave. It adds the one thing
missing, a single place where the program blocks.
```pascal
uses Sources, Gtk, Curl

while running do
    let ready := wait([source(ui), source(net), after(500)])
    if 0 in ready then
        for e in poll(ui) do
            handle(var app, e)
    if 1 in ready then
        for r in poll(net) do
            arrived(var app, r)
    if 2 in ready then
        blink(var app)
```
- A new standard unit `Sources`. A `Source` is a value that says what to wait for:
  file descriptors to read or write, and a time. `wait(sources: List[Source]):
  List[Integer]` blocks until at least one source is ready and gives the positions
  of those that are, in order; it is one `poll` call (libc) under the hood, and
  a signal that interrupts it is retried. `after(milliseconds)` is ready that long
  after it is made. For libraries: `readable(fds)`, `writable(fds)` and `within(s,
  milliseconds)` (ready by then at the latest) build a source. A source is made
  anew for each wait, as what a library waits on changes from one call to the next.
- `wait` is the only routine that blocks to wait for something else to happen
  (the network, the window, a timer, another thread), besides a blocking `IO` read
  and `join` (below). The libraries lose their own waits: `Curl.wait`
  goes, and `Gtk.poll(ui, wait)` becomes `poll(ui)`, which never blocks. A program
  that needs no loop calls `wait` on one source.
- `Curl.source(net)`: the sockets and the timeout that curl asks for, through its
  socket and timer callbacks (`CURLMOPT_SOCKETFUNCTION`, `CURLMOPT_TIMERFUNCTION`),
  which only note them in C memory, as `Gtk`'s callbacks queue events; `poll(net)`
  then runs `curl_multi_socket_action`. (`curl_multi_waitfds` would be simpler but
  needs libcurl 8.8; Ubuntu 24.04 has 8.5.)
- `Gtk.source(ui)`: the descriptors and the timeout of GLib's main context, from
  `g_main_context_prepare` and `g_main_context_query`; `poll(ui)` then does
  `g_main_context_check` and `g_main_context_dispatch`, so GTK's timers and idle
  work still run.
- A `Curl.Response` holds its body as a value, `body: List[Byte]` (`text(r)` stays),
  instead of a C pointer and a size, so no `Pointer` is exported from a safe unit
  and a response can be sent to another thread; `Gtk.decodeImage` takes the bytes.
  `Response` is then an ordinary record, not a resource record. The bytes go
  straight into the list from curl's write callback (`CURLOPT_WRITEFUNCTION`, a
  Pasthon routine, as `Gtk`'s callbacks are), instead of into a C buffer from
  `open_memstream`; `saveTo` writes them with `IO`'s `create` and `writeBytes` and
  gives their error message (`Result[Integer, String]`, not `Boolean`).
- No library in `lib/` holds C memory of its own. Today `Curl` reads a body with
  `open_memstream` and `fclose`, and `Cairo` and `Gtk` take memory from `LibC`'s
  `malloc`, `calloc` and `free`, and `Gtk` calls `setlocale`. What replaces them:
  - `C` gets `handle(r: ref T): Pointer` and `unsafe fromHandle[T](p: Pointer):
    ref T`, to give a box to C as a callback's user data and have it back in the
    callback. The pointer doesn't count as a reference: the program keeps the box
    as long as C may call with it. `Curl`'s write callback finds the transfer's
    body this way (`CURLOPT_WRITEDATA`), and `Gtk`'s signal callbacks their widget
    and the queue: the queue becomes a `List[Event]` in a `ref` record, and each
    callback's hook a `ref` record (queue, widget id) kept in `Widgets`, instead
    of words in memory from `calloc` and `malloc`.
  - Memory that C fills in during one call is a C record (§10.5) in a variable,
    passed as `addr(var r)`: `Gtk`'s rectangle for `popup` (`GdkRectangle`) and
    the two `GtkTextIter`s of `getText`; `Cairo`'s dash lengths in a C record with
    an `Array[Real, 64]` (a longer pattern is cut at 64 lengths, which `setDashes`
    says).
  - Reals are written and read by std without C's locale (`Strings`, `toString`,
    the `{x:0:2}` specifiers; `newlocale` and `uselocale` around `snprintf` and
    `strtod`, or code of its own), so the locale a C library sets can't change
    them. `Gtk` then lets GTK set the user's locale and no longer puts
    `LC_NUMERIC` back to "C" with `setlocale`.
- Threads (§11.2) join the same wait: `source(ch)` is ready when a value waits on a
  `Channel[T]` (an `eventfd` that `send` writes and `receive` empties) and
  `source(task)` when a `Task[T]` has finished, so a worker's results come in
  through the loop like the window's events. `receive` stays non-blocking; `join`
  blocks, for a program without a loop.
- Done: `Sources`, `C.handle`/`fromHandle`, `Curl` and `Gtk` as above, and reals
  written (runtime) and read (`parseReal`) in C's locale whatever a library set. Left:
  `Cairo`'s dashes are 64 lengths in a C record of eight records of eight, until an
  `Array` can be in C memory (#63); `source(ch)` and `source(task)` come with threads
  (§11.2).
- Nothing in the language changes: no keyword, no async kind of routine, no
  callbacks into the program, no hidden scheduler. Each wait and each change is a
  line of the code. Its forerunners: Concurrent ML's and Racket's `sync` over events
  as values (Racket's place channels are events, so its share-nothing workers come
  in through the same wait), Rust's mio (sources registered with a token, `poll`
  giving the ready ones), and Windows' `MsgWaitForMultipleObjects` (handles and
  the window's messages in one wait).
- Not planned: waiting for a process to end (`pidfd`), for a signal (`signalfd`),
  or on another platform than Linux; those come as sources when a program needs
  them. `Sources` has a platform file per target once there is a second one
  (#34).
Steps: `Sources` first (it uses only what a seed release knows, so std can have it at
once), with `after` and `readable`; then `Curl` and `Gtk` get `source`, lose their
own waits and DiD moves over; the channel and task sources come with threads.

### #35 `Encoding`: Base64, hex, percent-encoding and UTF-16

library · request · reported 2026-12-06 · fixed in 1b8f6bb

A std unit, in Pasthon: Base64 (standard and URL-safe, with and without padding),
hex, percent-encoding of URL parts and form data, and UTF-16 to and from `String` (for
C APIs and file formats that use it). Decoding gives a `Result` naming the first bad
position. Uses: data URLs, HTTP headers and authentication, JSON that carries bytes,
configuration, Windows and Java file formats.

### #36 `Hashes`: checksums and non-cryptographic hashes

library · request · reported 2026-12-06 · fixed in 1b8f6bb

A std unit, in Pasthon: CRC-32, Adler-32, FNV-1a and xxHash64 over `List[Byte]` and
`String`, each also as a value that takes data in parts (`update`, `digest`), and
SHA-1 and SHA-256 for checksums of files and content addresses. Not for secrets: keys,
passwords and signatures go through a library made for them (`Crypto`, #48), and the
unit says so. Uses: file integrity, caches keyed by content, ETags, deduplication,
zip and PNG (which use CRC-32).

### #37 `Url`: parsing, building and resolving URLs

library · request · reported 2026-12-06 · fixed in 1b8f6bb

A std unit, in Pasthon, after RFC 3986: `parse(text): Result[Url, String]` into
scheme, user, host, port, path, query and fragment; `toString`; resolving a reference
against a base (`resolve(base, "../a?b")`); the query as ordered key-value pairs, with
percent-encoding through `Encoding`. Hosts stay as written (no IDNA). Uses: every HTTP
client (`Curl` takes strings today), crawlers, links in HTML and XML, tile URL
templates as did's.

### #38 `Binary`: reading and writing binary data

library · request · reported 2026-12-06 · fixed in 1b8f6bb

A std unit, in Pasthon: a `ByteReader` over a `List[Byte]` and a `ByteWriter` that
builds one, for integers of each width in big and little endian, `Real` and `Real32`,
LEB128 and zigzag varints (protobuf), length-prefixed strings and byte runs. A read past
the end gives `Err`, not a panic. Uses: binary file formats (images, fonts, archives,
OSM's PBF), network protocols, protobuf, the data files a program writes itself.

### #39 `Args`: parsing the command line

library · request · reported 2026-12-06 · fixed in 1b8f6bb

A std unit, in Pasthon: options (`-v`, `--verbose`, `--out FILE`, `--out=FILE`,
`-abc`), positional arguments, `--` and subcommands, declared as values; errors that
name the bad argument; `--help` and usage text written from the declarations. Typed
results (`Integer`, `Real`, enum, repeated values) without reflection; with #33, from a
record. Uses: every command line tool; the compiler's own `pst` front end.

Not on C: glibc's `getopt_long` keeps global state (`optind`) and has no subcommands or
help; `argp` writes help but works through callbacks with C structs. Either wrapper is
more unsafe code than parsing the arguments, a few hundred lines of Pasthon.

### #40 More `Collections`: a priority queue, sorted maps and sets, binary search

library · request · reported 2026-12-06 · fixed in 1b8f6bb

Std's `Collections` has only `Deque`. Add `PriorityQueue[T: Ordered]` (a binary heap:
`push`, `pop`, `peek`), `SortedMap[K: Ordered, V]` and `SortedSet[T: Ordered]` (ordered
iteration, `first`, `last`, the entries from or up to a key), and `binarySearch` and
`lowerBound` on a sorted `List`. Uses: scheduling and timers (#32), shortest paths
(routing on did's map data), event queues, ordered indexes, ranges of keys.

### #41 `Numbers`: integers and decimals of any size

library · request · reported 2026-12-06 · fixed in 1b8f6bb

A std unit, in Pasthon: `BigInt` (any size, signed; the arithmetic, comparison,
`toString` and parsing in any base) and `Decimal` (a `BigInt` with a scale: exact
decimal arithmetic with chosen rounding). The compiler's own `Decimal` unit already
does natural numbers of any size for real literals and can move onto it. Uses: money,
exact decimal input and output, cryptography's arithmetic, identifiers wider than 64
bits.

### #42 `Terminal`: styles, size and raw input

library · request · reported 2026-12-06 · fixed in 1b8f6bb

A std unit, on `LibC`: whether a stream is a terminal, its size, styled text (bold,
colors) that falls back to plain text off a terminal or with `NO_COLOR`, and raw input
(keys one at a time, without echo) restored on exit. Uses: command line tools (the
compiler's diagnostics, the test runner's report), progress bars, prompts, simple
full-screen programs.

### #43 `Net`: TCP and UDP sockets, and name lookup

library · request · reported 2026-12-06 · fixed in 1b8f6bb

A std unit, on `LibC`: `lookup(host): Result[List[Address], String]`, TCP `connect`
and `listen`/`accept`, UDP `send` and `receive`, with timeouts; each socket a resource
record (§11.1). A socket is a source for #32's `wait`, so a program serves several
clients from one loop without threads. Uses: servers (a language server over TCP,
small HTTP services), custom protocols, local services, tests that need a port.

### #44 `Csv` and `Toml`: two more formats, written in Pasthon

library · request · reported 2026-12-06 · fixed in 1b8f6bb

Libraries as `Json` and `Xml` are, in `lib/csv` and `lib/toml`. `Csv`: RFC 4180 with
a chosen separator and quote, a pull reader of records and a writer that quotes only
where needed. `Toml`: TOML 1.0 into a tree of values (tables, arrays, dates as `Time`'s
values), errors with line and column, and a writer. Both get #33's binding to records.
Uses: spreadsheets and data exchange (CSV); configuration files (TOML).

Not on C: libcsv calls back for each field and record, and making each field a
`String` is most of the work, so it wouldn't be faster (Pasthon's `Json` reads some 24
MB/s, `Xml` 16 MB/s, and CSV is simpler). The C TOML parsers (tomlc99, tomlc17) aren't
packaged in Ubuntu 24.04, so every user would build one, and toml++ is C++ with no C
interface. Both grammars are small; in Pasthon they are safe, need nothing installed,
port with the compiler (#34) and give errors with line and column.

### #45 `Zlib`: compression, on zlib

library · request · reported 2026-12-06 · fixed in 1b8f6bb

A library on zlib (`libz.so.1`), in `lib/zlib`: deflate and inflate, gzip files and
streams, in one call or in parts for large data, and zlib's CRC-32 and Adler-32 (which
`Hashes` has in Pasthon too). Uses: gzip'ed HTTP bodies and files, PNG, zip, PDF,
compressed caches.

### #47 `Regex`: regular expressions, on PCRE2

library · request · reported 2026-12-06 · fixed in 1b8f6bb

A library on PCRE2 (`libpcre2-8.so.0`), in `lib/pcre2`: `compile(pattern)` with
the error position, `matches`, `find` and `findAll` giving the match and its groups (by
number and name) as byte ranges of the `String`, `replace` with group references, and
UTF-8 mode always on. Uses: validating input, parsing logs and text formats, search and
replace in tools and editors.

### #53 `Archive`: zip and tar, on libarchive

library · request · reported 2026-12-06 · fixed in 1b8f6bb

A library on libarchive (`libarchive.so.13`), in `lib/archive`: reading the entries of
a zip, tar, tar.gz or 7z file (name, size, time, mode, contents) and writing zip and
tar files. Uses: installers and packages (the remote units of §3.5 could fetch
archives), backups, file formats that are zip inside (OpenDocument, EPUB, JAR,
KMZ).

### #58 Annotations: typed, checked metadata on declarations, read at compile time

language · request · reported 2026-12-06; rewritten 2026-12-06 · fixed in 1b8f6bb

Backend frameworks (#56, Quarkus), reflection (#33), validation and tools all want to
say things about a declaration: this routine answers `GET /orders/{id}`, this field is
the JSON key `max_zoom`, this value lies in 1 to 100, this routine is deprecated.
Comments stay comments, and #33's `reflection()` procedure puts the marks away from
what they mark. Annotations put them on the declaration, as data the checker checks,
written as modifiers are: lower case, on the declaration's own line, before `export`.

```pascal
type
    reflect export Order = record
        jsonKey("order_id") export id: Integer
        range(1, 100) export count: Integer := 1

get("/orders/{id}") deprecated("use findOrder") export function order(id: Integer): Result[Order, String]
```

- **Declared as a kind of its own,** with parameters as a routine has, and lowerCamel
  as routines are (§2.5; types stay UpperCamel, so an annotation can't be a record
  type): `export annotation[field, parameter] range(low, high: Integer)`, `export
  annotation[routine, type, field] deprecated(message: String := "")`. The brackets
  say what it may be put on (the kinds below); without them, anything. The parameters are numbers, `Char`, `String`, `Boolean`, enums, or
  lists of these, and an argument is a literal, an enum member, or a constant whose
  value is one of these (not one that calls a routine, which §5.1 builds at its first
  use), so every value is known when the program is compiled. Without
  parameters it is written without parentheses: `reflect`. A wrong name, argument or
  place is a compile error.
- **Where they go:** first among the modifiers, before `export`, `unsafe` and
  `operator`: on the declaration's line, or on lines of their own directly above it
  (same indentation, no blank line between), so lines stay short:
  ```pascal
  get("/orders/{id}")
  deprecated("use findOrder")
  export function order(id: Integer): Result[Order, String]
  ```
  This needs no `@` and no brackets, and the parser needs no names resolved:
  - On the declaration's line, `name(args)` followed by a declaration is nothing else,
    since a statement never goes on after a call.
  - On lines above, it is an annotation wherever no statement can stand: everywhere
    in a unit (a unit has no top-level statements, `E0101`), and in a program inside
    `type` and `const` sections, records, traits and `external` blocks.
  - Inside brackets newlines are free already (§2.2): parameters and enum members
    take one line each, each with its annotations:
    `function find(` / `range(1, 100) limit: Integer,` / `)`.
  - The one place it would be ambiguous is directly above a routine or test at a
    program's top level, where statements and declarations interleave (§3.3) and
    `log("x")` is a call. There annotations stay on the declaration's line. A
    program with many annotated routines (a service's handlers) keeps them in units
    anyway.
  - The formatter keeps annotations on the declaration's line while it fits its line
    width, and puts them one per line above it otherwise, except at a program's top
    level.
  - In a routine's declaration the parameter list breaks first, one parameter per line
    (§15.3 already breaks long lines so), before any annotation's own parentheses; a
    parameter with annotations always gets a line of its own. That keeps a program's
    top-level routines short too, where the annotations stay on the first line:
    ```pascal
    get("/orders/{id}") deprecated("use findOrder") export function order(
        id: Integer,
        range(1, 100) limit: Integer := 20,
    ): Result[List[Order], String]
    ```
- **What can be annotated:** every declaration a tool or a reader may ask about, each
  with its annotations first on its line:

  | Kind | Example |
  |---|---|
  | unit or program | `reflect unit Orders` |
  | type: record, wrapper, union, enum, alias, trait | `reflect export Order = record`, `deprecated Qty = Integer` |
  | union variant | its record, where it is declared: `jsonName("circle") Circle = record` |
  | field | `jsonKey("order_id") export id: Integer` |
  | enum member | `Size = (Small, deprecated("use Large") Medium, Large)` |
  | constant | `deprecated("use MaxItems") MaxQty = 1000` |
  | routine, operator routine | `get("/orders/{id}") export function order(...)` |
  | a trait's required routine | `deprecated function area(this): Real` |
  | parameter | `function find(range(1, 100) limit: Integer)` |
  | external declaration | `deprecated function g_main_loop_run(...)`, in its block |
  | test | `slow test "downloads a tile"`, `skip("needs a network") test "..."`, which `pst test` selects and reports by |

  Not annotated: local variables, `let`s and statements. Nothing reads them, neither
  generators nor reflection, and marks inside a routine's body would start to read as
  code that changes what it does.
- **Names:** annotations have a namespace of their own: where the parser knows an
  annotation stands, only annotations are looked up, so an annotation `range` and a
  function `range` don't clash, and hover says which one a name is. An annotation is
  found by `uses`, unqualified, or with its unit (`Json.key("x")`) when two units
  export one of the same name. A library names its own so they read without the unit:
  `jsonKey`, `xmlAttribute`. An annotation can't have a keyword's name.
- **Data, never code:** nothing runs in the compiler (no macros, §17), and an
  annotation changes no meaning by itself. What reads it: the compiler, for the few
  it knows (`deprecated` gives a warning where the declaration is used); generators,
  through `pst index --json`, `pst ast` and the compiler's units, which give each
  annotation's name, unit and argument values with their types (#33's phase 1, #56's
  routes, injection and configuration resolved at build time, with code they
  generate checked as any); and the running program, through #33's descriptions of a
  reflected declaration (name, unit, arguments as `Value`s).
- **One way to say it:** #33's tags become annotations (`jsonKey`, `xmlAttribute`), its
  `reflect[Order]()` declarations become the `reflect` annotation, and its phase 2 item "marks and tags as syntax" is
  this issue.
- **Tools:** hover shows an annotation's declaration, its doc comment and argument
  values; completion offers the annotations that may go there; rename and references
  include them. An annotation's doc comment says what reads it and what that does
  (`get`: "a route of the service; tools/Serve generates it"), since that lives in a
  generator or library, not in the annotation. `pst query annotated get` lists every
  declaration with an annotation, with its arguments (every route of a service at
  once), and the MCP server has the same.
- **For agents and people coming from other languages,** each likely mistake gets an
  error of its own with a fix, not a parse error: `@get("/x")` (Java, Kotlin, Python)
  and `[Get("/x")]` (C#, Delphi) are rewritten to `get("/x")`; an annotation on a line
  above a routine or test at a program's top level, which parses as a call, is
  reported as such ("annotations here go on the routine's line") with a fix that moves
  it there; an annotation where its kinds don't allow it names the kinds it allows.
- **Considered and not taken:** a prefix (`@get(...)`, as Java ended up with) or
  brackets above the declaration (`[Get(...)]`, Delphi's and C#'s): both are syntax
  that modifiers don't need here. Pascal's trailing directives (Delphi's `function F:
  Integer; deprecated 'use G';`): signatures are already the longest lines, and after
  a field's default (`:= 1`) an annotation reads as part of the expression. Plain lines
  above the declaration, told from calls by what the name means: a reader couldn't
  tell a call from an annotation without looking the name up.
- **Questions:** whether a unit may annotate another unit's declarations (no, as with
  operator routines?); repeating an annotation on one declaration; the name of the
  `on` clause.
- Steps: the `annotation` declaration, the syntax and checking; annotations in `pst
  index`/`pst ast` and the compiler's units, for generators; `deprecated`; then #33's
  descriptions.
- Done as SPEC §5.3 says. Decided: an annotation twice on one declaration is `E0816`;
  the kinds go in brackets after the keyword (`annotation[field, parameter] range(...)`),
  reading as `List[Integer]` does, an annotation of those kinds, and leaving `on` free
  as a name; `annotation` is a keyword; the parser takes only lowerCamel names as annotations, so
  a broken line in a section isn't taken for one; `deprecated` warns (`W0804`) at uses
  from other files only. Left for later: `pst test` selecting and reporting tests by
  their annotations, and #33's descriptions for the running program.
- Renamed to directives on 2026-12-07 (SPEC §5.3): Pascal's word for modifiers on
  declarations (`forward`, hint directives), and `annotation` is a common name (did's
  history and operations use it).

### #31 A value parameter is a variable of the routine (Pascal's rule)

language · request · from SPEC §18a, moved here 2026-12-06; rewritten 2026-12-06 · fixed in 8993099

A routine that changes its argument needs a second name today, since a value parameter
is immutable (`E0340`) and can't be declared again (`E0205`): `var g := graph`, `var
t := t0`, `var sf2 := sf`. The compiler, std, lib and did have some 143 of these
copies. The earlier plan, `var x := x`, was one more exception to two rules. As in
Pascal, a value parameter is instead a variable of the routine: it starts as the
argument, and the routine may assign it and pass it as `var`. The caller never sees
the change, as values are copied (§11).

```pascal
function withVertex(graph: Graph, way: Way): Graph
    replace(var graph, way)
    return graph
```

- `x: T` (§6.2): by value, a variable of the routine. `var x: T` is unchanged: by
  reference, the caller's variable. `E0340` no longer covers value parameters.
- **Contracts:** `requires` is checked on entry, so it sees the arguments. `ensures`
  means the values passed, so a routine whose `ensures` names a parameter may not
  change that parameter (a new error, `E0342`); there is no `old`.
- **Lambdas** capture a parameter as any variable: a copy of the value it has when the
  lambda is made, which the lambda can't change (`E0341`).
- **Cost:** none new. Changing a parameter that the caller still holds copies it on
  the first change, as `var g := graph` does today; a parameter the caller passed its
  last use of is changed in place.
- **Tools:** nothing changes: a parameter is already colored and found as a parameter,
  not as a constant.
- **What it gives up:** a reader can no longer take a parameter to hold what was passed
  all through the routine. Locals and loop variables already change, routines are
  short, and `ensures` keeps the one place where the passed value matters.
- **Steps:** the compiler accepts it (one step: nothing that compiles today changes
  meaning). Once a seed release knows it, std, the compiler and lib drop the copies
  that only exist to change a parameter, helped by a warning with a fix in `pst
  check`: a `var y := x` of a value parameter `x` that isn't read afterwards (`W0803`:
  "change `x` itself"). A copy whose source is still read after it (a cursor `var i :=
  start` with `start` used later) is not flagged. did moves over the same way.

Step 1 done (2026-12-06): the checker lets a routine assign a value parameter and pass
it as `var` (a lambda's parameters stay immutable), with `E0342` for one that `ensures`
names; the code generator gives a changed parameter of a managed type its own
reference on entry, released on exit, so the first change copies what the caller still
holds. SPEC §6.2; cases `build.value-params` (under valgrind) and `check.value-params`.
Step 2 done (2026-12-06), with v0.8 as the seed: `W0803` with its fix (case
`check.param-copy`), applied to std, the compiler and lib: 24 copies went. The other
copies keep the value passed (their source is read after them) or are made in a block.
did has 78 to apply.

### #30 The language server doesn't color comments that span lines

lsp · reported 2026-12-06 · fixed in 401d62b

A `{ ... }` comment on one line is colored as a comment; one that goes over several
lines isn't colored anymore, so it reads as code. It used to work.

Fixed: the semantic tokens left out every comment that spans lines, since a token of
LSP's is one line unless the client says otherwise; that showed once `{ }` comments
replaced lines of `#`. Each line of such a comment is now a token of its own. Case
`lsp.semantic`.

### #28 Two `var` arguments that are fields of one record copy them at every change

code generator · reported 2026-12-06, did · fixed in 2a9e0c7

A procedure that takes two `var` parameters, called with two fields of the same
record (`put2(var q.a, var q.b, key)`), copies the field it changes, the whole of it,
each time it changes it: changing a map that way is linear in its size, so filling it
is quadratic. With one such argument (`put1(var p.a, key)`) it is in place.
`~/dev/did/tests/repro/two-var-fields.pst` (a program of its own, `pst build` it
anywhere) inserts keys into a `Map[String, Integer]`:

    10000 inserts: one var field 5 ms, two var fields of one record 850 ms
    20000 inserts: one var field 7 ms, two var fields of one record 3572 ms
    40000 inserts: one var field 16 ms, two var fields of one record 26139 ms

gdb shows the time in `rt_unique` called from `rt_list_resize`: the map's lists are
shared while the call runs, presumably because the arguments are copied in and out
when two of them come from one record. Nothing says so, and the code is correct, only
slow. In did, `CoreGraph.rebase` (merging downloaded data) passed
`var base.parentWays, var base.parentRels` and took 0.5–4 s per tile of map data,
growing with the data loaded; with the two maps taken out into locals first it takes
15–60 ms. If copying is what aliasing needs, a warning at the call would help; better,
no copy where the two fields are distinct.

Fixed: a `var` argument is moved, not copied, when the other `var` places of the call name its root variable only once each: `put2(var q.a, var q.b, key)` changes the maps in place. 40,000 inserts: 26 s before, 21 ms after. Case `build.var-fields`.

### #27 A checked build doesn't notice a release of a freed block

runtime · reported 2026-12-06 · fixed in 2a9e0c7

Issue #26 released a block that had been freed, and the checked build went on: glibc
noticed only later, by chance, or not at all (the small test program exited with 0
or 245). A checked build could catch it where it happens: mark a block when it is
freed (a refcount of -1, say) and keep it from being reused for a while, and panic
when a retain or release meets the mark, with the place of the call (P0013-like).
That costs memory and time only in checked builds.

Fixed: a checked build marks a freed block (`Freed` in its refcount) and keeps it in a quarantine of up to 64 MB before freeing it for real; `rt_retain` and `rt_release` panic with `P0014` and the place of the call when they meet the mark. Case `build.freed-block`.

### #21 There is no XML library

library · reported 2026-12-05 · fixed in 2a9e0c7

Asked for: a library `lib/xml` next to `lib/json` (SPEC §14.1), to read and write XML.
Possibly a wrapper around a C library instead of a parser written in Pasthon, as `Json`
is. To decide:

- Which C library, if any: expat (`libexpat.so.1`, small, reports events through
  callbacks, which Pasthon can give it when they capture nothing, §10.3) or libxml2
  (`libxml2.so.2`, builds a tree, much larger). Either becomes a `DT_NEEDED` entry of
  every program that uses the unit, so that program needs the library installed.
- What the unit gives: a tree like `JValue` (elements with attributes and children,
  text), events for large documents, or both.
- How much of XML: namespaces, entities, encodings other than UTF-8, DTDs.

Decided (2026-12-06): a parser written in Pasthon, as `Json`, in layers: a pull reader, a tree with a writer on it, and later a JAXB-like binding to records on reflection (#33).

Fixed: `lib/xml` (SPEC §14.1): XML 1.0 with namespaces; `reader`/`next` give events, `parse` a `Document`, `toText` and the stream `XmlWriter` write. Only the predefined entities and character references are read, so a DTD's entities can't blow up; errors give line and column. Reads some 16 MB/s unchecked, writes back what it read. The binding waits for #33.

### #17 `System`'s `min(Integer, Integer)` isn't exported

language · reported 2026-11-22 · fixed in 2a9e0c7

`Math.min` works, but needs `uses Math`.

Fixed: `min` and `max` are exported from `System`, generic over `Ordered`, and gone from `Math`.

### #15 `case` on an `Option` takes 5–6 lines

language · reported 2026-11-22 · fixed in 2a9e0c7

That is for "if there is a value, do X"
(`case f() of Some(s): ... None: pass`); Emit.pst is full of it. A short form such as
`if Some(s) := f() then` would cut many lines.

Fixed, as planned: `if f() is Some(s) then` (§9.1), with the names of `and` chains, and an `if` expression without `else`, which gives an `Option` (§9.3); `wrapper` records, whose field a `case` arm or `is` names directly (§4.4); and warning `W0802` from `pst check`, with a fix, for a `case` that only acts on one variant. Errors `E0809`, `E0810`, `E0811`. Cases `build.is`, `build.wrapper`, `check.is-errors`, `check.case-pass`. After v0.7, which knew them, `Some`, `Ok` and `Err` became wrappers and std, the compiler and `lib/` moved over: 804 `.value`/`.error` reads dropped by a type-directed rewrite, 277 `case`s turned into `if ... is` by W0802's fix.

### #14 A record declared outside a `type` section gets a confusing error

diagnostics · reported 2026-11-22 · fixed in 2a9e0c7

It gives `expected an expression, found 'record'`, followed by unrelated errors (an ambiguous `add`). It could say that type
declarations go in a `type` section.

Fixed: `Name = record` (or `= (`, `= |`) at the start of a statement is `E0040`: "'Name = ...' declares a type, which goes in a 'type' section: 'type' on a line of its own, then the declaration indented under it", and nothing more. Case `check.type-outside`.

### #13 Building an old commit for comparison is clumsy

tooling · reported 2026-11-22 · fixed in 2a9e0c7

A worktree or export needs `units` and `lib` links. A script that builds commit X into directory Y would help.

Fixed: `scripts/build-commit.sh COMMIT DIR` builds that commit's compiler, by itself, into `DIR/pst` with the commit's `units` and `lib` beside it (SPEC §15).

### #11 Tests fail when the compiler runs outside `build/`

tooling · reported 2026-11-22 · fixed in 2a9e0c7

`check.length-of-string` has the units path in its expected text, and `unit-tests` fails with E0106 (std not
recognised) from an exported tree. The runner could normalize the path.

Fixed: the runner writes the compiler's units directory as `units/`, so `check.length-of-string` holds no path of one machine. `unit-tests`, `check.repo` and `tool.no-units` pass from an exported copy of the tree with its own `build/pst` and from a compiler outside `build/` whose `units` is a link; the E0106 was a units directory that wasn't the tree's own `std`.

### #10 A compiler copied out of `build/` panics

tooling · reported 2026-11-22 · fixed in 2a9e0c7

Building the compiler with it gives `panic P0005: get on None` from `Typecheck.pst:3256` (std units not found). It should be a diagnostic.

Fixed: a compiler without its standard units says so: `the standard units aren't next to this compiler: no '…/System.pst'; keep 'pst' beside its 'units' directory, or link one there`. Case `tool.no-units`.

### #9 Code that was never reviewed

code generator · reported 2026-11-22 · fixed in 2a9e0c7

Weak refs and `get` returning a nullable `Option[ref T]`,
`callValue` with more than 6 arguments, the thunk's release of C records, the ELF RW
segment's filesz/memsz, AsmDump.

Reviewed (2026-12-06). Fixed what the review found: a C record nested in a C record is passed and returned as C does (the classes of its leaves, `cLeaves`), `=` on such records, a function value going to C anywhere but as an external routine's parameter (now `E0901`), and `AsmDump` covering the SSE, shift and 64-bit move encodings (case `asm.sse`, checked against objdump). Cases `build.c-nested-record`, `check.c-function-value`. And `AsmDump`, which puts a bound name in place of every argument written as it, refuses a label or data name that is a condition code, a number or `true`, so `new_label e X` can't turn `jcc e L` into nonsense.

### #8 The inline retain's "3 bytes" comment relies on `mem()` emitting no displacement for `[rax + 0]`

code generator · reported 2026-11-22 · fixed in 2a9e0c7

True today, fragile.

Fixed: the inline retain jumps over its increment with `jccOver` and `landHere`, which measure the jump; `landHere` asserts that it fits in a short jump.

### #7 `isTransparent` uses `userOp` where `recordDesc` uses `heldOp`

code generator · reported 2026-11-22 · won't do: as designed

Conservative, not wrong; one of the two in both places would be simpler.

Won't do: `isTransparent` decides the layout, which must be the same in every unit that uses the record, so it asks `userOp` (the record's own operators, visible everywhere); `recordDesc` is per build. A comment above `isTransparent` now says why.

### #6 Whether a record that only holds a cycle is transparent depends on query order

code generator · reported 2026-11-22 · fixed in 2a9e0c7

In `transparent`. Both layouts work and each build is deterministic. Fixing it means
forcing false only from the record reached again upwards.

Fixed: `transparent` keeps the records it is deciding on a stack; when it reaches one again, only the records from that one upward are forced not to be transparent, so the answer no longer depends on which record was asked first.

### #5 `rt_hash` accepting 0 may be dead code

runtime · reported 2026-11-22 · fixed in 2a9e0c7

Unions and records holding them aren't `Hashable` (E0700). Not checked whether a user `hash` can reach it. It returns
`FnvOffset` unmixed, which is negative: if unions ever become `Hashable`, it needs the
mix, or `rehash` drops such an entry (it takes a negative hash for a removed one).

Fixed: not dead, only documented: `rt_mix` makes every hash non-negative, 0 included, so a hashable union would need nothing more. A comment at `rt_hash`'s 0 case says so.

### #4 The leak report scans `.sites` linearly per leaked block

runtime · reported 2026-11-22 · fixed in 2a9e0c7

In `rtLeak`. Slow only for very large reports.

Fixed: a new routine `rt_site` finds a block's site by binary search over `.sites`, which is sorted by address; `rt_freed` (#27) uses it too.

### #3 The leak report leaks its own scratch table

runtime · reported 2026-11-22 · fixed in 2a9e0c7

In `rtLeak`, 16 bytes per leaked block, which valgrind shows as definitely lost. Only on the way to exit 70.

Fixed: the report frees its table of pairs and its table of groups before it exits; valgrind shows nothing lost there.

### #2 Small blocks are 8 mod 16 aligned

runtime · reported 2026-11-22 · fixed in 2a9e0c7

The small-block allocator (`rtMemory`) starts blocks at chunk + 8 in steps of 8, where malloc gave 16. Matters only if a block's
payload goes to C code that needs 16-byte alignment (SSE, `long double`); no program
found that does. Unchecked builds only.

Fixed: `rtMemory` and `rtFree` round sizes up to 16 and a chunk's first block starts at +16, so every small block is 16-byte aligned, as malloc's are.

### #1 A record's own `equals` is ignored inside a union or `Some`

bug · reported 2026-11-22 · fixed in 8673788

With an `equals(Key, Key)` that compares lengths, `Some(Key("abc")) = Some(Key("xyz"))` is false. Older
than the optimizations; the compiler before them does the same.

Fixed: in 8673788, which compares a union's and an `Option`'s contents with the record's own `equals`; this batch adds case `build.equals-inside`.

### #29 `Json.parse` reads 4–5 MB/s

library · reported 2026-12-06, did · fixed in fe7624d

`lib/json`'s `parse` takes about 600 ms for a 2.7 MB answer of the OSM API
(`/api/0.6/map.json` for one tile of central Amsterdam: 9,650 elements), which did
reads on the thread that handles input: dragging the map stops for that long when a
tile arrives. The reader holds the text as a `List[Char]` and builds each string and
number from one-character strings joined at the end (`text`, `number`), so every
character of a string costs an allocation. Asked for: a parser that takes runs of
plain characters as one slice of the text (bytes, not decoded characters), which
should be some ten times faster. To try it: any large JSON file, `Json.parse` of its
text.

Fixed: the reader takes the text's bytes in place (through `toCString`, no copy), and a
string's run of plain characters and a number are each one `slice`. On did's 6 MB
`data/imagery.json`, unchecked: 1,100 ms before, 250 ms after (24 MB/s), the same
`JValue`s and error messages. The rest is building the tree: the values, strings and
lists, which any parser that gives `JValue`s has to make. A C library doesn't help: on
the same file `json_loadb` (jansson) takes 240 ms, `json_tokener_parse` (json-c) 235 ms
and `cJSON_ParseWithLength` 165 ms, before turning their tree into `JValue`s, and
jansson and cJSON keep numbers as `double`, not as their text. Parsing off the thread
that handles input comes with threads (§11.2, #32).

### #16 An unused `let` is an error (E0206), also in unfinished code

language · reported 2026-11-22; more from did, 2026-12-05 · fixed in 6451244

It gets in the way in probes and half-finished code; a warning under `run` might do. Porting the iD editor to Pasthon
(did, 2026-12-05, some 30,000 lines) it was one of the two most common causes of a
failed build, nearly always in code that was right but not finished: a routine
written top-down, a value kept for the next step, a line commented out while
searching for a bug (which then makes its inputs unused, one after another). Each
costs a round of the compiler and an edit that is undone a minute later. The same
holds for an ignored result and an unused `uses`. Asked for: an error only in
`build` without a flag, or only in what `pst check --strict` or the tests run; a
warning otherwise.

Decided (2026-12-06): an unused variable is warning W0206 under `pst run`, `pst test`
and in the language server, and stays error E0206 under `pst check` and `pst build`,
so unfinished code runs and is tested while a finished program has no unused names.
`pst test`'s summary line counts the warnings, so they aren't lost in its output. An
ignored result (E0502) stays an error everywhere: a dropped `Result` is a bug more
often than unfinished code, and its fix (`_ :=`) isn't undone a minute later.

Fixed: as decided; case `check.unused-warning`.

### #18 A second parameter of the same type must be passed by name

language · reported 2026-11-22; more from did, 2026-12-05 · fixed in 6451244

As in `lt(1, b: x)`. By design; listed because it is the rule most often broken when writing code. In did
(2026-12-05) it was the other most common cause of a failed build (E0530), and it
shapes the code in ways that don't help the reader:
- It reads badly where the order is the meaning: `vec2(x, y: y)`, `min(a, b: b)`,
  `geoExtent(min, max: max)`, `substring(s, start, end: end)`. The name then repeats
  the variable.
- Grouping the parameters (`a, b: T`) switches the rule off, so signatures get grouped
  to make calls bearable, not because the parameters belong together. Whether a call
  needs names thus depends on how the declaration happens to be written, which the
  caller can't see.
- A positional argument can't follow a named one, so one such parameter early in a
  list forces names on all that follow.
- In translated code (iD's `f(a, b, c)` everywhere) every such call has to be changed,
  and the port drifts from its source.

Asked for: no names needed where the arguments are in declaration order and the call
has as many as there are parameters without a default; or the rule only for
parameters marked so; or at least the fix offered by E0530 applied by a `pst fix`.

Decided (2026-12-06): an argument that is a variable named as its parameter counts as
named: `vec2(x, y)` for parameters `x, y: Real` needs no `y: y`, while `vec2(y, x)`
is still E0530. Literals and other expressions in such a place still need the name.

Fixed: as decided; case `check.arg-names`.

### #19 `f(x, g(var x))` passes the old `x`

language · reported 2026-12-05, did · fixed in 6451244

As the SPEC says (value arguments are read first), and what a reader of the call should expect; still a trap where `x` is a
record that other languages would pass as a reference. In did it gave two bugs that
compiled cleanly: `put(ui, parent, label(var ui, …))` handed `put` the `ui` from
before the label was made. A diagnostic could catch it: a variable passed by value in
a call that also passes it as `var` in a nested call.

Decided (2026-12-06): an error: a variable passed by value in a call that also passes
it as `var` in a nested call, with a fix that moves the nested call into a `let`
before the call, so the order of the two shows in the code.

Fixed: as decided, as `E0525`, without the fix: moving a call out of a `while`'s
condition or an `else if` would change what the code does, so the message says what to
do instead. Case `check.stale-var-read`.

### #26 A list's buffer is freed twice: "corrupted double-linked list" at exit

bug · reported 2026-12-06, did · fixed in c3c42e4

A program of safe code (no `unsafe`, no C library) aborts in a checked build when it
exits: glibc reports `corrupted double-linked list` from `free`, called by `rt_free`
from `rt_release`. The unchecked build of the same program exits with 0, which may
mean its allocator hides the same double free.

To see it: copy `~/dev/did/tests/repro/double-free-after-undo.pst` into
`~/dev/did/src/` (it uses did's units), `pst build src/ProbeMain.pst -o probe`, run
`./probe`. It makes did's context with a small graph, runs the circularize operation
on three ways that form a ring (the operation adds a temporary way, circularizes it and
deletes it again), and undoes it. Without the undo it exits cleanly, but asking the
history for its changes instead (`changes(history)`, which also builds a
`coreDifference`) aborts the same way, in did's test of that operation. Small changes to
the data hide it (one more way in the graph, or glibc's `MALLOC_CHECK_=3`), so it
depends on where blocks land.

What gdb shows (heap addresses with ASLR off, as under gdb):
- The chunk that glibc finds damaged is a freed block whose links hold what looks like
  a hash table's entry: a hash value, a pointer and the address of code in
  `System.rehash[String, Change]`.
- Watching it: the block at 0x535b00 is the buffer of a list. During `undo`,
  `CoreDifference.coreDifference` → `checkEntityID` → `System.entryOf[String, Change]` →
  `System.add[String]` → `rt_list_resize` grows it from 336 to 576 bytes, and `realloc`
  moves it. At exit `rt_release` frees 0x535b00 again.
- So some value still held the old buffer after it was handed to the map in
  `checkEntityID`: most likely a release that went one too far earlier, which freed the
  buffer while it was in use, after which `malloc` gave it to the new map. Before the
  undo, the same address was freed and reused by `CoreGraph.arrayDifference`,
  `CoreGraph.children`, `CoreGraph.updateParents`/`updateOwn`/`updateCalculated` (via
  `replace`) and `ActionCircularize`: one of those releases is the likely culprit, not
  found yet.

Fixed: calling a function value in a record's field, `o.run(x)`, released the function
value after the call without having retained it, so every call dropped a reference
that wasn't there. In the repro, `o.run(context)` freed the closure of the operation's
`run` while `o` still held it; its memory went to a list that `checkEntityID` grew with
`realloc`, and at exit releasing `o` released the moved list. The type checker didn't
record the callee's type for this form (`(o.run)(x)` and `let f := o.run` were
right), so the code generator took the field for an unmanaged value and left out the
retain. Case `build.field-call`. Found with valgrind and a gdb script that listed, at
each growth of the block, the live blocks that held it: two holders for a refcount
of 1.

### #22 `Cairo` and `Curl` hand out C handles that can be freed twice

library · reported 2026-12-05 · fixed in 3e79d38

`Surface`, `Image` (`lib/cairo/Cairo.pst`), `Net` and `Response` (`lib/curl/Curl.pst`)
are ordinary records holding C pointers, freed by hand with `destroy(s)` or
`release(r)`. A record is a value, so a copy of one followed by two frees is a double
free, and a forgotten free is a leak that the leak report doesn't see. As resource
records (SPEC §11.1) they would be freed once, when the last reference goes.

`Cairo`'s `destroy(s: Surface)` and `destroy(i: Image)` are also ordinary routines with
the name of the destroy hook, `procedure destroy(var r: R)`, one `var` away from being
it. If they stay ordinary routines they need another name.

Fixed: `Surface`, `Image`, `Net` and `Response` are resource records, held behind `ref`
and freed by their destroy hooks; `destroy(s)` and `release(r)` are gone. `Gtk` keeps the
surface that `present` showed last, since GTK draws it later.

### #23 `Curl` never frees its multi handle and can't cancel a download

library · reported 2026-12-05 · fixed in 3e79d38

Nothing calls `curl_multi_cleanup` for the handle that `newNet` makes, and a transfer
that `get` started can only run to its end or its timeout (120 s).

Fixed: `Net`'s destroy hook ends the downloads still running and calls
`curl_multi_cleanup`; `cancel(net, id)` ends one download.

### #24 `Curl` loses what went wrong

library · reported 2026-12-05 · fixed in 3e79d38

A download that fails gives a `Response` with `status` 0 and nothing else: curl's result
code (`CurlMsg.code`) is dropped. The results of `curl_easy_setopt`,
`curl_multi_add_handle` and `curl_multi_init` (which can be null) are ignored too.

Fixed: a `Response` has curl's `code` and its message in `error`. A download that can't
start (a failed `curl_easy_setopt` or `curl_multi_add_handle`, no memory) gives such a
response from the next `poll`; `newNet` panics if `curl_multi_init` gives null.

### #25 The libraries have no tests

library · reported 2026-12-05 · fixed in 3e79d38

`Curl`, `Cairo` and `Gtk` have no `test` blocks, and no case in `tests/cases` uses them. `Cairo` can be tested by drawing and reading the pixels back; `Gtk`
has `newUi(offscreen: true)` and `simulate...` routines made for it; `Curl` can fetch a
`file://` URL. CI needs the three C libraries installed for that.

Fixed: `Cairo` (5 tests, reading pixels back with the new `pixel`), `Curl` (4, over
`file://` URLs) and `Gtk` (2, which check nothing where there is no display) have
`test` blocks; case `unit-tests` runs `pst test -r lib`, and CI installs the C libraries
and runs the tests under `xvfb-run`.

### #12 `pst test` on a unit that doesn't compile ends with "0 passed, 0 failed"

tooling · reported 2026-12-05, did · fixed in 3a6ed08

It prints that after the errors (exit code 1). A script that reads the last line takes it for a run without
failures: did's test script lost 39 tests that way without a word (2026-12-05). The
summary line could say that nothing ran, or be left out.

Fixed: the summary line then ends with `, N files don't compile: their tests didn't
run`.

### #20 A `const` that isn't a plain literal is built again at every use

code generator · reported 2026-12-05, did · fixed in 66f36b6

A constant whose value is a function call, a map literal or a list literal was evaluated
where it was used, not once: 57 µs per use for a generated set of some hundred keys. It
is now built at its first use and kept (SPEC §5.1).
