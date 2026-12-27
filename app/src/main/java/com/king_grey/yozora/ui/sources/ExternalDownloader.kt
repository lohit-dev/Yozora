package com.king_grey.yozora.ui.sources

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Browser
import androidx.core.net.toUri
import com.king_grey.yozora.data.models.AnimeVideo

/** A download manager on this phone. Its package is also listed under queries in the manifest. */
data class DownloaderApp(val name: String, val packageName: String)

private val Downloaders = listOf(
    DownloaderApp("1DM+", "idm.internet.download.manager.plus"),
    DownloaderApp("1DM", "idm.internet.download.manager"),
    DownloaderApp("1DM Lite", "idm.internet.download.manager.adm.lite"),
    DownloaderApp("ADM Pro", "com.dv.adm.pay"),
    DownloaderApp("ADM", "com.dv.adm"),
)

fun installedDownloader(context: Context): DownloaderApp? = Downloaders.firstOrNull { app ->
    runCatching { context.packageManager.getPackageInfo(app.packageName, 0) }.isSuccess
}

/** Opens the manager's own add-download screen, with the headers the link needs. Never a browser. */
fun DownloaderApp.download(context: Context, title: String, video: AnimeVideo) {
    val name = title.replace(Regex("[\\\\/:*?\"<>|]"), " ").trim() + ".mp4"
    val headers = Bundle().apply { video.headers.forEach { (key, value) -> putString(key, value) } }
    val adm = packageName.startsWith("com.dv.adm")
    val intent = Intent(Intent.ACTION_VIEW).apply {
        if (adm) {
            component = ComponentName(packageName, "$packageName.AEditor")
            putExtra("com.dv.get.ACTION_LIST_ADD", "${video.url}<info>$name")
            // ADM rewrites anything that looks like a link inside a header.
            headers.keySet().toList().forEach { key -> headers.putString(key, headers.getString(key)?.replace("http", "h_ttp")) }
            putExtra("android.media.intent.extra.HTTP_HEADERS", headers)
        } else {
            component = ComponentName(packageName, "idm.internet.download.manager.Downloader")
            data = video.url.toUri()
            putExtra("extra_filename", name)
            putExtra("extra_headers", headers)
        }
    }
    context.startActivity(intent)
}

/** Hands the stream to a video player such as VLC or MX Player. The video type keeps browsers out of the list. */
fun openInOtherPlayer(context: Context, title: String, video: AnimeVideo) {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(video.url.toUri(), "video/*")
        putExtra("title", title)
        if (video.headers.isNotEmpty()) {
            // MX Player reads a flat list of names and values; others read the bundle.
            putExtra("headers", video.headers.flatMap { listOf(it.key, it.value) }.toTypedArray())
            putExtra(Browser.EXTRA_HEADERS, Bundle().apply { video.headers.forEach { (key, value) -> putString(key, value) } })
        }
    }
    context.startActivity(Intent.createChooser(intent, null))
}
