# Agent Notes — `:slides`

The **Pictures** and **Presentation** tabs: the desktop's open picture folder and its decks, put on
screen, scheduled, or sent up from the phone. Named after the desktop's `:slides`. The repo-wide rules
in `../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what is particular to this
module.

**Photos shown without a desktop are not here.** Those are the standalone screens, still in the app.

## What lives here

| Where | Holds |
|---|---|
| `ui/PicturesScreen.kt`, `ui/PresentationScreen.kt` | the two screens the app opens. Start here |
| `ui/PresentationFilePicker.kt` + actuals, `ui/PickedFile.kt` | choosing a deck on the phone; photos come from `:shared-ui`'s `PhotoPickerLauncher` |
| `ui/ImageHeaders.kt` | the headers a thumbnail request needs |
| `viewmodel/PicturesViewModel.kt`, `PresentationsViewModel.kt` | the folder and the decks, what is selected and live, uploads |
| `network/PicturesService.kt`, `PresentationService.kt` | the desktop's `/api/pictures` and `/api/presentations`, and the WebSocket actions |
| `network/DataUriUploadBody.kt` | an upload written to the wire in chunks |

The packages are the ones these files had in `:composeApp`, so moving them changed no import.
Keep them.

## Rules

- **Feature layer: depends on foundation and engine modules only.** Never on the app or another
  feature.
- **Uploads off means no picker.** With `canUploadFiles` false the picker is never composed, so the
  system sheet cannot open by any timing.
- **Never build an upload as a string.** An 18 MB deck ran phones out of memory; `DataUriUploadBody`
  streams it. Photos are read one at a time for the same reason.
- **Thumbnails need the API key too.** They bypass the services, so they take `apiImageHeaders`.
- **One request of a kind at a time**, through `:desktop-link`'s `DesktopRequests`: the desktop may be
  asking its operator.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the view models, the services and what they send |
| `jvmTest` | the screens (they compose, so they need Skia); `FakePictureDesktop` and `FakeDeckDesktop` stand in for the desktop |
| `androidUnitTest` | the Android deck picker, through a real composition and MockK fakes |
| `jvmTest`, `screenshot` package | golden images, against `slides/screenshots/`; only `:slides:screenshotTest` runs them |

`testutil/`, `ui/UiHarness.kt`, `AndroidFakes` and `CompositionHarness` are copies of other modules';
change them together.

### Screenshots

`screenshot/Screenshots.kt` is a cut-down copy of the app's harness, framed the same way. The
goldens are Linux images: re-record them on CI as the root `AGENT.md` describes, and take this
module's set from the `slides-screenshots-linux` artifact. Never commit a Mac `-Precord`.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Slides`
row in `.github/ci/plan_ci.py`.
