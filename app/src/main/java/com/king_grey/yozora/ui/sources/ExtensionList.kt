package com.king_grey.yozora.ui.sources

import com.king_grey.yozora.ui.components.MotionIcon
import com.king_grey.yozora.ui.components.MotionIconButton
import com.king_grey.yozora.ui.components.fadeEdges
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.YozoraFilterChip
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Space
import coil3.compose.AsyncImage
import com.king_grey.yozora.ui.theme.Yozora
import java.util.Locale

/** A filter over a repository's extensions: everything, what is installed, or one language. */
// Not "all": that is the language code of multi-language extensions, and the two chips lit up together.
internal const val AllExtensions = "*"
internal const val InstalledExtensions = "installed"

private val PackageLanguage = Regex("\\.animeextension\\.([a-z]{2,3})\\.")

/** Extension packages carry their language: eu.kanade.tachiyomi.animeextension.en.name. */
internal val CatalogExtensionUi.language: String
    get() = PackageLanguage.find(packageName)?.groupValues?.get(1) ?: "all"

internal fun CatalogExtensionUi.passes(filter: String): Boolean = when (filter) {
    AllExtensions -> true
    InstalledExtensions -> installed
    else -> language == filter
}

@Composable
private fun languageLabel(code: String): String = if (code == "all") {
    stringResource(R.string.catalog_multi)
} else {
    Locale.forLanguageTag(code).displayLanguage.ifBlank { code }
}

@Composable
internal fun ExtensionFilters(extensions: List<CatalogExtensionUi>, selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    // Commonest languages first.
    val languages = extensions.groupingBy { it.language }.eachCount().entries.sortedByDescending { it.value }.map { it.key }
    val row = rememberLazyListState()
    LazyRow(
        state = row,
        modifier = modifier.fillMaxWidth().fadeEdges(row),
        contentPadding = PaddingValues(horizontal = Space.Page),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { YozoraFilterChip(stringResource(R.string.catalog_all), selected == AllExtensions, { onSelect(AllExtensions) }) }
        item { YozoraFilterChip(stringResource(R.string.catalog_installed), selected == InstalledExtensions, { onSelect(InstalledExtensions) }) }
        if (languages.isNotEmpty()) {
            item { LanguageChip(languages, selected, onSelect) }
        }
    }
}

/** Every language behind one chip, so a long list of them does not push the row off the screen. */
@Composable
private fun LanguageChip(languages: List<String>, selected: String, onSelect: (String) -> Unit) {
    val c = Yozora.colors
    var open by remember { mutableStateOf(false) }
    val chosen = selected.takeIf { it in languages }
    val label = if (chosen != null) languageLabel(chosen) else stringResource(R.string.catalog_language)
    Box {
        YozoraFilterChip("$label \u25BE", chosen != null, { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = c.surface2) {
            languages.forEach { code ->
                DropdownMenuItem(
                    text = { Text(languageLabel(code), style = MaterialTheme.typography.bodyMedium, color = c.text) },
                    trailingIcon = if (code == selected) {
                        { MotionIcon(R.drawable.ic_check, null, size = 18.dp, tint = c.text) }
                    } else {
                        null
                    },
                    onClick = {
                        open = false
                        onSelect(code)
                    },
                )
            }
        }
    }
}

/** One extension on one line: install is an icon, then a spinner, then a tick. */
@Composable
internal fun ExtensionRow(extension: CatalogExtensionUi, installing: Boolean, busy: Boolean, onInstall: () -> Unit) {
    val c = Yozora.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = Space.Page, end = 8.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(Corners.Control)).background(c.surface2), contentAlignment = Alignment.Center) {
            if (!extension.iconUrl.isNullOrBlank()) {
                AsyncImage(
                    model = extension.iconUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize().clip(RoundedCornerShape(Corners.Control)),
                )
            } else {
                Text(extension.name.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, color = c.text)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(extension.name, style = MaterialTheme.typography.bodyLarge, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            // One name repeated for every language says nothing, so only different source names are listed.
            val names = extension.sources.distinct().filter { it != extension.name }
            val detail = listOf(languageLabel(extension.language), extension.version) + names.take(2)
            Text(
                detail.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = c.text2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            when {
                extension.installed -> MotionIcon(R.drawable.ic_check, stringResource(R.string.catalog_installed), size = 22.dp, tint = c.ok)

                installing -> CircularProgressIndicator(Modifier.size(22.dp), color = c.btn, strokeWidth = 2.dp)

                else -> {
                    Box(Modifier.size(40.dp).clip(CircleShape).background(c.surface2))
                    MotionIconButton(onClick = onInstall, enabled = !busy) {
                        MotionIcon(R.drawable.ic_download, stringResource(R.string.catalog_install_named, extension.name), size = 20.dp, tint = if (busy) c.text2 else c.text)
                    }
                }
            }
        }
    }
}
