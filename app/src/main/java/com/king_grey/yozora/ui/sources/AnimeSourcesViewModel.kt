package com.king_grey.yozora.ui.sources

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.emptyPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.qualifiers.ApplicationContext
import com.king_grey.yozora.data.models.AnimeEpisode
import com.king_grey.yozora.data.models.AnimeExtension
import com.king_grey.yozora.data.models.AnimeExtensionRepoState
import com.king_grey.yozora.data.models.AnimeExtensionSource
import com.king_grey.yozora.data.models.AnimeSourceTitle
import com.king_grey.yozora.data.models.AnimeVideo
import com.king_grey.yozora.data.models.InstalledAnimeExtension
import com.king_grey.yozora.data.repositories.AnimeExtensionRepository
import com.king_grey.yozora.data.repositories.AnimeExtensionRuntime
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

private val Context.animeSourcesPreferences by preferencesDataStore(name = "anime_sources_ui")

data class AnimeSourcesUiState(
    val sources: List<SourceUi> = emptyList(),
    val repositories: List<AnimeExtensionRepoState> = emptyList(),
    val catalogPreview: CatalogPreviewUi? = null,
    val catalogPreviewUrl: String? = null,
    val catalogBusy: Boolean = false,
    val busy: Boolean = false,
    val installingPackage: String? = null,
    val error: String? = null,
    val resolvedEpisode: String? = null,
    val resolvedTitle: String? = null,
    val videos: List<AnimeVideo> = emptyList(),
    val selectedVideo: AnimeVideo? = null,
)

data class SourceTitleMatch(val sourceId: String, val sourceName: String, val titleUrl: String, val query: String)

