# A user interface on every platform, with widgetlink (#57)

How a Pasthon program gets a user interface on Linux, Windows, the web, macOS, Android and iOS. Written 2026-12-26. Each fact says where it comes
from: **(M)** measured or tried here, **(R)** read, with the source at the end if it isn't our own code, **(m)** from memory, to be checked when its
part starts. Sizes of work that isn't done are estimates.

## 1. The way

**Widgetlink is the user interface of Pasthon.** Widgetlink (`~/dev/widgetlink`) is the user's own project: an application describes its windows,
widgets and data in a protocol, and a *display server* shows them and sends back what the user does. Three things are to be made:

1. **The protocol**, completed with what a real program needs (§3).
2. **A toolkit for Pasthon**, the unit `Widgetlink`: a program gives its window as a value made from its state, and the toolkit finds what changed and
   sends that (§4).
3. **Display servers**: for GTK (there is a beginning), for Windows, and a page for the browser, then for macOS and phones (§5).

**The display server is a program of its own**, as widgetlink means it: part of the system, as a browser is. A program on the same computer reaches it over a local connection, so it works
without a network too.

**It can become a library as well, when a program needs that**: then the program holds its display itself, in one executable. On a computer that is only easier: nothing to install or start first, and no
local port to protect. On a phone it is needed for a program that runs there, as the system stops an app that isn't on the screen (m), so a program and its display can't be two apps. It costs little to keep
possible: commands are values already in widgetlink's Pasthon code, and only the program around `Session.pst` knows of the connection (R). Widgetlink's motivation wants the two apart, so whether and when is for the user to say.

Why this way:

- **A new platform needs a display, not a compiler.** A display can be in any language: JavaScript in a page, Kotlin on Android. The web was tried
  so, and works, without WebAssembly (M, §6).
- **The display server uses the platform's own widgets**, and these have what is hardest: input methods, right-to-left text, spelling, the keyboard
  of a phone, screen readers. Toolkits that draw everything come back to them. Compose has an experimental text field on iOS that is a `UIView` underneath (R1), FireMonkey has
  a native `TEdit` as an option (R2), and Flutter on the web lays an HTML `<input>` over its canvas (R3).
- **Each widget is designed once**, in the protocol, for all languages and displays.
- **It fits the language.** Records are values that can be compared, a message is a union, and jobs bring in what is slow.

What it costs:

