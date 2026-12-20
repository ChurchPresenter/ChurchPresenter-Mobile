# Agent Notes — `:shared-ui`

The app's own UI helpers that several screens share and that depend on nothing in `:composeApp`.
Named after the desktop's `:shared-ui`. The repo-wide rules in `../AGENT.md` and
`../CODING_STANDARDS.md` still apply; this file adds what is particular to this module.

## What lives here

| File | Holds |
|---|---|
| `ui/ScreenHeader.kt` | the app's header: `:composables`' `ScreenHeader` with the app's back/menu words, the settings gear and `LocalHeaderAccessory` (the live chip) |
| `ui/EmptyState.kt` | a screen with nothing on it yet, and the action to take |
| `ui/TopToastHost.kt` | where toasts appear: the top of the screen |
| `ui/ContentActionButtons.kt`, `ui/FabStack.kt` | the Go Live, schedule and select buttons on every content screen |
| `ui/ScrollbarModifier.kt` | `verticalScrollbar` for columns, lazy lists and grids |
| `ui/AdaptiveLayout.kt` | the phone/tablet breakpoints and every pane width |
| `ui/AppBackHandler.kt` + actuals | the system back gesture, where a platform has one |
| `ui/DocumentIO.kt` + actuals | open and save documents: text, binary, images |
| `ui/PhotoPickerLauncher.kt`, `PickedPhoto.kt` + actuals | the platform photo picker |
| `ui/NewBadges.kt` | which "new" badges to show, once per feature |
| `ui/library/SyncAge.kt` | how long ago the last sync was, for the library chip and the calendar |
| `ui/standalone/ColorField.kt`, `ColorPicking.kt` | reading a typed hex color, and picking one |
| `ui/UiTags.kt` | every test tag, named once for the screen and its test |
| `ui/UiConstants.kt` | the slide aspect ratio, the hex radix |
| `util/ActivityHolder.kt` (Android) | the activity on screen now, for what needs one outside a composable |

The packages are `com.church.presenter.churchpresentermobile.ui` and `.util`, the ones these files had in
`:composeApp`, so moving them changed no call site. Keep it.

## Rules

- **Foundation layer, like the desktop's.** It depends on `:composables`, `:icons`, `:strings`
  and `:settings` (all `api`: callers see the same `Res` and components), and `:diagnostics`.
  Never on `:composeApp` or a feature.
- **What belongs here:** code that two or more screens use and that needs nothing of the app's.
  A component any screen could use, with no app words or app data in it, belongs in
  `:composables` instead; a helper only one screen uses belongs with that screen.
- **Tags take plain values, not app types.** `UiTags` cannot see `:composeApp`, so a tag for an
  app type takes its name: `UiTags.settingsSection(section.name)`.
- **Known overlap:** `EmptyState` here and `:composables`' `feedback/EmptyState` do the same job.
  Every caller uses this one; moving them to the shared component is its own change.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | which "new" badges show, and that each shows once (`NewBadgesTest`) |
| `commonTest` | the breakpoints and pane widths (`AdaptiveLayoutTest`), the scrollbar thumb's size and position for columns, lists and grids (`ScrollbarThumbTest`), that no two test tags collide (`UiTagsTest`) |
| `jvmTest` | the header's buttons, the content screens' action buttons, the empty state's actions, the toast host (they compose, so they need the JVM's Skia surface); `UiHarness` is a copy of the app's helpers they use |
| `androidUnitTest` | the Android pickers, exporters, photo picker and back handler: their reads, size limits and error messages (`DocumentReadsTest`, `DocumentExportTest`, `PhotoPickerTest`), and the composables themselves through MockK fakes and a real Compose composition on the plain JVM (`CompositionHarness`) |

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the
`Shared UI` row in `.github/ci/plan_ci.py`.
