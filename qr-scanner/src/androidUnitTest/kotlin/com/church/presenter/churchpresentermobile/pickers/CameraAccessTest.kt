package com.church.presenter.churchpresentermobile.pickers

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.Composable
import com.church.presenter.churchpresentermobile.ui.QrAnalyzer
import com.church.presenter.churchpresentermobile.ui.QrScanButton
import com.church.presenter.churchpresentermobile.ui.frame
import com.church.presenter.churchpresentermobile.ui.frameShowing
import com.church.presenter.churchpresentermobile.ui.hasCameraAvailable
import com.church.presenter.churchpresentermobile.ui.openAppSettings
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Asking for the camera to scan with, and reading a code from what it sees. */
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
    fun `scanning asks for the camera the first time`() = runTest {
        var tap: () -> Unit = {}
        compose(phone(mayUseCamera = false)) { QrScanButton(onScanned = {}, button = { tap = it }) }

        tap()

        assertEquals(Manifest.permission.CAMERA, registry.launches.single().second)
    }

    @Test
    fun `a camera already allowed is opened without asking`() = runTest {
        var tap: () -> Unit = {}
        compose(phone(mayUseCamera = true)) { QrScanButton(onScanned = {}, button = { tap = it }) }

        tap()

        assertTrue(registry.launches.isEmpty())
    }

    @Test
    fun `a refused camera can be allowed in the system settings`() {
        val context = mockk<Context> {
            every { packageName } returns "app"
            every { startActivity(any()) } just Runs
        }

        openAppSettings(context)

        verify(exactly = 1) { context.startActivity(any()) }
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

    @Test
    fun `a code is read once however many frames show it and every frame is given back`() {
        val link = "churchpresenter://connect?host=192.168.1.10&port=8765"
        val found = mutableListOf<String>()
        val analyzer = QrAnalyzer { found += it }
        val nothing = frame { _, _ -> false }
        val frames = List(2) { frameShowing(link) }

        (listOf(nothing) + frames).forEach(analyzer::analyze)

        assertEquals(listOf(link), found)
        (listOf(nothing) + frames).forEach { verify { it.close() } }
    }
}
