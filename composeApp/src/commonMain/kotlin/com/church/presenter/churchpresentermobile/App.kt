package com.church.presenter.churchpresentermobile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.ImageLoader
import coil3.compose.LocalPlatformContext
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade
import com.church.presenter.churchpresentermobile.bibleimport.catalog.BibleDownloads
import com.church.presenter.churchpresentermobile.bibleimport.catalog.BibleWebCatalog
import com.church.presenter.churchpresentermobile.calendar.CalendarRepository
import com.church.presenter.churchpresentermobile.calendar.sync.SongCatalogStore
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHost
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.library.CanvasPictures
import com.church.presenter.churchpresentermobile.library.CanvasRepository
import com.church.presenter.churchpresentermobile.library.LibraryRepository
import com.church.presenter.churchpresentermobile.library.LocalBibleRepository
import com.church.presenter.churchpresentermobile.library.PlayLogRepository
import com.church.presenter.churchpresentermobile.library.ServiceOrder
import com.church.presenter.churchpresentermobile.library.createFileStore
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.model.ScheduleItem
import com.church.presenter.churchpresentermobile.model.supportsEmbeddedServer
import com.church.presenter.churchpresentermobile.model.supportsStandalone
import com.church.presenter.churchpresentermobile.network.BibleCatalog
import com.church.presenter.churchpresentermobile.network.BibleService
import com.church.presenter.churchpresentermobile.network.PingReporter
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.network.SongCatalog
import com.church.presenter.churchpresentermobile.network.SongService
import com.church.presenter.churchpresentermobile.network.createImageHttpClient
import com.church.presenter.churchpresentermobile.present.CanvasOutput
import com.church.presenter.churchpresentermobile.present.CanvasProjectionRouter
import com.church.presenter.churchpresentermobile.present.CanvasProjector
import com.church.presenter.churchpresentermobile.present.LocalVideoFiles
import com.church.presenter.churchpresentermobile.present.PhotoLibrary
import com.church.presenter.churchpresentermobile.present.PlayRecorder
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
import com.church.presenter.churchpresentermobile.present.decodedImageSize
import com.church.presenter.churchpresentermobile.present.downscaleImage
import com.church.presenter.churchpresentermobile.present.reportNowShowing
import com.church.presenter.churchpresentermobile.present.runVideoClock
import com.church.presenter.churchpresentermobile.present.sink.EXTERNAL_DISPLAY_SINK_ID
import com.church.presenter.churchpresentermobile.present.sink.WebPageSink
import com.church.presenter.churchpresentermobile.present.sink.createExternalDisplaySink
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.announcements_title
import com.church.presenter.churchpresentermobile.strings.app_title
import com.church.presenter.churchpresentermobile.strings.bible_chapter_label
import com.church.presenter.churchpresentermobile.strings.deep_link_connected
import com.church.presenter.churchpresentermobile.strings.media_title
import com.church.presenter.churchpresentermobile.strings.tab_bible
import com.church.presenter.churchpresentermobile.strings.tab_library
import com.church.presenter.churchpresentermobile.strings.tab_more
import com.church.presenter.churchpresentermobile.strings.tab_presentation
import com.church.presenter.churchpresentermobile.strings.tab_songs
import com.church.presenter.churchpresentermobile.ui.AnnouncementsScreen
import com.church.presenter.churchpresentermobile.ui.AppBackHandler
import com.church.presenter.churchpresentermobile.ui.BibleScreen
import com.church.presenter.churchpresentermobile.ui.BottomTabBar
import com.church.presenter.churchpresentermobile.ui.ConnectSetupScreen
import com.church.presenter.churchpresentermobile.ui.ContactOverlay
import com.church.presenter.churchpresentermobile.ui.ContactScreen
import com.church.presenter.churchpresentermobile.ui.DictionaryScreen
import com.church.presenter.churchpresentermobile.ui.GearButton
import com.church.presenter.churchpresentermobile.ui.LocalHeaderAccessory
import com.church.presenter.churchpresentermobile.ui.MediaScreen
import com.church.presenter.churchpresentermobile.ui.ModeBadge
import com.church.presenter.churchpresentermobile.ui.ModePickerScreen
import com.church.presenter.churchpresentermobile.ui.MoreScreen
import com.church.presenter.churchpresentermobile.ui.MoreTwoPane
import com.church.presenter.churchpresentermobile.ui.NavRail
import com.church.presenter.churchpresentermobile.ui.NewBadges
import com.church.presenter.churchpresentermobile.ui.PicturesScreen
import com.church.presenter.churchpresentermobile.ui.PresentationScreen
import com.church.presenter.churchpresentermobile.ui.QAAdminScreen
import com.church.presenter.churchpresentermobile.ui.QrScanButton
import com.church.presenter.churchpresentermobile.ui.ScheduleDrawerContent
import com.church.presenter.churchpresentermobile.ui.ScreenHeader
import com.church.presenter.churchpresentermobile.ui.ServiceOrderDrawerContent
import com.church.presenter.churchpresentermobile.ui.SettingsScreen
import com.church.presenter.churchpresentermobile.ui.SettingsSection
import com.church.presenter.churchpresentermobile.ui.SongsTable
import com.church.presenter.churchpresentermobile.ui.SplashScreen
import com.church.presenter.churchpresentermobile.ui.StatusScreen
import com.church.presenter.churchpresentermobile.ui.UiTags
import com.church.presenter.churchpresentermobile.ui.WebScreen
import com.church.presenter.churchpresentermobile.ui.bibles.BiblesPage
import com.church.presenter.churchpresentermobile.ui.bibles.BiblesScreen
import com.church.presenter.churchpresentermobile.ui.calendar.CalendarScreen
import com.church.presenter.churchpresentermobile.ui.canvas.CanvasScreen
import com.church.presenter.churchpresentermobile.ui.isTabletWindow
import com.church.presenter.churchpresentermobile.ui.library.AnnouncementEditorScreen
import com.church.presenter.churchpresentermobile.ui.library.LibraryScreen
import com.church.presenter.churchpresentermobile.ui.library.LibraryTwoPane
import com.church.presenter.churchpresentermobile.ui.library.SongEditorScreen
import com.church.presenter.churchpresentermobile.ui.moreDestinationTitle
import com.church.presenter.churchpresentermobile.ui.standalone.CcliReportScreen
import com.church.presenter.churchpresentermobile.ui.standalone.DisplaySettingsPage
import com.church.presenter.churchpresentermobile.ui.standalone.LiveBar
import com.church.presenter.churchpresentermobile.ui.standalone.LiveChip
import com.church.presenter.churchpresentermobile.ui.standalone.LocalMediaScreen
import com.church.presenter.churchpresentermobile.ui.standalone.LocalNoticesScreen
import com.church.presenter.churchpresentermobile.ui.standalone.LocalPhotosScreen
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.ui.usesNavRail
import com.church.presenter.churchpresentermobile.ui.usesTwoPaneLayout
import com.church.presenter.churchpresentermobile.util.Analytics
import com.church.presenter.churchpresentermobile.util.AnalyticsEvent
import com.church.presenter.churchpresentermobile.util.AnalyticsParam
import com.church.presenter.churchpresentermobile.util.CrashReporting
import com.church.presenter.churchpresentermobile.util.Logger
import com.church.presenter.churchpresentermobile.util.RemoteConfig
import com.church.presenter.churchpresentermobile.util.RemoteConfigDefaults
import com.church.presenter.churchpresentermobile.util.RemoteConfigKeys
import com.church.presenter.churchpresentermobile.util.isDebugBuild
import com.church.presenter.churchpresentermobile.viewmodel.AnnouncementsViewModel
import com.church.presenter.churchpresentermobile.viewmodel.BibleViewModel
import com.church.presenter.churchpresentermobile.viewmodel.DictionaryViewModel
import com.church.presenter.churchpresentermobile.viewmodel.MediaSource
import com.church.presenter.churchpresentermobile.viewmodel.MediaViewModel
import com.church.presenter.churchpresentermobile.viewmodel.PicturesViewModel
import com.church.presenter.churchpresentermobile.viewmodel.PresentationsViewModel
import com.church.presenter.churchpresentermobile.viewmodel.QAViewModel
import com.church.presenter.churchpresentermobile.viewmodel.ScheduleViewModel
import com.church.presenter.churchpresentermobile.viewmodel.SongsViewModel
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState
import com.church.presenter.churchpresentermobile.viewmodel.StatusViewModel
import com.church.presenter.churchpresentermobile.viewmodel.WebViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

