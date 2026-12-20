package com.church.presenter.churchpresentermobile.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** On a platform with no picker the buttons are still drawn, and pressing one hands over nothing. */
@OptIn(ExperimentalTestApi::class)
class MediaPickersTest {

    private val picked = mutableListOf<PickedMediaFile?>()
    private val errors = mutableListOf<String>()

    @Test
    fun theFilePickerDrawsItsButtonAndOpensNothing() = runComposeUiTest {
        showScreen {
            Column {
                MediaFilePicker(onFilePicked = { picked += it }) { launch ->
                    Button(onClick = launch, modifier = Modifier.testTag("any")) { Text("Any file") }
                }
                MediaFilePicker(
                    onFilePicked = { picked += it },
                    onError = { errors += it },
                    maxBytes = 1L,
                    extensions = setOf("mp4"),
                ) { launch ->
                    Button(onClick = launch, modifier = Modifier.testTag("video")) { Text("Video") }
                }
            }
        }

        click("any")
        click("video")

        assertTrue(picked.isEmpty() && errors.isEmpty())
    }

    @Test
    fun theFilePickerFollowsItsCaller() = runComposeUiTest {
        var label by mutableStateOf("Upload")
        showScreen {
            val shown = label
            MediaFilePicker(onFilePicked = { picked += it }, onError = { errors += shown }) { Text(shown) }
        }
        assertTrue(isShowing("Upload"))

        label = "Replace"

        awaitThat { isShowing("Replace") }
        assertFalse(isShowing("Upload"))
    }

    @Test
    fun theGalleryIsNotOfferedApartFromTheFiles() = runComposeUiTest {
        showScreen {
            PhotosVideoPicker(onFilePicked = { picked += it }, onError = { errors += it }, maxBytes = 1L) { launch ->
                Button(onClick = launch, modifier = Modifier.testTag("gallery")) { Text("Gallery") }
            }
        }

        click("gallery")

        assertFalse(photosLibraryIsSeparate)
        assertTrue(picked.isEmpty() && errors.isEmpty())
    }

    @Test
    fun aPickerIsLeftAloneWhenOnlyItsNeighbourChanges() = runComposeUiTest {
        var label by mutableStateOf("before")
        var drawn = 0
        val onPicked: OnMediaPickedCallback = { picked += it }
        val onError: (String) -> Unit = { errors += it }
        val extensions = setOf("mp4")
        val button: @Composable (() -> Unit) -> Unit = {
            drawn++
            Text("Pick")
        }
        showScreen {
            Column {
                Text(label)
                MediaFilePicker(onPicked, onError, 1L, extensions, button)
                MediaFilePicker(onFilePicked = onPicked, content = button)
            }
        }
        val drawnAtFirst = drawn

        label = "after"

        awaitThat { isShowing("after") }
        assertEquals(drawnAtFirst, drawn)
    }
}
