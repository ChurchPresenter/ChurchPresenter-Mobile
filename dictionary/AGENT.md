# `:dictionary`

The Strong's dictionary: searching it, narrowing it to a Bible reference, and putting an entry on
the screen or in the schedule. The data is on the desktop; every search is a request.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `DictionaryScreen` | Composable | the whole tool. `pendingQuery` opens it on an entry tapped in the schedule |

## What's inside

| Where | What it holds |
|---|---|
| `network/DictionaryService.kt` | the desktop's `/api/dictionary` endpoints, and the project and schedule actions over the socket |
| `viewmodel/DictionaryViewModel.kt` | the search, the reference filter, the open entry and what was sent |
| `ui/DictionaryScreen.kt` | the tab, which owns its view model: the search, the filters, the list and the entry sheet |

## Rules

- **Books and chapters come through `DictionaryBible`**, handed in.
- **An entry tapped in the schedule arrives as `pendingQuery`.** The screen takes it and calls
  `onPendingQueryTaken`.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the service against a mock desktop, the view model, and which words of a definition are links |
| `jvmTest` | the list, the reference filter, the entry sheet and the whole tab |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `dictionary`, `dictionary-entry` |

- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :dictionary:screenshotTest` checks them. The committed images are recorded
  on CI, never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.
