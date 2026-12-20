package com.church.presenter.churchpresentermobile.tv

import android.content.Context
import android.content.Intent
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.initSettingsContext
import com.church.presenter.churchpresentermobile.testutil.RecordingContext
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlin.test.BeforeTest
import kotlin.test.Test

/** A TV coming back by itself after a power cut, and only when it was asked to. */
class TvBootReceiverTest {

    private val context = mockk<Context>(relaxed = true)

    @BeforeTest
    fun freshSettings() = initSettingsContext(RecordingContext())

    private fun receive(what: String) =
        TvBootReceiver().onReceive(context, mockk<Intent> { every { action } returns what })

    @Test
    fun `a TV that was showing something opens again`() {
        AppSettings().apply {
            tvStartOnBoot = true
            tvLastSource = TvSource("Pixel", "192.168.1.20", 8766)
        }

        receive(Intent.ACTION_BOOT_COMPLETED)

        verify(exactly = 1) { context.startActivity(any()) }
    }

    @Test
    fun `it stays closed unless it was turned on`() {
        AppSettings().apply {
            tvStartOnBoot = false
            tvLastSource = TvSource("Pixel", "192.168.1.20", 8766)
        }

        receive(Intent.ACTION_BOOT_COMPLETED)

        verify(exactly = 0) { context.startActivity(any()) }
    }

    @Test
    fun `nothing but the TV starting opens it`() {
        AppSettings().apply {
            tvStartOnBoot = true
            tvLastSource = TvSource("Pixel", "192.168.1.20", 8766)
        }

        receive(Intent.ACTION_POWER_CONNECTED)

        verify(exactly = 0) { context.startActivity(any()) }
    }
}
