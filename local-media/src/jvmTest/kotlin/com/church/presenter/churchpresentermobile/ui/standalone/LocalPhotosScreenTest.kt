package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.church.presenter.churchpresentermobile.present.StoredPhoto
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import com.church.presenter.churchpresentermobile.viewmodel.LocalPhotosViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Photos from this phone, on this phone's own screens.
 *
 * The pictures are served by the phone's presentation server and fetched back
 * by every display watching, so until that server is up a photo slide points at
 * an address that answers nothing — a black screen mid-service. That is why
 * "can this be projected yet" is a state the screen shows rather than something
 * a tap discovers, and it is the main thing these hold.
 */
@OptIn(ExperimentalTestApi::class)
class LocalPhotosScreenTest {

    // ── Nothing picked yet ───────────────────────────────────────────────

    @Test
    fun noPhotosSaysSo() = runComposeUiTest {
        val f = StandaloneFixture()

        showLocalPhotos(photoLibraryWith(0), f.engine)

        assertTrue(exists(LocalPhotosTags.PHOTOS_EMPTY))
    }

    @Test
    fun noPhotosStillOffersThePicker() = runComposeUiTest {
        // It is the only way out of an empty screen.
        val f = StandaloneFixture()

        showLocalPhotos(photoLibraryWith(0), f.engine)

        assertTrue(exists(LocalPhotosTags.PHOTOS_PICK))
    }

    @Test
    fun noPhotosOffersNoClear() = runComposeUiTest {
        val f = StandaloneFixture()

        showLocalPhotos(photoLibraryWith(0), f.engine)

        assertFalse(exists(LocalPhotosTags.PHOTOS_CLEAR))
    }

    // ── Picked photos ────────────────────────────────────────────────────

    @Test
    fun aPickedPhotoIsListed() = runComposeUiTest {
        val f = StandaloneFixture()

        showLocalPhotos(photoLibraryWith(1), f.engine)

        assertTrue(exists(LocalPhotosTags.photo("p0")))
    }

    @Test
    fun everyPickedPhotoIsListed() = runComposeUiTest {
        val f = StandaloneFixture()

        showLocalPhotos(photoLibraryWith(3), f.engine)

        assertTrue(exists(LocalPhotosTags.photo("p0")))
        assertTrue(exists(LocalPhotosTags.photo("p2")))
    }

    @Test
    fun havingPhotosTakesTheEmptyMessageAway() = runComposeUiTest {
        val f = StandaloneFixture()

        showLocalPhotos(photoLibraryWith(1), f.engine)

        assertFalse(exists(LocalPhotosTags.PHOTOS_EMPTY))
    }

    @Test
    fun aPhotoAddedWhileTheScreenIsOpenAppears() = runComposeUiTest {
        val f = StandaloneFixture()
        val library = photoLibraryWith(1)
        showLocalPhotos(library, f.engine)

        library.add("later.jpg", byteArrayOf(9))

        awaitThat { exists(LocalPhotosTags.photo("p1")) }
    }

    @Test
    fun everyPhotoOffersRemoval() = runComposeUiTest {
        val f = StandaloneFixture()

        showLocalPhotos(photoLibraryWith(2), f.engine)

        assertTrue(exists(LocalPhotosTags.photoRemove("p0")))
        assertTrue(exists(LocalPhotosTags.photoRemove("p1")))
    }

    @Test
    fun removingAPhotoTakesItOutOfTheList() = runComposeUiTest {
        val f = StandaloneFixture()
        val library = photoLibraryWith(2)
        showLocalPhotos(library, f.engine)

        click(LocalPhotosTags.photoRemove("p0"))

        awaitThat { !exists(LocalPhotosTags.photo("p0")) }
    }

    @Test
    fun removingAPhotoLeavesTheOthers() = runComposeUiTest {
        val f = StandaloneFixture()
        showLocalPhotos(photoLibraryWith(2), f.engine)

        click(LocalPhotosTags.photoRemove("p0"))

        awaitThat { exists(LocalPhotosTags.photo("p1")) }
    }

