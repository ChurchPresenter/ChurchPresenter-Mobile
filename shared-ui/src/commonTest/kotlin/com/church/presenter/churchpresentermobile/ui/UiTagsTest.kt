package com.church.presenter.churchpresentermobile.ui

import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.model.MoreDestination
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * The test tags are how every UI test names what it reaches for, so two things
 * must hold: no two controls share a tag, and a per-item tag names *its* item.
 *
 * A collision does not fail anything by itself — `onNodeWithTag` just finds two
 * nodes, or the wrong one — so it is checked here, once, for all of them.
 */
class UiTagsTest {

    /** Every fixed tag. Listed by hand because common code has no reflection. */
    private val fixedTags = listOf(
        UiTags.SONGS_SEARCH,
        UiTags.SONGS_ERROR,
        UiTags.SONGS_RETRY,
        UiTags.SONGS_BOOK_FILTER,
        UiTags.SONGS_COUNT,
        UiTags.SONGS_EMPTY_NO_MATCH,
        UiTags.SONGS_EMPTY_NO_SONGS,
        UiTags.SONGS_EMPTY_LOCAL_LIBRARY,
        UiTags.FAB_CAST,
        UiTags.FAB_ADD_TO_SCHEDULE,
        UiTags.FAB_SELECT,
        UiTags.FAB_CLEAR_DISPLAY,
        UiTags.FAB_HOLD,
        UiTags.SONG_DETAIL_LOADING,
        UiTags.SONG_DETAIL_ERROR,
        UiTags.SONG_DETAIL_NO_LYRICS,
        UiTags.SONG_DETAIL_PLAIN_TEXT,
        UiTags.SONG_DETAIL_NOTES,
        UiTags.BIBLE_SEARCH,
        UiTags.BIBLE_NO_MATCH,
        UiTags.BIBLE_NO_BOOKS,
        UiTags.BIBLE_CHAPTERS_GRID,
        UiTags.BIBLE_NO_VERSES,
        UiTags.BIBLE_MULTI_SELECT_COUNT,
        UiTags.WEB_URL,
        UiTags.WEB_GO_LIVE,
        UiTags.WEB_CLEAR,
        UiTags.WEB_ADD_TO_SCHEDULE,
        UiTags.WEB_ADD_BOOKMARK,
        UiTags.WEB_NO_BOOKMARKS,
        UiTags.HEADER_MODE,
        UiTags.DRAWER_CLOSE,
        UiTags.DRAWER_COUNT,
        UiTags.DRAWER_EMPTY,
        UiTags.DRAWER_ERROR,
        UiTags.DRAWER_CLEAR,
        UiTags.CERT_DONE,
        UiTags.CERT_SKIP,
        UiTags.CERT_SKIP_TOP,
        UiTags.CERT_FINGERPRINT,
        UiTags.CERT_NO_FINGERPRINT,
        UiTags.CONNECT_HOST,
        UiTags.CONNECT_PORT,
        UiTags.CONNECT_API_KEY,
        UiTags.CONNECT_APPLY,
        UiTags.CONNECT_DONE,
        UiTags.CONNECT_SKIP,
        UiTags.CONNECT_SKIP_TOP,
        UiTags.CONNECT_NO_CAMERA,
        UiTags.CONNECT_CONNECTED,
        UiTags.CONTACT_NAME,
        UiTags.CONTACT_EMAIL,
        UiTags.CONTACT_MESSAGE,
        UiTags.CONTACT_SEND,
        UiTags.CONTACT_OPEN_BROWSER,
        UiTags.CONTACT_SENT,
        UiTags.CONTACT_ERROR,
        UiTags.STATUS_LOADING,
        UiTags.STATUS_ERROR,
        UiTags.STATUS_ALL_GOOD,
        UiTags.STATUS_WARNINGS,
        UiTags.STATUS_RETRY,
        UiTags.STATUS_CONTINUE,
        UiTags.STATUS_OPEN_SETTINGS,
        UiTags.ANNOUNCE_TEXT,
        UiTags.ANNOUNCE_GO_LIVE,
        UiTags.ANNOUNCE_CLEAR,
        UiTags.ANNOUNCE_ADD_TO_SCHEDULE,
        UiTags.ANNOUNCE_SAVE,
        UiTags.ANNOUNCE_NO_SAVED,
        UiTags.ANNOUNCE_COUNTDOWN_FIELDS,
        UiTags.ANNOUNCE_UNTIL_FIELDS,
        UiTags.MEDIA_URL,
        UiTags.MEDIA_GO_LIVE,
        UiTags.MEDIA_CLEAR,
        UiTags.MEDIA_ADD_TO_SCHEDULE,
        UiTags.MEDIA_PLAY_PAUSE,
        UiTags.MEDIA_STOP,
        UiTags.MEDIA_BACK_10,
        UiTags.MEDIA_FORWARD_10,
        UiTags.MEDIA_MUTE,
        UiTags.MEDIA_VOLUME,
        UiTags.MEDIA_UPLOAD,
        UiTags.ADDRESS_HOST,
        UiTags.ADDRESS_PORT,
        UiTags.ADDRESS_API_KEY,
        UiTags.ADDRESS_REVEAL_KEY,
        UiTags.ADDRESS_HINT,
        UiTags.DICT_SEARCH,
        UiTags.DICT_LOADING,
        UiTags.DICT_ERROR,
        UiTags.DICT_EMPTY,
        UiTags.DICT_REF_BOOK,
        UiTags.DICT_REF_CHAPTER,
        UiTags.DICT_REF_VERSE,
        UiTags.DICT_REF_CLEAR,
        UiTags.DICT_SHEET,
        UiTags.DICT_SHEET_PROJECT,
        UiTags.DICT_SHEET_ADD_TO_SCHEDULE,
        UiTags.DICT_SHEET_LANGUAGE,
        UiTags.DICT_SHEET_TRANSLITERATION,
        UiTags.DICT_SHEET_PRONUNCIATION,
        UiTags.DICT_SHEET_OCCURRENCES,
        UiTags.DICT_SHEET_DEFINITION,
        UiTags.DICT_SHEET_KJV_USAGE,
        UiTags.DICT_SHEET_APPEARS_IN,
        UiTags.DICT_SHEET_APPEARS_LOADING,
        UiTags.DICT_SHEET_APPEARS_COUNT,
        UiTags.MORE_SCREEN,
        UiTags.PICTURES_ERROR,
        UiTags.PICTURES_RETRY,
        UiTags.PICTURES_EMPTY,
        UiTags.PICTURES_FOLDER,
        UiTags.PICTURES_PICK,
        UiTags.PICTURES_PICK_BLOCKED,
        UiTags.PICTURES_UPLOADING,
        UiTags.PRESENTATION_ERROR,
        UiTags.PRESENTATION_RETRY,
        UiTags.PRESENTATION_EMPTY,
        UiTags.PRESENTATION_UPLOAD,
        UiTags.PRESENTATION_UPLOAD_BLOCKED,
        UiTags.PRESENTATION_UPLOADING,
        UiTags.QA_LOADING,
        UiTags.QA_ERROR,
        UiTags.QA_RETRY,
        UiTags.QA_EMPTY_INCOMING,
        UiTags.QA_EMPTY_FINISHED,
        UiTags.QA_ADD,
        UiTags.HEADER_BACK,
        UiTags.HEADER_MENU,
        UiTags.HEADER_SETTINGS,
        UiTags.NAV_RAIL_BRAND,
        UiTags.MORE_RATE,
        UiTags.QA_ADD_TEXT,
        UiTags.QA_ADD_NAME,
        UiTags.QA_ADD_CONFIRM,
        UiTags.QA_ADD_CANCEL,
        UiTags.QA_EDIT_TEXT,
        UiTags.QA_EDIT_SAVE,
        UiTags.QA_EDIT_CANCEL,
        UiTags.QA_EDIT_DELETE,
        UiTags.QA_EDIT_COUNTER,
        UiTags.QA_EDIT_SUBMITTER,
        UiTags.SETTINGS_CANCEL,
        UiTags.SETTINGS_BACK,
        UiTags.SETTINGS_CONNECTION,
        UiTags.SETTINGS_SAVE,
        UiTags.SETTINGS_ACTIVE_URL,
        UiTags.SETTINGS_RESET,
        UiTags.SETTINGS_HOST,
        UiTags.SETTINGS_PORT,
        UiTags.SETTINGS_API_KEY,
        UiTags.SETTINGS_DEVICE_NAME,
        UiTags.SETTINGS_DISPLAY_NAME,
        UiTags.SETTINGS_CHECK_STATUS,
        UiTags.SETTINGS_CONTACT,
        UiTags.CONTACT_OVERLAY,
        UiTags.SETTINGS_TELEMETRY,
        UiTags.SETTINGS_DRAFT_URL,
        UiTags.SETTINGS_SERVER_SECTION,
        UiTags.SETTINGS_COMPUTER_SECTION,
        UiTags.SETTINGS_MODE_SECTION,
        UiTags.SETTINGS_DISPLAY_SECTION,
        UiTags.SETTINGS_TVS_SECTION,
        UiTags.TOAST_HOST,
        UiTags.SETTINGS_TEST_ERROR,
        UiTags.SETTINGS_TEST_ERROR_SENT,
        UiTags.MODE_CONTINUE,
        UiTags.MODE_SWITCH_CONFIRM,
        UiTags.MODE_SWITCH_CANCEL,
        UiTags.STATUS_DIALOG_CLOSE,
        UiTags.STATUS_DIALOG_RECHECK,
        UiTags.STATUS_DIALOG_LOADING,
        UiTags.STATUS_DIALOG_ERROR,
        UiTags.STATUS_DIALOG_UNAUTHORIZED,
        UiTags.STATUS_DIALOG_NOT_CHURCHPRESENTER,
        UiTags.STATUS_DIALOG_CONNECTED,
        UiTags.STATUS_DIALOG_PERMISSIONS,
        UiTags.STATUS_DIALOG_BIBLES,
        UiTags.STATUS_DIALOG_SONGBOOKS,
        UiTags.STATUS_DIALOG_WARNINGS,
        UiTags.STATUS_DIALOG_SERVER_VERSION,
        UiTags.ANNOUNCE_PREVIEW,
        UiTags.ANNOUNCE_TIMER_DESC,
        UiTags.ANNOUNCE_FONT_SIZE,
        UiTags.ANNOUNCE_ANIMATION,
        UiTags.ANNOUNCE_DURATION,
        UiTags.ANNOUNCE_HOURS,
        UiTags.ANNOUNCE_MINUTES,
        UiTags.ANNOUNCE_SECONDS,
        UiTags.ANNOUNCE_TARGET_HOUR,
        UiTags.ANNOUNCE_TARGET_MINUTE,
        UiTags.COLOR_PICKER,
        UiTags.MEDIA_TITLE,
        UiTags.MEDIA_SUBTITLE,
        UiTags.MEDIA_WILL_SEND,
        UiTags.MEDIA_POSITION,
        UiTags.MEDIA_DURATION,
        UiTags.MEDIA_ON_SCREEN,
        UiTags.MEDIA_SEEK,
        UiTags.SETTINGS_LEARN_SECTION,
        UiTags.LEARN_TAB_TUTORIALS,
        UiTags.LEARN_TAB_BLOG,
        UiTags.LEARN_ALL_VIDEOS,
        UiTags.LEARN_ALL_POSTS,
        UiTags.LEARN_FAILED,
        UiTags.LEARN_RETRY,
        UiTags.LEARN_LOAD_MORE,
        UiTags.LEARN_NOTE,
    )

