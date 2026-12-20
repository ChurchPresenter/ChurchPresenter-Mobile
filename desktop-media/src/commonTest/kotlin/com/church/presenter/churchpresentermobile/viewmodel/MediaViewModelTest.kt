package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.MediaPlaybackState
import com.church.presenter.churchpresentermobile.network.MediaCastService
import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.network.WsMessageType
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.testutil.runVmTestUnconfined
import com.church.presenter.churchpresentermobile.testutil.tearDown
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.engine.mock.respondError
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.utils.io.ByteChannel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Tests the media screen: the title it guesses, the kind it reports, and the
 * payload it puts on the wire.
 *
 * The desktop infers a media item from `mediaUrl` and decides from `mediaType`
 * whether to stream a URL or open a local file, so both have to be right.
 */
class MediaViewModelTest {

    private fun vm(): Pair<MediaViewModel, FakeWsSender> {
        val settings = AppSettings(InMemorySettingsStorage())
        val ws = FakeWsSender()
        return MediaViewModel(settings, ServerEventService(settings), ws) to ws
    }

    // ── mediaTitleFrom (pure) ────────────────────────────────────────────

    @Test
    fun aTitleIsTheFileNameWithoutItsExtension() {
        assertEquals("sermon clip", mediaTitleFrom("https://example.org/sermon_clip.mp4"))
        assertEquals("week one", mediaTitleFrom("https://example.org/media/week-one.mov"))
    }

    @Test
    fun aQueryStringOrFragmentIsNotPartOfTheTitle() {
        assertEquals("clip", mediaTitleFrom("https://example.org/clip.mp4?token=abc"))
        assertEquals("clip", mediaTitleFrom("https://example.org/clip.mp4#t=30"))
    }

    @Test
    fun `a url with no file names itself after the host without the TLD`() {
        // Documents current behaviour rather than ideal: with no path segment the
        // host becomes the "file name", and substringBeforeLast('.') then treats
        // the TLD as an extension. "example.org/" reads as "example", and
        // "www.example.org" as "www.example". Never blank, which is what the
        // caller relies on, but not the domain either.
        assertEquals("example", mediaTitleFrom("https://example.org/"))
        assertEquals("www.example", mediaTitleFrom("https://www.example.org"))
    }

    @Test
    fun aTitleIsNeverBlank() {
        // The label is shown as-is in the media row, so an empty one leaves a
        // nameless entry the operator cannot identify.
        for (url in listOf("https://example.org/", "https://www.example.org", "https://example.org/a.mp4")) {
            assertTrue(mediaTitleFrom(url).isNotBlank(), url)
        }
    }

    // ── mediaKindFrom (pure) ─────────────────────────────────────────────

    @Test
    fun eachExtensionMapsToTheKindTheSubtitleShows() {
        assertEquals("Video", mediaKindFrom("https://example.org/a.mp4"))
        assertEquals("Video", mediaKindFrom("https://example.org/a.mkv"))
        assertEquals("Audio", mediaKindFrom("https://example.org/a.mp3"))
        assertEquals("Audio", mediaKindFrom("https://example.org/a.opus"))
        assertEquals("Media", mediaKindFrom("https://example.org/a.pdf"))
        assertEquals("Media", mediaKindFrom("https://example.org/stream"))
    }

    @Test
    fun theKindIsReadCaseInsensitivelyAndIgnoresAQueryString() {
        assertEquals("Video", mediaKindFrom("https://example.org/A.MP4"))
        assertEquals("Audio", mediaKindFrom("https://example.org/a.mp3?x=1"))
    }

    // ── Defaults ─────────────────────────────────────────────────────────

    @Test
    fun `the screen starts on the url source with nothing entered`() = runVmTestUnconfined {
        val (vm, _) = vm()
        try {
            assertEquals(MediaSource.URL, vm.source.value)
            assertEquals("", vm.url.value)
            assertNull(vm.uploaded.value)
            assertNull(vm.message.value)
        } finally {
            tearDown(vm)
        }
    }

    // ── The payload ──────────────────────────────────────────────────────

