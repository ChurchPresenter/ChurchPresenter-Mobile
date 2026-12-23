package com.church.presenter.churchpresentermobile.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import coil3.compose.AsyncImage
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.tv_signage_pair_body
import com.church.presenter.churchpresentermobile.strings.tv_signage_pair_title
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/** The code, large enough to read from where the church's computer is. */
@Composable
internal fun PairingCard(code: String) {
    TvScrollingPage(
        shape = currentTvPageShape(),
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing24, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            stringResource(Res.string.tv_signage_pair_title),
            color = AppTheme.colors.text,
            style = AppTheme.typography.displaySmall,
        )
        Text(
            code,
            color = AppTheme.colors.text,
            style = AppTheme.typography.displayLarge,
            modifier = Modifier.testTag(TvTags.PAIRING_CODE),
        )
        Text(
            stringResource(Res.string.tv_signage_pair_body),
            color = AppTheme.colors.muted,
            style = AppTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
    }
}

/** The church's card while nothing is scheduled; [logo] is whatever Coil can load, or null for none. */
@Composable
internal fun IdleCard(title: String, logo: Any?) {
    Column(
        modifier = Modifier.fillMaxSize().background(AppTheme.colors.background),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing24, Alignment.CenterVertically),
    ) {
        logo?.let {
            AsyncImage(model = it, contentDescription = null, modifier = Modifier.size(AppTheme.sizes.size240))
        }
        if (title.isNotBlank()) {
            Text(title, color = AppTheme.colors.text, style = AppTheme.typography.displayLarge)
        }
    }
}
