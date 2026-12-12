package com.king_grey.yozora.data.remote.anilist

import java.io.IOException

/**
 * Anything that stops an AniList request from giving data: no network, a non-200 reply, or GraphQL errors.
 * [retryAfterSeconds] is set on a 429, from the Retry-After header.
 */
class AniListException(message: String, val retryAfterSeconds: Long? = null, cause: Throwable? = null) : IOException(message, cause)
