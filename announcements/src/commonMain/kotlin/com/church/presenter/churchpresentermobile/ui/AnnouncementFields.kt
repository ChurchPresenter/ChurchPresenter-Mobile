package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.church.presenter.churchpresentermobile.composables.chip.FilterChip
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.composables.input.Stepper
import com.church.presenter.churchpresentermobile.composables.list.ListGroup
import com.church.presenter.churchpresentermobile.composables.list.ListRow
import com.church.presenter.churchpresentermobile.composables.menu.Dropdown
import com.church.presenter.churchpresentermobile.composables.model.DividerInset
import com.church.presenter.churchpresentermobile.composables.model.MenuEntry
import com.church.presenter.churchpresentermobile.composables.selection.SliderRow
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.model.AnnouncementAnimation
import com.church.presenter.churchpresentermobile.model.AnnouncementType
import com.church.presenter.churchpresentermobile.strings.Res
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
import com.church.presenter.churchpresentermobile.strings.announcements_animation_duration_label
import com.church.presenter.churchpresentermobile.strings.announcements_clock_desc
import com.church.presenter.churchpresentermobile.strings.announcements_count_up_desc
import com.church.presenter.churchpresentermobile.strings.announcements_text_placeholder
import com.church.presenter.churchpresentermobile.strings.cd_decrease
import com.church.presenter.churchpresentermobile.strings.cd_increase
import com.church.presenter.churchpresentermobile.strings.overline_animation
import com.church.presenter.churchpresentermobile.strings.overline_duration
import com.church.presenter.churchpresentermobile.strings.overline_target_time
import com.church.presenter.churchpresentermobile.strings.stepper_font_size
import com.church.presenter.churchpresentermobile.strings.stepper_hour
import com.church.presenter.churchpresentermobile.strings.stepper_hrs
import com.church.presenter.churchpresentermobile.strings.stepper_min
import com.church.presenter.churchpresentermobile.strings.stepper_sec
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.viewmodel.AnnouncementForm
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val LAST_HOUR = 23
private const val LAST_MINUTE = 59
private const val LAST_SECOND = 59

// Font size stepper bounds, in the desktop's points.
private const val MIN_FONT_SIZE = 16
private const val MAX_FONT_SIZE = 160
private const val MAX_ANIMATION_SECONDS = 30f

/** What kind of announcement it is: words, or one of the timers. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TypeChips(selected: AnnouncementType, onUpdate: ((AnnouncementForm) -> AnnouncementForm) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
    ) {
        AnnouncementType.entries.forEach { t ->
            FilterChip(
                label = announcementTypeLabel(t),
                selected = selected == t,
                onSelectedChange = { onUpdate { it.copy(type = t) } },
                modifier = Modifier.testTag(UiTags.announceType(t.name)),
            )
        }
    }
}

/** What the chosen kind needs to be told: its words, its duration or its time of day. */
@Composable
internal fun TypeFields(form: AnnouncementForm, onUpdate: ((AnnouncementForm) -> AnnouncementForm) -> Unit) {
    when (form.type) {
        AnnouncementType.TEXT -> TextField(
            value = form.text,
            onValueChange = { v -> onUpdate { it.copy(text = v) } },
            modifier = Modifier.testTag(UiTags.ANNOUNCE_TEXT),
            placeholder = stringResource(Res.string.announcements_text_placeholder),
            multiline = true,
        )
        AnnouncementType.COUNTDOWN -> CountdownFields(form, onUpdate)
        AnnouncementType.COUNTDOWN_TO_TIME -> UntilFields(form, onUpdate)
        AnnouncementType.CLOCK, AnnouncementType.COUNT_UP -> Text(
            if (form.type == AnnouncementType.CLOCK) {
                stringResource(Res.string.announcements_clock_desc)
            } else {
                stringResource(Res.string.announcements_count_up_desc)
            },
            color = AppTheme.colors.muted,
            style = AppTheme.typography.caption,
            modifier = Modifier.testTag(UiTags.ANNOUNCE_TIMER_DESC),
        )
    }
}

@Composable
private fun CountdownFields(form: AnnouncementForm, onUpdate: ((AnnouncementForm) -> AnnouncementForm) -> Unit) {
    Overline(stringResource(Res.string.overline_duration))
    TimeSteppers(
        listOf(
            TimePart(stringResource(Res.string.stepper_hrs), form.hours, LAST_HOUR, UiTags.ANNOUNCE_HOURS) { v ->
                onUpdate { it.copy(hours = v) }
            },
            TimePart(stringResource(Res.string.stepper_min), form.minutes, LAST_MINUTE, UiTags.ANNOUNCE_MINUTES) { v ->
                onUpdate { it.copy(minutes = v) }
            },
            TimePart(stringResource(Res.string.stepper_sec), form.seconds, LAST_SECOND, UiTags.ANNOUNCE_SECONDS) { v ->
                onUpdate { it.copy(seconds = v) }
            },
        ),
        Modifier.testTag(UiTags.ANNOUNCE_COUNTDOWN_FIELDS),
    )
}

