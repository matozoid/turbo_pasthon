# HTTP for Pasthon: the design of the client and the server

The design for #309 and #489, 2026-12-27, by Claude. **It is a proposal: nothing of it is built**, and nothing is before the user has read it. It follows the user's decisions so far, and the advice in the ten open choices of
[network-stacks.md](network-stacks.md); section 8 says at each what the other way would be. The programs below pass `pst check` against empty units.

## 1. In short

- **Three units in `lib/http`**: `Messages` (what both sides share), `Http` (the client) and `HttpServer`.
- **The client** is what the system has: libcurl on Linux, WinHTTP on Windows. The interface names neither.
- **The server** is our own HTTP/1.1 on `Net`. One thread holds all connections; workers answer whole requests. TLS and HTTP/2 are for a proxy in front.
- **Around a request** there is one shape on both sides: a function that gets the request and what comes next.
- **Safe without being asked**: time limits, size limits, checked certificates, and no request sent twice if the server may have done it.
- **Two parts need something new in std**: a time limit around a piece of work, and a network that a test can replace (section 6).

## 2. What Pasthon decides by itself

The report took no language into account. Four things of Pasthon change its sketch:

1. **A lambda can't hold a block.** The report hands a streamed response to a block that closes it. Here a *resource record* does that: the connection goes back when the last reference goes, also at `return`, `try` and a panic.
   Nobody can forget it, as nobody has to do it.
