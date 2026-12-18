package com.church.presenter.churchpresentermobile.ui

import com.church.presenter.churchpresentermobile.icons.IconsRes
import org.jetbrains.compose.resources.DrawableResource
import com.church.presenter.churchpresentermobile.icons.ic_cast_outlined
import com.church.presenter.churchpresentermobile.icons.ic_computer_outlined
import com.church.presenter.churchpresentermobile.icons.ic_dns_outlined
import com.church.presenter.churchpresentermobile.icons.ic_info_outlined
import com.church.presenter.churchpresentermobile.icons.ic_monitor_heart_outlined
import com.church.presenter.churchpresentermobile.icons.ic_palette_outlined
import com.church.presenter.churchpresentermobile.icons.ic_school_outlined
import com.church.presenter.churchpresentermobile.icons.ic_smartphone_outlined
import com.church.presenter.churchpresentermobile.icons.ic_swap_horiz_outlined
import com.church.presenter.churchpresentermobile.icons.ic_tv_outlined
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.mode_section_title
import com.church.presenter.churchpresentermobile.strings.settings_about_section
import com.church.presenter.churchpresentermobile.strings.settings_appearance_section
import com.church.presenter.churchpresentermobile.strings.settings_computer_section
import com.church.presenter.churchpresentermobile.strings.settings_connection_checking
import com.church.presenter.churchpresentermobile.strings.settings_connection_connected
import com.church.presenter.churchpresentermobile.strings.settings_connection_limited
import com.church.presenter.churchpresentermobile.strings.settings_connection_rejected
import com.church.presenter.churchpresentermobile.strings.settings_connection_unreachable
import com.church.presenter.churchpresentermobile.strings.settings_connection_wrong_server
import com.church.presenter.churchpresentermobile.strings.settings_device_section
import com.church.presenter.churchpresentermobile.strings.settings_diagnostics_section
import com.church.presenter.churchpresentermobile.strings.settings_display_section
import com.church.presenter.churchpresentermobile.strings.settings_learn_section
import com.church.presenter.churchpresentermobile.strings.settings_section_about_subtitle
import com.church.presenter.churchpresentermobile.strings.settings_section_appearance_subtitle
import com.church.presenter.churchpresentermobile.strings.settings_section_computer_subtitle
import com.church.presenter.churchpresentermobile.strings.settings_section_device_subtitle
import com.church.presenter.churchpresentermobile.strings.settings_section_diagnostics_subtitle
import com.church.presenter.churchpresentermobile.strings.settings_section_display_subtitle
import com.church.presenter.churchpresentermobile.strings.settings_section_learn_subtitle
import com.church.presenter.churchpresentermobile.strings.settings_section_mode_subtitle
import com.church.presenter.churchpresentermobile.strings.settings_section_server_subtitle
import com.church.presenter.churchpresentermobile.strings.settings_server_section
import com.church.presenter.churchpresentermobile.strings.settings_section_tvs_subtitle
import com.church.presenter.churchpresentermobile.strings.settings_tvs_section
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState
import org.jetbrains.compose.resources.StringResource

/**
 * The pages of the settings sheet, in the order the menu lists them.
 *
 * Each owns only its own controls — the design's rule, and the reason the
 * old single scroll became a menu: a volunteer sent to "fix the server
 * address" should land on the address, not on a theme toggle. The same entries
 * are the phone's menu and the tablet's list beside the form, so they are named
 * here, once, where both can agree on them.
 */
