package com.king_grey.yozora.ui.placeholder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.king_grey.yozora.ui.theme.Yozora

/** Stand-in until the real screen is built. */
@Composable
fun PlaceholderScreen(title: String, modifier: Modifier = Modifier) {
    val c = Yozora.colors
    Box(modifier.fillMaxSize().background(c.bg), contentAlignment = Alignment.Center) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = c.text2)
    }
}
