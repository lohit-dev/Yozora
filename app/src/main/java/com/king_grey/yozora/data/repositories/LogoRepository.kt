package com.king_grey.yozora.data.repositories

/** Title logos: the show's name as artwork. */
interface LogoRepository {
    /**
     * The logo of AniList show [id], whose AniList format is [format]. Null when there is none, no TMDB token was built
     * in, or it could not be fetched in a few seconds: a logo is never worth failing or holding up a screen for.
     */
    suspend fun logo(id: Long, format: String?): String?
}
