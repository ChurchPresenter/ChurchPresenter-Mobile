package com.church.presenter.churchpresentermobile.screenshot

import com.church.presenter.churchpresentermobile.ui.standalone.LocalPhotosScreen
import com.church.presenter.churchpresentermobile.ui.standalone.StandaloneFixture
import com.church.presenter.churchpresentermobile.ui.standalone.photoLibraryWith
import com.church.presenter.churchpresentermobile.viewmodel.LocalPhotosViewModel
import kotlin.test.Test

/** The photos kept on this phone: some, none, and some that nothing can show yet. */
class LocalPhotosScreenshotTest {

    @Test
    fun photos() = screenshot("local-photos__populated") {
        val fixture = StandaloneFixture()
        val library = photoLibraryWith(count = 4)
        LocalPhotosScreen(
            library = library,
            presenter = fixture.engine,
            onAddToSchedule = {},
            providedViewModel = LocalPhotosViewModel(library, fixture.engine),
        )
    }

    @Test
    fun photosEmpty() = screenshot("local-photos__empty") {
        val fixture = StandaloneFixture()
        val library = photoLibraryWith(count = 0)
        LocalPhotosScreen(
            library = library,
            presenter = fixture.engine,
            providedViewModel = LocalPhotosViewModel(library, fixture.engine),
        )
    }

    @Test
    fun photosBeforeTheServerIsUp() = screenshot("local-photos__no-server") {
        // Photos are picked but the phone's own server has no address yet, so
        // none of them can be shown.
        val fixture = StandaloneFixture()
        val library = photoLibraryWith(count = 2, baseUrl = null)
        LocalPhotosScreen(
            library = library,
            presenter = fixture.engine,
            providedViewModel = LocalPhotosViewModel(library, fixture.engine),
        )
    }

    @Test
    fun photoOpenedFromTheSchedule() = screenshot("local-photos__opened-from-schedule") {
        val fixture = StandaloneFixture()
        val library = photoLibraryWith(count = 4)
        LocalPhotosScreen(
            library = library,
            presenter = fixture.engine,
            onAddToSchedule = {},
            openPhotoId = "p2",
            providedViewModel = LocalPhotosViewModel(library, fixture.engine),
        )
    }
}
