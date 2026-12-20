# Agent Notes — `:live-controls`

**What the operator holds in standalone mode**: the live bar, the look of the slides, the screens they go to
and the announcements put up from this phone. What the room sees is `:live-output`. The repo-wide rules in
`../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what is particular to this module.

## What lives here

| Where | Holds |
|---|---|
| `ui/standalone/LiveBar.kt`, `LiveControls.kt` | the bar over the tabs, its chip when folded, and the full live view |
| `ui/standalone/DisplaySettingsPage.kt` | Settings → Display: the looks, the backdrop and the screens |
| `ui/standalone/LookSheet.kt`, `LookPresets.kt` | editing a look; the strip of built-in and saved ones |
| `ui/standalone/OutputTargets.kt` | the screens and their state, the address to type, how to mirror this phone |
| `ui/standalone/CameraControls.kt` | what goes over the camera, and showing it full screen |
| `ui/standalone/LocalNoticesScreen.kt` | the Announcements tab |
| `viewmodel/StandaloneViewModel`, `LocalNoticesViewModel` | turn taps into calls on the engine; keep the saved looks |
| `ui/QrCodeImage.kt` | the address as a QR code |
| `ui/standalone/StandaloneTags.kt` | test tags, public because the app's shell tests use them |

The packages are the ones these files had before they moved, so moving them changed no import. Keep them.

## Rules

- **Integration layer, because it joins two others**: previews are drawn by `:live-output`'s
  `StandaloneOutputScreen`, so they cannot differ from the wall, and a TV is found through `:tv`.
- **The engine is the one truth.** `StandaloneEngine` and `SinkRegistry` belong to the app and are passed in;
  nothing here keeps its own copy of what is live.
- **A look is written straight through**: it travels inside every slide, so one edit reaches every screen.
- **A look whose photo or video is gone leaves the backdrop alone** rather than blanking the hall.
- **What a platform offers is a parameter with the platform's answer as its default** (`OutputTargetsContent`),
  so what an iPhone is told can be tested on the JVM.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the two view models, the saved looks, section labels |
| `jvmTest` | the controls; `screenshot/` holds their goldens |

`ui/UiHarness.kt`, `screenshot/Screenshots.kt` and the fakes in `testutil/` and `present/` are copies of the
app's. `StandaloneHarness.kt` is the full one: the app and `:local-media` keep cut-down copies in
`StandaloneFixture.kt`. Change them together. The goldens are recorded on Linux by the Tests workflow
(`../AGENT.md`).

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Live controls` row in
`.github/ci/plan_ci.py`.
