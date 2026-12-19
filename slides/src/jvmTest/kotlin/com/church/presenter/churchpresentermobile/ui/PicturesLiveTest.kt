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
import com.church.presenter.churchpresentermobile.model.PictureImage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The pictures grid while it stays open: thumbnails arriving, its inputs changing, and its own view model. */
@OptIn(ExperimentalTestApi::class)
class PicturesLiveTest {

    private val settings = AppSettings(InMemorySettingsStorage())

    private fun withThumbnails(count: Int = 3) = picturesFolder(
        images = (0 until count).map {
            PictureImage(index = it, fileName = "photo-$it.jpg", thumbnailUrl = "/thumb/$it")
        },
    )

    @Test
    fun everyThumbnailIsFetchedFromTheDesktopsAddress() = runComposeUiTest {
        val thumbnails = FakeThumbnails()
        val vm = FakePictureDesktop(folder = withThumbnails()).viewModel()
        showScreen {
            PicturesScreen(
                appSettings = settings,
                settingsSaveToken = 0,
                imageLoader = thumbnails.loader,
                providedViewModel = vm,
            )
        }

        val desk = "http://${settings.host}:${settings.port}"
        awaitThat { thumbnails.asked.toSet() == (0..2).map { "$desk/thumb/$it" }.toSet() }
        awaitThat { exists(UiTags.pictureCell(2)) }
    }

    @Test
    fun aPictureCanBeChosenBeforeItsThumbnailArrives() = runComposeUiTest {
        val arrived = CompletableDeferred<Unit>()
        val vm = FakePictureDesktop(folder = withThumbnails()).viewModel()
        showScreen {
            PicturesScreen(
                appSettings = settings,
                settingsSaveToken = 0,
                imageLoader = FakeThumbnails(arrived).loader,
                providedViewModel = vm,
            )
        }
        awaitThat { exists(UiTags.pictureCell(1)) }

        click(UiTags.pictureCell(1))
        awaitThat { vm.selectedImage.value?.index == 1 }
        arrived.complete(Unit)

        waitForIdle()
        onNodeWithTag(UiTags.pictureCell(1)).assertIsSelected()
    }

    @Test
    fun theDemoShowsItsOwnPicturesWithNoDesktop() = runComposeUiTest {
        showScreen {
            WithViewModelStore {
                PicturesScreen(
                    appSettings = settings,
                    isDemoMode = true,
                    settingsSaveToken = 0,
                    imageLoader = FakeThumbnails().loader,
                )
            }
        }

        awaitThat { isShowing(DemoData.picturesFolder.displayName.uppercase()) }
        assertTrue(exists(UiTags.PICTURES_PICK_BLOCKED))
    }

    @Test
    fun theChosenPictureStaysChosenWhenTheScreenChangesAroundIt() = runComposeUiTest {
        var theme by mutableStateOf(ThemeMode.DARK)
        var uploads by mutableStateOf(true)
        var tag by mutableStateOf("before")
        val vm = FakePictureDesktop().viewModel()
        showThemed({ theme }) {
            PicturesScreen(
                appSettings = settings,
                settingsSaveToken = 0,
                imageLoader = offlineImageLoader(),
                canUploadFiles = uploads,
                providedViewModel = vm,
                modifier = Modifier.testTag(tag),
            )
        }
        awaitThat { exists(UiTags.pictureCell(1)) }
        click(UiTags.pictureCell(1))
        awaitThat { vm.isProjecting.value }

        theme = ThemeMode.LIGHT
        waitForIdle()
        tag = "after"
        waitForIdle()
        uploads = false

        awaitThat { exists(UiTags.PICTURES_PICK_BLOCKED) }
        assertFalse(exists(UiTags.PICTURES_PICK))
        assertTrue(exists("after"))
        onNodeWithTag(UiTags.pictureCell(1)).assertIsSelected()
    }

    @Test
    fun anotherDesktopsFolderReplacesTheFirst() = runComposeUiTest {
        val second = FakePictureDesktop(folder = picturesFolder(id = "easter", name = "Easter")).viewModel()
        var vm by mutableStateOf(FakePictureDesktop().viewModel())
        var loader by mutableStateOf(FakeThumbnails().loader)
        showScreen {
            PicturesScreen(
                appSettings = settings,
                settingsSaveToken = 0,
                imageLoader = loader,
                canUploadFiles = true,
                providedViewModel = vm,
            )
        }
        awaitThat { isShowing("SUNDAY MORNING") }

        loader = FakeThumbnails().loader
        vm = second

        awaitThat { isShowing("EASTER") }
        assertFalse(isShowing("SUNDAY MORNING"))
    }

