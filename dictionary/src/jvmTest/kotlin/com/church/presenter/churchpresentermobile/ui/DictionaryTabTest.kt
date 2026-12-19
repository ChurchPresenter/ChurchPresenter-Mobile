package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.network.WsMessageType
import com.church.presenter.churchpresentermobile.testutil.FakeBible
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import io.ktor.http.HttpStatusCode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The tab as the app shows it: what the desktop is asked, and what the operator's presses send. */
@OptIn(ExperimentalTestApi::class)
class DictionaryTabTest {

    private val desktop = FakeDesktop()
    private var pendingQuery by mutableStateOf<String?>(null)
    private var settingsSaveToken by mutableIntStateOf(0)

    private fun ComposeUiTest.showTab() = showScreen {
        desktop.Tab(
            settingsSaveToken = settingsSaveToken,
            pendingQuery = pendingQuery,
            onPendingQueryTaken = { pendingQuery = null },
        )
    }

    private fun ComposeUiTest.openBara() {
        showTab()
        awaitThat { exists(UiTags.dictEntry("H1254")) }
        click(UiTags.dictEntry("H1254"))
        awaitThat { exists(UiTags.DICT_SHEET_PROJECT) }
    }

    @Test
    fun anEntryTappedInTheScheduleIsSearchedForOnce() = runComposeUiTest {
        pendingQuery = "charis"
        showTab()

        awaitThat { desktop.searches.any { it["q"] == "charis" } }
        assertNull(pendingQuery, "the caller is told the search was taken")
    }

    @Test
    fun aBlankPendingSearchIsTakenWithoutSearching() = runComposeUiTest {
        pendingQuery = " "
        showTab()

        awaitThat { pendingQuery == null && exists(UiTags.dictEntry("G26")) }
        assertEquals(listOf(""), desktop.searches.map { it["q"].orEmpty() })
    }

    @Test
    fun typingSearchesForTheWords() = runComposeUiTest {
        showTab()
        type(UiTags.DICT_SEARCH, "love")

        awaitThat { desktop.searches.any { it["q"] == "love" } }
    }

    @Test
    fun savingSettingsRepeatsTheSearch() = runComposeUiTest {
        showTab()
        awaitThat { exists(UiTags.dictEntry("H1254")) }
        val before = desktop.searches.size

        settingsSaveToken++

        awaitThat { desktop.searches.size > before }
    }

    @Test
    fun goingLiveSendsTheOpenEntry() = runComposeUiTest {
        openBara()
        click(UiTags.DICT_SHEET_PROJECT)

        awaitThat { desktop.sender.calls.any { it.first == WsMessageType.PROJECT && "H1254" in it.second } }
    }

    @Test
    fun addingToTheScheduleSendsTheOpenEntry() = runComposeUiTest {
        openBara()
        click(UiTags.DICT_SHEET_ADD_TO_SCHEDULE)

        awaitThat { desktop.sender.calls.any { it.first == WsMessageType.ADD_TO_SCHEDULE && "H1254" in it.second } }
    }

    @Test
    fun aRefusalIsShownAndThenGoes() = runComposeUiTest {
        desktop.sender.failWith(IllegalStateException("denied by the operator"))
        openBara()
        click(UiTags.DICT_SHEET_PROJECT)

        awaitThat { isShowing("denied by the operator") }
        awaitThat { !isShowing("denied by the operator") }
    }

    @Test
    fun anEntryWithAnUnknownLanguageIsListedAndOpens() = runComposeUiTest {
        desktop.entries = listOf(strongs("X1", word = "odd"))
        showTab()
        awaitThat { exists(UiTags.dictEntry("X1")) }

        click(UiTags.dictEntry("X1"))

        awaitThat { exists(UiTags.DICT_SHEET_PROJECT) }
    }

    @Test
    fun aFailedSearchSaysWhatWentWrong() = runComposeUiTest {
        desktop.searchStatus = HttpStatusCode.ServiceUnavailable
        showTab()

        awaitThat { exists(UiTags.DICT_ERROR) && isShowing("503") }
    }

    @Test
    fun theEntryOnScreenIsStillListed() = runComposeUiTest {
        openBara()
        click(UiTags.DICT_SHEET_PROJECT)
        awaitThat { desktop.sender.calls.isNotEmpty() }
        waitForIdle()

        assertTrue(exists(UiTags.dictEntry("H1254")))
    }

    @Test
    fun theVersesOfAnEntryStartWithTheChosenBook() = runComposeUiTest {
        desktop.books = listOf(refBook("Genesis", chapters = 50, id = 1))
        showTab()
        awaitThat { exists(UiTags.DICT_REF_BOOK) && exists(UiTags.dictEntry("H1254")) }
        click(UiTags.DICT_REF_BOOK)
        click(UiTags.refOption(UiTags.DICT_REF_BOOK, 0))

        click(UiTags.dictEntry("H1254"))

        awaitThat { desktop.verseRequests.any { it["book"] == "1" } }
    }

    @Test
    fun theTabReportsAnAddressItCannotUse() = runComposeUiTest {
        // Only what the tab cannot do without, so it makes its own connection.
        val settings = AppSettings(InMemorySettingsStorage()).apply { host = "not a host:port" }
        showScreen {
            DictionaryScreen(
                appSettings = settings,
                eventService = desktop.sender,
                bibleServiceFactory = { FakeBible(books = { null }, verses = { null }) },
            )
        }

        awaitThat { exists(UiTags.DICT_ERROR) }
    }
}
