package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.calendar.sync.CatalogRecord
import com.church.presenter.churchpresentermobile.calendar.sync.SongCatalogStore
import com.church.presenter.churchpresentermobile.library.LibraryRepository
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.LocalSong
import com.church.presenter.churchpresentermobile.model.LocalSongAdapter
import com.church.presenter.churchpresentermobile.model.SlideDeck
import com.church.presenter.churchpresentermobile.model.SlideDeckBuilder
import com.church.presenter.churchpresentermobile.model.Song
import com.church.presenter.churchpresentermobile.model.SongDetail
import com.church.presenter.churchpresentermobile.model.SongDurations
import com.church.presenter.churchpresentermobile.util.Logger
import com.church.presenter.churchpresentermobile.viewmodel.PlanningSongs
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private const val TAG = "SongCatalog"

/**
 * The read side of the songs feature, so [SongCatalog] can be tested — and
 * satisfied by the library — without an HTTP client.
 *
 * [SongService] already implements these two methods; it is declared here as a
 * seam rather than depending on the concrete service.
 */
interface SongReader {
    suspend fun getSongs(): Result<List<Song>>

    /** The desktop's songbooks with each song's usual length; a source with none answers an empty list. */
    suspend fun getSongCatalog(): Result<List<CatalogRecord>> = Result.success(emptyList())

    suspend fun getSongDetail(
        number: String,
        bookName: String? = null,
        songId: Int = -1,
        title: String? = null,
    ): Result<SongDetail>
}

/** A song's lyrics together with the deck built from them. */
data class LoadedSong(val detail: SongDetail, val deck: SlideDeck)

/**
 * Where song content comes from, decided per call by the current [AppMode].
 *
 * This is the content twin of
 * [com.church.presenter.churchpresentermobile.present.ProjectionRouter]: actions
 * were already routed by mode, but the two HTTP *reads* were not, so standalone
 * — which by definition has no desktop — kept asking a machine that wasn't there
 * and showed "Failed to load songs" on a tab the operator may never have opened.
 *
 * The mode is read on each call rather than captured, because the operator can
 * switch modes in Settings without the app restarting.
 *
 * @param library The on-device library. Null means remote-only, which is the
 *   right default for previews and for tests that predate standalone.
 * @param work Where a song is turned into slides. Not the main thread: the work grows with the
 *   song, and a song that is really a whole file pasted in held the UI long enough for an ANR.
 */
