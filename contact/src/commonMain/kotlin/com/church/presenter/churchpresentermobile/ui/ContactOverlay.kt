package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.contact_us_title
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource

/**
 * The contact form over the whole app, with a Back arrow to the screen it covered.
 *
 * For a mode with no More tab to open it in — calendar mode, whose only screen is the planner.
 * Reached from Settings, where every mode offers Contact us.
 *
 * @param form The form itself; replaced only by tests, which have no ViewModel store to build its
 *   ViewModel in.
 */
@Composable
fun ContactOverlay(
    appVersion: String,
    onClose: () -> Unit,
    form: @Composable (Modifier) -> Unit = { ContactScreen(appVersion, modifier = it) },
) {
    AppBackHandler(enabled = true, onBack = onClose)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LocalAppColors.current.background)
            .testTag(UiTags.CONTACT_OVERLAY),
    ) {
        ScreenHeader(title = stringResource(Res.string.contact_us_title), onBack = onClose)
        HorizontalDivider()
        form(Modifier.weight(1f))
    }
}