    @Test
    fun removingTheLastPhotoLeavesTheEmptyMessage() = runComposeUiTest {
        val f = StandaloneFixture()
        showLocalPhotos(photoLibraryWith(1), f.engine)

        click(LocalPhotosTags.photoRemove("p0"))

        awaitThat { exists(LocalPhotosTags.PHOTOS_EMPTY) }
    }

    @Test
    fun removingAPhotoForgetsItsBytes() = runComposeUiTest {
        val f = StandaloneFixture()
        val library = photoLibraryWith(2)
        showLocalPhotos(library, f.engine)

        click(LocalPhotosTags.photoRemove("p0"))

        awaitThat { library.photos.value.none { it.id == "p0" } }
    }

    // ── Projecting ───────────────────────────────────────────────────────

    @Test
    fun tappingAPhotoPutsItOnTheScreen() = runComposeUiTest {
        val f = StandaloneFixture()
        showLocalPhotos(photoLibraryWith(2), f.engine)

        click(LocalPhotosTags.photo("p0"))

        awaitThat { !f.engine.deck.value.isEmpty }
    }

    @Test
    fun tappingAPhotoMarksItAsTheLiveOne() = runComposeUiTest {
        val f = StandaloneFixture()
        showLocalPhotos(photoLibraryWith(2), f.engine)

        click(LocalPhotosTags.photo("p0"))

        awaitThat { exists(LocalPhotosTags.photoLive("p0")) }
    }

    @Test
    fun onlyTheLivePhotoIsMarked() = runComposeUiTest {
        val f = StandaloneFixture()
        showLocalPhotos(photoLibraryWith(2), f.engine)

        click(LocalPhotosTags.photo("p1"))

        awaitThat { exists(LocalPhotosTags.photoLive("p1")) }
        assertFalse(exists(LocalPhotosTags.photoLive("p0")))
    }

    @Test
    fun tappingTheRightPhotoOfSeveral() = runComposeUiTest {
        // The whole set becomes the deck, so which one is *shown* is the index —
        // and an off-by-one here puts the wrong picture on the wall.
        val f = StandaloneFixture()
        showLocalPhotos(photoLibraryWith(3), f.engine)

        click(LocalPhotosTags.photo("p2"))

        awaitThat { f.engine.index.value == 2 }
    }

    @Test
    fun thewholePickedSetBecomesTheDeck() = runComposeUiTest {
        // So the operator can step through with the same next/previous they use
        // for a song rather than coming back here between images.
        val f = StandaloneFixture()
        showLocalPhotos(photoLibraryWith(3), f.engine)

        click(LocalPhotosTags.photo("p0"))

        awaitThat { f.engine.deck.value.slides.size == 3 }
    }

    @Test
    fun projectingOffersAWayToClear() = runComposeUiTest {
        val f = StandaloneFixture()
        showLocalPhotos(photoLibraryWith(1), f.engine)

        click(LocalPhotosTags.photo("p0"))

        awaitThat { exists(LocalPhotosTags.PHOTOS_CLEAR) }
    }

    @Test
    fun clearingTakesThePhotoOffTheScreen() = runComposeUiTest {
        val f = StandaloneFixture()
        showLocalPhotos(photoLibraryWith(1), f.engine)
        click(LocalPhotosTags.photo("p0"))
        awaitThat { exists(LocalPhotosTags.PHOTOS_CLEAR) }

        click(LocalPhotosTags.PHOTOS_CLEAR)

        awaitThat { f.engine.deck.value.isEmpty }
    }

    @Test
    fun clearingUnmarksTheLivePhoto() = runComposeUiTest {
        val f = StandaloneFixture()
        showLocalPhotos(photoLibraryWith(1), f.engine)
        click(LocalPhotosTags.photo("p0"))
        awaitThat { exists(LocalPhotosTags.photoLive("p0")) }

        click(LocalPhotosTags.PHOTOS_CLEAR)

        awaitThat { !exists(LocalPhotosTags.photoLive("p0")) }
    }

