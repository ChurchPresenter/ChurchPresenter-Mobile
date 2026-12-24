package com.church.presenter.churchpresentermobile.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.LocalPlatformContext
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.crossfade
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.network.ServerEventService
import com.church.presenter.churchpresentermobile.network.createImageHttpClient
import com.church.presenter.churchpresentermobile.pingDeviceId
import com.church.presenter.churchpresentermobile.startsInDemoMode
import com.church.presenter.churchpresentermobile.util.Analytics
import com.church.presenter.churchpresentermobile.util.AnalyticsEvent
import com.church.presenter.churchpresentermobile.util.CrashReporting
import com.church.presenter.churchpresentermobile.util.Logger
import com.church.presenter.churchpresentermobile.util.RemoteConfig
import com.church.presenter.churchpresentermobile.util.RemoteConfigDefaults
import com.church.presenter.churchpresentermobile.util.RemoteConfigKeys
import com.church.presenter.churchpresentermobile.util.appVersion
import com.church.presenter.churchpresentermobile.util.isDebugBuild
import com.church.presenter.churchpresentermobile.viewmodel.StatusUiState
import com.church.presenter.churchpresentermobile.viewmodel.StatusViewModel
import kotlinx.coroutines.flow.first

/**
 * The network work that belongs to the app being open rather than to a screen: the live-map pings,
 * and pausing the WebSocket while the app is in the background.
 *
 * @param onLaunchPing how the launch ping is sent, taking the install id. Tests replace it.
 * @param onConnectedPing how the ping for the first connection is sent, likewise.
 */
@Composable
internal fun DesktopConnectionLifecycle(
    settings: AppSettings,
    desktop: ServerEventService,
    onLaunchPing: (String) -> Unit,
    onConnectedPing: (String) -> Unit,
) {
    LaunchedEffect(Unit) {
        onLaunchPing(pingDeviceId(settings.isTelemetryEnabled, settings.deviceId))
    }
    // A second ping once a desktop answers, which is how the map tells paired use from standalone.
    // Only the first connection counts, so reconnecting does not send another.
    LaunchedEffect(desktop) {
        desktop.connected.first { it }
        onConnectedPing(pingDeviceId(settings.isTelemetryEnabled, settings.deviceId))
    }
    // Retrying in the background keeps threads busy and can surface as a background ANR.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, desktop) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> desktop.pause()
                Lifecycle.Event.ON_START -> desktop.resume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
}

/** Puts the server's address on every crash report, again after each save of the settings. */
@Composable
internal fun ReportServerAddress(settings: AppSettings, settingsSaveToken: Int) {
    LaunchedEffect(settingsSaveToken) {
        CrashReporting.setCustomKey("server_url", settings.apiBaseUrl)
        CrashReporting.setCustomKey("server_host", settings.host)
        CrashReporting.setCustomKey("server_port", settings.port.toString())
        if (settingsSaveToken > 0) {
            Analytics.logEvent(AnalyticsEvent.SETTINGS_SAVED)
        }
    }
}

/**
 * Whether the app shows canned content, as Firebase Remote Config says.
 *
 * Read at once so there is a value before the fetch, then again when it completes. A debug build
 * never fetches, so it always works against live data.
 *
 * @param isDebug which kind of build this is. A parameter so a test can be the release one.
 */
@Composable
internal fun rememberDemoMode(isDebug: Boolean = isDebugBuild): Boolean {
    fun flag() = RemoteConfig.getBoolean(RemoteConfigKeys.IS_DEMO_MODE, RemoteConfigDefaults.IS_DEMO_MODE)

    var isDemoMode by remember { mutableStateOf(startsInDemoMode(isDebug = isDebug, remoteFlag = flag())) }
    if (!isDebug) {
        LaunchedEffect(Unit) { RemoteConfig.fetchAndActivate { _ -> isDemoMode = flag() } }
    }
    LaunchedEffect(isDemoMode) { Logger.d("App", "isDemoMode = $isDemoMode") }
    return isDemoMode
}

/** What the desktop answered about itself, and what it lets this device do. */
internal class DesktopStatus(
    val state: StatusUiState,
    val recheck: () -> Unit,
    val refreshQuietly: () -> Unit,
) {
    private val permissions = (state as? StatusUiState.Success)?.status?.permissions

    /** False until the server grants it, so an upload picker never opens before the answer is in. */
    val canUploadFiles: Boolean = permissions?.canUploadFiles ?: false
    val maxMediaUploadMb: Int = permissions?.maxMediaUploadMb ?: DEFAULT_MAX_UPLOAD_MB
}

/** Asks the desktop for its status, again after each save of the settings. */
@Composable
internal fun rememberDesktopStatus(settings: AppSettings, settingsSaveToken: Int): DesktopStatus {
    val viewModel: StatusViewModel = viewModel(key = "status_$settingsSaveToken") {
        StatusViewModel(settings, appVersion)
    }
    val state by viewModel.uiState.collectAsState()
    return remember(viewModel, state) {
        DesktopStatus(state, recheck = viewModel::recheck, refreshQuietly = viewModel::refreshQuietly)
    }
}

/** Loads the desktop's pictures through the client that accepts its certificate. */
@OptIn(ExperimentalCoilApi::class)
@Composable
internal fun rememberDesktopImageLoader(): ImageLoader {
    val platformContext = LocalPlatformContext.current
    val httpClient = remember { createImageHttpClient() }
    DisposableEffect(httpClient) { onDispose { httpClient.close() } }
    return remember(platformContext, httpClient) {
        ImageLoader.Builder(platformContext)
            .components { add(KtorNetworkFetcherFactory(httpClient = httpClient)) }
            .crossfade(true)
            .build()
    }
}

private const val DEFAULT_MAX_UPLOAD_MB = 700
