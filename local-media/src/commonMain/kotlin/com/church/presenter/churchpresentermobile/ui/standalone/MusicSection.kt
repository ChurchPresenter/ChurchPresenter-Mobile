package com.church.presenter.churchpresentermobile.ui.standalone

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.church.presenter.churchpresentermobile.composables.button.IconButton
import com.church.presenter.churchpresentermobile.composables.button.StandardButton
import com.church.presenter.churchpresentermobile.composables.model.ButtonHierarchy
import com.church.presenter.churchpresentermobile.composables.model.ButtonIntent
import com.church.presenter.churchpresentermobile.composables.selection.Slider
import com.church.presenter.churchpresentermobile.generateUUID
import com.church.presenter.churchpresentermobile.icons.IconsRes
import com.church.presenter.churchpresentermobile.icons.ic_delete_outlined
import com.church.presenter.churchpresentermobile.icons.ic_library_music_outlined
import com.church.presenter.churchpresentermobile.icons.ic_pause_outlined
import com.church.presenter.churchpresentermobile.icons.ic_play_arrow_outlined
import com.church.presenter.churchpresentermobile.icons.ic_stop_outlined
import com.church.presenter.churchpresentermobile.library.createFileStore
import com.church.presenter.churchpresentermobile.model.AppSettings
import com.church.presenter.churchpresentermobile.present.AudioOutput
import com.church.presenter.churchpresentermobile.present.MusicLibrary
import com.church.presenter.churchpresentermobile.present.StandaloneEngine
import com.church.presenter.churchpresentermobile.present.VideoFiles
import com.church.presenter.churchpresentermobile.present.createAudioOutput
import com.church.presenter.churchpresentermobile.present.createMusicFiles
import com.church.presenter.churchpresentermobile.present.musicSupported
import com.church.presenter.churchpresentermobile.strings.Res
import com.church.presenter.churchpresentermobile.strings.action_remove_named
import com.church.presenter.churchpresentermobile.strings.music_add
import com.church.presenter.churchpresentermobile.strings.music_pause
import com.church.presenter.churchpresentermobile.strings.music_play
import com.church.presenter.churchpresentermobile.strings.music_stop
import com.church.presenter.churchpresentermobile.strings.music_title
import com.church.presenter.churchpresentermobile.ui.theme.AppTheme
import com.church.presenter.churchpresentermobile.ui.theme.LocalAppColors
import com.church.presenter.churchpresentermobile.viewmodel.MusicState
import com.church.presenter.churchpresentermobile.viewmodel.MusicViewModel
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/** Music to go with the pictures. Draws nothing where the platform cannot play it. */
@Composable
internal fun MusicSection(presenter: StandaloneEngine?) {
    if (musicSupported) MusicSection(createMusicFiles(), createAudioOutput(), presenter)
}

/** The section over what this platform keeps and plays music with: `internal` so a test can supply both. */
@Composable
internal fun MusicSection(files: VideoFiles?, output: AudioOutput?, presenter: StandaloneEngine?) {
    if (files == null || output == null) return
    val vm: MusicViewModel = viewModel(key = "music") {
        MusicViewModel(MusicLibrary(files, createFileStore()) { generateUUID() }, output, presenter, AppSettings())
    }
    MusicControls(vm)
}

/** The playlist with its play, pause, stop and volume. Tapping a track starts there. */
@Composable
internal fun MusicControls(vm: MusicViewModel) {
    val tracks by vm.tracks.collectAsState()
    val state by vm.state.collectAsState()
    val current by vm.current.collectAsState()
    val volume by vm.volume.collectAsState()
    val colors = LocalAppColors.current

    Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing08)) {
        Text(
            stringResource(Res.string.music_title),
            color = colors.muted,
            style = AppTheme.typography.caption,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.spacing10),
            modifier = Modifier.fillMaxWidth(),
        ) {
            AudioPicker(onPicked = vm::addFiles) { launch ->
                StandardButton(
                    text = stringResource(Res.string.music_add),
                    onClick = launch,
                    modifier = Modifier.weight(1f).testTag(LocalPhotosTags.MUSIC_ADD),
                    hierarchy = ButtonHierarchy.Secondary,
                    intent = ButtonIntent.Neutral,
                    icon = vectorResource(IconsRes.drawable.ic_library_music_outlined),
                    fullWidth = true,
                )
            }
            if (tracks.isNotEmpty()) {
                val playing = state == MusicState.PLAYING
                StandardButton(
                    text = stringResource(if (playing) Res.string.music_pause else Res.string.music_play),
                    onClick = vm::togglePause,
                    modifier = Modifier.weight(1f).testTag(LocalPhotosTags.MUSIC_PLAY),
                    hierarchy = ButtonHierarchy.Secondary,
                    intent = ButtonIntent.Neutral,
                    icon = vectorResource(
                        if (playing) {
                            IconsRes.drawable.ic_pause_outlined
                        } else {
                            IconsRes.drawable.ic_play_arrow_outlined
                        },
                    ),
                    fullWidth = true,
                )
            }
            if (state != MusicState.STOPPED) {
                StandardButton(
                    text = stringResource(Res.string.music_stop),
                    onClick = vm::stop,
                    modifier = Modifier.weight(1f).testTag(LocalPhotosTags.MUSIC_STOP),
                    hierarchy = ButtonHierarchy.Secondary,
                    intent = ButtonIntent.Neutral,
                    icon = vectorResource(IconsRes.drawable.ic_stop_outlined),
                    fullWidth = true,
                )
            }
        }
        if (tracks.isEmpty()) return@Column
        Slider(value = volume, onValueChange = vm::setVolume, modifier = Modifier.testTag(LocalPhotosTags.MUSIC_VOLUME))
        // A short window onto the list, so a long playlist never pushes the pictures away.
        Column(Modifier.heightIn(max = 132.dp).verticalScroll(rememberScrollState())) {
            tracks.forEach { track ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        track.title,
                        color = if (track == current) colors.accent else colors.text,
                        style = if (track == current) {
                            AppTheme.typography.bodyMediumSemiBold
                        } else {
                            AppTheme.typography.bodyMedium
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                            .clickable { vm.play(track) }
                            .testTag(LocalPhotosTags.track(track.fileName)),
                    )
                    IconButton(
                        icon = vectorResource(IconsRes.drawable.ic_delete_outlined),
                        contentDescription = stringResource(Res.string.action_remove_named, track.title),
                        onClick = { vm.remove(track) },
                        modifier = Modifier.testTag(LocalPhotosTags.trackRemove(track.fileName)),
                    )
                }
            }
        }
    }
}
