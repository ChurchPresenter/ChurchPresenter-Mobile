package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_check
import com.church.presenter.churchpresentermobile.model.AppMode
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.vectorResource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The small pieces Settings and setup are both built from, and the scanner the app hands them. */
@OptIn(ExperimentalTestApi::class)
class SettingsKitTest {

    @Test
    fun eachModeHasATintOfItsOwn() = runComposeUiTest {
        var tints = emptySet<Any>()
        showScreen { tints = AppMode.entries.map { AppTheme.colors.modeTint(it) }.toSet() }

        assertEquals(AppMode.entries.size, tints.size)
    }

    @Test
    fun aGroupShowsItsLabelInCapitalsAndWhatFollowsIt() = runComposeUiTest {
        showScreen { GroupLabel("Server", trailing = { Text("Edit") }) }

        assertTrue(isShowing("SERVER"))
        assertTrue(isShowing("Edit"))
    }

    @Test
    fun aCardShowsWhatIsPutInIt() = runComposeUiTest {
        showScreen { LookCard { Text("Inside") } }

        assertTrue(isShowing("Inside"))
    }

    @Test
    fun theTilesDrawAtTheSizeTheyAreGiven() = runComposeUiTest {
        showScreen {
            Column {
                Box(Modifier.testTag("logo")) { LogoTile(size = 48.dp, radius = 12.dp, crossHeight = 24.dp) }
                Box(Modifier.testTag("icon")) {
                    IconTile(
                        icon = vectorResource(IconsRes.drawable.ic_check),
                        tint = AppTheme.colors.accent,
                        size = 40.dp,
                        radius = 10.dp,
                        iconSize = 20.dp,
                    )
                }
                Box(Modifier.testTag("halo").size(30.dp).halo(AppTheme.colors.accent, radius = 8.dp))
            }
        }

        assertEquals(48, onNodeWithTag("logo").captureToImage().width)
        assertEquals(40, onNodeWithTag("icon").captureToImage().width)
        assertEquals(30, onNodeWithTag("halo").captureToImage().width)
    }

    @Test
    fun withoutAnAppThereIsNoScanner() = runComposeUiTest {
        lateinit var scanner: QrScanner
        showScreen {
            scanner = LocalQrScanner.current
            scanner.button({}, Modifier)
            scanner.launcher({}) { error("a button was drawn with no camera behind it") }
        }

        assertFalse(scanner.hasCamera)
    }

    @Test
    fun aScannerHandsBackWhatItRead() = runComposeUiTest {
        var read = ""
        val scanner = QrScanner(hasCamera = true) { onScanned, modifier ->
            StandardButton(text = "Scan", onClick = { onScanned("code") }, modifier = modifier)
        }
        showScreen { scanner.button({ read = it }, Modifier.testTag("scan")) }

        onNodeWithTag("scan").performClick()

        assertEquals("code", read)
    }

    @Test
    fun aScreenCanDrawTheScanButtonItself() = runComposeUiTest {
        var read = ""
        val scanner = QrScanner(
            hasCamera = true,
            launcher = { onScanned, button -> button { onScanned("code") } },
            button = { _, _ -> },
        )
        showScreen {
            scanner.launcher({ read = it }) { launch ->
                StandardButton(text = "Scan", onClick = launch, modifier = Modifier.testTag("own"))
            }
        }

        onNodeWithTag("own").performClick()

        assertEquals("code", read)
    }

    @Test
    fun aGroupNeedsNothingAfterItsLabel() = runComposeUiTest {
        showScreen { GroupLabel("Server", Modifier.testTag("label")) }

        onNodeWithTag("label").assertIsDisplayed()
        assertTrue(isShowing("SERVER"))
    }

    @Test
    fun aCardCanBeGivenItsOwnPaddingAndModifier() = runComposeUiTest {
        showScreen {
            LookCard(Modifier.testTag("card"), padding = PaddingValues(0.dp)) {
                Box(Modifier.size(20.dp))
            }
        }

        assertEquals(20, onNodeWithTag("card").captureToImage().height)
    }

    @Test
    fun anEyebrowTakesItsCallersModifier() = runComposeUiTest {
        showScreen {
            Column {
                Eyebrow("Server", AppTheme.colors.muted, Modifier.testTag("eyebrow"))
                CrossIcon(SolidColor(AppTheme.colors.accent), Modifier.testTag("cross").size(10.dp, 20.dp))
                IconTile(
                    icon = vectorResource(IconsRes.drawable.ic_check),
                    tint = AppTheme.colors.accent,
                    size = 40.dp,
                    radius = 10.dp,
                    iconSize = 20.dp,
                    alpha = 1f,
                )
            }
        }

        onNodeWithTag("eyebrow").assertIsDisplayed()
        assertEquals(20, onNodeWithTag("cross").captureToImage().height)
    }
}
