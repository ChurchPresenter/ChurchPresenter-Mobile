package com.church.presenter.churchpresentermobile.network

import io.ktor.client.HttpClient
import kotlinx.coroutines.CancellationException

expect fun createHttpClient(): HttpClient

/** Bare HTTP client for binary/image fetching — no ContentNegotiation, same SSL bypass. */
expect fun createImageHttpClient(): HttpClient

/**
 * HTTP client for approval-required action endpoints (POST /api/schedule/add,
 * POST /api/project). These hold the connection open until the desktop user
 * clicks Allow/Deny — potentially several minutes — so request and socket
 * timeouts must be disabled. Connect timeout is kept to fail fast when the
 * server is unreachable.
 */
expect fun createActionHttpClient(): HttpClient

/**
 * HTTP client configured with the WebSockets plugin for sending action messages
 * over a WebSocket connection (ws://<host>:<port>/ws).
 */
expect fun createWebSocketClient(): HttpClient

/**
 * Like [runCatching] but re-throws [CancellationException] so coroutine
 * cancellation propagates correctly instead of being silently swallowed as
 * a Result.failure and logged as an error.
 */
inline fun <T> apiRunCatching(block: () -> T): Result<T> =
    runCatching(block).also { rethrowCancellation(it) }

/**
 * Throws the [CancellationException] [result] holds, if it holds one. Public only because
 * [apiRunCatching], which calls it, is a public inline function.
 */
fun rethrowCancellation(result: Result<*>) {
    (result.exceptionOrNull() as? CancellationException)?.let { throw it }
}
