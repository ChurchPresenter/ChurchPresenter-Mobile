package com.church.presenter.churchpresentermobile.ui

import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_calendar_month_outlined
import com.church.presenter.churchpresentermobile.icons.ic_campaign_outlined
import com.church.presenter.churchpresentermobile.icons.ic_desktop_windows_outlined
import com.church.presenter.churchpresentermobile.icons.ic_library_music_outlined
import com.church.presenter.churchpresentermobile.icons.ic_menu_book_outlined
import com.church.presenter.churchpresentermobile.icons.ic_more_horiz
import com.church.presenter.churchpresentermobile.icons.ic_music_note_outlined
import com.church.presenter.churchpresentermobile.icons.ic_play_circle_outline_outlined
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.announcements_title
import com.church.presenter.churchpresentermobile.strings.tab_bible
import com.church.presenter.churchpresentermobile.strings.tab_calendar
import com.church.presenter.churchpresentermobile.strings.tab_library
import com.church.presenter.churchpresentermobile.strings.tab_media
import com.church.presenter.churchpresentermobile.strings.tab_more
import com.church.presenter.churchpresentermobile.strings.tab_present
import com.church.presenter.churchpresentermobile.strings.tab_songs
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/** Label and icon for one tab, shared by the bottom strip and the side [NavRail]. */
internal data class TabSpec(val tab: AppTab, val label: StringResource, val icon: DrawableResource)

/**
 * Every tab's label and icon, in declaration order.
 *
 * `internal` rather than private because the side rail draws the same tabs with
 * the same icons — two copies of this list would drift the moment a tab's icon
 * changed, and only one of the two layouts is on screen to notice.
 */
internal val tabSpecs = listOf(
    TabSpec(AppTab.SONGS, Res.string.tab_songs, IconsRes.drawable.ic_music_note_outlined),
    TabSpec(AppTab.BIBLE, Res.string.tab_bible, IconsRes.drawable.ic_menu_book_outlined),
    TabSpec(AppTab.MEDIA, Res.string.tab_media, IconsRes.drawable.ic_play_circle_outline_outlined),
    TabSpec(AppTab.PRESENTATION, Res.string.tab_present, IconsRes.drawable.ic_desktop_windows_outlined),
    TabSpec(AppTab.LIBRARY, Res.string.tab_library, IconsRes.drawable.ic_library_music_outlined),
    TabSpec(AppTab.ANNOUNCEMENTS, Res.string.announcements_title, IconsRes.drawable.ic_campaign_outlined),
    TabSpec(AppTab.CALENDAR, Res.string.tab_calendar, IconsRes.drawable.ic_calendar_month_outlined),
    TabSpec(AppTab.MORE, Res.string.tab_more, IconsRes.drawable.ic_more_horiz),
)
