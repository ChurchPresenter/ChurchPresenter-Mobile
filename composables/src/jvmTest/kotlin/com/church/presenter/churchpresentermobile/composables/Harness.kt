package com.church.presenter.churchpresentermobile.composables

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode

/** Composes [content] in the app theme, light unless [dark]. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.themed(dark: Boolean = false, content: @Composable () -> Unit) {
    setContent { AppTheme(if (dark) ThemeMode.DARK else ThemeMode.LIGHT) { content() } }
}
