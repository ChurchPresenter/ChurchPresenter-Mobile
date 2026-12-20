package com.church.presenter.churchpresentermobile.ui.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.tv_signage_pair_body
import com.church.presenter.churchpresentermobile.strings.tv_signage_pair_title
import org.jetbrains.compose.resources.stringResource

/** The code, large enough to read from where the church's computer is. */
@Composable
internal fun PairingCard(code: String) {
    Column(
        modifier = Modifier.fillMaxSize().background(Color.Black).padding(64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        Text(stringResource(Res.string.tv_signage_pair_title), color = Color.White, fontSize = 28.sp)
        Text(
            code,
            color = Color.White,
            fontSize = 96.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag(TvTags.PAIRING_CODE),
        )
        Text(
            stringResource(Res.string.tv_signage_pair_body),
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 20.sp,
        )
    }
}

/** The church's card while nothing is scheduled; [logo] is whatever Coil can load, or null for none. */
@Composable
internal fun IdleCard(title: String, logo: Any?) {
    Column(
        modifier = Modifier.fillMaxSize().background(Color.Black),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        logo?.let { AsyncImage(model = it, contentDescription = null, modifier = Modifier.size(200.dp)) }
        if (title.isNotBlank()) Text(title, color = Color.White, fontSize = 40.sp)
    }
}
