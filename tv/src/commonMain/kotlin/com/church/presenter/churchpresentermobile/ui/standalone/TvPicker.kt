package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_tv_outlined
import com.church.presenter.churchpresentermobile.network.createActionHttpClient
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.tv_picker_failed
import com.church.presenter.churchpresentermobile.strings.tv_picker_hint
import com.church.presenter.churchpresentermobile.strings.tv_picker_needs_source
import com.church.presenter.churchpresentermobile.strings.tv_picker_showing
import com.church.presenter.churchpresentermobile.strings.tv_picker_stop
import com.church.presenter.churchpresentermobile.strings.tv_picker_title
import com.church.presenter.churchpresentermobile.tv.FoundService
import com.church.presenter.churchpresentermobile.tv.ServiceFinder
import com.church.presenter.churchpresentermobile.tv.TV_SERVICE_TYPE
import com.church.presenter.churchpresentermobile.tv.TvSource
import com.church.presenter.churchpresentermobile.tv.clearTv
import com.church.presenter.churchpresentermobile.tv.showOnTv
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.TvPickerViewModel
import io.ktor.client.HttpClient
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * The TVs on this network running ChurchPresenter; tapping one sends [source]
 * to it, so nobody has to find the TV's remote.
 *
 * Finds its own TVs and owns its own ViewModel per the project rule.
 *
 * @param source What a tap sends, or null when there is nothing to send yet —
 *   the phone's display server has no address until it is presenting.
 */
@Composable
fun TvPicker(
    source: TvSource?,
    modifier: Modifier = Modifier,
    /** Supplied by tests only; the picker owns its own otherwise. */
    providedViewModel: TvPickerViewModel? = null,
) {
    val viewModel: TvPickerViewModel = providedViewModel ?: viewModel(key = "tv_picker") {
        // Made here, not remembered: the ViewModel outlives this screen, and a
        // client closed with the screen would fail every send after reopening it.
        tvPickerViewModel(createActionHttpClient())
    }
    val finder = remember { ServiceFinder(TV_SERVICE_TYPE) }
    DisposableEffect(finder) {
        finder.start()
        onDispose { finder.stop() }
    }
    val tvs by finder.found.collectAsState()
    val showingOn by viewModel.showingOn.collectAsState()
    val failedOn by viewModel.failedOn.collectAsState()

    TvPickerContent(
        tvs = tvs,
        canSend = source != null,
        showingOn = showingOn,
        failedOn = failedOn,
        onSend = { tv -> source?.let { viewModel.send(tv, it) } },
        onStop = viewModel::stop,
        modifier = modifier,
    )
}

/** A ViewModel that tells TVs over [client] and closes it when it is done. */
internal fun tvPickerViewModel(client: HttpClient) = TvPickerViewModel(
    show = { tv, what -> showOnTv(client, tv, what) },
    clear = { tv -> clearTv(client, tv) },
    release = client::close,
)

/** The list itself, separate so it can be tested without a network to browse. */
@Composable
internal fun TvPickerContent(
    tvs: List<FoundService>,
    canSend: Boolean,
    showingOn: String?,
    failedOn: String?,
    onSend: (FoundService) -> Unit,
    onStop: (FoundService) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
        Text(
            text = stringResource(Res.string.tv_picker_title),
            color = colors.text,
            style = AppTheme.typography.titleMedium,
        )
        if (tvs.isEmpty()) {
            Text(
                text = stringResource(Res.string.tv_picker_hint),
                color = colors.muted,
                style = AppTheme.typography.caption,
                modifier = Modifier.testTag(TvPickerTags.TVS_EMPTY),
            )
        } else if (!canSend) {
            Text(
                text = stringResource(Res.string.tv_picker_needs_source),
                color = colors.muted,
                style = AppTheme.typography.caption,
                modifier = Modifier.testTag(TvPickerTags.TVS_NEED_SOURCE),
            )
        }
        tvs.forEach { tv ->
            TvRow(
                tv = tv,
                enabled = canSend,
                showing = tv.name == showingOn,
                failed = tv.name == failedOn,
                onSend = { onSend(tv) },
                onStop = { onStop(tv) },
            )
        }
    }
}

@Composable
private fun TvRow(
    tv: FoundService,
    enabled: Boolean,
    showing: Boolean,
    failed: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
) {
    val colors = LocalAppColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(TvPickerTags.tv(tv.name))
            .clip(AppTheme.shapes.radius16)
            .background(if (showing) colors.accentTint else colors.surface)
            .clickable(enabled = enabled, onClick = onSend)
            .padding(AppTheme.spacing.spacing12),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12),
    ) {
        Icon(
            imageVector = vectorResource(IconsRes.drawable.ic_tv_outlined),
            contentDescription = null,
            tint = if (showing) colors.accent else colors.muted,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = tv.name, color = colors.text, style = AppTheme.typography.bodyMediumMedium)
            when {
                failed -> Text(
                    text = stringResource(Res.string.tv_picker_failed),
                    color = colors.danger,
                    style = AppTheme.typography.caption,
                    modifier = Modifier.testTag(TvPickerTags.tvFailed(tv.name)),
                )
                showing -> Text(
                    text = stringResource(Res.string.tv_picker_showing),
                    color = colors.accent,
                    style = AppTheme.typography.caption,
                )
            }
        }
        if (showing) {
            StandardButton(
                text = stringResource(Res.string.tv_picker_stop),
                onClick = onStop,
                modifier = Modifier.testTag(TvPickerTags.tvStop(tv.name)),
                hierarchy = ButtonHierarchy.Tertiary,
            )
        }
    }
}
