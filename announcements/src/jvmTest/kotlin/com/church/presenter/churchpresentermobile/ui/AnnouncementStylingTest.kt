package com.church.presenter.churchpresentermobile.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AnnouncementAnimation
import com.church.presenter.churchpresentermobile.model.AnnouncementType
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.viewmodel.AnnouncementsViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The half of the announcement composer that decides how a notice *looks* —
 * the timers, the colors, the size and the animation.
 *
 * The timer types are the part worth pinning hardest: each one asks for a
 * different set of numbers, and a stepper that runs past its limit sends the
 * desktop a countdown of 60 minutes or −1 seconds. The preview is the operator's
 * only sight of the result before a room full of people gets it.
 */
@OptIn(ExperimentalTestApi::class)
class AnnouncementStylingTest {

    private fun vm(): AnnouncementsViewModel =
        AnnouncementsViewModel(AppSettings(InMemorySettingsStorage()), FakeWsSender())

    /**
     * Presses one end of the stepper tagged [tag]: the plus when [up], else the minus.
     *
     * The shared Stepper tags neither button, and on wasm their content descriptions resolve
     * to empty strings, so the two ends are told apart the way the operator tells them apart:
     * the minus sits left of the number and the plus right of it.
     */
    private fun ComposeUiTest.step(tag: String, up: Boolean) {
        tagged(tag).performScrollTo()
        val ends = onAllNodes(hasClickAction() and hasAnyAncestor(hasTestTag(tag))).fetchSemanticsNodes()
        // Unclipped: a stepper below the fold has an empty clipped box, so both ends would tie.
        val end = if (up) ends.maxBy { it.positionInRoot.x } else ends.minBy { it.positionInRoot.x }
        onNode(SemanticsMatcher("stepper end ${end.id}") { it.id == end.id })
            .performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun ComposeUiTest.chooseType(type: AnnouncementType) =
        click(UiTags.announceType(type.name))

    // ── Which fields each kind of notice asks for ────────────────────────

    @Test
    fun aTextNoticeAsksForWords() = runComposeUiTest {
        showAnnouncements(vm())

        assertTrue(exists(UiTags.ANNOUNCE_TEXT))
    }

    @Test
    fun aTextNoticeAsksForNoTimes() = runComposeUiTest {
        showAnnouncements(vm())

        assertFalse(exists(UiTags.ANNOUNCE_COUNTDOWN_FIELDS))
        assertFalse(exists(UiTags.ANNOUNCE_UNTIL_FIELDS))
    }

    @Test
    fun aCountdownAsksForADuration() = runComposeUiTest {
        showAnnouncements(vm())

        chooseType(AnnouncementType.COUNTDOWN)

        assertTrue(exists(UiTags.ANNOUNCE_COUNTDOWN_FIELDS))
    }

    @Test
    fun aCountdownAsksForHoursMinutesAndSeconds() = runComposeUiTest {
        showAnnouncements(vm())

        chooseType(AnnouncementType.COUNTDOWN)

        assertTrue(exists(UiTags.ANNOUNCE_HOURS))
        assertTrue(exists(UiTags.ANNOUNCE_MINUTES))
        assertTrue(exists(UiTags.ANNOUNCE_SECONDS))
    }

    @Test
    fun aCountdownAsksForNoWords() = runComposeUiTest {
        showAnnouncements(vm())

        chooseType(AnnouncementType.COUNTDOWN)

        assertFalse(exists(UiTags.ANNOUNCE_TEXT))
    }

    @Test
    fun aCountdownToATimeAsksForThatTime() = runComposeUiTest {
        showAnnouncements(vm())

        chooseType(AnnouncementType.COUNTDOWN_TO_TIME)

        assertTrue(exists(UiTags.ANNOUNCE_UNTIL_FIELDS))
    }

    @Test
    fun aCountdownToATimeAsksForAnHourAndAMinute() = runComposeUiTest {
        showAnnouncements(vm())

        chooseType(AnnouncementType.COUNTDOWN_TO_TIME)

        assertTrue(exists(UiTags.ANNOUNCE_TARGET_HOUR))
        assertTrue(exists(UiTags.ANNOUNCE_TARGET_MINUTE))
    }

    @Test
    fun aCountdownToATimeAsksForNoDuration() = runComposeUiTest {
        // The two are different questions; showing both would let the operator
        // fill in one and have the other sent.
        showAnnouncements(vm())

        chooseType(AnnouncementType.COUNTDOWN_TO_TIME)

        assertFalse(exists(UiTags.ANNOUNCE_COUNTDOWN_FIELDS))
    }

    @Test
    fun aClockAsksForNothingButExplainsItself() = runComposeUiTest {
        showAnnouncements(vm())

        chooseType(AnnouncementType.CLOCK)

        assertTrue(exists(UiTags.ANNOUNCE_TIMER_DESC))
        assertFalse(exists(UiTags.ANNOUNCE_TEXT))
    }

    @Test
    fun aCountUpAsksForNothingButExplainsItself() = runComposeUiTest {
        showAnnouncements(vm())

        chooseType(AnnouncementType.COUNT_UP)

        assertTrue(exists(UiTags.ANNOUNCE_TIMER_DESC))
    }

    @Test
    fun aClockAsksForNoTimes() = runComposeUiTest {
        showAnnouncements(vm())

        chooseType(AnnouncementType.CLOCK)

        assertFalse(exists(UiTags.ANNOUNCE_COUNTDOWN_FIELDS))
        assertFalse(exists(UiTags.ANNOUNCE_UNTIL_FIELDS))
    }

    @Test
    fun goingBackToTextAsksForWordsAgain() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        chooseType(AnnouncementType.COUNTDOWN)

        chooseType(AnnouncementType.TEXT)

        assertTrue(exists(UiTags.ANNOUNCE_TEXT))
    }

