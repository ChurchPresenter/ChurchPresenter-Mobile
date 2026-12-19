package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.viewmodel.WebViewModel

/** Setup for the web-page screen, driven through its real ViewModel. */
internal fun viewModel(sender: FakeWsSender = FakeWsSender()) =
    WebViewModel(AppSettings(InMemorySettingsStorage()), sender)

/** Shows the tab with [vm] already in its store, so a test can read what the tab did to it. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.showWeb(vm: WebViewModel) {
    val owner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore().apply { put("web", vm) }
    }
    val settings = AppSettings(InMemorySettingsStorage())
    showScreen {
        CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
            WebScreen(appSettings = settings, eventService = FakeWsSender())
        }
    }
}

/** Types an address and saves it, returning the id it was given. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.bookmark(vm: WebViewModel, url: String): String {
    type(UiTags.WEB_URL, url)
    click(UiTags.WEB_ADD_BOOKMARK)
    return vm.bookmarks.value.last().id
}