/**
 * The whole app.
 *
 * @param appSettings The persisted settings the whole shell reads. Defaults to
 * the real store; supplied by tests so what the app shows after the splash —
 * mode picker, connection setup, status check or the tab strip — is decided by
 * the test rather than by whatever happens to be on the machine running it.
 * @param onLaunchPing How the launch ping reaches the live map, taking the
 * install id. Supplied only by tests: the default is the real reporter, and
 * without this seam merely *rendering* App in a test sends a request to
 * churchpresenter.org and books a phantom install on the map. The same seam
 * shape as `providedViewModel` / `serviceFactory` elsewhere in this codebase.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Preview
fun App(
    appSettings: AppSettings = remember { AppSettings() },
    onLaunchPing: (String) -> Unit = { PingReporter.pingOnOpen(it) },
) {
    // Seed the process-wide mode holder from persisted settings before anything
    // reads it. AppSettings coerces to REMOTE on platforms without an output
    // sink, so the web build is unaffected by any of this.
    remember(appSettings) { AppModeHolder.init(appSettings) }
    val appMode by AppModeHolder.mode.collectAsState()

    // Anonymous, city-level ping to the live user map — fires once per app launch.
    // Only send the persistent device id when the user has opted into usage
    // analytics — matching the desktop app's equivalent gate (main.kt) and the
    // server's documented privacy intent. Opted-out users still send an
    // anonymous geo ping (PingReporter treats a blank id as "no id").
    LaunchedEffect(Unit) {
        onLaunchPing(pingDeviceId(appSettings.isTelemetryEnabled, appSettings.deviceId))
    }

    val toastState = remember { ToastHostState() }

    // ── Deep link / QR code: churchpresenter://connect?host=…&port=…&apikey=… ──
    // DeepLinkHandler.appliedCount increments each time a valid URL is applied.
    // We pick up the fresh values, bump settingsSaveToken so every screen reloads,
    // and show a snackbar so the user knows the settings changed.
    val deepLinkCount by DeepLinkHandler.appliedCount.collectAsState()

    // Demo mode — driven by Firebase Remote Config (default: false).
    // Read eagerly so the app has a value before the async fetch completes,
    // then update the state once fetchAndActivate returns.
    // Debug builds always skip demo mode so developers work against live data.
    var isDemoMode by remember {
        mutableStateOf(
            startsInDemoMode(
                isDebug = isDebugBuild,
                remoteFlag = RemoteConfig.getBoolean(
                    RemoteConfigKeys.IS_DEMO_MODE,
                    RemoteConfigDefaults.IS_DEMO_MODE,
                ),
            ),
        )
    }
    // On debug builds the LaunchedEffect is omitted entirely — we never call
    // fetchAndActivate, so Remote Config cannot activate a demo-mode flag and
    // isDemoMode is guaranteed to stay false for the lifetime of the composition.
    if (!isDebugBuild) {
        LaunchedEffect(Unit) {
            RemoteConfig.fetchAndActivate { _ ->
                isDemoMode = RemoteConfig.getBoolean(RemoteConfigKeys.IS_DEMO_MODE, RemoteConfigDefaults.IS_DEMO_MODE)
            }
        }
    }
    // Log every time isDemoMode flips so we can confirm the recomposition fires
    LaunchedEffect(isDemoMode) {
        Logger.d("App", "isDemoMode = $isDemoMode")
    }

    // ── Shared persistent WebSocket connection ──────────────────────────
    // Single ServerEventService used by all ViewModels for both receiving
    // server-push events and sending action messages.
    val eventService = remember { ServerEventService(appSettings) }

    // ── Projection routing ────────────────────────────────────────────────
    // In REMOTE mode the router delegates verbatim to eventService, so every
    // service below behaves exactly as it always has. In STANDALONE mode the
    // same actions are handled locally by StandaloneEngine and slides are
    // rendered by whatever output sinks are attached. Services are handed the
    // router instead of eventService and are unaware the distinction exists.
    val sinkRegistry = remember { SinkRegistry() }
    // The on-device library. Owned here so the Library tab and the standalone
    // controller see the same content without either owning the other.
    val libraryRepository = remember {
        LibraryRepository(now = { Clock.System.now().toEpochMilliseconds() })
    }
    // Planned services. Its own file, like the Bible library, so a plan is never rewritten by a
    // song edit and can be synced with a desktop on its own.
    val calendarRepository = remember { CalendarRepository() }
    // The desktop's songbooks as last received, for planning when no desktop answers.
    val songCatalogStore = remember { SongCatalogStore() }
    // Translations copied onto this device. Separate from the song library because a Bible is
    // megabytes and that document is rewritten whole on every song edit.
    val bibleRepository = remember {
        LocalBibleRepository(now = { Clock.System.now().toEpochMilliseconds() })
            .also { it.load() }
    }
    // Downloading Bibles off the web. Here rather than in the Bibles screen because an install
    // outlives that screen ("Run in background"), and the catalogue is worth keeping for the
    // session. Not offered on the web build: its storage cannot hold a Bible, and the archives
    // do not allow a browser to fetch from them.
    val bibleDownloadsSupported = remember { getPlatform().os != "web" }
    val bibleDownloads = remember(bibleRepository) {
        BibleDownloads(bibleRepository, clock = { Clock.System.now().toEpochMilliseconds() })
    }
    val bibleWebCatalog = remember { BibleWebCatalog(now = { Clock.System.now().toEpochMilliseconds() }) }
    // Photos the operator picks for this service. Held here because two things
    // need the same set: the screen that picks and projects them, and the
    // presentation server that serves the bytes to whatever is displaying.
    val photoLibrary = remember { PhotoLibrary(newId = { generateUUID() }, files = createPhotoFiles()) }
    LaunchedEffect(photoLibrary) { photoLibrary.restore(Dispatchers.Default) }
    // The canvas's live page, served by the same server at the same address as the
    // photos, so every output reaches it the way it reaches a photo.
    val canvasOutput = remember(photoLibrary) { CanvasOutput(photoLibrary.baseUrl) }
    val photoBaseUrl by photoLibrary.baseUrl.collectAsState()
    // Sink state as a stream. SinkRegistry.hasAttachedSink is a plain getter, so a screen
    // attaching or detaching would not have recomposed anything reading it.
    val sinkStatuses by sinkRegistry.statuses.collectAsState()
    val standaloneEngine = remember(sinkRegistry) {
        StandaloneEngine(AppModeHolder.mode, sinkRegistry)
    }
    // Videos copied onto this device for standalone, and the player that puts one on the
    // hall screen. Both outlive the Media tab, so a clip keeps its time when the operator
    // goes to the Bible mid-video. The engine asks the transport how a video slide should
    // be playing at every emit; the transport tells the engine when that changes.
    val videoLibrary = remember {
        VideoLibrary(
            files = createVideoFiles(),
            store = createFileStore(),
            newId = { generateUUID() },
            now = { Clock.System.now().toEpochMilliseconds() },
        ).also {
            it.load()
            LocalVideoFiles.resolve = it::localFileUrl
        }
    }
    val videoTransport = remember(standaloneEngine) {
        VideoTransport(clock = { Clock.System.now().toEpochMilliseconds() }).also { transport ->
            standaloneEngine.videoCue = transport::cueFor
            transport.onChange = standaloneEngine::refreshVideo
        }
    }
    LaunchedEffect(videoTransport) { runVideoClock(videoTransport, standaloneEngine::refreshVideo) }
    // Where the canvas goes live: this device's outputs in standalone, the desktop's in
    // remote (after the operator there allows it). One router, read per call, so a
    // canvas left open across a mode switch follows the app, as every other screen does.
    val canvasProjection = remember(canvasOutput, standaloneEngine, eventService) {
        CanvasProjectionRouter(
            mode = AppModeHolder.mode,
            standalone = CanvasProjector(canvasOutput, standaloneEngine),
            remote = RemoteCanvasProjector(appSettings, eventService.liveSlide),
        )
    }
    val desktopConnected by eventService.connected.collectAsState()
    // The canvas on this device's disk, kept apart from the library like the play log.
    val canvasRepository = remember { CanvasRepository() }
    val canvasPictures = remember {
        CanvasPictures(
            newKey = { generateUUID() },
            prepare = { downscaleImage(it) },
            measure = ::decodedImageSize,
        )
    }
    val projectionRouter = remember(standaloneEngine) {
        ProjectionRouter(AppModeHolder.mode, eventService, standaloneEngine)
    }
    // What this device has projected, for the CCLI report. Its own file, so a
    // play never rewrites the library and the library never rewrites the log.
    val playLogRepository = remember {
        PlayLogRepository(now = { Clock.System.now().toEpochMilliseconds() }).also { it.load() }
    }
    // Counts a song or verse only while it is on an attached screen — the
    // recorder watches the engine and the sinks together, so a rehearsal with
    // nothing plugged in never reaches the report.
    LaunchedEffect(standaloneEngine, sinkRegistry, playLogRepository) {
        PlayRecorder(standaloneEngine.currentSlide, sinkRegistry.statuses, playLogRepository).run()
    }
    // The notification pictures what is on the screens, music-player style, so it
    // follows the engine rather than whoever changed the slide.
    LaunchedEffect(standaloneEngine) { reportNowShowing(standaloneEngine, PresentationKeepAlive::show) }

    // ── Output sinks ──────────────────────────────────────────────────────
    // Registered where the platform supports them at all; attached only while
    // the app is in standalone mode. Registering up front is what lets the
    // outputs list say "External display — no screen connected" rather than
    // silently omitting the option.
    LaunchedEffect(sinkRegistry) {
        createExternalDisplaySink()?.let(sinkRegistry::register)
        if (supportsEmbeddedServer) {
            sinkRegistry.register(
                WebPageSink(
                    preferredPort = appSettings.standalonePort,
                    // Remember whatever port was actually bound so the URL the
                    // operator gave the TV stays the same next service.
                    onPortBound = { appSettings.standalonePort = it },
                    // The same server that serves the display page serves the
                    // operator's photos, so the browser screen and the in-process
                    // one fetch an image from the identical address.
                    photos = { id -> canvasOutput.source.photo(id) ?: photoLibrary.source.photo(id) },
                    onBaseUrl = {
                        photoLibrary.serveFrom(it)
                        videoLibrary.serveFrom(it)
                    },
                    // Videos stream from the same server, a range at a time.
                    videos = videoLibrary.source,
                ),
            )
        }
        // Sinks report asynchronously — a display can appear seconds after
        // attach, or vanish mid-service — so mirror each sink's own status flow
        // into the registry's aggregate for the outputs UI.
        sinkRegistry.all().forEach { sink ->
            launch { sink.status.collect { sinkRegistry.refreshStatuses() } }
        }
    }
    // Attach on entering standalone, detach on leaving it, so a remote-mode user
    // never has a presentation window opened behind their back.
    LaunchedEffect(appMode) {
        sinkRegistry.all().forEach { sink ->
            if (appMode == AppMode.STANDALONE) sink.attach() else sink.detach()
        }
        sinkRegistry.refreshStatuses()
    }

    // Re-ping the live map once this session actually connects to a desktop, so
    // the server can distinguish paired mobile use from standalone (opened but
    // never connected). `first { it }` suspends until the first successful
    // connect and then completes, so reconnects don't re-fire it. If the app
    // never connects, this just stays suspended until disposed. Same telemetry
    // gate as pingOnOpen above.
    LaunchedEffect(eventService) {
        eventService.connected.first { it }
        PingReporter.pingConnected(pingDeviceId(appSettings.isTelemetryEnabled, appSettings.deviceId))
    }

    // Pause the WebSocket reconnect loop while the app is backgrounded so it stops
    // retrying connects to the server (which otherwise keep threads busy and can
    // surface as a background ANR). Resumes when the app returns to the foreground.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, eventService) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> eventService.pause()
                Lifecycle.Event.ON_START -> eventService.resume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // ── Session-scoped ViewModels ─────────────────────────────────────────
    // Created ONCE here in App() which is never removed from the composition.
    // This guarantees the loaded book/song lists survive tab switches forever —
    // no data is ever discarded just because the user navigated to another tab.
    // Where Bible text is read from, decided per call by the current mode: the desktop in
    // remote, a downloaded translation in standalone — and, when the desktop cannot be
    // reached mid-service, the downloaded one rather than an empty tab.
    val bibleCatalog = remember(appSettings, bibleRepository) {
        BibleCatalog(
            mode = AppModeHolder.mode,
            remote = BibleService(appSettings, projectionRouter),
            bibles = bibleRepository,
        )
    }
    // What "add to schedule" writes to in standalone: an ordered list on this
    // device, in place of a desktop schedule that isn't there.
    val serviceOrder = remember(libraryRepository) { ServiceOrder(libraryRepository) }
    val bibleViewModel: BibleViewModel = viewModel(key = "bible_$isDemoMode") {
        BibleViewModel(
            appSettings,
            projectionRouter,
            isDemoMode,
            standaloneEngine,
            catalog = bibleCatalog,
            service = serviceOrder,
        )
    }
    // Where song content is read from, decided per call by the current mode —
    // the desktop in remote, this device's library in standalone. The same idea
    // as projectionRouter above, applied to reads instead of actions.
    val songCatalog = remember(appSettings, libraryRepository) {
        SongCatalog(
            mode = AppModeHolder.mode,
            remote = SongService(appSettings, projectionRouter),
            library = libraryRepository,
            catalogStore = songCatalogStore,
        )
    }
    val songsViewModel: SongsViewModel = viewModel(key = "songs_$isDemoMode") {
        SongsViewModel(
            appSettings,
            eventService,
            isDemoMode,
            projectionRouter,
            standaloneEngine,
            service = serviceOrder,
            catalog = songCatalog,
        )
    }
    val picturesViewModel: PicturesViewModel = viewModel(key = "pictures_$isDemoMode") {
        PicturesViewModel(appSettings, projectionRouter, isDemoMode)
    }
    val presentationsViewModel: PresentationsViewModel = viewModel(key = "presentations_$isDemoMode") {
        PresentationsViewModel(appSettings, projectionRouter, isDemoMode)
    }
    val scheduleViewModel: ScheduleViewModel = viewModel(key = isDemoMode.toString()) {
        ScheduleViewModel(appSettings, eventService, isDemoMode)
    }
    val qaViewModel: QAViewModel = viewModel(key = "qa") {
        QAViewModel(appSettings, eventService)
    }
    val dictionaryViewModel: DictionaryViewModel = viewModel(key = "dictionary") {
        DictionaryViewModel(appSettings, projectionRouter)
    }
    val announcementsViewModel: AnnouncementsViewModel = viewModel(key = "announcements") {
        AnnouncementsViewModel(appSettings, projectionRouter)
    }
    val webViewModel: WebViewModel = viewModel(key = "web") {
        WebViewModel(appSettings, projectionRouter)
    }
    val mediaViewModel: MediaViewModel = viewModel(key = "media") {
        MediaViewModel(appSettings, eventService, projectionRouter)
    }

    // When the desktop clears its display, reset projection state on mobile
    LaunchedEffect(scheduleViewModel) {
        scheduleViewModel.displayCleared.collect {
            bibleViewModel.onDisplayCleared()
            songsViewModel.onDisplayCleared()
        }
    }

    // When the desktop switches Bible translation, reload books on mobile
    LaunchedEffect(scheduleViewModel) {
        scheduleViewModel.bibleUpdated.collect {
            bibleViewModel.loadBooks(forceReload = true)
        }
    }

    // When the server pushes a songs_updated event, reload songs on mobile
    LaunchedEffect(scheduleViewModel) {
        scheduleViewModel.songsUpdated.collect {
            songsViewModel.loadSongs(forceReload = true)
        }
    }

    // When the server pushes a presentation_updated event, reload presentations on mobile
    LaunchedEffect(scheduleViewModel) {
        scheduleViewModel.presentationUpdated.collect {
            presentationsViewModel.loadPresentations()
        }
    }

    // When the server pushes a pictures_updated event, reload pictures on mobile
    LaunchedEffect(scheduleViewModel) {
        scheduleViewModel.picturesUpdated.collect {
            picturesViewModel.loadPictures()
        }
    }

    // Theme mode – updated whenever the user saves settings
    var themeMode by remember { mutableStateOf(appSettings.themeMode) }

    // Bible navigation state lifted up so the shared toolbar can reflect it
    var bibleBook by remember { mutableStateOf<BibleBook?>(null) }
    var bibleChapter by remember { mutableStateOf<Int?>(null) }
    var bibleNavigateBack: (() -> Unit)? by remember { mutableStateOf(null) }

    // Song detail navigation state
    var songDetailTitle by remember { mutableStateOf<String?>(null) }
    var songDetailBookName by remember { mutableStateOf<String?>(null) }
    var songNavigateBack: (() -> Unit)? by remember { mutableStateOf(null) }

    // Incremented each time the user saves settings; screens react via LaunchedEffect
    var settingsSaveToken by remember { mutableStateOf(0) }

    // Pin the server URL to Crashlytics so every non-fatal report shows which server
    // the app was connected to at the time of the failure.
    LaunchedEffect(settingsSaveToken) {
        CrashReporting.setCustomKey("server_url", appSettings.apiBaseUrl)
        CrashReporting.setCustomKey("server_host", appSettings.host)
        CrashReporting.setCustomKey("server_port", appSettings.port.toString())
        if (settingsSaveToken > 0) {
            Analytics.logEvent(AnalyticsEvent.SETTINGS_SAVED)
        }
    }
    // Library editor navigation. A non-null id edits that item; the "creating"
    // flags open the editor on a blank one (the id is null in that case).
    var editingSongId by remember { mutableStateOf<String?>(null) }
    var creatingSong by remember { mutableStateOf(false) }
    var editingAnnouncementId by remember { mutableStateOf<String?>(null) }
    var creatingAnnouncement by remember { mutableStateOf(false) }

    // Secondary destination selected inside the "More" tab (Q&A / Dictionary), or null for the launcher grid.
    var moreDestination by remember { mutableStateOf<MoreDestination?>(null) }

    // Settings are only opened manually by the user — not on first launch
    var showSettings by remember { mutableStateOf(false) }
    // The page Settings opens on, when something asked for one (the live bar's
    // screens dot asks for Display); null for the usual menu.
    var settingsSection by remember { mutableStateOf<SettingsSection?>(null) }
    // Standalone's live bar folded into the header chip. Persisted: it is a
    // preference about the screen, not about one service.
    var liveBarCollapsed by remember { mutableStateOf(appSettings.liveBarCollapsed) }
    // Getting, converting and managing Bibles, over the tabs like Settings; null when closed.
    var biblesPage by remember { mutableStateOf<BiblesPage?>(null) }
    // Show connect QR-scan setup screen — set to true by the splash callback on
    // first launch (when !appSettings.isConnectSetupDone) or from SettingsScreen.
    var showConnectSetup by remember { mutableStateOf(false) }
    // The contact form over the app, for a mode with no More tab to hold it (calendar mode).
    var showContact by remember { mutableStateOf(false) }

    LaunchedEffect(showSettings) {
        if (!showSettings) settingsSection = null
    }

    // Apply deep-linked settings and notify screens to reload.
    // deepLinkConnectedMsg is evaluated in composable scope so it picks up the
    // fresh host/port values written by DeepLinkHandler before recomposition.
    val deepLinkConnectedMsg = stringResource(
        Res.string.deep_link_connected,
        appSettings.host,
        appSettings.port.toString(),
    )
    LaunchedEffect(deepLinkCount) {
        if (deepLinkCount > 0) {
            settingsSaveToken++
            // Don't open settings if the connect-setup screen handled the scan
            if (deepLinkOpensSettings(showConnectSetup)) {
                showSettings = true
            }
            toastState.show(deepLinkConnectedMsg)
        }
    }
    // Incremented when a song is added to the schedule; triggers drawer reload
    var scheduleRefreshToken by remember { mutableStateOf(0) }

    // ── Schedule-item navigation (drawer → content screen) ────────────────
    // Bible
    var pendingBibleBookName by remember { mutableStateOf<String?>(null) }
    var pendingBibleChapter by remember { mutableStateOf<Int?>(null) }
    var pendingBibleVerses by remember { mutableStateOf<Set<Int>>(emptySet()) }
    // Song
    var pendingSongTitle by remember { mutableStateOf<String?>(null) }
    var pendingSongBook by remember { mutableStateOf<String?>(null) }
    // Picture
    var pendingPictureFolderId by remember { mutableStateOf<String?>(null) }
    var pendingPictureImageIndex by remember { mutableStateOf<Int?>(null) }
    // Presentation
    var pendingPresentationId by remember { mutableStateOf<String?>(null) }
    // Media / Web / Announcement / Dictionary (from schedule-drawer taps)
    var pendingMediaUrl by remember { mutableStateOf<String?>(null) }
    var pendingWebUrl by remember { mutableStateOf<String?>(null) }
    var pendingAnnouncement by remember { mutableStateOf<ScheduleItem?>(null) }
    var pendingDictionaryQuery by remember { mutableStateOf<String?>(null) }

    // The tab strip differs per mode — standalone drops the desktop-only tabs
    // and adds the local controller and library.
    val tabs = AppTab.forMode(appMode)

    // ── Phone shape or tablet shape ───────────────────────────────────────
    // Read from the window rather than asked of the platform, so a window that
    // changes size — a foldable opening, a desktop browser being dragged wider,
    // an iPad entering Split View — moves between the two without a restart.
    val windowSize = LocalWindowInfo.current.containerSize
    val windowWidthDp = with(LocalDensity.current) { windowSize.width.toDp() }
    val windowHeightDp = with(LocalDensity.current) { windowSize.height.toDp() }
    val useRail = usesNavRail(windowWidthDp)
    val twoPane = usesTwoPaneLayout(windowWidthDp)
    // The canvas needs a tablet, not two panes: an iPad held upright is too narrow
    // to split, but has all the room a drawing surface wants.
    val tablet = isTabletWindow(windowWidthDp, windowHeightDp)
    // "New" badges show for one session; see NewBadges.
    val newBadges = remember(appSettings) { NewBadges(appSettings) }

    // Seed the initial tab from any pending shortcut/quick-action so that
    // rememberPagerState starts on the correct page immediately.  Without this,
    // the snapshotFlow's first emission (settledPage == 0) races against the
    // LaunchedEffect(shortcutTab) and can reset navigation back to Songs.
    val initialTab = startTab(TabNavigationHandler.requestedTab.value, tabs)
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }

    // Selecting a tab, hoisted because both strips do it: the phone's bottom bar
    // and the tablet's rail must agree on what a tap means, including the
    // re-tap that backs More out of a sub-screen.
    val selectTab: (AppTab) -> Unit = { tab ->
        if (tapReturnsToMoreLauncher(tab, selectedTab)) moreDestination = null
        selectedTab = tab
    }

    // Applying a drawer tap, hoisted out of the drawer's own lambda so the
    // assignments read at a sane indent. Where the tap *goes* is decided by
    // [destinationFor], which is a plain function over the row's payload.
    val openScheduleItem: (ScheduleDestination) -> Unit = { destination ->
        // Clear any leftover song/bible detail state so the destination shows
        // its own header (with the right back button) rather than the previous
        // screen's.
        songDetailTitle = null
        songDetailBookName = null
        bibleBook = null
        bibleChapter = null

        destination.tab?.let { selectedTab = it }
        destination.moreDestination?.let { moreDestination = it }
        when (destination.tab) {
            AppTab.SONGS -> {
                pendingSongTitle = destination.songTitle
                pendingSongBook = destination.songBook
            }
            AppTab.BIBLE -> {
                pendingBibleBookName = destination.bibleBookName
                pendingBibleChapter = destination.bibleChapter
                pendingBibleVerses = destination.bibleVerses
            }
            AppTab.PRESENTATION -> pendingPresentationId = destination.presentationId
            AppTab.MEDIA -> pendingMediaUrl = destination.mediaUrl
            AppTab.MORE -> when (destination.moreDestination) {
                MoreDestination.PICTURES -> {
                    pendingPictureFolderId = destination.pictureFolderId
                    pendingPictureImageIndex = destination.pictureImageIndex
                }
                MoreDestination.ANNOUNCEMENTS -> pendingAnnouncement = destination.announcement
                MoreDestination.WEB -> pendingWebUrl = destination.webUrl
                MoreDestination.DICTIONARY -> pendingDictionaryQuery = destination.dictionaryQuery
                else -> Unit
            }
            else -> Unit
        }
    }

    // selectedTab is rememberSaveable, so after a mode switch it can still hold a
    // tab that is no longer in the strip. Every index lookup below is therefore
    // written to survive a -1, and this effect settles it on the next frame.
    LaunchedEffect(appMode, tablet) {
        selectedTab = settledTab(selectedTab, tabs)
        // Same for a More destination opened before the switch: standalone cannot
        // fill the desktop-backed screens, so leaving one open would strand the
        // operator on a screen the launcher no longer offers a way back to. The
        // canvas is tablet-only, so a window narrowing to a phone's — Split View — closes it.
        moreDestination = settledMoreDestination(moreDestination, appMode, tablet = tablet)
    }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    // What a pane's header shows in its corners. Beside a rail, nothing: the
    // hamburger is at the rail's top-left and the gear at the window's
    // top-right, drawn once by the shell, so every pane header on a tablet
    // starts and ends with its title.
    // Calendar mode has no drawer: the remote one is the desktop's schedule and the
    // standalone one is this device's running order, and it has neither.
    val hasDrawer = appMode != AppMode.CALENDAR
    val paneMenu: (() -> Unit)? =
        if (useRail || !hasDrawer) null else ({ coroutineScope.launch { drawerState.open() } })
    val paneSettings: (() -> Unit)? = if (useRail) null else ({ showSettings = true })

    // ── Shortcut / Quick-Action tab navigation ────────────────────────────
    // TabNavigationHandler.navigateTo() is called from Android shortcut intents
    // and iOS Quick-Action callbacks. Consume once so it doesn't re-fire.
    val shortcutTab by TabNavigationHandler.requestedTab.collectAsState()
    LaunchedEffect(shortcutTab) {
        shortcutTab?.let { tab ->
            selectedTab = tab
            TabNavigationHandler.consume()
        }
    }

    // ── Pager state — drives swipe-between-tabs ───────────────────────────
    val pagerState = rememberPagerState(
        initialPage = pageForTab(selectedTab, tabs),
        pageCount = { tabs.size },
    )

    // Swipe → update selected tab (settledPage avoids emitting intermediate pages
    // during programmatic animateScrollToPage, which would fight the animation).
    // drop(1) skips the initial emission whose value always matches the already-
    // correct selectedTab; without it the emission races against a pending
    // shortcut navigation and resets the tab back to Songs.
    // Keyed on `tabs` as well as the pager: the two strips are both five entries
    // long, so switching mode neither recreates pagerState (pageCount is
    // unchanged) nor restarts this effect on its own — and it would go on
    // translating page indices through the *previous* mode's strip. That put the
    // app in a permanent media → songs → bible loop after setup, each hop
    // re-firing every tab's network calls.
    LaunchedEffect(pagerState, tabs) {
        snapshotFlow { pagerState.settledPage }.drop(1).collect { page ->
            selectedTab = tabForPage(page, tabs)
        }
    }

    // Tab click → animate pager to matching page + log screen view.
    // Also keyed on `tabs`, because a tab keeps its identity across a mode switch
    // while changing index (SONGS is 0 in remote, 1 in standalone) — without this
    // the pager would be left showing a different tab than the strip highlights.
    LaunchedEffect(selectedTab, tabs) {
        val targetPage = pageForTab(selectedTab, tabs)
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
        Analytics.logEvent(
            AnalyticsEvent.TAB_SELECTED,
            mapOf(AnalyticsParam.TAB_NAME to selectedTab.name.lowercase()),
        )
        // Breadcrumb only — doesn't count against Sentry's event quota, but gives
        // crash reports a trail of which tabs were visited leading up to the crash.
        CrashReporting.log("Tab selected: ${selectedTab.name.lowercase()}")
    }

    // Schedule drawer open → log event
    LaunchedEffect(drawerState.currentValue) {
        if (drawerState.currentValue == DrawerValue.Open) {
            Analytics.logEvent(AnalyticsEvent.SCHEDULE_DRAWER_OPENED)
        }
    }

    // ── Detail-screen flags (hoisted so both toolbar and pager can read them)
    val inSongDetail = selectedTab == AppTab.SONGS && songDetailTitle != null
    val inBibleDetail = selectedTab == AppTab.BIBLE && bibleBook != null
    val inMoreDetail = selectedTab == AppTab.MORE && moreDestination != null
    // The canvas fills the whole window over the shell, rail and all, as the tablet
    // design draws it — it is a drawing surface, and the rail would only crowd it.
    val canvasOpen = tablet && selectedTab == AppTab.MORE && moreDestination == MoreDestination.CANVAS

    // System back inside a More sub-screen returns to the More launcher grid. Not
    // in two panes, where the launcher never went away: back would empty the
    // right-hand pane, which is not what the gesture means anywhere else.
    AppBackHandler(enabled = inMoreDetail && !twoPane) { moreDestination = null }

    // Dedicated image HTTP client: same SSL bypass but no ContentNegotiation,
    // so Coil can read raw JPEG bytes without Ktor interfering.
    val platformContext = LocalPlatformContext.current
    val httpClient = remember { createImageHttpClient() }
    val imageLoader = remember(platformContext, httpClient) {
        ImageLoader.Builder(platformContext)
            .components { add(KtorNetworkFetcherFactory(httpClient = httpClient)) }
            .crossfade(true)
            .build()
    }
    DisposableEffect(httpClient) { onDispose { httpClient.close() } }

    // Splash screen state — shown once on first composition
    var showSplash by remember { mutableStateOf(true) }
    // Mode picker — shown once, after splash, on platforms that can present.
    var showModePicker by remember { mutableStateOf(false) }
    // Status screen state — shown once after splash; re-shown when settings are saved
    var showStatusScreen by remember { mutableStateOf(false) }

    // ── "Pages and screens" ───────────────────────────────────────────────
    // One name for whatever is on show, worked out from all of the navigation
    // state at once, so closing an overlay re-reports the screen beneath it.
    // Mirrors the order the gates and overlays are drawn in below.
    val screenLocation = ScreenLocation(
        gate = when {
            showSplash -> StartupGate.SPLASH
            showModePicker -> StartupGate.MODE_PICKER
            showStatusScreen && appMode == AppMode.REMOTE -> StartupGate.STATUS
            showConnectSetup && !appSettings.isConnectSetupDone && appMode == AppMode.REMOTE ->
                StartupGate.CONNECT_SETUP
            else -> null
        },
        overlay = when {
            showContact -> AppOverlay.CONTACT
            biblesPage != null -> AppOverlay.BIBLES
            showSettings -> AppOverlay.SETTINGS
            canvasOpen -> AppOverlay.CANVAS
            drawerState.currentValue == DrawerValue.Open -> AppOverlay.SCHEDULE_DRAWER
            else -> null
        },
        tab = selectedTab,
        moreDestination = moreDestination,
        inSongDetail = inSongDetail,
        bibleHasBook = bibleBook != null,
        bibleHasChapter = bibleChapter != null,
        libraryEditor = when {
            editingSongId != null || creatingSong -> LibraryEditor.SONG
            editingAnnouncementId != null || creatingAnnouncement -> LibraryEditor.ANNOUNCEMENT
            else -> null
        },
    )
    val screenName = currentScreenName(screenLocation)
    LaunchedEffect(screenName) {
        screenName?.let(Analytics::logScreenView)
    }

    val statusViewModel: StatusViewModel =
        viewModel(key = "status_$settingsSaveToken") {
            StatusViewModel(appSettings)
        }

    // Derive per-feature permissions from the last known status response.
    // Defaults to false (deny-by-default) until the server explicitly grants the
    // permission — this prevents upload pickers from opening before/if the status
    // check completes, which was the root cause of the "upload disabled on server
    // but picker still opens" bug.
    val statusUiState by statusViewModel.uiState.collectAsState()
    val canUploadFiles = (statusUiState as? StatusUiState.Success)
        ?.status?.permissions?.canUploadFiles ?: false
    val maxMediaUploadMb = (statusUiState as? StatusUiState.Success)
        ?.status?.permissions?.maxMediaUploadMb ?: 700

    // The Media tab gates its upload UI on the server's live "file uploads allowed" permission —
    // re-fetch on entry so a desktop-side toggle is reflected without restarting the app.
    LaunchedEffect(selectedTab) {
        if (selectedTab == AppTab.MEDIA && appMode == AppMode.REMOTE) statusViewModel.refreshQuietly()
    }

    // Preload the target screen's content when a schedule-drawer tap requests it.
    LaunchedEffect(pendingMediaUrl) {
        pendingMediaUrl?.let {
            mediaViewModel.setSource(MediaSource.URL)
            mediaViewModel.setUrl(it)
            pendingMediaUrl = null
        }
    }
    LaunchedEffect(pendingWebUrl) {
        pendingWebUrl?.let {
            webViewModel.setUrl(it)
            pendingWebUrl = null
        }
    }
    LaunchedEffect(pendingAnnouncement) {
        pendingAnnouncement?.let {
            announcementsViewModel.preload(it)
            pendingAnnouncement = null
        }
    }
    LaunchedEffect(pendingDictionaryQuery) {
        pendingDictionaryQuery?.let {
            if (it.isNotBlank()) dictionaryViewModel.setSearchQuery(it)
            pendingDictionaryQuery = null
        }
    }

    AppTheme(themeMode = themeMode) {
        if (showSplash) {
            SplashScreen(twoPane = twoPane, onComplete = {
                showSplash = false
                when {
                    // First launch on a phone: ask how they want to present before
                    // asking them to find a server they may not need.
                    supportsStandalone && !appSettings.isModeChosen -> showModePicker = true
                    // Standalone has no server to connect to or check; calendar mode
                    // talks to nothing but the relay.
                    appMode != AppMode.REMOTE -> Unit
                    // On first launch skip the status check — show the connect-setup
                    // screen directly so the user configures the server first.
                    // On subsequent launches go straight to the status check as usual.
                    !appSettings.isConnectSetupDone -> showConnectSetup = true
                    else -> showStatusScreen = true
                }
            })
            return@AppTheme
        }
        if (showModePicker) {
            ModePickerScreen(
                initialMode = appMode,
                twoPane = twoPane,
                onModeChosen = { chosen ->
                    AppModeHolder.set(appSettings, chosen)
                    appSettings.isModeChosen = true
                    showModePicker = false
                    Analytics.logEvent(
                        AnalyticsEvent.SETTINGS_SAVED,
                        mapOf(AnalyticsParam.TAB_NAME to chosen.name.lowercase()),
                    )
                    // Standalone needs neither the server setup nor the status check.
                    if (chosen == AppMode.REMOTE) {
                        if (!appSettings.isConnectSetupDone) showConnectSetup = true else showStatusScreen = true
                    }
                },
            )
            return@AppTheme
        }
        // Both gates below talk to a desktop, so neither has anything to say in
        // standalone mode — guard on the mode as well as their own flags, in case
        // the user switched mode after one of them was queued.
        if (showStatusScreen && appMode == AppMode.REMOTE) {
            StatusScreen(
                viewModel = statusViewModel,
                onContinue = { showStatusScreen = false },
                onOpenSettings = {
                    showStatusScreen = false
                    showSettings = true
                },
                twoPane = twoPane,
            )
            return@AppTheme
        }
        // First-launch connect setup — shown full-screen, after splash, before main content.
        // On subsequent launches showConnectSetup is false so this block is skipped entirely.
        if (showConnectSetup && !appSettings.isConnectSetupDone && appMode == AppMode.REMOTE) {
            ConnectSetupScreen(
                appSettings = appSettings,
                onDone = {
                    appSettings.isConnectSetupDone = true
                    appSettings.isSetupComplete = true
                    settingsSaveToken++
                    showConnectSetup = false
                    showStatusScreen = true // now check server status
                },
                onSkip = {
                    appSettings.isConnectSetupDone = true
                    appSettings.isSetupComplete = true
                    showConnectSetup = false
                    showStatusScreen = true // still check status even if skipped
                },
            )
            return@AppTheme
        }
        // Standalone's live controls: the bar above the tab strip, or — folded
        // away — the chip beside every header's gear. Neither exists in the other
        // modes, where the desktop is what projects.
        val showsLiveBar = appMode == AppMode.STANDALONE && !liveBarCollapsed
        val liveBar: @Composable () -> Unit = {
            LiveBar(
                engine = standaloneEngine,
                registry = sinkRegistry,
                settings = appSettings,
                photos = photoLibrary,
                videos = videoLibrary,
                onCollapse = {
                    liveBarCollapsed = true
                    appSettings.liveBarCollapsed = true
                },
                onOpenScreens = {
                    settingsSection = SettingsSection.DISPLAY
                    showSettings = true
                },
            )
        }
        val liveChip: (@Composable () -> Unit)? =
            if (appMode == AppMode.STANDALONE && liveBarCollapsed) {
                (
                    {
                        LiveChip(
                            engine = standaloneEngine,
                            registry = sinkRegistry,
                            settings = appSettings,
                            photos = photoLibrary,
                            videos = videoLibrary,
                            onExpand = {
                                liveBarCollapsed = false
                                appSettings.liveBarCollapsed = false
                            },
                        )
                    }
                    )
            } else {
                null
            }
        // The app, with or without the schedule drawer around it. Calendar mode has no drawer, and an
        // empty one is not harmless: at zero width its open and closed positions coincide, the drawer
        // reads as open, and its invisible scrim swallowed every tap after a switch to that mode.
        val shell: @Composable () -> Unit = {
            // The screen's own header, hoisted out of `topBar` because the two
            // layouts hang it in different places: across the top of the window on a
            // phone, and inside the content column on a tablet, where the rail owns
            // the left edge and a full-width bar would run over it.
            val appHeader: @Composable () -> Unit = {
                val chapterLabel = stringResource(Res.string.bible_chapter_label)
                val appTitle = stringResource(Res.string.app_title)
                val bibleTitle = stringResource(Res.string.tab_bible)
                when {
                    inSongDetail -> ScreenHeader(
                        title = songDetailTitle!!,
                        subtitle = songDetailBookName?.takeIf { it.isNotBlank() },
                        onBack = { songNavigateBack?.invoke() },
                        // Null on the rail layout, whose one gear sits in the window's corner.
                        onSettings = paneSettings,
                    )
                    inBibleDetail -> ScreenHeader(
                        title = if (bibleChapter != null) {
                            "${bibleBook!!.displayName} · $chapterLabel $bibleChapter"
                        } else {
                            bibleBook!!.displayName
                        },
                        subtitle = if (bibleChapter == null) "Select a chapter" else null,
                        onBack = { bibleNavigateBack?.invoke() },
                        // Null on the rail layout, whose one gear sits in the window's corner.
                        onSettings = paneSettings,
                    )
                    // The calendar draws its own header: the month view carries Today,
                    // and the run of show inside it carries the service's name and its
                    // Armed switch, neither of which the shell's bar has room for.
                    inMoreDetail && moreDestination == MoreDestination.CALENDAR -> Unit
                    // A Library editor draws its own header, with the back arrow that closes it.
                    selectedTab == AppTab.LIBRARY &&
                        (
                            editingSongId != null || creatingSong ||
                                editingAnnouncementId != null || creatingAnnouncement
                            ) -> Unit
                    selectedTab == AppTab.CALENDAR -> Unit
                    inMoreDetail -> ScreenHeader(
                        title = moreDestinationTitle(moreDestination),
                        onBack = { moreDestination = null },
                        // Q&A keeps the settings gear; the dictionary header (screen 11) has none.
                        onSettings = if (moreDestination == MoreDestination.QA) paneSettings else null,
                    )
                    else -> when (selectedTab) {
                        AppTab.LIBRARY -> ScreenHeader(
                            title = stringResource(Res.string.tab_library),
                            onMenu = paneMenu,
                            onSettings = paneSettings,
                        )
                        AppTab.ANNOUNCEMENTS -> ScreenHeader(
                            title = stringResource(Res.string.announcements_title),
                            onMenu = paneMenu,
                            onSettings = paneSettings,
                        )
                        AppTab.SONGS -> ScreenHeader(
                            title = stringResource(Res.string.tab_songs),
                            onMenu = paneMenu,
                            onSettings = paneSettings,
                        )
                        AppTab.BIBLE -> ScreenHeader(
                            title = bibleTitle,
                            onMenu = paneMenu,
                            onSettings = paneSettings,
                        )
                        AppTab.MEDIA -> ScreenHeader(
                            title = stringResource(Res.string.media_title),
                            onMenu = paneMenu,
                            onSettings = paneSettings,
                        )
                        AppTab.PRESENTATION -> ScreenHeader(
                            title = stringResource(Res.string.tab_presentation),
                            onMenu = paneMenu,
                            onSettings = paneSettings,
                        )
                        AppTab.MORE -> ScreenHeader(
                            title = stringResource(Res.string.tab_more),
                            onMenu = paneMenu,
                            onSettings = paneSettings,
                        )
                        else -> ScreenHeader(
                            title = appTitle,
                            onMenu = paneMenu,
                            onSettings = paneSettings,
                        )
                    }
                }
            }

            Scaffold(
                containerColor = AppTheme.colors.background,
                snackbarHost = { ToastHost(toastState) },
                topBar = { if (!useRail) appHeader() },
                bottomBar = {
                    Column {
                        if (!useRail && showsLiveBar) liveBar()
                        if (!useRail && showsTabBar(tabs)) {
                            BottomTabBar(
                                selectedTab = selectedTab,
                                tabs = tabs,
                                onTabSelected = selectTab,
                            )
                        }
                    }
                },
            ) { innerPadding ->
                // Consumed as well as applied: the bars stay behind the keyboard, so an
                // editor's imePadding counts only the part of the keyboard above them.
                // One tab's screen. Hoisted so the phone's pager and the tablet's
                // single pane draw it from the same place — two copies of this
                // `when` would drift the first time a screen gained an argument.
                val renderTab: @Composable (AppTab) -> Unit = { tab ->
                    when (tab) {
                        // A notice written in the Library, put on this device's own outputs.
                        AppTab.ANNOUNCEMENTS -> LocalNoticesScreen(
                            repository = libraryRepository,
                            presenter = standaloneEngine,
                            hasOutput = sinkStatuses.any { it.isAttached },
                            modifier = Modifier.fillMaxSize(),
                        )
                        AppTab.SONGS -> SongsTable(
                            providedViewModel = songsViewModel,
                            appSettings = appSettings,
                            isDemoMode = isDemoMode,
                            settingsSaveToken = settingsSaveToken,
                            twoPane = twoPane,
                            onMenu = paneMenu,
                            onSettings = paneSettings,
                            onDetailChanged = { title, bookName ->
                                songDetailTitle = title
                                songDetailBookName = bookName
                            },
                            onRegisterBackAction = { action ->
                                songNavigateBack = action
                            },
                            onScheduleRefresh = { scheduleRefreshToken++ },
                            pendingNavSongTitle = pendingSongTitle,
                            pendingNavSongBook = pendingSongBook,
                            onPendingNavHandled = {
                                pendingSongTitle = null
                                pendingSongBook = null
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                        AppTab.BIBLE -> BibleScreen(
                            providedViewModel = bibleViewModel,
                            appSettings = appSettings,
                            isDemoMode = isDemoMode,
                            settingsSaveToken = settingsSaveToken,
                            twoPane = twoPane,
                            onMenu = paneMenu,
                            onSettings = paneSettings,
                            onNavigationChanged = { book, chapter ->
                                bibleBook = book
                                bibleChapter = chapter
                            },
                            onRegisterBackAction = { action ->
                                bibleNavigateBack = action
                            },
                            pendingNavBookName = pendingBibleBookName,
                            pendingNavChapter = pendingBibleChapter,
                            pendingNavVerses = pendingBibleVerses,
                            onPendingNavHandled = {
                                pendingBibleBookName = null
                                pendingBibleChapter = null
                                pendingBibleVerses = emptySet()
                            },
                            onScheduleRefresh = { scheduleRefreshToken++ },
                            bibles = bibleRepository,
                            onOpenBibles = if (bibleDownloadsSupported) ({ biblesPage = it }) else null,
                            modifier = Modifier.fillMaxSize(),
                        )
                        // Standalone plays videos stored on this phone; remote drives the desktop's player.
                        AppTab.MEDIA if appMode == AppMode.STANDALONE -> LocalMediaScreen(
                            library = videoLibrary,
                            transport = videoTransport,
                            engine = standaloneEngine,
                            phoneSoundAvailable = !(
                                getPlatform().os == "ios" &&
                                    sinkStatuses.any { it.id == EXTERNAL_DISPLAY_SINK_ID && it.isAttached }
                                ),
                            twoPane = twoPane,
                            onMenu = paneMenu,
                            onSettings = paneSettings,
                            modifier = Modifier.fillMaxSize(),
                        )
                        AppTab.MEDIA -> MediaScreen(
                            viewModel = mediaViewModel,
                            canUploadFiles = canUploadFiles,
                            maxUploadMb = maxMediaUploadMb,
                            twoPane = twoPane,
                            onMenu = paneMenu,
                            onSettings = paneSettings,
                            modifier = Modifier.fillMaxSize(),
                        )
                        AppTab.PRESENTATION -> PresentationScreen(
                            appSettings = appSettings,
                            isDemoMode = isDemoMode,
                            settingsSaveToken = settingsSaveToken,
                            imageLoader = imageLoader,
                            pendingNavPresentationId = pendingPresentationId,
                            onPendingNavHandled = { pendingPresentationId = null },
                            canUploadFiles = canUploadFiles,
                            providedViewModel = presentationsViewModel,
                            modifier = Modifier.fillMaxSize(),
                        )
                        // Calendar mode's whole app. The same screen More opens in the
                        // other modes, given the gear instead of a Back arrow because
                        // there is nothing behind it to go back to.
                        AppTab.CALENDAR -> CalendarScreen(
                            repository = calendarRepository,
                            catalogStore = songCatalogStore,
                            songCatalog = songCatalog,
                            bibleCatalog = bibleCatalog,
                            settings = appSettings,
                            twoPane = twoPane,
                            scanButton = { onScanned, modifier -> QrScanButton(onScanned, modifier) },
                            onSettings = { showSettings = true },
                            modifier = Modifier.fillMaxSize(),
                        )
                        AppTab.MORE -> {
                            // The open tool, named once: the phone shows it *instead of*
                            // the launcher and the tablet shows it *beside* one, and these
                            // six screens each take their own collaborators to build.
                            val moreTool: @Composable () -> Unit = {
                                when (moreDestination) {
                                    // Works in both modes: the plan lives on this device, and
                                    // the picker reads songs and verses from wherever the
                                    // catalogs currently do.
                                    MoreDestination.CALENDAR -> CalendarScreen(
                                        repository = calendarRepository,
                                        catalogStore = songCatalogStore,
                                        songCatalog = songCatalog,
                                        bibleCatalog = bibleCatalog,
                                        settings = appSettings,
                                        twoPane = twoPane,
                                        scanButton = { onScanned, modifier -> QrScanButton(onScanned, modifier) },
                                        onBack = { moreDestination = null },
                                        // On a tablet it fills the window as in calendar mode, so
                                        // it carries the gear the launcher's header would have.
                                        onSettings = if (twoPane) ({ showSettings = true }) else null,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    // Standalone has no desktop folders to browse, so
                                    // Photos means this device's own pictures.
                                    MoreDestination.PICTURES if appMode == AppMode.STANDALONE ->
                                        LocalPhotosScreen(
                                            library = photoLibrary,
                                            presenter = standaloneEngine,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    MoreDestination.PICTURES -> PicturesScreen(
                                        appSettings = appSettings,
                                        isDemoMode = isDemoMode,
                                        settingsSaveToken = settingsSaveToken,
                                        imageLoader = imageLoader,
                                        pendingNavFolderId = pendingPictureFolderId,
                                        pendingNavImageIndex = pendingPictureImageIndex,
                                        onPendingNavHandled = {
                                            pendingPictureFolderId = null
                                            pendingPictureImageIndex = null
                                        },
                                        onScheduleRefresh = { scheduleRefreshToken++ },
                                        canUploadFiles = canUploadFiles,
                                        providedViewModel = picturesViewModel,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    MoreDestination.QA -> QAAdminScreen(
                                        viewModel = qaViewModel,
                                        settingsSaveToken = settingsSaveToken,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    MoreDestination.DICTIONARY -> DictionaryScreen(
                                        viewModel = dictionaryViewModel,
                                        settingsSaveToken = settingsSaveToken,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    MoreDestination.ANNOUNCEMENTS -> AnnouncementsScreen(
                                        viewModel = announcementsViewModel,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    // Standalone only: what this device itself has projected.
                                    MoreDestination.REPORT -> CcliReportScreen(
                                        repository = playLogRepository,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    // Drawn over the whole window instead; see canvasOpen.
                                    MoreDestination.CANVAS -> Unit
                                    MoreDestination.CONTACT -> ContactScreen(
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    MoreDestination.WEB -> WebScreen(
                                        viewModel = webViewModel,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    null -> Unit
                                }
                            }

                            // The calendar is two panes of its own; beside the launcher both were
                            // squeezed, so it takes the whole window, as in calendar mode, with a
                            // back arrow to the launcher.
                            if (twoPane && moreDestination == MoreDestination.CALENDAR) {
                                moreTool()
                            } else if (canvasOpen) {
                                // Covered by the canvas, which the shell draws over everything.
                                Unit
                            } else if (twoPane) {
                                MoreTwoPane(
                                    mode = appMode,
                                    selected = moreDestination,
                                    onSelect = { moreDestination = it },
                                    tool = moreTool,
                                    onMenu = paneMenu,
                                    onSettings = paneSettings,
                                    modifier = Modifier.fillMaxSize(),
                                    newBadges = newBadges.showing,
                                    onBadgesShown = newBadges::shown,
                                )
                            } else if (moreDestination == null) {
                                MoreScreen(
                                    mode = appMode,
                                    onSelect = { moreDestination = it },
                                    modifier = Modifier.fillMaxSize(),
                                    tablet = tablet,
                                    newBadges = newBadges.showing,
                                    onBadgesShown = newBadges::shown,
                                )
                            } else {
                                moreTool()
                            }
                        }
                        AppTab.LIBRARY -> {
                            // Whichever editor is open, or null for none. Null is
                            // what the tablet's right-hand pane shows as "nothing
                            // being edited" and what the phone shows as the list.
                            val libraryEditor: (@Composable () -> Unit)? = when {
                                editingSongId != null || creatingSong -> (
                                    {
                                        SongEditorScreen(
                                            repository = libraryRepository,
                                            songId = editingSongId,
                                            onClose = {
                                                editingSongId = null
                                                creatingSong = false
                                            },
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                    )
                                editingAnnouncementId != null || creatingAnnouncement -> (
                                    {
                                        AnnouncementEditorScreen(
                                            repository = libraryRepository,
                                            announcementId = editingAnnouncementId,
                                            onClose = {
                                                editingAnnouncementId = null
                                                creatingAnnouncement = false
                                            },
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                    )
                                else -> null
                            }
                            val libraryList: @Composable () -> Unit = {
                                LibraryScreen(
                                    repository = libraryRepository,
                                    bibles = bibleRepository,
                                    settings = appSettings,
                                    sender = projectionRouter,
                                    onEditSong = { id ->
                                        editingSongId = id
                                        creatingSong = id == null
                                    },
                                    onEditAnnouncement = { id ->
                                        editingAnnouncementId = id
                                        creatingAnnouncement = id == null
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            if (twoPane) {
                                LibraryTwoPane(
                                    list = libraryList,
                                    editor = libraryEditor,
                                    onMenu = paneMenu,
                                    onSettings = paneSettings,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                (libraryEditor ?: libraryList)()
                            }
                        }
                    }
                }

                if (useRail) {
                    Row(modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding)) {
                        if (showsTabBar(tabs) || hasDrawer) {
                            NavRail(
                                selectedTab = selectedTab,
                                tabs = if (showsTabBar(tabs)) tabs else emptyList(),
                                onTabSelected = selectTab,
                                onMenu = if (hasDrawer) ({ coroutineScope.launch { drawerState.open() } }) else null,
                            )
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            // The one gear for the whole window, in its top-right
                            // corner, over whichever header happens to be there. The
                            // calendar's right pane keeps Add service there, so that
                            // tab draws the gear in its own header instead.
                            val calendarOpen = selectedTab == AppTab.CALENDAR ||
                                (selectedTab == AppTab.MORE && moreDestination == MoreDestination.CALENDAR)
                            // The corner carries the live chip too, so the headers beneath
                            // it must not draw a second one — except the calendar's, which
                            // is where the chip goes while the corner stands down.
                            val paneAccessory = if (calendarOpen) LocalHeaderAccessory.current else null
                            CompositionLocalProvider(LocalHeaderAccessory provides paneAccessory) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    // A split tab hangs a header over each of its panes,
                                    // so the shell stands back. Tabs that have not been
                                    // split yet still get the one bar across the top.
                                    if (!tabDrawsOwnHeader(selectedTab, twoPane)) appHeader()
                                    Box(modifier = Modifier.weight(1f)) { renderTab(selectedTab) }
                                    if (showsLiveBar) liveBar()
                                }
                            }
                            if (!calendarOpen) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .statusBarsPadding()
                                        .padding(top = AppTheme.spacing.spacing16, end = AppTheme.spacing.spacing20),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
                                ) {
                                    LocalHeaderAccessory.current?.invoke()
                                    GearButton(
                                        onClick = { showSettings = true },
                                        modifier = Modifier.testTag(UiTags.HEADER_SETTINGS),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // Swipe-between-tabs — swiping is locked while inside a detail
                    // screen. There is no pager beside a rail: with the tabs off the
                    // bottom edge a horizontal swipe belongs to the content.
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = !inSongDetail && !inBibleDetail && !inMoreDetail,
                        modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding),
                        beyondViewportPageCount = 0, // only compose the visible page
                    ) { page ->
                        renderTab(tabs.getOrNull(page) ?: tabs.first())
                    }
                }
            }

            if (canvasOpen) {
                CanvasScreen(
                    onBack = { moreDestination = null },
                    // Go Live needs somewhere to go: the presentation server in standalone,
                    // a connected desktop in remote.
                    projector = canvasProjection,
                    canProject = when (appMode) {
                        AppMode.STANDALONE -> photoBaseUrl != null
                        AppMode.REMOTE -> desktopConnected
                        AppMode.CALENDAR -> false
                    },
                    store = canvasRepository,
                    pictures = canvasPictures,
                )
            }
            if (showSettings) {
                SettingsScreen(
                    appSettings = appSettings,
                    initialSection = settingsSection,
                    displayPage = {
                        DisplaySettingsPage(
                            engine = standaloneEngine,
                            registry = sinkRegistry,
                            settings = appSettings,
                            // The same library the Photos screen fills, so a photo
                            // added there can be chosen as the backdrop here.
                            photos = photoLibrary,
                            videos = videoLibrary,
                        )
                    },
                    onContact = {
                        showSettings = false
                        if (contactOpensOverlay(tabs)) {
                            showContact = true
                        } else {
                            selectedTab = AppTab.MORE
                            moreDestination = MoreDestination.CONTACT
                        }
                    },
                    onThemeChange = { themeMode = it },
                    onDismiss = {
                        appSettings.isSetupComplete = true
                        showSettings = false
                    },
                    onSaved = {
                        themeMode = appSettings.themeMode
                        settingsSaveToken++
                        // After the first-ever settings save, guide the user through
                        // QR-scan connect setup if they haven't done it yet.
                        if (!appSettings.isConnectSetupDone) {
                            showSettings = false
                            showConnectSetup = true
                        }
                    },
                    twoPane = twoPane,
                )
            }
            biblesPage?.let { page ->
                BiblesScreen(
                    page = page,
                    twoPane = twoPane,
                    repository = bibleRepository,
                    downloads = bibleDownloads,
                    catalog = bibleWebCatalog,
                    onClose = { biblesPage = null },
                    onOpenedBible = {
                        biblesPage = null
                        selectedTab = AppTab.BIBLE
                    },
                )
            }
            if (showContact) ContactOverlay(onClose = { showContact = false })
        }
        val headerAccessory: @Composable () -> Unit = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
            ) {
                liveChip?.invoke()
                ModeBadge(appMode)
            }
        }
        val chippedShell: @Composable () -> Unit = {
            CompositionLocalProvider(LocalHeaderAccessory provides headerAccessory, content = shell)
        }
        if (!hasDrawer) {
            chippedShell()
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                // Not over the canvas: a stroke started at the left edge would open the drawer.
                gesturesEnabled = !canvasOpen,
                scrimColor = LocalAppColors.current.scrim,
                drawerContent = {
                    // Standalone's running order is this device's own list, so it gets
                    // the same drawer rather than a second idea of "today" somewhere
                    // else — and, being local, it is editable in place.
                    if (appMode == AppMode.STANDALONE) {
                        val serviceEntries by serviceOrder.entries.collectAsState(initial = serviceOrder.current)
                        val liveDeck by standaloneEngine.deck.collectAsState()
                        ServiceOrderDrawerContent(
                            entries = serviceEntries,
                            liveTitle = liveDeck.title.takeUnless { liveDeck.isEmpty },
                            onMove = { from, to -> serviceOrder.move(from, to) },
                            onRemove = { index -> serviceOrder.removeAt(index) },
                            onClear = { serviceOrder.clear() },
                            onClose = { coroutineScope.launch { drawerState.close() } },
                            onItemClick = { entry ->
                                coroutineScope.launch {
                                    drawerState.close()
                                    openScheduleItem(destinationFor(entry))
                                }
                            },
                        )
                        return@ModalNavigationDrawer
                    }
                    ScheduleDrawerContent(
                        appSettings = appSettings,
                        isDemoMode = isDemoMode,
                        settingsSaveToken = settingsSaveToken,
                        scheduleRefreshToken = scheduleRefreshToken,
                        providedViewModel = scheduleViewModel,
                        onClose = { coroutineScope.launch { drawerState.close() } },
                        onItemClick = { item ->
                            coroutineScope.launch {
                                drawerState.close()
                                openScheduleItem(destinationFor(item))
                            }
                        },
                    )
                },
            ) { chippedShell() }
        }
    }
}
