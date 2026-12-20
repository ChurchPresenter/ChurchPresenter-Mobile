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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.field.TextField
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.Slide
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.app_title
import com.church.presenter.churchpresentermobile.strings.tv_address_hint
import com.church.presenter.churchpresentermobile.strings.tv_address_invalid
import com.church.presenter.churchpresentermobile.strings.tv_boot_off
import com.church.presenter.churchpresentermobile.strings.tv_boot_on
import com.church.presenter.churchpresentermobile.strings.tv_boot_title
import com.church.presenter.churchpresentermobile.strings.tv_connect
import com.church.presenter.churchpresentermobile.strings.tv_enter_address
import com.church.presenter.churchpresentermobile.strings.tv_kind_computer
import com.church.presenter.churchpresentermobile.strings.tv_kind_phone
import com.church.presenter.churchpresentermobile.strings.tv_live_body
import com.church.presenter.churchpresentermobile.strings.tv_live_title
import com.church.presenter.churchpresentermobile.strings.tv_pick_hint
import com.church.presenter.churchpresentermobile.strings.tv_pick_searching
import com.church.presenter.churchpresentermobile.strings.tv_pick_title
import com.church.presenter.churchpresentermobile.strings.tv_signage_body
import com.church.presenter.churchpresentermobile.strings.tv_signage_soon
import com.church.presenter.churchpresentermobile.strings.tv_signage_title
import com.church.presenter.churchpresentermobile.tv.DESKTOP_SERVICE_TYPE
import com.church.presenter.churchpresentermobile.tv.FoundService
import com.church.presenter.churchpresentermobile.tv.PHONE_SERVICE_TYPE
import com.church.presenter.churchpresentermobile.tv.ServiceFinder
import com.church.presenter.churchpresentermobile.tv.SourceKind
import com.church.presenter.churchpresentermobile.tv.TvControlServer
import com.church.presenter.churchpresentermobile.tv.TvSource
import com.church.presenter.churchpresentermobile.tv.parseAddress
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
 * launching it: Back on the home page then returns to the app.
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
    // Dark always: a TV is in a room with the lights down, and white would glare.
    AppTheme(themeMode = ThemeMode.DARK) {
        when (val current = page) {
            TvPage.Home -> {
                // On a phone the receiver is a visit: Back from its home leaves it.
                if (onExit != null) AppBackHandler(onBack = onExit)
                TvHome(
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
            }
            TvPage.Signage -> {
                // Back leaves signage on purpose, so a restart stays on the home screen.
                AppBackHandler {
                    settings.tvSignageOn = false
                    page = TvPage.Home
                }
                SignageMode(appVersion)
            }
            TvPage.Pick -> {
                AppBackHandler { page = TvPage.Home }
                SourcePicker(last = settings.tvLastSource, onPick = choose)
            }
            is TvPage.Outputs -> {
                AppBackHandler { page = TvPage.Pick }
                OutputPicker(current.desktop, onPick = show)
            }
            is TvPage.Live -> {
                // Back means "show something else": forget the source, so a
                // restart does not jump straight back into it.
                AppBackHandler {
                    settings.tvLastSource = null
                    page = TvPage.Pick
                }
                TvLiveScreen(current.source, slideOutput)
            }
        }
    }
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
    val colors = LocalAppColors.current
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { first.requestFocus() } }
    Column(
        modifier = Modifier.fillMaxSize().background(colors.background).padding(AppTheme.spacing.spacing64),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing32),
    ) {
        Text(stringResource(Res.string.app_title), color = colors.text, style = AppTheme.typography.displayLarge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing24),
        ) {
            TvCard(
                title = stringResource(Res.string.tv_live_title),
                body = stringResource(Res.string.tv_live_body),
                onClick = onLive,
                modifier = Modifier.weight(1f).focusRequester(first).testTag(TvTags.HOME_LIVE),
            )
            // Shown even when it cannot be chosen yet, so a church that came for
            // signage sees it is on its way rather than missing.
            TvCard(
                title = stringResource(Res.string.tv_signage_title),
                body = stringResource(
                    if (onSignage != null) Res.string.tv_signage_body else Res.string.tv_signage_soon,
                ),
                onClick = onSignage,
                modifier = Modifier.weight(1f).testTag(TvTags.HOME_SIGNAGE),
            )
        }
        TvCard(
            title = stringResource(Res.string.tv_boot_title),
            body = stringResource(if (startOnBoot) Res.string.tv_boot_on else Res.string.tv_boot_off),
            onClick = onToggleBoot,
            modifier = Modifier.fillMaxWidth().testTag(TvTags.HOME_BOOT),
        )
    }
}

/** Everything on the network a TV can show: computers first, then phones. */
@Composable
private fun SourcePicker(last: TvSource?, onPick: (TvSource) -> Unit) {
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

    Row(
        modifier = Modifier.fillMaxSize().background(colors.background).padding(AppTheme.spacing.spacing64),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing48),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing16)) {
            Text(
                stringResource(Res.string.tv_pick_title),
                color = colors.text,
                style = AppTheme.typography.displayMedium,
            )
            if (sources.isEmpty()) {
                Text(
                    stringResource(Res.string.tv_pick_searching),
                    color = colors.text,
                    style = AppTheme.typography.bodyLarge,
                )
                Text(
                    stringResource(Res.string.tv_pick_hint),
                    color = colors.muted,
                    style = AppTheme.typography.bodyLarge,
                )
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing12)) {
                items(sources, key = { it.name }) { source ->
                    TvCard(
                        title = source.name,
                        body = stringResource(
                            if (source.kind == SourceKind.DESKTOP) {
                                Res.string.tv_kind_computer
                            } else {
                                Res.string.tv_kind_phone
                            },
                        ),
                        onClick = { onPick(source) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (source == sources.first()) Modifier.focusRequester(first) else Modifier)
                            .testTag(TvTags.source(source.name)),
                    )
                }
            }
        }
        AddressEntry(
            initial = last?.let { "${it.host}:${it.port}" }.orEmpty(),
            onConnect = onPick,
            modifier = Modifier.width(380.dp),
            focus = if (sources.isEmpty()) first else null,
        )
    }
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
            .border(if (focused) 4.dp else 1.dp, if (focused) colors.accent else colors.border, shape)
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

/** The page behind a TV that is not showing a slide: plain, dark, centred words. */
@Composable
internal fun TvMessage(text: String, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Text(text, color = Color.White.copy(alpha = 0.7f), style = AppTheme.typography.displaySmall)
    }
}
