package com.church.presenter.churchpresentermobile.ui.tv

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.ui.exists
import com.church.presenter.churchpresentermobile.ui.isShowing
import com.church.presenter.churchpresentermobile.ui.showScreen
import kotlin.test.Test
import kotlin.test.assertTrue

/** What a TV used for signage shows before it has anything to play. */
@OptIn(ExperimentalTestApi::class)
class SignageCardsTest {

    @Test
    fun theCodeToTypeInAtTheComputerIsOnScreen() = runComposeUiTest {
        showScreen { PairingCard("4821") }

        assertTrue(exists(TvTags.PAIRING_CODE) && isShowing("4821"))
    }

    @Test
    fun theIdleCardNamesTheChurchWithOrWithoutALogo() {
        listOf(null, "logo.png").forEach { logo ->
            runComposeUiTest {
                showScreen { IdleCard("Grace Church", logo) }
                assertTrue(isShowing("Grace Church"), "$logo")
            }
        }
    }
}
