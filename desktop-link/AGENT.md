# Agent Notes — `:desktop-link`

The app's live link to the ChurchPresenter desktop: the WebSocket that carries its push events and
the phone's actions, and the handling every request to the desktop shares — turning an HTTP
response into success or an `ApiException`, and an exception into words an operator can act on.
The repo-wide rules in `../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what
is particular to this module.

The desktop has no module like it (it is the server), so the name says what it holds.

## What lives here

| File | Holds |
|---|---|
| `network/ServerEventService.kt` | `ServerEventService` (the `/ws` connection: connect, reconnect, the push events as flows, `sendAction`), the `WsSender` interface every service sends through, `WsMessageType`, `liveSlideOf` |
| `network/ApiResponse.kt` | `HttpResponse.ensureSuccess`: a non-2xx response becomes an `ApiException` carrying the desktop's reason |
| `network/NetworkErrorMapper.kt` | `toFriendlyNetworkMessage`, `recordNetworkError`, `isServerNotReady`, `isUnusableAddress`, `shouldReportAsNonFatal` |
| `network/BibleService.kt`, `BibleReader.kt` | the desktop's `/api/bible` endpoints, and the Bible's actions over the socket |
| `viewmodel/DictionaryBible.kt` | the part of `BibleService` the dictionary's reference filter reads, so `:dictionary` need not know the rest |
| `viewmodel/DesktopRequests.kt` | `DesktopRequests`: one Go Live and one Add to schedule on its way at a time, and when to say it is waiting |

The packages are the ones these files had in `:composeApp`, so moving them changed no call site.
Keep them.

## Rules

- **Engine layer: depends on `:core-models`, `:settings`, `:diagnostics` and `:http-client`.**
  Not on the app, and never on a feature.
- **Services send through `WsSender`, not `ServerEventService`.** In standalone the app hands them
  a `ProjectionRouter` instead, which serves the same actions on the device; a service that took
  the concrete class would bypass it.
- **An action waiting for the desktop operator's approval can wait two minutes.** Do not shorten
  `sendAction`'s approval timeout to make a test or a spinner faster; the tests run on virtual time.
- **A refusal is not retried; a broken send is, on a fresh session, up to three times.** A
  fire-and-forget send gives up after five seconds.
- **Only an unexpected failure is reported.** A first connect that fails for a reason the operator
  can fix (wrong address, Wi-Fi off) is logged, not sent to crash reporting — see
  `isExpectedConnectivityError` in `:diagnostics`.
- **The friendly messages are what the operator reads.** Change one only with the screen that shows
  it in mind, and keep each mapping covered in `NetworkErrorMapperTest`.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the session on virtual time against a fake socket (`ServerEventServiceSessionTest`): sending, approvals, retries, every push event; the service's flows and settings (`ServerEventServiceTest`); `liveSlideOf`; `ensureSuccess` against a mock engine; every error mapping |
| `jvmTest` | `ServerEventServiceLiveTest`: the connect loop, reconnects and frame routing over a real socket to `FakeDesktop`, each test with a hard time budget |

`testutil/` holds copies of the app's `InMemorySettingsStorage`, `MockHttp` (`mockClient`) and
`FakeDesktop`; the app keeps its own for its screens' tests, so change both together.
Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the
`Desktop link` row in `.github/ci/plan_ci.py`.
