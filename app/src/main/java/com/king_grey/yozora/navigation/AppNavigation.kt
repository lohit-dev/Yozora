package com.king_grey.yozora.navigation

import com.king_grey.yozora.ui.downloads.DownloadControls
import com.king_grey.yozora.ui.downloads.LocalDownloadControls
import com.king_grey.yozora.ui.components.rememberAskToNotify
import androidx.core.content.edit
import android.content.Context
import com.king_grey.yozora.ui.sources.StreamHost
import com.king_grey.yozora.R
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.util.Consumer
import androidx.navigation.navDeepLink
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.king_grey.yozora.data.models.Account
import com.king_grey.yozora.data.models.CatalogSource
import com.king_grey.yozora.data.models.NavStyle
import com.king_grey.yozora.data.models.UserSettings
import com.king_grey.yozora.ui.account.rememberSignIn
import com.king_grey.yozora.ui.components.LocalPosterTransition
import com.king_grey.yozora.ui.components.LocalScreenVisibility
import com.king_grey.yozora.ui.components.LocalSharedTransitionScope
import com.king_grey.yozora.ui.components.PosterTransition
import com.king_grey.yozora.ui.components.YozoraBottomBar
import com.king_grey.yozora.ui.details.DetailsScreen
import com.king_grey.yozora.ui.home.HomeScreen
import com.king_grey.yozora.ui.library.LibraryScreen
import com.king_grey.yozora.ui.onboarding.OnboardingScreen
import com.king_grey.yozora.ui.cast.ActorScreen
import com.king_grey.yozora.ui.cast.CastScreen
import com.king_grey.yozora.ui.cast.CharacterScreen
import com.king_grey.yozora.ui.search.SearchScreen
import com.king_grey.yozora.ui.settings.AudioScreen
import com.king_grey.yozora.ui.settings.DownloadsScreen
import com.king_grey.yozora.ui.settings.LicenseScreen
import com.king_grey.yozora.ui.settings.NotificationsScreen
import com.king_grey.yozora.ui.settings.SubtitlesScreen
import com.king_grey.yozora.ui.settings.PrivacyScreen
import com.king_grey.yozora.ui.settings.SettingsScreen
import com.king_grey.yozora.ui.schedule.ScheduleScreen
import com.king_grey.yozora.ui.search.GenresScreen
import com.king_grey.yozora.ui.titles.TitleList
import com.king_grey.yozora.ui.titles.TitleListScreen
import com.king_grey.yozora.ui.seeall.SeeAllScreen
import com.king_grey.yozora.ui.sources.AnimeSourcesViewModel
import com.king_grey.yozora.data.downloads.AnimeDownloadsViewModel
import com.king_grey.yozora.ui.sources.SourceHealth
import com.king_grey.yozora.ui.theme.Yozora

