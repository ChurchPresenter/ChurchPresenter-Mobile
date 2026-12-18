package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.chip.FilterChip
import com.church.presenter.churchpresentermobile.composables.dialog.ColorPickerDialog
import com.church.presenter.churchpresentermobile.composables.feedback.ToastHostState
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.composables.input.Stepper
import com.church.presenter.churchpresentermobile.composables.menu.Dropdown
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.composables.model.MenuEntry
import com.church.presenter.churchpresentermobile.composables.selection.SliderRow
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_close
import com.church.presenter.churchpresentermobile.icons.ic_palette_outlined
import com.church.presenter.churchpresentermobile.icons.ic_play_arrow
import com.church.presenter.churchpresentermobile.icons.ic_playlist_add
import com.church.presenter.churchpresentermobile.model.AnnouncementAnimation
import com.church.presenter.churchpresentermobile.model.AnnouncementType
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_clear
import com.church.presenter.churchpresentermobile.strings.action_go_live
import com.church.presenter.churchpresentermobile.strings.announce_anim_fade
import com.church.presenter.churchpresentermobile.strings.announce_anim_none
import com.church.presenter.churchpresentermobile.strings.announce_anim_slide_down
import com.church.presenter.churchpresentermobile.strings.announce_anim_slide_left
import com.church.presenter.churchpresentermobile.strings.announce_anim_slide_right
import com.church.presenter.churchpresentermobile.strings.announce_anim_slide_up
import com.church.presenter.churchpresentermobile.strings.announce_duration_seconds
import com.church.presenter.churchpresentermobile.strings.announce_type_clock
import com.church.presenter.churchpresentermobile.strings.announce_type_count_up
import com.church.presenter.churchpresentermobile.strings.announce_type_countdown
import com.church.presenter.churchpresentermobile.strings.announce_type_countdown_to_time
import com.church.presenter.churchpresentermobile.strings.announce_type_text
import com.church.presenter.churchpresentermobile.strings.announcements_add_new
import com.church.presenter.churchpresentermobile.strings.announcements_animation_duration_label
import com.church.presenter.churchpresentermobile.strings.announcements_clock_desc
import com.church.presenter.churchpresentermobile.strings.announcements_count_up_desc
import com.church.presenter.churchpresentermobile.strings.announcements_no_saved
import com.church.presenter.churchpresentermobile.strings.announcements_preview_placeholder
import com.church.presenter.churchpresentermobile.strings.announcements_saved_label
import com.church.presenter.churchpresentermobile.strings.announcements_text_placeholder
import com.church.presenter.churchpresentermobile.strings.announcements_type_sample
import com.church.presenter.churchpresentermobile.strings.cd_custom_color
import com.church.presenter.churchpresentermobile.strings.cd_decrease
import com.church.presenter.churchpresentermobile.strings.cd_delete
import com.church.presenter.churchpresentermobile.strings.cd_increase
import com.church.presenter.churchpresentermobile.strings.color_picker_title
import com.church.presenter.churchpresentermobile.strings.label_add_to_schedule
import com.church.presenter.churchpresentermobile.strings.overline_animation
import com.church.presenter.churchpresentermobile.strings.overline_duration
import com.church.presenter.churchpresentermobile.strings.overline_on_screen_preview
import com.church.presenter.churchpresentermobile.strings.overline_target_time
import com.church.presenter.churchpresentermobile.strings.stepper_font_size
import com.church.presenter.churchpresentermobile.strings.stepper_hour
import com.church.presenter.churchpresentermobile.strings.stepper_hrs
import com.church.presenter.churchpresentermobile.strings.stepper_min
import com.church.presenter.churchpresentermobile.strings.stepper_sec
import com.church.presenter.churchpresentermobile.strings.swatch_background
import com.church.presenter.churchpresentermobile.strings.swatch_text
import com.church.presenter.churchpresentermobile.ui.standalone.colorPickerLabels
import com.church.presenter.churchpresentermobile.ui.standalone.toRgbHex
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.AnnouncementForm
import com.church.presenter.churchpresentermobile.viewmodel.AnnouncementsViewModel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource
import kotlin.math.roundToInt

private const val LAST_HOUR = 23
private const val LAST_MINUTE = 59
private const val LAST_SECOND = 59

// Font size stepper bounds, in the desktop's points.
private const val MIN_FONT_SIZE = 16
private const val MAX_FONT_SIZE = 160
private const val MAX_ANIMATION_SECONDS = 30f

