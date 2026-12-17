package com.church.presenter.churchpresentermobile.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * One gradient layer of the splash's field: its colors, and where each sits
 * between the centre (0f) and the edge (1f).
 */
@Immutable
data class SplashLayer(val stops: List<Float>, val colors: List<Color>)

/**
 * The three gradient layers behind the splash.
 *
 * The design draws the splash as a *field*, not a tile: an elliptical ambient
 * wash the size of the screen, a soft circular glow at the cross, and a
 * vertical wash over both. Nothing has an edge to show, whatever the screen's
 * size or density.
 */
@Immutable
data class SplashField(
    val ambient: SplashLayer,
    val core: SplashLayer,
    val wash: SplashLayer,
)

/**
 * The app's color roles, light and dark.
 *
 * The values are the "ChurchPresenter Mobile Components" design's Colors board.
 * Each field's comment names the design token it carries, so a value can be
 * checked against the board. Text passes 4.5:1 on the surface it sits on, and
 * icons and borders pass 3:1. Disabled colors are solid and sit lower on purpose.
 *
 * Read it through [AppTheme.colors]. Never write a `Color(0x…)` in a screen.
 */
@Immutable
data class AppColors(
    val isDark: Boolean,
    // Screen background (surface-page)
    val background: Color,
    val splashBackground: Brush,
    // Cards, sheet buttons, tab bar, nav rail (surface-card)
    val surface: Color,
    val surfaceStrong: Color,
    // Selected segment, Select FAB (segment-selected)
    val surfaceElevated: Color,
    // Dialogs, pickers, sheets over a scrim; opaque (surface-dialog)
    val sheetBackground: Color,
    // Text field and segmented track fill (surface-field)
    val inputBg: Color,
    // Card edges and dividers (outline-hairline); borderStrong is the text field border, 3:1 (outline-field)
    val borderSubtle: Color,
    val border: Color,
    val borderStrong: Color,
    // Scrim behind sheets / drawers
    val scrim: Color,
    // Text: text-primary, text-secondary, text-muted; dim is on-disabled
    val text: Color,
    val secondary: Color,
    val muted: Color,
    val dim: Color,
    // primary, on-primary, primary-container, primary-container-strong
    val accent: Color,
    val onAccent: Color,
    val accentTint: Color,
    val accentTintStrong: Color,
    // Greek Strong's number accent — distinct from the (Hebrew) accent so the two are tellable apart
    val greekAccent: Color,
    val greekAccentTint: Color,
    // Add-to-schedule FAB (warning-fill) and the icon on it (on-warning)
    val amber: Color,
    val amberStroke: Color,
    // Danger / deny: error text, destructive labels, LIVE label (danger)
    val danger: Color,
    // Critical floating buttons, failed progress (danger-fill)
    val dangerFill: Color,
    // Filled destructive button, badges (danger-strong) and the text on it (on-danger)
    val dangerStrong: Color,
    val onDanger: Color,
    // The live dot (live)
    val live: Color,
    // Disabled fill, text/icons and edge: solid, never see-through
    val disabledContainer: Color,
    val onDisabled: Color,
    val disabledOutline: Color,
    // Keyboard focus ring, 2dp (focus-ring)
    val focusRing: Color,
    // Warning text (warning) and a faded wash of it
    val warning: Color,
    val warningTint: Color,
    // Chip edge at rest, the slider's inactive track and the spinner's track (Chips, Slider,
    // Circular progress boards): the 3:1 control outline between the hairline and the field border
    val controlOutline: Color,
    // Warning tag fill (Tags board); warning text on it is 4.72:1 light, 6.07:1 dark
    val warningContainer: Color,
    // Danger tag fill (Tags board), and the text on it: 4.54:1 light, 4.56:1 dark
    val dangerContainer: Color,
    val onDangerContainer: Color,
    // Content-type kind colors (Chips and Tags boards): the text color and its tint. Each text
    // passes 4.5:1 on its tint, darkened (light) or lightened (dark) from the desktop app's.
    val kindSong: Color,
    val kindSongContainer: Color,
    val kindBible: Color,
    val kindBibleContainer: Color,
    val kindPresentation: Color,
    val kindPresentationContainer: Color,
    val kindPictures: Color,
    val kindPicturesContainer: Color,
    val kindMedia: Color,
    val kindMediaContainer: Color,
    val kindLowerThird: Color,
    val kindLowerThirdContainer: Color,
    val kindAnnouncement: Color,
    val kindAnnouncementContainer: Color,
    // Splash tagline + cross
    val crossBrush: Brush,
    val taglineWorship: Color,
    val taglinePresent: Color,
    val taglineConnect: Color,
    val taglineDot: Color,
    val splashTitle: Color,
    val splashField: SplashField,
    // Schedule item type colors
    val scheduleSongFg: Color,
    val scheduleSongBg: Color,
    val scheduleBibleFg: Color,
    val scheduleBibleBg: Color,
    val schedulePictureFg: Color,
    val schedulePictureBg: Color,
    // Bible downloads — design "Church Presenter Bible Downloads"
    /** A quiet button or pill: 6% white on dark, plain white on light. */
    val bibleQuietFill: Color,
    /** The small tile behind a testament mark: 6% white on dark, 4% black on light. */
    val bibleTileFill: Color,
    /** The source tabs' track: 5% white on dark, 4% black on light. */
    val bibleTrackFill: Color,
    /** The chosen source tab's pill: 12% white on dark, white on light. */
    val bibleSegmentActiveFill: Color,
    /** The convert screen's pinned button bar. */
    val bibleBottomBarFill: Color,
    /** A card's fill: 4% white on dark, plain white on light. */
    val bibleCardFill: Color,
    /** A card's hairline: 8% white on dark, 7% black on light. */
    val bibleCardEdge: Color,
    /** The search and language fields' fill: 4% white on dark, `#f8f8f6` on light. */
    val bibleSearchFill: Color,
    /** The accent-tinted fill of a chosen or in-progress row. */
    val bibleChosenFill: Color,
    /** The edge of a chosen or in-progress row. */
    val bibleChosenEdge: Color,
    /**
     * The number in an install step not reached yet — dimmed like a disabled label on
     * purpose (2.5:1 dark, 2.3:1 light on the background).
     */
    val bibleAheadInk: Color,
    /** The selector's secondary grey, between muted and text: 5.9:1 dark, 4.8:1 light. */
    val bibleSelectorSubtle: Color,
    /** The ink on an accent button: 13.5:1 dark, 5.7:1 light on the accent. */
    val bibleOnAccentButton: Color,
    /**
     * Each Bible archive's own hue, on its format badge, testament mark and source-list dot
     * (marks, so 3:1: USFX 11.5/3.8, Zefania 9.1/5.2, Beblia 9.9/3.4, dark/light on the
     * background), with a 12%/9% tint behind it and a 30% edge around it.
     */
    val sourceUsfx: Color,
    val sourceUsfxTint: Color,
    val sourceUsfxEdge: Color,
    val sourceZefania: Color,
    val sourceZefaniaTint: Color,
    val sourceZefaniaEdge: Color,
    val sourceBeblia: Color,
    val sourceBebliaTint: Color,
    val sourceBebliaEdge: Color,
    // Web screen's mock window
    /** The three traffic-light dots on the web preview's window bar: close, minimise, zoom. */
    val windowClose: Color,
    val windowMinimise: Color,
    val windowZoom: Color,
)

