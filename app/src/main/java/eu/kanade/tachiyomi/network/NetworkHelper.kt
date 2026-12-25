package eu.kanade.tachiyomi.network

import okhttp3.OkHttpClient

/** Host network bridge expected by the shared anime source API. */
class NetworkHelper(val client: OkHttpClient) {
    @Deprecated("The regular client handles Cloudflare challenges")
    val cloudflareClient: OkHttpClient get() = client

    fun defaultUserAgentProvider(): String =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36"
}
