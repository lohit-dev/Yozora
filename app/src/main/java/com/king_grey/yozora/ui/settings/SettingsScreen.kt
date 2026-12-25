package com.king_grey.yozora.ui.settings

import android.content.pm.PackageManager
import android.text.format.DateUtils
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import com.king_grey.yozora.ui.components.PillButton
import com.king_grey.yozora.ui.settings.components.Chevron
import com.king_grey.yozora.ui.settings.components.FlatRow
import com.king_grey.yozora.ui.settings.components.YozoraSwitch
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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

/**
 * Playback and download settings only mean something once there is a source that can play video.
 * Until then they are hidden; turn this on when one is added.
 */
private const val HasPlayableSource = false

/** Everything in one place: the account and its totals, then appearance, playback, downloads, notifications, accessibility and about. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    sourcesOn: Int,
    sourcesFailing: Int,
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
    val saved by settingsViewModel.settings.collectAsState()
    val settings = saved ?: UserSettings()
    val account by accountViewModel.account.collectAsState()
    val stats by accountViewModel.stats.collectAsState()
    val syncing by accountViewModel.syncing.collectAsState()
    val context = LocalContext.current
    val version = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        } catch (_: PackageManager.NameNotFoundException) {
            ""
        }
    }
    LaunchedEffect(account?.id) { if (account != null) accountViewModel.sync() }
    var managing by remember { mutableStateOf(false) }

    Column(modifier.fillMaxSize().background(c.bg)) {
        SettingsTopBar(stringResource(R.string.settings_title), onBack)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            Column(Modifier.contentWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                val user = account
                AccountCard(user, stats, onSignIn, onManage = { managing = true })

                SettingsSection(stringResource(R.string.settings_looks)) {
                    SettingsGroup {
                        AppearanceRows(
                            settings,
                            onThemeChange = settingsViewModel::setTheme,
                            onFontChange = settingsViewModel::setFont,
                            onNavStyleChange = settingsViewModel::setNavStyle,
                        )
                        RowDivider()
                        SettingRow(
                            stringResource(R.string.settings_poster_colors),
                            Modifier.toggleable(value = settings.posterColors, role = Role.Switch, onValueChange = settingsViewModel::setPosterColors),
                        ) { YozoraSwitch(settings.posterColors, onChange = null) }
                    }
                }

                SettingsSection(stringResource(R.string.settings_content)) {
                    Column {
                        FlatRow(
                            stringResource(R.string.sources_title), R.drawable.ic_server,
                            Modifier.clickable(onClick = onOpenSources),
                            note = if (sourcesFailing > 0) {
                                stringResource(R.string.sources_note_attention, sourcesOn, sourcesFailing)
                            } else {
                                stringResource(R.string.sources_note, sourcesOn)
                            },
                        ) {
                            if (sourcesFailing > 0) Box(Modifier.size(6.dp).clip(CircleShape).background(c.warn))
                            Chevron()
                        }
                        FlatRow(
                            stringResource(R.string.settings_audio), R.drawable.ic_audio,
                            Modifier.clickable(onClick = onOpenAudio),
                            note = settings.audio.label,
                        ) { Chevron() }
                    }
                }

                if (HasPlayableSource) {
                    SettingsSection(stringResource(R.string.settings_playback)) {
                        SettingsGroup {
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
                            LinkRow(stringResource(R.string.settings_subtitles), onOpenSubtitles, "English \u00B7 " + settings.subtitles.label, R.drawable.ic_subs)
                        }
                    }

                    SettingsSection(stringResource(R.string.settings_downloads)) {
                        SettingsGroup {
                            LinkRow(stringResource(R.string.settings_quality), onOpenDownloads, settings.downloadQuality.label, R.drawable.ic_download)
                            RowDivider(afterIcon = true)
                            SwitchRow(
                                stringResource(R.string.settings_wifi), stringResource(R.string.settings_wifi_note), R.drawable.ic_wifi,
                                settings.isOn(Toggle.WifiOnly),
                            ) { settingsViewModel.setToggle(Toggle.WifiOnly, it) }
                            RowDivider(afterIcon = true)
                            LinkRow(stringResource(R.string.settings_storage), onOpenDownloads, stringResource(R.string.settings_storage_open), R.drawable.ic_storage)
                        }
                    }
                }

                SettingsSection(stringResource(R.string.settings_notifications)) {
                    Column {
                        FlatRow(
                            stringResource(R.string.settings_new_episodes), R.drawable.ic_bell,
                            Modifier.toggleable(value = settings.isOn(Toggle.NewEpisodes), role = Role.Switch) { settingsViewModel.setToggle(Toggle.NewEpisodes, it) },
                            note = stringResource(R.string.settings_new_episodes_note),
                        ) { YozoraSwitch(settings.isOn(Toggle.NewEpisodes), onChange = null) }
                        FlatRow(
                            stringResource(R.string.settings_season_starts), R.drawable.ic_schedule,
                            Modifier.toggleable(value = settings.isOn(Toggle.SeasonStarts), role = Role.Switch) { settingsViewModel.setToggle(Toggle.SeasonStarts, it) },
                            note = stringResource(R.string.settings_season_starts_note),
                        ) { YozoraSwitch(settings.isOn(Toggle.SeasonStarts), onChange = null) }
                        FlatRow(
                            stringResource(R.string.settings_reminders), R.drawable.ic_star,
                            Modifier.toggleable(value = settings.isOn(Toggle.Reminders), role = Role.Switch) { settingsViewModel.setToggle(Toggle.Reminders, it) },
                            note = stringResource(R.string.settings_reminders_note),
                        ) { YozoraSwitch(settings.isOn(Toggle.Reminders), onChange = null) }
                        FlatRow(
                            stringResource(R.string.settings_all_notifications), R.drawable.ic_bell,
                            Modifier.clickable(onClick = onOpenNotifications),
                            note = stringResource(R.string.settings_all_notifications_note),
                        ) { Chevron() }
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
            }
        }
    }

    if (managing) {
        ModalBottomSheet(onDismissRequest = { managing = false }, containerColor = c.surface, contentColor = c.text) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton(
                    stringResource(if (syncing) R.string.settings_syncing else R.string.settings_sync_now),
                    onClick = { if (!syncing) accountViewModel.sync() },
                    filled = true,
                )
                PillButton(
                    stringResource(R.string.settings_sign_out),
                    onClick = {
                        managing = false
                        accountViewModel.signOut()
                    },
                )
            }
        }
    }
}

/** Who is signed in, with Manage for them and Sign in for everyone else. */
@Composable
private fun AccountCard(user: Account?, stats: AccountStats?, onSignIn: () -> Unit, onManage: () -> Unit) {
    val c = Yozora.colors
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = c.surface) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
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
            Surface(onClick = if (user != null) onManage else onSignIn, shape = CircleShape, color = c.surface2) {
                Text(
                    stringResource(if (user != null) R.string.settings_manage else R.string.settings_sign_in),
                    style = MaterialTheme.typography.labelMedium,
                    color = c.text,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                )
            }
        }
    }
}
