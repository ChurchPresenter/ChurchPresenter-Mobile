package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.MediaItemPayload
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What each media action sends over the WebSocket: its type, its payload, and whether it waits for an answer. */
class MediaWsActionsTest {

    private val settings get() = AppSettings(InMemorySettingsStorage())

    @Test
    fun mediaGoLiveScheduleClearAndTransport() = runTest {
        val ws = FakeWsSender()
        val svc = MediaCastService(settings, ws)
        val item = MediaItemPayload(mediaUrl = "https://h/clip.mp4", mediaTitle = "Clip")

        svc.goLive(item).getOrThrow()
        assertEquals(WsMessageType.PROJECT, ws.lastType)
        assertTrue(ws.lastPayload.contains("clip.mp4"))

        svc.addToSchedule(item).getOrThrow()
        assertEquals(WsMessageType.ADD_TO_SCHEDULE, ws.lastType)

        svc.clearScreen().getOrThrow()
        assertEquals(WsMessageType.CLEAR, ws.lastType)
        svc.playPause().getOrThrow()
        assertEquals(WsMessageType.MEDIA_PLAY_PAUSE, ws.lastType)
        svc.stop().getOrThrow()
        assertEquals(WsMessageType.MEDIA_STOP, ws.lastType)
        svc.seekForward().getOrThrow()
        assertEquals(WsMessageType.MEDIA_SEEK_FORWARD, ws.lastType)
        svc.seekBackward().getOrThrow()
        assertEquals(WsMessageType.MEDIA_SEEK_BACKWARD, ws.lastType)
        svc.seekTo(1500).getOrThrow()
        assertEquals(WsMessageType.MEDIA_SEEK_TO, ws.lastType)
        assertEquals("1500", ws.lastPayload)
        svc.setVolume(0.5f).getOrThrow()
        assertEquals(WsMessageType.MEDIA_SET_VOLUME, ws.lastType)
        svc.muteToggle().getOrThrow()
        assertEquals(WsMessageType.MEDIA_MUTE_TOGGLE, ws.lastType)
        assertTrue(ws.calls.last().third) // transport controls are fire-and-forget
    }
}
