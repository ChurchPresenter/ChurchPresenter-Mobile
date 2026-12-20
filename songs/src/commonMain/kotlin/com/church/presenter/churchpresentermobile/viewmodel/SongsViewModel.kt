package com.church.presenter.churchpresentermobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.church.presenter.churchpresentermobile.library.ServiceOrder
import com.church.presenter.churchpresentermobile.model.ApiException
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.DemoData
import com.church.presenter.churchpresentermobile.model.SlideDeck
import com.church.presenter.churchpresentermobile.model.SlideDeckBuilder
import com.church.presenter.churchpresentermobile.model.Song
import com.church.presenter.churchpresentermobile.model.SongDetail
import com.church.presenter.churchpresentermobile.model.ToastEvent
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.network.SongCatalog
import com.church.presenter.churchpresentermobile.network.SongService
import com.church.presenter.churchpresentermobile.network.WsSender
import com.church.presenter.churchpresentermobile.network.recordNetworkError
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.util.Analytics
import com.church.presenter.churchpresentermobile.util.AnalyticsEvent
import com.church.presenter.churchpresentermobile.util.AnalyticsParam
import com.church.presenter.churchpresentermobile.util.Logger
import com.church.presenter.churchpresentermobile.util.ReviewPrompt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "SongsViewModel"

/**
 * @param eventService The persistent WebSocket, used here for the inbound
 *   `song_section_selected` push event.
 * @param sender Where outbound projection actions go. Defaults to [eventService]
 *   so existing callers and tests are unaffected; [com.church.presenter.churchpresentermobile.App]
 *   passes a [com.church.presenter.churchpresentermobile.present.ProjectionRouter]
 *   so the same actions can be served locally in standalone mode.
 * @param service The on-device running order. Present in standalone, where
 *   "add to schedule" means this list rather than a desktop's; null in remote,
 *   where the desktop owns the schedule.
 * @param presenter The local presenter, when the app can present standalone.
 *   The desktop protocol only carries indices, so the materialised lyrics have
 *   to be handed over separately — this is that handoff. Every call on it is a
 *   no-op in remote mode, so there is no mode branching here.
 */
