# `:detekt-rules`

The build's own detekt rules, copied from the ChurchPresenter desktop app so both repos fail on the
same things. On no classpath of the app.

**Layer:** foundation

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `LiveSafeRuleSetProvider` | Class | the `live-safe` rule set: `BlockingCallOnEventThread` |
| `UserTextRuleSetProvider` | Class | the `user-text` rule set: `HardcodedUserText` |

## What's inside

| Where | What it holds |
|---|---|
| `BlockingCallOnEventThread.kt` | file, network, decode and sleep calls inside a composable, which runs on the main thread |
| `LiveSafeAllowlist.kt` | reading `config/architecture/live-safe-allowed.txt`, found in the nearest directory above the file being linted |
| `HardcodedUserText.kt` | a string literal handed to `Text`, or to a `contentDescription`, `placeholder`, `supportingText` or `tooltip` argument |
| `LiveSafeRuleSetProvider.kt`, `UserTextRuleSetProvider.kt` | the two rule sets, registered in `META-INF/services` |
| `resources/config/config.yml` | the rules' defaults, so detekt's config validation knows their keys |

## Rules

- **detekt runs this jar beside its own, older Kotlin standard library.** The module compiles
  against Kotlin API 2.2 so a newer library call fails here, not inside a detekt run.
- **The rule reads names, not types**: there is no type resolution in this build's detekt. Keep a
  new name specific enough that it rarely means something else; a false hit costs an allowlist line.
- **Which modules it checks is `includes:` in `config/detekt/detekt.yml`**, not code here.
- detekt's class loader outlives a build in the Gradle daemon, so anything cached across files is
  keyed on what it read (the allowlist is cached on its path, size and time).
- **Never add a line to the allowlist without asking.**
- **Change a rule in the desktop repo first, then copy it here.** The desktop's `ThemeTokensOnly` is
  left out on purpose.

## Tests

| Source set | What it covers |
|---|---|
| `test` | each rule on small snippets, and reading the allowlist |

`./gradlew :detekt-rules:test :detekt-rules:detekt`. The module lints itself with its own jar.
