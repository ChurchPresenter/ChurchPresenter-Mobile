package com.church.presenter.churchpresentermobile

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.window.ComposeUIViewController
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.AppTab
import com.church.presenter.churchpresentermobile.ui.BackgroundPasteboardClipboard
import com.church.presenter.churchpresentermobile.util.Logger
import com.church.presenter.churchpresentermobile.util.isDebugBuild
import platform.UIKit.UIViewController

fun mainViewController(): UIViewController {
    Logger.enabled = isDebugBuild
    return ComposeUIViewController(configure = { KeyboardInsetResync.install() }) {
        // Pastes must not read the pasteboard on the main thread — see BackgroundPasteboardClipboard.
        CompositionLocalProvider(LocalClipboard provides remember { BackgroundPasteboardClipboard() }) {
            App()
        }
    }
}

/**
 * Called from Swift's onOpenURL handler to process a churchpresenter:// deep link.
 * Writes parsed settings to storage; the running App() picks them up via
 * DeepLinkHandler.appliedCount.
 */
fun handleDeepLinkUrl(url: String) {
    DeepLinkHandler.handle(url, AppSettings())
}

/**
 * Called from Swift's application(_:performActionForShortcutItem:completionHandler:)
 * when the user activates a home-screen quick action.
 *
 * @param tab  "songs" | "bible"
 */
fun navigateToTab(tab: String) {
    when (tab) {
        "songs" -> TabNavigationHandler.navigateTo(AppTab.SONGS)
        "bible" -> TabNavigationHandler.navigateTo(AppTab.BIBLE)
    }
}
