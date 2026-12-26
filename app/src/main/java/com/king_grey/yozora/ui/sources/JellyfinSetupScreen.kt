package com.king_grey.yozora.ui.sources

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.components.PillButton
import com.king_grey.yozora.ui.settings.components.SettingsTopBar
import com.king_grey.yozora.ui.theme.Corners
import com.king_grey.yozora.ui.theme.Space
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.YozoraTheme

@Composable
fun JellyfinSetupScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Yozora.colors
    val address = rememberTextFieldState()
    val username = rememberTextFieldState()
    val password = rememberTextFieldState()

    Column(modifier.fillMaxSize().background(c.bg).imePadding()) {
        SettingsTopBar(stringResource(R.string.jellyfin_setup_title), onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().navigationBarsPadding().padding(horizontal = Space.Page, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.jellyfin_setup_heading), style = MaterialTheme.typography.headlineSmall, color = c.text)
                Text(stringResource(R.string.jellyfin_setup_body), style = MaterialTheme.typography.bodyMedium, color = c.text2)
            }
            Surface(
                shape = RoundedCornerShape(Corners.Card),
                color = c.surface,
                border = BorderStroke(1.dp, c.text.copy(alpha = 0.08f)),
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    SetupField(
                        label = stringResource(R.string.jellyfin_server_address),
                        state = address,
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Next,
                        placeholder = "https://jellyfin.example.com",
                    )
                    SetupField(
                        label = stringResource(R.string.jellyfin_username),
                        state = username,
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next,
                    )
                    SetupField(
                        label = stringResource(R.string.jellyfin_password),
                        state = password,
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                        password = true,
                    )
                }
            }
            Text(
                stringResource(R.string.jellyfin_setup_unavailable),
                style = MaterialTheme.typography.bodySmall,
                color = c.text2,
            )
            PillButton(
                stringResource(R.string.jellyfin_connect),
                onClick = {},
                filled = true,
                enabled = false,
            )
        }
    }
}

@Composable
private fun SetupField(
    label: String,
    state: TextFieldState,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    placeholder: String = "",
    password: Boolean = false,
) {
    val c = Yozora.colors
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = c.text)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Corners.Control),
            color = c.surface2,
            border = BorderStroke(1.dp, c.text.copy(alpha = 0.08f)),
        ) {
            val decorator = TextFieldDecorator { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (state.text.isEmpty() && placeholder.isNotEmpty()) {
                        Text(placeholder, style = MaterialTheme.typography.bodyMedium, color = c.text2)
                    }
                    inner()
                }
            }
            val fieldModifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp)
            val style = MaterialTheme.typography.bodyMedium.copy(color = c.text)
            val options = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction, autoCorrectEnabled = false)
            if (password) {
                BasicSecureTextField(
                    state = state,
                    modifier = fieldModifier,
                    textStyle = style,
                    keyboardOptions = options,
                    cursorBrush = SolidColor(c.text),
                    decorator = decorator,
                )
            } else {
                BasicTextField(
                    state = state,
                    modifier = fieldModifier,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = options,
                    textStyle = style,
                    cursorBrush = SolidColor(c.text),
                    decorator = decorator,
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0B0B0A, widthDp = 390, heightDp = 844)
@Composable
private fun JellyfinSetupScreenPreview() {
    YozoraTheme { JellyfinSetupScreen(onBack = {}) }
}
