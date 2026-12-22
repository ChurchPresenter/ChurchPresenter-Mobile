package com.church.presenter.churchpresentermobile.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.tv_address_hint
import com.church.presenter.churchpresentermobile.strings.tv_address_invalid
import com.church.presenter.churchpresentermobile.strings.tv_connect
import com.church.presenter.churchpresentermobile.strings.tv_enter_address
import com.church.presenter.churchpresentermobile.strings.tv_kind_computer
import com.church.presenter.churchpresentermobile.strings.tv_kind_phone
import com.church.presenter.churchpresentermobile.strings.tv_pick_hint
import com.church.presenter.churchpresentermobile.strings.tv_pick_searching
import com.church.presenter.churchpresentermobile.strings.tv_pick_title
import com.church.presenter.churchpresentermobile.tv.DESKTOP_SERVICE_TYPE
import com.church.presenter.churchpresentermobile.tv.FoundService
import com.church.presenter.churchpresentermobile.tv.PHONE_SERVICE_TYPE
import com.church.presenter.churchpresentermobile.tv.ServiceFinder
import com.church.presenter.churchpresentermobile.tv.SourceKind
import com.church.presenter.churchpresentermobile.tv.TvSource
import com.church.presenter.churchpresentermobile.tv.parseAddress
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import org.jetbrains.compose.resources.stringResource

/** Everything on the network a TV can show: computers first, then phones. */
@Composable
internal fun SourcePicker(last: TvSource?, onPick: (TvSource) -> Unit) {
    val phones = rememberFound(PHONE_SERVICE_TYPE)
    val desktops = rememberFound(DESKTOP_SERVICE_TYPE)
    val sources = desktops.map { TvSource(it.name, it.host, it.port, SourceKind.DESKTOP) } +
        phones.map { TvSource(it.name, it.host, it.port, SourceKind.PHONE) }
    SourceList(sources, last, onPick)
}

/** The page itself, apart from the browsing, so it can be tested without a network. */
@Composable
internal fun SourceList(sources: List<TvSource>, last: TvSource?, onPick: (TvSource) -> Unit) {
    val colors = LocalAppColors.current
    val first = remember { FocusRequester() }
    LaunchedEffect(sources.isEmpty()) { runCatching { first.requestFocus() } }

    val shape = currentTvPageShape()
    val address = last?.let { "${it.host}:${it.port}" }.orEmpty()
    if (shape.stacked) {
        TvScrollingPage(shape, Arrangement.spacedBy(AppTheme.spacing.spacing16)) {
            SourceHeading(searching = sources.isEmpty(), shape)
            sources.forEach { SourceCard(it, onPick) }
            AddressEntry(initial = address, onConnect = onPick, modifier = Modifier.fillMaxWidth())
        }
        return
    }
    Row(
        modifier = Modifier.fillMaxSize().background(colors.background).tvPageMargins(shape),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing48),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16)) {
            SourceHeading(searching = sources.isEmpty(), shape)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12)) {
                items(sources, key = { it.name }) { source ->
                    SourceCard(
                        source,
                        onPick,
                        if (source == sources.first()) Modifier.focusRequester(first) else Modifier,
                    )
                }
            }
        }
        AddressEntry(
            initial = address,
            onConnect = onPick,
            modifier = Modifier.weight(1f),
            // A remote needs somewhere to start; on a phone it would only raise the keyboard.
            focus = if (sources.isEmpty() && !shape.compact) first else null,
        )
    }
}

@Composable
private fun SourceHeading(searching: Boolean, shape: TvPageShape) {
    val colors = LocalAppColors.current
    Text(
        stringResource(Res.string.tv_pick_title),
        color = colors.text,
        style = if (shape.compact) AppTheme.typography.displaySmall else AppTheme.typography.displayMedium,
    )
    if (searching) {
        Text(
            stringResource(Res.string.tv_pick_searching),
            color = colors.text,
            style = AppTheme.typography.bodyLarge,
        )
        Text(stringResource(Res.string.tv_pick_hint), color = colors.muted, style = AppTheme.typography.bodyLarge)
    }
}

@Composable
private fun SourceCard(source: TvSource, onPick: (TvSource) -> Unit, modifier: Modifier = Modifier) {
    TvCard(
        title = source.name,
        body = stringResource(
            if (source.kind == SourceKind.DESKTOP) Res.string.tv_kind_computer else Res.string.tv_kind_phone,
        ),
        onClick = { onPick(source) },
        modifier = modifier.fillMaxWidth().testTag(TvTags.source(source.name)),
    )
}

/** What advertises [serviceType] now, browsed for as long as the caller is on screen. */
@Composable
private fun rememberFound(serviceType: String): List<FoundService> {
    val finder = remember(serviceType) { ServiceFinder(serviceType) }
    DisposableEffect(finder) {
        finder.start()
        onDispose { finder.stop() }
    }
    return finder.found.collectAsState().value
}

/** The fallback: something on another network, or not advertising. */
@Composable
private fun AddressEntry(
    initial: String,
    onConnect: (TvSource) -> Unit,
    modifier: Modifier = Modifier,
    focus: FocusRequester? = null,
) {
    val colors = LocalAppColors.current
    var text by remember { mutableStateOf(initial) }
    var invalid by remember { mutableStateOf(false) }
    val connect = {
        val source = parseAddress(text)
        invalid = source == null
        source?.let(onConnect)
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12)) {
        Text(
            stringResource(Res.string.tv_enter_address),
            color = colors.text,
            style = AppTheme.typography.titleLarge,
        )
        TextField(
            value = text,
            onValueChange = {
                text = it
                invalid = false
            },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (focus != null) Modifier.focusRequester(focus) else Modifier)
                .testTag(TvTags.ADDRESS),
            placeholder = stringResource(Res.string.tv_address_hint),
            error = if (invalid) stringResource(Res.string.tv_address_invalid) else null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { connect() }),
        )
        TvCard(
            title = stringResource(Res.string.tv_connect),
            body = null,
            onClick = { connect() },
            modifier = Modifier.fillMaxWidth().testTag(TvTags.CONNECT),
        )
    }
}
