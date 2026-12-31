package com.king_grey.yozora.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import android.net.Uri
import com.king_grey.yozora.R
import com.king_grey.yozora.data.models.CatalogSource

object Routes {
    const val Onboarding = "onboarding"

    /** Theme and navigation style. Not a tab, so the bar hides while it is open. */

    /** A full "See all" list. The argument is a [CatalogSource.key]; build the path with [seeAll]. */
    const val SeeAll = "seeall/{source}"
    const val SeeAllArg = "source"

    fun seeAll(source: CatalogSource): String = "seeall/${Uri.encode(source.key)}"

    /** One show's page. The argument is its AniList id. */
    const val Title = "title/{id}"
    const val TitleArg = "id"

    fun title(id: Long): String = "title/$id"

    /** A shelf of a show or character, whole: [TitlesKindArg] is related, similar or appears; the id is the show's or character's. */
    const val Titles = "titles/{kind}/{id}"
    const val TitlesKindArg = "kind"

    fun titles(kind: String, id: Long): String = "titles/$kind/$id"

    /** Every genre as a tile, opened from Search's "All genres". */
    const val Genres = "genres"

    /** A show's whole cast. The argument is the show's AniList id; build the path with [cast]. */
    const val Cast = "cast/{id}"

    fun cast(id: Long): String = "cast/$id"

    /** A character's page. The argument is AniList's character id; build the path with [character]. */
    const val Character = "character/{id}"

    fun character(id: Long): String = "character/$id"

    /** A voice actor's page. The argument is AniList's staff id; build the path with [actor]. */
    const val Actor = "actor/{id}"

    fun actor(id: Long): String = "actor/$id"

    /** Account, appearance and the app's behaviour. */
    const val Settings = "settings"

    const val Privacy = "privacy"
    const val Audio = "settings/audio"
    const val Subtitles = "settings/subtitles"
    const val Downloads = "settings/downloads"
    const val Notifications = "settings/notifications"
    const val Sources = "settings/sources"
    const val SourceArg = "source"
    const val SourceDetails = "settings/sources/{source}"
    const val CatalogUrlArg = "url"
    const val CatalogLink = "catalog-link?url={$CatalogUrlArg}"

    fun catalogLink(url: String): String = "catalog-link?url=${Uri.encode(url)}"
    const val CatalogInstall = "catalog-install/{url}"

    fun catalogInstall(url: String): String = "catalog-install/${Uri.encode(url)}"
    const val JellyfinSetup = "jellyfin-setup"
    const val SourceShow = "settings/sources/{source}/show/{show}"
    const val ShowArg = "show"
    const val AnimePlayer = "settings/sources/player"

    fun sourceDetails(source: String): String = "settings/sources/${Uri.encode(source)}"

    fun sourceShow(source: String, show: String): String = "settings/sources/${Uri.encode(source)}/show/${Uri.encode(show)}"

    const val LicenseArg = "file"
    const val License = "license/{file}"

    fun license(file: String): String = "license/$file"


    /** True for the screens that open over a tab with the detail motion instead of a tab switch. */
    fun isDetail(route: String?): Boolean = route == SeeAll || route == Genres || route == Titles || route == Title || route == Cast || route == Character || route == Actor || route == Settings || route == Privacy ||
        route == Audio || route == Subtitles || route == Downloads || route == Notifications || route == License ||
        route == Sources || route == SourceDetails || route == CatalogLink || route == CatalogInstall || route == JellyfinSetup || route == SourceShow || route == AnimePlayer
}

/** The four tabs in the bottom bar. Detail screens (title, player) are not tabs and hide the bar. */
enum class Tab(val route: String, @StringRes val label: Int, @DrawableRes val icon: Int, @DrawableRes val filledIcon: Int) {
    Home("home", R.string.tab_home, R.drawable.ic_home, R.drawable.ic_home_filled),
    Search("search", R.string.tab_search, R.drawable.ic_search, R.drawable.ic_search_filled),
    Library("library", R.string.tab_library, R.drawable.ic_library_books, R.drawable.ic_library_books_filled),
    Airing("airing", R.string.tab_airing, R.drawable.ic_airing_tv, R.drawable.ic_airing_tv_filled),
}
