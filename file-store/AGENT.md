# Agent Notes — `:file-store`

Where the app keeps whole documents on the device: the song library, canvases, the calendar,
downloaded Bibles and the song catalogue the calendar reads. The repo-wide rules in `../AGENT.md`
and `../CODING_STANDARDS.md` still apply; this file adds what is particular to this module.

The desktop has no module like it (it reads and writes files directly), so the name says what it
holds.

## What lives here

| File | Holds |
|---|---|
| `library/FileStore.kt` | `FileStore` (read, write, delete, list, size of whole documents) and `expect fun createFileStore()` |
| `library/FileStore.android.kt` | `AndroidFileStore`: a `library` folder in the app's private files; write-then-rename |
| `library/FileStore.ios.kt` | `IosFileStore`: a `library` folder in Documents, excluded from iCloud backup; atomic writes |
| `library/FileStore.js.kt`, `.wasmJs.kt` | `localStorage`, keys prefixed `cpm.lib.` |
| `library/FileStore.jvm.kt` | in memory: the JVM target is the test host and has nothing to persist |

The package is the one these files had in `:composeApp` (`…churchpresentermobile.library`), so
moving them changed no call site. Keep it.

## Rules

- **Engine layer: depends only on `:diagnostics`**, for `Logger` and, on Android, the application
  `Context` (`appContext()`). Not on `:settings`, not on the app.
- **Whole documents, not a database.** Why SQLDelight was rejected is in `FileStore`'s KDoc; read
  it before proposing one.
- **Writes are atomic on every platform that has files.** A phone killed mid-write during a
  service must leave the previous good file, never a truncated one. Keep the write-then-rename on
  Android and `atomically = true` on iOS.
- **Nothing here throws at a caller.** A failed read is `null`, a failed write is logged; the
  repositories above decide what a missing document means.
- **The test fake stays in the app.** `InMemoryFileStorage` (in `:composeApp`'s `testutil`, with
  `failWrites` and `corrupt`) is what the app's repository tests use to exercise recovery.

## Tests

| Source set | Covers |
|---|---|
| `jvmTest` | the `FileStore` contract against the JVM's in-memory store |
| `androidUnitTest` | `AndroidFileStore` against a real temporary directory; only `Context.filesDir` is faked (MockK) |

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the
`File store` row in `.github/ci/plan_ci.py`.
