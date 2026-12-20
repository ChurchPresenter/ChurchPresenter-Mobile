# Agent Notes — `:desktop-media`

The **Media** tab: a control surface for the video or sound the desktop is playing, and the way to send
it a network URL or a file from the phone. Nothing is played on the phone. It is the desktop's `:media`,
named here for whose media it controls. The repo-wide rules in `../AGENT.md` and `../CODING_STANDARDS.md`
still apply; this file adds what is particular to this module.

**The phone's own videos, photos and music are not here.** Those screens need the app's
`StandaloneEngine`, so they are still in the app.

## What lives here

| Where | Holds |
|---|---|
| `ui/MediaScreen.kt` | the screen the app opens, for a phone and a tablet. Start here |
| `ui/MediaPlayerPane.kt` | what acts on media already loaded: artwork, seek bar, transport, volume |
| `ui/MediaSendPane.kt` | what decides what plays next: URL or upload, Go Live, Add to Schedule |
| `ui/MediaFilePicker.kt` + actuals | choosing a video or sound file on the phone |
| `ui/PhotosVideoPicker.kt` + actuals | the photo library, which only iOS keeps apart from its files |
| `viewmodel/MediaViewModel.kt` | the source, the upload, what is live, and the messages |
| `network/MediaCastService.kt` | the desktop's media upload and its WebSocket actions |
| `network/PickedMediaFile.kt` | a picked file that streams its bytes when sent |

The packages are the ones these files had in `:composeApp`, so moving them changed no import.
Keep them.

## Rules

- **Feature layer: depends on foundation and engine modules only.** Never on the app or another
  feature.
- **Never hold a picked file in memory.** A video is larger than an Android heap; `PickedMediaFile`
  writes it to the request in chunks.
- **The desktop owns the playback state.** Controls send a command and wait for the desktop to echo
  the new state; nothing here guesses it.
- **The player's pieces are public for the app's own player.** `LocalMediaScreen` builds its
  transport from `MediaTwoPane`, `MediaArtwork`, `MediaSeekBar`, `MediaTransportRow`, `MediaVolume`,
  `CircleControl` and `formatTime`. A change to one shows on both screens.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the view model, the service and what it sends |
| `jvmTest` | the screen (it composes, so it needs Skia) |
| `androidUnitTest` | the Android file picker, through a real composition and MockK fakes |
| `jvmTest`, `screenshot` package | golden images, against `desktop-media/screenshots/`; only `:desktop-media:screenshotTest` runs them |

`testutil/`, `ui/UiHarness.kt`, `AndroidFakes` and `CompositionHarness` are copies of other modules';
change them together.

### Screenshots

`screenshot/Screenshots.kt` is a cut-down copy of the app's harness, framed the same way. The
goldens are Linux images: re-record them on CI as the root `AGENT.md` describes, and take this
module's set from the `desktop-media-screenshots-linux` artifact. Never commit a Mac `-Precord`.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Desktop media`
row in `.github/ci/plan_ci.py`.
