package com.church.presenter.churchpresentermobile.ui.tv

import androidx.compose.runtime.Composable

/** Whether this device can be a signage player at all. */
expect val signageSupported: Boolean

/**
 * The TV as a signage player. Draws nothing where [signageSupported] is false.
 *
 * @param onFilled Told whether signage fills the screen, rather than the search or the pairing code.
 */
@Composable
expect fun SignageMode(appVersion: String, onFilled: (Boolean) -> Unit = {})