class SongCatalog(
    private val mode: StateFlow<AppMode>,
    private val remote: SongReader,
    private val library: LibraryRepository? = null,
    /** The desktop's songbooks as last received, from the LAN or the relay, for planning away from church. */
    private val catalogStore: SongCatalogStore? = null,
    private val work: CoroutineDispatcher = Dispatchers.Default,
) : PlanningSongs {
    /** True when songs are being served from this device rather than a desktop. */
    val isLocal: Boolean
        get() = mode.value == AppMode.STANDALONE && library != null

    /**
     * [isLocal] as a stream, for UI that must follow a mode switch made in
     * Settings without the screen being rebuilt.
     */
    val isLocalSource: Flow<Boolean> =
        mode.map { it == AppMode.STANDALONE && library != null }

    /**
     * The library's songs, re-emitted whenever the library changes, for as long
     * as the library is the source.
     *
     * [list] is a one-shot read, so a song written in the Library tab could not
     * reach a Songs tab that had already loaded — it only appeared after the app
     * was restarted. Screens collect this to stay level with the library.
     *
     * Nothing is emitted while a desktop is the source, so a remote list is
     * never overwritten by an on-device library the operator isn't looking at.
     * The disk read still belongs to [list]: this reports the library as it
     * stands, and standing empty is a legitimate answer.
     */
    val localSongs: Flow<List<Song>> =
        if (library == null) {
            emptyFlow()
        } else {
            combine(mode, library.library) { current, data ->
                data.songs.map(LocalSongAdapter::toSong)
                    .takeIf { current == AppMode.STANDALONE }
            }.filterNotNull()
        }

    /**
     * The song list.
     *
     * An empty library is a legitimate answer, never a failure — that is what
     * replaces the error banner with an ordinary empty state.
     */
    suspend fun list(): Result<List<Song>> {
        val local = library.takeIf { isLocal } ?: return remote.getSongs()
        local.load()
        val songs = local.library.value.songs.map(LocalSongAdapter::toSong)
        Logger.d(TAG, "list — ${songs.size} songs from the on-device library")
        return Result.success(songs)
    }

    /**
     * The songs a service can be planned with: the desktop's list while a desktop answers, and
     * otherwise the copy of it in this device's library -- the plan is made all week, mostly
     * with the church computer off. The two name a song the same way (`songbook::number`), so
     * the desktop finds either in its own library when the plan comes back.
     */
    override suspend fun listForPlanning(): List<Song> = withContext(work) {
        // Off the main thread: the desktop's catalog is every songbook it has, decoded and then
        // written to disk here, and the calendar's song list froze until it was done.
        if (isLocal) return@withContext list().getOrDefault(emptyList())
        val fromDesktop = remote.getSongs().getOrNull()
        val fromCatalog = if (fromDesktop == null) catalogStore?.songs().orEmpty() else emptyList()
        when {
            fromDesktop != null -> {
                // The desktop is here: take its songbooks too, so the lengths -- and the list
                // itself, next time the desktop is off -- are the current ones.
                remote.getSongCatalog().getOrNull()?.let { catalogStore?.replaceAll(it) }
                fromDesktop
            }
            fromCatalog.isNotEmpty() -> {
                Logger.d(TAG, "listForPlanning — no desktop; ${fromCatalog.size} songs from the songbooks it sent")
                fromCatalog
            }
            else -> librarySongs()
        }
    }

    private fun librarySongs(): List<Song> {
        val local = library ?: return emptyList()
        local.load()
        val songs = local.library.value.songs.map(LocalSongAdapter::toSong)
        Logger.d(TAG, "listForPlanning — no desktop; ${songs.size} songs from the on-device library")
        return songs
    }

    /** How long each song usually runs on the desktop -- what the songbooks carry -- for planning a service. */
    override suspend fun durations(): SongDurations = withContext(work) {
        catalogStore?.durations() ?: SongDurations.NONE
    }

    /**
     * Lyrics for [song], plus the deck to project.
     *
     * The deck is built here rather than by the caller because only this class
     * knows which source the song came from, and the two builders are not
     * interchangeable: a library song goes through
     * [SlideDeckBuilder.fromLocalSong], which keeps its typed sections, the
     * user's own section labels and the copyright footer. Building it from the
     * adapted [SongDetail] instead would quietly degrade all three.
     */
    suspend fun detail(song: Song): Result<LoadedSong> {
        val local = library.takeIf { isLocal }
            ?: return remote.getSongDetail(song.number, song.bookName, song.id, song.title)
                .map { withContext(work) { LoadedSong(it, SlideDeckBuilder.fromSong(song, it)) } }

        val match = resolve(local, song)
            ?: return Result.failure(NoSuchElementException("That song is no longer in your library"))

        return Result.success(
            withContext(work) { LoadedSong(LocalSongAdapter.toDetail(match), SlideDeckBuilder.fromLocalSong(match)) },
        )
    }

    /**
     * Finds [song] in the library as it stands *now*, so a song edited in the
     * Library tab opens with the new words even though the list was built before
     * the edit. Falls back to number+title for a row that predates [Song.localId].
     */
    private fun resolve(library: LibraryRepository, song: Song): LocalSong? {
        val songs = library.library.value.songs
        return song.localId?.let { id -> songs.firstOrNull { it.id == id } }
            ?: songs.firstOrNull { it.number == song.number && it.title == song.title }
    }
}
