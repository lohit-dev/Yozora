package com.king_grey.yozora.ui.details.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.LibraryEntry
import com.king_grey.yozora.data.models.TitleDetails
import com.king_grey.yozora.data.models.TitleStatus
import com.king_grey.yozora.data.models.WatchStatus
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.YozoraFilterChip
import com.king_grey.yozora.ui.library.label
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText

/**
 * "Add to list" as Material's modal bottom sheet, kept short: the list it goes on as chips, how far the user has got and
 * a score from 1 to 10, so it opens at the height of its content instead of tall rows. There is no close button: it closes
 * when the sheet is swiped down or tapped outside, and by itself once AniList has taken a save or a removal (the caller
 * does that). [entry] is what AniList has now (null when the show is not on the list yet).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ListSheet(
    details: TitleDetails,
    entry: LibraryEntry?,
    saving: Boolean,
    failed: Boolean,
    onSave: (status: WatchStatus, progress: Int, score: Double?) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit,
) {
    val c = Yozora.colors
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var status by remember(entry) { mutableStateOf(entry?.status ?: details.defaultStatus()) }
    var progress by remember(entry) { mutableIntStateOf(entry?.progress ?: 0) }
    var score by remember(entry) { mutableStateOf(entry?.score?.toInt()?.takeIf { it in 1..10 }) }
    val episodes = details.episodes

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.surface,
        contentColor = c.text,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = Space.Page)
                .padding(bottom = 16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Poster(url = details.cover, radius = 8.dp, modifier = Modifier.size(width = 40.dp, height = 58.dp))
                Column(Modifier.weight(1f)) {
                    Text(details.title, style = MaterialTheme.typography.titleMedium, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.list_sheet_subtitle), style = MaterialTheme.typography.bodySmall, color = c.text2)
                }
            }

            FlowRow(
                modifier = Modifier.padding(top = 16.dp).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                WatchStatus.entries.forEach { option ->
                    YozoraFilterChip(
                        label = stringResource(option.label()),
                        selected = option == status,
                        onClick = {
                            status = option
                            // Completed means every episode: AniList does the same, so the number on screen is the number kept.
                            if (option == WatchStatus.Completed && episodes != null) progress = episodes
                            // A rewatch of a finished show starts over.
                            if (option == WatchStatus.Rewatching && progress == episodes) progress = 0
                        },
                    )
                }
            }

            Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.list_sheet_progress),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = c.text,
                    modifier = Modifier.weight(1f),
                )
                StepButton(label = "−", description = stringResource(R.string.list_sheet_less), enabled = progress > 0) { progress-- }
                Text(
                    text = if (episodes != null) "$progress / $episodes" else progress.toString(),
                    style = YozoraText.Mono.copy(fontSize = 16.sp),
                    color = c.text,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.widthIn(min = 84.dp),
                )
                StepButton(label = "+", description = stringResource(R.string.list_sheet_more), enabled = episodes == null || progress < episodes) { progress++ }
            }

            Text(
                stringResource(R.string.list_sheet_score),
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                color = c.text,
                modifier = Modifier.padding(top = 14.dp),
            )
            Row(Modifier.fillMaxWidth().padding(top = 8.dp).selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (value in 1..10) {
                    ScoreChip(value = value, selected = value == score, modifier = Modifier.weight(1f)) {
                        // Tapping the chosen score again takes it back, so a score can be removed.
                        score = if (score == value) null else value
                    }
                }
            }

            if (failed) {
                Text(stringResource(R.string.list_sheet_error), style = MaterialTheme.typography.bodySmall, color = c.err, modifier = Modifier.padding(top = 12.dp))
            }
            Row(Modifier.padding(top = 18.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (entry != null) {
                    TextButton(onClick = onRemove, enabled = !saving, modifier = Modifier.height(48.dp)) {
                        Text(stringResource(R.string.list_sheet_remove), style = MaterialTheme.typography.labelLarge, color = c.err)
                    }
                }
                Button(
                    onClick = { onSave(status, progress, score?.toDouble()) },
                    enabled = !saving,
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = c.btn, contentColor = c.onBtn),
                ) {
                    if (saving) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = c.onBtn, strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.list_sheet_save), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

/** A show that has not aired is planned; anything else a person adds is most likely one they are about to watch. */
private fun TitleDetails.defaultStatus(): WatchStatus =
    if (status == TitleStatus.NotYetReleased) WatchStatus.Planning else WatchStatus.Watching

@Composable
private fun StepButton(label: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    val c = Yozora.colors
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(36.dp).semantics { contentDescription = description },
        colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = c.surface2, contentColor = c.text),
    ) {
        Text(label, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun ScoreChip(value: Int, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = Yozora.colors
    Box(
        modifier
            .height(32.dp)
            .clip(CircleShape)
            .background(if (selected) c.btn else c.surface2)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            value.toString(),
            style = YozoraText.Mono.copy(fontSize = 13.sp),
            color = if (selected) c.onBtn else c.text,
        )
    }
}
