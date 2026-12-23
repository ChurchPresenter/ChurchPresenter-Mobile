package com.church.presenter.churchpresentermobile.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.app_title
import com.church.presenter.churchpresentermobile.strings.more_screen_title
import com.church.presenter.churchpresentermobile.strings.tv_boot_off
import com.church.presenter.churchpresentermobile.strings.tv_boot_on
import com.church.presenter.churchpresentermobile.strings.tv_boot_title
import com.church.presenter.churchpresentermobile.strings.tv_live_body
import com.church.presenter.churchpresentermobile.strings.tv_live_title
import com.church.presenter.churchpresentermobile.strings.tv_pick_title
import com.church.presenter.churchpresentermobile.strings.tv_signage_body
import com.church.presenter.churchpresentermobile.strings.tv_signage_soon
import com.church.presenter.churchpresentermobile.strings.tv_signage_title
import com.church.presenter.churchpresentermobile.tv.SourceKind
import com.church.presenter.churchpresentermobile.tv.TvControlServer
import com.church.presenter.churchpresentermobile.tv.TvSource
import com.church.presenter.churchpresentermobile.ui.AppBackHandler
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import com.church.presenter.churchpresentermobile.util.RemoteConfig
import com.church.presenter.churchpresentermobile.util.RemoteConfigDefaults
import com.church.presenter.churchpresentermobile.util.RemoteConfigKeys
import org.jetbrains.compose.resources.stringResource

/** Where the TV is. */
private sealed interface TvPage {
    data object Home : TvPage
    data object Pick : TvPage

    /** Playing the desktop's signage; a mode of its own, separate from live. */
    data object Signage : TvPage

    /** A desktop was chosen; which of its outputs? */
    data class Outputs(val desktop: TvSource) : TvPage
    data class Live(val source: TvSource) : TvPage
}

/**
 * ChurchPresenter on a TV: not the phone app on a big screen, but a screen.
 *
 * Driven entirely with a remote — every control is a large focusable card, and
 * Back always goes one step out. A TV that was last showing something goes
 * straight back to it when it starts, so a lobby TV recovers from a power cut
 * with nobody touching it.
 *
 * @param onExit Set when a phone opened this from the app rather than a TV
 * launching it: every page then has a header with a back button, and Back on the
 * home page returns to the app.
 * @param appVersion What a signage player tells the desktop it runs.
 * @param isDebugBuild A debug build always offers signage; see [signageOffered].
 * @param slideOutput Draws a phone's slide: the app's own output screen, so the TV matches its preview.
 *
 * It can also be sent something from a phone: [TvControlServer] listens on every
 * page, so nobody has to find the remote at all.
 */
@Composable
fun TvApp(
    appVersion: String,
    isDebugBuild: Boolean,
    slideOutput: @Composable (Slide) -> Unit,
    settings: AppSettings = remember { AppSettings() },
    onExit: (() -> Unit)? = null,
) {
    val control = remember { TvControlServer() }
    DisposableEffect(control) {
        control.start()
        onDispose { control.stop() }
    }
    val requested by control.requested.collectAsState()
    val homeRequests by control.home.collectAsState()
    val flag = RemoteConfig.getBoolean(RemoteConfigKeys.FEATURE_TV_SIGNAGE, RemoteConfigDefaults.FEATURE_TV_SIGNAGE)
    TvPages(
        appVersion = appVersion,
        offersSignage = signageOffered(signageSupported, isDebugBuild, flag),
        slideOutput = slideOutput,
        settings = settings,
        requested = requested,
        homeRequests = homeRequests,
        onTaken = control::consume,
        onExit = onExit,
    )
}

/**
 * The pages themselves, apart from the listener, so they can be tested without a phone.
 *
 * @param requested What a phone last asked for; [onTaken] says it has been acted on.
 * @param homeRequests How many times a phone has asked the TV to stop.
 */
