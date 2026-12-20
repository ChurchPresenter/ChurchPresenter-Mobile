# Agent Notes — `:qr-scanner`

**Reading a QR code with the device's camera**: the button, asking for the camera, the full-screen picture and
the decoding. Drawing a code is `:live-controls`' `QrCodeImage`. The repo-wide rules in `../AGENT.md` and
`../CODING_STANDARDS.md` still apply; this file adds what is particular to this module.

## What lives here (`ui/`)

| Where | Holds |
|---|---|
| `commonMain` `QrScanButton.kt` | `QrScanButton` and `hasCameraAvailable`, what the app uses |
| `commonMain` `ScanControls.kt`, `ScanState.kt` | what Android and iOS share: the button, the refused-camera dialog, the full-screen frame |
| `androidMain` `QrScanButton.android.kt`, `QrCamera.kt` | the permission; CameraX for the camera, ZXing to decode |
| `iosMain` `QrScanButton.ios.kt` | the permission and AVFoundation, which decodes too |
| `jvmMain`, `jsMain`, `wasmJsMain` | nothing to scan with: no button, no camera |

The package is the one these files had before they moved, so moving them changed no import. Keep it.

## Rules

- **Only the app uses this.** Features take a scanner as a slot or read `LocalQrScanner` (`:shared-ui`), which
  the app fills from here.
- **What both phones do goes in `ScanControls`**, where a JVM test can reach it. A platform adds its permission
  and its picture, nothing else.
- **The overlay is a full-screen dialog, never inline.** Inside the button's row it was a small black box.
- **A code is handed over once**, however many more frames show it.
- **Android: never bind the camera after the overlay has closed** (`CameraBinding`); it would keep running.
- **iOS: attach the preview before starting the session**, and start and stop only on `sessionQueue`. The other
  order hung the app. The camera is off when the iPad app runs on a Mac.
- The camera permission is declared in the app's `AndroidManifest.xml` and `Info.plist`.

## Tests

| Source set | Covers |
|---|---|
| `jvmTest` | the button, the dialog and the overlay, with a stand-in for the camera |
| `androidUnitTest` | the permission, which camera opens and when it closes, and reading a drawn code |

`pickers/CompositionHarness.kt` and `ui/ComposedScreen.kt` are copies of `:live-output`'s (there
`ComposedOutput`). `readFrames` is not run: CameraX's `ImageAnalysis` cannot load on the unit-test JVM. The iOS
camera has no test either, so check it on a phone after changing it.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `QR scanner` row in
`.github/ci/plan_ci.py`.
