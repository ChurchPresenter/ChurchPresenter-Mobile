package com.church.presenter.churchpresentermobile.ui.tv

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.model.Slide

/** Stands in for the app's output screen: the slide's words, which is what a test looks for. */
internal val slideWords: @Composable (Slide) -> Unit = { slide -> Text(slide.body) }

/** The TV's app as a release build of the phone app starts it. */
@Composable
internal fun TestTvApp(settings: AppSettings, isDebugBuild: Boolean = false, onExit: (() -> Unit)? = null) =
    TvApp(appVersion = "1.0", isDebugBuild = isDebugBuild, slideOutput = slideWords, settings = settings, onExit = onExit)
