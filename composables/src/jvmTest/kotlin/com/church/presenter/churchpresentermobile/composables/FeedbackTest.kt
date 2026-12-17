@file:OptIn(ExperimentalTestApi::class)

package com.church.presenter.churchpresentermobile.composables

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.dialog.AlertDialog
import com.church.presenter.churchpresentermobile.composables.dialog.FullScreenDialog
import com.church.presenter.churchpresentermobile.composables.feedback.Banner
import com.church.presenter.churchpresentermobile.composables.feedback.EmptyState
import com.church.presenter.churchpresentermobile.composables.feedback.InlineMessage
import com.church.presenter.churchpresentermobile.composables.feedback.SectionHeader
import com.church.presenter.churchpresentermobile.composables.feedback.Toast
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHost
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.composables.live.LiveBar
import com.church.presenter.churchpresentermobile.composables.live.LiveChip
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.LiveBarLabels
import com.church.presenter.churchpresentermobile.composables.model.LiveState
import com.church.presenter.churchpresentermobile.composables.model.MessageIntent
import com.church.presenter.churchpresentermobile.composables.model.ProgressStatus
import com.church.presenter.churchpresentermobile.composables.model.UploadOverlayLabels
import com.church.presenter.churchpresentermobile.composables.progress.LinearProgress
import com.church.presenter.churchpresentermobile.composables.progress.UploadOverlay
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_music_note
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test
import kotlin.test.assertEquals

class FeedbackTest {

    @Test
    fun everyBannerIntentShowsItsText() = runComposeUiTest {
        themed(dark = true) {
            Column { MessageIntent.entries.forEach { Banner("$it happened", it) } }
        }
        MessageIntent.entries.forEach { onNodeWithText("$it happened").assertExists() }
    }

    @Test
    fun inlineMessagesAndTheSectionHeaderShowTheirText() = runComposeUiTest {
        themed {
            Column {
                InlineMessage("Too long", MessageIntent.Warning)
                SectionHeader("Recent", trailing = "12")
                SectionHeader("Older")
                Toast("Song is now live on screen")
            }
        }
        onNodeWithText("Too long").assertExists()
        onNodeWithText("RECENT").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        onNodeWithText("12").assertExists()
        onNodeWithText("Song is now live on screen").assertExists()
    }

    @Test
    fun aToastShowsForThreeSecondsAndTheNextWaitsItsTurn() = runComposeUiTest {
        mainClock.autoAdvance = false
        themed {
            val state = remember { ToastHostState() }
            LaunchedEffect(Unit) { state.show("First") }
            LaunchedEffect(Unit) { state.show("Second") }
            ToastHost(state)
        }
        mainClock.advanceTimeBy(FRAME)
        onNodeWithText("First").assertExists()
        onNodeWithText("Second").assertDoesNotExist()
        mainClock.advanceTimeBy(TOAST + FADE)
        onNodeWithText("First").assertDoesNotExist()
        onNodeWithText("Second").assertExists()
        mainClock.advanceTimeBy(TOAST + FADE)
        onNodeWithText("Second").assertDoesNotExist()
    }

    @Test
    fun anEmptyStateOffersItsActions() = runComposeUiTest {
        var tries = 0
        themed {
            EmptyState(
                icon = vectorResource(IconsRes.drawable.ic_music_note),
                title = "No songs yet",
                body = "Sync from your computer",
                action = {
                    StandardButton("Try again", { tries++ }, hierarchy = ButtonHierarchy.Secondary, fullWidth = true)
                },
                secondaryAction = { StandardButton("Set up", {}, hierarchy = ButtonHierarchy.Tertiary) },
            )
        }
        onNodeWithText("No songs yet").assertExists()
        onNodeWithText("Sync from your computer").assertExists()
        onNodeWithText("Set up").assertExists()
        onNodeWithText("Try again").performClick()
        assertEquals(1, tries)
    }

    @Test
    fun anEmptyStateNeedsOnlyATitle() = runComposeUiTest {
        themed { EmptyState(vectorResource(IconsRes.drawable.ic_music_note), "Nothing here") }
        onNodeWithText("Nothing here").assertExists()
    }

    @Test
    fun theDialogAsksAndEachAnswerReachesItsCallback() = runComposeUiTest {
        var kept = 0
        var discarded = 0
        themed {
            AlertDialog(
                title = "Discard changes?",
                text = "Your edits will be lost.",
                onDismissRequest = { kept++ },
                dismiss = { StandardButton("Keep editing", { kept++ }, hierarchy = ButtonHierarchy.Tertiary) },
                confirm = {
                    StandardButton(
                        "Discard",
                        { discarded++ },
                        hierarchy = ButtonHierarchy.Tertiary,
                        intent = ButtonIntent.Critical,
                    )
                },
            )
        }
        onNodeWithText("Discard changes?").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        onNodeWithText("Your edits will be lost.").assertExists()
        onNodeWithText("Keep editing").performClick()
        onNodeWithText("Discard").performClick()
        assertEquals(1, kept)
        assertEquals(1, discarded)
    }

    @Test
    fun onAWideScreenAnAlertDialogIsAsWideAsMaterials() = runComposeUiTest {
        themed {
            AlertDialog(
                title = "Clear the whole canvas?",
                text = "Every page is removed.",
                onDismissRequest = {},
                confirm = { StandardButton("Clear", {}, hierarchy = ButtonHierarchy.Tertiary) },
                modifier = Modifier.testTag("alert"),
            )
        }
        // The tag sits outside the card's 24dp screen margin, so the 560dp card measures 608.
        val alert = onNodeWithTag("alert").getUnclippedBoundsInRoot().width
        assertEquals(560.dp + 24.dp * 2, alert)
    }

