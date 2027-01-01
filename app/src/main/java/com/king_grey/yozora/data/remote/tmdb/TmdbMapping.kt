package com.king_grey.yozora.data.remote.tmdb

private const val ImageBase = "https://image.tmdb.org/t/p/w500"

/** English first, then a logo with no language, then the Japanese one. */
private val LogoLanguages = listOf("en", null, "ja")

/**
 * "tv" or "movie": TMDB numbers the two separately, so asking the wrong one can return another show's logo.
 * [format] is AniList's. An OVA or special can be either, and only the TV ones come with a season.
 */
fun TmdbIds.mediaType(format: String?): String {
    if (season != null) return "tv"
    if (format == "TV" || format == "TV_SHORT") return "tv"
    return "movie"
}

/** The best voted logo in the first language that has one. SVGs are left out because Coil is set up without them. */
fun TmdbImages.bestLogo(): String? {
    val usable = logos.filterNot { it.filePath.endsWith(".svg", ignoreCase = true) }
    for (language in LogoLanguages) {
        val best = usable.filter { it.language == language }.maxByOrNull { it.voteAverage }
        if (best != null) return ImageBase + best.filePath
    }
    return null
}
