@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.king_grey.yozora.data.repositories

import android.content.Context
import android.os.Build
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.king_grey.yozora.data.models.AnimeEpisode
import com.king_grey.yozora.data.models.AnimeExtension
import com.king_grey.yozora.data.models.AnimeExtensionRepoState
import com.king_grey.yozora.data.models.AnimeExtensionSource
import com.king_grey.yozora.data.models.AnimeVideo
import com.king_grey.yozora.data.models.AnimeSourceTitle
import com.king_grey.yozora.data.models.InstalledAnimeExtension
import com.king_grey.yozora.data.remote.extensions.AnimeExtensionIndexParser
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.net.URI
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import okhttp3.OkHttpClient
import okhttp3.Request

private val Context.extensionStore by preferencesDataStore(name = "anime_extensions")

/** Runtime bridge used to execute an installed anime source extension. */
interface AnimeExtensionRuntime {
    suspend fun prepare(extension: InstalledAnimeExtension)
    suspend fun unload(packageName: String)
    suspend fun search(
        extension: InstalledAnimeExtension,
        source: AnimeExtensionSource,
        query: String,
        page: Int,
    ): List<AnimeSourceTitle>
    suspend fun episodes(extension: InstalledAnimeExtension, source: AnimeExtensionSource, animeUrl: String): List<AnimeEpisode>
    suspend fun videos(extension: InstalledAnimeExtension, source: AnimeExtensionSource, episodeUrl: String): List<AnimeVideo>
}