@Composable
internal fun TvPages(
    appVersion: String,
    offersSignage: Boolean,
    slideOutput: @Composable (Slide) -> Unit,
    settings: AppSettings,
    requested: TvSource?,
    homeRequests: Int,
    onTaken: () -> Unit,
    onExit: (() -> Unit)?,
) {
    var page by remember {
        mutableStateOf(
            when {
                settings.tvSignageOn && offersSignage -> TvPage.Signage
                else -> settings.tvLastSource?.let { TvPage.Live(it) } ?: TvPage.Home
            },
        )
    }
    var startOnBoot by remember { mutableStateOf(settings.tvStartOnBoot) }
    val show: (TvSource) -> Unit = { source ->
        settings.tvLastSource = source
        settings.tvSignageOn = false
        page = TvPage.Live(source)
    }
    // A phone is shown at once; a desktop has outputs to pick from first.
    val choose: (TvSource) -> Unit = { source ->
        if (source.kind == SourceKind.DESKTOP) page = TvPage.Outputs(source) else show(source)
    }
    LaunchedEffect(requested) {
        requested?.let { source ->
            choose(source)
            onTaken()
        }
    }
    LaunchedEffect(homeRequests) {
        if (homeRequests > 0) {
            settings.tvLastSource = null
            settings.tvSignageOn = false
            page = TvPage.Home
        }
    }
    val back = stepBack(page, settings, onExit) { page = it }
    AppBackHandler(enabled = back != null) { back?.invoke() }
    var filled by remember(page) { mutableStateOf(false) }
    // Dark always: a TV is in a room with the lights down, and white would glare.
    AppTheme(themeMode = ThemeMode.DARK) {
        TvFrame(page, back.takeIf { onExit != null }, filled) {
            when (val current = page) {
                TvPage.Home -> TvHome(
                    onLive = { page = TvPage.Pick },
                    onSignage = if (offersSignage) {
                        (
                            {
                                settings.tvSignageOn = true
                                page = TvPage.Signage
                            }
                            )
                    } else {
                        null
                    },
                    startOnBoot = startOnBoot,
                    onToggleBoot = {
                        startOnBoot = !startOnBoot
                        settings.tvStartOnBoot = startOnBoot
                    },
                )
                TvPage.Signage -> SignageMode(appVersion, onFilled = { filled = it })
                TvPage.Pick -> SourcePicker(last = settings.tvLastSource, onPick = choose)
                is TvPage.Outputs -> OutputPicker(current.desktop, onPick = show)
                is TvPage.Live -> TvLiveScreen(current.source, slideOutput, onFilled = { filled = it })
            }
        }
    }
}

/** What Back does on [page]: one step out, or null where there is nowhere to go. */
private fun stepBack(
    page: TvPage,
    settings: AppSettings,
    onExit: (() -> Unit)?,
    go: (TvPage) -> Unit,
): (() -> Unit)? = when (page) {
    // On a phone the receiver is a visit: Back from its home leaves it.
    TvPage.Home -> onExit
    // Back leaves signage on purpose, so a restart stays on the home screen.
    TvPage.Signage -> {
        {
            settings.tvSignageOn = false
            go(TvPage.Home)
        }
    }
    TvPage.Pick -> {
        { go(TvPage.Home) }
    }
    is TvPage.Outputs -> {
        { go(TvPage.Pick) }
    }
    // Back means "show something else": forget the source, so a
    // restart does not jump straight back into it.
    is TvPage.Live -> {
        {
            settings.tvLastSource = null
            go(TvPage.Pick)
        }
    }
}

/** The page's header where it has one. A television has none ([onBack] is null): its remote has a Back key. */
@Composable
private fun TvFrame(page: TvPage, onBack: (() -> Unit)?, filled: Boolean, content: @Composable () -> Unit) {
    if (onBack == null) {
        content()
        return
    }
    val title = when (page) {
        TvPage.Home -> stringResource(Res.string.more_screen_title)
        TvPage.Pick -> stringResource(Res.string.tv_pick_title)
        TvPage.Signage -> stringResource(Res.string.tv_signage_title)
        is TvPage.Outputs -> page.desktop.name
        is TvPage.Live -> page.source.name
    }
    TvHeadedPage(title, onBack, filled, content)
}

/**
 * Whether to offer Signage. It needs a desktop that knows an Android TV player,
 * so it stays off behind a flag until a release with that has shipped; a debug
 * build always has it, for testing against a desktop built from the branch.
 */
internal fun signageOffered(supported: Boolean, isDebugBuild: Boolean, flag: Boolean): Boolean =
    supported && (isDebugBuild || flag)

