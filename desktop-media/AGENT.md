# `:desktop-media`

The Media tab: a control surface for the video or sound the desktop is playing, and the way to send
it a network URL or a file from the phone.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `MediaScreen` | Composable | the whole tab |
| `MediaViewModel` | Class | its state, for the caller that keeps it across a change of tab |
| `MediaTwoPane` | Composable | the player beside another pane. With `MediaArtwork`, `MediaSeekBar`, `MediaTransportRow`, `MediaVolume` and `CircleControl`, for another player to be built from |
| `MediaFilePicker` | Composable | choosing a video or sound file; `PhotosVideoPicker` for the photo library |

## What's inside

| Where | What it holds |
|---|---|
| `ui/MediaScreen.kt` | the screen the app opens, for a phone and a tablet. Start here |
| `ui/MediaPlayerPane.kt` | what acts on media already loaded: picture, title, seek bar, transport, volume |
| `ui/MediaSendPane.kt` | what decides what plays next: URL or upload, Go Live, Add to Schedule |
| `ui/MediaFilePicker.kt` + actuals | choosing a video or sound file on the phone |
| `ui/PhotosVideoPicker.kt` + actuals | the photo library, which only iOS keeps apart from its files |
| `viewmodel/MediaViewModel.kt` | the source, the upload, what is live, and the messages |
| `viewmodel/UploadPreview.kt` | the uploaded video on this phone: its own player, then following the desktop |
| `network/MediaCastService.kt` | the desktop's media upload and its WebSocket actions |

## Rules

- **Never hold a picked file in memory.** A video is larger than an Android heap; it is written to
  the request in chunks.
- **The desktop owns the playback state.** Controls send a command and wait for the desktop to echo
  the new state; nothing here guesses it.
- **An uploaded video plays here too**, from the file on this phone: the desktop sends no picture back.
  The controls drive the video being shown: the preview until it is live, then the desktop, which
  the picture follows, muted. Anything else has no picture, and no box.
- **The video player is a slot** (`videoPlayer`).
- **The player's pieces are public**, and another screen is built from them: a change to one shows
  there too.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the view model, the service and what it sends |
| `jvmTest` | the screen |
| `androidUnitTest` | the Android file picker, through a real composition and MockK fakes |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `media`, `media-two-pane` |

- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :desktop-media:screenshotTest` checks them. The committed images are
  recorded on CI, never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.
