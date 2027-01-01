package com.king_grey.yozora.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.CheckEvery
import com.king_grey.yozora.data.models.DownloadQuality
import com.king_grey.yozora.data.models.PictureFit
import com.king_grey.yozora.data.models.PlaybackSpeed
import com.king_grey.yozora.data.models.QuietRange
import com.king_grey.yozora.data.models.SeekStep
import com.king_grey.yozora.data.models.SubtitleSize
import com.king_grey.yozora.data.models.SubtitleStyle
import com.king_grey.yozora.data.models.TitleLanguage
import com.king_grey.yozora.data.models.Toggle
import com.king_grey.yozora.data.models.UserSettings
import com.king_grey.yozora.data.models.WatchedAt
import com.king_grey.yozora.ui.settings.components.Choices
import com.king_grey.yozora.ui.settings.components.LinkRow
import com.king_grey.yozora.ui.settings.components.PlainSwitchRow
import com.king_grey.yozora.ui.settings.components.RowDivider
import com.king_grey.yozora.ui.settings.components.SettingRow
import com.king_grey.yozora.ui.settings.components.SettingsGroup
import com.king_grey.yozora.ui.settings.components.ValueRow
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora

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
    onOpenAudio: () -> Unit,
    onOpenSubtitles: () -> Unit,
    choose: (Choices) -> Unit,
) {
    val speed = stringResource(R.string.settings_speed)
    val fit = stringResource(R.string.player_picture_size)
    val seek = stringResource(R.string.settings_seek_step)
    val watchedAt = stringResource(R.string.settings_watched_at)
    val wifi = stringResource(R.string.settings_quality_wifi)
    val mobile = stringResource(R.string.settings_quality_mobile)
    val same = stringResource(R.string.settings_quality_same)

    Group(stringResource(R.string.settings_player)) {
        SettingRow(stringResource(R.string.settings_engine), note = stringResource(R.string.settings_engine_note)) {
            Text("ExoPlayer", style = MaterialTheme.typography.bodySmall, color = Yozora.colors.text2)
        }
        RowDivider()
        ValueRow(speed, settings.speed.label, {
            choose(Choices(speed, PlaybackSpeed.entries.map { it.label }, settings.speed.ordinal) { viewModel.setSpeed(PlaybackSpeed.entries[it]) })
        })
        RowDivider()
        ValueRow(fit, settings.pictureFit.label, {
            choose(Choices(fit, PictureFit.entries.map { it.label }, settings.pictureFit.ordinal) { viewModel.setPictureFit(PictureFit.entries[it]) })
        })
        RowDivider()
        ValueRow(seek, settings.seekStep.label, {
            choose(Choices(seek, SeekStep.entries.map { it.label }, settings.seekStep.ordinal) { viewModel.setSeekStep(SeekStep.entries[it]) })
        })
        RowDivider()
        PlainSwitchRow(stringResource(R.string.settings_hold_speed), settings.isOn(Toggle.HoldSpeed)) { viewModel.setToggle(Toggle.HoldSpeed, it) }
    }

    Group(stringResource(R.string.settings_episodes)) {
        PlainSwitchRow(stringResource(R.string.settings_autoplay), settings.isOn(Toggle.Autoplay)) { viewModel.setToggle(Toggle.Autoplay, it) }
        RowDivider()
        PlainSwitchRow(stringResource(R.string.settings_skip_intros), settings.isOn(Toggle.SkipIntros)) { viewModel.setToggle(Toggle.SkipIntros, it) }
        RowDivider()
        ValueRow(watchedAt, settings.watchedAt.label, {
            choose(Choices(watchedAt, WatchedAt.entries.map { it.label }, settings.watchedAt.ordinal) { viewModel.setWatchedAt(WatchedAt.entries[it]) })
        })
    }

    Group(stringResource(R.string.settings_picture_sound)) {
        val qualities = DownloadQuality.entries.map { it.label }
        ValueRow(wifi, settings.watchQuality.label, {
            choose(Choices(wifi, qualities, settings.watchQuality.ordinal) { viewModel.setWatchQuality(DownloadQuality.entries[it]) })
        })
        RowDivider()
        ValueRow(mobile, settings.mobileQuality?.label ?: same, {
            // "Same as on Wi-Fi" comes first and is saved as nothing.
            val selected = settings.mobileQuality?.let { it.ordinal + 1 } ?: 0
            choose(Choices(mobile, listOf(same) + qualities, selected) { viewModel.setMobileQuality(DownloadQuality.entries.getOrNull(it - 1)) })
        })
        RowDivider()
        ValueRow(stringResource(R.string.settings_audio), settings.audio.label, onOpenAudio)
        RowDivider()
        ValueRow(stringResource(R.string.settings_subtitles), settings.subtitles.label + " \u00B7 " + settings.subtitleSize.label, onOpenSubtitles)
    }

    Group(stringResource(R.string.settings_leaving)) {
        PlainSwitchRow(stringResource(R.string.player_pip), settings.isOn(Toggle.PictureInPicture), stringResource(R.string.settings_pip_note)) {
            viewModel.setToggle(Toggle.PictureInPicture, it)
        }
    }
}

