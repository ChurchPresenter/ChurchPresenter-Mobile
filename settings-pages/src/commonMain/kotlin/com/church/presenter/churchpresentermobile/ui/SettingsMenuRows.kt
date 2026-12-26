package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.getPlatform
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_mail_outline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_science_outlined
import com.church.presenter.churchpresentermobile.icons.ic_star_outline_outlined
import com.church.presenter.churchpresentermobile.network.ApiConstants
import com.church.presenter.churchpresentermobile.openUrl
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.more_beta_subtitle
import com.church.presenter.churchpresentermobile.strings.more_beta_title
import com.church.presenter.churchpresentermobile.strings.more_contact_subtitle
import com.church.presenter.churchpresentermobile.strings.more_contact_title
import com.church.presenter.churchpresentermobile.strings.more_rate_subtitle
import com.church.presenter.churchpresentermobile.strings.more_rate_title
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.util.RemoteConfig
import com.church.presenter.churchpresentermobile.util.RemoteConfigDefaults
import com.church.presenter.churchpresentermobile.util.RemoteConfigKeys
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource

/** What a menu row says: a page's name, or a link's. */
internal class MenuRowLabels(val title: StringResource, val subtitle: StringResource, val icon: DrawableResource)

internal fun SettingsSection.rowLabels() = MenuRowLabels(title, subtitle, icon)

/** A row of the menu with no page behind it: it leaves Settings. */
internal class MenuLink(
    val labels: MenuRowLabels,
    val tag: String,
    /** The page it is listed above, or null for a place of its own under them all. */
    val above: SettingsSection?,
    val onOpen: () -> Unit,
)

/**
 * The page to join the beta on [os] (a `Platform.os`), or null where there is no beta to join or Remote
 * Config has not turned the link on ([enabled]).
 */
internal fun betaPageUrl(
    os: String = getPlatform().os,
    enabled: Boolean = RemoteConfig.getBoolean(
        RemoteConfigKeys.FEATURE_BETA_LINK,
        RemoteConfigDefaults.FEATURE_BETA_LINK,
    ),
): String? = if (enabled && (os == "ios" || os == "android")) "${ApiConstants.BETA_URL}?platform=$os" else null

/**
 * The menu's links, in every mode. [onRate] is null where there is no store to rate the app in, and [onBeta]
 * where there is no beta to join.
 */
internal fun menuLinks(
    onContact: () -> Unit,
    onRate: (() -> Unit)?,
    onBeta: (() -> Unit)?,
): List<MenuLink> = listOfNotNull(
    MenuLink(
        MenuRowLabels(
            Res.string.more_contact_title,
            Res.string.more_contact_subtitle,
            IconsRes.drawable.ic_mail_outline_outlined,
        ),
        UiTags.SETTINGS_CONTACT_ROW,
        SettingsSection.ABOUT,
        onContact,
    ),
    onRate?.let {
        MenuLink(
            MenuRowLabels(
                Res.string.more_rate_title,
                Res.string.more_rate_subtitle,
                IconsRes.drawable.ic_star_outline_outlined,
            ),
            UiTags.SETTINGS_RATE,
            above = null,
            it,
        )
    },
    onBeta?.let {
        MenuLink(
            MenuRowLabels(
                Res.string.more_beta_title,
                Res.string.more_beta_subtitle,
                IconsRes.drawable.ic_science_outlined,
            ),
            UiTags.SETTINGS_BETA,
            above = null,
            it,
        )
    },
)

@Composable
internal fun LinkRow(link: MenuLink, tint: Color) =
    MenuRow(link.labels, tint, onClick = link.onOpen, modifier = Modifier.testTag(link.tag))

/** [menuLinks], opening [rateUrl] and [betaUrl] in the browser; a null one leaves its row out. */
internal fun menuLinksTo(onContact: () -> Unit, rateUrl: String?, betaUrl: String?): List<MenuLink> = menuLinks(
    onContact,
    onRate = rateUrl?.let { url -> { openUrl(url) } },
    onBeta = betaUrl?.let { url -> { openUrl(url) } },
)

/** The links with a place of their own, in one card under every page. */
@Composable
internal fun LinksCard(links: List<MenuLink>) {
    if (links.isEmpty()) return
    Box(Modifier.padding(top = AppTheme.spacing.spacing24)) {
        LookCard(padding = PaddingValues(0.dp)) {
            links.forEachIndexed { index, link ->
                if (index > 0) HorizontalDivider()
                LinkRow(link, LocalAppColors.current.amber)
            }
        }
    }
}
