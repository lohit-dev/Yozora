package com.king_grey.yozora.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.CheckEvery
import com.king_grey.yozora.data.models.DownloadQuality
import com.king_grey.yozora.data.models.PictureFit
import com.king_grey.yozora.data.models.PlaybackSpeed
import com.king_grey.yozora.data.models.QuietRange
import com.king_grey.yozora.data.models.SeekStep
import com.king_grey.yozora.data.models.TitleLanguage
import com.king_grey.yozora.data.models.Toggle
import com.king_grey.yozora.data.models.UserSettings
import com.king_grey.yozora.data.models.WatchedAt
import com.king_grey.yozora.ui.settings.components.Choices
import com.king_grey.yozora.ui.settings.components.LinkRow
import com.king_grey.yozora.ui.settings.components.PlainSwitchRow
import com.king_grey.yozora.ui.settings.components.RowDivider
import com.king_grey.yozora.ui.settings.components.SettingsGroup
import com.king_grey.yozora.ui.settings.components.ValueRow
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import com.king_grey.yozora.data.models.AudioLanguage
import com.king_grey.yozora.ui.components.YozoraFilterChip
import com.king_grey.yozora.ui.settings.components.SegmentRow

/** A named card of rows. */
@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = Yozora.colors.text,
            modifier = Modifier.padding(start = 4.dp, bottom = Space.Header).semantics { heading() },
        )
        SettingsGroup { content() }
    }
}

@Composable
internal fun PlaybackPage(
    settings: UserSettings,
    viewModel: SettingsViewModel,
    onOpenSubtitles: () -> Unit,
    onOpenControls: () -> Unit,
    choose: (Choices) -> Unit,
) {
    val mobile = stringResource(R.string.settings_quality_mobile)
    val same = stringResource(R.string.settings_quality_same)
    val qualities = DownloadQuality.entries.map { it.label }

    Group(stringResource(R.string.settings_streaming)) {
        SegmentRow(stringResource(R.string.settings_quality_wifi), qualities, settings.watchQuality.ordinal) {
            viewModel.setWatchQuality(DownloadQuality.entries[it])
        }
        RowDivider()
        ValueRow(mobile, settings.mobileQuality?.label ?: same, {
            // "Same as on Wi-Fi" comes first and is saved as nothing.
            val selected = settings.mobileQuality?.let { it.ordinal + 1 } ?: 0
            choose(Choices(mobile, listOf(same) + qualities, selected) { viewModel.setMobileQuality(DownloadQuality.entries.getOrNull(it - 1)) })
        })
        RowDivider()
        SegmentRow(stringResource(R.string.settings_audio), AudioLanguage.entries.map { it.label }, settings.audio.ordinal) {
            viewModel.setAudio(AudioLanguage.entries[it])
        }
    }

    Group(stringResource(R.string.settings_while_watching)) {
        PlainSwitchRow(stringResource(R.string.settings_autoplay), settings.isOn(Toggle.Autoplay)) { viewModel.setToggle(Toggle.Autoplay, it) }
        RowDivider()
        PlainSwitchRow(stringResource(R.string.settings_skip_intros), settings.isOn(Toggle.SkipIntros)) { viewModel.setToggle(Toggle.SkipIntros, it) }
        RowDivider()
        PlainSwitchRow(stringResource(R.string.player_pip), settings.isOn(Toggle.PictureInPicture), stringResource(R.string.settings_pip_note)) {
            viewModel.setToggle(Toggle.PictureInPicture, it)
        }
        RowDivider()
        SegmentRow(stringResource(R.string.settings_watched_at), WatchedAt.entries.map { it.label }, settings.watchedAt.ordinal) {
            viewModel.setWatchedAt(WatchedAt.entries[it])
        }
    }

    SettingsGroup {
        ValueRow(stringResource(R.string.settings_subtitles), settings.subtitles.label + " \u00B7 " + settings.subtitleSize.label, onOpenSubtitles)
        RowDivider()
        LinkRow(stringResource(R.string.settings_controls), onOpenControls, stringResource(R.string.settings_controls_note))
    }
}

