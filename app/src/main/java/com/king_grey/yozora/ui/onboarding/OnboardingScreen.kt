package com.king_grey.yozora.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraTheme

/**
 * First screen. Poster wall, one line of copy, two buttons.
 * Both buttons lead to Home; "Continue with AniList" will start the sign-in later.
 */
@Composable
fun OnboardingScreen(
    onContinueWithAniList: () -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    Box(modifier.fillMaxSize().background(c.bg)) {
        PosterWall(Modifier.align(Alignment.TopCenter))

        // Fade the wall into the page so the copy sits on a clean background.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.30f to Color.Transparent,
                        0.62f to c.bg,
                        1.00f to c.bg,
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 20.dp),
        ) {
            Text(
                text = "Every anime.\nOne calm place.",
                style = MaterialTheme.typography.headlineLarge.copy(fontSize = 36.sp, lineHeight = 39.sp),
                color = c.text,
            )
            Text(
                text = "Browse seasons, keep your list in sync and pick up exactly where you stopped, on any device.",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp, lineHeight = 21.sp),
                color = c.text2,
                modifier = Modifier.padding(top = 12.dp),
            )
            OnboardingButton(
                label = "Continue with AniList",
                filled = true,
                onClick = onContinueWithAniList,
                modifier = Modifier.padding(top = 22.dp),
            )
            OnboardingButton(
                label = "Skip for now",
                filled = false,
                onClick = onSkip,
                modifier = Modifier.padding(top = 10.dp),
            )
            Text(
                text = "Syncs progress, scores and lists. Uses Kitsu if AniList is down.",
                style = MaterialTheme.typography.bodySmall,
                color = c.text2,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            )
        }
    }
}

@Composable
private fun OnboardingButton(
    label: String,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val container = if (filled) c.btn else c.surface2
    val content = if (filled) c.onBtn else c.text
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(container)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (filled) {
            Icon(Icons.Outlined.Person, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            Box(Modifier.size(8.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge, color = content)
    }
}

/**
 * Three columns of posters, each shifted by a different amount so the wall feels loose.
 * The tiles are plain tinted blocks for now; they become real AniList covers once the data layer exists.
 */
@Composable
private fun PosterWall(modifier: Modifier = Modifier) {
    val c = Yozora.colors
    // Shift of each column, and how strongly each tile is tinted toward the text colour.
    val shifts = listOf((-30).dp, (-130).dp, (-70).dp)
    val tints = listOf(
        listOf(0.10f, 0.16f, 0.08f, 0.13f),
        listOf(0.14f, 0.08f, 0.17f, 0.11f),
        listOf(0.09f, 0.15f, 0.12f, 0.07f),
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(560.dp)
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        shifts.forEachIndexed { col, shift ->
            Column(
                modifier = Modifier.weight(1f).offset(y = shift),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                tints[col].forEach { tint ->
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(lerp(c.surface2, c.text, tint)),
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, widthDp = 390, heightDp = 844)
@Composable
private fun OnboardingPreview() {
    YozoraTheme {
        OnboardingScreen(onContinueWithAniList = {}, onSkip = {})
    }
}
