package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.TagIntent
import com.church.presenter.churchpresentermobile.composables.chip.Tag
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.model.IconButtonSize
import com.church.presenter.churchpresentermobile.composables.model.IconButtonStyle
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_close
import com.church.presenter.churchpresentermobile.icons.ic_delete_outlined
import com.church.presenter.churchpresentermobile.icons.ic_edit_outlined
import com.church.presenter.churchpresentermobile.icons.ic_star
import org.jetbrains.compose.resources.vectorResource
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_go_live
import com.church.presenter.churchpresentermobile.strings.cd_delete
import com.church.presenter.churchpresentermobile.strings.cd_deny
import com.church.presenter.churchpresentermobile.strings.cd_edit
import com.church.presenter.churchpresentermobile.strings.qa_action_approve
import com.church.presenter.churchpresentermobile.strings.qa_action_stop
import com.church.presenter.churchpresentermobile.strings.qa_badge_answered
import com.church.presenter.churchpresentermobile.strings.qa_badge_approved
import com.church.presenter.churchpresentermobile.strings.qa_badge_denied
import com.church.presenter.churchpresentermobile.strings.qa_badge_live
import com.church.presenter.churchpresentermobile.strings.qa_upvotes_count
import com.church.presenter.churchpresentermobile.model.Question
import com.church.presenter.churchpresentermobile.model.QuestionStatus
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource

/** One question on the moderation board, and the pills and badges it is drawn with. */
@Composable
internal fun QuestionCard(
    question: Question,
    isDisplayed: Boolean,
    showVotes: Boolean = false,
    onApprove: () -> Unit,
    onDeny: () -> Unit,
    onStartEdit: () -> Unit,
    onDisplay: () -> Unit,
    onApproveAndDisplay: () -> Unit,
    onDelete: () -> Unit,
    onStop: () -> Unit,
) {
    val colors = LocalAppColors.current
    val isLive = isDisplayed
    val isPending = question.status == QuestionStatus.PENDING
    val shape = RoundedCornerShape(14.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(UiTags.qaCard(question.id))
            .clip(shape)
            .background(if (isLive) colors.accentTint else colors.surface)
            .border(
                width = if (isLive) 1.5.dp else 1.dp,
                color = if (isLive) colors.accent else colors.borderSubtle,
                shape = shape
            )
            .padding(horizontal = AppTheme.spacing.spacing16, vertical = AppTheme.spacing.spacing12)
    ) {
        // Row 1: question text + status badge
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                if (question.submitterName.isNotBlank()) {
                    Text(
                        question.submitterName,
                        style = AppTheme.typography.caption,
                        color = colors.muted,
                    )
                    Spacer(Modifier.height(AppTheme.spacing.spacing02))
                }
                Text(
                    question.text,
                    style = AppTheme.typography.bodyMediumMedium,
                    color = if (isPending && !isLive) colors.muted else colors.text,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(AppTheme.spacing.spacing10))
            StatusBadge(question = question, isLive = isLive)
        }

        Spacer(Modifier.height(AppTheme.spacing.spacing12))

        // Row 2: votes (left) + actions (right)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showVotes) {
                Icon(
                    vectorResource(IconsRes.drawable.ic_star),
                    contentDescription = null,
                    tint = colors.muted,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(AppTheme.spacing.spacing04))
                Text(
                    stringResource(Res.string.qa_upvotes_count, question.upvotes),
                    style = AppTheme.typography.caption,
                    color = colors.muted,
                    modifier = Modifier.testTag(UiTags.qaVotes(question.id)),
                )
            }
            Spacer(Modifier.weight(1f))

            Row(
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing06),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    vectorResource(IconsRes.drawable.ic_edit_outlined),
                    stringResource(Res.string.cd_edit),
                    onClick = onStartEdit,
                    modifier = Modifier.testTag(UiTags.qaEdit(question.id)),
                    style = IconButtonStyle.Tile,
                    size = IconButtonSize.ExtraSmall,
                )
                IconButton(
                    vectorResource(IconsRes.drawable.ic_delete_outlined),
                    stringResource(Res.string.cd_delete),
                    onClick = onDelete,
                    modifier = Modifier.testTag(UiTags.qaDelete(question.id)),
                    style = IconButtonStyle.Tile,
                    size = IconButtonSize.ExtraSmall,
                )
                StatusActions(
                    question = question,
                    isLive = isLive,
                    onApprove = onApprove,
                    onDeny = onDeny,
                    onDisplay = onDisplay,
                    onApproveAndDisplay = onApproveAndDisplay,
                    onStop = onStop,
                )
            }
        }
    }
}

