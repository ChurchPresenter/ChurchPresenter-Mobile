package com.church.presenter.churchpresentermobile.pickers

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.camera.core.ImageProxy
import androidx.compose.runtime.Composable
import com.church.presenter.churchpresentermobile.ui.QrAnalyzer
import com.church.presenter.churchpresentermobile.ui.QrScanButton
import com.church.presenter.churchpresentermobile.ui.hasCameraAvailable
import com.church.presenter.churchpresentermobile.ui.standalone.rememberCameraAccess
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Asking for the camera, and reading a code from what it sees. */
class CameraAccessTest {

    private val registry = FakeResultRegistry()

    private fun phone(mayUseCamera: Boolean, hasCamera: Boolean = true): Context = mockk {
        every { checkPermission(Manifest.permission.CAMERA, any(), any()) } returns
            if (mayUseCamera) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED
        every { packageManager } returns mockk {
            every { hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) } returns hasCamera
        }
    }

    private fun TestScope.compose(context: Context, content: @Composable () -> Unit) =
        composeOnce(backgroundScope.coroutineContext, context, registry, content = content)

    @Test
    fun `a camera already allowed is used without asking`() = runTest {
        var granted = 0
        var open: () -> Unit = {}
        compose(phone(mayUseCamera = true)) { open = rememberCameraAccess { granted++ } }

        open()

        assertEquals(1, granted)
        assertTrue(registry.launches.isEmpty())
    }

    @Test
    fun `otherwise it is asked for and used only if allowed`() = runTest {
        var granted = 0
        var open: () -> Unit = {}
        compose(phone(mayUseCamera = false)) { open = rememberCameraAccess { granted++ } }

        open()
        assertEquals(Manifest.permission.CAMERA, registry.launches.single().second)
        registry.answer(false)
        assertEquals(0, granted)

        open()
        registry.answer(true)
        assertEquals(1, granted)
    }

    @Test
    fun `scanning asks for the camera the first time`() = runTest {
        var tap: () -> Unit = {}
        compose(phone(mayUseCamera = false)) { QrScanButton(onScanned = {}, button = { tap = it }) }

        tap()

        assertEquals(Manifest.permission.CAMERA, registry.launches.single().second)
    }

    @Test
    fun `scanning is offered only on a phone that has a camera`() = runTest {
        val answers = mutableListOf<Boolean>()
        listOf(true, false).forEach { has ->
            compose(phone(mayUseCamera = true, hasCamera = has)) { answers += hasCameraAvailable() }
        }

        assertEquals(listOf(true, false), answers)
    }

    // ── Reading the code ─────────────────────────────────────────────────

    /** One camera frame: the brightness of each pixel, dark where [dark] says. */
    private fun frame(dark: (Int, Int) -> Boolean): ImageProxy {
        val luma = ByteArray(SIZE * SIZE) { if (dark(it % SIZE, it / SIZE)) 0 else -1 }
        return mockk(relaxUnitFun = true) {
            every { width } returns SIZE
            every { height } returns SIZE
            every { planes } returns arrayOf(
                mockk {
                    every { buffer } returns ByteBuffer.wrap(luma)
                    every { rowStride } returns SIZE
                },
            )
        }
    }

    @Test
    fun `a code is read once however many frames show it and every frame is given back`() {
        val link = "churchpresenter://connect?host=192.168.1.10&port=8765"
        val code = QRCodeWriter().encode(link, BarcodeFormat.QR_CODE, SIZE, SIZE)
        val found = mutableListOf<String>()
        val analyzer = QrAnalyzer { found += it }
        val nothing = frame { _, _ -> false }
        val frames = List(2) { frame { x, y -> code[x, y] } }

        (listOf(nothing) + frames).forEach(analyzer::analyze)

        assertEquals(listOf(link), found)
        (listOf(nothing) + frames).forEach { verify { it.close() } }
    }

    private companion object {
        const val SIZE = 240
    }
}
