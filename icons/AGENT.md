# `:icons`

The app's icons, as vector drawable XML, and only the ones the app uses.

**Layer:** foundation

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `IconsRes` | Object | `vectorResource(IconsRes.drawable.ic_settings)` |
| `icons.R` | Object | Android: the few icons the system itself reads |

## What's inside

| Where | What it holds |
|---|---|
| `src/commonMain/composeResources/drawable/` | every icon the app draws, one XML each |
| `src/androidMain/res/drawable/` | the icons of the home-screen shortcuts, the splash and notifications |

## Rules

- **Names**: `ic_<name>` for filled, `ic_<name>_outlined` for outlined.
- **To add one**, drop its vector XML into `composeResources/drawable/` (Android Studio: New →
  Vector Asset, or a Material Symbols download). Delete an icon with its last use.
- **Mirroring in right-to-left layouts** is the XML's `android:autoMirrored`, not code.

## Tests

None: there is no code here.
