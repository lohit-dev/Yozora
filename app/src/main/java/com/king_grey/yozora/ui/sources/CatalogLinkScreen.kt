package com.king_grey.yozora.ui.sources

import com.king_grey.yozora.ui.components.MotionIcon
import com.king_grey.yozora.ui.components.MotionIconButton
import com.king_grey.yozora.ui.components.fadeTop
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.PillButton
import com.king_grey.yozora.ui.components.contentWidth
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
    modifier: Modifier = Modifier,
    busy: Boolean = false,
    installingPackage: String? = null,
    error: String? = null,
    alreadyAdded: Boolean = false,
    onInstall: (String) -> Unit = {},
) {
    val sanitizedUrl = if (url.startsWith("{")) "" else url
    val c = Yozora.colors
    val focusManager = LocalFocusManager.current
    val check = {
        if (!busy) {
            focusManager.clearFocus()
            onCheck()
        }
    }
    Column(modifier.fillMaxSize().background(c.bg).imePadding()) {
        SettingsTopBar(stringResource(R.string.catalog_add_repository), onBack)
        var filter by rememberSaveable { mutableStateOf(AllExtensions) }
        val extensions = preview?.extensions.orEmpty().filter { it.passes(filter) }.distinctBy { it.packageName }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val viewportHeight = maxHeight
            val list = rememberLazyListState()
            LazyColumn(Modifier.contentWidth().fillMaxHeight().fadeTop(list), state = list) {
                item(key = "field") {
                    // Centred in the screen until there is something to list under it.
                    Column(
                        Modifier.fillMaxWidth()
                            .heightIn(min = if (preview == null) viewportHeight else 0.dp)
                            .padding(horizontal = Space.Page, vertical = 8.dp),
                        verticalArrangement = if (preview == null) Arrangement.Center else Arrangement.Top,
                    ) {
                        LinkField(sanitizedUrl, onUrlChange, check, enabled = !busy, found = preview != null)
                        // Once something is found the one button left is Add; the keyboard's Go still checks again.
                        if (preview == null) {
                            PillButton(
                                stringResource(if (busy) R.string.catalog_checking else R.string.catalog_check),
                                check,
                                Modifier.padding(top = 12.dp),
                                filled = true,
                                height = 52.dp,
                                enabled = !busy,
                            )
                        }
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
                        if (preview != null) Found(preview, Modifier.padding(top = 16.dp))
                    }
                }
                if (preview != null && preview.extensions.isNotEmpty()) {
                    item(key = "filters") { ExtensionFilters(preview.extensions, filter, { filter = it }, Modifier.padding(vertical = 4.dp)) }
                    items(extensions, key = { it.packageName }) { extension ->
                        ExtensionRow(
                            extension = extension,
                            installing = installingPackage == extension.packageName,
                            busy = installingPackage != null,
                            onInstall = { onInstall(extension.packageName) },
                        )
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
private fun LinkField(url: String, onUrlChange: (String) -> Unit, onCheck: () -> Unit, enabled: Boolean, found: Boolean) {
    val c = Yozora.colors
    val field = rememberTextFieldState(url)
    val latestUrl by rememberUpdatedState(url)
    // A checked link reads from its start: the host says more than the file name at the end.
    LaunchedEffect(field, found) {
        if (found && field.text.isNotEmpty()) field.edit { placeCursorBeforeCharAt(0) }
    }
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
            MotionIcon(R.drawable.ic_link, null, size = 20.dp, tint = c.text2)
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
                MotionIconButton(onClick = {
                    field.setTextAndPlaceCursorAtEnd("")
                    onUrlChange("")
                }) {
                    MotionIcon(R.drawable.ic_close, stringResource(R.string.library_search_clear), size = 20.dp, tint = c.text2)
                }
            }
        }
    }
}

/** The repository's name, that it loaded, and its size. */
@Composable
private fun Found(preview: CatalogPreviewUi, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(preview.name, style = MaterialTheme.typography.headlineSmall, color = c.text)
        StatusLine(SourceHealth.Working, stringResource(R.string.catalog_found_counts, preview.titleCount, preview.episodeCount))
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