/** "Show on screen" is the wider of the two action buttons, against Clear's 1f. */
private const val SHOW_BUTTON_WEIGHT = 1.6f

private const val PREVIEW_FONT_SCALE = 0.32f
private const val PREVIEW_MIN_FONT_SP = 14f
private const val PREVIEW_MAX_FONT_SP = 44f

/** Widened for the UI tests, which press a swatch by the color it carries. */
internal val TEXT_SWATCHES = listOf("#FFFFFF", "#F5C518", "#22C55E")
internal val BG_SWATCHES = listOf("#000000", "#1E3A8A", "#7F1D1D")

private fun parseHex(hex: String): Color = try {
    Color(("FF" + hex.removePrefix("#")).toLong(HEX_RADIX))
} catch (_: Exception) { Color.White }

private fun p2(n: Int) = n.toString().padStart(2, '0')

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnnouncementsScreen(
    viewModel: AnnouncementsViewModel,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    val form by viewModel.form.collectAsState()
    val message by viewModel.message.collectAsState()
    val saved by viewModel.saved.collectAsState()
    val toastState = remember { ToastHostState() }
    var pickerTarget by remember { mutableStateOf<String?>(null) } // "text" | "background" | null

    LaunchedEffect(message) {
        message?.let {
            toastState.show(it)
            viewModel.clearMessage()
        }
    }

    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12),
        ) {
            // ── Type (extra — not in the base design) ─────────────────────
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
            ) {
                AnnouncementType.entries.forEach { t ->
                    FilterChip(
                        label = announcementTypeLabel(t),
                        selected = form.type == t,
                        onSelectedChange = { viewModel.update { it.copy(type = t) } },
                        modifier = Modifier.testTag(UiTags.announceType(t.name)),
                    )
                }
            }

            Spacer(Modifier.height(AppTheme.spacing.spacing20))
            // ── On-screen preview ─────────────────────────────────────────
            Overline(stringResource(Res.string.overline_on_screen_preview))
            PreviewCard(form, Modifier.testTag(UiTags.ANNOUNCE_PREVIEW))

            Spacer(Modifier.height(AppTheme.spacing.spacing16))
            // ── Text / timer inputs ───────────────────────────────────────
            when (form.type) {
                AnnouncementType.TEXT -> TextField(
                    value = form.text,
                    onValueChange = { v -> viewModel.update { it.copy(text = v) } },
                    modifier = Modifier.testTag(UiTags.ANNOUNCE_TEXT),
                    placeholder = stringResource(Res.string.announcements_text_placeholder),
                    multiline = true,
                )
                AnnouncementType.COUNTDOWN -> {
                    Overline(stringResource(Res.string.overline_duration))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
                        modifier = Modifier.testTag(UiTags.ANNOUNCE_COUNTDOWN_FIELDS),
                    ) {
                        LabelledStepper(
                            stringResource(Res.string.stepper_hrs),
                            form.hours,
                            0,
                            LAST_HOUR,
                            Modifier.weight(1f),
                            tag = UiTags.ANNOUNCE_HOURS,
                        ) { v -> viewModel.update { it.copy(hours = v) } }
                        LabelledStepper(
                            stringResource(Res.string.stepper_min),
                            form.minutes,
                            0,
                            LAST_MINUTE,
                            Modifier.weight(1f),
                            tag = UiTags.ANNOUNCE_MINUTES,
                        ) { v -> viewModel.update { it.copy(minutes = v) } }
                        LabelledStepper(
                            stringResource(Res.string.stepper_sec),
                            form.seconds,
                            0,
                            LAST_SECOND,
                            Modifier.weight(1f),
                            tag = UiTags.ANNOUNCE_SECONDS,
                        ) { v -> viewModel.update { it.copy(seconds = v) } }
                    }
                }
                AnnouncementType.COUNTDOWN_TO_TIME -> {
                    Overline(stringResource(Res.string.overline_target_time))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
                        modifier = Modifier.testTag(UiTags.ANNOUNCE_UNTIL_FIELDS),
                    ) {
                        LabelledStepper(
                            stringResource(Res.string.stepper_hour),
                            form.targetHour,
                            0,
                            LAST_HOUR,
                            Modifier.weight(1f),
                            tag = UiTags.ANNOUNCE_TARGET_HOUR,
                        ) { v -> viewModel.update { it.copy(targetHour = v) } }
                        LabelledStepper(
                            stringResource(Res.string.stepper_min),
                            form.targetMinute,
                            0,
                            LAST_MINUTE,
                            Modifier.weight(1f),
                            tag = UiTags.ANNOUNCE_TARGET_MINUTE,
                        ) { v -> viewModel.update { it.copy(targetMinute = v) } }
                    }
                }
                AnnouncementType.CLOCK, AnnouncementType.COUNT_UP -> Text(
                    if (form.type == AnnouncementType.CLOCK) {
                        stringResource(Res.string.announcements_clock_desc)
                    } else {
                        stringResource(Res.string.announcements_count_up_desc)
                    },
                    color = colors.muted,
                    style = AppTheme.typography.caption,
                    modifier = Modifier.testTag(UiTags.ANNOUNCE_TIMER_DESC),
                )
            }

            Spacer(Modifier.height(AppTheme.spacing.spacing16))
            // ── Colors: TEXT + BACKGROUND (matches design) ────────────────
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing24)) {
                SwatchGroup(
                    stringResource(Res.string.swatch_text),
                    TEXT_SWATCHES,
                    form.textColor,
                    onSelect = { hex -> viewModel.update { it.copy(textColor = hex) } },
                    onOpenPicker = { pickerTarget = "text" },
                    group = "text",
                )
                SwatchGroup(
                    stringResource(Res.string.swatch_background),
                    BG_SWATCHES,
                    form.backgroundColor,
                    onSelect = { hex -> viewModel.update { it.copy(backgroundColor = hex) } },
                    onOpenPicker = { pickerTarget = "background" },
                    group = "background",
                )
            }

            Spacer(Modifier.height(AppTheme.spacing.spacing20))
            // ── Style extras (font size / animation) ──────────────────────
            LabelledStepper(
                stringResource(Res.string.stepper_font_size),
                form.fontSize,
                MIN_FONT_SIZE,
                MAX_FONT_SIZE,
                step = 4,
                tag = UiTags.ANNOUNCE_FONT_SIZE,
            ) { v -> viewModel.update { it.copy(fontSize = v) } }
            Spacer(Modifier.height(AppTheme.spacing.spacing16))
            Overline(stringResource(Res.string.overline_animation))
            Dropdown(
                selectedKey = form.animation.name,
                entries = AnnouncementAnimation.entries.map {
                    MenuEntry.Item(it.name, announcementAnimationLabel(it), testTag = UiTags.announceAnimation(it.name))
                },
                onSelect = { key -> viewModel.update { it.copy(animation = AnnouncementAnimation.valueOf(key)) } },
                label = null,
                modifier = Modifier.fillMaxWidth().testTag(UiTags.ANNOUNCE_ANIMATION),
            )
            Spacer(Modifier.height(AppTheme.spacing.spacing16))
            // The duration in seconds with one decimal (0.5 s steps), e.g. "5.0".
            val halfSecs = form.animationDuration / 500
            val secondsLabel = "${halfSecs / 2}.${if (halfSecs % 2 == 0) "0" else "5"}"
            SliderRow(
                label = stringResource(Res.string.announcements_animation_duration_label),
                value = (form.animationDuration / 1000f).coerceIn(0f, MAX_ANIMATION_SECONDS),
                onValueChange = { v -> viewModel.update { it.copy(animationDuration = (v * 2).roundToInt() * 500) } },
                valueText = stringResource(Res.string.announce_duration_seconds, secondsLabel),
                modifier = Modifier.testTag(UiTags.ANNOUNCE_DURATION),
                valueRange = 0f..MAX_ANIMATION_SECONDS,
                steps = 59, // 0–30 s in 0.5 s increments
            )

            Spacer(Modifier.height(AppTheme.spacing.spacing20))
            // ── Actions (Clear + Show on screen — matches design) ─────────
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10)) {
                StandardButton(
                    text = stringResource(Res.string.action_clear),
                    onClick = { viewModel.clearScreen() },
                    modifier = Modifier.weight(1f).testTag(UiTags.ANNOUNCE_CLEAR),
                    hierarchy = ButtonHierarchy.Secondary,
                    intent = ButtonIntent.Neutral,
                )
                StandardButton(
                    text = stringResource(Res.string.action_go_live),
                    onClick = { viewModel.showOnScreen() },
                    modifier = Modifier.weight(SHOW_BUTTON_WEIGHT).testTag(UiTags.ANNOUNCE_GO_LIVE),
                    icon = vectorResource(IconsRes.drawable.ic_play_arrow),
                )
            }
            Spacer(Modifier.height(AppTheme.spacing.spacing12))
            // Secondary: add to schedule (queue without going live)
            StandardButton(
                text = stringResource(Res.string.label_add_to_schedule),
                onClick = { viewModel.addToSchedule() },
                modifier = Modifier.testTag(UiTags.ANNOUNCE_ADD_TO_SCHEDULE),
                hierarchy = ButtonHierarchy.Secondary,
                intent = ButtonIntent.Warning,
                icon = vectorResource(IconsRes.drawable.ic_playlist_add),
                fullWidth = true,
            )

            Spacer(Modifier.height(AppTheme.spacing.spacing24))
            // ── Saved (matches design) ────────────────────────────────────
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.announcements_saved_label),
                    color = colors.muted,
                    style = AppTheme.typography.overlineSpacing04,
                    modifier = Modifier.weight(1f),
                )
                StandardButton(
                    text = stringResource(Res.string.announcements_add_new),
                    onClick = { viewModel.saveCurrent() },
                    modifier = Modifier.testTag(UiTags.ANNOUNCE_SAVE),
                    hierarchy = ButtonHierarchy.Tertiary,
                )
            }
            Spacer(Modifier.height(AppTheme.spacing.spacing10))
            if (saved.isEmpty()) {
                Text(
                    stringResource(Res.string.announcements_no_saved),
                    color = colors.muted,
                    style = AppTheme.typography.caption,
                    modifier = Modifier.testTag(UiTags.ANNOUNCE_NO_SAVED),
                )
            } else {
                saved.forEach { item ->
                    SavedRow(
                        label = item.label,
                        onClick = { viewModel.loadSaved(item.id) },
                        onDelete = { viewModel.deleteSaved(item.id) },
                        modifier = Modifier.testTag(UiTags.savedAnnouncement(item.id)),
                        deleteModifier = Modifier.testTag(UiTags.savedAnnouncementDelete(item.id)),
                    )
                    Spacer(Modifier.height(AppTheme.spacing.spacing08))
                }
            }
            Spacer(Modifier.height(AppTheme.spacing.spacing24))
        }

        TopToastHost(toastState)
    }

    if (pickerTarget != null) {
        val initial = if (pickerTarget == "text") form.textColor else form.backgroundColor
        ColorPickerDialog(
            initial = parseHex(initial),
            onSave = { picked ->
                val hex = picked.toRgbHex()
                if (pickerTarget == "text") {
                    viewModel.update { it.copy(textColor = hex) }
                } else {
                    viewModel.update { it.copy(backgroundColor = hex) }
                }
                pickerTarget = null
            },
            onCancel = { pickerTarget = null },
            labels = colorPickerLabels(stringResource(Res.string.color_picker_title)),
            modifier = Modifier.testTag(UiTags.COLOR_PICKER),
        )
    }
}