private val DarkAppColors = AppColors(
    isDark = true,
    background = Color(0xFF0E0E17),
    splashBackground = Brush.verticalGradient(listOf(Color(0xFF09090B), Color(0xFF09090B))),
    surface = Color(0xFF1A1A22),
    surfaceStrong = Color(0xFF1A1A22),
    surfaceElevated = Color(0xFF2B2B3D),
    sheetBackground = Color(0xFF1A1A22),
    inputBg = Color(0xFF1A1A22),
    borderSubtle = Color(0xFF2B2B33),
    border = Color(0xFF2B2B33),
    borderStrong = Color(0xFF6B6B76),
    scrim = Color(0x99000000),
    text = Color(0xFFFAFAFA),
    secondary = Color(0xFFD4D4D8),
    muted = Color(0xFFA1A1AA),
    dim = Color(0xFF52525B),
    accent = Color(0xFF86EFAC),
    onAccent = Color(0xFF09090B),
    accentTint = Color(0xFF252F30),
    accentTintStrong = Color(0xFF1F2F2D),
    greekAccent = Color(0xFF7DD3FC),      // sky-blue — Greek numbers (vs green Hebrew)
    greekAccentTint = Color(0x1A7DD3FC),  // rgba(125,211,252,.10)
    amber = Color(0xFFD4A853),
    amberStroke = Color(0xFF100F17),
    danger = Color(0xFFEF4444),
    dangerFill = Color(0xFFEF4444),
    dangerStrong = Color(0xFFDC2626),
    onDanger = Color(0xFFFFFFFF),
    live = Color(0xFFEF4444),
    disabledContainer = Color(0xFF1E1E26),
    onDisabled = Color(0xFF52525B),
    disabledOutline = Color(0xFF2B2B33),
    focusRing = Color(0xFF86EFAC),
    warning = Color(0xFFD4A853),
    warningTint = Color(0x1AD4A853),
    controlOutline = Color(0xFF3F3F46),
    warningContainer = Color(0xFF342E29),
    dangerContainer = Color(0xFF341F26),
    onDangerContainer = Color(0xFFF15757),
    kindSong = Color(0xFF7AB0F8), // 5.99:1 on its tint
    kindSongContainer = Color(0xFF272F40),
    kindBible = Color(0xFF5FD3A0), // 7.00:1
    kindBibleContainer = Color(0xFF243434),
    kindPresentation = Color(0xFFF08AA8), // 5.74:1
    kindPresentationContainer = Color(0xFF382A35),
    kindPictures = Color(0xFFF4A072), // 6.37:1
    kindPicturesContainer = Color(0xFF392D2D),
    kindMedia = Color(0xFFA99CF7), // 5.67:1
    kindMediaContainer = Color(0xFF2E2C40),
    kindLowerThird = Color(0xFF5CCFD4), // 7.05:1
    kindLowerThirdContainer = Color(0xFF23333B),
    kindAnnouncement = Color(0xFFE597DE), // 6.20:1
    kindAnnouncementContainer = Color(0xFF362C3C),
    crossBrush = Brush.verticalGradient(listOf(Color(0xFFD4FCE8), Color(0xFF52C98E))),
    taglineWorship = Color(0xFF86EFAC),
    taglinePresent = Color(0xFF7DD3FC),
    taglineConnect = Color(0xFFE0B968),
    taglineDot = Color(0xFF3F3F46),
    splashTitle = Color(0xFFFAFAFA),
    splashField = SplashField(
        // radial-gradient(115% 78% at 50% 34%, #1b3a29 0%, #12241b 32%, #0c1411 58%, #080b0a 100%)
        ambient = SplashLayer(
            stops = listOf(0f, 0.32f, 0.58f, 1f),
            colors = listOf(Color(0xFF1B3A29), Color(0xFF12241B), Color(0xFF0C1411), Color(0xFF080B0A)),
        ),
        // radial-gradient(circle at 50% 40%, accent .30 0%, .14 30%, .05 52%, transparent 72%)
        core = SplashLayer(
            stops = listOf(0f, 0.30f, 0.52f, 0.72f),
            colors = listOf(Color(0x4D86EFAC), Color(0x246EE7A7), Color(0x0D4EBE8C), Color.Transparent),
        ),
        // linear-gradient(180deg, accent .05 0%, transparent 42%, black .28 100%)
        wash = SplashLayer(
            stops = listOf(0f, 0.42f, 1f),
            colors = listOf(Color(0x0D86EFAC), Color.Transparent, Color(0x47000000)),
        ),
    ),
    scheduleSongFg = Color(0xFF818CF8),
    scheduleSongBg = Color(0xFF1E1B4B),
    scheduleBibleFg = Color(0xFF60A5FA),
    scheduleBibleBg = Color(0xFF172554),
    schedulePictureFg = Color(0xFF34D399),
    schedulePictureBg = Color(0xFF052E16),
    bibleQuietFill = Color(0x0FFFFFFF),
    bibleTileFill = Color(0x0FFFFFFF),
    bibleTrackFill = Color(0x0DFFFFFF),
    bibleSegmentActiveFill = Color(0x1FFFFFFF),
    bibleBottomBarFill = Color(0xFF111117),
    bibleCardFill = Color(0x0AFFFFFF),
    bibleCardEdge = Color(0x14FFFFFF),
    bibleSearchFill = Color(0x0AFFFFFF),
    bibleChosenFill = Color(0x1486EFAC),
    bibleChosenEdge = Color(0x4786EFAC),
    bibleAheadInk = Color(0xFF52525B),
    bibleSelectorSubtle = Color(0xFF8B8F99),
    bibleOnAccentButton = Color(0xFF08130C),
    sourceUsfx = Color(0xFF7DD3FC),
    sourceUsfxTint = Color(0x1F7DD3FC),
    sourceUsfxEdge = Color(0x4D7DD3FC),
    sourceZefania = Color(0xFFC9A2F0),
    sourceZefaniaTint = Color(0x1FC9A2F0),
    sourceZefaniaEdge = Color(0x4DC9A2F0),
    sourceBeblia = Color(0xFFE0B45C),
    sourceBebliaTint = Color(0x1FE0B45C),
    sourceBebliaEdge = Color(0x4DE0B45C),
    windowClose = Color(0xFFFF5F57),
    windowMinimise = Color(0xFFFEBC2E),
    windowZoom = Color(0xFF28C840),
)

