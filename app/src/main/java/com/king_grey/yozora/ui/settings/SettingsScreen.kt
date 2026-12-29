package com.king_grey.yozora.ui.settings

import com.king_grey.yozora.data.models.DownloadQuality
import com.king_grey.yozora.ui.components.SegmentedControl
import android.content.pm.PackageManager
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.Account
import com.king_grey.yozora.data.models.AccountStats
import com.king_grey.yozora.data.models.Toggle
import com.king_grey.yozora.data.models.UserSettings
import com.king_grey.yozora.ui.account.AccountViewModel
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.settings.components.AppearanceRows
import com.king_grey.yozora.ui.settings.components.LinkRow
import com.king_grey.yozora.ui.settings.components.RowDivider
import com.king_grey.yozora.ui.settings.components.SettingRow
import com.king_grey.yozora.ui.settings.components.SettingsGroup
import com.king_grey.yozora.ui.settings.components.SettingsSection
import com.king_grey.yozora.ui.settings.components.SettingsTopBar
import com.king_grey.yozora.ui.settings.components.SwitchRow
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.Corners
import java.util.Locale
import com.king_grey.yozora.ui.components.rememberAskToNotify

/** Autoplay, intro skipping and audio stay hidden until the player supports them; turn this on when it does. */
private const val HasPlayableSource = false

