package com.church.presenter.churchpresentermobile.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_image_outlined
import com.church.presenter.churchpresentermobile.model.BorderStyle
import com.church.presenter.churchpresentermobile.model.CanvasBounds
import com.church.presenter.churchpresentermobile.model.CanvasElement
import com.church.presenter.churchpresentermobile.model.ImageSource
import com.church.presenter.churchpresentermobile.model.InkKind
import com.church.presenter.churchpresentermobile.model.ShapeFill
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.canvas_image_camera
import com.church.presenter.churchpresentermobile.strings.canvas_image_clipboard
import com.church.presenter.churchpresentermobile.strings.canvas_image_file
import com.church.presenter.churchpresentermobile.strings.canvas_image_photo
import com.church.presenter.churchpresentermobile.strings.canvas_pasted_image
import com.church.presenter.churchpresentermobile.ui.theme.AppColors
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.viewmodel.CanvasIntent
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import kotlin.math.PI
import kotlin.math.tan

/**
 * Draws one [element] at its place on the page. Positions are in dp; the board
 * scales the whole page for zoom, so nothing here knows the zoom level.
 *
 * @param editing Whether this text box or note is being typed into, which swaps
 *   its text for a field.
 * @param onTextBounds Where a text box landed once laid out, for its selection frame.
 */
@Composable
internal fun CanvasElementView(
    element: CanvasElement,
    editing: Boolean,
    paths: InkPaths,
    onIntent: (CanvasIntent) -> Unit,
    onTextBounds: (String, CanvasBounds) -> Unit,
) {
    val tagged = Modifier.testTag(CanvasTags.element(element.id))
    when (element) {
        is CanvasElement.Text -> TextElement(element, editing, onIntent, onTextBounds, tagged)
        is CanvasElement.Ink -> InkElement(element, paths, tagged)
        is CanvasElement.Image -> ImageElement(element, tagged)
        is CanvasElement.Shape -> ShapeElement(element, tagged)
        is CanvasElement.Sticky -> StickyElement(element, editing, onIntent, tagged)
    }
}

/** A stroke, drawn over the whole page so it can go anywhere on it. */
@Composable
private fun InkElement(element: CanvasElement.Ink, paths: InkPaths, modifier: Modifier) {
    val colors = AppTheme.colors
    val path = paths.path(element.pathData)
    val highlight = element.highlight
    val color = when {
        // A pixel eraser paints the board back over whatever it crossed.
        element.kind == InkKind.ERASER -> paperColor(colors.isDark)
        highlight != null && element.custom == null -> highlightColor(highlight)
        else -> inkColor(element.ink, element.custom, colors.isDark)
    }
    val middle = path.getBounds().center
    Canvas(modifier.fillMaxSize()) {
        // Turned about the middle of the stroke, which is the middle of its selection frame.
        val pivot = Offset((element.x + middle.x).dp.toPx(), (element.y + middle.y).dp.toPx())
        rotate(element.angle, pivot) {
            translate(element.x.dp.toPx(), element.y.dp.toPx()) {
                scale(density, pivot = Offset.Zero) {
                    drawPath(
                        path = path,
                        color = color,
                        alpha = element.opacity,
                        style = Stroke(
                            width = element.width,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = if (element.dashed) {
                                PathEffect.dashPathEffect(floatArrayOf(element.width * DASH, element.width * GAP))
                            } else {
                                null
                            },
                        ),
                    )
                }
            }
        }
    }
}

private const val DASH = 3f
private const val GAP = 2.5f

/** A dashed outline's dash and gap, as multiples of its width. */
private const val OUTLINE_DASH = 3f
private const val OUTLINE_GAP = 2f

/**
 * A placed picture: the photo it holds, cropped to fill its frame, or — while it
 * decodes, or for one saved before pictures were real — the design's placeholder,
 * a striped card naming the file or where it came from. Rounded corners, shadow,
 * opacity, flip, turning and Remove background all show on either.
 */
@Composable
private fun ImageElement(element: CanvasElement.Image, modifier: Modifier) {
    val colors = AppTheme.colors
    val shape = if (element.rounded) RoundedElementShape else RectangleShape
    val picture by rememberPicture(element.photo)
    val bitmap = picture
    Box(
        modifier = modifier
            .offset(element.x.dp, element.y.dp)
            .size(element.width.dp, element.height.dp)
            .rotate(element.rotation + element.angle)
            .alpha(element.opacity)
            .then(if (element.shadow) Modifier.shadow(10.dp, shape) else Modifier)
            .clip(shape)
            .then(if (element.cutOut || bitmap != null) Modifier else Modifier.stripes(colors))
            .then(
                when {
                    element.cutOut -> Modifier.dashedOutline(colors.border, shape)
                    bitmap != null -> Modifier
                    else -> Modifier.border(1.dp, colors.border, shape)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        val flip = if (element.flipped) Modifier.scale(scaleX = -1f, scaleY = 1f) else Modifier
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = flip.fillMaxSize(),
            )
        } else {
            PicturePlaceholder(element, flip)
        }
    }
}

