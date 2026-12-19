package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.library.LocalBibleRepository
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.BibleVerse
import com.church.presenter.churchpresentermobile.model.InstalledBibleBook
import com.church.presenter.churchpresentermobile.util.Logger
import com.church.presenter.churchpresentermobile.viewmodel.PlanningBible
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val TAG = "BibleCatalog"

/**
 * The read side of the Bible feature, so [BibleCatalog] can be tested — and satisfied by a
 * downloaded module — without an HTTP client. [BibleService] already implements both methods.
 */
interface BibleReader {
    suspend fun getBooks(): Result<List<BibleBook>>
    suspend fun getChapter(bookNumber: Int, chapter: Int): Result<List<BibleVerse>>
}

/**
 * Where Bible text comes from, decided per call by the current [AppMode] and by what is
 * installed. The content twin of [SongCatalog], with one deliberate difference.
 *
 * Songs never read the on-device library in remote mode, so a desktop's list is not overwritten
 * by a library the operator isn't looking at. A Bible is not like that. A translation downloaded
 * onto this device is one the operator chose for it, so it is read first in *both* modes: it
 * answers without a network round trip, it keeps working when the desktop drops off the Wi-Fi
 * mid-service, and projecting sends its text so the screen shows the translation the phone shows.
 * Only with nothing installed does remote mode ask the desktop — and standalone with nothing
 * installed is the empty tab that offers a download.
 *
 * @param bibles Translations on this device. Null means remote-only — the right default for
 *   previews and for tests that predate this.
 */
class BibleCatalog(
    private val mode: StateFlow<AppMode>,
    private val remote: BibleReader,
    private val bibles: LocalBibleRepository? = null,
    /** Where a downloaded translation is read and parsed; a test on virtual time passes its own. */
    private val work: CoroutineDispatcher = Dispatchers.Default,
) : PlanningBible {
    /**
     * True when Bible text is being served from this device rather than a desktop: always in
     * standalone, and in remote whenever a translation has been downloaded.
     */
    val isLocal: Boolean
        get() = bibles != null && (mode.value == AppMode.STANDALONE || bibles.index.value.active != null)

    /**
     * [isLocal] as a stream, for UI that must follow a mode switch made in Settings — or the
     * first download, or the last removal, which move remote mode between the two sources.
     */
    val isLocalSource: Flow<Boolean> =
        if (bibles == null) {
            flowOf(false)
        } else {
            combine(mode, bibles.index) { current, index -> current == AppMode.STANDALONE || index.active != null }
        }

    /**
     * Which translation this device is reading, as a stream. Empty when the text comes from a
     * desktop, which has its own notion of a current translation.
     *
     * The Bible tab holds a book list drawn from whichever translation was active when it
     * loaded, so switching translations has to reload it — otherwise the operator picks a
     * second translation and keeps reading the first.
     */
    val activeLocalBibleId: Flow<String> =
        bibles?.index?.map { it.active?.id.orEmpty() } ?: flowOf("")

    /**
     * Standalone with nothing installed — the Bible tab's empty state, as a stream so that
     * finishing a download opens the tab without the app being restarted.
     */
    val hasNoBible: Flow<Boolean> =
        if (bibles == null) {
            mode.map { it == AppMode.STANDALONE }
        } else {
            combine(mode, bibles.index) { current, index ->
                current == AppMode.STANDALONE && index.isEmpty
            }
        }

    /**
     * The books to browse.
     *
     * An empty library is a success with no rows, never a failure: there is nothing wrong, and
     * an error banner on a tab the operator has just opened reads as a fault they must fix.
     */
    override suspend fun books(): Result<List<BibleBook>> {
        if (isLocal) return Result.success(localBooks())
        val fromDesktop = remote.getBooks()
        if (fromDesktop.isSuccess) return fromDesktop
        val fallback = localBooks()
        if (fallback.isEmpty()) return fromDesktop
        Logger.d(TAG, "books — desktop unreachable, reading the downloaded translation instead")
        return Result.success(fallback)
    }

    /** One chapter's verses, from the same source [books] came from. */
    override suspend fun chapter(bookNumber: Int, chapter: Int): Result<List<BibleVerse>> {
        if (isLocal) return Result.success(localChapter(bookNumber, chapter))
        val fromDesktop = remote.getChapter(bookNumber, chapter)
        if (fromDesktop.isSuccess) return fromDesktop
        val fallback = localChapter(bookNumber, chapter)
        if (fallback.isEmpty()) return fromDesktop
        Logger.d(TAG, "chapter — desktop unreachable, reading the downloaded translation instead")
        return Result.success(fallback)
    }

    /**
     * The name of the translation the text is coming from — for the CCLI report, and sent with a
     * projected verse so the desktop can show it under the phone's translation.
     *
     * Only known when the words are this device's own: a desktop names its translation on
     * its side and does not send it with a chapter, so desktop reads report an empty name.
     */
    val activeBibleName: String
        get() = if (isLocal) bibles?.index?.value?.active?.title.orEmpty() else ""

    /** The active downloaded translation's abbreviation, sent alongside [activeBibleName]. */
    val activeBibleAbbreviation: String
        get() = if (isLocal) bibles?.index?.value?.active?.abbreviation.orEmpty() else ""

    private val openLock = Mutex()

    /** Books straight out of the index, so drawing the list never parses a module. */
    private fun localBooks(): List<BibleBook> =
        bibles?.index?.value?.active?.books.orEmpty().map(::toBibleBook)

    /**
     * Off the main thread: the first read of a translation loads and parses its whole module.
     * One at a time, so two quick taps wait for that parse instead of starting a second one.
     */
    private suspend fun localChapter(bookNumber: Int, chapter: Int): List<BibleVerse> =
        withContext(work) {
            openLock.withLock { bibles?.openActive()?.chapter(bookNumber, chapter).orEmpty() }
        }

    private fun toBibleBook(book: InstalledBibleBook): BibleBook = BibleBook(
        name = book.name,
        // BibleViewModel.selectBook passes this straight to getChapter, so it has to be the
        // module's own book number rather than a position in the list.
        bookId = book.bookId,
        chapterTotal = book.chapterCount,
    )
}
