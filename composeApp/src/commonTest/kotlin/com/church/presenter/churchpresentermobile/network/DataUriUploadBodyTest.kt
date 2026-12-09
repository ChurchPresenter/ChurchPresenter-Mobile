package com.church.presenter.churchpresentermobile.network

import io.ktor.client.engine.mock.toByteArray
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * The streamed upload body must be byte-for-byte what the desktop received when it
 * was built as one string — the desktop's parser has not changed, only how much of
 * the phone's memory producing it takes.
 */
@OptIn(ExperimentalEncodingApi::class)
class DataUriUploadBodyTest {

    /** The body exactly as the string version built it. */
    private fun asString(name: String, mime: String, bytes: ByteArray): String {
        val dataUri = "data:$mime;base64,${Base64.encode(bytes)}"
        return """{"name":${Json.encodeToString(name)},"data":${Json.encodeToString(dataUri)}}"""
    }

    private suspend fun streamed(name: String, mime: String, bytes: ByteArray): Pair<String, Long?> {
        val body = DataUriUploadBody(name, mime, bytes)
        return body.toByteArray().decodeToString() to body.contentLength
    }

    private fun bytes(size: Int) = ByteArray(size) { (it * 31 + 7).toByte() }

    @Test
    fun matchesTheStringBodyForEveryPaddingCase() = runTest {
        // 0, 1, 2 and 3 bytes: no padding, two "=", one "=", none again.
        for (size in 0..3) {
            val (sent, _) = streamed("a.pdf", "application/pdf", bytes(size))
            assertEquals(asString("a.pdf", "application/pdf", bytes(size)), sent, "size $size")
        }
    }

    @Test
    fun matchesTheStringBodyAcrossChunkBoundaries() = runTest {
        // Chunks are 48 KiB; a seam that padded mid-stream would corrupt the file.
        for (size in listOf(49_151, 49_152, 49_153, 200_001)) {
            val (sent, _) = streamed("deck.pptx", "application/x", bytes(size))
            assertEquals(asString("deck.pptx", "application/x", bytes(size)), sent, "size $size")
        }
    }

    @Test
    fun theDeclaredLengthIsTheLengthSent() = runTest {
        for (size in listOf(0, 1, 2, 3, 49_153)) {
            val (sent, length) = streamed("Sermon.pptx", "application/x", bytes(size))
            assertEquals(sent.encodeToByteArray().size.toLong(), length, "size $size")
        }
    }

    @Test
    fun aNameNeedingEscapesStaysValidJson() = runTest {
        val name = "He said \"Amen\" \\ Пасха.pdf"
        val (sent, length) = streamed(name, "application/pdf", bytes(5))

        val parsed = Json.parseToJsonElement(sent) as JsonObject
        assertEquals(name, parsed["name"]!!.jsonPrimitive.content)
        assertEquals(sent.encodeToByteArray().size.toLong(), length)
    }
}
