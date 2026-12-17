package com.church.presenter.churchpresentermobile.composables.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.defaults.MobileBottomSheetDefaults
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme

/**
 * A sheet sliding up from the bottom, from the Bottom sheet board: top corners 24, Level 4
 * over the scrim; full width on phones, 640dp at most on tablets. A tap on the scrim, back,
 * or dragging it down closes it. Material3's [ModalBottomSheet], restyled.
 *
 * The sheet draws its frame, handle and [title]; everything under them is the caller's
 * [body], so a sheet can hold actions, a form, a list or a screen of its own. The body is
 * given the sheet's full width and at most 90% of the screen's height, and arranges, pads
 * and scrolls itself: a list brings its own lazy column, actions their own padding.
 *
 * @param onDismiss called once it has closed.
 * @param modifier applied to the sheet.
 * @param title the sheet's title, over the body.
 * @param subtitle a muted line under the title.
 * @param dragHandle shows the handle at the top; the sheet can still be dragged without it.
 * @param body what the sheet holds: [SheetAction] rows, a form, a list, anything.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    dragHandle: Boolean = true,
    body: @Composable ColumnScope.() -> Unit,
) {
    val colors = AppTheme.colors
    val shape = AppTheme.shapes.radius24Top
    val window = LocalWindowInfo.current.containerSize.height
    val maxHeight = with(LocalDensity.current) { (window * MobileBottomSheetDefaults.MAX_HEIGHT_FRACTION).toDp() }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        sheetMaxWidth = MobileBottomSheetDefaults.MaxWidth,
        shape = shape,
        containerColor = colors.surface,
        contentColor = colors.text,
        tonalElevation = 0.dp,
        scrimColor = colors.scrim,
        // Drawn in the content instead, inside the hairline: Material applies its modifier
        // before it moves the sheet up, so an edge drawn there stays behind.
        dragHandle = null,
    ) {
        Column(
            Modifier
                .border(MobileBottomSheetDefaults.Hairline, colors.border, shape)
                .heightIn(max = maxHeight),
        ) {
            if (dragHandle) Handle() else Spacer(Modifier.height(MobileBottomSheetDefaults.TopPadding))
            if (title != null || subtitle != null) {
                Column(
                    Modifier.padding(
                        start = MobileBottomSheetDefaults.SidePadding + MobileBottomSheetDefaults.TextInset,
                        end = MobileBottomSheetDefaults.SidePadding + MobileBottomSheetDefaults.TextInset,
                        bottom = MobileBottomSheetDefaults.Gap,
                    ),
                ) {
                    title?.let { Text(it, style = AppTheme.typography.titleMedium) }
                    subtitle?.let { Text(it, color = colors.muted, style = AppTheme.typography.bodyMedium) }
                }
            }
            body()
        }
    }
}

/**
 * The board's padding for a sheet of [SheetAction] rows or a short form: 16 at the sides,
 * 24 under the last row, rows 10 apart, scrolling once it is taller than the sheet allows.
 * A body that is a list or a screen of its own does not use it.
 */
@Composable
fun SheetColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(
                start = MobileBottomSheetDefaults.SidePadding,
                end = MobileBottomSheetDefaults.SidePadding,
                bottom = MobileBottomSheetDefaults.BottomPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(MobileBottomSheetDefaults.Gap),
        content = content,
    )
}

/** The board's 32×4dp handle, 4dp under the top; Material's sheet does the dragging. */
@Composable
private fun Handle() {
    Box(Modifier.fillMaxWidth().height(MobileBottomSheetDefaults.HandleArea), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier
                .padding(top = MobileBottomSheetDefaults.HandleTop)
                .size(MobileBottomSheetDefaults.HandleWidth, MobileBottomSheetDefaults.HandleHeight)
                .background(AppTheme.colors.borderStrong, AppTheme.shapes.full),
        )
    }
}
