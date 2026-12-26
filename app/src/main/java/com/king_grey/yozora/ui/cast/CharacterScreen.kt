package com.king_grey.yozora.ui.cast

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.CharacterDetails
import com.king_grey.yozora.data.models.FactKind
import com.king_grey.yozora.data.models.Person
import com.king_grey.yozora.ui.components.EmptyState
import com.king_grey.yozora.ui.components.RubberBandOverscroll
import com.king_grey.yozora.ui.components.contentWidth
import com.king_grey.yozora.ui.components.stretchOnPull
import com.king_grey.yozora.ui.details.GlassButton
import com.king_grey.yozora.ui.details.OnArt
import com.king_grey.yozora.ui.details.Synopsis
import com.king_grey.yozora.ui.home.components.SectionHeader
import com.king_grey.yozora.ui.home.components.PosterShelf
import com.king_grey.yozora.ui.theme.Motion
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Yozora

private val HeroHeight = 470.dp

/** A character: big picture, name, a card of facts, who they are, who voices them and where they appear. */
@Composable
fun CharacterScreen(
    onBack: () -> Unit,
    onOpenActor: (Long) -> Unit,
    onOpenTitle: (Long) -> Unit,
    onSeeAllTitles: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CharacterViewModel = hiltViewModel(),
) {
    val fetch by viewModel.state.collectAsStateWithLifecycle()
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
            label = "characterPhase",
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
                else -> data?.let { Content(it, onOpenActor, onOpenTitle, onSeeAllTitles) }
            }
        }
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Space.Page, vertical = 8.dp)) {
            GlassButton(R.drawable.ic_back, stringResource(R.string.back), onBack)
        }
    }
}

@Composable
private fun Content(character: CharacterDetails, onOpenActor: (Long) -> Unit, onOpenTitle: (Long) -> Unit, onSeeAllTitles: (Long) -> Unit) {
    val c = Yozora.colors
    val context = LocalContext.current
    val art = remember(character.image) { ImageRequest.Builder(context).data(character.image).crossfade(Motion.Medium).build() }
    val overscroll = remember { RubberBandOverscroll() }
    LazyColumn(
        Modifier.fillMaxSize().contentWidth(max = 720.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = Space.ScreenBottom),
        overscrollEffect = overscroll,
    ) {
        item(key = "hero", contentType = "hero") {
            Box(Modifier.fillMaxWidth().height(HeroHeight)) {
                // Picture and shade stretch together on a pull, as on the title page.
                Box(Modifier.matchParentSize().stretchOnPull(overscroll)) {
                if (character.image != null) {
                    AsyncImage(art, contentDescription = null, contentScale = ContentScale.Crop, alignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize())
                }
                Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(120.dp).background(Brush.verticalGradient(listOf(Color(0x730B0B0A), Color(0x000B0B0A)))))
                // The page colour comes up over the picture so the name reads on it.
                Box(
                    Modifier.matchParentSize().background(
                        Brush.verticalGradient(
                            0.30f to c.bg.copy(alpha = 0f),
                            0.54f to c.bg.copy(alpha = 0.62f),
                            0.74f to c.bg.copy(alpha = 0.9f),
                            0.95f to c.bg,
                        ),
                    ),
                )
                // The picture's last pixel row can show as a faint line along the seam where the next block starts: a solid strip covers it.
                Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp).offset(y = 1.dp).background(c.bg))
                }
                Column(Modifier.align(Alignment.BottomStart).padding(horizontal = Space.Page).padding(bottom = 4.dp)) {
                    character.role?.let { role ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(c.ok))
                            Text(role, style = MaterialTheme.typography.bodySmall, color = c.text2)
                        }
                    }
                    Text(
                        character.name,
                        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 36.sp, lineHeight = 39.sp),
                        color = OnArt,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp).semantics { heading() },
                    )
                    character.native?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = c.text2, modifier = Modifier.padding(top = 4.dp)) }
                }
            }
        }
        if (character.facts.isNotEmpty()) {
            item(key = "facts", contentType = "facts") { Facts(character, Modifier.padding(horizontal = Space.Page).padding(top = 26.dp)) }
        }
        if (character.about.isNotEmpty()) {
            item(key = "about", contentType = "about") {
                Column(Modifier.padding(horizontal = Space.Page).padding(top = 28.dp)) {
                    PersonSection(stringResource(R.string.character_about))
                    Synopsis(character.about, Modifier.padding(top = 6.dp))
                }
            }
        }
        if (character.japanese != null || character.english != null) {
            item(key = "voices", contentType = "voices") {
                Column(Modifier.padding(horizontal = Space.Page).padding(top = 28.dp)) {
                    PersonSection(stringResource(R.string.character_voiced_by))
                    Column(Modifier.padding(top = 6.dp)) {
                        character.japanese?.let { VoiceLink(it, stringResource(R.string.cast_japanese), onOpenActor) }
                        character.english?.let { VoiceLink(it, stringResource(R.string.cast_english), onOpenActor) }
                    }
                }
            }
        }
        if (character.appearsIn.isNotEmpty()) {
            item(key = "appears", contentType = "appears") {
                Column(Modifier.padding(top = 28.dp)) {
                    SectionHeader(
                        stringResource(R.string.character_appears_in),
                        actionLabel = stringResource(R.string.home_see_all).takeIf { character.appearsIn.size > 10 },
                        onAction = { onSeeAllTitles(character.id) },
                    )
                    PosterShelf(character.appearsIn.take(10), 110.dp, onOpenTitle, Modifier.padding(top = 12.dp))
                }
            }
        }
    }
}

@Composable
private fun VoiceLink(person: Person, language: String, onOpen: (Long) -> Unit) {
    val c = Yozora.colors
    PersonRow(person.image, person.name, language, onClick = { onOpen(person.id) }, divider = false) {
        Icon(painterResource(R.drawable.ic_next), contentDescription = null, tint = c.text2, modifier = Modifier.size(16.dp))
    }
}

/** The design's card: two columns of label over value; a fact AniList lacks is left out. */
@Composable
private fun Facts(character: CharacterDetails, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    Surface(modifier.fillMaxWidth(), shape = RoundedCornerShape(Corners.Card), color = c.surface) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            character.facts.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    pair.forEach { (kind, value) ->
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(kind.label()), style = MaterialTheme.typography.bodySmall, color = c.text2)
                            Text(
                                value,
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
                                color = c.text,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                    if (pair.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

private fun FactKind.label(): Int = when (this) {
    FactKind.Age -> R.string.character_age
    FactKind.Birthday -> R.string.character_birthday
    FactKind.Gender -> R.string.character_gender
    FactKind.BloodType -> R.string.character_blood
    FactKind.Favorites -> R.string.character_favorites
}
