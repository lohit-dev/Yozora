package com.king_grey.yozora.ui.settings.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.LocalIconTaps
import com.king_grey.yozora.ui.components.MotionIcon
import com.king_grey.yozora.ui.components.MotionIconButton
import com.king_grey.yozora.ui.components.SurfaceIconButton
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.components.rememberIconTaps
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Yozora
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.ui.components.SegmentedControl

/** Round back button, title with an optional line under it, and room for one action at the end. */
@Composable
internal fun SettingsTopBar(
    title: String,
    onBack: () -> Unit,
    subtitle: String? = null,
    /** A show's name is often longer than one line at the page title's size. */
    titleLines: Int = 1,
    action: (@Composable () -> Unit)? = null,
) {
    val c = Yozora.colors
    Box(Modifier.statusBarsPadding().contentWidth()) {
        if (subtitle == null && action == null) {
            Row(Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                MotionIconButton(onClick = onBack) {
                    MotionIcon(R.drawable.ic_back, stringResource(R.string.back), size = 24.dp, tint = c.text)
                }
                Text(title, style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.padding(start = 4.dp).semantics { heading() })
            }
        } else {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(horizontal = Space.Page, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SurfaceIconButton(R.drawable.ic_back, stringResource(R.string.back), onBack)
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = if (titleLines > 1) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                        color = c.text,
                        maxLines = titleLines,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = c.text2)
                }
                action?.invoke()
            }
        }
    }
}

/** The rounded card that holds a section's rows. */
@Composable
internal fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(Corners.Card)).background(Yozora.colors.surface), content = content)
}

/** A line between two rows of a [SettingsGroup]. After a row with an icon it starts under the text, not the icon. */
@Composable
internal fun RowDivider(afterIcon: Boolean = false) {
    // 16 dp row padding, then 20 dp icon and 14 dp gap.
    HorizontalDivider(Modifier.padding(start = if (afterIcon) 50.dp else 16.dp, end = 16.dp), color = Yozora.colors.line)
}

/** Icon, title, note, and whatever sits at the end. */
@Composable
internal fun SettingRow(
    title: String,
    modifier: Modifier = Modifier,
    note: String? = null,
    @DrawableRes icon: Int? = null,
    trailing: @Composable () -> Unit = {},
) {
    val c = Yozora.colors
    val taps = rememberIconTaps()
    CompositionLocalProvider(LocalIconTaps provides taps.count) {
        Row(
            modifier.then(taps.modifier).fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) MotionIcon(icon, null, size = 20.dp, tint = c.text2)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, color = c.text)
                if (note != null) Text(note, style = MaterialTheme.typography.bodySmall, color = c.text2)
            }
            trailing()
        }
    }
}

/** A row that opens something, marked with a chevron. */
@Composable
internal fun LinkRow(title: String, onClick: () -> Unit, note: String? = null, @DrawableRes icon: Int? = null) {
    SettingRow(title, Modifier.clickable(onClick = onClick), note, icon) {
        // The chevron has empty space on its right inside the 24 grid; nudge it so it ends where switches do.
        MotionIcon(R.drawable.ic_next, null, modifier = Modifier.offset(x = 5.dp), size = 16.dp, tint = Yozora.colors.text2)
    }
}

/** The app's switch colours. Pass a null [onChange] when the whole row does the toggling. */
@Composable
internal fun YozoraSwitch(checked: Boolean, onChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedTrackColor = c.btn,
            checkedThumbColor = c.onBtn,
            uncheckedTrackColor = c.surface2,
            uncheckedThumbColor = c.text2,
            uncheckedBorderColor = c.surface2,
        ),
    )
}

/** A row whose whole width flips its switch. */
@Composable
internal fun SwitchRow(title: String, note: String?, @DrawableRes icon: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    SettingRow(title, Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange), note, icon) {
        YozoraSwitch(checked, onChange = null)
    }
}

/**
 * A row that sits straight on the page, not in a card, with a hairline under it.
 * The row has no side padding of its own: the page margin is its margin.
 */
