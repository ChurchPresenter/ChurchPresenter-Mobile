# Agent Notes — `:web`

The Web tab: typing a page's address, putting it on the desktop's screen or in its schedule, and
keeping a list of saved pages. Named after the desktop's `:web` module. The repo-wide rules in
`../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what is particular to this
module.

Nothing is browsed on the phone. The preview card is a drawing with the page's host in it; the
desktop is what opens the page.

## What lives here

| Where | Holds |
|---|---|
| `network/WebService.kt` | the project, schedule and clear actions over the socket |
| `viewmodel/WebViewModel.kt` | the address, the saved pages, what is live and what to tell the operator |
| `ui/WebScreen.kt` | the tab, which owns its view model |

The packages are the ones these files had in `:composeApp`, so moving them changed no call site.
Keep them.

## Rules

- **Feature layer: depends on foundation and engine modules only.** Never on the app or another
  feature.
- **`normalizeUrl` and `domainOf` are in `:core-models`** (`model/WebAddress.kt`), because Media
  needs them too.
- **A web page tapped in the schedule arrives as `pendingUrl`.** The tab fills the address in and
  calls `onPendingUrlTaken`; it never projects the page by itself.
- **Saved pages are `AppSettings.savedBookmarksJson`**, and the test tags are `:shared-ui`'s
  `UiTags`.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the service and the view model |
| `jvmTest` | the tab (it composes, so it needs Skia) |
| `jvmTest`, `screenshot` package | golden images, against `web/screenshots/`; only `:web:screenshotTest` runs them |

`testutil/` and `ui/UiHarness.kt` are copies of the app's; change them together.

### Screenshots

`screenshot/Screenshots.kt` is a cut-down copy of the app's harness, framed the same way. The
goldens are Linux images: re-record them on CI as the root `AGENT.md` describes, and take this
module's set from the `web-screenshots-linux` artifact. Never commit a Mac `-Precord`.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Web` row in
`.github/ci/plan_ci.py`.