/** The actions that depend on where the question is — live, approved, pending or finished. */
@Composable
private fun StatusActions(
    question: Question,
    isLive: Boolean,
    onApprove: () -> Unit,
    onDeny: () -> Unit,
    onDisplay: () -> Unit,
    onApproveAndDisplay: () -> Unit,
    onStop: () -> Unit,
) {
    when {
        isLive -> StandardButton(
            text = stringResource(Res.string.qa_action_stop),
            onClick = onStop,
            modifier = Modifier.testTag(UiTags.qaStop(question.id)),
            hierarchy = ButtonHierarchy.Secondary,
            intent = ButtonIntent.Critical,
        )
        question.status == QuestionStatus.APPROVED -> {
            IconButton(
                vectorResource(IconsRes.drawable.ic_close),
                stringResource(Res.string.cd_deny),
                onClick = onDeny,
                modifier = Modifier.testTag(UiTags.qaDeny(question.id)),
                style = IconButtonStyle.Critical,
                size = IconButtonSize.ExtraSmall,
            )
            StandardButton(
                text = stringResource(Res.string.action_go_live),
                onClick = onDisplay,
                modifier = Modifier.testTag(UiTags.qaGoLive(question.id)),
                hierarchy = ButtonHierarchy.Primary,
            )
        }
        question.status == QuestionStatus.PENDING -> {
            IconButton(
                vectorResource(IconsRes.drawable.ic_close),
                stringResource(Res.string.cd_deny),
                onClick = onDeny,
                modifier = Modifier.testTag(UiTags.qaDeny(question.id)),
                style = IconButtonStyle.Critical,
                size = IconButtonSize.ExtraSmall,
            )
            StandardButton(
                text = stringResource(Res.string.qa_action_approve),
                onClick = onApprove,
                modifier = Modifier.testTag(UiTags.qaApprove(question.id)),
                hierarchy = ButtonHierarchy.Secondary,
            )
        }
        else -> { // DONE / DENIED (finished tab)
            StandardButton(
                text = stringResource(Res.string.qa_action_approve),
                onClick = onApprove,
                modifier = Modifier.testTag(UiTags.qaApprove(question.id)),
                hierarchy = ButtonHierarchy.Secondary,
            )
            StandardButton(
                text = stringResource(Res.string.action_go_live),
                onClick = onApproveAndDisplay,
                modifier = Modifier.testTag(UiTags.qaGoLive(question.id)),
                hierarchy = ButtonHierarchy.Primary,
            )
        }
    }
}

@Composable
private fun StatusBadge(question: Question, isLive: Boolean) {
    val id = question.id
    when {
        isLive -> Tag(
            text = stringResource(Res.string.qa_badge_live),
            modifier = Modifier.testTag(UiTags.qaBadge(id, QaBadge.LIVE)),
            intent = TagIntent.Success,
        )
        question.status == QuestionStatus.APPROVED -> Tag(
            text = stringResource(Res.string.qa_badge_approved),
            modifier = Modifier.testTag(UiTags.qaBadge(id, QaBadge.APPROVED)),
            intent = TagIntent.Neutral,
        )
        question.status == QuestionStatus.DENIED -> Tag(
            text = stringResource(Res.string.qa_badge_denied),
            modifier = Modifier.testTag(UiTags.qaBadge(id, QaBadge.DENIED)),
            intent = TagIntent.Danger,
        )
        question.status == QuestionStatus.DONE -> Tag(
            text = stringResource(Res.string.qa_badge_answered),
            modifier = Modifier.testTag(UiTags.qaBadge(id, QaBadge.ANSWERED)),
            intent = TagIntent.Neutral,
        )
        else -> {} // pending: no badge (muted text conveys it)
    }
}

/** The badge kinds a card can carry, named in one place for [UiTags.qaBadge]. */
internal object QaBadge {
    const val LIVE = "live"
    const val APPROVED = "approved"
    const val DENIED = "denied"
    const val ANSWERED = "answered"
}

