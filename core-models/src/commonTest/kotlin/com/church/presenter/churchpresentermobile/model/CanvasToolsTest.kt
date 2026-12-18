package com.church.presenter.churchpresentermobile.model

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** What each canvas tool starts with, and how the tools' settings are saved. */
class CanvasToolsTest {

    private val json = Json { encodeDefaults = true }

    @Test
    fun `the tool rail lists its ten tools top to bottom`() {
        assertEquals(
            listOf(
                CanvasTool.SELECT,
                CanvasTool.LASSO,
                CanvasTool.PEN,
                CanvasTool.HIGHLIGHTER,
                CanvasTool.ERASER,
                CanvasTool.SHAPES,
                CanvasTool.LINE,
                CanvasTool.TEXT,
                CanvasTool.STICKY,
                CanvasTool.IMAGE,
            ),
            CanvasTool.entries,
        )
    }

    @Test
    fun `a fresh set of tools starts every tool at its own defaults — with nothing mixed`() {
        val options = CanvasToolOptions()
        assertEquals(SelectOptions(), options.select)
        assertEquals(LassoOptions(), options.lasso)
        assertEquals(PenOptions(), options.pen)
        assertEquals(HighlighterOptions(), options.highlighter)
        assertEquals(EraserOptions(), options.eraser)
        assertEquals(ShapeOptions(), options.shapes)
        assertEquals(LineOptions(), options.line)
        assertEquals(TextOptions(), options.text)
        assertEquals(StickyOptions(), options.sticky)
        assertEquals(ImageOptions(), options.image)
        assertTrue(options.mixedInks.isEmpty())
        assertTrue(options.mixedHighlights.isEmpty())
    }

    @Test
    fun `select snaps to the grid and shows guides — but leaves locked elements alone`() {
        val select = SelectOptions()
        assertTrue(select.snapToGrid)
        assertTrue(select.smartGuides)
        assertFalse(select.selectLocked)
    }

    @Test
    fun `the lasso starts freeform — picks everything and takes what it partly touches`() {
        val lasso = LassoOptions()
        assertEquals(LassoShape.FREEFORM, lasso.shape)
        assertEquals(LassoPicks.EVERYTHING, lasso.picks)
        assertTrue(lasso.partial)
    }

    @Test
    fun `the pen starts as a solid green ballpoint with pressure and some smoothing`() {
        val pen = PenOptions()
        assertEquals(PenType.BALLPOINT, pen.type)
        assertEquals(CanvasInk.GREEN, pen.ink)
        assertEquals(4f, pen.width)
        assertEquals(1f, pen.opacity)
        assertEquals(0.6f, pen.smoothing)
        assertTrue(pen.pressure)
        assertNull(pen.custom, "the named ink is used until a color is mixed")
    }

    @Test
    fun `the highlighter starts as a wide — see-through yellow drawn behind the ink`() {
        val highlighter = HighlighterOptions()
        assertEquals(HighlightColor.YELLOW, highlighter.color)
        assertEquals(18f, highlighter.width)
        assertEquals(0.4f, highlighter.opacity)
        assertTrue(highlighter.opacity < 1f, "a highlight must let the ink show through")
        assertTrue(highlighter.width > PenOptions().width, "a highlight is broader than a pen stroke")
        assertFalse(highlighter.straightOnly)
        assertTrue(highlighter.behindInk)
        assertNull(highlighter.custom)
    }

    @Test
    fun `the eraser starts by removing whole strokes of any kind`() {
        val eraser = EraserOptions()
        assertEquals(EraserMode.STROKE, eraser.mode)
        assertEquals(24f, eraser.size)
        assertFalse(eraser.highlighterOnly)
    }

    @Test
    fun `the shape tool starts as a solid — green — snapping rounded box with no lean`() {
        val shapes = ShapeOptions()
        assertEquals(CanvasShape.ROUNDED, shapes.shape)
        assertEquals(ShapeFill.GREEN, shapes.fill)
        assertNull(shapes.fillCustom)
        assertEquals(BorderStyle.SOLID, shapes.border)
        assertEquals(3f, shapes.borderWidth)
        assertTrue(shapes.snap)
        assertEquals(0f, shapes.skewX)
        assertEquals(0f, shapes.skewY)
        assertEquals(1f, shapes.opacity)
    }

    @Test
    fun `the line tool starts as a straight — solid arrow in the board's contrast ink`() {
        val line = LineOptions()
        assertEquals(LineStyle.STRAIGHT, line.style)
        assertEquals(LineEnd.NONE, line.start)
        assertEquals(LineEnd.ARROW, line.end)
        assertEquals(CanvasInk.CONTRAST, line.ink)
        assertEquals(4f, line.width)
        assertFalse(line.dashed)
        assertNull(line.custom)
    }

