package com.church.presenter.churchpresentermobile.ui.tv

import android.app.Activity
import android.os.Build
import android.widget.VideoView
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import com.church.presenter.churchpresentermobile.network.createWebSocketClient
import com.church.presenter.churchpresentermobile.signage.HttpContentSource
import com.church.presenter.churchpresentermobile.signage.ManifestSync
import com.church.presenter.churchpresentermobile.signage.PlayerInfo
import com.church.presenter.churchpresentermobile.signage.ScreenPreviews
import com.church.presenter.churchpresentermobile.signage.SignageConnection
import com.church.presenter.churchpresentermobile.signage.SignageDialer
import com.church.presenter.churchpresentermobile.signage.SignagePlayer
import com.church.presenter.churchpresentermobile.signage.SignageScreen
import com.church.presenter.churchpresentermobile.signage.SignageStore
import com.church.presenter.churchpresentermobile.signage.SyncResult
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.tv_signage_searching
import com.church.presenter.churchpresentermobile.tv.DESKTOP_SERVICE_TYPE
import com.church.presenter.churchpresentermobile.tv.KeepScreenOn
import com.church.presenter.churchpresentermobile.tv.ServiceFinder
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.churchpresenter.signage.core.MediaKind
import org.churchpresenter.signage.core.PlaylistItem
import org.jetbrains.compose.resources.stringResource
import java.io.File

/** `java.time`, which the schedule runs on, arrived in Android 8; every Android TV has it. */
actual val signageSupported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O

/**
 * The TV as a signage player, alongside the Raspberry Pi one: paired from the
 * desktop's Signage tab, it plays that screen's playlists and schedule on its
 * own, with the computer off.
 *
 * It lists only what it can do, so the desktop sends nothing else: pictures,
 * videos and streams, a wipe and a preview. No web pages or touch kiosks (no
 * Chromium here), no self-update (the app store does that) and no HDMI-CEC, so a
 * `tv_off` block shows black and the TV's own timer turns it off.
 */
@Composable
actual fun SignageMode(appVersion: String, onFilled: (Boolean) -> Unit) {
    KeepScreenOn()
    val context = LocalContext.current
    val finder = remember { ServiceFinder(DESKTOP_SERVICE_TYPE) }
    DisposableEffect(finder) {
        finder.start()
        onDispose { finder.stop() }
    }
    // One client for the socket and the downloads: it has no request timeout, which
    // a large video needs.
    val client = remember { createWebSocketClient() }
    DisposableEffect(client) { onDispose { client.close() } }
    val store = remember { SignageStore(File(context.filesDir, "signage").apply { mkdirs() }) }
    val dialer = remember { SignageDialer(client, store) }
    val player = remember {
        val previews = (context as? Activity)?.window?.let(::ScreenPreviews)
        SignagePlayer(
            store = store,
            sync = { address ->
                val token = store.identity().token.orEmpty()
                runCatching {
                    dialer.open(address).use {
                        ManifestSync(store, HttpContentSource(it.client, it.http, token)).sync()
                    }
                }.getOrElse { if (it is CancellationException) throw it else SyncResult.Failed("link: ${it.message}") }
            },
            previews = previews?.let { it::take },
        )
    }
    LaunchedEffect(player) {
        val metrics = context.resources.displayMetrics
        launch { player.runScreen() }
        SignageConnection(
            client = client,
            store = store,
            player = player,
            info = PlayerInfo(appVersion, metrics.widthPixels, metrics.heightPixels),
            addresses = { finder.found.value.map { "${it.host}:${it.port}" } },
            dialer = dialer,
        ).run()
    }
    val screen by player.screen.collectAsState()
    val fills = screen != SignageScreen.Searching && screen !is SignageScreen.Pairing
    LaunchedEffect(fills) { onFilled(fills) }
    val identify by player.identify.collectAsState()
    Box(modifier = Modifier.fillMaxSize().background(AppTheme.colors.background).testTag(TvTags.SIGNAGE)) {
        SignageContent(screen, onVideoEnded = player::itemEnded)
        identify?.let { name ->
            Text(
                text = name,
                color = AppTheme.colors.text,
                style = AppTheme.typography.displayLarge,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
private fun SignageContent(screen: SignageScreen, onVideoEnded: () -> Unit) {
    when (screen) {
        SignageScreen.Searching -> TvMessage(stringResource(Res.string.tv_signage_searching))
        is SignageScreen.Pairing -> PairingCard(screen.code)
        is SignageScreen.Idle -> IdleCard(screen.title, screen.logo)
        SignageScreen.Blank -> Box(Modifier.fillMaxSize().background(AppTheme.colors.background))
        is SignageScreen.Playing -> PlayingItem(screen.item, screen.file, onVideoEnded)
    }
}

@Composable
private fun PlayingItem(item: PlaylistItem, file: File?, onVideoEnded: () -> Unit) {
    val fade = tween<Float>(item.transitionMs.toInt())
    Crossfade(targetState = item to file, animationSpec = fade, label = "signage") { (shown, source) ->
        when (shown.kind) {
            MediaKind.IMAGE -> AsyncImage(
                model = source,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
            MediaKind.VIDEO, MediaKind.STREAM ->
                VideoItem(videoAddress(shown, source), onVideoEnded)
            MediaKind.WEB -> Unit
        }
    }
}

/** Where a video is played from: the file this TV holds, or a stream's address. */
internal fun videoAddress(item: PlaylistItem, file: File?): String =
    file?.toUri()?.toString() ?: item.url.orEmpty()

@Composable
private fun VideoItem(uri: String, onEnded: () -> Unit) {
    AndroidView(
        factory = { context -> VideoView(context).apply { play(uri, onEnded) } },
        modifier = Modifier.fillMaxSize(),
    )
}

/** Plays [uri], calling [onEnded] when it is over. `internal` only so a test can do it without a window. */
internal fun VideoView.play(uri: String, onEnded: () -> Unit) {
    setVideoURI(uri.toUri())
    setOnPreparedListener { it.start() }
    setOnCompletionListener { onEnded() }
    // A stream that will not play is passed over, never left as an error dialog.
    setOnErrorListener { _, _, _ ->
        onEnded()
        true
    }
}
