package com.king_grey.yozora.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.net.toUri

/** Streaming apps by the site they belong to. Each is also listed under queries in the manifest. */
private val Apps = mapOf(
    "crunchyroll.com" to "com.crunchyroll.crunchyroid",
    "netflix.com" to "com.netflix.mediaclient",
    "primevideo.com" to "com.amazon.avod.thirdpartyclient",
    "amazon.com" to "com.amazon.avod.thirdpartyclient",
    "hulu.com" to "com.hulu.plus",
    "disneyplus.com" to "com.disney.disneyplus",
    "youtube.com" to "com.google.android.youtube",
    "youtu.be" to "com.google.android.youtube",
    "bilibili.tv" to "com.bstar.intl",
    "max.com" to "com.wbd.stream",
)

/**
 * Opens a link in the app it belongs to: on that page if the app takes the link, else on the app's home.
 * The browser is only for sites with no app here.
 */
fun openLink(context: Context, url: String) {
    // App links are only ever https, and older entries are written as http.
    val uri = url.replaceFirst("http://", "https://").toUri()
    val view = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val host = uri.host.orEmpty().lowercase()
    val app = Apps.entries.firstOrNull { host == it.key || host.endsWith("." + it.key) }?.value

    fun start(intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    if (app != null) {
        if (start(Intent(view).setPackage(app))) return
        context.packageManager.getLaunchIntentForPackage(app)?.let { if (start(it)) return }
    }
    if (Build.VERSION.SDK_INT >= 30 && start(Intent(view).addFlags(Intent.FLAG_ACTIVITY_REQUIRE_NON_BROWSER))) return
    start(view)
}