private val LightAppColors = AppColors(
    isDark = false,
    background = Color(0xFFF5F5F3),
    splashBackground = Brush.verticalGradient(
        listOf(Color(0xFFC2D5F5), Color(0xFFDDEAF9), Color(0xFFF0F5FC))
    ),
    surface = Color(0xFFFFFFFF),
    surfaceStrong = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFFFF),
    sheetBackground = Color(0xFFFFFFFF),
    inputBg = Color(0xFFF0F0EE),
    borderSubtle = Color(0xFFEBEBEB),
    border = Color(0xFFEBEBEB),
    borderStrong = Color(0xFF898994),
    scrim = Color(0x80000000),
    text = Color(0xFF18181B),
    secondary = Color(0xFF3F3F46),
    muted = Color(0xFF6C6C75),
    dim = Color(0xFFA1A1AA),
    accent = Color(0xFF107636),
    onAccent = Color(0xFFFFFFFF),
    accentTint = Color(0xFFEDF8F1),
    accentTintStrong = Color(0xFFDAEBDE),
    greekAccent = Color(0xFF2563EB),      // blue — Greek numbers (vs green Hebrew)
    greekAccentTint = Color(0x142563EB),  // rgba(37,99,235,.08)
    amber = Color(0xFFE0A94F),
    amberStroke = Color(0xFF4A3410),
    danger = Color(0xFFD91313),
    dangerFill = Color(0xFF991B1B),
    dangerStrong = Color(0xFF991B1B),
    onDanger = Color(0xFFFFFFFF),
    live = Color(0xFFEF4444),
    disabledContainer = Color(0xFFEDEDEB),
    onDisabled = Color(0xFFA1A1AA),
    disabledOutline = Color(0xFFDCDCDA),
    focusRing = Color(0xFF107636),
    warning = Color(0xFF91641A),
    warningTint = Color(0x1491641A),
    controlOutline = Color(0xFFD4D4D8),
    warningContainer = Color(0xFFFBF3E6),
    dangerContainer = Color(0xFFFDECEC),
    onDangerContainer = Color(0xFFD91313),
    kindSong = Color(0xFF2A64BC), // 4.92:1 on its tint
    kindSongContainer = Color(0xFFE6EEF9),
    kindBible = Color(0xFF12754F), // 4.87:1
    kindBibleContainer = Color(0xFFE3F0EB),
    kindPresentation = Color(0xFFB0385E), // 4.97:1
    kindPresentationContainer = Color(0xFFF8E8ED),
    kindPictures = Color(0xFFAD451A), // 4.91:1
    kindPicturesContainer = Color(0xFFF8EAE4),
    kindMedia = Color(0xFF5B4FC7), // 5.21:1
    kindMediaContainer = Color(0xFFEBEAF8),
    kindLowerThird = Color(0xFF0D7177), // 4.93:1
    kindLowerThirdContainer = Color(0xFFE2F0F0),
    kindAnnouncement = Color(0xFFA2399B), // 4.89:1
    kindAnnouncementContainer = Color(0xFFF4E7F3),
    crossBrush = Brush.verticalGradient(listOf(Color(0xFF5072D8), Color(0xFF17307E))),
    taglineWorship = Color(0xFF1E3A8A),
    taglinePresent = Color(0xFF2563EB),
    taglineConnect = Color(0xFFB4781E),
    taglineDot = Color(0x591E3A8A),       // rgba(30,58,138,.35)
    splashTitle = Color(0xFF1E3A8A),
    splashField = SplashField(
        // radial-gradient(118% 80% at 50% 30%, #ffffff 0%, #e8f0fb 26%, #d2e0f6 56%, #c0d2f0 100%)
        ambient = SplashLayer(
            stops = listOf(0f, 0.26f, 0.56f, 1f),
            colors = listOf(Color(0xFFFFFFFF), Color(0xFFE8F0FB), Color(0xFFD2E0F6), Color(0xFFC0D2F0)),
        ),
        // radial-gradient(circle at 50% 40%, white .95, (232,241,255,.6) 32%, (190,214,248,.22) 56%, transparent 76%)
        core = SplashLayer(
            stops = listOf(0f, 0.32f, 0.56f, 0.76f),
            colors = listOf(Color(0xF2FFFFFF), Color(0x99E8F1FF), Color(0x38BED6F8), Color.Transparent),
        ),
        // linear-gradient(180deg, white .55 0%, transparent 46%, (150,180,230,.18) 100%)
        wash = SplashLayer(
            stops = listOf(0f, 0.46f, 1f),
            colors = listOf(Color(0x8CFFFFFF), Color.Transparent, Color(0x2E96B4E6)),
        ),
    ),
    scheduleSongFg = Color(0xFF6366F1),
    scheduleSongBg = Color(0xFFE0E7FF),
    scheduleBibleFg = Color(0xFF2563EB),
    scheduleBibleBg = Color(0xFFDBEAFE),
    schedulePictureFg = Color(0xFF059669),
    schedulePictureBg = Color(0xFFD1FAE5),
    bibleQuietFill = Color(0xFFFFFFFF),
    bibleTileFill = Color(0x0A000000),
    bibleTrackFill = Color(0x0A000000),
    bibleSegmentActiveFill = Color(0xFFFFFFFF),
    bibleBottomBarFill = Color(0xFFFFFFFF),
    bibleCardFill = Color(0xFFFFFFFF),
    bibleCardEdge = Color(0x12000000),
    bibleSearchFill = Color(0xFFF8F8F6),
    bibleChosenFill = Color(0x1216A34A),
    bibleChosenEdge = Color(0x4016A34A),
    bibleAheadInk = Color(0xFFA1A1AA),
    bibleSelectorSubtle = Color(0xFF6C6C75),
    bibleOnAccentButton = Color(0xFFFFFFFF),
    sourceUsfx = Color(0xFF0284C7),
    sourceUsfxTint = Color(0x170284C7),
    sourceUsfxEdge = Color(0x4D0284C7),
    sourceZefania = Color(0xFF7C3AED),
    sourceZefaniaTint = Color(0x177C3AED),
    sourceZefaniaEdge = Color(0x4D7C3AED),
    sourceBeblia = Color(0xFFB4781E),
    sourceBebliaTint = Color(0x17B4781E),
    sourceBebliaEdge = Color(0x4DB4781E),
    windowClose = Color(0xFFFF5F57),
    windowMinimise = Color(0xFFFEBC2E),
    windowZoom = Color(0xFF28C840),
)

fun appColorsFor(isDark: Boolean): AppColors = if (isDark) DarkAppColors else LightAppColors

/** The palette in effect; read it through [AppTheme.colors]. */
val LocalAppColors = staticCompositionLocalOf { DarkAppColors }
