package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_keyboard_arrow_left
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.cd_back
import com.church.presenter.churchpresentermobile.strings.settings_title
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** The most of a phone's header [HeaderAction] may take. */
private const val ACTION_MAX_SHARE = 0.4f

/** The part of a phone's header the way back always leaves for the title. */
private const val TITLE_MIN_SHARE = 0.2f

/** Save or Done, looking like the Back link at the other end of the header and ending at the page's edge. */
@Composable
internal fun HeaderAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = LocalAppColors.current.accent,
        style = AppTheme.typography.bodyLargeSemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .clip(AppTheme.shapes.radius08)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = AppTheme.spacing.spacing06),
    )
}

/**
 * The top bar, fixed over what scrolls: on a phone the way back to the menu, the name and
 * [action] (Save on a page, Done on the menu); on a tablet the name on the left and [action] on the right.
 */
@Composable
internal fun SettingsHeader(
    title: String,
    action: @Composable () -> Unit,
    onBack: (() -> Unit)?,
    twoPane: Boolean,
) {
    if (twoPane) {
        TabletHeader(title, action)
    } else {
        PhoneHeader(title, backLabel = stringResource(Res.string.settings_title), action = action, onBack = onBack)
    }
}

@Composable
private fun TabletHeader(title: String, action: @Composable () -> Unit) {
    Column(modifier = Modifier.statusBarsPadding()) {
        Row(
            modifier = Modifier.fillMaxWidth().height(68.dp).padding(horizontal = AppTheme.spacing.spacing40),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                color = LocalAppColors.current.text,
                style = AppTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            action()
        }
        HorizontalDivider()
    }
}

/**
 * A phone's header, always one line high.
 *
 * The way back and [action] take the width their words need, whatever the language or text size, and
 * [title] is centered in the header for as long as it fits between them. After that it moves over, then
 * is cut short: the two buttons are what has to stay readable.
 */
@Composable
internal fun PhoneHeader(
    title: String,
    backLabel: String,
    action: @Composable () -> Unit,
    onBack: (() -> Unit)?,
) {
    val spacing = AppTheme.spacing.spacing08
    Layout(
        contents = listOf(
            { if (onBack != null) BackLink(backLabel, onBack) },
            {
                Text(
                    text = title,
                    color = LocalAppColors.current.text,
                    style = AppTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            action,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(52.dp)
            .padding(start = AppTheme.spacing.spacing16, end = AppTheme.spacing.spacing20),
    ) { (backs, titles, actions), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val gap = spacing.roundToPx()
        fun upTo(maxWidth: Int) = Constraints(maxWidth = maxWidth.coerceAtLeast(0), maxHeight = height)

        val end = actions.map { it.measure(upTo((width * ACTION_MAX_SHARE).toInt())) }
        val endWidth = end.maxOfOrNull { it.width + gap } ?: 0
        val start = backs.map { it.measure(upTo(width - endWidth - gap - (width * TITLE_MIN_SHARE).toInt())) }
        val startWidth = start.maxOfOrNull { it.width + gap } ?: 0
        val name = titles.single().measure(upTo(width - startWidth - endWidth))

        layout(width, height) {
            start.forEach { it.placeRelative(0, (height - it.height) / 2) }
            end.forEach { it.placeRelative(width - it.width, (height - it.height) / 2) }
            val centered = (width - name.width) / 2
            name.placeRelative(
                centered.coerceIn(startWidth, width - endWidth - name.width),
                (height - name.height) / 2,
            )
        }
    }
}

/** The way back to the menu: an arrow and the menu's name. */
@Composable
private fun BackLink(label: String, onClick: () -> Unit) {
    val accent = LocalAppColors.current.accent
    Row(
        modifier = Modifier
            .clip(AppTheme.shapes.radius08)
            .testTag(UiTags.SETTINGS_BACK)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = AppTheme.spacing.spacing06),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = vectorResource(IconsRes.drawable.ic_keyboard_arrow_left),
            contentDescription = stringResource(Res.string.cd_back),
            tint = accent,
            modifier = Modifier.size(24.dp),
        )
        Text(
            label,
            color = accent,
            style = AppTheme.typography.bodyLargeSemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
