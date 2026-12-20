# Agent Notes — `:local-media`

**The phone's own media in standalone mode**: the videos, photos and music kept on this device, and the
screens that put them on the wall. The desktop's counterpart screens are `:desktop-media` and `:slides`. The
repo-wide rules in `../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what is particular
to this module.

## What lives here

| Where | Holds |
|---|---|
| `ui/standalone/LocalMediaScreen.kt`, `LocalVideo*.kt` | the Media tab: the player, the videos stored here, adding and deleting |
| `ui/standalone/LocalPhotosScreen.kt`, `SlideshowControls.kt` | photos picked for the service, and their slideshow |
| `ui/standalone/MusicSection.kt`, `AudioPicker.kt` + actuals | the playlist under the photos (Android plays it) |
| `viewmodel/LocalMediaViewModel`, `LocalPhotosViewModel`, `MusicViewModel` | turn taps into calls on the engine, the libraries and the transport |
| `ui/standalone/VideoTags.kt`, `LocalPhotosTags.kt` | test tags |

The packages are the ones these files had before they moved, so moving them changed no import. Keep them.

## Rules

- **Integration layer, because it joins two others**: the player is built from `:desktop-media`'s pieces, so an
  operator who knows one knows the other, and previews through `:live-output`'s `OutputVideoView`.
- **Loading is browsing, not projecting.** Choosing a video fills the player; only Live reaches the hall.
- **What plays outlives the screen.** `VideoLibrary`, `VideoTransport` and `StandaloneEngine` belong to the app
  and are passed in, so a clip keeps playing when the operator changes tab.
- **Never hold a picked file in memory**: it is copied in chunks (`PickedMediaFile` in `:media-engine`).
- **Music gives way to words**: it fades when a song or verse goes up after it started.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the three view models, over fakes of the files and the player |
| `jvmTest` | the screens; `screenshot/` holds their goldens |
| `androidUnitTest` | the music picker |

`StandaloneFixture.kt`, `ui/UiHarness.kt`, `screenshot/Screenshots.kt` and `pickers/CompositionHarness.kt` are
copies of the app's, cut down where less is used; change them together. The goldens are recorded on Linux by the
Tests workflow (`../AGENT.md`).

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Local media` row in
`.github/ci/plan_ci.py`.
