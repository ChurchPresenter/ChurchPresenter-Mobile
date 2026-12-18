package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.model.SpinnerSize
import com.church.presenter.churchpresentermobile.composables.progress.ProgressSpinner
import com.church.presenter.churchpresentermobile.composables.surface.HorizontalDivider
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check_circle
import com.church.presenter.churchpresentermobile.icons.ic_lock
import com.church.presenter.churchpresentermobile.icons.ic_refresh
import com.church.presenter.churchpresentermobile.icons.ic_warning
import com.church.presenter.churchpresentermobile.model.DevicePermissions
import com.church.presenter.churchpresentermobile.model.StatusWarning
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.settings_status_address_label
import com.church.presenter.churchpresentermobile.strings.settings_status_bibles
import com.church.presenter.churchpresentermobile.strings.settings_status_none
import com.church.presenter.churchpresentermobile.strings.settings_status_recheck
import com.church.presenter.churchpresentermobile.strings.settings_status_songbooks
import com.church.presenter.churchpresentermobile.strings.status_connected
import com.church.presenter.churchpresentermobile.strings.status_connecting
import com.church.presenter.churchpresentermobile.strings.status_error_title
import com.church.presenter.churchpresentermobile.strings.status_issues_detected
import com.church.presenter.churchpresentermobile.strings.status_limited_functionality
import com.church.presenter.churchpresentermobile.strings.status_not_churchpresenter_body
import com.church.presenter.churchpresentermobile.strings.status_not_churchpresenter_title
import com.church.presenter.churchpresentermobile.strings.status_permission_present
import com.church.presenter.churchpresentermobile.strings.status_permission_schedule
import com.church.presenter.churchpresentermobile.strings.status_permission_upload
import com.church.presenter.churchpresentermobile.strings.status_permissions_title
import com.church.presenter.churchpresentermobile.strings.status_unauthorized_body
import com.church.presenter.churchpresentermobile.strings.status_unauthorized_title
import com.church.presenter.churchpresentermobile.strings.status_version_line
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.util.appVersion
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** Fixed width of the permissions-and-content column beside the issue grid. */
private val StatusModalSideWidth = 420.dp

/** The permissions card is a little wider than the content card beside it, as the design draws them. */
private const val PERMISSIONS_WEIGHT = 1.15f

private val ModalCardPadding = PaddingValues(
    horizontal = AppTheme.spacing.spacing28,
    vertical = AppTheme.spacing.spacing24,
)

/**
 * The Check Server Status modal's body, laid out across a tablet.
 *
 * The phone stacks one card under the next; here a connected desktop's
 * permissions and content sit side by side, a limited one's issues fill a
 * two-column grid beside them, and a failure is one centred message with the
 * address it tried. Recheck stays at the foot whichever state is showing.
 *
 * Drawn at the startup status screen's tablet sizes ([StatusMetrics.Tablet]),
 * since the two screens show the same cards and the design draws them alike.
 */
@Composable
internal fun ServerStatusTablet(
    state: StatusUiState,
    address: String,
    onRecheck: () -> Unit,
) {
    CompositionLocalProvider(LocalStatusMetrics provides StatusMetrics.Tablet) {
        val scroll = rememberScrollState()
        Column(
            modifier = Modifier.fillMaxSize().padding(
                horizontal = AppTheme.spacing.spacing28,
                vertical = AppTheme.spacing.spacing28,
            ),
        ) {
            // The verdict scrolls if it must; Recheck stays put at the foot.
            Box(
                modifier = Modifier
                    .weight(1f)
                    .verticalScrollbar(scroll)
                    .verticalScroll(scroll)
                    // Room for the thumb beside the cards rather than over them.
                    .padding(end = AppTheme.spacing.spacing12),
            ) {
                when (state) {
                    is StatusUiState.Loading -> Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 120.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing20),
                    ) {
                        ProgressSpinner(
                            modifier = Modifier.testTag(UiTags.STATUS_DIALOG_LOADING),
                            size = SpinnerSize.Large,
                        )
                        Text(
                            stringResource(Res.string.status_connecting),
                            color = LocalAppColors.current.muted,
                            style = AppTheme.typography.bodyLarge,
                        )
                    }
                    is StatusUiState.Error -> Failure(
                        icon = vectorResource(IconsRes.drawable.ic_warning),
                        title = stringResource(Res.string.status_error_title),
                        body = state.message,
                        address = address,
                        tag = UiTags.STATUS_DIALOG_ERROR,
                    )
                    is StatusUiState.Unauthorized -> Failure(
                        icon = vectorResource(IconsRes.drawable.ic_lock),
                        title = stringResource(Res.string.status_unauthorized_title),
                        body = stringResource(Res.string.status_unauthorized_body),
                        address = address,
                        tag = UiTags.STATUS_DIALOG_UNAUTHORIZED,
                    )
                    is StatusUiState.NotChurchPresenter -> Failure(
                        icon = vectorResource(IconsRes.drawable.ic_warning),
                        title = stringResource(Res.string.status_not_churchpresenter_title),
                        body = stringResource(Res.string.status_not_churchpresenter_body),
                        address = address,
                        tag = UiTags.STATUS_DIALOG_NOT_CHURCHPRESENTER,
                    )
                    is StatusUiState.Success -> Answered(state)
                }
            }
            Spacer(Modifier.height(AppTheme.spacing.spacing20))
            RecheckBar(onRecheck)
        }
    }
}

