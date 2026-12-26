package com.king_grey.yozora.ui.sources

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.PillButton
import com.king_grey.yozora.ui.components.YozoraSearchField
import com.king_grey.yozora.ui.settings.components.SettingsTopBar
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraTheme

@Composable
fun CatalogInstallScreen(
    url: String,
    preview: CatalogPreviewUi?,
    loading: Boolean,
    installingPackage: String?,
    error: String?,
    onRefresh: () -> Unit,
    onInstall: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    var query by rememberSaveable(url) { mutableStateOf("") }
    val extensions = preview?.extensions.orEmpty().filter { it.name.contains(query.trim(), ignoreCase = true) }

    Column(modifier.fillMaxSize().background(c.bg)) {
        SettingsTopBar(preview?.name ?: stringResource(R.string.catalog_install_title), onBack)
        if (preview != null) {
            Column(Modifier.fillMaxWidth().padding(horizontal = Space.Page, vertical = 12.dp)) {
                RepositorySummary(preview, url)
                YozoraSearchField(
                    query = query,
                    latest = { query },
                    onQueryChange = { query = it },
                    onSearch = {},
                    hint = stringResource(R.string.catalog_search_extensions),
                    height = 48.dp,
                    autoFocus = false,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
            when {
                extensions.isNotEmpty() -> LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = Space.Page, end = Space.Page, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(extensions, key = { it.packageName }, contentType = { "extension" }) { extension ->
                        CatalogExtensionRow(
                            extension = extension,
                            installing = installingPackage == extension.packageName,
                            busy = installingPackage != null,
                            onInstall = { onInstall(extension.packageName) },
                        )
                    }
                }
                else -> Text(
                    stringResource(if (query.isBlank()) R.string.catalog_no_extensions else R.string.catalog_no_extension_matches),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.text2,
                    modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = Space.Page, vertical = 24.dp),
                )
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(horizontal = Space.Page),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (loading) CircularProgressIndicator(color = c.btn, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                Text(
                    error ?: stringResource(if (loading) R.string.catalog_checking else R.string.catalog_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (error == null) c.text2 else c.err,
                    modifier = Modifier.padding(top = 12.dp),
                )
                if (!loading) {
                    PillButton(stringResource(R.string.catalog_retry), onRefresh, Modifier.padding(top = 16.dp), filled = true)
                }
            }
        }
    }
}

@Composable
private fun RepositorySummary(preview: CatalogPreviewUi, url: String) {
    val c = Yozora.colors
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(Corners.Card)).background(c.surface).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            stringResource(R.string.catalog_extension_counts, preview.titleCount, preview.episodeCount),
            style = MaterialTheme.typography.bodyMedium,
            color = c.text,
        )
        Text(url, style = MaterialTheme.typography.bodySmall, color = c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun CatalogExtensionRow(
    extension: CatalogExtensionUi,
    installing: Boolean,
    busy: Boolean,
    onInstall: () -> Unit,
) {
    val c = Yozora.colors
    Surface(shape = RoundedCornerShape(Corners.Card), color = c.surface) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(extension.name, style = MaterialTheme.typography.bodyLarge, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "${extension.version} · ${extension.sources.joinToString().ifBlank { "No anime sources" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.text2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            PillButton(
                when {
                    extension.installed -> stringResource(R.string.catalog_installed)
                    installing -> stringResource(R.string.catalog_installing)
                    else -> stringResource(R.string.catalog_install)
                },
                onClick = onInstall,
                modifier = Modifier.width(104.dp),
                filled = !extension.installed,
                height = 40.dp,
                enabled = !extension.installed && !busy,
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, widthDp = 390, heightDp = 844)
@Composable
private fun CatalogInstallScreenPreview() {
    YozoraTheme {
        CatalogInstallScreen(
            url = "https://raw.githubusercontent.com/yuzono/anime-repo/repo/index.min.json",
            preview = CatalogPreviewUi(
                name = "Yuzono",
                titleCount = 267,
                episodeCount = 368,
                posters = emptyList(),
                checks = emptyList(),
                extensions = listOf(
                    CatalogExtensionUi("example.en", "Example English", "16.1", listOf("Ocean Veil", "Bilibili TV"), false),
                    CatalogExtensionUi("example.jp", "Example Japanese", "16.1", listOf("Japanese source"), true),
                ),
            ),
            loading = false,
            installingPackage = null,
            error = null,
            onRefresh = {},
            onInstall = {},
            onBack = {},
        )
    }
}
