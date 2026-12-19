# Agent Notes — `:dictionary`

The Strong's dictionary: searching it, narrowing it to a Bible reference, and putting an entry on the
screen or in the schedule. Named after the desktop's `:dictionary` module. The repo-wide rules in
`../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what is particular to this
module.

The dictionary's data is on the desktop. Every search is a request; there is no copy on the phone.

## What lives here

| Where | Holds |
|---|---|
| `network/DictionaryService.kt` | the desktop's `/api/dictionary` endpoints, and the project and schedule actions over the socket |
| `viewmodel/DictionaryViewModel.kt` | the search, the reference filter, the open entry and what was sent |
| `viewmodel/DictionaryBible.kt` | the Bible the reference filter picks from |
| `ui/DictionaryScreen.kt` | the tab, which owns its view model: the search, the filters, the list and the entry sheet |

The packages are the ones these files had in `:composeApp`, so moving them changed no call site.
Keep them.

## Rules

- **Feature layer: depends on foundation and engine modules only.** Never on the app or another
  feature.
- **Books and chapters come through `DictionaryBible`.** The app's `BibleService` implements it and
  stays in `:composeApp`.
- **An entry tapped in the schedule arrives as `pendingQuery`.** The tab takes it and calls
  `onPendingQueryTaken`; the app never reaches into the view model.
- **The entry itself is `:core-models`' `StrongsEntry`**, and the test tags are `:shared-ui`'s
  `UiTags`.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the service against a mock desktop, the view model, and which words of a definition are links |
| `jvmTest` | the list, the reference filter, the entry sheet and the whole tab (they compose, so they need Skia) |
| `jvmTest`, `screenshot` package | golden images of every state, against `dictionary/screenshots/`; only `:dictionary:screenshotTest` runs them |

`testutil/` (except `FakeBible`) and `ui/UiHarness.kt` are copies of the app's; change them together.

### Screenshots

`screenshot/Screenshots.kt` is a cut-down copy of the app's harness, framed the same way. The
goldens are Linux images: re-record them on CI as the root `AGENT.md` describes, and take this
module's set from the `dictionary-screenshots-linux` artifact. Never commit a Mac `-Precord`.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Dictionary` row
in `.github/ci/plan_ci.py`.
