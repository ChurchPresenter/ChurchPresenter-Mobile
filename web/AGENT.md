# `:web`

The Web tool: typing a page's address, putting it on the desktop's screen or in its schedule, and
keeping a list of saved pages. Nothing is browsed on the phone.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `WebScreen` | Composable | the whole tool. `pendingUrl` opens it on a page tapped in the schedule |

## What's inside

| Where | What it holds |
|---|---|
| `network/WebService.kt` | the project, schedule and clear actions over the socket |
| `viewmodel/WebViewModel.kt` | the address, the saved pages, what is live and what to tell the operator |
| `ui/WebScreen.kt` | the tab, which owns its view model |

## Rules

- **A web page tapped in the schedule arrives as `pendingUrl`.** The address is filled in and
  `onPendingUrlTaken` called; the page is never projected by itself.
- **Saved pages are `AppSettings.savedBookmarksJson`.**
- **The preview card is a drawing** with the page's host in it, not the page.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the service and the view model |
| `jvmTest` | the tab |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `web` |

- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :web:screenshotTest` checks them. The committed images are recorded on CI,
  never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.
