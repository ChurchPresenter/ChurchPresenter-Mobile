# `:screenshot-fonts`

The fonts every screenshot test draws its text in, so a golden is the same picture on any Mac.

**Layer:** foundation

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `PinnedFonts` | Composable | draws its content's text in the bundled fonts |

## What's inside

| Where | What it holds |
|---|---|
| `PinnedFonts.kt` | `PinnedFonts`, and the bundled faces under the platform's own font names |
| `ComposeFontCollection.java` | a Compose font resolver that looks in the bundled faces first |
| `resources/fonts/` | DejaVu Sans, Serif and Sans Mono, regular and bold, with their license |

## Rules

- **Handwriting is DejaVu Sans.** There is no bundled cursive font, so a golden cannot show that choice.
- **For tests only.** A module depends on it from `jvmTest`, never from code the app ships.
- **`ComposeFontCollection` stays in Java.** It calls classes Compose marks `internal`, which the Kotlin
  compiler refuses.
- **Changing a font changes every golden.** Record every module in the same PR.

## Tests

| Source set | What it covers |
|---|---|
| `test` | text is drawn in the bundled fonts, in a dialog too, and a missing or unreadable font file is named |
