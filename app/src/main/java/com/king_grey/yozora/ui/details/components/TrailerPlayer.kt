package com.king_grey.yozora.ui.details.components

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.king_grey.yozora.ui.components.openLink
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.Trailer
import com.king_grey.yozora.ui.components.SurfaceIconButton
import com.king_grey.yozora.ui.theme.Yozora
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView

/** What the site is told the page was opened from: embedded players refuse a request that names no one. */
private const val Referrer = "https://yozora.app"

/**
 * The trailer, played right where its picture was: YouTube uses its IFrame player wrapper and other supported sites
 * use their embed page, in a 16:9 frame. YouTube gives no stream the app could hand to its own player. If a site
 * refuses to play it, the frame says so; "Open outside the app" is always under it. [onStop] runs when the user closes
 * it and when it leaves the screen, so the page behind never stays dimmed for a trailer that is gone.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TrailerPlayer(trailer: Trailer, embed: String, onStop: () -> Unit, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val youtubeVideoId = remember(embed) {
        Uri.parse(embed).takeIf { it.host == "www.youtube.com" && it.pathSegments.size >= 2 && it.pathSegments[0] == "embed" }
            ?.pathSegments?.get(1)
    }
    var failed by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose(onStop) }
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)) {
            if (youtubeVideoId != null) {
                AndroidView(
                    factory = { context ->
                        YouTubePlayerView(context).apply {
                            enableAutomaticInitialization = false
                            lifecycle.addObserver(this)
                            val options = IFramePlayerOptions.Builder(context).controls(1).rel(0).build()
                            initialize(
                                object : AbstractYouTubePlayerListener() {
                                    override fun onReady(youTubePlayer: YouTubePlayer) {
                                        youTubePlayer.loadVideo(youtubeVideoId, 0f)
                                    }
                                },
                                true,
                                options,
                            )
                        }
                    },
                    onRelease = {
                        lifecycle.removeObserver(it)
                        it.release()
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                AndroidView(
                    factory = { context ->
                        WebView(context).apply {
                            setBackgroundColor(android.graphics.Color.TRANSPARENT)
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                                    if (request.isForMainFrame) failed = true
                                }
                            }
                            loadUrl("$embed&origin=$Referrer", mapOf("Referer" to Referrer))
                        }
                    },
                    onRelease = { view -> view.destroy() },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            // Rounded corners are painted over the square video in the page's colour. Clipping the web view itself to a
            // rounded shape puts it in an offscreen layer, and the video, which the GPU draws apart from the page, goes black.
            val page = c.bg
            Box(
                Modifier.matchParentSize().drawBehind {
                    val radius = 16.dp.toPx()
                    val whole = Rect(Offset.Zero, size)
                    drawPath(
                        Path().apply {
                            fillType = PathFillType.EvenOdd
                            addRect(whole)
                            addRoundRect(RoundRect(whole, CornerRadius(radius)))
                        },
                        page,
                    )
                },
            )
            SurfaceIconButton(
                icon = R.drawable.ic_close,
                contentDescription = stringResource(R.string.trailer_close),
                onClick = onStop,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                size = 36.dp,
                iconSize = 18.dp,
            )
        }
        if (failed) {
            Text(
                stringResource(R.string.trailer_failed),
                style = MaterialTheme.typography.bodyMedium,
                color = c.text2,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
        // Always there: some trailers the site will not play in another app's page, and this is then the way out.
        TextButton(onClick = { openLink(context, trailer.url) }) {
            Text(stringResource(R.string.trailer_open_outside), style = MaterialTheme.typography.labelLarge, color = c.text)
        }
    }
}
