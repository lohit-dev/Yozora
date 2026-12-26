package com.king_grey.yozora.ui.sources

import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Yozora
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Shows the installed extension APK's artwork, with the standard source icon as a fallback. */
@Composable
internal fun SourceIconTile(source: SourceUi, modifier: Modifier = Modifier, size: Int = 44) {
    val c = Yozora.colors
    val context = LocalContext.current
    val bitmap = produceState<Bitmap?>(initialValue = null, source.iconPath) {
        value = withContext(Dispatchers.IO) {
            source.iconPath?.let { path -> loadExtensionIcon(context.packageManager, path) }
        }
    }.value
    val shape = RoundedCornerShape(Corners.Control)

    if (bitmap == null) {
        IconTile(source.kind.icon, modifier, size)
    } else {
        Box(
            modifier.size(size.dp).clip(shape).background(c.surface2),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize().clip(shape),
            )
        }
    }
}

@Suppress("DEPRECATION")
private fun loadExtensionIcon(packageManager: PackageManager, apkPath: String): Bitmap? = runCatching {
    val packageInfo = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
        packageManager.getPackageArchiveInfo(
            apkPath,
            PackageManager.PackageInfoFlags.of(PackageManager.GET_ACTIVITIES.toLong()),
        )
    } else {
        packageManager.getPackageArchiveInfo(apkPath, PackageManager.GET_ACTIVITIES)
    } ?: return null
    val applicationInfo = packageInfo.applicationInfo ?: return null
    applicationInfo.sourceDir = apkPath
    applicationInfo.publicSourceDir = apkPath
    val drawable = applicationInfo.loadIcon(packageManager)
    val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 96
    val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 96
    createBitmap(width, height).also { bitmap ->
        drawable.setBounds(0, 0, width, height)
        drawable.draw(Canvas(bitmap))
    }
}.getOrNull()