class SongsViewModel(
    private val appSettings: AppSettings,
    private val eventService: ServerEventService,
    private val isDemoMode: Boolean = false,
    private val sender: WsSender = eventService,
    private val presenter: StandaloneEngine? = null,
    private val service: ServiceOrder? = null,
    private val catalog: SongCatalog = SongCatalog(
        mode = MutableStateFlow(AppMode.REMOTE),
        remote = SongService(appSettings, sender),
    ),
    /**
     * Builds the REST service used for the projection actions. Injectable so
     * tests can drive them without a desktop; [catalog] already covers reading.
     */
    private val serviceFactory: (AppSettings) -> SongService = { SongService(it, sender) },
) : ViewModel() {
    private var songService = serviceFactory(appSettings)

    /**
     * True when the list is coming from this device's library rather than a
     * desktop, so the UI can offer the right empty state instead of an error.
     */
    val showsLocalLibrary = catalog.isLocalSource
        .stateIn(viewModelScope, SharingStarted.Eagerly, catalog.isLocal)

    /**
     * Whether the song can be added to a running order at all.
     *
     * Remote adds to the desktop's schedule. Standalone adds to [service], the
     * on-device order — offered only when there is one, because without it the
     * action would be swallowed by the router, which returns success, and the
     * operator would get a cheerful "Added to schedule" for something that never
     * happened.
     */
    val canAddToSchedule = catalog.isLocalSource
        .map { local -> if (local) service != null else true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, if (catalog.isLocal) service != null else true)

    private val _allSongs = MutableStateFlow<List<Song>>(emptyList())

    private val _selectedSong = MutableStateFlow<Song?>(null)
    val selectedSong = _selectedSong.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _selectedBook = MutableStateFlow<String?>(null)
    val selectedBook = _selectedBook.asStateFlow()

    // ── Song detail (bottom sheet) ────────────────────────────────────────
    private val _songDetail = MutableStateFlow<SongDetail?>(null)
    val songDetail = _songDetail.asStateFlow()

    private val _isLoadingDetail = MutableStateFlow(false)
    val isLoadingDetail = _isLoadingDetail.asStateFlow()

    private val _detailError = MutableStateFlow<String?>(null)
    val detailError = _detailError.asStateFlow()

    private val _selectedVerseIndex = MutableStateFlow<Int?>(null)
    val selectedVerseIndex = _selectedVerseIndex.asStateFlow()

    /**
     * The deck built for the open song, kept so projecting can re-supply it.
     *
     * Clearing the display unloads the engine's deck ([StandaloneEngine.clear]
     * resets it to EMPTY), so a later `goLive()` had nothing to show and the
     * song could only be recovered by closing and reopening it. Holding the deck
     * here makes projecting self-sufficient, the way the Library tab's
     * `setDeck` already is.
     */
    private var loadedDeck: SlideDeck? = null

    /**
     * Whether the lyric sheet draws chords with the words.
     *
     * Read from the presenter's theme, which is the same switch the outputs
     * follow — one setting, not a phone copy that can disagree with the screen.
     * False with no presenter: that is remote mode, where the desktop owns the
     * look and its own stage monitor shows the chords.
     */
    val showChords: StateFlow<Boolean> = presenter?.theme
        ?.map { it.showChords }
        ?.stateIn(viewModelScope, SharingStarted.Eagerly, presenter.theme.value.showChords)
        ?: MutableStateFlow(false)

    private val _isProjecting = MutableStateFlow(false)
    val isProjecting = _isProjecting.asStateFlow()

    private val _toastEvent = MutableStateFlow<ToastEvent?>(null)
    val toastEvent = _toastEvent.asStateFlow()

    // Requests on their way to the desktop, which may be waiting on its
    // operator's approval for up to two minutes. See [DesktopRequests].
    private val requests = DesktopRequests()

    /** Which buttons have a request out — each shows a spinner and ignores taps. */
    val pendingRequests: StateFlow<Set<DesktopRequest>> = requests.pending

    /** Said when a request has not been answered at once — likely an approval prompt. */
    private val waitingForDesktop: () -> Unit = { _toastEvent.value = ToastEvent.WaitingForDesktop }

    private val _scheduleRefreshTrigger = MutableStateFlow(0)
    val scheduleRefreshTrigger = _scheduleRefreshTrigger.asStateFlow()

    private val _scheduleAdded = MutableStateFlow(false)
    val scheduleAdded = _scheduleAdded.asStateFlow()
    // ─────────────────────────────────────────────────────────────────────

    val availableBooks = _allSongs
        .combine(MutableStateFlow(Unit)) { songs, _ ->
            songs.mapNotNull { it.bookName }.distinct().sorted()
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val songs = combine(
        _allSongs,
        _searchQuery,
        _selectedBook,
    ) { songs, query, book ->
        songs
            .filter { song -> book == null || song.bookName == book }
            .filter { song ->
                val trimmedQuery = query.trim()
                if (query.isBlank()) {
                    true
                } else {
                    val numericMatch = trimmedQuery.toIntOrNull()?.let { queryNum ->
                        song.number.toIntOrNull()?.toString()?.startsWith(queryNum.toString()) == true
                    } == true
                    numericMatch ||
                        song.number.startsWith(trimmedQuery, ignoreCase = true) ||
                        song.title.contains(trimmedQuery, ignoreCase = true)
                }
            }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val hasActiveFilter = combine(_searchQuery, _selectedBook) { query, book ->
        query.isNotBlank() || book != null
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    // ── Schedule-driven pending navigation ───────────────────────────────────

    private var pendingOpenTitle: String? = null
    private var pendingOpenBook: String? = null

    /**
     * Which load is the current one. Anything an older load says is discarded.
     *
     * The app starts in remote — that is the holder's default until settings are
     * read — so a first launch fires a request at the default desktop address
     * before the operator has picked standalone at the mode picker. That request
     * sits on a ten-second connect timeout. Choosing standalone reloads from the
     * on-device library, which succeeds at once; then the abandoned request times
     * out and writes "make sure the server is running" over the top of it. The
     * result was a tab showing the standalone empty state and a server error
     * together, on a phone that has no server to reach.
     */
    private var loadGeneration = 0

    init {
        loadSongs()
        // A mode switch moves the songs to a different source, so the list has to
        // be rebuilt — and, just as importantly, any error the previous source
        // left behind has to go with it. A first launch that starts in remote and
        // is switched to standalone at the mode picker would otherwise keep
        // showing "make sure the server is running" on a tab that no longer talks
        // to one. drop(1) skips the current value, which loadSongs() above covers.
        viewModelScope.launch {
            catalog.isLocalSource
                .distinctUntilChanged()
                .drop(1)
                .collect { loadSongs(forceReload = true) }
        }
        // In standalone the Songs tab is a view of the library, so a song added
        // or edited in the Library tab has to appear here without a reload —
        // loadSongs() caches, and nothing else re-ran it short of a restart.
        // Demo mode serves a fixed catalogue and must not be overwritten.
        if (!isDemoMode) {
            viewModelScope.launch {
                catalog.localSongs.collect { songs ->
                    _allSongs.value = songs
                    // A local read cannot fail the way a desktop can; if an error
                    // from an earlier remote load is still on screen, it is stale.
                    _error.value = null
                    tryOpenPendingSong()
                }
            }
        }
        viewModelScope.launch {
            eventService.songSectionSelected.collect { index ->
                if (_isProjecting.value) {
                    _selectedVerseIndex.value = index
                }
            }
        }
    }

    /**
     * Token of the last [onSettingsSaved] call that was fully processed.
     * Guards against `LaunchedEffect(settingsSaveToken)` re-firing when the Songs tab
     * re-enters composition after being removed by `beyondViewportPageCount = 0`.
     */
    private var lastSettingsSaveToken = 0

    fun loadSongs(forceReload: Boolean = false) {
        if (isDemoMode) {
            Logger.d(TAG, "loadSongs — DEMO MODE")
            _allSongs.value = DemoData.songs
            _error.value = null
            tryOpenPendingSong()
            return
        }
        // If we already have a successful result, don't throw it away on a tab switch.
        // forceReload bypasses this guard for explicit refreshes and settings-change reloads.
        if (!forceReload && _allSongs.value.isNotEmpty() && !_isLoading.value) {
            Logger.d(TAG, "loadSongs — already loaded (${_allSongs.value.size} songs), skipping")
            tryOpenPendingSong()
            return
        }
        Logger.d(TAG, "loadSongs — url=${appSettings.apiBaseUrl}")
        // Set loading state synchronously so no frame can see empty data + isLoading=false
        val generation = ++loadGeneration
        _isLoading.value = true
        _error.value = null
        viewModelScope.launch {
            try {
                catalog.list()
                    .onSuccess {
                        if (generation != loadGeneration) return@onSuccess
                        _allSongs.value = it
                        tryOpenPendingSong()
                    }
                    .onFailure { e ->
                        Logger.e(TAG, "loadSongs — FAILED: ${e.message}", e)
                        if (generation != loadGeneration) {
                            Logger.d(TAG, "loadSongs — ignoring a superseded load's failure")
                            return@onFailure
                        }
                        _error.value = "Failed to load songs: ${e.recordNetworkError(TAG, "loadSongs")}"
                    }
            } finally {
                if (generation == loadGeneration) _isLoading.value = false
            }
        }
    }

    /** Explicit pull-to-refresh: always reloads even if songs are cached. */
    fun refresh() {
        loadSongs(forceReload = true)
    }

    /**
     * Opens the detail screen for the song whose title matches [title].
     * If songs haven't loaded yet the request is queued and processed once they do.
     *
     * @param title    Song title to match (case-insensitive).
     * @param bookName Optional songbook name to narrow the match.
     */
    fun openSongByTitle(title: String, bookName: String?) {
        Logger.d(TAG, "openSongByTitle — title='$title' book='$bookName'")
        pendingOpenTitle = title
        pendingOpenBook = bookName
        tryOpenPendingSong()
    }

    /** Processes [pendingOpenTitle] if songs are already loaded. */
    private fun tryOpenPendingSong() {
        val title = pendingOpenTitle ?: return
        val book = pendingOpenBook
        val songs = _allSongs.value
        if (songs.isEmpty()) return // Will be retried after loadSongs() succeeds

        val song = songs.firstOrNull { s ->
            s.title.equals(title, ignoreCase = true) &&
                (book == null || s.bookName?.equals(book, ignoreCase = true) == true)
        } ?: songs.firstOrNull { s ->
            s.title.equals(title, ignoreCase = true)
        }

        if (song != null) {
            pendingOpenTitle = null
            pendingOpenBook = null
            openSongDetail(song)
        } else {
            Logger.d(TAG, "tryOpenPendingSong — '$title' not found in ${songs.size} songs")
        }
    }

    /**
     * Fetches full details (lyrics) for [song] and sends the select request to the server.
     * In demo mode, serves [DemoData] lyrics without any API call.
     * Opens the detail bottom sheet.
     */
    fun openSongDetail(song: Song) {
        _selectedSong.value = song
        _songDetail.value = null
        _detailError.value = null
        Analytics.logEvent(AnalyticsEvent.SONG_OPENED)
        if (isDemoMode) {
            Logger.d(TAG, "openSongDetail — DEMO MODE for ${song.number}")
            val demoDetail = DemoData.getSongDetail(song.number)
            _songDetail.value = demoDetail
            val deck = SlideDeckBuilder.fromSong(song, demoDetail)
            loadedDeck = deck
            presenter?.loadDeck(deck)
            return
        }
        viewModelScope.launch {
            _isLoadingDetail.value = true
            catalog.detail(song)
                .onSuccess { loaded ->
                    _songDetail.value = loaded.detail
                    loadedDeck = loaded.deck
                    presenter?.loadDeck(loaded.deck)
                    Logger.d(
                        TAG,
                        "openSongDetail — loaded detail for ${song.number}, verses=${loaded.detail.allVerses.size}",
                    )
                }
                .onFailure { e ->
                    _detailError.value = "Failed to load song details: ${e.recordNetworkError(TAG, "openSongDetail")}"
                    Logger.e(TAG, "openSongDetail — FAILED: ${e.message}", e)
                }
            _isLoadingDetail.value = false

            // Also send the select notification
            Logger.d(TAG, "openSongDetail — firing selectSong for ${song.number}")
            songService.selectSong(song)
                .onSuccess { Logger.d(TAG, "selectSong — success") }
                .onFailure { e ->
                    Logger.e(TAG, "selectSong — FAILED: ${e.message}", e)
                    _error.value = "Failed to select song: ${e.recordNetworkError(TAG, "selectSong")}"
                }
        }
    }

    /** Closes the detail bottom sheet and clears the row highlight. */
    fun dismissSongDetail() {
        _songDetail.value = null
        _detailError.value = null
        _isLoadingDetail.value = false
        _selectedVerseIndex.value = null
        _selectedSong.value = null
        loadedDeck = null
        _isProjecting.value = false
        _toastEvent.value = null
        _scheduleAdded.value = false
    }

    /** Resets projection state when the desktop clears its display. */
    fun onDisplayCleared() {
        _isProjecting.value = false
        _selectedVerseIndex.value = null
    }

    /** Called after the UI has consumed a toast event. */
    fun toastShown() { _toastEvent.value = null }

    /** Toggles projection mode.
     *  In demo mode, simulates success without any API call.
     *  Turning ON fires POST /api/project to push the song live immediately.
     *  Turning OFF fires POST /api/clear to blank the display. */
    fun toggleProjecting() {
        // Standalone: this device is the screen, and the cast button always means
        // "show this song" — stopping is the red Clear Display button beside it.
        // It used to toggle a ViewModel-local flag that the engine knew nothing
        // about. _isProjecting survives a tab switch (only dismissSongDetail
        // resets it), so coming back to an open song and pressing cast *cleared*
        // the screen instead of projecting — and because clearing unloads the
        // engine's deck, every press after that showed nothing at all.
        val presenter = presenter
        if (catalog.isLocal && presenter != null) {
            projectLocally(presenter)
            return
        }
        // Pressed again while the last press is still waiting on the desktop: a
        // second toggle here would send a clear behind the go-live.
        if (requests.isPending(DesktopRequest.PROJECT)) return
        val nowProjecting = !_isProjecting.value
        _isProjecting.value = nowProjecting
        if (!nowProjecting) {
            _selectedVerseIndex.value = null
            Analytics.logEvent(AnalyticsEvent.SONG_DISPLAY_CLEARED)
            if (isDemoMode) {
                Logger.d(TAG, "toggleProjecting OFF — DEMO MODE, skipping clear API call")
                return
            }
            Logger.d(TAG, "toggleProjecting OFF — firing clearDisplay")
            requests.launch(viewModelScope, DesktopRequest.PROJECT) {
                songService.clearDisplay()
                    .onSuccess { Logger.d(TAG, "clearDisplay — success") }
                    .onFailure { e ->
                        Logger.e(TAG, "clearDisplay — FAILED: ${e.message}", e)
                        e.recordNetworkError(TAG, "toggleProjecting/clearDisplay")
                    }
            }
            return
        }
        val song = _selectedSong.value
        if (song == null) {
            Logger.e(TAG, "toggleProjecting — _selectedSong is null, aborting")
            _isProjecting.value = false
            return
        }
        if (isDemoMode) {
            Logger.d(TAG, "toggleProjecting — DEMO MODE, simulating success for ${song.number}")
            _toastEvent.value = ToastEvent.SongLive
            return
        }
        Logger.d(TAG, "toggleProjecting — firing projectSong for ${song.number}")
        requests.launch(viewModelScope, DesktopRequest.PROJECT, onSlow = waitingForDesktop) {
            songService.projectSong(song)
                .onSuccess {
                    Logger.d(TAG, "projectSong — success")
                    Analytics.logEvent(AnalyticsEvent.SONG_PROJECTED)
                    ReviewPrompt.recordProjection(appSettings)
                    _toastEvent.value = ToastEvent.SongLive
                }
                .onFailure { e ->
                    Logger.e(TAG, "projectSong — FAILED: ${e.message}", e)
                    _isProjecting.value = false
                    _toastEvent.value = e.toToastEvent {
                        ToastEvent.FailedToProject(e.recordNetworkError(TAG, "toggleProjecting/projectSong"))
                    }
                }
        }
    }

    /**
     * Puts the open song on this device's audience screen.
     *
     * Supplies the deck rather than assuming the engine still holds one, and
     * restores the operator's place in it, so projecting works from any prior
     * state — including after a clear, which unloads the engine's deck.
     */
    private fun projectLocally(presenter: StandaloneEngine) {
        val deck = loadedDeck
        if (deck == null) {
            Logger.d(TAG, "projectLocally — nothing loaded yet, ignoring")
            return
        }
        presenter.setDeck(deck)
        _selectedVerseIndex.value?.let(presenter::showSlide)
        _isProjecting.value = true
        Analytics.logEvent(AnalyticsEvent.SONG_PROJECTED)
        ReviewPrompt.recordProjection(appSettings)
        _toastEvent.value = ToastEvent.SongLive
        Logger.d(TAG, "projectLocally — projected ${deck.slides.size} slides")
    }

    /** Clears the desktop display without toggling projection mode off. */
    fun clearDisplay() {
        _isProjecting.value = false
        _selectedVerseIndex.value = null
        Analytics.logEvent(AnalyticsEvent.SONG_DISPLAY_CLEARED)
        if (isDemoMode) {
            Logger.d(TAG, "clearDisplay — DEMO MODE")
            return
        }
        Logger.d(TAG, "clearDisplay — firing clear")
        viewModelScope.launch {
            songService.clearDisplay()
                .onSuccess { Logger.d(TAG, "clearDisplay — success") }
                .onFailure { e ->
                    Logger.e(TAG, "clearDisplay — FAILED: ${e.message}", e)
                    e.recordNetworkError(TAG, "clearDisplay")
                }
        }
    }

    /** Adds the current song to the schedule via POST /api/schedule/add.
     *  In demo mode, simulates success without any API call. */
    fun addSongToSchedule() {
        val song = _selectedSong.value
        if (song == null) {
            Logger.e(TAG, "addSongToSchedule — _selectedSong is null, aborting")
            _toastEvent.value = ToastEvent.NoSongSelected
            return
        }
        if (isDemoMode) {
            Logger.d(TAG, "addSongToSchedule — DEMO MODE, simulating success for ${song.number} / ${song.title}")
            _toastEvent.value = ToastEvent.SongAddedToSchedule(song.title)
            _scheduleAdded.value = true
            _scheduleRefreshTrigger.value++
            return
        }
        // Standalone: the running order is on this device, so the add is a local
        // write with nothing to fail and nothing to wait for.
        val service = service
        if (catalog.isLocal && service != null) {
            service.add(song)
            Logger.d(TAG, "addSongToSchedule — added to the on-device running order")
            Analytics.logEvent(AnalyticsEvent.SONG_ADDED_TO_SCHEDULE)
            _toastEvent.value = ToastEvent.SongAddedToSchedule(song.title)
            _scheduleAdded.value = true
            _scheduleRefreshTrigger.value++
            return
        }
        Logger.d(TAG, "addSongToSchedule — firing for ${song.number} / ${song.title}")
        requests.launch(viewModelScope, DesktopRequest.SCHEDULE, onSlow = waitingForDesktop) {
            songService.addSongToSchedule(song)
                .onSuccess {
                    Logger.d(TAG, "addSongToSchedule — success")
                    Analytics.logEvent(AnalyticsEvent.SONG_ADDED_TO_SCHEDULE)
                    _toastEvent.value = ToastEvent.SongAddedToSchedule(song.title)
                    _scheduleAdded.value = true
                    _scheduleRefreshTrigger.value++
                }
                .onFailure { e ->
                    Logger.e(TAG, "addSongToSchedule — FAILED: ${e.message}", e)
                    _toastEvent.value = e.toToastEvent {
                        ToastEvent.FailedToAddSchedule(e.recordNetworkError(TAG, "addSongToSchedule"))
                    }
                }
        }
    }

    fun onSettingsSaved(settingsSaveToken: Int = 0) {
        if (settingsSaveToken > 0 && settingsSaveToken == lastSettingsSaveToken) {
            Logger.d(TAG, "onSettingsSaved — token $settingsSaveToken already processed, skipping")
            return
        }
        lastSettingsSaveToken = settingsSaveToken
        Logger.d(TAG, "onSettingsSaved — new url=${appSettings.apiBaseUrl}")
        // Mark as loading immediately so the UI never sees empty-data + isLoading=false.
        // _allSongs is intentionally NOT cleared here — old songs remain visible while
        // the new server's songs load, preventing a "no songs" flash.
        _isLoading.value = true
        songService.closeClient()
        // `sender`, not `eventService`: in standalone the sender is the
        // ProjectionRouter that serves actions locally. Rebuilding with the raw
        // WebSocket here meant every song action after a settings save went back
        // to dialling a desktop that isn't there.
        songService = serviceFactory(appSettings)
        _selectedSong.value = null
        _selectedBook.value = null
        _searchQuery.value = ""
        _songDetail.value = null
        pendingOpenTitle = null
        pendingOpenBook = null
        loadSongs(forceReload = true)
    }

    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun setSelectedBook(bookName: String?) { _selectedBook.value = bookName }

    /** Highlights [index] locally and notifies the server to project that verse.
     *  No-op when projection mode is off.
     *  In demo mode, skips the server notification. */
    fun selectVerse(index: Int) {
        if (!_isProjecting.value) return
        _selectedVerseIndex.value = index
        presenter?.showSlide(index)
        Analytics.logEvent(
            AnalyticsEvent.SONG_VERSE_SELECTED,
            mapOf(AnalyticsParam.VERSE_INDEX to index.toString()),
        )
        if (isDemoMode) {
            Logger.d(TAG, "selectVerse — DEMO MODE, skipping API call")
            return
        }
        val song = _selectedSong.value ?: return
        Logger.d(TAG, "selectVerse — firing for ${song.number} section=$index bookName=${song.bookName}")
        viewModelScope.launch {
            songService.selectVerse(song.number, index)
                .onSuccess { Logger.d(TAG, "selectVerse — success") }
                .onFailure { e ->
                    Logger.e(TAG, "selectVerse — FAILED: ${e.message}", e)
                    _error.value = "Failed to select verse: ${e.recordNetworkError(TAG, "selectVerse")}"
                }
        }
    }

    override fun onCleared() {
        super.onCleared()
        songService.closeClient()
    }
}

/** Maps a network [Throwable] to a [ToastEvent], routing [ApiException]s to typed denial events. */
private fun Throwable.toToastEvent(fallback: () -> ToastEvent): ToastEvent =
    when (this) {
        is ApiException -> reason.let { why ->
            when (why?.lowercase()) {
                "denied" -> ToastEvent.RequestDenied
                "blocked" -> ToastEvent.SessionBlocked
                null -> ToastEvent.RequestRejected(httpStatus)
                else -> ToastEvent.RequestRejectedWithReason(why)
            }
        }
        else -> fallback()
    }
