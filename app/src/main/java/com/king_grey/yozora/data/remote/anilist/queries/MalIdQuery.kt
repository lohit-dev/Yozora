package com.king_grey.yozora.data.remote.anilist.queries

val MalIdQuery: String = $$"""
query MalId($id: Int) {
  Media(id: $id, type: ANIME) { idMal }
}
""".trimIndent()
