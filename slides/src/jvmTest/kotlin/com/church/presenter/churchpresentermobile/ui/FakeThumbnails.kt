package com.church.presenter.churchpresentermobile.ui

import coil3.ColorImage
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.decode.DataSource
import coil3.request.SuccessResult
import kotlinx.coroutines.CompletableDeferred

/**
 * An image loader that answers every thumbnail with a plain image once [arrived] completes, and
 * keeps the addresses it was asked for. No request leaves the process.
 */
internal class FakeThumbnails(private val arrived: CompletableDeferred<Unit> = CompletableDeferred(Unit)) {
    val asked = mutableListOf<String>()

    val loader: ImageLoader = ImageLoader.Builder(PlatformContext.INSTANCE)
        .components {
            add { chain ->
                synchronized(asked) { asked += chain.request.data.toString() }
                arrived.await()
                SuccessResult(ColorImage(), chain.request, DataSource.NETWORK)
            }
        }
        .build()
}