    @Test
    fun everyKindOfNoticeIsOffered() = runComposeUiTest {
        showAnnouncements(vm())

        AnnouncementType.entries.forEach { type ->
            assertTrue(exists(UiTags.announceType(type.name)), "missing ${type.name}")
        }
    }

    // ── The steppers ─────────────────────────────────────────────────────

    @Test
    fun aCountdownOpensOnFiveMinutes() = runComposeUiTest {
        // The default a service actually uses; starting at zero would mean
        // every countdown began with the operator tapping.
        val viewModel = vm()
        showAnnouncements(viewModel)
        chooseType(AnnouncementType.COUNTDOWN)

        assertEquals(0, viewModel.form.value.hours)
        assertEquals(5, viewModel.form.value.minutes)
    }

    @Test
    fun addingMinutesRaisesTheCountdown() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        chooseType(AnnouncementType.COUNTDOWN)

        val before = viewModel.form.value.minutes
        step(UiTags.ANNOUNCE_MINUTES, up = true)

        assertEquals(before + 1, viewModel.form.value.minutes)
    }

    @Test
    fun addingMinutesTwiceRaisesItTwice() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        chooseType(AnnouncementType.COUNTDOWN)

        val before = viewModel.form.value.minutes
        step(UiTags.ANNOUNCE_MINUTES, up = true)
        step(UiTags.ANNOUNCE_MINUTES, up = true)

        assertEquals(before + 2, viewModel.form.value.minutes)
    }

    @Test
    fun takingMinutesOffLowersTheCountdown() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        chooseType(AnnouncementType.COUNTDOWN)
        val before = viewModel.form.value.minutes
        step(UiTags.ANNOUNCE_MINUTES, up = true)
        step(UiTags.ANNOUNCE_MINUTES, up = true)

        step(UiTags.ANNOUNCE_MINUTES, up = false)

        assertEquals(before + 1, viewModel.form.value.minutes)
    }

    @Test
    fun aCountdownNeverGoesBelowZero() = runComposeUiTest {
        // A negative duration is not a countdown the desktop can run.
        val viewModel = vm()
        showAnnouncements(viewModel)
        chooseType(AnnouncementType.COUNTDOWN)
        repeat(10) { step(UiTags.ANNOUNCE_MINUTES, up = false) }

        assertEquals(0, viewModel.form.value.minutes)
    }

    @Test
    fun secondsStopAtFiftyNine() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        chooseType(AnnouncementType.COUNTDOWN)
        repeat(62) { step(UiTags.ANNOUNCE_SECONDS, up = true) }

        assertEquals(59, viewModel.form.value.seconds)
    }

    @Test
    fun hoursStopAtTwentyThree() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        chooseType(AnnouncementType.COUNTDOWN)
        repeat(26) { step(UiTags.ANNOUNCE_HOURS, up = true) }

        assertEquals(23, viewModel.form.value.hours)
    }

    @Test
    fun theStepperShowsTheNumberItHolds() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        chooseType(AnnouncementType.COUNTDOWN)

        repeat(3) { step(UiTags.ANNOUNCE_MINUTES, up = true) }

        assertTrue(exists(UiTags.ANNOUNCE_MINUTES))
        assertTrue(isShowing(viewModel.form.value.minutes.toString()))
    }

    @Test
    fun eachStepperMovesOnlyItsOwnNumber() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        chooseType(AnnouncementType.COUNTDOWN)

        val minutes = viewModel.form.value.minutes
        val seconds = viewModel.form.value.seconds
        step(UiTags.ANNOUNCE_HOURS, up = true)

        assertEquals(1, viewModel.form.value.hours)
        assertEquals(minutes, viewModel.form.value.minutes)
        assertEquals(seconds, viewModel.form.value.seconds)
    }

    @Test
    fun theTargetHourStopsAtTwentyThree() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        chooseType(AnnouncementType.COUNTDOWN_TO_TIME)
        repeat(30) { step(UiTags.ANNOUNCE_TARGET_HOUR, up = true) }

        assertEquals(23, viewModel.form.value.targetHour)
    }

    @Test
    fun theTargetMinuteStopsAtFiftyNine() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        chooseType(AnnouncementType.COUNTDOWN_TO_TIME)
        repeat(65) { step(UiTags.ANNOUNCE_TARGET_MINUTE, up = true) }

        assertEquals(59, viewModel.form.value.targetMinute)
    }

    @Test
    fun theTargetTimeNeverGoesBelowMidnight() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        chooseType(AnnouncementType.COUNTDOWN_TO_TIME)
        repeat(20) { step(UiTags.ANNOUNCE_TARGET_HOUR, up = false) }

        assertEquals(0, viewModel.form.value.targetHour)
    }

    // ── Font size ────────────────────────────────────────────────────────

    @Test
    fun theFontSizeStepperIsOffered() = runComposeUiTest {
        showAnnouncements(vm())

        assertTrue(exists(UiTags.ANNOUNCE_FONT_SIZE))
    }

    @Test
    fun theFontSizeGoesUpInStepsOfFour() = runComposeUiTest {
        // Four keeps the ladder short enough to walk with a thumb.
        val viewModel = vm()
        showAnnouncements(viewModel)
        val before = viewModel.form.value.fontSize

        step(UiTags.ANNOUNCE_FONT_SIZE, up = true)

        assertEquals(before + 4, viewModel.form.value.fontSize)
    }

    @Test
    fun theFontSizeGoesDownInStepsOfFour() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        val before = viewModel.form.value.fontSize

        step(UiTags.ANNOUNCE_FONT_SIZE, up = false)

        assertEquals(before - 4, viewModel.form.value.fontSize)
    }

    @Test
    fun theFontSizeStopsAtOneSixty() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        repeat(60) { step(UiTags.ANNOUNCE_FONT_SIZE, up = true) }

        assertEquals(160, viewModel.form.value.fontSize)
    }

    @Test
    fun theFontSizeStopsAtSixteen() = runComposeUiTest {
        // Below this nobody at the back can read it.
        val viewModel = vm()
        showAnnouncements(viewModel)
        repeat(60) { step(UiTags.ANNOUNCE_FONT_SIZE, up = false) }

        assertEquals(16, viewModel.form.value.fontSize)
    }

    // ── Colors ──────────────────────────────────────────────────────────

    @Test
    fun theTextColourSwatchesAreOffered() = runComposeUiTest {
        showAnnouncements(vm())

        assertTrue(exists(UiTags.announceCustomSwatch("text")))
    }

    @Test
    fun theBackgroundColourSwatchesAreOffered() = runComposeUiTest {
        showAnnouncements(vm())

        assertTrue(exists(UiTags.announceCustomSwatch("background")))
    }

    @Test
    fun pickingATextColourKeepsIt() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        val swatch = TEXT_SWATCHES.last()

        click(UiTags.announceSwatch("text", swatch))

        assertEquals(swatch, viewModel.form.value.textColor)
    }

    @Test
    fun pickingABackgroundColourKeepsIt() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        val swatch = BG_SWATCHES.last()

        click(UiTags.announceSwatch("background", swatch))

        assertEquals(swatch, viewModel.form.value.backgroundColor)
    }

    @Test
    fun aTextColourDoesNotChangeTheBackground() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        val before = viewModel.form.value.backgroundColor

        click(UiTags.announceSwatch("text", TEXT_SWATCHES.last()))

        assertEquals(before, viewModel.form.value.backgroundColor)
    }

    @Test
    fun noColourPickerIsOpenToBeginWith() = runComposeUiTest {
        showAnnouncements(vm())

        assertFalse(exists(UiTags.COLOR_PICKER))
    }

    @Test
    fun theCustomTileOpensTheColourPicker() = runComposeUiTest {
        showAnnouncements(vm())

        click(UiTags.announceCustomSwatch("text"))

        assertTrue(exists(UiTags.COLOR_PICKER))
    }

    @Test
    fun theAnimationChoiceIsOffered() = runComposeUiTest {
        showAnnouncements(vm())

        assertTrue(exists(UiTags.ANNOUNCE_ANIMATION))
    }

    @Test
    fun theAnimationMenuIsClosedToBeginWith() = runComposeUiTest {
        showAnnouncements(vm())

        assertFalse(exists(UiTags.announceAnimation(AnnouncementAnimation.entries.last().name)))
    }

    @Test
    fun tappingTheAnimationOpensItsMenu() = runComposeUiTest {
        showAnnouncements(vm())

        click(UiTags.ANNOUNCE_ANIMATION)

        assertTrue(exists(UiTags.announceAnimation(AnnouncementAnimation.entries.first().name)))
    }

    @Test
    fun theAnimationMenuListsEveryOption() = runComposeUiTest {
        showAnnouncements(vm())

        click(UiTags.ANNOUNCE_ANIMATION)

        AnnouncementAnimation.entries.forEach {
            assertTrue(exists(UiTags.announceAnimation(it.name)), "missing ${it.name}")
        }
    }

    @Test
    fun choosingAnAnimationKeepsIt() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        val choice = AnnouncementAnimation.entries.last()
        click(UiTags.ANNOUNCE_ANIMATION)

        click(UiTags.announceAnimation(choice.name))

        assertEquals(choice, viewModel.form.value.animation)
    }

    @Test
    fun choosingAnAnimationClosesTheMenu() = runComposeUiTest {
        showAnnouncements(vm())
        val choice = AnnouncementAnimation.entries.last()
        click(UiTags.ANNOUNCE_ANIMATION)

        click(UiTags.announceAnimation(choice.name))

        assertFalse(exists(UiTags.announceAnimation(choice.name)))
    }

    @Test
    fun theAnimationDurationSliderIsOffered() = runComposeUiTest {
        showAnnouncements(vm())

        assertTrue(exists(UiTags.ANNOUNCE_DURATION))
    }

    // ── The preview ──────────────────────────────────────────────────────

    @Test
    fun aPreviewIsAlwaysShown() = runComposeUiTest {
        showAnnouncements(vm())

        assertTrue(exists(UiTags.ANNOUNCE_PREVIEW))
    }

    @Test
    fun thePreviewShowsTheWordsBeingTyped() = runComposeUiTest {
        showAnnouncements(vm())

        type(UiTags.ANNOUNCE_TEXT, "Welcome to church")

        assertTrue(isShowing("Welcome to church"))
    }

    @Test
    fun thePreviewShowsACountdownAsATime() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        chooseType(AnnouncementType.COUNTDOWN)
        repeat(20) { step(UiTags.ANNOUNCE_MINUTES, up = false) }

        step(UiTags.ANNOUNCE_MINUTES, up = true)

        assertTrue(isShowing("00:01:00"))
    }

    @Test
    fun thePreviewCountsTheHoursToo() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        chooseType(AnnouncementType.COUNTDOWN)
        repeat(20) { step(UiTags.ANNOUNCE_MINUTES, up = false) }

        step(UiTags.ANNOUNCE_HOURS, up = true)

        assertTrue(isShowing("01:00:00"))
    }

    @Test
    fun thePreviewShowsAClockAsAClock() = runComposeUiTest {
        showAnnouncements(vm())

        chooseType(AnnouncementType.CLOCK)

        assertTrue(isShowing("12:00:00"))
    }

    @Test
    fun thePreviewShowsACountUpFromZero() = runComposeUiTest {
        showAnnouncements(vm())

        chooseType(AnnouncementType.COUNT_UP)

        assertTrue(isShowing("00:00"))
    }

    @Test
    fun thePreviewShowsTheTimeBeingCountedTo() = runComposeUiTest {
        val viewModel = vm()
        showAnnouncements(viewModel)
        chooseType(AnnouncementType.COUNTDOWN_TO_TIME)
        repeat(20) { step(UiTags.ANNOUNCE_TARGET_HOUR, up = false) }

        repeat(10) { step(UiTags.ANNOUNCE_TARGET_HOUR, up = true) }

        assertTrue(isShowing("10:00"))
    }

    @Test
    fun thePreviewSurvivesAnEmptyNotice() = runComposeUiTest {
        showAnnouncements(vm())

        type(UiTags.ANNOUNCE_TEXT, "")

        assertTrue(exists(UiTags.ANNOUNCE_PREVIEW))
    }
}
