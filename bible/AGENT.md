# Agent Notes — `:bible`

The **Bible** tab: the books, a chapter's verses and putting them on screen. Named as the phone's other
tabs are (`:songs`, `:calendar`). The repo-wide rules in `../AGENT.md` and `../CODING_STANDARDS.md` still
apply; this file adds what is particular to this module.

**The same thing is `:bible-tab` on the desktop**, whose own `:bible` is the loaded Bible file. Here
that file is read by `:bible-formats` and kept by `:local-content`. Finding and installing Bibles is
`:bible-library`.

## What lives here

| Where | Holds |
|---|---|
| `ui/BibleScreen.kt` | `BibleScreen`, the tab, and its book list. Start here |
| `ui/BibleLayouts.kt` | one level at a time on a phone, three panes on a tablet |
| `ui/BibleDetailScreen.kt` | an open book: the chapter grid and the verses |
| `viewmodel/BibleViewModel.kt` | the tab's state, and every action on the verses |
| `network/BibleCatalog.kt` | where the words come from: a Bible on this device, or the desktop |

`BibleService`, the desktop's endpoints, is in `:desktop-link`, because the dictionary reads it too.

The packages are the ones these files had in `:composeApp`, so moving them changed no import.
Keep them.

## Rules

- **Feature layer: depends on foundation and engine modules only.** Never on the app or another
  feature. The translation selector and the empty tab are `:bible-library`'s, so the app hands them in
  as `translationPicker` and `noBibles`.
- **A Bible on this device is read first, in both modes.** Songs do not work that way; `BibleCatalog`
  says why.
- **Actions go through the `WsSender` handed in**, which is the app's `ProjectionRouter`. Never the raw
  socket: standalone would then talk to a desktop that is not there.
- **Read the mode on each call.** The operator switches it in Settings without a restart.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the view model and the catalog |
| `jvmTest` | the screens (they compose, so they need Skia) |
| `jvmTest`, `screenshot` package | golden images, against `bible/screenshots/`; only `:bible:screenshotTest` runs them |

`testutil/` and `ui/UiHarness.kt` are copies of other modules'; change them together.

### Screenshots

`screenshot/Screenshots.kt` is a cut-down copy of the app's harness, framed the same way. The
goldens are Linux images: re-record them on CI as the root `AGENT.md` describes, and take this
module's set from the `bible-screenshots-linux` artifact. Never commit a Mac `-Precord`.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Bible`
row in `.github/ci/plan_ci.py`.