@Composable
private fun Overline(label: String) {
    val colors = LocalAppColors.current
    Text(
        label.uppercase(),
        color = colors.muted,
        style = AppTheme.typography.overlineSpacing04,
    )
    Spacer(Modifier.height(AppTheme.spacing.spacing08))
}

@Composable
private fun SwatchGroup(
    label: String,
    swatches: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    onOpenPicker: () -> Unit,
    group: String,
) {
    val colors = LocalAppColors.current
    val isCustom = swatches.none { it.equals(selected, ignoreCase = true) }
    Column {
        Overline(label)
        Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10)) {
            swatches.forEach { hex ->
                val isSel = selected.equals(hex, ignoreCase = true)
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(AppTheme.shapes.radius12)
                        .background(parseHex(hex))
                        .border(
                            width = if (isSel) 2.dp else 1.dp,
                            color = if (isSel) colors.accent else colors.border,
                            shape = AppTheme.shapes.radius12,
                        )
                        .testTag(UiTags.announceSwatch(group, hex))
                        .clickable { onSelect(hex) },
                )
            }
            // Custom color picker — shows the current custom color when active
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(AppTheme.shapes.radius12)
                    .background(if (isCustom) parseHex(selected) else colors.inputBg)
                    .border(
                        width = if (isCustom) 2.dp else 1.dp,
                        color = if (isCustom) colors.accent else colors.border,
                        shape = AppTheme.shapes.radius12,
                    )
                    .testTag(UiTags.announceCustomSwatch(group))
                    .clickable(onClick = onOpenPicker),
                contentAlignment = Alignment.Center,
            ) {
                if (!isCustom) {
                    Icon(
                        vectorResource(IconsRes.drawable.ic_palette_outlined),
                        contentDescription = stringResource(Res.string.cd_custom_color),
                        tint = colors.muted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedRow(
    label: String,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    deleteModifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    val shape = AppTheme.shapes.radius12
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surface)
            .border(1.dp, colors.borderSubtle, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = AppTheme.spacing.spacing12, vertical = AppTheme.spacing.spacing10),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        Box(
            modifier = Modifier.size(34.dp).clip(AppTheme.shapes.radius08).background(colors.accentTint),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(Res.string.announcements_type_sample),
                color = colors.accent,
                style = AppTheme.typography.labelSmallBold,
            )
        }
        Text(
            label,
            color = colors.text,
            style = AppTheme.typography.bodyMediumMedium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        IconButton(
            icon = vectorResource(IconsRes.drawable.ic_close),
            contentDescription = stringResource(Res.string.cd_delete),
            onClick = onDelete,
            modifier = deleteModifier,
            size = IconButtonSize.ExtraSmall,
        )
    }
}

@Composable
private fun PreviewCard(form: AnnouncementForm, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val previewPlaceholder = stringResource(Res.string.announcements_preview_placeholder)
    val previewText = when (form.type) {
        AnnouncementType.TEXT -> form.text.ifBlank { previewPlaceholder }
        AnnouncementType.COUNTDOWN -> "${p2(form.hours)}:${p2(form.minutes)}:${p2(form.seconds)}"
        AnnouncementType.COUNT_UP -> "00:00"
        AnnouncementType.CLOCK -> "12:00:00"
        AnnouncementType.COUNTDOWN_TO_TIME -> "→ ${p2(form.targetHour)}:${p2(form.targetMinute)}"
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(SCREEN_ASPECT_RATIO)
            .clip(AppTheme.shapes.radius12)
            .background(parseHex(form.backgroundColor))
            .border(1.dp, colors.border, AppTheme.shapes.radius12)
            .padding(AppTheme.spacing.spacing16),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            previewText,
            color = parseHex(form.textColor),
            fontSize = (form.fontSize * PREVIEW_FONT_SCALE).coerceIn(PREVIEW_MIN_FONT_SP, PREVIEW_MAX_FONT_SP).sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LabelledStepper(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    modifier: Modifier = Modifier,
    step: Int = 1,
    /** Names this stepper's two buttons and its value for a UI test. */
    tag: String,
    onChange: (Int) -> Unit,
) {
    Column(modifier.testTag(tag)) {
        Overline(label)
        Stepper(
            value = value,
            onValueChange = onChange,
            range = min..max,
            decreaseContentDescription = stringResource(Res.string.cd_decrease, label),
            increaseContentDescription = stringResource(Res.string.cd_increase, label),
            modifier = Modifier.fillMaxWidth(),
            step = step,
        )
    }
}

@Composable
private fun announcementTypeLabel(type: AnnouncementType): String = stringResource(
    when (type) {
        AnnouncementType.TEXT -> Res.string.announce_type_text
        AnnouncementType.COUNTDOWN -> Res.string.announce_type_countdown
        AnnouncementType.COUNT_UP -> Res.string.announce_type_count_up
        AnnouncementType.CLOCK -> Res.string.announce_type_clock
        AnnouncementType.COUNTDOWN_TO_TIME -> Res.string.announce_type_countdown_to_time
    },
)

@Composable
private fun announcementAnimationLabel(animation: AnnouncementAnimation): String = stringResource(
    when (animation) {
        AnnouncementAnimation.NONE -> Res.string.announce_anim_none
        AnnouncementAnimation.FADE -> Res.string.announce_anim_fade
        AnnouncementAnimation.SLIDE_BOTTOM -> Res.string.announce_anim_slide_up
        AnnouncementAnimation.SLIDE_TOP -> Res.string.announce_anim_slide_down
        AnnouncementAnimation.SLIDE_LEFT -> Res.string.announce_anim_slide_left
        AnnouncementAnimation.SLIDE_RIGHT -> Res.string.announce_anim_slide_right
    },
)
