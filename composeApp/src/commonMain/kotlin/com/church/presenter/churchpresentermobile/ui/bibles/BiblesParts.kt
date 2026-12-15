package com.church.presenter.churchpresentermobile.ui.bibles

import androidx.compose.foundation.border
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.church.presenter.churchpresentermobile.bibleimport.BibleXmlFormat
import com.church.presenter.churchpresentermobile.bibleimport.catalog.Testament
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors

internal val MonoFamily: FontFamily = FontFamily.Monospace

/** "USFX", "Zefania XML", "Beblia XML" in their archive's hue. */
@Composable
internal fun FormatBadge(format: BibleXmlFormat, modifier: Modifier = Modifier) {
    val hue = LocalAppColors.current.hueOf(format)
    Text(
        text = format.label,
        color = hue.fg,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(hue.tint)
            .border(1.dp, hue.edge, RoundedCornerShape(6.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
    )
}

/** The small caps overline the design uses above every group: "ON THIS DEVICE", "1 · SOURCE FILE". */
@Composable
internal fun Overline(text: String, modifier: Modifier = Modifier, color: Color = LocalAppColors.current.muted) {
    Text(
        text = text.uppercase(),
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.09.em,
        modifier = modifier,
    )
}

/** A card: faint fill, hairline, 14 radius — every grouped block in the design. */
@Composable
internal fun BiblesCard(
    modifier: Modifier = Modifier,
    fill: Color = LocalAppColors.current.cardFill,
    edge: Color = LocalAppColors.current.cardEdge,
    radius: Dp = 14.dp,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(radius)
    Box(modifier = modifier.clip(shape).background(fill).border(1.dp, edge, shape)) { content() }
}

/** "Books ....... 66" — the label/value rows of the ready sheet and the convert screen. */
@Composable
internal fun FactRows(rows: List<Pair<String, @Composable RowScope.() -> Unit>>, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    BiblesCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            rows.forEachIndexed { index, (label, value) ->
                if (index > 0) HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(label, color = colors.muted, fontSize = 13.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) { value() }
                }
            }
        }
    }
}

/** The value half of a [FactRows] row, as plain semibold text. */
@Composable
internal fun FactValue(text: String) {
    Text(
        text = text,
        color = LocalAppColors.current.text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 16.dp),
    )
}

/** A thin rounded progress track: [fraction] of it filled in the accent. */
@Composable
internal fun ProgressTrack(fraction: Float, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    val colors = LocalAppColors.current
    val shape = RoundedCornerShape(height / 2)
    Box(modifier.fillMaxWidth().height(height).clip(shape).background(colors.cardEdge)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(height).clip(shape).background(colors.accent))
    }
}

/** The testament mark in a 36×36 tile, as each catalogue row leads with. */
@Composable
internal fun TestamentTile(testament: Testament, size: Dp = 36.dp) {
    val colors = LocalAppColors.current
    val fontSize: TextUnit = if (testament == Testament.FULL) 9.sp else 11.sp
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.tileFill),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = testament.label,
            color = colors.testamentColor(testament),
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            fontFamily = MonoFamily,
            letterSpacing = (-0.02).em,
        )
    }
}

/** A narrow vertical gap, for the few places a spacedBy would not read. */
@Composable
internal fun Gap(height: Dp) = Box(Modifier.width(1.dp).height(height))

/** In a pair of buttons the primary one is the wider — design 3c's `flex: 1.3` against `1`. */
internal const val PRIMARY_WEIGHT = 1.3f