    /**
     * One function per family of per-item tags, each turning a distinguishing
     * value into a tag. Calling it with two values must give two tags, each
     * carrying its value.
     */
    private val stringFamilies: Map<String, (String) -> String> = mapOf(
        "songCard" to { v -> UiTags.songCard(v, "Hymns") },
        "songCard book" to { v -> UiTags.songCard("42", v) },
        "bookOption" to { v -> UiTags.bookOption(v) },
        "bibleBook" to UiTags::bibleBook,
        "bookmark" to UiTags::bookmark,
        "bookmarkDelete" to UiTags::bookmarkDelete,
        "bookmarkLive" to UiTags::bookmarkLive,
        "contactType" to UiTags::contactType,
        "announceType" to UiTags::announceType,
        "savedAnnouncement" to UiTags::savedAnnouncement,
        "savedAnnouncementDelete" to UiTags::savedAnnouncementDelete,
        "dictEntry" to UiTags::dictEntry,
        "dictEntryUses" to UiTags::dictEntryUses,
        "dictAppearsVerse" to UiTags::dictAppearsVerse,
        "refOption dropdown" to { v -> UiTags.refOption(v, 0) },
        "presentationHeader" to UiTags::presentationHeader,
        "presentationSlide" to { v -> UiTags.presentationSlide(v, 0) },
        "qaCard" to UiTags::qaCard,
        "qaEdit" to UiTags::qaEdit,
        "qaDelete" to UiTags::qaDelete,
        "qaDeny" to UiTags::qaDeny,
        "qaApprove" to UiTags::qaApprove,
        "qaGoLive" to UiTags::qaGoLive,
        "qaStop" to UiTags::qaStop,
        "qaVotes" to UiTags::qaVotes,
        "qaBadge id" to { v -> UiTags.qaBadge(v, "live") },
        "qaBadge kind" to { v -> UiTags.qaBadge("q1", v) },
        "settingsSection" to UiTags::settingsSection,
        "announceSwatch group" to { v -> UiTags.announceSwatch(v, "FF0000") },
        "announceSwatch hex" to { v -> UiTags.announceSwatch("text", v) },
        "announceCustomSwatch" to UiTags::announceCustomSwatch,
        "announceAnimation" to UiTags::announceAnimation,
        "learnVideo" to UiTags::learnVideo,
        "learnPost" to UiTags::learnPost,
        "learnCategory" to { v -> UiTags.learnCategory(v) },
    )

