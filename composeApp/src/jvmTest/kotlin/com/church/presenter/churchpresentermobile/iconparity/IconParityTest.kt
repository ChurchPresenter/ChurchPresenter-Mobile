package com.church.presenter.churchpresentermobile.iconparity

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.icons.IconsRes
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test
import kotlin.test.assertEquals
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.outlined.ArrowBackIos
import androidx.compose.material.icons.automirrored.outlined.ArrowRightAlt
import androidx.compose.material.icons.automirrored.outlined.Comment
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Copyright
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DesktopAccessDisabled
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.HideSource
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BorderColor
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.CastConnected
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ChangeHistory
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Commit
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.CropDin
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatStrikethrough
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Hexagon
import androidx.compose.material.icons.outlined.HighlightAlt
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.outlined.KeyboardDoubleArrowRight
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PanoramaFishEye
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Polyline
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Slideshow
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Widgets
import com.church.presenter.churchpresentermobile.icons.ic_add
import com.church.presenter.churchpresentermobile.icons.ic_add_outlined
import com.church.presenter.churchpresentermobile.icons.ic_add_photo_alternate
import com.church.presenter.churchpresentermobile.icons.ic_arrow_back
import com.church.presenter.churchpresentermobile.icons.ic_arrow_back_ios_outlined
import com.church.presenter.churchpresentermobile.icons.ic_arrow_downward
import com.church.presenter.churchpresentermobile.icons.ic_arrow_drop_down
import com.church.presenter.churchpresentermobile.icons.ic_arrow_forward
import com.church.presenter.churchpresentermobile.icons.ic_arrow_right_alt_outlined
import com.church.presenter.churchpresentermobile.icons.ic_arrow_upward
import com.church.presenter.churchpresentermobile.icons.ic_bar_chart_outlined
import com.church.presenter.churchpresentermobile.icons.ic_block
import com.church.presenter.churchpresentermobile.icons.ic_bolt_outlined
import com.church.presenter.churchpresentermobile.icons.ic_border_color_outlined
import com.church.presenter.churchpresentermobile.icons.ic_brush_outlined
import com.church.presenter.churchpresentermobile.icons.ic_calendar_month
import com.church.presenter.churchpresentermobile.icons.ic_calendar_month_outlined
import com.church.presenter.churchpresentermobile.icons.ic_call_split
import com.church.presenter.churchpresentermobile.icons.ic_camera_alt_outlined
import com.church.presenter.churchpresentermobile.icons.ic_campaign
import com.church.presenter.churchpresentermobile.icons.ic_campaign_outlined
import com.church.presenter.churchpresentermobile.icons.ic_cast
import com.church.presenter.churchpresentermobile.icons.ic_cast_connected
import com.church.presenter.churchpresentermobile.icons.ic_cast_connected_outlined
import com.church.presenter.churchpresentermobile.icons.ic_cast_outlined
import com.church.presenter.churchpresentermobile.icons.ic_category_outlined
import com.church.presenter.churchpresentermobile.icons.ic_change_history_outlined
import com.church.presenter.churchpresentermobile.icons.ic_chat_bubble_outline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_check
import com.church.presenter.churchpresentermobile.icons.ic_check_circle
import com.church.presenter.churchpresentermobile.icons.ic_checklist_outlined
import com.church.presenter.churchpresentermobile.icons.ic_cleaning_services_outlined
import com.church.presenter.churchpresentermobile.icons.ic_close
import com.church.presenter.churchpresentermobile.icons.ic_close_outlined
import com.church.presenter.churchpresentermobile.icons.ic_cloud_done_outlined
import com.church.presenter.churchpresentermobile.icons.ic_cloud_download
import com.church.presenter.churchpresentermobile.icons.ic_cloud_off_outlined
import com.church.presenter.churchpresentermobile.icons.ic_comment_outlined
import com.church.presenter.churchpresentermobile.icons.ic_commit_outlined
import com.church.presenter.churchpresentermobile.icons.ic_computer_outlined
import com.church.presenter.churchpresentermobile.icons.ic_content_copy_outlined
import com.church.presenter.churchpresentermobile.icons.ic_content_paste_outlined
import com.church.presenter.churchpresentermobile.icons.ic_copyright
import com.church.presenter.churchpresentermobile.icons.ic_create
import com.church.presenter.churchpresentermobile.icons.ic_crop_din_outlined
import com.church.presenter.churchpresentermobile.icons.ic_crop_free_outlined
import com.church.presenter.churchpresentermobile.icons.ic_crop_square_outlined
import com.church.presenter.churchpresentermobile.icons.ic_delete
import com.church.presenter.churchpresentermobile.icons.ic_delete_outline
import com.church.presenter.churchpresentermobile.icons.ic_delete_outline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_delete_outlined
import com.church.presenter.churchpresentermobile.icons.ic_delete_sweep
import com.church.presenter.churchpresentermobile.icons.ic_description_outlined
import com.church.presenter.churchpresentermobile.icons.ic_desktop_access_disabled
import com.church.presenter.churchpresentermobile.icons.ic_desktop_windows_outlined
import com.church.presenter.churchpresentermobile.icons.ic_dns_outlined
import com.church.presenter.churchpresentermobile.icons.ic_download
import com.church.presenter.churchpresentermobile.icons.ic_drag_indicator
import com.church.presenter.churchpresentermobile.icons.ic_drag_indicator_outlined
import com.church.presenter.churchpresentermobile.icons.ic_draw_outlined
import com.church.presenter.churchpresentermobile.icons.ic_edit_outlined
import com.church.presenter.churchpresentermobile.icons.ic_error_outline
import com.church.presenter.churchpresentermobile.icons.ic_error_outline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_expand_less_outlined
import com.church.presenter.churchpresentermobile.icons.ic_expand_more_outlined
import com.church.presenter.churchpresentermobile.icons.ic_file_open_outlined
import com.church.presenter.churchpresentermobile.icons.ic_folder_outlined
import com.church.presenter.churchpresentermobile.icons.ic_format_bold_outlined
import com.church.presenter.churchpresentermobile.icons.ic_format_italic_outlined
import com.church.presenter.churchpresentermobile.icons.ic_format_strikethrough_outlined
import com.church.presenter.churchpresentermobile.icons.ic_format_underlined_outlined
import com.church.presenter.churchpresentermobile.icons.ic_forward10
import com.church.presenter.churchpresentermobile.icons.ic_gesture_outlined
import com.church.presenter.churchpresentermobile.icons.ic_hexagon_outlined
import com.church.presenter.churchpresentermobile.icons.ic_hide_source
import com.church.presenter.churchpresentermobile.icons.ic_highlight_alt_outlined
import com.church.presenter.churchpresentermobile.icons.ic_horizontal_rule_outlined
import com.church.presenter.churchpresentermobile.icons.ic_image_outlined
import com.church.presenter.churchpresentermobile.icons.ic_info
import com.church.presenter.churchpresentermobile.icons.ic_info_outlined
import com.church.presenter.churchpresentermobile.icons.ic_ios_share
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_down
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_down_outlined
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_left
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_right
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_up
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_up_outlined
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_double_arrow_left_outlined
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_double_arrow_right_outlined
import com.church.presenter.churchpresentermobile.icons.ic_language_outlined
import com.church.presenter.churchpresentermobile.icons.ic_layers_outlined
import com.church.presenter.churchpresentermobile.icons.ic_library_music_outlined
import com.church.presenter.churchpresentermobile.icons.ic_link_outlined
import com.church.presenter.churchpresentermobile.icons.ic_lock
import com.church.presenter.churchpresentermobile.icons.ic_lock_outlined
import com.church.presenter.churchpresentermobile.icons.ic_mail_outline
import com.church.presenter.churchpresentermobile.icons.ic_mail_outline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_menu
import com.church.presenter.churchpresentermobile.icons.ic_menu_book
import com.church.presenter.churchpresentermobile.icons.ic_menu_book_outlined
import com.church.presenter.churchpresentermobile.icons.ic_monitor_heart_outlined
import com.church.presenter.churchpresentermobile.icons.ic_more_horiz
import com.church.presenter.churchpresentermobile.icons.ic_more_horiz_outlined
import com.church.presenter.churchpresentermobile.icons.ic_movie
import com.church.presenter.churchpresentermobile.icons.ic_music_note
import com.church.presenter.churchpresentermobile.icons.ic_music_note_outlined
import com.church.presenter.churchpresentermobile.icons.ic_near_me_outlined
import com.church.presenter.churchpresentermobile.icons.ic_north_east_outlined
import com.church.presenter.churchpresentermobile.icons.ic_open_in_new_outlined
import com.church.presenter.churchpresentermobile.icons.ic_palette_outlined
import com.church.presenter.churchpresentermobile.icons.ic_panorama_fish_eye_outlined
import com.church.presenter.churchpresentermobile.icons.ic_pause
import com.church.presenter.churchpresentermobile.icons.ic_pause_outlined
import com.church.presenter.churchpresentermobile.icons.ic_person_outlined
import com.church.presenter.churchpresentermobile.icons.ic_photo_library_outlined
import com.church.presenter.churchpresentermobile.icons.ic_play_arrow
import com.church.presenter.churchpresentermobile.icons.ic_play_arrow_outlined
import com.church.presenter.churchpresentermobile.icons.ic_play_circle
import com.church.presenter.churchpresentermobile.icons.ic_play_circle_outline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_playlist_add
import com.church.presenter.churchpresentermobile.icons.ic_polyline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_public_outlined
import com.church.presenter.churchpresentermobile.icons.ic_qr_code_scanner
import com.church.presenter.churchpresentermobile.icons.ic_redo_outlined
import com.church.presenter.churchpresentermobile.icons.ic_refresh
import com.church.presenter.churchpresentermobile.icons.ic_refresh_outlined
import com.church.presenter.churchpresentermobile.icons.ic_remove_outlined
import com.church.presenter.churchpresentermobile.icons.ic_repeat
import com.church.presenter.churchpresentermobile.icons.ic_replay10
import com.church.presenter.churchpresentermobile.icons.ic_school_outlined
import com.church.presenter.churchpresentermobile.icons.ic_search_outlined
import com.church.presenter.churchpresentermobile.icons.ic_send
import com.church.presenter.churchpresentermobile.icons.ic_sensors
import com.church.presenter.churchpresentermobile.icons.ic_settings_outlined
import com.church.presenter.churchpresentermobile.icons.ic_settings_remote
import com.church.presenter.churchpresentermobile.icons.ic_slideshow_outlined
import com.church.presenter.churchpresentermobile.icons.ic_smartphone_outlined
import com.church.presenter.churchpresentermobile.icons.ic_star
import com.church.presenter.churchpresentermobile.icons.ic_star_border_outlined
import com.church.presenter.churchpresentermobile.icons.ic_star_outline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_star_outlined
import com.church.presenter.churchpresentermobile.icons.ic_sticky_note2_outlined
import com.church.presenter.churchpresentermobile.icons.ic_stop
import com.church.presenter.churchpresentermobile.icons.ic_stop_outlined
import com.church.presenter.churchpresentermobile.icons.ic_subtitles_outlined
import com.church.presenter.churchpresentermobile.icons.ic_swap_horiz_outlined
import com.church.presenter.churchpresentermobile.icons.ic_table_chart_outlined
import com.church.presenter.churchpresentermobile.icons.ic_timeline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_timer_outlined
import com.church.presenter.churchpresentermobile.icons.ic_title_outlined
import com.church.presenter.churchpresentermobile.icons.ic_translate_outlined
import com.church.presenter.churchpresentermobile.icons.ic_tv_outlined
import com.church.presenter.churchpresentermobile.icons.ic_undo_outlined
import com.church.presenter.churchpresentermobile.icons.ic_upload_file
import com.church.presenter.churchpresentermobile.icons.ic_video_library_outlined
import com.church.presenter.churchpresentermobile.icons.ic_videocam
import com.church.presenter.churchpresentermobile.icons.ic_visibility
import com.church.presenter.churchpresentermobile.icons.ic_visibility_off
import com.church.presenter.churchpresentermobile.icons.ic_visibility_off_outlined
import com.church.presenter.churchpresentermobile.icons.ic_visibility_outlined
import com.church.presenter.churchpresentermobile.icons.ic_volume_off
import com.church.presenter.churchpresentermobile.icons.ic_volume_up
import com.church.presenter.churchpresentermobile.icons.ic_warning
import com.church.presenter.churchpresentermobile.icons.ic_widgets_outlined
import com.church.presenter.churchpresentermobile.icons.ic_wifi

