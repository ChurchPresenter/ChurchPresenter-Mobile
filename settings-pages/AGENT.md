# `:settings-pages`

The settings sheet: its menu, every page behind it, and the Tutorials & blog page.

**Layer:** integration

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `SettingsScreen` | Composable | the whole sheet |
| `SettingsSection` | Class | the pages, for opening the sheet on one |

## What's inside

| Where | What it holds |
|---|---|
| `ui/SettingsScreen.kt` | the sheet the app opens and the mode-switch question. Start here |
| `ui/SettingsHeader.kt` | the bar over each page: the way back, its name, and Save or Done |
| `ui/SettingsSection.kt`, `ui/SettingsGroup.kt` | which pages exist in which mode, and how the menu groups them |
| `ui/SettingsMenu.kt` | the menu: a phone's first page, and what both menus share |
| `ui/SettingsMenuRows.kt` | what a menu row says, and the links that lead out of Settings |
| `ui/SettingsSectionList.kt` | the same menu as a tablet's left column |
| `ui/SettingsForm.kt` | `SettingsPage`, which draws one section, and the small pages |
| `ui/SettingsServerSection.kt`, `ui/ServerVerdict.kt` | the Server page, and what it says about the connection |
| `ui/SettingsAppearance.kt` | the Device and Appearance pages |
| `ui/LearnSection.kt`, `ui/LearnBlog.kt`, `viewmodel/LearnViewModel.kt`, `network/LearnService.kt` | Tutorials & blog, read from the website and searched on the device |
| `viewmodel/SettingsViewModel.kt` | the draft, its validation and saving it |

## Rules

- **What this module cannot know is passed in**: the version, whether it is a debug build, the
  Display page (`displayPage`) and the camera (`LocalQrScanner`).
- **The menu never names a page that draws nothing.** `settingsSections` decides from the mode; a
  new page is a `SettingsSection`, a branch in `SettingsPage` and a test in `SettingsSectionTest`.
- **"Contact us", "Rate the app" and "Join the beta" are links, not pages** (`menuLinks`): they lead out
  of Settings, in every mode. Rating is left out where there is no store, and the beta anywhere but
  iOS and Android, or until Remote Config's `feature_beta_link` turns it on.
- **The status shown belongs to the address it was checked against.** Save rechecks, and Check
  status asks the address typed in the fields, not the saved one.
- **The header's buttons stay on one line**, in every language and text size (`PhoneHeader`). The title gives way first.
- **The theme and telemetry apply at once**; everything else waits for Save.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the view models, which sections each mode has, the verdict on a connection |
| `jvmTest` | the sheet and its pages. `SettingsHarness` opens the sheet with a desktop that answers, refuses or is not there |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `learn`, `settings`, `settings-header`, `settings-tablet` |

- `SettingsHarness` opens the sheet with a desktop that answers, refuses or is not there.
- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :settings-pages:screenshotTest` checks them. The committed images are
  recorded on CI, never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.
