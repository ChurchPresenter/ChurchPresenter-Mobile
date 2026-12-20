# `:bible`

The Bible tab: the books, a chapter's verses, and putting verses on screen.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `BibleScreen` | Composable | the whole tab |
| `BibleViewModel` | Class | its state, for the caller that keeps it across a change of tab |
| `BibleCatalog` | Class | where the words come from: a Bible on this device, or the desktop |

## What's inside

| Where | What it holds |
|---|---|
| `ui/BibleScreen.kt` | `BibleScreen`, the tab, and its book list. Start here |
| `ui/BibleLayouts.kt` | one level at a time on a phone, three panes on a tablet |
| `ui/BibleDetailScreen.kt` | an open book: the chapter grid and the verses |
| `viewmodel/BibleViewModel.kt` | the tab's state, and every action on the verses |
| `network/BibleCatalog.kt` | where the words come from: a Bible on this device, or the desktop |

## Rules

- **The translation picker and the empty tab are slots** (`translationPicker`, `noBibles`), filled
  by the caller.
- **A Bible on this device is read first, in both modes.** `BibleCatalog` says why.
- **Actions go through the `WsSender` handed in**, never the raw socket: standalone would then talk
  to a desktop that is not there.
- **Read the mode on each call.** The operator switches it in Settings without a restart.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the view model and the catalog |
| `jvmTest` | the screens |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `bible-books`, `bible-detail`, `bible-tab`, `bible-three-pane` |

- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :bible:screenshotTest` checks them. The committed images are recorded on
  CI, never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.
