# How a modern network stack is designed

Research for issue #505, 26 December 2026. It takes a fresh view: it says what one would design today, and compares with no existing code of ours.

How sure each fact is: **[S]** read at the source (its documentation, code, RFC or a text by its makers). **[Z]** seen only in a search summary. **[M]** from memory, not checked. Text without a mark is my own judgement.

Words used throughout:

- *Task*: a piece of work that runs beside others and costs little. *Structured* tasks belong to a block of code: the block can't end before its tasks have ended.
- *Stop* (or cancel): ask running work to end early. A *deadline* is the clock time at which that happens by itself.
- *Body*: the content of a request or response, after the headers. *Trailers* are headers sent after the body.
- *Pool*: a store of open connections, kept to use again.
- *Idempotent*: doing it twice has the same effect as doing it once (GET, PUT, DELETE; not POST).
- *TLS*: the encryption under `https`.

## 1. Conclusion
**The best designs do five things. They were mostly found separately, and no released library that I read has all five.**

1. **A block owns everything that is open.** The response is handed to a block, or read whole up to a limit. When the block ends, for whatever reason, the connection goes back or closes. Nobody has to remember a close.
2. **Time limits and stops belong to a block too, and reach everything below it.** Not an argument for each function, and not a setting for each socket.
3. **Plain waiting code on top, protocols without input or output below.** The program reads as if it blocks. The rules of HTTP, TLS and QUIC are pure state machines: bytes and the time go in, bytes and events come out.
4. **One small operation in the middle: a request goes in, a response comes out.** Real client, test client, retry, log and token all have that shape, so they stack. The server's handler has the same shape.
5. **The easy way is the right way.** One shared pool, a time limit, a size limit, checked certificates, several addresses tried: all without being asked. Turning one off is possible, but shows in the code.

The nearest to all five is the new HTTP design for Swift (client and server, in development since March 2026). Its makers had two mature stacks and still began again.

**Tried and left:**

