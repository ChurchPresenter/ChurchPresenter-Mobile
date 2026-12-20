# Agent Notes — `:http-client`

How the app builds the HTTP clients it talks to the desktop with, and how a request says which
device it comes from. The repo-wide rules in `../AGENT.md` and `../CODING_STANDARDS.md` still
apply; this file adds what is particular to this module.

The desktop has no module like it (it is the server), so the name says what it holds.

## What lives here

| File | Holds |
|---|---|
| `network/HttpClientFactory.kt` | `createHttpClient`, `createActionHttpClient`, `createImageHttpClient`, `createWebSocketClient` (expect), and `apiRunCatching` |
| `network/HttpClientFactory.<platform>.kt` | the engine and timeouts per platform: OkHttp (Android, JVM), Darwin (iOS), Js (js), the default (wasmJs) |
| `network/DeviceIdentity.kt` | `identifyDevice(settings)`: the id and name headers every request carries; `encodeDeviceName` |

The package is the one these files had in `:composeApp` (`…churchpresentermobile.network`), so
moving them changed no call site. Keep it.

## Rules

- **Engine layer: depends on `:core-models` (`ApiConstants`) and `:settings` (`AppSettings`).**
  Not on the app.
- **Four clients, on purpose.** The action client has no request timeout (an approval prompt on
  the desktop can stay open for minutes); the image client has no content negotiation (Coil reads
  raw bytes) and a raised per-host cap; the socket client is the only one with WebSockets. A
  plugin on the wrong one fails as "thumbnails sometimes time out", not as an error.
- **Android clients skip the system HTTP proxy for local addresses** (`LanDirectProxySelector`):
  a proxy cannot reach the desktop and answers for it with a 502. Other hosts still use it.
- **Each call builds a new client.** Services close their own in `onCleared`; a shared one would
  close under every other screen.
- **`apiRunCatching`, not `runCatching`, around a request**: it rethrows `CancellationException`.
- **The engines are this module's.** The app adds OkHttp only to its own test source sets, for the
  tests that start a real server.
- **Device names are percent-encoded** (`encodeDeviceName`): OkHttp refuses a non-ASCII header
  outright. The desktop's `decodeDeviceName` undoes it; change both together.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the identity headers against a mock engine, the name encoding |
| `androidUnitTest` | which plugins each Android client installs, and that each closes cleanly |

`InMemorySettingsStorage` in `commonTest/testutil` is a copy of the app's; change both together.
Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the
`HTTP client` row in `.github/ci/plan_ci.py`.
