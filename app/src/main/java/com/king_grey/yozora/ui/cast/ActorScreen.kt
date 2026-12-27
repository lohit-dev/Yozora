package com.king_grey.yozora.ui.cast

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.ActorDetails
import com.king_grey.yozora.data.models.VoiceRole
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.ui.components.Poster
import com.king_grey.yozora.ui.components.RubberBandOverscroll
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.components.stretchOnPull
import com.king_grey.yozora.ui.details.GlassButton
import com.king_grey.yozora.ui.details.OnArt
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraText
import java.text.NumberFormat

private val HeroHeight = 392.dp
private const val RolesPage = 25

/**
 * A voice actor: their picture over a soft, enlarged copy of itself, then every part they played as a poster of the show
 * with the character they voiced pinned to its corner.
 */
@Composable
fun ActorScreen(
    onBack: () -> Unit,
    onOpenTitle: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ActorViewModel = hiltViewModel(),
) {
    val fetch by viewModel.state.collectAsStateWithLifecycle()
    val more by viewModel.more.collectAsStateWithLifecycle()
    val c = Yozora.colors
    val data = fetch.value
    val phase = when {
        data != null -> 1
        fetch.failed -> 2
        else -> 0
    }
    Box(modifier.fillMaxSize().background(c.bg)) {
        Crossfade(
            targetState = phase,
            modifier = Modifier.fillMaxSize(),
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
                else -> data?.let { Content(it, more, viewModel::showMore, onOpenTitle) }
            }
        }
        // Floats over the picture like the character page's, so the artwork can reach the top of the screen.
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Space.Page, vertical = 8.dp)) {
            GlassButton(R.drawable.ic_back, stringResource(R.string.back), onBack)
        }
    }
}

@Composable
private fun Content(actor: ActorDetails, more: MoreRoles, onShowMore: () -> Unit, onOpenTitle: (Long) -> Unit) {
    val c = Yozora.colors
    val roles = remember(actor, more.roles) {
        val seen = actor.roles.mapTo(HashSet()) { it.key }
        actor.roles + more.roles.filter { it.key !in seen }
    }
    val hasNext = more.hasNext ?: actor.hasNext
    val overscroll = remember { RubberBandOverscroll() }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 148.dp),
            modifier = Modifier.contentWidth(max = 720.dp).fillMaxSize(),
            contentPadding = PaddingValues(start = Space.Page, end = Space.Page, bottom = Space.ScreenBottom),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            overscrollEffect = overscroll,
        ) {
            item(key = "hero", span = { GridItemSpan(maxLineSpan) }, contentType = "hero") { Hero(actor, overscroll) }
            if (roles.isNotEmpty()) {
                item(key = "title", span = { GridItemSpan(maxLineSpan) }, contentType = "title") {
                    Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        Text(stringResource(R.string.actor_roles), style = MaterialTheme.typography.titleLarge, color = c.text, modifier = Modifier.semantics { heading() })
                        Text(NumberFormat.getIntegerInstance().format(actor.total), style = YozoraText.Mono.copy(fontSize = 13.sp), color = c.text2)
                    }
                }
                items(roles, key = { r -> r.key }, contentType = { "role" }) { role ->
                    RoleCard(role, onClick = { onOpenTitle(role.titleId) })
                }
                if (hasNext) {
                    item(key = "more", span = { GridItemSpan(maxLineSpan) }, contentType = "more") {
                        Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
                            if (more.loading) {
                                CircularProgressIndicator(Modifier.size(24.dp), color = c.text2, strokeWidth = 2.dp)
                            } else {
                                OutlinedButton(onClick = onShowMore, shape = CircleShape) {
                                    Text(
                                        if (more.failed) stringResource(R.string.see_all_more_failed)
                                        else stringResource(R.string.actor_show_more, minOf(RolesPage, actor.total - roles.size).coerceAtLeast(1)),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = c.text,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Lets the hero run the full width of the screen although the grid has side padding for the cards. */
private fun Modifier.bleed(by: Dp): Modifier = layout { measurable, constraints ->
    val extra = (by * 2).roundToPx()
    val width = constraints.maxWidth + extra
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-by.roundToPx(), 0) }
}

@Composable
private fun Hero(actor: ActorDetails, overscroll: RubberBandOverscroll) {
    val c = Yozora.colors
    val context = LocalContext.current
    val art = remember(actor.image) { ImageRequest.Builder(context).data(actor.image).crossfade(Motion.Medium).build() }
    Box(Modifier.bleed(Space.Page).height(HeroHeight)) {
        // Clipped: the enlarged, blurred picture would otherwise spill over the roles below.
        Box(Modifier.matchParentSize().clipToBounds().stretchOnPull(overscroll)) {
            if (actor.image != null) {
                // The same picture, enlarged and blurred, is the backdrop: it brings the person's own colours to the page.
                AsyncImage(
                    art,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().scale(1.35f).blur(40.dp),
                )
            }
            Box(Modifier.matchParentSize().background(c.bg.copy(alpha = 0.38f)))
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(
                        0.40f to c.bg.copy(alpha = 0f),
                        0.78f to c.bg.copy(alpha = 0.85f),
                        0.97f to c.bg,
                    ),
                ),
            )
            // Solid strip over the seam, as on the other artwork pages.
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp).background(c.bg))
        }
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = Space.Page).padding(bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(124.dp).clip(CircleShape).background(c.bg).padding(3.dp)) { Avatar(actor.image, actor.name, 118.dp) }
            Text(
                actor.name,
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp, lineHeight = 35.sp),
                color = OnArt,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 14.dp).semantics { heading() },
            )
            actor.native?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = c.text2, modifier = Modifier.padding(top = 2.dp)) }
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                actor.language?.let { Fact(it) }
                actor.born?.let { Fact(stringResource(R.string.actor_born, it)) }
                Fact(pluralStringResource(R.plurals.actor_role_count, actor.total, NumberFormat.getIntegerInstance().format(actor.total)))
            }
        }
    }
}

/** A quiet pill in the design's chip colours: the facts about the person, not buttons. */
@Composable
private fun Fact(text: String) {
    val c = Yozora.colors
    Text(
        text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
        color = c.text,
        maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(Corners.Control)).background(c.surface2).padding(horizontal = 12.dp, vertical = 7.dp),
    )
}

/** The show's poster with the character this person played in its corner, then both names. */
@Composable
private fun RoleCard(role: VoiceRole, onClick: () -> Unit) {
    val c = Yozora.colors
    // Only the poster is rounded: clipping the whole card would shave the first letters off the names.
    Column(Modifier.clip(RoundedCornerShape(Corners.Poster)).clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f)) {
            Poster(url = role.cover, radius = 14.dp, modifier = Modifier.fillMaxSize())
            Avatar(
                role.character.image,
                role.character.name,
                60.dp,
                Modifier.align(Alignment.BottomStart).padding(10.dp).border(3.dp, c.bg, CircleShape),
            )
        }
        Text(
            role.character.name,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = c.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp),
        )
        Text(role.title, style = MaterialTheme.typography.bodySmall, color = c.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
