package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_close_outlined
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.calendar_close
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource

/** A sheet's title row: bold title, optional subtitle, and a round close button on the right. */
@Composable
internal fun SheetTitle(title: String, onClose: () -> Unit, modifier: Modifier = Modifier, subtitle: String? = null) {
    val colors = LocalAppColors.current
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                color = colors.text,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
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

/** A selectable card with a radio dot, a title and a line under it — "Start from" options. */
@Composable
internal fun ChoiceCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    CalendarCard(modifier = modifier, selected = selected, onClick = onClick) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(RoundedCornerShape(9.dp))
                .border(1.5.dp, if (selected) colors.accent else colors.borderStrong, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(modifier = Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(colors.accent))
        }
        Column(modifier = Modifier.weight(1f)) {
            TitleText(title, size = 14)
            MutedText(subtitle)
        }
    }
}

