package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_arrow_back
import com.church.presenter.churchpresentermobile.icons.ic_menu
import com.church.presenter.churchpresentermobile.icons.ic_settings_outlined
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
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
 * Shared top header for content screens in the redesign.
 *
 * Layouts:
 *  - Root (Songs): [onMenu] hamburger + app title (18/700) + [onSettings] gear.
 *  - Root (Bible/Media/Present/Q&A): screen title (20/700) + gear.
 *  - Detail: [onBack] accent back arrow + title (+ optional [subtitle]).
 */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    largeTitle: Boolean = true,
    onBack: (() -> Unit)? = null,
    onMenu: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
) {
    val colors = LocalAppColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            onBack != null -> {
                IconButton(
                    icon = vectorResource(IconsRes.drawable.ic_arrow_back),
                    contentDescription = stringResource(Res.string.cd_back),
                    onClick = onBack,
                    modifier = Modifier.testTag(UiTags.HEADER_BACK),
                    style = IconButtonStyle.Accent,
                )
                Spacer(Modifier.width(AppTheme.spacing.spacing04))
            }
            onMenu != null -> {
                IconButton(
                    icon = vectorResource(IconsRes.drawable.ic_menu),
                    contentDescription = stringResource(Res.string.cd_schedule),
                    onClick = onMenu,
                    modifier = Modifier.testTag(UiTags.HEADER_MENU),
                )
                Spacer(Modifier.width(AppTheme.spacing.spacing04))
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.text,
                fontSize = if (largeTitle) 20.sp else 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.03).em,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    color = colors.muted,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Every header, not only those with a gear: the live chip is the only way back
        // to a folded live bar, and the detail screens (a song, a Bible chapter) have
        // no gear — on a phone in portrait, folding the bar there stranded it.
        LocalHeaderAccessory.current?.let { accessory ->
            Spacer(Modifier.width(12.dp))
            accessory()
        }
        if (onSettings != null) {
            Spacer(Modifier.width(12.dp))
            GearButton(onClick = onSettings, modifier = Modifier.testTag(UiTags.HEADER_SETTINGS))
        }
    }
}

/** The header's settings gear: a Tile icon button. */
@Composable
fun GearButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconTileButton(
        icon = vectorResource(IconsRes.drawable.ic_settings_outlined),
        contentDescription = stringResource(Res.string.cd_settings),
        onClick = onClick,
        modifier = modifier,
    )
}

/**
 * An icon button for headers, drawers and rows: the shared [IconButton], a Tile (surface
 * and hairline) unless [style] says otherwise, at one of Material 3's [size]s.
 */
@Composable
fun IconTileButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: IconButtonStyle = IconButtonStyle.Tile,
    size: IconButtonSize = IconButtonSize.Small,
) {
    IconButton(
        icon = icon,
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        style = style,
        size = size,
    )
}
