# `:strings`

Every word the app shows, in every language it ships.

**Layer:** foundation

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `Res` | Object | `stringResource(Res.string.loading)` |
| `strings.R` | Object | Android: the few strings the system itself reads. Import it as `StringsR` |

## What's inside

| Where | What it holds |
|---|---|
| `src/commonMain/composeResources/values/strings.xml` | the English text, the source of the others |
| `src/commonMain/composeResources/values-*/strings.xml` | one translation each |
| `src/androidMain/res/values/strings.xml` | the launcher label, app shortcuts and notification channels |

## Rules

- **No user-facing text anywhere else.** A new string is added here first, then read through `Res`.
- **English first**: a key missing from a translation falls back to it.
- **Strings only.** Files and drawables do not belong here.

## Tests

None: there is no code here. The `translations.yml` workflow reports what a language is missing.
