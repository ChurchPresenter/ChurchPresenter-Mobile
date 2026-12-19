# Agent Notes — `:composables`

The app's shared components, from the **"ChurchPresenter Mobile Components"** design canvas
(Buttons, Inputs, and Navigation and feedback pages). The repo-wide rules in `../AGENT.md`
and `../CODING_STANDARDS.md` still apply; this file adds what is particular to this module.

## Layout — mirrors the desktop app's `composables` module

| Folder | Holds |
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
| `defaults/` | `internal` metrics per component (`MobileButtonDefaults`…), read from `:theme` where the scale has the value |
| `foundation/` | `internal` plumbing: interaction state, focus ring, spinner, the clickable frame |

## Rules

- 🏷️ **Standard names**: the design board's Compose signature, which is the desktop
  module's name (`StandardButton`, `SegmentedButton`, `AlertDialog`, `LinearProgress`…)
  or Material's. Never a name invented for one screen.
- 🧱 **Built on Material 3, restyled**, with `material3.Text` and `material3.Icon` for text and
  icons; foundation only where Material has nothing that fits. Every color, radius, type style, spacing and shadow
  from `AppTheme`; a measurement the theme's scale doesn't carry goes in `defaults/`.
- 👆 **Every clickable** takes `onClick, modifier = Modifier, interactionSource = remember { … }`
  in that order, then its options.
- 🎛️ **States follow the States board**: Disabled > Loading > Pressed > Focused > Hovered > Rest.
  Hover 8%, pressed 12% of the content color over the fill; no ripple, no scale; 120ms
  ease-out. Focus ring only for keyboard focus. Disabled is solid, never see-through.
- 🔘 **Buttons have no selected or on state on mobile.** A thing that is on is a switch,
  chip, segment, tab or checkbox, never a filled button. Keep all three hierarchies with
  the Default, Neutral and Critical intents; Success and Warning stay in the shared enum
  for the floating button and later use.
- 🔤 **No text of its own.** Labels and content descriptions come from the caller (the
  `*Labels` classes bundle them), so they are translated with the app.
- 🖼️ **Glyphs from `:icons`** only, as `ImageVector` parameters.
- 🚫 **Knows nothing about the app**: no `:composeApp` models, view models or services.
- 📈 Coverage floor 85% on every counter (`jacocoTestCoverageVerification`); detekt with
  the root config and baseline. Never lower the floor, exclude a class, or add a baseline entry.

## Tests

| Kind | Source set | Task |
|---|---|---|
| Pure logic (state priority, colors, hex parsing, calendar grid, menu placement, snapping) | `commonTest` | `:composables:jvmTest`, `:composables:testDebugUnitTest` |
| Composing a component (needs Skia) | `jvmTest`, `v2.runComposeUiTest` in the theme via `themed {}` | `:composables:jvmTest` |

- 🎨 The board lists each hover and pressed hex worked out; `ButtonColorsTest` checks the
  8%/12% mix reproduces them (to one step per channel), so a token or rule change shows.
- 👆 Component tests assert what the operator sees and does: text, content descriptions,
  the callback and its argument, enabled/selected state. Not pixels.
- 🚦 CI runs both test tasks, `:composables:detekt`, and the 85% coverage gate.
