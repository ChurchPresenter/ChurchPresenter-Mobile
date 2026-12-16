package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.church.presenter.churchpresentermobile.composables.menu.Dropdown
import com.church.presenter.churchpresentermobile.composables.model.MenuEntry
import com.church.presenter.churchpresentermobile.model.CanvasFont
import com.church.presenter.churchpresentermobile.model.TextOptions
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.canvas_choose_font
import com.church.presenter.churchpresentermobile.strings.canvas_font_default
import com.church.presenter.churchpresentermobile.strings.canvas_font_handwriting
import com.church.presenter.churchpresentermobile.strings.canvas_font_mono
import com.church.presenter.churchpresentermobile.strings.canvas_font_sans
import com.church.presenter.churchpresentermobile.strings.canvas_text_size
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The text tool's font well and the size beside it, each opening a list to pick
 * from. Every font is listed in itself, so the list doubles as a preview.
 */
@Composable
internal fun FontRow(text: TextOptions, onChange: (TextOptions) -> Unit) {
    val fontLabel = stringResource(Res.string.canvas_choose_font)
    val sizeLabel = stringResource(Res.string.canvas_text_size)
    Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
        Dropdown(
            selectedKey = text.font.name,
            entries = CanvasFont.entries.map { MenuEntry.Item(it.name, stringResource(it.label())) },
            onSelect = { onChange(text.copy(font = CanvasFont.valueOf(it))) },
            label = null,
            modifier = Modifier.weight(1f).semantics { contentDescription = fontLabel },
        )
        Dropdown(
            selectedKey = text.size.toString(),
            entries = TextSizes.map { MenuEntry.Item(it.toString(), it.toString()) },
            onSelect = { onChange(text.copy(size = it.toInt())) },
            label = null,
            modifier = Modifier.width(AppTheme.sizes.size112).semantics { contentDescription = sizeLabel },
        )
    }
}

/** The sizes the text tool offers, from a caption to a slide title. */
private val TextSizes = listOf(14, 18, 24, 32, 40, 48, 64, 80)

private fun CanvasFont.label(): StringResource = when (this) {
    CanvasFont.SERIF -> Res.string.canvas_font_default
    CanvasFont.SANS -> Res.string.canvas_font_sans
    CanvasFont.MONO -> Res.string.canvas_font_mono
    CanvasFont.HANDWRITING -> Res.string.canvas_font_handwriting
}
