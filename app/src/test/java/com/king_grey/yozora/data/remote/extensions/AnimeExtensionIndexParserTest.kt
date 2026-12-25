@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.king_grey.yozora.data.remote.extensions

import kotlinx.serialization.json.Json
import kotlinx.serialization.protobuf.ProtoBuf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

class AnimeExtensionIndexParserTest {
    private val parser = AnimeExtensionIndexParser(Json { ignoreUnknownKeys = true })

    @Test
    fun parsesLegacyJsonIndexAndResolvesRelativeApkUrls() {
        val index = """[
            {
              "name":"Sample Source",
              "pkg":"com.example.animeextension.en.sample",
              "apk":"apk/sample.apk",
              "lang":"en",
              "version":"14.2",
              "code":42,
              "libVersion":"14",
              "nsfw":0,
              "sources":[{"name":"Sample","lang":"en","id":123,"baseUrl":"https://sample.test"}]
            }
        ]""".trimIndent()

        val result = parser.parse(index.encodeToByteArray(), "https://repo.example/store/index.min.json")

        assertEquals(1, result.extensions.size)
        assertEquals("https://repo.example/store/apk/sample.apk", result.extensions.single().apkUrl)
        assertEquals(42L, result.extensions.single().versionCode)
        assertEquals(123L, result.extensions.single().sources.single().id)
        assertFalse(result.extensions.single().contentWarning)
    }

    @Test
    fun resolvesBareApkFilenamesToTheRepositoryApkDirectory() {
        val index = """[
            {"name":"Sample","pkg":"com.example.animeextension.en.sample","apk":"sample-v1.apk","version":"17.1","code":1}
        ]"""

        val result = parser.parse(index.encodeToByteArray(), "https://repo.example/repo/index.min.json")

        assertEquals("https://repo.example/repo/apk/sample-v1.apk", result.extensions.single().apkUrl)
    }

    @Test
    fun parsesStandardProtobufIndex() {
        val encoded = ProtoBuf.encodeToByteArray(
            ExtensionStoreIndexProto.serializer(),
            ExtensionStoreIndexProto(
                name = "Anime store",
                extensionList = ExtensionStoreListProto(
                    listOf(extension()),
                ),
            ),
        )

        val result = parser.parse(encoded, "https://repo.example/index.pb")

        assertEquals("com.example.animeextension.en.sample", result.extensions.single().packageName)
        assertEquals(8_123L, result.extensions.single().sources.single().id)
        assertEquals("https://repo.example/anime.apk", result.extensions.single().apkUrl)
    }

    @Test
    fun parsesLegacyProtobufSourceLayout() {
        val encoded = ProtoBuf.encodeToByteArray(
            LegacyExtensionStoreIndexProto.serializer(),
            LegacyExtensionStoreIndexProto(
                name = "Anime store",
                extensionList = LegacyExtensionStoreListProto(
                    listOf(legacyExtension()),
                ),
            ),
        )

        val result = parser.parse(gzip(encoded), "https://repo.example/index.pb")

        assertEquals(1, result.extensions.size)
        assertEquals("Sample", result.extensions.single().sources.single().name)
        assertEquals("en", result.extensions.single().sources.single().language)
        assertTrue(result.extensions.single().contentWarning)
    }

    @Test
    fun followsAProtobufIndexThatReferencesAnExternalExtensionList() {
        val indexBytes = ProtoBuf.encodeToByteArray(
            ExtensionStoreIndexProto.serializer(),
            ExtensionStoreIndexProto(extensionListUrl = "lists/extensions.pb"),
        )
        val parsedIndex = parser.parse(indexBytes, "https://repo.example/catalog/index.pb")
        val listBytes = ProtoBuf.encodeToByteArray(
            LegacyExtensionStoreListProto.serializer(),
            LegacyExtensionStoreListProto(listOf(legacyExtension())),
        )

        val extensions = parser.parseExternalList(gzip(listBytes), parsedIndex.externalListUrl!!)

        assertEquals("https://repo.example/catalog/lists/extensions.pb", parsedIndex.externalListUrl)
        assertEquals(8_123L, extensions.single().sources.single().id)
    }

    @Test
    fun parsesTheLiveSecozziGzipProtobufIndexFixture() {
        val bytes = requireNotNull(javaClass.getResourceAsStream("/extension-indexes/secozzi-index.pb.gz"))
            .use { it.readBytes() }

        val result = parser.parse(bytes, "https://github.com/Secozzi/aniyomi-extensions/raw/repo/index.pb")

        assertEquals(3, result.extensions.size)
        assertEquals("Jellyfin (1)", result.extensions.first().sources.first().name)
        assertTrue(result.extensions.all { it.apkUrl.startsWith("https://") })
    }

    private fun extension() = AnimeExtensionProto(
        name = "Sample",
        packageName = "com.example.animeextension.en.sample",
        resources = ExtensionResourcesProto(apkUrl = "anime.apk"),
        extensionLib = "17.0",
        versionCode = 9,
        versionName = "17.9",
        contentWarning = 1,
        sources = listOf(source()),
    )

    private fun legacyExtension(
        packageName: String = "com.example.animeextension.en.sample",
    ) = LegacyAnimeExtensionProto(
        name = "Sample",
        packageName = packageName,
        resources = ExtensionResourcesProto(apkUrl = "anime.apk"),
        extensionLib = "14.0",
        versionCode = 9,
        versionName = "14.9",
        contentWarning = 3,
        sources = listOf(source()),
    )

    private fun source() = ExtensionSourceProto(
        id = 8_123,
        name = "Sample",
        language = "en",
        homeUrl = "https://sample.test",
    )

    private fun gzip(bytes: ByteArray): ByteArray = ByteArrayOutputStream().also { output ->
        GZIPOutputStream(output).use { it.write(bytes) }
    }.toByteArray()
}
