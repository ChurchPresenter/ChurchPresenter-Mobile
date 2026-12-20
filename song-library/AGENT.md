# Agent Notes — `:song-library`

The Library tab: the content kept on this device, the editors for it, and the sheets that copy it
from a computer, share it and clear it. The repo-wide rules in `../AGENT.md` and
`../CODING_STANDARDS.md` still apply; this file adds what is particular to this module.

**It covers notices and Bibles too, not only songs.** The desktop's `:songlibrary` is something else: a
separate window with a different job. The content itself is stored by
`:local-content`; this module is its screens.

## What lives here

| Where | Holds |
|---|---|
| `ui/library/LibraryScreen.kt` | the list, its chips and filters, and `LibraryTwoPane` for tablets. Start here |
| `ui/library/LibraryOverlays.kt` | which sheet or dialog is open over the list, and drawing it |
| `ui/library/SongEditor*.kt`, `AnnouncementEditorScreen.kt` | the song and notice editors |
| `ui/library/SyncSheet.kt`, `SongSyncSection.kt`, `BibleSyncSection.kt` | copying songs and Bibles from a computer |
| `ui/library/ShareSheet.kt`, `IncomingFiles.kt` | exporting, importing, and files another app handed over |
| `ui/library/ClearContentSheet.kt` | deleting what is stored |
| `viewmodel/` | one view model per screen or sheet. `BibleChoiceViewModel` is in `:local-content`, because `:bible-library` uses it too |
| `network/BibleDownloadService.kt` | fetching a translation from the desktop |

The packages are the ones these files had in `:composeApp`, so moving them changed no import.
Keep them.

## Rules

- **Feature layer: depends on foundation and engine modules only.** Never on the app or another
  feature.
- **Two pieces are slots the app fills.** `LibraryScreen`'s `addressForm` is `:setup`'s form for the
  computer's address, and `SongEditorScreen`'s `output` draws a slide as the audience screen does.
- **Another tab opens the copy sheet through `SyncRequestHandler`** (`:shared-ui`), never directly.
- **A copy never overwrites an operator's own edits.** The rules are in `:local-content`; the result
  says how many were kept, so keep saying it.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the view models and the download service |
| `jvmTest` | the screens (they compose, so they need Skia) |
| `jvmTest`, `screenshot` package | golden images, against `song-library/screenshots/`; only `:song-library:screenshotTest` runs them |

The app keeps what needs its slots: `SyncSheetAddressTest`, and the goldens of the song editor, the
copy sheet and the two-pane tablet layout.

`testutil/` and `ui/UiHarness.kt` are copies of the app's; change them together.

### Screenshots

`screenshot/Screenshots.kt` is a cut-down copy of the app's harness, framed the same way. The
goldens are Linux images: re-record them on CI as the root `AGENT.md` describes, and take this
module's set from the `song-library-screenshots-linux` artifact. Never commit a Mac `-Precord`.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Song library`
row in `.github/ci/plan_ci.py`.
