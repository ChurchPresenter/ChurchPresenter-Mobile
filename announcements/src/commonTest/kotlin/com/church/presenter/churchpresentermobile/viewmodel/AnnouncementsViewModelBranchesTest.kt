package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.AnnouncementType
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.ScheduleItem
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.runVmTestUnconfined
import com.church.presenter.churchpresentermobile.testutil.tearDown
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The composer filled from everything a newer desktop sends, and the failure paths without a reason. */
class AnnouncementsViewModelBranchesTest {

    private fun vm(settings: AppSettings = AppSettings(InMemorySettingsStorage()), ws: FakeWsSender = FakeWsSender()) =
        AnnouncementsViewModel(settings, ws)

    @Test
    fun `every styling field the desktop sends is carried into the composer`() {
        val vm = vm()

        vm.preload(
            ScheduleItem(
                type = "announcement",
                displayTextCamel = "Welcome",
                text = "Welcome all",
                textColor = "#FF0000",
                backgroundColor = "#00FF00",
                fontSize = 72,
                animationDuration = 1500,
                timerExpiredText = "Starting now",
            ),
        )

        val form = vm.form.value
        assertEquals("Welcome all", form.text)
        assertEquals("#FF0000", form.textColor)
        assertEquals("#00FF00", form.backgroundColor)
        assertEquals(72, form.fontSize)
        assertEquals(1500, form.animationDuration)
        assertEquals("Starting now", form.expiredText)
    }

    @Test
    fun `a countdown to a time keeps the target the desktop names over the label digits`() {
        val vm = vm()

        vm.preload(
            ScheduleItem(
                type = "announcement",
                displayTextCamel = "Until 09:45:00",
                text = "Service begins",
                targetHour = 18,
                targetMinute = 30,
            ),
        )

        val form = vm.form.value
        assertEquals(AnnouncementType.COUNTDOWN_TO_TIME, form.type)
        assertEquals(18, form.targetHour)
        assertEquals(30, form.targetMinute)
        assertEquals("Service begins", form.text)
    }

    @Test
    fun `a label number too large to read counts as zero`() {
        val vm = vm()

        vm.preload(ScheduleItem(type = "announcement", displayTextCamel = "Timer 99999999999:07"))

        assertEquals(AnnouncementType.COUNTDOWN, vm.form.value.type)
        assertEquals(0, vm.form.value.minutes)
        assertEquals(7, vm.form.value.seconds)
    }

    @Test
    fun `an unreadable saved list opens empty`() {
        val storage = InMemorySettingsStorage()
        AppSettings(storage).savedAnnouncementsJson = "{ not json"

        val vm = vm(AppSettings(storage))

        assertTrue(vm.saved.value.isEmpty())
    }

    @Test
    fun `loading an unknown saved announcement leaves the composer as it is`() {
        val vm = vm()
        vm.update { it.copy(text = "Typed") }

        vm.loadSaved("missing")

        assertEquals("Typed", vm.form.value.text)
    }

    @Test
    fun `showing or clearing with no reason from the desktop still says something`() = runVmTestUnconfined {
        val ws = FakeWsSender().also { it.failWith(IllegalStateException()) }
        val vm = vm(ws = ws)
        try {
            vm.showOnScreen()
            assertEquals("Failed to show on screen", vm.message.first { it != null })

            vm.clearMessage()
            vm.clearScreen()
            assertEquals("Failed to clear", vm.message.first { it != null })
        } finally {
            tearDown(vm)
        }
    }
}