/**
 * Root of the app: Onboarding, then the four tabs with the bottom bar.
 * Add detail screens (title, player) as more composable() routes; they will not show the bar.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavigation(
    settings: UserSettings,
    account: Account?,
    onOnboarded: () -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val showBar = Tab.entries.any { it.route == route }

    NavTransitions.reduceMotion = settings.reduceMotion
    // Chosen once: changing the start destination later would rebuild the graph and reset the back stack.
    val startDestination = remember { if (settings.onboarded) Tab.Home.route else Routes.Onboarding }
    val signIn = rememberSignIn()
    val posterTransition = remember { PosterTransition() }
    val sourcesViewModel: AnimeSourcesViewModel = hiltViewModel()
    val sources by sourcesViewModel.state.collectAsStateWithLifecycle()
    val downloadsViewModel: AnimeDownloadsViewModel = hiltViewModel()
    val downloads by downloadsViewModel.downloads.collectAsStateWithLifecycle()

    // Asked once, on reaching the app: with no permission, not one notification is shown.
    val askToNotify = rememberAskToNotify()
    val noticeContext = LocalContext.current
    LaunchedEffect(settings.onboarded) {
        val kept = noticeContext.getSharedPreferences("notice", Context.MODE_PRIVATE)
        if (settings.onboarded && !kept.getBoolean("asked", false)) {
            kept.edit { putBoolean("asked", true) }
            askToNotify()
        }
    }

    fun enterApp() {
        onOnboarded()
        navController.navigate(Tab.Home.route) {
            // Onboarding is gone for good: Back from Home leaves the app instead of returning to it.
            popUpTo(Routes.Onboarding) { inclusive = true }
        }
    }

    // Signing in from onboarding: AniList redirects back and the profile arrives here.
    LaunchedEffect(account, route) {
        if (account != null && route == Routes.Onboarding) enterApp()
    }

    fun openTab(tab: Tab) {
        navController.navigate(tab.route) {
            // The tabs keep their state: leaving one saves its screen (and its loaded data), coming back restores it,
            // so switching tabs back and forth does not fetch everything again.
            popUpTo(Tab.Home.route) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    // A second tap while the first screen is still sliding in would stack the same page twice: only the screen
    // that is settled on top may navigate, and a screen that is already leaving may not go back again.
    fun onStage(): Boolean = navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED

    fun go(route: String) {
        if (onStage()) navController.navigate(route)
    }

    fun back() {
        if (onStage()) navController.popBackStack()
    }

    fun openTitle(id: Long) = go(Routes.title(id))

    // singleTask: a link tapped while the app is open arrives here as a new intent, not through the graph's first start.
    val activity = LocalActivity.current as? ComponentActivity
    DisposableEffect(navController, activity) {
        val listener = Consumer<Intent> { intent -> navController.handleDeepLink(intent) }
        activity?.addOnNewIntentListener(listener)
        onDispose { activity?.removeOnNewIntentListener(listener) }
    }

    Scaffold(
        containerColor = Yozora.colors.bg,
        // Every screen handles its own system bar insets, so the scaffold adds none.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            AnimatedVisibility(
                visible = showBar,
                enter = NavTransitions.BarEnter,
                exit = NavTransitions.BarExit,
            ) {
                YozoraBottomBar(
                    style = settings.navStyle,
                    currentRoute = route,
                    onSelect = ::openTab,
                )
            }
        },
    ) { inner ->
        // Only the tabs sit above the bar. Onboarding is full screen, so the bar appearing
        // must not resize it, or its content jumps up as you leave.
        val tabModifier = Modifier.padding(inner)

        // The root of the shared poster transition: every screen below can hand its picture to the next.
        SharedTransitionLayout {
        CompositionLocalProvider(
            // Every download button anywhere can pause, cancel and remove what it has started.
            LocalDownloadControls provides remember { DownloadControls(downloadsViewModel::setPaused, downloadsViewModel::removeDownload) },
            LocalSharedTransitionScope provides this,
            LocalPosterTransition provides posterTransition,
        ) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            enterTransition = { NavTransitions.TabEnter },
            exitTransition = {
                when {
                    // The page under a show's page stays put: the picture is what moves.
                    targetState.destination.route == Routes.Title -> ExitTransition.None
                    Routes.isDetail(targetState.destination.route) -> NavTransitions.BackdropExit
                    else -> NavTransitions.TabExit
                }
            },
            popEnterTransition = {
                when {
                    initialState.destination.route == Routes.Title -> EnterTransition.None
                    Routes.isDetail(initialState.destination.route) -> NavTransitions.DetailPopEnter
                    else -> NavTransitions.TabEnter
                }
            },
            popExitTransition = { NavTransitions.TabExit },
        ) {
            composable(
                route = Routes.Onboarding,
                exitTransition = { NavTransitions.IntroExit },
            ) {
                OnboardingScreen(
                    onContinueWithAniList = signIn,
                    onSkip = ::enterApp,
                )
            }
            // Home. Its profile picture opens Settings.
            composable(
                route = Tab.Home.route,
                enterTransition = {
                    if (initialState.destination.route == Routes.Onboarding) NavTransitions.IntroEnter else NavTransitions.TabEnter
                },
            ) {
              CompositionLocalProvider(LocalScreenVisibility provides this) {
                var searching by remember { mutableStateOf<Long?>(null) }
                var resumed by remember { mutableStateOf<Long?>(null) }
                StreamHost(sourcesViewModel, onPlay = { go(Routes.AnimePlayer) }) { streams ->
                HomeScreen(
                    onOpenTitle = ::openTitle,
                    onOpenProfile = { go(Routes.Settings) },
                    onOpenLibrary = { openTab(Tab.Library) },
                    onOpenSearch = { openTab(Tab.Search) },
                    onOpenAiring = { openTab(Tab.Airing) },
                    onOpenSeeAll = { source -> go(Routes.seeAll(source)) },
                    onAllGenres = { go(Routes.Genres) },
                    openingId = searching ?: resumed?.takeIf { streams.loading != null },
                    onContinue = { id, number ->
                        val last = sourcesViewModel.lastWatched(id, number)
                        if (last == null) {
                            openTitle(id)
                        } else if (searching == null) {
                            searching = id
                            resumed = id
                            sourcesViewModel.resume(
                                last,
                                onDownloaded = {
                                    searching = null
                                    go(Routes.AnimePlayer)
                                },
                                onEpisode = { source, episode ->
                                    searching = null
                                    streams.resume(source, episode, last.stream)
                                },
                                onFailed = {
                                    searching = null
                                    openTitle(id)
                                },
                                next = last.number + 1 == number,
                            )
                        }
                    },
                    modifier = tabModifier,
                )
                }
              }
            }
            composable(
                route = Routes.Titles,
                arguments = listOf(navArgument(Routes.TitleArg) { type = NavType.LongType }),
                enterTransition = { NavTransitions.DetailEnter },
                exitTransition = { NavTransitions.BackdropExit },
                popEnterTransition = { NavTransitions.DetailPopEnter },
                popExitTransition = { NavTransitions.DetailPopExit },
            ) {
                TitleListScreen(onBack = ::back, onOpenTitle = ::openTitle)
            }
            composable(
                route = Routes.Genres,
                enterTransition = { NavTransitions.DetailEnter },
                exitTransition = { NavTransitions.BackdropExit },
                popEnterTransition = { NavTransitions.DetailPopEnter },
                popExitTransition = { NavTransitions.DetailPopExit },
            ) {
              CompositionLocalProvider(LocalScreenVisibility provides this) {
                GenresScreen(
                    onBack = ::back,
                    onOpenGenre = { genre -> go(Routes.seeAll(CatalogSource.Genre(genre))) },
                )
              }
            }
            composable(
                route = Routes.SeeAll,
                arguments = listOf(navArgument(Routes.SeeAllArg) { type = NavType.StringType }),
                enterTransition = { NavTransitions.DetailEnter },
                exitTransition = { NavTransitions.BackdropExit },
                popEnterTransition = {
                    if (initialState.destination.route == Routes.Title) EnterTransition.None else NavTransitions.DetailPopEnter
                },
                popExitTransition = { NavTransitions.DetailPopExit },
            ) {
              CompositionLocalProvider(LocalScreenVisibility provides this) {
                SeeAllScreen(
                    onBack = ::back,
                    onOpenTitle = ::openTitle,
                )
              }
            }
            composable(
                route = Routes.Title,
                arguments = listOf(navArgument(Routes.TitleArg) { type = NavType.LongType }),
                // What Share sends: yozora://title/<id>.
                deepLinks = listOf(navDeepLink { uriPattern = "yozora://title/{${Routes.TitleArg}}" }),
                enterTransition = { NavTransitions.TitleEnter },
                popExitTransition = { NavTransitions.TitleExit },
            ) {
              CompositionLocalProvider(LocalScreenVisibility provides this) {
                val appContext = LocalContext.current
                var opening by remember { mutableStateOf(false) }
                StreamHost(sourcesViewModel, onPlay = { go(Routes.AnimePlayer) }) { streams ->
                    DetailsScreen(
                        onBack = ::back,
                        onOpenTitle = ::openTitle,
                        onOpenGenre = { genre -> go(Routes.seeAll(CatalogSource.Genre(genre))) },
                        onOpenCast = { id -> go(Routes.cast(id)) },
                        onOpenCharacter = { id -> go(Routes.character(id)) },
                        onSeeAllTitles = { kind, id -> go(Routes.titles(kind.key, id)) },
                        onSignIn = signIn,
                        sources = sources.sources,
                        sourcesReady = sources.ready,
                        sourcesViewModel = sourcesViewModel,
                        onOpenSourceTitle = { match ->
                            sourcesViewModel.openTitleMatch(match) { go(Routes.sourceShow(match.sourceId, match.titleUrl)) }
                        },
                        onWatch = { match, number ->
                            opening = true
                            val failed = {
                                opening = false
                                val message = sourcesViewModel.state.value.error ?: appContext.getString(R.string.stream_none, match.sourceName)
                                Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show()
                            }
                            sourcesViewModel.openTitleMatch(match, onFailed = failed) {
                                opening = false
                                val episodes = sourcesViewModel.source(match.sourceId)
                                    ?.show(match.titleUrl)?.episodes.orEmpty()
                                val episode = episodes.firstOrNull { it.number == number } ?: episodes.minByOrNull { it.number }
                                if (episode != null) streams.play(match.sourceId, episode) else failed()
                            }
                        },
                        opening = opening || streams.loading != null,
                        onPlayEpisode = streams.play,
                        onDownloadEpisode = streams.download,
                        onChooseEpisode = streams.choose,
                        loadingEpisode = streams.loading?.url,
                    )
                }
              }
            }
            composable(
                route = Routes.Cast,
                arguments = listOf(navArgument(Routes.TitleArg) { type = NavType.LongType }),
                enterTransition = { NavTransitions.DetailEnter },
                exitTransition = { NavTransitions.BackdropExit },
                popEnterTransition = { NavTransitions.DetailPopEnter },
                popExitTransition = { NavTransitions.DetailPopExit },
            ) {
                CastScreen(
                    onBack = ::back,
                    onOpenCharacter = { id -> go(Routes.character(id)) },
                    onOpenActor = { id -> go(Routes.actor(id)) },
                )
            }
            composable(
                route = Routes.Character,
                arguments = listOf(navArgument(Routes.TitleArg) { type = NavType.LongType }),
                enterTransition = { NavTransitions.DetailEnter },
                exitTransition = { NavTransitions.BackdropExit },
                popEnterTransition = { NavTransitions.DetailPopEnter },
                popExitTransition = { NavTransitions.DetailPopExit },
            ) {
                CharacterScreen(
                    onBack = ::back,
                    onOpenActor = { id -> go(Routes.actor(id)) },
                    onOpenTitle = ::openTitle,
                    onSeeAllTitles = { id -> go(Routes.titles(TitleList.Appears.key, id)) },
                )
            }
            composable(
                route = Routes.Actor,
                arguments = listOf(navArgument(Routes.TitleArg) { type = NavType.LongType }),
                enterTransition = { NavTransitions.DetailEnter },
                exitTransition = { NavTransitions.BackdropExit },
                popEnterTransition = { NavTransitions.DetailPopEnter },
                popExitTransition = { NavTransitions.DetailPopExit },
            ) {
                ActorScreen(onBack = ::back, onOpenTitle = ::openTitle)
            }
            composable(
                route = Routes.Settings,
                enterTransition = { NavTransitions.DetailEnter },
                exitTransition = { NavTransitions.BackdropExit },
                popEnterTransition = { NavTransitions.DetailPopEnter },
                popExitTransition = { NavTransitions.DetailPopExit },
            ) {
                SettingsScreen(
                    onBack = ::back,
                    sourcesOn = sources.sources.count { it.enabled },
                    sourcesFailing = sources.sources.count { it.enabled && it.health == SourceHealth.Failing },
                    repositoriesCount = sources.repositories.size,
                    onOpenSources = { go(Routes.Sources) },
                    onSignIn = signIn,
                    onOpenPrivacy = { go(Routes.Privacy) },
                    onOpenAudio = { go(Routes.Audio) },
                    onOpenSubtitles = { go(Routes.Subtitles) },
                    onOpenDownloads = { go(Routes.Downloads) },
                    onOpenNotifications = { go(Routes.Notifications) },
                )
            }
            composable(
                route = Routes.Privacy,
                enterTransition = { NavTransitions.DetailEnter },
                exitTransition = { NavTransitions.BackdropExit },
                popEnterTransition = { NavTransitions.DetailPopEnter },
                popExitTransition = { NavTransitions.DetailPopExit },
            ) {
                PrivacyScreen(onBack = ::back, onOpenLicense = { file -> go(Routes.license(file)) })
            }
            composable(
                route = Routes.Audio,
                enterTransition = { NavTransitions.DetailEnter },
                exitTransition = { NavTransitions.BackdropExit },
                popEnterTransition = { NavTransitions.DetailPopEnter },
                popExitTransition = { NavTransitions.DetailPopExit },
            ) {
                AudioScreen(onBack = ::back)
            }
            composable(
                route = Routes.Subtitles,
                enterTransition = { NavTransitions.DetailEnter },
                exitTransition = { NavTransitions.BackdropExit },
                popEnterTransition = { NavTransitions.DetailPopEnter },
                popExitTransition = { NavTransitions.DetailPopExit },
            ) {
                SubtitlesScreen(onBack = ::back)
            }
            composable(
                route = Routes.Downloads,
                enterTransition = { NavTransitions.DetailEnter },
                exitTransition = { NavTransitions.BackdropExit },
                popEnterTransition = { NavTransitions.DetailPopEnter },
                popExitTransition = { NavTransitions.DetailPopExit },
            ) {
                DownloadsScreen(onBack = ::back)
            }
            composable(
                route = Routes.Notifications,
                enterTransition = { NavTransitions.DetailEnter },
                exitTransition = { NavTransitions.BackdropExit },
                popEnterTransition = { NavTransitions.DetailPopEnter },
                popExitTransition = { NavTransitions.DetailPopExit },
            ) {
                NotificationsScreen(onBack = ::back, onOpenTitle = ::openTitle)
            }
            composable(
                route = Routes.License,
                arguments = listOf(navArgument(Routes.LicenseArg) { type = NavType.StringType }),
                enterTransition = { NavTransitions.DetailEnter },
                exitTransition = { NavTransitions.BackdropExit },
                popEnterTransition = { NavTransitions.DetailPopEnter },
                popExitTransition = { NavTransitions.DetailPopExit },
            ) { entry ->
                LicenseScreen(file = entry.arguments?.getString(Routes.LicenseArg).orEmpty(), onBack = ::back)
            }
            sourcesGraph(sourcesViewModel, go = ::go, back = ::back)
            composable(Tab.Search.route) {
              CompositionLocalProvider(LocalScreenVisibility provides this) {
                SearchScreen(
                    onOpenTitle = ::openTitle,
                    onOpenGenre = { genre -> go(Routes.seeAll(CatalogSource.Genre(genre))) },
                    onSeeAll = { source -> go(Routes.seeAll(source)) },
                    onAllGenres = { go(Routes.Genres) },
                    modifier = tabModifier,
                )
              }
            }
            composable(Tab.Library.route) {
                val context = LocalContext.current
                StreamHost(sourcesViewModel, onPlay = { go(Routes.AnimePlayer) }) { streams ->
                    LibraryScreen(
                        onOpenTitle = ::openTitle,
                        onAddAnime = { openTab(Tab.Search) },
                        onSignIn = signIn,
                        downloads = downloads,
                        onPlayDownload = { download ->
                            sourcesViewModel.playDownloaded(download)
                            go(Routes.AnimePlayer)
                        },
                        onRemoveDownload = downloadsViewModel::removeLater,
                        onUndoRemoveDownload = downloadsViewModel::undoRemove,
                        onRemoveAllDownloads = downloadsViewModel::removeAll,
                        onPauseDownload = downloadsViewModel::setPaused,
                        onRetryDownload = downloadsViewModel::retry,
                        onDownloadSettings = { go(Routes.Downloads) },
                        onResume = { entry, done ->
                            sourcesViewModel.resume(
                                entry,
                                onDownloaded = {
                                    done()
                                    go(Routes.AnimePlayer)
                                },
                                onEpisode = { source, episode ->
                                    done()
                                    streams.resume(source, episode, entry.stream)
                                },
                                onFailed = {
                                    done()
                                    Toast.makeText(context, R.string.history_failed, Toast.LENGTH_SHORT).show()
                                },
                            )
                        },
                        modifier = tabModifier,
                    )
                }
            }
            composable(Tab.Airing.route) {
                ScheduleScreen(
                    onOpenTitle = ::openTitle,
                    modifier = tabModifier,
                )
            }
        }
        }
        }
    }
}