@OptIn(ExperimentalTestApi::class)
class IconParityTest {
    private val all = listOf(
        Triple("automirrored.filled.ArrowBack", Icons.AutoMirrored.Filled.ArrowBack, IconsRes.drawable.ic_arrow_back),
        Triple("automirrored.filled.ArrowForward", Icons.AutoMirrored.Filled.ArrowForward, IconsRes.drawable.ic_arrow_forward),
        Triple("automirrored.filled.CallSplit", Icons.AutoMirrored.Filled.CallSplit, IconsRes.drawable.ic_call_split),
        Triple("automirrored.filled.KeyboardArrowLeft", Icons.AutoMirrored.Filled.KeyboardArrowLeft, IconsRes.drawable.ic_keyboard_arrow_left),
        Triple("automirrored.filled.KeyboardArrowRight", Icons.AutoMirrored.Filled.KeyboardArrowRight, IconsRes.drawable.ic_keyboard_arrow_right),
        Triple("automirrored.filled.MenuBook", Icons.AutoMirrored.Filled.MenuBook, IconsRes.drawable.ic_menu_book),
        Triple("automirrored.filled.PlaylistAdd", Icons.AutoMirrored.Filled.PlaylistAdd, IconsRes.drawable.ic_playlist_add),
        Triple("automirrored.filled.Send", Icons.AutoMirrored.Filled.Send, IconsRes.drawable.ic_send),
        Triple("automirrored.filled.VolumeOff", Icons.AutoMirrored.Filled.VolumeOff, IconsRes.drawable.ic_volume_off),
        Triple("automirrored.filled.VolumeUp", Icons.AutoMirrored.Filled.VolumeUp, IconsRes.drawable.ic_volume_up),
        Triple("automirrored.outlined.ArrowBackIos", Icons.AutoMirrored.Outlined.ArrowBackIos, IconsRes.drawable.ic_arrow_back_ios_outlined),
        Triple("automirrored.outlined.ArrowRightAlt", Icons.AutoMirrored.Outlined.ArrowRightAlt, IconsRes.drawable.ic_arrow_right_alt_outlined),
        Triple("automirrored.outlined.Comment", Icons.AutoMirrored.Outlined.Comment, IconsRes.drawable.ic_comment_outlined),
        Triple("automirrored.outlined.MenuBook", Icons.AutoMirrored.Outlined.MenuBook, IconsRes.drawable.ic_menu_book_outlined),
        Triple("automirrored.outlined.OpenInNew", Icons.AutoMirrored.Outlined.OpenInNew, IconsRes.drawable.ic_open_in_new_outlined),
        Triple("automirrored.outlined.Redo", Icons.AutoMirrored.Outlined.Redo, IconsRes.drawable.ic_redo_outlined),
        Triple("automirrored.outlined.StickyNote2", Icons.AutoMirrored.Outlined.StickyNote2, IconsRes.drawable.ic_sticky_note2_outlined),
        Triple("automirrored.outlined.Undo", Icons.AutoMirrored.Outlined.Undo, IconsRes.drawable.ic_undo_outlined),
        Triple("filled.Add", Icons.Filled.Add, IconsRes.drawable.ic_add),
        Triple("filled.AddPhotoAlternate", Icons.Filled.AddPhotoAlternate, IconsRes.drawable.ic_add_photo_alternate),
        Triple("filled.ArrowDownward", Icons.Filled.ArrowDownward, IconsRes.drawable.ic_arrow_downward),
        Triple("filled.ArrowDropDown", Icons.Filled.ArrowDropDown, IconsRes.drawable.ic_arrow_drop_down),
        Triple("filled.ArrowUpward", Icons.Filled.ArrowUpward, IconsRes.drawable.ic_arrow_upward),
        Triple("filled.Block", Icons.Filled.Block, IconsRes.drawable.ic_block),
        Triple("filled.CalendarMonth", Icons.Filled.CalendarMonth, IconsRes.drawable.ic_calendar_month),
        Triple("filled.Campaign", Icons.Filled.Campaign, IconsRes.drawable.ic_campaign),
        Triple("filled.Cast", Icons.Filled.Cast, IconsRes.drawable.ic_cast),
        Triple("filled.CastConnected", Icons.Filled.CastConnected, IconsRes.drawable.ic_cast_connected),
        Triple("filled.Check", Icons.Filled.Check, IconsRes.drawable.ic_check),
        Triple("filled.CheckCircle", Icons.Filled.CheckCircle, IconsRes.drawable.ic_check_circle),
        Triple("filled.Close", Icons.Filled.Close, IconsRes.drawable.ic_close),
        Triple("filled.CloudDownload", Icons.Filled.CloudDownload, IconsRes.drawable.ic_cloud_download),
        Triple("filled.Copyright", Icons.Filled.Copyright, IconsRes.drawable.ic_copyright),
        Triple("filled.Create", Icons.Filled.Create, IconsRes.drawable.ic_create),
        Triple("filled.Delete", Icons.Filled.Delete, IconsRes.drawable.ic_delete),
        Triple("filled.DeleteOutline", Icons.Filled.DeleteOutline, IconsRes.drawable.ic_delete_outline),
        Triple("filled.DeleteSweep", Icons.Filled.DeleteSweep, IconsRes.drawable.ic_delete_sweep),
        Triple("filled.DesktopAccessDisabled", Icons.Filled.DesktopAccessDisabled, IconsRes.drawable.ic_desktop_access_disabled),
        Triple("filled.Download", Icons.Filled.Download, IconsRes.drawable.ic_download),
        Triple("filled.DragIndicator", Icons.Filled.DragIndicator, IconsRes.drawable.ic_drag_indicator),
        Triple("filled.ErrorOutline", Icons.Filled.ErrorOutline, IconsRes.drawable.ic_error_outline),
        Triple("filled.Forward10", Icons.Filled.Forward10, IconsRes.drawable.ic_forward10),
        Triple("filled.HideSource", Icons.Filled.HideSource, IconsRes.drawable.ic_hide_source),
        Triple("filled.Info", Icons.Filled.Info, IconsRes.drawable.ic_info),
        Triple("filled.IosShare", Icons.Filled.IosShare, IconsRes.drawable.ic_ios_share),
        Triple("filled.KeyboardArrowDown", Icons.Filled.KeyboardArrowDown, IconsRes.drawable.ic_keyboard_arrow_down),
        Triple("filled.KeyboardArrowUp", Icons.Filled.KeyboardArrowUp, IconsRes.drawable.ic_keyboard_arrow_up),
        Triple("filled.Lock", Icons.Filled.Lock, IconsRes.drawable.ic_lock),
        Triple("filled.MailOutline", Icons.Filled.MailOutline, IconsRes.drawable.ic_mail_outline),
        Triple("filled.Menu", Icons.Filled.Menu, IconsRes.drawable.ic_menu),
        Triple("filled.MoreHoriz", Icons.Filled.MoreHoriz, IconsRes.drawable.ic_more_horiz),
        Triple("filled.Movie", Icons.Filled.Movie, IconsRes.drawable.ic_movie),
        Triple("filled.MusicNote", Icons.Filled.MusicNote, IconsRes.drawable.ic_music_note),
        Triple("filled.Pause", Icons.Filled.Pause, IconsRes.drawable.ic_pause),
        Triple("filled.PlayArrow", Icons.Filled.PlayArrow, IconsRes.drawable.ic_play_arrow),
        Triple("filled.PlayCircle", Icons.Filled.PlayCircle, IconsRes.drawable.ic_play_circle),
        Triple("filled.QrCodeScanner", Icons.Filled.QrCodeScanner, IconsRes.drawable.ic_qr_code_scanner),
        Triple("filled.Refresh", Icons.Filled.Refresh, IconsRes.drawable.ic_refresh),
        Triple("filled.Repeat", Icons.Filled.Repeat, IconsRes.drawable.ic_repeat),
        Triple("filled.Replay10", Icons.Filled.Replay10, IconsRes.drawable.ic_replay10),
        Triple("filled.Sensors", Icons.Filled.Sensors, IconsRes.drawable.ic_sensors),
        Triple("filled.SettingsRemote", Icons.Filled.SettingsRemote, IconsRes.drawable.ic_settings_remote),
        Triple("filled.Star", Icons.Filled.Star, IconsRes.drawable.ic_star),
        Triple("filled.Stop", Icons.Filled.Stop, IconsRes.drawable.ic_stop),
        Triple("filled.UploadFile", Icons.Filled.UploadFile, IconsRes.drawable.ic_upload_file),
        Triple("filled.Videocam", Icons.Filled.Videocam, IconsRes.drawable.ic_videocam),
        Triple("filled.Visibility", Icons.Filled.Visibility, IconsRes.drawable.ic_visibility),
        Triple("filled.VisibilityOff", Icons.Filled.VisibilityOff, IconsRes.drawable.ic_visibility_off),
        Triple("filled.Warning", Icons.Filled.Warning, IconsRes.drawable.ic_warning),
        Triple("filled.Wifi", Icons.Filled.Wifi, IconsRes.drawable.ic_wifi),
        Triple("outlined.Add", Icons.Outlined.Add, IconsRes.drawable.ic_add_outlined),
        Triple("outlined.BarChart", Icons.Outlined.BarChart, IconsRes.drawable.ic_bar_chart_outlined),
        Triple("outlined.Bolt", Icons.Outlined.Bolt, IconsRes.drawable.ic_bolt_outlined),
        Triple("outlined.BorderColor", Icons.Outlined.BorderColor, IconsRes.drawable.ic_border_color_outlined),
        Triple("outlined.Brush", Icons.Outlined.Brush, IconsRes.drawable.ic_brush_outlined),
        Triple("outlined.CalendarMonth", Icons.Outlined.CalendarMonth, IconsRes.drawable.ic_calendar_month_outlined),
        Triple("outlined.CameraAlt", Icons.Outlined.CameraAlt, IconsRes.drawable.ic_camera_alt_outlined),
        Triple("outlined.Campaign", Icons.Outlined.Campaign, IconsRes.drawable.ic_campaign_outlined),
        Triple("outlined.Cast", Icons.Outlined.Cast, IconsRes.drawable.ic_cast_outlined),
        Triple("outlined.CastConnected", Icons.Outlined.CastConnected, IconsRes.drawable.ic_cast_connected_outlined),
        Triple("outlined.Category", Icons.Outlined.Category, IconsRes.drawable.ic_category_outlined),
        Triple("outlined.ChangeHistory", Icons.Outlined.ChangeHistory, IconsRes.drawable.ic_change_history_outlined),
        Triple("outlined.ChatBubbleOutline", Icons.Outlined.ChatBubbleOutline, IconsRes.drawable.ic_chat_bubble_outline_outlined),
        Triple("outlined.Checklist", Icons.Outlined.Checklist, IconsRes.drawable.ic_checklist_outlined),
        Triple("outlined.CleaningServices", Icons.Outlined.CleaningServices, IconsRes.drawable.ic_cleaning_services_outlined),
        Triple("outlined.Close", Icons.Outlined.Close, IconsRes.drawable.ic_close_outlined),
        Triple("outlined.CloudDone", Icons.Outlined.CloudDone, IconsRes.drawable.ic_cloud_done_outlined),
        Triple("outlined.CloudOff", Icons.Outlined.CloudOff, IconsRes.drawable.ic_cloud_off_outlined),
        Triple("outlined.Commit", Icons.Outlined.Commit, IconsRes.drawable.ic_commit_outlined),
        Triple("outlined.Computer", Icons.Outlined.Computer, IconsRes.drawable.ic_computer_outlined),
        Triple("outlined.ContentCopy", Icons.Outlined.ContentCopy, IconsRes.drawable.ic_content_copy_outlined),
        Triple("outlined.ContentPaste", Icons.Outlined.ContentPaste, IconsRes.drawable.ic_content_paste_outlined),
        Triple("outlined.CropDin", Icons.Outlined.CropDin, IconsRes.drawable.ic_crop_din_outlined),
        Triple("outlined.CropFree", Icons.Outlined.CropFree, IconsRes.drawable.ic_crop_free_outlined),
        Triple("outlined.CropSquare", Icons.Outlined.CropSquare, IconsRes.drawable.ic_crop_square_outlined),
        Triple("outlined.Delete", Icons.Outlined.Delete, IconsRes.drawable.ic_delete_outlined),
        Triple("outlined.DeleteOutline", Icons.Outlined.DeleteOutline, IconsRes.drawable.ic_delete_outline_outlined),
        Triple("outlined.Description", Icons.Outlined.Description, IconsRes.drawable.ic_description_outlined),
        Triple("outlined.DesktopWindows", Icons.Outlined.DesktopWindows, IconsRes.drawable.ic_desktop_windows_outlined),
        Triple("outlined.Dns", Icons.Outlined.Dns, IconsRes.drawable.ic_dns_outlined),
        Triple("outlined.DragIndicator", Icons.Outlined.DragIndicator, IconsRes.drawable.ic_drag_indicator_outlined),
        Triple("outlined.Draw", Icons.Outlined.Draw, IconsRes.drawable.ic_draw_outlined),
        Triple("outlined.Edit", Icons.Outlined.Edit, IconsRes.drawable.ic_edit_outlined),
        Triple("outlined.ErrorOutline", Icons.Outlined.ErrorOutline, IconsRes.drawable.ic_error_outline_outlined),
        Triple("outlined.ExpandLess", Icons.Outlined.ExpandLess, IconsRes.drawable.ic_expand_less_outlined),
        Triple("outlined.ExpandMore", Icons.Outlined.ExpandMore, IconsRes.drawable.ic_expand_more_outlined),
        Triple("outlined.FileOpen", Icons.Outlined.FileOpen, IconsRes.drawable.ic_file_open_outlined),
        Triple("outlined.Folder", Icons.Outlined.Folder, IconsRes.drawable.ic_folder_outlined),
        Triple("outlined.FormatBold", Icons.Outlined.FormatBold, IconsRes.drawable.ic_format_bold_outlined),
        Triple("outlined.FormatItalic", Icons.Outlined.FormatItalic, IconsRes.drawable.ic_format_italic_outlined),
        Triple("outlined.FormatStrikethrough", Icons.Outlined.FormatStrikethrough, IconsRes.drawable.ic_format_strikethrough_outlined),
        Triple("outlined.FormatUnderlined", Icons.Outlined.FormatUnderlined, IconsRes.drawable.ic_format_underlined_outlined),
        Triple("outlined.Gesture", Icons.Outlined.Gesture, IconsRes.drawable.ic_gesture_outlined),
        Triple("outlined.Hexagon", Icons.Outlined.Hexagon, IconsRes.drawable.ic_hexagon_outlined),
        Triple("outlined.HighlightAlt", Icons.Outlined.HighlightAlt, IconsRes.drawable.ic_highlight_alt_outlined),
        Triple("outlined.HorizontalRule", Icons.Outlined.HorizontalRule, IconsRes.drawable.ic_horizontal_rule_outlined),
        Triple("outlined.Image", Icons.Outlined.Image, IconsRes.drawable.ic_image_outlined),
        Triple("outlined.Info", Icons.Outlined.Info, IconsRes.drawable.ic_info_outlined),
        Triple("outlined.KeyboardArrowDown", Icons.Outlined.KeyboardArrowDown, IconsRes.drawable.ic_keyboard_arrow_down_outlined),
        Triple("outlined.KeyboardArrowUp", Icons.Outlined.KeyboardArrowUp, IconsRes.drawable.ic_keyboard_arrow_up_outlined),
        Triple("outlined.KeyboardDoubleArrowLeft", Icons.Outlined.KeyboardDoubleArrowLeft, IconsRes.drawable.ic_keyboard_double_arrow_left_outlined),
        Triple("outlined.KeyboardDoubleArrowRight", Icons.Outlined.KeyboardDoubleArrowRight, IconsRes.drawable.ic_keyboard_double_arrow_right_outlined),
        Triple("outlined.Language", Icons.Outlined.Language, IconsRes.drawable.ic_language_outlined),
        Triple("outlined.Layers", Icons.Outlined.Layers, IconsRes.drawable.ic_layers_outlined),
        Triple("outlined.LibraryMusic", Icons.Outlined.LibraryMusic, IconsRes.drawable.ic_library_music_outlined),
        Triple("outlined.Link", Icons.Outlined.Link, IconsRes.drawable.ic_link_outlined),
        Triple("outlined.Lock", Icons.Outlined.Lock, IconsRes.drawable.ic_lock_outlined),
        Triple("outlined.MailOutline", Icons.Outlined.MailOutline, IconsRes.drawable.ic_mail_outline_outlined),
        Triple("outlined.MonitorHeart", Icons.Outlined.MonitorHeart, IconsRes.drawable.ic_monitor_heart_outlined),
        Triple("outlined.MoreHoriz", Icons.Outlined.MoreHoriz, IconsRes.drawable.ic_more_horiz_outlined),
        Triple("outlined.MusicNote", Icons.Outlined.MusicNote, IconsRes.drawable.ic_music_note_outlined),
        Triple("outlined.NearMe", Icons.Outlined.NearMe, IconsRes.drawable.ic_near_me_outlined),
        Triple("outlined.NorthEast", Icons.Outlined.NorthEast, IconsRes.drawable.ic_north_east_outlined),
        Triple("outlined.Palette", Icons.Outlined.Palette, IconsRes.drawable.ic_palette_outlined),
        Triple("outlined.PanoramaFishEye", Icons.Outlined.PanoramaFishEye, IconsRes.drawable.ic_panorama_fish_eye_outlined),
        Triple("outlined.Pause", Icons.Outlined.Pause, IconsRes.drawable.ic_pause_outlined),
        Triple("outlined.Person", Icons.Outlined.Person, IconsRes.drawable.ic_person_outlined),
        Triple("outlined.PhotoLibrary", Icons.Outlined.PhotoLibrary, IconsRes.drawable.ic_photo_library_outlined),
        Triple("outlined.PlayArrow", Icons.Outlined.PlayArrow, IconsRes.drawable.ic_play_arrow_outlined),
        Triple("outlined.PlayCircleOutline", Icons.Outlined.PlayCircleOutline, IconsRes.drawable.ic_play_circle_outline_outlined),
        Triple("outlined.Polyline", Icons.Outlined.Polyline, IconsRes.drawable.ic_polyline_outlined),
        Triple("outlined.Public", Icons.Outlined.Public, IconsRes.drawable.ic_public_outlined),
        Triple("outlined.Refresh", Icons.Outlined.Refresh, IconsRes.drawable.ic_refresh_outlined),
        Triple("outlined.Remove", Icons.Outlined.Remove, IconsRes.drawable.ic_remove_outlined),
        Triple("outlined.School", Icons.Outlined.School, IconsRes.drawable.ic_school_outlined),
        Triple("outlined.Search", Icons.Outlined.Search, IconsRes.drawable.ic_search_outlined),
        Triple("outlined.Settings", Icons.Outlined.Settings, IconsRes.drawable.ic_settings_outlined),
        Triple("outlined.Slideshow", Icons.Outlined.Slideshow, IconsRes.drawable.ic_slideshow_outlined),
        Triple("outlined.Smartphone", Icons.Outlined.Smartphone, IconsRes.drawable.ic_smartphone_outlined),
        Triple("outlined.Star", Icons.Outlined.Star, IconsRes.drawable.ic_star_outlined),
        Triple("outlined.StarBorder", Icons.Outlined.StarBorder, IconsRes.drawable.ic_star_border_outlined),
        Triple("outlined.StarOutline", Icons.Outlined.StarOutline, IconsRes.drawable.ic_star_outline_outlined),
        Triple("outlined.Stop", Icons.Outlined.Stop, IconsRes.drawable.ic_stop_outlined),
        Triple("outlined.Subtitles", Icons.Outlined.Subtitles, IconsRes.drawable.ic_subtitles_outlined),
        Triple("outlined.SwapHoriz", Icons.Outlined.SwapHoriz, IconsRes.drawable.ic_swap_horiz_outlined),
        Triple("outlined.TableChart", Icons.Outlined.TableChart, IconsRes.drawable.ic_table_chart_outlined),
        Triple("outlined.Timeline", Icons.Outlined.Timeline, IconsRes.drawable.ic_timeline_outlined),
        Triple("outlined.Timer", Icons.Outlined.Timer, IconsRes.drawable.ic_timer_outlined),
        Triple("outlined.Title", Icons.Outlined.Title, IconsRes.drawable.ic_title_outlined),
        Triple("outlined.Translate", Icons.Outlined.Translate, IconsRes.drawable.ic_translate_outlined),
        Triple("outlined.Tv", Icons.Outlined.Tv, IconsRes.drawable.ic_tv_outlined),
        Triple("outlined.VideoLibrary", Icons.Outlined.VideoLibrary, IconsRes.drawable.ic_video_library_outlined),
        Triple("outlined.Visibility", Icons.Outlined.Visibility, IconsRes.drawable.ic_visibility_outlined),
        Triple("outlined.VisibilityOff", Icons.Outlined.VisibilityOff, IconsRes.drawable.ic_visibility_off_outlined),
        Triple("outlined.Widgets", Icons.Outlined.Widgets, IconsRes.drawable.ic_widgets_outlined),
    )

