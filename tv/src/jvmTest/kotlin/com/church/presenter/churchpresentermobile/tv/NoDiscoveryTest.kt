package com.church.presenter.churchpresentermobile.tv

import com.church.presenter.churchpresentermobile.viewmodel.TvPickerViewModel
import androidx.lifecycle.ViewModelStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** A computer can neither advertise nor browse: asking it to is harmless and finds nothing. */
class NoDiscoveryTest {

    @Test
    fun `nothing is found and nothing is advertised`() {
        val finder = ServiceFinder(TV_SERVICE_TYPE)

        PhoneAdvert.start(8766)
        finder.start()
        assertTrue(finder.found.value.isEmpty())
        finder.stop()
        PhoneAdvert.stop()
    }

    @Test
    fun `nobody can ask this screen for anything`() {
        val server = TvControlServer()

        server.start()
        server.consume()

        assertNull(server.requested.value)
        assertEquals(0, server.home.value)
        server.stop()
    }

    @Test
    fun `a picker with nothing to free can still be left`() {
        val vm = TvPickerViewModel(show = { _, _ -> Result.success(Unit) }, clear = { Result.success(Unit) })

        ViewModelStore().apply { put("tv", vm) }.clear()

        assertNull(vm.showingOn.value)
    }
}
