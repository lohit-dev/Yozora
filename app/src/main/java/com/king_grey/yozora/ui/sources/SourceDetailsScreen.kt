package com.king_grey.yozora.ui.sources

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.king_grey.yozora.data.models.DownloadQuality
import com.king_grey.yozora.ui.components.SegmentedControl
import com.king_grey.yozora.ui.settings.SettingsViewModel
import com.king_grey.yozora.ui.settings.components.PageCaption
import com.king_grey.yozora.ui.components.PillButton
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.SurfaceIconButton
import com.king_grey.yozora.ui.components.YozoraSearchField
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.settings.components.Chevron
import com.king_grey.yozora.ui.settings.components.FlatRow
import com.king_grey.yozora.ui.settings.components.SettingsTopBar
import com.king_grey.yozora.ui.settings.components.YozoraSwitch
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.components.YozoraMenu
import com.king_grey.yozora.ui.components.YozoraMenuItem

/** One source: whether it works, what it holds, and the things you can do with it. */
@Composable
fun SourceDetailsScreen(
    source: SourceUi,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onOpenTitles: () -> Unit,
    onOpenShow: (String) -> Unit,
    onRemove: () -> Unit,
    searchQuery: String,
    searchLoading: Boolean,
    searchError: String?,
    onSearchQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    settingsViewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val c = Yozora.colors
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    val copy = {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(source.name, source.address.orEmpty()))
    }

    Column(modifier.fillMaxSize().background(c.bg)) {
        SettingsTopBar(source.name, onBack) {
            Box {
                SurfaceIconButton(R.drawable.ic_more, stringResource(R.string.library_more), onClick = { menu = true })
                YozoraMenu(menu, onDismiss = { menu = false }) {
                    YozoraMenuItem(
                        stringResource(R.string.source_refresh),
                        onClick = {
                            menu = false
                            onRefresh()
                        },
                        icon = R.drawable.ic_retry,
                    )
                    YozoraMenuItem(
                        stringResource(R.string.source_remove),
                        onClick = {
                            menu = false
                            onRemove()
                        },
                        icon = R.drawable.ic_trash,
                        destructive = true,
                    )
                }
            }
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            Column(Modifier.contentWidth().padding(vertical = 8.dp)) {
                Column(Modifier.padding(horizontal = Space.Page)) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(Corners.Card)).background(c.surface).padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SourceIconTile(source, size = 56)
                        Column {
                            Text(kindName(), style = MaterialTheme.typography.bodyLarge, color = c.text)
                            StatusLine(if (source.enabled) source.health else SourceHealth.Off, source.detailNote, Modifier.padding(top = 4.dp))
                        }
                    }
                    Row(Modifier.padding(top = 12.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(
                            stringResource(R.string.source_refresh), onRefresh, Modifier.weight(1f),
                            filled = true, leadingIcon = R.drawable.ic_retry, height = 48.dp,
                        )
                        if (source.address != null) {
                            PillButton(
                                stringResource(R.string.source_copy), copy, Modifier.weight(1f),
                                leadingIcon = R.drawable.ic_share, height = 48.dp,
                            )
                        }
                    }
                    if (source.address != null) {
                        FlatRow(
                            stringResource(R.string.source_address),
                            R.drawable.ic_link,
                            note = source.address,
                            noteMaxLines = 2,
                            noteOverflow = TextOverflow.Ellipsis,
                        )
                    }
                    FlatRow(
                        stringResource(R.string.source_titles), R.drawable.ic_film,
                        Modifier.clickable(onClick = onOpenTitles),
                        note = stringResource(R.string.source_counts, source.titleCount, source.episodeCount),
                    ) { Chevron() }
                    YozoraSearchField(
                        query = searchQuery,
                        latest = { searchQuery },
                        onQueryChange = onSearchQueryChange,
                        onSearch = onSearch,
                        hint = stringResource(R.string.source_search_titles),
                        height = 48.dp,
                        autoFocus = false,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    if (searchLoading) CircularProgressIndicator(Modifier.padding(top = 12.dp), color = c.btn)
                    searchError?.let {
                        Text(it, color = c.err, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
                    }
                    // This source's own pick, in place of the one in Settings.
                    listOf(true, false).forEach { watching ->
                        val own = (if (watching) settings?.sourceWatchQuality else settings?.sourceDownloadQuality)?.get(source.id)
                        PageCaption(stringResource(if (watching) R.string.quality_watching else R.string.quality_download))
                        SegmentedControl(
                            labels = listOf(stringResource(R.string.quality_default)) + DownloadQuality.entries.map { "${it.height}p" },
                            selected = own?.let { it.ordinal + 1 } ?: 0,
                            onSelect = { settingsViewModel.setSourceQuality(source.id, watching, DownloadQuality.entries.getOrNull(it - 1)) },
                        )
                    }
                    FlatRow(
                        stringResource(R.string.source_use), R.drawable.ic_check,
                        Modifier.toggleable(value = source.enabled, role = Role.Switch, onValueChange = onEnabledChange),
                        note = stringResource(R.string.source_use_note),
                    ) { YozoraSwitch(source.enabled, onChange = null) }
                }

                if (source.shows.isNotEmpty()) {
                    Label(
                        stringResource(R.string.source_on_this),
                        Modifier.padding(start = Space.Page, top = 24.dp, bottom = Space.Header),
                    )
                    LazyRow(
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = Space.Page),
                        horizontalArrangement = Arrangement.spacedBy(Space.Gap),
                    ) {
                    items(source.shows, key = { it.id }, contentType = { "show" }) { show ->
                            Column(Modifier.fillParentMaxWidth(0.31f).clip(RoundedCornerShape(Corners.Poster)).clickable { onOpenShow(show.id) }) {
                                Poster(url = show.poster, radius = 14.dp, modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f))
                                Text(
                                    show.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = c.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                                Text(stringResource(R.string.source_episodes, show.episodeCount), style = MaterialTheme.typography.bodySmall, color = c.text2)
                            }
                        }
                    }
                }

                PillButton(
                    label = stringResource(R.string.source_remove),
                    onClick = onRemove,
                    modifier = Modifier.padding(horizontal = Space.Page).padding(top = 24.dp, bottom = 8.dp),
                    height = 48.dp,
                    labelContent = { Text(stringResource(R.string.source_remove), style = MaterialTheme.typography.labelLarge, color = c.err) },
                )
            }
        }
    }
}

@Composable
private fun kindName(): String = stringResource(R.string.source_extension)
