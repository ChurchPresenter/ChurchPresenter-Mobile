package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.runtime.Composable
import com.church.presenter.churchpresentermobile.network.PickedMediaFile

/** Picks one or several audio files. Where music is not supported the call does nothing. */
@Composable
expect fun AudioPicker(onPicked: (List<PickedMediaFile>) -> Unit, content: @Composable (launch: () -> Unit) -> Unit)
