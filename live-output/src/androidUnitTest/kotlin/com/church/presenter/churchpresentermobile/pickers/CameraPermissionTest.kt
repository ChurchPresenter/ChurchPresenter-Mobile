package com.church.presenter.churchpresentermobile.pickers

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.Composable
import com.church.presenter.churchpresentermobile.ui.standalone.rememberCameraAccess
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Asking for the camera that goes behind the words. */
class CameraPermissionTest {

    private val registry = FakeResultRegistry()

    private fun phone(mayUseCamera: Boolean): Context = mockk {
        every { checkPermission(Manifest.permission.CAMERA, any(), any()) } returns
            if (mayUseCamera) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED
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
}
