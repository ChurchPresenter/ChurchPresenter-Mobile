# `:media-engine`

The phone's own photos, videos and music: copying them in, keeping them between launches, and
reading them back for a screen. No UI.

**Layer:** engine

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `PhotoLibrary` | Class | the photos picked for the service |
| `VideoLibrary` | Class | the videos copied in |
| `MusicLibrary` | Class | the slideshow's playlist |
| `PhotoSource` | Interface | where an output loads a photo from; `VideoSource` for a video |
| `LocalVideoFiles` | Object | from a served address back to the file |
| `createPhotoFiles` | Function | storage for photos on this platform; `createVideoFiles`, `createMusicFiles` and `createAudioOutput` beside it |
| `downscaleImage` | Function | a camera photo shrunk to the largest screen |
| `PickedMediaFile` | Class | a picked file that streams its bytes when read, and what plays it here (`MediaPreview`) |
| `videoPreviewOf` | Function | Android and iOS: what a player on this phone needs for a picked video |

## What's inside

| Where | What it holds |
|---|---|
| `present/PhotoLibrary.kt` | the photos picked, and where an output loads one from |
| `present/VideoLibrary.kt` | the videos copied in, their list, and the `VideoFiles` they are stored through |
| `present/StandVideoUp.android.kt` | Android: an upright video rewritten as a wide one, which every TV plays the right way up |
| `present/MusicLibrary.kt` | the slideshow's playlist |
| `present/PhotoFiles.kt`, `VideoPlatform.kt`, `MusicPlatform.kt` + actuals | storage, video details and audio playing, by platform |
| `present/ImageDownscale.kt` + actuals | shrinking a camera photo to the largest screen |
| `present/LocalVideoFiles.kt` | from a served address back to the file, for a player on this phone |
| `network/PickedMediaFile.kt` | a picked file that streams its bytes when read |

## Rules

- **Never hold a video in memory.** It is copied in chunks and read a range at a time: one is larger
  than an Android heap, and a TV asks for the part it needs.
- **A failed import leaves nothing behind**: no listed video, no partial file. A failed conversion
  (`standUp`) leaves the video as it was.
- **A picture that cannot be shrunk is used as it came.** Slow beats a blank slide.
- **A platform with nowhere to keep media returns null** from `createVideoFiles()` and the rest, and
  the screens say so. Only Android and iOS have storage, and only Android plays music.
- **`mobileMain` is the code Android and iOS share.** The build file declares it.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the three libraries, over files in memory |
| `androidUnitTest` | the files themselves in a temporary folder, video details, shrinking and the audio player |
| `jvmTest` | a decoded picture's size (it needs Skia), and a platform with no media at all |
