package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.NamedTheme
import com.church.presenter.churchpresentermobile.model.SlideTheme
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import kotlin.test.Test
import kotlin.test.assertTrue

/** The cards of the Display page with only what they cannot do without. */
@OptIn(ExperimentalTestApi::class)
class CardsOnTheirOwnTest {

    private var theme by mutableStateOf(ThemeMode.DARK)

    @Test
    fun theCardsFallBackToWhatThisDeviceCanDo() = runComposeUiTest {
        // This host mirrors to nothing.
        setContent {
            AppTheme(themeMode = theme) { MirroringGuidanceCard() }
        }
        theme = ThemeMode.LIGHT
        waitForIdle()
        onNode(hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun theLooksAreOfferedWithNothingSaved() = runComposeUiTest {
        val presets = listOf(NamedTheme("Plain", SlideTheme()))
        val picked = mutableListOf<String>()
        var saved by mutableStateOf(emptyList<NamedTheme>())
        setContent {
            AppTheme(themeMode = theme) {
                LookPresets(
                    presets = presets,
                    savedThemes = saved,
                    current = SlideTheme(),
                    onPreset = { picked += "preset ${it.name}" },
                    onSaved = { picked += "saved ${it.name}" },
                    onDeleteSaved = {},
                )
            }
        }
        onNode(hasClickAction()).assertExists()

        saved = listOf(NamedTheme("Easter", SlideTheme(cameraSongs = true)))
        theme = ThemeMode.LIGHT
        awaitThat { isShowing("Easter") }
        assertTrue(isShowing("Plain") && picked.isEmpty())
    }

    @Test
    fun tappingTheLookInUseChangesNothingWhereItCannotBeEdited() = runComposeUiTest {
        val easter = NamedTheme("Easter", SlideTheme(cameraSongs = true))
        val picked = mutableListOf<String>()
        setContent {
            AppTheme(themeMode = theme) {
                LookPresets(
                    presets = emptyList(),
                    savedThemes = listOf(easter),
                    current = easter.theme,
                    onPreset = { picked += it.name },
                    onSaved = { picked += it.name },
                    onDeleteSaved = { picked += it },
                )
            }
        }

        click(LookTags.savedTheme("Easter"))
        waitForIdle()

        assertTrue(picked.isEmpty())
    }
}
