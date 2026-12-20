# `:http-client`

How the app builds the HTTP clients it talks to the desktop with, and how a request says which
device it comes from.

**Layer:** engine

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `createHttpClient` | Function | for ordinary requests |
| `createActionHttpClient` | Function | for actions, which may wait for the operator's approval |
| `createImageHttpClient` | Function | for thumbnails |
| `createWebSocketClient` | Function | for the socket |
| `apiRunCatching` | Function | runs a request and returns a `Result` |
| `identifyDevice` | Function | adds the id and name headers every request carries |

## What's inside

| Where | What it holds |
|---|---|
| `network/HttpClientFactory.kt` | `createHttpClient`, `createActionHttpClient`, `createImageHttpClient`, `createWebSocketClient` (expect), and `apiRunCatching` |
| `network/HttpClientFactory.<platform>.kt` | the engine and timeouts per platform: OkHttp (Android, JVM), Darwin (iOS), Js (js), the default (wasmJs) |
| `network/DeviceIdentity.kt` | `identifyDevice(settings)`: the id and name headers every request carries; `encodeDeviceName` |

## Rules

- **Four clients, on purpose.** The action client has no request timeout (an approval prompt on the
  desktop can stay open for minutes); the image client has no content negotiation (Coil reads raw
  bytes) and a raised per-host cap; the socket client is the only one with WebSockets. A plugin on
  the wrong one fails as "thumbnails sometimes time out", not as an error.
- **Android clients skip the system HTTP proxy for local addresses** (`LanDirectProxySelector`): a
  proxy cannot reach the desktop and answers for it with a 502. Other hosts still use it.
- **Each call builds a new client**, and whoever asked for it closes it.
- **`apiRunCatching`, not `runCatching`, around a request**: it rethrows `CancellationException`.
- **The engines are this module's**: nothing else adds one to production code.
- **Device names are percent-encoded** (`encodeDeviceName`): OkHttp refuses a non-ASCII header
  outright. The desktop's `decodeDeviceName` undoes it; change both together.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the identity headers against a mock engine, the name encoding |
| `androidUnitTest` | which plugins each Android client installs, and that each closes cleanly |
