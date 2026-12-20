# `:theme`

The app's design tokens, and the `AppTheme` that provides them. The values come from the Foundations
page of the "ChurchPresenter Mobile Components" design canvas.

**Layer:** foundation

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `AppTheme` | Composable | wraps the app and provides every token, light or dark |
| `AppTheme.colors` | Value | the tokens: also `shapes`, `radius`, `typography`, `spacing`, `sizes` and `elevation` |
| `appColorsFor` | Function | the palette of a mode that is not the current one |

## What's inside

| Where | What it holds |
|---|---|
| `DesignTokens.kt` | `AppColors`, light and dark, read as `AppTheme.colors` |
| `Shapes.kt` | `AppRadius` (Dp) and `AppShapes` (Shape), read as `AppTheme.radius`, `AppTheme.shapes` |
| `AppTypography.kt` | `AppTypography`, and its mapping onto Material's `Typography`, read as `AppTheme.typography` |
| `Spacing.kt` | `AppSpacing`, `AppSizes`, read as `AppTheme.spacing`, `AppTheme.sizes` |
| `AppElevation.kt` | `AppElevation`: shadow `Dp` per level, plus the dark-mode hairline, read as `AppTheme.elevation` |
| `AppTheme.kt` | the `AppTheme` composable (provides everything, plus Material's scheme) and the `AppTheme` object (the only way to read a token) |

## Rules

- 🔢 **Name a token by its value**, not by its role or by a size letter: `spacing08`, `radius12`,
  `size72`, `level2`. NEVER `xs`/`m`/`xl` and NEVER `tabBar`/`fab`. The role goes in the KDoc
  ("Bottom tab bar, before the system gesture inset is added").
- 🌓 **Every color has a light AND a dark value.** A role that is the same in both still gets written
  out in both palettes.
- ♿ **Check contrast before you add a color**: text 4.5:1 on the surface it sits on, icons and
  borders 3:1. Write the ratio in the KDoc, as the design does. Disabled colors are exempt and
  solid, never see-through.
- 📏 **Keep the scales short.** Before you add a step, check whether the nearest existing one will
  do. A new step needs a reason from the design, not one call site.
- 🧱 **Compose and Material only.** A value that needs app state is not a token.
- 🎨 **Material follows the tokens.** When a token changes, change its counterpart in
  `LightColorScheme`, `DarkColorScheme` or `toMaterial()` too.
  `ColorSchemeTest.eachSchemeAgreesWithTheAppPaletteForItsMode` catches the two drifting apart.
- 📘 **When a design board changes**, update the value here and the KDoc that names the design token,
  in the same change.
- 🚫 **No components here**: values, and the theme that provides them.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | token values and invariants |
| `jvmTest` | tests that compose `AppTheme`, which needs Skia |
| `androidUnitTest` | detecting the system's light or dark setting |

A new token gets a test for what it promises: a name that matches its value, a scale that runs in
order, both palettes defined. Test the invariant, never the hex code.
