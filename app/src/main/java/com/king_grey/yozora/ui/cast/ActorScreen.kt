package com.king_grey.yozora.ui.cast

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.ActorDetails
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.RubberBandOverscroll
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import java.text.NumberFormat

/** A voice actor: their picture and name, then the characters they have voiced with the show each is from. */
@Composable
fun ActorScreen(
    onBack: () -> Unit,
    onOpenTitle: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ActorViewModel = hiltViewModel(),
) {
    val fetch by viewModel.state.collectAsState()
    val c = Yozora.colors
    val data = fetch.value
    val phase = when {
        data != null -> 1
        fetch.failed -> 2
        else -> 0
    }
    Column(modifier.fillMaxSize().background(c.bg).statusBarsPadding()) {
        Box(Modifier.contentWidth(max = 720.dp).padding(horizontal = Space.Page).padding(top = 8.dp)) { RoundBack(onBack) }
        Crossfade(
            targetState = phase,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            animationSpec = tween(Motion.Medium, easing = Motion.Standard),
            label = "actorPhase",
        ) { shown ->
            when (shown) {
                0 -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(28.dp), color = c.text2, strokeWidth = 2.dp)
                }
                2 -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        title = stringResource(R.string.character_error_title),
                        body = stringResource(R.string.see_all_error_body),
                        actionLabel = stringResource(R.string.action_retry),
                        onAction = viewModel::retry,
                    )
                }
                else -> data?.let { Content(it, onOpenTitle) }
            }
        }
    }
}

@Composable
private fun Content(actor: ActorDetails, onOpenTitle: (Long) -> Unit) {
    val c = Yozora.colors
    val overscroll = remember { RubberBandOverscroll() }
    LazyColumn(
        Modifier.fillMaxSize().contentWidth(max = 720.dp),
        contentPadding = PaddingValues(start = Space.Page, end = Space.Page, bottom = Space.ScreenBottom),
        overscrollEffect = overscroll,
    ) {
        item(key = "head") {
            Column(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(actor.image, actor.name, 132.dp)
                Text(
                    actor.name,
                    style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp, lineHeight = 33.sp),
                    color = c.text,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 18.dp).semantics { heading() },
                )
                actor.native?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = c.text2, modifier = Modifier.padding(top = 4.dp)) }
                val line = listOfNotNull(actor.language, actor.born?.let { stringResource(R.string.actor_born, it) }).joinToString(" · ")
                if (line.isNotEmpty()) Text(line, style = MaterialTheme.typography.bodySmall, color = c.text2, modifier = Modifier.padding(top = 8.dp))
            }
        }
        if (actor.roles.isNotEmpty()) {
            item(key = "title") {
                Column(Modifier.padding(top = 28.dp, bottom = 6.dp)) {
                    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        Text(stringResource(R.string.actor_roles), style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.semantics { heading() })
                        Text(NumberFormat.getIntegerInstance().format(actor.total), style = YozoraText.Mono.copy(fontSize = 13.sp), color = c.text2)
                    }
                }
            }
            itemsIndexed(actor.roles, key = { i, r -> "$i-${r.titleId}-${r.character.id}" }, contentType = { _, _ -> "role" }) { _, role ->
                PersonRow(role.character.image, role.character.name, role.title, onClick = { onOpenTitle(role.titleId) }) {
                    Poster(url = role.cover, radius = 12.dp, modifier = Modifier.width(44.dp).height(62.dp))
                }
            }
        }
    }
}