    @Test
    fun xmlMatchesLibrary() {
        for (dir in LayoutDirection.entries) runComposeUiTest {
            var idx by mutableIntStateOf(0)
            setContent {
                CompositionLocalProvider(LocalLayoutDirection provides dir) {
                    val (_, lib, res) = all[idx]
                    Row {
                        Icon(lib, null, Modifier.size(96.dp).testTag("a"), tint = Color.Black)
                        Icon(vectorResource(res), null, Modifier.size(96.dp).testTag("b"), tint = Color.Black)
                    }
                }
            }
            val bad = mutableListOf<String>()
            var inked = 0
            all.forEachIndexed { i, (name, _, _) ->
                idx = i
                waitForIdle()
                val a = onNodeWithTag("a").captureToImage().toPixelMap()
                val b = onNodeWithTag("b").captureToImage().toPixelMap()
                var diff = 0; var ink = 0
                for (x in 0 until a.width) for (y in 0 until a.height) {
                    if (a[x, y] != b[x, y]) diff++
                    if (a[x, y].alpha > 0f) ink++
                }
                if (ink > 0) inked++
                if (diff > 0) bad += "$name: $diff px differ ($dir)"
            }
            println("ICONPARITY $dir compared=${all.size} inked=$inked mismatched=${bad.size}")
            assertEquals(emptyList(), bad)
        }
    }
}
