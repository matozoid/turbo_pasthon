# One program with a user interface on every platform (#57)

How one Pasthon program could run on Linux, Windows, macOS, Android, iOS and the web, as Kotlin Multiplatform does with
Compose. Written 2026-12-26. Each fact says where it comes from: **(M)** measured or tried here, **(R)** read, with the
source at the end, **(m)** from memory, to be checked when its part starts. Sizes of work that isn't done are estimates.

## 1. The recommendation

**Use the widgets that each platform has, behind one Pasthon library that describes the screen as a value.** The program gives
a function from its state to a `View`. The library compares that with what is on the screen, and changes the real widgets:
GTK on Linux, Win32 on Windows, HTML elements in the browser, AppKit, UIKit and Android's views after that. What is special,
as a map or a chart, is a canvas in between.

Why this way:

1. **Text is the hard part, and the platform has it.** Input methods, right-to-left text, spelling, the keyboard on a phone
   and screen readers come with a real text field. In a toolkit that draws itself, each is work for each platform.
2. **Those who draw everything come back to the real text field.** Compose 1.11 (May 2026) has an experimental text field on
   iOS that is a `UIView` underneath (R1). Delphi's FireMonkey draws its controls, and has a native `TEdit` as an option, for
   completion and spelling (R2). Flutter on the web lays an HTML `<input>` over its canvas (R3).
3. **It fits the language as it is.** Records are values, so two views can be compared, and a message is a union. A trial
   of 145 lines works on GTK today, without a change to the compiler (M, §4).
4. **The first step needs no new target.** Linux and Windows are there.

What it costs:

- A driver for each platform, for ever. It is the price that Lazarus pays with its LCL, whose Cocoa part "depends on volunteers"
  on its own roadmap (R4). We keep it low with few kinds of views, about fifteen, and with drivers that know nothing of the program.
