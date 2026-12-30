package com.king_grey.yozora.data.remote.anilist.queries

/** Puts a show on the signed-in user's list, or changes it. [scoreRaw] is 0 to 100 whatever scoring the account uses; 0 clears it. */
val SaveEntryMutation: String = $$"""
mutation SaveEntry($mediaId: Int, $status: MediaListStatus, $progress: Int, $scoreRaw: Int) {
  SaveMediaListEntry(mediaId: $mediaId, status: $status, progress: $progress, scoreRaw: $scoreRaw) { id }
}
""".trimIndent()

/** The id of the user's list entry for a show: removing needs it, and it is not the show's id. */
val EntryIdQuery: String = $$"""
query EntryId($mediaId: Int) {
  Media(id: $mediaId) { mediaListEntry { id } }
}
""".trimIndent()

val DeleteEntryMutation: String = $$"""
mutation DeleteEntry($id: Int) {
  DeleteMediaListEntry(id: $id) { deleted }
}
""".trimIndent()

/** A show with where the signed-in user has got to in it, asked fresh before moving them on. */
val ProgressQuery: String = $$"""
query Progress($mediaId: Int) {
  Media(id: $mediaId) {
    id
    status
    episodes
    duration
    genres
    title { romaji english }
    coverImage { large extraLarge }
    mediaListEntry { status progress score(format: POINT_10_DECIMAL) }
  }
}
""".trimIndent()

/** Like [SaveEntryMutation] without the score, so whatever score is there stays. */
val SaveProgressMutation: String = $$"""
mutation SaveProgress($mediaId: Int, $status: MediaListStatus, $progress: Int) {
  SaveMediaListEntry(mediaId: $mediaId, status: $status, progress: $progress) { id }
}
""".trimIndent()
