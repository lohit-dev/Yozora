package com.king_grey.yozora.utils

/** The enum whose name matches this string, or [default] when missing or unknown. */
internal inline fun <reified E : Enum<E>> String?.toEnumOr(default: E): E =
    enumValues<E>().firstOrNull { it.name == this } ?: default
