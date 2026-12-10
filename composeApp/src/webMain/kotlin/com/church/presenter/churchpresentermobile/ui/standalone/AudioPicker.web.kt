package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.runtime.Composable
import com.church.presenter.churchpresentermobile.network.PickedMediaFile

@Composable
actual fun AudioPicker(onPicked: (List<PickedMediaFile>) -> Unit, content: @Composable (launch: () -> Unit) -> Unit) {
    content {}
}