@Composable
internal fun FlatRow(
    title: String,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    note: String? = null,
    noteMaxLines: Int = Int.MAX_VALUE,
    noteOverflow: TextOverflow = TextOverflow.Clip,
    trailing: @Composable () -> Unit = {},
) {
    val c = Yozora.colors
    val taps = rememberIconTaps()
    CompositionLocalProvider(LocalIconTaps provides taps.count) {
        Column(modifier.then(taps.modifier).fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 66.dp).padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MotionIcon(icon, null, size = 20.dp, tint = c.text2)
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.bodyLarge, color = c.text)
                    if (note != null) Text(
                        note,
                        style = MaterialTheme.typography.bodySmall,
                        color = c.text2,
                        maxLines = noteMaxLines,
                        overflow = noteOverflow,
                    )
                }
                trailing()
            }
            HorizontalDivider(color = c.line)
        }
    }
}

/** A small label over a block on the page itself, starting on the page margin. */
@Composable
internal fun PageCaption(label: String, modifier: Modifier = Modifier) {
    Text(
        label,
        style = MaterialTheme.typography.bodySmall.copy(letterSpacing = 0.48.sp),
        color = Yozora.colors.text2,
        modifier = modifier.padding(top = 24.dp, bottom = 10.dp).semantics { heading() },
    )
}

/** A [FlatRow] whose whole width flips its switch. */
@Composable
internal fun FlatSwitchRow(title: String, note: String, @DrawableRes icon: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
    FlatRow(title, icon, Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange), note) {
        YozoraSwitch(checked, onChange = null)
    }
}

/** The "this opens something" chevron at the end of a row. */
@Composable
internal fun Chevron() {
    MotionIcon(R.drawable.ic_next, null, size = 16.dp, tint = Yozora.colors.text2)
}

/** A settings sub-page: top bar, then a scrolling column on the page margins. */
@Composable
internal fun SettingsPage(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    roundBack: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().background(Yozora.colors.bg)) {
        // An empty action picks the top bar with the round back button and the large title.
        SettingsTopBar(title, onBack, action = if (roundBack) ({}) else null)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            Column(
                Modifier.contentWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
                content = content,
            )
        }
    }
}

/** A row that is one of several choices: a filled check when chosen, an empty ring otherwise. */
@Composable
internal fun ChoiceRow(title: String, selected: Boolean, onClick: () -> Unit, note: String? = null) {
    val c = Yozora.colors
    SettingRow(title, Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick), note) {
        CheckCircle(selected)
    }
}

@Composable
internal fun CheckCircle(selected: Boolean) {
    val c = Yozora.colors
    if (selected) {
        Box(Modifier.size(24.dp).clip(CircleShape).background(c.btn), contentAlignment = Alignment.Center) {
            MotionIcon(R.drawable.ic_check, null, size = 15.dp, tint = c.onBtn)
        }
    } else {
        Box(Modifier.size(24.dp).border(1.5.dp, c.text2, CircleShape))
    }
}

/** A row showing what is chosen, which opens the choices. */
@Composable
internal fun ValueRow(title: String, value: String, onClick: () -> Unit, note: String? = null) {
    val c = Yozora.colors
    SettingRow(title, Modifier.clickable(onClick = onClick), note) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(value, style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"), color = c.text2)
            MotionIcon(R.drawable.ic_next, null, modifier = Modifier.offset(x = 5.dp), size = 16.dp, tint = c.text2)
        }
    }
}

/** A switch row without an icon, for the settings sub-pages. */
@Composable
internal fun PlainSwitchRow(title: String, checked: Boolean, note: String? = null, onChange: (Boolean) -> Unit) {
    SettingRow(title, Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChange), note) {
        YozoraSwitch(checked, onChange = null)
    }
}

/** A short list of choices picked right in the card, under its title. For two to five short labels. */
@Composable
internal fun SegmentRow(title: String, labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.bodyLarge, color = Yozora.colors.text)
        SegmentedControl(labels, selected, onSelect, compact = true)
    }
}
