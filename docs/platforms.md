# Platforms and the standard units

Which std units every platform Pasthon may target can have, which only some can, and
the rule that decides (#71). Linux x86-64 with glibc and Windows x86-64 are built
(#34); this is the map for the next targets, so that std doesn't grow more Linux into its API.

Facts marked *(check)* are from memory and not yet tried on the platform; check them
when that target is started.

## The rule

- **A unit keeps one API on every target that has it.** What differs per platform
  goes in the unit's platform files (`X.T.pst`, SPEC §3.5).
- **A target that can't do all of a unit doesn't have it.** `uses Net` on bare metal
  is `E0117` when the program is compiled, never a failure when it runs.
- **So units are cut along what platforms can do**, so that what every platform has
  isn't lost with what some lack. Date arithmetic must not be missing on a target
  because it has no clock.
- **Raw C stays in per-target units.** `LibC` and the runtime's own C calls differ per
  target; the units above them don't (#66).

## The platforms

| | Linux | macOS | Windows | iOS | Android | WASI | Embedded (newlib) |
|---|---|---|---|---|---|---|---|
| C library | glibc, musl | libSystem | UCRT + Win32 | libSystem | bionic | wasi-libc | newlib + board stubs |
| Executable | ELF | Mach-O | PE | Mach-O in an app | ELF `.so` in an app | wasm module | ELF linked whole |
| Calling convention | System V | System V (x86-64), AAPCS64 (arm64) | Win64 | AAPCS64 | AAPCS64 | wasm | AAPCS / RISC-V |
| Command line, environment | yes | yes | yes (UTF-16) | no | no | yes | no |
| Console output | yes | yes | yes | the log | the log (`logcat`) | yes | if the board has a UART |
| Files | yes | yes | yes | the app's container | the app's directories | pre-opened directories | rarely (FatFs and the like) |
| Processes (`run`) | yes | yes | yes (`CreateProcess`) | no | not for apps | no | no |
| Sockets | yes | yes | Winsock | yes | yes (with permission) | preview 2 only | only with a stack (lwIP) |
| Terminal | yes | yes | console API, or VT sequences | no | no | no | no |
| Waiting on many things (`Sources`) | `poll` | `poll` | `WaitForMultipleObjects` | `poll` *(check)* | `poll` | `poll_oneoff` | no |
| Wall clock | yes | yes | yes | yes | yes | yes | only with an RTC |
| Time zone data | `/usr/share/zoneinfo` | `/usr/share/zoneinfo` | Windows zone names (IANA through ICU on Windows 10+) | the system's *(check)* | a packed tzdata file, not TZif files | none | none |
| Random bytes from the system | `getrandom` | `getentropy`, `arc4random` | `BCryptGenRandom` | `arc4random` | `getrandom` (API 28+) | `random_get` | a hardware RNG, if any |
| Threads, signals | yes | yes | threads; no signals | yes | yes | no | an RTOS, if any |

## The runtime's C calls

The generated code calls these C functions (`ccall` in `Emit`). Every platform with a C
library has `malloc`, `free`, `realloc`, `memcpy`, `memmove`, `memset`, `memcmp`,
`strlen`, `strcmp`, `snprintf`, `strtod`, `strtof`, `strtol`, `atoi`, `qsort` and
`exit`. The rest need a choice per target:

| Call | Used for | Missing on |
|---|---|---|
| `dprintf`, `write` | panic messages and the leak report, to fd 2 | Windows (`_write`); newlib without a board `_write`; iOS and Android show them only in the log |
| `newlocale`, `uselocale` | printing reals with `.` whatever the locale | Windows (`_create_locale`, `_configthreadlocale`); newlib has only the C locale, so they can be skipped there |
| `strverscmp` | natural order of strings | everything but glibc and musl: write it in Pasthon |
| `sigaction`, `sigaltstack` | catching stack overflow (`P0013`) | Windows (a vectored exception handler); WASI and bare metal (a stack limit checked on entry instead) |
| `pthread_...`, `_exit` | threads (`WorkerRuntime`), only in programs that can start them | Windows (`_beginthreadex`, `SRWLOCK`, condition variables); bare metal; WASI without its threads |
| `pthread_mutex_...`, `sem_...`, `eventfd`, `sched_getaffinity` | `Workers`, through `WorkerSystem` | Windows (`SRWLOCK`, semaphores, events, `GetProcessAffinityMask`, in `WorkerSystem.windows.pst`); the BSDs and macOS (a pipe for `eventfd`) |
| `__errno_location` (in `LibC`) | `errno` | macOS and iOS (`__error`), Android and newlib (`__errno`) |

## The units

| Unit | Needs | Everywhere? | What to do |
|---|---|---|---|
| `System`, `Lists`, `Maps`, `Sets`, `Options`, `Iterators`, `Deques`, `PriorityQueues`, `SortedMaps`, `Strings`, `Numbers`, `Binary`, `Encoding`, `Hashes`, `Streams`, `Url` | memory | yes | nothing |
| `Math` | libm | yes (newlib has libm) | nothing |
| `Args` | nothing: it parses a list | yes | nothing; only `Env::args()` is per platform |
| `Random` | entropy for `generator()` | the generator, yes; the seed per platform | platform files for the seed; on bare metal from the board's RNG, else no `generator()` without a seed (see below) |
| `Paths` | nothing, but the system's rules for paths | Windows paths differ | one `Path` type of either style, POSIX's or Windows' (drive letters, `\` and UNC paths), on every target; the host's style from `PathSystem`, `PathSystem.windows.pst` on Windows (done, #77 and #203: `Files`, `Env`, `Processes` and the libraries take and give `Path`) |
| `Time` | a clock (`now`), zone data (`zone`, `systemZone`) | the arithmetic, yes; the clock and zones, not on bare metal or WASI | split: `Time` keeps values, arithmetic, parsing, `utc` and fixed offsets; a new `Clock` has `now`, `zone`, `systemZone` (done, #75; `Time` makes zones from TZif data with `tzif` and from POSIX rules with `posixZone`, for a platform's `Clock` file; since #452 `Clock` is one file, and `ClockSystem` has what differs) |
| `IO` | a console; files | the console on all but bare metal without a UART; files not on bare metal | split: `IO` keeps the console (`write`, `writeln`, `readln`; to the log on iOS and Android); a new `Files` has `open`, `create`, `readAll`, `writeAll` and the rest (done, #74) |
| `OS` | arguments, environment, directories, processes | no part is everywhere | split by what platforms have: `Env` (`args`, `env`, `programPath`), the directory routines into `Files`, `Processes` (`run`): desktop targets only (done, #74; `exit` went, as `halt` does it, and `runFor` is `run`'s `timeout`) |
| `Net` | sockets | not bare metal (without lwIP) or WASI preview 1 | keep; Winsock in `Net.windows.pst` |
| `Sources` | waiting on descriptors and time | not on bare metal | keep; `WaitForMultipleObjects` on Windows; the `Source` of a socket and of a window differ there |
| `Terminal` | a terminal | Linux, macOS, the BSDs, Windows | keep, desktop only; `TerminalSystem.windows.pst` on the console API |
| `C`, `LibC` | the C library | per target | `LibC` gets a platform file per C library (layouts of `termios`, `stat`, `addrinfo` differ); on Windows the Win32 calls go in a `Win32` unit, one per DLL (§10.1) |

What this gives, by target:

| Target | Units |
|---|---|
| Linux, macOS, the BSDs, Windows | all |
| iOS, Android | all but `Processes` and `Terminal` |
| WASI | all but `Processes`, `Terminal`, `Clock`'s zones *(the zones could come bundled)*, and `Net` before preview 2 |
| Embedded (newlib) | the memory-only units, `Math`, `Random` (with a board RNG), `Time`, `IO` (with a UART); not `Files`, `Env`, `Processes`, `Net`, `Sources`, `Terminal`, `Clock` |

## Open questions for when the targets start

- **A program on iOS or Android is a library**, started by the platform: `main` is
  called from Objective-C or Java (#57). Whether its top-level statements still run
  first, and how it gets its events, belongs to #57.
- **`generator()` without entropy:** on a board without an RNG, should `Random` drop
  `generator()` (by a platform file that leaves it out, so a call is a compile error)
  or take the seed from the board's stubs? The rule above says leave it out.
- **Static linking (#70)** is required for newlib (one `libc.a`) and the usual way for
  iOS (an app's own code), and so must not assume glibc.
