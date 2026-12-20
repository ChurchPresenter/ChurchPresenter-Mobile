package com.church.presenter.churchpresentermobile.ui.tv

import androidx.compose.runtime.Composable

/** Whether this device can be a signage player at all. */
expect val signageSupported: Boolean

/** The TV as a signage player. Draws nothing where [signageSupported] is false. */
@Composable
expect fun SignageMode(appVersion: String)
