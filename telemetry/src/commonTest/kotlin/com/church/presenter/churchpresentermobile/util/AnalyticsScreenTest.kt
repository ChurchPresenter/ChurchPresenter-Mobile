package com.church.presenter.churchpresentermobile.util

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The screen names analytics reports. They are what the dashboards group by, so a renamed screen
 * is a broken chart: the names a Settings page is reported under are part of that contract.
 */
class AnalyticsScreenTest {

    @Test
    fun `the Settings menu itself is reported as Settings`() {
        assertEquals(AnalyticsScreen.SETTINGS, AnalyticsScreen.settingsSection(null))
    }

    @Test
    fun `a Settings page is reported under Settings with its name`() {
        assertEquals("${AnalyticsScreen.SETTINGS} – Server", AnalyticsScreen.settingsSection("Server"))
    }
}