@Composable
private fun UntilFields(form: AnnouncementForm, onUpdate: ((AnnouncementForm) -> AnnouncementForm) -> Unit) {
    Overline(stringResource(Res.string.overline_target_time))
    TimeSteppers(
        listOf(
            TimePart(
                stringResource(Res.string.stepper_hour),
                form.targetHour,
                LAST_HOUR,
                UiTags.ANNOUNCE_TARGET_HOUR,
            ) { v -> onUpdate { it.copy(targetHour = v) } },
            TimePart(
                stringResource(Res.string.stepper_min),
                form.targetMinute,
                LAST_MINUTE,
                UiTags.ANNOUNCE_TARGET_MINUTE,
            ) { v -> onUpdate { it.copy(targetMinute = v) } },
        ),
        Modifier.testTag(UiTags.ANNOUNCE_UNTIL_FIELDS),
    )
}

/** One number of a time: its hours, its minutes or its seconds, from 0 to [max]. */
private class TimePart(
    val label: String,
    val value: Int,
    val max: Int,
    val tag: String,
    val onChange: (Int) -> Unit,
)

/**
 * The numbers of a time, side by side where every stepper has its full width, and otherwise (any
 * phone) one to a row: a squeezed stepper loses its + button.
 */
@Composable
private fun TimeSteppers(parts: List<TimePart>, modifier: Modifier = Modifier) {
    val gap = AppTheme.spacing.spacing10
    // The shared stepper's −, value and +.
    val stepperWidth = AppTheme.sizes.size48 + AppTheme.sizes.size56 + AppTheme.sizes.size48
    BoxWithConstraints(modifier.fillMaxWidth()) {
        if (maxWidth >= stepperWidth * parts.size + gap * (parts.size - 1)) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                parts.forEach { part ->
                    LabelledStepper(
                        label = part.label,
                        value = part.value,
                        min = 0,
                        max = part.max,
                        modifier = Modifier.weight(1f),
                        tag = part.tag,
                        onChange = part.onChange,
                    )
                }
            }
        } else {
            ListGroup {
                parts.forEachIndexed { index, part ->
                    if (index > 0) HorizontalDivider(inset = DividerInset.Start)
                    ListRow(
                        headline = part.label,
                        onClick = null,
                        modifier = Modifier.testTag(part.tag),
                        trailing = { LabelStepper(part.label, part.value, 0..part.max, part.onChange) },
                    )
                }
            }
        }
    }
}

/** The size of the words, and how they come onto the screen. */
@Composable
internal fun StyleFields(form: AnnouncementForm, onUpdate: ((AnnouncementForm) -> AnnouncementForm) -> Unit) {
    LabelledStepper(
        stringResource(Res.string.stepper_font_size),
        form.fontSize,
        MIN_FONT_SIZE,
        MAX_FONT_SIZE,
        step = 4,
        tag = UiTags.ANNOUNCE_FONT_SIZE,
    ) { v -> onUpdate { it.copy(fontSize = v) } }
    Spacer(Modifier.height(AppTheme.spacing.spacing16))
    Overline(stringResource(Res.string.overline_animation))
    Dropdown(
        selectedKey = form.animation.name,
        entries = AnnouncementAnimation.entries.map {
            MenuEntry.Item(it.name, announcementAnimationLabel(it), testTag = UiTags.announceAnimation(it.name))
        },
        onSelect = { key -> onUpdate { it.copy(animation = AnnouncementAnimation.valueOf(key)) } },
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
        onValueChange = { v -> onUpdate { it.copy(animationDuration = (v * 2).roundToInt() * 500) } },
        valueText = stringResource(Res.string.announce_duration_seconds, secondsLabel),
        modifier = Modifier.testTag(UiTags.ANNOUNCE_DURATION),
        valueRange = 0f..MAX_ANIMATION_SECONDS,
        steps = 59, // 0–30 s in 0.5 s increments
    )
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
        LabelStepper(label, value, min..max, onChange, step)
    }
}

/** The shared stepper, whose buttons say which number they change. */
@Composable
private fun LabelStepper(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit, step: Int = 1) {
    Stepper(
        value = value,
        onValueChange = onChange,
        range = range,
        decreaseContentDescription = stringResource(Res.string.cd_decrease, label),
        increaseContentDescription = stringResource(Res.string.cd_increase, label),
        step = step,
    )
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
