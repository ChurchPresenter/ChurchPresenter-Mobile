package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.church.presenter.churchpresentermobile.ui.HeaderAction
import com.church.presenter.churchpresentermobile.ui.PhoneHeader
import kotlin.test.Test

/** A phone's settings header with the words and text sizes that once broke its buttons over two lines. */
class SettingsHeaderScreenshotTest {

    private fun header(state: String, back: String, title: String, action: String, fontScale: Float = 1f) =
        screenshot("settings-header__$state") {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                PhoneHeader(title, back, action = { HeaderAction(action, onClick = {}) }, onBack = {})
            }
        }

    @Test
    fun page() = header("page", "Settings", "Display", "Save")

    @Test
    fun longWords() = header("long-words", "Einstellungen", "Anzeige", "Speichern")

    @Test
    fun largeText() = header("large-text", "Settings", "Display", "Save", fontScale = 1.5f)

    @Test
    fun longTitle() = header("long-title", "Settings", "A page whose name is far too long", "Save")
}
