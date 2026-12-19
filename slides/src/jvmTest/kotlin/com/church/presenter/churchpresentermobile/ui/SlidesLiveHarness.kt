package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode

/** Shows [content] under a theme the test can change while the screen is open. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.showThemed(mode: () -> ThemeMode, content: @Composable () -> Unit) = setContent {
    AppTheme(themeMode = mode()) { content() }
}

/** Gives [content] a place to keep the view model a screen makes for itself. */
@Composable
internal fun WithViewModelStore(content: @Composable () -> Unit) {
    val owner = remember {
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
    }
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner, content = content)
}
