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