    private val intFamilies: Map<String, (Int) -> String> = mapOf(
        "verseCue" to UiTags::verseCue,
        "verseCard" to UiTags::verseCard,
        "verseLivePill" to UiTags::verseLivePill,
        "bibleChapter" to UiTags::bibleChapter,
        "bibleVerse" to UiTags::bibleVerse,
        "bibleVerseHalf index" to { i -> UiTags.bibleVerseHalf(i, 0) },
        "bibleVerseHalf half" to { i -> UiTags.bibleVerseHalf(0, i) },
        "orderRow" to UiTags::orderRow,
        "orderMoveUp" to UiTags::orderMoveUp,
        "orderMoveDown" to UiTags::orderMoveDown,
        "orderRemove" to UiTags::orderRemove,
        "scheduleRow" to UiTags::scheduleRow,
        "scheduleRowLive" to UiTags::scheduleRowLive,
        "dictFilter" to UiTags::dictFilter,
        "refOption index" to { i -> UiTags.refOption(UiTags.DICT_REF_BOOK, i) },
        "pictureCell" to UiTags::pictureCell,
        "presentationSlide index" to { i -> UiTags.presentationSlide("deck", i) },
        "qaTab" to UiTags::qaTab,
        "settingsTheme" to UiTags::settingsTheme,
        "settingsMode" to UiTags::settingsMode,
        "mediaSource" to UiTags::mediaSource,
    )