    @Test
    fun `the text tool starts as bold — left-aligned 32-point serif in contrast ink`() {
        val text = TextOptions()
        assertEquals(CanvasFont.SERIF, text.font)
        assertEquals(32, text.size)
        assertTrue(text.bold)
        assertFalse(text.italic)
        assertFalse(text.underline)
        assertFalse(text.strikethrough)
        assertEquals(CanvasTextAlign.LEFT, text.align)
        assertEquals(CanvasInk.CONTRAST, text.ink)
        assertFalse(text.highlight)
        assertFalse(text.bulleted)
        assertNull(text.custom)
    }

    @Test
    fun `the sticky tool starts as a tilted — medium yellow note in marker`() {
        val sticky = StickyOptions()
        assertEquals(StickyColor.YELLOW, sticky.color)
        assertEquals(StickySize.MEDIUM, sticky.size)
        assertEquals(StickyFont.MARKER, sticky.font)
        assertTrue(sticky.tilt)
    }

    @Test
    fun `the image tool starts from Photos — fitted — rounded — without a shadow`() {
        val image = ImageOptions()
        assertEquals(ImageSource.PHOTOS, image.source)
        assertEquals(ImagePlacement.FIT, image.placement)
        assertTrue(image.rounded)
        assertFalse(image.shadow)
        assertEquals(1f, image.opacity)
    }

    @Test
    fun `every tool's settings survive being saved and read back`() {
        val options = CanvasToolOptions(
            select = SelectOptions(snapToGrid = false, smartGuides = false, selectLocked = true),
            lasso = LassoOptions(shape = LassoShape.RECTANGLE, picks = LassoPicks.INK, partial = false),
            pen = PenOptions(
                type = PenType.FOUNTAIN,
                ink = CanvasInk.VIOLET,
                width = 9f,
                opacity = 0.5f,
                smoothing = 0.1f,
                pressure = false,
                custom = "#112233",
            ),
            highlighter = HighlighterOptions(
                color = HighlightColor.TEAL,
                width = 30f,
                opacity = 0.2f,
                straightOnly = true,
                behindInk = false,
                custom = "#445566",
            ),
            eraser = EraserOptions(mode = EraserMode.AREA, size = 60f, highlighterOnly = true),
            shapes = ShapeOptions(
                shape = CanvasShape.HEXAGON,
                fill = ShapeFill.ROSE,
                fillCustom = "#778899",
                border = BorderStyle.DASHED,
                borderWidth = 5f,
                snap = false,
                skewX = 10f,
                skewY = -5f,
                opacity = 0.7f,
            ),
            line = LineOptions(
                style = LineStyle.ELBOW,
                start = LineEnd.DOT,
                end = LineEnd.NONE,
                ink = CanvasInk.BROWN,
                width = 2f,
                dashed = true,
                custom = "#AABBCC",
            ),
            text = TextOptions(
                font = CanvasFont.HANDWRITING,
                size = 18,
                bold = false,
                italic = true,
                underline = true,
                strikethrough = true,
                align = CanvasTextAlign.RIGHT,
                ink = CanvasInk.TEAL,
                highlight = true,
                bulleted = true,
                custom = "#DDEEFF",
            ),
            sticky = StickyOptions(
                color = StickyColor.ORANGE,
                size = StickySize.LARGE,
                font = StickyFont.PLAIN,
                tilt = false,
            ),
            image = ImageOptions(
                source = ImageSource.CAMERA,
                placement = ImagePlacement.ORIGINAL,
                rounded = false,
                shadow = true,
                opacity = 0.3f,
            ),
            mixedInks = listOf("#010203", "#040506"),
            mixedHighlights = listOf("#070809"),
        )
        val saved = json.encodeToString(CanvasToolOptions.serializer(), options)
        assertEquals(options, json.decodeFromString(CanvasToolOptions.serializer(), saved))
    }

    @Test
    fun `settings saved before a tool existed read back with that tool at its defaults`() {
        val read = Json.decodeFromString(CanvasToolOptions.serializer(), """{"pen":{"width":7.0}}""")
        assertEquals(CanvasToolOptions(pen = PenOptions(width = 7f)), read)
    }

    @Test
    fun `colors and modes are saved by name — so adding one never reorders the saved ones`() {
        val saved = json.encodeToString(
            CanvasToolOptions.serializer(),
            CanvasToolOptions(
                highlighter = HighlighterOptions(color = HighlightColor.PURPLE),
                eraser = EraserOptions(mode = EraserMode.PIXEL),
                shapes = ShapeOptions(fill = ShapeFill.VIOLET),
            ),
        )
        assertTrue(saved.contains("\"color\":\"PURPLE\""), saved)
        assertTrue(saved.contains("\"mode\":\"PIXEL\""), saved)
        assertTrue(saved.contains("\"fill\":\"VIOLET\""), saved)
    }
}