enum class SettingsSection(
    val title: StringResource,
    val subtitle: StringResource,
    val icon: DrawableResource,
) {
    MODE(
        Res.string.mode_section_title,
        Res.string.settings_section_mode_subtitle,
        IconsRes.drawable.ic_swap_horiz_outlined,
    ),

    /** Standalone only: the screens projected onto, and how the words on them look. */
    DISPLAY(
        Res.string.settings_display_section,
        Res.string.settings_section_display_subtitle,
        IconsRes.drawable.ic_cast_outlined,
    ),
    SERVER(
        Res.string.settings_server_section,
        Res.string.settings_section_server_subtitle,
        IconsRes.drawable.ic_dns_outlined,
    ),
    COMPUTER(
        Res.string.settings_computer_section,
        Res.string.settings_section_computer_subtitle,
        IconsRes.drawable.ic_computer_outlined,
    ),

    /** Remote only: sends the computer's output to a TV. Standalone has this on Display. */
    TVS(
        Res.string.settings_tvs_section,
        Res.string.settings_section_tvs_subtitle,
        IconsRes.drawable.ic_tv_outlined,
    ),
    DEVICE(
        Res.string.settings_device_section,
        Res.string.settings_section_device_subtitle,
        IconsRes.drawable.ic_smartphone_outlined,
    ),
    APPEARANCE(
        Res.string.settings_appearance_section,
        Res.string.settings_section_appearance_subtitle,
        IconsRes.drawable.ic_palette_outlined,
    ),
    DIAGNOSTICS(
        Res.string.settings_diagnostics_section,
        Res.string.settings_section_diagnostics_subtitle,
        IconsRes.drawable.ic_monitor_heart_outlined,
    ),

    /** The website's tutorial videos and blog posts, in the device's language. */
    LEARN(
        Res.string.settings_learn_section,
        Res.string.settings_section_learn_subtitle,
        IconsRes.drawable.ic_school_outlined,
    ),
    ABOUT(
        Res.string.settings_about_section,
        Res.string.settings_section_about_subtitle,
        IconsRes.drawable.ic_info_outlined,
    );

    /**
     * The page's name in the analytics "Pages and screens" report — "Server", not the
     * translated title, so one page stays one row whatever language the device is in.
     */
    val analyticsName: String
        get() = name.lowercase().replaceFirstChar { it.uppercase() }
}

/**
 * Which sections the sheet has, given what this build and mode offer.
 *
 * The same switches the pages themselves read, so the menu can never name a
 * page that draws nothing: the mode page only exists where standalone is
 * possible, a desktop's address is a *server* in remote mode and a *computer*
 * to copy from in standalone, and the device names only mean something to a
 * desktop that asks for them. Calendar mode has neither: it plans through the
 * cloud relay and copies no songs or Bibles, so it gets no address page at all.
 */
internal fun settingsSections(
    hasDesktop: Boolean,
    supportsStandalone: Boolean,
    /** True where the app is in a mode other than remote, which always has a way back out. */
    canLeaveMode: Boolean = false,
    /** False in calendar mode, which neither drives a desktop nor copies from one. */
    usesComputer: Boolean = true,
    /** True in standalone, the one mode that projects onto this device's own screens. */
    hasDisplay: Boolean = false,
): List<SettingsSection> =
    buildList {
        if (supportsStandalone || canLeaveMode) add(SettingsSection.MODE)
        if (hasDisplay) add(SettingsSection.DISPLAY)
        when {
            hasDesktop -> add(SettingsSection.SERVER)
            usesComputer -> add(SettingsSection.COMPUTER)
        }
        if (hasDesktop) add(SettingsSection.DEVICE)
        add(SettingsSection.APPEARANCE)
        add(SettingsSection.DIAGNOSTICS)
        add(SettingsSection.LEARN)
        add(SettingsSection.ABOUT)
    }

/** How the one-word connection summary at the foot of the menu is colored. */
internal enum class ConnectionTone { GOOD, WARNING, BAD, PENDING }

/** The one-word summary of a desktop connection, and its color. */
internal class ConnectionSummary(val label: StringResource, val tone: ConnectionTone)

/**
 * The connection as one word, for the foot of the menu and the Diagnostics
 * page — the same reading of a status the startup screen explains at length.
 */
internal fun connectionSummary(state: StatusUiState): ConnectionSummary = when (state) {
    is StatusUiState.Loading -> ConnectionSummary(Res.string.settings_connection_checking, ConnectionTone.PENDING)
    is StatusUiState.Error -> ConnectionSummary(Res.string.settings_connection_unreachable, ConnectionTone.BAD)
    is StatusUiState.Unauthorized -> ConnectionSummary(Res.string.settings_connection_rejected, ConnectionTone.BAD)
    is StatusUiState.NotChurchPresenter ->
        ConnectionSummary(Res.string.settings_connection_wrong_server, ConnectionTone.BAD)
    is StatusUiState.Success ->
        if (state.warnings.isEmpty()) ConnectionSummary(Res.string.settings_connection_connected, ConnectionTone.GOOD)
        else ConnectionSummary(Res.string.settings_connection_limited, ConnectionTone.WARNING)
}

/**
 * The test tag of one entry of the tablet's section list beside the form. Lives beside the sections,
 * not in [UiTags] itself, because [UiTags] is in :shared-ui and the sections are the app's.
 */
@Suppress("UnusedReceiverParameter") // Read as UiTags.settingsSection(…), like every other tag.
fun UiTags.settingsSection(section: SettingsSection) = "settings:section:${section.name.lowercase()}"
