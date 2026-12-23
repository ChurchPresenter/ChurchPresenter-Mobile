package com.church.presenter.churchpresentermobile.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.church.presenter.churchpresentermobile.AppOverlay
import com.church.presenter.churchpresentermobile.LibraryEditor
import com.church.presenter.churchpresentermobile.ScheduleDestination
import com.church.presenter.churchpresentermobile.ScreenLocation
import com.church.presenter.churchpresentermobile.TabNavigationHandler
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.BibleBook
import com.church.presenter.churchpresentermobile.model.MoreDestination
import com.church.presenter.churchpresentermobile.model.ScheduleItem
import com.church.presenter.churchpresentermobile.settledMoreDestination
import com.church.presenter.churchpresentermobile.settledTab
import com.church.presenter.churchpresentermobile.startTab
import com.church.presenter.churchpresentermobile.tapReturnsToMoreLauncher
import com.church.presenter.churchpresentermobile.ui.SettingsSection
import com.church.presenter.churchpresentermobile.ui.SetupStep
import com.church.presenter.churchpresentermobile.ui.bibles.BiblesPage

/** What a Library editor is open on: the item with [id], or a new one when that is null. */
internal data class EditorTarget(val id: String?)

/**
 * Where the operator is: the tab, what is open inside it and what is drawn over it.
 *
 * The rules are plain functions in `AppNavigationRules.kt`; this holds the answers and applies them.
 *
 * @param tab the selected tab, remembered by the caller so it survives the app being restored.
 */
internal class AppNavigation(tab: MutableState<AppTab>) {
    var selectedTab by tab
        private set

    /** The tool open inside More, or null for its launcher. */
    var moreDestination by mutableStateOf<MoreDestination?>(null)

    // What the Songs and Bible tabs report about themselves, for the header over them.
    var song by mutableStateOf<OpenSong?>(null)
    var bibleBook by mutableStateOf<BibleBook?>(null)
    var bibleChapter by mutableStateOf<Int?>(null)
    var songBack by mutableStateOf<(() -> Unit)?>(null)
    var bibleBack by mutableStateOf<(() -> Unit)?>(null)

    var songEditor by mutableStateOf<EditorTarget?>(null)
    var announcementEditor by mutableStateOf<EditorTarget?>(null)

    // Over the tabs.
    var showsSettings by mutableStateOf(false)
        private set

    /** The page Settings opens on, when something asked for one. */
    var settingsSection by mutableStateOf<SettingsSection?>(null)
        private set
    var biblesPage by mutableStateOf<BiblesPage?>(null)

    /** The contact form over the app, opened from Settings. */
    var showsContact by mutableStateOf(false)

    /** What a tap in the schedule drawer asked each screen to open. */
    val pending = PendingContent()

    val inSongDetail: Boolean get() = selectedTab == AppTab.SONGS && song != null
    val inBibleDetail: Boolean get() = selectedTab == AppTab.BIBLE && bibleBook != null
    val inMoreDetail: Boolean get() = selectedTab == AppTab.MORE && moreDestination != null

    /** A swipe between tabs would leave the detail open behind the operator's back. */
    val inDetail: Boolean get() = inSongDetail || inBibleDetail || inMoreDetail

    /** The editor that has replaced the Library list, or stands beside it. */
    val libraryEditor: LibraryEditor?
        get() = when {
            songEditor != null -> LibraryEditor.SONG
            announcementEditor != null -> LibraryEditor.ANNOUNCEMENT
            else -> null
        }

    /** On either strip: tapping More again backs out of the tool it has open. */
    fun tapTab(tab: AppTab) {
        if (tapReturnsToMoreLauncher(tab, selectedTab)) moreDestination = null
        selectedTab = tab
    }

    /** Goes to [tab] without touching what is open inside it. */
    fun goTo(tab: AppTab) {
        selectedTab = tab
    }

    fun openTool(destination: MoreDestination) {
        selectedTab = AppTab.MORE
        moreDestination = destination
    }

    fun openSettings(section: SettingsSection? = null) {
        // A link scanned with Settings already open must not move the operator off their page.
        if (section != null) settingsSection = section
        showsSettings = true
    }

    fun closeSettings() {
        showsSettings = false
        settingsSection = null
    }

    /** Back to Settings, the one place the form is opened from. */
    fun closeContact() {
        showsContact = false
        openSettings()
    }

