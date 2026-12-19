package com.church.presenter.churchpresentermobile.ui

import androidx.compose.runtime.Composable
import coil3.ImageLoader
import coil3.compose.LocalPlatformContext

/** An image loader for tests whose images have no URL, so it is never asked to fetch one. */
@Composable
internal fun offlineImageLoader(): ImageLoader = ImageLoader(LocalPlatformContext.current)
