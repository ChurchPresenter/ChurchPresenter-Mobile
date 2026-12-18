package com.church.presenter.churchpresentermobile.composables.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.FloatingActionButton
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.menu.Menu
import com.church.presenter.churchpresentermobile.composables.model.HeaderNavigation
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.composables.model.NavigationItem
import com.church.presenter.churchpresentermobile.composables.model.TabItem
import com.church.presenter.churchpresentermobile.composables.navigation.AdaptiveScaffold
import com.church.presenter.churchpresentermobile.composables.navigation.CompactNavigationRail
import com.church.presenter.churchpresentermobile.composables.navigation.NavigationBar
import com.church.presenter.churchpresentermobile.composables.navigation.NavigationDrawer
import com.church.presenter.churchpresentermobile.composables.navigation.NavigationRail
import com.church.presenter.churchpresentermobile.composables.navigation.ScreenHeader
import com.church.presenter.churchpresentermobile.composables.navigation.Tab
import com.church.presenter.churchpresentermobile.composables.navigation.TabRow
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_add
import com.church.presenter.churchpresentermobile.icons.ic_calendar_month_outlined
import com.church.presenter.churchpresentermobile.icons.ic_menu_book
import com.church.presenter.churchpresentermobile.icons.ic_movie
import com.church.presenter.churchpresentermobile.icons.ic_music_note
import com.church.presenter.churchpresentermobile.icons.ic_settings_outlined
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test

/** The bar, rails, drawer, tabs, header and the scaffold that picks between them. */
class NavigationScreenshotTest {

    @Composable
    private fun items() = listOf(
        NavigationItem("songs", "Songs", vectorResource(IconsRes.drawable.ic_music_note)),
        NavigationItem("bible", "Bible", vectorResource(IconsRes.drawable.ic_menu_book), badge = 4),
        NavigationItem("schedule", "Schedule", vectorResource(IconsRes.drawable.ic_calendar_month_outlined)),
        NavigationItem("media", "Media", vectorResource(IconsRes.drawable.ic_movie), enabled = false),
    )

    @Test
    fun bars() {
        screenshot("navigation-bar__rest", width = PHONE) { NavigationBar(items(), "songs", {}) }
        screenshot("navigation-bar__hovered", width = PHONE, prepare = {
            onNodeWithText("Schedule").performMouseInput { enter(center) }
        }) { NavigationBar(items(), "songs", {}) }
        screenshot("navigation-rail__rest", surface = TALL) {
            NavigationRail(items(), "bible", {}, header = { Text("ChurchPresenter") })
        }
        screenshot("compact-navigation-rail__rest", surface = TALL) { CompactNavigationRail(items(), "bible", {}) }
        screenshot("navigation-drawer__open", surface = TALL) {
            NavigationDrawer(true, {}, items(), "songs", {}, header = { Text("ChurchPresenter") }) {
                Box(Modifier.fillMaxSize())
            }
        }
    }

    @Test
    fun tabs() {
        val tabs = listOf(
            TabItem("lyrics", "Lyrics"),
            TabItem("chords", "Chords"),
            TabItem("notes", "Notes", enabled = false),
        )
        screenshot("tab-row__fixed", width = PHONE) {
            Sheet {
                TabRow(tabs, "lyrics", {})
                TabRow(tabs.map { it.copy(icon = vectorResource(IconsRes.drawable.ic_music_note)) }, "chords", {})
            }
        }
        screenshot("tab-row__scrollable", width = PHONE) {
            TabRow((1..8).map { TabItem("t$it", "Section $it") }, "t2", {}, scrollable = true)
        }
        stateSheets("tab", listOf(false, true)) { selected, source, enabled ->
            Tab("Lyrics", selected, {}, enabled = enabled, interactionSource = source)
        }
    }

    @Test
    fun headers() {
        screenshot("screen-header__variants", width = PHONE) {
            Sheet {
                ScreenHeader("Songs")
                ScreenHeader(
                    "Amazing Grace",
                    subtitle = "Hymns 12",
                    navigation = HeaderNavigation.Back,
                    navigationDescription = "Back",
                )
                ScreenHeader("Schedule", navigation = HeaderNavigation.Menu, navigationDescription = "Menu") {
                    IconButton(
                        vectorResource(IconsRes.drawable.ic_settings_outlined),
                        "Settings",
                        {},
                        style = IconButtonStyle.Tile,
                    )
                }
                ScreenHeader(
                    "Server status",
                    subtitle = "Connected",
                    navigation = HeaderNavigation.Close,
                    navigationDescription = "Close",
                )
            }
        }
    }

    @Test
    fun scaffolds() {
        listOf("phone" to PHONE_WINDOW, "tablet" to TABLET, "wide" to WIDE).forEach { (name, size) ->
            screenshot("adaptive-scaffold__$name", surface = size) {
                AdaptiveScaffold(
                    items(),
                    "songs",
                    {},
                    header = { ScreenHeader("Songs") },
                    floatingButton = { FloatingActionButton(vectorResource(IconsRes.drawable.ic_add), "Add", {}) },
                    railHeader = { Text("ChurchPresenter") },
                ) { Box(Modifier.fillMaxSize()) }
            }
        }
    }

    private companion object {
        val TALL = DpSize(360.dp, 480.dp)
        val PHONE_WINDOW = DpSize(360.dp, 640.dp)
        val TABLET = DpSize(700.dp, 480.dp)
        val WIDE = DpSize(960.dp, 480.dp)
    }
}