    /** Applies a tap in the schedule drawer. One with nowhere to go leaves the tab as it is. */
    fun open(destination: ScheduleDestination) {
        // Otherwise the destination would open under the previous song's or book's header.
        song = null
        bibleBook = null
        bibleChapter = null
        destination.tab?.let { selectedTab = it }
        destination.moreDestination?.let { moreDestination = it }
        pending.take(destination)
    }

    /** Leaves whatever the mode or the window no longer offers. */
    fun settle(mode: AppMode, tablet: Boolean) {
        selectedTab = settledTab(selectedTab, AppTab.forMode(mode))
        moreDestination = settledMoreDestination(moreDestination, mode, tablet = tablet)
    }

    /** What the "Pages and screens" report is told, worked out from everything above at once. */
    fun location(gate: SetupStep?, canvasOpen: Boolean, drawerOpen: Boolean) = ScreenLocation(
        gate = gate,
        overlay = when {
            showsContact -> AppOverlay.CONTACT
            biblesPage != null -> AppOverlay.BIBLES
            showsSettings -> AppOverlay.SETTINGS
            canvasOpen -> AppOverlay.CANVAS
            drawerOpen -> AppOverlay.SCHEDULE_DRAWER
            else -> null
        },
        tab = selectedTab,
        moreDestination = moreDestination,
        inSongDetail = inSongDetail,
        bibleHasBook = bibleBook != null,
        bibleHasChapter = bibleChapter != null,
        libraryEditor = libraryEditor,
    )
}

/** The song open in the Songs tab, as its header names it. */
internal data class OpenSong(val title: String, val bookName: String?)

/**
 * What a schedule row asked a screen to open, kept until that screen has taken it.
 *
 * Each kind is separate: a screen that takes its own must not clear what another still has waiting.
 */
internal class PendingContent {
    var songTitle by mutableStateOf<String?>(null)
        private set
    var songBook by mutableStateOf<String?>(null)
        private set
    var bibleBookName by mutableStateOf<String?>(null)
        private set
    var bibleChapter by mutableStateOf<Int?>(null)
        private set
    var bibleVerses by mutableStateOf<Set<Int>>(emptySet())
        private set
    var pictureFolderId by mutableStateOf<String?>(null)
        private set
    var pictureImageIndex by mutableStateOf<Int?>(null)
        private set
    var presentationId by mutableStateOf<String?>(null)
    var mediaUrl by mutableStateOf<String?>(null)
    var localVideoId by mutableStateOf<String?>(null)
    var localPhotoId by mutableStateOf<String?>(null)
    var webUrl by mutableStateOf<String?>(null)
    var announcement by mutableStateOf<ScheduleItem?>(null)
    var dictionaryQuery by mutableStateOf<String?>(null)

    fun take(destination: ScheduleDestination) {
        when (destination.tab) {
            AppTab.SONGS -> {
                songTitle = destination.songTitle
                songBook = destination.songBook
            }
            AppTab.BIBLE -> {
                bibleBookName = destination.bibleBookName
                bibleChapter = destination.bibleChapter
                bibleVerses = destination.bibleVerses
            }
            AppTab.PRESENTATION -> presentationId = destination.presentationId
            AppTab.MEDIA -> {
                mediaUrl = destination.mediaUrl
                localVideoId = destination.localVideoId
            }
            AppTab.MORE -> takeForTool(destination)
            else -> Unit
        }
    }

    private fun takeForTool(destination: ScheduleDestination) {
        when (destination.moreDestination) {
            MoreDestination.PICTURES -> {
                pictureFolderId = destination.pictureFolderId
                pictureImageIndex = destination.pictureImageIndex
                localPhotoId = destination.localPhotoId
            }
            MoreDestination.ANNOUNCEMENTS -> announcement = destination.announcement
            MoreDestination.WEB -> webUrl = destination.webUrl
            MoreDestination.DICTIONARY -> dictionaryQuery = destination.dictionaryQuery
            else -> Unit
        }
    }

    fun songTaken() {
        songTitle = null
        songBook = null
    }

    fun bibleTaken() {
        bibleBookName = null
        bibleChapter = null
        bibleVerses = emptySet()
    }

    fun pictureTaken() {
        pictureFolderId = null
        pictureImageIndex = null
    }
}

/** Opens on the tab a shortcut asked for, so the pager starts on the right page. */
@Composable
internal fun rememberAppNavigation(tabs: List<AppTab>): AppNavigation {
    val firstTab = startTab(TabNavigationHandler.requestedTab.value, tabs)
    val tab = rememberSaveable { mutableStateOf(firstTab) }
    return remember(tab) { AppNavigation(tab) }
}
