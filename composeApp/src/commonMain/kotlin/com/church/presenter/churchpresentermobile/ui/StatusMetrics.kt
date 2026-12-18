package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.AppTypography

/**
 * The sizes the startup status screen is drawn at.
 *
 * The tablet design is not the phone screen stretched: at 1366dp it draws the
 * same things — hero, title, cards, buttons — at roughly one-and-a-half times
 * the size, because a 13sp row read from a tablet on a music stand is a row
 * nobody can read. So the screen has two sets of sizes and the same composables,
 * which pick theirs up from [LocalStatusMetrics] rather than each taking a
 * dozen parameters.
 *
 * Widths are not here: those live in `AdaptiveLayout.kt` with every other pane
 * width, and are the same whichever set of type sizes is in force.
 */
internal class StatusMetrics(
    val hero: Hero,
    val card: Card,
    val row: Row,
    val notice: Notice,
    /** Between two notices, and between the two columns of them on a tablet. */
    val noticeGap: Dp,
    val button: Button,
) {
    /** The icon-in-a-circle, title and small print a screen leads with. */
    class Hero(
        val circle: Dp,
        val glyph: Dp,
        val title: TypeStyle,
        val subtitle: TypeStyle,
        /** Between the circle and the title. */
        val gapAfterIcon: Dp,
        /** Between the small print and whatever comes next. */
        val gapAfter: Dp,
    ) {
        /**
         * The bare warning triangle an error screen leads with instead of the
         * circle. The design draws it at the same fraction of the circle on
         * both canvases — 56 of 72, 86 of 110.
         */
        val errorGlyph: Dp get() = circle * ERROR_GLYPH_OF_CIRCLE
    }

    /** A bordered summary card and the headings inside it. */
    class Card(
        val radius: Dp,
        val paddingHorizontal: Dp,
        val paddingVertical: Dp,
        val title: TypeStyle,
        /** Under a heading, before its rows. */
        val titleGap: Dp,
        /** Between two headed groups in one card. */
        val groupGap: Dp,
    )

    /** One permission row, or one line of a list, inside a card. */
    class Row(
        val icon: Dp,
        val iconGap: Dp,
        val text: TypeStyle,
        /** The "true"/"false" at a permission row's end. */
        val value: TypeStyle,
        val gap: Dp,
    )

    /** A tinted, bordered notice — a warning or an informational card. */
    class Notice(
        val radius: Dp,
        val padding: Dp,
        val icon: Dp,
        val title: TypeStyle,
        val titleGap: Dp,
        val body: TypeStyle,
    )

    class Button(
        val height: Dp,
        val radius: Dp,
        /**
         * Whether the quiet secondary action is outlined. The phone design
         * leaves it as bare text under the primary; the tablet's draws a
         * bordered surface, so the pair reads as two buttons at that size.
         */
        val outlineQuiet: Boolean,
    )

    companion object {
        /** The sizes the phone screen has always used. */
        val Phone = StatusMetrics(
            hero = Hero(
                circle = 72.dp,
                glyph = 36.dp,
                title = AppTypography::titleLarge,
                subtitle = AppTypography::caption,
                gapAfterIcon = AppTheme.spacing.spacing20,
                gapAfter = AppTheme.spacing.spacing28,
            ),
            card = Card(
                radius = AppTheme.radius.radius16,
                paddingHorizontal = AppTheme.spacing.spacing20,
                paddingVertical = AppTheme.spacing.spacing16,
                title = AppTypography::labelMedium,
                titleGap = AppTheme.spacing.spacing06,
                groupGap = AppTheme.spacing.spacing12,
            ),
            row = Row(
                icon = 18.dp,
                iconGap = AppTheme.spacing.spacing08,
                text = AppTypography::caption,
                value = AppTypography::labelSmall,
                gap = AppTheme.spacing.spacing10,
            ),
            notice = Notice(
                radius = AppTheme.radius.radius16,
                padding = AppTheme.spacing.spacing16,
                icon = 20.dp,
                title = AppTypography::labelMedium,
                titleGap = AppTheme.spacing.spacing02,
                body = AppTypography::caption,
            ),
            noticeGap = AppTheme.spacing.spacing08,
            button = Button(height = 48.dp, radius = AppTheme.radius.radius12, outlineQuiet = false),
        )

        /** The design's sizes at 1366dp — sections 7 to 9 of the tablet canvas. */
        val Tablet = StatusMetrics(
            hero = Hero(
                circle = 110.dp,
                glyph = 54.dp,
                title = AppTypography::displayLarge,
                subtitle = AppTypography::bodyLarge,
                gapAfterIcon = AppTheme.spacing.spacing28,
                gapAfter = AppTheme.spacing.spacing40,
            ),
            card = Card(
                radius = AppTheme.radius.radius24,
                paddingHorizontal = AppTheme.spacing.spacing28,
                paddingVertical = AppTheme.spacing.spacing24,
                title = AppTypography::titleMedium,
                titleGap = AppTheme.spacing.spacing10,
                groupGap = AppTheme.spacing.spacing24,
            ),
            row = Row(
                icon = 22.dp,
                iconGap = AppTheme.spacing.spacing16,
                text = AppTypography::bodyLarge,
                value = AppTypography::titleSmallSemiBold,
                gap = AppTheme.spacing.spacing16,
            ),
            notice = Notice(
                radius = AppTheme.radius.radius16,
                padding = AppTheme.spacing.spacing24,
                icon = 24.dp,
                title = AppTypography::titleMedium,
                titleGap = AppTheme.spacing.spacing12,
                body = AppTypography::labelLargeRegular,
            ),
            noticeGap = AppTheme.spacing.spacing16,
            button = Button(height = 58.dp, radius = AppTheme.radius.radius16, outlineQuiet = true),
        )
    }
}

private const val ERROR_GLYPH_OF_CIRCLE = 0.78f

/**
 * One of the theme's type styles, picked by name — `AppTypography::caption` — and read
 * where it is drawn with `AppTheme.typography`, since only a composable can read the theme.
 */
internal typealias TypeStyle = (AppTypography) -> TextStyle

/** The sizes in force for the status screen being drawn — phone unless the screen says otherwise. */
internal val LocalStatusMetrics = compositionLocalOf { StatusMetrics.Phone }