2. **Workers share nothing.** So a client, with its connections, belongs to one thread. A pool for the whole program isn't possible, and a server's workers are few.
3. **There are no light tasks**, by decision (#353). Several requests at once are jobs, one each.
4. **A bug is a panic, and `calm` turns it into an error.** So a server can answer 500 and go on.

## 3. The client

### The short form

```pascal
let page := try fetch("https://example.org/list")
writeln(page.text())
```

`fetch` gets the whole answer. Without being asked: 60 s for all of it, 10 s to connect, at most 10 MB after unpacking, at most 10 redirects and never from `https` to `http`, compression, and the
system's proxy and certificates. **A status of 400 or higher is an error** here, with the status and the start of the body in it.

The connection is kept for the next `fetch` of this thread, for 90 s at most.

### The full form

```pascal
let api := client(aroundCall: [withToken], aroundAttempt: [signed])
let r := try api.send(Request(
    url: "https://example.org/songs",
    method: "POST",
    headers: [Header(name: "Accept", value: "application/json")],
    body: json(encode(song)),
))
if r.status = Status(409) then ...
```

`send` gives each answer as it is, a 404 too: whoever writes the full form looks at the status. `Request` is a value, so it can be kept, changed and sent again. A body is a text, bytes or a file; each can be sent
again after a redirect.

### An answer in pieces

```pascal
let events := try open(Request(url: "https://example.org/events"))
while (try events.nextLine()) is Some(line) do
    writeln(line)
```

`open` comes back when the head is there. `nextLine(most: 65536)`, `next(var chunk)` and `saveTo(file)` read on. There is no limit on the whole, only on silence: 30 s. The bytes wait at the server until the program asks for them.

### Errors

```pascal
HttpError = record
    fault: Fault                  { NameNotFound, NotConnected, CertificateRefused, TimeLimit, BrokenOff, ... }
    message: String
    acted: Acted                  { whether the server can have done it: No, Unknown or Yes }
    response: Option[Response]    { for a status of 400 or higher, from `fetch` }
```

`acted` is the question that decides whether a request may be sent again. The client does so by itself in two cases only: the server certainly did nothing, or a kept connection turned out dead and the method is one that
may be repeated (GET, HEAD, PUT, DELETE). All else is a step that the program puts in: `retrying(share: 0.2)` in `aroundCall`. It sends at most that share of extra requests, so an overload doesn't get worse.

### What is behind it

| | Linux | Windows |
|---|---|---|
| library | `libcurl.so.4`, by our `Curl` | WinHTTP |
| HTTP/2 | yes | from Windows 10 |
| connections kept | by libcurl, for each thread | by WinHTTP |
| a stop of the job | `Curl` can do that now | the event that `Sources` waits on |

A browser's `fetch`, and the service of macOS or iOS, fit behind the same interface. So nothing in it says "curl", "socket" or "handle".

## 4. The server

```pascal
function openShop(): Result[Shop, String]
    return Ok(Shop(db: try connect("dbname=shop").message()))

try serve(Settings(port: 8080, workers: 8, around: [logged, authorized]), openShop, dispatch)
```

- **`openShop`** runs once in each worker, for what that worker keeps: its database connection. So the workers are the connection pool.
- **`dispatch(var shop, question)`** gives the `Answer`. It is a plain function, so a test calls it, without a server.
- **`serve`** goes on until the program gets SIGTERM or Ctrl-C, or its worker is asked to stop.

### Who does what

1. **One thread holds all connections.** It waits for all of them at once, and reads heads and bodies. A client that is silent, or slow, costs a socket and no worker. The trial of docs/backend.md did this: with 200 silent clients
   a new one had its answer in 8 ms.
2. **A whole request goes to a worker that is free.** The worker answers, and the answer goes back to the first thread, which writes it.
3. **A panic in a worker is caught with `calm`**: the client gets a 500, the log the panic, and the worker opens its `Shop` again, as nobody knows what state it was left in.
4. **At a stop** no new requests are taken, those that run are finished, and after 10 s the rest is broken off.

### Large bodies

- **In**: up to 2 MB a body comes as bytes. A larger one gets a 413, unless `Settings` names a directory for them: then it comes as a file, which goes when the question goes. A handler so never waits for a slow client.
- **Out**: a file is a body too, and is sent by the first thread. An answer without an end, such as server-sent events, is a `Pieces` body: a procedure that gets a pipe to write into, and waits when the client is slow. It keeps
  its worker for as long as it lasts, so a program with many of those needs many workers. That is the price of having no light tasks.

### Limits

| | |
|---|---|
| the head must be there within | 10 s |
| a body slower than | 240 bytes/s, after 5 s |
| the size of a head | 32 KB, 100 headers |
| connections at once | 1,000 |
| a connection without a request | closed after 120 s, longer than most proxies wait |

A head that isn't clear about the length of its body is refused: that is how a second request is smuggled past a proxy.

The client's address is that of the connection. With `Settings(proxies: [...])` it is what those proxies say (`X-Forwarded-For`), and only those.

### Routes

The Wiki has routes as directives, with a tool that writes `dispatch` from them. Both move to `lib/http` as they are:

```pascal
route("GET", "/songs/\{id}")
function song(var shop: Shop, id: Integer): Answer
```

New is a parameter `body`: a record that `JsonCodec` reads, with a 400 that names the fault if it can't. A parameter that is no text, such as this `id`, is read too, and gives a 404 if it isn't one.

## 5. Around a request

One shape for logging, tokens, metrics and trying again:

```pascal
function counted(q: Question, next: function(Question): Answer): Answer
    let a := next(q)
    writeln("{q.method} {q.path} {a.status.value}")
    return a
```

A step can change the request, leave out `next`, call it twice, or change the answer. The list goes from outside to inside. At the client it is the same with a `Request` and a `Result[Response, HttpError]`.

**The client has two places for them**, as they are easily mixed up: `aroundCall` runs once for what the program asked, and `aroundAttempt` for each request that really goes out, after a redirect too. A log of calls belongs in the first, a
signature with a time in it in the second.

## 6. What std needs for it

**A time limit around a piece of work.** `Http` has its own limits, but ten calls of 60 s each are ten minutes. Around a block they add up:

```pascal
let songs := within(ofSeconds(30), () => loadAll(api))
```

Every wait of std below it ends at that moment, with the error that a stop gives now. It is the mechanism that a stop of a job has already, `WorkerStop`, with a time beside it. It serves `Net`, `Processes` and `Postgres` as much as `Http`.

**A network that a test replaces.** Within `answeredBy` each request of this thread goes to a function:

```pascal
test "a list without songs"
    assert answeredBy(noSongs, () => loadAll(client())) = Ok([])
```

That is enough for most tests, and it needs one word for each thread. A whole network in memory, for tests of `Net` itself, can come later behind the same idea.

For faults there is `faultyServer`: a real server on this machine that breaks off at a chosen byte, or stays silent.

## 7. The order of building

Each step is useful by itself.

1. `Messages`, and the reader of HTTP/1.1 as a plain state machine: bytes in, messages out. Tested by cutting a message at every byte.
2. `HttpServer` with the routes, and the Wiki moved onto it. The trial service of docs/backend.md on it with `Postgres`.
3. `Http` on `Curl`: `fetch`, `send`, `open`, errors.
4. `within` and `answeredBy`.
5. `Http` on WinHTTP.
6. The steps that come with it: `retrying`, a log, metrics.
7. When a program asks for it: server-sent events with "go on after this one", WebSocket, a cache.

## 8. The ten choices, and the other way at each

| | Chosen, as advised | The other way, and what it would change |
|---|---|---|
| 1 | 60 s for a whole call; none for one in pieces, but 30 s of silence | No limit, as Go and OkHttp: a large download never fails by it, and a server that hangs holds the program |
| 2 | A time limit around a block (`within`) | A limit as an argument of each routine: one sees who can wait, and one who forgets to hand it on breaks it |
| 3 | 404 is an error in `fetch`, not in `send` | Never an error: one rule for both, and the check that people forget most |
| 4 | Sent again only if the server did nothing, or once on a dead kept connection | More often, as .NET does: fewer errors on a bad line, and orders that are made twice |
| 5 | The network is simply there, and a test replaces it | Handed along as an argument: visible, and in the signature of each routine that calls one that calls one |
| 6 | HTTP/3 not now; nothing in the interface stands in its way | Now: faster on bad lines, with a large library to bring along |
| 7 | TLS is the system's | Our own: no dependency, and years of work where a mistake is silent |
| 8 | A proxy in front holds the certificates | The server fetches them itself, as Caddy: one part less to install, much more to build |
| 9 | Address and HTTP version are hidden | One interface for all transports: the program can't say what it depends on |
| 10 | Headers, status and bodies shared; a request of its own for each side | One type: less to learn, with fields that mean something else on the other side |

## 9. For the user to decide

1. **The names.** `Request` and `Response` for the client, `Question` and `Answer` for the server, so that a program that has both doesn't mix them up. Others say `Request` for both.
2. **`within` and `answeredBy`** (section 6). They are new in std, and hold for more than HTTP. Without them the rest can be built too; then a time limit stands on each call, and a test puts its answers in `aroundCall`.
3. **Large uploads as a file**, and not as a stream that the handler reads. It is simpler and keeps workers free, but each upload is written to the disk first.
4. **`fetch` keeps connections for its thread**, in memory that the program doesn't see. The other way is that only a `client` keeps them, and `fetch` connects each time.

## 10. Not checked

WinHTTP under wine, and how it tells that a kept connection was dead. How many requests a second one reading thread can hand to its workers before it is itself the limit.

A look up of a name isn't ended by a stop: `Curl` finishes it first, as its comment says.
