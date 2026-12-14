package com.church.presenter.churchpresentermobile.composables.sheet

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.church.presenter.churchpresentermobile.composables.defaults.BottomSheetDefaults
import com.church.presenter.churchpresentermobile.composables.foundation.EaseOut
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import kotlinx.coroutines.launch

/** The Bottom sheet board's close: ease-in. */
private val EaseIn = CubicBezierEasing(BottomSheetDefaults.EASE_IN_X, 0f, 1f, 1f)

/** Whether a drag that has moved the sheet [dragged] px down (of [height]) closes it on release. */
internal fun closesOnRelease(dragged: Float, height: Int): Boolean =
    height > 0 && dragged > height * BottomSheetDefaults.CLOSE_FRACTION

/**
 * Actions for an item, or a short form, sliding up from the bottom, from the Bottom sheet
 * board. Top corners 24, Level 4 over the scrim; full width on phones, 640dp at most on
 * tablets; as tall as its content up to 90% of the screen, then it scrolls. A tap on the
 * scrim, back, or dragging it down closes it. Built on foundation, not Material's sheet.
 *
 * @param onDismiss called once it has closed.
 * @param modifier applied to the sheet.
 * @param title the sheet's title.
 * @param body a muted line under the title.
 * @param dragHandle shows the handle at the top; the sheet can still be dragged without it.
 * @param content [SheetAction] rows, or a form with full-width buttons at the bottom.
 */
@Composable
fun BottomSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    body: String? = null,
    dragHandle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        SheetLayout(onDismiss, modifier, title, body, dragHandle, content)
    }
}

/** The scrim and the sheet, without the window: what a screenshot captures. */
@Composable
internal fun SheetLayout(
    onDismiss: () -> Unit,
    modifier: Modifier,
    title: String?,
    body: String?,
    dragHandle: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = AppTheme.colors
    val scope = rememberCoroutineScope()
    var height by remember { mutableIntStateOf(0) }
    // 1 is fully down, 0 is open.
    val offset = remember { Animatable(1f) }
    LaunchedEffect(Unit) { offset.animateTo(0f, tween(BottomSheetDefaults.OPEN_MILLIS, easing = EaseOut)) }
    val close: () -> Unit = {
        scope.launch {
            offset.animateTo(1f, tween(BottomSheetDefaults.CLOSE_MILLIS, easing = EaseIn))
            onDismiss()
        }
    }
    val moveBy: (Float) -> Unit = { delta ->
        if (height > 0) scope.launch { offset.snapTo((offset.value + delta / height).coerceIn(0f, 1f)) }
    }
    val settle: suspend () -> Unit = {
        if (closesOnRelease(offset.value * height, height)) {
            close()
        } else {
            offset.animateTo(0f, tween(BottomSheetDefaults.CLOSE_MILLIS, easing = EaseOut))
        }
    }
    val drag = rememberDraggableState(moveBy)
    // Dragging the content: once it cannot scroll further up, the pull moves the sheet.
    val contentDrag = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y >= 0f || offset.value <= 0f) return Offset.Zero
                moveBy(available.y)
                return Offset(0f, available.y)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y <= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                moveBy(available.y)
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (offset.value > 0f) {
                    settle()
                    return available
                }
                return Velocity.Zero
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        val maxHeight = maxHeight * BottomSheetDefaults.MAX_HEIGHT_FRACTION
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 1f - offset.value }
                .background(colors.scrim)
                .clickable(remember { MutableInteractionSource() }, null, onClickLabel = null, onClick = close),
        )
        val shape = AppTheme.shapes.radius24Top
        Column(
            modifier = modifier
                .widthIn(max = BottomSheetDefaults.MaxWidth)
                .fillMaxWidth()
                .heightIn(max = maxHeight)
                .onSizeChanged { height = it.height }
                .graphicsLayer { translationY = offset.value * height }
                .shadow(AppTheme.elevation.level4, shape)
                .background(colors.surface, shape)
                .border(BottomSheetDefaults.Hairline, colors.border, shape)
                .draggable(
                    state = drag,
                    orientation = Orientation.Vertical,
                    onDragStopped = { settle() },
                )
                .nestedScroll(contentDrag)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(
                    start = BottomSheetDefaults.SidePadding,
                    end = BottomSheetDefaults.SidePadding,
                    bottom = BottomSheetDefaults.BottomPadding,
                ),
        ) {
            if (dragHandle) Handle() else Box(Modifier.height(BottomSheetDefaults.TopPadding))
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(BottomSheetDefaults.Gap),
            ) {
                if (title != null || body != null) {
                    Column(Modifier.padding(horizontal = BottomSheetDefaults.TextInset)) {
                        title?.let { BasicText(it, style = AppTheme.typography.titleMedium.copy(color = colors.text)) }
                        body?.let { BasicText(it, style = AppTheme.typography.bodyMedium.copy(color = colors.muted)) }
                    }
                }
                content()
            }
        }
    }
}

/** The 32×4dp handle, in a 48dp-tall drag area at the top. */
@Composable
private fun Handle() {
    Box(Modifier.fillMaxWidth().height(BottomSheetDefaults.HandleArea), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier
                .padding(top = BottomSheetDefaults.HandleTop)
                .size(BottomSheetDefaults.HandleWidth, BottomSheetDefaults.HandleHeight)
                .background(AppTheme.colors.borderStrong, AppTheme.shapes.full),
        )
    }
}
