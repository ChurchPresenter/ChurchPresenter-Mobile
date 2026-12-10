package com.church.presenter.churchpresentermobile.ui.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.church.presenter.churchpresentermobile.IncomingFiles

/** Calls [onArrived] when another app has shared something the Library should show. */
@Composable
internal fun IncomingShareEffect(onArrived: () -> Unit) {
    val incoming by IncomingFiles.pending.collectAsState()
    LaunchedEffect(incoming) {
        if (incoming.isNotEmpty()) onArrived()
    }
}

/** Hands whatever another app shared to [onFiles], once the sheet is free to read it. */
@Composable
internal fun PreviewIncomingShare(busy: Boolean, onFiles: (List<Pair<String, ByteArray>>) -> Unit) {
    val incoming by IncomingFiles.pending.collectAsState()
    LaunchedEffect(incoming, busy) {
        if (!busy && incoming.isNotEmpty()) onFiles(IncomingFiles.take().map { it.fileName to it.bytes })
    }
}
