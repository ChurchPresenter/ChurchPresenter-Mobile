package com.church.presenter.churchpresentermobile.shell

import com.church.presenter.churchpresentermobile.library.createFileStore
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.supportsEmbeddedServer
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.present.CanvasOutput
import com.church.presenter.churchpresentermobile.present.CanvasProjectionRouter
import com.church.presenter.churchpresentermobile.present.CanvasProjector
import com.church.presenter.churchpresentermobile.present.LocalVideoFiles
import com.church.presenter.churchpresentermobile.present.OutputSink
import com.church.presenter.churchpresentermobile.present.PhotoLibrary
import com.church.presenter.churchpresentermobile.present.PresentationKeepAlive
import com.church.presenter.churchpresentermobile.present.ProjectionRouter
import com.church.presenter.churchpresentermobile.present.RemoteCanvasProjector
import com.church.presenter.churchpresentermobile.present.SinkRegistry
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.present.VideoLibrary
import com.church.presenter.churchpresentermobile.present.VideoTransport
import com.church.presenter.churchpresentermobile.present.createPhotoFiles
import com.church.presenter.churchpresentermobile.present.createVideoFiles
import com.church.presenter.churchpresentermobile.present.cueFor
import com.church.presenter.churchpresentermobile.present.sink.WebPageSink
import com.church.presenter.churchpresentermobile.present.sink.createExternalDisplaySink
import com.church.presenter.churchpresentermobile.tv.PhoneAdvert
import kotlinx.coroutines.flow.StateFlow

/**
 * What puts a slide on a screen: the engine, the media it can show and the outputs it draws on.
 *
 * In remote mode [router] hands every action to [desktop] unchanged. In standalone the same actions
 * are handled here, by [engine], and drawn by whichever outputs are attached. The services are given
 * the router and never know which of the two it was.
 *
 * Building one starts nothing. [PresentationLifecycle] runs it.
 */
internal class Presentation(
    private val settings: AppSettings,
    mode: StateFlow<AppMode>,
    desktop: ServerEventService,
    now: () -> Long,
    newId: () -> String,
) {
    val outputs = SinkRegistry()
    val engine = StandaloneEngine(mode, outputs)
    val router = ProjectionRouter(mode, desktop, engine)

    /** Photos picked for this service, for the screen that picks them and the server that serves them. */
    val photos = PhotoLibrary(newId = newId, files = createPhotoFiles())

    /** Videos copied onto this device. */
    val videos = VideoLibrary(
        files = createVideoFiles(),
        store = createFileStore(),
        newId = newId,
        now = now,
    ).also {
        it.load()
        LocalVideoFiles.resolve = it::localFileUrl
    }

    /**
     * Plays a video on the hall screen. It outlives the Media tab, so a clip keeps its time when the
     * operator goes to the Bible mid-video. The engine asks it how a video slide should be playing,
     * and it tells the engine when that changes.
     */
    val videoTransport = VideoTransport(clock = now).also {
        engine.videoCue = it::cueFor
        it.onChange = engine::refreshVideo
    }

    /** The canvas's live page, served at the same address as the photos. */
    private val canvasOutput = CanvasOutput(photos.baseUrl)

    /** Where the canvas goes live: this device's outputs in standalone, the desktop's in remote. */
    val canvas = CanvasProjectionRouter(
        mode = mode,
        standalone = CanvasProjector(canvasOutput, engine),
        remote = RemoteCanvasProjector(settings, desktop.liveSlide),
    )

    /**
     * Registers the outputs this platform has, attached or not, so the list can say "no screen
     * connected" rather than leave the option out.
     */
    fun registerOutputs(
        externalDisplay: OutputSink? = createExternalDisplaySink(),
        servesWebPage: Boolean = supportsEmbeddedServer,
    ) {
        externalDisplay?.let(outputs::register)
        if (servesWebPage) outputs.register(webPage())
    }

    /** Attaches every output in standalone and detaches it in any other mode. */
    suspend fun attachOutputsFor(mode: AppMode) {
        outputs.all().forEach { if (mode == AppMode.STANDALONE) it.attach() else it.detach() }
        outputs.refreshStatuses()
    }

    /** The page is at [address] now; null once nothing is served. */
    internal fun servedFrom(address: String?) {
        photos.serveFrom(address)
        videos.serveFrom(address)
        if (address == null) {
            PresentationKeepAlive.stop()
            PhoneAdvert.stop()
        } else {
            // Holds the CPU and Wi-Fi awake while serving, or the display drops out the moment the phone locks.
            PresentationKeepAlive.start(address)
        }
    }

    private fun webPage() = WebPageSink(
        preferredPort = settings.standalonePort,
        onPortBound = {
            // Remembered, so the address given to the TV is the same next service.
            settings.standalonePort = it
            // Lets ChurchPresenter on a TV find this phone without anyone typing its address.
            PhoneAdvert.start(it)
        },
        photos = { id -> canvasOutput.source.photo(id) ?: photos.source.photo(id) },
        onBaseUrl = ::servedFrom,
        videos = videos.source,
    )
}
