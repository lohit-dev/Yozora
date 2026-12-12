package com.king_grey.yozora.data.remote.anilist

/**
 * Sign-in uses AniList's implicit grant: the app sends the user to the authorize page and AniList
 * redirects to yozora://auth with the token in the URL fragment. The grant needs no client secret,
 * so none ships in the app; the client id is public.
 */
object AniListAuth {
    private const val ClientId = "59811"

    const val AuthorizeUrl = "https://anilist.co/api/v2/oauth/authorize?client_id=$ClientId&response_type=token"

    /** The access token in a redirect fragment such as `access_token=abc&token_type=Bearer&expires_in=31536000`. */
    fun tokenFrom(fragment: String?): String? = fragment.orEmpty()
        .split('&')
        .map { it.split('=', limit = 2) }
        .firstOrNull { it.size == 2 && it[0] == "access_token" }
        ?.get(1)
        ?.takeIf { it.isNotBlank() }
}
