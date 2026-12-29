package com.rockzz.music.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.rockzz.music.domain.model.DownloadState
import com.rockzz.music.domain.model.MediaCollection
import com.rockzz.music.domain.model.Track
import com.rockzz.music.domain.model.YouTubeAccount
import com.rockzz.music.domain.model.YouTubeProfileOption
import com.rockzz.music.ui.components.ArtworkImage
import com.rockzz.music.ui.components.CollectionCard
import com.rockzz.music.ui.components.TrackRow
import com.rockzz.music.ui.theme.LiquidFilterPill
import com.rockzz.music.ui.theme.LiquidGlassCard
import com.rockzz.music.ui.theme.LiquidPrismPalette
import com.rockzz.music.ui.theme.LiquidShimmerBox
import com.rockzz.music.ui.theme.RockzzMint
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

        when {
            uiState.isLoading && uiState.sections.isEmpty() -> {
                HomeLoadingSkeleton()
            }

            uiState.error != null && uiState.sections.isEmpty() -> {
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
                    ?: uiState.sections.firstOrNull { it.tracks.isNotEmpty() }?.tracks?.firstOrNull()
                val heroQueue = if (recentTracks.isNotEmpty()) recentTracks
                else uiState.sections.firstOrNull { it.tracks.isNotEmpty() }?.tracks.orEmpty()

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
                            items(
                                items = section.tracks.take(8),
                                key = { "track_${idx}_${it.id}" }
                            ) { track ->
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
                                    onRemoveDownload = { onRemoveDownload(track.id) }
                                )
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
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(2) {
                LiquidShimmerBox(
                    modifier = Modifier
                        .width(154.dp)
                        .height(196.dp),
                    cornerRadius = 20.dp
                )
            }
        }
        repeat(4) {
            LiquidShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp),
                cornerRadius = 18.dp
            )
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
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 10.dp)
    )
}
