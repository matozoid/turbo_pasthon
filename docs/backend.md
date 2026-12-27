# Backend services in Pasthon

What a team needs to write and run a backend service in Pasthon: what is there, what is planned, what is missing, and what comes
first. Written for #56, 2026-12-26, with v0.21 and what came after it.

How sure something is, is marked: **[ran]** was run on this machine, **[read]** was read in our code or in the documentation of
the project named, **[memory]** was not looked up.

## The conclusion

**Nearly.** `Postgres` is there since 2026-12-27 (#52); this was written before that, and says what stopped it then. The rest of a small service can be written today. To find out, one was
written: a JSON API with tokens, a log, metrics and a clean stop, on SQLite in place of PostgreSQL. It took 412 lines, and 402 lines
of `examples/wiki` for HTTP (with their tests), and it works [ran].

After `Postgres`, these stand between that trial and a service that a team can trust:

1. **An HTTP server in lib.** Each service now copies the one of the Wiki, and that one lacks things that a service needs.
2. **Checking tokens of a login server.** They are normally signed with RSA, which waits for `Crypto` (#48, #198).
3. **Errors that name the field.** A client that sends a wrong type is told a place in the text, not which field.

Logs, metrics and settings take 10 to 40 lines each by hand. They stop nobody, but each team would write them again.

The questions of 2026-12-06 that are answered since: threads are there (`Workers`), and so are signals (`Signals`), exact decimals
(`Numbers`), time zones (`Clock`), codecs (`Reflect`, `JsonCodec`), SQLite, and directives of a program's own, for routes.

## The yardstick, part by part

The service keeps purchases. `GET /purchases` gives those of the user in the token, `POST /purchases` adds one.

What was measured [ran]: Linux, 4 cores, a release build, `curl` as the client on the same machine, SQLite, and other work
going on beside it, so take the speeds as rough.

| | |
|---|---|
| Executable | 294 KB; it needs `libc` and `libsqlite3` |
| Start, with making the database | 15 to 18 ms to the first line of the log |
| Memory, 4 workers, after 17,000 requests | 5.6 MB |
| Requests a second, one client | 2,200 to 3,500 |
| Requests a second, four clients | about 9,300 |
| Two builds of the same source | the same, byte for byte |
| A debug build after its run | no leaks, status 0 |

### Requests and routes

**Today:** `Net`, with `Requests.pst` and `Responses.pst` of the Wiki. The Wiki also has routes as directives, `route("GET",
"/api/pages/\{name}")`, and a tool that writes the dispatch from them. It is an example, not a library.

**Missing:** a server that programs share. What a backend needs from it:

- A whole request is read before a worker is given to it. In the trial four clients that each sent half a request kept all four
  workers busy, and the next client waited 4.8 s [ran].
- Bodies in chunks, both ways (the Wiki answers 501), and large bodies in pieces.
- Limits on the size of the head and body, on time, and on the number of connections, each with a default that is safe.
- Every status and any header. The Wiki's list has no 401, so the trial gives 400 for a bad token.
- A stop that takes no new requests, finishes those that run, and gives up after a set time.
- The address of the client behind a proxy, but only from proxies that the program names.
- Something that runs around each request: for the token, the log, the metrics and a request's number.
- Tests of a handler without a socket, as the Wiki's tests do.

**TLS and HTTP/2** can wait: a proxy in front does both. That is usual in containers [memory].

**A C library for it?** Better our own, in Pasthon on `Net`. The Wiki shows that the HTTP/1.1 part is small.

- libmicrohttpd has no HTTP/2 in its releases; it is being written for a second version. Its TLS is GnuTLS, a second TLS library
  beside OpenSSL [read].
- h2o has HTTP/1 and HTTP/2, and can be used as a library [read]. It brings its own event loop [memory], where we have workers.
- nghttp2 does no input or output: bytes go in and come out [read]. So it fits on `Net` later, for HTTP/2 and gRPC.

### Many requests at once

**Today:** workers, and they fit well. Each has its own database connection, so **the workers are the connection pool**:

```pascal
let pool := for i := 0 to settings.workers - 1 do
    worker[ref Connection, Report, String]((connections, out) => answering(i, settings: settings, connections: connections, out: out))
```

The main thread waits for all open connections with one `wait`. It gives a connection to a free worker when a request comes, and gets
it back after the answer. So a client that is silent costs a socket and no thread: with 200 of them open, a new
one had its answer in 8 ms [ran]. Handlers are plain code that waits. libpq asks for this same form: one thread at a time for a connection [read].

One loop per process, the question of the issue, isn't needed. Neither are many tasks per thread (#354): the number of
workers follows the database, not the clients.

**Missing:** what a panic does. It ends the whole program, as anywhere. In the trial one index out of bounds in a handler ended the
service with status 70, and the client got no answer [ran]. So a request that finds a bug stops all the others too, and can be sent
again. #355 left this to #56; see *For the user*.

### Data

**Today:** `Sqlite`, with bound parameters and transactions that roll back when they are let go. A row becomes a record by hand:

```pascal
return Ok(for row in rows do try purchase(row))
```

Changes of the schema are a list of SQL texts and a table with what was done: 12 lines, in one transaction.

**Missing:** `Postgres` (#52, low priority). Six declarations of libpq pass `pst check` [ran]; nothing was called, as this machine has no
libpq and no PostgreSQL. What a service adds to what #52 asks:

- Rows into records by `Reflect`, with the name of a column where it differs. `Sqlite` wants the same.
- `numeric` as `Decimal`, `timestamptz` as `Instant`, `uuid`, `jsonb`, arrays, and null as `None`.
- The five-character code of an error (`SQLSTATE`) as a field: a program tells a double key from a lost connection by it.
- A connection that was lost: the error says so, and the program can open it again.
- A time limit on a statement, and a stop of the worker that ends the wait.
- TLS to the database is libpq's own work [memory], so #52 doesn't wait for #48.

### JSON and checking what comes in

**Today:** `JsonCodec` with `tools/Reflect`. Money is a `Decimal`, as a text in JSON:

```pascal
let new := case decode[NewPurchase](request.body) of
    Ok(n): n
    Err(e): return Ok(problem(Status.BadRequest, message: e))
if new.count < 1 then return Ok(problem(Status.BadRequest, message: "count must be at least 1"))
```

**Missing:**

- The errors [ran]. A missing field is named: `the field 'count' is missing at offset 14`. A wrong type isn't: `expected '"' at
  offset 8`. Only the first error is given. Quarkus answers 400 with a list of fields and messages [read].
- `Decimal`, `Instant` and `LocalDate` have no codec, so each program writes its own `Amount` (#398 is near this).
- An OpenAPI document. `Reflect` has the types, their docs and defaults, and `pst index` the routes, so a tool can write it.

### Who asks

**Today:** a token signed with a shared secret (JWT, HS256) is 30 lines on `Hashes` and `Encoding`. It passes two cases of RFC 4231, and
takes a token that `openssl` signed and refuses a changed one [ran]. `OAuth2` gets tokens; it doesn't check them.

**Missing:** `Crypto` (#48).

- **RSA** (#198), to check what a login server signed: OpenID Connect uses RS256 unless told otherwise [memory].
- **Passwords.** OWASP asks for Argon2id, else scrypt, and PBKDF2 with 600,000 rounds where FIPS-140 is needed [read]. PBKDF2 took 0.43 s in OpenSSL,
  called from Pasthon [ran]. Our own HMAC does 20,000 in 116 ms [ran], so 600,000 rounds would take about 3.5 s.
  Argon2 needs OpenSSL 3.2 [memory]; this machine has 3.0.13, which has scrypt [memory].
- **HMAC and comparing in constant time** in `Crypto`, so that nobody writes them again.

Secrets come from a file that a variable names, as containers give them. Nothing keeps a secret out of a log: a record with one in it is
written whole by `"{x}"`, unless it has a `toString` of its own, as `OAuth2`'s `Token` has.

### Logs and metrics

**Today:** a log line is a record that `encode` writes, one JSON object per line. `writeln` keeps lines whole when four jobs write at once:
8,000 lines, none broken [ran]. Workers send what they did as messages, and the main thread counts it and writes the metrics as
Prometheus' text:

```pascal
let counts := for labels, n in self.requests do "http_requests_total\{{labels}} {n}\n"
```

Health and metrics have a port of their own, as Quarkus can do [read], so the proxy never shows them to the world. The
main thread answers there, so they work while all workers are busy.

**Missing:** a log with levels and fields that a library can write to as well, and counters that any worker can add to.
Tracing can come later: OpenTelemetry takes JSON over HTTP/1.1, without gRPC [read], so it needs an HTTP client and no protobuf.

### Settings

**Today:** `Env` and `Toml`. The trial reads five settings from the environment in 32 lines, and stops at the first that is wrong.

**Missing:** a record filled from a file and the environment, with all errors at once.

### Stopping, delivery

**Today:** `Signals` gives `SIGTERM` to the main loop; `close` lets the workers finish what they do, and the status is 0
[ran, but not with a request going on]. One trap:
`poll()` has to be called. Without it the signal is still there when the `Signals` goes, and ends the program with 143 [ran].

An image is one executable, and the C libraries it needs. No container tool is on this machine, so none was built. The executable
asks for glibc's loader [ran], so an image with musl (Alpine) won't run it as it is.

**Missing:** `linkStatic` fails for the libraries of a backend [ran]. `sqlite3` is `E0992`, though docs/spec.md §10.1 has it as its
example. `crypto` makes the compiler panic, or gives an executable that doesn't start. An image can carry the `.so` files, so this stops nobody.

### Working in a team

- **Dependencies:** `uses X from "https://...@TAG"`, with one unit that lists them. A commit pins them exactly.
- **Compile times:** the compiler, 55,000 lines, is checked in 2.1 s and built for debugging in 3.3 s [ran]. The trial builds in 0.5 s.
- **Tests with a real database:** a test can start one with `Processes`; there is nothing ready for it.
- **Contracts:** `requires` is only checked in debug builds, so it is for mistakes in the program. What a client sends needs a `Result`.

## What exists, what is planned, what is missing

| Part | Exists | Planned | Missing |
|---|---|---|---|
| HTTP server | an example, `examples/wiki` | | the library |
| HTTP client | `Curl` (Linux) | `Http`, #309 | |
| Many at once | `Workers`; connections go to workers | #354, not needed now | a panic that ends one request |
| PostgreSQL | | #52 | libpq and a server to test with |
| SQLite | `Sqlite` | | rows into records |
| JSON | `Json`, `JsonCodec`, `Reflect` | #89, #398, #423 (speed) | errors by field |
| OpenAPI | types, docs and routes can be read | | the tool |
| gRPC, protobuf | `Binary` | #142 | HTTP/2 |
| Tokens, passwords | SHA-256, `randomBytes`, `OAuth2` | #48, #198 | |
| TLS server | | #48 | |
| Kafka, RabbitMQ, Redis | | | a unit each |
| Settings | `Env`, `Toml`, `Args` | | a record from file and environment |
| Logs | `writeln` of JSON; `Display` for people | | `Log` |
| Metrics, health | by hand | | `Metrics` |
| Tracing | | | later |
| Stopping | `Signals`, `close` and `join` | | |
| Money, dates, zones | `Numbers`, `Time`, `Clock` | | their codecs |
| Delivery | small, reproducible executables | | `linkStatic` of `sqlite3` and `crypto` |
| Rebuild on a change | | | `pst run --watch` |

**Messaging.** The three C libraries can be wrapped, a connection per worker [read]:

- hiredis and rabbitmq-c aren't safe in two threads, which is our rule anyway.
- librdkafka makes threads of its own. Most callbacks come only when the program asks for them, but those for its log and for
  choosing a partition come on any thread, so those two must stay unset: another thread may not touch our heap.

A first service can do without a broker: a table in PostgreSQL can be its queue (`for update skip locked`) [memory].

## Quarkus' ideas, one by one

Facts about Quarkus are from its guides [read], unless marked.

| Idea | For Pasthon |
|---|---|
| **Work at build time** | Yes, we have it. Codecs and routes are written by tools and checked by the compiler. Nothing is searched for at the start: 16 ms. The weak side is that somebody has to run the tools again (#89). |
| **Dev mode** | Yes, simply: `pst run --watch` builds again and restarts. A build takes half a second, so no code has to be swapped in a running program. |
| **Continuous testing** | Later. Quarkus finds which tests cover which code; `pst query callers` knows the same without running them. First all tests of the changed units. |
| **Dev Services** | Yes, as a library for tests: start PostgreSQL with Docker or Podman, give its address, and stop it when the record goes. Not in the compiler. As in Quarkus, a set address means: use that one. |
| **One configuration** | Yes: a file, and variables that go first. An unknown key and a missing one are errors at the start, as there. Profiles (`dev`, `test`, `prod`): no, a file for each does it and is easier to see. |
| **Extensions** | Yes, as plain units in lib. Nothing has to plug into the build. What they share is `Log`, `Metrics` and how settings are read. |
| **Endpoints on routines** | Yes: the Wiki's `route`, `query` and `form` directives do this now. |
| **Injection (ArC)** | No. A handler takes what it needs as a parameter, and the compiler checks that it is there. |
| **Active records (Panache)** | No. SQL, and rows into records. An object that saves itself hides when the database is asked. |
| **Health, metrics** | Yes, on a port of their own, as its management interface (port 9000). |
| **OpenAPI** | Yes, written by a tool from the code, so that it can't differ from it. |
| **Validation** | Its answer, yes: 400 with every field and message. Rules in annotations, no: a type that only a checking function makes, such as `Level`, is our way. |
| **Fault tolerance** | A time limit on every wait, yes, as `Net` has. Retry is a loop with `pause`. A circuit breaker when a service needs one. |
| **JWT, OpenID Connect** | Yes, on `Crypto`. |
| **OpenTelemetry** | Later. First a number for each request that is in each line of its log. |
| **Blocking and not blocking** | Only plain code that waits, on workers. Quarkus needs `@Blocking` to say where a handler runs; we have one kind. If #354 comes, programs stay the same. |
| **A native executable** | We always have one, in half a second. |

## The order of work

1. **`Postgres`** (#52), with high priority. It needs libpq, its headers and a PostgreSQL to test with.
2. **The HTTP server.** Its form is designed with the user, with `Http`.
3. **`Crypto`, first part** (#48, #198): checking RS256, HMAC, comparing, scrypt. `Tls` and the rest later.
4. **Errors by field** in `JsonCodec`, with codecs for `Decimal`, `Instant` and `LocalDate`.
5. **`Log` and `Metrics`.**
6. **Settings** as a record.
7. **Panics**: decided before a second service, or before one that strangers can reach.
8. **`linkStatic`** for `sqlite3` and `crypto`.

Then the trial is written again on these, as a sample in `examples/`, with a test against PostgreSQL. Later, when a service asks:
OpenAPI, `--watch`, a database for tests, tracing, Redis, Kafka, RabbitMQ, HTTP/2 and gRPC.

## For the user

1. Is serving HTTP designed together with `Http`? Recommended: yes, as our own code on `Net`, HTTP/1.1, with a proxy for TLS.
2. May a panic in a request leave the other requests alone? Recommended: not for the first service, which is started again within
   20 ms; then as something that a program asks for, never by itself. Its `defer`s and `destroy`s don't run, so its database
   connection would have to be dropped without them.
3. Which comes first in `Crypto`, tokens of a login server or passwords of our own? Recommended: the tokens.
4. Do `Log` and `Metrics` start in lib? Recommended: yes, as `Http` does.
