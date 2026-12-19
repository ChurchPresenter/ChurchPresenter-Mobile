package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_close_outlined
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.calendar_close
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** A sheet's title row: bold title, optional subtitle, and a round close button on the right. */
@Composable
internal fun SheetTitle(title: String, onClose: () -> Unit, modifier: Modifier = Modifier, subtitle: String? = null) {
    val colors = LocalAppColors.current
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = title,
                style = AppTheme.typography.titleSmall.copy(color = colors.text),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) MutedText(subtitle)
        }
        IconButton(
            icon = vectorResource(IconsRes.drawable.ic_close_outlined),
            contentDescription = stringResource(Res.string.calendar_close),
            onClick = onClose,
            modifier = Modifier.testTag(SheetTags.SHEET_CLOSE),
            style = IconButtonStyle.Tile,
            size = IconButtonSize.ExtraSmall,
        )
    }
}
