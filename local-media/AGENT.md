# `:local-media`

The phone's own media in standalone mode: the screens for the videos, photos and music kept on this
device, and for putting them on the wall.

**Layer:** integration

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `LocalMediaScreen` | Composable | the Media tab in standalone: the player and the videos |
| `LocalPhotosScreen` | Composable | photos, their slideshow and its music |

## What's inside

| Where | What it holds |
|---|---|
| `ui/standalone/LocalMediaScreen.kt`, `LocalVideo*.kt` | the Media tab: the player, the videos stored here, adding and deleting |
| `ui/standalone/LocalPhotosScreen.kt`, `SlideshowControls.kt` | photos picked for the service, and their slideshow |
| `ui/standalone/MusicSection.kt`, `AudioPicker.kt` + actuals | the playlist under the photos (Android plays it) |
| `viewmodel/LocalMediaViewModel`, `LocalPhotosViewModel`, `MusicViewModel` | turn taps into calls on the engine, the libraries and the transport |
| `viewmodel/SidewaysFixer.kt` | an upright or upside down video made one that every TV plays the right way up: as it is added, in the background, or with the button |
| `ui/standalone/VideoTags.kt`, `LocalPhotosTags.kt` | test tags |

## Rules

- **The player is built from the desktop player's pieces** (`MediaTwoPane`, `MediaTransportRow`…),
  so an operator who knows one knows the other.
- **Loading is browsing, not projecting.** Choosing a video fills the player; only Live reaches the
  hall.
- **Adding to the schedule is a callback** (`onAddToSchedule`), and a row tapped there comes back as
  `openVideoId`, which loads the video, or `openPhotoId`, which outlines the photo. Neither projects.
- **What plays outlives the screen.** `VideoLibrary`, `VideoTransport` and `StandaloneEngine` are
  passed in, so a clip keeps playing when the operator changes tab.
- **Never hold a picked file in memory**: it is copied in chunks.
- **Music gives way to words**: it fades when a song or verse goes up after it started.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the three view models, over fakes of the files and the player |
| `jvmTest` | the screens |
| `androidUnitTest` | the music picker |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `add-video`, `fix-sideways`, `local-media`, `local-media-tablet`, `local-photos` |

- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :local-media:screenshotTest` checks them, and `-Precord`
  rewrites them; "Screenshot tests" in the root `AGENT.md` has the rules.
