# Agent Notes — `:presentation-service`

**Keeping the phone serving while it presents**: Android's foreground service with its two locks, the
notification that pictures the slide, and what the other platforms do instead. The repo-wide rules in
`../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what is particular to this module.

## What lives here

| Where | Holds |
|---|---|
| `present/PresentationKeepAlive` | what the app calls: `start`, `stop`, and `show` on every slide change |
| `androidMain` `service/PresentationForegroundService.kt` | the service, the wake lock and the Wi-Fi lock |
| `androidMain` `service/PresentationNotification.kt`, `SlideArtLayout.kt` | the notification, and the slide drawn as its picture |
| `androidMain` `service/PresentationMediaSession.kt` | the system's media player it shows in, with Close |
| `androidMain` `service/LatestOnly.kt` | drawing off the main thread, newest slide only |
| `iosMain` | stops the screen locking, all iOS allows |
| `jvmMain`, `webMain` | nothing to keep awake |

**Still in the app:** the `<service>` entry and its permissions, in `AndroidManifest.xml`. The entry names the
class, so renaming or moving `PresentationForegroundService` means changing it there too. When to start and stop
is the app's as well (`shell/Presentation.kt`, `shell/PresentationLifecycle.kt`), and so are push notifications.

## Rules

- **Never let a refused start crash the app.** Android refuses them from the background; losing the keep-alive
  is better than losing the phone mid-service. The service is deliberately not sticky, for the same reason.
- **Both locks or neither does its job**: without the Wi-Fi one a locked phone drops the TV mid-song.
- **Never draw the slide on the main thread.** Doing it on every slide change froze the app (`LatestOnly`).
- **Nothing is posted once the service has stopped**: an ongoing notification cannot be swiped away.
- **The picture follows the renderer the room sees.** Its sizes are `:core-models`' `SlideScale`, not its own.
- Tapping the notification opens the app's launch intent, so this module does not know the app's activity.

## Tests

`androidUnitTest` covers the service, the locks, the notification and the player, with MockK in place of the
framework's final classes; `jvmTest` covers the empty version. `testutil/RecordingContext.kt` is cut down from
the app's. `SDK_INT` is 0 there, so the branches for Android 8 and 10 and later are not run: try a change to
them on a phone.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Presentation service` row in
`.github/ci/plan_ci.py`.
