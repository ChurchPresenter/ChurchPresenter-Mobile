# `:bible-library`

Getting, converting and managing the Bibles kept on this device: the online catalog, installs,
converting a Bible file, the list of what is installed, and the translation picker.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `BiblesScreen` | Composable | the full-screen overlay; `BiblesPage` says which page it opens on |
| `BibleTranslationPicker` | Composable | the translation picker for a Bible tab |
| `BibleTabEmpty` | Composable | what a Bible tab shows before there is a Bible |
| `BibleDownloads` | Class | installs in progress. Create one for the whole app |
| `BibleWebCatalog` | Class | the online list, kept for the session |

## What's inside

| Where | What it holds |
|---|---|
| `ui/bibles/BiblesScreen.kt` | the overlay the app opens, and its phone pages. Start here |
| `ui/bibles/BiblesTablet.kt` | the same in three panes |
| `ui/bibles/BibleTabEntry.kt` | what the Bible tab shows of this: the selector, and the way to a first Bible |
| `ui/bibles/Catalog*.kt`, `LanguagePicker.kt` | the online catalog and its filters |
| `ui/bibles/Install*.kt`, `LicenceDialog.kt`, `ConvertAndInstalled.kt` | an install, its licence question, a conversion, the installed list |
| `bibleimport/catalog/` | reading the three online sources, caching them, downloading and installing |
| `viewmodel/` | the catalog's and the conversion's view models |

## Rules

- **`BibleDownloads` outlives the screen**, so an install goes on after the screen is closed. Never
  create one inside a screen.
- **The copyright question stands in front of every install and conversion.** Do not add a way round
  it.
- **No web build downloads.** There the empty tab offers copying from the desktop instead.
- **This module names no cryptography provider**: whoever runs it supplies one. The tests bring the
  JDK's.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the catalog, the installer and the view models, on `FakeWebFetcher` |
| `jvmTest` | the screens |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `bible-catalog`, `bible-convert`, `bible-empty`, `bible-install`, `bible-installed`, `bible-licence`, `bible-selector`, `bible-tablet` |

- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :bible-library:screenshotTest` checks them. The committed images are
  recorded on CI, never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.
