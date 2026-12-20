# `:composables`

The app's shared components, from the "ChurchPresenter Mobile Components" design canvas.

**Layer:** foundation

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `StandardButton` | Composable | the button, in three hierarchies; `IconButton`, `SegmentedButton` and `FloatingActionButton` beside it |
| `TextField` | Composable | every text input; `SearchField`, `PasswordField` and `ColorField` are its variants |
| `AlertDialog` | Composable | a question or a short form; `FullScreenDialog` and `ColorPickerDialog` beside it |
| `BottomSheet` | Composable | a sheet with a `body` slot |
| `Menu` | Composable | a menu of `MenuItem`s; `Dropdown` picks one value |
| `ToastHost` | Composable | shows what `ToastHostState` is told |
| `ScreenHeader` | Composable | the bar over a screen |
| `ToggleRow` | Composable | a setting that is on or off; `Switch`, `Checkbox`, `RadioButton` and `Slider` beside it |

## What's inside

| Where | What it holds |
|---|---|
| `button/` | `StandardButton`, `IconButton`, `FloatingActionButton`, `SegmentedButton` |
| `chip/` | `FilterChip`, `ActionChip`, `InputChip`; `Tag`, `NumberPill` |
| `field/` | `TextField`, and its board variants `SearchField`, `PasswordField`, `ColorField`; `FieldIconButton` for the 40dp button inside a field. A number field is `TextField` with a number keyboard. |
| `date/` | `DateField`, `DatePickerDialog` (kotlinx-datetime `LocalDate`; the caller passes `today` and the words) |
| `input/` | `Stepper` |
| `selection/` | `Switch`, `ToggleRow`, `Checkbox`, `TriStateCheckbox`, `RadioButton`, `ChoiceCard`, `OptionTile`, `Slider`, `SliderRow` |
| `menu/` | `Dropdown`, `OverflowMenu`, `Menu` with `MenuItem` / `MenuHeader` / `MenuDivider` |
| `list/` | `ListRow`, `ListIconTile`, `ListGroup`, `KeyValueRow`, `PullToRefresh`, `SelectionBar` |
| `surface/` | `Card` (`CardTitle`, `CardBody`), `HorizontalDivider`, `VerticalDivider`, `SectionGap` |
| `sheet/` | `BottomSheet` (a `body` slot for anything), `SheetColumn` (the board's padding for actions and forms), `SheetAction` |
| `navigation/` | `AdaptiveScaffold` (tab bar under 600dp, `CompactNavigationRail` to 839dp, `NavigationRail` from 840dp), `NavigationBar`, `NavigationDrawer`, `TabRow` / `Tab`, `ScreenHeader` |
| `feedback/` | `Banner`, `Toast` + `ToastHost`, `InlineMessage`, `SectionHeader`, `EmptyState`, `Badge` |
| `dialog/` | `AlertDialog` (a string body, or a content slot), `FullScreenDialog`, `ColorPickerDialog` |
| `live/` | `LiveChip`, `LiveBar` |
| `progress/` | `LinearProgress`, `ProgressSpinner`, `CircularProgress`, `UploadOverlay` |
| `model/` | the enums and small classes callers pass in (`ButtonHierarchy`, `ButtonIntent`, `ChipColor`, `TagIntent`, `MenuEntry`, `TabItem`, `NavigationItem`, `SegmentedOption`, the `*Labels` classes…) |
| `defaults/` | `internal` metrics per component (`MobileButtonDefaults`…), read from `AppTheme` where the scale has the value |
| `foundation/` | `internal` plumbing: interaction state, focus ring, spinner, the clickable frame |

## Rules

- 🏷️ **Standard names**: the design board's Compose signature, which is the desktop module's name
  (`StandardButton`, `SegmentedButton`, `AlertDialog`, `LinearProgress`…) or Material's. Never a
  name invented for one screen.
- 🧱 **Built on Material 3, restyled**, with `material3.Text` and `material3.Icon` for text and
  icons; foundation only where Material has nothing that fits. Every color, radius, type style,
  spacing and shadow from `AppTheme`; a measurement the theme's scale doesn't carry goes in
  `defaults/`.
- 👆 **Every clickable** takes `onClick, modifier = Modifier, interactionSource = remember { … }` in
  that order, then its options.
- 🎛️ **States follow the States board**: Disabled > Loading > Pressed > Focused > Hovered > Rest.
  Hover 8%, pressed 12% of the content color over the fill; no ripple, no scale; 120ms ease-out.
  Focus ring only for keyboard focus. Disabled is solid, never see-through.
- 🔘 **Buttons have no selected or on state on mobile.** A thing that is on is a switch, chip,
  segment, tab or checkbox, never a filled button. Keep all three hierarchies with the Default,
  Neutral and Critical intents; Success and Warning stay in the shared enum for the floating button
  and later use.
- 🔤 **No text of its own.** Labels and content descriptions come from the caller (the `*Labels`
  classes bundle them), so they are translated with the app.
- 🖼️ **Glyphs are `ImageVector` parameters.**
- 🚫 **Knows nothing about the app**: no app models, view models or services.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | pure logic: state priority, colors, hex parsing, the calendar grid, menu placement, snapping |
| `jvmTest` | each component, composed in the theme with `themed {}` |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: one folder per screen or component |

- The design board lists each hover and pressed hex; `ButtonColorsTest` checks the 8% and 12% mixes
  reproduce them.
- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :composables:screenshotTest` checks them. The committed images are
  recorded on CI, never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.
