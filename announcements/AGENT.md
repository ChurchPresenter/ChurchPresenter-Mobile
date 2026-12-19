# Agent Notes — `:announcements`

The Announcements tab: composing a notice or a timer, choosing how it looks, putting it on the
desktop's screen or in its schedule, and keeping a list of saved ones. Named after the desktop's
`:announcements` module. The repo-wide rules in `../AGENT.md` and `../CODING_STANDARDS.md` still
apply; this file adds what is particular to this module.

This tab drives the desktop. The announcements kept on the device for standalone mode are the
library's and stay in `:composeApp` (`ui/library/AnnouncementEditorScreen.kt`).

## What lives here

| Where | Holds |
|---|---|
| `network/AnnouncementService.kt` | the project, schedule and clear actions over the socket |
| `viewmodel/AnnouncementsViewModel.kt` | the form, the saved announcements and what to tell the operator |
| `ui/AnnouncementsScreen.kt` | the tab, which owns its view model: the actions, the saved list, the color picker |
| `ui/AnnouncementFields.kt` | the controls of the form |
| `ui/AnnouncementPreview.kt` | the preview card, and the caps label over each group |

The packages are the ones these files had in `:composeApp`, so moving them changed no call site.
Keep them.

## Rules

- **Feature layer: depends on foundation and engine modules only.** Never on the app or another
  feature.
- **The timer runs on the desktop.** The phone sends the kind of timer and its numbers; the preview
  is a still.
- **An announcement tapped in the schedule arrives as `pendingItem`.** The tab loads it into the
  form and calls `onPendingItemTaken`; it never projects it by itself.
- **`preload` reads two generations of desktop**: the timer fields where they are sent, and the
  label's words and digits ("Timer 05:00", "Until 12:00:00") where they are not. Keep both.
- **The payload is `:core-models`' `AnnouncementItemPayload`**, a contract with the desktop, and the
  test tags are `:shared-ui`'s `UiTags`.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the service and the view model |
| `jvmTest` | the tab (it composes, so it needs Skia) |
| `jvmTest`, `screenshot` package | golden images, against `announcements/screenshots/`; only `:announcements:screenshotTest` runs them |

`testutil/` and `ui/UiHarness.kt` are copies of the app's; change them together.

### Screenshots

`screenshot/Screenshots.kt` is a cut-down copy of the app's harness, framed the same way. The
goldens are Linux images: re-record them on CI as the root `AGENT.md` describes, and take this
module's set from the `announcements-screenshots-linux` artifact. Never commit a Mac `-Precord`.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Announcements`
row in `.github/ci/plan_ci.py`.
