package com.king_grey.yozora.ui.details.components

import android.annotation.SuppressLint
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.SurfaceIconButton

/**
 * The trailer, played here: the site's own player page in a web view on a black screen. There is no stream the app
 * could hand to its own player (YouTube does not give one out), so this is the one place a web view is used.
 * [embed] is the site's embed address; the page is loaded under the site's own address so it will play.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun TrailerPlayer(embed: String, onClose: () -> Unit) {
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(
                factory = { context ->
                    WebView(context).apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                        settings.javaScriptEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        webChromeClient = WebChromeClient()
                        webViewClient = WebViewClient()
                        val page = "<html><body style=\"margin:0;background:#000\">" +
                            "<iframe src=\"$embed\" style=\"position:absolute;inset:0;width:100%;height:100%;border:0\" " +
                            "allow=\"autoplay; encrypted-media; picture-in-picture\" allowfullscreen></iframe></body></html>"
                        loadDataWithBaseURL("https://www.youtube.com", page, "text/html", "utf-8", null)
                    }
                },
                // The page keeps playing until the view is destroyed, so it is, the moment the player closes.
                onRelease = { view -> view.destroy() },
                modifier = Modifier.align(Alignment.Center).fillMaxWidth().aspectRatio(16f / 9f),
            )
            SurfaceIconButton(
                icon = R.drawable.ic_close,
                contentDescription = stringResource(R.string.list_sheet_close),
                onClick = onClose,
                modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp),
            )
        }
    }
}
