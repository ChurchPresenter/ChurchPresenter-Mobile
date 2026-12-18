# `:detekt-rules` — Agent Notes

Rules, structure and commands for this module only. The repo-wide rules are in the root `AGENT.md`.

## What it is

**The build's own detekt rules, copied from the ChurchPresenter desktop app's `:detekt-rules`** so
both repos fail on the same things. Change a rule there first, then copy it here, as with
`:signage-core`.

- `BlockingCallOnEventThread` (`live-safe`): file, network, decode and sleep calls inside a
  composable, which runs on the main thread. A call that must stay is a line of
  `config/architecture/live-safe-allowed.txt` — ask before adding one.
- `ThemeTokensOnly` (`theme-tokens`): a Material import, or a color, corner shape, corner radius,
  text size or font family literal. `:theme` and `:composables` are excluded in
  `config/detekt/detekt.yml`.
- `HardcodedUserText` (`user-text`): a string literal handed to `Text`, or to a
  `contentDescription`, `placeholder`, `supportingText` or `tooltip` argument.

A real Gradle module of this build, on no classpath of the app: `cp.detekt` (build-logic) hands its
jar to every module's detekt as a plugin, not transitively, and the module lints itself with its own
jar. Its layer is `foundation`.

## Layout

| Path | Owns |
|---|---|
| `BlockingCallOnEventThread.kt` | The rule: which call names block, which functions are composables, which lambdas leave the event thread |
| `LiveSafeAllowlist.kt` | Reading `config/architecture/live-safe-allowed.txt`, found in the nearest directory above the file being linted |
| `LiveSafeRuleSetProvider.kt` | The `live-safe` rule set, registered in `META-INF/services` |
| `HardcodedUserText.kt`, `UserTextRuleSetProvider.kt` | The rule and its `user-text` rule set |
| `resources/config/config.yml` | The rule set's defaults, so detekt's config validation knows its keys |

## Rules

- **detekt runs this jar beside its own, older Kotlin standard library.** The module compiles
  against Kotlin API 2.2 so a newer library call fails here, not inside a detekt run.
- **The rule reads names, not types**: there is no type resolution in this build's detekt. Keep a
  new name specific enough that it rarely means something else; a false hit costs an allowlist line.
- **Which modules it checks is `includes:` in `config/detekt/detekt.yml`**, not code here.
- detekt's class loader outlives a build in the Gradle daemon, so anything cached across files is
  keyed on what it read (the allowlist is cached on its path, size and time).
- **Never add a line to the allowlist without asking.**

## Commands

```bash
./gradlew :detekt-rules:test :detekt-rules:detekt
./gradlew :composeApp:detekt          # the rules on the app
```
