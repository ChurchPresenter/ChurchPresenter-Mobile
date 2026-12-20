package com.church.presenter.churchpresentermobile.viewmodel

import androidx.lifecycle.ViewModelStore
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.SlideDeckBuilder
import com.church.presenter.churchpresentermobile.model.SlideKind
import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import com.church.presenter.churchpresentermobile.present.MusicLibrary
import com.church.presenter.churchpresentermobile.present.SinkRegistry
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.present.VideoFiles
import com.church.presenter.churchpresentermobile.testutil.FakeAudioOutput
import com.church.presenter.churchpresentermobile.testutil.FakeMusicFiles
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.musicLibrary
import com.church.presenter.churchpresentermobile.testutil.pickedSong
import com.church.presenter.churchpresentermobile.testutil.runVmTest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The slideshow's music: the playlist, its transport, and giving way to the service. */
class MusicViewModelTest {

    private val output = FakeAudioOutput()
    private val engine = StandaloneEngine(
        mode = MutableStateFlow(AppMode.STANDALONE),
        registry = SinkRegistry(),
        publish = {},
    )

    private fun TestScope.model(
        library: MusicLibrary = musicLibrary(),
        settings: AppSettings? = null,
        vararg names: String = arrayOf("one.mp3", "two.mp3"),
    ): MusicViewModel {
        val vm = MusicViewModel(library, output, engine, settings)
        vm.addFiles(names.map(::pickedSong))
        advanceUntilIdle()
        return vm
    }

    @Test
    fun theListPlaysThroughAndStartsAgain() = runVmTest {
        val vm = model()

        vm.play()
        output.finishTrack()
        output.finishTrack()

        assertEquals(listOf("/music/t0.mp3", "/music/t1.mp3", "/music/t0.mp3"), output.played)
        assertEquals("one", vm.current.value?.title)
        vm.stop()
        advanceUntilIdle()
    }

    @Test
    fun aTrackThatWillNotPlayIsSteppedOverAndNoneAtAllStops() = runVmTest {
        val vm = model()
        output.broken += "/music/t0.mp3"

        vm.play()
        assertEquals("two", vm.current.value?.title)

        output.broken += "/music/t1.mp3"
        output.finishTrack()
        assertEquals(MusicState.STOPPED, vm.state.value)
        assertNull(vm.current.value)
        advanceUntilIdle()
    }

    @Test
    fun pauseAndResume() = runVmTest {
        val vm = model()

        vm.togglePause()
        assertEquals(MusicState.PLAYING, vm.state.value)
        vm.togglePause()
        assertTrue(output.paused)
        assertEquals(MusicState.PAUSED, vm.state.value)
        vm.togglePause()
        assertEquals(MusicState.PLAYING, vm.state.value)
        vm.stop()
        advanceUntilIdle()
    }

    @Test
    fun puttingWordsUpFadesTheMusicOut() = runVmTest {
        val vm = model()
        vm.play()
        runCurrent()

        engine.setDeck(SlideDeckBuilder.fromAnnouncement("Welcome", null, "n"))
        advanceUntilIdle()
        assertEquals(MusicState.PLAYING, vm.state.value)

        engine.setDeck(SlideDeckBuilder.fromPhotos(listOf("http://x/1")))
        advanceUntilIdle()
        assertEquals(MusicState.PLAYING, vm.state.value)

        engine.setDeck(bibleVerse())
        advanceUntilIdle()

        assertEquals(MusicState.STOPPED, vm.state.value)
        assertEquals(0f, output.level)
    }

    private fun bibleVerse(words: String = "In the beginning") =
        SlideDeckBuilder.fromAnnouncement(words, null, "v").let { deck ->
            deck.copy(slides = deck.slides.map { it.copy(kind = SlideKind.BIBLE) })
        }

    @Test
    fun removingTheTrackThatIsPlayingStopsIt() = runVmTest {
        val files = FakeMusicFiles()
        val vm = model(musicLibrary(files))
        vm.play()

        vm.remove(vm.tracks.value[1])
        assertEquals(MusicState.PLAYING, vm.state.value)
        vm.remove(vm.tracks.value[0])

        assertEquals(MusicState.STOPPED, vm.state.value)
        assertTrue(files.names.isEmpty())
        advanceUntilIdle()
    }

    @Test
    fun theVolumeIsRememberedAndAppliedToPlayback() = runVmTest {
        val storage = InMemorySettingsStorage()
        val vm = model(settings = AppSettings(storage))
        vm.setVolume(0.4f)

        val again = model(settings = AppSettings(storage))
        output.level = 1f
        again.play()

        assertEquals(0.4f, again.volume.value)
        assertEquals(0.4f, output.level)
        again.stop()
        advanceUntilIdle()
    }

    @Test
    fun thePlaylistSurvivesARestartAndSkipsWhatCannotBeCopiedOrFound() = runVmTest {
        val files = FakeMusicFiles()
        val store = InMemoryFileStorage()
        model(musicLibrary(files, store), names = arrayOf("one.mp3", "bad.mp3", "two.mp3"))

        assertEquals(listOf("one", "two"), musicLibrary(files, store).tracks.value.map { it.title })

        files.names.remove("t0.mp3")
        assertEquals(listOf("two"), musicLibrary(files, store).tracks.value.map { it.title })

        store.write("music.json", "not json")
        assertTrue(musicLibrary(files, store).tracks.value.isEmpty())
    }

