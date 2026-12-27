package com.church.presenter.churchpresentermobile.present.sink

import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.view.ContextThemeWrapper
import androidx.mediarouter.app.MediaRouteChooserDialog
import androidx.mediarouter.media.MediaRouteSelector
import com.church.presenter.churchpresentermobile.model.SlideEnvelope
import com.church.presenter.churchpresentermobile.present.OutputSink
import com.church.presenter.churchpresentermobile.present.SinkState
import com.church.presenter.churchpresentermobile.present.SinkStatus
import com.church.presenter.churchpresentermobile.util.ActivityHolder
import com.church.presenter.churchpresentermobile.util.Logger
import com.google.android.gms.cast.CastMediaControlIntent
import com.google.android.gms.cast.CastStatusCodes
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.CastOptions
import com.google.android.gms.cast.framework.CastSession
import com.google.android.gms.cast.framework.OptionsProvider
import com.google.android.gms.cast.framework.SessionManager
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.cast.framework.SessionProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.Executors
import androidx.appcompat.R as AppCompatR

private const val TAG = "CastSink"

/** The channel slides travel on. `cast-receiver/cast.js` listens on the same name. */
private const val SLIDE_CHANNEL = "urn:x-cast:com.church.presenter.slide"

private const val APP_ID_KEY = "com.church.presenter.churchpresentermobile.CAST_APP_ID"

// An app ID can be all digits, which the manifest would hand back as a number.
private const val APP_ID_PREFIX = "cast:"

actual fun createCastSink(): OutputSink? =
    ActivityHolder.current?.let(::castAppId)?.let { AndroidCastSink() }

actual fun chooseCastTv() {
    val activity = ActivityHolder.current ?: return
    val appId = castAppId(activity) ?: return
    // The chooser is an AppCompat dialog, and the app's own theme is not an AppCompat one.
    val themed = ContextThemeWrapper(activity, AppCompatR.style.Theme_AppCompat_DayNight)
    runCatching {
        MediaRouteChooserDialog(themed).apply {
            routeSelector = MediaRouteSelector.Builder()
                .addControlCategory(CastMediaControlIntent.categoryForCast(appId))
                .build()
            show()
        }
    }.onFailure { Logger.e(TAG, "could not open the list of TVs: ${it.message}", it) }
}

actual fun stopCasting() {
    val context = ActivityHolder.current?.applicationContext ?: return
    CastContext.getSharedInstance(context, Executors.newSingleThreadExecutor())
        .addOnSuccessListener { it.sessionManager.endCurrentSession(true) }
}

/** The Cast app ID this build was given, or null when it was given none. */
internal fun castAppId(context: Context): String? = runCatching {
    context.packageManager
        .getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
        .metaData?.getString(APP_ID_KEY)
}.getOrNull()?.removePrefix(APP_ID_PREFIX)?.takeIf { it.isNotBlank() }

/** Named in the manifest: Google's library builds it to learn which page the TV opens. */
class CastOptionsProvider : OptionsProvider {
    override fun getCastOptions(context: Context): CastOptions = CastOptions.Builder()
        .setReceiverApplicationId(castAppId(context).orEmpty())
        .build()

    override fun getAdditionalSessionProviders(context: Context): List<SessionProvider>? = null
}

/**
 * Shows slides on a TV with Google Cast built in.
 *
 * The TV opens its own copy of the display page and each envelope is sent to it as a message, so
 * unlike "Cast screen" nothing of the phone's picture is streamed.
 */
private class AndroidCastSink : OutputSink {

    override val id: String = CAST_SINK_ID

    private val _status = MutableStateFlow(idle())
    override val status: StateFlow<SinkStatus> = _status.asStateFlow()

    private val json = Json { encodeDefaults = true }
    private val mainHandler = Handler(Looper.getMainLooper())

    private var sessions: SessionManager? = null
    private var wantAttached = false
    private var lastEnvelope: SlideEnvelope? = null

    private val listener = object : SessionManagerListener<CastSession> {
        override fun onSessionStarting(session: CastSession) {
            _status.value = idle().copy(state = SinkState.ATTACHING)
        }

        override fun onSessionStarted(session: CastSession, sessionId: String) = connected(session)
        override fun onSessionResumed(session: CastSession, wasSuspended: Boolean) = connected(session)
        override fun onSessionStartFailed(session: CastSession, error: Int) = lost(error)
        override fun onSessionResumeFailed(session: CastSession, error: Int) = lost(error)

        override fun onSessionEnded(session: CastSession, error: Int) {
            _status.value = idle()
        }

        // Wi-Fi dropped. Google's library keeps trying, and resumes the session if it can.
        override fun onSessionSuspended(session: CastSession, reason: Int) {
            _status.value = _status.value.searching(DISPLAY_NAME)
        }

        override fun onSessionEnding(session: CastSession) = Unit
        override fun onSessionResuming(session: CastSession, sessionId: String) = Unit
    }

    override suspend fun attach() {
        if (wantAttached) return
        wantAttached = true
        mainHandler.post {
            val context = ActivityHolder.current?.applicationContext ?: return@post
            // Throws, rather than failing the task, on a device with no Google Play services.
            runCatching {
                CastContext.getSharedInstance(context, Executors.newSingleThreadExecutor())
                    .addOnSuccessListener { listenTo(it.sessionManager) }
                    .addOnFailureListener { fail(it.message) }
            }.onFailure { fail(it.message) }
        }
    }

    override suspend fun detach() {
        if (!wantAttached) return
        wantAttached = false
        mainHandler.post {
            sessions?.removeSessionManagerListener(listener, CastSession::class.java)
            sessions?.endCurrentSession(true)
            sessions = null
            _status.value = idle()
        }
    }

    override fun render(envelope: SlideEnvelope) {
        mainHandler.post {
            lastEnvelope = envelope
            sessions?.currentCastSession?.let { send(it, envelope) }
        }
    }

    private fun listenTo(manager: SessionManager) {
        // Standalone may have been left while Google's library was still loading.
        if (!wantAttached || sessions != null) return
        sessions = manager
        manager.addSessionManagerListener(listener, CastSession::class.java)
        manager.currentCastSession?.takeIf { it.isConnected }?.let(::connected)
    }

    private fun connected(session: CastSession) {
        _status.value = SinkStatus(
            id = CAST_SINK_ID,
            displayName = session.castDevice?.friendlyName ?: DISPLAY_NAME,
            state = SinkState.ATTACHED,
            clientCount = 1,
        )
        lastEnvelope?.let { send(session, it) }
    }

    private fun send(session: CastSession, envelope: SlideEnvelope) {
        if (!session.isConnected) return
        runCatching {
            session.sendMessage(SLIDE_CHANNEL, json.encodeToString(envelope)).setResultCallback { result ->
                if (!result.isSuccess) Logger.e(TAG, "slide not delivered: ${reason(result.statusCode)}")
            }
        }.onFailure { Logger.e(TAG, "slide not sent: ${it.message}") }
    }

    private fun lost(error: Int) = fail(reason(error))

    private fun fail(reason: String?) {
        _status.value = _status.value.failed(reason, DISPLAY_NAME)
        Logger.e(TAG, "cast failed: $reason")
    }

    private fun reason(code: Int): String = CastStatusCodes.getStatusCodeString(code)

    private fun idle() = SinkStatus(id = CAST_SINK_ID, displayName = DISPLAY_NAME)

    private companion object {
        const val DISPLAY_NAME = "Google Cast"
    }
}
