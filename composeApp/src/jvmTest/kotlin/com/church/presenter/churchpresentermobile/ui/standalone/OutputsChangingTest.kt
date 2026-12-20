package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.MirroringRoute
import com.church.presenter.churchpresentermobile.present.SinkState
import com.church.presenter.churchpresentermobile.present.SinkStatus
import com.church.presenter.churchpresentermobile.present.sink.EXTERNAL_DISPLAY_SINK_ID
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import com.church.presenter.churchpresentermobile.ui.awaitThat
import com.church.presenter.churchpresentermobile.ui.click
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.ThemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Screens coming and going while the operator is looking. */
@OptIn(ExperimentalTestApi::class)
class OutputsChangingTest {

    private var theme by mutableStateOf(ThemeMode.DARK)

    private val owner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    private fun ComposeUiTest.showThemed(content: @Composable () -> Unit) = setContent {
        AppTheme(themeMode = theme) {
            CompositionLocalProvider(LocalViewModelStoreOwner provides owner) { content() }
        }
    }

    private fun browser(state: SinkState, detail: String? = null) = SinkStatus("browser", "Browser", state, detail)

    @Test
    fun theAddressIsShownOnlyWhileTheBrowserScreenIsServed() = runComposeUiTest {
        var sinks by mutableStateOf(emptyList<SinkStatus>())
        showThemed { OutputTargetsContent(sinks) }
        assertTrue(exists(StandaloneTags.OUTPUTS_EMPTY))

        sinks = listOf(browser(SinkState.ATTACHING))
        awaitThat { exists(StandaloneTags.sink("browser")) }
        assertFalse(exists(StandaloneTags.sinkUrl("browser")) || exists(StandaloneTags.OUTPUTS_EMPTY))

        sinks = listOf(browser(SinkState.ATTACHED, "http://192.168.1.50:8080"))
        awaitThat { exists(StandaloneTags.sinkUrl("browser")) }
        theme = ThemeMode.LIGHT
        sinks = listOf(browser(SinkState.ATTACHED, "http://10.0.0.7:8080"))
        awaitThat { isShowing("http://10.0.0.7:8080") }
        assertFalse(isShowing("192.168.1.50"), "an old address reaches nothing")

        sinks = listOf(browser(SinkState.ERROR, "port in use"))
        awaitThat { isShowing("port in use") }
        assertFalse(exists(StandaloneTags.sinkUrl("browser")))

        sinks = listOf(browser(SinkState.DETACHED, " "), SinkStatus(EXTERNAL_DISPLAY_SINK_ID, "TV"))
        awaitThat { exists(StandaloneTags.sink(EXTERNAL_DISPLAY_SINK_ID)) }
        assertFalse(isShowing("port in use"))
    }

    @Test
    fun theWayToMirrorFollowsWhatThePhoneCanDo() = runComposeUiTest {
        var route by mutableStateOf(MirroringRoute.CAST)
        var opens by mutableStateOf<String?>("first")
        val opened = mutableListOf<String>()
        showThemed {
            val name = opens
            MirroringGuidanceCard(route = route, onOpenSettings = if (name == null) null else ({ opened += name }))
        }
        opens = "second"
        theme = ThemeMode.LIGHT
        waitForIdle()
        onNode(hasClickAction()).performClick()
        assertEquals(listOf("second"), opened)

        route = MirroringRoute.AIRPLAY
        opens = null
        waitForIdle()
        onNode(hasClickAction()).assertDoesNotExist()
    }

    @Test
    fun theDisplayPageOnItsOwnListsScreensAsTheyCome() = runComposeUiTest {
        val f = StandaloneFixture()
        val screen = TestSink("tv", "Hall TV", SinkState.DETACHED)
        showThemed {
            DisplaySettingsPage(
                engine = f.engine,
                registry = f.registry,
                settings = AppSettings(InMemorySettingsStorage()),
                photos = photoLibraryWith(1),
                videos = videoLibraryWith("Waves"),
            )
        }
        assertFalse(exists(StandaloneTags.sink("tv")))

        f.registry.register(screen)
        awaitThat { exists(StandaloneTags.sink("tv")) }
        theme = ThemeMode.LIGHT
        screen.publish(SinkStatus("tv", "Hall TV", SinkState.ATTACHED, "1080p"))
        f.registry.refreshStatuses()
        awaitThat { isShowing("1080p") }

        click(StandaloneTags.LOOK)
        awaitThat { exists(StandaloneTags.backdrop(1)) }
        click(StandaloneTags.backdrop(1))
        awaitThat { exists(StandaloneTags.BACKDROP_PHOTOS) }
        click(StandaloneTags.backdropPhoto("p0"))
        theme = ThemeMode.DARK
        click(StandaloneTags.backdrop(2))
        awaitThat { exists(StandaloneTags.BACKDROP_VIDEOS) && !exists(StandaloneTags.BACKDROP_PHOTOS) }
        click(StandaloneTags.backdropVideo("v0"))
        awaitThat { f.engine.backdropUrl.value?.endsWith("/v0.mp4") == true }
    }
}
