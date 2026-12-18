package com.church.presenter.churchpresentermobile.tv

import kotlinx.serialization.Serializable

/** What a TV shows, and so which of the two streams it reads. */
enum class SourceKind {
    /** A phone presenting standalone: slides as data, drawn by the TV. */
    PHONE,

    /** ChurchPresenter on a computer: an output's finished pictures, shown as they are. */
    DESKTOP,
}

/**
 * Something a TV can show, as the TV reaches it.
 *
 * A phone is the display server it already runs for browsers, whose `/live`
 * socket pushes every slide. A desktop is one of its Browser Source outputs,
 * whose socket pushes the rendered output as pictures — so the TV matches the
 * projector exactly, with nothing to re-draw.
 *
 * @property output The desktop output to show, counted from 1 as Projection
 *   Settings counts them. Unused for a phone.
 * @property apiKey Needed only for an output with *Require API key* on.
 */
@Serializable
data class TvSource(
    val name: String,
    val host: String,
    val port: Int,
    val kind: SourceKind = SourceKind.PHONE,
    val output: Int = 1,
    val apiKey: String = "",
) {
    val liveUrl: String
        get() = when (kind) {
            SourceKind.PHONE -> "ws://$host:$port/live"
            SourceKind.DESKTOP -> "ws://$host:$port/api/browser-source/$output/ws" + keyQuery
        }

    /** The output's page, which answers 200, 401 or 404 — how a TV learns what exists. */
    fun outputPageUrl(number: Int): String = "http://$host:$port/browser-source/$number$keyQuery"

    private val keyQuery: String get() = if (apiKey.isBlank()) "" else "?apiKey=$apiKey"
}
