package com.church.presenter.churchpresentermobile.present.sink

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.view.View
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideEnvelope
import com.church.presenter.churchpresentermobile.present.SlideBus
import com.church.presenter.churchpresentermobile.ui.PresentationOwners
import com.church.presenter.churchpresentermobile.ui.standalone.ComposedOutput
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

/** The window on the TV itself, from opening to closing. Its methods are the framework's to call. */
class SlidePresentationTest {

    private val content = slot<@Composable () -> Unit>()
    private val redraws = mutableListOf<Runnable>()
    private val activity = mockk<Activity>(relaxed = true)

    @BeforeTest
    fun setUp() {
        mockkConstructor(SlidePresentation::class, ComposeView::class, Handler::class, PresentationOwners::class)
        val decor = mockk<Window>(relaxed = true) { every { decorView } returns mockk(relaxed = true) }
        every { anyConstructed<SlidePresentation>().context } returns activity
        every { anyConstructed<SlidePresentation>().window } returns decor
        every { anyConstructed<SlidePresentation>().setContentView(any<View>()) } returns Unit
        every { anyConstructed<ComposeView>().setContent(capture(content)) } returns Unit
        every { anyConstructed<Handler>().postAtTime(capture(redraws), any(), any()) } returns true
        every { anyConstructed<Handler>().removeCallbacksAndMessages(any()) } answers { redraws.clear() }
        every { anyConstructed<PresentationOwners>().attachTo(any()) } returns Unit
        every { anyConstructed<PresentationOwners>().onShow() } returns Unit
        every { anyConstructed<PresentationOwners>().onDismiss() } returns Unit
    }

    @AfterTest
    fun tearDown() {
        unmockkAll()
        SlideBus.resetForTest()
    }

    private fun window() = SlidePresentation(activity, mockk(relaxed = true))

    private fun SlidePresentation.call(name: String) =
        SlidePresentation::class.java.getDeclaredMethod(name).apply { isAccessible = true }.invoke(this)

    private fun SlidePresentation.opened() =
        SlidePresentation::class.java.getDeclaredMethod("onCreate", Bundle::class.java)
            .apply { isAccessible = true }.invoke(this, null)

    @Test
    fun `opening gives the window what Compose needs and puts the slide in it`() = runTest {
        val window = window()

        window.opened()

        verify(exactly = 1) { anyConstructed<PresentationOwners>().attachTo(any()) }
        verify(exactly = 1) { anyConstructed<PresentationOwners>().onShow() }
        verify(exactly = 1) { anyConstructed<SlidePresentation>().setContentView(any<View>()) }
        val output = ComposedOutput(this)
        output.show { content.captured() }
        assertTrue(output.nodeCount > 0, "the window is empty")
        assertTrue(redraws.isNotEmpty(), "a Cast screen would hold back the last frame")
        output.leave()
    }

    @Test
    fun `the picture is redrawn after it appears and left alone once it closes`() {
        val window = window()
        window.opened()

        window.call("onStart")
        redraws.first().run()
        verify(exactly = 1) { anyConstructed<ComposeView>().invalidate() }

        window.call("onStop")
        assertTrue(redraws.isEmpty())
        verify(exactly = 1) { anyConstructed<PresentationOwners>().onDismiss() }
    }

    @Test
    fun `each new slide is redrawn until a Cast screen must have shown it`() = runTest {
        window().opened()
        val output = ComposedOutput(this)
        output.show { content.captured() }
        redraws.clear()

        SlideBus.publish(SlideEnvelope(rev = 1, slide = Slide(body = "Amazing grace")))
        output.frame()

        assertTrue(redraws.isNotEmpty())
        output.leave()
    }

    @Test
    fun `a redraw asked for before anything is in the window does nothing`() {
        window().call("onStart")

        redraws.first().run()

        verify(exactly = 0) { anyConstructed<ComposeView>().invalidate() }
    }

    @Test
    fun `with no slide to show the window is still drawn`() = runTest {
        every { anyConstructed<SlidePresentation>().window } returns null
        window().opened()
        SlideBus.publish(SlideEnvelope(rev = 1, slide = null))
        val output = ComposedOutput(this)

        output.show { content.captured() }

        verify(exactly = 0) { anyConstructed<PresentationOwners>().attachTo(any()) }
        assertTrue(output.nodeCount > 0)
        output.leave()
    }
}
