package com.king_grey.yozora.ui.details.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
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
import com.king_grey.yozora.ui.theme.YozoraText
import java.util.Locale
import kotlin.math.roundToInt

private val FaceSize = 30.dp
private val FaceStep = 22.dp

/**
 * Friends laid out on the 1 to 10 scale itself: each face stands over the rating it gave and ties stack upward,
 * so the shape of the crowd (everyone loved it, or opinions split) reads before a single name does.
 * Tap a face to see who it is and what they wrote down.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendsSheet(friends: List<Friend>, onDismiss: () -> Unit) {
    val c = Yozora.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val rated = remember(friends) { friends.filter { it.score != null }.sortedByDescending { it.score } }
    val unrated = remember(friends) { friends.filter { it.score == null } }
    val columns = remember(rated) { rated.groupBy { (it.score ?: 0.0).roundToInt().coerceIn(1, 10) } }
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
                Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.Bottom) {
                    Text(
                        String.format(Locale.ROOT, "%.1f", rated.mapNotNull { it.score }.average()),
                        style = YozoraText.Mono.copy(fontSize = 52.sp, fontWeight = FontWeight.Medium),
                        color = c.text,
                    )
                    Text(
                        pluralStringResource(R.plurals.details_friends_rated, rated.size, rated.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text2,
                        modifier = Modifier.padding(start = 12.dp, bottom = 10.dp),
                    )
                }
                Spread(columns, selected, onSelect = { selectedId = it.id })
            }
            if (unrated.isNotEmpty()) {
                Row(
                    Modifier.padding(top = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.details_friend_unrated), style = MaterialTheme.typography.bodySmall, color = c.text2)
                    Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                        unrated.forEach { friend -> Face(friend, friend.id == selected.id, { selectedId = friend.id }, size = 28.dp) }
                    }
                }
            }
            Crossfade(
                targetState = selected,
                animationSpec = tween(Motion.Short),
                modifier = Modifier.padding(top = 20.dp),
                label = "friend",
            ) { friend -> Detail(friend) }
        }
    }
}

/** The scale: a face over its rating, ties stacked upward, and the numbers 1 to 10 along a hairline underneath. */
@Composable
private fun Spread(columns: Map<Int, List<Friend>>, selected: Friend, onSelect: (Friend) -> Unit) {
    val c = Yozora.colors
    val tallest = columns.values.maxOfOrNull { it.size } ?: 1
    val height = FaceSize + FaceStep * (tallest - 1)
    val selectedBucket = columns.entries.firstOrNull { (_, list) -> list.any { it.id == selected.id } }?.key
    Column(Modifier.padding(top = 20.dp)) {
        Row(Modifier.fillMaxWidth()) {
            for (bucket in 1..10) {
                Box(Modifier.weight(1f).height(height), contentAlignment = Alignment.BottomCenter) {
                    columns[bucket].orEmpty().forEachIndexed { index, friend ->
                        Face(friend, friend.id == selected.id, { onSelect(friend) }, Modifier.offset(y = -FaceStep * index))
                    }
                }
            }
        }
        Box(Modifier.padding(top = 8.dp).fillMaxWidth().height(1.dp).background(c.line))
        Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            for (bucket in 1..10) {
                Text(
                    bucket.toString(),
                    style = YozoraText.Mono.copy(fontSize = 11.sp),
                    color = if (bucket == selectedBucket) c.text else c.text2,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** One friend's picture: ringed in the sheet's colour so overlaps cut cleanly, in the text colour when chosen, softer when not. */
@Composable
private fun Face(friend: Friend, chosen: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = FaceSize) {
    val c = Yozora.colors
    val alpha by animateFloatAsState(if (chosen) 1f else 0.55f, tween(Motion.Short), label = "faceAlpha")
    Avatar(
        friend.avatar,
        friend.name,
        size,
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
    Row(
        Modifier.fillMaxWidth().background(c.surface2, RoundedCornerShape(20.dp)).padding(14.dp),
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
                Text(String.format(Locale.ROOT, "%.1f", score), style = YozoraText.Mono.copy(fontSize = 24.sp), color = c.text)
            }
        } else {
            Text(stringResource(R.string.details_friend_unrated), style = MaterialTheme.typography.bodyMedium, color = c.text2)
        }
    }
}
