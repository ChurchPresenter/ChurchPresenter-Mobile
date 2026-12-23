# `:tv`

ChurchPresenter on a TV: the app a television runs instead of the phone's, what it plays as a
signage screen, and how phones, computers and TVs find each other.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `TvApp` | Composable | the whole app on a television. `slideOutput` draws the slide |
| `TvPicker` | Composable | the phone's list of TVs |
| `PhoneAdvert` | Object | lets a TV find this phone; start it with the port the phone serves on |
| `isTelevision` | Function | Android: whether this device is one |
| `parseAddress` | Function | a typed address |

## What's inside

| Where | What it holds |
|---|---|
| `ui/tv/TvApp.kt` | `TvApp`, with the listener, and `TvPages`, which page is up. Start here |
| `ui/tv/TvPageLayout.kt` | the pages' margins and scrolling, and whether they stack: a phone can be the screen too |
| `ui/tv/TvPageFrame.kt` | the header with a back button on every page when a phone is the screen |
| `ui/tv/TvLiveScreen.kt` | what a phone or a computer is showing |
| `ui/tv/TvSourcePicker.kt` | the computers and phones on the network, and typing an address |
| `ui/tv/TvOutputPicker.kt` | which of a computer's outputs to show |
| `ui/tv/SignageMode.kt`, `SignageCards.kt` | signage on the screen; it plays on Android only |
| `signage/` (Android) | the signage player: its connection, its files, its schedule and its previews |
| `tv/LiveStream.kt`, `tv/DesktopFrames.kt` | following a phone's slides and a computer's pictures |
| `tv/ScreenDiscovery.kt` | finding screens and being found (`ServiceFinder`, `PhoneAdvert`, `TvControlServer`) |
| `tv/TvControl.kt` | what a phone says to a TV |
| `ui/standalone/TvPicker.kt`, `viewmodel/TvPickerViewModel.kt` | the phone's list of TVs, in Settings → Display |

## Rules

- **The slide is a slot** (`slideOutput`), so a TV matches the phone's preview. Do not draw a slide
  here.
- **The version and the build kind are handed in** (`appVersion`, `isDebugBuild`).
- **The last slide or picture stays up when the source drops.** A few seconds stale beats a black
  room.
- **Back always goes one step out**, and leaving something on purpose forgets it, so a restart does
  not jump back in.
- **A phone used as the screen has a header with a back button on every page** (`onExit` is set); a
  television has none, since its remote has a Back key. Over a slide or signage it goes after a few
  seconds, and a touch brings it back.
- **Signage's wire types are a copy** shared with other players: they are not changed from here.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the streams, addresses, requests and the picker's view model |
| `jvmTest` | the screens, and the streams over real sockets |
| `androidUnitTest` | signage, discovery, the TV's listener, and whole screens on Android |

- `ui/ComposedTv.kt` composes an Android screen on the plain JVM: every effect runs and nothing is
  drawn. Use it for what is Android's own, and say what is on screen with `texts()` and `tags()`.
- An Android test does not raise the coverage of shared code; that needs a test in `jvmTest` or
  `commonTest`.
- A test named `…LiveTest` uses a real socket, so it runs in real time under a hard budget.
- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
  There are none yet.
