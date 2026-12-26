# `:shared-ui`

UI helpers that several screens share and that need the app's words or settings.

**Layer:** foundation

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `ScreenHeader` | Composable | the app's header, with back, menu and the settings gear |
| `EmptyState` | Composable | a screen with nothing on it yet |
| `BottomToastHost` | Composable | where toasts appear |
| `ContentActionButtons` | Composable | Go Live, schedule and select on a content screen |
| `addToScheduleWithToast` | Composable | adds to the schedule on this phone, and says so in a toast |
| `AppBackHandler` | Composable | the system back gesture |
| `TextDocumentPicker` | Composable | opening a file; the other pickers and the exporters are beside it |
| `PhotoPickerLauncher` | Composable | the photo picker |
| `ScrollingChips` | Composable | a line of chips that shows when there are more to scroll to |
| `verticalScrollbar` | Function | a scrollbar for a column, list or grid |
| `LocalQrScanner` | Value | the camera scanner, provided from outside |
| `UiTags` | Object | the test tags |
| `TabNavigationHandler` | Object | asks for a tab from outside the shell; `SyncRequestHandler` asks for the copy sheet |
| `ActivityHolder` | Object | Android: the activity on screen now |

## What's inside

| Where | What it holds |
|---|---|
| `ui/ScreenHeader.kt` | the app's header: the shared bar with the app's back and menu words, the settings gear and `LocalHeaderAccessory` (the live chip) |
| `ui/EmptyState.kt` | a screen with nothing on it yet, and the action to take |
| `ui/BottomToastHost.kt` | where toasts appear: the bottom of the screen, beside the floating buttons where there are any |
| `ui/ContentActionButtons.kt`, `ui/FabStack.kt` | the Go Live, schedule and select buttons on every content screen |
| `ui/AddToSchedule.kt` | adding to the schedule on this phone, with its toast |
| `ui/ScrollingChips.kt` | a line of chips, fading out under an arrow where there are more |
| `ui/ScrollbarModifier.kt` | `verticalScrollbar` for columns, lazy lists and grids |
| `ui/AdaptiveLayout.kt` | the phone/tablet breakpoints and every pane width |
| `ui/AppBackHandler.kt` + actuals | the system back gesture, where a platform has one |
| `ui/DocumentIO.kt` + actuals | open and save documents: text, binary, images |
| `ui/PickedFileReader.kt` | reading what the iOS pickers hand back, off the main thread; shared code so its tests run in CI |
| `ui/PhotoPickerLauncher.kt`, `PickedPhoto.kt` + actuals | the platform photo picker |
| `ui/NewBadges.kt` | which "new" badges to show, once per feature |
| `ui/library/SyncAge.kt` | how long ago the last sync was, for the library chip and the calendar |
| `ui/standalone/ColorField.kt`, `ColorPicking.kt` | reading a typed hex color, and picking one |
| `ui/UiTags.kt` | every test tag, named once for the screen and its test |
| `ui/UiConstants.kt` | the slide aspect ratio, the hex radix |
| `util/ActivityHolder.kt` (Android) | the activity on screen now, for what needs one outside a composable |

## Rules

- **What belongs here**: code that two or more screens use. A component with no app words or data in
  it is a shared component instead; a helper only one screen uses stays with that screen.
- **Tags take plain values, not feature types**: `UiTags.settingsSection(section.name)`.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | which "new" badges show, and that each shows once; the breakpoints and pane widths; the scrollbar thumb; that no two test tags collide; reading picked files off the main thread, and what is said when one cannot be read |
| `jvmTest` | the header, the action buttons, the empty state and the toast host |
| `androidUnitTest` | the Android pickers, exporters, photo picker and back handler: their reads, size limits and error messages |

**Every composable here gets its screenshot tests in this module, one for each state it can be in:**
loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply. There are
none yet.