- **Callbacks, event loops and futures as the interface for programs.** Java chose cheap threads instead (JEP 444). Swift now wants to replace the interfaces of both its stacks.
- **Counting references to buffers by hand.** Netty 5 removed it in favour of one clear owner.
- **A body that the user must close.** Go's own maintainers list it as the first problem of their client.
- **"Are you ready?" as a separate call before each request** (`poll_ready` in Rust's Tower). The question whether it is worth it has been open since 2022.
- **Trying again a fixed number of times.** It makes an overload worse. A budget (at most a certain share of extra requests) replaces it.
- **One request type for client and server with fields that mean different things.** Go did this and lists the confusion field by field.
- **An own QUIC inside a general TLS library.** curl removed the one of OpenSSL in January 2026: up to 3 times slower and up to 20 times the memory. [S]
- **Hiding all transports behind one interface that picks the protocol itself** (the IETF's Transport Services). It is a fine model and Apple has shipped its ideas, but it has not become a general interface elsewhere.

## 2. The questions
### 2.1 What the best share, and what sets them apart from the good
The good ones reuse connections, speak HTTP/1.1 and 2 with one interface, let you add steps around a request, and check certificates.

The best ones also make the wrong program **hard to write**. Three examples:

- Swift's `HTTPResponseSender.send` uses up the sender, so a second response doesn't compile. A writer that is dropped before `finish` breaks the response off, so the client can't take half an answer for a whole one. [S]
- Swift's short `get` **requires** `collectUpTo:`, a size limit. [S] A program can't forget that a response may be endless.
- rustls has no setting for weak encryption at all: old TLS versions and ciphers without forward secrecy are not there. [S]

A good library documents a mistake. The best makes it impossible, or else visible.

### 2.2 The layers and their promises
| Layer | Promise to the layer above |
|---|---|
| 1. Tasks, time, stop | Work ends before its block ends. A stop reaches every wait. Time can be faked. |
| 2. Connections and streams | "Connect to this name": a working, ordered stream of bytes, or one clear error. Tries all addresses. A slow reader slows the writer. |
| 3. Protocols (TLS, HTTP/1.1, 2, 3, WebSocket), without input or output | Follows the RFC for any input, also hostile input, within fixed memory. Never waits. |
| 4. Exchange | One request, one response, streamed. The same meaning whatever HTTP version. Says whether the server can have acted. |
| 5. Policy around an exchange | Pool, redirects, retries, tokens, cache, log: each a separate piece with one shape. |
| 6. Conveniences | "Get this as text", "serve these routes". Built only from 4 and 5; no secret doors. |

Beside all layers stand shared plain types: address, URL, headers, status, request head, response head. Swift calls them *currency types* and made them first, as a package of their own. [S] They let a library work with any client.

The layers must be usable one by one. A Swift maintainer names the opposite as a fault of SwiftNIO: to use only its HTTP/1 state machine, you bring almost the whole package. [S]

### 2.3 Waiting, stopping and time limits
**Fewest mistakes: structured tasks with a stop scope around a block.** The argument is best made in "Timeouts and cancellation for humans" (2018), by the author of Python's Trio. [S]

| Model | Used by | What goes wrong |
|---|---|---|
| Limit per socket operation | OkHttp's read and write limits, httpx | A server that sends one byte every 9 seconds never hits a limit of 10. |
| Deadline or token passed as argument | Go (`Context`), .NET (`CancellationToken`) | Every function must take it and pass it on; one that forgets breaks it for all below. |
| Dropping the work | Rust | It can stop at any waiting point, half done. Oxide wrote a guide of its own (RFD 400) about the bugs this caused. [S] |
| Error from each waiting call, stop scope or request by the owner | Trio, Zig `Io`, Swift, Java's structured concurrency | Code must let the "stopped" error pass and not swallow it. |

Details that matter:

- **A stop stays on.** After it, each following wait in the block fails too. If it hits only once, code that catches the error by accident goes on forever. [S: Trio]
- **Stopping also waits.** In Zig, `cancel` means "ask to stop, and wait for the end", and may still give the result. So `defer task.cancel(io)` is always right. [S]
- **A deadline adds up; a duration doesn't.** Three steps with 10 seconds each take 30. Hand down the moment, not the length.
- **Cleaning up needs a little time of its own**, since a stopped block may have to say goodbye to the other side. Trio calls this a shield, Zig cancel protection. [S]
- **The operating system decides part of this.** A thread blocked in the kernel has to be woken: Zig's thread version sends a signal. [S] Looking up a name with `getaddrinfo` can't be stopped at all [M]; .NET warns that a lookup can overrun the limit by up to 15 seconds. [S] So the stack needs its own name lookup, or a thread that it may abandon.
- With io_uring (Linux: hand work to the kernel, get told when it is done) the kernel owns the buffer until it is done. Stopping early must not free it. "The kernel must own the buffer" is the conclusion of the best-known text on this. [S]
- **Across machines** the deadline goes along as a header. gRPC does so, by default in Java and Go. [S]

*What this asks of a language:* structured tasks, a stop that is an ordinary error, and a clock that can be replaced. Java 26 still has structured concurrency as a sixth preview [S], a sign that the details are hard.

### 2.4 The flow of bytes
- **Pull, not push.** The reader asks for bytes; if it doesn't ask, the buffer fills, the window closes, and the sender waits (*backpressure*). With plain waiting code this comes for free. With callbacks it has to be built: the browser's `WebSocket` has none, and MDN warns that memory fills up. [S]
- **Every buffer has a limit, and pauses at a high mark and resumes at a low one.** .NET's Pipelines has these two as settings. [S]
- **Reading a message from a stream is where hand-written code goes wrong:** half a line, two lines at once, a line longer than the buffer. Pipelines solves it by letting the reader report two places: how far it *used* the bytes, and how far it *looked*. [S] Better for programs is a ready-made buffered reader with "read a line, at most N bytes" and "read exactly N", as Okio has.
- **One owner for each buffer.** Okio moves pieces of a buffer from one to another without copying. [S] Netty 5: no two names for the same memory, and `send` hands it over. [S] Without such ownership in the language, copy at the border: one copy from kernel to user is fine, a bug with shared memory is not.
- **Sending and receiving at the same time must be possible**, also when a program does only one. A server may answer before it has read everything.
- **Waiting to write hides a stop.** hyper found that code which waits for a slow receiver doesn't notice that the source was stopped. [S] A pipe between two streams must watch both ends; so offer `pipe` ready-made.

### 2.5 The protocol apart from input and output ("sans I/O")
**Where it paid:** TLS, QUIC, HTTP/2, HTTP/1.1, WebSocket. rustls does no network traffic itself. quinn-proto is a "fully deterministic" QUIC that doesn't even read the clock. [S] The gains: tests by feeding bytes, all splits of a message tried, faults repeated exactly, and one implementation for client, server and any way of waiting. Firezone built its whole tunnel this way, with time as an argument. [S]

**Where it didn't:** steps that follow one another. Firezone says itself: such work needs more code, and a mistake can give a loop that spins or a stall. [S] Name lookup, trying addresses, redirects and pools are clearer as plain waiting code. Mint (Elixir) shows the other price: a connection as a pure value is powerful, but its makers leave the pool to others, and most users take Finch or Req on top. [S]

**Rule:** a *protocol* is a state machine, a *procedure* is waiting code. Never offer the state machine as the main interface.

### 2.6 One idea around a request, or two?
**One shape, for both sides: `around(request, next) -> response`.** The step may change the request, skip `next`, call it again, or change the response.

- OkHttp proves it for the client: its redirects, cache and connection are interceptors as well. [S] Tower proves it for both sides in Rust; reqwest is being rebuilt from such pieces. [S]
- Swift made it one `Middleware` type, whose input for a client differs from that for a server. [S] That is the right split: the same shape, but not the same request type.

Two warnings:

- **There are two places, and people mix them up.** OkHttp has *application* interceptors (once for each call, sees the wish of the program) and *network* interceptors (once for each attempt, sees what is really sent). [S] A log of calls belongs in the first, a signature with a timestamp in the second. Name them "around the call" and "around each attempt".
- **Order must be readable.** axum runs its layers from bottom to top, and advises the builder that runs top to bottom. [S] Use one list, from outside to inside.

Hard types are the price in Rust: in hyper's survey for 2025, "middleware complexity" is among the hardest parts and "better middleware" among the wishes. [S] A plain function with two arguments is enough.

### 2.7 Defaults
| Subject | What good designs chose | Advice |
|---|---|---|
| Connecting | OkHttp 10 s [S]; Go 30 s, TLS 10 s [S] | 10 s including TLS |
| Silence on the line | OkHttp 10 s [S]; httpx 5 s [Z] | 30 s for a client: slow answers are common |
| Whole call | .NET 100 s [S]; .NET resilience 30 s, 10 s for each try [S]; OkHttp, Go, reqwest, curl: none [S] | 60 s if the body is read whole; none for a stream, only silence |
| Several addresses | RFC 8305: next one after 250 ms, first that works wins [S] | the same |
| Kept connections | Go 90 s idle, 100 in total [S]; reqwest 90 s [S] | 60 to 90 s; also an age limit |
| Age of a connection | .NET: unlimited; the docs advise a value such as 2 minutes, to see DNS changes [S] | 5 minutes |
| Redirects | OkHttp 20 [S]; reqwest 10 [S] | 10; never from https to http; drop tokens at another host |
| Compression | OkHttp automatic [S]; reqwest if switched on [S] | automatic, with the size limit on the *unpacked* bytes |
| Server: headers must arrive | Kestrel 30 s [S]; Cowboy 5 s [S]; Go none [S] | 10 s |
| Server: body too slow | Kestrel: under 240 bytes/s after 5 s of grace [S] | the same idea: a minimum speed, no fixed time |
| Server: size of body | Kestrel 30 MB [S]; axum 2 MB for reading whole [S] | 2 MB when read whole; none for a stream |
| Server: size of headers | Kestrel 32 KB, 100 headers [S]; Go 1 MB [S] | 32 KB, 100 headers |
| Server: idle connection | Kestrel 130 s [S]; Cowboy 60 s [S] | 120 s, longer than most proxies wait |
| HTTP/2 streams at once | Kestrel 100 [S] | 100, and count resets as well (section 2.9) |

**Why the minimum speed is the best idea here:** a fixed limit fails honest people on slow lines and lets an attacker through with small pieces. A speed limit does neither.

Go shows the cost of "none": a server made with its shortest call has no time limit at all, and that can't change now, since programs count on it.

### 2.8 Errors, and what may be tried again
**One question decides: can the server have acted on it?** An error should carry the answer.

| Answer | When | Try again? |
|---|---|---|
| **No** | No connection; nothing written; HTTP/2 `REFUSED_STREAM` or a number above the one in `GOAWAY`; HTTP/3 `H3_REQUEST_REJECTED` | Always safe, also POST (if the body can be sent again) [S: RFC 9113 §8.7, RFC 9114] |
| **Unknown** | The connection broke after sending | Only if idempotent [S: RFC 9110 §9.2.2] |
| **Yes** | A response came | Only by the program's own rule, for example 503 with `Retry-After` |

Go does this well: it tries again if nothing was written, or if the method is GET, HEAD, OPTIONS, TRACE or QUERY, or if an `Idempotency-Key` header is there. [S] (It leaves out PUT and DELETE, though these are idempotent.) QUERY is new: RFC 10008, June 2026, a safe request **with** a body. [Z] A stack of today should know it.

Good designs disagree here, and two are wrong for a default:

- .NET's standard resilience handler tries **all** methods again, POST included; its own page warns for double records. [S]
- OkHttp's recovery looks at whether the body can be sent again, but the function I read doesn't look at the method. [S; I didn't read all the conditions around it]

Further:

- **Retry in one place only.** Three layers with three tries each make 27 requests.
- **A budget, not a count:** reqwest has it on by default for each host once you ask for retries, written as `max_extra_load(0.3)`. [S] Without being asked, it repeats only what the protocol says was refused. [S]
- **Wait longer each time, with chance mixed in.** .NET: 3 tries, from 2 s, doubling. [S] The whole-call deadline covers all tries.
- **A body must say whether it can be sent again.** Swift: a body is *restartable* or *seekable*; it's a function that writes it, not a stream that is used up. [S] Go added `GetBody` later for this.
- **Few kinds of error, each with a different next step:** name not found, couldn't connect, certificate refused, time limit (which one), broken off, protocol fault, too large, stopped by us. Go's maintainers list "errors are not consistent or well defined" among their client's problems. [S]

### 2.9 Which protocols in the core?
| Protocol | Place | Why |
|---|---|---|
| HTTP/1.1 | Core | Everywhere. As server, be strict: unclear message lengths let attackers smuggle a second request ("HTTP/1.1 must die", 2025). [S, abstract only] |
| HTTP/2 | Core | Many exchanges over one connection; gRPC needs it. A server must count streams that are *reset*, not only open ones: the 2023 "Rapid Reset" attack got around the limit. [Z] |
| HTTP/3 | Core **interface**, separate part, not on by default | About 40 % of large sites offer it [S, Wikipedia], but Java 26 [S], Kestrel and .NET's client [S] all leave it off by default, and Go 1.27 has no public one: that proposal is on hold [S]. It needs QUIC, a large part. |
| Server-sent events | Small piece on top | Only a text format over a streamed response, with "continue after this id". [S] The simplest way to push. |
| WebSocket | On top, needs one door in the core | The door: "this exchange becomes a two-way stream". With pull reading and a size limit for each message. |
| WebTransport | Later, on top of HTTP/3 | Works in all browsers since March 2026 [S, MDN], but is still a draft at the IETF (draft 17, November 2026) [S]. |
| gRPC, Connect | On top | Needs trailers and two-way streams from the core. Connect has the better idea: the same service callable with plain HTTP and curl. [S] |
| Cap'n Proto | Separate | Own protocol. Its lesson: send the next call before the answer to the first is in, and save round trips. [S] |

So the core exchange must have, from the first day: **streams both ways at once, trailers, early responses (1xx), and "becomes a two-way stream"**. Adding those later broke interfaces elsewhere; Go lists "HTTP/2 support is oddly bolted on". [S]

### 2.10 TLS and certificates
**Not the work of the program, and not self-written either.** Use a proven library behind a small interface of our own, so that it can be replaced.

A program must never have to decide: TLS versions, ciphers, key exchange, whether to check the name, or where the trusted certificates are. The last comes from the operating system: reqwest 0.13 (December 2025) took rustls as default *and* the platform's own check. [S] rustls also has key exchange that resists quantum computers. [S]

A program may say: "trust this extra authority" (company network, tests), "I am this client" (own certificate), and "use exactly this certificate file" (server). "Don't check" should be in a separate part with a frightening name, as rustls does with `dangerous` [M]. Better still, give tests a small authority of their own, so nobody needs it.

**For servers, certificates must renew themselves.** Let's Encrypt goes from 90 days to 45 by February 2028. [S] Caddy shows the standard: get, renew and switch over without a restart; certificate work in the background; a second attempt by another method and another authority. [S] At the least, a server must take a new certificate while running.

*Early data* (0-RTT: data in the very first packet) can be replayed by an attacker. RFC 8470 allows it for safe methods only. [S] Off by default.

### 2.11 Tests without a network, and faults on purpose
Four levels, each cheaper than the next:

1. **State machine:** feed bytes, cut at every place. Pays for sans I/O.
2. **Handler as a function:** call it with a request, look at the response. No server.
3. **Real client and server over a network in memory, with a fake clock.** Go is getting this now: `httptest.NewTestServer` (new in 1.27) uses an in-memory network, also for `https://www.example.com/`, and works with `testing/synctest`, where time jumps on when all tasks wait. [S] A test of a 30-second limit takes no time. This is the most valuable level.
4. **A real local server with faults:** OkHttp's MockWebServer. [S] Its version 5 separates *when* (at the request, during the body) from *what* (close the socket, close the stream). [S]

Turmoil (Rust) goes furthest: many machines in one process, one seed for all chance, with faults in the network. [S] The same seed gives the same failure.

All of this needs one thing: **the network, the clock and chance must be replaceable from outside**. That can't be added later without pain.

### 2.12 The mistakes people keep making
| Mistake | What makes it impossible, or at least visible |
|---|---|
| A new client for each request (ports run out; .NET warns for it [S]) | The short form uses one shared client. A client is opened with a block. |
| Client kept forever, so a DNS change is missed | An age limit for connections, by default. |
| Body not closed: connection leaks | The body lives only in a block. Whole reading closes by itself. (Go 1.27 now reads the rest on close, up to a limit. [S]) |
| No time limit | On by default. "No limit" must be written. |
| Limit on each read, not on the whole | Deadline of a block. |
| Status not looked at | The short form gives an error for 4xx and 5xx (open choice 3). |
| Response without end fills memory | Whole reading always has a limit. |
| POST sent twice | The error says "can the server have acted?"; the default never repeats when unknown. |
| Retry storm | Budget for each host; one place. |
| Two responses, or none | Sending uses up the sender; the handler *returns* the response. |
| Certificate check turned off "for now" | Not in the normal interface; own test authority. |
| Text put together into a URL or header | URL built from parts; header values with a line break refused. |
| Slow client keeps a server busy | Header limit and minimum speed by default. |
| Server stopped in the middle of requests | Stopping the serve block first stops accepting, then lets requests finish, then ends them at a deadline. |
| Task keeps running after the client left | The handler's scope is stopped when the connection breaks. |

## 3. The designs one by one
**Swift's new HTTP client and server** (proposal, last change seen 16 December 2026). [S] The closest look at "start today". One operation, `perform`, with a block for the response; one `serve(handler)` that runs until stopped. Body types shared by both sides. Libraries ask for "some HTTP client", programs use the default. Not finished: the example server still says "waiting for a concrete HTTP server implementation". Weak side: the types are heavy (six conditions on the types of `serve` alone). The accepted vision (April 2026) says both SwiftNIO and Apple's Network framework will, over time, be replaced by one stack. WebSocket is left out of the first client.
```swift
let (response, data) = try await HTTP.get(url, collectUpTo: .max)      // client, short
try await HTTP.perform(request: request) { response, body in ... }     // client, streamed
try await server.serve { request, context, reader, responseSender in   // server: echo
    let writer = try await responseSender.send(.init(status: .ok))
    try await reader.pipe(into: writer)
}
```

**OkHttp and Okio** (5.5.1, October 2026). [S] The best finished client. You give a URL; it plans *address* and *route*, tries several, reuses connections, and recovers. Everything inside is an interceptor. Okio's `Timeout` hangs on the stream and includes a deadline. Weak: the response must be closed, no limit for the whole call by default, and stopping is a separate `cancel()` from another thread.
```java
try (Response response = client.newCall(request).execute()) { return response.body().string(); }
```

**Go `net/http`** (1.27). [S] The best proof that plain waiting code scales and that a handler can be one function. Client and server in the standard library made a whole ecosystem fit together. Its regrets are the best-written of all: Brad Fitzpatrick's "Problems with the net/http Client API" has the unclosed body, the unchecked status, four ways to cancel, one type for two sides, and "proper usage is too many lines of boilerplate".
```go
http.HandleFunc("/bar", func(w http.ResponseWriter, r *http.Request) {
    fmt.Fprintf(w, "Hello, %q", html.EscapeString(r.URL.Path))
})
log.Fatal(http.ListenAndServe(":8080", nil))   // no time limits at all
```

**Rust: hyper, Tower, axum, reqwest.** [S] The best layering. hyper 1.0 (2023) kept only the protocol and moved the pool and client out. Tower gives the shape of a service. axum's handlers take typed parts of the request and *return* the response. reqwest is the easy client and is now rebuilt from the same pieces, with pools made of parts. Weak: heavy types; stopping by dropping; no time limit by default.
```rust
let body = reqwest::get("https://www.rust-lang.org").await?.text().await?;

let app = Router::new().route("/", get(|| async { "Hello, World!" }));
let listener = tokio::net::TcpListener::bind("0.0.0.0:3000").await.unwrap();
axum::serve(listener, app).await.unwrap();
```

**.NET: HttpClient, Kestrel, Pipelines, resilience.** [S] The best server limits (minimum speed) and the best study of buffering. `HttpClient` shows how a wrong lifetime haunts an interface: made for each request, ports run out; kept forever, DNS changes are missed; the cure was a factory, which then shares cookies by surprise. The ready-made resilience chain has the right order: limit on calls at once, total time, retry, circuit breaker (stop trying a dead server), time for each try.

- **Trio** (Python). [S] Not an HTTP library, but the source of ideas 1 and 2. `with trio.move_on_after(10):` limits all inside. Structured tasks come from the same author's text on "go statement considered harmful".
- **Zig 0.16 `Io`.** [S] All waiting goes through a value that is passed along, as with memory. The same code runs on threads, or later on events; tests pass another one. It separates "these *may* run at the same time" (`async`) from "these *must*" (`concurrent`, can fail). Connecting to a name asks all name servers, tries each address that comes in, and stops the rest once one works. State: the thread version works; the event version is experimental and has no networking yet.
- **Apple's Network framework and the IETF's Transport Services** (RFC 9621 to 9623, January 2025). [S] You name the other side and what you need, not a socket. Lookup, choice of address and TLS are one step. On a lost network a connection *waits* and doesn't fail. Framers put message borders into the stack. Its best lesson: "connect by name" is the lowest call that a normal program should see.
- **SwiftNIO and Netty.** [S] Powerful pipelines on event loops, for makers of servers. Netty 5 cleaned up buffers and half-closing. A Swift maintainer says NIO suffered from becoming the general solution, which was never its aim. Lesson: don't let the engine become the interface.
- **rustls and quinn-proto.** [S] Models for a protocol without input or output. rustls refuses unsafe options, with reasons written down.
- **Mint and Finch** (Elixir). [S] A connection as a pure value, and a pool for each host on top. Clear, but the lower one is for experts.
- **Java's HttpClient** (JDK 26). [S] HTTP/3 was added with one word in the request and falls back by itself: proof that an interface about *meaning* survives a new protocol. The caller must read, close or cancel a streamed body, the same trap as in Go.
- **Caddy.** [S] HTTPS without setup; see 2.10.
- **curl.** [S] Works anywhere, also inside another event loop: it tells you which sockets and which timer to watch, near to sans I/O. By default a transfer never times out.
- **Ktor.** [S] One set of plug-ins; limits (call, connecting, silence) are a plug-in that you must install, so easily forgotten.
- **Cowboy** (Erlang). [S] A process for each request; strict small limits (5 s, 100 headers, 4 KB for a value). A crash hurts one request only.
- **gRPC and Connect.** [S] Deadlines go along to the next service; gRPC has none by default and warns for that. Repeats by itself only what the server has never handled.
- **URLSession.** One line [M]: delegates and settings objects; the Swift makers call it baggage of the time before structured tasks [S].
- **io_uring.** [S, one text] An engine, not an interface. It decides one thing above it: buffers must have an owner.

## 4. Sketch of a stack that one would design today
*A sketch in no particular language. All names are made up.*

**Layer 1: tasks, time, stop.** `within 30 s:` puts a deadline on a block; blocks nest, and the earliest wins. `together:` starts tasks and ends when all have ended; if one fails, the others are stopped.

**Layer 2: connections.** One call, by name. It looks up, tries addresses 250 ms apart, does TLS, and gives a stream. Raw sockets are a separate part for experts.
```
connect("db.example.com", 5432) as line:
    line.write(hello)
    answer = line.read_line(at_most: 4 KB)
```

**Layer 3: protocols, without input or output.** Not for normal programs.
```
machine.receive(bytes, now) -> events
machine.to_send() -> bytes
machine.wake_at() -> time or never
```

**Layer 4: the exchange.** One operation, the same for client, server and test.
```
Exchange = function(Request, block(Response, reader))
Request  = method, url, headers, body     # body: none | bytes | file | function that writes, may run again
```

**Layer 5: around it.** A list, from outside to inside. The two places have different names.
```
client = http.client(
    around_call:    [log, retry(extra_load: 20 %)],
    around_attempt: [sign_with(key)])
```

**Layer 6: what most programs write.**
```
page = http.get("https://example.com/list").text          # shared client, 60 s, at most 10 MB, 4xx/5xx is an error

http.open(GET, url) as response:                          # streamed; no total limit, only silence
    for line in response.lines(at_most: 64 KB):
        use(line)

http.serve(port: 8080, routes: [
    GET  "/"          -> text("Hello"),
    GET  "/users/{id}" -> user(id),
    POST "/upload"    -> save])                           # runs until its block is stopped, then finishes politely
```

A handler gets a request and **returns** a response. A streamed response returns a function that writes. If it fails after the head was sent, the stream is broken off, never ended neatly.

**Tests.** The same code, another network:
```
with_test_network(clock: fake, seed: 42) as net:
    net.serve("api.example.com", fake_api)
    net.fault(after: 100 bytes, close)
    expect_error(broken_off, may_have_acted: unknown): http.post("https://api.example.com/pay", order)
```

**Order of building:** 1 and 2 with the fake network and clock; then HTTP/1.1, both sides; the exchange with streams both ways; policy; HTTP/2; server-sent events and WebSocket; HTTP/3 last. The exchange must be right before HTTP/2 comes, not after.

## 5. Open choices
Good designs disagree here.

1. **A time limit for a whole call, without being asked?** .NET yes (100 s); OkHttp, Go, reqwest no, as large downloads take long. *Advice: yes, 60 s, when the body is read whole; no for a stream, which only has the limit on silence.* Both sides are right, each for its own form.
2. **Stop and deadline: invisible around a block, or a visible argument?** Trio invisible, Go visible. Visible shows which function can wait, but people forget to pass it. *Advice: around a block.* If the language can mark functions that wait, you have both.
3. **Is a 404 an error?** In Go, OkHttp and .NET it is a normal response, since HTTP itself worked; it is also the check that people most forget. *Advice: an error in the short form, with status and start of the body in it; a normal response in the full form.*
4. **Try again without being asked?** *Advice: only when the server certainly did nothing, or once for an idempotent request on a kept connection that turned out dead. All else on request, with a budget.*
5. **Is the network passed along (Zig), or simply there?** Passed along makes every use visible and testable, but fills all signatures. *Advice: simply there, with a default that a test block can replace for all code inside it.* This is the choice that is hardest to change later.
6. **HTTP/3 now?** *Advice: design the exchange for it, build it last, off by default until it is proven.* Go, Java and .NET are all careful here.
7. **Own TLS?** *Advice: no. A proven library, with the certificates of the operating system.* The price is a dependency on it.
8. **Certificates by themselves in the server (Caddy), or a proxy in front?** *Advice: first only "take a new certificate while running"; fetching them as a separate part later.* Many servers stand behind a proxy anyway.
9. **Hide which transport is used (Transport Services)?** *Advice: hide address and HTTP version, not the difference between a stream and loose packets.* Programs depend on that difference.
10. **Client and server in one part?** *Advice: shared heads, headers, bodies and steps; separate request types.* Go shows why.

## 6. What was not read or checked
- Not looked at: Ktor's server, Envoy, nginx, Boost.Asio, Node's undici, Python's anyio beyond Trio, MoQ and DNS over HTTPS. Phoenix and Req only by name.
- Not measured: no speed claim here is mine. The curl numbers are those of its maker.
- No statement found by the makers of OkHttp about their regrets. "The Rising Cost of Securing hyper" (2026) could not be opened.
- Texts of Firezone, Oxide, the Rapid Reset attack and "HTTP/1.1 must die" were read in part.

Worth a closer look another day: Swift's streaming types (`AsyncStreaming`); hyper's pools made of parts; Go's rule for time in `synctest`; version 3 of Happy Eyeballs (a draft that adds DNS records for HTTPS).

## 7. Sources
All opened on 26 December 2026, unless marked.

- **Swift:** [client](https://forums.swift.org/t/designing-an-http-client-api-for-swift/85254), [server](https://forums.swift.org/t/designing-an-http-server-api-for-swift/85255), [code](https://github.com/apple/swift-http-api-proposal), [vision](https://github.com/swiftlang/swift-evolution/blob/main/visions/networking.md), [discussion](https://forums.swift.org/t/prospective-vision-networking/85235); Apple's [WWDC25 session 250](https://developer.apple.com/videos/play/wwdc2025/250/)
- **OkHttp, Okio:** [repository](https://github.com/square/okhttp) (interceptors, connections, recipes, changelog, `OkHttpClient.kt`, `RetryAndFollowUpInterceptor.kt`, MockWebServer), [Okio](https://github.com/square/okio)
- **Go:** [net/http](https://pkg.go.dev/net/http), [httptest](https://pkg.go.dev/net/http/httptest), `transport.go`, `server.go` and `request.go` in [the source](https://github.com/golang/go/tree/master/src/net/http), [problems of the client](https://github.com/bradfitz/exp-httpclient/blob/master/problems.md), [HTTP/3 proposal](https://github.com/golang/go/issues/70914), [synctest](https://go.dev/blog/synctest), [1.27 notes](https://go.dev/doc/go1.27)
- **Rust:** [axum](https://docs.rs/axum/latest/axum/), [reqwest](https://docs.rs/reqwest/latest/reqwest/), [hyper 1.0](https://seanmonstar.com/blog/hyper-v1/), [modular reqwest](https://seanmonstar.com/blog/modular-reqwest/), [retries](https://seanmonstar.com/blog/reqwest-retries/), [pools](https://seanmonstar.com/blog/hyper-util-composable-pools/), [poll_progress](https://seanmonstar.com/blog/body-poll-progress/), [survey](https://seanmonstar.com/blog/hyper-user-survey-2025-results/), [the Service trait](https://tokio.rs/blog/2021-05-14-inventing-the-service-trait), [Tower issue 636](https://github.com/tower-rs/tower/issues/636), [rustls](https://docs.rs/rustls/latest/rustls/), [quinn-proto](https://docs.rs/quinn-proto/latest/quinn_proto/), [turmoil](https://docs.rs/turmoil/latest/turmoil/), [Oxide RFD 400](https://rfd.shared.oxide.computer/rfd/400), [Firezone on sans I/O](https://www.firezone.dev/blog/sans-io), [io_uring notes](https://without.boats/blog/io-uring/), [reqwest 0.13](https://seanmonstar.com/blog/reqwest-v013-rustls-default/)
- **.NET:** [HttpClient advice](https://learn.microsoft.com/en-us/dotnet/fundamentals/networking/http/httpclient-guidelines), [resilience](https://learn.microsoft.com/en-us/dotnet/core/resilience/http-resilience), [Kestrel limits](https://learn.microsoft.com/en-us/dotnet/api/microsoft.aspnetcore.server.kestrel.core.kestrelserverlimits), [Kestrel HTTP/3](https://learn.microsoft.com/en-us/aspnet/core/fundamentals/servers/kestrel/http3), [Pipelines](https://learn.microsoft.com/en-us/dotnet/standard/io/pipelines)
- **Trio, sans I/O:** [timeouts](https://vorpus.org/blog/timeouts-and-cancellation-for-humans/), [structured concurrency](https://vorpus.org/blog/notes-on-structured-concurrency-or-go-statement-considered-harmful/), [how to sans-io](https://sans-io.readthedocs.io/how-to-sans-io.html)
- **Zig:** [0.16 notes](https://ziglang.org/download/0.16.0/release-notes.html), [Andrew Kelley on Io](https://andrewkelley.me/post/zig-new-async-io-text-version.html)
- **Java:** [JEP 444](https://openjdk.org/jeps/444), [JEP 517](https://openjdk.org/jeps/517), [JEP 525](https://openjdk.org/jeps/525), [HttpClient](https://docs.oracle.com/en/java/javase/25/docs/api/java.net.http/java/net/http/HttpClient.html); [Netty 5](https://netty.io/wiki/new-and-noteworthy-in-5.0.html) (not released as final, as far as I know [M])
- **Others:** [Mint](https://github.com/elixir-mint/mint/blob/main/pages/Architecture.md), [Finch](https://github.com/sneako/finch), [Cowboy](https://github.com/ninenines/cowboy/tree/master/doc/src), [Caddy](https://caddyserver.com/docs/automatic-https), [Ktor limits](https://ktor.io/docs/client-timeout.html), [curl limit](https://curl.se/libcurl/c/CURLOPT_TIMEOUT.html), [curl multi](https://curl.se/libcurl/c/libcurl-multi.html), [curl and QUIC](https://daniel.haxx.se/blog/?p=28776), [gRPC deadlines](https://grpc.io/docs/guides/deadlines/), [gRPC retry](https://grpc.io/docs/guides/retry/), [Connect](https://connectrpc.com/docs/introduction/), [Cap'n Proto](https://capnproto.org/rpc.html), [Let's Encrypt](https://letsencrypt.org/2025/12/02/from-90-to-45), [HTTP/1.1 must die](https://portswigger.net/research/http1-must-die); search summary only: [httpx limits](https://sources.debian.org/src/httpx/0.28.1-1/docs/advanced/timeouts.md), [Rapid Reset](https://cloud.google.com/blog/products/identity-security/how-it-works-the-novel-http2-rapid-reset-ddos-attack/)
- **Standards:** RFC [8305](https://www.rfc-editor.org/rfc/rfc8305) (addresses), [8470](https://www.rfc-editor.org/rfc/rfc8470) (early data), [9110](https://www.rfc-editor.org/rfc/rfc9110) (HTTP), [9113](https://www.rfc-editor.org/rfc/rfc9113) (HTTP/2), [9114](https://www.rfc-editor.org/rfc/rfc9114) (HTTP/3), [9621](https://www.rfc-editor.org/rfc/rfc9621) to [9623](https://www.rfc-editor.org/rfc/rfc9623) (Transport Services), [server-sent events](https://html.spec.whatwg.org/multipage/server-sent-events.html), MDN on [WebSocket](https://developer.mozilla.org/en-US/docs/Web/API/WebSockets_API) and [WebTransport](https://developer.mozilla.org/en-US/docs/Web/API/WebTransport), [WebTransport draft 17](https://www.ietf.org/archive/id/draft-ietf-webtrans-http3-17.html); search summary only: [10008](https://www.rfc-editor.org/rfc/rfc10008) (QUERY)
