@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.king_grey.yozora.data.remote.extensions

import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

/** Standard protobuf index layout, with source entries at extension field 8. */
@Serializable
internal data class ExtensionStoreIndexProto(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val badgeLabel: String = "",
    @ProtoNumber(3) val signingKey: String = "",
    @ProtoNumber(4) val contact: ExtensionContactProto = ExtensionContactProto(),
    @ProtoNumber(101) val extensionList: ExtensionStoreListProto? = null,
    @ProtoNumber(102) val extensionListUrl: String? = null,
)

@Serializable
internal data class LegacyExtensionStoreIndexProto(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val badgeLabel: String = "",
    @ProtoNumber(3) val signingKey: String = "",
    @ProtoNumber(4) val contact: ExtensionContactProto = ExtensionContactProto(),
    @ProtoNumber(101) val extensionList: LegacyExtensionStoreListProto? = null,
    @ProtoNumber(102) val extensionListUrl: String? = null,
)

@Serializable
internal data class ExtensionStoreListProto(
    @ProtoNumber(1) val extensions: List<AnimeExtensionProto> = emptyList(),
)

@Serializable
internal data class AnimeExtensionProto(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val packageName: String = "",
    @ProtoNumber(3) val resources: ExtensionResourcesProto = ExtensionResourcesProto(),
    @ProtoNumber(4) val extensionLib: String = "",
    @ProtoNumber(5) val versionCode: Long = 0,
    @ProtoNumber(6) val versionName: String = "",
    @ProtoNumber(7) val contentWarning: Int = 0,
    @ProtoNumber(8) val sources: List<ExtensionSourceProto> = emptyList(),
)

/** One older store format places source entries at field 9. */
@Serializable
internal data class LegacyExtensionStoreListProto(
    @ProtoNumber(1) val extensions: List<LegacyAnimeExtensionProto> = emptyList(),
)

@Serializable
internal data class LegacyAnimeExtensionProto(
    @ProtoNumber(1) val name: String = "",
    @ProtoNumber(2) val packageName: String = "",
    @ProtoNumber(3) val resources: ExtensionResourcesProto = ExtensionResourcesProto(),
    @ProtoNumber(4) val extensionLib: String = "",
    @ProtoNumber(5) val versionCode: Long = 0,
    @ProtoNumber(6) val versionName: String = "",
    @ProtoNumber(7) val contentWarning: Int = 0,
    @ProtoNumber(9) val sources: List<ExtensionSourceProto> = emptyList(),
)

@Serializable
internal data class ExtensionResourcesProto(
    @ProtoNumber(1) val apkUrl: String = "",
    @ProtoNumber(2) val iconUrl: String = "",
    @ProtoNumber(501) val jarUrl: String = "",
)

@Serializable
internal data class ExtensionSourceProto(
    @ProtoNumber(1) val id: Long = 0,
    @ProtoNumber(2) val name: String = "",
    @ProtoNumber(3) val language: String = "",
    @ProtoNumber(4) val homeUrl: String = "",
    @ProtoNumber(5) val mirrorUrls: List<String> = emptyList(),
    @ProtoNumber(6) val contentWarning: Int = 0,
)

@Serializable
internal data class ExtensionContactProto(
    @ProtoNumber(1) val website: String = "",
    @ProtoNumber(2) val discord: String = "",
)
