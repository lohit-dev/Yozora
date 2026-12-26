package com.king_grey.yozora.ui.sources

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.SurfaceIconButton
import com.king_grey.yozora.ui.components.YozoraSearchField
import com.king_grey.yozora.ui.components.clearFocusOnScroll
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.settings.components.Chevron
import com.king_grey.yozora.ui.settings.components.SettingsTopBar
import com.king_grey.yozora.ui.settings.components.YozoraSwitch
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraTheme

/**
 * Every source: the broken ones first, then the rest in the order they are tried.
 * [onMove] gets positions in [sources].
 */
@Composable
fun SourcesScreen(
    sources: List<SourceUi>,
    repositories: List<SourceRepositoryUi> = emptyList(),
    onBack: () -> Unit,
    onOpenSource: (String) -> Unit,
    onEnabledChange: (String, Boolean) -> Unit,
    onMove: (from: Int, to: Int) -> Unit,
    onAddCatalog: () -> Unit,
    onAddJellyfin: () -> Unit = {},
    onOpenRepository: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    var query by rememberSaveable { mutableStateOf("") }
    var adding by rememberSaveable { mutableStateOf(false) }

    val matching = sources.filter { it.name.contains(query.trim(), ignoreCase = true) }
    val failing = matching.filter { it.enabled && it.health == SourceHealth.Failing }
    val ordered = matching - failing.toSet()

    Column(modifier.fillMaxSize().background(c.bg)) {
        SettingsTopBar(stringResource(R.string.sources_title), onBack) {
            SurfaceIconButton(R.drawable.ic_plus, stringResource(R.string.sources_add), onClick = { adding = true })
        }
        Column(
            Modifier.weight(1f).fillMaxWidth()
                .clearFocusOnScroll(LocalFocusManager.current)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
        ) {
            Column(Modifier.contentWidth().padding(horizontal = Space.Page, vertical = 8.dp)) {
                YozoraSearchField(
                    query = query,
                    latest = { query },
                    onQueryChange = { query = it },
                    onSearch = {},
                    hint = stringResource(R.string.sources_search),
                    height = 48.dp,
                    autoFocus = false,
                )
                if (repositories.isNotEmpty()) {
                    Label(stringResource(R.string.sources_repositories), Modifier.padding(top = 24.dp, bottom = Space.Header))
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Corners.Card)).background(c.surface)) {
                        repositories.forEachIndexed { index, repository ->
                            Column(
                                Modifier.fillMaxWidth()
                                    .clickable { onOpenRepository(repository.indexUrl) }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                            ) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        repository.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = c.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Chevron()
                                }
                                Text(
                                    stringResource(R.string.sources_repository_counts, repository.extensionCount, repository.sourceCount),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.text2,
                                    modifier = Modifier.padding(top = 3.dp),
                                )
                                Text(
                                    repository.error ?: repository.indexUrl,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (repository.error == null) c.text2 else c.err,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 5.dp),
                                )
                            }
                            if (index < repositories.lastIndex) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = c.line)
                        }
                    }
                }
                if (sources.isEmpty()) {
                    Text(
                        stringResource(
                            if (repositories.isEmpty()) R.string.sources_empty
                            else R.string.sources_empty_install,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text2,
                        modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                    )
                }
                if (failing.isNotEmpty()) {
                    Label(stringResource(R.string.sources_attention), Modifier.padding(top = 24.dp, bottom = Space.Header))
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Corners.Card)).background(c.surface)) {
                        failing.forEach { source ->
                            SourceRow(source, onOpenSource, onEnabledChange)
                        }
                    }
                }
                if (ordered.isNotEmpty()) {
                    Label(stringResource(R.string.sources_order), Modifier.padding(top = 24.dp, bottom = Space.Header))
                    ReorderableSources(
                        shown = ordered,
                        // Dragging a filtered list would move rows past ones that are hidden.
                        draggable = query.isBlank(),
                        onMove = { from, to ->
                            onMove(sources.indexOf(ordered[from]), sources.indexOf(ordered[to]))
                        },
                        onOpenSource = onOpenSource,
                        onEnabledChange = onEnabledChange,
                    )
                    Text(
                        stringResource(R.string.sources_order_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = c.text2,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    )
                }
            }
        }
    }

    if (adding) {
        AddSourceSheet(
            onDismiss = { adding = false },
            onCatalog = {
                adding = false
                onAddCatalog()
            },
            onJellyfin = {
                adding = false
                onAddJellyfin()
            },
        )
    }
}

private val RowHeight = 73.dp

