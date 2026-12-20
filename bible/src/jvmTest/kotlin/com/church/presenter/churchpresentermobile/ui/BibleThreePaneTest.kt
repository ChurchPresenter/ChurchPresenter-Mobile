package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The tablet's Bible tab: each pane fills in as the one before it is answered. */
@OptIn(ExperimentalTestApi::class)
class BibleThreePaneTest {

    @Test
    fun chaptersWaitForABookAndVersesForAChapter() = runComposeUiTest {
        var step by mutableStateOf(0)
        showScreen {
            Box(Modifier.size(width = 1200.dp, height = 800.dp)) {
                BibleThreePane(
                    book = genesis.takeIf { step > 0 },
                    chapter = 3.takeIf { step > 1 },
                    errorBanner = {},
                    booksPane = { Text("the books") },
                    chaptersPane = { book, _ -> Text("chapters of ${book.displayName}") },
                    versesPane = { book, chapter -> Text("verses of ${book.displayName} $chapter") },
                )
            }
        }
        assertTrue(isShowing("the books"))
        assertFalse(isShowing("chapters of") || isShowing("verses of"))

        step = 1
        awaitThat { isShowing("chapters of ${genesis.displayName}") }
        assertFalse(isShowing("verses of"))

        step = 2
        awaitThat { isShowing("verses of ${genesis.displayName} 3") }
        assertTrue(isShowing("the books"), "the panes before it stay")
    }
}