/** The striped card's label: an icon over "Pasted image" and where the picture came from. */
@Composable
private fun PicturePlaceholder(element: CanvasElement.Image, modifier: Modifier) {
    val colors = AppTheme.colors
    val name = element.fileName.ifEmpty { element.source?.let { stringResource(it.placeholderName()) }.orEmpty() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
        modifier = modifier,
    ) {
        Image(
            imageVector = vectorResource(IconsRes.drawable.ic_image_outlined),
            contentDescription = null,
            colorFilter = ColorFilter.tint(colors.muted),
            modifier = Modifier.size(20.dp),
        )
        BasicText(
            text = stringResource(Res.string.canvas_pasted_image) + "\n" + name,
            style = AppTheme.typography.labelSmall.copy(color = colors.muted, textAlign = TextAlign.Center),
        )
    }
}

/** What a picture brought in from [this] is called until it has a file name of its own. `internal` for its test. */
internal fun ImageSource.placeholderName() = when (this) {
    ImageSource.CLIPBOARD -> Res.string.canvas_image_clipboard
    ImageSource.PHOTOS -> Res.string.canvas_image_photo
    ImageSource.CAMERA -> Res.string.canvas_image_camera
    ImageSource.FILES -> Res.string.canvas_image_file
}

/** The design's diagonal stripes behind a placeholder picture. */
private fun Modifier.stripes(colors: AppColors): Modifier = drawBehind {
    val (band0, band1) = pictureStripes(colors.isDark)
    drawRect(band0)
    val stripe = 14.dp.toPx()
    clipRect {
        var start = -size.height
        while (start < size.width) {
            val band = Path().apply {
                moveTo(start, 0f)
                lineTo(start + stripe, 0f)
                lineTo(start + stripe + size.height, size.height)
                lineTo(start + size.height, size.height)
                close()
            }
            drawPath(band, band1)
            start += stripe * 2
        }
    }
}

/** A dashed edge along [shape], for a shape with a dashed border or a picture cut out of its backdrop. */
private fun Modifier.dashedOutline(color: Color, shape: Shape, width: Float = 1.5f): Modifier = drawBehind {
    val stroke = width.dp.toPx()
    drawOutline(
        outline = shape.createOutline(size, layoutDirection, this),
        color = color,
        style = Stroke(
            width = stroke,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(stroke * OUTLINE_DASH, stroke * OUTLINE_GAP)),
        ),
    )
}

@Composable
private fun ShapeElement(element: CanvasElement.Shape, modifier: Modifier) {
    val colors = AppTheme.colors
    val outline = inkColor(element.ink, element.custom, colors.isDark)
    val fill = element.fillCustom?.let { inkColor(element.ink, it, colors.isDark) }
        ?: shapeFillColor(element.fill).takeIf { element.fill != ShapeFill.NONE }
    val shape = canvasShape(element.shape)
    val border = when (element.border) {
        BorderStyle.SOLID -> Modifier.border(element.borderWidth.dp, outline, shape)
        BorderStyle.DASHED -> Modifier.dashedOutline(outline, shape, element.borderWidth)
        BorderStyle.NONE -> Modifier
    }
    Box(
        modifier = modifier
            .offset(element.x.dp, element.y.dp)
            .size(element.width.dp, element.height.dp)
            .rotate(element.angle)
            .alpha(element.opacity)
            .skewed(element.skewX, element.skewY)
            .clip(shape)
            // Solid: how see-through a shape is, is its opacity alone. It used to be an 18% tint
            // whatever the opacity said, so a shape at 100% still showed the board through it.
            .background(fill ?: Color.Transparent)
            .then(border),
        contentAlignment = Alignment.Center,
    ) {
        if (element.text.isNotEmpty()) {
            BasicText(
                text = element.text,
                style = (if (fill != null) FilledShapeLabel else ShapeLabel).copy(
                    color = fill?.let(::textOn) ?: colors.text,
                ),
                modifier = Modifier.padding(AppTheme.spacing.spacing12),
            )
        }
    }
}

/**
 * Leans everything drawn after it — the outline, the fill and the words — by
 * [xDegrees] sideways and [yDegrees] up or down, about the middle. Only the
 * drawing leans: the selection frame stays the upright box, as it does for a
 * turned shape.
 */
private fun Modifier.skewed(xDegrees: Float, yDegrees: Float): Modifier =
    if (xDegrees == 0f && yDegrees == 0f) {
        this
    } else {
        drawWithContent {
            val lean = Matrix().apply {
                values[Matrix.SkewX] = tan(xDegrees * PI.toFloat() / HALF_TURN)
                values[Matrix.SkewY] = tan(yDegrees * PI.toFloat() / HALF_TURN)
            }
            val middle = center
            withTransform({
                translate(middle.x, middle.y)
                transform(lean)
                translate(-middle.x, -middle.y)
            }) { this@drawWithContent.drawContent() }
        }
    }

private const val HALF_TURN = 180f

@Composable
private fun StickyElement(
    element: CanvasElement.Sticky,
    editing: Boolean,
    onIntent: (CanvasIntent) -> Unit,
    modifier: Modifier,
) {
    val shape = StickyShape
    val style = stickyStyle(element.font).copy(color = CanvasShades.stickyInk)
    Box(
        modifier = modifier
            .offset(element.x.dp, element.y.dp)
            .size(element.width.dp, element.height.dp)
            .rotate(element.rotation + element.angle)
            .shadow(8.dp, shape)
            .background(stickyColor(element.color), shape)
            .padding(AppTheme.spacing.spacing20),
    ) {
        if (editing) {
            EditableText(element.id, element.text, style, onIntent, Modifier.fillMaxSize())
        } else {
            BasicText(text = element.text, style = style)
        }
    }
}