/** Everything in one place: the account and its totals, then appearance, playback, downloads, notifications, accessibility and about. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    sourcesOn: Int,
    sourcesFailing: Int,
    repositoriesCount: Int = 0,
    onOpenSources: () -> Unit,
    onSignIn: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier,
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    accountViewModel: AccountViewModel = hiltViewModel(),
) {
    val c = Yozora.colors
    val saved by settingsViewModel.settings.collectAsStateWithLifecycle()
    val settings = saved ?: UserSettings()
    val account by accountViewModel.account.collectAsStateWithLifecycle()
    val stats by accountViewModel.stats.collectAsStateWithLifecycle()
    val syncing by accountViewModel.syncing.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val askToNotify = rememberAskToNotify()
    fun setNotify(toggle: Toggle, on: Boolean) {
        if (on) askToNotify()
        settingsViewModel.setToggle(toggle, on)
    }
    val version = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        } catch (_: PackageManager.NameNotFoundException) {
            ""
        }
    }
    LaunchedEffect(account?.id) { if (account != null) accountViewModel.sync() }

    Column(modifier.fillMaxSize().background(c.bg)) {
        SettingsTopBar(stringResource(R.string.settings_title), onBack)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            Column(Modifier.contentWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                val user = account
                AccountCard(user, stats, syncing, onSignIn, accountViewModel::sync)
                if (user != null) StatsRow(stats)

                SettingsSection(stringResource(R.string.settings_looks)) {
                    SettingsGroup {
                        AppearanceRows(
                            settings,
                            onThemeChange = settingsViewModel::setTheme,
                            onFontChange = settingsViewModel::setFont,
                            onNavStyleChange = settingsViewModel::setNavStyle,
                        )
                        RowDivider(afterIcon = true)
                        SwitchRow(
                            stringResource(R.string.settings_poster_colors), note = null, R.drawable.ic_info,
                            settings.posterColors, settingsViewModel::setPosterColors,
                        )
                    }
                }

                SettingsSection(stringResource(R.string.settings_sources_section)) {
                    SettingsGroup {
                        LinkRow(
                            stringResource(R.string.sources_title),
                            onOpenSources,
                            if (sourcesFailing > 0) {
                                if (repositoriesCount > 0) {
                                    if (repositoriesCount == 1) {
                                        stringResource(R.string.sources_note_attention_repository, sourcesOn, sourcesFailing)
                                    } else {
                                        stringResource(R.string.sources_note_attention_repositories, sourcesOn, sourcesFailing, repositoriesCount)
                                    }
                                } else {
                                    stringResource(R.string.sources_note_attention, sourcesOn, sourcesFailing)
                                }
                            } else if (repositoriesCount > 0) {
                                if (repositoriesCount == 1) {
                                    stringResource(R.string.sources_note_repository, sourcesOn)
                                } else {
                                    stringResource(R.string.sources_note_repositories, sourcesOn, repositoriesCount)
                                }
                            } else {
                                stringResource(R.string.sources_note, sourcesOn)
                            },
                            R.drawable.ic_server,
                        )
                    }
                }

                SettingsSection(stringResource(R.string.settings_playback)) {
                    SettingsGroup {
                        // These need the player to act on them.
                        if (HasPlayableSource) {
                            SwitchRow(
                                stringResource(R.string.settings_autoplay), stringResource(R.string.settings_autoplay_note), R.drawable.ic_play,
                                settings.isOn(Toggle.Autoplay),
                            ) { settingsViewModel.setToggle(Toggle.Autoplay, it) }
                            RowDivider(afterIcon = true)
                            SwitchRow(
                                stringResource(R.string.settings_skip_intros), stringResource(R.string.settings_skip_intros_note), R.drawable.ic_skip,
                                settings.isOn(Toggle.SkipIntros),
                            ) { settingsViewModel.setToggle(Toggle.SkipIntros, it) }
                            RowDivider(afterIcon = true)
                            LinkRow(stringResource(R.string.settings_audio), onOpenAudio, settings.audio.label, R.drawable.ic_audio)
                            RowDivider(afterIcon = true)
                        }
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(stringResource(R.string.settings_watch_quality), style = MaterialTheme.typography.bodyLarge, color = c.text)
                            SegmentedControl(
                                labels = DownloadQuality.entries.map { it.label },
                                selected = settings.watchQuality.ordinal,
                                onSelect = { settingsViewModel.setWatchQuality(DownloadQuality.entries[it]) },
                            )
                        }
                        RowDivider()
                        LinkRow(stringResource(R.string.settings_subtitles), onOpenSubtitles, "English \u00B7 " + settings.subtitles.label, R.drawable.ic_subs)
                    }
                }

                SettingsSection(stringResource(R.string.settings_content)) {
                    SettingsGroup {
                        SwitchRow(
                            stringResource(R.string.settings_adult), stringResource(R.string.settings_adult_note), R.drawable.ic_eye,
                            settings.isOn(Toggle.Adult),
                        ) { settingsViewModel.setToggle(Toggle.Adult, it) }
                    }
                }

                SettingsSection(stringResource(R.string.settings_downloads)) {
                    SettingsGroup {
                        LinkRow(stringResource(R.string.download_settings), onOpenDownloads, settings.downloadQuality.label, R.drawable.ic_download)
                    }
                }

                SettingsSection(stringResource(R.string.settings_notifications)) {
                    SettingsGroup {
                        SwitchRow(
                            stringResource(R.string.settings_new_episodes), stringResource(R.string.settings_new_episodes_note), R.drawable.ic_bell,
                            settings.isOn(Toggle.NewEpisodes),
                        ) { setNotify(Toggle.NewEpisodes, it) }
                        RowDivider(afterIcon = true)
                        SwitchRow(
                            stringResource(R.string.settings_season_starts), stringResource(R.string.settings_season_starts_note), R.drawable.ic_schedule,
                            settings.isOn(Toggle.SeasonStarts),
                        ) { setNotify(Toggle.SeasonStarts, it) }
                        RowDivider(afterIcon = true)
                        SwitchRow(
                            stringResource(R.string.settings_reminders), stringResource(R.string.settings_reminders_note), R.drawable.ic_star,
                            settings.isOn(Toggle.Reminders),
                        ) { setNotify(Toggle.Reminders, it) }
                        RowDivider(afterIcon = true)
                        LinkRow(stringResource(R.string.settings_all_notifications), onOpenNotifications, stringResource(R.string.settings_all_notifications_note), R.drawable.ic_bell)
                    }
                }

                SettingsSection(stringResource(R.string.settings_accessibility)) {
                    SettingsGroup {
                        SwitchRow(
                            stringResource(R.string.settings_reduce_motion), stringResource(R.string.settings_reduce_motion_note), R.drawable.ic_speed,
                            settings.reduceMotion, settingsViewModel::setReduceMotion,
                        )
                    }
                }

                SettingsSection(stringResource(R.string.settings_about)) {
                    SettingsGroup {
                        SettingRow(
                            if (version.isEmpty()) stringResource(R.string.app_name) else stringResource(R.string.settings_version, version),
                            note = stringResource(R.string.settings_data_note),
                            icon = R.drawable.ic_info,
                        )
                        RowDivider(afterIcon = true)
                        LinkRow(stringResource(R.string.privacy_title), onOpenPrivacy, stringResource(R.string.privacy_note), R.drawable.ic_info)
                    }
                }

                if (user != null) {
                    Surface(
                        onClick = accountViewModel::signOut,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = CircleShape,
                        color = c.surface2,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.settings_sign_out), style = MaterialTheme.typography.labelLarge, color = c.err)
                        }
                    }
                }
            }
        }
    }
}

/** Who is signed in, with Sync for them and Sign in for everyone else. */
@Composable
private fun AccountCard(user: Account?, stats: AccountStats?, syncing: Boolean, onSignIn: () -> Unit, onSync: () -> Unit) {
    val c = Yozora.colors
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(Corners.Card), color = c.surface) {
        // TextButton brings 12 dp of its own, so 4 dp here lines its label up with the 16 dp on the left.
        Row(Modifier.padding(start = 16.dp, top = 16.dp, end = 4.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (user?.avatar != null) {
                Poster(url = user.avatar, radius = 26.dp, modifier = Modifier.size(52.dp))
            } else {
                Box(Modifier.size(52.dp).clip(CircleShape).background(c.surface2), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_profile), contentDescription = null, tint = c.text2, modifier = Modifier.size(24.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(user?.name ?: stringResource(R.string.settings_signed_out), style = MaterialTheme.typography.bodyLarge, color = c.text, maxLines = 1)
                val note = when {
                    user == null -> stringResource(R.string.settings_signed_out_note)
                    stats == null -> stringResource(R.string.settings_signed_in_note)
                    else -> stringResource(
                        R.string.settings_synced,
                        DateUtils.getRelativeTimeSpanString(stats.syncedAt.toEpochMilli(), System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS),
                    )
                }
                Text(note, style = MaterialTheme.typography.bodySmall, color = c.text2)
            }
            TextButton(onClick = if (user != null) onSync else onSignIn, enabled = !syncing) {
                Text(
                    stringResource(if (user == null) R.string.settings_sign_in else if (syncing) R.string.settings_syncing else R.string.settings_sync),
                    style = MaterialTheme.typography.labelLarge,
                    color = c.text,
                )
            }
        }
    }
}

/** Three totals side by side; a dash until AniList answers. */
@Composable
private fun StatsRow(stats: AccountStats?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Stat(stats?.watched?.toLong(), stringResource(R.string.settings_stat_watched), Modifier.weight(1f))
        Stat(stats?.completed?.toLong(), stringResource(R.string.settings_stat_completed), Modifier.weight(1f))
        Stat(stats?.hours, stringResource(R.string.settings_stat_hours), Modifier.weight(1f))
    }
}

@Composable
private fun Stat(value: Long?, label: String, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    Surface(modifier = modifier, shape = RoundedCornerShape(Corners.Card), color = c.surface) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(value?.let(::short) ?: "\u2013", style = MaterialTheme.typography.titleLarge, color = c.text)
            Text(label, style = MaterialTheme.typography.bodySmall, color = c.text2)
        }
    }
}

/** 214 stays 214; 3420 reads as 3.4k. */
private fun short(value: Long): String =
    if (value < 1000) value.toString() else String.format(Locale.US, "%.1fk", value / 1000.0)