    @Test
    fun `a typed url goes live as a url-typed item`() = runVmTestUnconfined {
        val (vm, ws) = vm()
        try {
            vm.setUrl("https://example.org/clip.mp4")

            vm.goLive()

            assertEquals(WsMessageType.PROJECT, ws.lastType)
            assertTrue(ws.lastPayload.contains("\"mediaUrl\":\"https://example.org/clip.mp4\""), ws.lastPayload)
            assertTrue(ws.lastPayload.contains("\"mediaType\":\"url\""), ws.lastPayload)
            assertTrue(ws.lastPayload.contains("\"mediaTitle\":\"clip\""), ws.lastPayload)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a bare domain is sent as https`() = runVmTestUnconfined {
        // Typed on a phone keyboard, the scheme is the first thing to be left off.
        val (vm, ws) = vm()
        try {
            vm.setUrl("example.org/clip.mp4")

            vm.goLive()

            assertTrue(ws.lastPayload.contains("\"mediaUrl\":\"https://example.org/clip.mp4\""), ws.lastPayload)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `adding to schedule sends the same item down the schedule path`() = runVmTestUnconfined {
        val (vm, ws) = vm()
        try {
            vm.setUrl("https://example.org/clip.mp4")

            vm.addToSchedule()

            assertEquals(WsMessageType.ADD_TO_SCHEDULE, ws.lastType)
            assertTrue(ws.lastPayload.contains("https://example.org/clip.mp4"), ws.lastPayload)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `going live records what is live so the screen can say so`() = runVmTestUnconfined {
        val (vm, _) = vm()
        try {
            vm.setUrl("https://example.org/clip.mp4")

            vm.goLive()

            assertEquals("https://example.org/clip.mp4", vm.liveUrl.value)
        } finally {
            tearDown(vm)
        }
    }

    // ── Nothing to send ──────────────────────────────────────────────────

    @Test
    fun `an empty url is refused with a message rather than sent`() = runVmTestUnconfined {
        val (vm, ws) = vm()
        try {
            vm.goLive()

            assertTrue(ws.calls.isEmpty(), "nothing should reach the socket")
            assertEquals("Enter a media URL first", vm.message.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a whitespace-only url counts as empty`() = runVmTestUnconfined {
        val (vm, ws) = vm()
        try {
            vm.setUrl("   ")

            vm.goLive()

            assertTrue(ws.calls.isEmpty())
            assertEquals("Enter a media URL first", vm.message.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `the upload source with no file names the right thing to fix`() = runVmTestUnconfined {
        // The message has to match the source the user is actually on, or it
        // sends them to the wrong control.
        val (vm, ws) = vm()
        try {
            vm.setSource(MediaSource.UPLOAD)

            vm.goLive()

            assertTrue(ws.calls.isEmpty())
            assertEquals("Upload a file first", vm.message.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a url typed while on the upload source is not sent`() = runVmTestUnconfined {
        // The composed source is the one that counts; a leftover URL must not
        // travel when the user has switched to Upload.
        val (vm, ws) = vm()
        try {
            vm.setUrl("https://example.org/clip.mp4")
            vm.setSource(MediaSource.UPLOAD)

            vm.goLive()

            assertTrue(ws.calls.isEmpty())
            assertEquals("Upload a file first", vm.message.value)
        } finally {
            tearDown(vm)
        }
    }

    // ── Transport controls ───────────────────────────────────────────────
    //
    // Each button forwards one message; the desktop echoes the new playback state
    // back over the socket, so none of them waits for a reply.

    @Test
    fun `each transport button sends its own message`() = runVmTestUnconfined {
        val (vm, ws) = vm()
        try {
            vm.playPause()
            assertEquals(WsMessageType.MEDIA_PLAY_PAUSE, ws.lastType)

            vm.stopPlayback()
            assertEquals(WsMessageType.MEDIA_STOP, ws.lastType)

            vm.seekForward()
            assertEquals(WsMessageType.MEDIA_SEEK_FORWARD, ws.lastType)

            vm.seekBackward()
            assertEquals(WsMessageType.MEDIA_SEEK_BACKWARD, ws.lastType)

            vm.muteToggle()
            assertEquals(WsMessageType.MEDIA_MUTE_TOGGLE, ws.lastType)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `scrubbing carries the position in milliseconds`() = runVmTestUnconfined {
        val (vm, ws) = vm()
        try {
            vm.seekTo(90_000L)

            assertEquals(WsMessageType.MEDIA_SEEK_TO, ws.lastType)
            assertEquals("90000", ws.lastPayload)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `the volume slider carries its level`() = runVmTestUnconfined {
        val (vm, ws) = vm()
        try {
            vm.setVolume(0.25f)

            assertEquals(WsMessageType.MEDIA_SET_VOLUME, ws.lastType)
            assertEquals("0.25", ws.lastPayload)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `no transport control waits for an acknowledgement`() = runVmTestUnconfined {
        val (vm, ws) = vm()
        try {
            vm.playPause()
            vm.stopPlayback()
            vm.seekTo(0L)
            vm.setVolume(1f)
            vm.muteToggle()

            assertTrue(ws.calls.all { it.third }, "transport controls should be fire-and-forget")
        } finally {
            tearDown(vm)
        }
    }

    // ── Clearing and messages ────────────────────────────────────────────

    @Test
    fun `clearing the screen forgets what was live`() = runVmTestUnconfined {
        val (vm, ws) = vm()
        try {
            vm.setUrl("https://example.org/clip.mp4")
            vm.goLive()
            assertNotNull(vm.liveUrl.value)

            vm.clearScreen()

            assertEquals(WsMessageType.CLEAR, ws.lastType)
            assertNull(vm.liveUrl.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a message can be surfaced and consumed once`() = runVmTestUnconfined {
        // Used for file-picker errors, which are known without asking the desktop.
        val (vm, _) = vm()
        try {
            vm.showMessage("That file is too large")
            assertEquals("That file is too large", vm.message.value)

            vm.clearMessage()

            assertNull(vm.message.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `nothing is uploading before a file is picked`() = runVmTestUnconfined {
        val (vm, _) = vm()
        try {
            assertFalse(vm.uploading.value)
            assertEquals(0f, vm.uploadProgress.value)
            assertNull(vm.playback.value, "no desktop is pushing playback state here")
        } finally {
            tearDown(vm)
        }
    }

    // ── Falling back to what the desktop already has loaded ──────────────
    //
    // With nothing composed, Go Live re-sends whatever the desktop is already
    // playing. That is what makes the transport bar usable after the app is
    // reopened mid-service, when the phone knows nothing about what is on screen.

    private fun vmWithPlayback(state: MediaPlaybackState?): Pair<MediaViewModel, FakeWsSender> {
        val settings = AppSettings(InMemorySettingsStorage())
        val ws = FakeWsSender()
        return MediaViewModel(settings, ServerEventService(settings), ws, MutableStateFlow(state)) to ws
    }

    private fun loaded(
        source: String = "/Users/av/Movies/clip.mp4",
        title: String = "Sermon clip",
        type: String = "local",
    ) = MediaPlaybackState(isLoaded = true, source = source, title = title, mediaType = type)

    @Test
    fun `with nothing composed the live media is sent`() = runVmTestUnconfined {
        val (vm, ws) = vmWithPlayback(loaded())
        try {
            vm.goLive()

            assertEquals(WsMessageType.PROJECT, ws.lastType)
            assertTrue(ws.lastPayload.contains("/Users/av/Movies/clip.mp4"), ws.lastPayload)
            assertTrue(ws.lastPayload.contains("\"mediaTitle\":\"Sermon clip\""), ws.lastPayload)
            assertTrue(ws.lastPayload.contains("\"mediaType\":\"local\""), ws.lastPayload)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `live media with no title is named from its source`() = runVmTestUnconfined {
        val (vm, ws) = vmWithPlayback(loaded(title = ""))
        try {
            vm.goLive()

            assertTrue(ws.lastPayload.contains("\"mediaTitle\":\"clip\""), ws.lastPayload)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `live media with no type is treated as a url`() = runVmTestUnconfined {
        val (vm, ws) = vmWithPlayback(loaded(type = ""))
        try {
            vm.goLive()

            assertTrue(ws.lastPayload.contains("\"mediaType\":\"url\""), ws.lastPayload)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a composed url wins over what is already playing`() = runVmTestUnconfined {
        // The operator typed something; that is the instruction, not the fallback.
        val (vm, ws) = vmWithPlayback(loaded())
        try {
            vm.setUrl("https://example.org/new.mp4")

            vm.goLive()

            assertTrue(ws.lastPayload.contains("new.mp4"), ws.lastPayload)
            assertFalse(ws.lastPayload.contains("/Users/av/Movies"), ws.lastPayload)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a desktop with nothing loaded is not a fallback`() = runVmTestUnconfined {
        // isLoaded false: the player exists but is empty, so there is nothing to
        // re-send and the operator is asked for a URL.
        val (vm, ws) = vmWithPlayback(MediaPlaybackState(isLoaded = false, source = "/x.mp4"))
        try {
            vm.goLive()

            assertTrue(ws.calls.isEmpty())
            assertEquals("Enter a media URL first", vm.message.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `loaded media with no source is not a fallback either`() = runVmTestUnconfined {
        // Nothing to send: the payload's whole point is the source.
        val (vm, ws) = vmWithPlayback(MediaPlaybackState(isLoaded = true, source = ""))
        try {
            vm.goLive()

            assertTrue(ws.calls.isEmpty())
            assertEquals("Enter a media URL first", vm.message.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `the fallback also applies to adding to the schedule`() = runVmTestUnconfined {
        val (vm, ws) = vmWithPlayback(loaded())
        try {
            vm.addToSchedule()

            assertEquals(WsMessageType.ADD_TO_SCHEDULE, ws.lastType)
            assertTrue(ws.lastPayload.contains("clip.mp4"), ws.lastPayload)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `on the upload source the fallback still applies`() = runVmTestUnconfined {
        // Nothing uploaded yet, but the desktop is playing something — that is
        // still the most useful thing to re-send.
        val (vm, ws) = vmWithPlayback(loaded())
        try {
            vm.setSource(MediaSource.UPLOAD)

            vm.goLive()

            assertEquals(WsMessageType.PROJECT, ws.lastType)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `with no desktop state and nothing composed the upload source asks for a file`() = runVmTestUnconfined {
        val (vm, ws) = vmWithPlayback(null)
        try {
            vm.setSource(MediaSource.UPLOAD)

            vm.goLive()

            assertTrue(ws.calls.isEmpty())
            assertEquals("Upload a file first", vm.message.value)
        } finally {
            tearDown(vm)
        }
    }

    // ── When the desktop refuses ─────────────────────────────────────────

    private fun failingVm(error: Throwable): Pair<MediaViewModel, FakeWsSender> {
        val settings = AppSettings(InMemorySettingsStorage())
        val ws = FakeWsSender()
        ws.failWith(error)
        return MediaViewModel(settings, ServerEventService(settings), ws) to ws
    }

    @Test
    fun `a failed go-live is reported and nothing is recorded live`() = runVmTestUnconfined {
        val (vm, _) = failingVm(IllegalStateException("Connection refused"))
        try {
            vm.setUrl("https://example.org/clip.mp4")

            vm.goLive()
            val message = vm.message.first { it != null }

            assertEquals("Connection refused", message)
            assertNull(vm.liveUrl.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a failure with no message still says something`() = runVmTestUnconfined {
        val (vm, _) = failingVm(IllegalStateException())
        try {
            vm.setUrl("https://example.org/clip.mp4")

            vm.goLive()
            val message = vm.message.first { it != null }

            assertNotNull(message)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a failed add to schedule is reported`() = runVmTestUnconfined {
        val (vm, _) = failingVm(IllegalStateException("denied"))
        try {
            vm.setUrl("https://example.org/clip.mp4")

            vm.addToSchedule()
            val message = vm.message.first { it != null }

            assertEquals("denied", message)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a failed clear leaves the live media alone`() = runVmTestUnconfined {
        // Still playing on the desktop, so forgetting it here would remove the
        // operator's only way to try again.
        val settings = AppSettings(InMemorySettingsStorage())
        val ws = FakeWsSender()
        val vm = MediaViewModel(settings, ServerEventService(settings), ws)
        try {
            vm.setUrl("https://example.org/clip.mp4")
            vm.goLive()
            vm.liveUrl.first { it != null }

            ws.failWith(IllegalStateException("socket closed"))
            vm.clearScreen()
            vm.message.first { it == "socket closed" }

            assertNotNull(vm.liveUrl.value)
        } finally {
            tearDown(vm)
        }
    }

    // ── Uploading a picked file ──────────────────────────────────────────
    //
    // The path an operator takes with a clip on their phone and no copy on the
    // desktop. The upload itself is MediaCastService's job; what is checked here
    // is what the screen is left holding afterwards — because a half-composed
    // state (uploaded set but source still URL, or the spinner never lowered)
    // strands them mid-service with no way back.

    private fun uploadVm(
        answer: MockRequestHandleScope.() -> HttpResponseData,
    ): Pair<MediaViewModel, FakeWsSender> {
        val settings = AppSettings(InMemorySettingsStorage())
        val ws = FakeWsSender()
        val client = HttpClient(
            MockEngine { request ->
                // MockEngine never reads a streamed body on its own, so drain it here
                // or the progress callback never fires.
                (request.body as? OutgoingContent.WriteChannelContent)?.writeTo(ByteChannel())
                answer()
            },
        )
        val vm = MediaViewModel(
            settings,
            ServerEventService(settings),
            ws,
            serviceFactory = { s, w -> MediaCastService(s, w, client) },
        )
        return vm to ws
    }

    /** A picked file that reports its bytes going out in two halves. */
    private fun picked(name: String = "holiday_clip.mp4", size: Long = 100L) =
        PickedMediaFile(name, size) { _, onProgress ->
            onProgress(size / 2)
            onProgress(size)
        }

    @Test
    fun `an uploaded file becomes what the screen will send`() = runVmTestUnconfined {
        val (vm, _) = uploadVm {
            respond("""{"ok":true,"path":"/media/clip.mp4","name":"Holiday clip","mediaType":"local"}""")
        }
        try {
            vm.uploadPicked(picked())
            vm.uploading.first { !it }

            val uploaded = assertNotNull(vm.uploaded.value)
            assertEquals("/media/clip.mp4", uploaded.path)
            assertEquals("Holiday clip", uploaded.title)
            assertEquals("local", uploaded.mediaType)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `an upload switches the screen to the upload source`() = runVmTestUnconfined {
        // Without this the operator uploads a file and Go Live still sends the
        // (empty) URL field, which reads as the button doing nothing.
        val (vm, _) = uploadVm { respond("""{"ok":true,"path":"/media/clip.mp4","name":"Clip"}""") }
        try {
            vm.uploadPicked(picked())
            vm.uploading.first { !it }

            assertEquals(MediaSource.UPLOAD, vm.source.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a server that returns no name falls back to the file's own`() = runVmTestUnconfined {
        val (vm, _) = uploadVm { respond("""{"ok":true,"path":"/media/x.mp4","name":""}""") }
        try {
            vm.uploadPicked(picked("holiday_clip.mp4"))
            vm.uploading.first { !it }

            assertEquals("holiday clip", assertNotNull(vm.uploaded.value).title)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `the operator is told the upload landed`() = runVmTestUnconfined {
        val (vm, _) = uploadVm { respond("""{"ok":true,"path":"/media/x.mp4","name":"X"}""") }
        try {
            vm.uploadPicked(picked())
            vm.uploading.first { !it }

            assertEquals("Uploaded — ready to go live", vm.message.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `progress runs to completion as the file streams`() = runVmTestUnconfined {
        val (vm, _) = uploadVm { respond("""{"ok":true,"path":"/media/x.mp4","name":"X"}""") }
        try {
            vm.uploadPicked(picked(size = 100L))
            vm.uploading.first { !it }

            assertEquals(1f, vm.uploadProgress.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a file of unknown size uploads without reporting progress`() = runVmTestUnconfined {
        // Some pickers cannot say how large a file is; the upload must still run
        // rather than dividing by zero.
        val (vm, _) = uploadVm { respond("""{"ok":true,"path":"/media/x.mp4","name":"X"}""") }
        try {
            vm.uploadPicked(PickedMediaFile("clip.mp4", 0L) { _, onProgress -> onProgress(10L) })
            vm.uploading.first { !it }

            assertEquals(0f, vm.uploadProgress.value)
            assertNotNull(vm.uploaded.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a refused upload leaves nothing composed`() = runVmTestUnconfined {
        // Go Live must not offer a path the desktop never stored.
        val (vm, _) = uploadVm { respondError(HttpStatusCode.InternalServerError) }
        try {
            vm.uploadPicked(picked())
            vm.uploading.first { !it }

            assertNull(vm.uploaded.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a refused upload says so`() = runVmTestUnconfined {
        val (vm, _) = uploadVm { respondError(HttpStatusCode.InternalServerError) }
        try {
            vm.uploadPicked(picked())
            vm.uploading.first { !it }

            assertNotNull(vm.message.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a refused upload leaves the screen on the source it was on`() = runVmTestUnconfined {
        val (vm, _) = uploadVm { respondError(HttpStatusCode.BadRequest) }
        try {
            vm.uploadPicked(picked())
            vm.uploading.first { !it }

            assertEquals(MediaSource.URL, vm.source.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `the spinner is lowered whether the upload worked or not`() = runVmTestUnconfined {
        // A stuck spinner is the failure the operator cannot get out of.
        val (ok, _) = uploadVm { respond("""{"ok":true,"path":"/m/x.mp4","name":"X"}""") }
        val (bad, _) = uploadVm { respondError(HttpStatusCode.InternalServerError) }
        try {
            ok.uploadPicked(picked())
            bad.uploadPicked(picked())

            assertFalse(ok.uploading.first { !it })
            assertFalse(bad.uploading.first { !it })
        } finally {
            tearDown(ok)
            tearDown(bad)
        }
    }

    @Test
    fun `an uploaded file is what goes live and not the url field`() = runVmTestUnconfined {
        val (vm, ws) = uploadVm {
            respond("""{"ok":true,"path":"/media/clip.mp4","name":"Clip","mediaType":"local"}""")
        }
        try {
            vm.setUrl("https://example.org/ignored.mp4")
            vm.uploadPicked(picked())
            vm.uploading.first { !it }

            vm.goLive()

            assertEquals(WsMessageType.PROJECT, ws.lastType)
            assertTrue("/media/clip.mp4" in ws.lastPayload, ws.lastPayload)
            assertTrue("ignored.mp4" !in ws.lastPayload, ws.lastPayload)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `a name that is only separators falls back to the site`() {
        assertEquals("example.org", mediaTitleFrom("https://example.org/_-_.mp4"))
    }

    @Test
    fun `adding and clearing say something even when the desktop gives no reason`() = runVmTestUnconfined {
        val (adding, _) = failingVm(IllegalStateException())
        val (clearing, _) = failingVm(IllegalStateException())
        try {
            adding.setUrl("https://example.org/clip.mp4")
            adding.addToSchedule()
            assertTrue(adding.message.first { it != null }.orEmpty().isNotBlank())

            clearing.clearScreen()
            assertTrue(clearing.message.first { it != null }.orEmpty().isNotBlank())
        } finally {
            tearDown(adding, clearing)
        }
    }

    @Test
    fun `an upload that fails without a reason still says something`() = runVmTestUnconfined {
        val (vm, _) = uploadVm { throw IllegalStateException() }
        try {
            vm.uploadPicked(picked())
            vm.uploading.first { !it }

            assertTrue(vm.message.value.orEmpty().isNotBlank())
            assertNull(vm.uploaded.value)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `adding with nothing composed asks for a url and sends nothing`() = runVmTestUnconfined {
        val (vm, ws) = uploadVm { respond("") }
        try {
            vm.addToSchedule()

            assertTrue(vm.message.value.orEmpty().isNotBlank())
            assertTrue(ws.calls.isEmpty())
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `an address with no site in it is its own title`() {
        assertEquals("", mediaTitleFrom(""))
    }
}