@Composable
internal fun NotificationsPage(
    settings: UserSettings,
    viewModel: SettingsViewModel,
    setNotify: (Toggle, Boolean) -> Unit,
    onOpenAll: () -> Unit,
    notifications: NotificationsViewModel = hiltViewModel(),
    choose: (Choices) -> Unit,
) {
    // Collected so a test shows the newest real notice rather than a made-up one.
    val feed by notifications.feed.collectAsStateWithLifecycle()
    val check = stringResource(R.string.settings_check_every)
    val hours = stringResource(R.string.settings_quiet_range)
    val sample = stringResource(R.string.notifications_test_title)

    @Composable
    fun Notify(title: Int, toggle: Toggle) {
        PlainSwitchRow(stringResource(title), settings.isOn(toggle)) { setNotify(toggle, it) }
    }

    Group(stringResource(R.string.settings_tell_me)) {
        Notify(R.string.settings_new_episodes, Toggle.NewEpisodes)
        RowDivider()
        Notify(R.string.settings_season_starts, Toggle.SeasonStarts)
        RowDivider()
        Notify(R.string.settings_reminders, Toggle.Reminders)
        RowDivider()
        Notify(R.string.settings_finished_downloads, Toggle.NotifyDownloads)
    }

    Group(stringResource(R.string.settings_which_shows)) {
        Notify(R.string.settings_shows_watching, Toggle.NotifyWatching)
        RowDivider()
        Notify(R.string.settings_shows_rewatching, Toggle.NotifyRewatching)
        RowDivider()
        Notify(R.string.settings_shows_planning, Toggle.NotifyPlanning)
    }

    Group(stringResource(R.string.settings_when)) {
        ValueRow(check, settings.checkEvery.label, {
            choose(Choices(check, CheckEvery.entries.map { it.label }, settings.checkEvery.ordinal) { viewModel.setCheckEvery(CheckEvery.entries[it]) })
        })
        RowDivider()
        PlainSwitchRow(stringResource(R.string.settings_quiet), settings.isOn(Toggle.QuietHours), stringResource(R.string.settings_quiet_note)) {
            viewModel.setToggle(Toggle.QuietHours, it)
        }
        if (settings.isOn(Toggle.QuietHours)) {
            RowDivider()
            ValueRow(hours, settings.quietRange.label, {
                choose(Choices(hours, QuietRange.entries.map { it.label }, settings.quietRange.ordinal) { viewModel.setQuietRange(QuietRange.entries[it]) })
            })
        }
    }

    SettingsGroup {
        LinkRow(stringResource(R.string.settings_all_notifications), onOpenAll)
        RowDivider()
        LinkRow(stringResource(R.string.notifications_test), onClick = { notifications.sendTest(feed?.firstOrNull()?.title ?: sample) })
    }
}

@Composable
internal fun ContentPage(settings: UserSettings, viewModel: SettingsViewModel, choose: (Choices) -> Unit) {
    val language = stringResource(R.string.settings_title_language)
    val size = stringResource(R.string.settings_subtitle_size)
    val style = stringResource(R.string.settings_subtitle_style)

    Group(stringResource(R.string.settings_what_you_see)) {
        PlainSwitchRow(stringResource(R.string.settings_adult), settings.isOn(Toggle.Adult)) { viewModel.setToggle(Toggle.Adult, it) }
        RowDivider()
        ValueRow(language, settings.titleLanguage.label, {
            choose(Choices(language, TitleLanguage.entries.map { it.label }, settings.titleLanguage.ordinal) { viewModel.setTitleLanguage(TitleLanguage.entries[it]) })
        })
        RowDivider()
        PlainSwitchRow(stringResource(R.string.settings_spoilers), settings.isOn(Toggle.HideSpoilers), stringResource(R.string.settings_spoilers_note)) {
            viewModel.setToggle(Toggle.HideSpoilers, it)
        }
    }

    Group(stringResource(R.string.settings_motion_touch)) {
        PlainSwitchRow(stringResource(R.string.settings_reduce_motion), settings.reduceMotion, onChange = viewModel::setReduceMotion)
        RowDivider()
        PlainSwitchRow(stringResource(R.string.settings_vibrate), settings.isOn(Toggle.Vibrate)) { viewModel.setToggle(Toggle.Vibrate, it) }
    }

    Group(stringResource(R.string.settings_subtitles)) {
        ValueRow(size, settings.subtitleSize.label, {
            choose(Choices(size, SubtitleSize.entries.map { it.label }, settings.subtitleSize.ordinal) { viewModel.setSubtitleSize(SubtitleSize.entries[it]) })
        })
        RowDivider()
        ValueRow(style, settings.subtitles.label, {
            choose(Choices(style, SubtitleStyle.entries.map { it.label }, settings.subtitles.ordinal) { viewModel.setSubtitles(SubtitleStyle.entries[it]) })
        })
    }
}
