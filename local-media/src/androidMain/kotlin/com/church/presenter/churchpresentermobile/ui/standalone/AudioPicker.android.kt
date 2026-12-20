package com.church.presenter.churchpresentermobile.ui.standalone

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.church.presenter.churchpresentermobile.network.PickedMediaFile
import io.ktor.utils.io.writeFully
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
actual fun AudioPicker(onPicked: (List<PickedMediaFile>) -> Unit, content: @Composable (launch: () -> Unit) -> Unit) {
    val resolver = LocalContext.current.applicationContext.contentResolver
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        onPicked(uris.map { pickedAudio(it, resolver) })
    }
    content { launcher.launch(arrayOf("audio/*")) }
}

/** [uri] as a file that is read only when copied, so a long playlist is never held in memory. */
internal fun pickedAudio(uri: Uri, resolver: ContentResolver): PickedMediaFile {
    val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    } ?: "music.mp3"
    return PickedMediaFile(name, 0L) { channel, onProgress ->
        withContext(Dispatchers.IO) {
            val input = resolver.openInputStream(uri) ?: error("Could not open the selected file")
            input.use {
                val buffer = ByteArray(COPY_BYTES)
                var sent = 0L
                while (true) {
                    val read = it.read(buffer)
                    if (read < 0) break
                    channel.writeFully(buffer, 0, read)
                    sent += read
                    onProgress(sent)
                }
                channel.flush()
            }
        }
    }
}

private const val COPY_BYTES = 256 * 1024
