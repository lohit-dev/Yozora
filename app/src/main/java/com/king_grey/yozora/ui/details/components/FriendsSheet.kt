package com.king_grey.yozora.ui.details.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.Friend
import com.king_grey.yozora.ui.cast.Avatar
import com.king_grey.yozora.ui.library.label
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private val FaceSize = 30.dp
private val Block = 24.dp

/** Even-width digits in the app's own typeface, so "8.0" keeps its natural spacing instead of the mono font's wide point. */
private val Figures = TextStyle(fontFeatureSettings = "tnum")

private fun Double.oneDecimal(): String = String.format(Locale.ROOT, "%.1f", this)

/** The whole numbers the scale spans: just around the ratings given, at least one step wide. */
private fun scaleRange(rated: List<Friend>): Pair<Int, Int> {
    val scores = rated.mapNotNull { it.score }
    var low = floor(scores.minOrNull() ?: 1.0).toInt().coerceIn(1, 10)
    var high = ceil(scores.maxOrNull() ?: 10.0).toInt().coerceIn(1, 10)
    // Everyone gave the same whole rating: open the scale upward, or downward from the top.
    while (high - low < MinSpan) {
        if (high < 10) high++ else low--
    }
    return low to high
}

private const val MinSpan = 1

/** Up to this many whole steps the scale has a dash for every tenth and a number for every half. */
private const val FineSpan = 3

/** A face and where it stands: [x] is its centre along the scale, [row] how many faces below it share that spot. */
private data class Placed(val friend: Friend, val x: Dp, val row: Int)

/**
 * Friends laid out on the rating scale itself (trimmed to the ratings they gave): each face stands over the rating it gave, to the decimal, and faces
 * that would touch stack upward, so the shape of the crowd (everyone loved it, or opinions split) reads before a
 * single name does. Tap a face to see who it is and what they wrote down.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendsSheet(friends: List<Friend>, onDismiss: () -> Unit) {
    val c = Yozora.colors
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val rated = remember(friends) { friends.filter { it.score != null }.sortedByDescending { it.score } }
    val unrated = remember(friends) { friends.filter { it.score == null } }
    var selectedId by rememberSaveable { mutableStateOf((rated.firstOrNull() ?: friends.first()).id) }
    val selected = friends.firstOrNull { it.id == selectedId } ?: friends.first()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.surface,
        contentColor = c.text,
    ) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = Space.Page).padding(bottom = 20.dp)) {
            Text(
                stringResource(R.string.details_friends),
                style = MaterialTheme.typography.titleMedium,
                color = c.text2,
                modifier = Modifier.semantics { heading() },
            )
            if (rated.isNotEmpty()) {
                val average = rated.mapNotNull { it.score }.average()
                // Baseline to baseline, so the caption sits on the number's line rather than under its descender space.
                Row(Modifier.padding(top = 4.dp)) {
                    Text(
                        average.oneDecimal(),
                        style = MaterialTheme.typography.displayMedium.merge(Figures).copy(fontSize = 56.sp, fontWeight = FontWeight.Medium, letterSpacing = (-1).sp),
                        color = c.text,
                        // The digit's own side bearing pushes it in from the "Friends" label above; this lines the two edges up.
                        modifier = Modifier.offset(x = (-2).dp).alignByBaseline(),
                    )
                    Text(
                        pluralStringResource(R.plurals.details_friends_rated, rated.size, rated.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text2,
                        modifier = Modifier.padding(start = 10.dp).alignByBaseline(),
                    )
                }
                Spread(rated, average, selected, onSelect = { selectedId = it.id }, Modifier.padding(top = Block))
            }
            if (unrated.isNotEmpty()) {
                Row(
                    Modifier.padding(top = Block).height(FaceSize),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.details_friend_unrated), style = MaterialTheme.typography.bodyMedium, color = c.text2)
                    Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
                        unrated.forEach { friend -> Face(friend, friend.id == selected.id, { selectedId = friend.id }) }
                    }
                }
            }
            Crossfade(
                targetState = selected,
                animationSpec = tween(Motion.Short),
                modifier = Modifier.padding(top = Block),
                label = "friend",
            ) { friend -> Detail(friend) }
        }
    }
}

/**
 * The scale. The lowest and highest numbers sit half a face in from the edges, so a face over either is not cut off and the numbers
 * underneath stay centred on the faces above them. The short bar standing on the line is the average.
 */
