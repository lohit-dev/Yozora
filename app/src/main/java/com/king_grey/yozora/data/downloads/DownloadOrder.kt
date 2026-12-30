package com.king_grey.yozora.data.downloads

import kotlinx.serialization.Serializable

/** When a show came out and which shows it belongs with, kept so downloads can be put in order offline. */
@Serializable
data class ReleaseInfo(
    /** AniList's id, or null when AniList does not know the show. */
    val id: Long? = null,
    /** Year, month and day as one number (20061216). Null when not announced. */
    val date: Int? = null,
    /** Ids of the shows AniList relates to this one. */
    val family: List<Long> = emptyList(),
    val movie: Boolean = false,
)

/** What ordering needs to know about one downloaded show. */
data class ShowRelease(val title: String, val titleId: Long?, val release: ReleaseInfo?)

/** Shows that belong together, earliest first. */
data class ShowCollection(val name: String, val shows: List<String>)

private val SubtitleMark = Regex("(:\\s|\\s[-–—~]\\s?)")
private val Bracketed = Regex("\\([^)]*\\)")
private val Numbering = Regex("\\b(the movie|movie|film|season|part|cour)\\b\\s*\\d*|\\b\\d+(st|nd|rd|th) season\\b", RegexOption.IGNORE_CASE)
private val TrailingNumber = Regex("\\s+(\\d+|II|III|IV|V|VI)$")
private val Digits = Regex("\\d+")
private val Blank = Regex("\\s+")

/** The franchise a title names: "Bleach Movie 2: The DiamondDust Rebellion" is Bleach. */
internal fun franchiseName(title: String): String {
    val head = title.replace(Bracketed, " ").split(SubtitleMark, limit = 2).first()
    val name = head.replace(Numbering, " ").replace(Blank, " ").trim().replace(TrailingNumber, "").trim()
    return name.ifEmpty { title.trim() }
}

/**
 * Puts shows of one franchise side by side and in the order they were released, so nothing else comes between them.
 * Two shows belong together when their names share a franchise, or AniList relates them, even through a show
 * that was not downloaded. Collections are listed by name.
 */
fun franchiseShelves(shows: List<ShowRelease>): List<ShowCollection> {
    val parent = IntArray(shows.size) { it }
    fun root(i: Int): Int = if (parent[i] == i) i else root(parent[i]).also { parent[i] = it }
    val owner = HashMap<String, Int>()
    shows.forEachIndexed { index, show ->
        val keys = buildList {
            add("name:" + franchiseName(show.title).lowercase())
            (show.titleId ?: show.release?.id)?.let { add("id:$it") }
            show.release?.family?.forEach { add("id:$it") }
        }
        keys.forEach { key ->
            val other = owner.getOrPut(key) { index }
            parent[root(index)] = root(other)
        }
    }
    val order = compareBy<ShowRelease>(
        { it.release?.date ?: Int.MAX_VALUE },
        { Digits.find(it.title)?.value?.toIntOrNull() ?: 0 },
        { it.title.lowercase() },
    )
    return shows.indices.groupBy(::root).values
        .map { members ->
            val sorted = members.map { shows[it] }.sortedWith(order)
            val name = if (sorted.size == 1) sorted[0].title else sorted.map { franchiseName(it.title) }.minBy { it.length }
            ShowCollection(name, sorted.map { it.title })
        }
        .sortedBy { it.name.lowercase() }
}
