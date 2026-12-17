package com.church.presenter.churchpresentermobile.ui.bibles

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.church.presenter.churchpresentermobile.bibleimport.BibleXmlFormat
import com.church.presenter.churchpresentermobile.bibleimport.catalog.BibleSource
import com.church.presenter.churchpresentermobile.bibleimport.catalog.Testament
import com.church.presenter.churchpresentermobile.ui.theme.AppColors

/**
 * One Bible archive's hue, as the theme's `source*` tokens give it: full strength on its format
 * badge, testament mark and source-list dot, with a [tint] behind and an [edge] around it — so a
 * row says where it came from at a glance.
 */
@Immutable
internal data class SourceHue(val fg: Color, val tint: Color, val edge: Color)

internal fun AppColors.hueOf(format: BibleXmlFormat): SourceHue = when (format) {
    BibleXmlFormat.USFX -> SourceHue(sourceUsfx, sourceUsfxTint, sourceUsfxEdge)
    BibleXmlFormat.ZEFANIA -> SourceHue(sourceZefania, sourceZefaniaTint, sourceZefaniaEdge)
    BibleXmlFormat.BEBLIA -> SourceHue(sourceBeblia, sourceBebliaTint, sourceBebliaEdge)
}

internal fun AppColors.hueOf(source: BibleSource): SourceHue = hueOf(source.format)

/** The testament mark's color: green for a whole Bible, blue for NT, amber for OT. */
internal fun AppColors.testamentColor(testament: Testament): Color = when (testament) {
    Testament.FULL -> accent
    Testament.NEW -> sourceUsfx
    Testament.OLD -> sourceBeblia
}

/** Behind an error's icon: the danger color at 12% on dark, 8% on light. */
internal val AppColors.errorTint: Color get() = danger.copy(alpha = if (isDark) 0.12f else 0.08f)
