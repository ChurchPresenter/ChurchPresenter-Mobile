package com.church.presenter.churchpresentermobile.screenshot

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.ModePickerScreen
import com.church.presenter.churchpresentermobile.ui.NOT_CHURCH_PRESENTER
import com.church.presenter.churchpresentermobile.ui.SplashScreen
import com.church.presenter.churchpresentermobile.ui.StatusScreenFor
import com.church.presenter.churchpresentermobile.ui.UiTags
import com.church.presenter.churchpresentermobile.ui.healthyDesktop
import com.church.presenter.churchpresentermobile.ui.restrictedDesktop
import com.church.presenter.churchpresentermobile.ui.statusVm
import io.ktor.http.HttpStatusCode
import kotlin.test.Test

/**
 * Everything between opening the app and being connected, on a tablet — the
 * splash, the mode picker and the startup status screen — laid out across a 1366dp window rather than stacked.
 *
 * The same states [SetupScreenshotTest] captures
 * at phone width. A tablet arrangement that lost a state would be a golden
 * nobody noticed missing, so each state the phone has is here too.
 */
@OptIn(ExperimentalTestApi::class)
class TabletSetupScreenshotTest {

    private fun settings(): AppSettings = AppSettings(InMemorySettingsStorage())

    // ── Splash and first-run ─────────────────────────────────────────────

    @Test
    fun splash() = tablet("splash-tablet__initial") {
        // The field behind the cross is the screen's own size on any density;
        // a glow with a radius in pixels once drew as a square here.
        SplashScreen(onComplete = {}, twoPane = true)
    }

    @Test
    fun modePickerRemote() = tablet("mode-picker-tablet__remote-selected") {
        ModePickerScreen(onModeChosen = {}, twoPane = true)
    }

    @Test
    fun modePickerStandalone() = tablet("mode-picker-tablet__standalone-selected") {
        ModePickerScreen(onModeChosen = {}, twoPane = true, initialMode = AppMode.STANDALONE)
    }

    @Test
    fun modePickerCalendar() = tablet("mode-picker-tablet__calendar-selected") {
        // Three cards across, where the phone stacks them: the tablet picker has to stay readable
        // with a third signal path drawn beside the other two.
        ModePickerScreen(onModeChosen = {}, twoPane = true, initialMode = AppMode.CALENDAR)
    }

    @Test
    fun modePickerLandscapeIpad() = screenshot(
        // A 1024×768 iPad held sideways: the picker shrinks to fit rather than scrolling, and the
        // calendar card's "Morning service" stays clear of its check mark.
        "mode-picker-tablet__landscape-ipad",
        width = null,
        surface = DpSize(1024.dp, 768.dp),
    ) {
        ModePickerScreen(onModeChosen = {}, twoPane = true, initialMode = AppMode.CALENDAR)
    }

    // ── Startup status ───────────────────────────────────────────────────

    @Test
    fun statusHealthy() = tablet("status-tablet__healthy", until = { drew(UiTags.STATUS_ALL_GOOD) }) {
        status(body = healthyDesktop)
    }

    @Test
    fun statusRestricted() = tablet("status-tablet__restricted", until = { drew(UiTags.STATUS_WARNINGS) }) {
        // Five issues: the grid's odd last card spans the row.
        status(body = restrictedDesktop)
    }

    @Test
    fun statusNotChurchPresenter() = tablet(
        "status-tablet__not-churchpresenter",
        until = { drew(UiTags.STATUS_ERROR) },
    ) {
        status(body = NOT_CHURCH_PRESENTER)
    }

    @Test
    fun statusUnreachable() = tablet("status-tablet__unreachable", until = { drew(UiTags.STATUS_ERROR) }) {
        status(body = "", httpStatus = HttpStatusCode.ServiceUnavailable)
    }

    @Composable
    private fun status(body: String, httpStatus: HttpStatusCode = HttpStatusCode.OK) {
        StatusScreenFor(
            viewModel = statusVm(settings(), body = body, status = httpStatus),
            twoPane = true,
        )
    }

    // ── Frame ────────────────────────────────────────────────────────────

    private fun ComposeUiTest.drew(tag: String): Boolean =
        onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    /** A tablet-wide subject on a tablet-sized window, so the second pane is not clipped off. */
    private fun tablet(
        name: String,
        until: (ComposeUiTest.() -> Boolean)? = null,
        content: @Composable () -> Unit,
    ) = screenshot(
        name = name,
        width = null,
        surface = TABLET_SURFACE,
        until = until,
        content = content,
    )
}
