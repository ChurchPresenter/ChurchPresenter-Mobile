package com.church.presenter.churchpresentermobile.ui.bibles

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.bibleimport.ConvertProgress
import com.church.presenter.churchpresentermobile.bibleimport.catalog.BibleSource
import com.church.presenter.churchpresentermobile.bibleimport.catalog.CatalogBible
import com.church.presenter.churchpresentermobile.bibleimport.catalog.InstallFailure
import com.church.presenter.churchpresentermobile.bibleimport.catalog.InstallProgress
import com.church.presenter.churchpresentermobile.bibleimport.catalog.InstallState
import com.church.presenter.churchpresentermobile.bibleimport.catalog.InstallStep
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.showScreen
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What the install sheet says at each step, with and without the sizes and counts a catalogue may leave out. */
@OptIn(ExperimentalTestApi::class)
class InstallStepsTest {

    private val bible = CatalogBible(
        source = BibleSource.EBIBLE,
        downloadKey = "engwebp",
        language = "ENG",
        languageName = "English",
        identifier = "engwebp",
        displayName = "World English Bible",
        fileStem = "ENG_WEBP",
    )
    private val actions = InstallActions({}, {}, {}, {}, {})

    private var state by mutableStateOf<InstallState>(InstallState.Queued(bible))

    private fun ComposeUiTest.showing(next: InstallState, vararg words: String) {
        state = next
        awaitThat { words.all { isShowing(it) } }
    }

    private fun running(progress: InstallProgress, of: CatalogBible = bible) = InstallState.Running(of, progress)

    @Test
    fun theDownloadSaysHowMuchThereIsOnlyWhenThatIsKnown() = runComposeUiTest {
        showScreen { InstallView(state, actions) }
        val started = InstallProgress(downloadedBytes = 200 * KB, downloadName = "web.zip")

        showing(running(started), "200 KB")
        assertFalse(isShowing("800 KB"))
        showing(running(started.copy(totalBytes = 0)), "200 KB")
        assertFalse(isShowing("KB of"))

        showing(running(started.copy(totalBytes = 800 * KB)), "800 KB")
    }

    @Test
    fun convertingCountsAgainstTheBooksExpectedWhenTheCatalogueSaysHowMany() = runComposeUiTest {
        showScreen { InstallView(state, actions) }
        val converting = InstallProgress(
            step = InstallStep.CONVERT,
            downloadedBytes = 800 * KB,
            totalBytes = 800 * KB,
            downloadMs = 1_200,
            convert = ConvertProgress(fraction = 0.5f, books = 7, verses = 12_345),
        )

        showing(running(converting), "12,345")
        assertFalse(isShowing("66"))

        showing(running(converting, of = bible.copy(otBookCount = 39, ntBookCount = 27)), "12,345", "66")
    }

    @Test
    fun aFailureIsExplainedAtTheStepItReached() = runComposeUiTest {
        showScreen { InstallView(state, actions) }
        val sized = bible.copy(sizeBytes = 800 * KB)

        showing(InstallState.Queued(sized), "English · 800 KB")
        InstallStep.entries.forEach { step ->
            showing(InstallState.Failed(sized, InstallFailure.STORAGE, "full", InstallProgress(step = step)), "English")
        }

        assertTrue(isShowing("World English Bible"))
    }

    private companion object {
        const val KB = 1_000L
    }
}
