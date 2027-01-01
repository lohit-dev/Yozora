package com.king_grey.yozora.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

/**
 * The newest [value], for callbacks the system keeps hold of. rememberUpdatedState keeps the old one when the new
 * one compares equal, as two references to a local function can, which left buttons driving a released player.
 */
internal class Latest<T>(var value: T)

@Composable
internal fun <T> rememberLatest(value: T): Latest<T> = remember { Latest(value) }.also { it.value = value }
