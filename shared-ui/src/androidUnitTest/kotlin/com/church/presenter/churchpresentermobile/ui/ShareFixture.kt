package com.church.presenter.churchpresentermobile.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkStatic
import io.mockk.slot
import io.mockk.unmockkAll
import java.io.File
import java.nio.file.Files

/**
 * What sharing a file touches, faked: a context whose cache is a temp folder, the FileProvider,
 * and the share and chooser intents (final framework classes the stub android.jar leaves inert).
 * [close] undoes the static mocks and deletes the folder.
 */
internal class ShareFixture : AutoCloseable {
    val cacheDir: File = Files.createTempDirectory("shared-ui-cache").toFile()
    val shared: Uri = fakeUri()
    val chooser: Intent = mockk(relaxed = true)
    val sharedFile = slot<File>()
    val context: Context = mockk(relaxUnitFun = true) {
        every { cacheDir } returns this@ShareFixture.cacheDir
        every { packageName } returns "org.example.app"
    }

    init {
        mockkStatic(FileProvider::class)
        every {
            FileProvider.getUriForFile(context, "org.example.app.fileprovider", capture(sharedFile))
        } returns shared
        // Constructor mocking only records once a call on the constructed intents is stubbed.
        mockkConstructor(Intent::class)
        every { anyConstructed<Intent>().setType(any()) } answers { self as Intent }
        mockkStatic(Intent::class)
        every { Intent.createChooser(any(), any()) } returns chooser
        every { chooser.addFlags(any()) } returns chooser
    }

    override fun close() {
        unmockkAll()
        cacheDir.deleteRecursively()
    }
}
