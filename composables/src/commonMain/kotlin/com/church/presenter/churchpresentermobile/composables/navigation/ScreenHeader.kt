package com.church.presenter.churchpresentermobile.composables.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.defaults.MobileIconButtonDefaults
import com.church.presenter.churchpresentermobile.composables.defaults.ScreenHeaderDefaults
import com.church.presenter.churchpresentermobile.composables.model.HeaderNavigation
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_arrow_back
import com.church.presenter.churchpresentermobile.icons.ic_menu
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource

/**
 * A screen's title bar, from the Navigation board: 56dp (64dp with a [subtitle]), on the
 * page's own color.
 *
 * @param title the screen's name.
 * @param modifier applied to the bar.
 * @param subtitle a line under the title, such as a count.
 * @param navigation the button at the start: [HeaderNavigation.Back] in the primary color,
 *   [HeaderNavigation.Menu] in text-secondary, or none.
 * @param navigationDescription what a screen reader says for that button: "Back", "Menu".
 * @param onNavigate called when it is pressed.
 * @param actions 48dp icon buttons at the end, such as the settings tile.
 */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    navigation: HeaderNavigation = HeaderNavigation.None,
    navigationDescription: String = "",
    onNavigate: () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = AppTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(if (subtitle != null) ScreenHeaderDefaults.HeightWithSubtitle else ScreenHeaderDefaults.Height)
            .padding(ScreenHeaderDefaults.Padding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when (navigation) {
            HeaderNavigation.Back -> IconButton(
                icon = vectorResource(IconsRes.drawable.ic_arrow_back),
                contentDescription = navigationDescription,
                onClick = onNavigate,
                style = IconButtonStyle.Accent,
            )
            HeaderNavigation.Menu -> IconButton(
                icon = vectorResource(IconsRes.drawable.ic_menu),
                contentDescription = navigationDescription,
                onClick = onNavigate,
            )
            HeaderNavigation.None -> Row(Modifier.size(ScreenHeaderDefaults.Padding, MobileIconButtonDefaults.Size)) {}
        }
        Column(
            modifier = Modifier.weight(1f).padding(horizontal = ScreenHeaderDefaults.Padding),
            verticalArrangement = Arrangement.Center,
        ) {
            BasicText(
                text = title,
                modifier = Modifier.semantics { heading() },
                style = AppTheme.typography.titleLarge.copy(color = colors.text),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            subtitle?.let {
                BasicText(it, style = AppTheme.typography.caption.copy(color = colors.muted), maxLines = 1)
            }
        }
        actions()
    }
}
