package com.king_grey.yozora.ui.sources

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.downloads.rememberNotificationRequest
import kotlinx.coroutines.launch

/** What a screen can ask of [StreamHost]. */
class StreamActions(
    /** The episode whose streams are being fetched behind the screen, for a spinner on it. */
    val loading: SourceEpisodeUi?,
    /** Plays straight away: the saved copy if there is one, else the preferred stream. */
    val play: (sourceId: String, episode: SourceEpisodeUi) -> Unit,
    /** Always opens the sheet, to pick another stream or download one. */
    val choose: (sourceId: String, episode: SourceEpisodeUi) -> Unit,
    val cancel: () -> Unit,
    /** Downloads in the preferred quality, with nothing to pick. */
    val download: (sourceId: String, episode: SourceEpisodeUi) -> Unit,
)

private data class StreamRequest(val sourceId: String, val episode: SourceEpisodeUi, val autoPlay: Boolean)

/** Gets an episode's streams, plays the kept choice or shows [StreamSheet]. [onPlay] opens the player. */
@Composable
fun StreamHost(
    viewModel: AnimeSourcesViewModel,
    onPlay: () -> Unit,
    content: @Composable (StreamActions) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var request by remember { mutableStateOf<StreamRequest?>(null) }
    var sheet by remember { mutableStateOf(false) }
    val askToNotify = rememberNotificationRequest()
    val scope = rememberCoroutineScope()

    fun showName(value: StreamRequest): String = viewModel.showName(value.sourceId, value.episode.url)

    fun load(next: StreamRequest) {
        if (next.autoPlay) {
            val saved = viewModel.downloads.value.firstOrNull { it.completed && it.metadata.sourceEpisodeUrl == next.episode.url }
            if (saved != null) {
                request = null
                viewModel.playDownloaded(saved)
                onPlay()
                return
            }
        }
        request = next
        sheet = !next.autoPlay
        viewModel.loadVideos(next.sourceId, next.episode) {
            if (next.autoPlay) {
                scope.launch {
                    val pick = viewModel.watchPick(next.sourceId, showName(next), viewModel.state.value.videos)
                    // Another episode may have been tapped in the meantime.
                    if (request != next) return@launch
                    if (pick != null) {
                        request = null
                        viewModel.selectVideo(pick)
                        onPlay()
                    } else {
                        sheet = true
                    }
                }
            }
        }
    }

    content(
        StreamActions(
            loading = request?.episode?.takeIf { state.busy && !sheet },
            play = { source, episode -> load(StreamRequest(source, episode, autoPlay = true)) },
            choose = { source, episode -> load(StreamRequest(source, episode, autoPlay = false)) },
            cancel = {
                request?.let { viewModel.cancelSourceFetch(it.sourceId) }
                request = null
            },
            download = { source, episode ->
                askToNotify()
                viewModel.quickDownload(source, episode)
            },
        ),
    )

    // A failed fetch opens the sheet, which says why and offers to try again.
    LaunchedEffect(state.busy, state.error) {
        if (request != null && !state.busy && state.error != null) sheet = true
    }

    val current = request
    if (current != null && sheet) {
        val ready = state.resolvedEpisode == current.episode.url
        val dismiss = {
            if (state.busy) viewModel.cancelSourceFetch(current.sourceId)
            request = null
            sheet = false
        }
        StreamSheet(
            title = episodeLabel(current.episode),
            sourceName = state.sources.firstOrNull { it.id == current.sourceId }?.name.orEmpty(),
            videos = if (ready) state.videos else emptyList(),
            loading = state.busy,
            error = state.error,
            keepByDefault = viewModel.streamChoice(current.sourceId, showName(current)) != null,
            onPlay = { video, always ->
                viewModel.keepStreamChoice(current.sourceId, showName(current), if (always) streamOf(video).choiceKey() else null)
                request = null
                sheet = false
                viewModel.selectVideo(video)
                onPlay()
            },
            onDownload = { video ->
                askToNotify()
                viewModel.downloadVideo(video)
                request = null
                sheet = false
            },
            downloader = remember { installedDownloader(context) },
            preferDub = viewModel.prefersDub,
            onSendToDownloader = { app, video ->
                runCatching { app.download(context, "${showName(current)} ${current.episode.title}", video) }
                    .onFailure { Toast.makeText(context, it.message.orEmpty(), Toast.LENGTH_SHORT).show() }
            },
            onExternal = { video ->
                runCatching { openInOtherPlayer(context, current.episode.title, video) }
                    .onFailure { Toast.makeText(context, R.string.stream_no_player, Toast.LENGTH_SHORT).show() }
            },
            onRetry = { load(current) },
            onDismiss = dismiss,
        )
    }
}
