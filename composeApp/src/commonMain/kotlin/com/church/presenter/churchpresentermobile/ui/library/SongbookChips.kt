package com.church.presenter.churchpresentermobile.ui.library

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.church.presenter.churchpresentermobile.composables.chip.FilterChip
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.library_all_songbooks
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Narrows the song list to one songbook. Draws nothing when no song names a book,
 * since a lone "All songbooks" chip would only take room.
 */
@Composable
internal fun SongbookChips(
    songbooks: List<String>,
    selected: String?,
    onSelect: (String?) -> Unit,
) {
    if (songbooks.isEmpty()) return
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08),
    ) {
        FilterChip(
            label = stringResource(Res.string.library_all_songbooks),
            selected = selected == null,
            onSelectedChange = { onSelect(null) },
            modifier = Modifier.testTag(LibraryTags.songbook(null)),
        )
        songbooks.forEach { book ->
            FilterChip(
                label = book,
                selected = selected == book,
                onSelectedChange = { onSelect(book) },
                modifier = Modifier.testTag(LibraryTags.songbook(book)),
            )
        }
    }
}
