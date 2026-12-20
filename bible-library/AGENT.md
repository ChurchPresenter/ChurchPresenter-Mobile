# Agent Notes — `:bible-library`

Getting, converting and managing the Bibles kept on this device: the online catalog, the installs, the
conversion of a Bible file, the list of what is installed, and the translation selector. The repo-wide
rules in `../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what is particular to
this module.

**Reading a Bible is not here.** The Bible tab, its books, chapters and verses, is `:bible`. Copying a
translation from a computer is `:song-library`'s copy sheet. The files themselves are stored by
`:local-content` and parsed by `:bible-formats`.

## What lives here

| Where | Holds |
|---|---|
| `ui/bibles/BiblesScreen.kt` | the overlay the app opens, and its phone pages. Start here |
| `ui/bibles/BiblesTablet.kt` | the same in three panes |
| `ui/bibles/BibleTabEntry.kt` | what the Bible tab shows of this: the selector, and the way to a first Bible |
| `ui/bibles/Catalog*.kt`, `LanguagePicker.kt` | the online catalog and its filters |
| `ui/bibles/Install*.kt`, `LicenceDialog.kt`, `ConvertAndInstalled.kt` | an install, its licence question, a conversion, the installed list |
| `bibleimport/catalog/` | reading the three online sources, caching them, downloading and installing |
| `viewmodel/` | the catalog's and the conversion's view models |

The packages are the ones these files had in `:composeApp`, so moving them changed no import.
Keep them.

## Rules

- **Feature layer: depends on foundation and engine modules only.** Never on the app or another
  feature. `BibleChoiceViewModel` is in `:local-content` because `:song-library` uses it too.
- **`BibleDownloads` is created by the app and outlives the screen**, so an install goes on after the
  screen is closed. Never create one inside a screen.
- **The copyright question stands in front of every install and conversion.** Do not add a way round it.
- **No web build downloads.** There the Bible tab offers copying from the desktop, through
  `SyncRequestHandler` and `TabNavigationHandler` (`:shared-ui`).
- **This module names no cryptography provider.** The app supplies one per platform; the tests bring
  the JDK's.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the catalog, the installer and the view models, on `FakeWebFetcher` |
| `jvmTest` | the screens (they compose, so they need Skia) |
| `jvmTest`, `screenshot` package | golden images, against `bible-library/screenshots/`; only `:bible-library:screenshotTest` runs them |

`testutil/` and `ui/UiHarness.kt` are copies of the app's; change them together.

### Screenshots

`screenshot/Screenshots.kt` is a cut-down copy of the app's harness, framed the same way. The
goldens are Linux images: re-record them on CI as the root `AGENT.md` describes, and take this
module's set from the `bible-library-screenshots-linux` artifact. Never commit a Mac `-Precord`.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Bible library`
row in `.github/ci/plan_ci.py`.
