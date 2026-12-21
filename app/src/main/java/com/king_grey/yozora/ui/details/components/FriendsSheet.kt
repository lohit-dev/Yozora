package com.king_grey.yozora.ui.details.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.Friend
import com.king_grey.yozora.ui.cast.Avatar
import com.king_grey.yozora.ui.library.label
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import java.util.Locale

/** What each friend made of the show: where it stands on their list and the rating they gave, best rated first. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendsSheet(friends: List<Friend>, onDismiss: () -> Unit) {
    val c = Yozora.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val ordered = friends.sortedWith(compareByDescending<Friend> { it.score != null }.thenByDescending { it.score ?: 0.0 })
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = c.surface,
        contentColor = c.text,
    ) {
        Column(Modifier.navigationBarsPadding().padding(horizontal = Space.Page).padding(bottom = 16.dp)) {
            Text(
                stringResource(R.string.details_friends),
                style = MaterialTheme.typography.titleLarge,
                color = c.text,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                pluralStringResource(R.plurals.details_friends_count, friends.size, friends.size),
                style = MaterialTheme.typography.bodySmall,
                color = c.text2,
                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
            )
            LazyColumn {
                items(ordered, key = { it.id }) { friend -> FriendRow(friend) }
            }
        }
    }
}

@Composable
private fun FriendRow(friend: Friend) {
    val c = Yozora.colors
    Row(
        Modifier.padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(friend.avatar, friend.name, 44.dp)
        Column(Modifier.weight(1f)) {
            Text(
                friend.name,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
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
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_star), contentDescription = null, tint = c.text, modifier = Modifier.size(16.dp))
                Text(String.format(Locale.ROOT, "%.1f", score), style = YozoraText.Mono.copy(fontSize = 15.sp), color = c.text)
            }
        } else {
            Text(stringResource(R.string.details_friend_unrated), style = MaterialTheme.typography.bodySmall, color = c.text2)
        }
    }
}
