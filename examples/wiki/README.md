# Wiki

A small wiki: its pages are Markdown files in a directory, served over HTTP by a server of its own
on `Net`, with a JSON API, and exported as static HTML. It is a sample of how a Pasthon program of
some size is written (#388 in `docs/issues.md`): about 2,400 lines in 18 files, with their tests,
and two that tools write.

A page is a file, `Home.md` for the page `Home` and `Guide/Install.md` for `Guide/Install`. Pages
link to each other by name, in double brackets:

```markdown
See [[Guide/Install|how to install it]] and [[Roadmap]].
```

A link to a page that doesn't exist yet is marked, and goes to the form that writes it. Each save
keeps the text as the page's next revision, in `.history/Guide/Install/1.md`, `2.md` and so on.

## Running it

From this directory, with `pst` for `build/pst` of the repository:

```
pst release Wiki.pst -o wiki

./wiki serve pages              # http://127.0.0.1:8080/, until Ctrl-C
./wiki serve pages --port 0     # a free port, which it says
./wiki export pages out         # out/index.html, out/Home.html, out/Guide/Install.html, ...
./wiki check pages              # the links to pages that don't exist; status 1 if there are any
```

- `serve` listens on 127.0.0.1 only: anyone who reaches it can edit every page. It prints a line
  for each request with its status and how long it took, unless `--quiet`. Ctrl-C or `kill`
  stops it, and it ends with status 0.
- A browser gets HTML: `/wiki/NAME` shows a page, `/edit/NAME` edits it, `/history/NAME` lists
  its revisions (`?revision=N` shows one), `/search?q=...` searches. Someone who saves a page that
  was saved meanwhile gets their text back with a note, and status 409.
- The API takes and gives JSON:

  | | |
  |---|---|
  | `GET /api/pages` | `{"pages": ["Guide/Install", "Home"]}` |
  | `GET /api/pages/NAME` | `{"name", "revision", "text", "links", "missing"}` |
  | `PUT /api/pages/NAME` | takes `{"text": "...", "base": 3}`; gives `{"name", "revision"}`, 201 for a new page, 409 if `base` isn't the last revision |
  | `GET /api/search?q=WORDS` | `{"query", "hits": [{"name", "score"}]}`: the pages with every word, the most often first |

- A request that the server doesn't take is answered with 400, 404, 405 (with `Allow`), 413 (a
  body over 1 MB), 501 (a body in chunks) or 505, and a failure on the disk with 500.
- `export` writes a file for each page with relative links, so that the directory works wherever
  it is put; a link to a missing page is a marked text there.

## Testing it

```
pst test .
```

runs the `test` blocks of the units. `ServerTests.pst` asks the router with requests made from
their text, and reads the HTML back with `Gumbo`; it starts the server as a worker on a free port
and talks to it with `Curl` (the API) and with a connection of `Net` (keep-alive, refusals).
`ExportTests.pst` compares an export of `pages/` with `golden/export/`; with
`REGENERATE_EXPECTATIONS=1` it writes them again. The case `examples.wiki` in `tests/cases` also
checks that the generated units are up to date, builds the program, and serves the pages to
`curl`.

It needs libmd4c, and for the tests libgumbo and libcurl, so it is for Linux.

## Where to look for what

