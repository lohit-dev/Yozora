package com.king_grey.yozora.ui.sources

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.PillButton
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.settings.components.FlatRow
import com.king_grey.yozora.ui.settings.components.SettingsTopBar
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraTheme

/**
 * Paste a link, see what is in it, then add it.
 * [preview] stays null until a check has found something; the Add button shows only then.
 */
@Composable
fun CatalogLinkScreen(
    url: String,
    preview: CatalogPreviewUi?,
    onUrlChange: (String) -> Unit,
    onCheck: () -> Unit,
    onAdd: () -> Unit,
    onBack: () -> Unit,
    busy: Boolean = false,
    installingPackage: String? = null,
    error: String? = null,
    alreadyAdded: Boolean = false,
    onInstall: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val focusManager = LocalFocusManager.current
    val check = {
        if (!busy) {
            focusManager.clearFocus()
            onCheck()
        }
    }
    Column(modifier.fillMaxSize().background(c.bg).imePadding()) {
        SettingsTopBar(stringResource(R.string.source_catalog), onBack)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val viewportHeight = maxHeight
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                Column(
                    Modifier.contentWidth().heightIn(min = viewportHeight).padding(horizontal = Space.Page, vertical = 8.dp),
                    verticalArrangement = if (preview == null) Arrangement.Center else Arrangement.Top,
                ) {
                    LinkField(url, onUrlChange, check, enabled = !busy)
                    PillButton(
                        stringResource(if (busy) R.string.catalog_checking else R.string.catalog_check),
                        check,
                        Modifier.padding(top = 12.dp),
                        filled = true,
                        height = 52.dp,
                        enabled = !busy,
                    )
                    if (busy) {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 20.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(Modifier.size(20.dp), color = c.btn, strokeWidth = 2.dp)
                            Text(
                                stringResource(if (preview == null) R.string.catalog_checking else R.string.catalog_adding_repository),
                                style = MaterialTheme.typography.bodySmall,
                                color = c.text2,
                                modifier = Modifier.padding(start = 10.dp),
                            )
                        }
                    }
                    error?.let { Text(it, color = c.err, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp)) }
                    if (preview != null) {
                        Found(preview, installingPackage, onInstall, Modifier.padding(top = 16.dp))
                        Label(stringResource(R.string.catalog_checks), Modifier.padding(top = 24.dp, bottom = 4.dp))
                        preview.checks.forEach { check ->
                            FlatRow(check.title, if (check.passed) R.drawable.ic_check else R.drawable.ic_close, note = check.note)
                        }
                    }
                }
            }
        }
        if (preview != null) {
            PillButton(
                stringResource(
                    when {
                        alreadyAdded -> R.string.catalog_repository_added
                        busy -> R.string.catalog_adding_repository
                        else -> R.string.catalog_add_repository
                    },
                ),
                { if (!busy) onAdd() },
                Modifier.navigationBarsPadding().contentWidth().padding(horizontal = Space.Page, vertical = 16.dp),
                filled = true,
                height = 48.dp,
                enabled = !busy && !alreadyAdded,
            )
        }
    }
}

@Composable
private fun LinkField(url: String, onUrlChange: (String) -> Unit, onCheck: () -> Unit, enabled: Boolean) {
    val c = Yozora.colors
    val field = rememberTextFieldState(url)
    val latestUrl by rememberUpdatedState(url)
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }
            .collect { newUrl ->
                if (newUrl != latestUrl) {
                    onUrlChange(newUrl)
                }
            }
    }
    Surface(
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(Corners.Control),
        color = c.surface,
        border = BorderStroke(1.dp, c.text.copy(alpha = 0.10f)),
    ) {
        Row(Modifier.padding(start = 16.dp, end = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_link), contentDescription = null, tint = c.text2, modifier = Modifier.size(20.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (field.text.isEmpty()) {
                    Text(stringResource(R.string.catalog_hint), style = MaterialTheme.typography.bodyMedium, color = c.text2, maxLines = 1)
                }
                BasicTextField(
                    state = field,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = enabled,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = c.text),
                    cursorBrush = SolidColor(c.text),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go, autoCorrectEnabled = false),
                    onKeyboardAction = { onCheck() },
                )
            }
            if (field.text.isNotEmpty() && enabled) {
                IconButton(onClick = {
                    field.setTextAndPlaceCursorAtEnd("")
                    onUrlChange("")
                }) {
                    Icon(painterResource(R.drawable.ic_close), stringResource(R.string.library_search_clear), tint = c.text2, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/** The catalog's name, size and first few posters. */
@Composable
private fun Found(
    preview: CatalogPreviewUi,
    installingPackage: String?,
    onInstall: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(Corners.Card)).background(c.surface).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(preview.name, style = MaterialTheme.typography.titleMedium, color = c.text)
                Text(
                    stringResource(R.string.catalog_extension_counts, preview.titleCount, preview.episodeCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = c.text2,
                )
            }
            StatusLine(SourceHealth.Working, stringResource(R.string.catalog_found))
        }
        if (preview.extensions.isNotEmpty()) {
            Text(
                stringResource(R.string.catalog_install_note),
                style = MaterialTheme.typography.bodySmall,
                color = c.text2,
                modifier = Modifier.padding(top = 12.dp),
            )
            Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                preview.extensions.forEach { extension ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                extension.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.text,
                                maxLines = 2,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                            Text(
                                "${extension.version} · ${extension.sources.joinToString().ifBlank { "No anime sources" }}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                color = c.text2,
                                maxLines = 2,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                        }
                        PillButton(
                            if (extension.installed) stringResource(R.string.catalog_installed)
                            else if (installingPackage == extension.packageName) stringResource(R.string.catalog_installing)
                            else stringResource(R.string.catalog_install),
                            onClick = { if (!extension.installed && installingPackage == null) onInstall(extension.packageName) },
                            modifier = Modifier.width(104.dp),
                            filled = !extension.installed,
                            height = 38.dp,
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, widthDp = 390, heightDp = 844)
@Composable
private fun CatalogLinkScreenPreview() {
    YozoraTheme {
        CatalogLinkScreen(
            url = "https://repo.example/anime/index.min.json",
            preview = CatalogPreviewUi(
                name = "Community anime sources",
                titleCount = 12,
                episodeCount = 486,
                posters = emptyList(),
                checks = listOf(
                    CatalogCheckUi("Repository index", "Loaded"),
                    CatalogCheckUi("Extensions", "12 available"),
                    CatalogCheckUi("Anime sources", "486 published"),
                ),
                extensions = listOf(
                    CatalogExtensionUi(
                        packageName = "example.anime.extension",
                        name = "Example English",
                        version = "1.4.0",
                        sources = listOf("Ocean Veil", "Bilibili TV"),
                        installed = false,
                    ),
                ),
            ),
            onUrlChange = {},
            onCheck = {},
            onAdd = {},
            onBack = {},
        )
    }
}
