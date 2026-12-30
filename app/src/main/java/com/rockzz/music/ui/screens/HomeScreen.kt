package com.rockzz.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.rockzz.music.domain.model.DownloadState
import com.rockzz.music.domain.model.MediaCollection
import com.rockzz.music.domain.model.Track
import com.rockzz.music.domain.model.YouTubeAccount
import com.rockzz.music.domain.model.YouTubeProfileOption
import com.rockzz.music.ui.components.ArtworkImage
import com.rockzz.music.ui.components.CollectionCard
import com.rockzz.music.ui.components.TrackRow
import com.rockzz.music.ui.theme.AnimatedAudioBars
import com.rockzz.music.ui.theme.LiquidFilterPill
import com.rockzz.music.ui.theme.LiquidGlassCard
import com.rockzz.music.ui.theme.LiquidPrismPalette
import com.rockzz.music.ui.theme.LiquidShimmerBox
import com.rockzz.music.ui.theme.RockzzAmber
import com.rockzz.music.ui.theme.RockzzMint
import com.rockzz.music.ui.theme.RockzzPrimary
import com.rockzz.music.ui.theme.RockzzSecondary
import com.rockzz.music.ui.theme.RockzzTertiary
import com.rockzz.music.ui.theme.liquidGlass
import com.rockzz.music.ui.viewmodel.HomeUiState

private val EXPLORE_VIBES = listOf(
    "Lo-Fi Beats",
    "Top Hits",
    "Workout",
    "Chill Vibes",
    "Rock Classics",
    "Electronic",
    "Acoustic",
    "Late Night Drive"
)

private data class MoodTile(
    val title: String,
    val query: String,
    val icon: ImageVector,
    val startColor: Color,
    val endColor: Color
)