    @Test
    fun clearingTakesTheClearButtonAway() = runComposeUiTest {
        val f = StandaloneFixture()
        showLocalPhotos(photoLibraryWith(1), f.engine)
        click(LocalPhotosTags.photo("p0"))
        awaitThat { exists(LocalPhotosTags.PHOTOS_CLEAR) }

        click(LocalPhotosTags.PHOTOS_CLEAR)

        awaitThat { !exists(LocalPhotosTags.PHOTOS_CLEAR) }
    }

    @Test
    fun projectingASecondPhotoMovesTheMark() = runComposeUiTest {
        val f = StandaloneFixture()
        showLocalPhotos(photoLibraryWith(2), f.engine)
        click(LocalPhotosTags.photo("p0"))
        awaitThat { exists(LocalPhotosTags.photoLive("p0")) }

        click(LocalPhotosTags.photo("p1"))

        awaitThat { exists(LocalPhotosTags.photoLive("p1")) }
    }

    @Test
    fun removingTheLivePhotoClearsTheScreen() = runComposeUiTest {
        // Leaving a slide pointing at bytes that have been forgotten would show
        // a broken image on the wall.
        val f = StandaloneFixture()
        showLocalPhotos(photoLibraryWith(2), f.engine)
        click(LocalPhotosTags.photo("p0"))
        awaitThat { !f.engine.deck.value.isEmpty }

        click(LocalPhotosTags.photoRemove("p0"))

        awaitThat { f.engine.deck.value.isEmpty }
    }

    @Test
    fun removingAPhotoThatIsNotLiveLeavesTheScreenAlone() = runComposeUiTest {
        val f = StandaloneFixture()
        showLocalPhotos(photoLibraryWith(2), f.engine)
        click(LocalPhotosTags.photo("p0"))
        awaitThat { !f.engine.deck.value.isEmpty }

        click(LocalPhotosTags.photoRemove("p1"))

        awaitThat { !exists(LocalPhotosTags.photo("p1")) }
        assertFalse(f.engine.deck.value.isEmpty)
    }

    @Test
    fun aProjectedPhotoCanBeShownAgainAfterClearing() = runComposeUiTest {
        val f = StandaloneFixture()
        showLocalPhotos(photoLibraryWith(1), f.engine)
        click(LocalPhotosTags.photo("p0"))
        awaitThat { exists(LocalPhotosTags.PHOTOS_CLEAR) }
        click(LocalPhotosTags.PHOTOS_CLEAR)
        awaitThat { f.engine.deck.value.isEmpty }

        click(LocalPhotosTags.photo("p0"))

        awaitThat { !f.engine.deck.value.isEmpty }
    }

    // ── Before the server is up ──────────────────────────────────────────

    @Test
    fun noServerYetIsSaidPlainly() = runComposeUiTest {
        // Rather than a tap that silently does nothing.
        val f = StandaloneFixture()

        showLocalPhotos(photoLibraryWith(1, baseUrl = null), f.engine)

        assertTrue(exists(LocalPhotosTags.PHOTOS_NO_SERVER))
    }

    @Test
    fun aRunningServerIsNotNaggedAbout() = runComposeUiTest {
        val f = StandaloneFixture()

        showLocalPhotos(photoLibraryWith(1), f.engine)

        assertFalse(exists(LocalPhotosTags.PHOTOS_NO_SERVER))
    }

    @Test
    fun withNoServerAPhotoCannotBeProjected() = runComposeUiTest {
        val f = StandaloneFixture()
        showLocalPhotos(photoLibraryWith(1, baseUrl = null), f.engine)

        click(LocalPhotosTags.photo("p0"))

        assertTrue(f.engine.deck.value.isEmpty)
    }

