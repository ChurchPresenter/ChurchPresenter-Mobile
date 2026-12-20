# `:slides`

The Pictures and Presentation tabs: the desktop's open picture folder and its decks, put on screen,
scheduled, or sent up from the phone.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `PicturesScreen` | Composable | the desktop's pictures |
| `PicturesViewModel` | Class | its state, for the caller that keeps it across a change of tab |
| `PresentationScreen` | Composable | the desktop's decks |
| `PresentationsViewModel` | Class | its state, likewise |

## What's inside

| Where | What it holds |
|---|---|
| `ui/PicturesScreen.kt`, `ui/PresentationScreen.kt` | the two screens the app opens. Start here |
| `ui/PresentationFilePicker.kt` + actuals, `ui/PickedFile.kt` | choosing a deck on the phone |
| `ui/ImageHeaders.kt` | the headers a thumbnail request needs |
| `viewmodel/PicturesViewModel.kt`, `PresentationsViewModel.kt` | the folder and the decks, what is selected and live, uploads |
| `network/PicturesService.kt`, `PresentationService.kt` | the desktop's `/api/pictures` and `/api/presentations`, and the WebSocket actions |
| `network/DataUriUploadBody.kt` | an upload written to the wire in chunks |

## Rules

- **Uploads off means no picker.** With `canUploadFiles` false the picker is never composed, so the
  system sheet cannot open by any timing.
- **Never build an upload as a string.** An 18 MB deck ran phones out of memory; `DataUriUploadBody`
  streams it. Photos are read one at a time for the same reason.
- **Thumbnails need the API key too.** They bypass the services, so they take `apiImageHeaders`.
- **One request of a kind at a time** (`DesktopRequests`): the desktop may be asking its operator.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the view models, the services and what they send |
| `jvmTest` | the screens; `FakePictureDesktop` and `FakeDeckDesktop` stand in for the desktop |
| `androidUnitTest` | the Android deck picker, through a real composition and MockK fakes |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `pictures`, `presentations` |

- `FakePictureDesktop` and `FakeDeckDesktop` stand in for the desktop.
- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :slides:screenshotTest` checks them. The committed images are recorded on
  CI, never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.
