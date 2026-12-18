package com.church.presenter.churchpresentermobile.ui.canvas

import com.church.presenter.churchpresentermobile.model.CanvasBounds
import com.church.presenter.churchpresentermobile.model.CanvasElement
import com.church.presenter.churchpresentermobile.model.CanvasPoint
import com.church.presenter.churchpresentermobile.model.CanvasToolOptions
import com.church.presenter.churchpresentermobile.model.ImageSource
import com.church.presenter.churchpresentermobile.model.InkKind
import com.church.presenter.churchpresentermobile.model.LassoPicks
import com.church.presenter.churchpresentermobile.model.boundsOf
import com.church.presenter.churchpresentermobile.model.contains
import com.church.presenter.churchpresentermobile.viewmodel.CanvasIntent
import com.church.presenter.churchpresentermobile.viewmodel.PickableSources
import kotlin.math.hypot

/*
 * What the drawing tools in [ToolGestures] decide once a touch is over, pulled out
 * of the gesture lambdas and made `internal` so they can be tested with plain
 * values, without a pointer or a composition.
 */

/**
 * What a lasso can pick, by the lasso's "Picks" option: never a pixel eraser's mark,
 * and nothing locked unless Select is allowed locked elements.
 */
internal fun lassoCandidates(visible: List<CanvasElement>, options: CanvasToolOptions): List<CanvasElement> =
    visible.filter { element ->
        val ink = element is CanvasElement.Ink && element.kind != InkKind.ERASER
        when (options.lasso.picks) {
            LassoPicks.EVERYTHING -> element !is CanvasElement.Ink || ink
            LassoPicks.INK -> ink
            LassoPicks.OBJECTS -> element !is CanvasElement.Ink
        } && (!element.locked || options.select.selectLocked)
    }

/**
 * The shape a drag with the shape tool places: the box it spans, or a default one
 * where it ended if that is too small.
 */
internal fun draggedShape(points: List<CanvasPoint>): CanvasBounds =
    boundsOf(listOf(points.first(), points.last()))
        ?.takeIf { it.width >= MIN_SHAPE && it.height >= MIN_SHAPE }
        ?: defaultShapeAt(points.last())

/**
 * What a touch at [at] does with the text tool ([text]) or the sticky tool: tapping
 * a box or note of the tool's own kind types into it; anywhere else starts a new one.
 */
internal fun typeOrPlace(
    visible: List<CanvasElement>,
    at: CanvasPoint,
    text: Boolean,
    measure: (CanvasElement) -> CanvasBounds,
): CanvasIntent {
    val hit = visible.lastOrNull { element ->
        val kind = if (text) element is CanvasElement.Text else element is CanvasElement.Sticky
        kind && !element.locked && measure(element).contains(at)
    }
    return when {
        hit != null -> CanvasIntent.StartEditing(hit.id)
        text -> CanvasIntent.PlaceText(at)
        else -> CanvasIntent.PlaceSticky(at)
    }
}

/**
 * Where the image tool takes a picture from: a canvas saved when every source was
 * offered may still have one that is not, and that falls back to the photo library.
 */
internal fun insertableSource(source: ImageSource): ImageSource =
    source.takeIf { it in PickableSources } ?: ImageSource.PHOTOS

/**
 * What the eraser may take: unlocked strokes, never another eraser's mark, and
 * with [highlighterOnly] only highlighter strokes. Pictures, shapes and notes count
 * as strokes of no kind.
 */
internal fun erasable(visible: List<CanvasElement>, highlighterOnly: Boolean): List<CanvasElement> =
    visible.filter { element ->
        val kind = (element as? CanvasElement.Ink)?.kind
        val wanted = if (highlighterOnly) kind == InkKind.HIGHLIGHTER else kind != InkKind.ERASER
        wanted && !element.locked
    }

/** The shape a tap with the shape tool places: a default-sized one centred on the finger. */
internal fun defaultShapeAt(at: CanvasPoint) = CanvasBounds(
    left = at.x - DEFAULT_SHAPE_WIDTH / 2,
    top = at.y - DEFAULT_SHAPE_HEIGHT / 2,
    right = at.x + DEFAULT_SHAPE_WIDTH / 2,
    bottom = at.y + DEFAULT_SHAPE_HEIGHT / 2,
)

private const val DEFAULT_SHAPE_WIDTH = 200f
private const val DEFAULT_SHAPE_HEIGHT = 140f
private const val MIN_SHAPE = 20f

/**
 * [path] with points filled in so no two are more than [step] apart — a quick
 * swipe reports points far apart, and the eraser must not jump over what lies between.
 * `internal` only so it can be tested.
 */
internal fun densified(path: List<CanvasPoint>, step: Float): List<CanvasPoint> {
    if (path.size < 2 || step <= 0f) return path
    return path.zipWithNext().flatMap { (a, b) ->
        val gap = hypot(b.x - a.x, b.y - a.y)
        val count = (gap / step).toInt().coerceAtLeast(1)
        (0 until count).map { i ->
            val t = i.toFloat() / count
            CanvasPoint(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
        }
    } + path.last()
}