- The protocol comes first. The first program waits for text fields, tables, layout and the removal of widgets.
- A display server for each platform, for ever. Lazarus pays this for its LCL, whose Cocoa part "depends on volunteers" (R4). Few kinds of widgets keep it low.
- A program looks different on each platform. Widgetlink wants that: how it looks is the choice of the user, not of the application. A game takes SDL (#50, #54).
- A program that itself runs on a phone, a Mac or in a page still needs the compiler (§7).

**Decided with the user, 2026-12-26:** one protocol, widgetlink's; a browser may be a display; and this report is about widgetlink.

## 2. What widgetlink has

Read at its commit 3b5caef (R).

| Part | State |
|---|---|
| Protocol | 177 lines of protobuf: windows, boxes, tables, ten kinds of widgets by name, data sources, clicks |
| Java | a toolkit (516 lines), and a display server (589 lines) that draws its widgets itself |
| Pasthon | a display server on GTK's widgets (401 lines, with tests), the protobuf runtime and `protoc`'s plugin; no toolkit |
| Works | windows, boxes, labels and buttons, at fixed places in pixels |
| Issues | 92, of which 84 aren't closed |

Its Pasthon code asks for v0.18; with today's compiler it stops at one name that changed since (`parseInteger`) (M).

## 3. What the protocol needs first

The yardstick is a small program: a list with a detail page, a search field and a call over the network. For that the protocol lacks (R, with widgetlink's issues):

| Needed | Now | Proposed |
|---|---|---|
| Text fields (005, 040) | a text, but no event when the user types | the text in a data source, and an event with the new text |
| Tables (011, 039) and selection (021) | a table without content, no event | columns, rows with their ids, and an event with the id of the row |
| Removing and changing (088, 048) | only adding, one widget at a time | a whole tree in one command; remove a widget; change some rows |
| Layout (015, 089) | fixed places in pixels | boxes that go down or across and share the space left, and panels at an edge, as its survey leans to; no solver of constraints |
| Lengths (065) | pixels | half the height of the font, as its proposal says |
| A button (050) | a click at a place | an *action*: it was activated, by mouse, key, touch or screen reader |
| Typing on a slow line (043) | nothing | an event has a number, and a command says which event it has seen; the display keeps newer text |
| Screen readers (032) | nothing | a name for a widget without text |

Later: long tables that ask for the rows they show (020), a canvas (022), menus (009, 038), who may connect (068), and versions of the protocol (086).

**The rule for all of it:** nothing of one platform in the protocol, no handle and no event that only one has. The LCL kept the interface of Win32's widgets,
so every other platform has to imitate Win32 (m).

## 4. The toolkit for Pasthon

A program has a state, a function `window` that gives the window for it, and a procedure `update` that takes messages. After each message the
toolkit calls `window`, compares, and sends what changed. Java's toolkit is another kind: there the application sends each command itself.

**A sketch.** `Widgetlink` doesn't exist yet. This passes `pst check` against a stub of it, and a test of its `window` and `update` passes (M). `Curl` stands where
`Http` (#309) comes; `load` is left out here.

```pascal
program Reader

uses Curl from "../lib/curl", IO, Strings, Widgetlink, Workers

type
    Article = record
        title: String
        body: String

    { What can happen. }
    Load = record
    Loaded = record
        articles: Result[List[Article], String]
    Typed = record
        text: String
    Selected = record
        title: String
    Back = record
    Message = Load | Loaded | Typed | Selected | Back

    { All that the program knows. }
    State = record
        search: String := ""
        articles: List[Article] := []
        open: Option[Article] := None
        status: String := ""

{ What the window shows: made from the state, each time that it changed. }
function window(self: State): Window[Message]
    if self.open is Some(a) then
        return Window[Message](title: a.title, content: Box[Message](content: [
            Button[Message](text: "Back", activated: Back),
            Label(text: a.body),
        ]))
    let found := for a in self.articles do if a.title.find(self.search) is Some(_) then a
    return Window[Message](title: "Reader", content: Box[Message](content: [
        TextField[Message](label: "Search", text: self.search, changed: text => Typed(text: text)),
        Table[Message](
            columns: ["Title"],
            rows: for a in found do Row(id: a.title, values: [a.title]),
            selected: id => Selected(title: id),
        ),
        Label(text: self.status),
    ]))

{ What a message does to the state. The network call is a job: its answer is a message too. }
procedure update(var self: State, message: Message, work: Jobs[Message])
    case message of
        Load:
            self.status := "Loading"
            work.add(() => Loaded(articles: load()))
        Loaded(l):
            self.status := if l.articles is Err(e) then e else ""
            self.articles := l.articles.getOr([])
        Typed(t): self.search := t.text
        Selected(s):
            for a in self.articles do
                if a.title = s.title then self.open := Some(a)
        Back: self.open := None

if run(State(), window: window, update: update, first: Load) is Err(e) then
    writelnError(e)
    halt(1)
```

- **A lambda can't change what is around it**, so a button has a message, and `update` changes the state in one place.
- **A network call is a job** (#355), and its answer is a message. The toolkit owns the loop, so a program needs no `wait` (#357).
- **A test needs no display:** it calls `update` and looks at the window.
- **On the wire** a label's text and a table's rows are data sources. The toolkit makes those; a program doesn't see them.
- **A row has an id**, as in the protocol, so a row that moves stays the same row.

**It answers widgetlink's hardest open question:** how a window outlives a lost connection or moves to another server (027, 087, 090, 091). There the trouble is that
closures can't be stored. Here a server that has the state makes the window from it again, closures and all. So only the state has to be kept, and it is one record, which `JsonCodec` can write.

To design with the user: whether `Button[Message](...)` can do without its type; where the focus goes when the page changes; several windows at once.

## 5. The display servers

| Display | How | Size, compared with what exists |
|---|---|---|
| GTK | widgetlink's own in Pasthon goes on | its 401 lines, a few times |
| Windows | Win32's widgets, by `user32.dll` and `comctl32.dll` | a quarter to a half of `Gtk.pst` (5,355 lines) |
| Browser | a page that makes HTML elements, over WebSocket, as a page can't open a plain TCP connection (m) | the page small; the server on `Net`, with SHA-1 and Base64 from std (R) |
| macOS | AppKit, in Pasthon after arm64 (§7) | like that for Windows |
| Android, iOS | first a display in Kotlin or Swift, for programs that run elsewhere | small, but in a second language |

- A program is told at its start where its display is: on this computer, or elsewhere.
- **Who may connect** has to be settled before the browser: any page can send requests to `localhost`.
- Whether Apple takes a display that shows programs from elsewhere is to be looked up (m).
- **A program with a window on Windows** gets a black console window too, and widgets with their old look, as `Pe` writes only console programs and no manifest (#496) (M: the first; m: the look).

## 6. What was tried

Both trials are on the branch `views-trial`, with the names of before this report was about widgetlink.

- **GTK, in the program itself** (M): 26 lines of widget types and 119 lines of display ran nearly the program of §4 under Xvfb. Typing left one row, selecting it opened the article, and *Back* led
  back with the search still there. While the search changed, only the list was made again.
- **A page in Firefox** (M): the same `State`, `view` and `update`, to the letter, with 171 lines of Pasthon and a page of 21 lines. The changes went as JSON, not in widgetlink's protocol. A script in the
  page typed, selected and went back; the page showed the right things, and the text field kept its focus. The visit took 21 changes in 533 bytes. The program is 142 KB.
- **A fault to design for:** each letter came back as the field's text. On a slow line an old text would overwrite a newer one (§3, 043).
- **Not tried:** Windows, input methods, right-to-left text, screen readers, long tables, more than one user, layout.

## 7. Programs that themselves run on other platforms

A display elsewhere doesn't help a program that has to work on a phone or in a page without a connection. That needs the compiler, and one thing stands before all of it: the
runtime is written in x86-64 instructions.

| Part of the compiler, 55,473 lines (M, at 4295a801) | Lines | Tied to |
|---|---|---|
| `Lower`, `Ir`, `Passes` | 9,737 | almost nothing: where C's arguments go, and `Compare` carries a condition number of `X86` |
| `Machine`, `X86` | 2,152 | x86-64 altogether |
| `Registers` | 627 | which registers there are; the method isn't |
| the runtime, in `Emit` | 4,369 | x86-64 altogether: 74 routines |
| `Elf`, `Pe`, `Link` | 1,186 | the format, and x86-64's relocations |

So the runtime should become `unsafe` Pasthon, compiled through the IR (#498). Then a processor costs only its instructions.

| Target | The compiler needs | What matters |
|---|---|---|
| Linux arm64 (#500) | an arm64 `Machine`; `Elf` for it | CI has it, free for public repositories (R5) |
| macOS (#500) | arm64, Mach-O, a signature | arm64 only: macOS 27 is the last with full Rosetta (R6). Objective-C can be called: its declarations pass `pst check --target macos` (M), not run on a Mac |
| In the page itself (#499) | WebAssembly, without `Registers` | no garbage collector needed, as we count references. The page's thread may not block (R8); a job is a Web Worker with memory of its own, which waits by JSPI: Chrome 137, Firefox 153, Safari 27 (R9) |
| Android | a `.so` (#199); arm64 | parts aligned to 16 KB, for updates from February 2027 (R10); JNI is a table of function pointers, which a program can't call yet (#497) |
| iOS | as macOS | an app is an executable whose `main` calls `UIApplicationMain`, not a library as docs/platforms.md says (m) |

**Packages:** Linux and Windows need only the executable. macOS needs a signature and, to hand out, a paid account (m); `rcodesign` can sign on Linux (R21). Android needs Google's tools and a little Java (m), and API 36 for new apps (R22).
iOS needs Xcode 26 and a Mac (R23). Where a program states its name, icon and version is a question of language design (#496).

## 8. The ways not taken

| Way | Why not |
|---|---|
| A toolkit of our own that draws everything | input methods, selection in right-to-left text and screen readers would be ours for each platform. After years, Compose on the desktop has no screen reader on Linux (R17), and Flutter on the web leaves access off until a hidden button is pressed (R3). In the European Union access is the law for shops and other services since June 2025 (R18) |
| A web view in each program | the screen would be HTML and JavaScript, not Pasthon; Apple refuses apps that are only a web page (R15). A page as a *display* is another thing: nobody writes HTML for it |
| A toolkit that exists | none covers all from C. Slint has Rust, C++, JavaScript and Python (R19), and advises against ordinary web apps (R13). GTK has Android as an experiment (R16). wxWidgets (#59) has no phones and no web (m) |
| WebAssembly for the web first | a display in the page gives the web without it (§6) |

## 9. The order of work

Steps 1 to 4 are widgetlink's, and are asked for in its own tracker. Pasthon does what they need from the compiler, and steps 5 to 7.

| | Step | Useful by itself |
|---|---|---|
| 1 | The protocol: §3 (widgetlink's 097) | yes, for Java too |
| 2 | The toolkit, and the display server on GTK; the yardstick on Linux (widgetlink's 098) | yes: programs with a window |
| 3 | The display on Windows (widgetlink's 099, and #496) | yes: the first way to a window there |
| 4 | The page in the browser (widgetlink's 100) | yes: a screen on every device with a browser |
| 5 | Function pointers from C (#497), then the runtime in Pasthon (#498) | yes: COM and plugins; less code |
| 6 | arm64 with macOS (#500), or WebAssembly (#499): what a program needs first | yes |
| 7 | Android and iOS | |

**With step 4 the yardstick is met: Linux, Windows and the web**, before any work on a second processor. 5 doesn't wait for 1 to 4.

**What could prove this wrong:** layout, as each platform measures its widgets differently; and speed, as the whole window is made again at each key. So the yardstick also gets a table of 10,000
rows, and is timed.

## Sources

"(s)": only a search engine's summary of the page was read. All on 2026-12-26.

R1 blog.jetbrains.com/kotlin/2026/05, Compose 1.11 (s). R2 docwiki.embarcadero.com, `TEdit.ControlType` and "Native Windows Controls", 10.3 (s). R3
docs.flutter.dev, "Web accessibility"; the `<input>`: flutter.dev/blog (s). R4 wiki.lazarus.freepascal.org, "Widgetset Roadmap", old (s). R5
docs.github.com, "GitHub-hosted runners" (s). R6 developer.apple.com/news/?id=w5ngl9k2 (s). R8 developer.mozilla.org, `Atomics.wait`. R9
caniuse.com/wf-wasm-jspi. R10 developer.android.com/guide/practices/page-sizes. R13 docs.slint.dev, "Web platform". R15 developer.apple.com/forums, on
guideline 4.2 (s). R16 blog.gtk.org, "GTK hackfest, 2026 edition"; 4.18 and Android (s). R17 kotlinlang.org, "Compose desktop accessibility". R18
Directive (EU) 2019/882, from law firms (s); it has exceptions, as for very small companies. R19 github.com/slint-ui/slint. R21
docs.rs/crate/apple-codesign (s). R22 support.google.com/googleplay/android-developer/answer/11926878 (s). R23
developer.apple.com/news/upcoming-requirements (s).
