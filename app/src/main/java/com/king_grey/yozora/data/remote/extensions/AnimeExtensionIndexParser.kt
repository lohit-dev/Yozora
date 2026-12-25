@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.king_grey.yozora.data.remote.extensions

import com.king_grey.yozora.data.models.AnimeExtension
import com.king_grey.yozora.data.models.AnimeExtensionSource
import java.io.ByteArrayInputStream
import java.io.IOException
import java.net.URI
import java.util.zip.GZIPInputStream
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.protobuf.ProtoBuf

internal data class ParsedAnimeExtensionIndex(
    val extensions: List<AnimeExtension>,
    val externalListUrl: String? = null,
)

/** Decodes the JSON and protobuf catalog formats published by anime extension stores. */
internal class AnimeExtensionIndexParser(private val json: Json) {
    fun parse(bytes: ByteArray, indexUrl: String): ParsedAnimeExtensionIndex {
        val payload = gunzipIfNeeded(bytes)
        return if (isProtobufIndex(indexUrl, payload)) parseProtobuf(payload, indexUrl)
        else ParsedAnimeExtensionIndex(parseJson(payload.decodeToString(), indexUrl))
    }

    fun parseExternalList(bytes: ByteArray, listUrl: String): List<AnimeExtension> {
        val payload = gunzipIfNeeded(bytes)
        return if (isProtobufIndex(listUrl, payload)) parseProtobufList(payload, listUrl)
        else parseJson(payload.decodeToString(), listUrl)
    }

    private fun parseProtobuf(payload: ByteArray, indexUrl: String): ParsedAnimeExtensionIndex {
        val primaryIndex = runCatching {
            ProtoBuf.decodeFromByteArray(ExtensionStoreIndexProto.serializer(), payload)
        }.getOrNull()
        val legacyIndex = runCatching {
            ProtoBuf.decodeFromByteArray(LegacyExtensionStoreIndexProto.serializer(), payload)
        }.getOrNull()
        val primaryExtensions = primaryIndex?.extensionList?.extensions
            ?.let { mapStandardExtensions(it, indexUrl) }.orEmpty()
        val legacyExtensions = legacyIndex?.extensionList?.extensions
            ?.let { mapAnimeExtensions(it, indexUrl) }.orEmpty()

        if (primaryExtensions.any { it.sources.isNotEmpty() }) return ParsedAnimeExtensionIndex(primaryExtensions)
        if (legacyExtensions.any { it.sources.isNotEmpty() }) return ParsedAnimeExtensionIndex(legacyExtensions)
        if (primaryExtensions.isNotEmpty()) return ParsedAnimeExtensionIndex(primaryExtensions)
        if (legacyExtensions.isNotEmpty()) return ParsedAnimeExtensionIndex(legacyExtensions)

        val externalList = primaryIndex?.extensionListUrl ?: legacyIndex?.extensionListUrl
        if (!externalList.isNullOrBlank()) {
            return ParsedAnimeExtensionIndex(emptyList(), resolveUrl(indexUrl, externalList))
        }
        return ParsedAnimeExtensionIndex(parseProtobufList(payload, indexUrl))
    }

    private fun parseProtobufList(payload: ByteArray, baseUrl: String): List<AnimeExtension> {
        val primary = runCatching {
            ProtoBuf.decodeFromByteArray(ExtensionStoreListProto.serializer(), payload)
        }.getOrNull()
            ?.let { mapStandardExtensions(it.extensions, baseUrl) }.orEmpty()
        if (primary.any { it.sources.isNotEmpty() }) return primary

        val legacy = runCatching {
            ProtoBuf.decodeFromByteArray(LegacyExtensionStoreListProto.serializer(), payload)
        }.getOrNull()
            ?.let { mapAnimeExtensions(it.extensions, baseUrl) }.orEmpty()
        return when {
            legacy.any { it.sources.isNotEmpty() } -> legacy
            primary.isNotEmpty() -> primary
            legacy.isNotEmpty() -> legacy
            else -> throw IOException("Protobuf extension index has no supported packages")
        }
    }

    private fun parseJson(text: String, indexUrl: String): List<AnimeExtension> {
        val root = json.parseToJsonElement(text)
        val entries = when (root) {
            is JsonArray -> root
            is JsonObject -> root["extensions"]?.jsonArray ?: root["packages"]?.jsonArray
                ?: throw IOException("Extension index has no package list")
            else -> throw IOException("Extension index must be a JSON array or object")
        }
        return entries.mapNotNull { element ->
            val item = element as? JsonObject ?: return@mapNotNull null
            val packageName = item.string("pkg", "packageName") ?: return@mapNotNull null
            if (!PackageName.matches(packageName)) return@mapNotNull null
            val apk = item.string("apk", "apkUrl") ?: return@mapNotNull null
            val sources = (item["sources"] as? JsonArray).orEmpty().mapNotNull { sourceElement ->
                val source = sourceElement as? JsonObject ?: return@mapNotNull null
                val name = source.string("name") ?: return@mapNotNull null
                AnimeExtensionSource(
                    name = name,
                    language = source.string("lang", "language") ?: item.string("lang") ?: "und",
                    id = source.number("id") ?: 0L,
                    baseUrl = source.string("baseUrl", "base_url", "homeUrl"),
                    contentWarning = source.bool("isNsfw", "nsfw") ?: item.bool("isNsfw", "nsfw") ?: false,
                )
            }
            AnimeExtension(
                packageName = packageName,
                name = item.string("name") ?: packageName,
                version = item.string("version", "versionName") ?: "",
                versionCode = item.number("versionCode", "code") ?: 0,
                libraryVersion = item.string("libVersion", "libraryVersion", "extensionLib"),
                language = item.string("lang", "language") ?: "und",
                apkUrl = resolveApkUrl(indexUrl, apk),
                contentWarning = item.bool("isNsfw", "nsfw") ?: false,
                sources = sources,
                jarUrl = item.string("jarUrl")?.let { resolveUrl(indexUrl, it) },
            )
        }.distinctBy { it.packageName }
    }

