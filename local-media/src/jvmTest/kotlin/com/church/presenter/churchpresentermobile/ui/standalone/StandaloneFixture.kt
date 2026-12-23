package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.LocalVideo
import com.church.presenter.churchpresentermobile.model.SlideMessageType
import com.church.presenter.churchpresentermobile.present.FakeVideoFiles
import com.church.presenter.churchpresentermobile.present.PhotoLibrary
import com.church.presenter.churchpresentermobile.present.SinkRegistry
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.present.StoredPhoto
import com.church.presenter.churchpresentermobile.present.VIDEO_INDEX_FILE
import com.church.presenter.churchpresentermobile.present.VideoLibrary
import com.church.presenter.churchpresentermobile.testutil.FakeOutputSink
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.viewmodel.LocalPhotosViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * A real engine with a fake screen behind it, and libraries already holding something: a copy of what
 * these tests use of :live-controls' StandaloneHarness.kt. Change both together.
 */
internal class StandaloneFixture {
    val registry = SinkRegistry()
    val sink = FakeOutputSink(id = "screen", displayName = "The hall screen")
    val engine = StandaloneEngine(MutableStateFlow(AppMode.STANDALONE), registry)

    init {
        // Registration is enough: the registry broadcasts to every sink it holds,
        // and attaching is what a real display does with the frames it receives.
        registry.register(sink)
    }

    /** The words on the audience screen right now, if any. */
    val liveText: String?
        get() = sink.rendered.lastOrNull()?.slide?.body

    /** The page or video the screen is showing, if any. */
    val liveMedia: String?
        get() = sink.rendered.lastOrNull()?.slide?.mediaUrl

    /** What the last envelope asked the screen to do. */
    val lastMessage: SlideMessageType?
        get() = sink.rendered.lastOrNull()?.type
}

/**
 * A photo library with [count] photos already picked, served from [baseUrl].
 *
 * A null [baseUrl] is the phone's own server not being up yet, which is the
 * state where nothing can be projected.
 */
internal fun photoLibraryWith(count: Int, baseUrl: String? = "http://192.168.1.50:8080"): PhotoLibrary {
    var next = 0
    val library = PhotoLibrary(newId = { "p${next++}" }, downscale = { it })
    library.serveFrom(baseUrl)
    repeat(count) { i -> library.add("photo$i.jpg", byteArrayOf(1, 2, 3)) }
    return library
}

@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.showLocalPhotos(
    library: PhotoLibrary,
    engine: StandaloneEngine?,
    onAddToSchedule: ((StoredPhoto) -> Unit)? = null,
    openPhotoId: String? = null,
    onPhotoOpened: () -> Unit = {},
) = showScreen {
    LocalPhotosScreen(
        library = library,
        presenter = engine,
        onAddToSchedule = onAddToSchedule,
        openPhotoId = openPhotoId,
        onPhotoOpened = onPhotoOpened,
        providedViewModel = LocalPhotosViewModel(library, engine),
    )
}

/** A video library holding [titles], served from [baseUrl], or from nowhere while that is null. */
internal fun videoLibraryWith(
    vararg titles: String,
    baseUrl: String? = "http://192.168.1.50:8080",
): VideoLibrary {
    val files = FakeVideoFiles()
    val store = InMemoryFileStorage()
    val videos = titles.mapIndexed { i, title -> LocalVideo(id = "v$i", title = title, fileName = "v$i.mp4") }
    videos.forEach { files.files[it.fileName] = ByteArray(8) }
    store.write(VIDEO_INDEX_FILE, Json.encodeToString(ListSerializer(LocalVideo.serializer()), videos))
    return VideoLibrary(files, store, newId = { "new" }, now = { 0L }).also {
        it.load()
        it.serveFrom(baseUrl)
    }
}