    @Test
    fun theErrorBannerSurvivesAThemeChangeAndStillRetries() = runComposeUiTest {
        var theme by mutableStateOf(ThemeMode.DARK)
        val desktop = FakePictureDesktop(folderStatus = HttpStatusCode.InternalServerError)
        val vm = desktop.viewModel()
        showThemed({ theme }) {
            PicturesScreen(
                appSettings = settings,
                settingsSaveToken = 0,
                imageLoader = offlineImageLoader(),
                providedViewModel = vm,
            )
        }
        awaitThat { exists(UiTags.PICTURES_ERROR) }
        val before = desktop.folderRequests.size

        theme = ThemeMode.LIGHT
        waitForIdle()
        click(UiTags.PICTURES_RETRY)

        awaitThat { desktop.folderRequests.size > before }
    }

    @Test
    fun pullingDownAsksForTheFolderAgain() = runComposeUiTest {
        val desktop = FakePictureDesktop()
        showPictures(desktop.viewModel())
        awaitThat { exists(UiTags.pictureCell(0)) }
        val before = desktop.folderRequests.size

        onNode(hasScrollAction()).performTouchInput { swipeDown() }

        awaitThat { desktop.folderRequests.size > before }
    }

    @Test
    fun thePickerButtonIsPressableWhereThereIsNoPicker() = runComposeUiTest {
        // The JVM has no system photo picker: the press must do nothing, not fail.
        val desktop = FakePictureDesktop()
        showPictures(desktop.viewModel())
        awaitThat { exists(UiTags.PICTURES_PICK) }

        click(UiTags.PICTURES_PICK)

        waitForIdle()
        assertTrue(desktop.uploads.isEmpty())
        assertTrue(exists(UiTags.PICTURES_PICK))
    }

    @Test
    fun uploadingSeveralPhotosSaysWhichOneItIsOn() = runComposeUiTest {
        var theme by mutableStateOf(ThemeMode.DARK)
        val vm = FakePictureDesktop(uploadDelayMs = 1_000).viewModel()
        showThemed({ theme }) {
            PicturesScreen(
                appSettings = settings,
                settingsSaveToken = 0,
                imageLoader = offlineImageLoader(),
                canUploadFiles = true,
                providedViewModel = vm,
            )
        }
        awaitThat { exists(UiTags.PICTURES_PICK) }

        vm.uploadDevicePhotos(listOf("a.jpg", "b.jpg").map { PickedPhoto(byteArrayOf(1), it) })

        awaitThat { isShowing("0%") }
        theme = ThemeMode.LIGHT
        awaitThat { isShowing("50%") }
        awaitThat { !vm.isUploading.value }
    }

    @Test
    fun aScreenGivenNoCallbacksStillOpensTheNamedPictureAndSchedulesIt() = runComposeUiTest {
        val vm = FakePictureDesktop().viewModel()
        showScreen {
            PicturesScreen(
                appSettings = settings,
                settingsSaveToken = 0,
                imageLoader = offlineImageLoader(),
                pendingNavImageIndex = 2,
                providedViewModel = vm,
            )
        }
        awaitThat { vm.selectedImage.value?.index == 2 }

        click(UiTags.FAB_ADD_TO_SCHEDULE)

        awaitThat { vm.scheduleAdded.value }
    }

    @Test
    fun pressingThePickerWhileUploadingStartsNoSecondUpload() = runComposeUiTest {
        val desktop = FakePictureDesktop(uploadDelayMs = 1_000)
        val vm = desktop.viewModel()
        showPictures(vm)
        awaitThat { exists(UiTags.PICTURES_PICK) }
        vm.uploadDevicePhotos(listOf(PickedPhoto(byteArrayOf(1), "a.jpg")))
        awaitThat { exists(UiTags.PICTURES_UPLOADING) }

        click(UiTags.PICTURES_UPLOADING)

        awaitThat { !vm.isUploading.value }
        assertTrue(desktop.uploads.size == 1)
    }
}
