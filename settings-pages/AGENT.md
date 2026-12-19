# Agent Notes — `:settings-pages`

The settings sheet: its menu, every page behind it, and the Tutorials & blog page. What the choices
*are* and where they are kept is `:settings`; the desktop's module for the same screens is
`:app-settings`. The repo-wide rules in `../AGENT.md` and `../CODING_STANDARDS.md` still apply; this
file adds what is particular to this module.

## What lives here

| Where | Holds |
|---|---|
| `ui/SettingsScreen.kt` | the sheet the app opens, its header, the mode-switch question, and `ServerStatusDialog`. Start here |
| `ui/SettingsSection.kt`, `ui/SettingsGroup.kt` | which pages exist in which mode, and how the menu groups them |
| `ui/SettingsMenu.kt` | the menu: a phone's first page, a tablet's left column |
| `ui/SettingsForm.kt` | `SettingsPage`, which draws one section, and the small pages |
| `ui/SettingsServerSection.kt`, `ui/ServerVerdict.kt` | the Server page, and what it says about the connection |
| `ui/SettingsAppearance.kt` | the Device and Appearance pages |
| `ui/LearnSection.kt`, `viewmodel/LearnViewModel.kt`, `network/LearnService.kt` | Tutorials & blog, read from the website |
| `ui/ServerStatusPhone.kt`, `ui/ServerStatusTablet.kt` | the body of `ServerStatusDialog` |
| `viewmodel/SettingsViewModel.kt` | the draft, its validation and saving it |

The packages are the ones these files had in `:composeApp`, so moving them changed no import.
Keep them.

## Rules

- **Integration layer: may depend on features, and only the app may depend on it.** It needs
  `:setup` for the connection check (`StatusViewModel`).
- **What only the app has is passed in**: its version and whether it is a debug build, the Display
  page (`displayPage`), the TVs on the network (`tvPicker`), and the camera (`LocalQrScanner`).
- **The menu never names a page that draws nothing.** `settingsSections` decides from the mode; a new
  page is a `SettingsSection`, a branch in `SettingsPage` and a test in `SettingsSectionTest`.
- **The status shown belongs to the address it was checked against.** Save rechecks, and Check status
  asks the address typed in the fields, not the saved one.
- **The theme and telemetry apply at once**; everything else waits for Save.
- **Nothing opens `ServerStatusDialog` or the TVs page today.** The redesign took both out of the app.
  They are kept, with their tests, until that is decided.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the view models, which sections each mode has, the verdict on a connection |
| `jvmTest` | the sheet and its pages (they compose, so they need Skia). `SettingsHarness` opens the sheet with a desktop that answers, refuses or is not there |
| `jvmTest`, `screenshot` package | golden images, against `settings-pages/screenshots/`; only `:settings-pages:screenshotTest` runs them |

The Display page's two goldens are in the app, which builds that page.
`testutil/` and `ui/UiHarness.kt` are copies of the app's; change them together.

### Screenshots

`screenshot/Screenshots.kt` is a cut-down copy of the app's harness, framed the same way. The
goldens are Linux images: re-record them on CI as the root `AGENT.md` describes, and take this
module's set from the `settings-pages-screenshots-linux` artifact. Never commit a Mac `-Precord`.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Settings pages`
row in `.github/ci/plan_ci.py`.
