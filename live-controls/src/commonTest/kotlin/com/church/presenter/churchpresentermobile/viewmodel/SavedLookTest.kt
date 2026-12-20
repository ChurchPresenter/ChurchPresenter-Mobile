package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.NamedTheme
import com.church.presenter.churchpresentermobile.model.SettingsStorage
import com.church.presenter.churchpresentermobile.model.SlideBackdrop
import com.church.presenter.churchpresentermobile.model.SlideFont
import com.church.presenter.churchpresentermobile.model.SlideTheme
import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import com.church.presenter.churchpresentermobile.present.FakeVideoFiles
import com.church.presenter.churchpresentermobile.present.PhotoLibrary
import com.church.presenter.churchpresentermobile.present.SinkRegistry
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.present.VideoLibrary
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import com.church.presenter.churchpresentermobile.testutil.tearDown
import com.church.presenter.churchpresentermobile.ui.standalone.untakenLookName
import io.ktor.utils.io.writeFully
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Saved looks: saving one keeps what is behind the words, picking one puts it back, and the
 * look being worked on is remembered so Save goes back into it instead of asking for a name.
 */
class SavedLookTest {

    private val server = "http://192.168.1.50:8080"

    private fun engine() = StandaloneEngine(MutableStateFlow(AppMode.STANDALONE), SinkRegistry(), publish = {})

    private fun photos(): PhotoLibrary {
        var n = 0
        return PhotoLibrary(newId = { "id-${n++}" }).apply {
            add("banner.jpg", byteArrayOf(1, 2, 3))
            serveFrom(server)
        }
    }

    private suspend fun videos(): VideoLibrary =
        VideoLibrary(FakeVideoFiles(), InMemoryFileStorage(), newId = { "v1" }, now = { 1L }).apply {
            serveFrom(server)
            import(PickedMediaFile("Loop.mp4", 4L) { channel, _ -> channel.writeFully(ByteArray(4)) })
        }

    // ── Which look is being worked on ────────────────────────────────────

