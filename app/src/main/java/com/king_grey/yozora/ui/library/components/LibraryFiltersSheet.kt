package com.king_grey.yozora.ui.library.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.FilterYears
import com.king_grey.yozora.data.models.Genre
import com.king_grey.yozora.data.models.LibraryEntry
import com.king_grey.yozora.data.models.LibraryFilters
import com.king_grey.yozora.data.models.MediaFormat
import com.king_grey.yozora.data.models.Season
import com.king_grey.yozora.ui.components.YozoraFilterChip
import com.king_grey.yozora.ui.library.label
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * The filters sheet from the design, built from Material 3 parts: a modal bottom sheet, filter chips,
 * a segmented button row and a range slider. Edits are a draft; "Show N results" applies it and
 * swiping the sheet away throws it out. [candidates] is what the list would draw, so the button can
 * promise an exact count as the draft changes.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LibraryFiltersSheet(
    filters: LibraryFilters,
    candidates: List<LibraryEntry>,
    onApply: (LibraryFilters) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Yozora.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf(filters) }
    val resultCount = remember(draft, candidates) { candidates.count(draft::matches) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.filters_title), style = MaterialTheme.typography.headlineMedium, color = c.text)
                TextButton(onClick = { draft = LibraryFilters() }, enabled = draft.isActive) {
                    Text(stringResource(R.string.filters_reset_all), color = if (draft.isActive) c.text else c.text2)
                }
            }

            SectionLabel(R.string.filters_genre)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Genre.entries.forEach { genre ->
                    YozoraFilterChip(
                        label = stringResource(genre.label()),
                        selected = genre in draft.genres,
                        onClick = { draft = draft.copy(genres = draft.genres.toggle(genre)) },
                    )
                }
            }

            SectionLabel(R.string.filters_season)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Season.entries.forEach { season ->
                    YozoraFilterChip(
                        label = stringResource(season.label()),
                        selected = season in draft.seasons,
                        onClick = { draft = draft.copy(seasons = draft.seasons.toggle(season)) },
                    )
                }
            }

            SectionLabel(R.string.filters_format)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                MediaFormat.entries.forEachIndexed { index, format ->
                    SegmentedButton(
                        selected = draft.format == format,
                        // Tapping the chosen format again clears it.
                        onClick = { draft = draft.copy(format = if (draft.format == format) null else format) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = MediaFormat.entries.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = c.btn,
                            activeContentColor = c.onBtn,
                            activeBorderColor = c.btn,
                            inactiveContainerColor = c.surface2,
                            inactiveContentColor = c.text,
                            inactiveBorderColor = c.line,
                        ),
                        label = { Text(stringResource(format.label())) },
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 22.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.filters_year), style = MaterialTheme.typography.labelMedium, color = c.text2)
                Text(
                    text = stringResource(R.string.filters_years_range, draft.years.first, draft.years.last),
                    style = YozoraText.Mono.copy(fontSize = 13.sp),
                    color = c.text,
                )
            }
            RangeSlider(
                value = draft.years.first.toFloat()..draft.years.last.toFloat(),
                onValueChange = { range ->
                    draft = draft.copy(years = range.start.roundToInt()..range.endInclusive.roundToInt())
                },
                valueRange = FilterYears.first.toFloat()..FilterYears.last.toFloat(),
                steps = FilterYears.last - FilterYears.first - 1,
                colors = SliderDefaults.colors(
                    thumbColor = c.btn,
                    activeTrackColor = c.btn,
                    inactiveTrackColor = c.surface2,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent,
                ),
            )

            Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(
                    onClick = { draft = LibraryFilters() },
                    modifier = Modifier.width(112.dp).height(52.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = c.surface2, contentColor = c.text),
                ) {
                    Text(stringResource(R.string.filters_clear))
                }
                Button(
                    onClick = {
                        onApply(draft)
                        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
                    },
                    modifier = Modifier.weight(1f).height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = c.btn, contentColor = c.onBtn),
                ) {
                    Text(pluralStringResource(R.plurals.filters_show_results, resultCount, resultCount))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SectionLabel(@StringRes text: Int) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.labelMedium,
        color = Yozora.colors.text2,
        modifier = Modifier.padding(top = 22.dp, bottom = 10.dp),
    )
}

private fun <T> Set<T>.toggle(item: T): Set<T> = if (item in this) this - item else this + item
