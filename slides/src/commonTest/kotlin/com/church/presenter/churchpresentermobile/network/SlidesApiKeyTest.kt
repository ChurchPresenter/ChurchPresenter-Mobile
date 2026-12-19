package com.church.presenter.churchpresentermobile.network

import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.testutil.FakeWsSender
import com.church.presenter.churchpresentermobile.testutil.InMemorySettingsStorage
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** A desktop with an API key set turns away any request without it, uploads included. */
class SlidesApiKeyTest {

    private val keys = mutableListOf<String?>()
    private val settings = AppSettings(InMemorySettingsStorage()).apply { apiKey = "secret-key" }

    private fun client() = HttpClient(
        MockEngine { request ->
            keys += request.headers[ApiConstants.API_KEY_HEADER]
            respond("{}")
        },
    )

    @Test
    fun picturesAreRequestedAndUploadedWithTheKey() = runTest {
        val service = PicturesService(settings, FakeWsSender(), client(), client())

        service.getPictures()
        service.uploadPhoto(byteArrayOf(1), "a.jpg")

        assertEquals(listOf<String?>("secret-key", "secret-key"), keys)
    }

    @Test
    fun decksAreRequestedAndUploadedWithTheKey() = runTest {
        val service = PresentationService(settings, FakeWsSender(), client(), client())

        service.getPresentations()
        service.uploadPresentation(byteArrayOf(1), "Sermon.pptx")

        assertEquals(listOf<String?>("secret-key", "secret-key"), keys)
    }
}
