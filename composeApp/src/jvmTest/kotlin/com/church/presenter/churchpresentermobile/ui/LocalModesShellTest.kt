package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import com.church.presenter.churchpresentermobile.App
import com.church.presenter.churchpresentermobile.TabNavigationHandler
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppModeHolder
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.library.LibraryTags
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The app shell in the two modes without a desktop, and the Library tab as the app wires it.
 *
 * The Library's screens are `:song-library`'s, with two holes the shell fills: the slide preview in the
 * song editor and the address form in the copy sheet. Only here are the real ones in place. The store
 * behind it is in memory on this JVM, so nothing written here outlives the test.
 */
@OptIn(ExperimentalTestApi::class)
class LocalModesShellTest {

    private val settings = AppSettings(InMemorySettingsStorage()).apply {
        isModeChosen = true
        isConnectSetupDone = true
        host = "127.0.0.1"
        port = 1
    }

    @AfterTest
    fun leaveNoModeBehind() {
        AppModeHolder.resetForTest()
        TabNavigationHandler.consume()
    }

    private fun onPhone(test: ComposeUiTest.() -> Unit) =
        runDesktopComposeUiTest(width = 393, height = 852) { test() }

    private fun onTablet(test: ComposeUiTest.() -> Unit) =
        runDesktopComposeUiTest(width = 1366, height = 900) { test() }

    /** The app, put in [mode] once it has read its settings, which cannot say standalone on a JVM. */
    private fun ComposeUiTest.showApp(mode: AppMode = AppMode.STANDALONE) {
        setContent {
            CompositionLocalProvider(LocalSplashShown provides false) {
                App(appSettings = settings, onLaunchPing = {})
            }
        }
        AppModeHolder.setForTest(mode)
        val ready = if (mode == AppMode.CALENDAR) UiTags.HEADER_SETTINGS else UiTags.tab(AppTab.MORE)
        awaitThat { exists(ready) }
    }

    private fun ComposeUiTest.open(tab: AppTab, landmark: String) {
        click(UiTags.tab(tab))
        awaitThat { exists(landmark) }
    }

    @Test
    fun everyStandaloneTabOpensOnAPhone() = onPhone {
        showApp()

        AppTab.forMode(AppMode.STANDALONE).forEach { tab ->
            click(UiTags.tab(tab))
            waitForIdle()
            assertTrue(exists(UiTags.tab(tab)), "the strip vanished after opening ${tab.name}")
        }
    }

    @Test
    fun everyStandaloneTabOpensOnATablet() = onTablet {
        showApp()

        AppTab.forMode(AppMode.STANDALONE).forEach { tab ->
            click(UiTags.tab(tab))
            waitForIdle()
            assertTrue(exists(UiTags.NAV_RAIL_BRAND), "the rail vanished after opening ${tab.name}")
        }
    }

    @Test
    fun aSongIsWrittenPreviewedAndSaved() = onPhone {
        showApp()
        open(AppTab.LIBRARY, LibraryTags.ADD)
        click(LibraryTags.ADD)
        click(LibraryTags.ADD_SONG)
        awaitThat { exists(LibraryTags.FIELD_TITLE) }

        type(LibraryTags.FIELD_TITLE, "In Christ Alone")
        type(LibraryTags.verse(0), "My hope is found")
        // Once in the field, once on the slide the app's own output draws.
        onNode(hasScrollAction() and hasTestTag(LibraryTags.EDITOR_LIST))
            .performScrollToNode(hasTestTag(LibraryTags.FIELD_COPYRIGHT))
        awaitThat {
            onAllNodes(hasText("My hope is found", substring = true) and hasSetTextAction().not())
                .fetchSemanticsNodes().isNotEmpty()
        }
        click(LibraryTags.SAVE)

        awaitThat { exists(LibraryTags.SONGS_HEADING) && isShowing("In Christ Alone") }
    }

    @Test
    fun aNoticeIsWrittenBesideTheListOnATablet() = onTablet {
        showApp()
        open(AppTab.LIBRARY, LibraryTags.ADD)
        click(LibraryTags.ADD)
        click(LibraryTags.ADD_NOTICE)
        awaitThat { exists(LibraryTags.FIELD_BODY) }
        assertTrue(exists(LibraryTags.ADD), "the list stays beside the editor")

        type(LibraryTags.FIELD_BODY, "Working bee on Saturday")
        click(LibraryTags.SAVE)

        awaitThat { exists(LibraryTags.NOTICES_HEADING) && !exists(LibraryTags.FIELD_BODY) }
    }

    @Test
    fun theCopySheetsAddressIsTheAppsAddress() = onPhone {
        showApp()
        open(AppTab.LIBRARY, LibraryTags.SYNC_CHIP)
        click(LibraryTags.SYNC_CHIP)
        awaitThat { exists(UiTags.ADDRESS_HOST) }

        type(UiTags.ADDRESS_HOST, "192.168.1.50")

        awaitThat { settings.host == "192.168.1.50" }
    }

    @Test
    fun everyStandaloneToolBehindMoreOpensAndComesBack() = onPhone {
        showApp()
        open(AppTab.MORE, UiTags.moreRow(MoreDestination.CONTACT))
        val offered = MoreDestination.entries.filter { exists(UiTags.moreRow(it)) }
        assertTrue(MoreDestination.REPORT in offered, "standalone has the CCLI report")

        offered.forEach { destination ->
            click(UiTags.moreRow(destination))
            awaitThat { !exists(UiTags.moreRow(destination)) }
            click(UiTags.tab(AppTab.MORE))
            awaitThat { exists(UiTags.moreRow(destination)) }
        }
    }

    @Test
    fun theDrawerHoldsThisDevicesOwnRunningOrder() = onPhone {
        showApp()
        open(AppTab.LIBRARY, LibraryTags.ADD)

        click(UiTags.HEADER_MENU)

        awaitThat { exists(UiTags.DRAWER_EMPTY) }
        click(UiTags.DRAWER_CLOSE)
        waitForIdle()
        assertTrue(exists(LibraryTags.ADD))
    }

    @Test
    fun aShortcutOpensItsTabOnce() = onPhone {
        showApp()

        TabNavigationHandler.navigateTo(AppTab.LIBRARY)

        awaitThat { exists(LibraryTags.ADD) }
        assertEquals(null, TabNavigationHandler.requestedTab.value)
    }

    @Test
    fun settingsOpenFromTheGearAndClose() = onPhone {
        showApp()
        open(AppTab.LIBRARY, LibraryTags.ADD)

        click(UiTags.HEADER_SETTINGS)
        awaitThat { exists(UiTags.SETTINGS_CANCEL) }
        click(UiTags.SETTINGS_CANCEL)

        awaitThat { !exists(UiTags.SETTINGS_CANCEL) && exists(LibraryTags.ADD) }
    }

    @Test
    fun calendarModeIsTheCalendarWithTheGear() = onTablet {
        showApp(AppMode.CALENDAR)

        assertFalse(exists(UiTags.tab(AppTab.MORE)), "one screen needs no tab strip")
        assertFalse(exists(UiTags.HEADER_MENU), "and has no drawer")
        click(UiTags.HEADER_SETTINGS)

        awaitThat { exists(UiTags.SETTINGS_CANCEL) }
    }
}
