# `:file-store`

Where the app keeps whole documents on the device.

**Layer:** engine

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `createFileStore` | Function | this platform's store |
| `FileStore` | Interface | read, write, delete, list and size of whole documents |

## What's inside

| Where | What it holds |
|---|---|
| `library/FileStore.kt` | `FileStore` (read, write, delete, list, size of whole documents) and `expect fun createFileStore()` |
| `library/FileStore.android.kt` | `AndroidFileStore`: a `library` folder in the app's private files; write-then-rename |
| `library/FileStore.ios.kt` | `IosFileStore`: a `library` folder in Documents, excluded from iCloud backup; atomic writes |
| `library/FileStore.js.kt`, `.wasmJs.kt` | `localStorage`, keys prefixed `cpm.lib.` |
| `library/FileStore.jvm.kt` | in memory: the JVM target is the test host and has nothing to persist |

## Rules

- **Whole documents, not a database.** Why SQLDelight was rejected is in `FileStore`'s KDoc; read it
  before proposing one.
- **Writes are atomic on every platform that has files.** A phone killed mid-write during a service
  must leave the previous good file, never a truncated one. Keep the write-then-rename on Android
  and `atomically = true` on iOS.
- **Nothing here throws at a caller.** A failed read is `null`, a failed write is logged.

## Tests

| Source set | What it covers |
|---|---|
| `jvmTest` | the `FileStore` contract against the JVM's in-memory store |
| `androidUnitTest` | `AndroidFileStore` against a real temporary directory; only `Context.filesDir` is faked (MockK) |