/** A desktop that answered: the banner, then permissions beside content, then the issues if any. */
@Composable
private fun Answered(state: StatusUiState.Success) {
    val colors = LocalAppColors.current
    val status = state.status
    val warnings = state.warnings
    val limited = warnings.isNotEmpty()
    Column {
        Banner(
            icon = vectorResource(if (limited) IconsRes.drawable.ic_warning else IconsRes.drawable.ic_check_circle),
            tint = if (limited) colors.warning else colors.accent,
            title = stringResource(
                if (limited) Res.string.status_limited_functionality else Res.string.status_connected,
            ),
            subtitle = stringResource(Res.string.status_version_line, status.appVersion ?: "—", appVersion),
        )
        Spacer(Modifier.height(AppTheme.spacing.spacing20))
        if (limited) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing20),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.width(StatusModalSideWidth),
                    verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing20),
                ) {
                    Permissions(status.permissions)
                    Content(status.bibles, status.songbooks)
                }
                Column(modifier = Modifier.weight(1f)) { Issues(warnings) }
            }
        } else {
            Row(
                modifier = Modifier.height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing20),
            ) {
                Permissions(status.permissions, modifier = Modifier.weight(PERMISSIONS_WEIGHT).fillMaxHeight())
                Content(status.bibles, status.songbooks, modifier = Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
}

/** The tinted strip across the top: an icon, the verdict, and the two versions under it. */
@Composable
private fun Banner(icon: ImageVector, tint: Color, title: String, subtitle: String) {
    val colors = LocalAppColors.current
    val shape = AppTheme.shapes.radius24
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tint.copy(alpha = 0.08f))
            .border(1.dp, tint.copy(alpha = 0.24f), shape)
            .padding(horizontal = AppTheme.spacing.spacing28, vertical = AppTheme.spacing.spacing24),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing20),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(40.dp))
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
            Text(
                text = title,
                color = colors.text,
                style = AppTheme.typography.displaySmall,
                modifier = Modifier.testTag(UiTags.STATUS_DIALOG_CONNECTED),
            )
            Text(
                text = subtitle,
                color = colors.muted,
                style = AppTheme.typography.bodyLarge,
                modifier = Modifier.testTag(UiTags.STATUS_DIALOG_SERVER_VERSION),
            )
        }
    }
}

@Composable
private fun Permissions(permissions: DevicePermissions, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val m = LocalStatusMetrics.current
    SettingsCard(
        modifier = modifier.testTag(UiTags.STATUS_DIALOG_PERMISSIONS),
        radius = AppTheme.radius.radius24,
        padding = ModalCardPadding,
    ) {
        Text(
            stringResource(Res.string.status_permissions_title),
            color = colors.text,
            style = m.card.title(AppTheme.typography),
        )
        PermissionLine(stringResource(Res.string.status_permission_present), permissions.canPresent)
        HorizontalDivider()
        PermissionLine(stringResource(Res.string.status_permission_schedule), permissions.canAddToSchedule)
        HorizontalDivider()
        PermissionLine(stringResource(Res.string.status_permission_upload), permissions.canUploadFiles, last = true)
    }
}

@Composable
private fun PermissionLine(label: String, granted: Boolean, last: Boolean = false) {
    val colors = LocalAppColors.current
    val m = LocalStatusMetrics.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(
            top = AppTheme.spacing.spacing16,
            bottom = if (last) 0.dp else AppTheme.spacing.spacing16,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = vectorResource(
                if (granted) {
                    IconsRes.drawable.ic_check_circle
                } else {
                    IconsRes.drawable.ic_warning
                },
            ),
            contentDescription = null,
            tint = if (granted) colors.accent else colors.danger,
            modifier = Modifier.size(m.row.icon),
        )
        Spacer(Modifier.width(m.row.iconGap))
        Text(
            text = label,
            style = m.row.text(AppTheme.typography),
            color = if (granted) colors.text else colors.danger,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = if (granted) "true" else "false",
            style = m.row.value(AppTheme.typography),
            color = if (granted) colors.accent else colors.danger,
        )
    }
}