/** Repository index, APK storage, and runtime calls for anime source extensions. */
@Singleton
class AnimeExtensionRepositoryImpl @Inject constructor(
    @ApplicationContext context: Context,
    private val http: OkHttpClient,
    private val json: Json,
    private val runtime: AnimeExtensionRuntime,
) : AnimeExtensionRepository {
    private val appContext = context.applicationContext
    private val dataStore = appContext.extensionStore
    private val ioMutex = Mutex()
    private val catalog = MutableStateFlow<Map<String, AnimeExtensionRepoState>>(emptyMap())
    private val indexParser = AnimeExtensionIndexParser(json)

    override val repositories: Flow<List<AnimeExtensionRepoState>> = dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .combine(catalog) { prefs, cached ->
            prefs[RepositoryUrls].orEmpty().split('\n').filter(String::isNotBlank).map { url ->
                cached[url] ?: AnimeExtensionRepoState(url)
            }
        }

    override suspend fun addRepository(indexUrl: String): AnimeExtensionRepoState {
        val normalized = normalizeIndexUrl(indexUrl)
        saveRepositoryUrl(normalized)
        return refreshRepository(normalized)
    }

    override suspend fun saveRepository(indexUrl: String) {
        saveRepositoryUrl(normalizeIndexUrl(indexUrl))
    }

    private suspend fun saveRepositoryUrl(normalized: String) {
        dataStore.edit { prefs ->
            val urls = prefs[RepositoryUrls].orEmpty().split('\n').filter(String::isNotBlank)
            prefs[RepositoryUrls] = (urls + normalized).distinct().joinToString("\n")
        }
    }

    override suspend fun removeRepository(indexUrl: String) {
        val normalized = normalizeIndexUrl(indexUrl)
        dataStore.edit { prefs ->
            prefs[RepositoryUrls] = prefs[RepositoryUrls].orEmpty().split('\n')
                .filter { it.isNotBlank() && it != normalized }.joinToString("\n")
        }
        catalog.value = catalog.value - normalized
    }

    override suspend fun refreshRepository(indexUrl: String): AnimeExtensionRepoState {
        val normalized = normalizeIndexUrl(indexUrl)
        return try {
            val bytes = fetchBytes(normalized, "Repository")
            val parsedIndex = indexParser.parse(bytes, normalized)
            val extensions = parsedIndex.externalListUrl?.let { listUrl ->
                val listBytes = fetchBytes(listUrl, "Extension list")
                indexParser.parseExternalList(listBytes, listUrl)
            } ?: parsedIndex.extensions
            AnimeExtensionRepoState(normalized, extensions, System.currentTimeMillis()).also { state ->
                catalog.value = catalog.value + (normalized to state)
            }
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            val prior = catalog.value[normalized]
            AnimeExtensionRepoState(
                indexUrl = normalized,
                extensions = prior?.extensions.orEmpty(),
                lastUpdatedEpochMillis = prior?.lastUpdatedEpochMillis,
                error = error.message ?: "Could not load extension repository",
            ).also { state -> catalog.value = catalog.value + (normalized to state) }
        }
    }

    override suspend fun extensions(): List<AnimeExtension> = repositories.first().flatMap { it.extensions }
        .distinctBy { it.packageName }

    override suspend fun install(extension: AnimeExtension): InstalledAnimeExtension = ioMutex.withLock {
        validatePackageName(extension.packageName)
        val directory = File(appContext.filesDir, ExtensionDirectory).apply { mkdirs() }
        val destination = File(directory, "${extension.packageName}.apk")
        val temporary = File(directory, "${extension.packageName}.apk.part")
        try {
            withContext(Dispatchers.IO) {
                val request = Request.Builder().url(extension.apkUrl).get().build()
                http.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw IOException("Extension download returned HTTP ${response.code}")
                    val body = response.body
                    if (body.contentLength() > MaxApkBytes) throw IOException("Extension APK is too large")
                    body.byteStream().use { input ->
                        temporary.outputStream().buffered().use { output ->
                            val buffer = ByteArray(32 * 1024)
                            var total = 0L
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                if (total > MaxApkBytes) throw IOException("Extension APK is too large")
                                output.write(buffer, 0, count)
                            }
                        }
                    }
                }
                if (!temporary.renameTo(destination)) throw IOException("Could not save extension APK")
            }
            val apkInfo = appContext.packageManager.getPackageArchiveInfo(destination.absolutePath, 0)
                ?: throw IOException("Downloaded extension is not a valid APK")
            if (apkInfo.packageName != extension.packageName) {
                throw IOException("Downloaded APK package does not match repository metadata")
            }
            val apkVersionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                apkInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION") apkInfo.versionCode.toLong()
            }
            if (apkVersionCode < extension.versionCode) {
                throw IOException("Downloaded APK version is older than repository metadata")
            }
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            File(directory, "${extension.packageName}.apk").delete()
            temporary.delete()
            throw error
        }
        val installed = InstalledAnimeExtension(
            packageName = extension.packageName,
            name = extension.name,
            version = extension.version,
            versionCode = extension.versionCode,
            apkPath = destination.absolutePath,
            sources = extension.sources,
        ).also { installed ->
            withContext(Dispatchers.IO) {
                File(directory, "${extension.packageName}.json").writeText(json.encodeToString(installed))
            }
        }
        try {
            runtime.prepare(installed)
            installed
        } catch (error: Exception) {
            withContext(Dispatchers.IO) {
                File(directory, "${extension.packageName}.apk").delete()
                File(directory, "${extension.packageName}.json").delete()
            }
            throw error
        }
    }

    override suspend fun uninstall(packageName: String) = withContext(Dispatchers.IO) {
        validatePackageName(packageName)
        runtime.unload(packageName)
        File(File(appContext.filesDir, ExtensionDirectory), "$packageName.apk").delete()
        File(File(appContext.filesDir, ExtensionDirectory), "$packageName.apk.part").delete()
        File(File(appContext.filesDir, ExtensionDirectory), "$packageName.json").delete()
        Unit
    }

    override suspend fun installed(): List<InstalledAnimeExtension> = withContext(Dispatchers.IO) {
        File(appContext.filesDir, ExtensionDirectory).listFiles { file -> file.extension == "apk" }
            .orEmpty().mapNotNull { apk ->
                val metadata = File(apk.parentFile, "${apk.nameWithoutExtension}.json")
                runCatching { json.decodeFromString<InstalledAnimeExtension>(metadata.readText()) }
                    .getOrNull()?.copy(apkPath = apk.absolutePath)
            }
    }

    override suspend fun search(
        extension: InstalledAnimeExtension,
        source: AnimeExtensionSource,
        query: String,
        page: Int,
    ): List<AnimeSourceTitle> = runtime.search(extension, source, query, page)

    override suspend fun episodes(
        extension: InstalledAnimeExtension,
        source: AnimeExtensionSource,
        animeUrl: String,
    ): List<AnimeEpisode> = runtime.episodes(extension, source, animeUrl)

    override suspend fun videos(
        extension: InstalledAnimeExtension,
        source: AnimeExtensionSource,
        episodeUrl: String,
    ): List<AnimeVideo> = runtime.videos(extension, source, episodeUrl)

    private suspend fun fetchBytes(url: String, what: String): ByteArray = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).get().build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("$what returned HTTP ${response.code}")
            val body = response.body
            if (body.contentLength() > MaxIndexBytes) throw IOException("$what is too large")
            body.bytes().also { if (it.size > MaxIndexBytes) throw IOException("$what is too large") }
        }
    }

    private fun normalizeIndexUrl(raw: String): String {
        val value = raw.trim()
        val uri = runCatching { URI(value) }.getOrNull()
            ?: throw IllegalArgumentException("Repository URL is invalid")
        require(uri.scheme.equals("https", ignoreCase = true) || uri.scheme.equals("http", ignoreCase = true)) {
            "Repository URL must use HTTP or HTTPS"
        }
        require(uri.host != null) { "Repository URL must include a host" }
        return value
    }

    private fun validatePackageName(value: String) {
        require(PackageName.matches(value)) { "Invalid extension package name" }
    }

    private companion object {
        val RepositoryUrls = stringPreferencesKey("repository_urls")
        val PackageName = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+")
        const val ExtensionDirectory = "anime-extensions"
        const val MaxIndexBytes = 8L * 1024L * 1024L
        const val MaxApkBytes = 250L * 1024L * 1024L
    }
}
