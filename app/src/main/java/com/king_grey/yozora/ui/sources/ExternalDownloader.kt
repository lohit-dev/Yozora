package com.king_grey.yozora.ui.sources

import android.content.Context
import android.content.Intent
import com.king_grey.yozora.data.models.AnimeVideo

/** Shares the resolved stream with download managers such as IDM and 1DM. */
fun sendToExternalDownloader(context: Context, title: String, video: AnimeVideo) {
    val headers = video.headers.entries.joinToString("\r\n") { (name, value) -> "$name: $value" }
    val share = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, video.url)
        putExtra(Intent.EXTRA_TITLE, "$title · ${video.quality}")
        if (headers.isNotBlank()) {
            putExtra("headers", headers)
            video.headers.entries.firstOrNull { it.key.equals("Referer", ignoreCase = true) }
                ?.let { putExtra("referer", it.value) }
            video.headers.entries.firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }
                ?.let { putExtra("user-agent", it.value) }
            video.headers.entries.firstOrNull { it.key.equals("Cookie", ignoreCase = true) }
                ?.let { putExtra("cookie", it.value) }
        }
    }
    context.startActivity(Intent.createChooser(share, "Send to download manager"))
}
