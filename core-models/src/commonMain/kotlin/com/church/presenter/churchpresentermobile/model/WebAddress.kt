package com.church.presenter.churchpresentermobile.model

/** Normalises a user-typed address into a projectable URL (adds https:// if missing). */
fun normalizeUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    return if (trimmed.contains("://")) trimmed else "https://$trimmed"
}

/** Extracts the bare host ("notes.gracefellowship.org") for display. */
fun domainOf(url: String): String =
    url.trim()
        .substringAfter("://", url.trim())
        .substringBefore('/')
        .removePrefix("www.")
