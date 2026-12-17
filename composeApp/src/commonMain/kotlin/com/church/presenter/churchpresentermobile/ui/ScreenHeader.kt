package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.model.HeaderNavigation
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.composables.navigation.ScreenHeader as SharedScreenHeader
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_settings_outlined
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.cd_back
import com.church.presenter.churchpresentermobile.strings.cd_schedule
import com.church.presenter.churchpresentermobile.strings.cd_settings
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource

/**
 * Something the shell wants beside every header's settings gear, or null.
 *
 * Standalone's live chip lives here when the live bar is folded away. A local
 * rather than a parameter because the headers are drawn by a dozen screens —
 * the shell's bar on a phone, each pane's own on a tablet — and a chip threaded
 * through all of them would be forgotten by the next one written.
 */
val LocalHeaderAccessory: ProvidableCompositionLocal<(@Composable () -> Unit)?> =
    compositionLocalOf { null }

/**
 * The app's header over a content screen: the shared [SharedScreenHeader], with the app's
 * own buttons and words filled in, on the page's color and below the status bar.
 *
 * Layouts:
 *  - Root (Songs): [onMenu] hamburger + app title + [onSettings] gear.
 *  - Root (Bible/Media/Present/Q&A): screen title + gear.
 *  - Detail: [onBack] accent back arrow + title (+ optional [subtitle]).
 *
 * Whatever [LocalHeaderAccessory] holds (the live chip) sits before the gear.
 */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
) {
    val colors = LocalAppColors.current
    val accessory = LocalHeaderAccessory.current
    val navigation = when {
        onBack != null -> HeaderNavigation.Back
        onMenu != null -> HeaderNavigation.Menu
        else -> HeaderNavigation.None
    }
    SharedScreenHeader(
        title = title,
        modifier = modifier.background(colors.background).statusBarsPadding(),
        subtitle = subtitle,
        navigation = navigation,
        navigationDescription = when (navigation) {
            HeaderNavigation.Back -> stringResource(Res.string.cd_back)
            HeaderNavigation.Menu -> stringResource(Res.string.cd_schedule)
            else -> ""
        },
        onNavigate = onBack ?: onMenu ?: {},
        navigationModifier = Modifier.testTag(
            if (navigation == HeaderNavigation.Back) UiTags.HEADER_BACK else UiTags.HEADER_MENU,
        ),
        actions = {
            // Every header, not only those with a gear: the live chip is the only way back
            // to a folded live bar, and the detail screens (a song, a Bible chapter) have
            // no gear — on a phone in portrait, folding the bar there stranded it.
            Row(
                modifier = Modifier.padding(end = AppTheme.spacing.spacing12),
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                accessory?.invoke()
                onSettings?.let { GearButton(onClick = it, modifier = Modifier.testTag(UiTags.HEADER_SETTINGS)) }
            }
        },
    )
}

/** The header's settings gear: a Tile icon button. */
@Composable
fun GearButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        icon = vectorResource(IconsRes.drawable.ic_settings_outlined),
        contentDescription = stringResource(Res.string.cd_settings),
        onClick = onClick,
        modifier = modifier,
        style = IconButtonStyle.Tile,
        size = IconButtonSize.Small,
    )
}

