package com.king_grey.yozora.ui.sources

import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.async
import android.content.Context
import android.widget.Toast
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.AnimeEpisode
import com.king_grey.yozora.data.models.AnimeExtension
import com.king_grey.yozora.data.models.AnimeExtensionRepoState
import com.king_grey.yozora.data.models.AnimeExtensionSource
import com.king_grey.yozora.data.models.AnimeSourceTitle
import com.king_grey.yozora.data.models.AnimeVideo
import com.king_grey.yozora.data.models.AudioLanguage
import com.king_grey.yozora.data.models.InstalledAnimeExtension
import com.king_grey.yozora.data.models.Toggle
import com.king_grey.yozora.data.downloads.AnimeDownloadRepository
import com.king_grey.yozora.data.downloads.AnimeDownloadRecord
import com.king_grey.yozora.data.repositories.SettingsRepository
import com.king_grey.yozora.data.repositories.AnimeExtensionRepository
import com.king_grey.yozora.data.repositories.AnimeExtensionRuntime
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.net.URI
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Context.animeSourcesPreferences by preferencesDataStore(name = "anime_sources_ui")

data class AnimeSourcesUiState(
    val sources: List<SourceUi> = emptyList(),
    val repositories: List<SourceRepositoryUi> = emptyList(),
    val catalogPreview: CatalogPreviewUi? = null,
    val catalogPreviewUrl: String? = null,
    val catalogBusy: Boolean = false,
    val busy: Boolean = false,
    val installingPackage: String? = null,
    val error: String? = null,
    val resolvedEpisode: String? = null,
    val resolvedTitle: String? = null,
    val resolvedShowTitle: String? = null,
    val resolvedSourceId: String? = null,
    val videos: List<AnimeVideo> = emptyList(),
    val selectedVideo: AnimeVideo? = null,
    val selectedDownloadId: String? = null,
    /** "Always use this" choices, keyed by source and show. */
    val streamChoices: Map<String, String> = emptyMap(),
    /** False until the installed extensions have been read, when "no source has this" cannot be said yet. */
    val ready: Boolean = false,
)

/** What AniList knows about a show, to fill in what a source leaves out. */
private data class ShowInfo(val watched: Int, val thumbnails: Map<Int, String>, val names: Map<Int, String>)

data class SourceTitleMatch(val sourceId: String, val sourceName: String, val titleUrl: String, val query: String)

