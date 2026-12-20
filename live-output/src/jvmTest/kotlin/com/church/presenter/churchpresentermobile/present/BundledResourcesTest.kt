package com.church.presenter.churchpresentermobile.present

import com.church.presenter.churchpresentermobile.liveoutput.Res
import com.church.presenter.churchpresentermobile.liveoutput.allDrawableResources
import com.church.presenter.churchpresentermobile.liveoutput.allFontResources
import com.church.presenter.churchpresentermobile.liveoutput.allPluralStringResources
import com.church.presenter.churchpresentermobile.liveoutput.allStringArrayResources
import com.church.presenter.churchpresentermobile.liveoutput.allStringResources
import org.jetbrains.compose.resources.ExperimentalResourceApi
import kotlin.test.Test
import kotlin.test.assertEquals

/** This module bundles the web page and nothing else: words belong in `:strings`, icons in `:icons`. */
@OptIn(ExperimentalResourceApi::class)
class BundledResourcesTest {

    @Test
    fun noWordsIconsOrFontsAreKeptHere() {
        val words = Res.allStringResources.keys + Res.allStringArrayResources.keys + Res.allPluralStringResources.keys

        assertEquals(emptySet(), words)
        assertEquals(emptySet(), Res.allDrawableResources.keys + Res.allFontResources.keys)
    }
}
