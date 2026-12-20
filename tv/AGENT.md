# Agent Notes — `:tv`

ChurchPresenter **on a TV**: the app a television runs instead of the phone's, what it plays as a signage
screen, and how phones, computers and TVs find each other. The repo-wide rules in `../AGENT.md` and
`../CODING_STANDARDS.md` still apply; this file adds what is particular to this module.

Signage is one page of this app, not a module of its own, so the two never have to depend on each other.
The schedule it runs on, shared with the desktop and the Raspberry Pi player, is `:signage-core`.

## What lives here

| Where | Holds |
|---|---|
| `ui/tv/TvApp.kt` | `TvApp`, with the listener, and `TvPages`, which page is up. Start here |
| `ui/tv/TvLiveScreen.kt` | what a phone or a computer is showing |
| `ui/tv/TvOutputPicker.kt` | which of a computer's outputs to show |
| `ui/tv/SignageMode.kt`, `SignageCards.kt` | signage on the screen; it plays on Android only |
| `signage/` (Android) | the signage player: its connection, its files, its schedule and its previews |
| `tv/LiveStream.kt`, `tv/DesktopFrames.kt` | following a phone's slides and a computer's pictures |
| `tv/ScreenDiscovery.kt` | finding screens and being found (`ServiceFinder`, `PhoneAdvert`, `TvControlServer`) |
| `tv/TvControl.kt` | what a phone says to a TV |
| `ui/standalone/TvPicker.kt`, `viewmodel/TvPickerViewModel.kt` | the phone's list of TVs, in Settings → Display |

The packages are the ones these files had in `:composeApp`, so moving them changed no import. Keep them.

**Still in the app:** `TvBootReceiver`, which opens the app's activity and is named in its manifest, and the
choice in `MainActivity` between this app and the phone's. The manifest permissions are the app's too.

## Rules

- **Feature layer: depends on foundation and engine modules only.** Never on the app or another feature.
- **The app draws the slides.** It hands in `slideOutput`, its own output screen, so a TV matches the phone's
  preview. Do not draw a slide here.
- **The version and the build kind are handed in** (`appVersion`, `isDebugBuild`): only the app knows them.
- **The last slide or picture stays up when the source drops.** A few seconds stale beats a black room.
- **Back always goes one step out**, and leaving something on purpose forgets it, so a restart does not
  jump back in.
- **A change to signage's wire types is made in `:signage-core`'s home first**; see its `README.md`.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the streams, addresses, requests and the picker's view model |
| `jvmTest` | the screens (they compose, so they need Skia), and the streams over real sockets |
| `androidUnitTest` | signage, discovery, the TV's listener, and whole screens on Android |

- **`ui/ComposedTv.kt` composes an Android screen on the plain JVM**: every effect runs and nothing is drawn.
  Use it for what is Android's own (`SignageMode`, Back, discovery), and say what is on screen with `texts()`
  and `tags()`.
- **Shared code is measured on the JVM run only.** An Android test proves that shared code works but does not
  raise its coverage; that needs a test in `jvmTest` or `commonTest`.
- **A test named `…LiveTest` uses a real socket**, so it runs in real time under a hard budget.

`testutil/` and `ui/UiHarness.kt` are copies of other modules'; change them together.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `TV` row in
`.github/ci/plan_ci.py`.