    private fun mapStandardExtensions(entries: List<AnimeExtensionProto>, baseUrl: String) =
        entries.mapNotNull { entry ->
            mapExtension(
                entry.packageName, entry.name, entry.resources.apkUrl, entry.resources.jarUrl,
                entry.extensionLib, entry.versionCode, entry.versionName, entry.contentWarning,
                entry.sources, baseUrl,
            )
        }.distinctBy { it.packageName }

    private fun mapAnimeExtensions(entries: List<LegacyAnimeExtensionProto>, baseUrl: String) =
        entries.asSequence().mapNotNull { entry ->
            mapExtension(
                entry.packageName, entry.name, entry.resources.apkUrl, entry.resources.jarUrl,
                entry.extensionLib, entry.versionCode, entry.versionName, entry.contentWarning,
                entry.sources, baseUrl,
            )
        }.distinctBy { it.packageName }.toList()

    private fun mapExtension(
        packageName: String,
        name: String,
        apk: String,
        jar: String,
        libraryVersion: String,
        versionCode: Long,
        version: String,
        warning: Int,
        sources: List<ExtensionSourceProto>,
        baseUrl: String,
    ): AnimeExtension? {
        if (!PackageName.matches(packageName) || apk.isBlank()) return null
        return AnimeExtension(
            packageName = packageName,
            name = name.ifBlank { packageName },
            version = version,
            versionCode = versionCode,
            libraryVersion = libraryVersion.ifBlank { null },
            language = sources.firstOrNull()?.language?.ifBlank { null } ?: "und",
            apkUrl = resolveUrl(baseUrl, apk),
            contentWarning = warning == NsfwWarning || warning == MixedWarning,
            sources = sources.mapNotNull { source ->
                source.name.takeIf(String::isNotBlank)?.let { sourceName ->
                    AnimeExtensionSource(
                        name = sourceName,
                        language = source.language.ifBlank { "und" },
                        id = source.id,
                        baseUrl = source.homeUrl.ifBlank { source.mirrorUrls.firstOrNull() },
                        contentWarning = source.contentWarning == NsfwWarning || source.contentWarning == MixedWarning,
                    )
                }
            },
            jarUrl = jar.takeIf(String::isNotBlank)?.let { resolveUrl(baseUrl, it) },
        )
    }

    private fun gunzipIfNeeded(bytes: ByteArray): ByteArray {
        if (bytes.size < 2 || bytes[0] != GzipMagic1 || bytes[1] != GzipMagic2) return bytes
        return GZIPInputStream(ByteArrayInputStream(bytes)).use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                if (total > MaxDecodedBytes) throw IOException("Decompressed extension index is too large")
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
    }

    private fun isProtobufIndex(url: String, payload: ByteArray): Boolean {
        if (url.substringBefore('?').endsWith(".pb", ignoreCase = true)) return true
        val first = payload.firstOrNull { !it.toInt().toChar().isWhitespace() } ?: return false
        return first != '['.code.toByte() && first != '{'.code.toByte()
    }

    private fun resolveUrl(base: String, value: String): String = try {
        URI(base).resolve(value).toString()
    } catch (_: Exception) {
        value
    }

    private fun resolveApkUrl(indexUrl: String, value: String): String {
        val uri = runCatching { URI(value) }.getOrNull()
        if (uri?.isAbsolute == true || value.startsWith("/")) return resolveUrl(indexUrl, value)
        // Older JSON repositories store only the APK filename and publish packages in /apk/.
        val apkPath = if ('/' !in value && '\\' !in value) "apk/$value" else value
        return resolveUrl(indexUrl, apkPath)
    }

    private fun JsonObject.string(vararg keys: String): String? = keys.firstNotNullOfOrNull { key ->
        (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf(String::isNotBlank)
    }

    private fun JsonObject.number(vararg keys: String): Long? = keys.firstNotNullOfOrNull { key ->
        val primitive = this[key] as? JsonPrimitive ?: return@firstNotNullOfOrNull null
        primitive.longOrNull ?: primitive.contentOrNull?.toLongOrNull()
    }

    private fun JsonObject.bool(vararg keys: String): Boolean? = keys.firstNotNullOfOrNull { key ->
        val primitive = this[key] as? JsonPrimitive ?: return@firstNotNullOfOrNull null
        primitive.booleanOrNull ?: primitive.contentOrNull?.let { value ->
            when (value.lowercase()) { "true", "1" -> true; "false", "0" -> false; else -> null }
        }
    }

    private companion object {
        val PackageName = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+")
        const val NsfwWarning = 3
        const val MixedWarning = 2
        const val MaxDecodedBytes = 8 * 1024 * 1024
        val GzipMagic1 = 0x1f.toByte()
        val GzipMagic2 = 0x8b.toByte()
    }
}
