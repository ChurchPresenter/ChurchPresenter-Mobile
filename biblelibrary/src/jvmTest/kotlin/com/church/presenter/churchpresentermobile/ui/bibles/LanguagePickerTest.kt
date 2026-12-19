package com.church.presenter.churchpresentermobile.ui.bibles

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.showScreen
import com.church.presenter.churchpresentermobile.ui.tagged
import com.church.presenter.churchpresentermobile.ui.type
import com.church.presenter.churchpresentermobile.viewmodel.CatalogView
import com.church.presenter.churchpresentermobile.viewmodel.LanguageOption
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Narrowing over a thousand translations to one language, as a sheet on a phone and a dropdown on a tablet. */
@OptIn(ExperimentalTestApi::class)
class LanguagePickerTest {

    private val ukrainian = LanguageOption("ukr", "Ukrainian", 12)
    private val view = CatalogView(
        languages = listOf(
            LanguageOption(null, "All languages", 1_248),
            LanguageOption("eng", "English", 300),
            ukrainian,
        ),
        sourceTotal = 1_248,
    )

    private val picked = mutableListOf<String?>()
    private var closed = 0

    private fun ComposeUiTest.showSheet(view: CatalogView = this@LanguagePickerTest.view, language: String? = null) =
        showScreen {
            LanguageSheet(view, language, onPick = { picked += it }, onDismiss = { closed++ })
        }

    private fun ComposeUiTest.isChosen(code: String?): Boolean =
        tagged(BiblesTags.language(code)).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Selected) == true

    @Test
    fun pickingALanguageReportsItAndCloses() = runComposeUiTest {
        showSheet()

        click(BiblesTags.language("ukr"))

        assertEquals(listOf<String?>("ukr"), picked)
        assertEquals(1, closed)
    }

    @Test
    fun allLanguagesIsTheWayBack() = runComposeUiTest {
        showSheet(language = "ukr")
        assertTrue(isChosen("ukr"))
        assertFalse(isChosen(null))

        click(BiblesTags.language(null))

        assertEquals(listOf<String?>(null), picked)
    }

    @Test
    fun doneClosesWithoutPicking() = runComposeUiTest {
        showSheet()

        click(BiblesTags.LANGUAGE_DONE)

        assertEquals(1, closed)
        assertTrue(picked.isEmpty())
    }

    @Test
    fun searchingFindsALanguageByNameOrCode() = runComposeUiTest {
        showSheet()

        type(BiblesTags.CATALOG_SEARCH, "krain")
        awaitThat { !exists(BiblesTags.language("eng")) }
        assertTrue(exists(BiblesTags.language("ukr")))
        assertFalse(exists(BiblesTags.language(null)), "All languages is not a match")

        type(BiblesTags.CATALOG_SEARCH, "ENG")
        awaitThat { exists(BiblesTags.language("eng")) }
        assertFalse(exists(BiblesTags.language("ukr")))
    }

    @Test
    fun aLanguageAlreadyOnTheDeviceIsOneTapAwayUntilASearchStarts() = runComposeUiTest {
        // Its row is off the list, so the only thing left to tap by that name is the quick choice.
        showSheet(CatalogView(languages = view.languages.take(2), deviceLanguages = listOf(ukrainian)))
        awaitThat { isShowing(ukrainian.name) }

        onNode(hasText(ukrainian.name) and hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf<String?>("ukr"), picked)

        type(BiblesTags.CATALOG_SEARCH, "eng")
        awaitThat { !isShowing(ukrainian.name) }
    }

    @Test
    fun theTabletDropdownHasNoHeader() = runComposeUiTest {
        showScreen {
            LanguagePicker(
                view.copy(deviceLanguages = listOf(ukrainian)),
                language = "eng",
                onPick = { picked += it },
                onDone = null,
            )
        }

        assertFalse(exists(BiblesTags.LANGUAGE_DONE))
        assertTrue(isChosen("eng"))
        click(BiblesTags.language("ukr"))
        assertEquals(listOf<String?>("ukr"), picked)
    }

    @Test
    fun theButtonNamesWhatIsChosenAndHowManyItHas() = runComposeUiTest {
        var opened = 0
        showScreen { LanguageButton(view, language = "ukr", open = true, onClick = { opened++ }) }

        assertTrue(isShowing("Ukrainian"))
        assertTrue(isShowing("12"))
        click(BiblesTags.LANGUAGE_BUTTON)
        assertEquals(1, opened)
    }

    @Test
    fun aLanguageTheSourceDoesNotHaveIsStillNamed() = runComposeUiTest {
        showScreen { LanguageButton(view, language = "xyz", open = false, onClick = {}) }

        assertTrue(isShowing("xyz"))
    }
}
