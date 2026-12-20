package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.present.PhotoLibrary
import com.church.presenter.churchpresentermobile.present.SlideshowState
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.tearDown
import com.church.presenter.churchpresentermobile.tv.FoundService
import com.church.presenter.churchpresentermobile.tv.SourceKind
import com.church.presenter.churchpresentermobile.tv.TvSource
import com.church.presenter.churchpresentermobile.ui.PickedPhoto
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** TVs that take their time to answer, photos that take theirs to read, and a device with no screen of its own. */
class SlowDevicesTest {

    private val tv = FoundService(name = "Lobby", host = "10.0.0.9", port = 8770)
    private val source = TvSource(name = "phone", host = "10.0.0.2", port = 8766, kind = SourceKind.PHONE)

    @Test
    fun `a slow TV is called showing only once it has answered`() = runVmTest {
        listOf(true, false).forEach { agrees ->
            val answer = if (agrees) Result.success(Unit) else Result.failure(IllegalStateException("gone"))
            val vm = TvPickerViewModel(
                show = { _, _ ->
                    delay(SLOW_MS)
                    answer
                },
                clear = {
                    delay(SLOW_MS)
                    answer
                },
            )
            try {
                vm.send(tv, source)
                assertNull(vm.showingOn.value)
                advanceUntilIdle()
                assertEquals("Lobby".takeIf { agrees }, vm.showingOn.value)
                assertEquals("Lobby".takeIf { !agrees }, vm.failedOn.value)

                vm.stop(tv)
                assertNull(vm.failedOn.value, "a new attempt clears the last complaint")
                advanceUntilIdle()
                assertNull(vm.showingOn.value)
                assertEquals("Lobby".takeIf { !agrees }, vm.failedOn.value)
            } finally {
                tearDown(vm)
            }
        }
    }

    @Test
    fun `photos slow to read are still listed in the order picked`() = runVmTest {
        var next = 0
        val library = PhotoLibrary(newId = { "p${next++}" }, downscale = { it })
        val vm = LocalPhotosViewModel(library, presenter = null, imageWork = StandardTestDispatcher(testScheduler))
        try {
            vm.addPicked(emptyList())
            vm.addPicked(
                listOf(300L to "a.jpg", 10L to "b.jpg", 100L to "c.jpg").map { (wait, name) ->
                    PickedPhoto(name) {
                        delay(wait)
                        byteArrayOf(1).takeIf { name != "b.jpg" }
                    }
                },
            )
            advanceUntilIdle()

            assertEquals(listOf("a.jpg", "c.jpg"), vm.photos.value.map { it.fileName })
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `with no screen to show on the slideshow stays stopped but its settings are kept`() = runVmTest {
        val settings = AppSettings(InMemorySettingsStorage())
        val library = PhotoLibrary(newId = { "p" }, downscale = { it })
        val vm = LocalPhotosViewModel(library, presenter = null, settings = settings)
        val forgetful = LocalPhotosViewModel(library, presenter = null)
        try {
            listOf(vm, forgetful).forEach {
                it.setSeconds(12)
                it.setShuffle(true)
                it.startSlideshow()
                it.toggleSlideshowPause()
                assertEquals(SlideshowState.STOPPED, it.slideshowState.value)
                it.stopSlideshow()
            }

            assertEquals(12, settings.slideshowSeconds)
            assertTrue(settings.slideshowShuffle)
            assertTrue(forgetful.shuffle.value)
        } finally {
            tearDown(vm, forgetful)
        }
    }

    private companion object {
        const val SLOW_MS = 200L
    }
}