/** How the player behaves under your fingers. */
@Composable
internal fun PlayerControlsPage(settings: UserSettings, viewModel: SettingsViewModel) {
    SettingsGroup {
        SegmentRow(stringResource(R.string.settings_speed), PlaybackSpeed.entries.map { it.label }, settings.speed.ordinal) {
            viewModel.setSpeed(PlaybackSpeed.entries[it])
        }
        RowDivider()
        SegmentRow(stringResource(R.string.player_picture_size), PictureFit.entries.map { it.label }, settings.pictureFit.ordinal) {
            viewModel.setPictureFit(PictureFit.entries[it])
        }
        RowDivider()
        SegmentRow(stringResource(R.string.settings_seek_step), SeekStep.entries.map { it.label }, settings.seekStep.ordinal) {
            viewModel.setSeekStep(SeekStep.entries[it])
        }
        RowDivider()
        PlainSwitchRow(stringResource(R.string.settings_hold_speed), settings.isOn(Toggle.HoldSpeed)) { viewModel.setToggle(Toggle.HoldSpeed, it) }
    }
}

@Composable
internal fun NotificationsPage(
    settings: UserSettings,
    viewModel: SettingsViewModel,
    setNotify: (Toggle, Boolean) -> Unit,
    onOpenAll: () -> Unit,
    choose: (Choices) -> Unit,
) {
    val quiet = stringResource(R.string.settings_quiet)
    val off = stringResource(R.string.settings_quiet_off)

    @Composable
    fun Notify(title: Int, toggle: Toggle) {
        PlainSwitchRow(stringResource(title), settings.isOn(toggle)) { setNotify(toggle, it) }
    }

    SettingsGroup {
        Notify(R.string.settings_new_episodes, Toggle.NewEpisodes)
        // Which lists "new episodes" follows, right under the switch it belongs to.
        if (settings.isOn(Toggle.NewEpisodes)) {
            Row(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    R.string.settings_shows_watching to Toggle.NotifyWatching,
                    R.string.settings_shows_rewatching to Toggle.NotifyRewatching,
                    R.string.settings_shows_planning to Toggle.NotifyPlanning,
                ).forEach { (label, toggle) ->
                    YozoraFilterChip(stringResource(label), settings.isOn(toggle), onClick = { setNotify(toggle, !settings.isOn(toggle)) })
                }
            }
        }
        RowDivider()
        Notify(R.string.settings_season_starts, Toggle.SeasonStarts)
        RowDivider()
        Notify(R.string.settings_reminders, Toggle.Reminders)
        RowDivider()
        Notify(R.string.settings_finished_downloads, Toggle.NotifyDownloads)
    }

    Group(stringResource(R.string.settings_timing)) {
        SegmentRow(stringResource(R.string.settings_check_every), CheckEvery.entries.map { it.label }, settings.checkEvery.ordinal) {
            viewModel.setCheckEvery(CheckEvery.entries[it])
        }
        RowDivider()
        // Off and the hours are one choice, so they are one row.
        val quietOn = settings.isOn(Toggle.QuietHours)
        ValueRow(quiet, if (quietOn) settings.quietRange.label else off, {
            val selected = if (quietOn) settings.quietRange.ordinal + 1 else 0
            choose(Choices(quiet, listOf(off) + QuietRange.entries.map { it.label }, selected) {
                viewModel.setToggle(Toggle.QuietHours, it > 0)
                QuietRange.entries.getOrNull(it - 1)?.let(viewModel::setQuietRange)
            })
        }, note = stringResource(R.string.settings_quiet_note))
    }

    SettingsGroup {
        LinkRow(stringResource(R.string.settings_all_notifications), onOpenAll)
    }
}

@Composable
internal fun ContentPage(settings: UserSettings, viewModel: SettingsViewModel) {
    Group(stringResource(R.string.settings_titles)) {
        SegmentRow(stringResource(R.string.settings_title_language), TitleLanguage.entries.map { it.label }, settings.titleLanguage.ordinal) {
            viewModel.setTitleLanguage(TitleLanguage.entries[it])
        }
        RowDivider()
        PlainSwitchRow(stringResource(R.string.settings_spoilers), settings.isOn(Toggle.HideSpoilers), stringResource(R.string.settings_spoilers_note)) {
            viewModel.setToggle(Toggle.HideSpoilers, it)
        }
        RowDivider()
        PlainSwitchRow(stringResource(R.string.settings_adult), settings.isOn(Toggle.Adult)) { viewModel.setToggle(Toggle.Adult, it) }
    }

    Group(stringResource(R.string.settings_comfort)) {
        PlainSwitchRow(stringResource(R.string.settings_reduce_motion), settings.reduceMotion, onChange = viewModel::setReduceMotion)
        RowDivider()
        PlainSwitchRow(stringResource(R.string.settings_vibrate), settings.isOn(Toggle.Vibrate)) { viewModel.setToggle(Toggle.Vibrate, it) }
    }
}
