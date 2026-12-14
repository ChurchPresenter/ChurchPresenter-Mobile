# Agent Notes — `:composables`

The app's shared components, from the **"ChurchPresenter Mobile Components"** design canvas
(Buttons, Inputs, and Navigation and feedback pages). The repo-wide rules in `../AGENT.md`
and `../CODING_STANDARDS.md` still apply; this file adds what is particular to this module.

## Layout — mirrors the desktop app's `composables` module

| Folder | Holds |
|---|---|
| `button/` | `StandardButton`, `IconButton`, `FloatingActionButton`, `SegmentedButton` |
| `field/` | `TextField` and its state colors |
| `navigation/` | `NavigationBar` (phone), `NavigationRail` (tablet), `ScreenHeader` |
| `feedback/` | `Banner`, `Toast` + `ToastHost`, `InlineMessage`, `SectionHeader`, `EmptyState`, `Badge` |
| `dialog/` | `AlertDialog`, `ColorPickerDialog` |
| `live/` | `LiveChip`, `LiveBar` |
| `progress/` | `LinearProgress`, `UploadOverlay` |
| `model/` | the enums and small classes callers pass in (`ButtonHierarchy`, `ButtonIntent`, `MessageIntent`, `ProgressStatus`, `NavigationItem`, `SegmentedOption`, the `*Labels` classes) |
| `defaults/` | `internal` metrics per component (`MobileButtonDefaults`…), read from `:theme` where the scale has the value |
| `foundation/` | `internal` plumbing: interaction state, focus ring, spinner, the clickable frame |

## Rules

- 🏷️ **Standard names**: the design board's Compose signature, which is the desktop
  module's name (`StandardButton`, `SegmentedButton`, `AlertDialog`, `LinearProgress`…)
  or Material's. Never a name invented for one screen.
- 🧱 **Foundation, not Material components.** `BasicText`, `BasicTextField`, `Box`,
  `clickable`, foundation `Dialog`. Every color, radius, type style, spacing and shadow
  from `AppTheme`; a measurement the theme's scale doesn't carry goes in `defaults/`.
- 👆 **Every clickable** takes `onClick, modifier = Modifier, interactionSource = remember { … }`
  in that order, then its options.
- 🎛️ **States follow the States board**: Disabled > Loading > Pressed > Focused > Hovered > Rest.
  Hover 8%, pressed 12% of the content color over the fill; no ripple, no scale; 120ms
  ease-out. Focus ring only for keyboard focus. Disabled is solid, never see-through.
- 🔤 **No text of its own.** Labels and content descriptions come from the caller (the
  `*Labels` classes bundle them), so they are translated with the app.
- 🖼️ **Glyphs from `:icons`** only, as `ImageVector` parameters.
- 🚫 **Knows nothing about the app**: no `:composeApp` models, view models or services.
- 📈 Coverage floor 85% on every counter (`jacocoTestCoverageVerification`); detekt with
  the root config and baseline. Never lower the floor, exclude a class, or add a baseline entry.

## Tests

| Kind | Source set | Task |
|---|---|---|
| Pure logic (state priority, colors, hex parsing) | `commonTest` | `:composables:jvmTest` |
| Composing a component (needs Skia) | `jvmTest` | `:composables:jvmTest` |