@Composable
private fun TvHome(
    onLive: () -> Unit,
    onSignage: (() -> Unit)?,
    startOnBoot: Boolean,
    onToggleBoot: () -> Unit,
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    val shape = currentTvPageShape()
    TvScrollingPage(
        shape = shape,
        verticalArrangement = Arrangement.spacedBy(
            if (shape.compact) AppTheme.spacing.spacing16 else AppTheme.spacing.spacing32,
        ),
    ) {
        TvPageTitle(stringResource(Res.string.app_title), shape, wide = AppTheme.typography.displayLarge)
        if (shape.stacked) {
            HomeCards(onLive, onSignage, first, Modifier.fillMaxWidth())
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing24),
            ) {
                HomeCards(onLive, onSignage, first, Modifier.weight(1f))
            }
        }
        TvCard(
            title = stringResource(Res.string.tv_boot_title),
            body = stringResource(if (startOnBoot) Res.string.tv_boot_on else Res.string.tv_boot_off),
            onClick = onToggleBoot,
            modifier = Modifier.fillMaxWidth().testTag(TvTags.HOME_BOOT),
        )
    }
}

/** What this screen can be: laid out by the caller, side by side or one above the other. */
@Composable
private fun HomeCards(
    onLive: () -> Unit,
    onSignage: (() -> Unit)?,
    first: FocusRequester,
    modifier: Modifier,
) {
    TvCard(
        title = stringResource(Res.string.tv_live_title),
        body = stringResource(Res.string.tv_live_body),
        onClick = onLive,
        modifier = modifier.focusRequester(first).testTag(TvTags.HOME_LIVE),
    )
    // Shown even when it cannot be chosen yet, so a church that came for
    // signage sees it is on its way rather than missing.
    TvCard(
        title = stringResource(Res.string.tv_signage_title),
        body = stringResource(if (onSignage != null) Res.string.tv_signage_body else Res.string.tv_signage_soon),
        onClick = onSignage,
        modifier = modifier.testTag(TvTags.HOME_SIGNAGE),
    )
}

/**
 * A remote's whole vocabulary is "move" and "OK", so the focused card has to be
 * unmistakable from across a room: a thick accent border, not a faint tint.
 *
 * @param onClick Null for a card that is shown but cannot be chosen yet; it
 *   takes no focus, so the remote skips over it.
 */
@Composable
internal fun TvCard(
    title: String,
    body: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAppColors.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = AppTheme.shapes.radius16
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (focused) colors.accentTint else colors.surface)
            .border(
                width = if (focused) AppTheme.spacing.spacing04 else 1.dp,
                color = if (focused) colors.accent else colors.border,
                shape = shape,
            )
            .then(
                if (onClick == null) {
                    Modifier
                } else {
                    Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                },
            )
            .padding(AppTheme.spacing.spacing24),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
    ) {
        Text(
            title,
            color = if (onClick == null) colors.muted else colors.text,
            style = AppTheme.typography.titleLarge,
        )
        if (body != null) Text(body, color = colors.muted, style = AppTheme.typography.bodyLarge)
    }
}

/** Names the TV screens' controls for a UI test; see the "tag it" section of AGENT.md. */
internal object TvTags {
    const val BACK = "tv:back"
    const val HOME_LIVE = "tv:home:live"
    const val HOME_SIGNAGE = "tv:home:signage"
    const val HOME_BOOT = "tv:home:boot"
    const val ADDRESS = "tv:pick:address"
    const val CONNECT = "tv:pick:connect"
    const val NO_OUTPUTS = "tv:outputs:none"
    const val OUTPUTS_RETRY = "tv:outputs:retry"
    const val OUTPUT_KEY = "tv:outputs:key"
    const val LIVE = "tv:live"
    const val STATUS = "tv:live:status"
    const val INFO = "tv:live:info"
    const val SIGNAGE = "tv:signage"
    const val PAIRING_CODE = "tv:signage:code"

    fun source(name: String) = "tv:pick:source:$name"

    fun output(number: Int) = "tv:outputs:output:$number"
}

/** The page behind a TV that is not showing a slide: plain, centred words. */
@Composable
internal fun TvMessage(text: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize().background(AppTheme.colors.background), contentAlignment = Alignment.Center) {
        Text(
            text,
            color = AppTheme.colors.muted,
            style = AppTheme.typography.displaySmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(AppTheme.spacing.spacing24),
        )
    }
}
