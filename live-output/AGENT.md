# `:live-output`

What the room sees in standalone mode: the slide as it is drawn on a screen, and the two ways it
gets there, an external display or the web page this phone serves.

**Layer:** output

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `StandaloneOutputScreen` | Composable | the slide, filling whatever it is given |
| `WebPageSink` | Class | the web page as an output |
| `createExternalDisplaySink` | Function | a TV on a cable, Cast or AirPlay as an output; null where there is none |
| `createCastSink` | Function | Android and iOS: a TV with Google Cast that opens the web page itself; null in a build with no Cast app ID. `chooseCastTv` and `stopCasting` beside it |
| `OutputVideoView` | Composable | a video as the hall sees it |
| `rememberCameraAccess` | Composable | asking for the camera; `cameraFeedSupported` says whether there is one to show |
| `ExternalDisplayScenes` | Object | iOS: where Swift hands over each external screen |
| `CastTvs`, `CastTv` | Object, interface | iOS: where Swift hands over Google's Cast library and says what became of the TV |

## What's inside

| Where | What it holds |
|---|---|
| `ui/standalone/StandaloneOutputScreen.kt` | the slide, filling whatever it is given: the hall screen, the live bar's preview, a look's preview |
| `ui/standalone/Output*.kt`, `SlideTransitions.kt` | its parts: clock, alignment, canvas frame, web and video views |
| `ui/standalone/Camera*.kt`, `SurfaceStack.kt` | the camera behind the words (Android only) |
| `present/sink/WebPageSink.kt`, `DisplayServer.kt` | the web page as an output, over a server a test can replace |
| `present/LocalWebServer.kt` + actuals | the server itself; Android and iOS share one in `mobileMain` |
| `present/WebAssets.kt` | the page's files, read from `composeResources/files/present/` |
| `present/RangeRequest.kt`, `PortAllocator.kt`, `NetworkInfo.kt` | byte ranges, choosing a port, this phone's address |
| `present/sink/ExternalDisplaySink.kt` + actuals | a TV on a cable, Cast or AirPlay |
| `present/sink/CastSink.kt` + actuals | a TV with Google Cast, sent each slide as a message; the page it opens is in `cast-receiver/` |
| `present/sink/CastTvSink.kt` | the same for iOS, over a `CastTv` that Swift provides |
| `ExternalDisplayScenes` (iOS) | where `iOSApp.swift` hands over each external screen |

## Rules

- **The page starts nothing else.** `WebPageSink` says where it is served (`onPortBound`,
  `onBaseUrl`, null once it stops), and the caller acts on it.
- **The page needs no internet.** A hall's Wi-Fi often has none.
  `scripts/check_display_assets_offline.sh` fails on a remote reference, and on geometry that
  differs from `StandaloneOutputScreen`: a change to one is a change to both.
- **An output never raises UI of its own and never takes focus.** It is on the wall.
- **A failed attach says why** on the output's row and leaves the other outputs running.
- **Never hold a video in memory**: it is served a range at a time.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the web page's output over `FakeDisplayServer`, ports, byte ranges, the page's files |
| `androidUnitTest` | the real server over a real socket, the external display, the video player, the camera |
| `jvmTest` | the slide as drawn |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `output` |

- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :live-output:screenshotTest` checks them, and `-Precord`
  rewrites them; "Screenshot tests" in the root `AGENT.md` has the rules.
