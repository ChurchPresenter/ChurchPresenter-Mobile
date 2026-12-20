# `:desktop-link`

The app's live link to the ChurchPresenter desktop: the WebSocket that carries its push events and
the phone's actions, the song and Bible endpoints, and the error handling every request shares.

**Layer:** engine

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `ServerEventService` | Class | the one WebSocket: `listen`, the push events as flows, `sendAction` |
| `WsSender` | Interface | what a service sends its actions through |
| `SongService` | Class | the desktop's songs; `SongReader` is the part that only reads |
| `BibleService` | Class | the desktop's Bible; `BibleReader` is the part that only reads |
| `DictionaryBible` | Interface | the books and chapters a reference filter needs |
| `DesktopRequests` | Class | one Go Live and one Add to schedule on its way at a time |
| `ensureSuccess` | Function | a failed response as an `ApiException` |
| `toFriendlyNetworkMessage` | Function | an exception in words the operator can act on; `recordNetworkError` reports it if it is worth reporting |

## What's inside

| Where | What it holds |
|---|---|
| `network/ServerEventService.kt` | `ServerEventService` (the `/ws` connection: connect, reconnect, the push events as flows, `sendAction`), the `WsSender` interface every service sends through, `WsMessageType`, `liveSlideOf` |
| `network/ApiResponse.kt` | `HttpResponse.ensureSuccess`: a non-2xx response becomes an `ApiException` carrying the desktop's reason |
| `network/NetworkErrorMapper.kt` | `toFriendlyNetworkMessage`, `recordNetworkError`, `isServerNotReady`, `isUnusableAddress`, `shouldReportAsNonFatal` |
| `network/BibleService.kt`, `BibleReader.kt` | the desktop's `/api/bible` endpoints, and the Bible's actions over the socket |
| `viewmodel/DictionaryBible.kt` | the part of `BibleService` the dictionary's reference filter reads |
| `viewmodel/DesktopRequests.kt` | `DesktopRequests`: one Go Live and one Add to schedule on its way at a time, and when to say it is waiting |

## Rules

- **Services send through `WsSender`, not `ServerEventService`.** In standalone they are handed
  another one, which serves the same actions on the device.
- **An action waiting for the desktop operator's approval can wait two minutes.** Do not shorten
  `sendAction`'s approval timeout to make a test or a spinner faster; the tests run on virtual time.
- **A refusal is not retried; a broken send is, on a fresh session, up to three times.** A
  fire-and-forget send gives up after five seconds.
- **Only an unexpected failure is reported.** A first connect that fails for a reason the operator
  can fix (wrong address, Wi-Fi off) is logged, not sent to crash reporting.
- **The friendly messages are what the operator reads.** Keep each mapping covered in
  `NetworkErrorMapperTest`.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the session on virtual time against a fake socket (`ServerEventServiceSessionTest`): sending, approvals, retries, every push event; the service's flows and settings (`ServerEventServiceTest`); `liveSlideOf`; `ensureSuccess` against a mock engine; every error mapping |
| `jvmTest` | `ServerEventServiceLiveTest`: the connect loop, reconnects and frame routing over a real socket to `FakeDesktop`, each test with a hard time budget |