@Composable
private fun Content(bibles: List<String>, songbooks: List<String>, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val m = LocalStatusMetrics.current
    val none = stringResource(Res.string.settings_status_none)
    SettingsCard(modifier = modifier, radius = AppTheme.radius.radius24, padding = ModalCardPadding) {
        Text(
            stringResource(Res.string.settings_status_bibles),
            color = colors.text,
            style = m.card.title(AppTheme.typography),
        )
        Text(
            text = if (bibles.isEmpty()) none else bibles.joinToString("\n") { "• $it" },
            color = if (bibles.isEmpty()) colors.muted else colors.text,
            style = m.row.text(AppTheme.typography),
            modifier = Modifier.padding(top = AppTheme.spacing.spacing08).testTag(UiTags.STATUS_DIALOG_BIBLES),
        )
        Text(
            stringResource(Res.string.settings_status_songbooks),
            color = colors.text,
            style = m.card.title(AppTheme.typography),
            modifier = Modifier.padding(top = AppTheme.spacing.spacing20),
        )
        Text(
            text = if (songbooks.isEmpty()) none else songbooks.joinToString("\n") { "• $it" },
            color = if (songbooks.isEmpty()) colors.muted else colors.text,
            style = m.row.text(AppTheme.typography),
            modifier = Modifier.padding(top = AppTheme.spacing.spacing08).testTag(UiTags.STATUS_DIALOG_SONGBOOKS),
        )
    }
}

/** "Issues detected", the count, and the warnings two to a row. */
@Composable
private fun Issues(warnings: List<StatusWarning>) {
    val colors = LocalAppColors.current
    Column(modifier = Modifier.testTag(UiTags.STATUS_DIALOG_WARNINGS)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = AppTheme.spacing.spacing16),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.status_issues_detected),
                color = colors.muted,
                style = AppTheme.typography.labelMediumBold,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = warnings.size.toString(),
                color = colors.danger,
                style = AppTheme.typography.bodyMediumBold,
            )
        }
        warnings.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
            ) {
                // A lone last card takes the whole row, like the cards above it.
                row.forEach { warning -> IssueCard(warning, modifier = Modifier.weight(1f).fillMaxHeight()) }
            }
            Spacer(Modifier.height(AppTheme.spacing.spacing12))
        }
    }
}

/** One warning: its icon and title, its code in small type under them, and the explanation. */
@Composable
private fun IssueCard(warning: StatusWarning, modifier: Modifier = Modifier) {
    val colors = LocalAppColors.current
    val (icon, title, body) = warningDetails(warning)
    val shape = AppTheme.shapes.radius16
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.danger.copy(alpha = 0.07f))
            .border(1.dp, colors.danger.copy(alpha = 0.26f), shape)
            .padding(horizontal = AppTheme.spacing.spacing20, vertical = AppTheme.spacing.spacing20),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(icon, contentDescription = null, tint = colors.danger, modifier = Modifier.size(19.dp))
            Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
                Text(
                    title,
                    color = colors.text,
                    style = AppTheme.typography.titleSmall,
                )
                Text(
                    warning::class.simpleName ?: warning.toString(),
                    color = colors.danger,
                    style = AppTheme.typography.caption,
                )
            }
        }
        Text(
            body,
            color = colors.muted,
            style = AppTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = AppTheme.spacing.spacing12),
        )
    }
}

/** A failure: a big icon, the verdict, the explanation, and the address that was tried. */
@Composable
private fun Failure(icon: ImageVector, title: String, body: String, address: String, tag: String) {
    val colors = LocalAppColors.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = AppTheme.spacing.spacing60),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = colors.danger, modifier = Modifier.size(78.dp))
        Text(
            text = title,
            color = colors.danger,
            style = AppTheme.typography.displayLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = AppTheme.spacing.spacing28).testTag(tag),
        )
        Text(
            text = body,
            color = colors.muted,
            style = AppTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = AppTheme.spacing.spacing16).widthIn(max = 620.dp),
        )
        Row(
            modifier = Modifier
                .padding(top = AppTheme.spacing.spacing28)
                .clip(AppTheme.shapes.radius16)
                .background(colors.surface)
                .border(1.dp, colors.borderSubtle, AppTheme.shapes.radius16)
                .padding(horizontal = AppTheme.spacing.spacing24, vertical = AppTheme.spacing.spacing16),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16),
        ) {
            Text(
                text = stringResource(Res.string.settings_status_address_label).uppercase(),
                color = colors.muted,
                style = AppTheme.typography.overline,
            )
            Text(text = address, color = colors.text, style = AppTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun RecheckBar(onRecheck: () -> Unit) {
    val shape = AppTheme.shapes.radius16
    StandardButton(
        text = stringResource(Res.string.settings_status_recheck),
        onClick = onRecheck,
        modifier = Modifier.testTag(UiTags.STATUS_DIALOG_RECHECK),
        hierarchy = ButtonHierarchy.Secondary,
        intent = ButtonIntent.Neutral,
        icon = vectorResource(IconsRes.drawable.ic_refresh),
        fullWidth = true,
    )
}