    @Test
    fun nothingIsBeingEditedOnAFreshInstall() = runVmTest {
        val viewModel = StandaloneViewModel(engine(), SinkRegistry(), AppSettings(InMemorySettingsStorage()))
        try {
            assertNull(viewModel.lookName.value)
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun savingALookMakesItTheOneBeingEdited() = runVmTest {
        val viewModel = StandaloneViewModel(engine(), SinkRegistry(), AppSettings(InMemorySettingsStorage()))
        try {
            viewModel.saveCurrentTheme("  Sunday ")

            assertEquals("Sunday", viewModel.lookName.value)
            assertEquals(listOf("Sunday"), viewModel.savedThemes.value.map { it.name })
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun aBlankNameSavesNothing() = runVmTest {
        val viewModel = StandaloneViewModel(engine(), SinkRegistry(), AppSettings(InMemorySettingsStorage()))
        try {
            viewModel.saveCurrentTheme("   ")

            assertEquals(emptyList(), viewModel.savedThemes.value)
            assertNull(viewModel.lookName.value)
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun updatingALookKeepsItsPlaceInTheRow() = runVmTest {
        val viewModel = StandaloneViewModel(engine(), SinkRegistry(), AppSettings(InMemorySettingsStorage()))
        try {
            viewModel.saveCurrentTheme("Sunday")
            viewModel.saveCurrentTheme("Evening")
            viewModel.updateTheme { it.copy(font = SlideFont.SANS) }
            viewModel.saveCurrentTheme("Sunday")

            assertEquals(listOf("Sunday", "Evening"), viewModel.savedThemes.value.map { it.name })
            assertEquals(SlideFont.SANS, viewModel.savedThemes.value.first().theme.font)
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun pickingABuiltInLookStopsEditingTheSavedOne() = runVmTest {
        val viewModel = StandaloneViewModel(engine(), SinkRegistry(), AppSettings(InMemorySettingsStorage()))
        try {
            viewModel.saveCurrentTheme("Sunday")

            viewModel.applyPreset(viewModel.presets.first())

            assertNull(viewModel.lookName.value)
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun deletingTheLookBeingEditedForgetsIt() = runVmTest {
        val viewModel = StandaloneViewModel(engine(), SinkRegistry(), AppSettings(InMemorySettingsStorage()))
        try {
            viewModel.saveCurrentTheme("Sunday")
            viewModel.saveCurrentTheme("Evening")

            viewModel.deleteSavedTheme("Sunday")
            assertEquals("Evening", viewModel.lookName.value)

            viewModel.deleteSavedTheme("Evening")
            assertNull(viewModel.lookName.value)
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun afterARestartTheLookOnScreenIsTheOneBeingEdited() = runVmTest {
        val settings = AppSettings(InMemorySettingsStorage())
        val first = StandaloneViewModel(engine(), SinkRegistry(), settings)
        try {
            first.updateTheme { it.copy(font = SlideFont.SANS) }
            first.saveCurrentTheme("Sunday")
        } finally {
            tearDown(first)
        }

        val again = StandaloneViewModel(engine(), SinkRegistry(), settings)
        try {
            assertEquals("Sunday", again.lookName.value)
        } finally {
            tearDown(again)
        }
    }

    @Test
    fun pickingASavedLookMakesItTheOneBeingEdited() = runVmTest {
        val viewModel = StandaloneViewModel(engine(), SinkRegistry(), AppSettings(InMemorySettingsStorage()))
        try {
            viewModel.applyTheme(NamedTheme("Evening", SlideTheme(font = SlideFont.SANS)))

            assertEquals("Evening", viewModel.lookName.value)
            assertEquals(SlideFont.SANS, viewModel.theme.value.font)
        } finally {
            tearDown(viewModel)
        }
    }

    // ── The backdrop travels with the look ───────────────────────────────

    @Test
    fun aSavedLookKeepsItsPhotoByIdNotByAddress() = runVmTest {
        // The address carries the phone's IP and port, which change with the network.
        val library = photos()
        val engine = engine()
        val viewModel = StandaloneViewModel(engine, SinkRegistry(), null, library)
        try {
            viewModel.setImageBackdrop(viewModel.backdropPhotos.value.single())
            viewModel.saveCurrentTheme("Photo")

            val saved = viewModel.savedThemes.value.single()
            assertEquals(SlideBackdrop.IMAGE, saved.backdrop)
            assertEquals("id-0", saved.backdropMedia)
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun pickingASavedLookPutsItsPhotoBack() = runVmTest {
        val library = photos()
        val engine = engine()
        val viewModel = StandaloneViewModel(engine, SinkRegistry(), null, library)
        try {
            viewModel.applyTheme(NamedTheme("Photo", SlideTheme(), SlideBackdrop.IMAGE, "id-0"))

            assertEquals(SlideBackdrop.IMAGE, engine.backdrop.value)
            assertEquals("$server/photo/id-0", engine.backdropUrl.value)
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun aRemovedPhotoLeavesTheBackdropAsItWas() = runVmTest {
        val engine = engine()
        val viewModel = StandaloneViewModel(engine, SinkRegistry(), null, photos())
        try {
            viewModel.applyTheme(NamedTheme("Photo", SlideTheme(), SlideBackdrop.IMAGE, "gone"))

            assertEquals(SlideBackdrop.GRADIENT, engine.backdrop.value)
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun aSavedLookKeepsAndRestoresItsVideo() = runVmTest {
        val engine = engine()
        val viewModel = StandaloneViewModel(engine, SinkRegistry(), null, null, videos())
        try {
            viewModel.setVideoBackdrop(viewModel.backdropVideos.value.single())
            viewModel.saveCurrentTheme("Motion")
            viewModel.setBackdrop(SlideBackdrop.BLACK)

            viewModel.applyTheme(viewModel.savedThemes.value.single())

            assertEquals(SlideBackdrop.VIDEO, engine.backdrop.value)
            assertEquals("$server/video/v1.mp4", engine.backdropUrl.value)
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun aPlainBackdropIsRestoredAsItIs() = runVmTest {
        val engine = engine()
        val viewModel = StandaloneViewModel(engine, SinkRegistry(), null)
        try {
            viewModel.applyTheme(NamedTheme("Dark", SlideTheme(), SlideBackdrop.BLACK))

            assertEquals(SlideBackdrop.BLACK, engine.backdrop.value)
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun aLookSavedBeforeBackdropsWereKeptLeavesTheBackdropAlone() = runVmTest {
        val engine = engine()
        val viewModel = StandaloneViewModel(engine, SinkRegistry(), null)
        try {
            viewModel.setBackdrop(SlideBackdrop.BLACK)

            viewModel.applyTheme(NamedTheme("Old", SlideTheme()))

            assertEquals(SlideBackdrop.BLACK, engine.backdrop.value)
        } finally {
            tearDown(viewModel)
        }
    }

    // ── What a thumbnail is drawn on ─────────────────────────────────────

    @Test
    fun aThumbnailShowsItsPhotoWhenItCanBeServed() = runVmTest {
        val viewModel = StandaloneViewModel(engine(), SinkRegistry(), null, photos())
        try {
            assertEquals(
                SlideBackdrop.IMAGE to "$server/photo/id-0",
                viewModel.thumbnailBackdrop(NamedTheme("P", SlideTheme(), SlideBackdrop.IMAGE, "id-0")),
            )
            assertEquals(
                SlideBackdrop.GRADIENT to null,
                viewModel.thumbnailBackdrop(NamedTheme("P", SlideTheme(), SlideBackdrop.IMAGE, "gone")),
            )
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun aThumbnailOtherwiseShowsBlackOrTheGradient() = runVmTest {
        val viewModel = StandaloneViewModel(engine(), SinkRegistry(), null)
        try {
            assertEquals(
                SlideBackdrop.BLACK to null,
                viewModel.thumbnailBackdrop(NamedTheme("B", SlideTheme(), SlideBackdrop.BLACK)),
            )
            assertEquals(
                SlideBackdrop.GRADIENT to null,
                viewModel.thumbnailBackdrop(NamedTheme("V", SlideTheme(), SlideBackdrop.VIDEO, "v1.mp4")),
            )
            assertEquals(
                SlideBackdrop.GRADIENT to null,
                viewModel.thumbnailBackdrop(NamedTheme("Old", SlideTheme())),
            )
            assertEquals(
                SlideBackdrop.GRADIENT to null,
                viewModel.thumbnailBackdrop(NamedTheme("P", SlideTheme(), SlideBackdrop.IMAGE)),
            )
        } finally {
            tearDown(viewModel)
        }
    }

    // ── A name for a look saved without one ──────────────────────────────

    @Test
    fun aBlankNameBecomesTheFirstUntakenDefault() {
        assertEquals("My look", untakenLookName("My look", emptyList()))
        assertEquals("My look 2", untakenLookName("My look", listOf("My look")))
        assertEquals("My look 3", untakenLookName("My look", listOf("My look", "My look 2", "Sunday")))
    }

    @Test
    fun aRemovedVideoLeavesTheBackdropAsItWas() = runVmTest {
        val engine = engine()
        val viewModel = StandaloneViewModel(
            engine,
            SinkRegistry(),
            AppSettings(InMemorySettingsStorage()),
            videos = videos(),
        )
        try {
            engine.setBackdrop(SlideBackdrop.BLACK)

            viewModel.applyTheme(NamedTheme("Waves", SlideTheme(), SlideBackdrop.VIDEO, "gone.mp4"))

            assertEquals(SlideBackdrop.BLACK, engine.backdrop.value)
            assertEquals("Waves", viewModel.lookName.value)
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun aLookSavedBeforeItsPhotoWasChosenIsDrawnOnTheGradient() = runVmTest {
        val engine = engine()
        val viewModel = StandaloneViewModel(
            engine,
            SinkRegistry(),
            AppSettings(InMemorySettingsStorage()),
            photos = photos(),
        )
        try {
            viewModel.setBackdrop(SlideBackdrop.IMAGE)
            viewModel.saveCurrentTheme("Sunday")

            val saved = viewModel.savedThemes.value.single()
            assertNull(saved.backdropMedia)
            assertEquals(SlideBackdrop.GRADIENT to null, viewModel.thumbnailBackdrop(saved))
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun aLookIsStillThereForThisServiceWhenItCannotBeStored() = runVmTest {
        val full = object : SettingsStorage by InMemorySettingsStorage() {
            override fun putString(key: String, value: String) {
                if (key == "saved_themes") error("disk full")
            }
        }
        val viewModel = StandaloneViewModel(engine(), SinkRegistry(), AppSettings(full))
        try {
            viewModel.saveCurrentTheme("Sunday")

            assertEquals(listOf("Sunday"), viewModel.savedThemes.value.map { it.name })
        } finally {
            tearDown(viewModel)
        }
    }

    @Test
    fun anOldReferenceSettingThatMakesNoSenseIsIgnored() = runVmTest {
        val settings = AppSettings(InMemorySettingsStorage())
        settings.slideThemeJson = """{"brandLine":"Grace","showReference":"sometimes"}"""
        val engine = engine()
        val viewModel = StandaloneViewModel(engine, SinkRegistry(), settings)
        try {
            assertEquals("Grace", engine.theme.value.brandLine)
            assertEquals(SlideTheme().showSongReference, engine.theme.value.showSongReference)
        } finally {
            tearDown(viewModel)
        }
    }
}
