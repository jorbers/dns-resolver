# DNS Resolver

> University networking course project — built to explore DNS wire-format internals from the ground up.

A local DNS forwarding resolver written in Java. Listens for UDP DNS queries on port 53, checks an in-memory TTL-aware cache, and forwards cache misses to Google Public DNS (`8.8.8.8`). Implements RFC 1035 wire-format parsing including domain name compression.

## Demo

**Cache miss** — first query forwards to Google (~65ms):
![Cache miss](assets/cache-miss-example.png)

**Cache hit** — same query served from local cache (~0ms):
![Cache hit](assets/cache-hit-example.png)

## Key Concepts Demonstrated

- **RFC 1035 wire-format parsing** — decodes the 12-byte DNS header with bitwise flag extraction (`QR`, `Opcode`, `RD`, `RA`, `RCODE` via shift-and-mask) and resolves compressed domain name pointer chains at the byte level
- **TTL-aware caching** — singleton `HashMap` cache keyed by `DNSQuestion` with custom `equals()`/`hashCode()`; entries expire via `isExpired()` against wall-clock time
- **DNS packet construction** — builds well-formed response messages, setting `QR=1`/`RA=1` flags and appending an EDNS0 OPT additional record

## Architecture

```
┌──────────┐    UDP    ┌───────────┐    ┌────────────────────┐    ┌──────────┐
│  Client  │ ───────── │ DNSServer │───▶│ DNSRequestHandler  │───▶│ DNSCache │
│ (e.g.    │  port 53  │           │    │                    │    │(Singleton│
│  dig)    │ ◀──────── │           │◀───│                    │◀───│ HashMap) │
└──────────┘           └───────────┘    └────────┬───────────┘    └──────────┘
                                                 │
                                          cache miss
                                                 │
                                                 ▼
                                        ┌────────────────┐    UDP    ┌────────────┐
                                        │ ForwardHandler │ ────────▶ │ Google DNS │
                                        │                │ ◀──────── │  8.8.8.8   │
                                        └────────────────┘  port 53  └────────────┘
```

### Source Files

| File | Responsibility |
|---|---|
| `DNSServer.java` | Entry point. Binds UDP port 53 and runs the receive/respond loop. |
| `DNSRequestHandler.java` | Orchestrates request handling: decodes query, checks cache, forwards on miss, builds response. |
| `ForwardHandler.java` | Forwards raw query bytes to Google DNS (`8.8.8.8:53`) over UDP and returns the decoded response. |
| `DNSMessage.java` | Encodes and decodes full DNS wire-format messages including domain name compression; appends a minimal EDNS0 OPT record to every response. |
| `DNSHeader.java` | Parses and writes the 12-byte DNS header. Contains inner `Flags` class for bitfield extraction. |
| `DNSQuestion.java` | Parses the question section. Implements `equals()`/`hashCode()` for use as cache key. |
| `DNSRecord.java` | Parses answer/resource records. Tracks creation time for TTL-based expiration. |
| `DNSCache.java` | Singleton in-memory cache. Stores one `DNSRecord` per `DNSQuestion`, evicts on TTL expiry. |

### Data Flow

1. Client sends a UDP DNS query to port 53.
2. `DNSServer` receives the packet and passes the raw bytes to `DNSRequestHandler.handleRequest()`.
3. The handler decodes the message via `DNSMessage.decodeMessage()`, extracting the header and question section.
4. For each question, the handler checks `DNSCache.lookup()`:
   - **Cache hit** (non-expired): Uses the cached `DNSRecord`.
   - **Cache miss**: `ForwardHandler.forwardRequestToGoogle()` sends the query to `8.8.8.8:53`, decodes the response, and caches the first answer.
5. `DNSMessage.buildResponse()` constructs the response with the appropriate header flags (QR=1, RA=1) and appends an EDNS0 OPT additional record.
6. The response bytes are sent back to the client's address and port.

## Prerequisites

- **Java JDK 9+** (uses `InputStream.readNBytes()`, added in JDK 9)
- **Make** (for build automation)
- **Root/sudo access** (required to bind port 53)

## Build

```bash
make
```

This compiles all source files in `src/` and test files in `test/` into the `bin/` directory.

Other targets:

```bash
make compile_src    # Compile source only
make compile_tests  # Compile tests (depends on source)
make clean          # Remove bin/ directory
```

## Run

```bash
sudo make run
```

> Root privileges are required because the server binds to port 53 (a privileged port).

The server prints `Listening at: 53` on startup and blocks, waiting for queries.

## Usage Examples

Query the resolver using `dig`:

```bash
# Standard A record lookup
dig example.com @127.0.0.1 -p 53

# Query a specific record type
dig google.com AAAA @127.0.0.1 -p 53

# Query with short output
dig +short example.com @127.0.0.1 -p 53

# Verify caching (second query should return faster)
dig example.com @127.0.0.1 -p 53
dig example.com @127.0.0.1 -p 53
```

## Run Tests

```bash
make test
```

Runs JUnit 4 tests via the bundled JARs in `lib/`. The Makefile discovers all `*Test` classes automatically.

| Test class | What it covers |
|---|---|
| `DNSHeaderTest` | Header byte decoding; response-header construction (QR bit, ID echo). |
| `DNSQuestionTest` | `equals()`/`hashCode()` contract on the cache key; HashMap round-trip. |
| `DNSCacheTest` | Insert, lookup-hit, null-insert no-op, TTL expiry (records with elapsed TTL return null). |
| `DNSMessageTest` | `joinDomainName()`; `writeDomainName`/`readDomainName` round-trips; compression-pointer deduplication. |

## Known Limitations

- **Single-threaded.** The server processes one request at a time. Concurrent clients will queue.
- **Single answer only.** Only the first answer record from upstream responses is cached and returned. Multi-record responses (e.g., round-robin A records) are truncated.
- **No TCP fallback.** Only UDP is supported. Truncated responses (TC bit set) are not retried over TCP per RFC 5966.
- **No DNSSEC.** DNSSEC validation (RFC 4033–4035) is not implemented.
- **No input validation.** Malformed packets are not rejected and may cause exceptions.
- **No socket timeout.** If Google DNS does not respond, the forwarding socket blocks indefinitely.
- **Volatile cache.** The in-memory cache is lost on process termination. No persistence.
- **Hardcoded upstream.** The upstream resolver (`8.8.8.8`) and port (`53`) are not configurable.
- **512-byte buffer.** EDNS0-compliant responses larger than 512 bytes are silently truncated.
- **EDNS0 always appended.** The OPT additional record is sent with every response regardless of whether the client requested EDNS0 support.
- **No compression pointer guard.** A crafted packet with a circular pointer chain in the domain name would cause a `StackOverflowError` in `readDomainName()`. Noted as a known limitation of this academic implementation.