package com.church.presenter.churchpresentermobile.ui.tv

import androidx.compose.runtime.Composable

/** TV mode is Android-only. */
actual val signageSupported: Boolean = false

@Composable
actual fun SignageMode(appVersion: String, onFilled: (Boolean) -> Unit) = Unit
