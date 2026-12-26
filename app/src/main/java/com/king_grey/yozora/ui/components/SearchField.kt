package com.king_grey.yozora.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.king_grey.yozora.R
import com.king_grey.yozora.ui.theme.Yozora
import com.king_grey.yozora.ui.theme.Corners
import kotlinx.coroutines.flow.drop

/**
 * The design's field: 16 dp corner on the surface colour with a hairline, a search icon, and a clear button once typing.
 * It keeps its own text and cursor and tells the view model about changes; the view model's copy comes back a moment
 * later, and taking that back would put the cursor at the front. It only takes the view model's text when that was
 * changed from outside (the back arrow emptying it), which [latest] tells apart from a copy that is merely late.
 */
@Composable
fun YozoraSearchField(
    query: String,
    latest: () -> String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    hint: String,
    height: Dp,
    bare: Boolean = false,
    modifier: Modifier = Modifier,
    /** Off for a search box that sits on a page and should not raise the keyboard on arrival. */
    autoFocus: Boolean = true,
) {
    val c = Yozora.colors
    val focus = remember { FocusRequester() }
    val currentOnQueryChange by rememberUpdatedState(onQueryChange)
    // Once per visit to the tab, not on every return from a show's page.
    var asked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (autoFocus && !asked) {
            asked = true
            focus.requestFocus()
        }
    }
    val field = rememberTextFieldState(initialText = query)
    LaunchedEffect(query) {
        val now = latest()
        if (now != field.text.toString()) {
            field.edit {
                replace(0, length, now)
                selection = TextRange(now.length)
            }
        }
    }
    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }
            .drop(1)
            .collect { currentOnQueryChange(it) }
    }
    Surface(
        modifier = modifier.fillMaxWidth().height(height),
        shape = if (bare) RoundedCornerShape(0.dp) else RoundedCornerShape(Corners.Control),
        color = if (bare) Color.Transparent else c.surface,
        border = if (bare) null else BorderStroke(1.dp, c.text.copy(alpha = 0.10f)),
    ) {
        Row(Modifier.padding(horizontal = if (bare) 0.dp else 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = c.text2, modifier = Modifier.size(22.dp))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (field.text.isEmpty()) {
                    Text(hint, style = MaterialTheme.typography.bodyLarge, color = c.text2, maxLines = 1)
                }
                BasicTextField(
                    state = field,
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    lineLimits = androidx.compose.foundation.text.input.TextFieldLineLimits.SingleLine,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.text),
                    cursorBrush = SolidColor(c.text),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    onKeyboardAction = { onSearch() },
                )
            }
            AnimatedVisibility(visible = field.text.isNotEmpty(), enter = scaleIn(spring(stiffness = Spring.StiffnessMedium), initialScale = 0.5f) + fadeIn(), exit = scaleOut(targetScale = 0.5f) + fadeOut()) {
                Surface(
                    onClick = {
                        field.edit {
                            replace(0, length, "")
                            selection = TextRange.Zero
                        }
                    },
                    modifier = Modifier.size(28.dp),
                    shape = CircleShape,
                    color = Color.Transparent,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.library_search_clear), tint = c.text2, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

/** Lowers the keyboard as soon as the user drags the list under it: the results are what they want to see now. */
fun Modifier.clearFocusOnScroll(focus: FocusManager): Modifier = nestedScroll(
    object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source == NestedScrollSource.UserInput && available != Offset.Zero) focus.clearFocus()
            return Offset.Zero
        }
    },
)
