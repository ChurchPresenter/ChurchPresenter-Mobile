package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.present.PhotoLibrary
import com.church.presenter.churchpresentermobile.present.SlideshowState
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.tearDown
import com.church.presenter.churchpresentermobile.ui.PickedPhoto
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Photos that take their time to read, and a device with no screen of its own. */
class SlowDevicesTest {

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
}
