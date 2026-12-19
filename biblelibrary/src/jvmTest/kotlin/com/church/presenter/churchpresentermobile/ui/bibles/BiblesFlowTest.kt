package com.church.presenter.churchpresentermobile.ui.bibles

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.church.presenter.churchpresentermobile.bibleimport.catalog.BebliaCatalog
import com.church.presenter.churchpresentermobile.bibleimport.catalog.BibleDownloads
import com.church.presenter.churchpresentermobile.bibleimport.catalog.BibleWebCatalog
import com.church.presenter.churchpresentermobile.bibleimport.catalog.EBibleCatalog
import com.church.presenter.churchpresentermobile.bibleimport.catalog.FakeWebFetcher
import com.church.presenter.churchpresentermobile.bibleimport.catalog.ok
import com.church.presenter.churchpresentermobile.library.LocalBibleRepository
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.tagged
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import com.church.presenter.churchpresentermobile.ui.type
import com.church.presenter.churchpresentermobile.viewmodel.BibleChoiceViewModel
import com.church.presenter.churchpresentermobile.viewmodel.ConvertBibleViewModel
import com.church.presenter.churchpresentermobile.viewmodel.GetBiblesViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * What the Bibles screen does when things do not go straight through: a file converted on the
 * device, an install sent to the background, cancelled or failed, a catalogue that did not load,
 * and the search and source filters. On the phone's pages and the tablet's panes alike.
 */
@OptIn(ExperimentalTestApi::class)
class BiblesFlowTest {

    private val xml = """
        <bible translation="Luther 1912" status="Public Domain">
          <testament name="Old"><book number="1"><chapter number="1">
            <verse number="1">Am Anfang schuf Gott Himmel und Erde.</verse>
          </chapter></book></testament>
        </bible>
    """.trimIndent().encodeToByteArray()

    private val csv = """
        |languageCode,translationId,languageNameInEnglish,languageName,Redistributable,downloadable,shortTitle,OTbooks,NTbooks
        |eng,engkjv,English,English,True,True,King James Version,39,27
        |eng,engwebp,English,English,True,True,World English Bible,39,27
    """.trimMargin().encodeToByteArray()

    private val lutherKey = "BEBLIA:c0ffee/GermanLutherBible.xml"
    private val webKey = "EBIBLE:engwebp"
    private val kjvKey = "EBIBLE:engkjv"

    private inner class Screen {
        val fetcher = FakeWebFetcher(
            mapOf(
                EBibleCatalog.CATALOG_URL to ok(csv),
                BebliaCatalog.CATALOG_URL to ok(
                    (
                        """{"commit":"c0ffee","bibles":[{"file":"GermanLutherBible.xml","sha":"",""" +
                            """"size":${xml.size},"title":"Luther 1912","id":"LUTH1912","lang":"DEU",""" +
                            """"langName":"German","ot":39}]}"""
                        ).encodeToByteArray(),
                ),
                BebliaCatalog.downloadUrl("c0ffee/GermanLutherBible.xml") to ok(xml),
            ),
        )
        val repository = LocalBibleRepository(InMemoryFileStorage()).also {
            it.install(
                "ENG_KJV.spb",
                "##Title:\tKing James Version\n1\tGenesis\t50\n-----\nB001C001V001\t1\t1\t1\tIn the beginning",
            )
        }
        val catalog = BibleWebCatalog(fetcher, InMemoryFileStorage(), now = { 0L })
        val downloads = BibleDownloads(repository, fetcher, clock = { 0L })
        val viewModels by lazy {
            BiblesViewModels(
                get = GetBiblesViewModel(catalog, downloads, repository),
                convert = ConvertBibleViewModel(repository),
                choice = BibleChoiceViewModel(repository),
            )
        }
        var closed = 0
        var opened = 0

        val installedTitles get() = repository.index.value.bibles.map { it.title }
    }

