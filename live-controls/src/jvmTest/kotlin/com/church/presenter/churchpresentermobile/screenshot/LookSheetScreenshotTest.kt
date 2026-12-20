package com.church.presenter.churchpresentermobile.screenshot

import com.church.presenter.churchpresentermobile.model.SlideTextSize
import com.church.presenter.churchpresentermobile.model.SlideTheme
import com.church.presenter.churchpresentermobile.ui.standalone.LookSheet
import com.church.presenter.churchpresentermobile.ui.standalone.LookSheetContent
import kotlin.test.Test

/** The look sheet, for a new look and for a saved one being changed. */
class LookSheetScreenshotTest {

    @Test
    fun lookSheet() = screenshot("look-sheet__default") {
        LookSheetContent(
            theme = SlideTheme(),
            onThemeChange = {},
            showChords = false,
            onShowChordsChange = {},
            textSize = SlideTextSize.MEDIUM,
            onTextSizeChange = {},
            onSaveTheme = {},
        )
    }

    /** A saved look in use: its name is already in the field, so Save updates it. */
    @Test
    fun lookSheetEditingSaved() = screenshot("look-sheet__editing-saved") {
        LookSheetContent(
            theme = SlideTheme(),
            onThemeChange = {},
            showChords = false,
            onShowChordsChange = {},
            textSize = SlideTextSize.MEDIUM,
            onTextSizeChange = {},
            onSaveTheme = {},
            lookName = "Sunday",
        )
    }

    /** In its sheet: where the handle, the insets and the height are. */
    @Test
    fun lookSheetOpened() = screenshot("look-sheet__opened", dialog = true) {
        LookSheet(
            theme = SlideTheme(),
            onThemeChange = {},
            showChords = false,
            onShowChordsChange = {},
            textSize = SlideTextSize.MEDIUM,
            onTextSizeChange = {},
            onSaveTheme = {},
            onDismiss = {},
        )
    }
}
