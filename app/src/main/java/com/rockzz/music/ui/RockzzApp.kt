package com.rockzz.music.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rockzz.music.ui.components.MiniPlayer
import com.rockzz.music.ui.screens.CollectionDetailScreen
import com.rockzz.music.ui.screens.EqualizerScreen
import com.rockzz.music.ui.screens.HomeScreen
import com.rockzz.music.ui.screens.LibraryScreen
import com.rockzz.music.ui.screens.NowPlayingScreen
import com.rockzz.music.ui.screens.SearchScreen
import com.rockzz.music.ui.screens.YouTubeSignInScreen
import com.rockzz.music.ui.screens.clearWebViewCookies
import com.rockzz.music.ui.viewmodel.CollectionViewModel
import com.rockzz.music.ui.viewmodel.HomeViewModel
import com.rockzz.music.ui.viewmodel.MainViewModel
import com.rockzz.music.ui.viewmodel.SearchViewModel
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

private enum class TopLevelRoute(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Home),
    SEARCH("search", "Search", Icons.Rounded.Search),
    LIBRARY("library", "Library", Icons.Rounded.LibraryMusic),
    EQUALIZER("equalizer", "EQ", Icons.Rounded.Equalizer)
}

@Composable
fun RockzzAppRoot(
    mainViewModel: MainViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val playbackState by mainViewModel.playbackState.collectAsStateWithLifecycle()
    val eqState by mainViewModel.equalizerState.collectAsStateWithLifecycle()
    val likedTracks by mainViewModel.likedTracks.collectAsStateWithLifecycle()
    val recentTracks by mainViewModel.recentTracks.collectAsStateWithLifecycle()
    val account by mainViewModel.account.collectAsStateWithLifecycle()
    val ytPlaylists by mainViewModel.ytPlaylists.collectAsStateWithLifecycle()
    val isLoadingYtPlaylists by mainViewModel.isLoadingYtPlaylists.collectAsStateWithLifecycle()

    val likedIds = remember(likedTracks) { likedTracks.map { it.id }.toSet() }
    var showNowPlaying by remember { mutableStateOf(false) }
    var showSignIn by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(playbackState.errorMessage) {
        val msg = playbackState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        mainViewModel.clearPlaybackError()
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    fun navigateToTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openCollection(browseId: String) {
        val encoded = URLEncoder.encode(browseId, StandardCharsets.UTF_8.name())
        navController.navigate("collection/$encoded")
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                Column {
                    MiniPlayer(
                        playbackState = playbackState,
                        onPlayPause = mainViewModel::playPause,
                        onSkipNext = mainViewModel::skipNext,
                        onClick = { showNowPlaying = true }
                    )
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        TopLevelRoute.entries.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = TopLevelRoute.HOME.route,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                composable(TopLevelRoute.HOME.route) {
                    val homeViewModel: HomeViewModel = hiltViewModel()
                    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()

                    LaunchedEffect(account.isSignedIn) {
                        homeViewModel.loadHome()
                    }

                    HomeScreen(
                        uiState = homeState,
                        account = account,
                        recentTracks = recentTracks,
                        currentTrackId = playbackState.currentTrack?.id,
                        likedTrackIds = likedIds,
                        onRefresh = homeViewModel::loadHome,
                        onSignInClick = { showSignIn = true },
                        onSignOutClick = {
                            clearWebViewCookies()
                            mainViewModel.signOut {
                                homeViewModel.loadHome()
                            }
                        },
                        onPlayTrack = mainViewModel::playTrack,
                        onToggleLike = mainViewModel::toggleLike,
                        onPlayNext = mainViewModel::playNext,
                        onAddToQueue = mainViewModel::addToQueue,
                        onOpenCollection = { openCollection(it.id) }
                    )
                }

                composable(TopLevelRoute.SEARCH.route) {
                    val searchViewModel: SearchViewModel = hiltViewModel()
                    val searchState by searchViewModel.uiState.collectAsStateWithLifecycle()
                    SearchScreen(
                        uiState = searchState,
                        currentTrackId = playbackState.currentTrack?.id,
                        likedTrackIds = likedIds,
                        onQueryChange = searchViewModel::onQueryChange,
                        onSearch = searchViewModel::performSearch,
                        onSelectFilter = searchViewModel::selectFilter,
                        onPlayTrack = mainViewModel::playTrack,
                        onToggleLike = mainViewModel::toggleLike,
                        onPlayNext = mainViewModel::playNext,
                        onAddToQueue = mainViewModel::addToQueue,
                        onOpenCollection = { openCollection(it.id) }
                    )
                }

                composable(TopLevelRoute.LIBRARY.route) {
                    LibraryScreen(
                        account = account,
                        ytPlaylists = ytPlaylists,
                        isLoadingYtPlaylists = isLoadingYtPlaylists,
                        likedTracks = likedTracks,
                        recentTracks = recentTracks,
                        currentTrackId = playbackState.currentTrack?.id,
                        onSignInClick = { showSignIn = true },
                        onSignOutClick = {
                            clearWebViewCookies()
                            mainViewModel.signOut()
                        },
                        onRefreshYtPlaylists = mainViewModel::refreshYouTubePlaylists,
                        onOpenCollection = { openCollection(it.id) },
                        onPlayTrack = mainViewModel::playTrack,
                        onToggleLike = mainViewModel::toggleLike,
                        onPlayNext = mainViewModel::playNext,
                        onAddToQueue = mainViewModel::addToQueue
                    )
                }

                composable(TopLevelRoute.EQUALIZER.route) {
                    EqualizerScreen(
                        eqState = eqState,
                        onToggleEnabled = mainViewModel::setEqEnabled,
                        onSelectPreset = mainViewModel::selectEqPreset,
                        onBandLevelChange = mainViewModel::setEqBandLevel,
                        onBassBoostChange = mainViewModel::setBassBoost,
                        onVirtualizerChange = mainViewModel::setVirtualizer
                    )
                }

                composable(
                    route = "collection/{browseId}",
                    arguments = listOf(navArgument("browseId") { type = NavType.StringType })
                ) {
                    val collectionViewModel: CollectionViewModel = hiltViewModel()
                    val collectionState by collectionViewModel.uiState.collectAsStateWithLifecycle()
                    CollectionDetailScreen(
                        uiState = collectionState,
                        currentTrackId = playbackState.currentTrack?.id,
                        likedTrackIds = likedIds,
                        onBack = { navController.popBackStack() },
                        onRetry = collectionViewModel::load,
                        onPlayTrack = mainViewModel::playTrack,
                        onToggleLike = mainViewModel::toggleLike,
                        onPlayNext = mainViewModel::playNext,
                        onAddToQueue = mainViewModel::addToQueue
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showNowPlaying,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            NowPlayingScreen(
                playbackState = playbackState,
                likedTrackIds = likedIds,
                onClose = { showNowPlaying = false },
                onPlayPause = mainViewModel::playPause,
                onSkipNext = mainViewModel::skipNext,
                onSkipPrevious = mainViewModel::skipPrevious,
                onSeekTo = mainViewModel::seekTo,
                onToggleShuffle = mainViewModel::toggleShuffle,
                onCycleRepeat = mainViewModel::cycleRepeatMode,
                onToggleLike = mainViewModel::toggleLike,
                onOpenEqualizer = {
                    showNowPlaying = false
                    navigateToTopLevel(TopLevelRoute.EQUALIZER.route)
                },
                onSelectQueueIndex = mainViewModel::skipToQueueIndex
            )
        }

        AnimatedVisibility(
            visible = showSignIn,
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            YouTubeSignInScreen(
                onClose = { showSignIn = false },
                onSignedInCookie = { cookie ->
                    mainViewModel.signInWithCookie(cookie) {
                        showSignIn = false
                    }
                }
            )
        }
    }
}