    @Test
    fun leavingForGoodStopsTheMusic() = runVmTest {
        val vm = model()
        vm.play()
        val before = output.stopped

        ViewModelStore().apply { put("music", vm) }.clear()

        assertEquals(before + 1, output.stopped)
    }

    @Test
    fun onlyWordsFadeTheMusicAndOnlyWhenTheyChange() = runVmTest {
        val vm = model()
        vm.play()
        runCurrent()
        engine.setBlank(true)
        runCurrent()
        assertEquals(MusicState.PLAYING, vm.state.value, "an empty screen is not words")

        vm.stop()
        advanceUntilIdle()
    }

    @Test
    fun theNextVerseFadesMusicStartedOverAnEarlierOne() = runVmTest {
        val vm = model()
        engine.setDeck(bibleVerse())
        vm.play()
        advanceUntilIdle()
        assertEquals(MusicState.PLAYING, vm.state.value, "music started over a verse is deliberate")

        engine.setDeck(bibleVerse("And the earth was without form"))
        advanceUntilIdle()

        assertEquals(MusicState.STOPPED, vm.state.value)
    }

    @Test
    fun wordsHeldBackFromTheScreenDoNotFadeTheMusic() = runVmTest {
        val vm = model()
        vm.play()
        runCurrent()

        engine.setLive(false)
        engine.setDeck(bibleVerse())
        advanceUntilIdle()
        assertEquals(MusicState.PLAYING, vm.state.value)

        engine.setLive(true)
        advanceUntilIdle()
        assertEquals(MusicState.STOPPED, vm.state.value)
    }

    @Test
    fun withNoScreenToWatchTheMusicPlaysUntilItIsStopped() = runVmTest {
        val vm = MusicViewModel(musicLibrary(), output, presenter = null)
        vm.play()
        assertEquals(MusicState.STOPPED, vm.state.value, "nothing to play yet")

        vm.addFiles(listOf(pickedSong("one.mp3")))
        advanceUntilIdle()
        vm.setVolume(0.5f)
        vm.play(vm.tracks.value.single())
        advanceUntilIdle()

        assertEquals(MusicState.PLAYING, vm.state.value)
        assertEquals(0.5f, output.level)
        vm.stop()
        assertEquals(MusicState.STOPPED, vm.state.value)
    }

    @Test
    fun aSongFadesTheMusicButNotWhileItIsBlankedOrHasNoWords() = runVmTest {
        val vm = model()
        vm.play()
        runCurrent()

        engine.setDeck(song(" "))
        advanceUntilIdle()
        assertEquals(MusicState.PLAYING, vm.state.value, "a title with no words is not the service starting")

        engine.setDeck(song("Amazing grace"))
        engine.setBlank(true)
        advanceUntilIdle()
        assertEquals(MusicState.PLAYING, vm.state.value, "the hall sees nothing of it yet")

        engine.setBlank(false)
        advanceUntilIdle()
        assertEquals(MusicState.STOPPED, vm.state.value)
    }

    @Test
    fun choosingAnotherTrackKeepsWatchingForWords() = runVmTest {
        val vm = model()
        vm.play()
        runCurrent()
        vm.play(vm.tracks.value[1])
        runCurrent()
        assertEquals("two", vm.current.value?.title)

        engine.setDeck(bibleVerse())
        advanceUntilIdle()

        assertEquals(MusicState.STOPPED, vm.state.value)
    }

    private fun song(words: String) = SlideDeckBuilder.fromAnnouncement(words, null, "s").let { deck ->
        deck.copy(slides = deck.slides.map { it.copy(kind = SlideKind.SONG, body = words) })
    }

    @Test
    fun aVerseAfterASongOfTheSameWordsStillFadesTheMusic() = runVmTest {
        val vm = model()
        engine.setDeck(song("Holy"))
        vm.play()
        runCurrent()

        engine.setBlank(true)
        runCurrent()
        engine.setBlank(false)
        runCurrent()
        assertEquals(MusicState.PLAYING, vm.state.value, "the same song coming back is not a new one")

        engine.setDeck(bibleVerse("Holy"))
        advanceUntilIdle()

        assertEquals(MusicState.STOPPED, vm.state.value)
    }

    @Test
    fun tracksAreListedOneByOneAsTheyFinishCopying() = runVmTest {
        val stored = FakeMusicFiles()
        val copied = List(2) { CompletableDeferred<Unit>() }
        val slow = object : VideoFiles by stored {
            override suspend fun importFrom(file: PickedMediaFile, name: String, onProgress: (Long) -> Unit): Long {
                copied[stored.names.size].await()
                return stored.importFrom(file, name, onProgress)
            }
        }
        var next = 0
        val vm = model(MusicLibrary(slow, InMemoryFileStorage()) { "t${next++}" })
        assertTrue(vm.tracks.value.isEmpty())

        copied[0].complete(Unit)
        runCurrent()
        assertEquals(listOf("one"), vm.tracks.value.map { it.title })

        copied[1].complete(Unit)
        runCurrent()
        assertEquals(listOf("one", "two"), vm.tracks.value.map { it.title })
    }
}
