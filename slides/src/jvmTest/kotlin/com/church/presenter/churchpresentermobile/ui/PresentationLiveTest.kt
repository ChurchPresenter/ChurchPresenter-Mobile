package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.DemoData
import com.church.presenter.churchpresentermobile.model.Presentation
import com.church.presenter.churchpresentermobile.model.PresentationSlide
import com.church.presenter.churchpresentermobile.model.UploadPresentationResponse
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The deck list while it stays open: thumbnails arriving, its inputs changing, and its own view model. */
@OptIn(ExperimentalTestApi::class)
class PresentationLiveTest {

    private val settings = AppSettings(InMemorySettingsStorage())

    private fun deckWithThumbnails(id: String = "sermon", slides: Int = 3) = Presentation(
        id = id,
        fileName = "$id.pptx",
        slideTotal = slides,
        slides = (0 until slides).map { PresentationSlide(slideIndex = it, thumbnailUrl = "/$id/$it") },
    )

    @Test
    fun everySlidesThumbnailIsFetchedFromTheDesktopsAddress() = runComposeUiTest {
        val thumbnails = FakeThumbnails()
        val vm = FakeDeckDesktop(decks = listOf(deckWithThumbnails())).viewModel()
        showScreen {
            PresentationScreen(
                appSettings = settings,
                settingsSaveToken = 0,
                imageLoader = thumbnails.loader,
                providedViewModel = vm,
            )
        }

        val desk = "http://${settings.host}:${settings.port}"
        awaitThat { thumbnails.asked.toSet() == (0..2).map { "$desk/sermon/$it" }.toSet() }
    }

    @Test
    fun aSlideShowsItsNumberUntilItsThumbnailArrives() = runComposeUiTest {
        val arrived = CompletableDeferred<Unit>()
        val vm = FakeDeckDesktop(decks = listOf(deckWithThumbnails())).viewModel()
        showScreen {
            PresentationScreen(
                appSettings = settings,
                settingsSaveToken = 0,
                imageLoader = FakeThumbnails(arrived).loader,
                providedViewModel = vm,
            )
        }
        awaitThat { isShowing("2") }

        arrived.complete(Unit)

        awaitThat { !isShowing("2") }
        assertTrue(exists(UiTags.presentationSlide("sermon", 1)))
    }

    @Test
    fun theDemoShowsItsOwnDecksWithNoDesktop() = runComposeUiTest {
        showScreen {
            WithViewModelStore {
                PresentationScreen(
                    appSettings = settings,
                    isDemoMode = true,
                    settingsSaveToken = 0,
                    imageLoader = FakeThumbnails().loader,
                )
            }
        }

        awaitThat { isShowing(DemoData.presentations.first().displayName) }
        assertTrue(exists(UiTags.PRESENTATION_UPLOAD_BLOCKED))
    }

    @Test
    fun theLiveSlideStaysLiveWhenTheScreenChangesAroundIt() = runComposeUiTest {
        var theme by mutableStateOf(ThemeMode.DARK)
        var uploads by mutableStateOf(true)
        var tag by mutableStateOf("before")
        val vm = FakeDeckDesktop().viewModel()
        showThemed({ theme }) {
            PresentationScreen(
                appSettings = settings,
                settingsSaveToken = 0,
                imageLoader = offlineImageLoader(),
                canUploadFiles = uploads,
                providedViewModel = vm,
                modifier = Modifier.testTag(tag),
            )
        }
        awaitThat { exists(UiTags.presentationSlide("sermon", 1)) }
        click(UiTags.presentationSlide("sermon", 1))
        awaitThat { vm.isProjecting.value }

        theme = ThemeMode.LIGHT
        waitForIdle()
        tag = "after"
        waitForIdle()
        uploads = false

        awaitThat { exists(UiTags.PRESENTATION_UPLOAD_BLOCKED) }
        assertFalse(exists(UiTags.PRESENTATION_UPLOAD))
        assertTrue(exists("after"))
        onNodeWithTag(UiTags.presentationSlide("sermon", 1)).assertIsSelected()
    }

    @Test
    fun anotherDesktopsDecksReplaceTheFirst() = runComposeUiTest {
        val second = FakeDeckDesktop(decks = listOf(deck(id = "easter", fileName = "Easter.pptx", slides = 1)))
            .viewModel()
        var vm by mutableStateOf(FakeDeckDesktop().viewModel())
        var loader by mutableStateOf(FakeThumbnails().loader)
        showScreen {
            PresentationScreen(
                appSettings = settings,
                settingsSaveToken = 0,
                imageLoader = loader,
                canUploadFiles = true,
                providedViewModel = vm,
            )
        }
        awaitThat { isShowing("Sermon.pptx") }

        loader = FakeThumbnails().loader
        vm = second

        awaitThat { isShowing("Easter.pptx") }
        assertFalse(isShowing("Sermon.pptx"))
    }