| What | Where |
|---|---|
| directives of one's own, on routines and on parameters: `route("GET", "/wiki/\{name}")`, `query("q")`, `form("text")` | `Routes.pst` (declared), `Handlers.pst` (used) |
| a generator that reads them with `pst index` (through `PasthonSource`) and writes a unit | `tools/RouteTable.pst`, which writes `HandlersRoutes.pst` |
| `tools/Reflect.pst`, and `JsonCodec`'s `encode` and `decode[T]` of records | `Api.pst`, `ApiReflect.pst`, `Handlers.pst` (`apiPut`) |
| an HTTP/1.1 server on `Net`: requests read from bytes, limits, keep-alive, refusals | `Requests.pst` (`takeRequest`), `Server.pst` (`answer`, `loop`) |
| `wait` on a listener, each connection and a timer, in one worker | `Server.pst` (`loop`) |
| a worker that sends what it does, a union of events, and is stopped by `Signals` | `Server.pst` (`serve`, `Event`), `Wiki.pst` (`serveUntilStopped`) |
| jobs that each read or write a page, and `frozen let` for what they all read | `Sites.pst` (`openSite`), `Export.pst` (`exportSite`) |
| `Md4c`'s blocks and inlines written as HTML, with links found in the text | `Render.pst` |
| `Url`: a request's target, its query, a form's fields, which links are allowed | `Requests.pst`, `Render.pst` (`safeDestination`) |
| `Encoding`'s percent-encoding of names in URLs | `Render.pst` (`nameInUrl`), `Requests.pst` (`segments`) |
| an enum with fields: HTTP's statuses with their codes and reasons | `Responses.pst` (`Status`) |
| unions of records and a record without fields: what a buffer held | `Requests.pst` (`Taken`, `Partial`) |
| `uses X from ".."`: the generator uses the sample's own unit `Routes` | `tools/RouteTable.pst` |
| `Files`' `walk` through a directory tree | `Pages.pst` (`names`), `Fixtures.pst`, `ExportTests.pst` |
| `Files`: a write through a temporary file and a rename, numbered revisions | `Pages.pst` (`replace`, `save`) |
| `embed`: the stylesheet in the program | `Layout.pst` (`Style`) |
| text blocks with values in them: the HTML around a page, the edit form | `Layout.pst`, `Handlers.pst` (`editPage`) |
| `Args` with subcommands that have arguments | `Wiki.pst` |
| a full-text index in maps, updated when a page changes | `Search.pst` |
| `Gumbo` to read HTML back in a test; `Curl` and `Net` as clients | `ServerTests.pst`, `ExportTests.pst`, `Fixtures.pst` |
| a load generator: jobs that each keep a connection | `tools/Load.pst`, `bench.sh` |

## How a request goes

`Wiki.pst` takes the signals, then starts `serve` (`Server.pst`) as a worker. The worker reads the
pages, each in a job, into a `Site` (`Sites.pst`): their names and the index of their words. It
then waits on the listener, each open connection and a timer. Bytes that come are added to the
connection's buffer, and `takeRequest` takes the whole requests out of it. `dispatch`, which
`tools/RouteTable.pst` wrote, finds the routine of `Handlers.pst` whose route the method and path
fit, fills its parameters from the path, the query or the form, and calls it. What the routine
gives is written back, and the connection stays open unless the client said otherwise. The main
thread prints what the worker tells it, and stops it on Ctrl-C.

## What it doesn't do

- One thread serves all connections, by waiting for whichever has something. A connection of
  `Net` can't go to another worker (#355), so each connection can't have its own. While a page
  is rendered or written, the others wait; a client that doesn't read what it is sent holds the
  server up to 10 s.
- The routes are found by `dispatch` itself, not by `Reflect`'s `invoke`: the routines need the
  `Site`, which isn't a value that a `ReflectValue` can hold, and a call that the generator writes
  is checked by the compiler.
- `tools/RouteTable.pst` reads the `uses` of `Handlers.pst` from its text, as `pst index` doesn't
  give them, and the generated unit needs them for the types of the parameters (#398).
- md4c can find `[[...]]` itself (`MD_FLAG_WIKILINKS`), but `Md4c` doesn't offer it (#422), so
  `Render.pst` looks for the brackets in the text. Raw HTML in a page is shown as text.
- A body in chunks, HTTPS, compression and `If-Modified-Since` aren't there; nor is any login.

## Speed

`./bench.sh` asks for a page over and over with keep-alive, with `tools/Load.pst` as the client on
the same machine. Release build, i5-6500 with 4 cores, best of three, requests a second:

| | 1 connection | 4 | 16 |
|---|---|---|---|
| `/wiki/Home`, rendered at each request | 4,500 | 5,800 | 10,400 |
| `/style.css`, only written | 12,500 | 21,000 | 27,700 |
| `/api/pages/Home`, JSON | 3,100 | 4,900 | 5,300 |

The machine was busy with other builds (a load of 4 to 10), so these vary by a third from run to
run. Where the time of a rendered page goes (`pst release --profile`, `perf`): rendering the HTML
39%, of which half is `Strings.join` checking the UTF-8 of what it joined; reading the file 18%,
as nothing is cached; md4c 11%; sending 14%; reading the request 6%; `wait` 5%. Of the JSON page,
29% is `JsonCodec`'s `encode`, most of it `Json.quote`, which makes a string of each character
(#423).
