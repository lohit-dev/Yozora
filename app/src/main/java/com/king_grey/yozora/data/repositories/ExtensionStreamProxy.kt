package com.king_grey.yozora.data.repositories

import eu.kanade.tachiyomi.animesource.AnimeSource
import fi.iki.elonen.NanoHTTPD
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.io.FilterInputStream
import java.io.InputStream

/** Replaces the extension framework's localhost:1 placeholder and delegates stream work to its client. */
internal class ExtensionStreamProxy(
    private val sourceForId: (Long) -> AnimeSource?,
) : NanoHTTPD("127.0.0.1", Port) {

    fun startIfNeeded() {
        if (!isAlive) start(SOCKET_READ_TIMEOUT, true)
    }

    fun replacePlaceholder(url: String): String {
        val parsed = runCatching { url.toHttpUrl() }.getOrNull() ?: return url
        if (parsed.host != "localhost" || parsed.port != 1 || parsed.pathSegments.firstOrNull() != "_kp") return url
        startIfNeeded()
        return parsed.newBuilder().host("127.0.0.1").port(listeningPort).build().toString()
    }

    override fun serve(session: IHTTPSession): Response {
        val query = session.queryParameterString.orEmpty()
        val requested = try {
            "http://localhost:1${android.net.Uri.encode(session.uri, "/")}".toHttpUrl().newBuilder()
                .encodedQuery(query.takeIf(String::isNotBlank))
                .build()
        } catch (error: Exception) {
            android.util.Log.w(
                "ExtensionStreamProxy",
                "Could not parse proxy request: ${error.javaClass.simpleName}: ${error.message}; pathLength=${session.uri.length}; queryLength=${query.length}",
            )
            return response(Response.Status.BAD_REQUEST, "Invalid stream URL")
        }
        if (requested.pathSegments.firstOrNull() != "_kp") return response(Response.Status.NOT_FOUND, "Unknown stream route")
        val sourceId = requested.pathSegments.getOrNull(1)?.toLongOrNull()
            ?: return response(Response.Status.BAD_REQUEST, "Missing source id")
        android.util.Log.d(
            "ExtensionStreamProxy",
            "Forwarding ${session.method} to extension source $sourceId at ${requested.encodedPath}; queryParameters=${requested.queryParameterNames.size}",
        )
        val source = sourceForId(sourceId) ?: return response(Response.Status.NOT_FOUND, "Source is no longer installed")
        val client = source.extensionClient()
            ?: return response(Response.Status.INTERNAL_ERROR, "Source client is unavailable")

        return try {
            val request = Request.Builder().url(requested).apply {
                session.headers.forEach { (name, value) ->
                    if (name !in HOP_BY_HOP_HEADERS && name != "host" && name != "content-length") {
                        header(name, value)
                    }
                }
                method(session.method.name, null)
            }.build()
            val upstream = client.newCall(request).execute()
            android.util.Log.d(
                "ExtensionStreamProxy",
                "Extension client returned HTTP ${upstream.code} ${upstream.message}; contentType=${upstream.body.contentType()}; path=${upstream.request.url.encodedPath}",
            )
            val body = upstream.body
            val contentType = body.contentType()?.toString() ?: "application/octet-stream"
            if (contentType.contains("mpegurl", ignoreCase = true) && session.method != Method.HEAD) {
                val localHost = "127.0.0.1:$listeningPort"
                val playlist = body.string().replace("localhost:1", localHost)
                return newFixedLengthResponse(
                    Response.Status.lookup(upstream.code),
                    contentType,
                    playlist,
                ).also { result ->
                    RESPONSE_HEADERS.forEach { name -> upstream.header(name)?.let { result.addHeader(name, it) } }
                    upstream.close()
                }
            }
            val stream = ResponseBodyInputStream(body.byteStream(), upstream)
            val result = if (body.contentLength() >= 0L) {
                newFixedLengthResponse(
                    Response.Status.lookup(upstream.code),
                    contentType,
                    stream,
                    body.contentLength(),
                )
            } else {
                newChunkedResponse(
                    Response.Status.lookup(upstream.code),
                    contentType,
                    stream,
                )
            }
            RESPONSE_HEADERS.forEach { name -> upstream.header(name)?.let { result.addHeader(name, it) } }
            result
        } catch (error: Exception) {
            response(Response.Status.INTERNAL_ERROR, error.message ?: "Stream request failed")
        }
    }

    private fun AnimeSource.extensionClient(): OkHttpClient? = runCatching {
        javaClass.methods.firstOrNull { it.name == "getClient" && it.parameterCount == 0 }
            ?.invoke(this) as? OkHttpClient
    }.getOrNull()

    private fun response(status: Response.Status, message: String): Response =
        newFixedLengthResponse(status, "text/plain; charset=utf-8", message).also {
            val reason = when (message) {
                "Invalid stream URL" -> "invalid URL syntax"
                "Missing source id" -> "missing source id in proxy path"
                "Unknown stream route" -> "unexpected proxy route"
                else -> "source/client lookup failed"
            }
            android.util.Log.w("ExtensionStreamProxy", "Proxy returned HTTP ${status.requestStatus}: $reason")
        }

    private class ResponseBodyInputStream(
        input: InputStream,
        private val upstream: okhttp3.Response,
    ) : FilterInputStream(input) {
        override fun close() {
            try {
                super.close()
            } finally {
                upstream.close()
            }
        }
    }

    private companion object {
        const val Port = 18_087
        val HOP_BY_HOP_HEADERS = setOf("connection", "keep-alive", "proxy-connection", "te", "trailer", "transfer-encoding", "upgrade")
        val RESPONSE_HEADERS = listOf("Accept-Ranges", "Cache-Control", "Content-Disposition", "Content-Range", "ETag", "Last-Modified")
    }
}
