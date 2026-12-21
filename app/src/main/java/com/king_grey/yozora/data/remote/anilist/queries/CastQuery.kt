package com.king_grey.yozora.data.remote.anilist.queries

/** One page of a show's whole cast: each character with the voice actors in Japanese and in English, main characters first. */
val CastQuery: String = $$"""
query Cast($id: Int, $page: Int) {
  Media(id: $id, type: ANIME) {
    title { romaji english }
    characters(sort: [ROLE, RELEVANCE, ID], page: $page, perPage: 25) {
      pageInfo { hasNextPage total }
      edges {
        role
        node { id name { userPreferred } image { large } }
        jp: voiceActors(language: JAPANESE, sort: [RELEVANCE, ID]) { id name { userPreferred } image { large } }
        en: voiceActors(language: ENGLISH, sort: [RELEVANCE, ID]) { id name { userPreferred } image { large } }
      }
    }
  }
}
""".trimIndent()

/** A character's page: who they are, the shows they are in (most popular first) and who voices them. */
val CharacterQuery: String = $$"""
query Character($id: Int) {
  Character(id: $id) {
    id
    name { full native }
    image { large }
    description(asHtml: false)
    age
    gender
    bloodType
    favourites
    dateOfBirth { month day }
    media(type: ANIME, sort: POPULARITY_DESC, perPage: 30) {
      edges {
        characterRole
        node { id format averageScore duration genres title { romaji english } coverImage { large extraLarge } }
        jp: voiceActors(language: JAPANESE, sort: [RELEVANCE, ID]) { id name { userPreferred } image { large } }
        en: voiceActors(language: ENGLISH, sort: [RELEVANCE, ID]) { id name { userPreferred } image { large } }
      }
    }
  }
}
""".trimIndent()

/** A voice actor's page: who they are and the characters they have voiced, in the most popular shows first. */
val StaffQuery: String = $$"""
query Staff($id: Int, $page: Int) {
  Staff(id: $id) {
    id
    name { full native }
    image { large }
    languageV2
    dateOfBirth { year month day }
    characterMedia(sort: POPULARITY_DESC, page: $page, perPage: 25) {
      pageInfo { total hasNextPage }
      edges {
        characters { id name { userPreferred } image { large } }
        node { id type format averageScore duration genres title { romaji english } coverImage { large extraLarge } }
      }
    }
  }
}
""".trimIndent()
