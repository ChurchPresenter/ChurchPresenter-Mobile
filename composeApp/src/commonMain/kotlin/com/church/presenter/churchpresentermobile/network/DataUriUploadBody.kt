package com.church.presenter.churchpresentermobile.network

import io.ktor.http.ContentType
import io.ktor.http.content.OutgoingContent
import io.ktor.utils.io.ByteWriteChannel
import io.ktor.utils.io.writeFully
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive

/** Base64 turns each group of this many bytes into [BASE64_GROUP_CHARS] characters. */
private const val BASE64_GROUP_BYTES = 3
private const val BASE64_GROUP_CHARS = 4

/** Bytes encoded per chunk: whole groups, so only the last chunk is padded. */
private const val CHUNK_BYTES = BASE64_GROUP_BYTES * 16 * 1024

/**
 * The desktop's upload body, `{"name":"<name>","data":"data:<mime>;base64,…"}`,
 * written to the wire a chunk at a time instead of built as a string.
 *
 * Built as a string, an 18 MB deck became a 24M-character base64 string, then a
 * data URI copying it, then a JSON-escaped copy of that, then the body, then
 * the body's bytes — each a full copy alive at once, and together over a phone's
 * 256 MB heap (OutOfMemoryError in `uploadPresentation`). Streamed, the only
 * large allocation is the file the caller already holds.
 *
 * Base64 characters never need JSON escaping, so the chunks go out verbatim
 * between a JSON-encoded prefix and the closing `"}` — the server receives
 * exactly the bytes the string version sent.
 */
@OptIn(ExperimentalEncodingApi::class)
internal class DataUriUploadBody(
    name: String,
    mimeType: String,
    private val bytes: ByteArray,
) : OutgoingContent.WriteChannelContent() {

    private val prefix = "{\"name\":${Json.encodeToString(JsonPrimitive.serializer(), JsonPrimitive(name))}," +
        "\"data\":\"data:$mimeType;base64,"
    private val prefixBytes = prefix.encodeToByteArray()
    private val suffixBytes = "\"}".encodeToByteArray()

    override val contentType: ContentType = ContentType.Application.Json

    override val contentLength: Long =
        prefixBytes.size + base64Length(bytes.size) + suffixBytes.size.toLong()

    override suspend fun writeTo(channel: ByteWriteChannel) {
        channel.writeFully(prefixBytes)
        var start = 0
        while (start < bytes.size) {
            val end = minOf(start + CHUNK_BYTES, bytes.size)
            channel.writeFully(Base64.encodeToByteArray(bytes, start, end))
            start = end
        }
        channel.writeFully(suffixBytes)
    }

    /** Characters base64 writes for [size] bytes, padding included. */
    private fun base64Length(size: Int): Long =
        (size + BASE64_GROUP_BYTES - 1L) / BASE64_GROUP_BYTES * BASE64_GROUP_CHARS
}