@HiltViewModel
class AnimeSourcesViewModel @Inject constructor(
    private val repository: AnimeExtensionRepository,
    private val runtime: AnimeExtensionRuntime,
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
    private val searchingSources = mutableSetOf<String>()
    private val episodes = mutableMapOf<Pair<String, String>, List<AnimeEpisode>>()
    private val queryBySource = mutableMapOf<String, String>()
    private val sourceErrors = mutableMapOf<String, String>()
    private var previewUrl: String? = null

    init {
        viewModelScope.launch {
            val preferences = context.animeSourcesPreferences.data
                .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
                .first()
            disabledSources = preferences[DisabledSources].orEmpty().lines().filter(String::isNotBlank).toSet()
            sourceOrder = preferences[SourceOrder].orEmpty().lines().filter(String::isNotBlank)
            reload()
        }
    }

    fun source(id: String): SourceUi? = mutableState.value.sources.firstOrNull { it.id == id }

    suspend fun findTitleMatches(title: String, enabledSourceIds: Set<String>): List<SourceTitleMatch> {
        val query = title.trim()
        if (query.isBlank()) return emptyList()
        val matches = mutableListOf<SourceTitleMatch>()
        for (extension in installed.filterNot { it.packageName in failedPackages }) {
            for (source in extension.sources) {
                val sourceId = "${extension.packageName}|${source.id}"
                if (sourceId !in enabledSourceIds) continue
                runCatching {
                    val found = withContext(Dispatchers.IO) { repository.search(extension, source, query) }
                    searches[sourceId] = found
                    queryBySource[sourceId] = query
                    found
                        .firstOrNull { normalizeTitle(it.title) == normalizeTitle(query) }
                        ?.let { matches += SourceTitleMatch(sourceId, source.name, it.url, query) }
                }
            }
        }
        publish()
        return matches
    }

    fun openTitleMatch(match: SourceTitleMatch, onLoaded: () -> Unit) {
        val source = source(match.sourceId) ?: return
        val target = resolveSource(match.sourceId) ?: return
        viewModelScope.launch {
            try {
                val title = searches[match.sourceId]?.firstOrNull { it.url == match.titleUrl }
                    ?: withContext(Dispatchers.IO) {
                        repository.search(target.first, target.second, match.query)
                            .firstOrNull { it.url == match.titleUrl }
                    }
                if (title != null) {
                    searches[match.sourceId] = searches[match.sourceId].orEmpty().filterNot { it.url == title.url } + title
                    loadEpisodes(match.sourceId, title.url, onLoaded)
                }
            } catch (error: Exception) {
                mutableState.value = mutableState.value.copy(error = error.message ?: "Could not open source title")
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
        mutableState.value = mutableState.value.copy(selectedVideo = video)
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
        if (requestedUrl.isBlank() || mutableState.value.catalogBusy) return
        viewModelScope.launch {
            previewRepository = null
            previewUrl = null
            mutableState.value = mutableState.value.copy(catalogBusy = true, error = null, catalogPreview = null, catalogPreviewUrl = null)
            try {
                val result = repository.refreshRepository(requestedUrl)
                if (result.error != null) throw IOException(result.error)
                previewRepository = result
                previewUrl = requestedUrl
                val extensions = result.extensions
                val available = extensions.map { extension ->
                    CatalogExtensionUi(
                        packageName = extension.packageName,
                        name = extension.name,
                        version = extension.version,
                        sources = extension.sources.map { it.name },
                        installed = installed.any { it.packageName == extension.packageName },
                    )
                }
                mutableState.value = mutableState.value.copy(
                    catalogPreview = CatalogPreviewUi(
                        name = requestedUrl.substringAfterLast('/').ifBlank { "Anime repository" },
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
                mutableState.value = mutableState.value.copy(catalogBusy = false, error = error.message ?: "Could not load repository")
            }
        }
    }

    fun addCheckedRepository(onAdded: () -> Unit) {
        val checked = previewRepository ?: return
        if (mutableState.value.catalogBusy) return
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(catalogBusy = true, error = null)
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
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(installingPackage = packageName, error = null)
            try {
                repository.install(extension)
                reload()
                refreshPreview()
            } catch (error: Exception) {
                mutableState.value = mutableState.value.copy(
                    installingPackage = null,
                    error = error.message ?: "Could not install ${extension.name}",
                )
            }
        }
    }

    fun refreshSource(sourceId: String) {
        val source = source(sourceId) ?: return
        val packageName = source.packageName ?: return
        val repo = repoStates.firstOrNull { state -> state.extensions.any { it.packageName == packageName } } ?: return
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(busy = true, error = null)
            val refreshed = repository.refreshRepository(repo.indexUrl)
            repoStates = readRepositories()
            mutableState.value = mutableState.value.copy(busy = false, error = refreshed.error)
            publish()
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
                episodes.keys.removeAll { it.first.startsWith("$packageName|") }
                disabledSources = disabledSources.filterNot { it.startsWith("$packageName|") }.toSet()
                sourceOrder = sourceOrder.filterNot { it.startsWith("$packageName|") }
                saveSourceSettings()
                publish()
            } catch (error: Exception) {
                mutableState.value = mutableState.value.copy(error = error.message ?: "Could not remove extension")
            }
        }
    }

    fun search(sourceId: String, query: String) {
        queryBySource[sourceId] = query
        val target = resolveSource(sourceId) ?: return
        sourceErrors.remove(sourceId)
        searchingSources += sourceId
        mutableState.value = mutableState.value.copy(
            sources = mutableState.value.sources.map { if (it.id == sourceId) it.copy(query = query, searching = true, error = null) else it },
        )
        viewModelScope.launch {
            try {
                searches[sourceId] = withContext(Dispatchers.IO) {
                    repository.search(target.first, target.second, query.trim())
                }
                sourceErrors.remove(sourceId)
            } catch (error: Exception) {
                searches[sourceId] = emptyList()
                sourceErrors[sourceId] = error.message ?: "Search failed"
            }
            searchingSources -= sourceId
            publish()
        }
    }

    fun loadEpisodes(sourceId: String, showId: String, onLoaded: () -> Unit) {
        val target = resolveSource(sourceId) ?: return
        val title = searches[sourceId]?.firstOrNull { it.url == showId } ?: return
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(busy = true, error = null)
            try {
                val result = withContext(Dispatchers.IO) { repository.episodes(target.first, target.second, title.url) }
                episodes[sourceId to showId] = result
                mutableState.value = mutableState.value.copy(busy = false)
                publish()
                onLoaded()
            } catch (error: Exception) {
                sourceErrors[sourceId] = error.message ?: "Could not load episodes"
                mutableState.value = mutableState.value.copy(busy = false, error = sourceErrors[sourceId])
                publish()
            }
        }
    }

    fun loadVideos(sourceId: String, episode: SourceEpisodeUi, onLoaded: () -> Unit) {
        val target = resolveSource(sourceId) ?: return
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(busy = true, error = null, videos = emptyList())
            try {
                val result = withContext(Dispatchers.IO) { repository.videos(target.first, target.second, episode.url) }
                mutableState.value = mutableState.value.copy(
                    busy = false,
                    resolvedEpisode = episode.url,
                    resolvedTitle = episode.title,
                    videos = result,
                )
                onLoaded()
            } catch (error: Exception) {
                mutableState.value = mutableState.value.copy(busy = false, error = error.message ?: "Could not load video sources")
            }
        }
    }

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
            mutableState.value = mutableState.value.copy(busy = false, error = null)
            publish()
        } catch (error: Exception) {
            mutableState.value = mutableState.value.copy(busy = false, error = error.message ?: "Could not load anime sources")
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
                    CatalogExtensionUi(
                        packageName = extension.packageName,
                        name = extension.name,
                        version = extension.version,
                        sources = extension.sources.map { it.name },
                        installed = installed.any { it.packageName == extension.packageName },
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
        var rows = installed.flatMap { extension ->
            extension.sources.map { source ->
                val id = "${extension.packageName}|${source.id}"
                val foundTitles = searches[id].orEmpty()
                val foundEpisodes = foundTitles.sumOf { episodes[id to it.url].orEmpty().size }
                val broken = extension.packageName in failedPackages
                SourceUi(
                    id = id,
                    name = source.name,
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
                        SourceShowUi(
                            id = title.url,
                            title = title.title,
                            poster = title.thumbnailUrl.orEmpty(),
                            description = title.description,
                            episodeCount = foundEpisodesForTitle.size,
                            episodes = foundEpisodesForTitle.mapIndexed { index, episode ->
                                SourceEpisodeUi(
                                    number = episode.episodeNumber?.toInt() ?: index + 1,
                                    title = episode.name,
                                    thumbnail = episode.thumbnailUrl.orEmpty(),
                                    minutes = 24,
                                    url = episode.url,
                                )
                            },
                        )
                    },
                    packageName = extension.packageName,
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
            repositories = repoStates,
            catalogPreview = mutableState.value.catalogPreview?.let { preview ->
                val count = repoSummaries[previewUrl] ?: preview.titleCount
                preview.copy(titleCount = count)
            },
        )
    }

    private suspend fun readRepositories(): List<AnimeExtensionRepoState> = repository.repositories.first()

    private fun saveSourceSettings() {
        viewModelScope.launch {
            context.animeSourcesPreferences.edit { preferences ->
                preferences[DisabledSources] = disabledSources.joinToString("\n")
                preferences[SourceOrder] = sourceOrder.joinToString("\n")
            }
        }
    }

    private fun normalizeTitle(value: String): String = value.trim().lowercase().replace(Regex("\\s+"), " ")

    private companion object {
        val DisabledSources = stringPreferencesKey("disabled_anime_sources")
        val SourceOrder = stringPreferencesKey("anime_source_order")
    }
}
