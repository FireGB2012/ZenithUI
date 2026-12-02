# Zenith Connect on as few megabytes as it can

Asked on 2026-12-02: "make my server ready ... for it all looks zenith connect so it takes as little
mb as possible". Planned in the doc "Lean Connect server plan"; Gabriel picked "Build it, keep my PC
as the server", which is fixes 1 to 3 of that plan.

## What was found

- **Each time Connect opened** (at most once a minute, `ConnectState.load`) it asked three things:
  `/v1/health`, `/v1/looks/featured` (codes and names), then `/v1/look?code=` for each Featured
  Look, twelve at once on twelve connections. The server said `no-store` and the app kept nothing,
  so the same Looks came down every time, though a Look never changes under its code.
- That was 14 requests and 13 HTTPS connections: about 40 to 86 KB an open, measured with Looks
  shaped like the app's against the real server program (`zenith-lean-server/measure/` in the
  project files). It was also 13 of the 60 Look reads one address may make a minute, and many phones
  share one address on mobile data.
- **The server kept Looks and backups as they came**, and a backup came pretty-printed
  (`Backup.encode` = `toString(2)`): about 130 KB, 12 KB of it once gzipped. A thousand Looks and
  two hundred backups were 33.5 MB in the database and in each of the fourteen nightly copies;
  gzipped, 4.6 MB.

## What was done

### The server (`server/zenith_server.py`)

- `GET /v1/looks/featured?full=1`: the shelf whole, the newest 12 Featured Looks with each Look
  inside (`{"looks":[{"code","name","look"}]}`), at most 768 KB of them unpacked; one that would go
  past that is named by its code alone. It has an `ETag` made from the codes and names (a Look never
  changes under its code), and a phone that sends it back in `If-None-Match` gets `304` with nothing
  in it. Made once for each shelf, not once for each phone. Without `full=1` the route is what it
  was, for the apps already out.
- **Gzip at rest.** Looks and backups are kept gzipped (`pack`), which unpacks to exactly the bytes
  that were sent, and go out as they are kept to a caller that reads gzip; to one that does not,
  unpacked. Rows kept before are told apart by their first two bytes and read as they are;
  `--compact` gzips them once and gives the room back (`VACUUM`).
- **Gzipped uploads.** `PUT /v1/backup` and `POST /v1/looks` take `Content-Encoding: gzip`. The
  size limits hold for what it unpacks to, and it is never unpacked further than one byte past
  them (`unpack`), so a small bomb is refused with 413. Anything else is 415 `encoding`; broken gzip
  is 400 `bad_gzip`.
- `--check` tries the whole shelf, the 304, and a gzipped Look there and back.

### The app

- **One ask when Connect opens.** `ConnectBridge.featured` gives the shelf with each Look in it;
  null is the server out of reach. The health call is gone from Connect: the shelf answering is the
  server being there.
- **The shelf is kept on the phone** (`FeaturedShelf`, `cacheDir/connect-featured.json`, written
  whole or not at all). Asked again with its tag; `304` shows what is kept. A server that says no
  (busy, too many asks) shows the shelf last kept. A Look named by its code alone is taken from the
  kept copy, or fetched once by its code; if one cannot be had, the copy keeps no tag, so the next
  ask fetches the shelf whole. A copy that is not a whole shelf, or has a tag that could not be sent
  back as it is, is not used. A code typed in Connect, or opened from Settings, that is on the kept
  shelf opens from it without asking.
- **Every Look from the server or the copy is a stranger's**: `strangersLook` (Looks.fromElsewhere)
  runs each time one is shown, never once and kept (see the security rules from 4.0).
- **Gzip both ways.** The client asks for gzip by name and unpacks it itself, never past
  `MAX_ANSWER` (1 MB), the same on Android and on the JVM. (Android asks by itself when nothing
  does, and then unpacks without a bound.) Backups and shared Looks go up gzipped; a server that
  answers that with 400 `bad_json` or `bad_gzip`, or 415, as the one before this does, is sent them
  as they are from then on.
- **The backup sent to the account is compact JSON** (`Backup.encode(config, readable = false)`).
  A backup file stays laid out for a person to read.

### What one open costs now

Measured the same way: the first open, or one after the shelf changed, is 1 request with a 7.9 KB
answer (76.7 KB unpacked) and one HTTPS connection, about 10 to 13 KB. Every open after that while
the shelf is the same is a 304 of about 0.4 KB and one connection: about 1.5 to 5 KB, against 40 to
86 KB before. A backup goes up as about a tenth of what it was.

### Old and new together

Either can be updated first. The app works with the server from before: the shelf comes as codes
only (it ignores `full=1`), so each Look is fetched once by its code and kept; uploads fall back to
plain. The apps already out work with the new server: Android unpacks gzip for them by itself, and
the routes they use answer as before.

## Installing it

`server/PROMPT-FOR-SERVER-AI.md` has the new program and checksum. On the box: replace the file,
check the checksum, `--selftest`, restart, `--check`; then once, with the service stopped,
`--compact` (in the prompt under "Later").

## Not done here

From the plan, left for later: fix 4 (Caddy `encode zstd gzip`, gzipping the nightly copies,
journald kept 14 days, featuring 6 to 8 Looks while old versions are around) and fix 5 (an
always-on host; the sign-up limit of 5 an hour and 20 a day per address is tight for phones that
share one).

## Not checked

- On a phone: Android's own `HttpURLConnection` with `Accept-Encoding` set by the app (no
  transparent gzip), a 304 with no cache, and `Content-Encoding: gzip` on an upload. The client's
  rules are tested on the JVM against a stand-in server (`LeanServerTest`, `FeaturedShelfTest`) and
  against the real server program (`ZenithServerTest`).
- The live server: the cloud cannot reach `zenithlabz.duckdns.org`, and it still runs the program
  from before until it is updated.
