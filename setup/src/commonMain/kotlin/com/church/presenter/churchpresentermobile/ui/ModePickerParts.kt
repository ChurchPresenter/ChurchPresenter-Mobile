package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_arrow_forward
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.start_continue_with
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

@Composable
internal fun cardBrush(selected: Boolean, tint: Color): Brush {
    val card = LocalAppColors.current.surface
    return if (selected) {
        Brush.verticalGradient(listOf(tint.copy(alpha = 0.13f), tint.copy(alpha = 0.04f)))
    } else {
        Brush.verticalGradient(listOf(card, card))
    }
}

@Composable
internal fun ContinueButton(mode: AppMode, onClick: () -> Unit, modifier: Modifier = Modifier) {
    StandardButton(
        text = stringResource(Res.string.start_continue_with, stringResource(mode.titleRes())),
        onClick = onClick,
        modifier = modifier.testTag(UiTags.MODE_CONTINUE),
        icon = vectorResource(IconsRes.drawable.ic_arrow_forward),
    )
}
