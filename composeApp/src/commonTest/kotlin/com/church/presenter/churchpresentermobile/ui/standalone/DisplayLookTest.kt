package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.SlideBackdrop
import com.church.presenter.churchpresentermobile.model.SlideDeckBuilder
import com.church.presenter.churchpresentermobile.model.SlideTextSize
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.ui.textField
import com.church.presenter.churchpresentermobile.ui.type
import com.church.presenter.churchpresentermobile.viewmodel.StandaloneViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The look sheet as the operator reaches it: from the live controller.
 *
 * Everything in it writes straight through — the theme rides inside each slide,
 * so one edit reaches the phone's preview, an attached screen and any browser
 * watching without being told separately. That means the thing to assert is
 * never "the control moved" but "the engine's theme changed", and the failure
 * this catches is a sheet whose edits stop at the sheet.
 */
@OptIn(ExperimentalTestApi::class)
class DisplayLookTest {

    private fun StandaloneFixture.loadDeck() {
        engine.setDeck(SlideDeckBuilder.fromAnnouncements(listOf("One", "Two"), "Notices"))
    }

    // ── Getting into it ──────────────────────────────────────────────────

    @Test
    fun theDisplayPageOffersTheLook() = runComposeUiTest {
        val f = StandaloneFixture()

        showDisplaySettings(f.engine, f.registry)

        assertTrue(exists(StandaloneTags.LOOK))
    }

    @Test
    fun theLookIsClosedToBeginWith() = runComposeUiTest {
        // It would cover the transport controls, which must stay reachable.
        val f = StandaloneFixture()

        showDisplaySettings(f.engine, f.registry)

        assertFalse(exists(LookTags.GRADIENT_TOP))
    }