private val MOOD_TILES = listOf(
    MoodTile("Chill", "chill vibes music", Icons.Rounded.Spa, RockzzTertiary, RockzzMint),
    MoodTile("Energize", "energizing upbeat songs", Icons.Rounded.Bolt, RockzzAmber, RockzzPrimary),
    MoodTile("Workout", "workout pump music", Icons.Rounded.FitnessCenter, RockzzPrimary, Color(0xFFFF6B4A)),
    MoodTile("Focus", "deep focus instrumental", Icons.Rounded.Psychology, RockzzSecondary, RockzzTertiary),
    MoodTile("Party", "party dance hits", Icons.Rounded.Celebration, Color(0xFFFF4DA6), RockzzSecondary),
    MoodTile("Romance", "romantic love songs", Icons.Rounded.Favorite, RockzzPrimary, Color(0xFFC05CFF)),
    MoodTile("Sleep", "calm sleep ambient music", Icons.Rounded.Bedtime, Color(0xFF4D7CFF), RockzzSecondary),
    MoodTile("Commute", "road trip drive songs", Icons.Rounded.DirectionsCar, RockzzMint, Color(0xFF28B5FF)),
    MoodTile("Feel Good", "feel good happy hits", Icons.Rounded.SentimentVerySatisfied, RockzzAmber, RockzzMint),
    MoodTile("Throwback", "classic throwback hits", Icons.Rounded.History, Color(0xFFB36BFF), RockzzPrimary)
)

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    account: YouTubeAccount,
    availableProfiles: List<YouTubeProfileOption>,
    recentTracks: List<Track>,
    currentTrackId: String?,
    likedTrackIds: Set<String>,
    onRefresh: () -> Unit,
    onSignInClick: () -> Unit,
    onSwitchProfile: (YouTubeProfileOption) -> Unit,
    onSignOutClick: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onOpenCollection: (MediaCollection) -> Unit,
    onExploreVibe: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    downloadStateFor: (String) -> DownloadState = { DownloadState.NotDownloaded },
    onDownloadTrack: (Track) -> Unit = {},
    onRemoveDownload: (String) -> Unit = {}
) {
    var showAccountDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Rockzz",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    text = if (account.isSignedIn) "Hi, ${account.name}" else "Liquid Music Experience",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .liquidGlass(
                            shape = CircleShape,
                            accent = RockzzTertiary,
                            secondaryAccent = RockzzMint,
                            fillAlpha = 0.68f
                        )
                        .clickable(onClick = onRefresh),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh feed",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                if (account.isSignedIn) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .liquidGlass(shape = CircleShape, fillAlpha = 0.55f)
                            .clickable { showAccountDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        if (account.avatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = account.avatarUrl,
                                contentDescription = "Account",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = "Account",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .liquidGlass(
                                shape = CircleShape,
                                accent = MaterialTheme.colorScheme.primary,
                                secondaryAccent = RockzzTertiary,
                                fillAlpha = 0.72f
                            )
                            .clickable(onClick = onSignInClick)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountCircle,
                            contentDescription = null,
                            tint = RockzzTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Sign in",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            items(EXPLORE_VIBES.size) { idx ->
                val vibe = EXPLORE_VIBES[idx]
                LiquidFilterPill(
                    label = vibe,
                    selected = false,
                    accentColor = LiquidPrismPalette[idx % LiquidPrismPalette.size],
                    onClick = { onExploreVibe(vibe) }
                )
            }
        }

        val hasNoContent = uiState.topPicks.isEmpty() &&
            uiState.albumsAndSingles.isEmpty() &&
            uiState.sections.isEmpty()

        when {
            uiState.isLoading && hasNoContent -> {
                HomeLoadingSkeleton()
            }

            uiState.error != null && hasNoContent -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = uiState.error,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(onClick = onRefresh) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }

            else -> {
                val heroTrack = recentTracks.firstOrNull()
                    ?: uiState.topPicks.firstOrNull()
                    ?: uiState.sections.firstOrNull { it.tracks.isNotEmpty() }?.tracks?.firstOrNull()
                val heroQueue = when {
                    recentTracks.isNotEmpty() -> recentTracks
                    uiState.topPicks.isNotEmpty() -> uiState.topPicks
                    else -> uiState.sections.firstOrNull { it.tracks.isNotEmpty() }?.tracks.orEmpty()
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 190.dp)
                ) {
                    if (heroTrack != null) {
                        item(key = "hero_banner") {
                            HeroLiquidBanner(
                                track = heroTrack,
                                subtitle = if (recentTracks.isNotEmpty()) "Continue Listening" else "Featured Pick",
                                onPlay = { onPlayTrack(heroTrack, heroQueue) }
                            )
                        }
                    }

                    if (uiState.topPicks.isNotEmpty()) {
                        item(key = "top_picks_header") {
                            SectionHeader("Top picks for you", subtitle = "Swipe to explore")
                        }
                        item(key = "top_picks_carousel") {
                            val topPicksState = rememberLazyListState()
                            val snapFling = rememberSnapFlingBehavior(lazyListState = topPicksState)
                            LazyRow(
                                state = topPicksState,
                                flingBehavior = snapFling,
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                itemsIndexed(
                                    items = uiState.topPicks,
                                    key = { index, track -> "top_pick_${index}_${track.id}" }
                                ) { index, track ->
                                    TopPickCard(
                                        track = track,
                                        index = index,
                                        isPlaying = track.id == currentTrackId,
                                        isLiked = track.id in likedTrackIds,
                                        isDownloaded = downloadStateFor(track.id) is DownloadState.Downloaded,
                                        onPlay = { onPlayTrack(track, uiState.topPicks) },
                                        onToggleLike = { onToggleLike(track) }
                                    )
                                }
                            }
                        }
                    }

                    item(key = "find_mood_header") {
                        SectionHeader("Find your mood")
                    }
                    item(key = "find_mood_grid") {
                        FindYourMoodRow(onSelectMood = onExploreVibe)
                    }

                    if (uiState.albumsAndSingles.isNotEmpty()) {
                        item(key = "albums_singles_header") {
                            SectionHeader("Albums and singles", subtitle = "Fresh releases & favorites")
                        }
                        item(key = "albums_singles_carousel") {
                            val albumsState = rememberLazyListState()
                            val snapFling = rememberSnapFlingBehavior(lazyListState = albumsState)
                            LazyRow(
                                state = albumsState,
                                flingBehavior = snapFling,
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(
                                    items = uiState.albumsAndSingles,
                                    key = { "album_single_${it.id}" }
                                ) { collection ->
                                    AlbumSingleCard(
                                        collection = collection,
                                        onClick = { onOpenCollection(collection) }
                                    )
                                }
                            }
                        }
                    }

                    uiState.sections.forEachIndexed { idx, section ->
                        item(key = "header_${idx}_${section.title}") {
                            SectionHeader(section.title)
                        }

                        if (section.collections.isNotEmpty()) {
                            item(key = "collections_${idx}_${section.title}") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(
                                        items = section.collections,
                                        key = { "${idx}_${it.id}" }
                                    ) { collection ->
                                        CollectionCard(
                                            collection = collection,
                                            onClick = { onOpenCollection(collection) }
                                        )
                                    }
                                }
                            }
                        }

                        if (section.tracks.isNotEmpty()) {
                            item(key = "tracks_grid_${idx}_${section.title}") {
                                val trackColumns = remember(section.tracks) {
                                    section.tracks.take(16).chunked(4)
                                }
                                val tracksRowState = rememberLazyListState()
                                val snapFling = rememberSnapFlingBehavior(lazyListState = tracksRowState)
                                val screenWidthDp = LocalConfiguration.current.screenWidthDp
                                val columnWidth = (screenWidthDp - 44).coerceIn(268, 360).dp

                                LazyRow(
                                    state = tracksRowState,
                                    flingBehavior = snapFling,
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    itemsIndexed(
                                        items = trackColumns,
                                        key = { colIdx, _ -> "track_col_${idx}_$colIdx" }
                                    ) { _, columnTracks ->
                                        Column(
                                            modifier = Modifier.width(columnWidth),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            columnTracks.forEach { track ->
                                                TrackRow(
                                                    track = track,
                                                    isPlaying = track.id == currentTrackId,
                                                    isLiked = track.id in likedTrackIds,
                                                    downloadState = downloadStateFor(track.id),
                                                    onClick = { onPlayTrack(track, section.tracks) },
                                                    onToggleLike = { onToggleLike(track) },
                                                    onPlayNext = { onPlayNext(track) },
                                                    onAddToQueue = { onAddToQueue(track) },
                                                    onDownloadClick = { onDownloadTrack(track) },
                                                    onRemoveDownload = { onRemoveDownload(track.id) },
                                                    horizontalPadding = 0.dp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAccountDialog) {
        AccountSwitcherDialog(
            account = account,
            availableProfiles = availableProfiles,
            onSelectProfile = { profile ->
                showAccountDialog = false
                onSwitchProfile(profile)
            },
            onSignOut = {
                showAccountDialog = false
                onSignOutClick()
            },
            onDismiss = { showAccountDialog = false }
        )
    }
}

@Composable
private fun HeroLiquidBanner(
    track: Track,
    subtitle: String,
    onPlay: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable(onClick = onPlay),
        cornerRadius = 26.dp,
        accent = MaterialTheme.colorScheme.primary,
        secondaryAccent = RockzzTertiary,
        fillAlpha = 0.68f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ArtworkImage(
                url = track.thumbnailUrl,
                contentDescription = track.title,
                modifier = Modifier.size(76.dp),
                cornerRadius = 18.dp
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subtitle.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.secondary,
                                RockzzTertiary
                            )
                        )
                    )
                    .border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun TopPickCard(
    track: Track,
    index: Int,
    isPlaying: Boolean,
    isLiked: Boolean,
    isDownloaded: Boolean,
    onPlay: () -> Unit,
    onToggleLike: () -> Unit
) {
    val accent = LiquidPrismPalette[index % LiquidPrismPalette.size]
    val secondaryAccent = LiquidPrismPalette[(index + 2) % LiquidPrismPalette.size]
    val cardShape = RoundedCornerShape(26.dp)

    Box(
        modifier = Modifier
            .width(178.dp)
            .height(232.dp)
            .clip(cardShape)
            .background(Color(0xFF141A2B))
            .border(
                width = if (isPlaying) 1.8.dp else 1.2.dp,
                brush = Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = if (isPlaying) 0.95f else 0.62f),
                        Color.White.copy(alpha = 0.25f),
                        secondaryAccent.copy(alpha = if (isPlaying) 0.85f else 0.45f)
                    )
                ),
                shape = cardShape
            )
            .clickable(onClick = onPlay)
    ) {
        if (track.thumbnailUrl.isNotBlank()) {
            AsyncImage(
                model = track.thumbnailUrl,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(accent.copy(alpha = 0.55f), secondaryAccent.copy(alpha = 0.35f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(48.dp)
                )
            }
        }

        // Bottom scrim for crisp readability over sharp cover art
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.16f),
                        0.45f to Color.Transparent,
                        0.72f to Color.Black.copy(alpha = 0.58f),
                        1.0f to Color(0xFF06080E).copy(alpha = 0.94f)
                    )
                )
        )

        // Top row: playing/downloaded badge + like button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isPlaying) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.58f))
                        .border(1.dp, accent.copy(alpha = 0.7f), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    AnimatedAudioBars(isPlaying = true)
                    Text(
                        text = "PLAYING",
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            } else if (isDownloaded) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.52f))
                        .border(1.dp, RockzzMint.copy(alpha = 0.65f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DownloadDone,
                        contentDescription = "Available offline",
                        tint = RockzzMint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.48f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "#${index + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.50f))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .clickable(onClick = onToggleLike),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (isLiked) "Unlike" else "Like",
                    tint = if (isLiked) RockzzPrimary else Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        // Bottom info + glowing play button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.80f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(accent, secondaryAccent))
                    )
                    .border(1.2.dp, Color.White.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play",
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@Composable
private fun FindYourMoodRow(
    onSelectMood: (String) -> Unit
) {
    val moodColumns = remember { MOOD_TILES.chunked(2) }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(moodColumns.size) { colIndex ->
            val pair = moodColumns[colIndex]
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { mood ->
                    MoodGlassCard(
                        mood = mood,
                        onClick = { onSelectMood(mood.query) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MoodGlassCard(
    mood: MoodTile,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .width(158.dp)
            .height(68.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        mood.startColor.copy(alpha = 0.34f),
                        mood.endColor.copy(alpha = 0.20f)
                    )
                )
            )
            .border(
                width = 1.1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        mood.startColor.copy(alpha = 0.72f),
                        Color.White.copy(alpha = 0.22f),
                        mood.endColor.copy(alpha = 0.55f)
                    )
                ),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(mood.startColor.copy(alpha = 0.85f), mood.endColor.copy(alpha = 0.85f))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = mood.icon,
                contentDescription = mood.title,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = mood.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AlbumSingleCard(
    collection: MediaCollection,
    onClick: () -> Unit
) {
    val accentIndex = kotlin.math.abs(collection.id.hashCode()) % LiquidPrismPalette.size
    val cardAccent = LiquidPrismPalette[accentIndex]
    val cardSecondary = LiquidPrismPalette[(accentIndex + 2) % LiquidPrismPalette.size]
    val badgeLabel = remember(collection.subtitle) {
        when {
            collection.subtitle.contains("Single", ignoreCase = true) -> "SINGLE"
            Regex("\\bEP\\b", RegexOption.IGNORE_CASE).containsMatchIn(collection.subtitle) -> "EP"
            else -> "ALBUM"
        }
    }

    Column(
        modifier = Modifier
            .width(164.dp)
            .liquidGlass(
                shape = RoundedCornerShape(22.dp),
                accent = cardAccent,
                secondaryAccent = cardSecondary,
                fillAlpha = 0.56f
            )
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Box(modifier = Modifier.size(144.dp)) {
            ArtworkImage(
                url = collection.thumbnailUrl,
                contentDescription = collection.title,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 16.dp
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.68f))
                    .border(1.dp, cardAccent.copy(alpha = 0.72f), CircleShape)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = cardAccent
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = collection.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (collection.subtitle.isNotBlank()) {
            Text(
                text = collection.subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeLoadingSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        LiquidShimmerBox(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp),
            cornerRadius = 26.dp
        )
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(2) {
                LiquidShimmerBox(
                    modifier = Modifier
                        .width(178.dp)
                        .height(232.dp),
                    cornerRadius = 26.dp
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(2) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidShimmerBox(
                        modifier = Modifier
                            .width(158.dp)
                            .height(68.dp),
                        cornerRadius = 20.dp
                    )
                    LiquidShimmerBox(
                        modifier = Modifier
                            .width(158.dp)
                            .height(68.dp),
                        cornerRadius = 20.dp
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(2) {
                LiquidShimmerBox(
                    modifier = Modifier
                        .width(164.dp)
                        .height(210.dp),
                    cornerRadius = 22.dp
                )
            }
        }
    }
}

@Composable
fun AccountSwitcherDialog(
    account: YouTubeAccount,
    availableProfiles: List<YouTubeProfileOption>,
    onSelectProfile: (YouTubeProfileOption) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF141A2B),
        title = { Text(account.name.ifBlank { "YouTube Music Account" }) },
        text = {
            Column {
                if (account.handle.isNotBlank()) {
                    Text(
                        text = account.handle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                }
                if (availableProfiles.isNotEmpty()) {
                    Text(
                        text = "Switch YouTube / YT Music Profile",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(Modifier.height(6.dp))
                    availableProfiles.forEach { profile ->
                        val active = profile.pageId == account.pageId &&
                            (profile.name == account.name || profile.pageId.isNotBlank())
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectProfile(profile) }
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (profile.avatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = profile.avatarUrl,
                                    contentDescription = profile.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (profile.handle.isNotBlank()) {
                                    Text(
                                        text = profile.handle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (active) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Active",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSignOut) {
                Text("Sign Out", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}

@Composable
private fun SectionHeader(title: String, subtitle: String? = null) {
    Column(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 10.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
