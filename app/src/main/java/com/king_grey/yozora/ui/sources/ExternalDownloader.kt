package com.king_grey.yozora.ui.sources

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Browser
import androidx.core.net.toUri
import com.king_grey.yozora.data.models.AnimeVideo

/** Sends the resolved stream to external download managers such as IDM and 1DM via a proper download Intent. */
fun sendToExternalDownloader(context: Context, title: String, video: AnimeVideo) {
    val headers = video.headers
    val intent = Intent(Intent.ACTION_VIEW, video.url.toUri()).apply {
        putExtra(Intent.EXTRA_TITLE, "$title · ${video.quality}")
        if (headers.isNotEmpty()) {
            val bundle = Bundle()
            headers.forEach { (key, value) ->
                bundle.putString(key, value)
            }
            putExtra(Browser.EXTRA_HEADERS, bundle)
            val headersString = headers.entries.joinToString("\r\n") { (name, value) -> "$name: $value" }
            putExtra("headers", headersString)
            headers.entries.firstOrNull { (key, _) -> key.equals("Referer", ignoreCase = true) }?.let { (_, value) -> putExtra("referer", value) }
            headers.entries.firstOrNull { (key, _) -> key.equals("User-Agent", ignoreCase = true) }?.let { (_, value) -> putExtra("user-agent", value) }
            headers.entries.firstOrNull { (key, _) -> key.equals("Cookie", ignoreCase = true) }?.let { (_, value) -> putExtra("cookie", value) }
        }
    }
    context.startActivity(Intent.createChooser(intent, "Download with"))
}
