@file:OptIn(ExperimentalTestApi::class)

package com.church.presenter.churchpresentermobile.composables

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.model.HeaderNavigation
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.composables.model.NavigationItem
import com.church.presenter.churchpresentermobile.composables.navigation.AdaptiveScaffold
import com.church.presenter.churchpresentermobile.composables.navigation.NavigationBar
import com.church.presenter.churchpresentermobile.composables.navigation.NavigationRail
import com.church.presenter.churchpresentermobile.composables.navigation.ScreenHeader
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_menu_book
import com.church.presenter.churchpresentermobile.icons.ic_music_note
import com.church.presenter.churchpresentermobile.icons.ic_settings_outlined
import com.church.presenter.churchpresentermobile.icons.ic_slideshow_outlined
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test
import kotlin.test.assertEquals

class NavigationTest {

    @Composable
    private fun items() = listOf(
        NavigationItem("songs", "Songs", vectorResource(IconsRes.drawable.ic_music_note)),
        NavigationItem("bible", "Bible", vectorResource(IconsRes.drawable.ic_menu_book), badge = 4),
        NavigationItem("media", "Media", vectorResource(IconsRes.drawable.ic_slideshow_outlined), enabled = false),
    )

    @Test
    fun theBarReportsTheKeyOfTheTabTapped() = runComposeUiTest {
        var selected by mutableStateOf("songs")
        themed { NavigationBar(items(), selected, { selected = it }) }
        onNodeWithText("Songs").assertIsSelected()
        onNodeWithText("Bible").assertIsNotSelected().performClick()
        assertEquals("bible", selected)
        onNodeWithText("Bible").assertIsSelected()
        onNodeWithText("4").assertExists()
        onNodeWithText("Media").assertIsNotEnabled()
        onNodeWithText("Songs").performMouseInput { enter(center) }
        waitForIdle()
    }

    @Test
    fun theRailCarriesTheSameDestinationsAndAHeader() = runComposeUiTest {
        var selected by mutableStateOf("songs")
        themed(dark = true) {
            NavigationRail(items(), selected, { selected = it }, header = { BasicText("ChurchPresenter") })
        }
        onNodeWithText("ChurchPresenter").assertExists()
        onNodeWithText("Bible").performClick()
        assertEquals("bible", selected)
        onNodeWithText("Bible").assertIsSelected()
        onNodeWithText("Songs").assertIsNotSelected()
        onNodeWithText("4").assertExists()
        onNodeWithText("Media").assertIsNotEnabled()
        onNodeWithText("Songs").performMouseInput { enter(center) }
        waitForIdle()
    }

    @Test
    fun aPhoneWidthGetsTheBar() = runComposeUiTest {
        themed {
            Box(Modifier.size(PHONE.dp, TALL.dp)) {
                AdaptiveScaffold(items(), "songs", {}, railHeader = { BasicText("Rail header") }) {
                    BasicText("Screen")
                }
            }
        }
        onNodeWithText("Screen").assertExists()
        onNodeWithText("Rail header").assertDoesNotExist()
        onNodeWithText("Songs").assertIsSelected()
    }

    @Test
    fun aTabletWidthGetsTheRail() = runComposeUiTest {
        themed {
            Box(Modifier.size(TABLET.dp, TALL.dp)) {
                AdaptiveScaffold(items(), "songs", {}, railHeader = { BasicText("Rail header") }) {
                    BasicText("Screen")
                }
            }
        }
        onNodeWithText("Rail header").assertExists()
        onNodeWithText("Screen").assertExists()
    }

    @Test
    fun theHeaderIsAHeadingWithItsBackButton() = runComposeUiTest {
        var backs = 0
        themed {
            ScreenHeader(
                title = "Settings",
                subtitle = "3 changes",
                navigation = HeaderNavigation.Back,
                navigationDescription = "Back",
                onNavigate = { backs++ },
                actions = {
                    IconButton(
                        vectorResource(IconsRes.drawable.ic_settings_outlined),
                        "Cast",
                        {},
                        style = IconButtonStyle.Tile,
                    )
                },
            )
        }
        onNodeWithText("Settings").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
        onNodeWithText("3 changes").assertExists()
        onNodeWithContentDescription("Cast").assertExists()
        onNodeWithContentDescription("Back").performClick()
        assertEquals(1, backs)
    }

    @Test
    fun theHeaderCanOpenAMenuOrHaveNoButton() = runComposeUiTest {
        var menu = 0
        var navigation by mutableStateOf(HeaderNavigation.Menu)
        themed {
            ScreenHeader("Songs", navigation = navigation, navigationDescription = "Menu", onNavigate = { menu++ })
        }
        onNodeWithContentDescription("Menu").performClick()
        assertEquals(1, menu)
        navigation = HeaderNavigation.None
        waitForIdle()
        onNodeWithContentDescription("Menu").assertDoesNotExist()
        onNodeWithText("Songs").assertExists()
    }

    @Test
    fun aPanelsHeaderClosesItWithTheCloseButton() = runComposeUiTest {
        var closes = 0
        themed {
            ScreenHeader(
                "Server status",
                navigation = HeaderNavigation.Close,
                navigationDescription = "Close",
                onNavigate = { closes++ },
                navigationModifier = Modifier.testTag("close"),
            )
        }
        onNodeWithContentDescription("Back").assertDoesNotExist()
        onNodeWithTag("close").assertContentDescriptionEquals("Close")
        onNodeWithContentDescription("Close").performClick()
        assertEquals(1, closes)
    }

    private companion object {
        const val PHONE = 400
        const val TABLET = 900
        const val TALL = 800
    }
}
