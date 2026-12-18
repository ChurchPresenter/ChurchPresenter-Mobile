package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable

/** A text document the user chose, plus its file name. */
data class PickedTextFile(val text: String, val fileName: String)

/**
 * Opens a text document — a `.cpset` library/set, or a ChordPro song file.
 *
 * Follows the same shape as [PresentationFilePicker]: the platform owns the
 * picker UI and hands back content, and the caller supplies the button.
 *
 * @param onPicked Called with the file, or `null` when the user cancels.
 */
@Composable
expect fun TextDocumentPicker(
    onPicked: (PickedTextFile?) -> Unit,
    onError: (String) -> Unit,
    content: @Composable (launch: () -> Unit) -> Unit,
)

/**
 * A file the user chose, as its raw bytes.
 *
 * Not a data class: a `ByteArray` compares by identity, which would make `equals` a lie.
 */
class PickedBinaryFile(val bytes: ByteArray, val fileName: String)

/**
 * Opens any file as bytes — a Bible's XML, whose encoding is only known once its declaration has
 * been read, so it cannot be decoded as UTF-8 on the way in the way [TextDocumentPicker] does.
 *
 * @param onPicked Called with the file, or `null` when the user cancels.
 */
@Composable
expect fun BinaryDocumentPicker(
    onPicked: (PickedBinaryFile?) -> Unit,
    onError: (String) -> Unit,
    content: @Composable (launch: () -> Unit) -> Unit,
)

/**
 * Opens several files at once, each as bytes — a folder's worth of hymns, text, ChordPro, JSON or
 * Word. [BinaryDocumentPicker] with multiple selection.
 *
 * @param onPicked Called with every file read, or an empty list when the user cancels.
 */
@Composable
expect fun MultiDocumentPicker(
    onPicked: (List<PickedBinaryFile>) -> Unit,
    onError: (String) -> Unit,
    content: @Composable (launch: () -> Unit) -> Unit,
)

/**
 * Opens a picture from the device's files — the Files app on iOS, the document
 * browser on Android — as bytes. [BinaryDocumentPicker], filtered to images.
 *
 * @param onPicked Called with the file, or `null` when the user cancels.
 */
@Composable
expect fun ImageFilePicker(
    onPicked: (PickedBinaryFile?) -> Unit,
    onError: (String) -> Unit,
    content: @Composable (launch: () -> Unit) -> Unit,
)

/** Produces a document a piece at a time, handing each piece to `emit`. */
typealias TextDocumentWriter = (emit: (String) -> Unit) -> Unit

/**
 * Saves a text document as a file the user can keep or send on.
 *
 * On Android and iOS this raises the system share sheet, which covers both
 * "save to Files" and "send to the other operator" without the app having to
 * care which they meant.
 *
 * `share` takes a [TextDocumentWriter] rather than the finished text because a whole library is
 * too large to hold as one string. The writer runs off the main thread, so it must not touch UI.
 * `suggestedName` is the file name including extension, e.g. `Sunday.cpset`.
 */
@Composable
expect fun TextDocumentExporter(
    onError: (String) -> Unit,
    content: @Composable (share: (writer: TextDocumentWriter, suggestedName: String) -> Unit) -> Unit,
)

/**
 * Saves [bytes] as a file the user can keep or send on — the same share sheet
 * as [TextDocumentExporter], for a file that is not text.
 *
 * The CCLI exports go through this: a `.csv` is text but is not JSON, which
 * is what the text exporter labels everything, and an `.xlsx` is a zip.
 *
 * @param mimeType What the file is, so the share sheet offers the right apps.
 */
@Composable
expect fun BinaryDocumentExporter(
    onError: (String) -> Unit,
    content: @Composable (share: (bytes: ByteArray, suggestedName: String, mimeType: String) -> Unit) -> Unit,
)
