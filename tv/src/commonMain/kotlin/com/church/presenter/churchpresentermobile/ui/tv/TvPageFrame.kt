package com.church.presenter.churchpresentermobile.ui.tv

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import com.church.presenter.churchpresentermobile.composables.model.HeaderNavigation
import com.church.presenter.churchpresentermobile.composables.navigation.ScreenHeader
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.cd_back
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** How long the header stays over a slide before it leaves the slide alone. */
private const val HEADER_SHOWN_MS = 4_000L

/** Whether the page has a header above it that already says its title. */
private val LocalTvPageHeaded = staticCompositionLocalOf { false }

/**
 * A page under a header with a way back, for a phone or tablet used as the screen.
 *
 * @param title What the header says.
 * @param onBack One step out.
 * @param filled The page is showing a slide or signage, edge to edge: the header lies over it for
 *   a moment, goes, and a touch anywhere brings it back.
 */
@Composable
internal fun TvHeadedPage(title: String, onBack: () -> Unit, filled: Boolean, content: @Composable () -> Unit) {
    var touches by remember { mutableIntStateOf(0) }
    var shown by remember { mutableStateOf(true) }
    LaunchedEffect(filled, touches) {
        shown = true
        if (filled) {
            delay(HEADER_SHOWN_MS)
            shown = false
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppTheme.colors.background)
            .pointerInput(Unit) {
                awaitEachGesture {
                    // Seen on the way in and never consumed, so the page still gets its touches.
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    touches++
                }
            },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!filled) TvPageHeader(title, onBack)
            val below = if (filled) Modifier else Modifier.consumeWindowInsets(topInset())
            Box(modifier = Modifier.weight(1f).then(below)) {
                CompositionLocalProvider(LocalTvPageHeaded provides true, content = content)
            }
        }
        AnimatedVisibility(visible = filled && shown, enter = fadeIn(), exit = fadeOut()) {
            TvPageHeader(title, onBack)
        }
    }
}

@Composable
private fun TvPageHeader(title: String, onBack: () -> Unit) {
    ScreenHeader(
        title = title,
        modifier = Modifier
            .background(AppTheme.colors.background)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
        navigation = HeaderNavigation.Back,
        navigationDescription = stringResource(Res.string.cd_back),
        onNavigate = onBack,
        navigationModifier = Modifier.testTag(TvTags.BACK),
    )
}

@Composable
private fun topInset(): WindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top)

/** A page's title in large type, [wide] on a TV, unless the header above already says it. */
@Composable
internal fun TvPageTitle(
    text: String,
    shape: TvPageShape,
    wide: TextStyle = AppTheme.typography.displayMedium,
) {
    if (LocalTvPageHeaded.current) return
    Text(
        text,
        color = AppTheme.colors.text,
        style = if (shape.compact) AppTheme.typography.displaySmall else wide,
    )
}
