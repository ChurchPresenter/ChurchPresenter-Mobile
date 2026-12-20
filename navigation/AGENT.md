# Agent Notes — `:navigation`

**How the operator gets from screen to screen**: the tabs, the More launcher and the mode badge. Which tab is
open, and what is behind it, is the app's (`composeApp/.../shell/`). The repo-wide rules in `../AGENT.md` and
`../CODING_STANDARDS.md` still apply; this file adds what is particular to this module.

## What lives here

| Where (`ui/`) | Holds |
|---|---|
| `BottomTabBar.kt`, `NavRail.kt` | the tabs, along the bottom of a phone and down the side of a tablet |
| `TabSpec.kt` | each tab's label and icon, the one list both draw from |
| `MoreScreen.kt` | the More launcher, its two-pane form on a tablet, and each tool's header title |
| `ModeBadge.kt` | which mode the app is in, beside the settings gear |

The package is the one these files had before they moved, so moving them changed no import. Keep it.

## Rules

- **Nothing here knows what a tab or a tool opens.** A tap reports an `AppTab` or a `MoreDestination`, and the
  open tool is a slot (`MoreTwoPane`'s `tool`), so this module never depends on a feature.
- **Which tabs and tools a mode has is `:core-models`'** (`AppTab.forMode`, `MoreDestination.forMode`). Draw the
  list that is passed in, in its order.
- **A new tab needs a `TabSpec`**; without one both strips leave it out. A new tool needs a tile in `MoreScreen`
  and a title in `moreDestinationTitle`.
- **A platform feature reaches More through `LocalUseAsScreen`**, set by the platform's host; null means no tile.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | how many tiles fit across |
| `jvmTest` | the strips, the launcher and the badge; `screenshot/` holds their goldens |

`ui/UiHarness.kt` and `screenshot/Screenshots.kt` are copies of the app's; change them together. More with the
dictionary open is still the app's golden (`TabletLayoutScreenshotTest`), as it draws another feature. The
goldens are recorded on Linux by the Tests workflow (`../AGENT.md`).

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Navigation` row in
`.github/ci/plan_ci.py`.