/** Rows of one height, so a drag only has to count how many rows it has passed. */
@Composable
private fun ReorderableSources(
    shown: List<SourceUi>,
    draggable: Boolean,
    onMove: (from: Int, to: Int) -> Unit,
    onOpenSource: (String) -> Unit,
    onEnabledChange: (String, Boolean) -> Unit,
) {
    val c = Yozora.colors
    var dragged by remember { mutableStateOf<String?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    val latest by rememberUpdatedState(shown)
    val move by rememberUpdatedState(onMove)

    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Corners.Card)).background(c.surface)) {
        shown.forEachIndexed { index, source ->
            key(source.id) {
                val lifted = dragged == source.id
                val up = stringResource(R.string.sources_move_up)
                val down = stringResource(R.string.sources_move_down)
                val label = stringResource(R.string.sources_reorder, source.name)
                val handle = Modifier
                    .semantics {
                        contentDescription = label
                        customActions = listOfNotNull(
                            if (index > 0) CustomAccessibilityAction(up) { move(index, index - 1); true } else null,
                            if (index < shown.lastIndex) CustomAccessibilityAction(down) { move(index, index + 1); true } else null,
                        )
                    }
                    .pointerInput(source.id) {
                        val row = RowHeight.toPx()
                        detectDragGestures(
                            onDragStart = {
                                dragged = source.id
                                offset = 0f
                            },
                            onDragEnd = { dragged = null },
                            onDragCancel = { dragged = null },
                        ) { change, amount ->
                            change.consume()
                            offset += amount.y
                            val at = latest.indexOfFirst { it.id == source.id }
                            val to = if (offset > row / 2) at + 1 else if (offset < -row / 2) at - 1 else at
                            if (to != at && to in latest.indices) {
                                move(at, to)
                                // The row now sits in the other slot, so the offset is measured from there.
                                offset -= (to - at) * row
                            }
                        }
                    }
                Column(
                    Modifier
                        .zIndex(if (lifted) 1f else 0f)
                        .graphicsLayer { translationY = if (lifted) offset else 0f }
                        .background(if (lifted) c.surface2 else c.surface),
                ) {
                    SourceRow(source, onOpenSource, onEnabledChange, handle = if (draggable) handle else null)
                    if (index < shown.lastIndex) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = c.line)
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, widthDp = 390, heightDp = 844)
@Composable
private fun SourcesScreenPreview() {
    YozoraTheme {
        SourcesScreen(
            sources = listOf(
                SourceUi(
                    id = "example.english|1",
                    name = "Ocean Veil",
                    kind = SourceKind.AnimeExtension,
                    enabled = true,
                    health = SourceHealth.Working,
                    note = "English · 1.4.0",
                    packageName = "example.english",
                    sourceKey = 1,
                ),
                SourceUi(
                    id = "example.english|2",
                    name = "Bilibili TV",
                    kind = SourceKind.AnimeExtension,
                    enabled = true,
                    health = SourceHealth.Working,
                    note = "English · 1.4.0",
                    packageName = "example.english",
                    sourceKey = 2,
                ),
            ),
            repositories = listOf(
                SourceRepositoryUi("Yuzono", "https://raw.githubusercontent.com/yuzono/anime-repo/repo/index.min.json", 267, 368, null),
            ),
            onBack = {},
            onOpenSource = {},
            onEnabledChange = { _, _ -> },
            onMove = { _, _ -> },
            onAddCatalog = {},
            onAddJellyfin = {},
            onOpenRepository = {},
        )
    }
}

@Composable
private fun SourceRow(
    source: SourceUi,
    onOpen: (String) -> Unit,
    onEnabledChange: (String, Boolean) -> Unit,
    handle: Modifier? = null,
) {
    val c = Yozora.colors
    Row(
        Modifier.fillMaxWidth().height(RowHeight - 1.dp).clickable { onOpen(source.id) }.padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (handle != null) {
            // Taller and wider than the two lines, so it is easy to grab.
            Icon(
                painterResource(R.drawable.ic_drag),
                contentDescription = null,
                tint = c.text2,
                modifier = handle.size(width = 24.dp, height = 48.dp).padding(horizontal = 2.dp, vertical = 14.dp),
            )
        }
        IconTile(source.kind.icon)
        Column(Modifier.weight(1f)) {
            Text(source.name, style = MaterialTheme.typography.bodyLarge, color = c.text, maxLines = 1)
            StatusLine(if (source.enabled) source.health else SourceHealth.Off, source.note)
        }
        YozoraSwitch(source.enabled, onChange = { onEnabledChange(source.id, it) })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSourceSheet(onDismiss: () -> Unit, onCatalog: () -> Unit, onJellyfin: () -> Unit) {
    val c = Yozora.colors
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = c.surface, contentColor = c.text) {
        Column(Modifier.padding(start = Space.Page, end = Space.Page, bottom = 16.dp)) {
            Text(stringResource(R.string.sources_add), style = MaterialTheme.typography.headlineMedium, color = c.text)
            Text(
                stringResource(R.string.sources_add_prompt),
                style = MaterialTheme.typography.bodyMedium,
                color = c.text2,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            Choice(R.drawable.ic_link, R.string.source_catalog, R.string.source_catalog_note, onCatalog)
            Choice(R.drawable.ic_server, R.string.source_jellyfin, R.string.source_jellyfin_note, onJellyfin)
        }
    }
}

@Composable
private fun Choice(@DrawableRes icon: Int, title: Int, note: Int, onClick: () -> Unit) {
    val c = Yozora.colors
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon)
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.bodyLarge, color = c.text)
            Text(stringResource(note), style = MaterialTheme.typography.bodySmall, color = c.text2)
        }
        Chevron()
    }
}
