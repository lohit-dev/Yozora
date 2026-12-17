package com.king_grey.yozora.ui.settings

import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.account.AccountViewModel
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.settings.components.SettingsSection
import com.king_grey.yozora.ui.theme.Yozora

/** The hub: account, how the app looks, how the details page behaves, and what the app is. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenAppearance: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    settingsViewModel: SettingsViewModel = hiltViewModel(),
    accountViewModel: AccountViewModel = hiltViewModel(),
) {
    val c = Yozora.colors
    val settings by settingsViewModel.settings.collectAsState()
    val account by accountViewModel.account.collectAsState()
    val context = LocalContext.current
    val version = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        } catch (_: PackageManager.NameNotFoundException) {
            ""
        }
    }
    Column(modifier.fillMaxSize().background(c.bg).statusBarsPadding()) {
        Box(Modifier.contentWidth()) {
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(painterResource(R.drawable.ic_back), contentDescription = stringResource(R.string.back), tint = c.text, modifier = Modifier.size(24.dp))
                }
                Text(
                    stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = c.text,
                    modifier = Modifier.padding(start = 4.dp).semantics { heading() },
                )
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            Column(Modifier.contentWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(28.dp)) {
                SettingsSection(stringResource(R.string.settings_account)) {
                    val user = account
                    Card {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (user?.avatar != null) {
                                Poster(url = user.avatar, radius = 22.dp, modifier = Modifier.size(44.dp))
                            } else {
                                Box(Modifier.size(44.dp).clip(CircleShape).background(c.surface2), contentAlignment = Alignment.Center) {
                                    Icon(painterResource(R.drawable.ic_profile), contentDescription = null, tint = c.text2, modifier = Modifier.size(22.dp))
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    user?.name ?: stringResource(R.string.settings_signed_out),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = c.text,
                                    maxLines = 1,
                                )
                                Text(
                                    stringResource(if (user != null) R.string.settings_signed_in_note else R.string.settings_signed_out_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.text2,
                                )
                            }
                            TextButton(onClick = if (user != null) accountViewModel::signOut else onSignIn) {
                                Text(
                                    stringResource(if (user != null) R.string.settings_sign_out else R.string.settings_sign_in),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = c.text,
                                )
                            }
                        }
                    }
                }
                SettingsSection(stringResource(R.string.settings_looks)) {
                    Card(onClick = onOpenAppearance) {
                        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(R.drawable.ic_theme), contentDescription = null, tint = c.text, modifier = Modifier.size(22.dp))
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.appearance_title), style = MaterialTheme.typography.bodyLarge, color = c.text)
                                Text(stringResource(R.string.settings_appearance_note), style = MaterialTheme.typography.bodySmall, color = c.text2)
                            }
                            Icon(painterResource(R.drawable.ic_next), contentDescription = null, tint = c.text2, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                SettingsSection(stringResource(R.string.settings_details)) {
                    val on = settings?.posterColors ?: true
                    Card(onClick = { settingsViewModel.setPosterColors(!on) }) {
                        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.settings_poster_colors), style = MaterialTheme.typography.bodyLarge, color = c.text)
                                Text(stringResource(R.string.settings_poster_colors_note), style = MaterialTheme.typography.bodySmall, color = c.text2)
                            }
                            Switch(
                                checked = on,
                                onCheckedChange = settingsViewModel::setPosterColors,
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = c.btn,
                                    checkedThumbColor = c.onBtn,
                                    uncheckedTrackColor = c.surface2,
                                    uncheckedThumbColor = c.text2,
                                    uncheckedBorderColor = c.surface2,
                                ),
                            )
                        }
                    }
                }
                SettingsSection(stringResource(R.string.settings_about)) {
                    Card {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                if (version.isEmpty()) stringResource(R.string.app_name) else stringResource(R.string.settings_version, version),
                                style = MaterialTheme.typography.bodyLarge,
                                color = c.text,
                            )
                            Text(stringResource(R.string.settings_data_note), style = MaterialTheme.typography.bodySmall, color = c.text2)
                        }
                    }
                }
            }
        }
    }
}

/** A 16 dp card in the surface colour; clickable when given an action. */
@Composable
private fun Card(onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val c = Yozora.colors
    if (onClick != null) {
        Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = c.surface, content = content)
    } else {
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = c.surface, content = content)
    }
}