@Composable
private fun Spread(rated: List<Friend>, average: Double, selected: Friend, onSelect: (Friend) -> Unit, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val inset = FaceSize / 2
        val track = maxWidth - inset * 2
        // Only the part of the scale the friends actually used: ratings of 7 to 10 get the whole width, not four tenths of it.
        val (low, high) = remember(rated) { scaleRange(rated) }
        fun xOf(score: Double): Dp = inset + track * (((score - low) / (high - low)).coerceIn(0.0, 1.0)).toFloat()

        val placed = remember(rated, track) {
            val rows = mutableListOf<MutableList<Float>>()
            rated.sortedBy { it.score }.map { friend ->
                val x = xOf(friend.score ?: 1.0)
                // The first row where nothing is within a face's width; ties and near-ties therefore climb.
                var row = rows.indexOfFirst { taken -> taken.none { abs(it - x.value) < FaceSize.value * 0.85f } }
                if (row < 0) {
                    rows.add(mutableListOf())
                    row = rows.lastIndex
                }
                rows[row].add(x.value)
                Placed(friend, x, row)
            }
        }
        val step = 22.dp
        val height = FaceSize + step * ((placed.maxOfOrNull { it.row } ?: 0))
        Column {
            Box(Modifier.fillMaxWidth().height(height)) {
                placed.forEach { (friend, x, row) ->
                    Face(
                        friend,
                        friend.id == selected.id,
                        { onSelect(friend) },
                        Modifier.align(Alignment.BottomStart).offset(x = x - FaceSize / 2, y = -step * row).zIndex(if (friend.id == selected.id) 1f else 0f),
                    )
                }
            }
            Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(10.dp)) {
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(c.line))
                // Stands on the line (and the dashes hang from it), so the average reads as a marker on the scale.
                Box(
                    Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = xOf(average) - 1.dp)
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(c.text, RoundedCornerShape(1.dp)),
                )
            }
            // Dashes every tenth (every half when the scale is wide, so they never crowd); whole numbers carry a
            // number, and so do the halves while there is room. The bright dash is the chosen friend's exact rating.
            val span = high - low
            val fine = span <= FineSpan
            Box(Modifier.fillMaxWidth().height(10.dp)) {
                for (tenths in 0..span * 10 step if (fine) 1 else 5) {
                    val whole = tenths % 10 == 0
                    val half = tenths % 10 == 5
                    Box(
                        Modifier
                            .align(Alignment.TopStart)
                            .offset(x = xOf(low + tenths / 10.0) - 0.5.dp)
                            .width(1.dp)
                            .height(if (whole) 8.dp else if (half) 6.dp else 4.dp)
                            .background(if (whole) c.text2 else c.text2.copy(alpha = 0.5f)),
                    )
                }
                selected.score?.let { score ->
                    Box(
                        Modifier
                            .align(Alignment.TopStart)
                            .offset(x = xOf(score) - 1.dp)
                            .width(2.dp)
                            .height(10.dp)
                            .background(c.text, RoundedCornerShape(1.dp)),
                    )
                }
            }
            Box(Modifier.padding(top = 4.dp).fillMaxWidth().height(16.dp)) {
                for (tenths in 0..span * 10 step 5) {
                    val whole = tenths % 10 == 0
                    if (!whole && !fine) continue
                    val value = low + tenths / 10.0
                    Text(
                        if (whole) value.roundToInt().toString() else value.oneDecimal(),
                        style = MaterialTheme.typography.labelSmall.merge(Figures),
                        color = c.text2,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.align(Alignment.TopStart).offset(x = xOf(value) - 14.dp).width(28.dp),
                    )
                }
            }
        }
    }
}

/** One friend's picture: ringed in the sheet's colour so overlaps cut cleanly, in the text colour when chosen, softer when not. */
@Composable
private fun Face(friend: Friend, chosen: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val alpha by animateFloatAsState(if (chosen) 1f else 0.6f, tween(Motion.Short), label = "faceAlpha")
    Avatar(
        friend.avatar,
        friend.name,
        FaceSize,
        modifier
            .graphicsLayer { this.alpha = alpha }
            .border(2.dp, if (chosen) c.text else c.surface, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = friend.name },
    )
}

/** Who the chosen face is, where the show stands on their list and the number they gave it. */
@Composable
private fun Detail(friend: Friend) {
    val c = Yozora.colors
    // Concentric: the card's corner is the picture's radius plus the padding around it.
    Row(
        Modifier.fillMaxWidth().background(c.surface2, RoundedCornerShape(40.dp)).padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(friend.avatar, friend.name, 52.dp)
        Column(Modifier.weight(1f)) {
            Text(
                friend.name,
                style = MaterialTheme.typography.titleMedium,
                color = c.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            friend.status?.let { status ->
                Text(stringResource(status.label()), style = MaterialTheme.typography.bodySmall, color = c.text2, maxLines = 1)
            }
        }
        val score = friend.score
        if (score != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_star), contentDescription = null, tint = c.text, modifier = Modifier.size(18.dp))
                Text(score.oneDecimal(), style = MaterialTheme.typography.headlineSmall.merge(Figures), color = c.text)
            }
        } else {
            Text(stringResource(R.string.details_friend_unrated), style = MaterialTheme.typography.bodyMedium, color = c.text2)
        }
    }
}