    /** Every tag an enum entry gets: a tab, a More row, a mode card. */
    private val enumTags: List<String> =
        AppTab.entries.map(UiTags::tab) +
            MoreDestination.entries.map(UiTags::moreRow) +
            AppMode.entries.map(UiTags::modeCard)

    private fun duplicatesIn(tags: List<String>): Set<String> =
        tags.groupingBy { it }.eachCount().filterValues { it > 1 }.keys

    @Test
    fun `no two fixed tags are the same`() {
        assertEquals(emptySet(), duplicatesIn(fixedTags))
    }

    @Test
    fun `a per-item tag carries the value that names its item`() {
        stringFamilies.forEach { (family, tag) ->
            assertTrue("song-7" in tag("song-7"), "$family dropped its argument: ${tag("song-7")}")
        }
        intFamilies.forEach { (family, tag) ->
            assertTrue(":7" in tag(7), "$family dropped its argument: ${tag(7)}")
        }
    }

    @Test
    fun `two items never share a tag`() {
        stringFamilies.forEach { (family, tag) ->
            assertNotEquals(tag("first"), tag("second"), family)
        }
        intFamilies.forEach { (family, tag) ->
            assertNotEquals(tag(1), tag(2), family)
        }
    }

    @Test
    fun `every enum entry gets a tag of its own`() {
        assertEquals(emptySet(), duplicatesIn(enumTags))
        assertEquals("tab:songs", UiTags.tab(AppTab.SONGS))
        assertEquals("more:row:canvas", UiTags.moreRow(MoreDestination.CANVAS))
        assertEquals("modePicker:standalone", UiTags.modeCard(AppMode.STANDALONE))
    }

