package com.church.presenter.churchpresentermobile.ui.tv

import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.church.presenter.churchpresentermobile.signage.SignageStore
import com.church.presenter.churchpresentermobile.signage.StoredManifest
import com.church.presenter.churchpresentermobile.ui.ComposedTv
import com.church.presenter.churchpresentermobile.ui.RESOURCE_WORDS
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.churchpresenter.signage.core.IdleCard
import org.churchpresenter.signage.core.Manifest
import org.churchpresenter.signage.core.MediaKind
import org.churchpresenter.signage.core.OverrideAction
import org.churchpresenter.signage.core.Playlist
import org.churchpresenter.signage.core.PlaylistItem
import org.churchpresenter.signage.core.ScreenOverride
import org.churchpresenter.signage.core.ScreenSettings
import org.churchpresenter.signage.core.Until
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What a TV playing signage has on its screen, from what it keeps on disk. */
class SignageModeTest {

    private val files: File = Files.createTempDirectory("signage-mode").toFile()
    private val store = SignageStore(File(files, "signage").apply { mkdirs() })

    @AfterTest
    fun cleanUp() {
        files.deleteRecursively()
        unmockkAll()
    }

    private fun paired(idle: IdleCard = IdleCard(), vararg items: PlaylistItem) {
        store.saveIdentity(store.identity().copy(token = "t", ownerId = "church"))
        store.commit(
            StoredManifest(
                "v1",
                Manifest(
                    ownerId = "church",
                    screen = ScreenSettings(name = "Lobby"),
                    playlists = listOf(Playlist("p1", "Welcome", items.toList())),
                    defaultPlaylistId = "p1",
                    idleCard = idle,
                    timeZone = "UTC",
                ),
            ),
        )
    }

    private fun held(words: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(words.toByteArray())
        val sha = digest.joinToString("") { "%02x".format(it) }
        store.files.put(sha, words.byteInputStream())
        return sha
    }

    private var version by mutableStateOf("1.0")

    private fun TestScope.tv(): ComposedTv = ComposedTv(files, backgroundScope).apply {
        show { SignageMode(version) }
        settle(this)
    }

    /** Lets a few seconds pass, drawing as they do. */
    private fun TestScope.settle(tv: ComposedTv) {
        repeat(4) {
            advanceTimeBy(1_000)
            runCurrent()
            tv.frame()
        }
        runCurrent()
    }

    @Test
    fun `a TV nobody has paired says it is looking`() = runTest {
        val tv = tv()

        assertEquals(listOf(TvTags.SIGNAGE), tv.tags())
        assertEquals(listOf(RESOURCE_WORDS), tv.texts())
    }

    @Test
    fun `a paired TV with nothing to play shows the church's card`() = runTest {
        paired(IdleCard(title = "First Church"))

        assertEquals(listOf("First Church"), tv().texts())
    }

    @Test
    fun `a TV switched off from the desktop shows nothing at all`() = runTest {
        paired(IdleCard(title = "First Church"))
        store.override = ScreenOverride(OverrideAction.TvOff, Until.Released, setAtMs = 0)

        val tv = tv()

        assertTrue(tv.texts().isEmpty())
        assertEquals(listOf(TvTags.SIGNAGE), tv.tags())
    }

    @Test
    fun `a picture is shown in place of the card`() = runTest {
        val picture = held("picture")
        paired(IdleCard("First Church"), PlaylistItem(sha256 = picture, kind = MediaKind.IMAGE))

        val tv = tv()

        assertTrue(tv.texts().isEmpty())
        assertTrue(tv.draws(store.files.file(picture)))
    }

    @Test
    fun `the screen moves on as what the desktop asks for changes`() = runTest {
        val tv = tv()
        assertEquals(listOf(RESOURCE_WORDS), tv.texts())

        val picture = held("picture")
        paired(IdleCard("First Church"), PlaylistItem(sha256 = picture, kind = MediaKind.IMAGE))
        version = "1.1"
        settle(tv)
        assertTrue(tv.draws(store.files.file(picture)))

        paired(IdleCard("First Church"))
        settle(tv)
        assertEquals(listOf("First Church"), tv.texts())
    }

    @Test
    fun `a video starts once it is ready and gives way when it ends or will not play`() {
        mockkStatic(Uri::class)
        every { Uri.parse(any()) } returns mockk()
        val prepared = slot<MediaPlayer.OnPreparedListener>()
        val ended = slot<MediaPlayer.OnCompletionListener>()
        val failed = slot<MediaPlayer.OnErrorListener>()
        val view = mockk<VideoView>(relaxed = true) {
            every { setOnPreparedListener(capture(prepared)) } returns Unit
            every { setOnCompletionListener(capture(ended)) } returns Unit
            every { setOnErrorListener(capture(failed)) } returns Unit
        }
        val player = mockk<MediaPlayer>(relaxed = true)
        var over = 0

        view.play("rtsp://camera") { over++ }

        verify { Uri.parse("rtsp://camera") }
        verify(exactly = 0) { player.start() }
        prepared.captured.onPrepared(player)
        verify { player.start() }
        ended.captured.onCompletion(player)
        assertEquals(1, over)
        assertTrue(failed.captured.onError(player, 1, 0), "no error dialog over the room")
        assertEquals(2, over)
    }

    @Test
    fun `a video is played from its file and a stream from its address`() = runTest {
        mockkStatic(Uri::class)
        every { Uri.fromFile(any()) } answers { mockk { every { this@mockk.toString() } returns "file:held" } }
        every { Uri.parse(any()) } returns mockk()
        val stream = PlaylistItem(kind = MediaKind.STREAM, url = "rtsp://camera")

        assertEquals("file:held", videoAddress(PlaylistItem(kind = MediaKind.VIDEO), File("clip.mp4")))
        assertEquals("rtsp://camera", videoAddress(stream, null))
        assertEquals("", videoAddress(PlaylistItem(kind = MediaKind.STREAM), null))

        paired(IdleCard("First Church"), stream)
        assertTrue(tv().texts().isEmpty())
        verify { Uri.parse("rtsp://camera") }
    }

    @Test
    fun `the screen is kept awake only while signage is on it`() = runTest {
        val tv = tv()
        verify { tv.view.keepScreenOn = true }

        tv.leave()

        verify { tv.view.keepScreenOn = false }
    }
}
