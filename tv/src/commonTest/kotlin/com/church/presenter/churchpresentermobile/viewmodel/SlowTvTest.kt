package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.tearDown
import com.church.presenter.churchpresentermobile.tv.FoundService
import com.church.presenter.churchpresentermobile.tv.SourceKind
import com.church.presenter.churchpresentermobile.tv.TvSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** TVs that take their time to answer. */
class SlowTvTest {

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

    private companion object {
        const val SLOW_MS = 200L
    }
}
