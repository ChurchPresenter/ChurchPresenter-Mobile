# `:song-library`

The Library tab: the songs, notices and Bibles kept on this device, their editors, and the sheets
that copy content from a computer, share it and clear it.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `LibraryScreen` | Composable | the whole tab on a phone; `LibraryTwoPane` on a tablet |
| `SongEditorScreen` | Composable | the song editor |
| `AnnouncementEditorScreen` | Composable | the notice editor |
| `IncomingFiles` | Object | hands over a file another app opened with this one |

## What's inside

| Where | What it holds |
|---|---|
| `ui/library/LibraryScreen.kt` | the list, its chips and filters, and `LibraryTwoPane` for tablets. Start here |
| `ui/library/LibraryOverlays.kt` | which sheet or dialog is open over the list, and drawing it |
| `ui/library/SongEditor*.kt`, `AnnouncementEditorScreen.kt` | the song and notice editors |
| `ui/library/SyncSheet.kt`, `SongSyncSection.kt`, `BibleSyncSection.kt` | copying songs and Bibles from a computer |
| `ui/library/ShareSheet.kt`, `IncomingFiles.kt` | exporting, importing, and files another app handed over |
| `ui/library/ClearContentSheet.kt` | deleting what is stored |
| `viewmodel/` | one view model per screen or sheet |
| `network/BibleDownloadService.kt` | fetching a translation from the desktop |

## Rules

- **Two pieces are slots.** `LibraryScreen`'s `addressForm` is the form for the computer's address,
  and `SongEditorScreen`'s `output` draws a slide as the audience sees it.
- **Another tab opens the copy sheet through `SyncRequestHandler`**, never directly.
- **A copy never overwrites an operator's own edits**, and the result says how many were kept.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the view models and the download service |
| `jvmTest` | the screens |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: one folder per screen or component |

- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :song-library:screenshotTest` checks them. The committed images are
  recorded on CI, never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.
