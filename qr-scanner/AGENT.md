# `:qr-scanner`

Reading a QR code with the device's camera: the button, asking for the camera, the full-screen
picture and the decoding.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `QrScanButton` | Composable | the button, and everything it opens |
| `hasCameraAvailable` | Composable | whether there is a camera to scan with |

## What's inside

| Where | What it holds |
|---|---|
| `commonMain` `QrScanButton.kt` | `QrScanButton` and `hasCameraAvailable`, what the app uses |
| `commonMain` `ScanControls.kt`, `ScanState.kt` | what Android and iOS share: the button, the refused-camera dialog, the full-screen frame |
| `androidMain` `QrScanButton.android.kt`, `QrCamera.kt` | the permission; CameraX for the camera, ZXing to decode |
| `iosMain` `QrScanButton.ios.kt` | the permission and AVFoundation, which decodes too |
| `jvmMain`, `jsMain`, `wasmJsMain` | nothing to scan with: no button, no camera |

## Rules

- **What both phones do goes in `ScanControls`**, where a JVM test can reach it. A platform adds its
  permission and its picture, nothing else.
- **The overlay is a full-screen dialog, never inline.** Inside the button's row it was a small
  black box.
- **A code is handed over once**, however many more frames show it.
- **Android: never bind the camera after the overlay has closed** (`CameraBinding`); it would keep
  running.
- **iOS: attach the preview before starting the session**, and start and stop only on
  `sessionQueue`. The other order hung the app. The camera is off when the iPad app runs on a Mac.
- **The camera permission is declared outside this module**, in the app's `AndroidManifest.xml` and
  `Info.plist`.

## Tests

| Source set | What it covers |
|---|---|
| `jvmTest` | the button, the dialog and the overlay, with a stand-in for the camera |
| `androidUnitTest` | the permission, which camera opens and when it closes, and reading a drawn code |

- `readFrames` is not run: CameraX's `ImageAnalysis` cannot load on the unit-test JVM. The iOS
  camera has no test either. Check both on a phone after changing them.
- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
  There are none yet.
