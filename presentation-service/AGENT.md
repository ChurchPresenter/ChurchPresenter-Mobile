# `:presentation-service`

Keeping the phone serving while it presents: Android's foreground service with its two locks, the
notification that pictures the slide, and what the other platforms do instead.

**Layer:** output

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `PresentationKeepAlive` | Object | `start`, `stop`, and `show` on every slide change |

## What's inside

| Where | What it holds |
|---|---|
| `present/PresentationKeepAlive` | what the app calls: `start`, `stop`, and `show` on every slide change |
| `androidMain` `service/PresentationForegroundService.kt` | the service, the wake lock and the Wi-Fi lock |
| `androidMain` `service/PresentationNotification.kt`, `SlideArtLayout.kt` | the notification, and the slide drawn as its picture |
| `androidMain` `service/PresentationMediaSession.kt` | the system's media player it shows in, with Close |
| `androidMain` `service/LatestOnly.kt` | drawing off the main thread, newest slide only |
| `iosMain` | stops the screen locking, all iOS allows |
| `jvmMain`, `webMain` | nothing to keep awake |

## Rules

- **Never let a refused start crash the app.** Android refuses them from the background; losing the
  keep-alive is better than losing the phone mid-service. The service is deliberately not sticky,
  for the same reason.
- **Both locks or neither does its job**: without the Wi-Fi one a locked phone drops the TV
  mid-song.
- **Never draw the slide on the main thread.** Doing it on every slide change froze the app
  (`LatestOnly`).
- **Nothing is posted once the service has stopped**: an ongoing notification cannot be swiped away.
- **The picture follows the renderer the room sees.** Its sizes are `SlideScale`'s, not its own.
- Tapping the notification opens the app's launch intent, so this module does not know the app's
  activity.
- **The app's `AndroidManifest.xml` names `PresentationForegroundService`.** Renaming or moving the
  class means changing the entry too.

## Tests

| Source set | What it covers |
|---|---|
| `androidUnitTest` | the service, the locks, the notification and the player, with MockK in place of the framework's final classes |
| `jvmTest` | the empty version |

`SDK_INT` is 0 on the unit-test JVM, so the branches for Android 8 and 10 and later are not run: try
a change to them on a phone.
