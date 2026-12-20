# Agent Notes — `:media-engine`

**The phone's own photos, videos and music**: copying them in, keeping them between launches, and reading
them back for a screen. No UI. Named after the desktop's `:media-engine`. The repo-wide rules in
`../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what is particular to this module.

`:desktop-media` is something else: the Media tab, which controls what the *desktop* plays.

## What lives here

| Where | Holds |
|---|---|
| `present/PhotoLibrary.kt` | the photos picked, and where an output loads one from |
| `present/VideoLibrary.kt` | the videos copied in, their list, and the `VideoFiles` they are stored through |
| `present/MusicLibrary.kt` | the slideshow's playlist |
| `present/PhotoFiles.kt`, `VideoPlatform.kt`, `MusicPlatform.kt` + actuals | storage, video details and audio playing, by platform |
| `present/ImageDownscale.kt` + actuals | shrinking a camera photo to the largest screen |
| `present/LocalVideoFiles.kt` | from a served address back to the file, for a player on this phone |
| `network/PickedMediaFile.kt` | a picked file that streams its bytes when read |

The packages are the ones these files had before they moved, so moving them changed no import. Keep them.

## Rules

- **Engine layer: depends on foundation and engine modules only.** The server that answers for a photo or
  a video is an output; it is handed a `PhotoSource` or a `VideoSource` and knows nothing else.
- **Never hold a video in memory.** It is copied in chunks and read a range at a time: one is larger than
  an Android heap, and a TV asks for the part it needs.
- **A failed import leaves nothing behind**: no listed video, no partial file.
- **A picture that cannot be shrunk is used as it came.** Slow beats a blank slide.
- **A platform with nowhere to keep media returns null** from `createVideoFiles()` and the rest, and the
  screens say so. Only Android and iOS have storage, and only Android plays music.

`mobileMain` is the code Android and iOS share; the build file declares it as the app's does.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the three libraries, over files in memory |
| `androidUnitTest` | the files themselves in a temporary folder, video details, shrinking and the audio player |
| `jvmTest` | a decoded picture's size (it needs Skia), and a platform with no media at all |

`testutil/` and `present/FakeVideoFiles.kt` are copies of other modules'; change them together.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Media engine` row in
`.github/ci/plan_ci.py`.
