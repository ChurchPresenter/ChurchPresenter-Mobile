package com.church.presenter.churchpresentermobile.ui.library

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.UiTags
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.type
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The copy sheet with the address form the app puts in it.
 *
 * The sheet is :song-library's and the form is :setup's, so only the app can check them together:
 * what is typed here is the address every copy goes to.
 */
@OptIn(ExperimentalTestApi::class)
class SyncSheetAddressTest {

    private fun settings() = AppSettings(InMemorySettingsStorage())

    @Test
    fun theSheetOpensOnTheAddress() = runComposeUiTest {
        showLibrary(libraryOf(songs = listOf(amazingGrace())))

        click(LibraryTags.SYNC_CHIP)

        awaitThat { exists(UiTags.ADDRESS_HOST) }
    }

    @Test
    fun theSheetOffersAPortAlongsideTheHost() = runComposeUiTest {
        showLibrary(libraryOf(songs = listOf(amazingGrace())))

        click(LibraryTags.SYNC_CHIP)

        awaitThat { exists(UiTags.ADDRESS_PORT) }
    }

    @Test
    fun theAddressIsRememberedAsItIsTyped() = runComposeUiTest {
        val settings = settings()
        showLibrary(libraryOf(songs = listOf(amazingGrace())), settings = settings)
        click(LibraryTags.SYNC_CHIP)
        awaitThat { exists(UiTags.ADDRESS_HOST) }

        type(UiTags.ADDRESS_HOST, "192.168.1.50")

        awaitThat { settings.host == "192.168.1.50" }
    }

    @Test
    fun thePortIsRememberedAsItIsTyped() = runComposeUiTest {
        val settings = settings()
        showLibrary(libraryOf(songs = listOf(amazingGrace())), settings = settings)
        click(LibraryTags.SYNC_CHIP)
        awaitThat { exists(UiTags.ADDRESS_PORT) }

        type(UiTags.ADDRESS_PORT, "9000")

        awaitThat { settings.port == 9000 }
    }

    @Test
    fun anAddressAlreadySetIsShownRatherThanBlank() = runComposeUiTest {
        val settings = settings()
        settings.host = "192.168.1.50"
        showLibrary(libraryOf(songs = listOf(amazingGrace())), settings = settings)

        click(LibraryTags.SYNC_CHIP)

        awaitThat { isShowing("192.168.1.50") }
    }

    @Test
    fun aNonsenseHostIsRefusedRatherThanStored() = runComposeUiTest {
        // Saving "my computer" as a host makes every later copy fail with a
        // network error that says nothing about the cause.
        val settings = settings()
        settings.host = "192.168.1.50"
        showLibrary(libraryOf(songs = listOf(amazingGrace())), settings = settings)
        click(LibraryTags.SYNC_CHIP)
        awaitThat { exists(UiTags.ADDRESS_HOST) }

        type(UiTags.ADDRESS_HOST, "not a host")

        awaitThat { settings.host == "192.168.1.50" }
    }

    @Test
    fun aNonsensePortIsRefusedRatherThanStored() = runComposeUiTest {
        val settings = settings()
        settings.port = 8765
        showLibrary(libraryOf(songs = listOf(amazingGrace())), settings = settings)
        click(LibraryTags.SYNC_CHIP)
        awaitThat { exists(UiTags.ADDRESS_PORT) }

        type(UiTags.ADDRESS_PORT, "99999")

        awaitThat { settings.port == 8765 }
    }

    @Test
    fun theAddressBlockSitsAboveBothHalves() = runComposeUiTest {
        showLibrary(libraryOf(songs = listOf(amazingGrace())))
        click(LibraryTags.SYNC_CHIP)
        awaitThat { exists(UiTags.ADDRESS_HOST) }

        click(LibraryTags.syncSection(1))

        awaitThat { exists(UiTags.ADDRESS_HOST) }
    }

    @Test
    fun anAddressTypedOnOneHalfSurvivesTheSwitch() = runComposeUiTest {
        val settings = settings()
        showLibrary(libraryOf(songs = listOf(amazingGrace())), settings = settings)
        click(LibraryTags.SYNC_CHIP)
        awaitThat { exists(UiTags.ADDRESS_HOST) }
        type(UiTags.ADDRESS_HOST, "192.168.1.50")

        click(LibraryTags.syncSection(1))

        awaitThat { isShowing("192.168.1.50") }
    }

    @Test
    fun theApiKeyIsOfferedOnlyWhenItIsNeeded() = runComposeUiTest {
        // Most churches run without one; the field appears when a key is saved
        // or when a copy comes back 401.
        showLibrary(libraryOf(songs = listOf(amazingGrace())))
        click(LibraryTags.SYNC_CHIP)
        awaitThat { exists(LibraryTags.SYNC_BUTTON) }

        assertFalse(exists(UiTags.ADDRESS_API_KEY))
        assertTrue(exists(UiTags.ADDRESS_REVEAL_KEY))
    }

    @Test
    fun theApiKeyFieldCanBeAskedFor() = runComposeUiTest {
        showLibrary(libraryOf(songs = listOf(amazingGrace())))
        click(LibraryTags.SYNC_CHIP)
        awaitThat { exists(LibraryTags.SYNC_BUTTON) }

        click(UiTags.ADDRESS_REVEAL_KEY)

        awaitThat { exists(UiTags.ADDRESS_API_KEY) }
    }
}