    @Test
    fun theErrorBannerSurvivesAThemeChangeAndStillRetries() = runComposeUiTest {
        var theme by mutableStateOf(ThemeMode.DARK)
        val desktop = FakeDeckDesktop(listStatus = HttpStatusCode.InternalServerError)
        val vm = desktop.viewModel()
        showThemed({ theme }) {
            PresentationScreen(
                appSettings = settings,
                settingsSaveToken = 0,
                imageLoader = offlineImageLoader(),
                providedViewModel = vm,
            )
        }
        awaitThat { exists(UiTags.PRESENTATION_ERROR) }
        val before = desktop.listRequests.size

        theme = ThemeMode.LIGHT
        waitForIdle()
        click(UiTags.PRESENTATION_RETRY)

        awaitThat { desktop.listRequests.size > before }
    }

    @Test
    fun pullingDownAsksForTheDecksAgain() = runComposeUiTest {
        val desktop = FakeDeckDesktop()
        showPresentations(desktop.viewModel())
        awaitThat { exists(UiTags.presentationHeader("sermon")) }
        val before = desktop.listRequests.size

        onNode(hasScrollAction()).performTouchInput { swipeDown() }

        awaitThat { desktop.listRequests.size > before }
    }

    @Test
    fun theUploadButtonIsPressableWhereThereIsNoPicker() = runComposeUiTest {
        // The JVM has no system file picker: the press must do nothing, not fail.
        val desktop = FakeDeckDesktop()
        showPresentations(desktop.viewModel())
        awaitThat { exists(UiTags.PRESENTATION_UPLOAD) }

        click(UiTags.PRESENTATION_UPLOAD)

        waitForIdle()
        assertTrue(desktop.uploads.isEmpty())
        assertTrue(exists(UiTags.PRESENTATION_UPLOAD))
    }

    @Test
    fun anUploadedDeckFarDownTheListIsScrolledTo() = runComposeUiTest {
        val decks = (1..12).map { deck(id = "deck-$it", fileName = "Deck $it.pptx", slides = 5) } +
            Presentation(id = "outline", fileName = "Outline.pdf") +
            deck(id = "last", fileName = "Last.pptx", slides = 2)
        val uploaded = UploadPresentationResponse(id = "last", name = "Last.pptx")
        val vm = FakeDeckDesktop(decks = decks, upload = uploaded).viewModel()
        showPresentations(vm)
        awaitThat { exists(UiTags.presentationHeader("deck-1")) }
        assertFalse(exists(UiTags.presentationHeader("last")))

        vm.uploadPresentationFile(PickedFile(byteArrayOf(1), "Last.pptx"))

        awaitThat { exists(UiTags.presentationHeader("last")) }
    }

    @Test
    fun anUploadStaysOnScreenThroughAThemeChange() = runComposeUiTest {
        var theme by mutableStateOf(ThemeMode.DARK)
        val vm = FakeDeckDesktop(uploadDelayMs = 1_000).viewModel()
        showThemed({ theme }) {
            PresentationScreen(
                appSettings = settings,
                settingsSaveToken = 0,
                imageLoader = offlineImageLoader(),
                canUploadFiles = true,
                providedViewModel = vm,
            )
        }
        awaitThat { exists(UiTags.PRESENTATION_UPLOAD) }

        vm.uploadPresentationFile(PickedFile(byteArrayOf(1), "Sermon.pptx"))
        awaitThat { exists(UiTags.PRESENTATION_UPLOADING) }
        theme = ThemeMode.LIGHT
        waitForIdle()

        assertTrue(exists(UiTags.PRESENTATION_UPLOADING))
        awaitThat { exists(UiTags.PRESENTATION_UPLOAD) }
    }

    @Test
    fun aScreenGivenNoCallbacksStillOpensTheNamedDeckAndSchedulesIt() = runComposeUiTest {
        val vm = FakeDeckDesktop().viewModel()
        showScreen {
            PresentationScreen(
                appSettings = settings,
                settingsSaveToken = 0,
                imageLoader = offlineImageLoader(),
                pendingNavPresentationId = "notices",
                providedViewModel = vm,
            )
        }
        awaitThat { vm.selectedPresentation.value?.id == "notices" }

        click(UiTags.FAB_ADD_TO_SCHEDULE)

        awaitThat { vm.scheduleAdded.value }
    }

    @Test
    fun aRefusedUploadIsSaidOnceAndThenForgotten() = runComposeUiTest {
        val vm = FakeDeckDesktop(uploadStatus = HttpStatusCode.InternalServerError).viewModel()
        showPresentations(vm)
        awaitThat { exists(UiTags.PRESENTATION_UPLOAD) }

        vm.uploadPresentationFile(PickedFile(byteArrayOf(1), "Sermon.pptx"))

        awaitThat { vm.toastEvent.value != null }
        awaitThat { vm.toastEvent.value == null }
    }

    @Test
    fun pressingUploadWhileUploadingStartsNoSecondUpload() = runComposeUiTest {
        val desktop = FakeDeckDesktop(uploadDelayMs = 1_000)
        val vm = desktop.viewModel()
        showPresentations(vm)
        awaitThat { exists(UiTags.PRESENTATION_UPLOAD) }
        vm.uploadPresentationFile(PickedFile(byteArrayOf(1), "Sermon.pptx"))
        awaitThat { exists(UiTags.PRESENTATION_UPLOADING) }

        click(UiTags.PRESENTATION_UPLOADING)

        awaitThat { !vm.isUploading.value }
        assertTrue(desktop.uploads.size == 1)
    }
}