- A program looks different on each platform. Who wants the same pixels everywhere, as a game does, takes SDL (#50, #54).
- Everything beyond Windows needs the compiler first, and there one thing stands in the way of all targets: the runtime
  is written in x86-64 instructions (§2).

## 2. The targets

#57 is out of date in three places: the compiler builds for Windows too (#34), several things at once go with jobs and workers (#355), and
Slint has no C interface for others (§3).

**How much of the compiler is tied to x86-64** (M, `wc -l` and `grep` on `compiler/` at 4295a801, 55,473 lines in all):

| Part | Lines | Tied to |
|---|---|---|
| `Lower`, `Ir`, `Passes` | 9,737 | almost nothing: where C's arguments go, and `Compare` carries a condition number of `X86` |
| `Machine`, `X86` | 2,152 | x86-64 altogether |
| `Registers` | 627 | which registers there are; the method isn't |
| the runtime, in `Emit` from `emitRuntime` on | 4,369 | x86-64 altogether: 74 routines, 2,892 lines of them give an instruction |
| `Elf`, `Pe`, `Link` | 1,186 | the format, and x86-64's relocations in `Link` |
| std's 13 files for Windows | 4,941 | Windows |

So a second processor is a new `Machine` and `X86`, **and the whole runtime once more**, which is twice as large. It should
become Pasthon instead: `unsafe` routines on pointers, compiled through the IR as all other code. Then a target costs only
its instructions.

| Target | The compiler needs | The runtime and std need | Trying it |
|---|---|---|---|
| Windows | no console window, a manifest (§5) | done | Wine and CI, both there |
| Web | WebAssembly: a writer without `Registers`, as WebAssembly has variables of its own; blocks put back into loops and ifs | no C library at all: memory, numbers as text and `Math` | Firefox and Node, both on this machine |
| Linux arm64 | an arm64 `Machine`; `Elf` for it | little | CI has arm64 Linux, free for public repositories (R5) |
| macOS | arm64, Mach-O, a signature | files of its own, near those of Linux | a CI machine (R5); by hand only with a Mac |
| Android | a `.so` (#199); x86-64 is enough for the emulator, arm64 for phones | bionic instead of glibc | the emulator, on Linux |
| iOS | as macOS | as macOS, without `Processes` and `Terminal` | a Mac |

Details that matter:

- **macOS: arm64 only.** macOS 27 is the last with full Rosetta (R6), and Compose has dropped its x86-64 targets for macOS and iOS (R1).
- **The web and memory.** Pasthon counts references itself, so WebAssembly's garbage collector isn't needed. The page is
  reached through a small file of JavaScript, the only way there is (R7).
- **The web and waiting.** The page's own thread may not block (R8), so the library owns the loop, not the program (§4). A job or
  a worker does block. Each can be a Web Worker with a copy of the program and memory of its own. Messages are copied, which is
  allowed as threads share nothing. Such a wait needs JSPI, which Chrome has since 137, Firefox since 153 and Safari
  since 27 (R9). Shared memory, and the special headers it asks of the server (m), aren't needed.
- **Android:** the page size may be 16 KB, so the parts of the `.so` must be aligned to that: from February 2027 Google Play takes no
  update without it (R10). Thread-local data is reached in another way in a library than in a program (m).
- **iOS is a program, not a library.** docs/platforms.md says that both phones start a library. An iOS app is an
  executable whose `main` calls `UIApplicationMain`, which never returns (m).

**Calling the platform.** #57 asks whether units over C are enough.

- **Objective-C: yes** (M: declarations of `objc_msgSend` under several names with several types, and of `class_addMethod` with a
  Pasthon procedure, pass `pst check --target macos`; not run on a Mac).
- **JNI and COM: no.** Both give a table of function pointers, and a program can't call a pointer that C gave it: reading
  such a field is `E0907` (M). Android needs this for everything. On Windows it is for WebView2, Direct2D and WinUI, not
  for the classic widgets. (The *call* of such a field gets past the checker, and then the compiler panics: a bug, M.)

## 3. The ways, compared

The yardstick is a small program: a list with a detail view, a search field, and a call over the network, on two platforms beside Linux.

| | Native widgets, one library | A toolkit of our own, drawn | A web view | A toolkit that exists |
|---|---|---|---|---|
| **For the yardstick** | drivers for GTK, Win32 and HTML: a list, a text field, a button and labels each | windows, drawing, fonts, layout, a text editor, scrolling, then the widgets | a window with a web view per platform, and a bridge to it | a C layer over Qt or wxWidgets, or GTK 4 everywhere |
| **The compiler first** | nothing for Windows; WebAssembly for the web | nothing for the desktop with SDL | calling COM for WebView2 | nothing on the desktop |
| **Size** | the shared part a few times the trial; a driver between a quarter and a half of `Gtk.pst` (5,355 lines) | larger than anything in `lib/`; more like the compiler | small, like `lib/curl` for each platform | like `Gtk.pst`, plus C++ glue for Qt or wx |
| **For ever after** | a driver per platform; systems change slowly here | input methods, access and fonts for six platforms, and each new look | the web views' differences; the UI in a second language | their releases, their C++, their gaps |
| **Text input, input methods** | the platform's | ours: SDL gives the events (R11), the field is ours | the browser's | theirs |
| **Right to left** | the platform's; we only mirror rows | ours: ICU orders the text, but cursor and selection are ours | the browser's | Qt and GTK good (m) |
| **Screen readers** | the platform's | ours, through AccessKit, which has a C interface for desktop and phones, and none found for the web (R12) | the browser's | Slint: none in the browser (R13) |
| **Looks** | native, different on each | the same everywhere | as made | the same, or nearly |
| **Phones and web** | all | SDL's GPU interface gets WebGPU in the 3.6 beta of this month (R14) | all, but Apple refuses apps that are only a web page (R15) | Qt and Slint: phones; GTK: Android as an experiment (R16), no iOS (m) |

**Why not drawn.** It is the way of Compose and Flutter, which have companies behind them. After years, Compose on the desktop still has
no screen reader on Linux, and on Windows only through a bridge that is off by default (R17). Flutter on the web leaves access
off until the user presses a hidden button (R3). A drawn list is easy; a drawn text field in Arabic with a Japanese input
method and a screen reader is what takes the years. In the European Union access is the law for shops and other
services since June 2025 (R18), so a toolkit without it shuts programs out.

**Why not a web view.** It has text and access for free. But the screen would be HTML and JavaScript, not Pasthon, and each program
carries or needs a browser. As a *view* in a native program (`WebView`, to show a page) it is fine later.

**Why not one that exists.** None covers all six from C. Slint has Rust, C++, JavaScript and Python (R19); what is C in it is internal. It
advises against ordinary web apps, and in the browser its C++ side has no input methods (R13). Skia's C interface says that it isn't to
be relied on (R20, an old page); Mono keeps one of its own. GTK 4 has access on Windows and macOS since 4.18, through AccessKit, but its
makers worry that nobody works on that part (R16). wxWidgets (#59) and the LCL are our way, made by others: native widgets
behind one interface. wxWidgets would save us drivers for the desktop, and give nothing for phones and the web (m), so we
would write those beside a C++ library.

**What Pascal's heirs teach.** The VCL is Win32 with classes around it. The LCL kept its interface, so every other platform has to
imitate Win32: messages, handles, owner drawing (m). Therefore our interface may show **nothing** of a platform, no handle and no
event of a widget. FireMonkey drew everything, and got native controls that lie on top of the drawn ones and don't mix with them (R2).
Therefore: real widgets from the start, and the canvas as the exception.

## 4. The model

Not widgets that the program changes, as `Gtk` has now, but **a screen that follows from the state**, as in Compose, SwiftUI and
Flutter, in its simplest form: a state, a function `view`, and a procedure `update` that takes messages.

- A lambda can't change what is around it, so a button gives a message, and `update` changes the state in one place.
- A network call is a job (#355), and its answer is a message as well. So a program has one place where things come in, and needs no
  `wait`: that is an answer to #357 for a window with something else.
- The library owns the loop, a must on phones and the web, where the platform calls the program. A test needs no screen.

**A sketch.** `Views` doesn't exist. This passes `pst check` against a stub of it, and its test passes (M). `Curl` stands where `Http` (#309)
comes; `load` is left out here.

```pascal
program Reader

uses Curl from "../lib/curl", IO, Strings, Views, Workers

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
    Chosen = record
        index: Integer
    Back = record
    Message = Load | Loaded | Typed | Chosen | Back

    { All that the program knows. }
    State = record
        search: String := ""
        articles: List[Article] := []
        open: Option[Article] := None
        status: String := ""

function found(self: State): List[Article]
    return for a in self.articles do if a.title.find(self.search) is Some(_) then a

{ What is on the screen: made from the state, each time that it changed. }
function view(self: State): View[Message]
    if self.open is Some(a) then
        return Column[Message](children: [
            Button[Message](text: "Back", pressed: Back),
            Text(text: a.title),
            Text(text: a.body),
        ])
    return Column[Message](children: [
        TextField[Message](label: "Search", text: self.search, changed: text => Typed(text: text)),
        ListView[Message](rows: for a in self.found() do a.title, chosen: i => Chosen(index: i)),
        Text(text: self.status),
    ])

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
        Chosen(c): self.open := Some(self.found()[c.index])
        Back: self.open := None

if run("Reader", state: State(), view: view, update: update, first: Load) is Err(e) then
    writelnError(e)
    halt(1)
```

**The trial** (M). A driver of 119 lines on `Gtk`, with 26 lines of view types, ran nearly this program under Xvfb, its data from a job
instead of the network. Text put into the search field left one row, choosing that opened the article, and `Back` led back with the search
still there. While the search changed, only the list was made again, not the field. The cursor in the field, input methods, access and
speed with long lists weren't tried, nor any driver but GTK's.

It showed what is still to be designed: `Column[Message](...)` needs its type written each time; rows need a key, so that a
moved row stays the same row; a text field that the user is typing in must win over the state; long lists should make only the
rows in sight; and where the focus goes when a page changes.

**The canvas** gets a list of drawing commands, which are values too. Each driver plays them: Cairo, Direct2D or GDI+, HTML's canvas,
Core Graphics, Android's `Canvas`. What is drawn there has no access of its own, so the view has to ask for a text that describes it.

## 5. Packaging and tools

| Platform | A package | Who can make it |
|---|---|---|
| Linux | the executable, as now | `pst` |
| Windows | the `.exe`; MSIX later | `pst`, after two additions: `Pe` always writes a *console* program (M), so a window comes with a black one; and without a manifest the widgets have their old look and are blurred on sharp screens (m) |
| Web | `.wasm`, `.js` and an `.html` page | `pst` |
| macOS | `.app`, a directory; to hand out: signed and notarized | `pst` can write the simple signature that arm64 asks for (m), as `Hashes` has SHA-256; the real one takes a paid account (m), and `rcodesign` can do it on Linux (R21) |
| Android | APK, AAB | Google's tools: `aapt2`, `zipalign`, `apksigner` (m). A little Java starts the program. New apps must target API 36 (R22) |
| iOS | `.ipa` | Xcode: Apple takes only what is built with Xcode 26 and its SDK (R23). Whether it takes an executable that `pst` wrote itself isn't known |

- `pst release --target T` stays the way to build. What the system asks beside the code (name, icon, version, permissions) needs a
  place. There is no project file, and directives before `program` do such things now (`linkStatic`), so they are the first thought. It
  is a question of language design, for the user.
- `pst check --target` knows `linux`, `windows` and `macos` (M), and gets the others. `pst lsp` should show errors for more than one.
- Tests: `update` and `view` run on Linux for all. A driver has a test of its own that types, clicks and reads back, on its platform in CI.

## 6. The order of work

| | Step | Size, compared with what exists | Useful by itself |
|---|---|---|---|
| 1 | `Views` with drivers for GTK and Win32, and a Windows program without a console | shared part and GTK like `Prompts` (1,266 lines) and up; Win32 a quarter to a half of `Gtk.pst` | yes: the first way to a window on Windows |
| 2 | Calling function pointers from C | small: a rule, and one more kind of C call in `Lower` | yes: COM, plugins |
| 3 | The runtime in Pasthon | like the 4,369 lines that it replaces, but shorter | yes: less code, the IR's checker on it, the same for both systems |
| 4 | WebAssembly, and a driver for HTML | the writer like `Machine` and `X86`; std's part smaller than that for Windows | yes: a program on every device with a browser, without a store |
| 5 | arm64: Linux, then macOS with a driver for AppKit | `Machine` and `X86` again; Mach-O like `Pe`; a driver like Win32's | yes: Linux on arm64 |
| 6 | Android, then iOS | #199, bionic, Java glue, a driver each | |

Steps 1 and 2 don't wait for anything; 4 and 5 wait for 3. **With Windows and the web the yardstick is met.** The web comes before arm64
because everything for it can be tried on the machine we have, and it reaches phones at once. If a Mac program is wanted
sooner, 5 goes before 4; nothing in 3 changes.

**The first step:** `Views` with `Text`, `Button`, `TextField`, `ListView`, `Column` and `Row`, for GTK and Win32, and the yardstick program with its tests. If
the Win32 driver turns out ugly or endless, we know so after the smallest piece, and no compiler work was lost.

**What could prove this wrong:** layout, as each platform measures its widgets differently; and speed, as the whole view is made at each
key. So the yardstick should have a list of 10,000 rows, and be timed.

**Speed** has to stay in step 3: `rt_release` is 15% of the compiler's own time (#346). A routine that gets slower stays in instructions for x86-64.

## Sources

"(s)": only a search engine's summary of the page was read. All on 2026-12-26.

R1 blog.jetbrains.com/kotlin/2026/05, Compose 1.11 (s). R2 docwiki.embarcadero.com, `TEdit.ControlType` and "Native Windows Controls", 10.3 (s).
R3 docs.flutter.dev, "Web accessibility"; the `<input>`: flutter.dev/blog (s). R4 wiki.lazarus.freepascal.org, "Widgetset Roadmap", old (s).
R5 docs.github.com, "GitHub-hosted runners" (s). R6 developer.apple.com/news/?id=w5ngl9k2 (s). R7 hacks.mozilla.org, February 2026 (s).
R8 developer.mozilla.org, `Atomics.wait`. R9 caniuse.com/wf-wasm-jspi. R10 developer.android.com/guide/practices/page-sizes.
R11 wiki.libsdl.org, `SDL_StartTextInput` (s). R12 github.com/AccessKit/accesskit-c (s). R13 docs.slint.dev, "Web platform".
R14 phoronix.com/news/SDL-3.6-Beta (s); whether it works in a browser wasn't found. R15 developer.apple.com/forums, on guideline 4.2 (s).
R16 blog.gtk.org, "GTK hackfest, 2026 edition"; 4.18 and Android (s). R17 kotlinlang.org, "Compose desktop accessibility".
R18 Directive (EU) 2019/882, from law firms (s); it has exceptions, as for very small companies. R19 github.com/slint-ui/slint.
R20 skia.googlesource.com, `c-api-example/c.md`, branch m75 (s). R21 docs.rs/crate/apple-codesign (s).
R22 support.google.com/googleplay/android-developer/answer/11926878 (s). R23 developer.apple.com/news/upcoming-requirements (s).
