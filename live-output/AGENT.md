# Agent Notes — `:live-output`

**What the room sees in standalone mode**: the slide as it is drawn on a screen, and the two ways it gets
there, an external display or the web page this phone serves. Named after the desktop's `:live-output`. The
repo-wide rules in `../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what is particular
to this module.

## What lives here

| Where | Holds |
|---|---|
| `ui/standalone/StandaloneOutputScreen.kt` | the slide, filling whatever it is given: the hall screen, the live bar's preview, a look's preview |
| `ui/standalone/Output*.kt`, `SlideTransitions.kt` | its parts: clock, alignment, canvas frame, web and video views |
| `ui/standalone/Camera*.kt`, `SurfaceStack.kt` | the camera behind the words (Android only) |
| `present/sink/WebPageSink.kt`, `DisplayServer.kt` | the web page as an output, over a server a test can replace |
| `present/LocalWebServer.kt` + actuals | the server itself; Android and iOS share one in `mobileMain` |
| `present/WebAssets.kt` | the page's files, read from `composeResources/files/present/` |
| `present/RangeRequest.kt`, `PortAllocator.kt`, `NetworkInfo.kt` | byte ranges, choosing a port, this phone's address |
| `present/sink/ExternalDisplaySink.kt` + actuals | a TV on a cable, Cast or AirPlay |
| `ExternalDisplayScenes` (iOS) | where `iOSApp.swift` hands over each external screen; the app exports this module for it |

The packages are the ones these files had before they moved, so moving them changed no import. Keep them.

## Rules

- **Output layer: depends on foundation and engine modules only**, never on a feature. So the page does not
  start the TV advert (`:tv`) or Android's foreground service itself: `WebPageSink` says where it is served
  (`onPortBound`, `onBaseUrl`, null once it stops) and `shell/Presentation.kt` in the app does both.
- **The page needs no internet.** A hall's Wi-Fi often has none. `scripts/check_display_assets_offline.sh`
  fails on a remote reference, and on geometry that differs from `StandaloneOutputScreen`: a change to one
  is a change to both.
- **An output never raises UI of its own and never takes focus.** It is on the wall.
- **A failed attach says why** on the output's row and leaves the other outputs running.
- **Never hold a video in memory**: it is served a range at a time.

What chooses and controls the output stays in the app: `LiveBar`, `LookSheet`, `OutputTargets`,
`DisplaySettingsPage`, `CameraControls`.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the web page's output over `FakeDisplayServer`, ports, byte ranges, the page's files |
| `androidUnitTest` | the real server over a real socket, the external display, the video player, the camera |
| `jvmTest` | the slide as drawn; `screenshot/` holds its goldens (`screenshots/output/`) |

The app's `PhoneToTvTest` joins this server to `:tv`. `pickers/CompositionHarness.kt`, `ui/UiHarness.kt` and
`screenshot/Screenshots.kt` are copies of the app's; change them together. The goldens are recorded on Linux
by the Tests workflow (`../AGENT.md`).

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Live output` row in
`.github/ci/plan_ci.py`.
