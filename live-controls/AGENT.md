# `:live-controls`

What the operator holds in standalone mode: the live bar, the look of the slides, the screens they
go to, and the announcements put up from this phone.

**Layer:** integration

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `LiveBar` | Composable | the bar over the tabs; `LiveChip` when it is folded |
| `DisplaySettingsPage` | Composable | Settings → Display |
| `LocalNoticesScreen` | Composable | the Announcements tab in standalone |
| `StandaloneViewModel` | Class | turns taps into calls on the engine |
| `StandaloneTags` | Object | the test tags, for tests that show these controls |

## What's inside

| Where | What it holds |
|---|---|
| `ui/standalone/LiveBar.kt`, `LiveControls.kt` | the bar over the tabs, its chip when folded, and the full live view |
| `ui/standalone/DisplaySettingsPage.kt` | Settings → Display: the looks, the backdrop and the screens |
| `ui/standalone/LookSheet.kt`, `LookPresets.kt` | editing a look; the strip of built-in and saved ones |
| `ui/standalone/OutputTargets.kt` | the screens and their state, the address to type, how to mirror this phone |
| `ui/standalone/OutputWays.kt` | the same where the phone can cast: one button for the TV, and every other way a line that opens |
| `ui/standalone/CameraControls.kt` | what goes over the camera, and showing it full screen |
| `ui/standalone/LocalNoticesScreen.kt` | the Announcements tab |
| `viewmodel/StandaloneViewModel`, `LocalNoticesViewModel` | turn taps into calls on the engine; keep the saved looks |
| `ui/QrCodeImage.kt` | the address as a QR code |
| `ui/standalone/StandaloneTags.kt` | test tags |

## Rules

- **Previews are drawn by the same composable as the hall's screen** (`StandaloneOutputScreen`), so
  they cannot differ from the wall.
- **The engine is the one truth.** `StandaloneEngine` and `SinkRegistry` are passed in; nothing here
  keeps its own copy of what is live.
- **A look is written straight through**: it travels inside every slide, so one edit reaches every
  screen.
- **A look whose photo or video is gone leaves the backdrop alone** rather than blanking the hall.
- **What a platform offers is a parameter with the platform's answer as its default**
  (`OutputTargetsContent`), so what an iPhone is told can be tested on the JVM.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the two view models, the saved looks, section labels |
| `jvmTest` | the controls |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `display-settings`, `live-bar`, `live-chip`, `local-notices`, `look-sheet`, `other-ways`, `output-targets`, `qr-code` |

- `StandaloneHarness.kt` is the full copy of the standalone test harness; the others are cut down
  from it.
- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :live-controls:screenshotTest` checks them, and `-Precord`
  rewrites them; "Screenshot tests" in the root `AGENT.md` has the rules.
