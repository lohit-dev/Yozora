package com.king_grey.yozora.data.models

import java.time.LocalDate

/** AniList's four seasons: Winter is January to March, and so on in threes. */
enum class Season {
    Winter, Spring, Summer, Fall;

    /** The name AniList's API uses. */
    val apiName: String get() = name.uppercase()

    companion object {
        fun of(date: LocalDate): Season = entries[(date.monthValue - 1) / 3]
    }
}
