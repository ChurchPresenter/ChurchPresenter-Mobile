package com.church.presenter.churchpresentermobile.composables.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.defaults.ScreenHeaderDefaults
import com.church.presenter.churchpresentermobile.composables.model.HeaderNavigation
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_arrow_back
import com.church.presenter.churchpresentermobile.icons.ic_close
import com.church.presenter.churchpresentermobile.icons.ic_menu
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource

/**
 * A screen's title bar, from the Navigation board: Material3's [TopAppBar] restyled, 56dp
 * (64dp with a [subtitle]), on the page's own color. It adds no status-bar inset; the caller
 * places it.
 *
 * @param title the screen's name.
 * @param modifier applied to the bar.
 * @param subtitle a line under the title, such as a count.
 * @param navigation the button at the start: [HeaderNavigation.Back] in the primary color,
 *   [HeaderNavigation.Menu] or [HeaderNavigation.Close] in text-secondary, or none.
 * @param navigationDescription what a screen reader says for that button: "Back", "Menu", "Close".
 * @param onNavigate called when it is pressed.
 * @param navigationModifier applied to that button, such as a test tag.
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
    navigationModifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val colors = AppTheme.colors
    TopAppBar(
        title = { HeaderTitle(title, subtitle) },
        modifier = modifier.fillMaxWidth(),
        navigationIcon = { HeaderNavigationButton(navigation, navigationDescription, onNavigate, navigationModifier) },
        actions = actions,
        expandedHeight = if (subtitle != null) ScreenHeaderDefaults.HeightWithSubtitle else ScreenHeaderDefaults.Height,
        windowInsets = WindowInsets(0),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
            navigationIconContentColor = colors.secondary,
            titleContentColor = colors.text,
            actionIconContentColor = colors.secondary,
        ),
        contentPadding = PaddingValues(horizontal = ScreenHeaderDefaults.Padding),
    )
}

@Composable
private fun HeaderNavigationButton(
    navigation: HeaderNavigation,
    description: String,
    onNavigate: () -> Unit,
    modifier: Modifier,
) {
    when (navigation) {
        HeaderNavigation.Back -> IconButton(
            icon = vectorResource(IconsRes.drawable.ic_arrow_back),
            contentDescription = description,
            onClick = onNavigate,
            modifier = modifier,
            style = IconButtonStyle.Accent,
        )
        HeaderNavigation.Menu -> IconButton(
            icon = vectorResource(IconsRes.drawable.ic_menu),
            contentDescription = description,
            onClick = onNavigate,
            modifier = modifier,
        )
        HeaderNavigation.Close -> IconButton(
            icon = vectorResource(IconsRes.drawable.ic_close),
            contentDescription = description,
            onClick = onNavigate,
            modifier = modifier,
        )
        HeaderNavigation.None -> Unit
    }
}

@Composable
private fun HeaderTitle(title: String, subtitle: String?) {
    Column(verticalArrangement = Arrangement.Center) {
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = AppTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        subtitle?.let {
            Text(it, color = AppTheme.colors.muted, style = AppTheme.typography.caption, maxLines = 1)
        }
    }
}