    @Test
    fun withNoServerThePhotosAreStillListed() = runComposeUiTest {
        // They are picked and kept; only projecting them has to wait.
        val f = StandaloneFixture()

        showLocalPhotos(photoLibraryWith(2, baseUrl = null), f.engine)

        assertTrue(exists(LocalPhotosTags.photo("p0")))
        assertTrue(exists(LocalPhotosTags.photo("p1")))
    }

    @Test
    fun withNoServerPhotosCanStillBeRemoved() = runComposeUiTest {
        val f = StandaloneFixture()
        showLocalPhotos(photoLibraryWith(1, baseUrl = null), f.engine)

        click(LocalPhotosTags.photoRemove("p0"))

        awaitThat { exists(LocalPhotosTags.PHOTOS_EMPTY) }
    }

    @Test
    fun withNoServerThePickerIsStillOffered() = runComposeUiTest {
        val f = StandaloneFixture()

        showLocalPhotos(photoLibraryWith(0, baseUrl = null), f.engine)

        assertTrue(exists(LocalPhotosTags.PHOTOS_PICK))
    }

    // ── With no presenter ────────────────────────────────────────────────

    @Test
    fun withoutAPresenterTheScreenStillOpens() = runComposeUiTest {
        showLocalPhotos(photoLibraryWith(1), engine = null)

        assertTrue(exists(LocalPhotosTags.photo("p0")))
    }

    @Test
    fun withoutAPresenterTappingAPhotoIsHarmless() = runComposeUiTest {
        showLocalPhotos(photoLibraryWith(1), engine = null)

        click(LocalPhotosTags.photo("p0"))

        assertFalse(exists(LocalPhotosTags.photoLive("p0")))
    }

    @Test
    fun thePhotosKeepThePickedOrder() = runComposeUiTest {
        // The deck is built from this list, so its order is the order the
        // operator steps through.
        val library = photoLibraryWith(3)

        assertEquals(listOf("p0", "p1", "p2"), library.photos.value.map { it.id })
    }

    @Test
    fun theScreenOnItsOwnProjectsAPhotoAndTakesItDownAgain() = runComposeUiTest {
        val f = StandaloneFixture()
        val library = photoLibraryWith(2)
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        var theme by mutableStateOf(ThemeMode.DARK)
        setContent {
            AppTheme(themeMode = theme) {
                CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                    LocalPhotosScreen(library, f.engine)
                }
            }
        }
        awaitThat { exists(LocalPhotosTags.photo("p0")) }
        click(LocalPhotosTags.photo("p0"))
        awaitThat { exists(LocalPhotosTags.photoLive("p0")) }

        theme = ThemeMode.LIGHT
        waitForIdle()
        click(LocalPhotosTags.photo("p1"))
        awaitThat { exists(LocalPhotosTags.photoLive("p1")) }
        assertFalse(exists(LocalPhotosTags.photoLive("p0")))

