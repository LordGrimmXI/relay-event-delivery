# Relay

Relay is a reliable event delivery service. A producer publishes an event over
REST. Relay stores it in PostgreSQL, fans it out to every subscribed HTTP
destination, and delivers it with a background worker that retries failures with
backoff and recovers from worker crashes.

It is a portfolio project, not a production system. See [Known limits](#known-limits).

Stack: Java 21, Spring Boot 3.5, PostgreSQL, Flyway, Spring JDBC (no ORM),
Apache HttpClient 5. Tests use JUnit 5, AssertJ, Mockito and Testcontainers.

## Delivery guarantee

Relay delivers **at least once**. It does **not** provide exactly-once delivery,
and no design with this shape can.

Relay does two things that cannot be one atomic step: it sends an HTTP request to
the destination, and it records the result in its own database. They are in
different systems with no shared transaction. If Relay crashes, the network drops
the reply, or the request times out, Relay cannot know whether the destination
processed the request. It then has two options:

- retry, which may deliver the event twice (at-least-once), or
- not retry, which may lose the event (at-most-once).

Relay retries. Destinations must therefore be **idempotent**. Every request
carries a `Relay-Event-Id` header, which a destination can use to recognise
repeats. Delivery plus a receiver that ignores repeats gives an exactly-once
*effect*.

Publishing is idempotent too: each event carries an idempotency key. Publishing
the same key with the same payload returns the original event (HTTP 200).
The same key with a different payload is rejected (HTTP 409).

## How a delivery flows

```mermaid
flowchart LR
    P[Producer] -->|POST /events| API[Publish API]
    API -->|one transaction:<br/>event + one delivery per subscriber| DB[(PostgreSQL)]
    S[Scheduler<br/>every 5 s] --> W[Delivery worker]
    W -->|1. recover expired leases<br/>2. fail deliveries of inactive destinations<br/>3. claim one due row| DB
    W -->|POST payload<br/>Relay-Event-Id header| D[Destination]
    W -->|record result:<br/>delivery update + attempt row| DB
    A[Admin / dashboard] -->|GET /events, /stats<br/>X-Admin-Key| DB
```

1. `POST /events` stores the event and creates one delivery per active subscribed
   destination, all in one transaction.
2. A scheduler wakes the worker every 5 seconds. The worker is **off by default**
   and enabled with `relay.worker.enabled=true`.
3. The worker claims one due delivery, marks it `RUNNING` with a 30-second lease,
   and sends it.
4. The result is written back in one transaction: the delivery's new state and an
   attempt row.
   - 2xx: `DELIVERED`.
   - Retryable failure: back to `PENDING` with a later due time.
   - Permanent failure, or out of attempts: `PERMANENTLY_FAILED`.

## Running it

Requirements: Java 21, Maven, a local PostgreSQL with a database `relay` and a role
`relay_app`, and Docker (for tests only). Flyway creates the schema on startup.

Set these in the terminal you start the app from (environment variables belong to
one terminal window):

```powershell
$env:DB_PASSWORD = "<database password>"
$env:RELAY_ADMIN_KEY = "<any secret string>"
mvn spring-boot:run
```

Neither value is stored in the project. If `RELAY_ADMIN_KEY` is missing, the app
starts but rejects every API request with 401 (it fails closed).

To run the worker against a receiver on your own machine, two flags are needed:

```powershell
mvn spring-boot:run "-Dspring-boot.run.arguments=--relay.worker.enabled=true --relay.destinations.allow-loopback=true"
```

`relay.destinations.allow-loopback` is `false` by default. It opens only plain
`localhost` and loopback addresses, and exists so a local test receiver works.

A small test receiver is in `tools/MockReceiver.java`. It answers `/ok` (200),
`/boom` (500) and `/slow` (200 after 15 s), and prints every request it gets:

```powershell
java tools\MockReceiver.java
```

## API

Every endpoint except the dashboard page needs the header `X-Admin-Key`.

| Method | Path | Purpose |
|---|---|---|
| POST | `/destinations` | Create a destination (`name`, `url`). The URL is validated. |
| GET | `/destinations/{id}` | Read a destination. The URL is returned masked. |
| POST | `/destinations/{id}/deactivate` | Soft-delete a destination (idempotent, 204). |
| POST | `/destinations/{id}/subscriptions` | Subscribe it to an `eventType` (204). |
| POST | `/events` | Publish (`eventType`, `idempotencyKey`, `payload`). 201, 200 or 409. |
| GET | `/events/{id}` | One event with each delivery and its attempt history. |
| GET | `/events?limit=20` | Recent events with delivery counts by status. Default 20, max 100. |
| GET | `/stats` | Delivery counts by status. |

Error responses share one shape: `{"message": "...", "details": []}`.

A dashboard page is served at `/dashboard/index.html`. The page itself is public
and contains no data. You type the admin key into it, and it sends the key with
every API call.

## Design decisions

**Claiming rows without double-sending.** The worker claims a row with one
`UPDATE ... WHERE id IN (SELECT ... FOR UPDATE SKIP LOCKED) ... RETURNING`.
Two workers cannot claim the same row. A test reproduced the double claim with a
naive read-then-write approach and shows the claim statement avoids it. A race
test that passes is evidence, not proof.

**Leases and crash recovery.** A claimed row is `RUNNING` with a 30-second lease.
At the start of each worker pass, `RUNNING` rows whose lease has expired are put
back to `PENDING`. Recovery **counts as an attempt**, so a crash loop ends at the
retry limit instead of running forever. Attempt numbers can therefore have gaps,
and a gap means "an attempt we never saw finish".

**Stale-worker guard.** The three finishing updates require `status = 'RUNNING'`
and `attempt_count` equal to the value the worker saw at claim time. Recovery
bumps the count, so a worker that lost its lease cannot overwrite the new owner's
result. This protects the database only. The stale worker's HTTP request may
still have reached the destination, which is another reason delivery is
at-least-once.

**Recording the result.** The delivery update and the attempt row are written in
one transaction (`DeliveryRecorder`). The attempt row is written only if the
guarded update changed a row. Without the transaction, a failing insert left the
delivery marked `DELIVERED` (seen in a test).

**No transaction around the send.** Claim, send and record are separate steps. A
transaction around the HTTP call would hold a pooled database connection for up to
the response timeout and could roll back the claim after a successful send.

**Retries.** Up to 8 attempts. The delay starts at 30 seconds, doubles after each
failure, is capped at 1 hour, and jitter keeps 50-100% of it. Across a full run of
retries this adds up to roughly 32-63 minutes of waiting (computed from the policy,
not measured). At the limit the row becomes `PERMANENTLY_FAILED`.

**Response policy.** 2xx is success. 4xx is permanent, except 408 and 429, which
are retryable. 3xx, 5xx, timeouts, connection errors and blocked addresses are
retryable. Redirects are not followed. The response body is not read.

**Destination address checks.** URLs are checked when a destination is created
(scheme, host, no user info, address rules), and addresses are checked again at
connection time by a custom DNS resolver. The second check closes the gap between
checking a name and connecting to it (DNS rebinding). If any address in a DNS
answer is blocked, the whole answer is rejected. That is a conservative choice,
not a requirement. This is a first filter, not complete protection.

**Deactivated destinations.** A pending delivery for an inactive destination is
never sent. A sweep marks it `PERMANENTLY_FAILED` with the error
`destination deactivated`. A delivery already `RUNNING` when its destination is
deactivated is still sent.

**Secrets.** Destination URLs may contain tokens. API responses show only scheme,
host and port (`https://example.com/***`). Stored error strings are fixed short
texts such as `timeout` or `HTTP 500`, never URLs or raw exception text. The full
URL remains in the database because the worker needs it.

**Admin key.** A request interceptor compares the `X-Admin-Key` header with the
`RELAY_ADMIN_KEY` environment variable using a constant-time comparison. A missing
or wrong key returns 401. If the variable is unset, every request is rejected.

## What was checked

Seen working in a live run with the worker on and a local test receiver:

- A published event was delivered over real HTTP, with `Relay-Event-Id` set, and
  the status endpoint showed `DELIVERED` with one `SUCCESS` attempt.
- A destination that always answers 500 was retried with growing delays.
- A receiver slower than the 10-second response timeout was recorded as a
  `timeout` failure with no HTTP status.
- The admin key returned 401 without the header (seen). The request with a correct
  header returning 200 was reported by me, not seen in output.

Automated tests cover the claim race, the retry limit, lease recovery, the
stale-worker guard, the recorder transaction, address rules, response policy, key
checks, URL masking, and the HTTP layer.

Index measurement: on a temporary table of 500,000 rows with 10 `PENDING` rows, a
simplified version of the claim query used the `(status, next_attempt_at)` index in
about 0.3 ms, and about 244 ms without it. This was single runs of a simplified
query, not a benchmark of the real one.

## Known limits

- **Not SSRF-safe.** The address rules are a first filter. Not tested: real DNS
  names, HTTPS, IPv6 over the wire, DNS rebinding in practice.
- **No overall send deadline.** The 3 s connect and 10 s response timeouts apply per
  wait. A receiver that sends data slowly could outlast the 30 s lease, and the row
  could then be recovered and sent again while the first request is still running.
- **One worker thread, one row at a time.** A slow destination delays every delivery
  behind it by up to 10 seconds per attempt. Reasoned from the code, not measured.
- **At-least-once.** Destinations must handle duplicates (see above).
- **Payload text.** Destinations receive the stored `jsonb` text. Key order and
  spacing may differ from what was published. `{"a":1}` and `{"a":1.0}` count as
  different payloads for idempotency.
- **Status endpoint reads are not one snapshot.** `GET /events/{id}` does three
  separate reads without a transaction, so a response can briefly show a mismatch.
- **Attempt history has gaps** after a crash (see Leases above).
- **`PERMANENTLY_FAILED` has several meanings:** a permanent HTTP error, an
  exhausted retry limit, or a deactivated destination. The `last_error` text tells
  them apart.
- **A delivery already `RUNNING` is still sent** after its destination is deactivated.
- **Admin key is not user authentication.** It is one shared secret, sent over plain
  HTTP, so it is only suitable on localhost. The dashboard keeps it in
  `sessionStorage` for the life of the tab.
- **URLs are stored in plain text** in the database.
- **Stats use a full count** over the deliveries table. Fine at small sizes, not
  measured or designed for millions of rows.
- **Not tested:** recovery racing a finishing update at the same instant (reasoned,
  not tested), concurrent publishers, and what happens when a real database failure
  occurs mid-request (only a mocked failure is tested).
- **No metrics or alerting** beyond the dashboard counts.

## Tests

```powershell
mvn test
```

Docker must be running. Tests that touch the database use a throwaway PostgreSQL 17
container started by Testcontainers, so they never touch your development database.
Most classes share one container. `PublishServiceTest` uses a mock bean, which gives
it its own application context and therefore its own container.

Notes for contributors:

- Tests run with `-Duser.timezone=UTC` (set in `pom.xml`). A PostgreSQL 17 container
  rejected the legacy zone name `Asia/Calcutta` that the JVM reported on one machine.
- Because the container is shared, tests that claim rows park leftover `PENDING` and
  `RUNNING` rows first, and tests use random suffixes for their data.
- Tests that build a `MockMvc` get the admin key from `AdminKeyTestConfig`.
- Applied Flyway migrations are immutable. Schema changes go in a new `V3+` file.