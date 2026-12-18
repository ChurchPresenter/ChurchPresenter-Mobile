# Agent Notes — `:theme`

The app's design tokens and the `AppTheme` that provides them. The repo-wide rules in
`../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what is particular
to this module.

## What lives here

| File | Holds | Read as |
|---|---|---|
| `DesignTokens.kt` | `AppColors`, light and dark | `AppTheme.colors` |
| `Shapes.kt` | `AppRadius` (Dp) and `AppShapes` (Shape) | `AppTheme.radius`, `AppTheme.shapes` |
| `AppTypography.kt` | `AppTypography`, and its mapping onto Material's `Typography` | `AppTheme.typography` |
| `Spacing.kt` | `AppSpacing`, `AppSizes` | `AppTheme.spacing`, `AppTheme.sizes` |
| `AppElevation.kt` | `AppElevation`: shadow `Dp` per level, plus the dark-mode hairline | `AppTheme.elevation` |
| `AppTheme.kt` | the `AppTheme` composable (provides everything, plus Material's scheme) and the `AppTheme` object (the only way to read a token) | — |

The package is `com.church.presenter.churchpresentermobile.ui.theme`, the same as before
the module existed, so moving the files here changed no call site. Keep it that way.

`ThemeMode` (the user's light / dark / system choice), which `AppTheme` takes, is plain data and
lives in `:core-models` in this same package, so `:settings` can store it without depending on
Compose. This module depends on `:core-models` for it.

## Where the values come from

The **"ChurchPresenter Mobile Components"** design canvas, Foundations page: the Colors,
Corner radius, Typography, Spacing and sizing, and Elevation boards. Each board ends in a
settings table that is the source of truth. When a board changes, update the value here
and the KDoc that names the design token, in the same change.

## Rules

- 🔢 **Name a token by its value**, not by its role or by a size letter: `spacing08`,
  `radius12`, `size72`, `level2`. NEVER `xs`/`m`/`xl` and NEVER `tabBar`/`fab`. The
  role goes in the KDoc ("Bottom tab bar, before the system gesture inset is added").
- 🌓 **Every color has a light AND a dark value.** A role that is the same in both still
  gets written out in both palettes.
- ♿ **Check contrast before you add a color**: text 4.5:1 on the surface it sits on, icons
  and borders 3:1. Write the ratio in the KDoc, as the design does. Disabled colors are
  exempt and solid, never see-through.
- 📏 **Keep the scales short.** Before you add a step, check whether the nearest existing
  one will do. A new step needs a reason from the design, not one call site.
- 🧱 **Depend on nothing in the app.** This module sees Compose and Material only. No
  imports from `:composeApp`, `:strings` or `:icons`. A value that needs app state is
  not a token.
- 🚫 **No components here.** Buttons, fields and sheets belong in the composables module.
  This module holds values and the theme that provides them.
- 🎨 **Material follows the tokens.** `LightColorScheme`, `DarkColorScheme` and
  `toMaterial()` exist so stock Material components draw from the same palette. When a
  token changes, change its Material counterpart in `AppTheme.kt` too.
  `ColorSchemeTest.eachSchemeAgreesWithTheAppPaletteForItsMode` catches the two drifting apart.

## Tests

| Kind | Source set | Task |
|---|---|---|
| Token values and invariants | `commonTest` | `:theme:jvmTest`, `:theme:testDebugUnitTest` |
| Tests that compose `AppTheme` (need Skia) | `jvmTest` | `:theme:jvmTest` |
| System light/dark detection (Android `Configuration`) | `androidUnitTest` | `:theme:testDebugUnitTest` |

- ✅ A new token gets a test for what it promises: names that match values, a scale that
  runs in order, both palettes defined, no fully transparent color.
- ❌ Don't restate hex codes in tests. Test the invariant, not the number.
- 🚦 CI runs `:theme:jvmTest :theme:testDebugUnitTest` in the `commonTest (headless browser)`
  job and `:theme:detekt` in the `detekt` job.

## Static analysis

detekt runs on this module with the repo's ruleset and baseline. The baseline rule in
`../AGENT.md` applies unchanged: fix the finding, never add an entry.
`MatchingDeclarationName` means a file with a single top-level declaration is named
after it, which is why the files are `AppTypography.kt` and `AppElevation.kt`.