        click(LocalPhotosTags.PHOTOS_CLEAR)
        awaitThat { !exists(LocalPhotosTags.photoLive("p1")) }
    }

    @Test
    fun theScreenDrivesWhicheverSlideshowItIsGiven() = runComposeUiTest {
        val fixtures = List(2) { StandaloneFixture() }
        val library = photoLibraryWith(2)
        val shows = fixtures.map { LocalPhotosViewModel(library, it.engine) }
        var shown by mutableStateOf(0)
        setContent {
            AppTheme(themeMode = ThemeMode.DARK) {
                LocalPhotosScreen(library, fixtures[shown].engine, providedViewModel = shows[shown])
            }
        }
        awaitThat { exists(LocalPhotosTags.photo("p0")) }

        shown = 1
        waitForIdle()
        click(LocalPhotosTags.photo("p1"))
        awaitThat { exists(LocalPhotosTags.photoLive("p1")) }

        assertTrue(fixtures[0].engine.deck.value.isEmpty, "the slideshow left behind shows nothing")
        assertEquals(1, fixtures[1].engine.index.value)
    }

    @Test
    fun aRunningSlideshowCanStillBeStoppedOnceItsPhotosAreGone() = runComposeUiTest {
        val f = StandaloneFixture()
        val library = photoLibraryWith(1)
        showLocalPhotos(library, f.engine)
        click(LocalPhotosTags.SLIDESHOW_PLAY)
        awaitThat { exists(LocalPhotosTags.SLIDESHOW_STOP) }

        click(LocalPhotosTags.photoRemove("p0"))
        awaitThat { exists(LocalPhotosTags.PHOTOS_EMPTY) }
        click(LocalPhotosTags.SLIDESHOW_STOP)

        awaitThat { !exists(LocalPhotosTags.SLIDESHOW_STOP) }
        assertTrue(f.engine.deck.value.isEmpty || !f.engine.currentSlide.value.isLive)
    }

    // ── The schedule ─────────────────────────────────────────────────────

    @Test
    fun addingToTheScheduleHandsOverThatPhoto() = runComposeUiTest {
        val f = StandaloneFixture()
        val added = mutableListOf<String>()
        showLocalPhotos(photoLibraryWith(2), f.engine, onAddToSchedule = { added += it.id })

        click(LocalPhotosTags.photoSchedule("p1"))

        assertEquals(listOf("p1"), added)
        assertTrue(f.liveMedia.isNullOrEmpty(), "scheduling a photo does not project it")
    }

    @Test
    fun withNoScheduleThereIsNoButtonForIt() = runComposeUiTest {
        showLocalPhotos(photoLibraryWith(1), StandaloneFixture().engine)

        assertTrue(exists(LocalPhotosTags.photoRemove("p0")))
        assertFalse(exists(LocalPhotosTags.photoSchedule("p0")))
    }

    @Test
    fun aPhotoOpenedFromTheScheduleIsScrolledToAndNotProjected() = runComposeUiTest {
        val f = StandaloneFixture()
        var opened = 0
        showLocalPhotos(photoLibraryWith(60), f.engine, openPhotoId = "p59", onPhotoOpened = { opened++ })

        awaitThat { opened == 1 && exists(LocalPhotosTags.photo("p59")) }
        assertTrue(f.liveMedia.isNullOrEmpty())
    }

    @Test
    fun aPhotoRemovedSinceItWasScheduledOpensNothing() = runComposeUiTest {
        var opened = 0
        showLocalPhotos(
            photoLibraryWith(1),
            StandaloneFixture().engine,
            openPhotoId = "gone",
            onPhotoOpened = { opened++ },
        )

        awaitThat { opened == 1 }
        assertTrue(exists(LocalPhotosTags.photo("p0")))
    }

    @Test
    fun thePhotoOpenedWhileTheScreenIsUpIsScrolledTo() = runComposeUiTest {
        val f = StandaloneFixture()
        val library = photoLibraryWith(60)
        val model = LocalPhotosViewModel(library, f.engine)
        val opened = mutableListOf<String?>()
        var id by mutableStateOf<String?>(null)
        var add by mutableStateOf<((StoredPhoto) -> Unit)?>(null)
        setContent {
            AppTheme(themeMode = ThemeMode.DARK) {
                LocalPhotosScreen(
                    library = library,
                    presenter = f.engine,
                    onAddToSchedule = add,
                    openPhotoId = id,
                    onPhotoOpened = {
                        opened += id
                        id = null
                    },
                    providedViewModel = model,
                )
            }
        }
        assertFalse(exists(LocalPhotosTags.photo("p59")))

        id = "p59"
        awaitThat { exists(LocalPhotosTags.photo("p59")) }
        add = {}
        awaitThat { exists(LocalPhotosTags.photoSchedule("p59")) }

        assertEquals(listOf<String?>("p59"), opened)
    }
}
