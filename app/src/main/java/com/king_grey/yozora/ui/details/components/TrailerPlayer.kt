package com.king_grey.yozora.ui.details.components

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.Trailer
import com.king_grey.yozora.ui.components.SurfaceIconButton
import com.king_grey.yozora.ui.theme.Yozora

/** What the site is told the page was opened from: embedded players refuse a request that names no one. */
private const val Referrer = "https://yozora.app"

/**
 * The trailer, played here: the site's own player page in a web view, 16:9 on black, over the whole screen including
 * behind the status bar. YouTube gives no stream the app could hand to its own player, so this is the one place a web
 * view is used. If the site refuses to play it, the page says so and offers to open it outside the app.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TrailerPlayer(trailer: Trailer, embed: String, onClose: () -> Unit) {
    val c = Yozora.colors
    val uri = LocalUriHandler.current
    var failed by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            Column(Modifier.align(Alignment.Center).fillMaxWidth()) {
                AndroidView(
                    factory = { context ->
                        WebView(context).apply {
                            setBackgroundColor(android.graphics.Color.BLACK)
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
                    // The page keeps playing until the view is destroyed, so it is, the moment the player closes.
                    onRelease = { view -> view.destroy() },
                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                )
                if (failed) {
                    Text(
                        stringResource(R.string.trailer_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = c.text2,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                }
                // Always there: some trailers the site will not play in another app's page, and this is then the way out.
                TextButton(onClick = { uri.openUri(trailer.url) }, modifier = Modifier.padding(horizontal = 8.dp)) {
                    Text(stringResource(R.string.trailer_open_outside), style = MaterialTheme.typography.labelLarge, color = c.text)
                }
            }
            SurfaceIconButton(
                icon = R.drawable.ic_close,
                contentDescription = stringResource(R.string.list_sheet_close),
                onClick = onClose,
                modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp),
            )
        }
    }
}
