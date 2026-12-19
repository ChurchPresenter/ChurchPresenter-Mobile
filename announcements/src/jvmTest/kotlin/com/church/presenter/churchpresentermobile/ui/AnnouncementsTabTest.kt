package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AnnouncementType
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.ScheduleItem
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.qa_admin_cancel
import com.church.presenter.churchpresentermobile.strings.settings_save
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.viewmodel.AnnouncementsViewModel
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The tab as the app shows it: opened from the schedule, refused by the desktop, and its color picker. */
@OptIn(ExperimentalTestApi::class)
class AnnouncementsTabTest {

    private val settings = AppSettings(InMemorySettingsStorage())
    private val sender = FakeWsSender()
    private var pendingItem by mutableStateOf<ScheduleItem?>(null)

    private fun ComposeUiTest.showTab() = showScreen {
        AnnouncementsScreen(
            appSettings = settings,
            eventService = sender,
            pendingItem = pendingItem,
            onPendingItemTaken = { pendingItem = null },
        )
    }

    /** Opens the picker for [group], which starts from a [custom] color the swatches do not have. */
    private fun ComposeUiTest.openPicker(
        group: String,
        custom: AnnouncementsViewModel.() -> Unit,
    ): AnnouncementsViewModel {
        val vm = AnnouncementsViewModel(settings, sender).apply(custom)
        showAnnouncements(vm)
        click(UiTags.announceCustomSwatch(group))
        awaitThat { exists(UiTags.COLOR_PICKER) }
        return vm
    }

    private fun ComposeUiTest.press(label: StringResource) =
        onNode(hasText(runBlocking { getString(label) }) and hasClickAction())
            .performSemanticsAction(SemanticsActions.OnClick)

    @Test
    fun anAnnouncementTappedInTheScheduleOpensButIsNotSent() = runComposeUiTest {
        pendingItem = ScheduleItem(type = "announcement", text = "Coffee in the hall")
        showTab()

        awaitThat { isShowing("Coffee in the hall") }
        assertNull(pendingItem, "the caller is told the announcement was taken")
        assertTrue(sender.calls.isEmpty(), "opening an announcement must not put it on the screen")
    }

    @Test
    fun aSecondAnnouncementTappedReplacesTheFirst() = runComposeUiTest {
        pendingItem = ScheduleItem(type = "announcement", text = "Coffee in the hall")
        showTab()
        awaitThat { pendingItem == null }

        pendingItem = ScheduleItem(type = "announcement", displayTextCamel = "Timer 10:30")

        awaitThat { exists(UiTags.ANNOUNCE_COUNTDOWN_FIELDS) }
        assertTrue(isShowing("00:10:30"))
        assertFalse(isShowing("Coffee in the hall"))
    }

    @Test
    fun aRefusalIsShownAndThenGoes() = runComposeUiTest {
        sender.failWith(IllegalStateException("denied by the operator"))
        showTab()
        click(UiTags.ANNOUNCE_GO_LIVE)

        awaitThat { isShowing("denied by the operator") }
        awaitThat { !isShowing("denied by the operator") }
    }

    @Test
    fun savingThePickerKeepsTheTextColorItOpenedOn() = runComposeUiTest {
        val vm = openPicker("text") { update { it.copy(textColor = "#123456") } }

        press(Res.string.settings_save)

        awaitThat { !exists(UiTags.COLOR_PICKER) }
        assertEquals("#123456", vm.form.value.textColor)
        assertEquals("#000000", vm.form.value.backgroundColor)
    }

    @Test
    fun savingThePickerKeepsTheBackgroundItOpenedOn() = runComposeUiTest {
        val vm = openPicker("background") { update { it.copy(backgroundColor = "#654321") } }

        press(Res.string.settings_save)

        awaitThat { !exists(UiTags.COLOR_PICKER) }
        assertEquals("#654321", vm.form.value.backgroundColor)
        assertEquals("#FFFFFF", vm.form.value.textColor)
    }

    @Test
    fun aColorThatCannotBeReadOpensThePickerOnWhite() = runComposeUiTest {
        val vm = openPicker("text") { update { it.copy(textColor = "red") } }

        press(Res.string.settings_save)

        awaitThat { !exists(UiTags.COLOR_PICKER) }
        assertEquals("#FFFFFF", vm.form.value.textColor)
    }

    @Test
    fun cancellingThePickerChangesNothing() = runComposeUiTest {
        val vm = openPicker("text") { update { it.copy(textColor = "#123456") } }
        val before = vm.form.value

        press(Res.string.qa_admin_cancel)

        awaitThat { !exists(UiTags.COLOR_PICKER) }
        assertEquals(before, vm.form.value)
    }

    @Test
    fun theDurationMovesInHalfSeconds() = runComposeUiTest {
        val vm = AnnouncementsViewModel(settings, sender)
        showAnnouncements(vm)

        onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.SetProgress))
            .performSemanticsAction(SemanticsActions.SetProgress) { it(2.6f) }

        awaitThat { vm.form.value.animationDuration == 2_500 }
        assertTrue(isShowing("2.5"))
    }

    @Test
    fun savedAnnouncementsAreThereWhenTheTabOpens() = runComposeUiTest {
        AnnouncementsViewModel(settings, sender).apply {
            update { it.copy(type = AnnouncementType.TEXT, text = "Coffee in the hall") }
            saveCurrent()
        }
        showTab()

        assertFalse(exists(UiTags.ANNOUNCE_NO_SAVED))
        assertTrue(isShowing("Coffee in the hall"))
    }
}
