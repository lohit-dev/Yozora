package com.king_grey.yozora.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.SubtitleSize
import com.king_grey.yozora.data.models.SubtitleStyle
import com.king_grey.yozora.data.models.Toggle
import com.king_grey.yozora.data.models.UserSettings
import com.king_grey.yozora.ui.components.SegmentedControl
import com.king_grey.yozora.ui.components.YozoraFilterChip
import com.king_grey.yozora.ui.settings.components.SettingsPage
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.graphics.Brush
import com.king_grey.yozora.ui.settings.components.FlatRow
import com.king_grey.yozora.ui.settings.components.FlatSwitchRow
import com.king_grey.yozora.ui.settings.components.PageCaption
import com.king_grey.yozora.ui.theme.YozoraFonts

/** How subtitles look, with a live preview. */
@Composable
fun SubtitlesScreen(onBack: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val saved by viewModel.settings.collectAsStateWithLifecycle()
    val settings = saved ?: UserSettings()
    SettingsPage(stringResource(R.string.subtitles_title), onBack, roundBack = true) {
        // One child, so the page's own spacing does not add to the captions'.
        Column {
            Preview(settings)
            PageCaption(stringResource(R.string.subtitles_size))
            SegmentedControl(
                labels = SubtitleSize.entries.map { it.label },
                selected = settings.subtitleSize.ordinal,
                onSelect = { viewModel.setSubtitleSize(SubtitleSize.entries[it]) },
            )
            PageCaption(stringResource(R.string.subtitles_style))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SubtitleStyle.entries.forEach { style ->
                    YozoraFilterChip(style.label, style == settings.subtitles, onClick = { viewModel.setSubtitles(style) })
                }
            }
            PageCaption(stringResource(R.string.subtitles_position))
            SegmentedControl(
                labels = listOf(stringResource(R.string.subtitles_bottom), stringResource(R.string.subtitles_raised)),
                selected = if (settings.isOn(Toggle.SubtitleRaised)) 1 else 0,
                onSelect = { viewModel.setToggle(Toggle.SubtitleRaised, it == 1) },
            )
            Column(Modifier.padding(top = 14.dp)) {
                FlatSwitchRow(
                    stringResource(R.string.subtitles_box), stringResource(R.string.subtitles_box_note), R.drawable.ic_subs,
                    settings.isOn(Toggle.SubtitleBox),
                ) { viewModel.setToggle(Toggle.SubtitleBox, it) }
                FlatRow(stringResource(R.string.subtitles_language), R.drawable.ic_audio, note = stringResource(R.string.subtitles_english))
                FlatSwitchRow(
                    stringResource(R.string.subtitles_always), stringResource(R.string.subtitles_always_note), R.drawable.ic_subs,
                    settings.isOn(Toggle.SubtitlesAlways),
                ) { viewModel.setToggle(Toggle.SubtitlesAlways, it) }
            }
        }
    }
}

/** White text over artwork in the chosen size, style and position. Video colours, so not from the theme. */
@Composable
private fun Preview(settings: UserSettings) {
    val line = stringResource(R.string.subtitles_sample)
    val base = MaterialTheme.typography.bodyLarge.copy(
        // The player's subtitle face, so the preview is what plays.
        fontFamily = YozoraFonts.TrebuchetMs,
        fontWeight = FontWeight.Bold,
        fontSize = settings.subtitleSize.sp.sp,
        lineHeight = (settings.subtitleSize.sp + 6).sp,
    )
    val boxed = settings.subtitles == SubtitleStyle.Box || settings.isOn(Toggle.SubtitleBox)
    Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(14.dp))) {
        Image(painterResource(R.drawable.moon_mountain), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
        // Darker towards the bottom, where the line sits.
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f))))
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (settings.isOn(Toggle.SubtitleRaised)) 48.dp else 16.dp)
                .background(if (boxed) Color.Black.copy(alpha = 0.6f) else Color.Transparent, RoundedCornerShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            if (settings.subtitles == SubtitleStyle.Outline) Text(line, style = base.copy(drawStyle = Stroke(width = 5f)), color = Color.Black)
            val shadow = if (settings.subtitles == SubtitleStyle.Shadow) Shadow(Color.Black, Offset(3f, 3f), 6f) else null
            Text(line, style = base.copy(shadow = shadow), color = Color.White)
        }
    }
}