    private fun ComposeUiTest.show(
        screen: Screen,
        page: BiblesPage,
        twoPane: Boolean = false,
        ownViewModels: Boolean = false,
    ) {
        val owner = object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
        setContent {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
                AppTheme(themeMode = ThemeMode.LIGHT) {
                    BiblesScreen(
                        page = page,
                        twoPane = twoPane,
                        repository = screen.repository,
                        downloads = screen.downloads,
                        catalog = screen.catalog,
                        onClose = { screen.closed++ },
                        onOpenedBible = { screen.opened++ },
                        providedViewModels = if (ownViewModels) null else screen.viewModels,
                    )
                }
            }
        }
    }

    private fun ComposeUiTest.awaitTag(tag: String) = awaitThat { exists(tag) }

    private fun ComposeUiTest.awaitRow(key: String) = awaitTag(BiblesTags.catalogRow(key))

    /**
     * Picks the Luther file and waits until it has been read. The title field is what says so: the
     * install button is on screen, disabled, from the moment reading starts.
     */
    private fun ComposeUiTest.pickLuther(screen: Screen) {
        screen.viewModels.convert.pick("luther.xml", xml)
        awaitTag(BiblesTags.CONVERT_TITLE)
    }

    /** Taps the Luther row and confirms its copyright, from whichever layout is showing. */
    private fun ComposeUiTest.startInstall(twoPane: Boolean = false) {
        awaitRow(lutherKey)
        click(BiblesTags.catalogRow(lutherKey))
        if (twoPane) click(BiblesTags.rowAction("detail"))
        awaitTag(BiblesTags.LICENCE_ACCEPT)
        click(BiblesTags.LICENCE_ACCEPT)
    }

    // ── The app's own way in ─────────────────────────────────────────────────

    @Test
    fun theScreenBringsItsOwnViewModelsWhenNoneAreHandedIn() = runComposeUiTest {
        val screen = Screen()
        show(screen, BiblesPage.GET, ownViewModels = true)

        startInstall()
        awaitTag(BiblesTags.INSTALL_OPEN)
        click(BiblesTags.INSTALL_OPEN)

        assertEquals("Luther 1912", screen.repository.index.value.active?.title)
    }

    // ── Converting a file ────────────────────────────────────────────────────

    @Test
    fun aPickedFileIsConvertedOnceItsCopyrightIsConfirmedAndThenOpened() = runComposeUiTest {
        val screen = Screen()
        show(screen, BiblesPage.CONVERT)
        pickLuther(screen)
        type(BiblesTags.CONVERT_TITLE, "Luther")
        type(BiblesTags.CONVERT_ABBREVIATION, "DEU_LUT")

        click(BiblesTags.CONVERT_INSTALL)
        awaitTag(BiblesTags.LICENCE_ACCEPT)
        assertFalse("Luther" in screen.installedTitles, "nothing is installed before the confirmation")
        click(BiblesTags.LICENCE_ACCEPT)
        awaitTag(BiblesTags.INSTALL_OPEN)
        click(BiblesTags.INSTALL_OPEN)

        assertEquals(1, screen.opened)
        assertEquals("DEU_LUT.spb", screen.repository.index.value.active?.fileName)
    }

    @Test
    fun refusingTheCopyrightOfAFileConvertsNothing() = runComposeUiTest {
        val screen = Screen()
        show(screen, BiblesPage.CONVERT)
        pickLuther(screen)
        click(BiblesTags.CONVERT_INSTALL)
        awaitTag(BiblesTags.LICENCE_CANCEL)

        click(BiblesTags.LICENCE_CANCEL)

        awaitThat { !exists(BiblesTags.LICENCE) }
        assertEquals(listOf("King James Version"), screen.installedTitles)
        assertTrue(exists(BiblesTags.CONVERT_INSTALL), "the file is still there to convert")
    }

    @Test
    fun doneAfterConvertingOnATabletClosesWithoutChangingTheBibleRead() = runComposeUiTest {
        val screen = Screen()
        val before = screen.repository.index.value.active?.title
        show(screen, BiblesPage.CONVERT, twoPane = true)
        pickLuther(screen)
        click(BiblesTags.CONVERT_INSTALL)
        awaitTag(BiblesTags.LICENCE_ACCEPT)
        click(BiblesTags.LICENCE_ACCEPT)
        awaitTag(BiblesTags.INSTALL_DONE)

        click(BiblesTags.INSTALL_DONE)

        assertEquals(1, screen.closed)
        assertEquals(0, screen.opened)
        assertTrue("Luther 1912" in screen.installedTitles)
        assertEquals(before, screen.repository.index.value.active?.title)
    }

    @Test
    fun aFileThatWouldReplaceAnInstalledTranslationSaysSo() = runComposeUiTest {
        val screen = Screen()
        show(screen, BiblesPage.CONVERT)
        pickLuther(screen)
        assertFalse(exists(BiblesTags.CONVERT_REPLACES))

        type(BiblesTags.CONVERT_ABBREVIATION, "ENG_KJV")

        awaitTag(BiblesTags.CONVERT_REPLACES)
    }

    // ── An install that takes its time, or does not work ─────────────────────

    @Test
    fun anInstallSentToTheBackgroundCarriesOnAndItsRowBringsItBack() = runComposeUiTest {
        val screen = Screen()
        show(screen, BiblesPage.GET)
        awaitRow(lutherKey)
        val gate = CompletableDeferred<Unit>()
        screen.fetcher.gate = gate
        startInstall()
        awaitTag(BiblesTags.INSTALL_BACKGROUND)

        click(BiblesTags.INSTALL_BACKGROUND)
        awaitThat { !exists(BiblesTags.INSTALL_SHEET) }
        click(BiblesTags.catalogRow(lutherKey))
        awaitTag(BiblesTags.INSTALL_SHEET)

        gate.complete(Unit)
        awaitTag(BiblesTags.INSTALL_DONE)
        assertTrue("Luther 1912" in screen.installedTitles)
    }

    @Test
    fun cancellingAnInstallLeavesTheRowAsItWas() = runComposeUiTest {
        val screen = Screen()
        show(screen, BiblesPage.GET)
        awaitRow(lutherKey)
        screen.fetcher.gate = CompletableDeferred()
        startInstall()
        awaitTag(BiblesTags.INSTALL_CANCEL)

        click(BiblesTags.INSTALL_CANCEL)

        awaitThat { !exists(BiblesTags.INSTALL_SHEET) }
        assertTrue(screen.downloads.states.value.isEmpty())
        assertEquals(listOf("King James Version"), screen.installedTitles)
    }

    @Test
    fun aFailedInstallCanBeRetriedFromTheSheet() = runComposeUiTest {
        val screen = Screen()
        show(screen, BiblesPage.GET)
        awaitRow(lutherKey)
        screen.fetcher.failWith = IllegalStateException("no network")
        startInstall()
        awaitTag(BiblesTags.INSTALL_RETRY)
        assertFalse("Luther 1912" in screen.installedTitles)

        screen.fetcher.failWith = null
        click(BiblesTags.INSTALL_RETRY)

        awaitTag(BiblesTags.INSTALL_OPEN)
        assertTrue("Luther 1912" in screen.installedTitles)
    }

    @Test
    fun theTabletSummaryCountsWhatIsStillDownloading() = runComposeUiTest {
        val screen = Screen()
        show(screen, BiblesPage.GET, twoPane = true)
        awaitRow(lutherKey)
        assertFalse(isShowing("downloading"))
        val gate = CompletableDeferred<Unit>()
        screen.fetcher.gate = gate

        startInstall(twoPane = true)

        awaitThat { isShowing("downloading") }
        gate.complete(Unit)
        awaitTag(BiblesTags.INSTALL_DONE)
        assertFalse(isShowing("downloading"))
    }

    // ── A catalogue that did not load ────────────────────────────────────────

    @Test
    fun aCatalogueThatDidNotLoadArrivesOnRetryOnAPhone() = retryBringsTheCatalogue(twoPane = false)

    @Test
    fun aCatalogueThatDidNotLoadArrivesOnRetryOnATablet() = retryBringsTheCatalogue(twoPane = true)

    private fun retryBringsTheCatalogue(twoPane: Boolean) = runComposeUiTest {
        val screen = Screen()
        screen.fetcher.failWith = IllegalStateException("no network")
        show(screen, BiblesPage.GET, twoPane = twoPane)
        awaitTag(BiblesTags.CATALOG_RETRY)

        screen.fetcher.failWith = null
        click(BiblesTags.CATALOG_RETRY)

        awaitRow(lutherKey)
        assertFalse(exists(BiblesTags.CATALOG_FAILED))
    }

    // ── Narrowing the catalogue ──────────────────────────────────────────────

    @Test
    fun searchingNarrowsTheCatalogueOnAPhone() = searchingNarrows(twoPane = false)

    @Test
    fun searchingNarrowsTheCatalogueOnATablet() = searchingNarrows(twoPane = true)

    private fun searchingNarrows(twoPane: Boolean) = runComposeUiTest {
        val screen = Screen()
        show(screen, BiblesPage.GET, twoPane = twoPane)
        awaitRow(lutherKey)

        type(BiblesTags.CATALOG_SEARCH, "world")
        awaitThat { !exists(BiblesTags.catalogRow(lutherKey)) }
        assertTrue(exists(BiblesTags.catalogRow(webKey)))

        type(BiblesTags.CATALOG_SEARCH, "nothing is called this")
        awaitTag(BiblesTags.CATALOG_NO_MATCH)
    }

    @Test
    fun aSourceTabNarrowsThePhonesCatalogueAndAllBringsItBack() = runComposeUiTest {
        val screen = Screen()
        show(screen, BiblesPage.GET)
        awaitRow(lutherKey)

        click(BiblesTags.source("EBIBLE"))
        awaitThat { !exists(BiblesTags.catalogRow(lutherKey)) }

        click(BiblesTags.source("ALL"))
        awaitRow(lutherKey)
    }

    @Test
    fun aSourceCardOpensTheCatalogueFromAnotherPageAndASecondTapShowsEverySource() = runComposeUiTest {
        val screen = Screen()
        show(screen, BiblesPage.INSTALLED, twoPane = true)

        click(BiblesTags.source("card_EBIBLE"))
        awaitRow(webKey)
        tagged(BiblesTags.NAV_GET).assertIsSelected()
        assertFalse(exists(BiblesTags.catalogRow(lutherKey)))

        click(BiblesTags.source("card_EBIBLE"))
        awaitRow(lutherKey)
    }

    @Test
    fun theTabletsLanguageButtonClosesTheListItOpened() = runComposeUiTest {
        val screen = Screen()
        show(screen, BiblesPage.GET, twoPane = true)
        awaitRow(lutherKey)

        click(BiblesTags.LANGUAGE_BUTTON)
        awaitTag(BiblesTags.LANGUAGE_SHEET)
        click(BiblesTags.LANGUAGE_BUTTON)

        awaitThat { !exists(BiblesTags.LANGUAGE_SHEET) }
        assertTrue(exists(BiblesTags.catalogRow(lutherKey)), "nothing was filtered")
    }

    @Test
    fun aLanguagePickedOnAPhoneFiltersTheCatalogueAndClosesTheSheet() = runComposeUiTest {
        val screen = Screen()
        show(screen, BiblesPage.GET)
        awaitRow(lutherKey)

        click(BiblesTags.LANGUAGE_BUTTON)
        awaitTag(BiblesTags.language("DEU"))
        click(BiblesTags.language("DEU"))

        awaitThat { !exists(BiblesTags.catalogRow(webKey)) && !exists(BiblesTags.LANGUAGE_SHEET) }
        assertTrue(exists(BiblesTags.catalogRow(lutherKey)))
    }

    @Test
    fun aSourceCardOpensTheCatalogueFromTheConvertPage() = runComposeUiTest {
        val screen = Screen()
        show(screen, BiblesPage.CONVERT, twoPane = true)

        click(BiblesTags.source("card_BEBLIA"))

        awaitRow(lutherKey)
        assertFalse(exists(BiblesTags.catalogRow(webKey)))
    }

    @Test
    fun anInstalledTranslationCanBeChosenAndAnotherRemoved() = runComposeUiTest {
        val screen = Screen()
        screen.repository.install(
            "ENG_WEBP.spb",
            "##Title:\tWEB\n1\tGenesis\t50\n-----\nB001C001V001\t1\t1\t1\tIn the beginning",
        )
        show(screen, BiblesPage.INSTALLED)

        click(BiblesTags.installedRow("ENG_WEBP"))
        assertEquals("ENG_WEBP", screen.repository.index.value.active?.id)

        click(BiblesTags.remove("ENG_KJV"))
        awaitTag(BiblesTags.REMOVE_CONFIRM)
        click(BiblesTags.REMOVE_CONFIRM)

        awaitThat { !exists(BiblesTags.installedRow("ENG_KJV")) }
        assertEquals(listOf("WEB"), screen.installedTitles)
    }

    @Test
    fun theTabletDetailOffersOnlyWhatIsNotInstalled() = runComposeUiTest {
        val screen = Screen()
        show(screen, BiblesPage.GET, twoPane = true)
        awaitRow(webKey)

        click(BiblesTags.catalogRow(webKey))
        awaitTag(BiblesTags.rowAction("detail"))

        click(BiblesTags.catalogRow(kjvKey))
        awaitThat { !exists(BiblesTags.rowAction("detail")) }
        assertFalse(exists(BiblesTags.DETAIL_EMPTY), "the installed one is still described")
    }
}