    @Test
    fun `no per-item tag lands on a fixed tag or another family's`() {
        // The families share prefixes on purpose (a bookmark and its delete
        // button), so the risk is one family's tag reading as another's.
        val all = fixedTags + enumTags +
            stringFamilies.values.map { it("x1") }.distinct() +
            intFamilies.values.map { it(3) }.distinct()
        assertEquals(emptySet(), duplicatesIn(all))
    }

    @Test
    fun `the all entry is the null one — and no real book can be confused with it by default`() {
        assertEquals("songs:book:all", UiTags.bookOption(null))
        assertEquals("learn:category:all", UiTags.learnCategory(null))
        assertNotEquals(UiTags.bookOption(null), UiTags.bookOption("Hymns"))
        assertNotEquals(UiTags.learnCategory(null), UiTags.learnCategory("tips"))
    }

    @Test
    fun `a song with no songbook still gets a tag — apart from one in a book`() {
        assertEquals("songs:card:42:", UiTags.songCard("42", null))
        assertNotEquals(UiTags.songCard("42", null), UiTags.songCard("42", "Hymns"))
    }

    @Test
    fun `a settings section is tagged by its name in any case`() {
        assertEquals(UiTags.settingsSection("server"), UiTags.settingsSection("SERVER"))
        assertEquals("settings:section:server", UiTags.settingsSection("Server"))
    }

    @Test
    fun `a dropdown option is tagged under its own dropdown`() {
        assertEquals("${UiTags.DICT_REF_CHAPTER}:option:2", UiTags.refOption(UiTags.DICT_REF_CHAPTER, 2))
        assertNotEquals(
            UiTags.refOption(UiTags.DICT_REF_BOOK, 2),
            UiTags.refOption(UiTags.DICT_REF_VERSE, 2),
        )
    }

    @Test
    fun `a slide is tagged by its deck and its place in it`() {
        assertEquals("presentation:slide:deck:3", UiTags.presentationSlide("deck", 3))
        assertEquals("bible:verse:4:half:1", UiTags.bibleVerseHalf(4, 1))
        assertEquals("qa:card:q1:badge:live", UiTags.qaBadge("q1", "live"))
    }
}
