package com.king_grey.yozora.ui.account

import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import com.king_grey.yozora.data.remote.anilist.AniListAuth

/** Opens AniList's sign-in page in a Custom Tab. AniList sends the user back to MainActivity through yozora://auth. */
@Composable
fun rememberSignIn(): () -> Unit {
    val context = LocalContext.current
    return remember(context) {
        {
            val customTabsIntent = CustomTabsIntent.Builder().build().apply {
                intent.putExtra("android.support.customtabs.extra.ENABLE_INCOGNITO", true)
            }
            customTabsIntent.launchUrl(context, AniListAuth.AuthorizeUrl.toUri())
        }
    }
}
