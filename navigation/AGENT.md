# `:navigation`

How the operator gets from screen to screen: the tabs, the More launcher and the mode badge.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `BottomTabBar` | Composable | the tabs on a phone |
| `NavRail` | Composable | the tabs on a tablet |
| `MoreScreen` | Composable | the More launcher |
| `MoreTwoPane` | Composable | the launcher with the open tool beside it |
| `moreDestinationTitle` | Composable | a tool's header title |
| `ModeBadge` | Composable | which mode the app is in |
| `LocalUseAsScreen` | Value | set by a platform that can turn this device into a screen; null means no tile |

## What's inside

| Where | What it holds |
|---|---|
| `BottomTabBar.kt`, `NavRail.kt` | the tabs, along the bottom of a phone and down the side of a tablet |
| `TabSpec.kt` | each tab's label and icon, the one list both draw from |
| `MoreScreen.kt` | the More launcher, its two-pane form on a tablet, and each tool's header title |
| `ModeBadge.kt` | which mode the app is in, beside the settings gear |

## Rules

- **Nothing here knows what a tab or a tool opens.** A tap reports an `AppTab` or a
  `MoreDestination`, and the open tool is a slot (`MoreTwoPane`'s `tool`).
- **Draw the list that is passed in, in its order.** Which tabs and tools a mode has is decided
  before they get here.
- **A new tab needs a `TabSpec`**; without one both strips leave it out. A new tool needs a tile in
  `MoreScreen` and a title in `moreDestinationTitle`.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | how many tiles fit across |
| `jvmTest` | the strips, the launcher and the badge |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `bottom-tab-bar`, `more`, `more-two-pane`, `nav-rail`, `shell-tablet` |

- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :navigation:screenshotTest` checks them. The committed images are recorded
  on CI, never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.
