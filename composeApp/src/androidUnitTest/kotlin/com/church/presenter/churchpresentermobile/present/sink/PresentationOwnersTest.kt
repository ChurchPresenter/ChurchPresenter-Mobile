package com.church.presenter.churchpresentermobile.present.sink

import android.os.Looper
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.church.presenter.churchpresentermobile.ui.PresentationOwners
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The lifecycle behind a window on a second display, which has no Activity to supply one.
 *
 * Outside the `ui` package because testDebugUnitTest leaves that one out: its tests need Skia, these do not.
 */
class PresentationOwnersTest {

    internal class Content : ViewModel() {
        var cleared = false
        override fun onCleared() {
            cleared = true
        }
    }

    /** A lifecycle may only move on the main thread, which is this one. */
    @BeforeTest
    fun thisIsTheMainThread() {
        val here = Thread.currentThread()
        mockkStatic(Looper::class)
        every { Looper.getMainLooper() } returns mockk { every { thread } returns here }
    }

    @AfterTest
    fun restoreLooper() = unmockkStatic(Looper::class)

    private fun attached(): PresentationOwners = PresentationOwners().apply { attachTo(mockk(relaxed = true)) }

    @Test
    fun `the window's view is given all three owners`() {
        val view = mockk<View>(relaxed = true)
        val owners = PresentationOwners()

        owners.attachTo(view)

        verify(exactly = 3) { view.setTag(any(), owners) }
        assertTrue(owners.savedStateRegistry.isRestored)
    }

    @Test
    fun `showing the window runs its content`() {
        val owners = attached()

        owners.onShow()

        assertEquals(Lifecycle.State.RESUMED, owners.lifecycle.currentState)
    }

    @Test
    fun `dismissing releases what the content made and may happen twice`() {
        val owners = attached()
        owners.onShow()
        val content = ViewModelProvider.create(owners.viewModelStore, ViewModelProvider.NewInstanceFactory())[
            Content::class,
        ]
        assertFalse(content.cleared)

        owners.onDismiss()
        owners.onDismiss()

        assertEquals(Lifecycle.State.DESTROYED, owners.lifecycle.currentState)
        assertTrue(content.cleared)
    }
}
