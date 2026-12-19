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
import com.church.presenter.churchpresentermobile.viewmodel.AnnouncementsViewModel

/** Shows the tab with [vm] already in its store, so a test can read what the tab did to it. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.showAnnouncements(vm: AnnouncementsViewModel) {
    val owner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore().apply { put("announcements", vm) }
    }
    val settings = AppSettings(InMemorySettingsStorage())
    showScreen {
        CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
            AnnouncementsScreen(appSettings = settings, eventService = FakeWsSender())
        }
    }
}
