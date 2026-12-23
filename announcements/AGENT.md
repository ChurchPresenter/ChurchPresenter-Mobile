# `:announcements`

The Announcements tab: composing a notice or a timer, choosing how it looks, putting it on the
desktop's screen or in its schedule, and keeping a list of saved ones.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `AnnouncementsScreen` | Composable | the whole tab. `pendingItem` opens it on an announcement tapped in the schedule |

## What's inside

| Where | What it holds |
|---|---|
| `network/AnnouncementService.kt` | the project, schedule and clear actions over the socket |
| `viewmodel/AnnouncementsViewModel.kt` | the form, the saved announcements and what to tell the operator |
| `ui/AnnouncementsScreen.kt` | the tab, which owns its view model: the actions, the saved list, the color picker |
| `ui/AnnouncementFields.kt` | the controls of the form |
| `ui/AnnouncementColors.kt` | its color swatches |
| `ui/AnnouncementPreview.kt` | the preview card, and the caps label over each group |

## Rules

- **The timer runs on the desktop.** The phone sends the kind of timer and its numbers; the preview
  is a still.
- **An announcement tapped in the schedule arrives as `pendingItem`.** The tab loads it into the
  form and calls `onPendingItemTaken`; it never projects it by itself.
- **`preload` reads two generations of desktop**: the timer fields where they are sent, and the
  label's words and digits ("Timer 05:00", "Until 12:00:00") where they are not. Keep both.
- **The payload is a contract with the desktop** (`AnnouncementItemPayload`).

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the service and the view model |
| `jvmTest` | the tab |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `announcements` |

- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :announcements:screenshotTest` checks them. The committed images are
  recorded on CI, never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.
