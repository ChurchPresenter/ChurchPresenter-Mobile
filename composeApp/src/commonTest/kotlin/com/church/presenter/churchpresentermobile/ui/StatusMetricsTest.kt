package com.church.presenter.churchpresentermobile.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.AppTypography
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The status screen's two type sets. Each names a theme style, so a set that picked a
 * smaller style on the tablet than on the phone would shrink text the tablet design
 * draws larger, and nothing else would notice.
 */
@OptIn(ExperimentalTestApi::class)
class StatusMetricsTest {

    private fun typography(): AppTypography {
        lateinit var type: AppTypography
        runComposeUiTest { setContent { AppTheme { type = AppTheme.typography } } }
        return type
    }

    private fun styles(m: StatusMetrics): List<Pair<String, TypeStyle>> = listOf(
        "hero title" to m.hero.title,
        "hero subtitle" to m.hero.subtitle,
        "card title" to m.card.title,
        "row text" to m.row.text,
        "row value" to m.row.value,
        "notice title" to m.notice.title,
        "notice body" to m.notice.body,
    )

    @Test
    fun noTabletTextIsSmallerThanThePhones() {
        val type = typography()
        styles(StatusMetrics.Phone).zip(styles(StatusMetrics.Tablet)).forEach { (phone, tablet) ->
            val p = phone.second(type).fontSize.value
            val t = tablet.second(type).fontSize.value
            assertTrue(t >= p, "${phone.first}: tablet ${t}sp is smaller than phone ${p}sp")
        }
    }

    @Test
    fun theTabletHeroTitleIsADisplaySize() {
        val type = typography()
        val hero = StatusMetrics.Tablet.hero.title(type)
        assertTrue(hero.fontSize.value > type.titleLarge.fontSize.value)
    }

    @Test
    fun aHeroTitleOutranksTheCardTitlesUnderIt() {
        val type = typography()
        listOf(StatusMetrics.Phone, StatusMetrics.Tablet).forEach { m ->
            assertTrue(m.hero.title(type).fontSize.value > m.card.title(type).fontSize.value)
        }
    }
}
