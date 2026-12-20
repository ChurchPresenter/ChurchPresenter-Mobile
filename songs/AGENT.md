# `:songs`

The Songs tab: the list, the open song and putting it on screen.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `SongsTable` | Composable | the whole tab, one pane or two |
| `SongsViewModel` | Class | its state, for the caller that keeps it across a change of tab |
| `SongCatalog` | Class | where songs come from: the desktop, or this device in standalone |

## What's inside

| Where | What it holds |
|---|---|
| `ui/SongsScreen.kt` | `SongsTable`, the tab: one pane on a phone, two on a tablet, and its messages. Start here |
| `ui/SongsListScreen.kt` | search, the songbook filter and the songs |
| `ui/SongDetailSheet.kt`, `ui/SongNotes.kt` | the open song: verse cards, chords, notes and cues |
| `viewmodel/SongsViewModel.kt` | the tab's state, and every action on the song |
| `network/SongCatalog.kt` | where songs come from: the desktop, or this device in standalone |

## Rules

- **A song is opened from outside through the pending title and songbook**, and what is open is
  reported through `onDetailChanged`.
- **Actions go through the `WsSender` handed in**, never the raw socket: standalone would then talk
  to a desktop that is not there.
- **Never answer an action with success it did not have.** Adding to the schedule is offered only
  where there is an order to add to.
- **Read the mode on each call.** The operator switches it in Settings without a restart.
- **A library song keeps its own deck.** It goes through `SlideDeckBuilder.fromLocalSong`, which
  keeps the typed sections, their labels and the copyright footer.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the view model, the catalog and the verse-card labels |
| `jvmTest` | the screens, and the desktop's pushes over a real socket |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `song-detail`, `songs-list`, `songs-tab`, `songs-two-pane` |

- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :songs:screenshotTest` checks them. The committed images are recorded on
  CI, never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.
