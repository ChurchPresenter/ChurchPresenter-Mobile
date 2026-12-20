# Agent Notes — `:songs`

The **Songs** tab: the list, the open song and putting it on screen. Named after the desktop's
`:songs`. The repo-wide rules in `../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds
what is particular to this module.

**Not the Library tab.** Writing, importing and deleting the phone's own songs is `:song-library`; what
it stores is `:local-content`.

## What lives here

| Where | Holds |
|---|---|
| `ui/SongsScreen.kt` | `SongsTable`, the tab: one pane on a phone, two on a tablet, and its messages. Start here |
| `ui/SongsListScreen.kt` | search, the songbook filter and the songs |
| `ui/SongDetailSheet.kt`, `ui/SongNotes.kt` | the open song: verse cards, chords, notes and cues |
| `viewmodel/SongsViewModel.kt` | the tab's state, and every action on the song |
| `network/SongCatalog.kt` | where songs come from: the desktop, or this device in standalone |

The packages are the ones these files had in `:composeApp`, so moving them changed no import.
Keep them.

## Rules

- **Feature layer: depends on foundation and engine modules only.** Never on the app or another
  feature. The app opens a song here through the pending title and songbook, and is told what is open
  through `onDetailChanged`.
- **Actions go through the `WsSender` handed in**, which is the app's `ProjectionRouter`. Never the raw
  socket: standalone would then talk to a desktop that is not there.
- **Never answer an action with success it did not have.** Adding to the schedule is offered only
  where there is an order to add to.
- **Read the mode on each call.** The operator switches it in Settings without a restart.
- **A library song keeps its own deck.** It goes through `SlideDeckBuilder.fromLocalSong`, which keeps
  the typed sections, their labels and the copyright footer.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the view model, the catalog and the verse-card labels |
| `jvmTest` | the screens (they compose, so they need Skia), and the desktop's pushes over a real socket |
| `jvmTest`, `screenshot` package | golden images, against `songs/screenshots/`; only `:songs:screenshotTest` runs them |

`songs-two-pane__right-to-left` stays in the app, whose navigation rail is in the picture.

`testutil/` and `ui/UiHarness.kt` are copies of other modules'; change them together.

### Screenshots

`screenshot/Screenshots.kt` is a cut-down copy of the app's harness, framed the same way. The
goldens are Linux images: re-record them on CI as the root `AGENT.md` describes, and take this
module's set from the `songs-screenshots-linux` artifact. Never commit a Mac `-Precord`.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Songs`
row in `.github/ci/plan_ci.py`.
