package com.king_grey.yozora.ui.search

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.SearchFilters
import com.king_grey.yozora.data.models.SearchFormat
import com.king_grey.yozora.data.models.Season
import com.king_grey.yozora.ui.components.PillButton
import com.king_grey.yozora.ui.components.YozoraFilterChip
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import java.text.NumberFormat
import kotlinx.coroutines.delay

/** The design's name for a season: AniList's Fall is Autumn there. */
private fun Season.label(): String = if (this == Season.Fall) "Autumn" else name

/**
 * The Filters sheet. The choices are a draft until the main button applies them; its label counts what the draft finds
 * (asked after a short pause, so dragging the slider is one request, not one per year).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FiltersSheet(
    current: SearchFilters,
    count: suspend (SearchFilters) -> Int?,
    onApply: (SearchFilters) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Yozora.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember { mutableStateOf(current) }
    var found by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(draft) {
        delay(300)
        found = count(draft)
    }
    val first = SearchFilters.FirstYear
    val last = SearchFilters.LastYear
    val years = draft.years ?: (first..last)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = c.surface, contentColor = c.text) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(horizontal = Space.Page).padding(bottom = 16.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(stringResource(R.string.filters_title), style = MaterialTheme.typography.titleLarge, color = c.text)
                TextButton(onClick = { draft = SearchFilters(sort = draft.sort) }, enabled = draft.active) {
                    Text(stringResource(R.string.filters_reset), style = MaterialTheme.typography.labelLarge, color = if (draft.active) c.text else c.text2)
                }
            }

            Label(R.string.filters_genre)
            FlowRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SearchFilters.AllGenres.forEach { genre ->
                    val on = genre in draft.genres
                    YozoraFilterChip(genre, on, { draft = draft.copy(genres = if (on) draft.genres - genre else draft.genres + genre) })
                }
            }

            Label(R.string.filters_season)
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Season.entries.forEach { season ->
                    val on = draft.season == season
                    YozoraFilterChip(season.label(), on, { draft = draft.copy(season = if (on) null else season) })
                }
            }

            Label(R.string.filters_format)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                SearchFormat.entries.forEachIndexed { index, format ->
                    val on = draft.format == format
                    SegmentedButton(
                        selected = on,
                        // A second tap on the chosen one clears it: there is no separate "any" segment.
                        onClick = { draft = draft.copy(format = if (on) null else format) },
                        shape = SegmentedButtonDefaults.itemShape(index, SearchFormat.entries.size),
                        colors = SegmentedButtonDefaults.colors(
                            activeContainerColor = c.btn,
                            activeContentColor = c.onBtn,
                            inactiveContainerColor = c.surface2,
                            inactiveContentColor = c.text,
                            activeBorderColor = c.btn,
                            inactiveBorderColor = c.surface2,
                        ),
                        icon = {},
                        label = { Text(format.label, style = MaterialTheme.typography.labelLarge) },
                    )
                }
            }

            Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.filters_year), style = MaterialTheme.typography.bodySmall, color = c.text2)
                Text("${years.first} \u2013 ${years.last}", style = YozoraText.Mono.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium), color = c.text)
            }
            RangeSlider(
                value = years.first.toFloat()..years.last.toFloat(),
                onValueChange = { range ->
                    val low = range.start.toInt()
                    val high = range.endInclusive.toInt()
                    draft = draft.copy(years = if (low == first && high == last) null else low..high)
                },
                valueRange = first.toFloat()..last.toFloat(),
                steps = last - first - 1,
                colors = SliderDefaults.colors(
                    thumbColor = c.btn,
                    activeTrackColor = c.btn,
                    inactiveTrackColor = c.text.copy(alpha = 0.12f),
                    activeTickColor = androidx.compose.ui.graphics.Color.Transparent,
                    inactiveTickColor = androidx.compose.ui.graphics.Color.Transparent,
                ),
            )

            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillButton(
                    stringResource(R.string.filters_clear),
                    onClick = { onApply(SearchFilters(sort = draft.sort)) },
                    modifier = Modifier.weight(0.38f),
                )
                PillButton(
                    stringResource(R.string.filters_show_none),
                    onClick = { onApply(draft) },
                    modifier = Modifier.weight(1f),
                    filled = true,
                    labelContent = {
                        // The number changes under the label as the draft changes; it fades rather than jumps.
                        AnimatedContent(found, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "foundCount") { n ->
                            Text(
                                if (n == null) stringResource(R.string.filters_show_none) else stringResource(R.string.filters_show, NumberFormat.getIntegerInstance().format(n)),
                                style = MaterialTheme.typography.labelLarge,
                                color = c.onBtn,
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun Label(label: Int) {
    Text(stringResource(label), style = MaterialTheme.typography.bodySmall, color = Yozora.colors.text2, modifier = Modifier.padding(top = 18.dp))
}