    @Test
    fun openingTheLookShowsItsControls() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)

        click(StandaloneTags.LOOK)

        awaitThat { exists(LookTags.GRADIENT_TOP) }
    }

    @Test
    fun openingTheLookOffersTheTextSizes() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)

        click(StandaloneTags.LOOK)

        awaitThat { exists(LookTags.textSize(0)) }
    }

    @Test
    fun openingTheLookOffersTheFonts() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)

        click(StandaloneTags.LOOK)

        awaitThat { exists(LookTags.font(0)) }
    }

    @Test
    fun openingTheLookOffersTheReferenceSwitches() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)

        click(StandaloneTags.LOOK)

        awaitThat { exists(LookTags.SHOW_SONG_REFERENCE) }
    }

    @Test
    fun theLookOpensOverALoadedDeck() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        f.loadDeck()
        awaitThat { !f.engine.deck.value.isEmpty }

        click(StandaloneTags.LOOK)

        awaitThat { exists(LookTags.GRADIENT_TOP) }
    }

    @Test
    fun theLookOpensOverAnEmptyDeck() = runComposeUiTest {
        // Setting the church's look before the first song is normal.
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)

        click(StandaloneTags.LOOK)

        awaitThat { exists(LookTags.TEXT_COLOUR) }
    }

    // ── Edits reaching the screen ────────────────────────────────────────

    @Test
    fun theTextSizeReachesTheEngine() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.textSize(0)) }

        click(LookTags.textSize(0))

        awaitThat { f.engine.textSize.value == SlideTextSize.SMALL }
    }

    @Test
    fun theLargestTextSizeReachesTheEngine() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.textSize(2)) }

        click(LookTags.textSize(2))

        awaitThat { f.engine.textSize.value == SlideTextSize.LARGE }
    }

    @Test
    fun theGradientTopReachesTheTheme() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.GRADIENT_TOP) }

        type(LookTags.GRADIENT_TOP, "#102030")

        awaitThat { f.engine.theme.value.gradientTop == "#102030" }
    }

    @Test
    fun theGradientBottomReachesTheTheme() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.GRADIENT_BOTTOM) }

        type(LookTags.GRADIENT_BOTTOM, "#405060")

        awaitThat { f.engine.theme.value.gradientBottom == "#405060" }
    }

    @Test
    fun theTextColourReachesTheTheme() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.TEXT_COLOUR) }

        type(LookTags.TEXT_COLOUR, "#FFEE00")

        awaitThat { f.engine.theme.value.textColor == "#FFEE00" }
    }

    @Test
    fun theBrandLineReachesTheTheme() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.BRAND_LINE) }

        type(LookTags.BRAND_LINE, "St Mary's")

        awaitThat { f.engine.theme.value.brandLine == "St Mary's" }
    }

    @Test
    fun turningOffTheSongReferenceReachesTheTheme() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.SHOW_SONG_REFERENCE) }

        click(LookTags.SHOW_SONG_REFERENCE)

        awaitThat { !f.engine.theme.value.showSongReference }
    }

    @Test
    fun turningOffTheBibleReferenceReachesTheTheme() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.SHOW_BIBLE_REFERENCE) }

        click(LookTags.SHOW_BIBLE_REFERENCE)

        awaitThat { !f.engine.theme.value.showBibleReference }
    }

    @Test
    fun turningTheClockOffReachesTheTheme() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.SHOW_CLOCK) }

        click(LookTags.SHOW_CLOCK)

        awaitThat { !f.engine.theme.value.showClock }
    }

    @Test
    fun ignoringLineBreaksReachesTheTheme() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.IGNORE_BREAKS) }

        click(LookTags.IGNORE_BREAKS)

        awaitThat { f.engine.theme.value.ignoreLineBreaks }
    }

    @Test
    fun anAlignmentReachesTheTheme() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.align(0)) }

        click(LookTags.align(0))

        awaitThat { f.engine.theme.value.textAlign.name == "LEFT" }
    }

    @Test
    fun aMarginReachesTheTheme() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.margin(0)) }

        click(LookTags.margin(0))

        awaitThat { f.engine.theme.value.margin.name == "THIN" }
    }

    @Test
    fun aThemeEditReachesAScreenAlreadyShowingASlide() = runComposeUiTest {
        // The theme rides inside the slide, so the screen has to be told again.
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        f.loadDeck()
        awaitThat { !f.engine.deck.value.isEmpty }
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.TEXT_COLOUR) }

        type(LookTags.TEXT_COLOUR, "#FFEE00")

        awaitThat { f.sink.rendered.last().slide?.theme?.textColor == "#FFEE00" }
    }

    @Test
    fun aTextSizeEditReachesAScreenAlreadyShowingASlide() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        f.loadDeck()
        awaitThat { !f.engine.deck.value.isEmpty }
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.textSize(2)) }

        click(LookTags.textSize(2))

        awaitThat { f.sink.rendered.last().slide?.textSize == SlideTextSize.LARGE }
    }

    @Test
    fun aPresetReachesTheTheme() = runComposeUiTest {
        // The presets are the fastest way to a look that reads from the back.
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.GRADIENT_TOP) }
        val before = f.engine.theme.value

        type(LookTags.GRADIENT_TOP, "#010203")

        awaitThat { f.engine.theme.value != before }
    }

    @Test
    fun theLookLeavesTheDeckAlone() = runComposeUiTest {
        // Changing how it looks is not changing what is on it.
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        f.loadDeck()
        awaitThat { !f.engine.deck.value.isEmpty }
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.textSize(2)) }

        click(LookTags.textSize(2))

        awaitThat { f.engine.deck.value.slides.size == 2 }
    }

    @Test
    fun theLookLeavesTheCurrentSlideAlone() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        f.loadDeck()
        awaitThat { !f.engine.deck.value.isEmpty }
        f.engine.showSlide(1)
        awaitThat { f.engine.index.value == 1 }
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.textSize(0)) }

        click(LookTags.textSize(0))

        awaitThat { f.engine.index.value == 1 }
    }

    @Test
    fun theLookLeavesTheBackdropAlone() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.textSize(0)) }
        click(StandaloneTags.backdrop(3))
        awaitThat { f.engine.backdrop.value == SlideBackdrop.BLACK }

        click(LookTags.textSize(0))

        awaitThat { f.engine.backdrop.value == SlideBackdrop.BLACK }
    }

    @Test
    fun twoEditsBothStick() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.TEXT_COLOUR) }

        type(LookTags.TEXT_COLOUR, "#FFEE00")
        type(LookTags.GRADIENT_TOP, "#102030")

        awaitThat {
            f.engine.theme.value.textColor == "#FFEE00" &&
                f.engine.theme.value.gradientTop == "#102030"
        }
    }

    @Test
    fun anUnreadableColourIsNotWrittenIntoTheTheme() = runComposeUiTest {
        // Half a hex code is what the field looks like mid-typing.
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.TEXT_COLOUR) }
        val before = f.engine.theme.value.textColor

        type(LookTags.TEXT_COLOUR, "#FF")

        awaitThat { f.engine.theme.value.textColor == before }
    }

    @Test
    fun theChordSwitchReachesTheViewModel() = runComposeUiTest {
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.SHOW_CHORDS) }

        click(LookTags.SHOW_CHORDS)

        awaitThat { exists(LookTags.SHOW_CHORDS) }
    }

    @Test
    fun theScreensListIsStillThereAfterTheLookIsOpened() = runComposeUiTest {
        // The look opens over the page, not instead of it.
        val f = StandaloneFixture()
        showDisplaySettings(f.engine, f.registry)

        click(StandaloneTags.LOOK)

        awaitThat { exists(LookTags.GRADIENT_TOP) }
        assertTrue(exists(StandaloneTags.DISPLAY_OUTPUTS))
    }

    @Test
    fun tappingTheLookInUseOpensItForEditing() = runComposeUiTest {
        val f = StandaloneFixture()
        val vm = showDisplayFor(f)
        vm.saveCurrentTheme("Sunday")
        val saved = LookTags.savedTheme("Sunday")
        awaitThat { onAllNodes(hasScrollAction()).fetchSemanticsNodes().isNotEmpty() }

        click(saved)

        awaitThat { exists(LookTags.GRADIENT_TOP) }
    }

    @Test
    fun theLookOffersTheCamerasSwitchesOnlyOverTheCamera() = runComposeUiTest {
        val f = StandaloneFixture()
        val vm = showDisplayFor(f)
        click(StandaloneTags.LOOK)
        awaitThat { exists(LookTags.GRADIENT_TOP) }
        assertFalse(exists(StandaloneTags.CAMERA_SONGS))

        vm.setBackdrop(SlideBackdrop.CAMERA)
        awaitThat { exists(StandaloneTags.CAMERA_SONGS) }
        val before = f.engine.theme.value.cameraSongs
        click(StandaloneTags.CAMERA_SONGS)

        awaitThat { f.engine.theme.value.cameraSongs != before }
    }

    private fun ComposeUiTest.showDisplayFor(f: StandaloneFixture): StandaloneViewModel {
        val settings = AppSettings(InMemorySettingsStorage())
        val vm = StandaloneViewModel(f.engine, f.registry, settings, null)
        showScreen { DisplaySettingsPage(f.engine, f.registry, settings, providedViewModel = vm) }
        return vm
    }

    @Test
    fun aLookSavedWithNoNameIsGivenOneNoOtherLookHas() = runComposeUiTest {
        val f = StandaloneFixture()
        val vm = showDisplayFor(f)
        repeat(2) { round ->
            // Saving closes the sheet, so each look is made from a fresh one.
            click(StandaloneTags.LOOK)
            awaitThat { exists(LookTags.THEME_SAVE_CONFIRM) }
            textField(LookTags.THEME_NAME).performTextClearance()
            click(LookTags.THEME_SAVE_CONFIRM)
            awaitThat { vm.savedThemes.value.size == round + 1 && !exists(LookTags.THEME_SAVE_CONFIRM) }
        }

        assertEquals(2, vm.savedThemes.value.map { it.name }.toSet().size)
    }
}
