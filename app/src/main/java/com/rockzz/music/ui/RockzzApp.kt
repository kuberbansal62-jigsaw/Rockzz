package com.rockzz.music.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
import com.rockzz.music.ui.theme.LiquidMeshBackground
import com.rockzz.music.ui.theme.liquidGlass
import com.rockzz.music.ui.theme.rememberArtworkAmbientColors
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
    val offlineTracks by mainViewModel.offlineTracks.collectAsStateWithLifecycle()
    val offlineTrackIds by mainViewModel.offlineTrackIds.collectAsStateWithLifecycle()
    val downloadStates by mainViewModel.downloadStates.collectAsStateWithLifecycle()
    val downloadsBytes by mainViewModel.downloadsBytes.collectAsStateWithLifecycle()
    val smartCacheBytes by mainViewModel.smartCacheBytes.collectAsStateWithLifecycle()
    val maxOfflineStorageMb by mainViewModel.maxOfflineStorageMb.collectAsStateWithLifecycle()
    val account by mainViewModel.account.collectAsStateWithLifecycle()
    val availableProfiles by mainViewModel.availableProfiles.collectAsStateWithLifecycle()
    val ytPlaylists by mainViewModel.ytPlaylists.collectAsStateWithLifecycle()
    val isLoadingYtPlaylists by mainViewModel.isLoadingYtPlaylists.collectAsStateWithLifecycle()
    val lyricsState by mainViewModel.lyricsState.collectAsStateWithLifecycle()

    val likedIds = remember(likedTracks) { likedTracks.map { it.id }.toSet() }
    fun downloadStateOf(trackId: String): com.rockzz.music.domain.model.DownloadState {
        downloadStates[trackId]?.let { return it }
        return if (trackId in offlineTrackIds) {
            com.rockzz.music.domain.model.DownloadState.Downloaded
        } else {
            com.rockzz.music.domain.model.DownloadState.NotDownloaded
        }
    }
    var showNowPlaying by remember { mutableStateOf(false) }
    var showSignIn by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val ambientColors = rememberArtworkAmbientColors(playbackState.currentTrack?.thumbnailUrl)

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
        LiquidMeshBackground(
            primaryGlow = ambientColors.primary,
            secondaryGlow = ambientColors.secondary
        )

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    MiniPlayer(
                        playbackState = playbackState,
                        accentColor = ambientColors.primary,
                        onPlayPause = mainViewModel::playPause,
                        onSkipNext = mainViewModel::skipNext,
                        onClick = { showNowPlaying = true }
                    )
                    LiquidBottomDock(
                        currentRoute = TopLevelRoute.entries.firstOrNull { tab ->
                            currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        },
                        accentColor = ambientColors.primary,
                        onSelect = { navigateToTopLevel(it.route) }
                    )
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = TopLevelRoute.HOME.route,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding())
            ) {
                composable(TopLevelRoute.HOME.route) {
                    val homeViewModel: HomeViewModel = hiltViewModel()
                    val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()

                    LaunchedEffect(account.isSignedIn, account.pageId) {
                        homeViewModel.loadHome()
                    }

                    HomeScreen(
                        uiState = homeState,
                        account = account,
                        availableProfiles = availableProfiles,
                        recentTracks = recentTracks,
                        currentTrackId = playbackState.currentTrack?.id,
                        likedTrackIds = likedIds,
                        onRefresh = homeViewModel::loadHome,
                        onSignInClick = { showSignIn = true },
                        onSwitchProfile = { profile ->
                            mainViewModel.switchProfile(profile) {
                                homeViewModel.loadHome()
                            }
                        },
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
                        onOpenCollection = { openCollection(it.id) },
                        onExploreVibe = { vibe ->
                            mainViewModel.requestSearch(vibe)
                            navigateToTopLevel(TopLevelRoute.SEARCH.route)
                        },
                        downloadStateFor = ::downloadStateOf,
                        onDownloadTrack = mainViewModel::downloadTrack,
                        onRemoveDownload = mainViewModel::deleteDownload
                    )
                }

                composable(TopLevelRoute.SEARCH.route) {
                    val searchViewModel: SearchViewModel = hiltViewModel()
                    val searchState by searchViewModel.uiState.collectAsStateWithLifecycle()
                    val recentSearches by searchViewModel.recentSearches.collectAsStateWithLifecycle()
                    val pendingQuery by mainViewModel.pendingSearchQuery.collectAsStateWithLifecycle()

                    LaunchedEffect(pendingQuery) {
                        val query = mainViewModel.consumePendingSearch()
                        if (!query.isNullOrBlank()) {
                            searchViewModel.searchImmediately(query)
                        }
                    }

                    SearchScreen(
                        uiState = searchState,
                        recentSearches = recentSearches,
                        currentTrackId = playbackState.currentTrack?.id,
                        likedTrackIds = likedIds,
                        onQueryChange = searchViewModel::onQueryChange,
                        onSearch = searchViewModel::performSearch,
                        onSelectRecentSearch = searchViewModel::searchImmediately,
                        onRemoveRecentSearch = searchViewModel::removeRecentSearch,
                        onClearRecentSearches = searchViewModel::clearRecentSearches,
                        onSaveSearch = searchViewModel::saveCurrentQueryToHistory,
                        onSelectFilter = searchViewModel::selectFilter,
                        onPlayTrack = mainViewModel::playTrack,
                        onToggleLike = mainViewModel::toggleLike,
                        onPlayNext = mainViewModel::playNext,
                        onAddToQueue = mainViewModel::addToQueue,
                        onOpenCollection = { openCollection(it.id) },
                        downloadStateFor = ::downloadStateOf,
                        onDownloadTrack = mainViewModel::downloadTrack,
                        onRemoveDownload = mainViewModel::deleteDownload
                    )
                }

                composable(TopLevelRoute.LIBRARY.route) {
                    LibraryScreen(
                        account = account,
                        availableProfiles = availableProfiles,
                        ytPlaylists = ytPlaylists,
                        isLoadingYtPlaylists = isLoadingYtPlaylists,
                        likedTracks = likedTracks,
                        recentTracks = recentTracks,
                        offlineTracks = offlineTracks,
                        downloadsBytes = downloadsBytes,
                        smartCacheBytes = smartCacheBytes,
                        maxStorageMb = maxOfflineStorageMb,
                        downloadStateFor = ::downloadStateOf,
                        currentTrackId = playbackState.currentTrack?.id,
                        onSignInClick = { showSignIn = true },
                        onSwitchProfile = { profile -> mainViewModel.switchProfile(profile) },
                        onSignOutClick = {
                            clearWebViewCookies()
                            mainViewModel.signOut()
                        },
                        onRefreshYtPlaylists = mainViewModel::refreshYouTubePlaylists,
                        onOpenCollection = { openCollection(it.id) },
                        onPlayTrack = mainViewModel::playTrack,
                        onToggleLike = mainViewModel::toggleLike,
                        onPlayNext = mainViewModel::playNext,
                        onAddToQueue = mainViewModel::addToQueue,
                        onDownloadTrack = mainViewModel::downloadTrack,
                        onDeleteDownload = mainViewModel::deleteDownload,
                        onClearAllDownloads = mainViewModel::clearAllDownloads,
                        onClearSmartCache = mainViewModel::clearSmartCache,
                        onMaxStorageMbChange = mainViewModel::setMaxOfflineStorageMb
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
                        onOpenCollection = { openCollection(it.id) },
                        onPlayTrack = mainViewModel::playTrack,
                        onToggleLike = mainViewModel::toggleLike,
                        onPlayNext = mainViewModel::playNext,
                        onAddToQueue = mainViewModel::addToQueue,
                        downloadStateFor = ::downloadStateOf,
                        onDownloadTrack = mainViewModel::downloadTrack,
                        onRemoveDownload = mainViewModel::deleteDownload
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
                lyricsState = lyricsState,
                ambientColors = ambientColors,
                likedTrackIds = likedIds,
                downloadState = playbackState.currentTrack?.id?.let(::downloadStateOf)
                    ?: com.rockzz.music.domain.model.DownloadState.NotDownloaded,
                onClose = { showNowPlaying = false },
                onPlayPause = mainViewModel::playPause,
                onSkipNext = mainViewModel::skipNext,
                onSkipPrevious = mainViewModel::skipPrevious,
                onSeekTo = mainViewModel::seekTo,
                onToggleShuffle = mainViewModel::toggleShuffle,
                onCycleRepeat = mainViewModel::cycleRepeatMode,
                onToggleLike = mainViewModel::toggleLike,
                onDownloadClick = mainViewModel::downloadTrack,
                onRemoveDownload = { mainViewModel.deleteDownload(it.id) },
                onRetryLyrics = mainViewModel::retryLyrics,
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
                onSignedIn = { cookie, pageId ->
                    mainViewModel.signInWithCookie(cookie, pageId) {
                        showSignIn = false
                    }
                }
            )
        }
    }
}

@Composable
private fun LiquidBottomDock(
    currentRoute: TopLevelRoute?,
    accentColor: Color,
    onSelect: (TopLevelRoute) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .liquidGlass(
                shape = RoundedCornerShape(30.dp),
                accent = accentColor,
                secondaryAccent = MaterialTheme.colorScheme.tertiary,
                fillAlpha = 0.80f
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TopLevelRoute.entries.forEach { tab ->
            val selected = currentRoute == tab
            val interactionSource = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .then(
                        if (selected) {
                            Modifier
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            accentColor.copy(alpha = 0.45f),
                                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.40f),
                                            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.30f)
                                        )
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.42f), CircleShape)
                        } else {
                            Modifier
                        }
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = { onSelect(tab) }
                    )
                    .padding(horizontal = if (selected) 16.dp else 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (selected) Color.White else Color.White.copy(alpha = 0.84f),
                    modifier = Modifier.size(22.dp)
                )
                AnimatedVisibility(visible = selected) {
                    Row {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
