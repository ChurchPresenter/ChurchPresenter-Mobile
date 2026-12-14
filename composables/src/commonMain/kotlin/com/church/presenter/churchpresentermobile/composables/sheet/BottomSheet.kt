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
 * Actions for an item, or a short form, sliding up from the bottom, from the Bottom sheet
 * board. Top corners 24, Level 4 over the scrim; full width on phones, 640dp at most on
 * tablets; as tall as its content up to 90% of the screen, then it scrolls. A tap on the
 * scrim, back, or dragging it down closes it. Material3's [ModalBottomSheet], restyled.
 *
 * @param onDismiss called once it has closed.
 * @param modifier applied to the sheet.
 * @param title the sheet's title.
 * @param body a muted line under the title.
 * @param dragHandle shows the handle at the top; the sheet can still be dragged without it.
 * @param content [SheetAction] rows, or a form with full-width buttons at the bottom.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    body: String? = null,
    dragHandle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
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
                .padding(
                    start = MobileBottomSheetDefaults.SidePadding,
                    end = MobileBottomSheetDefaults.SidePadding,
                    bottom = MobileBottomSheetDefaults.BottomPadding,
                ),
        ) {
            if (dragHandle) Handle() else Spacer(Modifier.height(MobileBottomSheetDefaults.TopPadding))
            Column(
                Modifier
                    .heightIn(max = maxHeight)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(MobileBottomSheetDefaults.Gap),
            ) {
                if (title != null || body != null) {
                    Column(Modifier.padding(horizontal = MobileBottomSheetDefaults.TextInset)) {
                        title?.let { Text(it, style = AppTheme.typography.titleMedium) }
                        body?.let { Text(it, color = colors.muted, style = AppTheme.typography.bodyMedium) }
                    }
                }
                content()
            }
        }
    }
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
