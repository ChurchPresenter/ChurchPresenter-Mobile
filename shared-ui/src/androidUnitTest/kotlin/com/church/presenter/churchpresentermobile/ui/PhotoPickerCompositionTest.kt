package com.church.presenter.churchpresentermobile.ui

import android.content.Context
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

/** The photo picker composed for real: what it asks the system for and what it hands over. */
class PhotoPickerCompositionTest {

    private val registry = FakeResultRegistry()

    @Test
    fun `PhotoPickerLauncher asks for images only and hands over named photos read on demand`() = runTest {
        val uri = fakeUri()
        val fake = FakeResolver(mapOf(uri to FakeDocument(name = "IMG_9.jpg", bytes = byteArrayOf(4, 2))))
        val app: Context = mockk { every { contentResolver } returns fake.resolver }
        val context: Context = mockk { every { applicationContext } returns app }
        val picked = mutableListOf<List<PickedPhoto>>()
        val done = CompletableDeferred<Unit>()
        var launch: () -> Unit = {}
        val composition = composeOnce(backgroundScope.coroutineContext, context, registry) {
            PhotoPickerLauncher(onPhotoPicked = {
                picked += it
                done.complete(Unit)
            }) { launch = it }
        }

        launch()
        registry.answer(listOf(uri))
        awaitIo(done)

        val request = registry.launches.single().second as PickVisualMediaRequest
        assertEquals(ActivityResultContracts.PickVisualMedia.ImageOnly, request.mediaType)
        val photo = picked.single().single()
        assertEquals("IMG_9.jpg", photo.fileName)
        assertEquals(0, fake.openCount)
        assertContentEquals(byteArrayOf(4, 2), photo.readBytes())
        composition.dispose()
    }

    @Test
    fun `PhotoPickerLauncher — cancelling hands over an empty list`() = runTest {
        val app: Context = mockk { every { contentResolver } returns mockk() }
        val context: Context = mockk { every { applicationContext } returns app }
        val picked = mutableListOf<List<PickedPhoto>>()
        var launch: () -> Unit = {}
        val composition = composeOnce(backgroundScope.coroutineContext, context, registry) {
            PhotoPickerLauncher(onPhotoPicked = { picked += it }) { launch = it }
        }

        launch()
        registry.answer(emptyList<Any>())

        assertEquals(listOf(emptyList<PickedPhoto>()), picked)
        composition.dispose()
    }
}