    @Test
    fun aLongDialogBodyScrollsRatherThanBeingCutOff() = runComposeUiTest {
        themed {
            AlertDialog(
                title = "Licence",
                text = "Terms. ".repeat(400),
                onDismissRequest = {},
                confirm = { StandardButton("Done", {}, hierarchy = ButtonHierarchy.Tertiary) },
            )
        }
        onNode(hasText("Terms.", substring = true) and hasScrollAction()).assertExists()
    }

    @Test
    fun aDialogWithItsOwnBodyShowsTheBodyTheIconAndBothAnswers() = runComposeUiTest {
        var saved = 0
        var cancelled = 0
        themed {
            AlertDialog(
                title = "Rename",
                onDismissRequest = { cancelled++ },
                confirm = { StandardButton("Save", { saved++ }, hierarchy = ButtonHierarchy.Tertiary) },
                dismiss = { StandardButton("Cancel", { cancelled++ }, hierarchy = ButtonHierarchy.Tertiary) },
                icon = { Icon(vectorResource(IconsRes.drawable.ic_music_note), contentDescription = "Song") },
            ) {
                Text("A field goes here")
            }
        }
        onNodeWithText("Rename").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        onNodeWithText("A field goes here").assertExists()
        onNodeWithContentDescription("Song").assertExists()
        onNodeWithText("Save").performClick()
        onNodeWithText("Cancel").performClick()
        assertEquals(1, saved)
        assertEquals(1, cancelled)
    }

    @Test
    fun aFullScreenDialogShowsItsContentAndItsContentCanCloseIt() = runComposeUiTest {
        var open by mutableStateOf(true)
        themed {
            if (open) {
                FullScreenDialog(onDismissRequest = { open = false }) {
                    StandardButton("Close camera", { open = false })
                }
            }
        }
        onNodeWithText("Close camera").assertExists().performClick()
        waitForIdle()
        onNodeWithText("Close camera").assertDoesNotExist()
    }

    @Test
    fun theLiveChipSaysLiveOrBlankInCapitals() = runComposeUiTest {
        var taps = 0
        themed {
            Column {
                LiveChip(LiveState.Live, "Live", { taps++ }, position = "3/8")
                LiveChip(LiveState.Blank, "Blank", {})
            }
        }
        onNodeWithText("BLANK").assertExists()
        onNodeWithText("3/8").assertExists()
        onNodeWithText("LIVE").performClick()
        assertEquals(1, taps)
    }

    @Test
    fun theLiveBarDisablesPreviousOnTheFirstSlide() = runComposeUiTest {
        var next = 0
        var blank = 0
        themed {
            LiveBar(
                title = "Amazing Grace",
                labels = LABELS,
                onPrevious = {},
                onNext = { next++ },
                onToggleBlank = { blank++ },
                position = "1/6",
                hasPrevious = false,
                thumbnail = { androidx.compose.foundation.text.BasicText("thumb") },
            )
        }
        onNodeWithText("Amazing Grace").assertExists()
        onNodeWithText("1/6").assertExists()
        onNodeWithText("thumb").assertExists()
        onNodeWithContentDescription("Previous slide").assertIsNotEnabled()
        onNodeWithContentDescription("Next slide").performClick()
        onNodeWithContentDescription("Blank screen").performClick()
        assertEquals(1, next)
        assertEquals(1, blank)
    }

    @Test
    fun aBlankDockedLiveBarStillWorks() = runComposeUiTest {
        var previous = 0
        themed(dark = true) {
            LiveBar("Psalm 23", LABELS, { previous++ }, {}, {}, hasNext = false, floating = false)
        }
        onNodeWithContentDescription("Next slide").assertIsNotEnabled()
        onNodeWithContentDescription("Previous slide").performClick()
        assertEquals(1, previous)
    }

    @Test
    fun progressBarsReportTheirProgress() = runComposeUiTest {
        themed {
            Column {
                LinearProgress(0.25f, ProgressStatus.Running)
                LinearProgress(null, ProgressStatus.Running)
                LinearProgress(null, ProgressStatus.Finished)
            }
        }
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.ProgressBarRangeInfo].current }
            .let { assertEquals(listOf(0.25f, 0f, 1f), it) }
    }

    @Test
    fun aFailedUploadOffersRetryAndCancel() = runComposeUiTest {
        var retries = 0
        var cancels = 0
        themed {
            UploadOverlay(
                title = "Couldn't send",
                progress = 0.4f,
                status = ProgressStatus.Failed,
                labels = UploadOverlayLabels("Retry", "Cancel"),
                onRetry = { retries++ },
                onCancel = { cancels++ },
                detail = "40% · 3 of 7 MB",
                fileName = "photo.jpg",
            )
        }
        onNodeWithText("40% · 3 of 7 MB").assertExists()
        onNodeWithText("photo.jpg").assertExists()
        onNodeWithText("Retry").performClick()
        onNodeWithText("Cancel").performClick()
        assertEquals(1, retries)
        assertEquals(1, cancels)
    }

    @Test
    fun aRunningUploadOffersNoButtons() = runComposeUiTest {
        themed(dark = true) {
            UploadOverlay("Sending", null, ProgressStatus.Paused, UploadOverlayLabels("Retry", "Cancel"), {}, {})
        }
        onNodeWithText("Sending").assertExists()
        onNodeWithText("Retry").assertDoesNotExist()
    }

    private companion object {
        const val FRAME = 16L
        const val TOAST = 3_000L
        const val FADE = 500L
        val LABELS = LiveBarLabels(previous = "Previous slide", next = "Next slide", blank = "Blank screen")
    }
}