@HiltViewModel
class AnimeSourcesViewModel @Inject constructor(
    private val repository: AnimeExtensionRepository,
    private val runtime: AnimeExtensionRuntime,
    private val downloadRepository: AnimeDownloadRepository,
    private val settingsRepository: SettingsRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    private val mutableState = MutableStateFlow(AnimeSourcesUiState(busy = true))
    val state: StateFlow<AnimeSourcesUiState> = mutableState.asStateFlow()

    private var repoStates: List<AnimeExtensionRepoState> = emptyList()
    private var installed: List<InstalledAnimeExtension> = emptyList()
    private var failedPackages: Set<String> = emptySet()
    private var disabledSources: Set<String> = emptySet()
    private var sourceOrder: List<String> = emptyList()
    private var previewRepository: AnimeExtensionRepoState? = null
    private val searches = mutableMapOf<String, List<AnimeSourceTitle>>()
    private val searchResults = mutableMapOf<Pair<String, String>, List<AnimeSourceTitle>>()
    private val searchingSources = mutableSetOf<String>()
    private val searchJobs = mutableMapOf<String, Job>()
    private val activeSearchQueries = mutableMapOf<String, String>()
    private var mediaFetchJob: Job? = null
    private var mediaFetchKey: String? = null
    private val episodes = mutableMapOf<Pair<String, String>, List<AnimeEpisode>>()
    private val videoResults = mutableMapOf<Pair<String, String>, List<AnimeVideo>>()
    private val queryBySource = mutableMapOf<String, String>()
    private val sourceErrors = mutableMapOf<String, String>()
    private var previewUrl: String? = null
    private val showInfo = mutableMapOf<String, ShowInfo>()

    /** English audio was asked for, so a dub is offered first. */
    var prefersDub: Boolean = false
        private set

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { prefersDub = it.audio == AudioLanguage.English }
        }
        viewModelScope.launch {
            val preferences = context.animeSourcesPreferences.data
                .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
                .first()
            disabledSources = preferences[DisabledSources].orEmpty().lines().filter(String::isNotBlank).toSet()
            sourceOrder = preferences[SourceOrder].orEmpty().lines().filter(String::isNotBlank)
            val choices = preferences[StreamChoices].orEmpty().lines()
                .mapNotNull { line -> line.split('\t').takeIf { it.size == 2 }?.let { it[0] to it[1] } }
                .toMap()
            mutableState.value = mutableState.value.copy(streamChoices = choices)
            reload()
        }
    }

    val downloads = downloadRepository.downloads

    fun source(id: String): SourceUi? = mutableState.value.sources.firstOrNull { it.id == id }

    fun getEpisodes(sourceId: String, showId: String): List<AnimeEpisode>? = episodes[sourceId to showId]

    /** The details screen hands over what AniList has: how far the user is and its episode pictures. */
    fun offerShowInfo(title: String, watched: Int, thumbnails: Map<Int, String>, names: Map<Int, String>) {
        val info = ShowInfo(watched, thumbnails, names)
        if (showInfo.put(normalizeTitle(title), info) != info) publish()
    }

    fun showName(sourceId: String, episodeUrl: String): String = searches[sourceId]?.firstOrNull { candidate ->
        episodes[sourceId to candidate.url]?.any { it.url == episodeUrl } == true
    }?.title.orEmpty()

    fun streamChoice(sourceId: String, show: String): String? = mutableState.value.streamChoices[choiceId(sourceId, show)]

    fun keepStreamChoice(sourceId: String, show: String, choice: String?) {
        val id = choiceId(sourceId, show)
        val current = mutableState.value.streamChoices
        val updated = if (choice == null) current - id else current + (id to choice)
        if (updated == current) return
        mutableState.value = mutableState.value.copy(streamChoices = updated)
        viewModelScope.launch {
            context.animeSourcesPreferences.edit { preferences ->
                preferences[StreamChoices] = updated.entries.joinToString("\n") { "${it.key}\t${it.value}" }
            }
        }
    }

    private fun choiceId(sourceId: String, show: String): String = "$sourceId|${normalizeTitle(show)}"

    /** Whether this one source has the show. Asked only for the source being looked at. */
    suspend fun findTitleMatch(title: String, sourceId: String): SourceTitleMatch? {
        val query = title.trim()
        if (query.isBlank()) return null
        val (extension, source) = resolveSource(sourceId) ?: return null
        if (extension.packageName in failedPackages) return null
        val lookup = viewModelScope.async { findIn(extension, source, query) }
        // A source that hangs must not keep the screen waiting. Its search carries on and is cached for next time.
        val match = withTimeoutOrNull(TitleLookupMillis) { lookup.await() }
        publish()
        return match
    }

    private suspend fun findIn(extension: InstalledAnimeExtension, source: AnimeExtensionSource, query: String): SourceTitleMatch? {
        val sourceId = "${extension.packageName}|${source.id}"
        return try {
            val found = searchResults[sourceId to normalizeTitle(query)]
                ?: withContext(Dispatchers.IO) { repository.search(extension, source, query) }.also {
                    searchResults[sourceId to normalizeTitle(query)] = it
                    searches[sourceId] = it
                    queryBySource[sourceId] = query
                }
            found.firstOrNull { normalizeTitle(it.title) == normalizeTitle(query) }
                ?.let { SourceTitleMatch(sourceId, source.name.withoutAniyomiPrefix(), it.url, query) }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            // A failed source should not prevent matches from other installed sources.
            null
        }
    }

    fun openTitleMatch(match: SourceTitleMatch, onFailed: () -> Unit = {}, onLoaded: () -> Unit) {
        val target = resolveSource(match.sourceId)
        if (source(match.sourceId) == null || target == null) {
            onFailed()
            return
        }
        viewModelScope.launch {
            try {
                val title = searches[match.sourceId]?.firstOrNull { it.url == match.titleUrl }
                    ?: withContext(Dispatchers.IO) {
                        repository.search(target.first, target.second, match.query)
                            .firstOrNull { it.url == match.titleUrl }
                    }
                if (title != null) {
                    searches[match.sourceId] = searches[match.sourceId].orEmpty().filterNot { it.url == title.url } + title
                    loadEpisodes(match.sourceId, title.url, onFailed, onLoaded)
                } else {
                    onFailed()
                }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                mutableState.value = mutableState.value.copy(error = error.message ?: "Could not open source title")
                onFailed()
            }
        }
    }

    fun updateQuery(id: String, value: String) {
        queryBySource[id] = value
        publish()
    }

    fun clearCatalogPreview() {
        previewUrl = null
        previewRepository = null
        mutableState.value = mutableState.value.copy(catalogPreview = null, catalogPreviewUrl = null, error = null)
    }

    fun selectVideo(video: AnimeVideo) {
        mutableState.value = mutableState.value.copy(selectedVideo = video, selectedDownloadId = null)
    }

    fun playDownloaded(download: AnimeDownloadRecord) {
        if (!download.completed) return
        mutableState.value = mutableState.value.copy(
            // Only the subtitle files saved with the download; a remote address may not answer.
            selectedVideo = download.metadata.video.run {
                copy(subtitles = subtitles.filter { it.url.startsWith("file:") })
            },
            selectedDownloadId = download.id,
            resolvedTitle = download.metadata.episodeTitle,
            resolvedShowTitle = download.metadata.showTitle,
        )
    }

    fun setEnabled(id: String, enabled: Boolean) {
        if (enabled) disabledSources -= id else disabledSources += id
        publish()
        saveSourceSettings()
    }

    fun move(from: Int, to: Int) {
        val current = mutableState.value.sources
        if (from !in current.indices || to !in current.indices) return
        sourceOrder = current.map { it.id }.toMutableList().also { ids ->
            ids.add(to, ids.removeAt(from))
        }
        publish()
        saveSourceSettings()
    }

    fun checkRepository(url: String) {
        val requestedUrl = url.trim()
        if (mutableState.value.catalogBusy) return
        if (requestedUrl.isBlank()) {
            mutableState.value = mutableState.value.copy(error = context.getString(R.string.catalog_enter_url))
            return
        }
        previewRepository = null
        previewUrl = null
        mutableState.value = mutableState.value.copy(
            catalogBusy = true,
            error = null,
            catalogPreview = null,
            catalogPreviewUrl = null,
        )
        viewModelScope.launch {
            try {
                val result = repository.refreshRepository(requestedUrl)
                if (result.error != null) throw IOException(result.error)
                previewRepository = result
                previewUrl = requestedUrl
                val extensions = result.extensions
                val available = extensions.map { extension ->
                    val iconUrl = try {
                        java.net.URI(requestedUrl).resolve("icon/${extension.packageName}.png").toString()
                    } catch (_: Exception) {
                        null
                    }
                    CatalogExtensionUi(
                        packageName = extension.packageName,
                        name = extension.name.withoutAniyomiPrefix(),
                        version = extension.version,
                        sources = extension.sources.map { it.name.withoutAniyomiPrefix() },
                        installed = installed.any { it.packageName == extension.packageName },
                        iconUrl = iconUrl,
                    )
                }
                mutableState.value = mutableState.value.copy(
                    catalogPreview = CatalogPreviewUi(
                        name = repositoryDisplayName(requestedUrl),
                        titleCount = extensions.size,
                        episodeCount = extensions.sumOf { it.sources.size },
                        posters = emptyList(),
                        checks = listOf(
                            CatalogCheckUi("Repository index", "Loaded"),
                            CatalogCheckUi("Extensions", "${extensions.size} available"),
                            CatalogCheckUi("Anime sources", "${extensions.sumOf { it.sources.size }} published"),
                        ),
                        extensions = available,
                    ),
                    catalogPreviewUrl = previewUrl,
                    catalogBusy = false,
                    error = null,
                )
                publish()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                mutableState.value = mutableState.value.copy(catalogBusy = false, error = error.message ?: "Could not load repository")
            }
        }
    }

    fun addCheckedRepository(onAdded: () -> Unit) {
        val checked = previewRepository ?: return
        if (mutableState.value.catalogBusy) return
        mutableState.value = mutableState.value.copy(catalogBusy = true, error = null)
        viewModelScope.launch {
            try {
                repository.saveRepository(checked.indexUrl)
                repoStates = readRepositories()
                previewUrl = checked.indexUrl
                mutableState.value = mutableState.value.copy(
                    catalogBusy = false,
                    catalogPreviewUrl = checked.indexUrl,
                )
                publish()
                onAdded()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                mutableState.value = mutableState.value.copy(
                    catalogBusy = false,
                    error = error.message ?: "Could not add repository",
                )
            }
        }
    }

    fun install(packageName: String) {
        val extension = (repoStates.asSequence().flatMap { it.extensions.asSequence() } +
            previewRepository?.extensions.orEmpty().asSequence())
            .firstOrNull { it.packageName == packageName } ?: return
        if (mutableState.value.installingPackage != null) return
        mutableState.value = mutableState.value.copy(installingPackage = packageName, error = null)
        viewModelScope.launch {
            try {
                repository.install(extension)
                reload()
                refreshPreview()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                mutableState.value = mutableState.value.copy(
                    installingPackage = null,
                    error = error.message ?: "Could not install ${extension.name.withoutAniyomiPrefix()}",
                )
            }
        }
    }

    fun refreshSource(sourceId: String) {
        val source = source(sourceId) ?: return
        val packageName = source.packageName ?: return
        val repo = repoStates.firstOrNull { state -> state.extensions.any { it.packageName == packageName } } ?: return
        if (mutableState.value.busy) return
        searches.remove(sourceId)
        searchResults.keys.removeAll { it.first == sourceId }
        episodes.keys.removeAll { it.first == sourceId }
        videoResults.keys.removeAll { it.first == sourceId }
        sourceErrors.remove(sourceId)
        mutableState.value = mutableState.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                val refreshed = repository.refreshRepository(repo.indexUrl)
                repoStates = readRepositories()
                mutableState.value = mutableState.value.copy(busy = false, error = refreshed.error)
                publish()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                mutableState.value = mutableState.value.copy(busy = false, error = error.message ?: "Could not refresh source")
            }
        }
    }

    fun removeSource(sourceId: String) {
        val packageName = source(sourceId)?.packageName ?: return
        viewModelScope.launch {
            try {
                repository.uninstall(packageName)
                installed = repository.installed()
                failedPackages -= packageName
                searches.keys.removeAll { it.startsWith("$packageName|") }
                searchResults.keys.removeAll { it.first.startsWith("$packageName|") }
                episodes.keys.removeAll { it.first.startsWith("$packageName|") }
                videoResults.keys.removeAll { it.first.startsWith("$packageName|") }
                disabledSources = disabledSources.filterNot { it.startsWith("$packageName|") }.toSet()
                sourceOrder = sourceOrder.filterNot { it.startsWith("$packageName|") }
                saveSourceSettings()
                publish()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                mutableState.value = mutableState.value.copy(error = error.message ?: "Could not remove extension")
            }
        }
    }

    fun search(sourceId: String, query: String) {
        val normalizedQuery = query.trim()
        queryBySource[sourceId] = normalizedQuery
        if (activeSearchQueries[sourceId] == normalizeTitle(normalizedQuery) && searchJobs[sourceId]?.isActive == true) return
        searchJobs.remove(sourceId)?.cancel()
        activeSearchQueries.remove(sourceId)
        searchingSources -= sourceId
        val target = resolveSource(sourceId) ?: run {
            publish()
            return
        }
        sourceErrors.remove(sourceId)
        searchResults[sourceId to normalizeTitle(normalizedQuery)]?.let { cached ->
            searches[sourceId] = cached
            searchingSources -= sourceId
            publish()
            return
        }
        searchingSources += sourceId
        mutableState.value = mutableState.value.copy(
            sources = mutableState.value.sources.map { if (it.id == sourceId) it.copy(query = query, searching = true, error = null) else it },
        )
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                searches[sourceId] = withContext(Dispatchers.IO) {
                    repository.search(target.first, target.second, normalizedQuery)
                }
                searchResults[sourceId to normalizeTitle(normalizedQuery)] = searches[sourceId].orEmpty()
                sourceErrors.remove(sourceId)
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                searches[sourceId] = emptyList()
                sourceErrors[sourceId] = error.message ?: "Search failed"
            } finally {
                if (searchJobs[sourceId] === currentCoroutineContext()[Job]) {
                    searchJobs.remove(sourceId)
                    activeSearchQueries.remove(sourceId)
                    searchingSources -= sourceId
                    publish()
                }
            }
        }
        searchJobs[sourceId] = job
        activeSearchQueries[sourceId] = normalizeTitle(normalizedQuery)
        job.start()
    }

    /** Cancel the source request owned by the screen the user is leaving. */
    fun cancelSourceFetch(sourceId: String) {
        searchJobs.remove(sourceId)?.cancel()
        activeSearchQueries.remove(sourceId)
        searchingSources -= sourceId
        mediaFetchJob?.takeIf { mediaFetchKey?.startsWith("$sourceId|") == true }?.let { job ->
            mediaFetchJob = null
            mediaFetchKey = null
            job.cancel()
            mutableState.value = mutableState.value.copy(busy = false)
        }
        publish()
    }

    fun loadEpisodes(sourceId: String, showId: String, onFailed: () -> Unit = {}, onLoaded: () -> Unit = {}) {
        val target = resolveSource(sourceId)
        val title = searches[sourceId]?.firstOrNull { it.url == showId }
        val running = mediaFetchJob
        // The same episodes are already on their way (the details screen asks as it opens): wait for those.
        if (running?.isActive == true && mediaFetchKey == "$sourceId|episodes|$showId") {
            viewModelScope.launch {
                running.join()
                if (episodes.containsKey(sourceId to showId)) onLoaded() else onFailed()
            }
            return
        }
        if (target == null || title == null) {
            onFailed()
            return
        }
        if (episodes.containsKey(sourceId to showId)) {
            mutableState.value = mutableState.value.copy(error = null)
            publish()
            onLoaded()
            return
        }
        // Switching source replaces the list being read; streams being fetched are left to finish.
        if (running?.isActive == true) {
            if (mediaFetchKey?.contains("|episodes|") != true) {
                onFailed()
                return
            }
            mediaFetchJob = null
            mediaFetchKey = null
            running.cancel()
        }
        mutableState.value = mutableState.value.copy(busy = true, error = null)
        val key = "$sourceId|episodes|$showId"
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                val result = withContext(Dispatchers.IO) { repository.episodes(target.first, target.second, title.url) }
                episodes[sourceId to showId] = result
                mutableState.value = mutableState.value.copy(busy = false)
                publish()
                // Released first, so the callback can go on to load an episode's videos.
                mediaFetchJob = null
                mediaFetchKey = null
                onLoaded()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                sourceErrors[sourceId] = error.message ?: "Could not load episodes"
                mutableState.value = mutableState.value.copy(busy = false, error = sourceErrors[sourceId])
                publish()
                onFailed()
            } finally {
                if (mediaFetchJob === currentCoroutineContext()[Job]) {
                    mediaFetchJob = null
                    mediaFetchKey = null
                    mutableState.value = mutableState.value.copy(busy = false)
                    publish()
                }
            }
        }
        mediaFetchJob = job
        mediaFetchKey = key
        job.start()
    }

    fun loadVideos(sourceId: String, episode: SourceEpisodeUi, onLoaded: () -> Unit) {
        val target = resolveSource(sourceId) ?: return
        // A newer pick replaces the streams still being fetched; an episode list being read is left to finish.
        mediaFetchJob?.takeIf { it.isActive }?.let { running ->
            if (mediaFetchKey?.contains("|videos|") != true) return
            mediaFetchJob = null
            mediaFetchKey = null
            running.cancel()
        }
        videoResults[sourceId to episode.url]?.takeIf { it.isNotEmpty() }?.let { cached ->
            mutableState.value = mutableState.value.copy(
                busy = false,
                resolvedEpisode = episode.url,
                resolvedTitle = episode.title,
                resolvedShowTitle = searches[sourceId]?.firstOrNull { candidate ->
                    episodes[sourceId to candidate.url]?.any { it.url == episode.url } == true
                }?.title ?: episode.title,
                resolvedSourceId = sourceId,
                videos = cached,
                error = null,
            )
            onLoaded()
            return
        }
        mutableState.value = mutableState.value.copy(busy = true, error = null, videos = emptyList())
        val key = "$sourceId|videos|${episode.url}"
        val job = viewModelScope.launch(start = CoroutineStart.LAZY) {
            try {
                val result = withContext(Dispatchers.IO) { repository.videos(target.first, target.second, episode.url) }
                videoResults[sourceId to episode.url] = result
                mutableState.value = mutableState.value.copy(
                    busy = false,
                    resolvedEpisode = episode.url,
                    resolvedTitle = episode.title,
                    resolvedShowTitle = searches[sourceId]?.firstOrNull { candidate ->
                        episodes[sourceId to candidate.url]?.any { it.url == episode.url } == true
                    }?.title ?: episode.title,
                    resolvedSourceId = sourceId,
                    videos = result,
                )
                onLoaded()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                mutableState.value = mutableState.value.copy(busy = false, error = error.message ?: "Could not load video sources")
            } finally {
                if (mediaFetchJob === currentCoroutineContext()[Job]) {
                    mediaFetchJob = null
                    mediaFetchKey = null
                    mutableState.value = mutableState.value.copy(busy = false)
                    publish()
                }
            }
        }
        mediaFetchJob = job
        mediaFetchKey = key
        job.start()
    }

    /** The stream to take without asking, for watching. */
    suspend fun watchPick(sourceId: String, show: String, videos: List<AnimeVideo>): AnimeVideo? {
        videos.matching(streamChoice(sourceId, show))?.let { return it }
        val quality = settingsRepository.settings.first().watchQualityFor(sourceId)
        return videos.preferred(quality, prefersDub)
    }

    /** Downloads an episode straight away, in the preferred quality. */
    fun quickDownload(sourceId: String, episode: SourceEpisodeUi) {
        val show = showName(sourceId, episode.url).ifEmpty { episode.title }
        download(sourceId, show, episode, video = null, andNext = true)
    }

    /** Downloads the stream picked in the sheet. */
    fun downloadVideo(video: AnimeVideo) {
        val state = mutableState.value
        val sourceId = state.resolvedSourceId ?: return
        val url = state.resolvedEpisode ?: return
        val episode = episodeAt(sourceId, url) ?: return
        download(sourceId, state.resolvedShowTitle ?: episode.title, episode, video, andNext = true)
    }

    private fun download(sourceId: String, show: String, episode: SourceEpisodeUi, video: AnimeVideo?, andNext: Boolean) {
        val source = source(sourceId)
        val (id, old) = downloadRepository.reserve(
            showTitle = show,
            episodeTitle = episodeLabel(episode),
            episodeNumber = episode.number,
            sourceName = source?.name ?: "Anime source",
            sourceEpisodeUrl = episode.url,
            thumbnailUrl = episode.thumbnail,
        )
        if (id == null) {
            toast(if (old?.completed == true) R.string.download_exists else R.string.download_running)
            return
        }
        toast(R.string.download_started)
        viewModelScope.launch {
            try {
                val settings = settingsRepository.settings.first()
                val quality = settings.downloadQualityFor(sourceId)
                val pick = video ?: videosFor(sourceId, episode.url)
                    .preferred(quality, prefersDub, streamChoice(sourceId, show))
                if (pick == null) {
                    downloadRepository.release(id)
                    toast(R.string.download_no_stream)
                    return@launch
                }
                downloadRepository.enqueue(id, pick, quality, source?.packageName, source?.sourceKey)
                if (andNext && settings.isOn(Toggle.DownloadNext)) {
                    // Some sources list newest first, so "next" goes by number.
                    val next = episodesOf(sourceId, episode.url)
                        .filter { it.number > episode.number }
                        .minByOrNull { it.number }
                    if (next != null && downloadRepository.downloads.value.none { it.isEpisode(show, next.number, next.url) }) {
                        download(sourceId, show, next, video = null, andNext = false)
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                downloadRepository.release(id)
                toast(R.string.download_no_stream)
            }
        }
    }

    // Two at a time: several taps in a row must not all hit a source at once.
    private val linkFetches = Semaphore(2)

    /** Its own request, so a download never cancels what is being fetched to watch. */
    private suspend fun videosFor(sourceId: String, episodeUrl: String): List<AnimeVideo> {
        videoResults[sourceId to episodeUrl]?.takeIf { it.isNotEmpty() }?.let { return it }
        val target = resolveSource(sourceId) ?: return emptyList()
        return linkFetches.withPermit {
            withContext(Dispatchers.IO) { repository.videos(target.first, target.second, episodeUrl) }
        }.also { videoResults[sourceId to episodeUrl] = it }
    }

    private fun episodesOf(sourceId: String, episodeUrl: String): List<SourceEpisodeUi> = source(sourceId)
        ?.shows?.firstOrNull { show -> show.episodes.any { it.url == episodeUrl } }
        ?.episodes.orEmpty()

    private fun episodeAt(sourceId: String, episodeUrl: String): SourceEpisodeUi? =
        episodesOf(sourceId, episodeUrl).firstOrNull { it.url == episodeUrl }

    private fun toast(message: Int) = Toast.makeText(context, message, Toast.LENGTH_SHORT).show()

    private suspend fun reload() {
        mutableState.value = mutableState.value.copy(busy = true)
        try {
            repoStates = readRepositories()
            // Indexes are persisted, their parsed entries are refreshed from the network after process restart.
            repoStates.filter { it.extensions.isEmpty() && it.error == null }.forEach {
                repository.refreshRepository(it.indexUrl)
            }
            repoStates = readRepositories()
            installed = repository.installed()
            failedPackages = installed.mapNotNull { extension ->
                runCatching { runtime.prepare(extension) }.exceptionOrNull()?.let { extension.packageName }
            }.toSet()
            mutableState.value = mutableState.value.copy(busy = false, error = null, ready = true)
            publish()
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            mutableState.value = mutableState.value.copy(busy = false, error = error.message ?: "Could not load anime sources", ready = true)
        }
    }

    private fun refreshPreview() {
        val url = previewUrl ?: return
        val repo = repoStates.firstOrNull { it.indexUrl == url }
            ?: previewRepository?.takeIf { it.indexUrl == url }
            ?: return
        val extensions = repo.extensions
        mutableState.value = mutableState.value.copy(
            catalogPreview = mutableState.value.catalogPreview?.copy(
                extensions = extensions.map { extension ->
                    val iconUrl = try {
                        URI(url).resolve("icon/${extension.packageName}.png").toString()
                    } catch (_: Exception) {
                        null
                    }
                    CatalogExtensionUi(
                        packageName = extension.packageName,
                        name = extension.name.withoutAniyomiPrefix(),
                        version = extension.version,
                        sources = extension.sources.map { it.name.withoutAniyomiPrefix() },
                        installed = installed.any { it.packageName == extension.packageName },
                        iconUrl = iconUrl,
                    )
                },
            ),
            installingPackage = null,
        )
    }

    private fun resolveSource(id: String): Pair<InstalledAnimeExtension, AnimeExtensionSource>? {
        val (packageName, sourceKey) = id.split('|', limit = 2).takeIf { it.size == 2 } ?: return null
        val extension = installed.firstOrNull { it.packageName == packageName } ?: return null
        val source = extension.sources.firstOrNull { it.id.toString() == sourceKey } ?: return null
        return extension to source
    }

    private fun publish() {
        val extensions = repoStates.flatMap { it.extensions }.associateBy { it.packageName }
        // Pictures any source has for a show, by episode number, for the sources that have none.
        val shared = mutableMapOf<String, MutableMap<Int, String>>()
        searches.forEach { (sourceId, titles) ->
            titles.forEach { title ->
                episodes[sourceId to title.url].orEmpty().forEachIndexed { index, episode ->
                    val thumbnail = episode.thumbnailUrl
                    if (!thumbnail.isNullOrBlank()) {
                        shared.getOrPut(normalizeTitle(title.title)) { mutableMapOf() }
                            .put(episode.episodeNumber?.toInt() ?: (index + 1), thumbnail)
                    }
                }
            }
        }
        var rows = installed.flatMap { extension ->
            extension.sources.map { source ->
                val id = "${extension.packageName}|${source.id}"
                val foundTitles = searches[id].orEmpty()
                val foundEpisodes = foundTitles.sumOf { episodes[id to it.url].orEmpty().size }
                val broken = extension.packageName in failedPackages
                SourceUi(
                    id = id,
                    name = source.name.withoutAniyomiPrefix(),
                    kind = SourceKind.AnimeExtension,
                    enabled = id !in disabledSources,
                    health = if (broken) SourceHealth.Failing else SourceHealth.Working,
                    note = when {
                        broken -> "Extension failed to load"
                        source.language.isNotBlank() -> "${source.language} · ${extension.version}"
                        else -> "Extension ${extension.version}"
                    },
                    detailNote = if (broken) "Could not load extension runtime" else "Installed · ${extension.version}",
                    address = source.baseUrl ?: extensions[extension.packageName]?.apkUrl,
                    titleCount = foundTitles.size,
                    episodeCount = foundEpisodes,
                    shows = foundTitles.map { title ->
                        val foundEpisodesForTitle = episodes[id to title.url].orEmpty()
                        val key = normalizeTitle(title.title)
                        val info = showInfo[key]
                        SourceShowUi(
                            id = title.url,
                            title = title.title,
                            poster = title.thumbnailUrl.orEmpty(),
                            description = title.description,
                            episodeCount = foundEpisodesForTitle.size,
                            episodes = foundEpisodesForTitle.mapIndexed { index, episode ->
                                val number = parseEpisodeNumber(episode, index, foundEpisodesForTitle.size)
                                SourceEpisodeUi(
                                    number = number,
                                    title = titleOf(episode.name, info?.names?.get(number)),
                                    thumbnail = episode.thumbnailUrl?.takeIf(String::isNotBlank)
                                        ?: info?.thumbnails?.get(number)
                                        ?: shared[key]?.get(number).orEmpty(),
                                    watched = number <= (info?.watched ?: 0),
                                    minutes = 24,
                                    url = episode.url,
                                )
                            },
                        )
                    },
                    packageName = extension.packageName,
                    iconPath = extension.apkPath,
                    sourceKey = source.id,
                    query = queryBySource[id].orEmpty(),
                    searching = id in searchingSources,
                    error = sourceErrors[id],
                )
            }
        }
        if (sourceOrder.isNotEmpty()) {
            val order = sourceOrder.withIndex().associate { it.value to it.index }
            rows = rows.sortedBy { order[it.id] ?: Int.MAX_VALUE }
        }
        val repoSummaries = repoStates.associate { repo ->
            repo.indexUrl to repo.extensions.size
        }
        mutableState.value = mutableState.value.copy(
            sources = rows,
            repositories = repoStates.map { repo ->
                SourceRepositoryUi(
                    name = repositoryDisplayName(repo.indexUrl),
                    indexUrl = repo.indexUrl,
                    extensionCount = repo.extensions.size,
                    sourceCount = repo.extensions.sumOf { it.sources.size },
                    error = repo.error,
                )
            },
            catalogPreview = mutableState.value.catalogPreview?.let { preview ->
                val count = repoSummaries[previewUrl] ?: preview.titleCount
                preview.copy(titleCount = count)
            },
        )
    }

    private suspend fun readRepositories(): List<AnimeExtensionRepoState> = repository.repositories.first()

    private fun repositoryDisplayName(indexUrl: String): String {
        val uri = runCatching { URI(indexUrl) }.getOrNull()
        val host = uri?.host.orEmpty().removePrefix("www.")
        val path = uri?.path.orEmpty().split('/').filter(String::isNotBlank)
        val owner = when (host.lowercase()) {
            "raw.githubusercontent.com", "github.com" -> path.firstOrNull()
            else -> null
        }
        val label = owner ?: host.substringBefore('.').ifBlank { "Anime repository" }
        return label.replace('-', ' ').replaceFirstChar { it.uppercase() }
    }

    private fun saveSourceSettings() {
        viewModelScope.launch {
            context.animeSourcesPreferences.edit { preferences ->
                preferences[DisabledSources] = disabledSources.joinToString("\n")
                preferences[SourceOrder] = sourceOrder.joinToString("\n")
            }
        }
    }

    private fun String.withoutAniyomiPrefix(): String =
        replace(Regex("^Aniyomi\\s*:\\s*", RegexOption.IGNORE_CASE), "").trim()

    /** A source that only says "Episode 8" takes AniList's name for it. */
    private fun titleOf(own: String, known: String?): String =
        if (known != null && GenericName.matches(own.trim())) known else own

    private fun parseEpisodeNumber(episode: AnimeEpisode, index: Int, total: Int): Int {
        val num = episode.episodeNumber?.toInt()?.takeIf { it > 0 }
        if (num != null) return num
        val parsed = Regex("episode\\s+(\\d+)", RegexOption.IGNORE_CASE).find(episode.name)?.groupValues?.get(1)?.toIntOrNull()
            ?: Regex("ep\\.?\\s*(\\d+)", RegexOption.IGNORE_CASE).find(episode.name)?.groupValues?.get(1)?.toIntOrNull()
            ?: Regex("(?<!\\d)(\\d+)(?!\\d)").find(episode.name)?.groupValues?.get(1)?.toIntOrNull()
        if (parsed != null) return parsed
        return total - index
    }

    private fun normalizeTitle(value: String): String = value.trim().lowercase().replace(Regex("\\s+"), " ")

    private companion object {
        val GenericName = Regex("(?:(?:episode|ep)\\.?\\s*)?\\d+(?:\\.0)?", RegexOption.IGNORE_CASE)
        const val TitleLookupMillis = 10_000L
        val DisabledSources = stringPreferencesKey("disabled_anime_sources")
        val SourceOrder = stringPreferencesKey("anime_source_order")
        val StreamChoices = stringPreferencesKey("anime_stream_choices")
    }
}
