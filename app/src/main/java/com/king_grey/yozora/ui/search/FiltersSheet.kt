package com.king_grey.yozora.ui.search

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberRangeSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
import kotlinx.coroutines.delay
import java.text.NumberFormat
import kotlin.ranges.rangeTo
import kotlin.time.Duration.Companion.milliseconds

/** The design's name for a season: AniList's Fall is Autumn there. */
private fun Season.label(): String = if (this == Season.Fall) "Autumn" else name

/**
 * The Filters sheet. The choices are a draft until the main button applies them; its label counts what the draft finds
 * (asked after a short pause, so dragging the slider is one request, not one per year).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FiltersSheet(
    current: SearchFilters,
    count: suspend (SearchFilters) -> Int?,
    onApply: (SearchFilters) -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Yozora.colors
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Expanded)
    var moreGenres by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf(current) }
    var found by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(draft) {
        delay(300.milliseconds)
        found = count(draft)
    }
    val first = SearchFilters.FirstYear
    val last = SearchFilters.LastYear
    val years = draft.years ?: (first..last)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.surface,
        contentColor = c.text,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = { Box(Modifier.padding(top = 10.dp, bottom = 6.dp).size(width = 38.dp, height = 4.dp).clip(CircleShape).background(c.text.copy(alpha = 0.18f))) },
    ) {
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
            FlowRow(
                Modifier.padding(top = 10.dp).animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // The design shows seven; the rest are one tap away, and any chosen one is always shown.
                val shown = if (moreGenres) SearchFilters.AllGenres else SearchFilters.AllGenres.filter { it in SearchFilters.TopGenres || it in draft.genres }
                shown.forEach { genre ->
                    val on = genre in draft.genres
                    YozoraFilterChip(genre, on, { draft = draft.copy(genres = if (on) draft.genres - genre else draft.genres + genre) })
                }
                YozoraFilterChip(stringResource(if (moreGenres) R.string.filters_less else R.string.filters_more), false, { moreGenres = !moreGenres })
            }

            Label(R.string.filters_season)
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Season.entries.forEach { season ->
                    val on = draft.season == season
                    YozoraFilterChip(season.label(), on, { draft = draft.copy(season = if (on) null else season) })
                }
            }

            Label(R.string.filters_format)
            // The design's segmented control (a tray of surface2 with the chosen one lifted to the page colour), built from
            // Material 3 Expressive connected toggle buttons: the pressed one morphs its corners as it is chosen.
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(14.dp)).background(c.surface2).padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            ) {
                val formats = SearchFormat.entries
                formats.forEachIndexed { index, format ->
                    val on = draft.format == format
                    ToggleButton(
                        checked = on,
                        // A second tap on the chosen one clears it: there is no separate "any" segment.
                        onCheckedChange = { draft = draft.copy(format = if (on) null else format) },
                        modifier = Modifier.weight(1f).height(40.dp),
                        shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            formats.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        },
                        colors = ToggleButtonDefaults.colors(
                            containerColor = Color.Transparent,
                            contentColor = c.text2,
                            checkedContainerColor = c.bg,
                            checkedContentColor = c.text,
                        ),
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Text(format.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.filters_year), style = MaterialTheme.typography.bodySmall, color = c.text2)
                Text("${years.first} \u2013 ${years.last}", style = YozoraText.Mono.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium), color = c.text)
            }
            val rangeState = rememberRangeSliderState(
                startValue = years.first.toFloat(),
                endValue = years.last.toFloat(),
                steps = last - first - 1,
                trackRange = first.toFloat()..last.toFloat(),
            )
            RangeSlider(
                state = rangeState,
                onValueChange = { range ->
                    val low = range.start.toInt()
                    val high = range.endInclusive.toInt()
                    draft = draft.copy(years = if (low == first && high == last) null else low..high)
                },
                modifier = Modifier.padding(top = 4.dp),
                // The design's slider: a thin 4dp track and small round thumbs ringed in the sheet colour.
                startThumb = { YearThumb() },
                endThumb = { YearThumb() },
                track = { state ->
                    val lo = (state.startValue - first) / (last - first).toFloat()
                    val hi = (state.endValue - first) / (last - first).toFloat()
                    val idle = c.text.copy(alpha = 0.12f)
                    val active = c.btn
                    Box(
                        Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).drawBehind {
                            drawRect(idle)
                            drawRect(active, topLeft = Offset(size.width * lo, 0f), size = Size(size.width * (hi - lo), size.height))
                        },
                    )
                },
            )

            Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
private fun YearThumb() {
    val c = Yozora.colors
    Box(Modifier.size(20.dp).clip(CircleShape).background(c.surface).padding(3.dp).clip(CircleShape).background(c.btn))
}

@Composable
private fun Label(label: Int) {
    Text(stringResource(label), style = MaterialTheme.typography.bodySmall, color = Yozora.colors.text2, modifier = Modifier.padding(top = 18.dp))
}
