package com.church.presenter.churchpresentermobile.ui.tv

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import com.church.presenter.churchpresentermobile.composables.chip.Tag
import com.church.presenter.churchpresentermobile.composables.model.TagIntent
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.model.SlideBackdrop
import com.church.presenter.churchpresentermobile.network.createWebSocketClient
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.tv_connecting
import com.church.presenter.churchpresentermobile.strings.tv_ended
import com.church.presenter.churchpresentermobile.strings.tv_reconnecting
import com.church.presenter.churchpresentermobile.strings.tv_too_new
import com.church.presenter.churchpresentermobile.tv.KeepScreenOn
import com.church.presenter.churchpresentermobile.tv.LiveState
import com.church.presenter.churchpresentermobile.tv.SourceKind
import com.church.presenter.churchpresentermobile.tv.TvSource
import com.church.presenter.churchpresentermobile.tv.desktopLiveStates
import com.church.presenter.churchpresentermobile.tv.phoneLiveStates
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** How long a dropped phone is given before the TV says it is reconnecting. */
private const val QUIET_RECONNECT_MS = 3_000L

/** How long the info card stays up after OK is held. */
private const val INFO_SHOWN_MS = 8_000L

/**
 * What a source is showing, full screen. A phone's slide is drawn by
 * [slideOutput], the same renderer as its preview, Cast and HDMI; a
 * desktop's output arrives as finished pictures, so the TV matches its projector.
 *
 * @param onFilled Told whether a slide or picture fills the screen, rather than a message.
 */
@Composable
internal fun TvLiveScreen(
    source: TvSource,
    slideOutput: @Composable (Slide) -> Unit,
    onFilled: (Boolean) -> Unit = {},
) {
    KeepScreenOn()
    val client = remember { createWebSocketClient() }
    DisposableEffect(client) { onDispose { client.close() } }
    val states = remember(source, client) {
        when (source.kind) {
            SourceKind.PHONE -> phoneLiveStates(source, client)
            SourceKind.DESKTOP -> desktopLiveStates(source, client)
        }
    }
    val state by states.collectAsState(initial = LiveState.Connecting)
    val fills = state.fillsScreen()
    LaunchedEffect(source, fills) { onFilled(fills) }
    var infoShown by remember { mutableStateOf(false) }
    val okKey = remember { HeldOkKey() }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    LaunchedEffect(infoShown) {
        if (infoShown) {
            delay(INFO_SHOWN_MS)
            infoShown = false
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focus)
            .onPreviewKeyEvent { event ->
                if (okKey.update(event.key in OK_KEYS, event.type == KeyEventType.KeyDown)) infoShown = true
                false
            }
            .focusable(),
    ) {
        TvLiveContent(state, source.name, slideOutput)
        if (infoShown) TvInfoOverlay(source, state, Modifier.align(Alignment.TopEnd))
    }
}

/** Whether a slide or picture is up, edge to edge, rather than a message. */
internal fun LiveState.fillsScreen(): Boolean = when (this) {
    is LiveState.Showing, is LiveState.Picture -> true
    is LiveState.Lost -> lastSlide != null || lastPicture != null
    LiveState.Connecting, LiveState.Ended, LiveState.TooNew -> false
}

/**
 * What the TV draws for [state]. Separate from the connection so it can be
 * tested and photographed without a phone.
 */
@Composable
internal fun TvLiveContent(state: LiveState, sourceName: String, slideOutput: @Composable (Slide) -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(AppTheme.colors.background).testTag(TvTags.LIVE)) {
        when (state) {
            LiveState.Connecting -> TvMessage(stringResource(Res.string.tv_connecting, sourceName))
            is LiveState.Showing -> slideOutput(state.slide.withoutCamera())
            is LiveState.Picture -> DesktopPicture(state.image, state.version)
            is LiveState.Lost -> {
                // The last slide stays up: a few seconds stale beats a black room.
                when {
                    state.lastPicture != null -> DesktopPicture(state.lastPicture, 0)
                    state.lastSlide != null -> slideOutput(state.lastSlide.withoutCamera())
                    else -> TvMessage(stringResource(Res.string.tv_connecting, sourceName))
                }
                ReconnectingBadge(sourceName, Modifier.align(Alignment.BottomEnd))
            }
            LiveState.Ended -> TvMessage(stringResource(Res.string.tv_ended))
            LiveState.TooNew -> TvMessage(stringResource(Res.string.tv_too_new))
        }
    }
}

/**
 * A desktop's output. Keyed on [version] because the picture is painted over in
 * place: to Compose it is the same object, and nothing would redraw it.
 */
@Composable
private fun DesktopPicture(image: ImageBitmap, version: Int) {
    key(version) {
        Image(
            painter = BitmapPainter(image),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/**
 * A small, late notice in the corner. Late, because a phone that blinks off
 * Wi-Fi for a second should not put a message over the sermon slide.
 */
@Composable
private fun ReconnectingBadge(sourceName: String, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(QUIET_RECONNECT_MS)
        visible = true
    }
    if (!visible) return
    Tag(
        text = stringResource(Res.string.tv_reconnecting, sourceName),
        modifier = modifier.padding(AppTheme.spacing.spacing24).testTag(TvTags.STATUS),
        intent = TagIntent.Warning,
        loading = true,
        allCaps = false,
    )
}

/** The sender's camera cannot be seen from here, and this screen's own is not it. */
internal fun Slide.withoutCamera(): Slide =
    if (backdrop == SlideBackdrop.CAMERA) copy(backdrop = SlideBackdrop.GRADIENT) else this
