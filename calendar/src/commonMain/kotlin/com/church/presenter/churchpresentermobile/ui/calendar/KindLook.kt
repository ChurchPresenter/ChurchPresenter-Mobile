package com.church.presenter.churchpresentermobile.ui.calendar

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_bolt_outlined
import com.church.presenter.churchpresentermobile.icons.ic_campaign_outlined
import com.church.presenter.churchpresentermobile.icons.ic_image_outlined
import com.church.presenter.churchpresentermobile.icons.ic_layers_outlined
import com.church.presenter.churchpresentermobile.icons.ic_menu_book_outlined
import com.church.presenter.churchpresentermobile.icons.ic_music_note_outlined
import com.church.presenter.churchpresentermobile.icons.ic_person_outlined
import com.church.presenter.churchpresentermobile.icons.ic_play_circle_outline_outlined
import com.church.presenter.churchpresentermobile.icons.ic_public_outlined
import com.church.presenter.churchpresentermobile.icons.ic_slideshow_outlined
import com.church.presenter.churchpresentermobile.icons.ic_star_outlined
import com.church.presenter.churchpresentermobile.icons.ic_subtitles_outlined
import com.church.presenter.churchpresentermobile.icons.ic_timer_outlined
import com.church.presenter.churchpresentermobile.icons.ic_widgets_outlined
import com.church.presenter.churchpresentermobile.model.RowKind
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.vectorResource

internal class KindLook(val icon: ImageVector, val tint: Color)

/** The icon and color a row kind is drawn with — one place, so a song looks the same in every list. */
@Composable
internal fun kindLook(kind: String): KindLook {
    val colors = LocalAppColors.current
    return when (kind) {
        RowKind.SONG -> KindLook(vectorResource(IconsRes.drawable.ic_music_note_outlined), colors.scheduleSongFg)
        RowKind.BIBLE -> KindLook(vectorResource(IconsRes.drawable.ic_menu_book_outlined), colors.scheduleBibleFg)
        RowKind.MINISTRY -> KindLook(vectorResource(IconsRes.drawable.ic_person_outlined), colors.accent)
        RowKind.PICTURES -> KindLook(vectorResource(IconsRes.drawable.ic_image_outlined), colors.schedulePictureFg)
        RowKind.PRESENTATION -> KindLook(vectorResource(IconsRes.drawable.ic_slideshow_outlined), colors.warning)
        RowKind.MEDIA -> KindLook(vectorResource(IconsRes.drawable.ic_play_circle_outline_outlined), colors.warning)
        RowKind.SCENE -> KindLook(vectorResource(IconsRes.drawable.ic_layers_outlined), colors.greekAccent)
        RowKind.TIMER -> KindLook(vectorResource(IconsRes.drawable.ic_timer_outlined), colors.amber)
        RowKind.ANNOUNCEMENT -> KindLook(vectorResource(IconsRes.drawable.ic_campaign_outlined), colors.amber)
        RowKind.LOWER_THIRD -> KindLook(vectorResource(IconsRes.drawable.ic_subtitles_outlined), colors.greekAccent)
        RowKind.WEBSITE -> KindLook(vectorResource(IconsRes.drawable.ic_public_outlined), colors.greekAccent)
        RowKind.CUE -> KindLook(vectorResource(IconsRes.drawable.ic_bolt_outlined), colors.amber)
        RowKind.PRESET -> KindLook(vectorResource(IconsRes.drawable.ic_star_outlined), colors.amber)
        else -> KindLook(vectorResource(IconsRes.drawable.ic_widgets_outlined), colors.muted)
    }
}
